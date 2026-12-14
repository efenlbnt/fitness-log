package com.efenlbnt.fitnesslog.data.local.dao

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetValues
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.relation.PreviousSetRow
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
    private var benchId = 0L
    private var workoutId = 0L
    private var workoutExerciseId = 0L

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        dao = db.workoutSetDao()
        benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        workoutId = db.workoutDao().insertWorkout(workoutEntity(startedAtMillis = 1_000))
        workoutExerciseId = db.workoutDao().addExercise(workoutId, benchId)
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

    /** A finished workout started at [startedAtMillis] (before the in-progress one from [setUp]). */
    private suspend fun finishedWorkout(startedAtMillis: Long): Long =
        db.workoutDao().insertWorkout(workoutEntity(startedAtMillis, finishedAtMillis = startedAtMillis + 100))

    private fun List<PreviousSetRow>.summary() = map { Triple(it.exerciseId, it.set.weightKg, it.set.reps) }

    @Test
    fun observePreviousSets_returnsCompletedSetsOfMostRecentFinishedWorkout_inPositionOrder() = runTest {
        val older = db.workoutDao().addExercise(finishedWorkout(startedAtMillis = 100), benchId)
        dao.addSet(setEntity(older, weightKg = 50.0, reps = 10, completed = true))
        val recent = db.workoutDao().addExercise(finishedWorkout(startedAtMillis = 500), benchId)
        // Inserted in reverse position order; the not completed set in the middle is skipped.
        dao.insert(setEntity(recent, order = 2, weightKg = 62.5, reps = 7, completed = true))
        dao.insert(setEntity(recent, order = 1, weightKg = 65.0, reps = 6, completed = false))
        dao.insert(setEntity(recent, order = 0, weightKg = 60.0, reps = 8, completed = true))
        // A completed set in the in-progress workout is never a hint.
        dao.addSet(setEntity(workoutExerciseId, weightKg = 100.0, reps = 1, completed = true))

        assertEquals(
            listOf(Triple(benchId, 60.0, 8), Triple(benchId, 62.5, 7)),
            dao.observePreviousSets(listOf(benchId)).first().summary(),
        )
    }

    @Test
    fun observePreviousSets_skipsWorkoutsWithoutCompletedSets_andPicksTheWorkoutPerExercise() = runTest {
        val squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
        val rowId = db.exerciseDao().insert(exerciseEntity("Row"))
        val olderWorkout = finishedWorkout(startedAtMillis = 100)
        dao.addSet(setEntity(db.workoutDao().addExercise(olderWorkout, benchId), weightKg = 50.0, completed = true))
        dao.addSet(setEntity(db.workoutDao().addExercise(olderWorkout, squatId), weightKg = 90.0, completed = true))
        val recentWorkout = finishedWorkout(startedAtMillis = 500)
        // Bench was in the recent workout, but none of its sets were completed.
        dao.addSet(setEntity(db.workoutDao().addExercise(recentWorkout, benchId), weightKg = 55.0))
        dao.addSet(setEntity(db.workoutDao().addExercise(recentWorkout, squatId), weightKg = 100.0, completed = true))

        val rows = dao.observePreviousSets(listOf(benchId, squatId, rowId)).first()

        assertEquals(listOf(Triple(benchId, 50.0, 8), Triple(squatId, 100.0, 8)), rows.summary())
    }

    @Test
    fun observePreviousSets_withoutHistoryOrIds_emitsEmptyList() = runTest {
        dao.addSet(setEntity(workoutExerciseId, completed = true))

        assertEquals(emptyList<PreviousSetRow>(), dao.observePreviousSets(listOf(benchId)).first())
        assertEquals(emptyList<PreviousSetRow>(), dao.observePreviousSets(emptyList()).first())
    }
}
