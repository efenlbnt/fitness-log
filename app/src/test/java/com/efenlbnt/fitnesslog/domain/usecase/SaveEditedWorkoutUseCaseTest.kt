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

class SaveEditedWorkoutUseCaseTest {

    private val stored = Workout(
        id = 1,
        startedAt = Instant.ofEpochSecond(1_000),
        finishedAt = Instant.ofEpochSecond(4_000),
        exercises = listOf(
            WorkoutExercise(
                id = 1,
                exercise = bench,
                order = 0,
                sets = listOf(WorkoutSet(id = 1, order = 0, weightKg = 60.0, reps = 8, completed = true)),
            ),
        ),
    )
    private val repository = FakeWorkoutRepository(workouts = listOf(stored))
    private val saveEdited = SaveEditedWorkoutUseCase(repository)

    @Test
    fun valid_dropsExercisesWithoutSets_renumbersAndCompletesSets_andSaves() = runTest {
        val edited = stored.copy(
            name = "Push",
            note = "Good session",
            exercises = listOf(
                WorkoutExercise(id = 0, exercise = plank, order = 5, sets = emptyList()),
                stored.exercises[0].copy(
                    order = 3,
                    sets = listOf(
                        stored.exercises[0].sets[0].copy(order = 4),
                        WorkoutSet(order = 9, weightKg = 65.0, reps = 6),
                    ),
                ),
                // Bodyweight sets need no weight.
                WorkoutExercise(exercise = pullUp, order = 7, sets = listOf(WorkoutSet(order = 2, reps = 10))),
            ),
        )

        val result = saveEdited(edited)

        assertEquals(SaveEditedWorkoutResult.SAVED, result)
        val saved = repository.observeWorkout(stored.id).first()!!
        assertEquals("Push" to "Good session", saved.name to saved.note)
        assertEquals(listOf(bench, pullUp), saved.exercises.map { it.exercise })
        assertEquals(listOf(0, 1), saved.exercises.map { it.order })
        assertEquals(listOf(0, 1), saved.exercises[0].sets.map { it.order })
        assertEquals(listOf(60.0, 65.0), saved.exercises[0].sets.map { it.weightKg })
        assertEquals(listOf(0), saved.exercises[1].sets.map { it.order })
        assertEquals(true, saved.exercises.flatMap { it.sets }.all { it.completed })
    }

    @Test
    fun nameAndNote_areTrimmed_andBlankBecomesNull() = runTest {
        saveEdited(stored.copy(name = "  Push Day ", note = "\n  "))
        val trimmed = repository.observeWorkout(stored.id).first()!!
        assertEquals("Push Day" to null, trimmed.name to trimmed.note)

        saveEdited(stored.copy(name = "   ", note = " Felt strong\n"))
        val blankName = repository.observeWorkout(stored.id).first()!!
        assertEquals(null to "Felt strong", blankName.name to blankName.note)
    }

    @Test
    fun noSetsLeft_returnsNoSets_andChangesNothing() = runTest {
        val edited = stored.copy(name = "Push", exercises = listOf(stored.exercises[0].copy(sets = emptyList())))

        assertEquals(SaveEditedWorkoutResult.NO_SETS, saveEdited(edited))
        assertEquals(stored, repository.observeWorkout(stored.id).first())
    }

    @Test
    fun requiredValueMissing_returnsMissingValues_andChangesNothing() = runTest {
        val missingWeight = stored.copy(
            name = "Push",
            exercises = listOf(stored.exercises[0].copy(sets = listOf(WorkoutSet(order = 0, reps = 8)))),
        )
        val missingDuration = stored.copy(
            exercises = stored.exercises +
                WorkoutExercise(exercise = plank, order = 1, sets = listOf(WorkoutSet(order = 0))),
        )

        assertEquals(SaveEditedWorkoutResult.MISSING_VALUES, saveEdited(missingWeight))
        assertEquals(SaveEditedWorkoutResult.MISSING_VALUES, saveEdited(missingDuration))
        assertEquals(stored, repository.observeWorkout(stored.id).first())
    }
}
