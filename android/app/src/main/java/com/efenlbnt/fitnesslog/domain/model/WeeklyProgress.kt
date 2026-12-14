package com.efenlbnt.fitnesslog.domain.model

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields

/*
 * Week-based progress. A workout belongs to the local date of its [Workout.startedAt] in the given zone, and to the
 * week containing that date. Weeks start on [WeekFields.getFirstDayOfWeek] (pass `WeekFields.of(locale)`, as the
 * History calendar does).
 */

/** Default of the [UserSettings.weeklyStreakTargetDays] setting. */
const val WEEKLY_STREAK_TARGET_DAYS = 4

/** Number of weeks in [weeklyVolumes], the current week included. */
const val WEEKLY_VOLUME_WEEKS = 12

/**
 * Total volume of one week.
 *
 * @property weekStart First day of the week.
 * @property volumeKg Sum of [Workout.volumeKg] of the workouts in that week; 0 if there are none.
 */
data class WeekVolume(
    val weekStart: LocalDate,
    val volumeKg: Double,
)

/**
 * @property weeks Consecutive weeks, each with at least [targetDays] distinct workout days, counted back from the
 * current week. The current week counts once it reaches the target; until then it is skipped without breaking the
 * streak.
 * @property daysThisWeek Distinct workout days in the current week so far (e.g. 2 for "2/4").
 * @property targetDays Distinct workout days a week needs to count (e.g. 4 for "2/4"), see
 * [UserSettings.weeklyStreakTargetDays].
 */
data class WeeklyStreak(
    val weeks: Int,
    val daysThisWeek: Int,
    val targetDays: Int,
)

/** First day of the week containing [date]. */
fun weekStart(date: LocalDate, weekFields: WeekFields): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(weekFields.firstDayOfWeek))

/**
 * Weekly total volume of the last [WEEKLY_VOLUME_WEEKS] weeks ending with the week containing [today], oldest
 * first. Weeks without workouts are included with 0. [workouts] are finished workouts.
 */
fun weeklyVolumes(workouts: List<Workout>, today: LocalDate, zone: ZoneId, weekFields: WeekFields): List<WeekVolume> {
    val volumeByWeek = workouts.groupBy { weekStart(it.localDate(zone), weekFields) }
        .mapValues { (_, inWeek) -> inWeek.sumOf { it.volumeKg } }
    val currentWeek = weekStart(today, weekFields)
    return (WEEKLY_VOLUME_WEEKS - 1 downTo 0).map { weeksAgo ->
        val start = currentWeek.minusWeeks(weeksAgo.toLong())
        WeekVolume(start, volumeByWeek[start] ?: 0.0)
    }
}

/**
 * The [WeeklyStreak] as of [today] for weeks needing [targetDays] distinct workout days. [workouts] are finished
 * workouts; two workouts on the same local day count as one day. [targetDays] must be positive.
 */
fun weeklyStreak(
    workouts: List<Workout>,
    today: LocalDate,
    zone: ZoneId,
    weekFields: WeekFields,
    targetDays: Int,
): WeeklyStreak {
    require(targetDays > 0) { "targetDays must be positive: $targetDays" }
    val daysByWeek = workouts.map { it.localDate(zone) }
        .distinct()
        .groupingBy { weekStart(it, weekFields) }
        .eachCount()
    val currentWeek = weekStart(today, weekFields)
    val daysThisWeek = daysByWeek[currentWeek] ?: 0
    var weeks = if (daysThisWeek >= targetDays) 1 else 0
    var week = currentWeek.minusWeeks(1)
    while ((daysByWeek[week] ?: 0) >= targetDays) {
        weeks++
        week = week.minusWeeks(1)
    }
    return WeeklyStreak(weeks, daysThisWeek, targetDays)
}

/** Local date of [Workout.startedAt] in [zone]. */
internal fun Workout.localDate(zone: ZoneId): LocalDate = startedAt.atZone(zone).toLocalDate()
