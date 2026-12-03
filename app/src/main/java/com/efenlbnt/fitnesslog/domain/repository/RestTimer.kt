package com.efenlbnt.fitnesslog.domain.repository

import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import kotlinx.coroutines.flow.StateFlow

/**
 * App-wide, in-memory rest timer (lost if the process dies). There is at most one timer at a time.
 *
 * Nothing runs in the background: when [RestTimerState.endsAt] passes, [state] keeps the finished timer
 * until someone calls [skip]. The rest timer banner does that once it has shown the end (vibration), and also
 * when it finds an already finished timer (e.g. coming back from the background).
 */
interface RestTimer {

    /** The current timer, or `null` if none. */
    val state: StateFlow<RestTimerState?>

    /** Starts a new [durationSec] (> 0) timer from now, replacing any current one. */
    fun start(durationSec: Int)

    /**
     * Moves the end of a running timer by [deltaSec] (negative to shorten), never to before now.
     * Ignored if there is no timer or it has already finished.
     */
    fun adjust(deltaSec: Int)

    /** Removes the current timer (skipped by the user or acknowledged after finishing). */
    fun skip()
}
