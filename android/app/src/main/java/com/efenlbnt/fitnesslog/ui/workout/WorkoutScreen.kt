package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.ScrollableCenteredBox
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.restalarm.ExactAlarmRationaleEffect
import com.efenlbnt.fitnesslog.ui.restalarm.rememberNotificationPermissionThen
import com.efenlbnt.fitnesslog.ui.routines.RoutineSummaryUi
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DiscardClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.FinishClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartRoutineClicked
import java.time.Duration
import java.time.Instant

/**
 * The workout tab, connected to [ActiveWorkoutViewModel] (the workout in progress) and [WorkoutStartViewModel] (the
 * start screen). Workouts finished by the former are passed on to the latter.
 *
 * @param pickedExerciseIds Result of the exercise picker, `null` if there is none. It is passed to the
 * ViewModel once, then [onPickedExerciseIdsConsumed] is called so the caller can clear it.
 */
@Composable
fun WorkoutScreen(
    pickedExerciseIds: LongArray?,
    onPickedExerciseIdsConsumed: () -> Unit,
    onAddExercisesClick: () -> Unit,
    onNewRoutineClick: () -> Unit,
    onEditRoutineClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    activeViewModel: ActiveWorkoutViewModel = hiltViewModel(),
    startViewModel: WorkoutStartViewModel = hiltViewModel(),
) {
    LaunchedEffect(pickedExerciseIds) {
        if (pickedExerciseIds != null) {
            activeViewModel.onEvent(ExercisesPicked(pickedExerciseIds.toList()))
            onPickedExerciseIdsConsumed()
        }
    }
    LaunchedEffect(activeViewModel, startViewModel) {
        activeViewModel.finishedWorkouts.collect(startViewModel::onEvent)
    }
    val activeState by activeViewModel.uiState.collectAsStateWithLifecycle()
    val startState by startViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ExactAlarmRationaleEffect(snackbarHostState = snackbarHostState)
    // The rest timer started by completing sets notifies in the background; ask for that before starting. The
    // routine to start (null: an empty workout) is saved in case the activity is recreated during the request.
    var pendingRoutineId by rememberSaveable { mutableStateOf<Long?>(null) }
    val startWorkout = rememberNotificationPermissionThen {
        startViewModel.onEvent(pendingRoutineId?.let(::StartRoutineClicked) ?: StartClicked)
    }
    WorkoutScreen(
        activeState = activeState,
        startState = startState,
        setInputs = activeViewModel.setInputs,
        routineName = startViewModel.routineName,
        onActiveEvent = activeViewModel::onEvent,
        onStartEvent = { event ->
            when (event) {
                StartClicked, is StartRoutineClicked -> {
                    pendingRoutineId = (event as? StartRoutineClicked)?.routineId
                    startWorkout()
                }

                else -> startViewModel.onEvent(event)
            }
        },
        onAddExercisesClick = onAddExercisesClick,
        onNewRoutineClick = onNewRoutineClick,
        onEditRoutineClick = onEditRoutineClick,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
    )
}

/**
 * Shows the start screen ([startState]) while [activeState] has no workout in progress, otherwise the workout.
 *
 * @param setInputs Field texts by set id, passed separately from [activeState] because text fields must be fed from
 * state that updates synchronously with typing.
 * @param routineName Text of the name field in [SaveAsRoutineDialog], passed separately for the same reason.
 */
