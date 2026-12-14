package com.efenlbnt.fitnesslog.ui.history

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DayClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DayFilterCleared
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.DeleteWorkout
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.NextMonthClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.PreviousMonthClicked
import com.efenlbnt.fitnesslog.ui.history.HistoryUiEvent.UndoDeleteClicked
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Runs the ViewModel against [FakeWorkoutRepository] with a fixed clock and time zone. The main dispatcher is
 * unconfined, so every event (including its database writes) has been handled when [HistoryViewModel.onEvent]
 * returns.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val istanbul = ZoneId.of("Europe/Istanbul")

    private lateinit var repository: WorkoutRepository
    private lateinit var viewModel: HistoryViewModel

    /** Creates the ViewModel at [now] in [zone] and keeps [HistoryViewModel.uiState] subscribed for the whole test. */
    private fun TestScope.createViewModel(
        now: Instant,
        zone: ZoneId = istanbul,
        workouts: List<Workout> = emptyList(),
        repository: WorkoutRepository = FakeWorkoutRepository(workouts = workouts),
    ) {
        this@HistoryViewModelTest.repository = repository
        viewModel = HistoryViewModel(repository, Clock.fixed(now, ZoneOffset.UTC)) { zone }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private val state get() = viewModel.uiState.value

    private val shownIds get() = state.workouts.map { it.id }

    /** [dateTime] (ISO local date-time) in [zone]. */
    private fun at(dateTime: String, zone: ZoneId = istanbul): Instant =
        LocalDateTime.parse(dateTime).atZone(zone).toInstant()

    private fun finished(id: Long, startedAt: Instant, exercises: List<WorkoutExercise> = emptyList()) =
        Workout(id = id, startedAt = startedAt, finishedAt = startedAt + Duration.ofMinutes(50), exercises = exercises)

    private fun date(month: Int, day: Int, year: Int = 2026): LocalDate = LocalDate.of(year, month, day)

    // Month and day boundaries

    @Test
    fun month_includesItsFirstLocalMidnight_andExcludesTheNextMonthsFirstLocalMidnight() = runTest {
        createViewModel(
            now = at("2026-12-15T12:00"),
            workouts = listOf(
                finished(1, at("2026-11-30T23:59:59")),
                finished(2, at("2026-12-01T00:00")),
                finished(3, at("2026-12-31T23:59:59")),
                finished(4, at("2027-01-01T00:00")),
            ),
        )

        assertEquals(YearMonth.of(2026, 12), state.month)
        assertFalse(state.isLoading)
        assertEquals(listOf(3L, 2L), shownIds)
        assertEquals(setOf(date(12, 1), date(12, 31)), state.workoutDays)

        viewModel.onEvent(PreviousMonthClicked)

        assertEquals(listOf(1L), shownIds)
        assertEquals(setOf(date(11, 30)), state.workoutDays)
    }

    @Test
    fun workoutBeforeUtcMidnight_isOnTheNextDayAndMonth_inIstanbul() = runTest {
        // 22:30 UTC on 30 November is 01:30 on 1 December in Istanbul (UTC+3).
        createViewModel(
            now = Instant.parse("2026-12-10T12:00:00Z"),
            zone = istanbul,
            workouts = listOf(finished(1, Instant.parse("2026-11-30T22:30:00Z"))),
        )

        assertEquals(listOf(1L), shownIds)
        assertEquals(LocalDateTime.of(2026, 12, 1, 1, 30), state.workouts.single().startedAt)
        assertEquals(setOf(date(12, 1)), state.workoutDays)

        viewModel.onEvent(PreviousMonthClicked)

        assertEquals(emptyList<Long>(), shownIds)
    }

    @Test
    fun workoutBeforeUtcMidnight_staysOnItsDayAndMonth_inUtc() = runTest {
        createViewModel(
            now = Instant.parse("2026-12-10T12:00:00Z"),
            zone = ZoneOffset.UTC,
            workouts = listOf(finished(1, Instant.parse("2026-11-30T22:30:00Z"))),
        )

        assertEquals(emptyList<Long>(), shownIds)

        viewModel.onEvent(PreviousMonthClicked)

        assertEquals(listOf(1L), shownIds)
        assertEquals(LocalDateTime.of(2026, 11, 30, 22, 30), state.workouts.single().startedAt)
        assertEquals(setOf(date(11, 30)), state.workoutDays)
    }

    @Test
    fun todayAndTheStartMonth_followTheZone() = runTest {
        val now = Instant.parse("2026-11-30T22:30:00Z")

        createViewModel(now = now, zone = istanbul)
        assertEquals(date(12, 1), state.today)
        assertEquals(YearMonth.of(2026, 12), state.month)

        createViewModel(now = now, zone = ZoneOffset.UTC)
        assertEquals(date(11, 30), state.today)
        assertEquals(YearMonth.of(2026, 11), state.month)
    }

    @Test
    fun summary_hasLocalStartTime_duration_exerciseCount_andVolumeOfCompletedSets() = runTest {
        val workout = finished(
            id = 1,
            startedAt = at("2026-12-03T18:05"),
            exercises = listOf(
                WorkoutExercise(
                    id = 1,
                    exercise = bench,
                    order = 0,
                    sets = listOf(
                        WorkoutSet(id = 1, order = 0, weightKg = 62.5, reps = 8, completed = true),
                        WorkoutSet(id = 2, order = 1, weightKg = 100.0, reps = 1, completed = false),
                    ),
                ),
                WorkoutExercise(
                    id = 2,
                    exercise = plank,
                    order = 1,
                    sets = listOf(WorkoutSet(id = 3, order = 0, durationSec = 60, completed = true)),
                ),
            ),
        ).copy(name = "Push Day")
        createViewModel(now = at("2026-12-15T12:00"), workouts = listOf(workout))

        assertEquals(
            WorkoutSummaryUi(
                id = 1,
                name = "Push Day",
                startedAt = LocalDateTime.of(2026, 12, 3, 18, 5),
                duration = Duration.ofMinutes(50),
                exerciseCount = 2,
                volumeKg = 500.0,
            ),
            state.workouts.single(),
        )
    }

    // Navigation and day filter

    @Test
    fun nextMonth_isNotOfferedInTheCurrentMonth_andMonthsCrossTheYear() = runTest {
        createViewModel(
            now = at("2027-01-05T10:00"),
            workouts = listOf(finished(1, at("2026-12-31T23:30"))),
        )
        assertEquals(YearMonth.of(2027, 1), state.month)
        assertFalse(state.canGoToNextMonth)

        viewModel.onEvent(NextMonthClicked)
        assertEquals(YearMonth.of(2027, 1), state.month)

        viewModel.onEvent(PreviousMonthClicked)
        assertEquals(YearMonth.of(2026, 12), state.month)
        assertTrue(state.canGoToNextMonth)
        assertEquals(listOf(1L), shownIds)

        viewModel.onEvent(NextMonthClicked)
        viewModel.onEvent(NextMonthClicked)
        assertEquals(YearMonth.of(2027, 1), state.month)
        assertEquals(emptyList<Long>(), shownIds)
    }

    @Test
    fun dayFilter_togglesPerDay_andIsClearedByDayFilterClearedAndByMonthChange() = runTest {
        createViewModel(
            now = at("2026-12-15T12:00"),
            workouts = listOf(
                finished(1, at("2026-12-03T09:00")),
                finished(2, at("2026-12-03T18:00")),
                finished(3, at("2026-12-10T07:00")),
            ),
        )
        val allDays = setOf(date(12, 3), date(12, 10))

        viewModel.onEvent(DayClicked(date(12, 3)))
        assertEquals(date(12, 3), state.selectedDay)
        assertEquals(listOf(2L, 1L), shownIds)
        assertEquals(allDays, state.workoutDays)

        viewModel.onEvent(DayClicked(date(12, 10)))
        assertEquals(listOf(3L), shownIds)

        viewModel.onEvent(DayClicked(date(12, 10)))
        assertNull(state.selectedDay)
        assertEquals(listOf(3L, 2L, 1L), shownIds)

        viewModel.onEvent(DayClicked(date(12, 5)))
        assertEquals(date(12, 5), state.selectedDay)
        assertEquals(emptyList<Long>(), shownIds)

        viewModel.onEvent(DayFilterCleared)
        assertNull(state.selectedDay)
        assertEquals(listOf(3L, 2L, 1L), shownIds)

        viewModel.onEvent(DayClicked(date(12, 3)))
        viewModel.onEvent(PreviousMonthClicked)
        assertNull(state.selectedDay)
    }

    // Delete and undo

    private val pushDay = finished(
        id = 5,
        startedAt = at("2026-12-03T18:00"),
        exercises = listOf(
            WorkoutExercise(
                id = 11,
                exercise = bench,
                order = 0,
                sets = listOf(
                    WorkoutSet(id = 21, order = 0, weightKg = 60.0, reps = 10, completed = true),
                    WorkoutSet(id = 22, order = 1, weightKg = 62.5, reps = 8, completed = true),
                ),
                restSec = 120,
            ),
            WorkoutExercise(
                id = 12,
                exercise = plank,
                order = 1,
                sets = listOf(WorkoutSet(id = 23, order = 0, durationSec = 60, completed = true)),
            ),
        ),
    ).copy(name = "Push Day", note = "Felt strong")

    private suspend fun stored(id: Long) = repository.observeWorkout(id).first()

    @Test
    fun deleteThenUndo_restoresTheWorkoutWithAllIds() = runTest {
        createViewModel(now = at("2026-12-15T12:00"), workouts = listOf(pushDay))

        viewModel.onEvent(DeleteWorkout(5))

        assertNull(stored(5))
        assertEquals(emptyList<Long>(), shownIds)
        assertEquals(HistoryMessage.WorkoutDeleted(5), state.message)

        viewModel.onEvent(UndoDeleteClicked(5))

        assertEquals(pushDay, stored(5))
        assertEquals(listOf(5L), shownIds)
        assertNull(state.message)
    }

    @Test
    fun afterTheMessageIsShown_undoRestoresNothing() = runTest {
        createViewModel(now = at("2026-12-15T12:00"), workouts = listOf(pushDay))

        viewModel.onEvent(DeleteWorkout(5))
        viewModel.onEvent(MessageShown(HistoryMessage.WorkoutDeleted(5)))
        viewModel.onEvent(UndoDeleteClicked(5))

        assertNull(state.message)
        assertNull(stored(5))
        assertEquals(emptyList<Long>(), shownIds)
    }

    private val legDay = finished(id = 6, startedAt = at("2026-12-05T18:00")).copy(name = "Legs")

    @Test
    fun twoDeletes_onlyTheLastCanBeUndone() = runTest {
        createViewModel(now = at("2026-12-15T12:00"), workouts = listOf(pushDay, legDay))

        viewModel.onEvent(DeleteWorkout(5))
        viewModel.onEvent(DeleteWorkout(6))
        assertEquals(HistoryMessage.WorkoutDeleted(6), state.message)

        viewModel.onEvent(UndoDeleteClicked(5))
        assertNull(stored(5))
        assertNull(stored(6))
        assertEquals(HistoryMessage.WorkoutDeleted(6), state.message)

        viewModel.onEvent(UndoDeleteClicked(6))
        assertNull(stored(5))
        assertEquals(legDay, stored(6))
        assertEquals(listOf(6L), shownIds)
    }

    @Test
    fun messageShownOfAnOlderMessage_keepsTheNewerCopy() = runTest {
        createViewModel(now = at("2026-12-15T12:00"), workouts = listOf(pushDay, legDay))

        viewModel.onEvent(DeleteWorkout(5))
        viewModel.onEvent(DeleteWorkout(6))
        viewModel.onEvent(MessageShown(HistoryMessage.WorkoutDeleted(5)))

        assertEquals(HistoryMessage.WorkoutDeleted(6), state.message)

        viewModel.onEvent(UndoDeleteClicked(6))
        assertEquals(legDay, stored(6))
    }

    @Test
    fun screenLeft_dropsTheMessageAndTheCopy_soTheDeleteIsFinal() = runTest {
        createViewModel(now = at("2026-12-15T12:00"), workouts = listOf(pushDay))

        viewModel.onEvent(DeleteWorkout(5))
        viewModel.onEvent(HistoryUiEvent.ScreenLeft)

        assertNull(state.message)

        viewModel.onEvent(UndoDeleteClicked(5))
        assertNull(stored(5))
        assertNull(state.message)
    }

    @Test
    fun failedDelete_showsActionFailed_andKeepsTheWorkout() = runTest {
        val fake = FakeWorkoutRepository(workouts = listOf(pushDay))
        val failingDelete = object : WorkoutRepository by fake {
            override suspend fun deleteWorkout(workoutId: Long) {
                error("Disk full")
            }
        }
        createViewModel(now = at("2026-12-15T12:00"), repository = failingDelete)

        viewModel.onEvent(DeleteWorkout(5))

        assertEquals(HistoryMessage.ActionFailed, state.message)
        assertEquals(pushDay, stored(5))
        assertEquals(listOf(5L), shownIds)
    }

    @Test
    fun failedRestore_showsRestoreFailed_andDropsTheCopy() = runTest {
        val fake = FakeWorkoutRepository(workouts = listOf(pushDay))
        val failingRestore = object : WorkoutRepository by fake {
            override suspend fun restoreWorkout(workout: Workout) {
                error("Exercise no longer exists")
            }
        }
        createViewModel(now = at("2026-12-15T12:00"), repository = failingRestore)

        viewModel.onEvent(DeleteWorkout(5))
        viewModel.onEvent(UndoDeleteClicked(5))

        assertEquals(HistoryMessage.RestoreFailed, state.message)
        assertNull(stored(5))

        viewModel.onEvent(MessageShown(HistoryMessage.RestoreFailed))
        viewModel.onEvent(UndoDeleteClicked(5))

        assertNull(state.message)
    }
}
