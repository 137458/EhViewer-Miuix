package com.hippo.ehviewer.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class PageActionsTest {
    @Test
    fun mediaStoreImageRelativePathUsesPicturesDirectory() {
        assertEquals("Pictures/EhViewer", mediaStoreImageRelativePath("Pictures", "EhViewer"))
    }
}
