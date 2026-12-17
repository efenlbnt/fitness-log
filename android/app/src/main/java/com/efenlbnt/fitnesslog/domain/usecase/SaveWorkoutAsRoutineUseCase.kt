package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.RoutineLimits
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Saves a finished workout as a new routine. */
class SaveWorkoutAsRoutineUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: RoutineRepository,
) {
    /**
     * Creates a routine called [name] from the finished workout with [workoutId] and returns the new routine id.
     * [name] is stored as given; validating it is the UI's job.
     *
     * Exercises keep their order (renumbered from 0, since removed exercises can leave gaps). For each exercise:
     * `targetSets` = number of its sets (a finished workout only keeps completed sets), `targetReps` = reps of its
     * first set (`null` for [ExerciseType.DURATION]) and `restSec` = the workout exercise's rest time, all coerced
     * into the [RoutineLimits] ranges.
     *
     * @throws IllegalArgumentException if the workout does not exist or is not finished. The UI only offers this
     * action right after finishing a workout, so either case is a programming error, not a user error.
     */
    suspend operator fun invoke(workoutId: Long, name: String): Long {
        val workout = requireNotNull(workoutRepository.observeWorkout(workoutId).first()) {
            "No workout with id $workoutId"
        }
        require(workout.finishedAt != null) { "Workout $workoutId is not finished" }
        val routine = Routine(
            name = name,
            exercises = workout.exercises.mapIndexed { index, workoutExercise ->
                RoutineLimits.coerced(
                    RoutineExercise(
                        exercise = workoutExercise.exercise,
                        order = index,
                        targetSets = workoutExercise.sets.size,
                        targetReps = workoutExercise.sets.firstOrNull()?.reps,
                        restSec = workoutExercise.restSec,
                    ),
                )
            },
        )
        return routineRepository.saveRoutine(routine)
    }
}
