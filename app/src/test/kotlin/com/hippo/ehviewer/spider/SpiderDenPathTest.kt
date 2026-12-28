package com.hippo.ehviewer.spider

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import okio.Path.Companion.toPath

class SpiderDenPathTest {
    @Test
    fun resolveDownloadDirname_reusesSafeNameAndFallsBackForUnsafeName() {
        var fallbackCalls = 0
        val fallback = {
            fallbackCalls++
            "123-generated"
        }

        assertEquals("123-existing", resolveDownloadDirname("123-existing", fallback))
        assertEquals(0, fallbackCalls)
        assertEquals("123-generated", resolveDownloadDirname("../outside", fallback))
        assertEquals("123-generated", resolveDownloadDirname("/outside", fallback))
        assertEquals("123-generated", resolveDownloadDirname("nested\\gallery", fallback))
        assertEquals("123-generated", resolveDownloadDirname("C:\\outside", fallback))
        assertEquals(".hidden", resolveDownloadDirname(".hidden") { error("safe names should be reused") })
        assertEquals(4, fallbackCalls)
    }

    @Test
    fun downloadDirPath_rejectsAbsoluteAndNestedPaths() {
        val root = "/downloads".toPath()

        assertEquals(root / "123-safe", downloadDirPath(root, "123-safe"))
        assertNull(downloadDirPath(root, "/outside"))
        assertNull(downloadDirPath(root, "C:\\outside"))
        assertNull(downloadDirPath(root, "\\\\server\\share"))
        assertNull(downloadDirPath(root, "../outside"))
        assertNull(downloadDirPath(root, "."))
        assertNull(downloadDirPath(root, ".."))
        assertNull(downloadDirPath(root, "nested/gallery"))
        assertNull(downloadDirPath(root, "nested\\gallery"))
    }
}
