package com.efenlbnt.fitnesslog.ui.resttimer

import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestTimerViewModelTest {

    private val start = Instant.ofEpochSecond(1_000)
    private val clock = MutableClock(start)
    private val restTimer = RestTimerImpl(clock)
    private val viewModel = RestTimerViewModel(restTimer, clock)

    @Test
    fun timer_mirrorsTheRestTimer() {
        assertNull(viewModel.timer.value)

        restTimer.start(90)

        assertEquals(RestTimerState(endsAt = start.plusSeconds(90), totalSec = 90), viewModel.timer.value)
    }

    @Test
    fun now_readsTheClock() {
        clock.advanceBy(Duration.ofSeconds(5))

        assertEquals(start.plusSeconds(5), viewModel.now())
    }

    @Test
    fun extendAndShorten_moveTheEndBy15Seconds() {
        restTimer.start(90)

        viewModel.onEvent(RestTimerUiEvent.ExtendClicked)
        assertEquals(RestTimerState(endsAt = start.plusSeconds(105), totalSec = 105), viewModel.timer.value)

        viewModel.onEvent(RestTimerUiEvent.ShortenClicked)
        viewModel.onEvent(RestTimerUiEvent.ShortenClicked)
        assertEquals(RestTimerState(endsAt = start.plusSeconds(75), totalSec = 75), viewModel.timer.value)
    }

    @Test
    fun skip_removesTheTimer() {
        restTimer.start(90)

        viewModel.onEvent(RestTimerUiEvent.SkipClicked)

        assertNull(viewModel.timer.value)
    }

    @Test
    fun finished_removesTheFinishedTimer() {
        restTimer.start(90)
        clock.advanceBy(Duration.ofSeconds(90))

        viewModel.onEvent(RestTimerUiEvent.Finished)

        assertNull(viewModel.timer.value)
    }
}
