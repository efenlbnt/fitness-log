package com.efenlbnt.fitnesslog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutExerciseEntity
import com.efenlbnt.fitnesslog.data.local.relation.WorkoutWithExercises
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Workouts and their workout exercises. Sets are handled by [WorkoutSetDao]. */
@Dao
abstract class WorkoutDao {

    /** The in-progress workout; if there are several, the most recently started one. */
    @Transaction
    @Query("SELECT * FROM workout WHERE finished_at IS NULL ORDER BY started_at DESC LIMIT 1")
    abstract fun observeActive(): Flow<WorkoutWithExercises?>

    @Transaction
    @Query("SELECT * FROM workout WHERE finished_at IS NOT NULL ORDER BY started_at DESC")
    abstract fun observeFinished(): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout WHERE id = :id")
    abstract fun observeById(id: Long): Flow<WorkoutWithExercises?>

    @Insert
    abstract suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Query("UPDATE workout SET finished_at = :finishedAt WHERE id = :id")
    abstract suspend fun finish(id: Long, finishedAt: Instant)

    /** Also deletes the workout's exercises and sets (CASCADE). */
    @Query("DELETE FROM workout WHERE id = :id")
    abstract suspend fun deleteWorkout(id: Long)

    @Query("SELECT MAX(position) FROM workout_exercise WHERE workout_id = :workoutId")
    abstract suspend fun maxExerciseOrder(workoutId: Long): Int?

    @Insert
    abstract suspend fun insertWorkoutExercise(workoutExercise: WorkoutExerciseEntity): Long

    /** Appends the exercise at position max+1 (0 if the workout is empty) and returns the new row id. */
    @Transaction
    open suspend fun addExercise(
        workoutId: Long,
        exerciseId: Long,
        targetReps: Int? = null,
        restSec: Int? = null,
    ): Long {
        val order = (maxExerciseOrder(workoutId) ?: -1) + 1
        return insertWorkoutExercise(
            WorkoutExerciseEntity(
                workoutId = workoutId,
                exerciseId = exerciseId,
                order = order,
                targetReps = targetReps,
                restSec = restSec,
            ),
        )
    }

    /** Also deletes its sets (CASCADE). */
    @Query("DELETE FROM workout_exercise WHERE id = :id")
    abstract suspend fun deleteWorkoutExercise(id: Long)
}
