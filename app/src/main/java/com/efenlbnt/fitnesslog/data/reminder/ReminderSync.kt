package com.efenlbnt.fitnesslog.data.reminder

import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.withIndex

/** Keeps the planned reminder in step with the reminder settings. */
class ReminderSync @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler,
) {
    /**
     * Until cancelled. On start, makes sure the reminder is planned (or cancelled) but keeps an already planned or
     * running one: the process may have been started just to run [ReminderWorker], which replacing it would cancel.
     * Every later change of the reminder settings plans it again.
     */
    suspend fun run() {
        settingsRepository.settings
            .map { it.reminder }
            .distinctUntilChanged()
            .withIndex()
            .collect { (index, reminder) ->
                if (index == 0) scheduler.ensureScheduled(reminder) else scheduler.reschedule(reminder)
            }
    }
}
