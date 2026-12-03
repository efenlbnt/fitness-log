package com.efenlbnt.fitnesslog.data.local.dao

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetValues
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.setEntity
import com.efenlbnt.fitnesslog.data.local.workoutEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorkoutSetDaoTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var dao: WorkoutSetDao
    private var workoutId = 0L
    private var workoutExerciseId = 0L

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        dao = db.workoutSetDao()
        val exerciseId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        workoutId = db.workoutDao().insertWorkout(workoutEntity(startedAtMillis = 1_000))
        workoutExerciseId = db.workoutDao().addExercise(workoutId, exerciseId)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun sets(): List<WorkoutSetEntity> = db.workoutDao().observeById(workoutId).first()!!
        .exercises.single().sets.sortedBy { it.order }

    @Test
    fun addSet_assignsMaxPlusOne_andIgnoresGivenOrder() = runTest {
        val first = dao.addSet(setEntity(workoutExerciseId, order = 99))
        val second = dao.addSet(setEntity(workoutExerciseId, order = 99))
        val third = dao.addSet(setEntity(workoutExerciseId, order = 99))

        assertEquals(listOf(first to 0, second to 1, third to 2), sets().map { it.id to it.order })
    }

    @Test
    fun addSet_afterDeletingAMiddleSet_continuesFromMax() = runTest {
        dao.addSet(setEntity(workoutExerciseId))
        val middle = dao.addSet(setEntity(workoutExerciseId))
        dao.addSet(setEntity(workoutExerciseId))

        dao.deleteById(middle)
        dao.addSet(setEntity(workoutExerciseId))

        assertEquals(listOf(0, 2, 3), sets().map { it.order })
    }

    @Test
    fun updateValues_changesValues_butKeepsPositionAndParent() = runTest {
        dao.addSet(setEntity(workoutExerciseId))
        val id = dao.addSet(setEntity(workoutExerciseId, weightKg = 60.0, reps = 8))

        dao.updateValues(
            WorkoutSetValues(id = id, weightKg = 62.5, reps = 6, durationSec = null, rpe = 8.5, completed = true),
        )

        val updated = sets().single { it.id == id }
        assertEquals(
            WorkoutSetEntity(
                id = id,
                workoutExerciseId = workoutExerciseId,
                order = 1,
                weightKg = 62.5,
                reps = 6,
                durationSec = null,
                rpe = 8.5,
                completed = true,
            ),
            updated,
        )
    }
}
