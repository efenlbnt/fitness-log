package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DurationChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RepsChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.WeightChanged
import java.util.Locale

/** Column widths of the set table; the "Previous" column takes the remaining space. */
private val SetNumberWidth = 48.dp
private val FieldWidth = 64.dp
private val DurationFieldWidth = FieldWidth * 2 + 8.dp
private val CheckWidth = 48.dp
private val FieldHeight = 40.dp

private const val PLACEHOLDER_ALPHA = 0.6f
private const val COMPLETED_ROW_ALPHA = 0.5f

@Composable
internal fun ExerciseCard(
    exercise: ActiveExerciseUi,
    setInputs: Map<Long, SetInput>,
    onEvent: (WorkoutUiEvent) -> Unit,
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
            SetRow(
                set = set,
                type = exercise.type,
                input = setInputs[set.setId] ?: SetInput(),
                onEvent = onEvent,
            )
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
internal fun ExerciseMenu(exerciseName: String, onRemoveClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.workout_exercise_options, exerciseName),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_remove_exercise)) },
                onClick = {
                    expanded = false
                    onRemoveClick()
                },
                leadingIcon = { Icon(imageVector = Icons.Filled.Delete, contentDescription = null) },
            )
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
                val weightLabel = if (type == ExerciseType.WEIGHT_REPS) {
                    R.string.workout_column_weight
                } else {
                    R.string.workout_column_added_weight
                }
                HeaderCell(text = stringResource(weightLabel), modifier = Modifier.width(FieldWidth))
                HeaderCell(text = stringResource(R.string.workout_column_reps), modifier = Modifier.width(FieldWidth))
            }

            ExerciseType.DURATION -> HeaderCell(
                text = stringResource(R.string.workout_column_duration),
                modifier = Modifier.width(DurationFieldWidth),
            )
        }
        Box(modifier = Modifier.width(CheckWidth))
    }
}

@Composable
internal fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun SetTableRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun SetRow(
    set: SetRowUi,
    type: ExerciseType,
    input: SetInput,
    onEvent: (WorkoutUiEvent) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val rowColor = if (set.completed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = COMPLETED_ROW_ALPHA)
    } else {
        Color.Transparent
    }
    SetTableRow(modifier = Modifier.background(rowColor)) {
        SetNumber(number = set.number, onDeleteClick = { onEvent(DeleteSetClicked(set.setId)) })
        Text(
            text = previousText(set.previous, type, locale),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        when (type) {
            ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS -> {
                val weightLabel = if (type == ExerciseType.WEIGHT_REPS) {
                    R.string.workout_field_weight
                } else {
                    R.string.workout_field_added_weight
                }
                SetValueField(
                    value = input.weight,
                    onValueChange = { onEvent(WeightChanged(set.setId, it)) },
                    placeholder = set.hint?.weightKg?.let { formatWeight(it, locale) },
                    isError = SetField.WEIGHT in set.missingFields,
                    label = stringResource(weightLabel, set.number),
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

            ExerciseType.DURATION -> SetValueField(
                value = input.duration,
                onValueChange = { onEvent(DurationChanged(set.setId, it)) },
                placeholder = set.hint?.durationSec?.toString(),
                isError = SetField.DURATION in set.missingFields,
                label = stringResource(R.string.workout_field_duration, set.number),
                keyboardType = KeyboardType.Number,
                modifier = Modifier.width(DurationFieldWidth),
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

/**
 * Compact text field of the set table. The 48dp tall touch area holds a [FieldHeight] tall box; [placeholder]
 * (the hint) is shown faded while the field is empty, and [isError] outlines it in the error color.
 */
@Composable
internal fun SetValueField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String?,
    isError: Boolean,
    label: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface, textAlign = TextAlign.Center)
    val errorText = stringResource(R.string.workout_field_required)
    // The value-based overload is deprecated in favor of TextFieldState, but the project's TextField pattern keeps
    // field texts as plain String state in the ViewModel (see docs/PROGRESS.md), like the other screens.
    @Suppress("DEPRECATION")
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = label
                if (isError) error(errorText)
            },
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { innerTextField ->
            Box(modifier = Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(FieldHeight)
                        .clip(MaterialTheme.shapes.small)
                        .background(if (isError) colors.errorContainer else colors.surface)
                        .then(
                            if (isError) {
                                Modifier.border(1.dp, colors.error, MaterialTheme.shapes.small)
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(color = colors.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA)),
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
            }
        },
    )
}

/** "80 kg × 8", "+10 kg × 8", "8 reps" or "1:30"; "—" if there is no previous set. */
@Composable
private fun previousText(set: WorkoutSet?, type: ExerciseType, locale: Locale): String {
    val weight = set?.weightKg?.let { formatWeight(it, locale) }
    val reps = set?.reps
    val duration = set?.durationSec
    return when {
        type == ExerciseType.DURATION && duration != null -> formatDuration(duration)

        type == ExerciseType.WEIGHT_REPS && weight != null && reps != null ->
            stringResource(R.string.workout_previous_weight_reps, weight, reps)

        type == ExerciseType.BODYWEIGHT_REPS && reps != null && set.weightKg?.let { it > 0 } == true ->
            stringResource(R.string.workout_previous_added_weight_reps, weight.orEmpty(), reps)

        type == ExerciseType.BODYWEIGHT_REPS && reps != null ->
            pluralStringResource(R.plurals.workout_previous_reps, reps, reps)

        else -> stringResource(R.string.workout_previous_none)
    }
}
