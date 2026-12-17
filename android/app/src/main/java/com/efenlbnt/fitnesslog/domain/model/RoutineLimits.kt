package com.efenlbnt.fitnesslog.domain.model

/**
 * Allowed values of a [RoutineExercise]; the single definition used by the routine editor and when saving a
 * workout as a routine.
 */
object RoutineLimits {
    val TARGET_SETS = 1..10
    val TARGET_REPS = 1..100

    /** Seconds; `0` = no rest. */
    val REST_SEC = 0..600

    /** [exercise] with its values coerced into the ranges; reps of a [ExerciseType.DURATION] exercise are `null`. */
    fun coerced(exercise: RoutineExercise): RoutineExercise = exercise.copy(
        targetSets = exercise.targetSets.coerceIn(TARGET_SETS),
        targetReps = if (exercise.exercise.type == ExerciseType.DURATION) {
            null
        } else {
            exercise.targetReps?.coerceIn(TARGET_REPS)
        },
        restSec = exercise.restSec?.coerceIn(REST_SEC),
    )
}
