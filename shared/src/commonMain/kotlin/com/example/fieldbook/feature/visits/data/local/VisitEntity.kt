package com.example.fieldbook.feature.visits.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.fieldbook.feature.visits.domain.model.Outcome
import com.example.fieldbook.feature.visits.domain.model.SyncStatus
import com.example.fieldbook.feature.visits.domain.model.Visit
import kotlin.time.Instant

/** Times are epoch millis; Room stores the enums as their names. */
@Entity(tableName = "visits", indices = [Index("createdAt"), Index("syncStatus")])
data class VisitEntity(
    @PrimaryKey val id: String,
    val shopName: String,
    val outcome: Outcome,
    val note: String,
    val createdAt: Long,
    val syncStatus: SyncStatus,
    val attempts: Int = 0,
    val lastError: String? = null,
    val nextAttemptAt: Long? = null,
    val syncedAt: Long? = null,
)

fun VisitEntity.toDomain() = Visit(
    id = id,
    shopName = shopName,
    outcome = outcome,
    note = note,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    syncStatus = syncStatus,
    attempts = attempts,
    lastError = lastError,
    nextAttemptAt = nextAttemptAt?.let(Instant::fromEpochMilliseconds),
    syncedAt = syncedAt?.let(Instant::fromEpochMilliseconds),
)
