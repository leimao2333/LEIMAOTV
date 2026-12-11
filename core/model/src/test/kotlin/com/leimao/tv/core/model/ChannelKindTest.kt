package com.leimao.tv.core.model

import com.leimao.tv.core.model.playlist.ParsedChannel
import com.leimao.tv.core.model.playlist.mergeChannels
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 取流方式（LIVE-32）。
 *
 * 两个约定必须钉住，否则出问题的方式都很隐蔽：
 *
 * 1. 库里认不出的 `kind` 一律当直连 —— 降级安装 / 手工改库之后，宁可让用户看到一个
 *    播不出来的台，也不能因为「读不出类型」整条频道消失；
 * 2. 网页台与直连台**不合并** —— 并成一条就会丢掉「官网那条」，而那正是加网页源的理由。
 */
class ChannelKindTest {
    @Test
    fun `库里认不出的取流方式退回直连`() {
        assertEquals(ChannelKind.WEB, ChannelKind.fromStorage("WEB"))
        // 大小写不敏感：手工改库 / 降级安装写进来的小写也认
        assertEquals(ChannelKind.WEB, ChannelKind.fromStorage("web"))
        assertEquals(ChannelKind.DIRECT, ChannelKind.fromStorage(null))
        assertEquals(ChannelKind.DIRECT, ChannelKind.fromStorage("SOMETHING_ELSE"))
    }

    @Test
    fun `同名网页台与直连台不合并`() {
        val merged =
            mergeChannels(
                listOf(
                    ParsedChannel("CCTV-1", "央视", "https://example.com/live/a.m3u8"),
                    ParsedChannel("CCTV-1", "央视", "https://example.com/page/1", kind = ChannelKind.WEB),
                ),
            )

        assertEquals(2, merged.size)
        assertEquals(ChannelKind.DIRECT, merged[0].kind)
        assertEquals(ChannelKind.WEB, merged[1].kind)
    }

    @Test
    fun `全是网页线路时合并结果是网页台`() {
        val merged =
            mergeChannels(
                listOf(
                    ParsedChannel("CCTV-1", "央视", "https://example.com/page/1", kind = ChannelKind.WEB),
                    ParsedChannel("CCTV-1", "央视", "https://example.com/page/2", kind = ChannelKind.WEB),
                ),
            )

        assertEquals(1, merged.size)
        assertEquals(ChannelKind.WEB, merged.single().kind)
        assertEquals(2, merged.single().lines.size)
    }

    @Test
    fun `网页与直连混在一组时按直连播`() {
        // 只有全部成员都是网页才算网页台：直连流起播更快、能换线、能回看，
        // 合并时不能因为混进一条网页就把能力降级
        val merged =
            mergeChannels(
                listOf(
                    ParsedChannel("CCTV-1", "央视", "https://example.com/live/a.m3u8"),
                    ParsedChannel("CCTV-1", "央视", "https://example.com/page/1", kind = ChannelKind.WEB),
                ),
            )

        assertEquals(2, merged.size)
        assertEquals(ChannelKind.DIRECT, merged.first().kind)
    }
}
