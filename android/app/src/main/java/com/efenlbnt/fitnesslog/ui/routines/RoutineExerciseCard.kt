package com.efenlbnt.fitnesslog.ui.routines

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.DEFAULT_REST_SEC
import com.efenlbnt.fitnesslog.ui.components.rememberSyncedTextFieldState
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExerciseRemoved
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.RestChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.TargetRepsChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.TargetSetsChanged
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

/**
 * An exercise of the routine editor: drag handle, name, remove button, target sets stepper and the optional
 * target reps and rest fields.
 *
 * @param dragHandleModifier Makes the handle draggable (from the reorderable item scope).
 * @param onMoveUp Accessibility action moving the row up; `null` for the first row.
 * @param onMoveDown Accessibility action moving the row down; `null` for the last row.
 * @param defaultRestSec Rest time from the settings, shown as placeholder of an empty rest field.
 */
@Composable
internal fun RoutineExerciseCard(
    row: RoutineExerciseRow,
    isDragging: Boolean,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    defaultRestSec: Int,
    onEvent: (RoutineEditorUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
) {
    val elevation by animateDpAsState(targetValue = if (isDragging) 8.dp else 1.dp, label = "drag elevation")
    Card(modifier = modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = elevation)) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DragHandle(
                exerciseName = row.name,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                modifier = dragHandleModifier,
            )
            Text(
                text = row.name,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = { onEvent(ExerciseRemoved(row.key)) }) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.routine_editor_remove_exercise, row.name),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LabeledControl(label = stringResource(R.string.routine_editor_sets)) {
                SetsStepper(
                    targetSets = row.targetSets,
                    onChange = { onEvent(TargetSetsChanged(row.key, it)) },
                )
            }
            if (row.showsReps) {
                LabeledControl(label = stringResource(R.string.routine_editor_reps), modifier = Modifier.weight(1f)) {
                    NumberField(
                        value = row.reps,
                        onValueChange = { onEvent(TargetRepsChanged(row.key, it)) },
                        description = stringResource(R.string.routine_editor_field_reps, row.name),
                        isError = !row.isRepsValid,
                        range = TARGET_REPS_RANGE,
                    )
                }
            } else {
                // Duration exercises have no target reps; the rest field stays in its column.
                Spacer(modifier = Modifier.weight(1f))
            }
            LabeledControl(label = stringResource(R.string.routine_editor_rest), modifier = Modifier.weight(1f)) {
                NumberField(
                    value = row.rest,
                    onValueChange = { onEvent(RestChanged(row.key, it)) },
                    description = stringResource(R.string.routine_editor_field_rest, row.name),
                    isError = !row.isRestValid,
                    range = REST_SEC_RANGE,
                    placeholder = defaultRestSec.toString(),
                )
            }
        }
    }
}

/** Drag handle; TalkBack users reorder with its "move up" / "move down" actions instead. */
@Composable
private fun DragHandle(
    exerciseName: String,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.routine_editor_reorder, exerciseName)
    val moveUpLabel = stringResource(R.string.routine_editor_move_up)
    val moveDownLabel = stringResource(R.string.routine_editor_move_down)
    Box(
        modifier = modifier
            .size(48.dp)
            .semantics {
                contentDescription = description
                customActions = listOfNotNull(
                    onMoveUp?.let { moveAction(moveUpLabel, it) },
                    onMoveDown?.let { moveAction(moveDownLabel, it) },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = DragHandleIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun moveAction(label: String, move: () -> Unit) = CustomAccessibilityAction(label) {
    move()
    true
}

/** Small caption above a control. */
@Composable
private fun LabeledControl(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun SetsStepper(targetSets: Int, onChange: (Int) -> Unit) {
    // Same height as the text fields next to it.
    Row(modifier = Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        StepperButton(
            onClick = { onChange(targetSets - 1) },
            enabled = targetSets > TARGET_SETS_RANGE.first,
            iconDescription = stringResource(R.string.routine_editor_decrease_sets),
            isIncrease = false,
        )
        Text(
            text = targetSets.toString(),
            modifier = Modifier.widthIn(min = 24.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        StepperButton(
            onClick = { onChange(targetSets + 1) },
            enabled = targetSets < TARGET_SETS_RANGE.last,
            iconDescription = stringResource(R.string.routine_editor_increase_sets),
            isIncrease = true,
        )
    }
}

@Composable
private fun StepperButton(onClick: () -> Unit, enabled: Boolean, iconDescription: String, isIncrease: Boolean) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(imageVector = if (isIncrease) Icons.Filled.Add else RemoveIcon, contentDescription = iconDescription)
    }
}

/** Rejects edits the ViewModel would not take, so the field never shows them. */
private val NumberInputTransformation = InputTransformation {
    if (!isNumberFieldText(asCharSequence())) revertAllChanges()
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    description: String,
    isError: Boolean,
    range: IntRange,
    placeholder: String? = null,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        state = rememberSyncedTextFieldState(value, onValueChange),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
        placeholder = placeholder?.let { { Text(text = it) } },
        supportingText = if (isError) {
            { Text(text = stringResource(R.string.routine_editor_range, range.first, range.last)) }
        } else {
            null
        },
        isError = isError,
        inputTransformation = NumberInputTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = { keyboardController?.hide() },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@PreviewLightDark
@Composable
private fun RoutineExerciseCardPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RoutineExerciseCard(
                row = RoutineExerciseRow(key = 1, exerciseId = 1, name = "Bench Press", targetSets = 3, reps = "8"),
                isDragging = false,
                onMoveUp = null,
                onMoveDown = {},
                defaultRestSec = DEFAULT_REST_SEC,
                onEvent = {},
            )
            RoutineExerciseCard(
                row = RoutineExerciseRow(
                    key = 2,
                    exerciseId = 2,
                    name = "Plank",
                    targetSets = 10,
                    showsReps = false,
                    rest = "900",
                ),
                isDragging = true,
                onMoveUp = {},
                onMoveDown = null,
                defaultRestSec = DEFAULT_REST_SEC,
                onEvent = {},
            )
        }
    }
}
