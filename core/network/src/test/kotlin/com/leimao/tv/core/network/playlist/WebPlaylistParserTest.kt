package com.leimao.tv.core.network.playlist

import com.leimao.tv.core.model.ChannelKind
import com.leimao.tv.core.model.playlist.PlaylistFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 网页频道清单解析（LIVE-32）。
 *
 * 这份清单是用户自己整理后导入的，形态极不统一：参考项目给的是分组 JSON，
 * 很多人手里只有一张「名称,网址」的表。两边都要能进，且进来的条目必须是**网页**类型 ——
 * 判成直连会让播放页去建流，得到的是十几秒黑屏后的一句「播放失败」。
 */
class WebPlaylistParserTest {
    private val json =
        """
        {"data":[
          {"tag":"cctv","name":"央视","vods":[
            {"name":"CCTV-1 综合","url":"https://example.com/live/cctv1/"},
            {"name":"CCTV-2 财经","url":"https://example.com/live/cctv2/","pic":"https://example.com/logo/cctv2.png"}
          ]},
          {"tag":"ws","name":"卫视","vods":[
            {"name":"示例卫视","url":"https://example.com/ws/"}
          ]}
        ]}
        """.trimIndent()

    @Test
    fun `分组 JSON 解析出分组名与台标`() {
        val result = Playlists.parse(json, ChannelKind.WEB)

        assertEquals(PlaylistFormat.WEB, result.format)
        assertEquals(3, result.channels.size)
        assertEquals(listOf("央视", "央视", "卫视"), result.channels.map { it.groupName })
        assertEquals("CCTV-2 财经", result.channels[1].name)
        assertEquals("https://example.com/logo/cctv2.png", result.channels[1].logoUrl)
        assertTrue(result.channels.all { it.kind == ChannelKind.WEB })
    }

    @Test
    fun `根节点是数组也能解析`() {
        val text =
            """
            [{"tag":"cctv","name":"央视","vods":[{"name":"CCTV-1","url":"https://example.com/a/"}]}]
            """.trimIndent()

        val result = Playlists.parse(text, ChannelKind.WEB)

        assertEquals(1, result.channels.size)
        assertEquals("央视", result.channels.single().groupName)
    }

    @Test
    fun `分组里直接平铺频道也认`() {
        val text = """{"data":[{"name":"央视","name2":"x","url":"https://example.com/a/"}]}"""

        val result = Playlists.parse(text, ChannelKind.WEB)

        assertEquals(1, result.channels.size)
        assertEquals("央视", result.channels.single().name)
        assertEquals("央视", result.channels.single().groupName)
    }

    @Test
    fun `流地址被跳过并计数`() {
        val text =
            """
            {"data":[{"name":"组","vods":[
              {"name":"页面台","url":"https://example.com/live/"},
              {"name":"流台","url":"https://example.com/live/a.m3u8"},
              {"name":"内网台","url":"rtsp://192.168.1.2/1"}
            ]}]}
            """.trimIndent()

        val result = Playlists.parse(text, ChannelKind.WEB)

        assertEquals(1, result.channels.size)
        assertEquals("页面台", result.channels.single().name)
        assertEquals(2, result.skippedLines)
    }

    @Test
    fun `纯文本网页清单按网页条目入库`() {
        val text = "央视,#genre#\nCCTV-1,https://example.com/live/cctv1/\nCCTV-2,https://example.com/live/cctv2/"

        val result = Playlists.parse(text, ChannelKind.WEB)

        assertEquals(PlaylistFormat.WEB, result.format)
        assertEquals(2, result.channels.size)
        assertEquals("央视", result.channels.first().groupName)
        assertTrue(result.channels.all { it.kind == ChannelKind.WEB })
    }

    @Test
    fun `直连源解析出来的条目仍是直连`() {
        val result = Playlists.parse("A,https://example.com/a.m3u8")

        assertTrue(result.channels.all { it.kind == ChannelKind.DIRECT })
    }

    @Test
    fun `坏 JSON 不抛异常`() {
        val result = Playlists.parse("{\"data\":[", ChannelKind.WEB)

        assertEquals(0, result.channels.size)
        assertEquals(PlaylistFormat.WEB, result.format)
    }

    @Test
    fun `网页清单能被格式嗅探认出来`() {
        assertEquals(PlaylistFormat.WEB, Playlists.detect(json))
        // 源备份不是网页清单：它也有 JSON 与 url，但没有 vods
        assertEquals(null, Playlists.detect("{\"sources\":[{\"url\":\"https://example.com/a\"}]}"))
    }
}
