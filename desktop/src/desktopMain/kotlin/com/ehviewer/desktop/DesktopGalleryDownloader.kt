package com.ehviewer.desktop

import com.ehviewer.core.database.client.GalleryDetailPageLinksParser
import com.ehviewer.core.database.client.GalleryPageParser
import com.ehviewer.core.model.BaseGalleryInfo
import java.io.IOException
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path

internal data class DesktopDownloadProgress(
    val finished: Int,
    val total: Int,
)

internal class DesktopGalleryDownloader(
    private val getPage: suspend (String) -> DesktopResponse = { desktopGet(it) },
    private val getImage: suspend (String) -> DesktopBytesResponse = { desktopGetBytes(it) },
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) {
    suspend fun download(
        gallery: BaseGalleryInfo,
        directory: Path,
        onProgress: suspend (DesktopDownloadProgress) -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        fileSystem.createDirectories(directory)
        DesktopDownloadFiles.removeTemporaryFiles(directory, fileSystem)
        val links = loadPageLinks(gallery)
        var finished = links.count { DesktopDownloadFiles.isPageDownloaded(directory, it.page, fileSystem) }
        onProgress(DesktopDownloadProgress(finished, links.size))

        for (link in links) {
            currentCoroutineContext().ensureActive()
            if (DesktopDownloadFiles.isPageDownloaded(directory, link.page, fileSystem)) continue

            val page = getPage(link.pageUrl).requireSuccess("image page ${link.page}")
            val imageUrl = GalleryPageParser.parse(page.body)?.imageUrl
                ?: throw IOException("No image URL found for page ${link.page}")
            if (!isSafeImageUrl(imageUrl)) throw IOException("Invalid image URL for page ${link.page}")

            val image = getImage(imageUrl)
            if (image.status !in 200..299) throw IOException("Image request failed with HTTP ${image.status}")
            DesktopDownloadFiles.savePageBytes(image.bytes, directory, link.page, imageUrl, fileSystem)
            finished += 1
            onProgress(DesktopDownloadProgress(finished, links.size))
        }
    }

    private suspend fun loadPageLinks(gallery: BaseGalleryInfo): List<GalleryDetailPageLinksParser.PageLink> {
        val expected = gallery.pages.coerceAtLeast(0)
        val collected = linkedMapOf<Int, GalleryDetailPageLinksParser.PageLink>()
        // A stale/partial gallery row may not carry its page count. In that case
        // keep walking detail pages until the site returns no links, bounded by
        // the same safety limit used for galleries with known counts.
        val maxDetailPages = MAX_DETAIL_PAGE_REQUESTS

        for (detailPage in 1..maxDetailPages) {
            currentCoroutineContext().ensureActive()
            val url = if (detailPage == 1) {
                galleryWebUrl(gallery.gid, gallery.token)
            } else {
                galleryWebUrl(gallery.gid, gallery.token) + "?p=$detailPage"
            }
            val response = getPage(url).requireSuccess("gallery detail page $detailPage")
            val links = GalleryDetailPageLinksParser.parse(response.body, expectedGid = gallery.gid)
            if (links.isEmpty()) break
            val previousSize = collected.size
            links.forEach { collected.putIfAbsent(it.page, it) }
            if (expected > 0 && collected.size >= expected) break
            // Some mirrors ignore the pagination query and return the same
            // detail page forever. Once an unknown-count gallery stops
            // yielding new page numbers, treat that as the end rather than
            // spending the whole safety budget on duplicate requests.
            if (expected == 0 && collected.size == previousSize) break
        }

        if (collected.isEmpty()) throw IOException("No image pages found for gallery ${gallery.gid}")
        if (expected > 0 && collected.size < expected) {
            throw IOException("Only found ${collected.size} of $expected image pages")
        }
        return collected.values.sortedBy { it.page }.take(expected.takeIf { it > 0 } ?: Int.MAX_VALUE)
    }

    private fun DesktopResponse.requireSuccess(description: String): DesktopResponse {
        if (status !in 200..299) throw IOException("Failed to load $description: HTTP $status")
        return this
    }

    private fun isSafeImageUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme?.lowercase() in setOf("http", "https") &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null
    }.getOrDefault(false)

    private companion object {
        const val MAX_DETAIL_PAGE_REQUESTS = 100
    }
}
