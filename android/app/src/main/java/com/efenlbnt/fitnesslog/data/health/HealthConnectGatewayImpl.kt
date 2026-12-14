package com.efenlbnt.fitnesslog.data.health

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.repository.HealthConnectGateway
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * [HealthConnectGateway] on the Health Connect client, which is only created once Health Connect is available.
 * Failures are logged here; the client does not specify its exception types, so any exception is caught. The
 * caller's cancellation is passed on without logging.
 */
@Suppress("TooGenericExceptionCaught")
class HealthConnectGatewayImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : HealthConnectGateway {

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    override val requiredPermissions: Set<String> =
        setOf(HealthPermission.getWritePermission(ExerciseSessionRecord::class))

    override fun availability(): HealthConnectAvailability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.NOT_INSTALLED
        else -> HealthConnectAvailability.NOT_SUPPORTED
    }

    /** Treats a failing Health Connect service as "not granted", so callers (the settings screen) never crash. */
    override suspend fun hasPermissions(): Boolean {
        if (!isAvailable()) return false
        return try {
            client.permissionController.getGrantedPermissions().containsAll(requiredPermissions)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Could not read Health Connect permissions", e)
            false
        }
    }

    /** Writing with the same client record id replaces the session if [version] is higher than the stored one. */
    override suspend fun upsertWorkout(workout: Workout, version: Long) = logFailure("write workout ${workout.id}") {
        checkAvailable()
        val record = workout.toExerciseSessionRecord(version, ZoneId.systemDefault().rules)
        client.insertRecords(listOf(record))
    }

    /** Health Connect ignores client record ids that do not exist. */
    override suspend fun deleteWorkout(workoutId: Long) = logFailure("delete workout $workoutId") {
        checkAvailable()
        client.deleteRecords(
            recordType = ExerciseSessionRecord::class,
            recordIdsList = emptyList(),
            clientRecordIdsList = listOf(healthConnectClientRecordId(workoutId)),
        )
    }

    private fun isAvailable() = availability() == HealthConnectAvailability.AVAILABLE

    private fun checkAvailable() = check(isAvailable()) { "Health Connect is not available" }

    /** Runs [block]; a failure is logged as "Could not [action]" and rethrown. */
    private suspend fun logFailure(action: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Could not $action in Health Connect", e)
            throw e
        }
    }

    private companion object {
        const val TAG = "HealthConnectGateway"
    }
}
