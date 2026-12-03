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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryRoute
import com.efenlbnt.fitnesslog.ui.history.HistoryScreen
import com.efenlbnt.fitnesslog.ui.navigation.ExercisesRoute
import com.efenlbnt.fitnesslog.ui.navigation.HistoryRoute
import com.efenlbnt.fitnesslog.ui.navigation.ProgressRoute
import com.efenlbnt.fitnesslog.ui.navigation.SettingsRoute
import com.efenlbnt.fitnesslog.ui.navigation.TopLevelDestination
import com.efenlbnt.fitnesslog.ui.navigation.WorkoutRoute
import com.efenlbnt.fitnesslog.ui.progress.ProgressScreen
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

    Scaffold(
        modifier = modifier,
        bottomBar = {
            FitnessLogNavigationBar(
                currentDestination = currentDestination,
                onDestinationClick = { destination -> navController.navigateToTopLevel(destination) },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = WorkoutRoute,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            composable<WorkoutRoute> { WorkoutScreen() }
            composable<ExercisesRoute> { ExerciseLibraryRoute() }
            composable<HistoryRoute> { HistoryScreen() }
            composable<ProgressRoute> { ProgressScreen() }
            composable<SettingsRoute> { SettingsScreen() }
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
