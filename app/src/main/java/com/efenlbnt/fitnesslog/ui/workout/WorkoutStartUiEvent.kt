package com.efenlbnt.fitnesslog.ui.workout

/** User actions on the start screen of the workout tab. */
sealed interface WorkoutStartUiEvent {
    /** Starts a workout; ignored while one is being started. */
    data object StartClicked : WorkoutStartUiEvent

    /**
     * Starts a workout from the routine with [routineId] (from a routine card); ignored while a workout is being
     * started, and if the routine no longer exists.
     */
    data class StartRoutineClicked(val routineId: Long) : WorkoutStartUiEvent

    /**
     * The active workout with [workoutId] and [name] was finished (forwarded from
     * [ActiveWorkoutViewModel.finishedWorkouts]): shows the "workout saved" message and the record celebration, and
     * offers to save it as a routine.
     */
    data class WorkoutFinished(val workoutId: Long, val name: String?) : WorkoutStartUiEvent

    /** Closes [SaveAsRoutineDialog]. */
    data object DialogDismissed : WorkoutStartUiEvent

    /** The action of the [WorkoutMessage.WORKOUT_SAVED] snackbar: opens [SaveAsRoutineDialog]. */
    data object SaveAsRoutineClicked : WorkoutStartUiEvent

    /** The text of the routine name field in [SaveAsRoutineDialog] changed. */
    data class RoutineNameChanged(val text: String) : WorkoutStartUiEvent

    /** Saves the workout finished last as a routine, if the name is valid; otherwise shows the name error. */
    data object SaveRoutineConfirmed : WorkoutStartUiEvent

    /** The current [WorkoutStartUiState.userMessage] has been shown. */
    data object MessageShown : WorkoutStartUiEvent

    /** The [WorkoutStartUiState.celebration] was closed. */
    data object RecordCelebrationDismissed : WorkoutStartUiEvent
}
