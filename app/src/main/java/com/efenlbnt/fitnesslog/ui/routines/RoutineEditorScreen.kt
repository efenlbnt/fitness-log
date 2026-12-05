package com.efenlbnt.fitnesslog.ui.routines

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.CenteredLazyColumn
import com.efenlbnt.fitnesslog.ui.components.EmptyListMessage
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.RoutineNameError
import com.efenlbnt.fitnesslog.ui.components.RoutineNameField
import com.efenlbnt.fitnesslog.ui.components.ScrollableCenteredBox
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.BackClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DeleteClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ErrorShown
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExerciseMoved
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.NameChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.SaveClicked
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * The routine editor, connected to [RoutineEditorViewModel]. Back and the close button ask before discarding
 * unsaved changes.
 *
 * @param pickedExerciseIds Result of the exercise picker, `null` if there is none. It is passed to the
 * ViewModel once, then [onPickedExerciseIdsConsumed] is called so the caller can clear it.
 * @param onClose Called once the editor is done (saved, deleted or left).
 */
@Composable
fun RoutineEditorScreen(
    pickedExerciseIds: LongArray?,
    onPickedExerciseIdsConsumed: () -> Unit,
    onAddExercisesClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineEditorViewModel = hiltViewModel(),
) {
    LaunchedEffect(pickedExerciseIds) {
        if (pickedExerciseIds != null) {
            viewModel.onEvent(ExercisesPicked(pickedExerciseIds.toList()))
            onPickedExerciseIdsConsumed()
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isClosed) {
        if (uiState.isClosed) onClose()
    }
    BackHandler(enabled = !uiState.isClosed) { viewModel.onEvent(BackClicked) }
    RoutineEditorScreen(
        uiState = uiState,
        name = viewModel.name,
        exercises = viewModel.exercises,
        onEvent = viewModel::onEvent,
        onAddExercisesClick = onAddExercisesClick,
        modifier = modifier,
    )
}

/**
 * @param name Name field text and [exercises] the rows, passed separately from [uiState] because they must come
 * from state that updates synchronously with typing and dragging.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
    uiState: RoutineEditorUiState,
    name: String,
    exercises: List<RoutineExerciseRow>,
    onEvent: (RoutineEditorUiEvent) -> Unit,
    onAddExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEditable = !uiState.isLoading && !uiState.isMissing
    val snackbarHostState = remember { SnackbarHostState() }
    if (uiState.writeFailed) {
        val errorText = stringResource(R.string.error_generic)
        LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar(message = errorText)
            onEvent(ErrorShown)
        }
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (uiState.isNew) {
                                R.string.routine_editor_title_new
                            } else {
                                R.string.routine_editor_title_edit
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onEvent(BackClicked) }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.routine_editor_close),
                        )
                    }
                },
                actions = {
                    if (isEditable) {
                        TextButton(onClick = { onEvent(SaveClicked) }, enabled = !uiState.isSaving) {
                            Text(text = stringResource(R.string.routine_editor_save))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .fillMaxSize()
        when {
            uiState.isLoading -> Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            uiState.isMissing -> ScrollableCenteredBox(modifier = contentModifier) {
                PlaceholderContent(
                    icon = Icons.Filled.Warning,
                    title = stringResource(R.string.routine_editor_missing_title),
                    description = stringResource(R.string.routine_editor_missing_description),
                )
            }

            else -> RoutineEditorContent(
                uiState = uiState,
                name = name,
                exercises = exercises,
                onEvent = onEvent,
                onAddExercisesClick = onAddExercisesClick,
                modifier = contentModifier,
            )
        }
    }

    RoutineEditorDialogHost(dialog = uiState.dialog, onEvent = onEvent)
}

@Composable
private fun RoutineEditorContent(
    uiState: RoutineEditorUiState,
    name: String,
    exercises: List<RoutineExerciseRow>,
    onEvent: (RoutineEditorUiEvent) -> Unit,
    onAddExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        // Only exercise rows have Long keys; the other items (name, buttons) are not move targets.
        val fromKey = from.key as? Long
        val toKey = to.key as? Long
        if (fromKey != null && toKey != null) onEvent(ExerciseMoved(fromKey, toKey))
    }
    CenteredLazyColumn(
        modifier = modifier.imePadding(),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "name") {
            RoutineNameField(
                name = name,
                error = uiState.nameError,
                onNameChange = { onEvent(NameChanged(it)) },
                onDone = { keyboardController?.hide() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "exercises-title") {
            Text(
                text = stringResource(R.string.routine_editor_exercises_title),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (exercises.isEmpty()) {
            item(key = "no-exercises") {
                EmptyListMessage(
                    icon = Icons.Filled.Add,
                    title = stringResource(R.string.routine_editor_no_exercises_title),
                    description = stringResource(R.string.routine_editor_no_exercises),
                    isError = uiState.showNoExercisesError,
                )
            }
        }
        itemsIndexed(items = exercises, key = { _, row -> row.key }) { index, row ->
            ReorderableItem(state = reorderState, key = row.key) { isDragging ->
                RoutineExerciseCard(
                    row = row,
                    isDragging = isDragging,
                    onMoveUp = exercises.getOrNull(index - 1)?.let { above ->
                        { onEvent(ExerciseMoved(row.key, above.key)) }
                    },
                    onMoveDown = exercises.getOrNull(index + 1)?.let { below ->
                        { onEvent(ExerciseMoved(row.key, below.key)) }
                    },
                    defaultRestSec = uiState.defaultRestSec,
                    onEvent = onEvent,
                    dragHandleModifier = Modifier.draggableHandle(),
                )
            }
        }
        item(key = "add-exercise") {
            OutlinedButton(onClick = onAddExercisesClick, modifier = Modifier.fillMaxWidth()) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Text(
                    text = stringResource(R.string.routine_editor_add_exercise),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        if (!uiState.isNew) {
            item(key = "delete") {
                TextButton(
                    onClick = { onEvent(DeleteClicked) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    enabled = !uiState.isSaving,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(imageVector = Icons.Filled.Delete, contentDescription = null)
                    Text(
                        text = stringResource(R.string.routine_editor_delete),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

private val previewRows = listOf(
    RoutineExerciseRow(key = 1, exerciseId = 1, name = "Bench Press", targetSets = 4, reps = "8", rest = "120"),
    RoutineExerciseRow(key = 2, exerciseId = 2, name = "Overhead Press", targetSets = 3, reps = "10"),
    RoutineExerciseRow(key = 3, exerciseId = 3, name = "Plank", targetSets = 3, showsReps = false),
)

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun RoutineEditorNewPreview() {
    FitnessLogTheme(dynamicColor = false) {
        RoutineEditorScreen(
            uiState = RoutineEditorUiState(isNew = true),
            name = "",
            exercises = emptyList(),
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun RoutineEditorFilledPreview() {
    FitnessLogTheme(dynamicColor = false) {
        RoutineEditorScreen(
            uiState = RoutineEditorUiState(isNew = false),
            name = "Push Day",
            exercises = previewRows,
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun RoutineEditorErrorPreview() {
    FitnessLogTheme(dynamicColor = false) {
        RoutineEditorScreen(
            uiState = RoutineEditorUiState(isNew = true, nameError = RoutineNameError.BLANK),
            name = "",
            exercises = listOf(
                RoutineExerciseRow(key = 1, exerciseId = 1, name = "Squat", targetSets = 5, reps = "0", rest = "900"),
            ),
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun RoutineEditorNoExercisesErrorPreview() {
    FitnessLogTheme(dynamicColor = false) {
        RoutineEditorScreen(
            uiState = RoutineEditorUiState(isNew = true, showNoExercisesError = true),
            name = "Leg Day",
            exercises = emptyList(),
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}

@PreviewLightDark
@PreviewWideLightDark
@Composable
private fun RoutineEditorMissingPreview() {
    FitnessLogTheme(dynamicColor = false) {
        RoutineEditorScreen(
            uiState = RoutineEditorUiState(isNew = false, isMissing = true),
            name = "",
            exercises = emptyList(),
            onEvent = {},
            onAddExercisesClick = {},
        )
    }
}
