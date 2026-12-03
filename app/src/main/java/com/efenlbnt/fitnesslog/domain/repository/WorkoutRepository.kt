package com.efenlbnt.fitnesslog.domain.repository

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Write calls with an unknown id fail with an exception (the exception type is not specified). */
interface WorkoutRepository {

    /**
     * Emits the in-progress workout (`finishedAt == null`) with its exercises and sets, or `null` if none.
     * If several are in progress, the most recently started one is emitted.
     */
    fun observeActiveWorkout(): Flow<Workout?>

    /** Emits finished workouts with their exercises and sets, newest [Workout.startedAt] first. */
    fun observeFinishedWorkouts(): Flow<List<Workout>>

    /** Emits the workout with [id] with its exercises and sets, or `null` if it does not exist. */
    fun observeWorkout(id: Long): Flow<Workout?>

    /** Creates an empty in-progress workout started at [startedAt] and returns its id. */
    suspend fun createWorkout(startedAt: Instant): Long

    /** Marks the workout with [workoutId] as finished at [finishedAt]. */
    suspend fun finishWorkout(workoutId: Long, finishedAt: Instant)

    /** Deletes the workout with [workoutId] together with its exercises and sets. */
    suspend fun deleteWorkout(workoutId: Long)

    /** Appends the exercise with [exerciseId] to the end of the workout and returns the new workout-exercise id. */
    suspend fun addExercise(workoutId: Long, exerciseId: Long): Long

    /** Removes the workout exercise with [workoutExerciseId] together with its sets. */
    suspend fun removeExercise(workoutExerciseId: Long)

    /**
     * Appends [set] to the end of the workout exercise with [workoutExerciseId] and returns its id.
     * `set.id` must be 0; `set.order` is ignored and assigned by the repository.
     */
    suspend fun addSet(workoutExerciseId: Long, set: WorkoutSet): Long

    /** Updates the values of the set with the same `id` as [set]; its position is not changed. */
    suspend fun updateSet(set: WorkoutSet)

    /** Deletes the set with [setId]. */
    suspend fun deleteSet(setId: Long)
}
