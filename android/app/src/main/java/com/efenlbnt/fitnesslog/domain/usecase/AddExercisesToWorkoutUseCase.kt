package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Appends exercises to a workout, each with one empty set. */
class AddExercisesToWorkoutUseCase @Inject constructor(
    private val repository: WorkoutRepository,
) {
    /** Appends [exerciseIds] in the given order to the end of the workout with [workoutId]. */
    suspend operator fun invoke(workoutId: Long, exerciseIds: List<Long>) {
        exerciseIds.forEach { exerciseId ->
            val workoutExerciseId = repository.addExercise(workoutId, exerciseId)
            repository.addSet(workoutExerciseId, WorkoutSet(order = 0))
        }
    }
}
