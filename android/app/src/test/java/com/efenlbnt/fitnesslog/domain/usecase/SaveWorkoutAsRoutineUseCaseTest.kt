package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.fake.FakeRoutineRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveWorkoutAsRoutineUseCaseTest {

    private val routineRepository = FakeRoutineRepository()

    private fun useCaseFor(vararg workouts: Workout) =
        SaveWorkoutAsRoutineUseCase(FakeWorkoutRepository(workouts = workouts.toList()), routineRepository)

    private fun finishedWorkout(vararg exercises: WorkoutExercise) = Workout(
        id = 1,
        startedAt = Instant.ofEpochSecond(1_000),
        finishedAt = Instant.ofEpochSecond(2_000),
        exercises = exercises.toList(),
    )

    @Test
    fun savesExercisesInOrder_withSetCountFirstSetRepsAndRestTime() = runTest {
        val workout = finishedWorkout(
            WorkoutExercise(
                id = 1,
                exercise = bench,
                order = 0,
                sets = listOf(
                    WorkoutSet(id = 1, order = 0, weightKg = 80.0, reps = 8, completed = true),
                    WorkoutSet(id = 2, order = 1, weightKg = 85.0, reps = 6, completed = true),
                    WorkoutSet(id = 3, order = 2, weightKg = 85.0, reps = 5, completed = true),
                ),
                targetReps = 10,
                restSec = 120,
            ),
            // Order 1 was removed when the workout was finished, leaving a gap.
            WorkoutExercise(
                id = 3,
                exercise = plank,
                order = 2,
                sets = listOf(
                    WorkoutSet(id = 4, order = 0, durationSec = 60, completed = true),
                    WorkoutSet(id = 5, order = 1, durationSec = 45, completed = true),
                ),
            ),
            WorkoutExercise(
                id = 4,
                exercise = pullUp,
                order = 3,
                sets = listOf(WorkoutSet(id = 6, order = 0, reps = 12, completed = true)),
                restSec = 60,
            ),
        )

        val routineId = useCaseFor(workout)(workout.id, "Push Day")

        assertEquals(
            Routine(
                id = routineId,
                name = "Push Day",
                exercises = listOf(
                    RoutineExercise(
                        id = 1,
                        exercise = bench,
                        order = 0,
                        targetSets = 3,
                        targetReps = 8,
                        restSec = 120,
                    ),
                    RoutineExercise(id = 2, exercise = plank, order = 1, targetSets = 2),
                    RoutineExercise(
                        id = 3,
                        exercise = pullUp,
                        order = 2,
                        targetSets = 1,
                        targetReps = 12,
                        restSec = 60,
                    ),
                ),
            ),
            routineRepository.observeRoutine(routineId).first(),
        )
    }

    @Test
    fun unfinishedWorkout_throws_andSavesNothing() = runTest {
        val workout = finishedWorkout().copy(finishedAt = null)

        val result = runCatching { useCaseFor(workout)(workout.id, "Push Day") }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(emptyList<Routine>(), routineRepository.observeRoutines().first())
    }

    @Test
    fun unknownWorkout_throws_andSavesNothing() = runTest {
        val result = runCatching { useCaseFor(finishedWorkout())(workoutId = 42, name = "Push Day") }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(emptyList<Routine>(), routineRepository.observeRoutines().first())
    }

    @Test
    fun valuesOutsideTheRoutineLimits_areCoerced_andDurationRepsAreNull() = runTest {
        val workout = finishedWorkout(
            WorkoutExercise(
                id = 1,
                exercise = bench,
                order = 0,
                sets = (1L..12L).map {
                    WorkoutSet(id = it, order = it.toInt(), weightKg = 20.0, reps = 150, completed = true)
                },
                restSec = 900,
            ),
            WorkoutExercise(
                id = 2,
                exercise = plank,
                order = 1,
                sets = listOf(WorkoutSet(id = 20, order = 0, durationSec = 60, reps = 150, completed = true)),
            ),
        )

        val routineId = useCaseFor(workout)(workout.id, "Big")

        val saved = routineRepository.observeRoutine(routineId).first()!!.exercises
        assertEquals(listOf(10, 1), saved.map { it.targetSets })
        assertEquals(listOf(100, null), saved.map { it.targetReps })
        assertEquals(listOf(600, null), saved.map { it.restSec })
    }
}
