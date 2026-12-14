package com.efenlbnt.fitnesslog.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.efenlbnt.fitnesslog.di.ApplicationScope
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Plans the reminder again from the current settings. The planned run is a fixed delay, so after a time zone or
 * clock change it would fire at the wrong local time (and then skip that day as no longer planned for today).
 */
class ReminderTimeChangeHandler @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler,
) {
    suspend fun onTimeChanged() {
        scheduler.reschedule(settingsRepository.settings.first().reminder)
    }
}

/** Receives time zone and clock changes; both system broadcasts still reach manifest receivers (exempt). */
@AndroidEntryPoint
class ReminderTimeChangeReceiver : BroadcastReceiver() {

    @Inject
    lateinit var handler: ReminderTimeChangeHandler

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIMEZONE_CHANGED && intent.action != Intent.ACTION_TIME_CHANGED) return
        // Reading the settings is asynchronous; keeps the process alive until the reminder is planned again.
        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                handler.onTimeChanged()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
