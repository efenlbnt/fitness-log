package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Starts a new workout now from a routine, unless one is already in progress (there is only one active workout). */
class StartWorkoutFromRoutineUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: RoutineRepository,
    private val clock: Clock,
) {
    /**
     * Returns the id of the in-progress workout: the existing one (left as it is; the routine is not applied), or the
     * newly created one. The new workout is named after the routine and gets the routine's exercises in order, each
     * with the routine's target reps and rest time and [RoutineExercise.targetSets] empty sets.
     *
     * Returns `null` and creates nothing if the routine with [routineId] does not exist (e.g. it was deleted right
     * before being started): there is nothing to start from, and an empty workout is not what the user asked for.
     */
    suspend operator fun invoke(routineId: Long): Long? =
        workoutRepository.observeActiveWorkout().first()?.id
            ?: routineRepository.observeRoutine(routineId).first()?.let { start(it) }

    private suspend fun start(routine: Routine): Long {
        val workoutId = workoutRepository.createWorkout(clock.instant(), routine.name)
        routine.exercises.forEach { routineExercise ->
            val workoutExerciseId = workoutRepository.addExercise(
                workoutId = workoutId,
                exerciseId = routineExercise.exercise.id,
                targetReps = routineExercise.targetReps,
                restSec = routineExercise.restSec,
            )
            repeat(routineExercise.targetSets) { workoutRepository.addSet(workoutExerciseId, WorkoutSet(order = it)) }
        }
        return workoutId
    }
}
