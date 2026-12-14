package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Starts a new workout now, unless one is already in progress (there is only one active workout). */
class StartWorkoutUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val clock: Clock,
) {
    /** Returns the id of the in-progress workout: the existing one, or the newly created one. */
    suspend operator fun invoke(): Long =
        repository.observeActiveWorkout().first()?.id ?: repository.createWorkout(clock.instant())
}
