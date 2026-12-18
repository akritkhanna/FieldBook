package com.example.fieldbook.feature.visits.domain.model

import kotlin.time.Instant

data class Visit(
    /** Generated on the device. Also the idempotency key for sync. */
    val id: String,
    val shopName: String,
    val outcome: Outcome,
    val note: String,
    val createdAt: Instant,
    val syncStatus: SyncStatus,
    val attempts: Int,
    val lastError: String?,
    val nextAttemptAt: Instant?,
    val syncedAt: Instant?,
)

enum class Outcome { ORDER_PLACED, FOLLOW_UP, NOT_INTERESTED, SHOP_CLOSED }

enum class SyncStatus { PENDING, SYNCING, SYNCED, FAILED }
