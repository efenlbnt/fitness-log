package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.ui.components.CenteredLazyColumn
import com.efenlbnt.fitnesslog.ui.components.DurationFields
import com.efenlbnt.fitnesslog.ui.components.ExerciseMenu
import com.efenlbnt.fitnesslog.ui.components.SetInputField
import com.efenlbnt.fitnesslog.ui.components.SetTableRow
import com.efenlbnt.fitnesslog.ui.components.SetValueField
import com.efenlbnt.fitnesslog.ui.components.rememberSyncedTextFieldState
import com.efenlbnt.fitnesslog.ui.components.weightFieldLabel
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.NameChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.NoteChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SetValueChanged

private val DeleteSetWidth = 48.dp

/** Edit mode: name and note fields, and per exercise the set values (minutes and seconds for durations). */
@Composable
internal fun WorkoutEditContent(
    edit: WorkoutEditState,
    name: String,
    note: String,
    exercises: List<EditExerciseRow>,
    onEvent: (WorkoutDetailUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    CenteredLazyColumn(
        modifier = modifier.imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "name") {
            OutlinedTextField(
                state = rememberSyncedTextFieldState(name) { onEvent(NameChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.workout_detail_name_label)) },
                placeholder = { Text(text = stringResource(R.string.history_workout_default_name)) },
                inputTransformation = InputTransformation.maxLengthTrim(WORKOUT_NAME_MAX_LENGTH),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )
        }
        item(key = "note") {
            OutlinedTextField(
                state = rememberSyncedTextFieldState(note) { onEvent(NoteChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.workout_detail_note_label)) },
                supportingText = {
                    Text(
                        text = stringResource(R.string.workout_detail_counter, note.length, WORKOUT_NOTE_MAX_LENGTH),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                },
                inputTransformation = InputTransformation.maxLengthTrim(WORKOUT_NOTE_MAX_LENGTH),
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        items(items = exercises, key = { it.workoutExerciseId }) { exercise ->
            EditExerciseCard(exercise = exercise, missingFields = edit.missingFields, onEvent = onEvent)
        }
    }
}

@Composable
private fun EditExerciseCard(
    exercise: EditExerciseRow,
    missingFields: Map<Long, Set<SetField>>,
    onEvent: (WorkoutDetailUiEvent) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = exercise.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            ExerciseMenu(
                exerciseName = exercise.name,
                onRemoveClick = { onEvent(RemoveExerciseClicked(exercise.workoutExerciseId)) },
            )
        }
        SetTableHeader(type = exercise.type, splitDuration = true, trailingWidth = DeleteSetWidth)
        exercise.sets.forEachIndexed { index, set ->
            // Keyed so a row's field state (focus, cursor) stays with its set when a set above is removed.
            key(set.key) {
                EditSetRowContent(
                    number = index + 1,
                    set = set,
                    type = exercise.type,
                    missingFields = missingFields[set.key].orEmpty(),
                    onEvent = onEvent,
                )
            }
        }
        TextButton(
            onClick = { onEvent(AddSetClicked(exercise.workoutExerciseId)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null)
            Text(text = stringResource(R.string.workout_add_set), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun EditSetRowContent(
    number: Int,
    set: EditSetRow,
    type: ExerciseType,
    missingFields: Set<SetField>,
    onEvent: (WorkoutDetailUiEvent) -> Unit,
) {
    SetTableRow {
        Text(
            text = number.toString(),
            modifier = Modifier.width(SetNumberColumnWidth),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        when (type) {
            ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS -> {
                SetValueField(
                    value = set.input.weight,
                    onValueChange = { onEvent(SetValueChanged(set.key, SetInputField.WEIGHT, it)) },
                    placeholder = null,
                    isError = SetField.WEIGHT in missingFields,
                    label = weightFieldLabel(type, number),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
                SetValueField(
                    value = set.input.reps,
                    onValueChange = { onEvent(SetValueChanged(set.key, SetInputField.REPS, it)) },
                    placeholder = null,
                    isError = SetField.REPS in missingFields,
                    label = stringResource(R.string.workout_field_reps, number),
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }

            ExerciseType.DURATION -> DurationFields(
                input = set.input,
                onMinutesChange = { onEvent(SetValueChanged(set.key, SetInputField.DURATION_MINUTES, it)) },
                onSecondsChange = { onEvent(SetValueChanged(set.key, SetInputField.DURATION_SECONDS, it)) },
                hintSec = null,
                isError = SetField.DURATION in missingFields,
                setNumber = number,
                fieldModifier = Modifier.weight(1f),
            )
        }
        IconButton(onClick = { onEvent(DeleteSetClicked(set.key)) }, modifier = Modifier.size(DeleteSetWidth)) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.workout_detail_delete_set, number),
            )
        }
    }
}
