package com.efenlbnt.fitnesslog.domain.model

/**
 * An exercise performed within a [Workout].
 *
 * @property id `0` until persisted.
 * @property order Position within the workout, starting at 0.
 * @property sets Sets sorted by [WorkoutSet.order].
 */
data class WorkoutExercise(
    val id: Long = 0,
    val exercise: Exercise,
    val order: Int,
    val sets: List<WorkoutSet> = emptyList(),
)
