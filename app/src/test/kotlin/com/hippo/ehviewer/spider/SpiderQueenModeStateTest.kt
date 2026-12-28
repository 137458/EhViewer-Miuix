package com.hippo.ehviewer.spider

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

class SpiderQueenModeStateTest {

    @Test
    fun `entering download mode resets all failed notification state`() {
        val state = SpiderModeState()
        assertTrue(state.markAllFailedNotified())

        state.enterDownloadMode {}
        assertTrue(state.isDownloadMode)
        assertTrue(state.markAllFailedNotified())
    }

    @Test
    fun `scroll preload cannot cancel batch jobs while entering download mode`() = runBlocking<Unit> {
        val state = SpiderModeState()
        val batchPage = 2
        val batchJob = AtomicReference<Job?>(null)
        val scheduleEntered = CountDownLatch(1)
        val finishSchedule = CountDownLatch(1)

        val enter = async(Dispatchers.Default) {
            state.enterDownloadMode {
                state.preloadPages(listOf(batchPage), batchPage..batchPage, { false }, allowDownloadMode = true) {
                    Job().also(batchJob::set)
                }
                scheduleEntered.countDown()
                check(finishSchedule.await(5, TimeUnit.SECONDS))
            }
        }
        assertTrue(withContext(Dispatchers.IO) { scheduleEntered.await(5, TimeUnit.SECONDS) })

        val scrollSubmitted = CountDownLatch(1)
        val scroll = async(Dispatchers.Default) {
            scrollSubmitted.countDown()
            state.preloadPages(emptyList(), batchPage + 1..batchPage + 1, { false }) {
                error("Empty scroll preloads do not launch workers")
            }
        }
        try {
            assertTrue(withContext(Dispatchers.IO) { scrollSubmitted.await(5, TimeUnit.SECONDS) })
            val scrollReturnedWhileBatchScheduleWasBlocked = withTimeoutOrNull(500) {
                scroll.await()
                true
            } ?: false

            finishSchedule.countDown()
            withTimeout(5_000) {
                enter.await()
                scroll.await()
            }

            assertTrue(scrollReturnedWhileBatchScheduleWasBlocked)
            assertTrue(requireNotNull(batchJob.get()).isActive)
            assertTrue(state.isDownloadMode)
        } finally {
            finishSchedule.countDown()
            batchJob.get()?.cancel()
        }
    }

    @Test
    fun `mode lock is released before scheduling callback runs`() = runBlocking<Unit> {
        val state = SpiderModeState()
        val callbackEntered = CountDownLatch(1)
        val allowWorker = CountDownLatch(1)
        val workerFinished = CountDownLatch(1)

        val worker = async(Dispatchers.Default) {
            check(allowWorker.await(5, TimeUnit.SECONDS))
            state.markAllFailedNotified()
            workerFinished.countDown()
        }
        val enter = async(Dispatchers.Default) {
            state.enterDownloadMode {
                callbackEntered.countDown()
                allowWorker.countDown()
                check(workerFinished.await(5, TimeUnit.SECONDS))
            }
        }

        assertTrue(withContext(Dispatchers.IO) { callbackEntered.await(5, TimeUnit.SECONDS) })
        withTimeout(5_000) {
            enter.await()
            worker.await()
        }
        assertTrue(state.isDownloadMode)
    }

    @Test
    fun `leaving download mode re-enables page workers and resets failure state`() = runBlocking {
        val state = SpiderModeState()
        state.enterDownloadMode {}
        assertTrue(state.markAllFailedNotified())

        state.exitDownloadMode()
        assertFalse(state.isDownloadMode)
        assertTrue(state.markAllFailedNotified())
    }

    @Test
    fun `reader can use a completed page while the download continues`() = runBlocking<Unit> {
        val state = SpiderModeState()
        val page = 4
        val finishPage = CompletableDeferred<Unit>()
        var ready = false
        state.enterDownloadMode {
            state.preloadPages(listOf(page), page..page, { ready }, allowDownloadMode = true) {
                launch(start = CoroutineStart.UNDISPATCHED) {
                    finishPage.await()
                    ready = true
                }
            }
        }

        val read = async(start = CoroutineStart.UNDISPATCHED) {
            state.awaitPageReady(page, force = false, orgImg = false, isPageReady = { ready }) {
                error("Reader must reuse the batch worker")
            }
        }
        finishPage.complete(Unit)
        assertTrue(withTimeout(5_000) { read.await() })
        assertTrue(state.isDownloadMode)
    }

