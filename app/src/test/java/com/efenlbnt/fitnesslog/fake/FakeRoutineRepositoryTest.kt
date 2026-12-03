package com.efenlbnt.fitnesslog.fake

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeRoutineRepositoryTest {

    private val bench = Exercise(
        id = 1,
        name = "Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )
    private val squat = bench.copy(id = 2, name = "Squat", muscleGroup = MuscleGroup.QUADS)

    private val repository = FakeRoutineRepository()

    @Test
    fun observeRoutines_sortsByName() = runTest {
        repository.observeRoutines().test {
            assertEquals(emptyList<Routine>(), awaitItem())

            repository.saveRoutine(Routine(name = "Push"))
            assertEquals(listOf("Push"), awaitItem().map { it.name })

            repository.saveRoutine(Routine(name = "Legs"))
            assertEquals(listOf("Legs", "Push"), awaitItem().map { it.name })
        }
    }

    @Test
    fun saveRoutine_withExistingId_replacesNameAndExerciseList() = runTest {
        val id = repository.saveRoutine(
            Routine(name = "Push", exercises = listOf(RoutineExercise(exercise = bench, order = 0, targetSets = 3))),
        )

        val savedId = repository.saveRoutine(
            Routine(
                id = id,
                name = "Push Day",
                exercises = listOf(
                    RoutineExercise(exercise = bench, order = 1, targetSets = 4),
                    RoutineExercise(exercise = squat, order = 0, targetSets = 5, targetReps = 5),
                ),
            ),
        )

        assertEquals(id, savedId)
        val routines = repository.observeRoutines().first()
        assertEquals(1, routines.size)
        val routine = routines.single()
        assertEquals("Push Day", routine.name)
        assertEquals(listOf("Squat", "Bench Press"), routine.exercises.map { it.exercise.name })
        assertEquals(listOf(0, 1), routine.exercises.map { it.order })
    }

    @Test
    fun saveRoutine_ignoresGivenRoutineExerciseIds_andGeneratesNewOnes() = runTest {
        val id = repository.saveRoutine(
            Routine(name = "Push", exercises = listOf(RoutineExercise(exercise = bench, order = 0, targetSets = 3))),
        )
        val firstId = repository.observeRoutine(id).first()!!.exercises.single().id

        repository.saveRoutine(
            Routine(
                id = id,
                name = "Push",
                exercises = listOf(RoutineExercise(id = firstId, exercise = bench, order = 0, targetSets = 4)),
            ),
        )

        val resaved = repository.observeRoutine(id).first()!!.exercises.single()
        assertNotEquals(firstId, resaved.id)
        assertEquals(4, resaved.targetSets)
    }

    @Test
    fun saveRoutine_withUnknownId_throws() = runTest {
        val result = runCatching { repository.saveRoutine(Routine(id = 42, name = "Ghost")) }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(emptyList<Routine>(), repository.observeRoutines().first())
    }

    @Test
    fun deleteRoutine_removesItAndObserveRoutineEmitsNull() = runTest {
        val id = repository.saveRoutine(Routine(name = "Push"))

        repository.observeRoutine(id).test {
            assertEquals("Push", awaitItem()?.name)

            repository.deleteRoutine(id)
            assertNull(awaitItem())
        }
    }
}
