package com.example.fieldbook.feature.visits.data.sync

import com.example.fieldbook.feature.visits.data.remote.FakeVisitApi
import com.example.fieldbook.feature.visits.data.repository.VisitRepositoryImpl
import com.example.fieldbook.feature.visits.domain.model.Outcome
import com.example.fieldbook.feature.visits.domain.model.SyncStatus
import com.example.fieldbook.feature.visits.domain.model.Visit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SyncEngineTest {

    private val dao = FakeVisitDao()
    private val api = ControllableApi()

    private fun TestScope.engine(api: ControllableApi = this@SyncEngineTest.api) = SyncEngine(
        dao = dao,
        api = api,
        clock = virtualClock(),
        scope = backgroundScope,
        jitter = { Duration.ZERO },
    )

    @Test
    fun savedVisitStartsPendingAndBecomesSyncedAfterAPass() = runTest {
        val engine = engine()
        val repository = VisitRepositoryImpl(dao, engine, FakeVisitApi(), virtualClock())

        repository.logVisit("Corner Shop", Outcome.ORDER_PLACED, "")
        val saved = dao.observeBetween(0, Long.MAX_VALUE).first().single()
        assertEquals(SyncStatus.PENDING, saved.syncStatus)

        runBackgroundWork() // lets the sync triggered by the save run
        val synced = dao.get(saved.id)
        assertEquals(SyncStatus.SYNCED, synced.syncStatus)
        assertNotNull(synced.syncedAt)
        assertEquals(setOf(saved.id), api.stored)
    }

    @Test
    fun failureIsRecordedAndRetriedAfterBackoff() = runTest {
        val engine = engine()
        dao.insert(pendingVisit("a"))
        api.failuresBeforeStore = 1

        engine.runPass()
        val failed = dao.get("a")
        assertEquals(SyncStatus.FAILED, failed.syncStatus)
        assertEquals(1, failed.attempts)
        assertEquals("offline", failed.lastError)
        assertEquals(2_000L, failed.nextAttemptAt) // now (0) + 2s backoff

        advanceTimeBy(1_999.milliseconds)
        assertEquals(SyncStatus.FAILED, dao.get("a").syncStatus)

        advanceTimeBy(2.milliseconds)
        runCurrent()
        assertEquals(SyncStatus.SYNCED, dao.get("a").syncStatus)
        assertEquals(2, api.calls.size)
    }

    @Test
    fun backoffDoublesAndCapsAtSixtySeconds() {
        val expected = listOf(2, 4, 8, 16, 32, 60, 60).map { it.seconds }
        assertEquals(expected, (1..7).map { SyncEngine.backoff(it) })
        assertEquals(60.seconds, SyncEngine.backoff(1_000))
    }

    @Test
    fun consecutiveFailuresUseGrowingBackoff() = runTest {
        val engine = engine()
        dao.insert(pendingVisit("a"))
        api.failuresBeforeStore = 3

        engine.runPass()
        assertEquals(2_000L, dao.get("a").nextAttemptAt)

        advanceTimeBy(2_001.milliseconds); runCurrent()
        assertEquals(2, dao.get("a").attempts)
        assertEquals(2_000L + 4_000L, dao.get("a").nextAttemptAt)

        advanceTimeBy(4_001.milliseconds); runCurrent()
        assertEquals(3, dao.get("a").attempts)
        assertEquals(6_000L + 8_000L, dao.get("a").nextAttemptAt)
    }

    @Test
    fun retryOfAlreadyReceivedIdDoesNotCreateDuplicate() = runTest {
        // The server stores the visit but the response is lost, so the client retries.
        val engine = engine()
        dao.insert(pendingVisit("a"))
        api.failuresAfterStore = 1

        engine.runPass()
        assertEquals(SyncStatus.FAILED, dao.get("a").syncStatus)
        runBackgroundWork()

        assertEquals(SyncStatus.SYNCED, dao.get("a").syncStatus)
        assertEquals(listOf("a", "a"), api.calls)
        assertEquals(setOf("a"), api.stored)
    }

    @Test
    fun fakeApiTreatsRepeatedIdAsSuccess() = runTest {
        val fakeApi = FakeVisitApi(failureRate = 0.0)
        val visit = Visit("a", "Shop", Outcome.FOLLOW_UP, "", Instant.fromEpochMilliseconds(0),
            SyncStatus.PENDING, 0, null, null, null)

        fakeApi.upload(visit)
        fakeApi.upload(visit)
        assertEquals(setOf("a"), fakeApi.receivedIds())
    }

    @Test
    fun syncingRowIsResetToPendingOnStart() = runTest {
        // The app died mid-upload: the row was left in SYNCING.
        dao.insert(pendingVisit("a").copy(syncStatus = SyncStatus.SYNCING))
        dao.resetSyncing()
        assertEquals(SyncStatus.PENDING, dao.get("a").syncStatus)

        // And start() does that reset itself, so the row gets uploaded.
        dao.insert(pendingVisit("b").copy(syncStatus = SyncStatus.SYNCING))
        engine().start()
        runBackgroundWork()
        assertEquals(SyncStatus.SYNCED, dao.get("b").syncStatus)
        assertEquals(SyncStatus.SYNCED, dao.get("a").syncStatus)
    }

    @Test
    fun concurrentTriggersDoNotUploadTheSameVisitTwice() = runTest {
        val slowApi = ControllableApi(latency = 500.milliseconds)
        val engine = engine(slowApi)
        dao.insert(pendingVisit("a", createdAt = 1))
        dao.insert(pendingVisit("b", createdAt = 2))

        engine.trigger()
        engine.trigger()
        engine.syncNow()
        runBackgroundWork()

        assertEquals(listOf("a", "b"), slowApi.calls) // oldest first, once each
        assertEquals(SyncStatus.SYNCED, dao.get("a").syncStatus)
        assertEquals(SyncStatus.SYNCED, dao.get("b").syncStatus)
    }

    @Test
    fun syncNowRetriesImmediatelyInsteadOfWaitingForBackoff() = runTest {
        val engine = engine()
        dao.insert(pendingVisit("a"))
        api.failuresBeforeStore = 1
        engine.runPass()
        assertEquals(SyncStatus.FAILED, dao.get("a").syncStatus)

        engine.syncNow()
        runCurrent() // no virtual time passes
        assertEquals(SyncStatus.SYNCED, dao.get("a").syncStatus)
    }
}
