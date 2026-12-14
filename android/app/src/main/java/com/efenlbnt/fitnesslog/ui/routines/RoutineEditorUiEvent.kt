package com.efenlbnt.fitnesslog.ui.routines

/** User actions in the routine editor. Rows are identified by [RoutineExerciseRow.key]. */
sealed interface RoutineEditorUiEvent {
    data class NameChanged(val name: String) : RoutineEditorUiEvent

    /** Exercises chosen in the exercise picker; appended in this order with [DEFAULT_TARGET_SETS] sets each. */
    data class ExercisesPicked(val exerciseIds: List<Long>) : RoutineEditorUiEvent

    /** Moves the row [fromKey] to the position of the row [toKey] (drag and drop or move up/down actions). */
    data class ExerciseMoved(val fromKey: Long, val toKey: Long) : RoutineEditorUiEvent

    data class ExerciseRemoved(val key: Long) : RoutineEditorUiEvent

    /** New target set count; coerced into [TARGET_SETS_RANGE]. */
    data class TargetSetsChanged(val key: Long, val targetSets: Int) : RoutineEditorUiEvent

    /** Target reps text; ignored unless it is at most 3 digits. */
    data class TargetRepsChanged(val key: Long, val text: String) : RoutineEditorUiEvent

    /** Rest time text in seconds; ignored unless it is at most 3 digits. */
    data class RestChanged(val key: Long, val text: String) : RoutineEditorUiEvent

    /** Validates and saves (in the order shown), then closes the editor. */
    data object SaveClicked : RoutineEditorUiEvent

    /** Opens [RoutineEditorDialog.ConfirmDelete]; only for an existing routine. */
    data object DeleteClicked : RoutineEditorUiEvent

    data object DeleteConfirmed : RoutineEditorUiEvent

    /** Back or close: opens [RoutineEditorDialog.DiscardChanges] if there are unsaved changes, else closes. */
    data object BackClicked : RoutineEditorUiEvent

    /** Closes without saving (from [RoutineEditorDialog.DiscardChanges]). */
    data object DiscardConfirmed : RoutineEditorUiEvent

    data object DialogDismissed : RoutineEditorUiEvent

    /** The message for [RoutineEditorUiState.writeFailed] has been shown. */
    data object ErrorShown : RoutineEditorUiEvent
}
