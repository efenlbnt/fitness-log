package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.fake.FakeRoutineRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StartWorkoutFromRoutineUseCaseTest {

    private val now = Instant.ofEpochSecond(10_000)

    // Stored order differs from alphabetical and from the exercise ids, so the test sees whether order is kept.
    private val pushDay = Routine(
        id = 1,
        name = "Push Day",
        exercises = listOf(
            RoutineExercise(id = 1, exercise = plank, order = 0, targetSets = 1, restSec = 0),
            RoutineExercise(id = 2, exercise = bench, order = 1, targetSets = 3, targetReps = 8, restSec = 120),
            RoutineExercise(id = 3, exercise = pullUp, order = 2, targetSets = 2),
        ),
    )

    private val workoutRepository = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
    private val startFromRoutine =
        StartWorkoutFromRoutineUseCase(workoutRepository, FakeRoutineRepository(listOf(pushDay)), MutableClock(now))

    @Test
    fun createsAWorkoutStartedNow_namedAfterTheRoutine_withItsExercisesInOrder_andEmptySets() = runTest {
        val id = startFromRoutine(pushDay.id)

        val workout = workoutRepository.observeActiveWorkout().first()!!
        assertEquals(id, workout.id)
        assertEquals(now, workout.startedAt)
        assertEquals("Push Day", workout.name)
        assertEquals(
            listOf(
                WorkoutExercise(id = 1, exercise = plank, order = 0, sets = emptySets(1), restSec = 0),
                WorkoutExercise(
                    id = 2,
                    exercise = bench,
                    order = 1,
                    sets = emptySets(3),
                    targetReps = 8,
                    restSec = 120,
                ),
                WorkoutExercise(id = 3, exercise = pullUp, order = 2, sets = emptySets(2)),
            ),
            workout.exercises.map { exercise -> exercise.copy(sets = exercise.sets.map { it.copy(id = 0) }) },
        )
    }

    @Test
    fun withActiveWorkout_returnsItsId_andChangesNothing() = runTest {
        val inProgress = Workout(
            id = 5,
            startedAt = Instant.ofEpochSecond(300),
            exercises = listOf(WorkoutExercise(id = 5, exercise = bench, order = 0)),
        )
        val repository = FakeWorkoutRepository(listOf(bench, pullUp, plank), listOf(inProgress))
        val useCase =
            StartWorkoutFromRoutineUseCase(repository, FakeRoutineRepository(listOf(pushDay)), MutableClock(now))

        val id = useCase(pushDay.id)

        assertEquals(inProgress.id, id)
        // A workout created now would be the most recently started one and thus the active one.
        assertEquals(inProgress, repository.observeActiveWorkout().first())
    }

    @Test
    fun unknownRoutine_returnsNull_andCreatesNothing() = runTest {
        val id = startFromRoutine(routineId = 42)

        assertNull(id)
        assertNull(workoutRepository.observeActiveWorkout().first())
    }

    /** [count] empty sets as stored, with ids cleared. */
    private fun emptySets(count: Int) = List(count) { WorkoutSet(order = it) }
}
