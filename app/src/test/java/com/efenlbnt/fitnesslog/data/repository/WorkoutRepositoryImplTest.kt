package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutExerciseEntity
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.setEntity
import com.efenlbnt.fitnesslog.data.local.workoutEntity
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorkoutRepositoryImplTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var repository: WorkoutRepositoryImpl

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        repository = WorkoutRepositoryImpl(db.workoutDao(), db.workoutSetDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun observeWorkout_rowsInsertedInReverseOrder_areSortedByOrderInDomainModel() = runTest {
        val workoutDao = db.workoutDao()
        val setDao = db.workoutSetDao()
        val benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        val squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
        val workoutId = workoutDao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
        // Insert rows with descending positions so that row-id order and position order disagree.
        workoutDao.insertWorkoutExercise(
            WorkoutExerciseEntity(
                workoutId = workoutId,
                exerciseId = squatId,
                order = 1,
                targetReps = null,
                restSec = null,
            ),
        )
        val benchRowId = workoutDao.insertWorkoutExercise(
            WorkoutExerciseEntity(
                workoutId = workoutId,
                exerciseId = benchId,
                order = 0,
                targetReps = null,
                restSec = null,
            ),
        )
        setDao.insert(setEntity(benchRowId, order = 2, weightKg = 85.0))
        setDao.insert(setEntity(benchRowId, order = 1, weightKg = 80.0))
        setDao.insert(setEntity(benchRowId, order = 0, weightKg = 75.0))

        val workout = repository.observeWorkout(workoutId).first()!!

        assertEquals(listOf("Bench Press", "Squat"), workout.exercises.map { it.exercise.name })
        assertEquals(listOf(0, 1), workout.exercises.map { it.order })
        val sets = workout.exercises.first().sets
        assertEquals(listOf(0, 1, 2), sets.map { it.order })
        assertEquals(listOf(75.0, 80.0, 85.0), sets.map { it.weightKg })
    }

    @Test
    fun observePreviousSets_groupsSetsByExerciseId() = runTest {
        val workoutDao = db.workoutDao()
        val setDao = db.workoutSetDao()
        val benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        val squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
        val workoutId = workoutDao.insertWorkout(workoutEntity(startedAtMillis = 1_000, finishedAtMillis = 2_000))
        val benchRowId = workoutDao.addExercise(workoutId, benchId)
        val squatRowId = workoutDao.addExercise(workoutId, squatId)
        setDao.addSet(setEntity(benchRowId, weightKg = 60.0, completed = true))
        setDao.addSet(setEntity(squatRowId, weightKg = 100.0, completed = true))
        setDao.addSet(setEntity(benchRowId, weightKg = 62.5, completed = true))

        val previous = repository.observePreviousSets(setOf(benchId, squatId)).first()

        assertEquals(setOf(benchId, squatId), previous.keys)
        assertEquals(listOf(0 to 60.0, 1 to 62.5), previous.getValue(benchId).map { it.order to it.weightKg })
        assertEquals(listOf(100.0), previous.getValue(squatId).map { it.weightKg })
    }

    @Test
    fun createWorkoutAndAddExercise_storeNameTargetRepsAndRestSec_defaultingToNull() = runTest {
        val benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        val named = repository.createWorkout(Instant.ofEpochSecond(100), name = "Push Day")
        repository.addExercise(named, benchId, targetReps = 8, restSec = 120)
        repository.addExercise(named, benchId)
        val unnamed = repository.createWorkout(Instant.ofEpochSecond(200))

        val workout = repository.observeWorkout(named).first()!!
        assertEquals("Push Day", workout.name)
        assertEquals(listOf(8 to 120, null to null), workout.exercises.map { it.targetReps to it.restSec })
        assertNull(repository.observeWorkout(unnamed).first()!!.name)
    }
}
