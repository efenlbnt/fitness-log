package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AddExercisesToWorkoutUseCaseTest {

    private val existingSet = WorkoutSet(id = 1, order = 0, weightKg = 60.0, reps = 8, completed = true)
    private val workout = Workout(
        id = 1,
        startedAt = Instant.EPOCH,
        exercises = listOf(WorkoutExercise(id = 1, exercise = bench, order = 0, sets = listOf(existingSet))),
    )
    private val repository = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank), workouts = listOf(workout))
    private val addExercises = AddExercisesToWorkoutUseCase(repository)

    @Test
    fun appendsInGivenOrderAfterExistingOnes_eachWithOneEmptySet() = runTest {
        addExercises(workout.id, listOf(plank.id, pullUp.id))

        val exercises = repository.observeWorkout(workout.id).first()!!.exercises
        assertEquals(listOf(bench, plank, pullUp), exercises.map { it.exercise })
        assertEquals(listOf(existingSet), exercises[0].sets)
        exercises.drop(1).forEach { added ->
            assertEquals(listOf(WorkoutSet(id = added.sets.single().id, order = 0)), added.sets)
        }
    }

    @Test
    fun sameExerciseCanBeAddedTwice_asSeparateEntries() = runTest {
        addExercises(workout.id, listOf(bench.id, bench.id))

        val exercises = repository.observeWorkout(workout.id).first()!!.exercises
        assertEquals(listOf(bench, bench, bench), exercises.map { it.exercise })
        assertEquals(3, exercises.map { it.id }.distinct().size)
        assertEquals(listOf(1, 1), exercises.drop(1).map { it.sets.size })
    }
}
