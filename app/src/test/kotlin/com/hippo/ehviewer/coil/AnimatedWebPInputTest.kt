package com.hippo.ehviewer.coil

import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnimatedWebPInputTest {

    @Test
    fun `decoder source copy owns bytes independently`() {
        val bytes = byteArrayOf(1, 3, 5, 7)
        val source = ByteBuffer.allocateDirect(bytes.size)
        source.put(bytes)
        source.flip()

        val input = source.copyDirectBufferRemaining()
        source.put(0, 9)

        assertTrue(input.isDirect)
        assertContentEquals(bytes, ByteArray(input.capacity()).also { input.get(it) })
    }

    @Test
    fun `decoder source copy uses remaining slice without moving source cursor`() {
        val backing = ByteBuffer.allocateDirect(5)
        backing.put(byteArrayOf(10, 20, 30, 40, 50))
        backing.flip()
        backing.position(1)
        backing.limit(4)
        val source = backing.slice().asReadOnlyBuffer()
        source.position(1)
        source.limit(2)

        val input = source.copyDirectBufferRemaining()

        assertEquals(1, source.position())
        assertEquals(2, source.limit())
        assertEquals(1, input.capacity())
        assertEquals(1, input.remaining())
        assertContentEquals(byteArrayOf(30), ByteArray(input.capacity()).also { input.get(it) })
    }

    @Test
    fun `decoder source copy makes heap input direct`() {
        val source = ByteBuffer.wrap(byteArrayOf(4, 8, 12))

        val input = source.copyDirectBufferRemaining()

        assertTrue(input.isDirect)
        assertEquals(source.capacity(), input.capacity())
        assertContentEquals(byteArrayOf(4, 8, 12), ByteArray(input.capacity()).also { input.get(it) })
    }
}
