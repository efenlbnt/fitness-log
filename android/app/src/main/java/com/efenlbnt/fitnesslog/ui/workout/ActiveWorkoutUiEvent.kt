package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.ui.components.SetInputField

/** User actions on the workout in progress. */
sealed interface ActiveWorkoutUiEvent {
    /** Exercises chosen in the exercise picker, in the order they should be appended. */
    data class ExercisesPicked(val exerciseIds: List<Long>) : ActiveWorkoutUiEvent

    /**
     * The text of a set field changed; its value is parsed and saved right away (`null` if it cannot be parsed).
     * The two duration fields are parsed together.
     */
    sealed interface SetValueChanged : ActiveWorkoutUiEvent {
        val setId: Long
        val text: String
        val field: SetInputField
    }

    data class WeightChanged(override val setId: Long, override val text: String) : SetValueChanged {
        override val field get() = SetInputField.WEIGHT
    }

    data class RepsChanged(override val setId: Long, override val text: String) : SetValueChanged {
        override val field get() = SetInputField.REPS
    }

    data class DurationMinutesChanged(override val setId: Long, override val text: String) : SetValueChanged {
        override val field get() = SetInputField.DURATION_MINUTES
    }

    data class DurationSecondsChanged(override val setId: Long, override val text: String) : SetValueChanged {
        override val field get() = SetInputField.DURATION_SECONDS
    }

    /** Completes the set (filling empty fields from its hint) or, if it is completed, un-completes it. */
    data class SetCheckToggled(val setId: Long) : ActiveWorkoutUiEvent

    /** Appends an empty set to the exercise. */
    data class AddSetClicked(val workoutExerciseId: Long) : ActiveWorkoutUiEvent

    data class DeleteSetClicked(val setId: Long) : ActiveWorkoutUiEvent

    /** Removes the exercise, or opens [WorkoutDialog.ConfirmRemoveExercise] if it has a completed set. */
    data class RemoveExerciseClicked(val workoutExerciseId: Long) : ActiveWorkoutUiEvent

    /** Removes the exercise of [WorkoutDialog.ConfirmRemoveExercise]. */
    data object RemoveExerciseConfirmed : ActiveWorkoutUiEvent

    /** Opens [WorkoutDialog.ConfirmFinish], or [WorkoutDialog.NoCompletedSets] if no set is completed. */
    data object FinishClicked : ActiveWorkoutUiEvent

    data object FinishConfirmed : ActiveWorkoutUiEvent

    /** Opens [WorkoutDialog.ConfirmDiscard]. */
    data object DiscardClicked : ActiveWorkoutUiEvent

    /** Discards the workout (from [WorkoutDialog.ConfirmDiscard] or [WorkoutDialog.NoCompletedSets]). */
    data object DiscardConfirmed : ActiveWorkoutUiEvent

    /** Closes the open confirmation dialog. */
    data object DialogDismissed : ActiveWorkoutUiEvent

    /** The message for [ActiveWorkoutUiState.Active.writeFailed] has been shown. */
    data object ErrorShown : ActiveWorkoutUiEvent
}
