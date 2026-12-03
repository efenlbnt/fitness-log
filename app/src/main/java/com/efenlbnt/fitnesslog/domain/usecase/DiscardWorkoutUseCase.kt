package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Deletes a workout with all its exercises and sets, and stops the rest timer. */
class DiscardWorkoutUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val restTimer: RestTimer,
) {
    suspend operator fun invoke(workoutId: Long) {
        repository.deleteWorkout(workoutId)
        restTimer.skip()
    }
}
