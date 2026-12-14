package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.repository.HealthConnectGateway
import kotlinx.coroutines.awaitCancellation

/**
 * In-memory [HealthConnectGateway] for unit tests; records every call in [calls].
 *
 * Like the real gateway, [hasPermissions] is `false` unless Health Connect is available, and writes throw if it
 * is not available.
 */
class FakeHealthConnectGateway(
    var availability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    var permissionsGranted: Boolean = true,
) : HealthConnectGateway {

    /** `"availability"`, `"hasPermissions"`, `"upsert(<workoutId>, <version>)"` and `"delete(<workoutId>)"`. */
    val calls = mutableListOf<String>()

    /** Thrown by the next [hasPermissions] call, then cleared. */
    var hasPermissionsFailure: Exception? = null

    /** Thrown by [upsertWorkout] / [deleteWorkout] for the workout id, on every call. */
    val writeFailures = mutableMapOf<Long, Exception>()

    /** Workout ids whose [upsertWorkout] / [deleteWorkout] suspend until cancelled (a write in progress). */
    val suspendingWrites = mutableSetOf<Long>()

    override val requiredPermissions: Set<String> = setOf(WRITE_EXERCISE)

    override fun availability(): HealthConnectAvailability {
        calls += "availability"
        return availability
    }

    override suspend fun hasPermissions(): Boolean {
        calls += "hasPermissions"
        hasPermissionsFailure?.let {
            hasPermissionsFailure = null
            throw it
        }
        return availability == HealthConnectAvailability.AVAILABLE && permissionsGranted
    }

    override suspend fun upsertWorkout(workout: Workout, version: Long) {
        calls += "upsert(${workout.id}, $version)"
        if (workout.id in suspendingWrites) awaitCancellation()
        write(workout.id)
    }

    override suspend fun deleteWorkout(workoutId: Long) {
        calls += "delete($workoutId)"
        if (workoutId in suspendingWrites) awaitCancellation()
        write(workoutId)
    }

    private fun write(workoutId: Long) {
        check(availability == HealthConnectAvailability.AVAILABLE) { "Health Connect is not available" }
        writeFailures[workoutId]?.let { throw it }
    }

    companion object {
        const val WRITE_EXERCISE = "android.permission.health.WRITE_EXERCISE"
    }
}
