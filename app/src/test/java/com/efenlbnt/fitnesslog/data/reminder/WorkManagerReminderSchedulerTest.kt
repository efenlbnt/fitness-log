package com.efenlbnt.fitnesslog.data.reminder

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * [WorkManagerReminderScheduler] on WorkManager's test implementation. Now is Monday 10:00 local time, so a Monday
 * 18:00 reminder is 8 hours away.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class WorkManagerReminderSchedulerTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val clock = Clock.fixed(
        MONDAY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(),
        ZoneId.systemDefault(),
    )
    private val scheduler = WorkManagerReminderScheduler(context, clock)

    private val mondayEvening =
        ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY), time = LocalTime.of(18, 0))

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
    }

    @Test
    fun reschedule_plansOneRunDelayedUntilTheNextReminder() {
        scheduler.reschedule(mondayEvening)

        val planned = plannedWork().single()
        assertEquals(WorkInfo.State.ENQUEUED, planned.state)
        assertEquals(Duration.ofHours(8).toMillis(), planned.initialDelayMillis)
    }

    @Test
    fun reschedule_replacesThePlannedRun() {
        scheduler.reschedule(mondayEvening)
        val first = plannedWork().single().id

        scheduler.reschedule(mondayEvening.copy(time = LocalTime.of(19, 0)))

        val planned = plannedWork().single { it.state == WorkInfo.State.ENQUEUED }
        assertNotEquals(first, planned.id)
        assertEquals(Duration.ofHours(9).toMillis(), planned.initialDelayMillis)
    }

    @Test
    fun ensureScheduled_keepsThePlannedRun() {
        scheduler.reschedule(mondayEvening)
        val first = plannedWork().single()

        scheduler.ensureScheduled(mondayEvening.copy(time = LocalTime.of(19, 0)))

        assertEquals(listOf(first.id), plannedWork().map { it.id })
        assertEquals(first.initialDelayMillis, plannedWork().single().initialDelayMillis)
    }

    @Test
    fun ensureScheduled_withNothingPlanned_plansARun() {
        scheduler.ensureScheduled(mondayEvening)

        assertEquals(listOf(WorkInfo.State.ENQUEUED), plannedWork().map { it.state })
    }

    @Test
    fun reschedule_ofDisabledReminder_cancelsThePlannedRun() {
        scheduler.reschedule(mondayEvening)

        scheduler.reschedule(mondayEvening.copy(enabled = false))

        assertEquals(listOf(WorkInfo.State.CANCELLED), plannedWork().map { it.state })
    }

    @Test
    fun ensureScheduled_ofReminderWithoutDays_cancelsThePlannedRun() {
        scheduler.reschedule(mondayEvening)

        scheduler.ensureScheduled(mondayEvening.copy(days = emptySet()))

        assertEquals(listOf(WorkInfo.State.CANCELLED), plannedWork().map { it.state })
    }

    private fun plannedWork(): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork("workout_reminder").get()

    private companion object {
        /** A Monday outside daylight saving changes. */
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 7)
    }
}
