package com.hippo.ehviewer.image

import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageSourceTest {

    @Test
    fun `closing a byte buffer source releases its buffer once`() {
        val releases = AtomicInteger()
        val source = byteBufferSource(ByteBuffer.allocateDirect(1)) { releases.incrementAndGet() }

        source.close()
        source.close()

        assertEquals(1, releases.get())
    }
}
