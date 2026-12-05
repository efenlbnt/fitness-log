package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.CenteredLazyColumn
import com.efenlbnt.fitnesslog.ui.components.ListLoadingIndicator
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatSkeleton
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DayClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DayFilterCleared
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DeleteWorkout
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.NextMonthClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.PreviousMonthClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.ScreenLeft
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.UndoDeleteClicked
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * The history tab, connected to [HistoryViewModel].
 *
 * @param deletedWorkoutId Workout the detail screen asked to delete (see [DELETED_WORKOUT_ID]), `null` if none. It
 * is passed to the ViewModel once, then [onDeletedWorkoutIdConsumed] is called so the caller can clear it.
 */
@Composable
fun HistoryScreen(
    deletedWorkoutId: Long?,
    onDeletedWorkoutIdConsumed: () -> Unit,
    onWorkoutClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    LaunchedEffect(deletedWorkoutId) {
        if (deletedWorkoutId != null) {
            viewModel.onEvent(DeleteWorkout(deletedWorkoutId))
            onDeletedWorkoutIdConsumed()
        }
    }
    // Undo is only offered while the screen is visible: leaving it makes the delete final.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onEvent(ScreenLeft) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onWorkoutClick = onWorkoutClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onEvent: (HistoryUiEvent) -> Unit,
    onWorkoutClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    uiState.message?.let { message ->
        HistoryMessageEffect(message = message, snackbarHostState = snackbarHostState, onEvent = onEvent)
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = { TopAppBar(title = { Text(text = stringResource(R.string.history_title)) }) },
    ) { innerPadding ->
        CenteredLazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "calendar") {
                MonthCalendar(
                    month = uiState.month,
                    today = uiState.today,
                    selectedDay = uiState.selectedDay,
                    workoutDays = uiState.workoutDays,
                    canGoToNextMonth = uiState.canGoToNextMonth,
                    onPreviousMonthClick = { onEvent(PreviousMonthClicked) },
                    onNextMonthClick = { onEvent(NextMonthClicked) },
                    onDayClick = { onEvent(DayClicked(it)) },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            uiState.selectedDay?.let { day ->
                item(key = "day-filter") {
                    DayFilterHeader(day = day, onClearClick = { onEvent(DayFilterCleared) })
                }
            }
            when {
                uiState.isLoading -> item(key = "loading") { ListLoadingIndicator() }

                uiState.workouts.isEmpty() -> item(key = "empty") {
                    PlaceholderContent(
                        icon = Icons.Filled.DateRange,
                        title = stringResource(
                            if (uiState.selectedDay == null) {
                                R.string.history_empty_month_title
                            } else {
                                R.string.history_empty_day_title
                            },
                        ),
                        description = stringResource(R.string.history_empty_description),
                    )
                }

                else -> items(items = uiState.workouts, key = { it.id }) { workout ->
                    WorkoutSummaryCard(workout = workout, onClick = { onWorkoutClick(workout.id) })
                }
            }
        }
    }
}

@Composable
private fun HistoryMessageEffect(
    message: HistoryMessage,
    snackbarHostState: SnackbarHostState,
    onEvent: (HistoryUiEvent) -> Unit,
) {
    val text = stringResource(
        when (message) {
            is HistoryMessage.WorkoutDeleted -> R.string.history_workout_deleted
            HistoryMessage.RestoreFailed -> R.string.history_restore_failed
            HistoryMessage.ActionFailed -> R.string.error_generic
        },
    )
    val actionLabel = if (message is HistoryMessage.WorkoutDeleted) stringResource(R.string.history_undo) else null
    LaunchedEffect(message) {
        val result = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = actionLabel,
            withDismissAction = actionLabel != null,
            // With an action the default would be indefinite.
            duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed && message is HistoryMessage.WorkoutDeleted) {
            onEvent(UndoDeleteClicked(message.workoutId))
        } else {
            onEvent(MessageShown(message))
        }
    }
}

@Composable
private fun DayFilterHeader(day: LocalDate, onClearClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = formatSkeleton(day, "EEEEMMMMd", currentLocale()),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
        )
        TextButton(onClick = onClearClick) {
            Text(text = stringResource(R.string.history_show_whole_month))
        }
    }
}

@Composable
private fun WorkoutSummaryCard(workout: WorkoutSummaryUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    val stats = listOfNotNull(
        workout.duration?.let { durationText(it) },
        pluralStringResource(R.plurals.history_exercise_count, workout.exerciseCount, workout.exerciseCount),
        workout.volumeKg.takeIf { it > 0 }?.let { volumeText(it) },
    ).joinToString(stringResource(R.string.history_stats_separator))
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = workout.name ?: stringResource(R.string.history_workout_default_name),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.history_date_time,
                    formatSkeleton(workout.startedAt, "EEEMMMd", locale),
                    formatTime(workout.startedAt, locale),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = stats, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val previewToday = LocalDate.of(2026, 12, 18)

private val previewWorkouts = listOf(
    WorkoutSummaryUi(
        id = 3,
        name = "Push Day",
        startedAt = LocalDateTime.of(2026, 12, 15, 18, 5),
        duration = Duration.ofMinutes(72),
        exerciseCount = 5,
        volumeKg = 4_250.0,
    ),
    WorkoutSummaryUi(
        id = 2,
        name = null,
        startedAt = LocalDateTime.of(2026, 12, 11, 7, 30),
        duration = Duration.ofMinutes(41),
        exerciseCount = 3,
        volumeKg = 2_180.5,
    ),
    WorkoutSummaryUi(
        id = 1,
        name = "Legs",
        startedAt = LocalDateTime.of(2026, 12, 4, 19, 0),
        duration = Duration.ofMinutes(55),
        exerciseCount = 4,
        volumeKg = 6_920.0,
    ),
)

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun HistoryScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        HistoryScreen(
            uiState = HistoryUiState(
                month = YearMonth.from(previewToday),
                today = previewToday,
                workoutDays = previewWorkouts.mapTo(HashSet()) { it.startedAt.toLocalDate() },
                workouts = previewWorkouts,
                isLoading = false,
            ),
            onEvent = {},
            onWorkoutClick = {},
        )
    }
}

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun HistoryScreenEmptyPreview() {
    FitnessLogTheme(dynamicColor = false) {
        HistoryScreen(
            uiState = HistoryUiState(month = YearMonth.from(previewToday), today = previewToday, isLoading = false),
            onEvent = {},
            onWorkoutClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun HistoryScreenLoadingPreview() {
    FitnessLogTheme(dynamicColor = false) {
        HistoryScreen(
            uiState = HistoryUiState(month = YearMonth.from(previewToday), today = previewToday),
            onEvent = {},
            onWorkoutClick = {},
        )
    }
}
