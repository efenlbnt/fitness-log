package com.efenlbnt.fitnesslog.data.local.dao

import android.database.sqlite.SQLiteConstraintException
import app.cash.turbine.test
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.count
import com.efenlbnt.fitnesslog.data.local.entity.RoutineEntity
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.routineExerciseEntity
import com.efenlbnt.fitnesslog.data.local.workoutEntity
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExerciseDaoTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var dao: ExerciseDao

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        dao = db.exerciseDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun observeActive_excludesArchived_andSortsByNameIgnoringCase() = runTest {
        dao.insert(exerciseEntity("squat"))
        dao.insert(exerciseEntity("Bench Press"))
        dao.insert(exerciseEntity("curl", isArchived = true))

        dao.observeActive().test {
            assertEquals(listOf("Bench Press", "squat"), awaitItem().map { it.name })

            dao.insert(exerciseEntity("Deadlift"))
            assertEquals(listOf("Bench Press", "Deadlift", "squat"), awaitItem().map { it.name })
        }
    }

    @Test
    fun deleteOrArchive_unreferenced_deletesRow() = runTest {
        val id = dao.insert(exerciseEntity("Bench Press"))

        assertEquals(ExerciseRemoval.DELETED, dao.deleteOrArchive(id))
        assertEquals(0, db.count("exercise"))
    }

    @Test
    fun deleteOrArchive_referencedByWorkout_archivesRow() = runTest {
        val id = dao.insert(exerciseEntity("Bench Press"))
        val workoutId = db.workoutDao().insertWorkout(workoutEntity(startedAtMillis = 1_000))
        db.workoutDao().addExercise(workoutId, id)

        assertEquals(ExerciseRemoval.ARCHIVED, dao.deleteOrArchive(id))
        assertEquals(1, db.count("exercise", "id = $id AND is_archived = 1"))
        dao.observeActive().test { assertTrue(awaitItem().isEmpty()) }
    }

    @Test
    fun deleteOrArchive_referencedByRoutine_archivesRow() = runTest {
        val id = dao.insert(exerciseEntity("Bench Press"))
        db.routineDao().saveRoutine(
            RoutineEntity(name = "Push", note = null),
            listOf(routineExerciseEntity(exerciseId = id, order = 0)),
        )

        assertEquals(ExerciseRemoval.ARCHIVED, dao.deleteOrArchive(id))
        assertEquals(1, db.count("exercise", "id = $id AND is_archived = 1"))
        dao.observeActive().test { assertTrue(awaitItem().isEmpty()) }
    }

    @Test
    fun deleteById_referencedExercise_isRestricted() = runTest {
        val id = dao.insert(exerciseEntity("Bench Press"))
        val workoutId = db.workoutDao().insertWorkout(workoutEntity(startedAtMillis = 1_000))
        db.workoutDao().addExercise(workoutId, id)

        val error = runCatching { dao.deleteById(id) }.exceptionOrNull()

        assertTrue("expected SQLiteConstraintException but was $error", error is SQLiteConstraintException)
        assertEquals(1, db.count("exercise", "id = $id"))
    }
}
