package com.efenlbnt.fitnesslog.ui.progress

import com.efenlbnt.fitnesslog.data.lifecycle.FakeForegroundReturns
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ProgressRange
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.at
import com.efenlbnt.fitnesslog.domain.model.finishedWorkout
import com.efenlbnt.fitnesslog.domain.model.performed
import com.efenlbnt.fitnesslog.domain.model.squat
import com.efenlbnt.fitnesslog.domain.model.workoutSet
import com.efenlbnt.fitnesslog.domain.usecase.ObserveExerciseProgressUseCase
import com.efenlbnt.fitnesslog.domain.usecase.ObserveProgressOverviewUseCase
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.testutil.MutableClock
import com.efenlbnt.fitnesslog.ui.progress.ProgressUiEvent.ExerciseSelected
import com.efenlbnt.fitnesslog.ui.progress.ProgressUiEvent.RangeSelected
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Runs the ViewModel with the real use cases on [FakeWorkoutRepository], in UTC with a fixed "today". */
@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Friday; with ISO weeks its week starts on Monday 2026-11-30. */
    private val today = LocalDate.of(2026, 12, 4)

    private val settings = FakeSettingsRepository()
    private val locale = MutableStateFlow(Locale.US)
    private val clock = MutableClock(today.atTime(20, 0).toInstant(ZoneOffset.UTC))
    private val foregroundReturns = FakeForegroundReturns()
    private lateinit var repository: FakeWorkoutRepository
    private lateinit var viewModel: ProgressViewModel

    private val state get() = viewModel.uiState.value

    private fun TestScope.createViewModel(
        workouts: List<Workout> = emptyList(),
        weekFields: (Locale) -> WeekFields = { WeekFields.ISO },
    ) {
        repository = FakeWorkoutRepository(workouts = workouts)
        viewModel = ProgressViewModel(
            ObserveProgressOverviewUseCase(repository, settings, clock),
            ObserveExerciseProgressUseCase(repository, clock),
            clock = clock,
            foregroundReturns = foregroundReturns,
            zone = { ZoneOffset.UTC },
            weekFields = weekFields,
            locale = locale,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    /** A finished workout at 18:00 UTC on [date] with one completed set of [weightKg] × [reps] of [exercise]. */
    private fun workout(
        id: Long,
        date: LocalDate,
        exercise: Exercise,
        weightKg: Double = 100.0,
        reps: Int = 1,
    ) = finishedWorkout(id, at(date.toString()), performed(exercise, workoutSet(weightKg, reps)))

    @Test
    fun noWorkouts_isLoadedWithoutData() = runTest {
        createViewModel()

        assertFalse(state.isLoading)
        assertFalse(state.hasData)
        assertEquals(12, state.weeklyVolumes.size)
        assertTrue(state.weeklyVolumes.all { it.valueKg == 0.0 })
        assertEquals(emptyList<ExerciseOption>(), state.exercises)
        assertNull(state.selectedExerciseId)
        assertNull(state.records)
    }

    @Test
    fun onlyNonWeightRepsWorkouts_haveDataButNoExerciseToChart() = runTest {
        createViewModel(listOf(workout(1, today, plank, weightKg = 0.0)))

        assertTrue(state.hasData)
        assertEquals(1, state.workoutsThisWeek)
        assertEquals(emptyList<ExerciseOption>(), state.exercises)
        assertNull(state.selectedExerciseId)
        assertEquals(emptyList<DatedValue>(), state.oneRepMaxHistory)
    }

    @Test
    fun defaultSelection_isTheMostRecentExercise_whileTheListIsSortedByName() = runTest {
        createViewModel(
            listOf(
                workout(1, today.minusDays(3), bench, weightKg = 100.0),
                workout(2, today.minusDays(1), squat, weightKg = 140.0),
            ),
        )

        assertEquals(listOf("Bench Press", "Squat"), state.exercises.map { it.displayName })
        assertEquals(squat.id, state.selectedExerciseId)
        assertEquals(listOf(DatedValue(today.minusDays(1), 140.0)), state.oneRepMaxHistory)
        assertEquals(DatedValue(today.minusDays(1), 140.0), state.records?.heaviestWeight)

        viewModel.onEvent(ExerciseSelected(bench.id))

        assertEquals(bench.id, state.selectedExerciseId)
        assertEquals(listOf(DatedValue(today.minusDays(3), 100.0)), state.oneRepMaxHistory)
    }

    @Test
    fun rangeChange_reloadsTheHistory_andKeepsAllTimeRecords() = runTest {
        createViewModel(
            listOf(
                workout(1, today.minusDays(60), bench, weightKg = 110.0),
                workout(2, today.minusDays(10), bench, weightKg = 100.0),
            ),
        )

        assertEquals(ProgressRange.THREE_MONTHS, state.range)
        assertEquals(listOf(110.0, 100.0), state.oneRepMaxHistory.map { it.valueKg })

        viewModel.onEvent(RangeSelected(ProgressRange.MONTH))

        assertEquals(ProgressRange.MONTH, state.range)
        assertEquals(listOf(100.0), state.oneRepMaxHistory.map { it.valueKg })
        assertEquals(110.0, state.records?.heaviestWeight?.valueKg)
    }

    @Test
    fun selectedExerciseWithoutDataAnymore_fallsBackToTheMostRecentExercise() = runTest {
        createViewModel(
            listOf(
                workout(1, today.minusDays(3), bench, weightKg = 100.0),
                workout(2, today.minusDays(1), squat, weightKg = 140.0),
            ),
        )
        viewModel.onEvent(ExerciseSelected(bench.id))

        repository.deleteWorkout(1)

        assertEquals(listOf("Squat"), state.exercises.map { it.displayName })
        assertEquals(squat.id, state.selectedExerciseId)
        assertEquals(listOf(DatedValue(today.minusDays(1), 140.0)), state.oneRepMaxHistory)
        assertEquals(140.0, state.records?.heaviestWeight?.valueKg)
    }

    @Test
    fun userSelection_isKeptWhenTheDataChanges() = runTest {
        createViewModel(
            listOf(
                workout(1, today.minusDays(3), bench, weightKg = 100.0),
                workout(2, today.minusDays(2), squat, weightKg = 140.0),
            ),
        )
        viewModel.onEvent(ExerciseSelected(bench.id))

        // A newer squat workout would change the default, but not the user's choice.
        repository.restoreWorkout(workout(3, today.minusDays(1), squat, weightKg = 150.0))

        assertEquals(bench.id, state.selectedExerciseId)
        assertEquals(listOf(DatedValue(today.minusDays(3), 100.0)), state.oneRepMaxHistory)
        assertEquals(100.0, state.records?.heaviestWeight?.valueKg)
    }

    @Test
    fun streak_usesTheTargetFromTheSettings_andFollowsItsChanges() = runTest {
        settings.setWeeklyStreakTargetDays(2)
        createViewModel(listOf(workout(1, today.minusDays(1), bench), workout(2, today, bench)))

        assertEquals(1, state.streakWeeks)
        assertEquals(2, state.streakDaysThisWeek)
        assertEquals(2, state.streakTargetDays)

        settings.setWeeklyStreakTargetDays(3)

        assertEquals(0, state.streakWeeks)
        assertEquals(3, state.streakTargetDays)
    }

    @Test
    fun languageChange_rederivesExerciseNamesAndTheFirstDayOfTheWeek() = runTest {
        val sunday = LocalDate.of(2026, 11, 29)
        val benchTr = bench.copy(nameTr = "Göğüs Presi")
        createViewModel(listOf(workout(1, sunday, benchTr)), weekFields = WeekFields::of)
        // US weeks start on Sunday: the workout is in the current week.
        assertEquals(listOf("Bench Press"), state.exercises.map { it.displayName })
        assertEquals(1, state.workoutsThisWeek)

        locale.value = Locale.forLanguageTag("tr-TR")

        // Turkish weeks start on Monday (2026-11-30): the Sunday belongs to the week before.
        assertEquals(listOf("Göğüs Presi"), state.exercises.map { it.displayName })
        assertEquals(0, state.workoutsThisWeek)
    }

    /** Moves the clock and the virtual time on together, so the midnight timer fires when the clock gets there. */
    private fun TestScope.passTime(duration: Duration) {
        clock.advanceBy(duration)
        testScheduler.advanceTimeBy(duration.toMillis())
        testScheduler.runCurrent()
    }

    // The ISO week of [today] ends on Sunday 2026-12-06; the clock starts at 20:00, 4 hours before midnight.

    @Test
    fun dayChange_atMidnightWhileOpen_recomputesThisWeek() = runTest {
        createViewModel(listOf(workout(1, today, bench)), weekFields = { WeekFields.ISO })
        passTime(Duration.ofHours(4)) // Saturday 00:00
        passTime(Duration.ofDays(1)) // Sunday 00:00
        assertEquals(1, state.workoutsThisWeek)

        passTime(Duration.ofDays(1)) // Monday 2026-12-07 00:00: a new week without workouts

        assertEquals(0, state.workoutsThisWeek)
    }

    @Test
    fun returningToTheForeground_recomputesWhenTheDayHasChanged() = runTest {
        createViewModel(listOf(workout(1, today, bench)), weekFields = { WeekFields.ISO })
        // The timer did not run (e.g. the device slept), the clock moved on to Monday 2026-12-07.
        clock.advanceBy(Duration.ofHours(76))
        assertEquals(1, state.workoutsThisWeek)

        foregroundReturns.returnToForeground()

        assertEquals(0, state.workoutsThisWeek)
    }
}
