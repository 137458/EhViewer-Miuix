package com.hippo.ehviewer

import com.ehviewer.core.database.model.DownloadDirname
import com.ehviewer.core.database.model.DownloadEntity
import com.ehviewer.core.database.model.DownloadInfo
import com.ehviewer.core.database.model.GalleryEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EhDBDownloadDirnameTest {
    @Test
    fun importDownloadDirnames_filtersUnsafePathsAndPreservesSafeEntries() {
        val rows = listOf(
            DownloadDirname(1, "123-safe"),
            DownloadDirname(2, "../outside"),
            DownloadDirname(3, "/outside"),
            DownloadDirname(4, "nested/gallery"),
            DownloadDirname(5, "nested\\gallery"),
            DownloadDirname(6, ".hidden"),
            DownloadDirname(7, "C:\\outside"),
            DownloadDirname(8, "\\\\server\\share"),
        )

        assertEquals(
            listOf(rows[0], rows[5]),
            safeDownloadDirnamesForImport(rows),
        )
    }

    @Test
    fun normalizeDownloadInfosForImport_usesSafeDirectoryMapping() {
        val rows = listOf(
            DownloadDirname(1, "../outside"),
            DownloadDirname(2, "safe-gallery"),
        )
        val infos = listOf(
            downloadInfo(1, "../outside"),
            downloadInfo(2, "safe-gallery"),
        )

        val normalized = normalizeDownloadInfosForImport(
            infos,
            safeDownloadDirnamesForImport(rows).associate { it.gid to it.dirname },
        )

        assertNull(normalized[0].dirname)
        assertEquals("safe-gallery", normalized[1].dirname)
    }

    private fun downloadInfo(gid: Long, dirname: String): DownloadInfo {
        val gallery = GalleryEntity(
            gid = gid,
            token = "token-$gid",
            title = "title-$gid",
            titleJpn = null,
            thumbKey = null,
            category = 0,
            posted = null,
            uploader = null,
            rating = 0f,
            simpleTags = null,
            pages = 1,
            simpleLanguage = null,
            favoriteSlot = -1,
        )
        return DownloadInfo(gallery, dirname, downloadInfo = DownloadEntity(gid = gid))
    }
}
