package com.efenlbnt.fitnesslog.fake

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeExerciseRepositoryTest {

    private fun exercise(name: String) = Exercise(
        name = name,
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = true,
    )

    @Test
    fun addExercise_generatesIncreasingIds_andEmitsNewList() = runTest {
        val repository = FakeExerciseRepository()

        repository.observeExercises().test {
            assertEquals(emptyList<Exercise>(), awaitItem())

            assertEquals(1L, repository.addExercise(exercise("Bench Press")))
            assertEquals(listOf(1L), awaitItem().map { it.id })

            assertEquals(2L, repository.addExercise(exercise("Squat")))
            assertEquals(listOf("Bench Press", "Squat"), awaitItem().map { it.name })
        }
    }

    @Test
    fun deleteOrArchive_whenNotInUse_deletesPermanently() = runTest {
        val repository = FakeExerciseRepository(isExerciseInUse = { false })
        val id = repository.addExercise(exercise("Bench Press"))

        assertEquals(ExerciseRemoval.DELETED, repository.deleteOrArchive(id))
        assertTrue(repository.observeExercises().first().isEmpty())
        // Deleted for good: a new exercise does not reuse the id.
        assertEquals(id + 1, repository.addExercise(exercise("Squat")))
    }

    @Test
    fun deleteOrArchive_whenInUse_archivesAndHidesFromLibrary() = runTest {
        val archived = exercise("Bench Press").copy(id = 1)
        val kept = exercise("Squat").copy(id = 2)
        val repository = FakeExerciseRepository(listOf(archived, kept), isExerciseInUse = { it == 1L })

        assertEquals(ExerciseRemoval.ARCHIVED, repository.deleteOrArchive(1))
        assertEquals(listOf(kept), repository.observeExercises().first())
    }

    @Test
    fun updateExercise_replacesExerciseWithSameId() = runTest {
        val repository = FakeExerciseRepository(listOf(exercise("Bench").copy(id = 5)))

        repository.updateExercise(exercise("Bench Press").copy(id = 5))

        assertEquals(listOf("Bench Press"), repository.observeExercises().first().map { it.name })
        assertEquals(6L, repository.addExercise(exercise("Squat")))
    }
}
