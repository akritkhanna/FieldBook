package com.example.fieldbook.feature.visits.data.sync

import co.touchlab.kermit.Logger
import com.example.fieldbook.feature.visits.data.local.VisitDao
import com.example.fieldbook.feature.visits.data.local.toDomain
import com.example.fieldbook.feature.visits.data.remote.VisitApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Outbox processor. Room is the source of truth; this pushes PENDING/FAILED rows to the
 * API one at a time, oldest first, and schedules retries with capped exponential backoff.
 */
class SyncEngine(
    private val dao: VisitDao,
    private val api: VisitApi,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val jitter: () -> Duration = { Random.nextLong(0, 500).milliseconds },
) {
    private val mutex = Mutex()
    private var retryTimer: Job? = null
    private val log = Logger.withTag("SyncEngine")

    /** Call once on app start. */
    fun start() {
        scope.launch {
            dao.resetSyncing()
            runPass()
        }
    }

    /** Runs a pass in the background (after a save, or when a retry comes due). */
    fun trigger() {
        scope.launch { runPass() }
    }

    /** Manual "Sync now": makes every FAILED row due immediately, then runs a pass. */
    fun syncNow() {
        scope.launch { runPass(force = true) }
    }

    /** One sync pass. The mutex makes sure only one pass runs at a time. */
    suspend fun runPass(force: Boolean = false) = mutex.withLock {
        if (force) dao.makeFailedDue(now())
        while (true) {
            val row = dao.nextDue(now()) ?: break
            dao.markSyncing(row.id)
            try {
                api.upload(row.toDomain())
                dao.markSynced(row.id, syncedAt = now())
                log.i { "Synced ${row.id}" }
            } catch (e: CancellationException) {
                throw e // Row stays SYNCING and is reset on next start.
            } catch (e: Exception) {
                val attempts = row.attempts + 1
                val wait = backoff(attempts) + jitter()
                dao.markFailed(row.id, attempts, e.message ?: "Upload failed", now() + wait.inWholeMilliseconds)
                log.w { "Upload of ${row.id} failed (attempt $attempts), retrying in $wait" }
            }
        }
        scheduleNextRetry(dao.earliestRetryAt())
    }

    private fun scheduleNextRetry(at: Long?) {
        retryTimer?.cancel()
        if (at == null) return
        retryTimer = scope.launch {
            delay((at - now()).coerceAtLeast(0).milliseconds)
            trigger()
        }
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    companion object {
        val MAX_BACKOFF = 60.seconds

        /** 2s, 4s, 8s … capped at 60s. [attempt] starts at 1. */
        fun backoff(attempt: Int): Duration {
            val exponent = attempt.coerceIn(1, 6) // 2^6 = 64s is already past the cap
            return (1L shl exponent).seconds.coerceAtMost(MAX_BACKOFF)
        }
    }
}
