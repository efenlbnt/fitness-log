package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.usecase.SetField
import java.time.Instant

/** State of the workout tab. The text of the set fields is not part of it: see [WorkoutViewModel.setInputs]. */
sealed interface WorkoutUiState {
    data object Loading : WorkoutUiState

    /** @property isStarting `true` while a workout is being created; the start button is disabled meanwhile. */
    data class NoActiveWorkout(val isStarting: Boolean = false) : WorkoutUiState

    /**
     * A workout is in progress. The elapsed time is derived from [startedAt] by the UI.
     *
     * @property dialog Confirmation dialog to show, `null` if none.
     */
    data class Active(
        val workoutId: Long,
        val startedAt: Instant,
        val exercises: List<ActiveExerciseUi>,
        val dialog: WorkoutDialog? = null,
    ) : WorkoutUiState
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

/** Text currently in the fields of a set row, exactly as typed. */
data class SetInput(
    val weight: String = "",
    val reps: String = "",
    val duration: String = "",
)

sealed interface WorkoutDialog {
    /** Asks before finishing; [incompleteSetCount] sets are not completed and will be deleted. */
    data class ConfirmFinish(val incompleteSetCount: Int) : WorkoutDialog

    /** Finishing is not possible without a completed set; offers to discard the workout instead. */
    data object NoCompletedSets : WorkoutDialog

    data object ConfirmDiscard : WorkoutDialog
}
