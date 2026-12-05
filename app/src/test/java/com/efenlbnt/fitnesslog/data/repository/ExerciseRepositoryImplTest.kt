package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.count
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExerciseRepositoryImplTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var repository: ExerciseRepositoryImpl

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        repository = ExerciseRepositoryImpl(db.exerciseDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun addExercise_isObservedWithAllFieldsAndItsNewId() = runTest {
        val builtIn = Exercise(
            name = "Plank",
            nameTr = "Plank Duruşu",
            muscleGroup = MuscleGroup.CORE,
            equipment = Equipment.BODYWEIGHT,
            type = ExerciseType.DURATION,
            isCustom = false,
        )
        val custom = Exercise(
            name = "Floor Press",
            muscleGroup = MuscleGroup.CHEST,
            equipment = Equipment.DUMBBELL,
            type = ExerciseType.WEIGHT_REPS,
            isCustom = true,
        )

        val builtInId = repository.addExercise(builtIn)
        val customId = repository.addExercise(custom)

        assertEquals(
            setOf(builtIn.copy(id = builtInId), custom.copy(id = customId)),
            repository.observeExercises().first().toSet(),
        )
    }

    @Test
    fun updateExercise_replacesTheStoredValues() = runTest {
        val id = repository.addExercise(custom("Floor Press"))
        val edited = custom("Floor Press (paused)").copy(
            id = id,
            muscleGroup = MuscleGroup.TRICEPS,
            equipment = Equipment.BARBELL,
            type = ExerciseType.BODYWEIGHT_REPS,
        )

        repository.updateExercise(edited)

        assertEquals(listOf(edited), repository.observeExercises().first())
    }

    @Test
    fun deleteOrArchive_unusedExercise_isDeleted() = runTest {
        val id = repository.addExercise(custom("Floor Press"))

        val removal = repository.deleteOrArchive(id)

        assertEquals(ExerciseRemoval.DELETED, removal)
        assertEquals(emptyList<Exercise>(), repository.observeExercises().first())
        assertEquals(0, db.count("exercise"))
    }

    @Test
    fun deleteOrArchive_exerciseUsedInAWorkout_isArchivedAndHiddenFromTheLibrary() = runTest {
        val id = repository.addExercise(custom("Floor Press"))
        val kept = repository.addExercise(custom("Dips"))
        val workoutRepository = WorkoutRepositoryImpl(
            db,
            db.workoutDao(),
            db.workoutSetDao(),
            db.healthSyncQueueDao(),
            Clock.systemUTC(),
        )
        val workoutId = workoutRepository.createWorkout(Instant.ofEpochMilli(1_000))
        workoutRepository.addExercise(workoutId, id)

        val removal = repository.deleteOrArchive(id)

        assertEquals(ExerciseRemoval.ARCHIVED, removal)
        assertEquals(listOf(kept), repository.observeExercises().first().map { it.id })
        // Kept for history: the workout still shows it.
        val inWorkout = workoutRepository.observeWorkout(workoutId).first()!!.exercises.single().exercise
        assertEquals(custom("Floor Press").copy(id = id, isArchived = true), inWorkout)
    }

    private fun custom(name: String) = Exercise(
        name = name,
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.DUMBBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = true,
    )
}
