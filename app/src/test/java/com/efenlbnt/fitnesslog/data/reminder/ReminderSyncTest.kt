package com.efenlbnt.fitnesslog.data.reminder

import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.fake.FakeReminderScheduler
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderSyncTest {

    private val monday = ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY), time = LocalTime.of(18, 0))
    private val settings = FakeSettingsRepository(UserSettings(reminder = monday))
    private val scheduler = FakeReminderScheduler()

    private fun runSyncTest(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) {
        backgroundScope.launch { ReminderSync(settings, scheduler).run() }
        block()
    }

    @Test
    fun onStart_keepsAnAlreadyPlannedReminder() = runSyncTest {
        assertEquals(listOf("ensureScheduled($monday)"), scheduler.calls)
    }

    @Test
    fun reminderChanges_planAgain() = runSyncTest {
        val later = monday.copy(time = LocalTime.of(19, 30))
        val moreDays = later.copy(days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))

        settings.setReminder(later)
        settings.setReminder(moreDays)

        assertEquals(
            listOf("ensureScheduled($monday)", "reschedule($later)", "reschedule($moreDays)"),
            scheduler.calls,
        )
    }

    @Test
    fun otherSettingChanges_andTheSameReminderAgain_doNothing() = runSyncTest {
        settings.setWeightUnit(WeightUnit.LB)
        settings.setThemeMode(ThemeMode.DARK)
        settings.setDefaultRestSec(30)
        settings.setReminder(monday.copy())

        assertEquals(listOf("ensureScheduled($monday)"), scheduler.calls)
    }

    @Test
    fun turningTheReminderOff_reschedulesWithTheOffSettings() = runSyncTest {
        // ReminderScheduler.reschedule cancels the planned run when there is no next reminder.
        val off = monday.copy(enabled = false)

        settings.setReminder(off)

        assertEquals(listOf("ensureScheduled($monday)", "reschedule($off)"), scheduler.calls)
    }
}
