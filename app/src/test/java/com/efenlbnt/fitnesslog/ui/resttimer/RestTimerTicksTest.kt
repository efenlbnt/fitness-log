package com.efenlbnt.fitnesslog.ui.resttimer

import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestTimerTicksTest {

    private val endsAt = Instant.ofEpochSecond(1_090)
    private val timer = RestTimerState(endsAt = endsAt, totalSec = 90)

    @Test
    fun finishAction_isNullWhileRunning() {
        assertNull(timer.finishAction(endsAt.minusMillis(1), hasShownCountdown = true))
        assertNull(timer.finishAction(endsAt.minusSeconds(60), hasShownCountdown = false))
    }

    @Test
    fun finishAction_vibratesOnlyIfTheCountdownWasShown() {
        assertEquals(
            RestTimerFinishAction.VIBRATE_AND_DISMISS,
            timer.finishAction(endsAt, hasShownCountdown = true),
        )
        assertEquals(
            RestTimerFinishAction.DISMISS,
            timer.finishAction(endsAt.plusSeconds(30), hasShownCountdown = false),
        )
    }

    @Test
    fun millisUntilNextTick_waitsUntilTheShownSecondChanges() {
        assertEquals(1_000L, timer.millisUntilNextTick(endsAt.minusSeconds(90)))
        assertEquals(400L, timer.millisUntilNextTick(endsAt.minusMillis(89_400)))
        assertEquals(1L, timer.millisUntilNextTick(endsAt.minusMillis(1)))
    }

    @Test
    fun formatRemaining_usesMinutesAndTwoDigitSeconds() {
        assertEquals("0:00", formatRemaining(0))
        assertEquals("0:05", formatRemaining(5))
        assertEquals("1:30", formatRemaining(90))
        assertEquals("10:00", formatRemaining(600))
    }

    @Test
    fun restProgress_isTheRemainingShare_clampedAndSafeForZeroTotal() {
        assertEquals(0.5f, restProgress(remainingSec = 45, totalSec = 90), 0f)
        assertEquals(1f, restProgress(remainingSec = 120, totalSec = 90), 0f)
        assertEquals(0f, restProgress(remainingSec = 0, totalSec = 0), 0f)
    }
}
