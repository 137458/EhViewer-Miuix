package com.ehviewer.core.database.client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// 桌面阅读链路第一步：从画廊详情页 HTML 提取全部图片页链接（/s/{token}/{gid}-{page}/）
class GalleryDetailPageLinksParserTest {

    @Test
    fun parseExtractsPageLinksSortedByPage() {
        val body = """
            <div class="gdtl">
            <a href="https://e-hentai.org/s/def4567890/123456-3/">3</a>
            <a href="https://e-hentai.org/s/abc1234567/123456-1/">1</a>
            <a href="https://e-hentai.org/s/bbb2223333/123456-2/">2</a>
            </div>
        """.trimIndent()
        val links = GalleryDetailPageLinksParser.parse(body)
        assertEquals(3, links.size)
        // 按页码排序；真实链接无尾斜杠（base 即完整地址）
        assertEquals(listOf(1, 2, 3), links.map { it.page })
        assertEquals("abc1234567", links[0].pToken)
        assertEquals("def4567890", links[2].pToken)
        assertEquals("https://e-hentai.org/s/abc1234567/123456-1", links[0].pageUrl)
    }

    @Test
    fun parseIgnoresNonPageLinks() {
        val body = """
            <a href="https://e-hentai.org/g/123456/abcdef1234/">gallery</a>
            <a href="https://e-hentai.org/s/def4567890/123456-1/">1</a>
            <a href="https://forums.e-hentai.org/">forums</a>
        """.trimIndent()
        val links = GalleryDetailPageLinksParser.parse(body)
        assertEquals(1, links.size)
        assertEquals(1, links[0].page)
    }

    // 只接受官方域：第三方页面伪装成 /s/ 的链接不得进入阅读队列
    @Test
    fun parseIgnoresLinksOnForeignHosts() {
        val body = """
            <a href="https://evil.example/s/abc1234567/123456-1/">1</a>
            <a href="https://e-hentai.org.evil.example/s/def4567890/123456-2/">2</a>
            <a href="https://e-hentai.org/s/bbb2223333/123456-3/">3</a>
        """.trimIndent()
        assertEquals(listOf(3), GalleryDetailPageLinksParser.parse(body).map { it.page })
    }

    @Test
    fun parseRejectsNonHttpSchemesEvenWhenHostIsTrusted() {
        val body = """
            <a href="https://e-hentai.org/s/abc1234567/123456-1/">1</a>
            <a href="http://exhentai.org/s/bbb2223333/123456-2/">2</a>
            <a href="javascript://e-hentai.org/s/ccc3334444/123456-3/">3</a>
            <a href="ftp://forums.e-hentai.org/s/ddd4445555/123456-4/">4</a>
        """.trimIndent()

        assertEquals(listOf(1, 2), GalleryDetailPageLinksParser.parse(body).map { it.page })
    }

    // 页码必须为正：-0 或 0 会把阅读器导向不存在的页
    @Test
    fun parseRejectsNonPositivePageNumbers() {
        val body = """
            <a href="https://e-hentai.org/s/abc1234567/123456-0/">0</a>
            <a href="https://e-hentai.org/s/def4567890/123456-2/">2</a>
        """.trimIndent()
        assertEquals(listOf(2), GalleryDetailPageLinksParser.parse(body).map { it.page })
    }

    // 调用方已知 gid 时，其他画廊的链接必须被过滤掉
    @Test
    fun parseFiltersByExpectedGid() {
        val body = """<a href="https://e-hentai.org/s/abc1234567/123456-1/">1</a>"""
        assertEquals(1, GalleryDetailPageLinksParser.parse(body, expectedGid = 123456L).size)
        assertTrue(GalleryDetailPageLinksParser.parse(body, expectedGid = 654321L).isEmpty())
    }

    // 主机白名单必须依据真实 authority 判断：userinfo 里出现官方域名不能把请求引到第三方主机
    @Test
    fun parseRejectsOfficialHostOnlyInUserInfo() {
        val body = """
            <a href="https://e-hentai.org:443@evil.example/s/abc1234567/123456-1/">1</a>
            <a href="https://exhentai.org:443@evil.example/s/def4567890/123456-2/">2</a>
            <a href="https://user@e-hentai.org/s/bbb2223333/123456-3/">3</a>
            <a href="https://e-hentai.org/s/ccc3334444/123456-4/">4</a>
        """.trimIndent()

        assertEquals(listOf(4), GalleryDetailPageLinksParser.parse(body).map { it.page })
    }

    @Test
    fun parseEmptyOrNoLinksReturnsEmpty() {
        assertTrue(GalleryDetailPageLinksParser.parse("").isEmpty())
        assertTrue(GalleryDetailPageLinksParser.parse("<html></html>").isEmpty())
    }
}
