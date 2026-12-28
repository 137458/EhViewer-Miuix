package com.hippo.ehviewer.image

import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import okio.Path

sealed interface ImageSource : AutoCloseable

interface PathSource : ImageSource {
    val source: Path
    val type: String
}

interface ByteBufferSource : ImageSource {
    val source: ByteBuffer
}

inline fun byteBufferSource(buffer: ByteBuffer, crossinline release: () -> Unit): ByteBufferSource = object : ByteBufferSource {
    private val released = AtomicBoolean(false)

    override val source = buffer

    override fun close() {
        if (released.compareAndSet(false, true)) release()
    }
}
