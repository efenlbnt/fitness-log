package com.efenlbnt.fitnesslog.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.ScrollableCenteredBox
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.CancelEditClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.EditClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveClicked
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import java.time.Duration
import java.time.LocalDateTime

/**
 * The workout detail screen, connected to [WorkoutDetailViewModel]. Back in edit mode cancels editing (asking first
 * if there are unsaved changes).
 *
 * @param onDeleteClick Called for "Delete" in the menu; the caller leaves the screen and has the workout deleted.
 */
@Composable
fun WorkoutDetailScreen(
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = (uiState as? WorkoutDetailUiState.Loaded)?.edit != null) {
        viewModel.onEvent(CancelEditClicked)
    }
    WorkoutDetailScreen(
        uiState = uiState,
        name = viewModel.name,
        note = viewModel.note,
        exercises = viewModel.exercises,
        routineName = viewModel.routineName,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onDeleteClick = onDeleteClick,
        modifier = modifier,
    )
}

/**
 * @param name Name field text, [note] the note field text, [exercises] the edited rows and [routineName] the text of
 * the "save as routine" dialog, passed separately from [uiState] because text fields must be fed from state that
 * updates synchronously with typing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    uiState: WorkoutDetailUiState,
    name: String,
    note: String,
    exercises: List<EditExerciseRow>,
    routineName: String,
    onEvent: (WorkoutDetailUiEvent) -> Unit,
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loaded = uiState as? WorkoutDetailUiState.Loaded
    val edit = loaded?.edit
    val snackbarHostState = remember { SnackbarHostState() }
    loaded?.message?.let { message ->
        DetailMessageEffect(message = message, snackbarHostState = snackbarHostState, onEvent = onEvent)
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (edit != null) {
                TopAppBar(
                    title = { Text(text = stringResource(R.string.workout_detail_edit_title)) },
                    navigationIcon = {
                        IconButton(onClick = { onEvent(CancelEditClicked) }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.workout_detail_cancel_edit),
                            )
                        }
                    },
                    actions = {
                        TextButton(onClick = { onEvent(SaveClicked) }, enabled = !edit.isSaving) {
                            Text(text = stringResource(R.string.workout_detail_save))
                        }
                    },
                )
            } else {
                TopAppBar(
                    title = {
                        if (loaded != null) {
                            Text(
                                text = loaded.workout.name ?: stringResource(R.string.history_workout_default_name),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.workout_detail_back),
                            )
                        }
                    },
                    actions = {
                        if (loaded != null) {
                            WorkoutDetailMenu(
                                onEditClick = { onEvent(EditClicked) },
                                onSaveAsRoutineClick = { onEvent(SaveAsRoutineClicked) },
                                onDeleteClick = onDeleteClick,
                            )
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .fillMaxSize()
        when {
            uiState == WorkoutDetailUiState.Loading -> Box(
                modifier = contentModifier,
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            loaded == null -> ScrollableCenteredBox(modifier = contentModifier) {
                PlaceholderContent(
                    icon = Icons.Filled.Warning,
                    title = stringResource(R.string.workout_detail_not_found_title),
                    description = stringResource(R.string.workout_detail_not_found_description),
                )
            }

            edit != null -> WorkoutEditContent(
                edit = edit,
                name = name,
                note = note,
                exercises = exercises,
                onEvent = onEvent,
                modifier = contentModifier,
            )

            else -> WorkoutDetailContent(workout = loaded.workout, modifier = contentModifier)
        }
    }

    if (edit?.showDiscardDialog == true) DiscardChangesDialog(onEvent = onEvent)
    loaded?.saveAsRoutine?.let { dialog ->
        SaveAsRoutineDialog(name = routineName, error = dialog.nameError, onEvent = onEvent)
    }
}

@Composable
private fun WorkoutDetailMenu(onEditClick: () -> Unit, onSaveAsRoutineClick: () -> Unit, onDeleteClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.workout_more_options),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MenuItem(text = stringResource(R.string.workout_detail_edit), icon = Icons.Filled.Edit) {
                expanded = false
                onEditClick()
            }
            MenuItem(text = stringResource(R.string.workout_save_as_routine), icon = Icons.AutoMirrored.Filled.List) {
                expanded = false
                onSaveAsRoutineClick()
            }
            MenuItem(text = stringResource(R.string.workout_detail_delete), icon = Icons.Filled.Delete) {
                expanded = false
                onDeleteClick()
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text = text) },
        onClick = onClick,
        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
    )
}

@Composable
private fun DetailMessageEffect(
    message: WorkoutDetailMessage,
    snackbarHostState: SnackbarHostState,
    onEvent: (WorkoutDetailUiEvent) -> Unit,
) {
    val text = stringResource(
        when (message) {
            WorkoutDetailMessage.ROUTINE_SAVED -> R.string.workout_message_routine_saved
            WorkoutDetailMessage.NO_SETS -> R.string.workout_detail_no_sets
            WorkoutDetailMessage.MISSING_VALUES -> R.string.workout_detail_missing_values
            WorkoutDetailMessage.FAILED -> R.string.error_generic
        },
    )
    LaunchedEffect(message) {
        snackbarHostState.showSnackbar(
            message = text,
            duration = if (message == WorkoutDetailMessage.NO_SETS) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        onEvent(MessageShown)
    }
}

private val previewWorkout = WorkoutDetailUi(
    id = 1,
    name = "Push Day",
    note = "Felt strong today. Shoulder fine on the last set.",
    startedAt = LocalDateTime.of(2026, 12, 15, 18, 5),
    finishedAt = LocalDateTime.of(2026, 12, 15, 19, 17),
    duration = Duration.ofMinutes(72),
    volumeKg = 4_250.0,
    exercises = listOf(
        DetailExerciseUi(
            workoutExerciseId = 1,
            name = "Bench Press",
            type = ExerciseType.WEIGHT_REPS,
            volumeKg = 1_975.0,
            sets = listOf(
                WorkoutSet(order = 0, weightKg = 80.0, reps = 8, completed = true),
                WorkoutSet(order = 1, weightKg = 82.5, reps = 8, completed = true),
                WorkoutSet(order = 2, weightKg = 85.0, reps = 6, completed = true),
            ),
        ),
        DetailExerciseUi(
            workoutExerciseId = 2,
            name = "Pull-up",
            type = ExerciseType.BODYWEIGHT_REPS,
            volumeKg = 60.0,
            sets = listOf(
                WorkoutSet(order = 0, weightKg = 10.0, reps = 6, completed = true),
                WorkoutSet(order = 1, reps = 8, completed = true),
            ),
        ),
        DetailExerciseUi(
            workoutExerciseId = 3,
            name = "Plank",
            type = ExerciseType.DURATION,
            volumeKg = 0.0,
            sets = listOf(WorkoutSet(order = 0, durationSec = 90, completed = true)),
        ),
    ),
)

private val previewEditRows = listOf(
    EditExerciseRow(
        workoutExerciseId = 1,
        name = "Bench Press",
        type = ExerciseType.WEIGHT_REPS,
        sets = listOf(
            EditSetRow(key = 1, input = SetInput(weight = "80", reps = "8")),
            EditSetRow(key = 2, input = SetInput(weight = "82.5", reps = "8")),
            EditSetRow(key = -1, input = SetInput(reps = "6")),
        ),
    ),
    EditExerciseRow(
        workoutExerciseId = 3,
        name = "Plank",
        type = ExerciseType.DURATION,
        sets = listOf(EditSetRow(key = 6, input = SetInput(durationMinutes = "1", durationSeconds = "30"))),
    ),
)

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun WorkoutDetailScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutDetailScreen(
            uiState = WorkoutDetailUiState.Loaded(workout = previewWorkout),
            name = "",
            note = "",
            exercises = emptyList(),
            routineName = "",
            onEvent = {},
            onBackClick = {},
            onDeleteClick = {},
        )
    }
}

/** Weights, volumes and column headers converted from the stored kg to lb. */
@PreviewLightDark
@Composable
private fun WorkoutDetailScreenPoundsPreview() {
    FitnessLogTheme(dynamicColor = false) {
        CompositionLocalProvider(LocalWeightUnit provides WeightUnit.LB) {
            WorkoutDetailScreen(
                uiState = WorkoutDetailUiState.Loaded(workout = previewWorkout),
                name = "",
                note = "",
                exercises = emptyList(),
                routineName = "",
                onEvent = {},
                onBackClick = {},
                onDeleteClick = {},
            )
        }
    }
}

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun WorkoutDetailScreenEditPreview() {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutDetailScreen(
            uiState = WorkoutDetailUiState.Loaded(
                workout = previewWorkout,
                edit = WorkoutEditState(missingFields = mapOf(-1L to setOf(SetField.WEIGHT))),
            ),
            name = "Push Day",
            note = "Felt strong today.",
            exercises = previewEditRows,
            routineName = "",
            onEvent = {},
            onBackClick = {},
            onDeleteClick = {},
        )
    }
}

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun WorkoutDetailScreenNotFoundPreview() {
    FitnessLogTheme(dynamicColor = false) {
        WorkoutDetailScreen(
            uiState = WorkoutDetailUiState.NotFound,
            name = "",
            note = "",
            exercises = emptyList(),
            routineName = "",
            onEvent = {},
            onBackClick = {},
            onDeleteClick = {},
        )
    }
}
