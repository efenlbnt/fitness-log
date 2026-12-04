package com.efenlbnt.fitnesslog.ui.history

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * Key under which the workout detail screen puts the id (`Long`) of the workout to delete into the
 * `SavedStateHandle` of the previous back stack entry (the history). The receiver clears it after use.
 */
const val DELETED_WORKOUT_ID = "deleted_workout_id"

/**
 * State of the history tab. Dates and times are in the device's time zone.
 *
 * @property month Month shown in the calendar; the list shows its workouts.
 * @property today Highlighted in the calendar; going past its month is not offered.
 * @property selectedDay If set, the list only shows the workouts of this day.
 * @property workoutDays Days of [month] with at least one workout, marked in the calendar.
 * @property workouts Workouts of [month] (or of [selectedDay]), newest first.
 * @property isLoading `true` until the workouts of [month] have loaded.
 * @property message One-off message to show in a snackbar; send [HistoryUiEvent.MessageShown] once shown.
 */
data class HistoryUiState(
    val month: YearMonth,
    val today: LocalDate,
    val selectedDay: LocalDate? = null,
    val workoutDays: Set<LocalDate> = emptySet(),
    val workouts: List<WorkoutSummaryUi> = emptyList(),
    val isLoading: Boolean = true,
    val message: HistoryMessage? = null,
) {
    val canGoToNextMonth: Boolean get() = month < YearMonth.from(today)
}

/**
 * A row of the history list.
 *
 * @property name `null` for a workout without a name (the UI shows a default one).
 * @property duration `null` only if the workout has no end time.
 * @property volumeKg Σ(weight × reps) of its completed sets.
 */
data class WorkoutSummaryUi(
    val id: Long,
    val name: String?,
    val startedAt: LocalDateTime,
    val duration: Duration?,
    val exerciseCount: Int,
    val volumeKg: Double,
)

sealed interface HistoryMessage {
    /** The workout with [workoutId] was deleted; the snackbar offers [HistoryUiEvent.UndoDeleteClicked]. */
    data class WorkoutDeleted(val workoutId: Long) : HistoryMessage

    /** Undoing the delete failed (e.g. one of its exercises was deleted from the library meanwhile). */
    data object RestoreFailed : HistoryMessage

    /** Deleting failed; nothing was deleted. */
    data object ActionFailed : HistoryMessage
}
