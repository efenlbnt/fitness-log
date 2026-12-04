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

    /**
     * Emits, for each of [exerciseIds], the completed sets of that exercise from the most recently started
     * finished workout in which it has at least one completed set, in set order. Used as "previous" hints;
     * the in-progress workout is never used since it is not finished. Exercises without such a workout are
     * absent from the map. If the exercise occurs more than once in that workout, the sets of all occurrences
     * are concatenated in exercise order.
     */
    fun observePreviousSets(exerciseIds: Set<Long>): Flow<Map<Long, List<WorkoutSet>>>

    /** Creates an empty in-progress workout started at [startedAt] with the given [name] and returns its id. */
    suspend fun createWorkout(startedAt: Instant, name: String? = null): Long

    /** Marks the workout with [workoutId] as finished at [finishedAt]. */
    suspend fun finishWorkout(workoutId: Long, finishedAt: Instant)

    /** Deletes the workout with [workoutId] together with its exercises and sets. */
    suspend fun deleteWorkout(workoutId: Long)

    /**
     * Appends the exercise with [exerciseId] to the end of the workout with the given [targetReps] and [restSec]
     * and returns the new workout-exercise id.
     */
    suspend fun addExercise(workoutId: Long, exerciseId: Long, targetReps: Int? = null, restSec: Int? = null): Long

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
