package com.leimao.tv.core.data

import com.leimao.tv.core.database.repository.ChannelWriteStats
import com.leimao.tv.core.database.repository.ChannelWriter
import com.leimao.tv.core.database.repository.NewSource
import com.leimao.tv.core.database.repository.Source
import com.leimao.tv.core.database.repository.SourceRepository
import com.leimao.tv.core.database.repository.SourceType
import com.leimao.tv.core.database.repository.SourceTypeGuesser
import com.leimao.tv.core.model.ChannelKind
import com.leimao.tv.core.model.playlist.ParsedPlaylist
import com.leimao.tv.core.model.playlist.PlaylistFormat
import com.leimao.tv.core.model.playlist.mergeChannels
import com.leimao.tv.core.network.FetchErrorKind
import com.leimao.tv.core.network.FetchOutcome
import com.leimao.tv.core.network.HttpClient
import com.leimao.tv.core.network.RequestHeaders
import com.leimao.tv.core.network.playlist.Playlists

/** 一次成功的刷新到底改了什么。用于「刷新完成」提示与源管理页的「上次更新」。 */
data class RefreshOutcome(
    val sourceId: Long,
    val sourceName: String,
    val format: PlaylistFormat,
    val channelCount: Int,
    val skippedLines: Int,
    val stats: ChannelWriteStats,
    /**
     * 顺带挂节目单的结果（LIVE-27）。null 表示这次没什么可说的 ——
     * 源没声明节目单、或已配着同一份，都不该占用状态行。
     */
    val epgNote: String? = null,
)

/** 刷新失败的原因集合：既有抓取失败，也有「抓到了但不是播放列表」。 */
enum class RefreshFailure {
    TIMEOUT,
    HTTP,
    NETWORK,
    EMPTY,

    /** 抓到了内容，但一条频道都没解析出来 */
    NO_CHANNELS,

    /**
     * 抓到的是一份**源备份**（`{ "sources": [...] }`），不是播放列表。
     *
     * 单独立一个原因而不是并进 [NO_CHANNELS]：用户贴错地址时，前者能直接告诉他
     * 「该用哪个入口」，后者只会说「内容不是播放列表」，等于让人自己猜。
     */
    BACKUP_JSON,

    /** 源已经被删了（并发操作） */
    SOURCE_MISSING,
}

sealed interface RefreshResult {
    data class Done(val outcome: RefreshOutcome) : RefreshResult

    data class Failed(val sourceId: Long, val reason: RefreshFailure, val detail: String? = null) : RefreshResult
}

/**
 * 「抓取 → 解析 → 合并 → 落库」的唯一编排入口（LIVE-03 / LIVE-05 / LIVE-07）。
 *
 * 之所以独立在 :core:data 而不是塞进某个 feature：源管理页的手动刷新、启动时的后台刷新、
 * 定时刷新的 WorkManager 都要走同一条路径。三处各写一遍，迟早出现「手动刷新不更新线路、
 * 定时刷新把收藏删了」这类只在某条路径复现的缺陷。
 *
 * 失败一律**落库记录原因**（`lastRefreshNote`），而不是只弹一次 toast ——
 * 用户下次打开源管理页还能看到「上次为什么没成功」。
 */
