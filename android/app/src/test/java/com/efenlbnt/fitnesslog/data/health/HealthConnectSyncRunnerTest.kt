package com.efenlbnt.fitnesslog.data.health

import com.efenlbnt.fitnesslog.data.lifecycle.FakeForegroundReturns
import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import com.efenlbnt.fitnesslog.domain.usecase.SyncHealthConnectUseCase
import com.efenlbnt.fitnesslog.fake.FakeHealthConnectGateway
import com.efenlbnt.fitnesslog.fake.FakeHealthSyncRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import java.io.IOException
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The runner with the real use case on fakes. Every sync run with sync enabled asks for availability exactly once,
 * so [runs] counts them. Robolectric because the runner logs failures with `android.util.Log`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HealthConnectSyncRunnerTest {

    private val workouts = (1L..3L).map {
        Workout(id = it, startedAt = Instant.ofEpochSecond(100), finishedAt = Instant.ofEpochSecond(200))
    }
    private val gateway = FakeHealthConnectGateway()
    private val foreground = FakeForegroundReturns()

    private val upserts get() = gateway.calls.filter { it.startsWith("upsert") }
    private val runs get() = gateway.calls.count { it == "availability" }

    private fun TestScope.startRunner(healthSync: HealthSyncRepository): Job {
        val syncHealthConnect =
            SyncHealthConnectUseCase(healthSync, gateway, FakeWorkoutRepository(workouts = workouts))
        val job = backgroundScope.launch { HealthConnectSyncRunner(healthSync, syncHealthConnect, foreground).run() }
        runCurrent()
        return job
    }

    @Test
    fun startedWithSyncOn_runsOnce_andMarkingEntriesSyncedDoesNotRunAgain() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        val entry = healthSync.enqueue(1)

        startRunner(healthSync)

        assertEquals(listOf("upsert(1, ${entry.version})"), upserts)
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
        assertEquals(1, runs)
    }

    @Test
    fun syncOff_doesNotRun_evenForNewEntries_untilTurnedOn() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = false)
        val first = healthSync.enqueue(1)
        startRunner(healthSync)
        val second = healthSync.enqueue(2)
        runCurrent()
        assertEquals(0, runs)

        healthSync.setEnabled(true)
        runCurrent()

        assertEquals(1, runs)
        assertEquals(listOf("upsert(1, ${first.version})", "upsert(2, ${second.version})"), upserts)
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
    }

    @Test
    fun newEntryWhileSyncIsOn_runsAgain() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        startRunner(healthSync)

        val entry = healthSync.enqueue(2)
        runCurrent()

        assertEquals(listOf("upsert(2, ${entry.version})"), upserts)
        assertEquals(2, runs)
    }

    @Test
    fun failedEntry_isRetriedOnlyOnTheNextTrigger() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        val failing = healthSync.enqueue(1)
        gateway.writeFailures[1] = IOException("Health Connect write failed")
        startRunner(healthSync)
        assertEquals(1, runs)
        assertEquals(listOf(failing), healthSync.queued)

        gateway.writeFailures.clear()
        val next = healthSync.enqueue(2)
        runCurrent()

        assertEquals(2, runs)
        assertEquals(
            listOf("upsert(1, ${failing.version})", "upsert(1, ${failing.version})", "upsert(2, ${next.version})"),
            upserts,
        )
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
    }

    @Test
    fun failingRun_doesNotStopTheRunner() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        val first = healthSync.enqueue(1)
        gateway.hasPermissionsFailure = IllegalStateException("Health Connect service died")
        startRunner(healthSync)
        assertEquals(listOf(first), healthSync.queued)

        val second = healthSync.enqueue(2)
        runCurrent()

        assertEquals(listOf("upsert(1, ${first.version})", "upsert(2, ${second.version})"), upserts)
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
    }

    /** E.g. DataStore's IOException or a Room error: the runner neither crashes nor stops, it reads again later. */
    @Test
    fun failingQueueRead_isRetriedAfterADelay_andTheRunnerKeepsWorking() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        val entry = healthSync.enqueue(1)
        var failedReads = 0
        val failingFirstRead = object : HealthSyncRepository by healthSync {
            override val pending: Flow<List<PendingHealthSync>> = healthSync.pending.onStart {
                if (failedReads++ == 0) throw IOException("Could not read the queue")
            }
        }
        val job = startRunner(failingFirstRead)
        assertEquals(0, runs)

        advanceTimeBy(1.minutes - 1.seconds)
        runCurrent()
        assertEquals(0, runs)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(1, runs)
        assertEquals(listOf("upsert(1, ${entry.version})"), upserts)
        assertTrue(job.isActive)
    }

    @Test
    fun resubscribingAfterAReadFailure_doesNotStartAnExtraRun() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        healthSync.enqueue(1)
        val poke = MutableSharedFlow<Unit>()
        var failOnPoke = false
        val failingOnPoke = object : HealthSyncRepository by healthSync {
            override val pending: Flow<List<PendingHealthSync>> = merge(
                healthSync.pending,
                poke.map {
                    if (failOnPoke) throw IOException("Could not read the queue")
                    emptyList()
                },
            )
        }
        startRunner(failingOnPoke)
        foreground.returnToForeground()
        runCurrent()
        assertEquals(2, runs)
        failOnPoke = true

        poke.emit(Unit)
        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(2, runs)
    }

    @Test
    fun foreignCancellationException_doesNotStopTheRunner() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        val first = healthSync.enqueue(1)
        gateway.hasPermissionsFailure = CancellationException("Not our cancellation")
        val job = startRunner(healthSync)
        assertEquals(listOf(first), healthSync.queued)

        val second = healthSync.enqueue(2)
        runCurrent()

        assertTrue(job.isActive)
        assertEquals(listOf("upsert(1, ${first.version})", "upsert(2, ${second.version})"), upserts)
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
    }

    @Test
    fun cancellingTheRunner_duringAWrite_stopsIt_andKeepsTheEntryQueued() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        val entry = healthSync.enqueue(1)
        gateway.suspendingWrites += 1
        val job = startRunner(healthSync)

        job.cancel()
        runCurrent()

        assertTrue(job.isCancelled && job.isCompleted)
        assertEquals(listOf(entry), healthSync.queued)
    }

    @Test
    fun returningToForeground_withSyncOn_runsOnce_andRetriesFailedEntries() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        val failing = healthSync.enqueue(1)
        gateway.writeFailures[1] = IOException("Health Connect write failed")
        startRunner(healthSync)
        assertEquals(1, runs)
        gateway.writeFailures.clear()

        foreground.returnToForeground()
        runCurrent()

        assertEquals(2, runs)
        assertEquals(listOf("upsert(1, ${failing.version})", "upsert(1, ${failing.version})"), upserts)
        assertEquals(emptyList<PendingHealthSync>(), healthSync.queued)
    }

    @Test
    fun returningToForeground_withSyncOff_doesNotRun() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = false)
        healthSync.enqueue(1)
        startRunner(healthSync)

        foreground.returnToForeground()
        runCurrent()

        assertEquals(0, runs)
    }

    @Test
    fun returnsDuringARun_doNotStartAnotherRunBeforeItEnds() = runTest {
        val healthSync = FakeHealthSyncRepository(enabled = true)
        healthSync.enqueue(1)
        gateway.suspendingWrites += 1
        startRunner(healthSync)
        assertEquals(1, runs)

        foreground.returnToForeground()
        foreground.returnToForeground()
        runCurrent()
        assertEquals(1, runs)
    }
}
