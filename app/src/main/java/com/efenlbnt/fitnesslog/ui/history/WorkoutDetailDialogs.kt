package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.RoutineNameError
import com.efenlbnt.fitnesslog.ui.components.RoutineNameField
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveRoutineConfirmed
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

@Composable
internal fun DiscardChangesDialog(onEvent: (WorkoutDetailUiEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(DialogDismissed) },
        confirmButton = {
            TextButton(onClick = { onEvent(DiscardConfirmed) }) {
                Text(text = stringResource(R.string.workout_detail_discard_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(DialogDismissed) }) {
                Text(text = stringResource(R.string.workout_detail_discard_dialog_keep))
            }
        },
        title = { Text(text = stringResource(R.string.workout_detail_discard_dialog_title)) },
        text = { Text(text = stringResource(R.string.workout_detail_discard_dialog_text)) },
    )
}

/** Asks for the name of the routine to create from this workout; the name is [name]. */
@Composable
internal fun SaveAsRoutineDialog(name: String, error: RoutineNameError?, onEvent: (WorkoutDetailUiEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(DialogDismissed) },
        confirmButton = {
            TextButton(onClick = { onEvent(SaveRoutineConfirmed) }) {
                Text(text = stringResource(R.string.workout_save_as_routine_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(DialogDismissed) }) {
                Text(text = stringResource(R.string.workout_dialog_cancel))
            }
        },
        title = { Text(text = stringResource(R.string.workout_save_as_routine)) },
        text = {
            RoutineNameField(
                name = name,
                error = error,
                onNameChange = { onEvent(RoutineNameChanged(it)) },
                onDone = { onEvent(SaveRoutineConfirmed) },
            )
        },
    )
}

@PreviewLightDark
@Composable
private fun SaveAsRoutineDialogPreview() {
    FitnessLogTheme(dynamicColor = false) {
        SaveAsRoutineDialog(name = "Push Day", error = null, onEvent = {})
    }
}

@PreviewLightDark
@Composable
private fun DiscardChangesDialogPreview() {
    FitnessLogTheme(dynamicColor = false) {
        DiscardChangesDialog(onEvent = {})
    }
}
