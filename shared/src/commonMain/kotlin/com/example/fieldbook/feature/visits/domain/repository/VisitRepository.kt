package com.example.fieldbook.feature.visits.domain.repository

import com.example.fieldbook.feature.visits.domain.model.Outcome
import com.example.fieldbook.feature.visits.domain.model.Visit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

interface VisitRepository {
    /** Visits created in [start, end), newest first. Updates live as sync status changes. */
    fun observeVisits(start: Instant, end: Instant): Flow<List<Visit>>

    /** Number of visits (any day) that are not synced yet. */
    fun observeWaitingCount(): Flow<Int>

    /** Saves the visit locally as PENDING and kicks off sync. Never waits on the network. */
    suspend fun logVisit(shopName: String, outcome: Outcome, note: String)

    /** Manual "Sync now": retries everything that isn't synced, ignoring backoff. */
    fun syncNow()

    /** Demo-only switch that makes every upload fail. */
    val simulateOffline: StateFlow<Boolean>
    fun setSimulateOffline(enabled: Boolean)
}
