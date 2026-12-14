package com.efenlbnt.fitnesslog.data.reminder

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.usecase.HasWorkoutOnDateUseCase
import com.efenlbnt.fitnesslog.fake.FakeReminderNotifier
import com.efenlbnt.fitnesslog.fake.FakeReminderScheduler
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * [ReminderWorker]'s decisions with fakes. The worker reads the system zone, so the tests pin it to Istanbul;
 * "today" is Monday 2026-12-07.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ReminderWorkerTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 12, 7)
    private val monday = ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY), time = LocalTime.of(18, 0))

    private val clock = MutableClock(at("2026-12-07T18:00"))
    private val notifier = FakeReminderNotifier()
    private val scheduler = FakeReminderScheduler()
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var originalZone: TimeZone

    @Before
    fun pinZone() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(istanbul))
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(originalZone)
    }

    private fun at(local: String): Instant = LocalDateTime.parse(local).atZone(istanbul).toInstant()

    /** Runs the worker planned for [plannedDate] (`null`: no input) and returns its result. */
    private suspend fun run(
        plannedDate: LocalDate? = today,
        reminder: ReminderSettings = monday,
        workouts: List<Workout> = emptyList(),
    ): ListenableWorker.Result {
        val settings = FakeSettingsRepository(UserSettings(reminder = reminder))
        val hasWorkoutOnDate = HasWorkoutOnDateUseCase(FakeWorkoutRepository(workouts = workouts))
        val factory = object : WorkerFactory() {
            override fun createWorker(
                appContext: Context,
                workerClassName: String,
                workerParameters: WorkerParameters,
            ) = ReminderWorker(appContext, workerParameters, settings, hasWorkoutOnDate, notifier, scheduler, clock)
        }
        val builder = TestListenableWorkerBuilder<ReminderWorker>(context).setWorkerFactory(factory)
        if (plannedDate != null) builder.setInputData(workDataOf(ReminderWorker.KEY_DATE to plannedDate.toString()))
        return builder.build().doWork()
    }

    private fun assertPlannedNext(reminder: ReminderSettings = monday) {
        assertEquals(listOf("reschedule($reminder)"), scheduler.calls)
    }

    @Test
    fun selectedDayWithoutWorkout_showsTheReminder_andPlansTheNextOne() = runTest {
        val result = run()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(1, notifier.shown)
        assertPlannedNext()
    }

    @Test
    fun finishedWorkoutThatDay_skipsTheReminder() = runTest {
        val workout = Workout(id = 1, startedAt = at("2026-12-07T08:00"), finishedAt = at("2026-12-07T09:00"))

        val result = run(workouts = listOf(workout))

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(0, notifier.shown)
        assertPlannedNext()
    }

    @Test
    fun activeWorkoutStartedThatDay_skipsTheReminder() = runTest {
        run(workouts = listOf(Workout(id = 1, startedAt = at("2026-12-07T17:45"))))

        assertEquals(0, notifier.shown)
        assertPlannedNext()
    }

    @Test
    fun workoutOnAnotherDay_doesNotSkipTheReminder() = runTest {
        val yesterday = Workout(id = 1, startedAt = at("2026-12-06T10:00"), finishedAt = at("2026-12-06T11:00"))

        run(workouts = listOf(yesterday))

        assertEquals(1, notifier.shown)
    }

    @Test
    fun reminderTurnedOff_showsNothing_andThePlanIsUpdated() = runTest {
        val off = monday.copy(enabled = false)

        val result = run(reminder = off)

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(0, notifier.shown)
        assertPlannedNext(off)
    }

    @Test
    fun dayNoLongerSelected_showsNothing_andThePlanIsUpdated() = runTest {
        val otherDays = monday.copy(days = setOf(DayOfWeek.TUESDAY))

        run(reminder = otherDays)

        assertEquals(0, notifier.shown)
        assertPlannedNext(otherDays)
    }

    @Test
    fun noDaysSelected_showsNothing() = runTest {
        val noDays = monday.copy(days = emptySet())

        run(reminder = noDays)

        assertEquals(0, notifier.shown)
        assertPlannedNext(noDays)
    }

    @Test
    fun lateRunAfterMidnight_skipsThePlannedDay_evenIfTodayIsSelected() = runTest {
        // Planned for Sunday 18:00, but the device was off; it runs on Monday, which is a reminder day too.
        clock.instant = at("2026-12-07T00:30")
        val sundayAndMonday = monday.copy(days = setOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY))

        val result = run(plannedDate = today.minusDays(1), reminder = sundayAndMonday)

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(0, notifier.shown)
        assertPlannedNext(sundayAndMonday)
    }

    @Test
    fun lateRunOnTheSameDay_stillShowsTheReminder() = runTest {
        clock.instant = at("2026-12-07T23:59")

        run()

        assertEquals(1, notifier.shown)
    }

    @Test
    fun missingPlannedDate_showsNothing_butPlansTheNextOne() = runTest {
        val result = run(plannedDate = null)

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(0, notifier.shown)
        assertPlannedNext()
    }
}
