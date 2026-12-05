package com.efenlbnt.fitnesslog.data.reminder

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.di.TimeModule
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.testutil.GrantPermissionsRule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * [ReminderWorker] created by [HiltWorkerFactory] with the app's real bindings (in-memory database), except for a
 * fixed [Clock] so "today" cannot change during a test (e.g. around midnight).
 */
@HiltAndroidTest
@UninstallModules(TimeModule::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class ReminderWorkerHiltTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val permissions = GrantPermissionsRule(Manifest.permission.POST_NOTIFICATIONS)

    @BindValue
    @JvmField
    val clock: Clock = Clock.fixed(TODAY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneOffset.UTC)

    /** The other binding of the uninstalled [TimeModule]. */
    @BindValue
    @JvmField
    val restTimer: RestTimer = RestTimerImpl(clock)

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Before
    fun setUp() {
        hiltRule.inject()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(workerFactory).build(),
        )
    }

    private fun worker(date: LocalDate) = TestListenableWorkerBuilder<ReminderWorker>(context)
        .setWorkerFactory(workerFactory)
        .setInputData(workDataOf(ReminderWorker.KEY_DATE to date.toString()))
        .build()

    @Test
    fun hiltWorkerFactory_createsTheWorker() {
        // Without Hilt, WorkManager's reflective fallback could not call the @AssistedInject constructor.
        assertTrue(worker(TODAY) is ReminderWorker)
    }

    @Test
    fun dayWithoutWorkout_showsReminder_andPlansTheNextOne() = runTest {
        settingsRepository.setReminder(
            ReminderSettings(enabled = true, days = DayOfWeek.entries.toSet(), time = LocalTime.of(18, 0)),
        )

        val result = worker(TODAY).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(1, notifications().size)
        assertEquals(listOf(WorkInfo.State.ENQUEUED), plannedStates())
    }

    @Test
    fun lateRunForYesterday_showsNothing_butPlansTheNextOne() = runTest {
        settingsRepository.setReminder(
            ReminderSettings(enabled = true, days = DayOfWeek.entries.toSet(), time = LocalTime.of(18, 0)),
        )

        val result = worker(TODAY.minusDays(1)).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(0, notifications().size)
        assertEquals(listOf(WorkInfo.State.ENQUEUED), plannedStates())
    }

    private fun notifications() = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications

    private fun plannedStates() =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork("workout_reminder").get().map { it.state }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 7)
    }
}
