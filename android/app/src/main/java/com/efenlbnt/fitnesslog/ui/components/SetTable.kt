package com.efenlbnt.fitnesslog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R

/* Building blocks of the set tables of the active workout and of the workout detail and its editor. */

private val FieldHeight = 40.dp

private const val PLACEHOLDER_ALPHA = 0.6f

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
    inputTransformation: InputTransformation? = null,
) {
    val colors = MaterialTheme.colorScheme
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface, textAlign = TextAlign.Center)
    val errorText = stringResource(R.string.workout_field_required)
    val state = rememberSyncedTextFieldState(value, onValueChange)
    BasicTextField(
        state = state,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = label
                if (isError) error(errorText)
            },
        inputTransformation = inputTransformation,
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(colors.primary),
        decorator = TextFieldDecorator { innerTextField ->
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
                    if (state.text.isEmpty() && placeholder != null) {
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

/** Rejects edits that are not [isDurationPartText], so the duration fields never show them. */
private val DurationPartInputTransformation = InputTransformation {
    if (!isDurationPartText(asCharSequence())) revertAllChanges()
}

/**
 * The minutes and the seconds field of a duration, side by side, each with [fieldModifier]. [hintSec] is shown as
 * [durationPlaceholders]; [isError] marks both fields.
 */
@Composable
internal fun DurationFields(
    input: SetInput,
    onMinutesChange: (String) -> Unit,
    onSecondsChange: (String) -> Unit,
    hintSec: Int?,
    isError: Boolean,
    setNumber: Int,
    fieldModifier: Modifier,
) {
    val hint = input.durationPlaceholders(hintSec)
    SetValueField(
        value = input.durationMinutes,
        onValueChange = onMinutesChange,
        placeholder = hint?.minutes?.ifEmpty { null },
        isError = isError,
        label = stringResource(R.string.workout_field_duration_minutes, setNumber),
        keyboardType = KeyboardType.Number,
        modifier = fieldModifier,
        inputTransformation = DurationPartInputTransformation,
    )
    SetValueField(
        value = input.durationSeconds,
        onValueChange = onSecondsChange,
        placeholder = hint?.seconds,
        isError = isError,
        label = stringResource(R.string.workout_field_duration_seconds, setNumber),
        keyboardType = KeyboardType.Number,
        modifier = fieldModifier,
        inputTransformation = DurationPartInputTransformation,
    )
}
