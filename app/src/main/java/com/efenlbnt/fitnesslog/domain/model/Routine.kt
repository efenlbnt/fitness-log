package com.efenlbnt.fitnesslog.domain.model

/**
 * A workout template, e.g. "Push Day".
 *
 * @property id `0` until persisted.
 * @property exercises Exercises sorted by [RoutineExercise.order].
 */
data class Routine(
    val id: Long = 0,
    val name: String,
    val note: String? = null,
    val exercises: List<RoutineExercise> = emptyList(),
)
