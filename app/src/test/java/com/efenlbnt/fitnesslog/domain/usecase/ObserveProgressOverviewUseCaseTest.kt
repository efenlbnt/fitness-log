package com.efenlbnt.fitnesslog.domain.usecase

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.WEEKLY_VOLUME_WEEKS
import com.efenlbnt.fitnesslog.domain.model.WeeklyStreak
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.at
import com.efenlbnt.fitnesslog.domain.model.finishedWorkout
import com.efenlbnt.fitnesslog.domain.model.performed
import com.efenlbnt.fitnesslog.domain.model.squat
import com.efenlbnt.fitnesslog.domain.model.workoutSet
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveProgressOverviewUseCaseTest {

    /** Wednesday; with ISO weeks the current week starts on Monday 2026-11-30. */
    private val clock = MutableClock(at("2026-12-02", hour = 12))

    private suspend fun overview(vararg workouts: Workout) =
        ObserveProgressOverviewUseCase(
            FakeWorkoutRepository(workouts = workouts.toList()),
            FakeSettingsRepository(),
            clock,
        )(
            ZoneOffset.UTC,
            WeekFields.ISO,
        ).first()

    @Test
    fun withoutWorkouts_everythingIsZeroOrEmpty() = runTest {
        val overview = overview()

        assertEquals(0, overview.workoutsThisWeek)
        assertEquals(0.0, overview.volumeThisWeekKg, 0.0)
        assertEquals(WeeklyStreak(weeks = 0, daysThisWeek = 0, targetDays = 4), overview.streak)
        assertEquals(List(WEEKLY_VOLUME_WEEKS) { 0.0 }, overview.weeklyVolumes.map { it.volumeKg })
        assertEquals(emptyList<Any>(), overview.exercises)
    }

    @Test
    fun summarisesTheCurrentWeek_andListsWeightRepsExercisesMostRecentFirst() = runTest {
        val lastWeek = finishedWorkout(1, at("2026-11-25"), performed(bench, workoutSet(100.0, 3)))
        val monday = finishedWorkout(
            2,
            at("2026-11-30"),
            performed(bench, workoutSet(100.0, 5)),
            performed(pullUp, workoutSet(null, 10)),
        )
        val tuesday = finishedWorkout(3, at("2026-12-01"), performed(squat, workoutSet(50.0, 10)))

        val overview = overview(lastWeek, monday, tuesday)

        assertEquals(2, overview.workoutsThisWeek)
        assertEquals(1_000.0, overview.volumeThisWeekKg, 0.0)
        assertEquals(WeeklyStreak(weeks = 0, daysThisWeek = 2, targetDays = 4), overview.streak)
        assertEquals(listOf(300.0, 1_000.0), overview.weeklyVolumes.takeLast(2).map { it.volumeKg })
        assertEquals(listOf(squat, bench), overview.exercises)
    }

    @Test
    fun streak_isRecomputedWhenTheTargetSettingChanges() = runTest {
        val settings = FakeSettingsRepository()
        val monday = finishedWorkout(1, at("2026-11-30"), performed(bench, workoutSet(100.0, 5)))
        val tuesday = finishedWorkout(2, at("2026-12-01"), performed(bench, workoutSet(100.0, 5)))
        val repository = FakeWorkoutRepository(workouts = listOf(monday, tuesday))
        val useCase = ObserveProgressOverviewUseCase(repository, settings, clock)

        useCase(ZoneOffset.UTC, WeekFields.ISO).test {
            assertEquals(WeeklyStreak(weeks = 0, daysThisWeek = 2, targetDays = 4), awaitItem().streak)

            settings.setWeeklyStreakTargetDays(2)

            assertEquals(WeeklyStreak(weeks = 1, daysThisWeek = 2, targetDays = 2), awaitItem().streak)
        }
    }
}
