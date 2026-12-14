package com.efenlbnt.fitnesslog.data.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.usecase.HasWorkoutOnDateUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/**
 * Shows the workout reminder planned for [KEY_DATE] if that day is still today, no workout was started on it and the
 * reminder still applies to it, then plans the next one.
 */
// Two of the parameters are WorkManager's own (context, params); the rest are injected dependencies.
@Suppress("LongParameterList")
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val hasWorkoutOnDate: HasWorkoutOnDateUseCase,
    private val notifier: ReminderNotifier,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminder = settingsRepository.settings.first().reminder
        val zone = ZoneId.systemDefault()
        val today = clock.instant().atZone(zone).toLocalDate()
        // A run that is late past midnight (e.g. the device was off) shows nothing for the day it was planned for.
        val plannedForToday = inputData.getString(KEY_DATE)?.let(LocalDate::parse) == today
        val reminderApplies = plannedForToday && reminder.enabled && today.dayOfWeek in reminder.days
        if (reminderApplies && !hasWorkoutOnDate(today, zone)) notifier.show()
        // Last step: replacing the unique work also cancels this run, which has nothing left to do.
        scheduler.reschedule(reminder)
        return Result.success()
    }

    companion object {
        /** ISO local date ([LocalDate.toString]) the run is planned for. */
        const val KEY_DATE = "date"
    }
}
