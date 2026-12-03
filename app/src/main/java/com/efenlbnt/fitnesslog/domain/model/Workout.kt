package com.efenlbnt.fitnesslog.domain.model

import java.time.Instant

/**
 * A workout session.
 *
 * @property id `0` until persisted.
 * @property finishedAt `null` while the workout is in progress.
 * @property exercises Exercises sorted by [WorkoutExercise.order].
 */
data class Workout(
    val id: Long = 0,
    val startedAt: Instant,
    val finishedAt: Instant? = null,
    val note: String? = null,
    val exercises: List<WorkoutExercise> = emptyList(),
)
