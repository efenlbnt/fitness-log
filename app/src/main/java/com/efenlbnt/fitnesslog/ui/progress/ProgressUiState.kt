package com.efenlbnt.fitnesslog.ui.progress

import com.efenlbnt.fitnesslog.domain.model.ProgressRange
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.domain.model.WEEKLY_STREAK_TARGET_DAYS
import java.time.LocalDate

/**
 * State of the progress tab. Dates are in the device's time zone, weights in kg.
 *
 * @property isLoading `true` until the overview has loaded.
 * @property workoutsThisWeek Finished workouts of the current week.
 * @property volumeThisWeekKg Their total volume.
 * @property streakWeeks Weekly streak (see [com.efenlbnt.fitnesslog.domain.model.WeeklyStreak]).
 * @property streakDaysThisWeek Distinct workout days of the current week so far.
 * @property streakTargetDays Distinct workout days a week needs to count towards the streak (a setting).
 * @property weeklyVolumes Last 12 weeks by first day of the week, oldest first; the last one is the current week.
 * @property exercises Exercises that can be shown in the e1RM chart, sorted by display name; empty if there is none.
 * @property selectedExerciseId Exercise of the e1RM chart; `null` only if [exercises] is empty.
 * @property range Time range of the e1RM chart.
 * @property oneRepMaxHistory e1RM per workout of the selected exercise within [range], oldest first.
 * @property records All-time records of the selected exercise; `null` if no exercise is selected.
 */
data class ProgressUiState(
    val isLoading: Boolean = true,
    val workoutsThisWeek: Int = 0,
    val volumeThisWeekKg: Double = 0.0,
    val streakWeeks: Int = 0,
    val streakDaysThisWeek: Int = 0,
    val streakTargetDays: Int = WEEKLY_STREAK_TARGET_DAYS,
    val weeklyVolumes: List<DatedValue> = emptyList(),
    val exercises: List<ExerciseOption> = emptyList(),
    val selectedExerciseId: Long? = null,
    val range: ProgressRange = ProgressRange.THREE_MONTHS,
    val oneRepMaxHistory: List<DatedValue> = emptyList(),
    val records: ExerciseRecords? = null,
) {
    /**
     * `false` if there is nothing to chart: no workout this week, no volume in the last 12 weeks and no exercise
     * with an e1RM. The screen then shows a single empty state instead of empty charts.
     */
    val hasData: Boolean
        get() = workoutsThisWeek > 0 || exercises.isNotEmpty() || weeklyVolumes.any { it.valueKg > 0 }
}

/** A value in kg on a date: a week's volume (first day of the week), an e1RM point or a record. */
data class DatedValue(val date: LocalDate, val valueKg: Double)

/** An exercise of the e1RM picker, with its name in the app language. */
data class ExerciseOption(val id: Long, val displayName: String)

/** All-time records of one exercise, each dated by the workout that set it. */
data class ExerciseRecords(
    val heaviestWeight: DatedValue,
    val estimatedOneRepMax: DatedValue,
    val workoutVolume: DatedValue,
) {
    operator fun get(type: RecordType): DatedValue = when (type) {
        RecordType.HEAVIEST_WEIGHT -> heaviestWeight
        RecordType.ESTIMATED_ONE_REP_MAX -> estimatedOneRepMax
        RecordType.WORKOUT_VOLUME -> workoutVolume
    }
}
