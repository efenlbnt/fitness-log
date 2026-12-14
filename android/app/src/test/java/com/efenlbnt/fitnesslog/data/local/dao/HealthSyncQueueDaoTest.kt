package com.efenlbnt.fitnesslog.data.local.dao

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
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
class HealthSyncQueueDaoTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var dao: HealthSyncQueueDao

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        dao = db.healthSyncQueueDao()
    }

    @After
    fun tearDown() = db.close()

    /** `workoutId to version`, in [HealthSyncQueueDao.observe] order. */
    private suspend fun rows() = dao.observe().first().map { it.workoutId to it.version }

    @Test
    fun enqueue_newWorkout_usesNowAsVersion() = runTest {
        dao.enqueue(workoutId = 7, nowMillis = 1_000)

        assertEquals(listOf(7L to 1_000L), rows())
    }

    @Test
    fun enqueue_queuedWorkout_versionGrows_evenWithinTheSameMillisecondOrAfterTheClockWentBack() = runTest {
        dao.enqueue(workoutId = 7, nowMillis = 1_000)

        dao.enqueue(workoutId = 7, nowMillis = 1_000)
        assertEquals(listOf(7L to 1_001L), rows())

        dao.enqueue(workoutId = 7, nowMillis = 5_000)
        assertEquals(listOf(7L to 5_000L), rows())

        dao.enqueue(workoutId = 7, nowMillis = 10)
        assertEquals(listOf(7L to 5_001L), rows())
    }

    @Test
    fun deleteIfVersion_removesTheRowOnlyWithItsCurrentVersion() = runTest {
        dao.enqueue(workoutId = 7, nowMillis = 1_000)
        dao.enqueue(workoutId = 7, nowMillis = 1_000)

        dao.deleteIfVersion(workoutId = 7, version = 1_000)
        assertEquals(listOf(7L to 1_001L), rows())

        dao.deleteIfVersion(workoutId = 7, version = 1_001)
        assertEquals(emptyList<Pair<Long, Long>>(), rows())
    }

    @Test
    fun enqueueAllFinished_addsFinishedWorkoutsOnly_bumpsQueuedOnes_andKeepsOtherRows() = runTest {
        val workoutDao = db.workoutDao()
        val queuedFinished = workoutDao.insertWorkout(workoutEntity(startedAtMillis = 1, finishedAtMillis = 2))
        val finished = workoutDao.insertWorkout(workoutEntity(startedAtMillis = 3, finishedAtMillis = 4))
        workoutDao.insertWorkout(workoutEntity(startedAtMillis = 5))
        dao.enqueue(workoutId = queuedFinished, nowMillis = 5_000)
        // A deleted workout: its row must stay so its record gets deleted.
        dao.enqueue(workoutId = 99, nowMillis = 100)

        dao.enqueueAllFinished(nowMillis = 5_000)

        assertEquals(listOf(99L to 100L, finished to 5_000L, queuedFinished to 5_001L), rows())
    }

    @Test
    fun observe_isOrderedByVersion_thenByWorkoutId() = runTest {
        dao.enqueue(workoutId = 3, nowMillis = 2_000)
        dao.enqueue(workoutId = 2, nowMillis = 1_000)
        dao.enqueue(workoutId = 1, nowMillis = 2_000)

        assertEquals(listOf(2L to 1_000L, 1L to 2_000L, 3L to 2_000L), rows())
    }
}
