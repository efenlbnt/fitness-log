package com.efenlbnt.fitnesslog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.data.local.relation.WorkoutWithExercises
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Workouts and their workout exercises. Sets are handled by [WorkoutSetDao], except when a whole workout is
 * written back ([updateFinished], [restore]).
 */
@Dao
abstract class WorkoutDao {

    /** The in-progress workout; if there are several, the most recently started one. */
    @Transaction
    @Query("SELECT * FROM workout WHERE finished_at IS NULL ORDER BY started_at DESC LIMIT 1")
    abstract fun observeActive(): Flow<WorkoutWithExercises?>

    @Transaction
    @Query("SELECT * FROM workout WHERE finished_at IS NOT NULL ORDER BY started_at DESC, id DESC")
    abstract fun observeFinished(): Flow<List<WorkoutWithExercises>>

    /** Finished workouts with `started_at` in `[from, until)`, newest first (ties by id, newest first). */
    @Transaction
    @Query(
        """
        SELECT * FROM workout
        WHERE finished_at IS NOT NULL AND started_at >= :from AND started_at < :until
        ORDER BY started_at DESC, id DESC
        """,
    )
    abstract fun observeFinishedBetween(from: Instant, until: Instant): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout WHERE id = :id")
    abstract fun observeById(id: Long): Flow<WorkoutWithExercises?>

    /** `true` if the workout with [id] is finished, `false` if it is in progress, `null` if it does not exist. */
    @Query("SELECT finished_at IS NOT NULL FROM workout WHERE id = :id")
    abstract suspend fun isFinished(id: Long): Boolean?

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

    /** Deletes the workout's exercises that have no sets. */
    @Query(
        """
        DELETE FROM workout_exercise
        WHERE workout_id = :workoutId AND id NOT IN (SELECT workout_exercise_id FROM workout_set)
        """,
    )
    abstract suspend fun deleteExercisesWithoutSets(workoutId: Long)

    /** Also deletes its sets (CASCADE). */
    @Query("DELETE FROM workout_exercise WHERE id = :id")
    abstract suspend fun deleteWorkoutExercise(id: Long)

    /** Returns the number of updated rows (0 if there is no finished workout with this id). */
    @Query("UPDATE workout SET name = :name, note = :note WHERE id = :id AND finished_at IS NOT NULL")
    abstract suspend fun updateFinishedDetails(id: Long, name: String?, note: String?): Int

    /** Also deletes their sets (CASCADE). */
    @Query("DELETE FROM workout_exercise WHERE workout_id = :workoutId")
    abstract suspend fun deleteExercisesOf(workoutId: Long)

    @Insert
    abstract suspend fun insertSets(sets: List<WorkoutSetEntity>)

    /**
     * Sets [name] and [note] of the finished workout with [id] and replaces its exercises and sets with
     * [exercises] (see [insertExercisesWithSets]). Throws [IllegalArgumentException] if there is no finished
     * workout with [id].
     */
    @Transaction
    open suspend fun updateFinished(
        id: Long,
        name: String?,
        note: String?,
        exercises: List<Pair<WorkoutExerciseEntity, List<WorkoutSetEntity>>>,
    ) {
        require(updateFinishedDetails(id, name, note) == 1) { "No finished workout with id $id" }
        deleteExercisesOf(id)
        insertExercisesWithSets(id, exercises)
    }

    /**
     * Inserts [workout] with its id and its [exercises] (see [insertExercisesWithSets]). Throws
     * `SQLiteConstraintException` and writes nothing if the workout id already exists or an exercise id is
     * unknown (foreign key).
     */
    @Transaction
    open suspend fun restore(
        workout: WorkoutEntity,
        exercises: List<Pair<WorkoutExerciseEntity, List<WorkoutSetEntity>>>,
    ) {
        insertWorkout(workout)
        insertExercisesWithSets(workout.id, exercises)
    }

    /**
     * Inserts each workout exercise under [workoutId] followed by its sets. Rows keep their id, or get a new one if
     * it is 0; `order` is stored as given. The sets' `workoutExerciseId` is ignored and set to their exercise's row.
     */
    private suspend fun insertExercisesWithSets(
        workoutId: Long,
        exercises: List<Pair<WorkoutExerciseEntity, List<WorkoutSetEntity>>>,
    ) {
        exercises.forEach { (exercise, sets) ->
            val workoutExerciseId = insertWorkoutExercise(exercise.copy(workoutId = workoutId))
            insertSets(sets.map { it.copy(workoutExerciseId = workoutExerciseId) })
        }
    }
}
