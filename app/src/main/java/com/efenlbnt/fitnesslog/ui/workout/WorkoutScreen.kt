package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.usecase.SetField
import com.efenlbnt.fitnesslog.ui.restalarm.ExactAlarmRationaleEffect
import com.efenlbnt.fitnesslog.ui.restalarm.rememberNotificationPermissionThen
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DiscardClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.FinishClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.StartClicked
import java.time.Duration
import java.time.Instant

/**
 * The workout tab, connected to [WorkoutViewModel].
 *
 * @param pickedExerciseIds Result of the exercise picker, `null` if there is none. It is passed to the
 * ViewModel once, then [onPickedExerciseIdsConsumed] is called so the caller can clear it.
 */
@Composable
fun WorkoutScreen(
    pickedExerciseIds: LongArray?,
    onPickedExerciseIdsConsumed: () -> Unit,
    onAddExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutViewModel = hiltViewModel(),
) {
    LaunchedEffect(pickedExerciseIds) {
        if (pickedExerciseIds != null) {
            viewModel.onEvent(ExercisesPicked(pickedExerciseIds.toList()))
            onPickedExerciseIdsConsumed()
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ExactAlarmRationaleEffect(snackbarHostState = snackbarHostState)
    // The rest timer started by completing sets notifies in the background; ask for that before starting.
    val startWorkout = rememberNotificationPermissionThen { viewModel.onEvent(StartClicked) }
    WorkoutScreen(
        uiState = uiState,
        setInputs = viewModel.setInputs,
        onEvent = { event -> if (event == StartClicked) startWorkout() else viewModel.onEvent(event) },
        onAddExercisesClick = onAddExercisesClick,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
    )
}

/**
 * @param setInputs Field texts by set id, passed separately from [uiState] because text fields must be fed from
 * state that updates synchronously with typing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    uiState: WorkoutUiState,
    setInputs: Map<Long, SetInput>,
    onEvent: (WorkoutUiEvent) -> Unit,
    onAddExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = stringResource(R.string.workout_title))
                        if (uiState is WorkoutUiState.Active) ElapsedTime(startedAt = uiState.startedAt)
                    }
                },
                actions = {
                    if (uiState is WorkoutUiState.Active) {
                        FilledTonalButton(onClick = { onEvent(FinishClicked) }) {
                            Text(text = stringResource(R.string.workout_finish))
                        }
                        WorkoutMenu(onDiscardClick = { onEvent(DiscardClicked) })
                    }
                },
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .fillMaxSize()
        when (uiState) {
            WorkoutUiState.Loading -> Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is WorkoutUiState.NoActiveWorkout -> WorkoutMessage(
                icon = Icons.Filled.PlayArrow,
                title = stringResource(R.string.workout_start_title),
                description = stringResource(R.string.workout_start_description),
                buttonText = stringResource(R.string.workout_start),
                buttonEnabled = !uiState.isStarting,
                onButtonClick = { onEvent(StartClicked) },
                modifier = contentModifier,
            )

            is WorkoutUiState.Active -> if (uiState.exercises.isEmpty()) {
                WorkoutMessage(
                    icon = Icons.Filled.Add,
                    title = stringResource(R.string.workout_no_exercises_title),
                    description = stringResource(R.string.workout_no_exercises_description),
                    buttonText = stringResource(R.string.workout_add_exercises),
                    buttonEnabled = true,
                    onButtonClick = onAddExercisesClick,
                    modifier = contentModifier,
                )
            } else {
                ActiveWorkoutContent(
                    exercises = uiState.exercises,
                    setInputs = setInputs,
                    onEvent = onEvent,
                    onAddExercisesClick = onAddExercisesClick,
                    modifier = contentModifier,
                )
            }
        }
    }

    if (uiState is WorkoutUiState.Active) WorkoutDialogHost(dialog = uiState.dialog, onEvent = onEvent)
}

@Composable
private fun WorkoutMenu(onDiscardClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.workout_more_options),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_discard)) },
                onClick = {
                    expanded = false
                    onDiscardClick()
                },
                leadingIcon = { Icon(imageVector = Icons.Filled.Delete, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun ActiveWorkoutContent(
    exercises: List<ActiveExerciseUi>,
    setInputs: Map<Long, SetInput>,
    onEvent: (WorkoutUiEvent) -> Unit,
    onAddExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(items = exercises, key = { it.workoutExerciseId }) { exercise ->
            ExerciseCard(exercise = exercise, setInputs = setInputs, onEvent = onEvent)
        }
        item(key = "add-exercises") {
            Button(onClick = onAddExercisesClick, modifier = Modifier.fillMaxWidth()) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Text(text = stringResource(R.string.workout_add_exercises), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Centered icon, title, description and a call-to-action button. */
@Composable
private fun WorkoutMessage(
    icon: ImageVector,
    title: String,
    description: String,
    buttonText: String,
    buttonEnabled: Boolean,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onButtonClick, enabled = buttonEnabled, modifier = Modifier.padding(top = 16.dp)) {
            Text(text = buttonText)
        }
    }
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
    6L to SetInput(duration = "75"),
)

@PreviewLightDark
@Composable
private fun WorkoutScreenActivePreview() {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutScreen(
            uiState = WorkoutUiState.Active(
                workoutId = 1,
                startedAt = Instant.now().minus(Duration.ofMinutes(42)),
                exercises = previewExercises,
            ),
            setInputs = previewInputs,
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun WorkoutScreenStartPreview() {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutScreen(
            uiState = WorkoutUiState.NoActiveWorkout(),
            setInputs = emptyMap(),
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun WorkoutScreenNoExercisesPreview() {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutScreen(
            uiState = WorkoutUiState.Active(workoutId = 1, startedAt = Instant.now(), exercises = emptyList()),
            setInputs = emptyMap(),
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun WorkoutScreenFinishDialogPreview() {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutScreen(
            uiState = WorkoutUiState.Active(
                workoutId = 1,
                startedAt = Instant.now(),
                exercises = previewExercises,
                dialog = WorkoutDialog.ConfirmFinish(incompleteSetCount = 3),
            ),
            setInputs = previewInputs,
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}
