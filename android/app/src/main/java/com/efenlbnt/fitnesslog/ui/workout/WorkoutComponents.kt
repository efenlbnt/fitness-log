package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.ui.components.DurationFields
import com.efenlbnt.fitnesslog.ui.components.ExerciseMenu
import com.efenlbnt.fitnesslog.ui.components.HeaderCell
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.components.SetTableRow
import com.efenlbnt.fitnesslog.ui.components.SetValueField
import com.efenlbnt.fitnesslog.ui.components.formatDuration
import com.efenlbnt.fitnesslog.ui.components.formatWeight
import com.efenlbnt.fitnesslog.ui.components.weightColumnLabel
import com.efenlbnt.fitnesslog.ui.components.weightFieldLabel
import com.efenlbnt.fitnesslog.ui.components.weightText
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DurationMinutesChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DurationSecondsChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RepsChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.WeightChanged
import java.util.Locale

/** Column widths of the set table; the "Previous" column takes the remaining space. */
private val SetNumberWidth = 48.dp
private val FieldWidth = 64.dp
private val CheckWidth = 48.dp

private const val COMPLETED_ROW_ALPHA = 0.5f

@Composable
internal fun ExerciseCard(
    exercise: ActiveExerciseUi,
    setInputs: Map<Long, SetInput>,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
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
        SetTableHeader(type = exercise.type)
        exercise.sets.forEach { set ->
            // Keyed so a row's field state (focus, cursor) stays with its set when a set above is removed.
            key(set.setId) {
                SetRow(
                    set = set,
                    type = exercise.type,
                    input = setInputs[set.setId] ?: SetInput(),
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
private fun SetTableHeader(type: ExerciseType) {
    SetTableRow(modifier = Modifier.padding(top = 4.dp)) {
        HeaderCell(text = stringResource(R.string.workout_column_set), modifier = Modifier.width(SetNumberWidth))
        HeaderCell(text = stringResource(R.string.workout_column_previous), modifier = Modifier.weight(1f))
        when (type) {
            ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS -> {
                HeaderCell(text = weightColumnLabel(type), modifier = Modifier.width(FieldWidth))
                HeaderCell(text = stringResource(R.string.workout_column_reps), modifier = Modifier.width(FieldWidth))
            }

            ExerciseType.DURATION -> {
                HeaderCell(
                    text = stringResource(R.string.workout_column_minutes),
                    modifier = Modifier.width(FieldWidth),
                )
                HeaderCell(
                    text = stringResource(R.string.workout_column_seconds),
                    modifier = Modifier.width(FieldWidth),
                )
            }
        }
        Box(modifier = Modifier.width(CheckWidth))
    }
}

@Composable
private fun SetRow(
    set: SetRowUi,
    type: ExerciseType,
    input: SetInput,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val unit = LocalWeightUnit.current
    val rowColor = if (set.completed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = COMPLETED_ROW_ALPHA)
    } else {
        Color.Transparent
    }
    SetTableRow(modifier = Modifier.background(rowColor)) {
        SetNumber(number = set.number, onDeleteClick = { onEvent(DeleteSetClicked(set.setId)) })
        Text(
            text = previousText(set.previous, type, unit, locale),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        when (type) {
            ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS -> {
                SetValueField(
                    value = input.weight,
                    onValueChange = { onEvent(WeightChanged(set.setId, it)) },
                    placeholder = set.hint?.weightKg?.let { formatWeight(it, unit, locale) },
                    isError = SetField.WEIGHT in set.missingFields,
                    label = weightFieldLabel(type, set.number),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.width(FieldWidth),
                )
                SetValueField(
                    value = input.reps,
                    onValueChange = { onEvent(RepsChanged(set.setId, it)) },
                    placeholder = set.hint?.reps?.toString(),
                    isError = SetField.REPS in set.missingFields,
                    label = stringResource(R.string.workout_field_reps, set.number),
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.width(FieldWidth),
                )
            }

            ExerciseType.DURATION -> DurationFields(
                input = input,
                onMinutesChange = { onEvent(DurationMinutesChanged(set.setId, it)) },
                onSecondsChange = { onEvent(DurationSecondsChanged(set.setId, it)) },
                hintSec = set.hint?.durationSec,
                isError = SetField.DURATION in set.missingFields,
                setNumber = set.number,
                fieldModifier = Modifier.width(FieldWidth),
            )
        }
        FilledIconToggleButton(
            checked = set.completed,
            onCheckedChange = { onEvent(SetCheckToggled(set.setId)) },
            modifier = Modifier.width(CheckWidth),
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.workout_complete_set, set.number),
            )
        }
    }
}

/** Set number; tapping it opens a menu to delete the set. */
@Composable
private fun SetNumber(number: Int, onDeleteClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(SetNumberWidth)
            .clip(CircleShape)
            .clickable(onClickLabel = stringResource(R.string.workout_set_options, number)) { expanded = true },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = number.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_delete_set)) },
                onClick = {
                    expanded = false
                    onDeleteClick()
                },
                leadingIcon = { Icon(imageVector = Icons.Filled.Delete, contentDescription = null) },
            )
        }
    }
}

/** "80 kg × 8", "+10 lb × 8", "8 reps" or "1:30"; "—" if there is no previous set. */
@Composable
private fun previousText(set: WorkoutSet?, type: ExerciseType, unit: WeightUnit, locale: Locale): String {
    val weight = set?.weightKg?.let { weightText(formatWeight(it, unit, locale)) }
    val reps = set?.reps
    val duration = set?.durationSec
    return when {
        type == ExerciseType.DURATION && duration != null -> formatDuration(duration)

        type == ExerciseType.WEIGHT_REPS && weight != null && reps != null ->
            stringResource(R.string.workout_previous_weight_with_reps, weight, reps)

        type == ExerciseType.BODYWEIGHT_REPS && reps != null && set.weightKg?.let { it > 0 } == true ->
            stringResource(R.string.workout_previous_added_weight_with_reps, weight.orEmpty(), reps)

        type == ExerciseType.BODYWEIGHT_REPS && reps != null ->
            pluralStringResource(R.plurals.workout_previous_reps, reps, reps)

        else -> stringResource(R.string.workout_previous_none)
    }
}
