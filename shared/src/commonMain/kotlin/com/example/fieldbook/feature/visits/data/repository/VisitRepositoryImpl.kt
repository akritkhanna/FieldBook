package com.example.fieldbook.feature.visits.data.repository

import com.example.fieldbook.feature.visits.data.local.VisitDao
import com.example.fieldbook.feature.visits.data.local.VisitEntity
import com.example.fieldbook.feature.visits.data.local.toDomain
import com.example.fieldbook.feature.visits.data.remote.FakeVisitApi
import com.example.fieldbook.feature.visits.data.sync.SyncEngine
import com.example.fieldbook.feature.visits.domain.model.Outcome
import com.example.fieldbook.feature.visits.domain.model.SyncStatus
import com.example.fieldbook.feature.visits.domain.model.Visit
import com.example.fieldbook.feature.visits.domain.repository.VisitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class VisitRepositoryImpl(
    private val dao: VisitDao,
    private val syncEngine: SyncEngine,
    private val fakeApi: FakeVisitApi,
    private val clock: Clock,
) : VisitRepository {

    override fun observeVisits(start: Instant, end: Instant): Flow<List<Visit>> =
        dao.observeBetween(start.toEpochMilliseconds(), end.toEpochMilliseconds())
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeWaitingCount(): Flow<Int> = dao.observeUnsyncedCount()

    override suspend fun logVisit(shopName: String, outcome: Outcome, note: String) {
        dao.insert(
            VisitEntity(
                id = Uuid.random().toString(),
                shopName = shopName,
                outcome = outcome,
                note = note,
                createdAt = clock.now().toEpochMilliseconds(),
                syncStatus = SyncStatus.PENDING,
            )
        )
        syncEngine.trigger()
    }

    override fun syncNow() = syncEngine.syncNow()

    override val simulateOffline: StateFlow<Boolean> = fakeApi.simulateOffline.asStateFlow()

    override fun setSimulateOffline(enabled: Boolean) {
        val wasOffline = fakeApi.simulateOffline.value
        fakeApi.simulateOffline.value = enabled
        // Coming back online: retry straight away instead of waiting out the backoff.
        if (wasOffline && !enabled) syncEngine.syncNow()
    }
}
