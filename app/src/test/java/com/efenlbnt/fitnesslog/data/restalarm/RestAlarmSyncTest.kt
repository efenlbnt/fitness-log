package com.efenlbnt.fitnesslog.data.restalarm

import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RestAlarmSyncTest {

    private val start = Instant.ofEpochSecond(1_000)
    private val clock = MutableClock(start)
    private val timer = RestTimerImpl(clock)
    private val scheduler = FakeRestAlarmScheduler()
    private val sync = RestAlarmSync(timer, scheduler, clock)

    private fun runSyncTest(block: () -> Unit) = runTest(UnconfinedTestDispatcher()) {
        backgroundScope.launch { sync.run() }
        block()
    }

    @Test
    fun noTimer_cancelsAlarm() = runSyncTest {
        assertEquals(listOf("cancel"), scheduler.calls)
    }

    @Test
    fun startedTimer_setsAlarmToItsEnd() = runSyncTest {
        timer.start(90)

        assertEquals(start.plusSeconds(90), scheduler.alarmAt)
    }

    @Test
    fun adjustedTimer_movesAlarm() = runSyncTest {
        timer.start(90)
        clock.advanceBy(Duration.ofSeconds(10))
        timer.adjust(-15)

        assertEquals(start.plusSeconds(75), scheduler.alarmAt)
        assertEquals(
            listOf("cancel", "schedule(${start.plusSeconds(90)})", "schedule(${start.plusSeconds(75)})"),
            scheduler.calls,
        )
    }

    @Test
    fun skippedTimer_cancelsAlarm() = runSyncTest {
        timer.start(90)
        timer.skip()

        assertNull(scheduler.alarmAt)
        assertEquals("cancel", scheduler.calls.last())
    }

    @Test
    fun timerShortenedToNow_isFinished_andCancelsAlarmInsteadOfSettingIt() = runSyncTest {
        timer.start(90)
        clock.advanceBy(Duration.ofSeconds(80))
        timer.adjust(-15)

        assertNull(scheduler.alarmAt)
        assertEquals(listOf("cancel", "schedule(${start.plusSeconds(90)})", "cancel"), scheduler.calls)
    }

    @Test
    fun alreadyFinishedTimer_whenWatchingStarts_doesNotSetAlarm() = runTest(UnconfinedTestDispatcher()) {
        timer.start(90)
        clock.advanceBy(Duration.ofSeconds(90))

        backgroundScope.launch { sync.run() }

        assertEquals(listOf("cancel"), scheduler.calls)
    }
}
