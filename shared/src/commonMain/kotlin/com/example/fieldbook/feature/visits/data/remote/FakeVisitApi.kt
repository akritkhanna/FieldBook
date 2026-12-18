package com.example.fieldbook.feature.visits.data.remote

import co.touchlab.kermit.Logger
import com.example.fieldbook.feature.visits.domain.model.Visit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/**
 * Local stand-in for a backend: slow, flaky, and idempotent on the visit id.
 */
class FakeVisitApi(
    private val failureRate: Double = 0.4,
    private val random: Random = Random.Default,
) : VisitApi {

    /** When true, every call fails, as if there were no signal. */
    val simulateOffline = MutableStateFlow(false)

    private val mutex = Mutex()
    private val received = mutableSetOf<String>()
    private val log = Logger.withTag("FakeVisitApi")

    /** Ids the "server" has stored. */
    suspend fun receivedIds(): Set<String> = mutex.withLock { received.toSet() }

    override suspend fun upload(visit: Visit) {
        delay(random.nextLong(300, 1201).milliseconds)
        if (simulateOffline.value) throw NetworkException("No connection (simulated)")

        mutex.withLock {
            if (visit.id in received) {
                log.d { "Duplicate upload of ${visit.id}, already stored: success" }
                return
            }
        }
        if (random.nextDouble() < failureRate) throw NetworkException("Server error (simulated)")
        mutex.withLock { received += visit.id }
        log.d { "Stored ${visit.id}" }
    }
}
