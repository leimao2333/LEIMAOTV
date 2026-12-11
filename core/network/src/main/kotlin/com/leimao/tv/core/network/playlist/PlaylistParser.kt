package com.leimao.tv.core.network.playlist

import com.leimao.tv.core.model.ChannelKind
import com.leimao.tv.core.model.playlist.ParsedPlaylist
import com.leimao.tv.core.model.playlist.PlaylistFormat

/** 一个解析器只做一件事：文本进、频道出。不碰网络、不碰数据库，方便直接喂字符串测试。 */
fun interface PlaylistParser {
    fun parse(text: String): ParsedPlaylist
}

/**
 * 解析入口（LIVE-01 / LIVE-02）。
 *
 * 为什么不要求用户先选「这是 M3U 还是 TXT」：他常常只有一个地址，不知道内容长什么样。
 * 这里按内容嗅探 —— 先看有没有 `#EXTM3U` / `#EXTINF`，再退回按行判断 ——
 * 用户只管粘地址，格式判断算我们的。
 */
object Playlists {
    fun detect(text: String): PlaylistFormat? {
        val head = text.stripBom()
        if (head.isBlank()) return null

        // 网页清单是 JSON（LIVE-32）。放在最前面判断：JSON 里也有逗号与 http 地址，
        // 走后面的 TXT 分支会把整行硬拆成「名称,地址」，结果是看起来成功了、
        // 实际多出一条永远播不了的频道
        if (looksLikeWebJson(head)) return PlaylistFormat.WEB

        // M3U 的标识是 `#EXTM3U`（首行）与 `#EXTINF`（每条频道）。两者任一出现即认定 M3U：
        // 有些源省略 `#EXTM3U` 直接给 `#EXTINF`，也有反过来的，只认一个会误判
        if (head.lineSequence().take(SNIFF_LINES).any { line ->
                val trimmed = line.trim()
                trimmed.startsWith("#EXTM3U", ignoreCase = true) ||
                    trimmed.startsWith("#EXTINF", ignoreCase = true)
            }
        ) {
            return PlaylistFormat.M3U
        }

        if (head.lineSequence().take(SNIFF_LINES).any { line ->
                val trimmed = line.trim()
                trimmed.isNotEmpty() && !trimmed.startsWith("#") && hasSeparator(trimmed)
            }
        ) {
            return PlaylistFormat.TXT
        }

        return null
    }

    /**
     * 解析入口。
     *
     * [kind] 是**源**的类型（用户添加时选的，或自动识别出来的），不是内容的格式：
     * 网页源里即使写的是「名称,地址」纯文本，条目也要按网页处理（LIVE-32）。
     * 只按内容猜的话，一张网址表与一份直连清单在文本层面完全一样，猜不出区别。
     */
    fun parse(
        text: String,
        kind: ChannelKind = ChannelKind.DIRECT,
    ): ParsedPlaylist =
        if (kind == ChannelKind.WEB) {
            WebPlaylistParser.parse(text)
        } else {
            parseAsPlaylist(text)
        }

    /**
     * 按内容选择解析器。识别不了时返回空结果并标记为 [PlaylistFormat.TXT] ——
     * 调用方据此提示「没解析出频道」，而不是抛异常让导入流程崩在半路。
     */
    fun parseAsPlaylist(text: String): ParsedPlaylist =
        when (detect(text)) {
            PlaylistFormat.M3U -> M3uParser.parse(text)
            PlaylistFormat.TXT -> TxtParser.parse(text)
            // WEB 走 [parse] 的显式分支；直接调到这里是调用方没传源类型，
            // 仍按内容解析，比返回空结果更有用
            PlaylistFormat.WEB -> WebPlaylistParser.parse(text)
            null -> ParsedPlaylist(channels = emptyList(), skippedLines = 0, format = PlaylistFormat.TXT)
        }

    /**
     * 内容像不像一份网页频道清单：JSON，且出现 `vods`（参考项目 tv.json 的频道数组字段）。
     *
     * 只认 `vods` 不认 `url`：源备份（`{"sources":[{"url":…}]}`）也是 JSON 且带 url，
     * 认错了会把一份备份当成频道清单导入，得到一堆「频道」。备份由调用方先识别。
     */
    private fun looksLikeWebJson(head: String): Boolean {
        val start = head.trimStart()
        if (!start.startsWith("{") && !start.startsWith("[")) return false
        return start.contains("\"vods\"")
    }

    private const val SNIFF_LINES = 40
}

/** 去掉 UTF-8 BOM：Windows 记事本另存的源文件几乎都带，留着会让首行 `#EXTM3U` 匹配不上。 */
internal fun String.stripBom(): String = removePrefix("\uFEFF")

/**
 * 单行长度上限。
 *
 * 不是「正常行有多长」，而是**防御**：有人会把整个播放列表塞成一行，或给出一个几十 MB 的
 * 畸形文件。超过这个长度的行按无效行处理并计数，避免正则和大字符串操作把内存吃穿。
 */
internal const val MAX_LINE_LENGTH = 8192

internal fun String.looksTooLong(): Boolean = length > MAX_LINE_LENGTH

/** TXT 源里中英文逗号都有人用，取最先出现的那个做分隔。 */
internal fun hasSeparator(line: String): Boolean = line.indexOfFirstSeparator() >= 0

internal fun String.indexOfFirstSeparator(): Int {
    val half = indexOf(',')
    val full = indexOf('，')
    return when {
        half < 0 -> full
        full < 0 -> half
        else -> minOf(half, full)
    }
}
