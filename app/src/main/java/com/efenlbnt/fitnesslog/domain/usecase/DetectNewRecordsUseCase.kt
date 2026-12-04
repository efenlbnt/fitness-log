package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.NewRecord
import com.efenlbnt.fitnesslog.domain.model.newRecords
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * The records a workout broke, for the celebration after finishing it. Compares in memory against all finished
 * workouts (cheap at personal scale).
 */
class DetectNewRecordsUseCase @Inject constructor(
    private val repository: WorkoutRepository,
) {
    /**
     * Records broken by the workout with [workoutId] compared to the finished workouts started before it, all
     * [com.efenlbnt.fitnesslog.domain.model.RecordType]s (see [newRecords]). Call it after
     * [FinishWorkoutUseCase] returned [FinishWorkoutResult.FINISHED]. Empty if nothing was broken or the workout
     * does not exist.
     */
    suspend operator fun invoke(workoutId: Long): List<NewRecord> {
        val workout = repository.observeWorkout(workoutId).first() ?: return emptyList()
        return newRecords(workout, repository.observeFinishedWorkouts().first())
    }
}
