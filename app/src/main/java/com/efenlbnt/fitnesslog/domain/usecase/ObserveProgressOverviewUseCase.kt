package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.WeekVolume
import com.efenlbnt.fitnesslog.domain.model.WeeklyStreak
import com.efenlbnt.fitnesslog.domain.model.exercisesWithOneRepMax
import com.efenlbnt.fitnesslog.domain.model.localDate
import com.efenlbnt.fitnesslog.domain.model.volumeKg
import com.efenlbnt.fitnesslog.domain.model.weekStart
import com.efenlbnt.fitnesslog.domain.model.weeklyStreak
import com.efenlbnt.fitnesslog.domain.model.weeklyVolumes
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Clock
import java.time.ZoneId
import java.time.temporal.WeekFields
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Everything on the progress screen that does not depend on the selected exercise.
 *
 * @property workoutsThisWeek Finished workouts started in the current week.
 * @property volumeThisWeekKg Total volume of those workouts.
 * @property streak Weekly streak, the current week's day progress and the target from the settings.
 * @property weeklyVolumes Last 12 weeks, oldest first, empty weeks as 0 (see
 * [com.efenlbnt.fitnesslog.domain.model.weeklyVolumes]).
 * @property exercises Exercises that can be selected for the e1RM chart, most recently performed first (see
 * [exercisesWithOneRepMax]); empty if there is none.
 */
data class ProgressOverview(
    val workoutsThisWeek: Int,
    val volumeThisWeekKg: Double,
    val streak: WeeklyStreak,
    val weeklyVolumes: List<WeekVolume>,
    val exercises: List<Exercise>,
)

/**
 * Observes the [ProgressOverview], recomputed whenever finished workouts or the weekly streak target setting change.
 *
 * Computed in memory from all finished workouts: at personal scale (hundreds of workouts with their sets) this is
 * cheap, keeps the rules in plain, unit-tested Kotlin, and needs no extra queries or schema changes.
 */
class ObserveProgressOverviewUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) {
    /**
     * @param zone Zone for day and week boundaries, e.g. `ZoneId.systemDefault()`.
     * @param weekFields Week definition, e.g. `WeekFields.of(locale)` (first day of week as in the History calendar).
     */
    operator fun invoke(zone: ZoneId, weekFields: WeekFields): Flow<ProgressOverview> =
        combine(
            repository.observeFinishedWorkouts(),
            settingsRepository.settings.map { it.weeklyStreakTargetDays }.distinctUntilChanged(),
        ) { workouts, streakTargetDays ->
            val today = clock.instant().atZone(zone).toLocalDate()
            val currentWeek = weekStart(today, weekFields)
            val thisWeek = workouts.filter { weekStart(it.localDate(zone), weekFields) == currentWeek }
            ProgressOverview(
                workoutsThisWeek = thisWeek.size,
                volumeThisWeekKg = thisWeek.sumOf { it.volumeKg },
                streak = weeklyStreak(workouts, today, zone, weekFields, streakTargetDays),
                weeklyVolumes = weeklyVolumes(workouts, today, zone, weekFields),
                exercises = exercisesWithOneRepMax(workouts),
            )
        }
}
