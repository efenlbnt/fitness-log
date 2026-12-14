package com.efenlbnt.fitnesslog.domain.model

/**
 * A single set within a [WorkoutExercise]. Which fields are filled depends on [ExerciseType].
 *
 * @property id `0` until persisted.
 * @property order Position within the exercise, starting at 0.
 * @property weightKg Weight in kilograms (always kg; unit conversion happens in the UI). For
 * [ExerciseType.BODYWEIGHT_REPS] this is the added weight, `null` if none.
 * @property reps Repetitions; `null` for [ExerciseType.DURATION].
 * @property durationSec Duration in seconds; only for [ExerciseType.DURATION].
 * @property rpe Optional rate of perceived exertion.
 * @property completed `true` once the user ticked the set off. Only completed sets count towards stats.
 */
data class WorkoutSet(
    val id: Long = 0,
    val order: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSec: Int? = null,
    val rpe: Double? = null,
    val completed: Boolean = false,
)
