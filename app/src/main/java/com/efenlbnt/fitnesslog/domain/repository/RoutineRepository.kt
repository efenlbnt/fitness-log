package com.efenlbnt.fitnesslog.domain.repository

import com.efenlbnt.fitnesslog.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {

    /** Emits all routines with their exercises, sorted by name case-insensitively. */
    fun observeRoutines(): Flow<List<Routine>>

    /** Emits the routine with [id] with its exercises, or `null` if it does not exist. */
    fun observeRoutine(id: Long): Flow<Routine?>

    /**
     * Inserts [routine] if its `id` is 0, otherwise replaces the stored routine and its whole exercise
     * list (order values stored as given). Routine exercise ids are always regenerated (incoming ids are
     * ignored). Fails with an exception if `routine.id` is not 0 and no such routine exists.
     * Returns the routine id.
     */
    suspend fun saveRoutine(routine: Routine): Long

    /** Deletes the routine with [id] and its exercises. Workouts started from it are not affected. */
    suspend fun deleteRoutine(id: Long)
}
