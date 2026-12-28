package com.hippo.ehviewer.coil

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

class AnimatedWebPDrawableTest {

    @Test
    fun `source is released after decode job and native decoder stop`() = runBlocking {
        val finishDecode = CompletableDeferred<Unit>()
        val decodeJob = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                withContext(NonCancellable) { finishDecode.await() }
            }
        }
        val events = mutableListOf<String>()

        val cleanup = launch(start = CoroutineStart.UNDISPATCHED) {
            releaseWebPResourcesAfterDecode(
                decodeJob = decodeJob,
                destroyDecoder = { events += "decoder" },
            )
        }
        yield()
        val eventsWhileDecodeIsStopping = events.toList()
        finishDecode.complete(Unit)
        cleanup.join()

        assertEquals(emptyList(), eventsWhileDecodeIsStopping)
        assertEquals(listOf("decoder"), events)
    }
}