class SourceRefresher(
    private val sources: SourceRepository,
    private val writer: ChannelWriter,
    private val http: HttpClient,
    private val clock: () -> Long = System::currentTimeMillis,
    /**
     * 订阅源自带节目单地址时的自动挂载（LIVE-27）。可空：单测与不关心 EPG 的装配路径
     * 不必凭空造一个节目单仓库出来。
     */
    private val epgBinder: EpgAutoBinder? = null,
) {
    suspend fun refresh(sourceId: Long): RefreshResult {
        val source = sources.find(sourceId) ?: return RefreshResult.Failed(sourceId, RefreshFailure.SOURCE_MISSING)

        // 本地导入的源（「导入本地文件」）没有网络地址：uri 是 content:// 文件句柄，
        // 权限属于当次的 Activity、文件也可能被移动。拿它当网络地址去请求只会得到
        // 「网络错误：地址格式不对」这种看不懂的提示（2026-10-25 实测）。直接明说。
        if (source.url.startsWith("content:") || source.url.startsWith("file:")) {
            val note = "本地导入的源没有订阅地址，无法刷新；请改用「添加订阅地址」或重新导入"
            sources.markRefreshed(source.id, clock(), note)
            return RefreshResult.Failed(sourceId, RefreshFailure.EMPTY, note)
        }

        val outcome = http.fetch(source.url, source.toRequestHeaders())
        if (outcome is FetchOutcome.Failure) {
            sources.markRefreshed(sourceId, clock(), describe(outcome))
            return RefreshResult.Failed(sourceId, outcome.kind.toRefreshFailure(), outcome.detail)
        }

        val text = (outcome as FetchOutcome.Success).text
        return parseAndStore(source, text, fromNetwork = true)
    }

    suspend fun refreshAll(): List<RefreshResult> =
        sources.enabled()
            // 影视源不是播放列表：拿它走直播解析只会失败，并给源管理页写一条
            // 「内容不是 M3U/TXT」的脏记录。两条链路各刷各的（VOD-03）
            // 网页源走的是同一条直播链路（抓文本 → 解析 → 落库），只是解析器不同（LIVE-32）
            .filter { it.type == SourceType.LIVE || it.type == SourceType.WEB }
            .map { source -> refresh(source.id) }

    /**
     * 本地文件导入（LIVE-04）。
     *
     * 文件已由 UI 层（SAF）读出文本再交进来：content:// 的读取权限与生命周期属于 Activity，
     * 放在这一层反而要在数据层到处要 Context。这里只负责「建源 + 解析 + 落库」。
     */
    suspend fun importText(
        name: String,
        uri: String,
        text: String,
        headers: RequestHeaders = RequestHeaders.NONE,
        /**
         * 源类型。null = 按内容判（网页清单认成 [SourceType.WEB]，其余仍按直播）。
         *
         * 本地文件导入没有「类型 chip」可选 —— 用户在电视上选文件已经是三步操作，
         * 再让他选一次格式就是纯负担。影视源不走这个入口（VOD-03 有自己的导入），
         * 所以这里只区分「网页」与「直播」两种。
         */
        type: String? = null,
    ): RefreshResult {
        val resolvedType =
            type ?: if (SourceTypeGuesser.guessFromContent(text) == SourceType.WEB) {
                SourceType.WEB
            } else {
                SourceType.LIVE
            }
        val sourceId =
            sources.add(
                NewSource(
                    type = resolvedType,
                    name = name,
                    url = uri,
                    userAgent = headers.userAgent,
                    referer = headers.referer,
                    basicUser = headers.basicAuth?.username,
                    basicPass = headers.basicAuth?.password,
                ),
            )
        val source = sources.find(sourceId) ?: return RefreshResult.Failed(sourceId, RefreshFailure.SOURCE_MISSING)
        return parseAndStore(source, text, fromNetwork = false)
    }

    private suspend fun parseAndStore(
        source: Source,
        text: String,
        fromNetwork: Boolean,
    ): RefreshResult {
        // 先认「源备份」，再解析。顺序不能反：这类 JSON 里既有逗号又有 http 地址，
        // TXT 解析器会把整行硬拆成一条「名称,地址」，结果是**看起来成功了**、
        // 实际多出一条永远播不了的频道（实测：`{"version":1,"sources":[…]}` 就是这么过的）
        if (looksLikeSourceBackup(text)) {
            sources.markRefreshed(source.id, clock(), NOTE_BACKUP_JSON)
            return RefreshResult.Failed(source.id, RefreshFailure.BACKUP_JSON)
        }

        // 网页源的条目要按网页入库（LIVE-32）：只按内容猜的话，一张网址表与一份
        // 直连清单在文本层面完全一样，猜不出区别 —— 源类型是唯一可靠的依据
        val parsed: ParsedPlaylist =
            Playlists.parse(
                text,
                kind = if (source.type == SourceType.WEB) ChannelKind.WEB else ChannelKind.DIRECT,
            )
        if (parsed.isEmpty) {
            // 「抓到了 HTML 错误页」「文件是空的」都会走到这里：这不是网络问题，
            // 而是这个源当前不可用，要如实告诉用户，而不是显示「0 个频道」当成功
            val note =
                if (source.type == SourceType.WEB) NOTE_NO_WEB_CHANNELS else NOTE_NO_CHANNELS
            sources.markRefreshed(source.id, clock(), note)
            return RefreshResult.Failed(source.id, RefreshFailure.NO_CHANNELS)
        }

        val merged = mergeChannels(parsed.channels)
        val stats = writer.replaceForSource(source.id, merged)
        sources.markRefreshed(source.id, clock(), noteFor(merged.size, fromNetwork))

        // 节目单挂载放在频道落库**之后**：它要再抓一次网络（几 MB），
        // 排在前面会让「台列表已经能用」这件事被一个次要步骤拖住。
        val epgNote = epgBinder?.bind(parsed.epgUrls)?.note

        return RefreshResult.Done(
            RefreshOutcome(
                sourceId = source.id,
                sourceName = source.name,
                format = parsed.format,
                channelCount = merged.size,
                skippedLines = parsed.skippedLines,
                stats = stats,
                epgNote = epgNote,
            ),
        )
    }

    private fun noteFor(channelCount: Int, fromNetwork: Boolean): String =
        if (fromNetwork) "$channelCount 个频道" else "$channelCount 个频道（本地文件）"

    /** 内容像不像一份源备份：JSON 对象、有 `sources` 数组、条目里有 `url` */
    private fun looksLikeSourceBackup(text: String): Boolean {
        val head = text.trimStart()
        return head.startsWith("{") && head.contains("\"sources\"") && head.contains("\"url\"")
    }

    private fun describe(failure: FetchOutcome.Failure): String =
        when (failure.kind) {
            FetchErrorKind.TIMEOUT -> NOTE_TIMEOUT
            FetchErrorKind.HTTP -> "抓取失败：${failure.detail ?: "HTTP 错误"}"
            FetchErrorKind.NETWORK -> "网络错误：${failure.detail ?: "不可达"}"
            FetchErrorKind.EMPTY -> NOTE_EMPTY
        }

    private companion object {
        const val NOTE_TIMEOUT = "超时：源没有在规定时间内响应"
        const val NOTE_EMPTY = "抓到的内容是空的"
        const val NOTE_NO_CHANNELS = "解析失败：内容不是 M3U / TXT 播放列表"
        const val NOTE_NO_WEB_CHANNELS = "解析失败：内容不是网页频道清单（JSON 或「名称,网址」）"
        const val NOTE_BACKUP_JSON = "解析失败：这是源备份（JSON），请用「从地址导入备份」导入"
    }
}

private fun FetchErrorKind.toRefreshFailure(): RefreshFailure =
    when (this) {
        FetchErrorKind.TIMEOUT -> RefreshFailure.TIMEOUT
        FetchErrorKind.HTTP -> RefreshFailure.HTTP
        FetchErrorKind.NETWORK -> RefreshFailure.NETWORK
        FetchErrorKind.EMPTY -> RefreshFailure.EMPTY
    }
