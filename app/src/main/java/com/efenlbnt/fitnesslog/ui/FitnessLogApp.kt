package com.efenlbnt.fitnesslog.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerScreen
import com.efenlbnt.fitnesslog.ui.exercisepicker.PICKED_EXERCISE_IDS
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryRoute
import com.efenlbnt.fitnesslog.ui.history.DELETED_WORKOUT_ID
import com.efenlbnt.fitnesslog.ui.history.HistoryScreen
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailScreen
import com.efenlbnt.fitnesslog.ui.navigation.ExercisePickerRoute
import com.efenlbnt.fitnesslog.ui.navigation.ExercisesRoute
import com.efenlbnt.fitnesslog.ui.navigation.HistoryRoute
import com.efenlbnt.fitnesslog.ui.navigation.LicensesRoute
import com.efenlbnt.fitnesslog.ui.navigation.ProgressRoute
import com.efenlbnt.fitnesslog.ui.navigation.RoutineEditorRoute
import com.efenlbnt.fitnesslog.ui.navigation.SettingsRoute
import com.efenlbnt.fitnesslog.ui.navigation.TopLevelDestination
import com.efenlbnt.fitnesslog.ui.navigation.WorkoutDetailRoute
import com.efenlbnt.fitnesslog.ui.navigation.WorkoutRoute
import com.efenlbnt.fitnesslog.ui.navigation.detailEnter
import com.efenlbnt.fitnesslog.ui.navigation.detailPopExit
import com.efenlbnt.fitnesslog.ui.navigation.fadeThroughEnter
import com.efenlbnt.fitnesslog.ui.navigation.fadeThroughExit
import com.efenlbnt.fitnesslog.ui.progress.ProgressScreen
import com.efenlbnt.fitnesslog.ui.resttimer.RestTimerHost
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorScreen
import com.efenlbnt.fitnesslog.ui.settings.LicensesScreen
import com.efenlbnt.fitnesslog.ui.settings.SettingsScreen
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import com.efenlbnt.fitnesslog.ui.workout.WorkoutScreen

/** Root Composable: bottom navigation bar and the top-level navigation graph. */
@Composable
fun FitnessLogApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.let {
        it.hasRoute(ExercisePickerRoute::class) ||
            it.hasRoute(RoutineEditorRoute::class) ||
            it.hasRoute(WorkoutDetailRoute::class) ||
            it.hasRoute(LicensesRoute::class)
    } != true

    Scaffold(
        modifier = modifier,
        // Shown on every tab while a rest is running; handles the status bar inset itself.
        topBar = { RestTimerHost() },
        bottomBar = {
            if (showBottomBar) {
                FitnessLogNavigationBar(
                    currentDestination = currentDestination,
                    onDestinationClick = { destination -> navController.navigateToTopLevel(destination) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = WorkoutRoute,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            enterTransition = { fadeThroughEnter() },
            exitTransition = { fadeThroughExit() },
            popEnterTransition = { fadeThroughEnter() },
            popExitTransition = { fadeThroughExit() },
        ) {
            composable<WorkoutRoute> { entry ->
                val pickedExerciseIds by remember(entry) {
                    entry.savedStateHandle.getStateFlow<LongArray?>(PICKED_EXERCISE_IDS, null)
                }.collectAsStateWithLifecycle()
                WorkoutScreen(
                    pickedExerciseIds = pickedExerciseIds,
                    onPickedExerciseIdsConsumed = { entry.savedStateHandle[PICKED_EXERCISE_IDS] = null },
                    onAddExercisesClick = dropUnlessResumed { navController.navigate(ExercisePickerRoute) },
                    onNewRoutineClick = dropUnlessResumed { navController.navigate(RoutineEditorRoute()) },
                    onEditRoutineClick = { routineId ->
                        if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                            navController.navigate(RoutineEditorRoute(routineId))
                        }
                    },
                )
            }
            composable<RoutineEditorRoute>(
                enterTransition = { detailEnter() },
                popExitTransition = { detailPopExit() },
            ) { entry ->
                val pickedExerciseIds by remember(entry) {
                    entry.savedStateHandle.getStateFlow<LongArray?>(PICKED_EXERCISE_IDS, null)
                }.collectAsStateWithLifecycle()
                RoutineEditorScreen(
                    pickedExerciseIds = pickedExerciseIds,
                    onPickedExerciseIdsConsumed = { entry.savedStateHandle[PICKED_EXERCISE_IDS] = null },
                    onAddExercisesClick = dropUnlessResumed { navController.navigate(ExercisePickerRoute) },
                    // Pops nothing if the editor is already gone, so a repeated call cannot pop the screen below.
                    onClose = { navController.popBackStack<RoutineEditorRoute>(inclusive = true) },
                )
            }
            composable<ExercisePickerRoute>(
                enterTransition = { detailEnter() },
                popExitTransition = { detailPopExit() },
            ) { entry ->
                ExercisePickerScreen(
                    onCloseClick = dropUnlessResumed { navController.popBackStack() },
                    onExercisesPicked = { ids ->
                        // Same guard as dropUnlessResumed: a second tap must not pop the screen below.
                        if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                            navController.previousBackStackEntry?.savedStateHandle?.set(PICKED_EXERCISE_IDS, ids)
                            navController.popBackStack()
                        }
                    },
                )
            }
            composable<ExercisesRoute> { ExerciseLibraryRoute() }
            composable<HistoryRoute> { entry ->
                val deletedWorkoutId by remember(entry) {
                    entry.savedStateHandle.getStateFlow<Long?>(DELETED_WORKOUT_ID, null)
                }.collectAsStateWithLifecycle()
                HistoryScreen(
                    deletedWorkoutId = deletedWorkoutId,
                    onDeletedWorkoutIdConsumed = { entry.savedStateHandle[DELETED_WORKOUT_ID] = null },
                    onWorkoutClick = { workoutId ->
                        if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                            navController.navigate(WorkoutDetailRoute(workoutId))
                        }
                    },
                )
            }
            composable<WorkoutDetailRoute>(
                enterTransition = { detailEnter() },
                popExitTransition = { detailPopExit() },
            ) { entry ->
                WorkoutDetailScreen(
                    onBackClick = dropUnlessResumed { navController.popBackStack() },
                    onDeleteClick = dropUnlessResumed {
                        val workoutId = entry.toRoute<WorkoutDetailRoute>().workoutId
                        navController.previousBackStackEntry?.savedStateHandle?.set(DELETED_WORKOUT_ID, workoutId)
                        navController.popBackStack()
                    },
                )
            }
            composable<ProgressRoute> { ProgressScreen() }
            composable<SettingsRoute> {
                SettingsScreen(onLicensesClick = dropUnlessResumed { navController.navigate(LicensesRoute) })
            }
            composable<LicensesRoute>(
                enterTransition = { detailEnter() },
                popExitTransition = { detailPopExit() },
            ) {
                LicensesScreen(onBackClick = dropUnlessResumed { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun FitnessLogNavigationBar(
    currentDestination: NavDestination?,
    onDestinationClick: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = { onDestinationClick(destination) },
                // The visible label already describes the item for accessibility services.
                icon = { Icon(imageVector = destination.icon, contentDescription = null) },
                label = { Text(text = stringResource(destination.labelRes)) },
            )
        }
    }
}

private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@PreviewLightDark
@Composable
private fun FitnessLogAppPreview() {
    FitnessLogTheme(dynamicColor = false) {
        FitnessLogApp()
    }
}
