package com.efenlbnt.fitnesslog.ui.history

import java.time.LocalDate

/** User actions on the history tab. */
sealed interface HistoryUiEvent {
    /** Shows the previous month and clears the day filter. */
    data object PreviousMonthClicked : HistoryUiEvent

    /** Shows the next month and clears the day filter; ignored in the current month. */
    data object NextMonthClicked : HistoryUiEvent

    /** Filters the list to [date], or clears the filter if [date] is already selected. */
    data class DayClicked(val date: LocalDate) : HistoryUiEvent

    /** Shows the whole month again. */
    data object DayFilterCleared : HistoryUiEvent

    /**
     * Deletes the workout with [workoutId] (requested from its detail screen) and keeps a copy for undo until the
     * [HistoryMessage.WorkoutDeleted] message has been shown.
     */
    data class DeleteWorkout(val workoutId: Long) : HistoryUiEvent

    /**
     * Writes the workout with [workoutId] back, if its [HistoryMessage.WorkoutDeleted] is still the current message;
     * shows [HistoryMessage.RestoreFailed] if that fails.
     */
    data class UndoDeleteClicked(val workoutId: Long) : HistoryUiEvent

    /**
     * [message] has been shown (and not acted on); ignored unless it is still the current one. Dropping a
     * [HistoryMessage.WorkoutDeleted] also drops its undo copy.
     */
    data class MessageShown(val message: HistoryMessage) : HistoryUiEvent

    /** The screen is no longer visible (`ON_STOP`): the current message is dropped and a delete becomes final. */
    data object ScreenLeft : HistoryUiEvent
}