@Composable
fun WorkoutScreen(
    activeState: ActiveWorkoutUiState,
    startState: WorkoutStartUiState,
    setInputs: Map<Long, SetInput>,
    routineName: String,
    onActiveEvent: (ActiveWorkoutUiEvent) -> Unit,
    onStartEvent: (WorkoutStartUiEvent) -> Unit,
    onAddExercisesClick: () -> Unit,
    onNewRoutineClick: () -> Unit,
    onEditRoutineClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val active = activeState as? ActiveWorkoutUiState.Active
    val isStartScreen = activeState == ActiveWorkoutUiState.NoActiveWorkout
    // The celebration comes first; the "workout saved" snackbar (offering "save as routine") once it is closed.
    if (isStartScreen && startState.celebration == null) {
        startState.userMessage?.let { message ->
            UserMessageEffect(message = message, snackbarHostState = snackbarHostState, onEvent = onStartEvent)
        }
    }
    if (active?.writeFailed == true) {
        WriteErrorEffect(snackbarHostState = snackbarHostState, onEvent = onActiveEvent)
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = { WorkoutTopBar(active = active, onEvent = onActiveEvent) },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .fillMaxSize()
        when (activeState) {
            ActiveWorkoutUiState.Loading -> Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            ActiveWorkoutUiState.NoActiveWorkout -> WorkoutStartContent(
                uiState = startState,
                onEvent = onStartEvent,
                onNewRoutineClick = onNewRoutineClick,
                onEditRoutineClick = onEditRoutineClick,
                modifier = contentModifier,
            )

            is ActiveWorkoutUiState.Active -> if (activeState.exercises.isEmpty()) {
                ScrollableCenteredBox(modifier = contentModifier) {
                    WorkoutMessage(
                        icon = Icons.Filled.Add,
                        title = stringResource(R.string.workout_no_exercises_title),
                        description = stringResource(R.string.workout_no_exercises_description),
                        buttonText = stringResource(R.string.workout_add_exercises),
                        buttonEnabled = true,
                        onButtonClick = onAddExercisesClick,
                    )
                }
            } else {
                ActiveWorkoutContent(
                    exercises = activeState.exercises,
                    setInputs = setInputs,
                    onEvent = onActiveEvent,
                    onAddExercisesClick = onAddExercisesClick,
                    modifier = contentModifier,
                )
            }
        }
    }

    WorkoutScreenDialogs(
        activeState = activeState,
        startState = startState,
        routineName = routineName,
        onActiveEvent = onActiveEvent,
        onStartEvent = onStartEvent,
    )
}

/** Title "Workout", or while a workout is in progress its name, elapsed time, "Finish" and a menu to discard it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutTopBar(active: ActiveWorkoutUiState.Active?, onEvent: (ActiveWorkoutUiEvent) -> Unit) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = active?.name ?: stringResource(R.string.workout_title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (active != null) ElapsedTime(startedAt = active.startedAt)
            }
        },
        actions = {
            if (active != null) {
                FilledTonalButton(onClick = { onEvent(FinishClicked) }) {
                    Text(text = stringResource(R.string.workout_finish))
                }
                WorkoutMenu(onDiscardClick = { onEvent(DiscardClicked) })
            }
        },
    )
}

private val previewExercises = listOf(
    ActiveExerciseUi(
        workoutExerciseId = 1,
        name = "Bench Press",
        type = ExerciseType.WEIGHT_REPS,
        sets = listOf(
            SetRowUi(
                setId = 1,
                number = 1,
                completed = true,
                previous = WorkoutSet(order = 0, weightKg = 80.0, reps = 8, completed = true),
                hint = WorkoutSet(order = 0, weightKg = 80.0, reps = 8, completed = true),
            ),
            SetRowUi(
                setId = 2,
                number = 2,
                completed = false,
                previous = WorkoutSet(order = 1, weightKg = 80.0, reps = 6, completed = true),
                hint = WorkoutSet(order = 1, weightKg = 80.0, reps = 6, completed = true),
            ),
            SetRowUi(
                setId = 3,
                number = 3,
                completed = false,
                previous = null,
                hint = WorkoutSet(order = 2),
                missingFields = setOf(SetField.WEIGHT, SetField.REPS),
            ),
        ),
    ),
    ActiveExerciseUi(
        workoutExerciseId = 2,
        name = "Pull-up",
        type = ExerciseType.BODYWEIGHT_REPS,
        sets = listOf(
            SetRowUi(
                setId = 4,
                number = 1,
                completed = false,
                previous = WorkoutSet(order = 0, weightKg = 10.0, reps = 6, completed = true),
                hint = WorkoutSet(order = 0, weightKg = 10.0, reps = 6, completed = true),
            ),
            SetRowUi(
                setId = 5,
                number = 2,
                completed = false,
                previous = WorkoutSet(order = 1, reps = 8, completed = true),
                hint = WorkoutSet(order = 1, reps = 8, completed = true),
            ),
        ),
    ),
    ActiveExerciseUi(
        workoutExerciseId = 3,
        name = "Plank",
        type = ExerciseType.DURATION,
        sets = listOf(
            SetRowUi(
                setId = 6,
                number = 1,
                completed = true,
                previous = WorkoutSet(order = 0, durationSec = 60, completed = true),
                hint = WorkoutSet(order = 0, durationSec = 60, completed = true),
            ),
        ),
    ),
)

private val previewInputs = mapOf(
    1L to SetInput(weight = "82.5", reps = "8"),
    2L to SetInput(weight = "82.5"),
    6L to SetInput(durationMinutes = "1", durationSeconds = "15"),
)

/** [WorkoutScreen] with no-op callbacks, for previews. */
@Composable
private fun WorkoutScreenPreviewContent(
    activeState: ActiveWorkoutUiState,
    startState: WorkoutStartUiState = WorkoutStartUiState(),
    setInputs: Map<Long, SetInput> = emptyMap(),
) {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutScreen(
            activeState = activeState,
            startState = startState,
            setInputs = setInputs,
            routineName = "",
            onActiveEvent = {},
            onStartEvent = {},
            onAddExercisesClick = {},
            onNewRoutineClick = {},
            onEditRoutineClick = {},
        )
    }
}

