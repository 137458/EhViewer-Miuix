package com.hippo.ehviewer.coil

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DownloadThumbInterceptorTest {

    @Test
    fun thumbFileName_acceptsKnownImageExtensions() {
        assertEquals("thumb.jpg", thumbFileName("gallery/cover.jpg"))
        assertEquals("thumb.webp", thumbFileName("gallery/cover.webp"))
        assertEquals("thumb.jpg", thumbFileName("gallery/cover.JPG"))
    }

    @Test
    fun thumbFileName_rejectsPathSyntaxInExtension() {
        assertNull(thumbFileName("x.jpg/../../../outside"))
        assertNull(thumbFileName("x.jpg\\..\\outside"))
        assertNull(thumbFileName("x.jpg/.."))
        assertNull(thumbFileName("x.jpg..."))
        assertNull(thumbFileName("x."))
        assertNull(thumbFileName("x.bmp"))
    }
}
