package com.hippo.ehviewer.coil

import java.nio.ByteBuffer
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin

internal fun ByteBuffer.copyDirectBufferRemaining(): ByteBuffer {
    val remaining = duplicate()
    return ByteBuffer.allocateDirect(remaining.remaining()).apply {
        put(remaining)
        flip()
    }
}

internal suspend fun releaseWebPResourcesAfterDecode(
    decodeJob: Job,
    destroyDecoder: () -> Unit,
) {
    decodeJob.cancelAndJoin()
    destroyDecoder()
}
