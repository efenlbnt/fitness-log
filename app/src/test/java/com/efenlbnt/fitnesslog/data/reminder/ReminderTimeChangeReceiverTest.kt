package com.efenlbnt.fitnesslog.data.reminder

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.fake.FakeReminderScheduler
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReminderTimeChangeReceiverTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun timeChange_replacesThePlannedReminderWithTheCurrentSettings() = runTest {
        val reminder = ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY), time = LocalTime.of(18, 0))
        val scheduler = FakeReminderScheduler()

        ReminderTimeChangeHandler(FakeSettingsRepository(UserSettings(reminder = reminder)), scheduler).onTimeChanged()

        assertEquals(listOf("reschedule($reminder)"), scheduler.calls)
    }

    @Test
    fun receiverIsRegisteredForTimeZoneAndClockChanges() {
        for (action in listOf(Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED)) {
            val receivers = context.packageManager
                .queryBroadcastReceivers(Intent(action).setPackage(context.packageName), 0)
                .map { it.activityInfo.name }

            assertEquals(action, listOf(ReminderTimeChangeReceiver::class.java.name), receivers)
        }
    }
}
