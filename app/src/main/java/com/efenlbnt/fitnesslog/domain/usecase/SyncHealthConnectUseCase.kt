package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import com.efenlbnt.fitnesslog.domain.repository.HealthConnectGateway
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first

/** Writes the queued workouts to Health Connect. */
class SyncHealthConnectUseCase @Inject constructor(
    private val healthSync: HealthSyncRepository,
    private val gateway: HealthConnectGateway,
    private val workoutRepository: WorkoutRepository,
) {
    /**
     * Does nothing if sync is off, Health Connect is not available or its permissions are missing. Otherwise, for
     * each queued workout: deletes its session if the workout no longer exists, writes it if it is finished, and
     * removes it from the queue on success. An in-progress workout is left queued. A failed entry stays queued for
     * the next run and does not stop the others. Only the caller's cancellation ends the run early; a
     * `CancellationException` thrown by the gateway while the caller is active counts as a failed entry.
     */
    suspend operator fun invoke() {
        if (!healthSync.isEnabled.first()) return
        if (gateway.availability() != HealthConnectAvailability.AVAILABLE || !gateway.hasPermissions()) return
        healthSync.pending.first().forEach { entry -> syncOrKeep(entry) }
    }

    /**
     * The gateway does not specify its exception types, so any exception is caught. It is not lost: the gateway
     * logs its failures (the domain layer has no logger), and the entry stays queued.
     */
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun syncOrKeep(entry: PendingHealthSync) {
        try {
            sync(entry)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            // Not cancelled: the entry stays queued and is retried on the next run.
        }
    }

    private suspend fun sync(entry: PendingHealthSync) {
        val workout = workoutRepository.observeWorkout(entry.workoutId).first()
        when {
            workout == null -> gateway.deleteWorkout(entry.workoutId)
            workout.finishedAt != null -> gateway.upsertWorkout(workout, entry.version)
            else -> return
        }
        healthSync.markSynced(entry)
    }
}
