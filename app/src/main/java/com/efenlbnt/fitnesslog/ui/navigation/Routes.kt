package com.efenlbnt.fitnesslog.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object WorkoutRoute

@Serializable
data object ExercisesRoute

@Serializable
data object HistoryRoute

@Serializable
data object ProgressRoute

@Serializable
data object SettingsRoute

/** Multi-select exercise picker; returns its result through `PICKED_EXERCISE_IDS`. The bottom bar is hidden here. */
@Serializable
data object ExercisePickerRoute

/**
 * Creates (`routineId = 0`) or edits a routine. The bottom bar is hidden here.
 *
 * @property routineId Id of the routine to edit, `0` for a new routine.
 */
@Serializable
data class RoutineEditorRoute(val routineId: Long = 0L)

/**
 * A finished workout from the history: details, editing and deleting. The bottom bar is hidden here. Deleting puts
 * the id into `DELETED_WORKOUT_ID` of the previous back stack entry, which deletes it and offers to undo.
 */
@Serializable
data class WorkoutDetailRoute(val workoutId: Long)

/** Open source licenses, opened from the settings. The bottom bar is hidden here. */
@Serializable
data object LicensesRoute
