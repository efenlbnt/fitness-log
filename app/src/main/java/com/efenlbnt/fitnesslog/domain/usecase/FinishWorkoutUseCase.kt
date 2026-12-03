package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.first

enum class FinishWorkoutResult {
    /** Not completed sets and exercises left without sets were deleted, and the workout was finished. */
    FINISHED,

    /** Nothing changed: the workout has no completed set. The UI can offer to discard it instead. */
    NO_COMPLETED_SETS,
}

/** Finishes a workout, keeping only completed sets, and stops the rest timer. */
class FinishWorkoutUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val restTimer: RestTimer,
    private val clock: Clock,
) {
    /**
     * Uses the stored state of the workout with [workoutId], so save pending edits first.
     *
     * If the workout no longer exists (e.g. it was discarded while a finish request was queued), nothing happens
     * and [FinishWorkoutResult.FINISHED] is returned: there is nothing left to finish or to offer to discard.
     */
    suspend operator fun invoke(workoutId: Long): FinishWorkoutResult {
        val workout = repository.observeWorkout(workoutId).first() ?: return FinishWorkoutResult.FINISHED
        return if (workout.exercises.none { exercise -> exercise.sets.any { it.completed } }) {
            FinishWorkoutResult.NO_COMPLETED_SETS
        } else {
            finish(workout)
            FinishWorkoutResult.FINISHED
        }
    }

    private suspend fun finish(workout: Workout) {
        workout.exercises.forEach { exercise ->
            if (exercise.sets.none { it.completed }) {
                repository.removeExercise(exercise.id)
            } else {
                exercise.sets.filterNot { it.completed }.forEach { repository.deleteSet(it.id) }
            }
        }
        repository.finishWorkout(workout.id, clock.instant())
        restTimer.skip()
    }
}
