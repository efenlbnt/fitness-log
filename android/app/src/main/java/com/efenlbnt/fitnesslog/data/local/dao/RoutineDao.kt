package com.efenlbnt.fitnesslog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.efenlbnt.fitnesslog.data.local.entity.RoutineEntity
import com.efenlbnt.fitnesslog.data.local.entity.RoutineExerciseEntity
import com.efenlbnt.fitnesslog.data.local.relation.RoutineWithExercises
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RoutineDao {

    @Transaction
    @Query("SELECT * FROM routine ORDER BY name COLLATE NOCASE")
    abstract fun observeAll(): Flow<List<RoutineWithExercises>>

    @Transaction
    @Query("SELECT * FROM routine WHERE id = :id")
    abstract fun observeById(id: Long): Flow<RoutineWithExercises?>

    @Insert
    abstract suspend fun insertRoutine(routine: RoutineEntity): Long

    /** Returns the number of updated rows (0 if no routine has this id). */
    @Update
    abstract suspend fun updateRoutine(routine: RoutineEntity): Int

    @Query("DELETE FROM routine_exercise WHERE routine_id = :routineId")
    abstract suspend fun deleteExercisesOf(routineId: Long)

    @Insert
    abstract suspend fun insertExercises(exercises: List<RoutineExerciseEntity>)

    /**
     * Inserts [routine] if its id is 0, otherwise updates it; then replaces its exercise list with
     * [exercises] (their `id` and `routineId` are ignored, `order` is stored as given). Returns the routine id.
     * Throws [IllegalArgumentException] if the id is not 0 and no such routine exists.
     */
    @Transaction
    open suspend fun saveRoutine(routine: RoutineEntity, exercises: List<RoutineExerciseEntity>): Long {
        val routineId = if (routine.id == 0L) {
            insertRoutine(routine)
        } else {
            require(updateRoutine(routine) == 1) { "No routine with id ${routine.id}" }
            deleteExercisesOf(routine.id)
            routine.id
        }
        insertExercises(exercises.map { it.copy(id = 0, routineId = routineId) })
        return routineId
    }

    /** Also deletes its routine exercises (CASCADE). */
    @Query("DELETE FROM routine WHERE id = :id")
    abstract suspend fun deleteById(id: Long)
}
