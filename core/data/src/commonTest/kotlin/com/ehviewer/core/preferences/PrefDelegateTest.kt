package com.ehviewer.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield

class PrefDelegateTest {

    @Test
    fun equalInitialSnapshotDoesNotClearAnUncommittedSetter() = runBlocking {
        val firstAttempted = CompletableDeferred<Unit>()
        val releaseFirstWrite = CompletableDeferred<Unit>()
        val secondAttempted = CompletableDeferred<Unit>()
        val releaseSecondWrite = CompletableDeferred<Unit>()
        val store = TestDataStore(initialValue = 2) { updateNumber ->
            when (updateNumber) {
                1 -> {
                    firstAttempted.complete(Unit)
                    releaseFirstWrite.await()
                }
                2 -> {
                    secondAttempted.complete(Unit)
                    releaseSecondWrite.await()
                }
            }
        }
        val preferences = TestPreferences(store)
        preferences.snapshot()

        try {
            preferences.value.value = 1
            firstAttempted.awaitSignal()
            preferences.value.value = 2
            assertEquals(2, preferences.value.value)

            releaseFirstWrite.complete(Unit)
            secondAttempted.awaitSignal()
            preferences.awaitSnapshot(1)
            assertEquals(2, preferences.value.value)

            releaseSecondWrite.complete(Unit)
            store.awaitCommits(2)
            assertEquals(2, store.persistedValue)
            assertEquals(2, preferences.value.value)
        } finally {
            releaseFirstWrite.complete(Unit)
            releaseSecondWrite.complete(Unit)
        }
    }

    @Test
    fun externalSnapshotAfterCommitReplacesSetterValue() = runBlocking {
        val store = TestDataStore()
        val preferences = TestPreferences(store)
        preferences.snapshot()

        preferences.value.value = 1
        store.awaitCommits(1)

        store.setExternally(2)
        preferences.awaitValue(2)
    }

    @Test
    fun concurrentSettersPersistTheImmediatelyVisibleValue() = runBlocking {
        val settersPerRound = 1_000
        val commitGates = List(10) { CompletableDeferred<Unit>() }
        val store = TestDataStore { updateNumber ->
            val index = updateNumber - 1
            if (index % settersPerRound == 0) commitGates[index / settersPerRound].await()
        }
        val preferences = TestPreferences(store)
        preferences.snapshot()

        try {
            commitGates.forEachIndexed { round, releaseWrites ->
                val start = CompletableDeferred<Unit>()
                val setters = (1..settersPerRound).map { index ->
                    async(Dispatchers.Default) {
                        start.await()
                        preferences.value.value = round * settersPerRound + index
                    }
                }
                start.complete(Unit)
                withTimeout(10_000) { setters.awaitAll() }

                val visibleValue = preferences.value.value
                releaseWrites.complete(Unit)
                store.awaitCommits((round + 1) * settersPerRound)
                assertEquals(visibleValue, store.persistedValue)
            }
        } finally {
            commitGates.forEach { it.complete(Unit) }
        }
    }

    @Test
    fun failedSetterStopsShadowingThePersistedValue() = runBlocking {
        val attempted = CompletableDeferred<Unit>()
        val releaseFailure = CompletableDeferred<Unit>()
        val failureFinished = CompletableDeferred<Unit>()
        val store = TestDataStore { updateNumber ->
            if (updateNumber == 1) {
                attempted.complete(Unit)
                try {
                    releaseFailure.await()
                    error("write failed")
                } finally {
                    failureFinished.complete(Unit)
                }
            }
        }
        val preferences = TestPreferences(store)
        preferences.snapshot()

        try {
            preferences.value.value = 7
            attempted.awaitSignal()
            assertEquals(7, preferences.value.value)
            releaseFailure.complete(Unit)
            failureFinished.awaitSignal()

            assertEquals(0, store.persistedValue)
            // Storing the default explicitly lets the snapshot acknowledge the failed write without changing the value.
            store.setExternally(0)
            preferences.awaitValue(0)
        } finally {
            releaseFailure.complete(Unit)
        }
    }

    @Test
    fun failedOlderSetterDoesNotClearNewerPendingValue() = runBlocking {
        val firstAttempted = CompletableDeferred<Unit>()
        val releaseFirstFailure = CompletableDeferred<Unit>()
        val secondAttempted = CompletableDeferred<Unit>()
        val releaseSecondWrite = CompletableDeferred<Unit>()
        val store = TestDataStore { updateNumber ->
            when (updateNumber) {
                1 -> {
                    firstAttempted.complete(Unit)
                    releaseFirstFailure.await()
                    error("write failed")
                }
                2 -> {
                    secondAttempted.complete(Unit)
                    releaseSecondWrite.await()
                }
            }
        }
        val preferences = TestPreferences(store)
        preferences.snapshot()

        try {
            preferences.value.value = 1
            firstAttempted.awaitSignal()
            preferences.value.value = 2
            releaseFirstFailure.complete(Unit)
            secondAttempted.awaitSignal()

            assertEquals(2, preferences.value.value)
            releaseSecondWrite.complete(Unit)
            store.awaitCommits(1)
            assertEquals(2, store.persistedValue)
            store.setExternally(3)
            preferences.awaitValue(3)
        } finally {
            releaseFirstFailure.complete(Unit)
            releaseSecondWrite.complete(Unit)
        }
    }

    private suspend fun CompletableDeferred<Unit>.awaitSignal() = withTimeout(5_000) { await() }

    private suspend fun TestPreferences.awaitSnapshot(expected: Int) {
        withTimeout(5_000) { data.first { it[value] == expected } }
    }

    private suspend fun TestPreferences.awaitValue(expected: Int) = withTimeout(5_000) {
        assertEquals(expected, data.first { it[value] == expected }[value])
        while (this@awaitValue.value.value != expected) {
            yield()
        }
    }

    private class TestPreferences(dataStore: DataStore<Preferences>) : DataStorePreferences(dataStore) {
        val value = intPref("value", 0)
    }

    private class TestDataStore(
        initialValue: Int? = null,
        private val beforeUpdate: suspend (Int) -> Unit = {},
    ) : DataStore<Preferences> {
        private val mutex = Mutex()
        private val state = MutableStateFlow(
            initialValue?.let { preferencesOf(intPreferencesKey("value") to it) } ?: emptyPreferences(),
        )
        private val commits = MutableStateFlow(0)
        private var updateNumber = 0

        val persistedValue: Int get() = state.value[intPreferencesKey("value")] ?: 0

        suspend fun awaitCommits(count: Int) {
            withTimeout(10_000) { commits.first { it >= count } }
        }

        fun setExternally(value: Int) {
            state.value = preferencesOf(intPreferencesKey("value") to value)
        }

        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = mutex.withLock {
            beforeUpdate(++updateNumber)
            val updated = transform(state.value)
            state.value = updated
            commits.value++
            updated
        }
    }
}
