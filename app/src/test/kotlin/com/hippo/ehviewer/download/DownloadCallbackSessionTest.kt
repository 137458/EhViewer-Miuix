package com.hippo.ehviewer.download

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DownloadCallbackSessionTest {

    @Test
    fun callbackFromEarlierRunOfSameGalleryCannotFinishCurrentDownload() {
        val previousSession = Session(gid = 42L)
        val currentSession = Session(gid = 42L)
        var activeSession: Session? = currentSession
        var currentState = DownloadState.DOWNLOADING
        var callbackCount = 0

        val staleCallbackAccepted = runIfCurrentDownloadSession(activeSession, previousSession) {
            activeSession = null
            currentState = DownloadState.FINISHED
            callbackCount++
        }

        assertFalse(staleCallbackAccepted)
        assertSame(currentSession, activeSession)
        assertEquals(DownloadState.DOWNLOADING, currentState)
        assertEquals(0, callbackCount)

        val currentCallbackAccepted = runIfCurrentDownloadSession(activeSession, currentSession) {
            activeSession = null
            currentState = DownloadState.FINISHED
            callbackCount++
        }

        assertTrue(currentCallbackAccepted)
        assertEquals(DownloadState.FINISHED, currentState)
        assertEquals(1, callbackCount)
    }

    @Test
    fun callbackAfterCurrentSessionWasClearedDoesNotChangeDownloadState() {
        val callbackSession = Session(gid = 73L)
        var currentState = DownloadState.CANCELLED
        var callbackCount = 0

        val callbackAccepted = runIfCurrentDownloadSession(null, callbackSession) {
            currentState = DownloadState.FINISHED
            callbackCount++
        }

        assertFalse(callbackAccepted)
        assertEquals(DownloadState.CANCELLED, currentState)
        assertEquals(0, callbackCount)
    }

    private data class Session(val gid: Long)

    private enum class DownloadState {
        DOWNLOADING,
        FINISHED,
        CANCELLED,
    }
}
