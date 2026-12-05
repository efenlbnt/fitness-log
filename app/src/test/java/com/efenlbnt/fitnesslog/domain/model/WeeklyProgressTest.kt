package com.efenlbnt.fitnesslog.domain.model

import com.efenlbnt.fitnesslog.domain.usecase.bench
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class WeeklyProgressTest {

    private val zone = ZoneOffset.UTC

    /** Weeks start on Monday. */
    private val weekFields = WeekFields.ISO

    /** Wednesday; its week starts on Monday 2026-11-30. */
    private val today = LocalDate.of(2026, 12, 2)

    private fun workoutOn(date: LocalDate, hour: Int = 18) = Workout(
        startedAt = date.atTime(LocalTime.of(hour, 0)).toInstant(zone),
        finishedAt = date.atTime(LocalTime.of(hour + 1, 0)).toInstant(zone),
    )

    private fun workoutsOn(vararg days: String) = days.map { workoutOn(LocalDate.parse(it)) }

    /** Weeks start on Sunday. */
    private val usWeeks = WeekFields.of(Locale.US)

    /** Weeks start on Monday. */
    private val trWeeks = WeekFields.of(Locale.forLanguageTag("tr-TR"))

    /** A finished workout at 18:00 UTC on [date] with a single completed set worth [volumeKg]. */
    private fun workoutWithVolume(date: String, volumeKg: Double) =
        finishedWorkout(0, at(date), performed(bench, workoutSet(volumeKg, 1)))

    /** [weeklyStreak] with the default target of [WEEKLY_STREAK_TARGET_DAYS] days. */
    private fun streak(workouts: List<Workout>, today: LocalDate, zone: ZoneId, weekFields: WeekFields) =
        weeklyStreak(workouts, today, zone, weekFields, WEEKLY_STREAK_TARGET_DAYS)

    private fun expected(weeks: Int, daysThisWeek: Int) = WeeklyStreak(weeks, daysThisWeek, WEEKLY_STREAK_TARGET_DAYS)

    @Test
    fun streak_countsConsecutiveWeeksWithTargetDays_andSkipsUnfinishedCurrentWeek() {
        val workouts =
            // Current week: 2 days, below the target, so not counted but not breaking the streak either.
            workoutsOn("2026-11-30", "2026-12-02") +
                // Previous week: 5 workouts on 4 distinct days (two on Tuesday).
                workoutsOn("2026-11-23", "2026-11-24", "2026-11-26", "2026-11-28") +
                workoutOn(LocalDate.parse("2026-11-24"), hour = 7) +
                // Two weeks ago: 4 days.
                workoutsOn("2026-11-16", "2026-11-17", "2026-11-19", "2026-11-21") +
                // Three weeks ago: only 3 days, which ends the streak.
                workoutsOn("2026-11-09", "2026-11-11", "2026-11-13") +
                // Four weeks ago: 4 days, but behind the gap.
                workoutsOn("2026-11-02", "2026-11-03", "2026-11-05", "2026-11-07")

        val streak = streak(workouts, today, zone, weekFields)

        assertEquals(expected(weeks = 2, daysThisWeek = 2), streak)
    }

    @Test
    fun streak_usesTheGivenTargetDays() {
        // Previous week 2 days, two weeks ago 1 day.
        val workouts = workoutsOn("2026-11-23", "2026-11-25", "2026-11-17")

        assertEquals(WeeklyStreak(1, 0, 2), weeklyStreak(workouts, today, zone, weekFields, targetDays = 2))
        assertEquals(WeeklyStreak(2, 0, 1), weeklyStreak(workouts, today, zone, weekFields, targetDays = 1))
    }

    @Test
    fun streak_ofNoWorkouts_isZero() {
        assertEquals(expected(weeks = 0, daysThisWeek = 0), streak(emptyList(), today, zone, weekFields))
    }

    @Test
    fun streak_countsTwoWorkoutsOnTheSameDayAsOneDay() {
        // Previous week: 4 workouts but only 3 distinct days.
        val workouts = workoutsOn("2026-11-23", "2026-11-25", "2026-11-27") +
            workoutOn(LocalDate.parse("2026-11-27"), hour = 7)

        assertEquals(expected(weeks = 0, daysThisWeek = 0), streak(workouts, today, zone, weekFields))
    }

    @Test
    fun streak_countsWeeksWithExactlyTargetDays_includingTheCurrentWeekOnceReached() {
        // Sunday, the last day of the current week.
        val sunday = LocalDate.of(2026, 12, 6)
        val workouts = workoutsOn("2026-11-30", "2026-12-02", "2026-12-04", "2026-12-06") +
            workoutsOn("2026-11-23", "2026-11-24", "2026-11-25", "2026-11-26")

        assertEquals(expected(weeks = 2, daysThisWeek = 4), streak(workouts, sunday, zone, weekFields))
    }

    @Test
    fun streak_isBrokenByAWeekWithoutWorkouts() {
        val workouts = workoutsOn("2026-11-23", "2026-11-24", "2026-11-25", "2026-11-26") +
            // Two weeks ago: nothing. Three weeks ago: 4 days, but behind the gap.
            workoutsOn("2026-11-09", "2026-11-10", "2026-11-11", "2026-11-12")

        assertEquals(expected(weeks = 1, daysThisWeek = 0), streak(workouts, today, zone, weekFields))
    }

    @Test
    fun streak_dependsOnTheFirstDayOfWeek() {
        // Sunday to Wednesday: one Sunday-based week, but split across two Monday-based weeks.
        val workouts = workoutsOn("2026-11-22", "2026-11-23", "2026-11-24", "2026-11-25")

        assertEquals(LocalDate.of(2026, 11, 22), weekStart(LocalDate.of(2026, 11, 22), usWeeks))
        assertEquals(LocalDate.of(2026, 11, 16), weekStart(LocalDate.of(2026, 11, 22), trWeeks))
        assertEquals(expected(weeks = 1, daysThisWeek = 0), streak(workouts, today, zone, usWeeks))
        assertEquals(expected(weeks = 0, daysThisWeek = 0), streak(workouts, today, zone, trWeeks))
    }

    @Test
    fun streak_usesTheLocalDateInTheGivenZone() {
        val istanbul = ZoneId.of("Europe/Istanbul")
        val workouts = workoutsOn("2026-11-24", "2026-11-25", "2026-11-26") +
            // Sunday 22:30 UTC is Monday 01:30 in Istanbul (UTC+3), the first day of the current week.
            finishedWorkout(0, Instant.parse("2026-11-29T22:30:00Z"))

        assertEquals(expected(weeks = 1, daysThisWeek = 0), streak(workouts, today, zone, weekFields))
        assertEquals(expected(weeks = 0, daysThisWeek = 1), streak(workouts, today, istanbul, weekFields))
    }

    @Test
    fun weeklyVolumes_coverTwelveWeeksOldestFirst_withEmptyWeeksAsZero() {
        val workouts = listOf(
            // Twelve weeks ago: outside the window.
            workoutWithVolume("2026-09-09", 999.0),
            // Eleven weeks ago: the oldest week shown.
            workoutWithVolume("2026-09-16", 300.0),
            // Current week: two workouts add up.
            workoutWithVolume("2026-11-30", 500.0),
            workoutWithVolume("2026-12-02", 250.0),
        )

        val volumes = weeklyVolumes(workouts, today, zone, weekFields)

        assertEquals(WEEKLY_VOLUME_WEEKS, volumes.size)
        assertEquals((11L downTo 0L).map { LocalDate.of(2026, 11, 30).minusWeeks(it) }, volumes.map { it.weekStart })
        assertEquals(listOf(300.0) + List(10) { 0.0 } + 750.0, volumes.map { it.volumeKg })
    }

    @Test
    fun weeklyVolumes_putSundayInTheWeekOfTheGivenFirstDay() {
        val workouts = listOf(workoutWithVolume("2026-11-29", 500.0))

        // Sunday starts the current US week, but ends the previous Turkish week.
        assertEquals(listOf(0.0, 500.0), weeklyVolumes(workouts, today, zone, usWeeks).takeLast(2).map { it.volumeKg })
        assertEquals(listOf(500.0, 0.0), weeklyVolumes(workouts, today, zone, trWeeks).takeLast(2).map { it.volumeKg })
    }

    @Test
    fun weeklyVolumes_countOnlyCompletedSets() {
        val workout = finishedWorkout(
            0,
            at("2026-11-30"),
            performed(bench, workoutSet(100.0, 5), workoutSet(200.0, 5, completed = false)),
        )

        assertEquals(500.0, weeklyVolumes(listOf(workout), today, zone, weekFields).last().volumeKg, 0.0)
    }
}
