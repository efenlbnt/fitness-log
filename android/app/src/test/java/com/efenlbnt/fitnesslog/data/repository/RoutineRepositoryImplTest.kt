package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoutineRepositoryImplTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var repository: RoutineRepositoryImpl

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        repository = RoutineRepositoryImpl(db.routineDao())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun insertExercise(name: String) = Exercise(
        id = db.exerciseDao().insert(exerciseEntity(name)),
        name = name,
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )

    @Test
    fun observeRoutine_exercisesSavedInReverseOrder_areSortedByOrder() = runTest {
        val bench = insertExercise("Bench Press")
        val squat = insertExercise("Squat")
        val deadlift = insertExercise("Deadlift")
        // Save with descending positions so that row-id order and position order disagree.
        val id = repository.saveRoutine(
            Routine(
                name = "Full Body",
                exercises = listOf(
                    RoutineExercise(exercise = deadlift, order = 2, targetSets = 1),
                    RoutineExercise(exercise = squat, order = 1, targetSets = 3),
                    RoutineExercise(exercise = bench, order = 0, targetSets = 5),
                ),
            ),
        )

        val routine = repository.observeRoutine(id).first()!!

        assertEquals(listOf(0, 1, 2), routine.exercises.map { it.order })
        assertEquals(listOf("Bench Press", "Squat", "Deadlift"), routine.exercises.map { it.exercise.name })
        assertEquals(listOf(5, 3, 1), routine.exercises.map { it.targetSets })
    }

    @Test
    fun saveRoutine_afterReordering_persistsNewOrder() = runTest {
        val bench = insertExercise("Bench Press")
        val squat = insertExercise("Squat")
        val deadlift = insertExercise("Deadlift")
        val id = repository.saveRoutine(
            Routine(
                name = "Full Body",
                exercises = listOf(
                    RoutineExercise(exercise = bench, order = 0, targetSets = 5),
                    RoutineExercise(exercise = squat, order = 1, targetSets = 3),
                    RoutineExercise(exercise = deadlift, order = 2, targetSets = 1),
                ),
            ),
        )
        val saved = repository.observeRoutine(id).first()!!

        // Move the deadlift to the top, as a drag-and-drop editor would, and save the renumbered list.
        val reordered = saved.exercises.let { listOf(it[2]) + it.subList(0, 2) }
            .mapIndexed { index, exercise -> exercise.copy(order = index) }
        repository.saveRoutine(saved.copy(exercises = reordered))

        val routine = repository.observeRoutine(id).first()!!
        assertEquals(listOf("Deadlift", "Bench Press", "Squat"), routine.exercises.map { it.exercise.name })
        assertEquals(listOf(0, 1, 2), routine.exercises.map { it.order })
        assertEquals(listOf(1, 5, 3), routine.exercises.map { it.targetSets })
    }

    @Test
    fun saveRoutine_withUnknownId_fails() = runTest {
        val bench = insertExercise("Bench Press")

        val result = runCatching {
            repository.saveRoutine(
                Routine(
                    id = 42,
                    name = "Ghost",
                    exercises = listOf(RoutineExercise(exercise = bench, order = 0, targetSets = 3)),
                ),
            )
        }

        assertTrue(result.isFailure)
        assertEquals(emptyList<Routine>(), repository.observeRoutines().first())
    }

    @Test
    fun saveRoutine_withUnknownIdAndNoExercises_fails() = runTest {
        val result = runCatching { repository.saveRoutine(Routine(id = 42, name = "Ghost")) }

        assertTrue(result.isFailure)
        assertEquals(emptyList<Routine>(), repository.observeRoutines().first())
    }
}
