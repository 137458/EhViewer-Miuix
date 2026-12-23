package com.ehviewer.desktop

import com.ehviewer.core.database.model.GalleryEntity
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toPath

class DesktopGalleryDownloaderTest {
    @Test
    fun downloadsPagesAndSkipsExistingFilesOnResume() = runBlocking {
        withTempDir { root ->
            var imageRequests = 0
            val downloader = DesktopGalleryDownloader(
                getPage = { url ->
                    if (url.contains("/g/")) {
                        DesktopResponse(
                            200,
                            """
                            <a href="https://e-hentai.org/s/0123456789/42-1/"></a>
                            <a href="https://e-hentai.org/s/0123456789/42-2/"></a>
                            """.trimIndent(),
                        )
                    } else {
                        val page = url.substringAfterLast('-').substringBefore('/')
                        DesktopResponse(200, """<img src="https://img.example/page$page.webp" style="display:block">""")
                    }
                },
                getImage = {
                    imageRequests++
                    DesktopBytesResponse(200, validWebp())
                },
            )
            val progress = mutableListOf<DesktopDownloadProgress>()

            downloader.download(gallery(), root) { progress += it }
            downloader.download(gallery(), root)

            assertEquals(2, imageRequests, "restarting should reuse committed page files")
            assertTrue(DesktopDownloadFiles.isPageDownloaded(root, 1, FileSystem.SYSTEM))
            assertTrue(DesktopDownloadFiles.isPageDownloaded(root, 2, FileSystem.SYSTEM))
            assertEquals(DesktopDownloadProgress(finished = 2, total = 2), progress.last())
        }
    }

    @Test
    fun unknownPageCountWalksDetailPagesUntilTheSiteReturnsNoLinks() = runBlocking {
        withTempDir { root ->
            val detailRequests = mutableListOf<String>()
            val downloader = DesktopGalleryDownloader(
                getPage = { url ->
                    if (url.contains("/g/")) {
                        detailRequests += url
                        when {
                            "?p=2" in url -> DesktopResponse(
                                200,
                                """<a href="https://e-hentai.org/s/0123456789/42-2/"></a>""",
                            )
                            "?p=3" in url -> DesktopResponse(200, "<html>no more pages</html>")
                            else -> DesktopResponse(
                                200,
                                """<a href="https://e-hentai.org/s/0123456789/42-1/"></a>""",
                            )
                        }
                    } else {
                        val page = url.substringAfterLast('-').substringBefore('/')
                        DesktopResponse(200, """<img src="https://img.example/page$page.webp" style="display:block">""")
                    }
                },
                getImage = { DesktopBytesResponse(200, validWebp()) },
            )

            val unknownPageCountGallery = gallery().also { it.pages = 0 }
            downloader.download(unknownPageCountGallery, root)

            assertEquals(
                listOf(
                    "https://e-hentai.org/g/42/token/",
                    "https://e-hentai.org/g/42/token/?p=2",
                    "https://e-hentai.org/g/42/token/?p=3",
                ),
                detailRequests,
            )
            assertEquals(2, DesktopDownloadFiles.pageFiles(root).size)
        }
    }

    @Test
    fun unknownPageCountStopsWhenPaginationRepeatsTheSameLinks() = runBlocking {
        withTempDir { root ->
            val detailRequests = mutableListOf<String>()
            val downloader = DesktopGalleryDownloader(
                getPage = { url ->
                    if (url.contains("/g/")) {
                        detailRequests += url
                        DesktopResponse(
                            200,
                            """<a href="https://e-hentai.org/s/0123456789/42-1/"></a>""",
                        )
                    } else {
                        DesktopResponse(200, """<img src="https://img.example/page.webp" style="display:block">""")
                    }
                },
                getImage = { DesktopBytesResponse(200, validWebp()) },
            )

            val unknownPageCountGallery = gallery().also { it.pages = 0 }
            downloader.download(unknownPageCountGallery, root)

            assertEquals(
                listOf(
                    "https://e-hentai.org/g/42/token/",
                    "https://e-hentai.org/g/42/token/?p=2",
                ),
                detailRequests,
            )
            assertEquals(1, DesktopDownloadFiles.pageFiles(root).size)
        }
    }

    @Test
    fun failedImageResponseDoesNotCreatePageFileOrLeaveTemporaryFiles() = runBlocking {
        withTempDir { root ->
            val downloader = DesktopGalleryDownloader(
                getPage = { url ->
                    if (url.contains("/g/")) {
                        DesktopResponse(200, """<a href="https://e-hentai.org/s/0123456789/42-1/"></a>""")
                    } else {
                        DesktopResponse(200, """<img src="https://img.example/page.jpg" style="display:block">""")
                    }
                },
                getImage = { DesktopBytesResponse(503, byteArrayOf()) },
            )

            assertFailsWith<IOException> {
                downloader.download(gallery(), root)
            }
            assertFalse(DesktopDownloadFiles.isPageDownloaded(root, 1, FileSystem.SYSTEM))
            assertEquals(emptyList(), FileSystem.SYSTEM.list(root))
        }
    }

    @Test
    fun successfulHttpResponseWithHtmlBodyIsRejected() = runBlocking {
        withTempDir { root ->
            val downloader = DesktopGalleryDownloader(
                getPage = { url ->
                    if (url.contains("/g/")) {
                        DesktopResponse(200, """<a href="https://e-hentai.org/s/0123456789/42-1/"></a>""")
                    } else {
                        DesktopResponse(200, """<img src="https://img.example/page.jpg" style="display:block">""")
                    }
                },
                getImage = { DesktopBytesResponse(200, "<html>expired session</html>".encodeToByteArray()) },
            )

            assertFailsWith<IOException> { downloader.download(gallery(), root) }
            assertFalse(DesktopDownloadFiles.isPageDownloaded(root, 1, FileSystem.SYSTEM))
            assertEquals(emptyList(), FileSystem.SYSTEM.list(root))
        }
    }

    private fun gallery() = GalleryEntity(
        gid = 42L,
        token = "token",
        title = "download test",
        titleJpn = null,
        thumbKey = null,
        category = 0,
        posted = null,
        uploader = null,
        rating = 0f,
        simpleTags = null,
        pages = 2,
        simpleLanguage = null,
        favoriteSlot = 0,
    )

    private fun validWebp(): ByteArray = byteArrayOf(
        *"RIFF".encodeToByteArray(),
        18,
        0,
        0,
        0,
        *"WEBP".encodeToByteArray(),
        *"VP8L".encodeToByteArray(),
        5,
        0,
        0,
        0,
        0x2F,
        0,
        0,
        0,
        0,
        0,
    )

    private inline fun withTempDir(block: (okio.Path) -> Unit) {
        val root = Files.createTempDirectory("eh_gallery_download").toFile().absolutePath.toPath()
        try {
            block(root)
        } finally {
            root.toFile().deleteRecursively()
        }
    }
}
