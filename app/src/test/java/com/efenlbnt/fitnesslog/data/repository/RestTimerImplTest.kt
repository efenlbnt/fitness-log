package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestTimerImplTest {

    private val start = Instant.ofEpochSecond(1_000)
    private val clock = MutableClock(start)
    private val timer = RestTimerImpl(clock)

    @Test
    fun start_setsEndFromNow_andReplacesRunningTimer() {
        timer.start(90)
        clock.advanceBy(Duration.ofSeconds(30))
        timer.start(60)

        assertEquals(RestTimerState(endsAt = start.plusSeconds(90), totalSec = 60), timer.state.value)
    }

    @Test
    fun adjust_movesEndAndTotal_butNotBeforeNow() {
        timer.start(90)
        timer.adjust(15)
        assertEquals(RestTimerState(endsAt = start.plusSeconds(105), totalSec = 105), timer.state.value)

        clock.advanceBy(Duration.ofSeconds(100))
        timer.adjust(-15)
        val state = timer.state.value!!
        assertEquals(clock.instant(), state.endsAt)
        assertEquals(0, state.remainingSec(clock.instant()))
    }

    @Test
    fun adjust_isIgnoredWithoutTimerOrAfterItFinished() {
        timer.adjust(15)
        assertNull(timer.state.value)

        timer.start(90)
        clock.advanceBy(Duration.ofSeconds(90))
        timer.adjust(15)
        assertEquals(RestTimerState(endsAt = start.plusSeconds(90), totalSec = 90), timer.state.value)
    }

    @Test
    fun finishedTimer_staysUntilSkipped() {
        timer.start(90)
        clock.advanceBy(Duration.ofSeconds(120))
        assertEquals(true, timer.state.value?.isFinished(clock.instant()))

        timer.skip()
        assertNull(timer.state.value)
    }

    @Test
    fun remainingSec_roundsUp() {
        val state = RestTimerState(endsAt = start.plusSeconds(90), totalSec = 90)

        assertEquals(90, state.remainingSec(start))
        assertEquals(1, state.remainingSec(start.plusMillis(89_001)))
        assertEquals(0, state.remainingSec(start.plusSeconds(91)))
    }
}
