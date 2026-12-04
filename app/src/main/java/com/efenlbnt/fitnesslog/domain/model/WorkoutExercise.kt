package com.efenlbnt.fitnesslog.domain.model

/**
 * An exercise performed within a [Workout].
 *
 * @property id `0` until persisted.
 * @property order Position within the workout, starting at 0.
 * @property targetReps Target repetitions per set, copied from the routine exercise; `null` if none.
 * @property restSec Rest time between sets in seconds, copied from the routine exercise; `null` if none.
 * @property sets Sets sorted by [WorkoutSet.order].
 */
data class WorkoutExercise(
    val id: Long = 0,
    val exercise: Exercise,
    val order: Int,
    val sets: List<WorkoutSet> = emptyList(),
    val targetReps: Int? = null,
    val restSec: Int? = null,
)