private val previewActive = ActiveWorkoutUiState.Active(
    workoutId = 1,
    startedAt = Instant.now().minus(Duration.ofMinutes(42)),
    name = "Push Day",
    exercises = previewExercises,
)

private val previewRoutines = listOf(
    RoutineSummaryUi(
        id = 1,
        name = "Push Day",
        exerciseNames = listOf("Bench Press", "Overhead Press", "Dips", "Triceps Pushdown"),
    ),
    RoutineSummaryUi(id = 2, name = "Legs", exerciseNames = listOf("Squat", "Romanian Deadlift")),
)

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun WorkoutScreenActivePreview() {
    WorkoutScreenPreviewContent(activeState = previewActive, setInputs = previewInputs)
}

/** No routines yet: the routines section shows its empty state. */
@PreviewLightDark
@Composable
private fun WorkoutScreenStartPreview() {
    WorkoutScreenPreviewContent(activeState = ActiveWorkoutUiState.NoActiveWorkout)
}

@PreviewLightDark
@Composable
private fun WorkoutScreenStartLoadingPreview() {
    WorkoutScreenPreviewContent(
        activeState = ActiveWorkoutUiState.NoActiveWorkout,
        startState = WorkoutStartUiState(isLoading = true),
    )
}

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun WorkoutScreenStartWithRoutinesPreview() {
    WorkoutScreenPreviewContent(
        activeState = ActiveWorkoutUiState.NoActiveWorkout,
        startState = WorkoutStartUiState(routines = previewRoutines),
    )
}

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun WorkoutScreenNoExercisesPreview() {
    WorkoutScreenPreviewContent(
        activeState = ActiveWorkoutUiState.Active(workoutId = 1, startedAt = Instant.now(), exercises = emptyList()),
    )
}

@PreviewLightDark
@Composable
private fun WorkoutScreenFinishDialogPreview() {
    WorkoutScreenPreviewContent(
        activeState = previewActive.copy(dialog = WorkoutDialog.ConfirmFinish(incompleteSetCount = 3)),
        setInputs = previewInputs,
    )
}
