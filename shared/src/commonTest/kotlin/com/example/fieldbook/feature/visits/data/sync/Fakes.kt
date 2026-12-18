package com.example.fieldbook.feature.visits.data.sync

import com.example.fieldbook.feature.visits.data.local.VisitDao
import com.example.fieldbook.feature.visits.data.local.VisitEntity
import com.example.fieldbook.feature.visits.data.remote.NetworkException
import com.example.fieldbook.feature.visits.data.remote.VisitApi
import com.example.fieldbook.feature.visits.domain.model.Outcome
import com.example.fieldbook.feature.visits.domain.model.SyncStatus
import com.example.fieldbook.feature.visits.domain.model.Visit
import kotlinx.coroutines.delay
import kotlinx.coroutines.yield
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** In-memory VisitDao that mirrors the SQL in VisitDao. */
class FakeVisitDao : VisitDao {
    private val rows = MutableStateFlow<Map<String, VisitEntity>>(emptyMap())

    fun get(id: String): VisitEntity = rows.value.getValue(id)

    override suspend fun insert(visit: VisitEntity) = rows.update { it + (visit.id to visit) }

    override fun observeBetween(start: Long, end: Long): Flow<List<VisitEntity>> = rows.map { map ->
        map.values.filter { it.createdAt in start until end }.sortedByDescending { it.createdAt }
    }

    override fun observeUnsyncedCount(): Flow<Int> =
        rows.map { map -> map.values.count { it.syncStatus != SyncStatus.SYNCED } }

    // Suspends after reading, like a real DB call, so a second pass could read the same row.
    override suspend fun nextDue(now: Long): VisitEntity? = rows.value.values
        .filter { it.syncStatus == SyncStatus.PENDING || it.syncStatus == SyncStatus.FAILED }
        .filter { it.nextAttemptAt == null || it.nextAttemptAt <= now }
        .minByOrNull { it.createdAt }
        .also { yield() }

    override suspend fun earliestRetryAt(): Long? = rows.value.values
        .filter { it.syncStatus == SyncStatus.FAILED }
        .mapNotNull { it.nextAttemptAt }
        .minOrNull()

    override suspend fun markSyncing(id: String) = change(id) { it.copy(syncStatus = SyncStatus.SYNCING) }

    override suspend fun markSynced(id: String, syncedAt: Long) = change(id) {
        it.copy(syncStatus = SyncStatus.SYNCED, syncedAt = syncedAt, lastError = null, nextAttemptAt = null)
    }

    override suspend fun markFailed(id: String, attempts: Int, error: String, nextAttemptAt: Long) = change(id) {
        it.copy(syncStatus = SyncStatus.FAILED, attempts = attempts, lastError = error, nextAttemptAt = nextAttemptAt)
    }

    override suspend fun makeFailedDue(now: Long) = rows.update { map ->
        map.mapValues { (_, v) -> if (v.syncStatus == SyncStatus.FAILED) v.copy(nextAttemptAt = now) else v }
    }

    override suspend fun resetSyncing() = rows.update { map ->
        map.mapValues { (_, v) -> if (v.syncStatus == SyncStatus.SYNCING) v.copy(syncStatus = SyncStatus.PENDING) else v }
    }

    private fun change(id: String, block: (VisitEntity) -> VisitEntity) =
        rows.update { it + (id to block(it.getValue(id))) }
}

/** API whose failures we control. Records every call and every id it "stores". */
class ControllableApi(private val latency: Duration = Duration.ZERO) : VisitApi {
    /** Fail this many calls before storing anything. */
    var failuresBeforeStore = 0

    /** Store the visit, then fail this many responses anyway (a lost response). */
    var failuresAfterStore = 0

    val calls = mutableListOf<String>()
    val stored = mutableSetOf<String>()

    override suspend fun upload(visit: Visit) {
        calls += visit.id
        delay(latency)
        if (failuresBeforeStore > 0) {
            failuresBeforeStore--
            throw NetworkException("offline")
        }
        stored += visit.id
        if (failuresAfterStore > 0) {
            failuresAfterStore--
            throw NetworkException("response lost")
        }
    }
}

/** Clock driven by the test scheduler's virtual time. */
fun TestScope.virtualClock(): Clock = object : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(testScheduler.currentTime)
}

fun pendingVisit(id: String, createdAt: Long = 0) = VisitEntity(
    id = id,
    shopName = "Shop $id",
    outcome = Outcome.ORDER_PLACED,
    note = "",
    createdAt = createdAt,
    syncStatus = SyncStatus.PENDING,
)

/**
 * Lets the engine's background work (triggered passes, retry timers) run.
 * advanceUntilIdle() ignores backgroundScope, so advance virtual time explicitly.
 */
fun TestScope.runBackgroundWork() {
    advanceTimeBy(5.minutes)
    runCurrent()
}
