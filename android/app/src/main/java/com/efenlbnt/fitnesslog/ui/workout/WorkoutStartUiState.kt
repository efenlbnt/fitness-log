package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.ui.components.RoutineNameError
import com.efenlbnt.fitnesslog.ui.records.RecordCelebration
import com.efenlbnt.fitnesslog.ui.routines.RoutineSummaryUi

/**
 * State of the start screen of the workout tab, shown while no workout is in progress
 * ([ActiveWorkoutUiState.NoActiveWorkout]). The routine name text is not part of it: see
 * [WorkoutStartViewModel.routineName].
 *
 * @property isLoading `true` until the routines have loaded.
 * @property isStarting `true` while a workout is being created; the start buttons are disabled meanwhile.
 * @property routines Saved routines, sorted by name.
 * @property userMessage One-off message to show in a snackbar; send [WorkoutStartUiEvent.MessageShown] once shown.
 * Not shown while [celebration] is open.
 * @property saveAsRoutine The "save as routine" dialog, `null` if it is not open.
 * @property celebration Records broken by the workout finished last, if it broke an estimated 1RM record; send
 * [WorkoutStartUiEvent.RecordCelebrationDismissed] once closed.
 */
data class WorkoutStartUiState(
    val isLoading: Boolean = false,
    val isStarting: Boolean = false,
    val routines: List<RoutineSummaryUi> = emptyList(),
    val userMessage: WorkoutMessage? = null,
    val saveAsRoutine: SaveAsRoutineDialog? = null,
    val celebration: RecordCelebration? = null,
)

/** One-off messages on the start screen. */
enum class WorkoutMessage {
    /** A workout was finished; the snackbar offers [WorkoutStartUiEvent.SaveAsRoutineClicked]. */
    WORKOUT_SAVED,

    ROUTINE_SAVED,

    /** Starting a workout or saving the routine failed unexpectedly. */
    FAILED,
}

/**
 * The "save as routine" dialog for the workout finished last. The name text is not part of it: see
 * [WorkoutStartViewModel.routineName].
 *
 * @property nameError Set when saving with an invalid name; cleared when the name changes.
 */
data class SaveAsRoutineDialog(val nameError: RoutineNameError? = null)
