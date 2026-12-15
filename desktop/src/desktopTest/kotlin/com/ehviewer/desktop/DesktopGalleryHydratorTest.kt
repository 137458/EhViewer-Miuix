package com.ehviewer.desktop

import com.ehviewer.core.model.BaseGalleryInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopGalleryHydratorTest {

    private fun gdataBody(gid: Long = 778899L): String = """
        {
          "gmetadata": [
            {
              "gid": $gid,
              "token": "1234567890",
              "title": "Hydrated Title [Artist]",
              "title_jpn": "日本語",
              "category": "Manga",
              "thumb": "https://ehgt.org/ab/cd/efg.jpg",
              "uploader": "someone",
              "posted": 1700000000,
              "filecount": 20,
              "rating": 4.5,
              "tags": ["language:chinese", "artist:foo"]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun gdataRequestBody_matchesOfficialApiContract() {
        assertEquals(
            """{"method":"gdata","gidlist":[[778899,"1234567890"]],"namespace":1}""",
            DesktopGalleryHydrator.gdataRequestBody(778899L, "1234567890"),
        )
    }

    @Test
    fun needsHydration_flagsPlaceholderWithoutMetadata() {
        assertTrue(DesktopGalleryHydrator.needsHydration(BaseGalleryInfo(gid = 1, token = "t")))
        assertFalse(
            DesktopGalleryHydrator.needsHydration(
                BaseGalleryInfo(gid = 1, token = "t", thumbKey = "ab/cd.jpg"),
            ),
        )
    }

    @Test
    fun fetchInfo_success_appliesMetadataOntoFreshInfo() {
        var capturedUrl: String? = null
        var capturedBody: String? = null
        val info = DesktopGalleryHydrator.fetchInfo(778899L, "1234567890") { url, body ->
            capturedUrl = url
            capturedBody = body
            DesktopResponse(200, gdataBody())
        }

        assertNotNull(info)
        assertEquals(DesktopGalleryHydrator.GDATA_URL, capturedUrl)
        assertEquals(DesktopGalleryHydrator.gdataRequestBody(778899L, "1234567890"), capturedBody)
        assertEquals("Hydrated Title [Artist]", info.title)
        assertEquals("日本語", info.titleJpn)
        assertEquals("ab/cd/efg.jpg", info.thumbKey)
        assertEquals(20, info.pages)
        assertEquals(4.5f, info.rating)
        assertEquals(listOf("language:chinese", "artist:foo"), info.simpleTags)
        assertEquals("someone", info.uploader)
    }

    @Test
    fun fetchInfo_nonSuccessHttpStatus_returnsNull() {
        assertNull(
            DesktopGalleryHydrator.fetchInfo(1L, "1234567890") { _, _ ->
                DesktopResponse(404, "not found")
            },
        )
    }

    @Test
    fun fetchInfo_emptyGmetadata_returnsNull() {
        assertNull(
            DesktopGalleryHydrator.fetchInfo(1L, "1234567890") { _, _ ->
                DesktopResponse(200, """{"gmetadata":[]}""")
            },
        )
    }

    @Test
    fun fetchInfo_malformedJson_returnsNull() {
        assertNull(
            DesktopGalleryHydrator.fetchInfo(1L, "1234567890") { _, _ ->
                DesktopResponse(200, "<html>gateway error</html>")
            },
        )
    }

    @Test
    fun fetchInfo_transportFailure_returnsNull() {
        assertNull(
            DesktopGalleryHydrator.fetchInfo(1L, "1234567890") { _, _ ->
                throw java.net.ConnectException("Connection refused")
            },
        )
    }

    @Test
    fun voteComment_success_returnsParsedScore() = kotlinx.coroutines.runBlocking {
        var postedUrl: String? = null
        var postedBody: String? = null
        val result = DesktopGalleryHydrator.voteComment(
            apiUid = 12345L,
            apiKey = "secretkey",
            gid = 778899L,
            token = "abcdef",
            commentId = 999L,
            vote = 1,
            post = { url, body ->
                postedUrl = url
                postedBody = body
                DesktopResponse(200, """{"comment_id":999,"comment_score":15,"comment_vote":1}""")
            },
        )
        assertTrue(result.isSuccess)
        assertEquals(15, result.getOrNull()?.score)
        assertEquals(DesktopGalleryHydrator.GDATA_URL, postedUrl)
        assertTrue(postedBody!!.contains(""""method":"votecomment""""))
    }

    @Test
    fun voteComment_httpError_returnsFailure() = kotlinx.coroutines.runBlocking {
        val result = DesktopGalleryHydrator.voteComment(
            apiUid = 12345L,
            apiKey = "secretkey",
            gid = 778899L,
            token = "abcdef",
            commentId = 999L,
            vote = 1,
            post = { _, _ ->
                DesktopResponse(500, "Internal Server Error")
            },
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun voteComment_non2xxWithParseableJson_returnsFailure() = kotlinx.coroutines.runBlocking {
        listOf(302, 503).forEach { status ->
            val result = DesktopGalleryHydrator.voteComment(
                apiUid = 12345L,
                apiKey = "secretkey",
                gid = 778899L,
                token = "abcdef",
                commentId = 999L,
                vote = 1,
                post = { _, _ ->
                    DesktopResponse(status, """{"comment_id":999,"comment_score":15,"comment_vote":1}""")
                },
            )
            assertTrue(result.isFailure, "HTTP $status 即使响应体可解析也不能当作投票成功")
            assertEquals("HTTP $status", result.exceptionOrNull()?.message)
        }
    }
}
