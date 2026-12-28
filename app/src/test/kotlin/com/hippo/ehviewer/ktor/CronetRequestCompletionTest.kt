package com.hippo.ehviewer.ktor

import io.ktor.client.network.sockets.ConnectTimeoutException as KtorConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(InternalCoroutinesApi::class)
class CronetRequestCompletionTest {
    @Test
    fun responseCompletionIgnoresLaterCancellationAndFailure() = runBlocking {
        lateinit var completion: CronetRequestCompletion<Int>
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            suspendCancellableCoroutine<Int> { continuation ->
                completion = CronetRequestCompletion(continuation)
            }
        }

        assertTrue(completion.resume(42))
        assertFalse(completion.resume(43))
        assertFalse(completion.onCanceled())
        assertFalse(completion.fail(IllegalStateException("late failure")))

        assertEquals(42, pending.await())
    }

    @Test
    fun cronetCancellationCompletesPendingContinuationOnlyOnce() = runBlocking {
        lateinit var completion: CronetRequestCompletion<Int>
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            suspendCancellableCoroutine<Int> { continuation ->
                completion = CronetRequestCompletion(continuation)
            }
        }

        try {
            assertTrue(completion.onCanceled())
            assertFalse(completion.onCanceled())
            assertFalse(completion.fail(IllegalStateException("late failure")))

            val result = withTimeoutOrNull(250) { runCatching { pending.await() } }
            assertNotNull(result, "Cronet cancellation left the continuation pending")
            val cancellation = assertIs<CancellationException>(result.exceptionOrNull())
            assertEquals(CronetRequestCompletion.CANCELLED_MESSAGE, cancellation.message)
        } finally {
            pending.cancel()
        }
    }

    @Test
    fun failureWinsOverLaterCancellationAndFailureCallbacks() = runBlocking {
        supervisorScope {
            lateinit var completion: CronetRequestCompletion<Int>
            val pending = async(start = CoroutineStart.UNDISPATCHED) {
                suspendCancellableCoroutine<Int> { continuation ->
                    completion = CronetRequestCompletion(continuation)
                }
            }
            val failure = IllegalStateException("network failed")

            assertTrue(completion.onFailed(failure))
            assertFalse(completion.onCanceled())
            assertFalse(completion.onFailed(IllegalStateException("duplicate failure")))

            val closed = completion.chunks.tryReceive()
            assertTrue(closed.isClosed)
            assertSame(failure, closed.exceptionOrNull())
            pending.join()
            val observed = assertFailsWith<IllegalStateException> { pending.await() }
            assertEquals(failure.message, observed.message)
        }
    }

    @Test
    fun watchdogReportsConnectionTimeoutWhenResponseHasNotStarted() = runBlocking {
        supervisorScope {
            lateinit var completion: CronetRequestCompletion<Int>
            val pending = async(start = CoroutineStart.UNDISPATCHED) {
                suspendCancellableCoroutine<Int> { continuation ->
                    completion = CronetRequestCompletion(continuation)
                }
            }

            withTimeout(2_000) {
                completion.watchTimeout("https://example.test", connectTimeout = 10, socketTimeout = null) {
                    completion.onCanceled()
                }
                val timeout = assertFailsWith<KtorConnectTimeoutException> { pending.await() }
                assertContains(timeout.message.orEmpty(), "https://example.test")
                assertFalse(completion.onFailed(IllegalStateException("late network failure")))
                assertSame(timeout, assertFailsWith<KtorConnectTimeoutException> { pending.await() })
            }
        }
    }

    @Test
    fun watchdogReportsSocketTimeoutToResponseBodyAfterHeaders() = runBlocking {
        supervisorScope {
            lateinit var completion: CronetRequestCompletion<Int>
            val pending = async(start = CoroutineStart.UNDISPATCHED) {
                suspendCancellableCoroutine<Int> { continuation ->
                    completion = CronetRequestCompletion(continuation)
                }
            }
            assertTrue(completion.onResponseStarted())
            assertTrue(completion.resume(200))

            withTimeout(2_000) {
                completion.watchTimeout("https://example.test", connectTimeout = 2, socketTimeout = 20) {}
                val timeout = assertFailsWith<SocketTimeoutException> { completion.chunks.receive() }
                assertEquals("Socket timeout after 20 ms", timeout.message)
                assertFalse(completion.onSucceeded())
                assertFalse(completion.onFailed(IllegalStateException("late network failure")))
                assertFalse(completion.onCanceled())
                assertSame(timeout, assertFailsWith<SocketTimeoutException> { completion.chunks.receive() })
                assertEquals(200, pending.await())
            }
        }
    }

    @Test
    fun cronetCancellationDoesNotReplaceCallerCancellation() = runBlocking {
        lateinit var completion: CronetRequestCompletion<Int>
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            suspendCancellableCoroutine<Int> { continuation ->
                completion = CronetRequestCompletion(continuation)
            }
        }
        val callerCancellation = CancellationException("caller cancelled")

        pending.cancel(callerCancellation)
        assertFalse(completion.cancel(callerCancellation))
        assertFalse(completion.onCanceled())
        assertFalse(completion.fail(IllegalStateException("late failure")))

        pending.join()
        assertSame(callerCancellation, pending.getCompletionExceptionOrNull())
        val observed = assertFailsWith<CancellationException> { pending.await() }
        assertEquals(callerCancellation.message, observed.message)
    }
}
