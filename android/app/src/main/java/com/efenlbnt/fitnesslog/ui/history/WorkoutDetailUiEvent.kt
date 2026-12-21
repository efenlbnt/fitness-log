package com.efenlbnt.fitnesslog.ui.history

import com.efenlbnt.fitnesslog.ui.components.SetInputField

/**
 * User actions on the workout detail screen. Deleting is a navigation result, not an event: see
 * [DELETED_WORKOUT_ID].
 */
sealed interface WorkoutDetailUiEvent {
    /** Enters edit mode with the stored values. */
    data object EditClicked : WorkoutDetailUiEvent

    /** Cut off at [WORKOUT_NAME_MAX_LENGTH]; an empty name is saved as no name. */
    data class NameChanged(val text: String) : WorkoutDetailUiEvent

    /** Cut off at [WORKOUT_NOTE_MAX_LENGTH]; an empty note is saved as no note. */
    data class NoteChanged(val text: String) : WorkoutDetailUiEvent

    /**
     * The text of a set field changed; it is only parsed when saving. Clears the missing-value error of the field's
     * value (of both duration fields).
     */
    data class SetValueChanged(val setKey: Long, val field: SetInputField, val text: String) : WorkoutDetailUiEvent

    /** Appends an empty set to the exercise. */
    data class AddSetClicked(val workoutExerciseId: Long) : WorkoutDetailUiEvent

    data class DeleteSetClicked(val setKey: Long) : WorkoutDetailUiEvent

    data class RemoveExerciseClicked(val workoutExerciseId: Long) : WorkoutDetailUiEvent

    /** Saves the edits and leaves edit mode, or marks the missing fields / reports that no set is left. */
    data object SaveClicked : WorkoutDetailUiEvent

    /** Close button or back in edit mode: asks first if there are unsaved changes. */
    data object CancelEditClicked : WorkoutDetailUiEvent

    /** Leaves edit mode without saving (from the discard dialog). */
    data object DiscardConfirmed : WorkoutDetailUiEvent

    /** Closes the open dialog (discard changes or save as routine). */
    data object DialogDismissed : WorkoutDetailUiEvent

    /** Opens [RoutineNameDialog] with the workout's name. */
    data object SaveAsRoutineClicked : WorkoutDetailUiEvent

    data class RoutineNameChanged(val text: String) : WorkoutDetailUiEvent

    /** Saves the workout as a routine if the name is valid; otherwise shows the name error. */
    data object SaveRoutineConfirmed : WorkoutDetailUiEvent

    /** The current [WorkoutDetailUiState.Loaded.message] has been shown. */
    data object MessageShown : WorkoutDetailUiEvent
}
