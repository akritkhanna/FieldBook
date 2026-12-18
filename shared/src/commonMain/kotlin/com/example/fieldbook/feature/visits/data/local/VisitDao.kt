package com.example.fieldbook.feature.visits.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @Insert
    suspend fun insert(visit: VisitEntity)

    @Query("SELECT * FROM visits WHERE createdAt >= :start AND createdAt < :end ORDER BY createdAt DESC")
    fun observeBetween(start: Long, end: Long): Flow<List<VisitEntity>>

    @Query("SELECT COUNT(*) FROM visits WHERE syncStatus != 'SYNCED'")
    fun observeUnsyncedCount(): Flow<Int>

    /** Oldest PENDING/FAILED row whose retry time has come. */
    @Query(
        "SELECT * FROM visits WHERE syncStatus IN ('PENDING', 'FAILED') " +
            "AND (nextAttemptAt IS NULL OR nextAttemptAt <= :now) ORDER BY createdAt ASC LIMIT 1"
    )
    suspend fun nextDue(now: Long): VisitEntity?

    @Query("SELECT MIN(nextAttemptAt) FROM visits WHERE syncStatus = 'FAILED'")
    suspend fun earliestRetryAt(): Long?

    @Query("UPDATE visits SET syncStatus = 'SYNCING' WHERE id = :id")
    suspend fun markSyncing(id: String)

    @Query("UPDATE visits SET syncStatus = 'SYNCED', syncedAt = :syncedAt, lastError = NULL, nextAttemptAt = NULL WHERE id = :id")
    suspend fun markSynced(id: String, syncedAt: Long)

    @Query("UPDATE visits SET syncStatus = 'FAILED', attempts = :attempts, lastError = :error, nextAttemptAt = :nextAttemptAt WHERE id = :id")
    suspend fun markFailed(id: String, attempts: Int, error: String, nextAttemptAt: Long)

    /** Makes every FAILED row due now (used by "Sync now"). */
    @Query("UPDATE visits SET nextAttemptAt = :now WHERE syncStatus = 'FAILED'")
    suspend fun makeFailedDue(now: Long)

    /** Rows left in SYNCING when the app died mid-upload go back to PENDING. */
    @Query("UPDATE visits SET syncStatus = 'PENDING' WHERE syncStatus = 'SYNCING'")
    suspend fun resetSyncing()
}
