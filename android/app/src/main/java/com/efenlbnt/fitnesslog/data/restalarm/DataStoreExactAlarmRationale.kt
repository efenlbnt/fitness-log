package com.efenlbnt.fitnesslog.data.restalarm

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.efenlbnt.fitnesslog.domain.repository.ExactAlarmRationale
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import javax.inject.Inject
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first

/** [ExactAlarmRationale] that keeps the "shown" flag in DataStore. */
class DataStoreExactAlarmRationale @Inject constructor(
    private val restTimer: RestTimer,
    private val scheduler: RestAlarmScheduler,
    private val dataStore: DataStore<Preferences>,
) : ExactAlarmRationale {

    override suspend fun awaitFirstNeed() {
        restTimer.state.first { it != null && !scheduler.canScheduleExactAlarms }
        if (dataStore.data.first()[SHOWN_KEY] == true) awaitCancellation()
    }

    override suspend fun markShown() {
        dataStore.edit { it[SHOWN_KEY] = true }
    }

    private companion object {
        val SHOWN_KEY = booleanPreferencesKey("exact_alarm_rationale_shown")
    }
}