    @Test
    fun `reader does not start a worker for an unqueued page during download mode`() = runBlocking<Unit> {
        val state = SpiderModeState()
        state.enterDownloadMode {}
        var workerStarted = false

        assertFalse(
            state.awaitPageReady(9, force = false, orgImg = false, isPageReady = { false }) {
                workerStarted = true
                error("Reader worker must not start during batch download")
            },
        )
        assertFalse(workerStarted)
        assertTrue(state.isDownloadMode)
    }

    @Test
    fun `reader retries a failed queued page after download mode exits`() = runBlocking<Unit> {
        val state = SpiderModeState()
        val page = 11
        var ready = false
        var attempts = 0

        state.enterDownloadMode {
            state.preloadPages(
                listOf(page),
                page..page,
                { ready },
                allowDownloadMode = true,
            ) {
                launch(start = CoroutineStart.UNDISPATCHED) {
                    attempts++
                }
            }
        }

        val read = async(start = CoroutineStart.UNDISPATCHED) {
            state.awaitPageReady(page, force = false, orgImg = false, isPageReady = { ready }) {
                attempts++
                launch(start = CoroutineStart.UNDISPATCHED) { ready = true }
            }
        }

        assertFalse(read.isCompleted)
        state.exitDownloadMode()

        assertTrue(withTimeout(5_000) { read.await() })
        assertEquals(2, attempts)
    }

    @Test
    fun `reader retries the interrupted page after the batch worker finishes cancellation`() = runBlocking<Unit> {
        val state = SpiderModeState()
        val page = 7
        val cleanupStarted = CompletableDeferred<Unit>()
        val finishCleanup = CompletableDeferred<Unit>()
        val readModePublishing = CompletableDeferred<Unit>()
        val finishReadModePublishing = CompletableDeferred<Unit>()
        var ready = false
        val pageAttempts = mutableListOf<Int>()

        state.enterDownloadMode {
            state.preloadPages(listOf(page), page..page, { ready }, allowDownloadMode = true) {
                launch(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        awaitCancellation()
                    } finally {
                        withContext(NonCancellable) {
                            cleanupStarted.complete(Unit)
                            finishCleanup.await()
                        }
                    }
                }
            }
        }

        fun requestPage() = async(start = CoroutineStart.UNDISPATCHED) {
            state.awaitPageReady(page, force = false, orgImg = false, isPageReady = { ready }) {
                pageAttempts += page
                launch(start = CoroutineStart.UNDISPATCHED) { ready = true }
            }
        }

        val beforeExit = requestPage()
        val exit = async(start = CoroutineStart.UNDISPATCHED) {
            state.exitDownloadMode {
                assertTrue(state.isDownloadMode)
                readModePublishing.complete(Unit)
                finishReadModePublishing.await()
            }
        }
        try {
            withTimeout(5_000) { cleanupStarted.await() }
            val duringExit = requestPage()
            assertTrue(state.isDownloadMode)
            assertEquals(emptyList(), pageAttempts)
            finishCleanup.complete(Unit)
            withTimeout(5_000) { readModePublishing.await() }
            assertFalse(beforeExit.isCompleted)
            assertFalse(duringExit.isCompleted)
            assertEquals(emptyList(), pageAttempts)
            finishReadModePublishing.complete(Unit)

            withTimeout(5_000) {
                assertTrue(beforeExit.await(), "Request made before the exit lost the page")
                assertTrue(duringExit.await(), "Request made during the exit lost the page")
                exit.await()
            }
            assertEquals(listOf(page), pageAttempts)
        } finally {
            finishCleanup.complete(Unit)
            finishReadModePublishing.complete(Unit)
        }
    }

    @Test
    fun `a reader worker cancelled by scrolling is not restarted`() = runBlocking<Unit> {
        val state = SpiderModeState()
        val page = 3
        var attempts = 0
        val read = async(start = CoroutineStart.UNDISPATCHED) {
            state.awaitPageReady(page, force = false, orgImg = false, isPageReady = { false }) {
                attempts++
                launch(start = CoroutineStart.UNDISPATCHED) { awaitCancellation() }
            }
        }

        state.preloadPages(emptyList(), page + 1..page + 2, { false }) { error("No preloads requested") }

        assertFalse(withTimeout(5_000) { read.await() })
        assertEquals(1, attempts)
    }
}
