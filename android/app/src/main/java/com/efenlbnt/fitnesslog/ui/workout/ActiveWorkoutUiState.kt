package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import java.time.Instant

/**
 * State of the workout in progress. The text of the set fields is not part of it: see
 * [ActiveWorkoutViewModel.setInputs].
 */
sealed interface ActiveWorkoutUiState {
    data object Loading : ActiveWorkoutUiState

    /** No workout is in progress; the start screen is shown (see [WorkoutStartUiState]). */
    data object NoActiveWorkout : ActiveWorkoutUiState

    /**
     * A workout is in progress. The elapsed time is derived from [startedAt] by the UI.
     *
     * @property name Name of the routine the workout was started from, shown as title; `null` for an empty workout.
     * @property dialog Confirmation dialog to show, `null` if none.
     * @property writeFailed Saving a change failed unexpectedly; show a message once, then send
     * [ActiveWorkoutUiEvent.ErrorShown].
     */
    data class Active(
        val workoutId: Long,
        val startedAt: Instant,
        val name: String? = null,
        val exercises: List<ActiveExerciseUi>,
        val dialog: WorkoutDialog? = null,
        val writeFailed: Boolean = false,
    ) : ActiveWorkoutUiState
}

/** An exercise of the active workout. [name] is already resolved for the app language. */
data class ActiveExerciseUi(
    val workoutExerciseId: Long,
    val name: String,
    val type: ExerciseType,
    val sets: List<SetRowUi>,
)

/**
 * A set row.
 *
 * @property number 1-based position shown in the "Set" column.
 * @property previous Same set of the last finished workout, shown in the "Previous" column (`null`: "—").
 * @property hint Shown as placeholder in empty fields and used to fill them when the set is completed.
 * @property missingFields Required fields that were empty when completing; shown as errors until edited.
 */
data class SetRowUi(
    val setId: Long,
    val number: Int,
    val completed: Boolean,
    val previous: WorkoutSet?,
    val hint: WorkoutSet?,
    val missingFields: Set<SetField> = emptySet(),
)

sealed interface WorkoutDialog {
    /** Asks before finishing; [incompleteSetCount] sets are not completed and will be deleted. */
    data class ConfirmFinish(val incompleteSetCount: Int) : WorkoutDialog

    /** Finishing is not possible without a completed set; offers to discard the workout instead. */
    data object NoCompletedSets : WorkoutDialog

    data object ConfirmDiscard : WorkoutDialog

    /** Asks before removing the exercise [exerciseName]: it has completed sets, and removing cannot be undone. */
    data class ConfirmRemoveExercise(val workoutExerciseId: Long, val exerciseName: String) : WorkoutDialog
}
