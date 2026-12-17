package com.efenlbnt.fitnesslog.data.local.dao

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.count
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.setEntity
import com.efenlbnt.fitnesslog.data.local.workoutEntity
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorkoutDaoTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var dao: WorkoutDao
    private lateinit var setDao: WorkoutSetDao
    private var benchId = 0L
    private var squatId = 0L

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        dao = db.workoutDao()
        setDao = db.workoutSetDao()
        benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun observeActive_emitsWorkoutUntilFinished_thenItMovesToFinished() = runTest {
        dao.observeActive().test {
            assertNull(awaitItem())

            val id = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
            assertEquals(id, awaitItem()?.workout?.id)

            dao.finish(id, Instant.ofEpochMilli(2_000))
            assertNull(awaitItem())
        }

        val finished = dao.observeFinished().first().single().workout
        assertEquals(Instant.ofEpochMilli(2_000), finished.finishedAt)
    }

    @Test
    fun observeActive_withSeveralInProgress_returnsMostRecentlyStarted() = runTest {
        dao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
        val newer = dao.insertWorkout(workoutEntity(startedAtMillis = 5_000))
        dao.insertWorkout(workoutEntity(startedAtMillis = 3_000))

        assertEquals(newer, dao.observeActive().first()?.workout?.id)
    }

    @Test
    fun observeFinished_isSortedByStartedAtDescending_andExcludesActive() = runTest {
        val old = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000, finishedAtMillis = 1_500))
        val recent = dao.insertWorkout(workoutEntity(startedAtMillis = 3_000, finishedAtMillis = 3_500))
        dao.insertWorkout(workoutEntity(startedAtMillis = 4_000))
        val middle = dao.insertWorkout(workoutEntity(startedAtMillis = 2_000, finishedAtMillis = 2_500))

        assertEquals(listOf(recent, middle, old), dao.observeFinished().first().map { it.workout.id })
    }

    @Test
    fun observeFinished_andBetween_withEqualStartedAt_areSortedByIdDescending() = runTest {
        val first = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000, finishedAtMillis = 1_500))
        val second = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000, finishedAtMillis = 1_600))
        val third = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000, finishedAtMillis = 1_700))

        assertEquals(listOf(third, second, first), dao.observeFinished().first().map { it.workout.id })
        assertEquals(
            listOf(third, second, first),
            dao.observeFinishedBetween(Instant.ofEpochMilli(0), Instant.ofEpochMilli(2_000)).first()
                .map { it.workout.id },
        )
    }

    @Test
    fun addExercise_appendsAtMaxPlusOne_perWorkout() = runTest {
        val workoutId = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
        val otherWorkoutId = dao.insertWorkout(workoutEntity(startedAtMillis = 2_000))

        dao.addExercise(workoutId, benchId)
        val middle = dao.addExercise(workoutId, squatId)
        dao.addExercise(workoutId, benchId)
        dao.deleteWorkoutExercise(middle)
        dao.addExercise(workoutId, squatId)
        dao.addExercise(otherWorkoutId, squatId)

        val orders = dao.observeById(workoutId).first()!!.exercises.map { it.workoutExercise.order }.sorted()
        assertEquals(listOf(0, 2, 3), orders)
        assertEquals(listOf(0), dao.observeById(otherWorkoutId).first()!!.exercises.map { it.workoutExercise.order })
    }

    @Test
    fun addExercise_storesTargetRepsAndRestSec() = runTest {
        val workoutId = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000))

        val withTargets = dao.addExercise(workoutId, benchId, targetReps = 8, restSec = 120)
        val withoutTargets = dao.addExercise(workoutId, squatId)

        val byId = dao.observeById(workoutId).first()!!.exercises
            .associate { it.workoutExercise.id to it.workoutExercise }
        assertEquals(8 to 120, byId.getValue(withTargets).let { it.targetReps to it.restSec })
        assertEquals(null to null, byId.getValue(withoutTargets).let { it.targetReps to it.restSec })
    }

    @Test
    fun observeById_returnsExercisesWithTheirExerciseAndSets() = runTest {
        val workoutId = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
        val benchRowId = dao.addExercise(workoutId, benchId)
        val squatRowId = dao.addExercise(workoutId, squatId)
        setDao.addSet(setEntity(benchRowId, weightKg = 80.0, reps = 5))
        setDao.addSet(setEntity(benchRowId, weightKg = 82.5, reps = 3))

        val workout = dao.observeById(workoutId).first()
        assertNotNull(workout)
        val byId = workout!!.exercises.associateBy { it.workoutExercise.id }
        assertEquals("Bench Press", byId.getValue(benchRowId).exercise.name)
        assertEquals(
            listOf(80.0, 82.5),
            byId.getValue(benchRowId).sets.sortedBy { it.order }.map { it.weightKg },
        )
        assertEquals("Squat", byId.getValue(squatRowId).exercise.name)
        assertEquals(emptyList<Any>(), byId.getValue(squatRowId).sets)
    }

    @Test
    fun observeById_unknownId_emitsNull() = runTest {
        assertNull(dao.observeById(42).first())
    }

    @Test
    fun deleteWorkout_cascadesToWorkoutExercisesAndSets_butKeepsExercises() = runTest {
        val workoutId = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
        val keptWorkoutId = dao.insertWorkout(workoutEntity(startedAtMillis = 2_000))
        val rowId = dao.addExercise(workoutId, benchId)
        setDao.addSet(setEntity(rowId))
        setDao.addSet(setEntity(rowId))
        val keptRowId = dao.addExercise(keptWorkoutId, benchId)
        setDao.addSet(setEntity(keptRowId))

        dao.deleteWorkout(workoutId)

        assertNull(dao.observeById(workoutId).first())
        assertEquals(1, db.count("workout_exercise"))
        assertEquals(1, db.count("workout_set"))
        assertEquals(1, db.count("workout_set", "workout_exercise_id = $keptRowId"))
        assertEquals(2, db.count("exercise"))
    }

    @Test
    fun deleteWorkoutExercise_cascadesToItsSetsOnly() = runTest {
        val workoutId = dao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
        val benchRowId = dao.addExercise(workoutId, benchId)
        val squatRowId = dao.addExercise(workoutId, squatId)
        setDao.addSet(setEntity(benchRowId))
        setDao.addSet(setEntity(benchRowId))
        setDao.addSet(setEntity(squatRowId))

        dao.deleteWorkoutExercise(benchRowId)

        assertEquals(0, db.count("workout_set", "workout_exercise_id = $benchRowId"))
        assertEquals(1, db.count("workout_set", "workout_exercise_id = $squatRowId"))
        assertEquals(listOf(squatRowId), dao.observeById(workoutId).first()!!.exercises.map { it.workoutExercise.id })
    }
}
