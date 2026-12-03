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
