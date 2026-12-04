package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.fake.FakeHealthConnectGateway
import com.efenlbnt.fitnesslog.fake.FakeHealthSyncRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import java.io.IOException
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncHealthConnectUseCaseTest {

    private val finished =
        Workout(id = 1, startedAt = Instant.ofEpochSecond(100), finishedAt = Instant.ofEpochSecond(200))
    private val otherFinished = finished.copy(id = 2)
    private val active = Workout(id = 3, startedAt = Instant.ofEpochSecond(300))
    private val deletedWorkoutId = 4L

    private val healthSync = FakeHealthSyncRepository(enabled = true)
    private val gateway = FakeHealthConnectGateway()
    private val syncHealthConnect = SyncHealthConnectUseCase(
        healthSync = healthSync,
        gateway = gateway,
        workoutRepository = FakeWorkoutRepository(workouts = listOf(finished, otherFinished, active)),
    )

    private val writes get() = gateway.calls.filter { it.startsWith("upsert") || it.startsWith("delete") }

    @Test
    fun syncOff_callsNothing() = runTest {
        healthSync.setEnabled(false)
        val queued = listOf(healthSync.enqueue(finished.id))

        syncHealthConnect()

        assertEquals(emptyList<String>(), gateway.calls)
        assertEquals(queued, healthSync.queued)
    }

    @Test
    fun healthConnectNotAvailable_writesNothing() = runTest {
        val queued = listOf(healthSync.enqueue(finished.id))

        listOf(HealthConnectAvailability.NOT_INSTALLED, HealthConnectAvailability.NOT_SUPPORTED).forEach {
            gateway.availability = it
            syncHealthConnect()
        }

        assertEquals(emptyList<String>(), writes)
        assertEquals(queued, healthSync.queued)
    }

    @Test
    fun permissionsMissing_writesNothing() = runTest {
        gateway.permissionsGranted = false
        val queued = listOf(healthSync.enqueue(finished.id))

        syncHealthConnect()

        assertEquals(emptyList<String>(), writes)
        assertEquals(queued, healthSync.queued)
    }

    @Test
    fun finishedWorkout_isWrittenWithItsQueuedVersion_andRemovedFromTheQueue() = runTest {
        healthSync.enqueue(finished.id)
        val entry = healthSync.enqueue(finished.id)

        syncHealthConnect()

        assertEquals(listOf("upsert(${finished.id}, ${entry.version})"), writes)
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
    }

    @Test
    fun deletedWorkout_hasItsSessionDeleted_andIsRemovedFromTheQueue() = runTest {
        healthSync.enqueue(deletedWorkoutId)

        syncHealthConnect()

        assertEquals(listOf("delete($deletedWorkoutId)"), writes)
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
    }

    @Test
    fun activeWorkout_isNotWritten_andStaysQueued() = runTest {
        val entry = healthSync.enqueue(active.id)

        syncHealthConnect()

        assertEquals(emptyList<String>(), writes)
        assertEquals(listOf(entry), healthSync.queued)
    }

    @Test
    fun failedEntry_staysQueued_andDoesNotStopTheOthers() = runTest {
        val failing = healthSync.enqueue(finished.id)
        val deleted = healthSync.enqueue(deletedWorkoutId)
        val other = healthSync.enqueue(otherFinished.id)
        gateway.writeFailures[finished.id] = IOException("Health Connect write failed")
        gateway.writeFailures[deletedWorkoutId] = IllegalStateException("Health Connect delete failed")

        syncHealthConnect()

        assertEquals(
            listOf(
                "upsert(${finished.id}, ${failing.version})",
                "delete($deletedWorkoutId)",
                "upsert(${otherFinished.id}, ${other.version})",
            ),
            writes,
        )
        assertEquals(listOf(failing, deleted), healthSync.queued)
    }

    @Test
    fun cancellation_isNotSwallowed() = runTest {
        val cancelled = healthSync.enqueue(finished.id)
        val next = healthSync.enqueue(otherFinished.id)
        gateway.suspendingWrites += finished.id
        val job = launch { syncHealthConnect() }
        runCurrent()

        job.cancel()
        runCurrent()

        assertTrue(job.isCancelled && job.isCompleted)
        assertEquals(listOf("upsert(${finished.id}, ${cancelled.version})"), writes)
        assertEquals(listOf(cancelled, next), healthSync.queued)
    }

    /** E.g. a timeout inside the Health Connect client, while the caller is still active. */
    @Test
    fun foreignCancellationException_isAFailedEntry_andTheOthersAreSynced() = runTest {
        val failing = healthSync.enqueue(finished.id)
        val other = healthSync.enqueue(otherFinished.id)
        gateway.writeFailures[finished.id] = CancellationException("Not our cancellation")

        syncHealthConnect()

        assertEquals(
            listOf("upsert(${finished.id}, ${failing.version})", "upsert(${otherFinished.id}, ${other.version})"),
            writes,
        )
        assertEquals(listOf(failing), healthSync.queued)
    }
}
