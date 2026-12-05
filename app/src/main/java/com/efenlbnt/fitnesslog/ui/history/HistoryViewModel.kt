package com.efenlbnt.fitnesslog.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.duration
import com.efenlbnt.fitnesslog.domain.model.volumeKg
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.ui.components.runWrite
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DayClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DayFilterCleared
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DeleteWorkout
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.NextMonthClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.PreviousMonthClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.ScreenLeft
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.UndoDeleteClicked
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The history tab: a month calendar and the finished workouts of that month, and deleting with undo.
 *
 * Deleting is requested by the detail screen (see [DELETED_WORKOUT_ID]) but done here, because the undo snackbar is
 * shown here: the workout is deleted right away and a copy is kept until the message is gone ([MessageShown]), the
 * user leaves the screen ([ScreenLeft]) or undoes ([UndoDeleteClicked]). Undo is only possible while the screen is
 * visible.
 *
 * @param clock Source of "today" (the current month and the highlighted day).
 * @param zone Time zone for month and day boundaries; read whenever they are computed. Tests pass fixed values
 * through this internal constructor.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel internal constructor(
    private val repository: WorkoutRepository,
    private val clock: Clock,
    private val zone: () -> ZoneId,
) : ViewModel() {

    @Inject
    constructor(repository: WorkoutRepository, clock: Clock) : this(repository, clock, { ZoneId.systemDefault() })

    private val month = MutableStateFlow(YearMonth.from(today()))
    private val selectedDay = MutableStateFlow<LocalDate?>(null)
    private val message = MutableStateFlow<HistoryMessage?>(null)

    /** Copy of the workout deleted last, for undo; `null` once its message is gone or it was restored. */
    private var deletedWorkout: Workout? = null

    /** Workouts of the month they were loaded for, so a month change does not show the previous month's ones. */
    private val monthWorkouts = month.flatMapLatest { month ->
        val zone = zone()
        repository.observeFinishedWorkouts(
            from = month.atDay(1).atStartOfDay(zone).toInstant(),
            until = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant(),
        ).map { MonthWorkouts(month, it) }
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        month,
        monthWorkouts,
        selectedDay,
        message,
    ) { month, loaded, day, message ->
        val zone = zone()
        val isLoaded = loaded.month == month
        val started = if (isLoaded) {
            loaded.workouts.map { it to it.startedAt.atZone(zone).toLocalDateTime() }
        } else {
            emptyList()
        }
        HistoryUiState(
            month = month,
            today = today(),
            selectedDay = day,
            workoutDays = started.mapTo(HashSet()) { (_, startedAt) -> startedAt.toLocalDate() },
            workouts = started
                .filter { (_, startedAt) -> day == null || startedAt.toLocalDate() == day }
                .map { (workout, startedAt) -> workout.toSummary(startedAt) },
            isLoading = !isLoaded,
            message = message,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        HistoryUiState(month = month.value, today = today()),
    )

    fun onEvent(event: HistoryUiEvent) {
        when (event) {
            PreviousMonthClicked -> changeMonth(month.value.minusMonths(1))
            NextMonthClicked -> if (month.value < YearMonth.from(today())) changeMonth(month.value.plusMonths(1))
            is DayClicked -> selectedDay.update { if (it == event.date) null else event.date }
            DayFilterCleared -> selectedDay.value = null
            is DeleteWorkout -> delete(event.workoutId)
            is UndoDeleteClicked -> undoDelete(event.workoutId)
            is MessageShown -> if (message.value == event.message) dropMessage()
            ScreenLeft -> dropMessage()
        }
    }

    /** Also drops the undo copy: once its message is gone, a delete is final. */
    private fun dropMessage() {
        message.value = null
        deletedWorkout = null
    }

    private fun today(): LocalDate = LocalDate.now(clock.withZone(zone()))

    private fun changeMonth(newMonth: YearMonth) {
        month.value = newMonth
        selectedDay.value = null
    }

    /** Deleting a second workout replaces the copy: only the last delete can be undone. */
    private fun delete(workoutId: Long) {
        viewModelScope.launch {
            runWrite {
                val workout = repository.observeWorkout(workoutId).first() ?: return@runWrite
                repository.deleteWorkout(workoutId)
                deletedWorkout = workout
                message.value = HistoryMessage.WorkoutDeleted(workoutId)
            }.onFailure { message.value = HistoryMessage.ActionFailed }
        }
    }

    /** Only while the message of that very delete is current. */
    private fun undoDelete(workoutId: Long) {
        val workout = deletedWorkout?.takeIf { message.value == HistoryMessage.WorkoutDeleted(workoutId) } ?: return
        deletedWorkout = null
        message.value = null
        viewModelScope.launch {
            runWrite { repository.restoreWorkout(workout) }
                .onFailure { message.value = HistoryMessage.RestoreFailed }
        }
    }

    private class MonthWorkouts(val month: YearMonth, val workouts: List<Workout>)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun Workout.toSummary(startedAt: LocalDateTime) = WorkoutSummaryUi(
    id = id,
    name = name,
    startedAt = startedAt,
    duration = duration,
    exerciseCount = exercises.size,
    volumeKg = volumeKg,
)
