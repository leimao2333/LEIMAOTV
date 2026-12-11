package com.leimao.tv.core.network.playlist

import com.leimao.tv.core.model.ChannelKind
import com.leimao.tv.core.model.playlist.ParsedChannel
import com.leimao.tv.core.model.playlist.ParsedPlaylist
import com.leimao.tv.core.model.playlist.PlaylistFormat
import com.leimao.tv.core.model.playlist.UNGROUPED
import com.leimao.tv.core.network.json.JsonValue
import com.leimao.tv.core.network.json.MiniJson
import com.leimao.tv.core.network.json.array
import com.leimao.tv.core.network.json.asArrayOrNull
import com.leimao.tv.core.network.json.asObjectOrNull
import com.leimao.tv.core.network.json.text

/**
 * 网页频道清单解析（LIVE-32）。
 *
 * ## 为什么要有这一种源
 *
 * M3U / TXT 里的地址是**流**，流一断这个台就没了；而各台官网的直播页几乎不会下线。
 * 多一条「打开官网页面来看」的路，等于给每个台加了一个永远不会失效的兜底 ——
 * 这也正是参考项目（utao）的全部价值所在。
 *
 * ## 认两种形态
 *
 * 1. **JSON 清单**（参考项目 `tv.json` 那种）：
 *
 * ```json
 * { "data": [ { "tag": "cctv", "name": "央视",
 *     "vods": [ { "name": "CCTV-1 综合", "url": "https://example.com/live/cctv1/" } ] } ] }
 * ```
 *
 * 根节点是数组、分组里没有 `vods`（直接平铺 `name`/`url`）也认 —— 用户手里的清单
 * 常常被自己裁剪过，为一种写法挑食只会让「导入 0 个频道」变成常态。
 *
 * 2. **纯文本**（`名称,网址`，用 `分组名,#genre#` 换组）：与 TXT 直播源完全一致，
 * 复用 [TxtParser]。用户手里只有一张网址表时不必先学 JSON。
 *
 * ## 边界
 *
 * 只收 `http(s)` 的页面地址：网页源里的 `rtsp://` / `rtmp://` 是流不是页面，
 * 收进来只会得到一个打不开的白屏。这类条目计入 [ParsedPlaylist.skippedLines]，
 * 让导入报告能说清「有几条没进来」。
 */
internal object WebPlaylistParser {
    fun parse(text: String): ParsedPlaylist {
        val head = text.stripBom().trimStart()
        return when {
            head.startsWith("{") || head.startsWith("[") -> parseJson(head)
            // 不是 JSON 就按「名称,地址」读。M3U 也走这条路：里面的地址若真是页面，
            // 同样能播；若是流地址，播起来就是黑屏 —— 这是用户把流清单当网页源导入的代价，
            // 比整份拒绝导入更符合「先让他用起来」的原则
            else -> markWeb(Playlists.parseAsPlaylist(text))
        }
    }

    /** 把任意解析结果整体标成网页条目。 */
    private fun markWeb(parsed: ParsedPlaylist): ParsedPlaylist =
        parsed.copy(
            format = PlaylistFormat.WEB,
            channels = parsed.channels.map { it.copy(kind = ChannelKind.WEB) },
        )

    private fun parseJson(text: String): ParsedPlaylist {
        val root =
            runCatching { MiniJson.parse(text) }.getOrNull()
                ?: return ParsedPlaylist(emptyList(), skippedLines = 0, format = PlaylistFormat.WEB)

        // 分组节点：`{data:[…]}` 或根数组。两者都取不到就当「平铺的频道数组」再试一次
        val groups =
            root.asObjectOrNull()?.array("data").orEmpty().mapNotNull { it.asObjectOrNull() } +
                root.asArrayOrNull().orEmpty().mapNotNull { it.asObjectOrNull() }

        val channels = mutableListOf<ParsedChannel>()
        var skipped = 0

        if (groups.isEmpty()) {
            // 根就是 `[{name,url}, …]`
            val flat = root.asArrayOrNull().orEmpty().mapNotNull { it.asObjectOrNull() }
            flat.forEach { item ->
                val channel = item.toWebChannel(group = UNGROUPED)
                if (channel == null) skipped++ else channels += channel
            }
            return ParsedPlaylist(channels, skipped, PlaylistFormat.WEB)
        }

        groups.forEach { group ->
            // 分组名优先 `name`（中文名），退回 `tag`（英文标识）；都没有就是未分组
            val groupName =
                group.text("name")?.trim()?.takeIf { it.isNotEmpty() }
                    ?: group.text("tag")?.trim()?.takeIf { it.isNotEmpty() }
                    ?: UNGROUPED

            val vods = group.array("vods")
            if (vods.isEmpty()) {
                // 分组里直接平铺频道（`{name, url}` 与分组字段同层）
                val channel = group.toWebChannel(groupName)
                if (channel == null) skipped++ else channels += channel
                return@forEach
            }

            vods.forEach { vod ->
                val fields = vod.asObjectOrNull()
                val channel = fields?.toWebChannel(groupName)
                if (channel == null) skipped++ else channels += channel
            }
        }

        return ParsedPlaylist(channels = channels, skippedLines = skipped, format = PlaylistFormat.WEB)
    }

    private fun Map<String, JsonValue>.toWebChannel(group: String): ParsedChannel? {
        val name = text("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val url = text("url")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (!url.isHttpPage()) return null
        return ParsedChannel(
            name = name,
            groupName = group,
            url = url,
            // 参考项目的清单里带 `pic`（台标）；有就用，没有也不影响播放
            logoUrl = text("pic")?.trim()?.takeIf { it.isNotEmpty() },
            kind = ChannelKind.WEB,
        )
    }
}

/**
 * 这个地址像不像一个**网页**（而不是流）。
 *
 * 只用于「网页源里顺手过滤掉明显不是页面的条目」，不用它去判定频道类型 ——
 * 类型由源决定（见 [ChannelKind]）。判据保守：带媒体扩展名的一律不算页面。
 */
private fun String.isHttpPage(): Boolean {
    val lower = trim().lowercase()
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
    val path = lower.substringBefore('?').substringBefore('#')
    return MEDIA_EXTENSIONS.none { path.endsWith(it) }
}

/** 常见流/媒体扩展名。命中说明这是流地址，塞进网页源只会白屏 */
private val MEDIA_EXTENSIONS =
    listOf(
        ".m3u8", ".m3u", ".ts", ".mp4", ".flv", ".mpd", ".mkv", ".avi", ".mov", ".mp3", ".aac",
    )
