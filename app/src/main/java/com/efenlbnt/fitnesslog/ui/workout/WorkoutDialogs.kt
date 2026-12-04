package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.routines.RoutineNameError
import com.efenlbnt.fitnesslog.ui.routines.RoutineNameField
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.FinishConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SaveRoutineConfirmed

@Composable
internal fun WorkoutDialogHost(dialog: WorkoutDialog?, onEvent: (WorkoutUiEvent) -> Unit) {
    when (dialog) {
        null -> Unit

        is WorkoutDialog.ConfirmFinish -> ConfirmDialog(
            title = stringResource(R.string.workout_finish_dialog_title),
            text = if (dialog.incompleteSetCount > 0) {
                pluralStringResource(
                    R.plurals.workout_finish_dialog_incomplete,
                    dialog.incompleteSetCount,
                    dialog.incompleteSetCount,
                )
            } else {
                stringResource(R.string.workout_finish_dialog_text)
            },
            confirmText = stringResource(R.string.workout_finish),
            dismissText = stringResource(R.string.workout_dialog_cancel),
            onConfirm = { onEvent(FinishConfirmed) },
            onDismiss = { onEvent(DialogDismissed) },
        )

        WorkoutDialog.NoCompletedSets -> ConfirmDialog(
            title = stringResource(R.string.workout_no_completed_dialog_title),
            text = stringResource(R.string.workout_no_completed_dialog_text),
            confirmText = stringResource(R.string.workout_discard_dialog_confirm),
            dismissText = stringResource(R.string.workout_dialog_keep),
            onConfirm = { onEvent(DiscardConfirmed) },
            onDismiss = { onEvent(DialogDismissed) },
        )

        WorkoutDialog.ConfirmDiscard -> ConfirmDialog(
            title = stringResource(R.string.workout_discard_dialog_title),
            text = stringResource(R.string.workout_discard_dialog_text),
            confirmText = stringResource(R.string.workout_discard_dialog_confirm),
            dismissText = stringResource(R.string.workout_dialog_keep),
            onConfirm = { onEvent(DiscardConfirmed) },
            onDismiss = { onEvent(DialogDismissed) },
        )
    }
}

/** Asks for the name of the routine to create from the workout finished last; the name is [name]. */
@Composable
internal fun SaveAsRoutineDialog(name: String, error: RoutineNameError?, onEvent: (WorkoutUiEvent) -> Unit) {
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

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text(text = confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = dismissText) } },
        title = { Text(text = title) },
        text = { Text(text = text) },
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
private fun SaveAsRoutineDialogErrorPreview() {
    FitnessLogTheme(dynamicColor = false) {
        SaveAsRoutineDialog(name = " ", error = RoutineNameError.BLANK, onEvent = {})
    }
}
