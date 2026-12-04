package com.efenlbnt.fitnesslog.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.efenlbnt.fitnesslog.data.local.entity.HealthSyncQueueEntity
import kotlinx.coroutines.flow.Flow

/**
 * The Health Connect sync queue: one row per workout. A queued workout's version is
 * `max(nowMillis, current version + 1)`: it grows with every queueing, also within the same millisecond, and stays
 * above the versions of earlier, already synced (removed) rows as long as the wall clock does not go back. Health
 * Connect ignores a write whose version is not higher than the stored record's.
 */
@Dao
interface HealthSyncQueueDao {

    /** Oldest first (the version is the time of queueing). */
    @Query("SELECT * FROM health_sync_queue ORDER BY version, workout_id")
    fun observe(): Flow<List<HealthSyncQueueEntity>>

    /** Adds the workout with [workoutId], or gives it a new version if it is queued already. */
    @Query(
        """
        INSERT OR REPLACE INTO health_sync_queue (workout_id, version)
        VALUES (
            :workoutId,
            MAX(:nowMillis, COALESCE((SELECT version + 1 FROM health_sync_queue WHERE workout_id = :workoutId), 0))
        )
        """,
    )
    suspend fun enqueue(workoutId: Long, nowMillis: Long)

    /** [enqueue] for every finished workout, in one statement. */
    @Query(
        """
        INSERT OR REPLACE INTO health_sync_queue (workout_id, version)
        SELECT w.id, MAX(:nowMillis, COALESCE(q.version + 1, 0)) FROM workout AS w
        LEFT JOIN health_sync_queue AS q ON q.workout_id = w.id
        WHERE w.finished_at IS NOT NULL
        """,
    )
    suspend fun enqueueAllFinished(nowMillis: Long)

    /** Removes the row of [workoutId] only if it still has [version] (it was not queued again since). */
    @Query("DELETE FROM health_sync_queue WHERE workout_id = :workoutId AND version = :version")
    suspend fun deleteIfVersion(workoutId: Long, version: Long)
}
