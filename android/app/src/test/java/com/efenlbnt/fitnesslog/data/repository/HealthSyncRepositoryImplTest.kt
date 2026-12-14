package com.efenlbnt.fitnesslog.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.workoutEntity
import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.io.File
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The real DataStore (in a temporary file) and Room queue (in memory). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HealthSyncRepositoryImplTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var db: FitnessLogDatabase
    private val clock = MutableClock(Instant.ofEpochMilli(NOW_MILLIS))

    @Before
    fun setUp() {
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() = db.close()

    private fun TestScope.repository() = HealthSyncRepositoryImpl(
        dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(folder.root, "test.preferences_pb") },
        ),
        queueDao = db.healthSyncQueueDao(),
        clock = clock,
    )

    /** One finished and one in-progress workout; returns the finished one's id. */
    private suspend fun insertWorkouts(): Long {
        val finished = db.workoutDao().insertWorkout(workoutEntity(startedAtMillis = 1_000, finishedAtMillis = 2_000))
        db.workoutDao().insertWorkout(workoutEntity(startedAtMillis = 3_000))
        return finished
    }

    @Test
    fun isEnabled_isFalseByDefault() = runTest(UnconfinedTestDispatcher()) {
        assertFalse(repository().isEnabled.first())
    }

    @Test
    fun setEnabledTrue_enablesSync_andQueuesEveryFinishedWorkout() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        val finished = insertWorkouts()

        repository.setEnabled(true)

        assertTrue(repository.isEnabled.first())
        assertEquals(listOf(PendingHealthSync(finished, NOW_MILLIS)), repository.pending.first())
    }

    @Test
    fun setEnabledFalse_disablesSync_andLeavesTheQueueAlone() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        val finished = insertWorkouts()
        repository.setEnabled(true)

        repository.setEnabled(false)

        assertFalse(repository.isEnabled.first())
        assertEquals(listOf(PendingHealthSync(finished, NOW_MILLIS)), repository.pending.first())
    }

    @Test
    fun markSynced_removesTheEntry_onlyIfTheWorkoutWasNotQueuedAgainSince() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        db.healthSyncQueueDao().enqueue(workoutId = 7, nowMillis = 1_000)
        val synced = repository.pending.first().single()
        db.healthSyncQueueDao().enqueue(workoutId = 7, nowMillis = 1_000)

        repository.markSynced(synced)
        val requeued = repository.pending.first().single()
        assertEquals(PendingHealthSync(7, 1_001), requeued)

        repository.markSynced(requeued)
        assertEquals(emptyList<PendingHealthSync>(), repository.pending.first())
    }

    private companion object {
        const val NOW_MILLIS = 9_000_000L
    }
}
