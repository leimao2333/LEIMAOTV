package com.leimao.tv.core.model

/**
 * 一个频道的取流方式（LIVE-32）。
 *
 * 现有两条路，播放页据此分流，**不靠地址后缀去猜**：
 *
 * | 取值 | 地址长什么样 | 谁来播 |
 * |---|---|---|
 * | [DIRECT] | `.m3u8` / `.ts` / `.flv` 这类直连流 | Media3（硬解优先，失败退 VLC） |
 * | [WEB] | 一个**网页**地址，真正的流在页面里由站点自己的播放器拉起 | 内嵌 WebView + 注入脚本 |
 *
 * 为什么要在库里存下来而不是每次按地址判断：网页地址与「没有扩展名的直连流」长得一模一样
 * （`https://example.com/live/1234`），按后缀猜必然把其中一边判错 —— 而判错的后果是
 * 起播黑屏十几秒后才报「播放失败」，用户只会觉得「这个台坏了」。
 * 来源（哪个源解析出来的）在入库那一刻是确定的，就把它记下来。
 */
enum class ChannelKind {
    DIRECT,
    WEB,
    ;

    companion object {
        /** 库里存的是枚举名；认不出的值（降级安装、手工改库）一律当直连，至少还能试着播 */
        fun fromStorage(raw: String?): ChannelKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DIRECT
    }
}
