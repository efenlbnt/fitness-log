package com.efenlbnt.fitnesslog.domain.model

import java.time.Instant

/**
 * A workout session.
 *
 * @property id `0` until persisted.
 * @property finishedAt `null` while the workout is in progress.
 * @property name Name of the routine the workout was started from, copied at start (so renaming or deleting the
 * routine does not change history); `null` for an empty workout.
 * @property exercises Exercises sorted by [WorkoutExercise.order].
 */
data class Workout(
    val id: Long = 0,
    val startedAt: Instant,
    val finishedAt: Instant? = null,
    val note: String? = null,
    val name: String? = null,
    val exercises: List<WorkoutExercise> = emptyList(),
)
