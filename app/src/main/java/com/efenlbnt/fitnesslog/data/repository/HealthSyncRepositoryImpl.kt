package com.efenlbnt.fitnesslog.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.efenlbnt.fitnesslog.data.local.dao.HealthSyncQueueDao
import com.efenlbnt.fitnesslog.data.mapper.toDomain
import com.efenlbnt.fitnesslog.domain.model.PendingHealthSync
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The setting lives in the app's DataStore, the queue in Room (see [HealthSyncQueueDao]). */
class HealthSyncRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val queueDao: HealthSyncQueueDao,
    private val clock: Clock,
) : HealthSyncRepository {

    override val isEnabled: Flow<Boolean> = dataStore.data.map { it[ENABLED_KEY] ?: false }.distinctUntilChanged()

    /** Queues first, so the queue is complete by the time [isEnabled] turns `true`. */
    override suspend fun setEnabled(enabled: Boolean) {
        if (enabled) queueDao.enqueueAllFinished(clock.millis())
        dataStore.edit { it[ENABLED_KEY] = enabled }
    }

    override val pending: Flow<List<PendingHealthSync>> =
        queueDao.observe().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override suspend fun markSynced(entry: PendingHealthSync) = queueDao.deleteIfVersion(entry.workoutId, entry.version)

    private companion object {
        val ENABLED_KEY = booleanPreferencesKey("health_connect_sync_enabled")
    }
}
