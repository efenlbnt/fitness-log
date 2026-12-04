package com.efenlbnt.fitnesslog.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * One point of an exercise's e1RM history.
 *
 * @property startedAt [Workout.startedAt] of the workout.
 * @property oneRepMaxKg Highest [estimatedOneRepMaxKg] of the exercise's scoring sets in that workout.
 */
data class OneRepMaxPoint(
    val workoutId: Long,
    val startedAt: Instant,
    val oneRepMaxKg: Double,
)

/**
 * e1RM history of the exercise with [exerciseId]: one point per workout in [workouts] (finished workouts) that has a
 * scoring set of it, oldest first. Empty unless the exercise is [ExerciseType.WEIGHT_REPS] (see [personalRecords] for
 * which sets count).
 */
fun oneRepMaxHistory(workouts: List<Workout>, exerciseId: Long): List<OneRepMaxPoint> =
    workouts.sortedWith(compareBy<Workout> { it.startedAt }.thenBy { it.id })
        .mapNotNull { workout ->
            workout.weightRepsBests()[exerciseId]?.let { OneRepMaxPoint(workout.id, workout.startedAt, it.oneRepMaxKg) }
        }

/**
 * The points within [range] ending with [today]: those started at or after the start of [ProgressRange.startDate] in
 * [zone]. Everything for [ProgressRange.ALL].
 */
fun List<OneRepMaxPoint>.inRange(range: ProgressRange, today: LocalDate, zone: ZoneId): List<OneRepMaxPoint> {
    val from = range.startDate(today)?.atStartOfDay(zone)?.toInstant() ?: return this
    return filter { it.startedAt >= from }
}
