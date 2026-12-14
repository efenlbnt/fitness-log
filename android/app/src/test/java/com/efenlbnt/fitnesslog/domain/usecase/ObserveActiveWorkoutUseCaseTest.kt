package com.efenlbnt.fitnesslog.domain.usecase

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObserveActiveWorkoutUseCaseTest {

    private val olderBenchSet = WorkoutSet(id = 1, order = 0, weightKg = 50.0, reps = 10, completed = true)
    private val latestBenchSet = WorkoutSet(id = 2, order = 0, weightKg = 60.0, reps = 8, completed = true)
    private val latestPullUpSet = WorkoutSet(id = 4, order = 0, reps = 12, completed = true)

    private val older = finishedWorkout(
        id = 1,
        startedAtSec = 100,
        WorkoutExercise(id = 1, exercise = bench, order = 0, sets = listOf(olderBenchSet)),
    )
    private val latest = finishedWorkout(
        id = 2,
        startedAtSec = 200,
        WorkoutExercise(
            id = 2,
            exercise = bench,
            order = 0,
            // The not completed set must not become a hint.
            sets = listOf(latestBenchSet, WorkoutSet(id = 3, order = 1, weightKg = 65.0, reps = 6)),
        ),
        WorkoutExercise(id = 3, exercise = pullUp, order = 1, sets = listOf(latestPullUpSet)),
    )
    private val active = Workout(
        id = 3,
        startedAt = Instant.ofEpochSecond(1_000),
        exercises = listOf(
            // Completed sets of the active workout must not become hints either.
            WorkoutExercise(
                id = 4,
                exercise = bench,
                order = 0,
                sets = listOf(WorkoutSet(id = 5, order = 0, weightKg = 100.0, reps = 1, completed = true)),
            ),
        ),
    )

    private fun finishedWorkout(id: Long, startedAtSec: Long, vararg exercises: WorkoutExercise) = Workout(
        id = id,
        startedAt = Instant.ofEpochSecond(startedAtSec),
        finishedAt = Instant.ofEpochSecond(startedAtSec + 60),
        exercises = exercises.toList(),
    )

    @Test
    fun withoutActiveWorkout_emitsNull() = runTest {
        val repository = FakeWorkoutRepository(workouts = listOf(older, latest))

        assertNull(ObserveActiveWorkoutUseCase(repository)().first())
    }

    @Test
    fun emitsActiveWorkout_withCompletedSetsOfLatestFinishedWorkoutAsHints() = runTest {
        val repository = FakeWorkoutRepository(workouts = listOf(older, latest, active))

        val result = ObserveActiveWorkoutUseCase(repository)().first()

        assertEquals(active, result?.workout)
        assertEquals(mapOf(bench.id to listOf(latestBenchSet)), result?.previousSets)
    }

    @Test
    fun addedExercise_getsItsHintsToo() = runTest {
        val repository = FakeWorkoutRepository(exercises = listOf(bench, pullUp), workouts = listOf(latest, active))

        ObserveActiveWorkoutUseCase(repository)().test {
            assertEquals(setOf(bench.id), awaitItem()?.previousSets?.keys)

            repository.addExercise(active.id, pullUp.id)

            // The workout and its hints are separate sources, so an item with the new exercise but without its
            // hints may come first; wait for the hints instead of relying on that order.
            var item = awaitItem()!!
            while (pullUp.id !in item.previousSets) item = awaitItem()!!
            assertEquals(listOf(bench, pullUp), item.workout.exercises.map { it.exercise })
            assertEquals(listOf(latestPullUpSet), item.previousSets[pullUp.id])
            cancelAndIgnoreRemainingEvents()
        }
    }
}
