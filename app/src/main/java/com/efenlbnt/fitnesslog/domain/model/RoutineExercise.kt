package com.efenlbnt.fitnesslog.domain.model

/**
 * An exercise planned within a [Routine].
 *
 * @property id `0` until persisted.
 * @property order Position within the routine, starting at 0.
 * @property targetSets Number of sets to create when a workout is started from the routine.
 * @property targetReps Optional target repetitions per set.
 * @property restSec Optional rest time between sets, in seconds.
 */
data class RoutineExercise(
    val id: Long = 0,
    val exercise: Exercise,
    val order: Int,
    val targetSets: Int,
    val targetReps: Int? = null,
    val restSec: Int? = null,
)
