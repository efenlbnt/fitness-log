package com.efenlbnt.fitnesslog.ui.routines

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DeleteConfirmed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DiscardConfirmed

@Composable
internal fun RoutineEditorDialogHost(dialog: RoutineEditorDialog?, onEvent: (RoutineEditorUiEvent) -> Unit) {
    when (dialog) {
        null -> Unit

        RoutineEditorDialog.ConfirmDelete -> ConfirmDialog(
            title = stringResource(R.string.routine_editor_delete_dialog_title),
            text = stringResource(R.string.routine_editor_delete_dialog_text),
            confirmText = stringResource(R.string.routine_editor_delete_dialog_confirm),
            dismissText = stringResource(R.string.routine_editor_dialog_cancel),
            onConfirm = { onEvent(DeleteConfirmed) },
            onDismiss = { onEvent(DialogDismissed) },
        )

        RoutineEditorDialog.DiscardChanges -> ConfirmDialog(
            title = stringResource(R.string.routine_editor_discard_dialog_title),
            text = stringResource(R.string.routine_editor_discard_dialog_text),
            confirmText = stringResource(R.string.routine_editor_discard_dialog_confirm),
            dismissText = stringResource(R.string.routine_editor_discard_dialog_keep),
            onConfirm = { onEvent(DiscardConfirmed) },
            onDismiss = { onEvent(DialogDismissed) },
        )
    }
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
