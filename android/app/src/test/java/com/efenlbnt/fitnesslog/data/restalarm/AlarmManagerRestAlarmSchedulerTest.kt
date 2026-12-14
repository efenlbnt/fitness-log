package com.efenlbnt.fitnesslog.data.restalarm

import android.app.AlarmManager
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

/** Runs on Robolectric's default SDK (31+), where exact alarms need the user's permission. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AlarmManagerRestAlarmSchedulerTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val at = Instant.ofEpochSecond(1_000)

    @Test
    fun schedule_withExactAlarmsAllowed_setsAnExactWakeUpAlarm() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val scheduler = AlarmManagerRestAlarmScheduler(context)

        scheduler.schedule(at)

        assertTrue(scheduler.canScheduleExactAlarms)
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
        assertEquals(at.toEpochMilli(), alarm.triggerAtMs)
        assertEquals(ShadowAlarmManager.WINDOW_EXACT, alarm.windowLengthMs)
        assertTrue(alarm.isAllowWhileIdle)
    }

    @Test
    fun schedule_withoutExactAlarmPermission_fallsBackToAnInexactAlarm() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val scheduler = AlarmManagerRestAlarmScheduler(context)

        scheduler.schedule(at)

        assertFalse(scheduler.canScheduleExactAlarms)
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
        assertEquals(at.toEpochMilli(), alarm.triggerAtMs)
        assertEquals(ShadowAlarmManager.WINDOW_HEURISTIC, alarm.windowLengthMs)
        assertTrue(alarm.isAllowWhileIdle)
    }

    @Test
    fun schedule_replacesTheEarlierAlarm_evenFromAnotherInstance() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        AlarmManagerRestAlarmScheduler(context).schedule(at)

        AlarmManagerRestAlarmScheduler(context).schedule(at.plusSeconds(30))

        assertEquals(listOf(at.plusSeconds(30).toEpochMilli()), alarms.scheduledAlarms.map { it.triggerAtMs })
    }

    @Test
    fun cancel_removesTheAlarm() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val scheduler = AlarmManagerRestAlarmScheduler(context)
        scheduler.schedule(at)

        scheduler.cancel()

        assertEquals(emptyList<ShadowAlarmManager.ScheduledAlarm>(), alarms.scheduledAlarms)
    }
}
