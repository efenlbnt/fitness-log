package com.efenlbnt.fitnesslog.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.ui.components.rememberSyncedTextFieldState
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorDeleteClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorDismissed
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorEquipmentChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorMuscleGroupChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorNameChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorSaveClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorTypeChanged
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

/**
 * Add/edit custom exercise sheet, shown while [state] is non-null. Form state lives in [state] and [name] (the
 * name field text, kept outside [state] so the text field updates synchronously); only the delete confirmation
 * dialog's visibility is kept locally.
 *
 * When [state] becomes `null` (saved, deleted or dismissed) the last form stays on screen until the hide
 * animation finishes, so the sheet slides out instead of disappearing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseEditorSheet(
    state: ExerciseEditorState?,
    name: String,
    onEvent: (ExerciseLibraryUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastState by remember { mutableStateOf(state) }
    if (state != null) {
        SideEffect { lastState = state }
    }
    val currentState by rememberUpdatedState(state)
    // Open straight to full height: the form is short and the keyboard needs the room.
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    if (state == null) {
        LaunchedEffect(Unit) {
            sheetState.hide()
            lastState = null
        }
    }
    val shownState = state ?: lastState ?: return

    ModalBottomSheet(
        // Scrim tap / back / swipe: the editor is still open, so close it. A programmatic hide after the editor
        // has already closed must not send a second dismiss.
        onDismissRequest = { if (currentState != null) onEvent(EditorDismissed) },
        modifier = modifier,
        sheetState = sheetState,
    ) {
        var isDeleteConfirmationVisible by rememberSaveable { mutableStateOf(false) }
        ExerciseEditorContent(
            state = shownState,
            name = name,
            onEvent = onEvent,
            onDeleteClick = { isDeleteConfirmationVisible = true },
        )
        if (isDeleteConfirmationVisible) {
            DeleteExerciseDialog(
                onConfirm = {
                    isDeleteConfirmationVisible = false
                    onEvent(EditorDeleteClicked)
                },
                onDismiss = { isDeleteConfirmationVisible = false },
            )
        }
    }
}

@Composable
private fun ExerciseEditorContent(
    state: ExerciseEditorState,
    name: String,
    onEvent: (ExerciseLibraryUiEvent) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEditMode = state.mode is ExerciseEditorMode.Edit
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(
                if (isEditMode) R.string.exercises_editor_title_edit else R.string.exercises_editor_title_add,
            ),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        ExerciseNameField(
            name = name,
            error = state.nameError,
            onNameChange = { onEvent(EditorNameChanged(it)) },
        )
        SingleChoiceChipGroup(
            label = stringResource(R.string.exercises_editor_muscle_group_label),
            options = MuscleGroup.entries,
            selected = state.muscleGroup,
            optionLabelRes = MuscleGroup::labelRes,
            onSelect = { onEvent(EditorMuscleGroupChanged(it)) },
            errorText = if (state.isMuscleGroupMissing) {
                stringResource(R.string.exercises_editor_muscle_group_missing)
            } else {
                null
            },
        )
        SingleChoiceChipGroup(
            label = stringResource(R.string.exercises_editor_equipment_label),
            options = Equipment.entries,
            selected = state.equipment,
            optionLabelRes = Equipment::labelRes,
            onSelect = { onEvent(EditorEquipmentChanged(it)) },
            errorText = if (state.isEquipmentMissing) {
                stringResource(R.string.exercises_editor_equipment_missing)
            } else {
                null
            },
        )
        SingleChoiceChipGroup(
            label = stringResource(R.string.exercises_editor_type_label),
            options = ExerciseType.entries,
            selected = state.type,
            optionLabelRes = ExerciseType::labelRes,
            onSelect = { onEvent(EditorTypeChanged(it)) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isEditMode) {
                TextButton(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(text = stringResource(R.string.exercises_editor_delete))
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Button(onClick = { onEvent(EditorSaveClicked) }) {
                Text(text = stringResource(R.string.exercises_editor_save))
            }
        }
    }
}

@Composable
private fun ExerciseNameField(
    name: String,
    error: ExerciseNameError?,
    onNameChange: (String) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val errorText = when (error) {
        ExerciseNameError.BLANK -> stringResource(R.string.exercises_editor_name_error_blank)

        ExerciseNameError.TOO_LONG ->
            stringResource(R.string.exercises_editor_name_error_too_long, EXERCISE_NAME_MAX_LENGTH)

        ExerciseNameError.DUPLICATE -> stringResource(R.string.exercises_editor_name_error_duplicate)

        null -> null
    }
    OutlinedTextField(
        state = rememberSyncedTextFieldState(name, onNameChange),
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = stringResource(R.string.exercises_editor_name_label)) },
        supportingText = {
            Row {
                Text(text = errorText.orEmpty(), modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(
                        R.string.exercises_editor_name_counter,
                        name.trim().length,
                        EXERCISE_NAME_MAX_LENGTH,
                    ),
                )
            }
        },
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        onKeyboardAction = { keyboardController?.hide() },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

/** Labelled single-select chip group; all options stay visible so one tap picks a value. */
@Composable
private fun <T> SingleChoiceChipGroup(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabelRes: (T) -> Int,
    onSelect: (T) -> Unit,
    errorText: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    label = { Text(text = stringResource(optionLabelRes(option))) },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
        if (errorText != null) {
            Text(
                text = errorText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun DeleteExerciseDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(text = stringResource(R.string.exercises_editor_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.exercises_delete_dialog_cancel))
            }
        },
        title = { Text(text = stringResource(R.string.exercises_delete_dialog_title)) },
        text = { Text(text = stringResource(R.string.exercises_delete_dialog_text)) },
    )
}

@Composable
private fun ExerciseEditorPreview(state: ExerciseEditorState, name: String = "") {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            ExerciseEditorContent(state = state, name = name, onEvent = {}, onDeleteClick = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun ExerciseEditorAddPreview() {
    ExerciseEditorPreview(state = ExerciseEditorState(mode = ExerciseEditorMode.Add))
}

@PreviewLightDark
@Composable
private fun ExerciseEditorErrorPreview() {
    ExerciseEditorPreview(
        state = ExerciseEditorState(
            mode = ExerciseEditorMode.Add,
            nameError = ExerciseNameError.DUPLICATE,
            isMuscleGroupMissing = true,
            isEquipmentMissing = true,
        ),
        name = "Bench Press",
    )
}

@PreviewLightDark
@Composable
private fun ExerciseEditorEditPreview() {
    ExerciseEditorPreview(
        state = ExerciseEditorState(
            mode = ExerciseEditorMode.Edit(exerciseId = 3),
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.DUMBBELL,
            type = ExerciseType.WEIGHT_REPS,
        ),
        name = "Floor Press",
    )
}
