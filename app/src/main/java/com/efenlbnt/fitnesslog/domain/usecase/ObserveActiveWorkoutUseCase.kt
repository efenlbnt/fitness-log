package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.ActiveWorkout
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** The in-progress workout with "previous" hints for its exercises, or `null` if no workout is in progress. */
class ObserveActiveWorkoutUseCase @Inject constructor(
    private val repository: WorkoutRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<ActiveWorkout?> {
        val workout = repository.observeActiveWorkout()
        // Subscribe to the hints again only when the set of exercises changes. Room still re-runs the hint query
        // on every write to its tables (e.g. each set edit), so unchanged results are dropped.
        val previousSets = workout
            .map { active -> active?.exercises.orEmpty().map { it.exercise.id }.toSet() }
            .distinctUntilChanged()
            .flatMapLatest { exerciseIds -> repository.observePreviousSets(exerciseIds) }
            .distinctUntilChanged()
        return combine(workout, previousSets) { active, previous -> active?.let { ActiveWorkout(it, previous) } }
    }
}
