package com.efenlbnt.fitnesslog.domain.repository

import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import kotlinx.coroutines.flow.Flow

/**
 * The Health Connect sync setting and the queue of workouts to sync.
 *
 * Workouts are queued by the workout repository whenever they are finished, edited, deleted or restored, whether
 * or not sync is enabled, so changes made while sync is off reach Health Connect once it is on again.
 */
interface HealthSyncRepository {

    /** `false` by default. */
    val isEnabled: Flow<Boolean>

    /** Enabling also queues every finished workout, so all of them are (re)written to Health Connect. */
    suspend fun setEnabled(enabled: Boolean)

    /** Queued workouts, oldest first. */
    val pending: Flow<List<PendingHealthSync>>

    /** Removes [entry] from the queue, unless the workout was queued again since (its version changed). */
    suspend fun markSynced(entry: PendingHealthSync)
}
