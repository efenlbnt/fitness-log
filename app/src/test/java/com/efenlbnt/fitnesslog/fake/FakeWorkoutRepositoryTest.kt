package com.efenlbnt.fitnesslog.fake

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FakeWorkoutRepositoryTest {

    private val bench = Exercise(
        id = 1,
        name = "Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )
    private val squat = bench.copy(id = 2, name = "Squat", muscleGroup = MuscleGroup.QUADS)

    private val repository = FakeWorkoutRepository(exercises = listOf(bench, squat))

    @Test
    fun activeWorkout_isEmittedUntilFinished_thenAppearsInHistory() = runTest {
        repository.observeActiveWorkout().test {
            assertNull(awaitItem())

            val id = repository.createWorkout(Instant.ofEpochSecond(100))
            assertEquals(id, awaitItem()?.id)

            repository.finishWorkout(id, Instant.ofEpochSecond(200))
            assertNull(awaitItem())
        }
        val history = repository.observeFinishedWorkouts().first()
        assertEquals(listOf(Instant.ofEpochSecond(200)), history.map { it.finishedAt })
    }

    @Test
    fun observeActiveWorkout_withTwoUnfinishedWorkouts_emitsMostRecentlyStarted() = runTest {
        val newer = repository.createWorkout(Instant.ofEpochSecond(300))
        repository.createWorkout(Instant.ofEpochSecond(100))

        assertEquals(newer, repository.observeActiveWorkout().first()?.id)
    }

    @Test
    fun observeFinishedWorkouts_sortsNewestFirst() = runTest {
        val older = repository.createWorkout(Instant.ofEpochSecond(100))
        repository.finishWorkout(older, Instant.ofEpochSecond(150))
        val newer = repository.createWorkout(Instant.ofEpochSecond(300))
        repository.finishWorkout(newer, Instant.ofEpochSecond(350))

        assertEquals(listOf(newer, older), repository.observeFinishedWorkouts().first().map { it.id })
    }

    @Test
    fun addExerciseAndAddSet_appendToEnd_andIgnoreGivenOrder() = runTest {
        val workoutId = repository.createWorkout(Instant.ofEpochSecond(100))
        val benchEntry = repository.addExercise(workoutId, bench.id)
        repository.addExercise(workoutId, squat.id)

        repository.addSet(benchEntry, WorkoutSet(order = 99, weightKg = 60.0, reps = 10))
        val secondSet = repository.addSet(benchEntry, WorkoutSet(order = 99, weightKg = 70.0, reps = 8))
        repository.updateSet(WorkoutSet(id = secondSet, order = 0, weightKg = 72.5, reps = 8, completed = true))

        val workout = repository.observeWorkout(workoutId).first()
        assertNotNull(workout)
        assertEquals(listOf(0 to "Bench Press", 1 to "Squat"), workout!!.exercises.map { it.order to it.exercise.name })
        val sets = workout.exercises.first().sets
        assertEquals(listOf(0, 1), sets.map { it.order })
        assertEquals(listOf(60.0, 72.5), sets.map { it.weightKg })
        assertEquals(listOf(false, true), sets.map { it.completed })
    }

    @Test
    fun deleteWorkout_removesItWithExercisesAndSets() = runTest {
        val workoutId = repository.createWorkout(Instant.ofEpochSecond(100))
        val entry = repository.addExercise(workoutId, bench.id)
        val setId = repository.addSet(entry, WorkoutSet(order = 0, reps = 5))

        repository.observeWorkout(workoutId).test {
            assertEquals(1, awaitItem()?.exercises?.size)

            repository.deleteWorkout(workoutId)
            assertNull(awaitItem())
        }
        // Ids are not reused after the cascade delete.
        val newWorkout = repository.createWorkout(Instant.ofEpochSecond(200))
        val newEntry = repository.addExercise(newWorkout, bench.id)
        assertEquals(entry + 1, newEntry)
        assertEquals(setId + 1, repository.addSet(newEntry, WorkoutSet(order = 0, reps = 5)))
    }
}
