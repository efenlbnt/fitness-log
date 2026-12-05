package com.efenlbnt.fitnesslog.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.efenlbnt.fitnesslog.R

/** Maximum length of a routine name, after trimming. */
const val ROUTINE_NAME_MAX_LENGTH = 50

enum class RoutineNameError {
    /** Empty after trimming. */
    BLANK,

    /** Longer than [ROUTINE_NAME_MAX_LENGTH] after trimming. */
    TOO_LONG,
}

/** Routine name rules, shared by the routine editor and "save workout as routine": trimmed, 1–50 characters. */
internal fun validateRoutineName(name: String): RoutineNameError? {
    val trimmed = name.trim()
    return when {
        trimmed.isEmpty() -> RoutineNameError.BLANK
        trimmed.length > ROUTINE_NAME_MAX_LENGTH -> RoutineNameError.TOO_LONG
        else -> null
    }
}

/**
 * Routine name text field with its error and a length counter.
 *
 * @param onDone Called for the keyboard's "done" action.
 */
@Composable
internal fun RoutineNameField(
    name: String,
    error: RoutineNameError?,
    onNameChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val errorText = when (error) {
        RoutineNameError.BLANK -> stringResource(R.string.routine_editor_name_error_blank)

        RoutineNameError.TOO_LONG ->
            stringResource(R.string.routine_editor_name_error_too_long, ROUTINE_NAME_MAX_LENGTH)

        null -> null
    }
    OutlinedTextField(
        state = rememberSyncedTextFieldState(name, onNameChange),
        modifier = modifier,
        label = { Text(text = stringResource(R.string.routine_editor_name_label)) },
        supportingText = {
            Row {
                Text(text = errorText.orEmpty(), modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(
                        R.string.routine_editor_name_counter,
                        name.trim().length,
                        ROUTINE_NAME_MAX_LENGTH,
                    ),
                )
            }
        },
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        onKeyboardAction = { onDone() },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}
