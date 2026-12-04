package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.domain.model.SetField

/** User actions on the workout tab. */
sealed interface WorkoutUiEvent {
    /** Starts a workout; ignored while one is being started. */
    data object StartClicked : WorkoutUiEvent

    /**
     * Starts a workout from the routine with [routineId] (from a routine card on the start screen); ignored while a
     * workout is being started, and if the routine no longer exists.
     */
    data class StartRoutineClicked(val routineId: Long) : WorkoutUiEvent

    /** Exercises chosen in the exercise picker, in the order they should be appended. */
    data class ExercisesPicked(val exerciseIds: List<Long>) : WorkoutUiEvent

    /** The text of a set field changed; it is parsed and saved right away (`null` if it cannot be parsed). */
    sealed interface SetValueChanged : WorkoutUiEvent {
        val setId: Long
        val text: String
        val field: SetField
    }

    data class WeightChanged(override val setId: Long, override val text: String) : SetValueChanged {
        override val field get() = SetField.WEIGHT
    }

    data class RepsChanged(override val setId: Long, override val text: String) : SetValueChanged {
        override val field get() = SetField.REPS
    }

    data class DurationChanged(override val setId: Long, override val text: String) : SetValueChanged {
        override val field get() = SetField.DURATION
    }

    /** Completes the set (filling empty fields from its hint) or, if it is completed, un-completes it. */
    data class SetCheckToggled(val setId: Long) : WorkoutUiEvent

    /** Appends an empty set to the exercise. */
    data class AddSetClicked(val workoutExerciseId: Long) : WorkoutUiEvent

    data class DeleteSetClicked(val setId: Long) : WorkoutUiEvent

    data class RemoveExerciseClicked(val workoutExerciseId: Long) : WorkoutUiEvent

    /** Opens [WorkoutDialog.ConfirmFinish], or [WorkoutDialog.NoCompletedSets] if no set is completed. */
    data object FinishClicked : WorkoutUiEvent

    data object FinishConfirmed : WorkoutUiEvent

    /** Opens [WorkoutDialog.ConfirmDiscard]. */
    data object DiscardClicked : WorkoutUiEvent

    /** Discards the workout (from [WorkoutDialog.ConfirmDiscard] or [WorkoutDialog.NoCompletedSets]). */
    data object DiscardConfirmed : WorkoutUiEvent

    /** Closes the open dialog (a confirmation dialog or [SaveAsRoutineDialog]). */
    data object DialogDismissed : WorkoutUiEvent

    /** The action of the [WorkoutMessage.WORKOUT_SAVED] snackbar: opens [SaveAsRoutineDialog]. */
    data object SaveAsRoutineClicked : WorkoutUiEvent

    /** The text of the routine name field in [SaveAsRoutineDialog] changed. */
    data class RoutineNameChanged(val text: String) : WorkoutUiEvent

    /** Saves the workout finished last as a routine, if the name is valid; otherwise shows the name error. */
    data object SaveRoutineConfirmed : WorkoutUiEvent

    /** The current [WorkoutUiState.NoActiveWorkout.userMessage] has been shown. */
    data object MessageShown : WorkoutUiEvent

    /** The [WorkoutUiState.NoActiveWorkout.celebration] was closed. */
    data object RecordCelebrationDismissed : WorkoutUiEvent
}
