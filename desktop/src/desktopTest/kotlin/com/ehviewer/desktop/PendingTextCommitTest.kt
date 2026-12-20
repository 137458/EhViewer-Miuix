package com.ehviewer.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

class PendingTextCommitTest {
    @Test
    fun flushCommitsTheLatestValueBeforeTheDebounceCompletes() {
        val committedValues = mutableListOf<String>()
        val pending = PendingTextCommit("old") { committedValues += it }

        pending.update("latest")
        pending.flush()

        assertEquals(listOf("latest"), committedValues)
    }

    @Test
    fun flushDoesNotCommitAnUnchangedOrAlreadyCommittedValue() {
        val committedValues = mutableListOf<String>()
        val pending = PendingTextCommit("same") { committedValues += it }

        pending.flush()
        pending.update("changed")
        pending.flush()
        pending.flush()

        assertEquals(listOf("changed"), committedValues)
    }

    @Test
    fun flushCommitsAnEmptyValue() {
        val committedValues = mutableListOf<String>()
        val pending = PendingTextCommit("configured") { committedValues += it }

        pending.update("")
        pending.flush()

        assertEquals(listOf(""), committedValues)
    }
}
