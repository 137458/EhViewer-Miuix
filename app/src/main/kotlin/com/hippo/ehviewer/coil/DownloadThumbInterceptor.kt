package com.hippo.ehviewer.coil

import coil3.Extras
import coil3.getExtra
import coil3.intercept.Interceptor
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.SuccessResult
import com.ehviewer.core.database.model.DownloadInfo
import com.ehviewer.core.files.delete
import com.ehviewer.core.files.isDirectory
import com.ehviewer.core.files.isFile
import com.ehviewer.core.files.sendTo
import com.ehviewer.core.files.toUri
import com.hippo.ehviewer.EhApplication.Companion.thumbCache
import com.hippo.ehviewer.EhDB
import com.hippo.ehviewer.client.getThumbKey
import com.hippo.ehviewer.download.downloadDir

private val downloadInfoKey = Extras.Key<DownloadInfo?>(default = null)

fun ImageRequest.Builder.downloadInfo(info: DownloadInfo) = apply {
    extras[downloadInfoKey] = info
}

val ImageRequest.downloadInfo: DownloadInfo?
    get() = getExtra(downloadInfoKey)

private val safeThumbExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "avif")

internal fun thumbFileName(thumbKey: String): String? {
    val extension = thumbKey.substringAfterLast('.', "").lowercase()
    return extension.takeIf { it in safeThumbExtensions }?.let { "thumb.$it" }
}

object DownloadThumbInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val info = chain.request.downloadInfo
        if (info == null) return chain.proceed()
        val dir = info.downloadDir ?: return chain.proceed()
        val thumbKey = getThumbKey(chain.request.data as String)
        if (info.thumbKey != thumbKey) {
            info.thumbKey = thumbKey
            EhDB.putGalleryInfo(info.galleryInfo)
        }
        val thumbName = thumbFileName(thumbKey) ?: return chain.proceed()
        val thumb = dir / thumbName
        val v1Thumb = dir / "thumb.jpg"
        if (thumb.isFile) {
            val new = chain.request.newBuilder().data(thumb.toUri()).build()
            val result = chain.withRequest(new).proceed()
            if (result is SuccessResult) {
                if (thumb != v1Thumb) v1Thumb.delete()
                return result
            }
        }
        val result = chain.proceed()
        if (result is SuccessResult && dir.isDirectory) {
            // Accessing the recreated file immediately after deleting it throws
            // FileNotFoundException, so we just overwrite the existing file.
            val key = requireNotNull(chain.request.memoryCacheKey)
            thumbCache.read(key) {
                data sendTo thumb
            }
            if (thumb != v1Thumb) v1Thumb.delete()
        }
        return result
    }
}
