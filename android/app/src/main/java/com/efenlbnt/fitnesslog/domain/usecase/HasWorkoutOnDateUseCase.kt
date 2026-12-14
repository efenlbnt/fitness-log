package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Whether a workout, finished or in progress, was started on a given local date. Used to skip the reminder. */
class HasWorkoutOnDateUseCase @Inject constructor(
    private val repository: WorkoutRepository,
) {
    /** `true` if a workout's start falls on [date] in [zone] (`[start of date, start of next date)`). */
    suspend operator fun invoke(date: LocalDate, zone: ZoneId): Boolean {
        val from = date.atStartOfDay(zone).toInstant()
        val until = date.plusDays(1).atStartOfDay(zone).toInstant()
        val activeStartedAt = repository.observeActiveWorkout().first()?.startedAt
        if (activeStartedAt != null && activeStartedAt >= from && activeStartedAt < until) return true
        return repository.observeFinishedWorkouts(from, until).first().isNotEmpty()
    }
}
