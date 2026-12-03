package com.efenlbnt.fitnesslog.domain.model

/**
 * An exercise from the library.
 *
 * Built-in exercises carry an English [name] and a Turkish [nameTr]. Custom exercises have a single
 * [name] (shown in every language) and `nameTr = null`. Which name to display is a UI decision.
 *
 * @property id `0` until persisted.
 * @property name English name for built-in exercises; the user-entered name for custom ones.
 * @property nameTr Turkish name for built-in exercises; `null` for custom ones.
 * @property isCustom `true` if the user created this exercise.
 * @property isArchived `true` if the exercise was "deleted" while used in workout history. Archived
 * exercises are hidden from the library but kept for history and charts.
 */
data class Exercise(
    val id: Long = 0,
    val name: String,
    val nameTr: String? = null,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    val type: ExerciseType,
    val isCustom: Boolean,
    val isArchived: Boolean = false,
)
