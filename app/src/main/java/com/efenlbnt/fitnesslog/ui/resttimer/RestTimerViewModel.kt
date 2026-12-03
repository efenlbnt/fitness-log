package com.efenlbnt.fitnesslog.ui.resttimer

import androidx.lifecycle.ViewModel
import com.efenlbnt.fitnesslog.domain.model.REST_ADJUST_STEP_SEC
import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/**
 * Backs the app-wide rest timer banner. The timer itself is started by completing a set and stopped by finishing
 * or discarding the workout; this only exposes it and forwards the banner's buttons.
 *
 * The countdown ticks in the UI ([RestTimerHost]) from [now] and [RestTimerState.endsAt].
 */
@HiltViewModel
class RestTimerViewModel @Inject constructor(
    private val restTimer: RestTimer,
    private val clock: Clock,
) : ViewModel() {

    /** The current timer, or `null` when the banner is hidden. */
    val timer: StateFlow<RestTimerState?> = restTimer.state

    fun now(): Instant = clock.instant()

    fun onEvent(event: RestTimerUiEvent) {
        when (event) {
            RestTimerUiEvent.ShortenClicked -> restTimer.adjust(-REST_ADJUST_STEP_SEC)
            RestTimerUiEvent.ExtendClicked -> restTimer.adjust(REST_ADJUST_STEP_SEC)
            RestTimerUiEvent.SkipClicked, RestTimerUiEvent.Finished -> restTimer.skip()
        }
    }
}
