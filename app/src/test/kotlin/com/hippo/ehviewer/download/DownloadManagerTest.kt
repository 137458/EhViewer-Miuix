package com.hippo.ehviewer.download

import com.ehviewer.core.database.model.DownloadEntity
import com.ehviewer.core.database.model.DownloadInfo
import com.ehviewer.core.database.model.DownloadLabel
import com.ehviewer.core.database.model.GalleryEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DownloadManagerTest {

    @Test
    fun removeLabelAndShiftPositions_whenLabelNotFound_returnsNullAndDoesNotThrow() {
        val list = mutableListOf(
            DownloadLabel("A", 0),
            DownloadLabel("B", 1),
        )

        val (removed, shifted) = removeLabelAndShiftPositions(list, "NonExistent")

        assertNull(removed)
        assertEquals(0, shifted.size)
        assertEquals(2, list.size)
        assertEquals(0, list[0].position)
        assertEquals(1, list[1].position)
    }

    @Test
    fun removeLabelAndShiftPositions_whenLabelFound_removesAndDecrementsSubsequentPositions() {
        val list = mutableListOf(
            DownloadLabel("A", 0),
            DownloadLabel("B", 1),
            DownloadLabel("C", 2),
            DownloadLabel("D", 3),
        )

        val (removed, shifted) = removeLabelAndShiftPositions(list, "B")

        assertEquals("B", removed?.label)
        assertEquals(2, shifted.size)
        assertEquals("C", shifted[0].label)
        assertEquals(1, shifted[0].position)
        assertEquals("D", shifted[1].label)
        assertEquals(2, shifted[1].position)

        assertEquals(3, list.size)
        assertEquals("A", list[0].label)
        assertEquals(0, list[0].position)
        assertEquals("C", list[1].label)
        assertEquals(1, list[1].position)
        assertEquals("D", list[2].label)
        assertEquals(2, list[2].position)
    }

    @Test
    fun isSafeDownloadDirname_rejectsPathsEscapingDownloadDir() {
        assertTrue(isSafeDownloadDirname("123456-abcd"))
        assertTrue(isSafeDownloadDirname(".hidden"))
        assertFalse(isSafeDownloadDirname(null))
        assertFalse(isSafeDownloadDirname(""))
        assertFalse(isSafeDownloadDirname(".."))
        assertFalse(isSafeDownloadDirname("."))
        assertFalse(isSafeDownloadDirname("../other"))
        assertFalse(isSafeDownloadDirname("/outside"))
        assertFalse(isSafeDownloadDirname("C:/outside"))
        assertFalse(isSafeDownloadDirname("C:\\outside"))
        assertFalse(isSafeDownloadDirname("\\\\server\\share"))
        assertFalse(isSafeDownloadDirname("a/b"))
        assertFalse(isSafeDownloadDirname("a\\b"))
    }

    @Test
    fun downloadDir_returnsNullForUnsafeCachedDirnames() {
        val gallery = GalleryEntity(
            gid = 7,
            token = "token",
            title = "title",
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

        for (dirname in listOf("../outside", "/outside", "C:\\outside", "nested/gallery")) {
            val info = DownloadInfo(gallery, dirname, downloadInfo = DownloadEntity(gid = gallery.gid))
            assertNull(info.downloadDir, dirname)
        }
    }
}
