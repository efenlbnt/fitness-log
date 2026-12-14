package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HasWorkoutOnDateUseCaseTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")
    private val date = LocalDate.of(2026, 12, 7)

    private fun at(local: String, zone: ZoneId = istanbul): Instant =
        LocalDateTime.parse(local).atZone(zone).toInstant()

    private fun finished(id: Long, startedAt: Instant) =
        Workout(id = id, startedAt = startedAt, finishedAt = startedAt.plusSeconds(3_600))

    private fun active(id: Long, startedAt: Instant) = Workout(id = id, startedAt = startedAt)

    private suspend fun hasWorkout(vararg workouts: Workout, zone: ZoneId = istanbul): Boolean =
        HasWorkoutOnDateUseCase(FakeWorkoutRepository(workouts = workouts.toList()))(date, zone)

    @Test
    fun noWorkouts_isFalse() = runTest {
        assertFalse(hasWorkout())
    }

    @Test
    fun finishedWorkoutStartedThatDay_isTrue() = runTest {
        assertTrue(hasWorkout(finished(1, at("2026-12-07T09:00"))))
    }

    @Test
    fun activeWorkoutStartedThatDay_isTrue() = runTest {
        assertTrue(hasWorkout(active(1, at("2026-12-07T17:30"))))
    }

    @Test
    fun activeWorkoutStartedTheDayBefore_isFalse() = runTest {
        // Still running past midnight, but it belongs to the day it was started on.
        assertFalse(hasWorkout(active(1, at("2026-12-06T23:30"))))
    }

    @Test
    fun finishedWorkoutOnOtherDays_isFalse() = runTest {
        assertFalse(hasWorkout(finished(1, at("2026-12-06T23:59:59")), finished(2, at("2026-12-08T00:00"))))
    }

    @Test
    fun startOfDay_isIncluded_startOfNextDay_isExcluded() = runTest {
        assertTrue(hasWorkout(finished(1, at("2026-12-07T00:00"))))
        assertTrue(hasWorkout(active(1, at("2026-12-07T00:00"))))
        assertTrue(hasWorkout(finished(1, at("2026-12-07T23:59:59.999"))))
        assertFalse(hasWorkout(finished(1, at("2026-12-08T00:00"))))
        assertFalse(hasWorkout(active(1, at("2026-12-08T00:00"))))
    }

    @Test
    fun dayBoundsAreInTheGivenZone() = runTest {
        // 22:00 UTC on Dec 6 is 01:00 on Dec 7 in Istanbul (UTC+3).
        val startedAt = at("2026-12-06T22:00", ZoneOffset.UTC)

        assertTrue(hasWorkout(finished(1, startedAt), zone = istanbul))
        assertFalse(hasWorkout(finished(1, startedAt), zone = ZoneOffset.UTC))
        assertTrue(hasWorkout(active(1, startedAt), zone = istanbul))
        assertFalse(hasWorkout(active(1, startedAt), zone = ZoneOffset.UTC))
    }

    @Test
    fun activeWorkoutFromTheDayBefore_doesNotHideAFinishedOneThatDay() = runTest {
        assertTrue(hasWorkout(active(1, at("2026-12-06T23:30")), finished(2, at("2026-12-07T08:00"))))
    }
}
