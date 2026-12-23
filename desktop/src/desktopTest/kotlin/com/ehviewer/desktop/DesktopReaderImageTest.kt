package com.ehviewer.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DesktopReaderImageTest {
    @Test
    fun requiresNonBlankImageUrl() {
        assertEquals("https://img.example/page.jpg", requireReaderImageUrl("  https://img.example/page.jpg  "))
    }

    @Test
    fun missingImageUrlBecomesARecoverableFailure() {
        assertFailsWith<java.io.IOException> { requireReaderImageUrl(null) }
        assertFailsWith<java.io.IOException> { requireReaderImageUrl("  ") }
    }
}
