package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.ui.records.RecordCelebration
import com.efenlbnt.fitnesslog.ui.routines.RoutineNameError
import com.efenlbnt.fitnesslog.ui.routines.RoutineSummaryUi
import java.time.Instant

/** State of the workout tab. The text of the set fields is not part of it: see [WorkoutViewModel.setInputs]. */
sealed interface WorkoutUiState {
    data object Loading : WorkoutUiState

    /**
     * @property isStarting `true` while a workout is being created; the start button is disabled meanwhile.
     * @property routines Saved routines, sorted by name.
     * @property userMessage One-off message to show in a snackbar; send [WorkoutUiEvent.MessageShown] once shown.
     * Not shown while [celebration] is open.
     * @property saveAsRoutine The "save as routine" dialog, `null` if it is not open.
     * @property celebration Records broken by the workout finished last, if it broke an estimated 1RM record; send
     * [WorkoutUiEvent.RecordCelebrationDismissed] once closed.
     */
    data class NoActiveWorkout(
        val isStarting: Boolean = false,
        val routines: List<RoutineSummaryUi> = emptyList(),
        val userMessage: WorkoutMessage? = null,
        val saveAsRoutine: SaveAsRoutineDialog? = null,
        val celebration: RecordCelebration? = null,
    ) : WorkoutUiState

    /**
     * A workout is in progress. The elapsed time is derived from [startedAt] by the UI.
     *
     * @property name Name of the routine the workout was started from, shown as title; `null` for an empty workout.
     * @property dialog Confirmation dialog to show, `null` if none.
     */
    data class Active(
        val workoutId: Long,
        val startedAt: Instant,
        val name: String? = null,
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

/** One-off messages on the start screen. */
enum class WorkoutMessage {
    /** A workout was finished; the snackbar offers [WorkoutUiEvent.SaveAsRoutineClicked]. */
    WORKOUT_SAVED,

    ROUTINE_SAVED,
}

/**
 * The "save as routine" dialog for the workout finished last. The name text is not part of it: see
 * [WorkoutViewModel.routineName].
 *
 * @property nameError Set when saving with an invalid name; cleared when the name changes.
 */
data class SaveAsRoutineDialog(val nameError: RoutineNameError? = null)
