package com.efenlbnt.fitnesslog.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.efenlbnt.fitnesslog.R

/** Tabs shown in the bottom navigation bar, in display order. */
enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Workout(WorkoutRoute, R.string.nav_workout, Icons.Filled.PlayArrow),
    Exercises(ExercisesRoute, R.string.nav_exercises, Icons.AutoMirrored.Filled.List),
    History(HistoryRoute, R.string.nav_history, Icons.Filled.DateRange),
    Progress(ProgressRoute, R.string.nav_progress, Icons.Filled.Star),
    Settings(SettingsRoute, R.string.nav_settings, Icons.Filled.Settings),
}
