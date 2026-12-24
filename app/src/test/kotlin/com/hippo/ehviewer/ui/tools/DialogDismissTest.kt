package com.hippo.ehviewer.ui.tools

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking

class DialogDismissTest {
    @Test
    fun ignoreDialogDismissAllowsSubsequentStartupStepsToContinue() = runBlocking {
        val steps = mutableListOf<String>()

        ignoreDialogDismiss {
            steps += "before-dismiss"
            throw DialogDismissedException()
        }
        steps += "after-dismiss"

        assertEquals(listOf("before-dismiss", "after-dismiss"), steps)
    }

    @Test
    fun ignoreDialogDismissStillPropagatesScopeCancellation() = runBlocking {
        assertFailsWith<CancellationException> {
            ignoreDialogDismiss {
                throw CancellationException("activity destroyed")
            }
        }
        Unit
    }

    @Test
    fun ignoreDialogDismissRunsCompletionBodyWhenConfirmed() = runBlocking {
        var confirmed = false

        ignoreDialogDismiss {
            confirmed = true
        }

        assertEquals(true, confirmed)
    }
}
