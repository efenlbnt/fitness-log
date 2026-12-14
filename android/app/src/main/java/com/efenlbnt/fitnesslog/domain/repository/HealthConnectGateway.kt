package com.efenlbnt.fitnesslog.domain.repository

import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.model.Workout

/** Writes workouts to Health Connect. Every workout maps to one exercise session keyed by the workout id. */
interface HealthConnectGateway {

    /** Health Connect permissions the app requests, as permission strings. */
    val requiredPermissions: Set<String>

    fun availability(): HealthConnectAvailability

    /** `true` if every permission in [requiredPermissions] is granted; `false` if Health Connect is not available. */
    suspend fun hasPermissions(): Boolean

    /**
     * Inserts or replaces the session of the finished [workout]. [version] must grow with every change of the
     * workout. Throws if the write fails.
     */
    suspend fun upsertWorkout(workout: Workout, version: Long)

    /** Deletes the session of the workout with [workoutId], if there is one. Throws if the delete fails. */
    suspend fun deleteWorkout(workoutId: Long)
}
