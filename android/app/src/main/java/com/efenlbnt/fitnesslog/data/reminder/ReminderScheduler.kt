package com.efenlbnt.fitnesslog.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import javax.inject.Inject

/** Keeps a single [ReminderWorker] run planned for the next reminder (see [nextReminderAt]). */
interface ReminderScheduler {

    /** Plans the next reminder after now, replacing a planned or running one; cancels it if there is none. */
    fun reschedule(reminder: ReminderSettings)

    /** Like [reschedule], but keeps a reminder that is already planned or running. */
    fun ensureScheduled(reminder: ReminderSettings)
}

class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) : ReminderScheduler {

    override fun reschedule(reminder: ReminderSettings) = enqueue(reminder, ExistingWorkPolicy.REPLACE)

    override fun ensureScheduled(reminder: ReminderSettings) = enqueue(reminder, ExistingWorkPolicy.KEEP)

    private fun enqueue(reminder: ReminderSettings, policy: ExistingWorkPolicy) {
        val now = clock.instant()
        val next = nextReminderAt(now, ZoneId.systemDefault(), reminder)
        // Not in the constructor: WorkManager is initialized on demand from the application's configuration.
        val workManager = WorkManager.getInstance(context)
        if (next == null) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(now, next.toInstant()))
            .setInputData(workDataOf(ReminderWorker.KEY_DATE to next.toLocalDate().toString()))
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, policy, request)
    }

    private companion object {
        const val WORK_NAME = "workout_reminder"
    }
}
