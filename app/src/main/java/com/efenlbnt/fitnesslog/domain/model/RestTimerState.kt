package com.efenlbnt.fitnesslog.domain.model

import java.time.Duration
import java.time.Instant

/** Rest started after completing a set. Becomes configurable in settings later (step 09). */
const val DEFAULT_REST_SEC = 90

/** Step of the +/- buttons on the rest timer. */
const val REST_ADJUST_STEP_SEC = 15

/**
 * A running (or just finished) rest timer. The countdown is derived from [endsAt] and the current time by
 * the caller; nothing ticks inside the timer.
 *
 * @property endsAt When the rest is over.
 * @property totalSec Length of the rest including adjustments; meant for a progress indicator.
 */
data class RestTimerState(
    val endsAt: Instant,
    val totalSec: Int,
) {
    /** Whole seconds left, rounded up (so "1" is shown until the very end); 0 once finished. */
    fun remainingSec(now: Instant): Int {
        val remainingMillis = Duration.between(now, endsAt).toMillis().coerceAtLeast(0)
        return ((remainingMillis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt()
    }

    fun isFinished(now: Instant): Boolean = !now.isBefore(endsAt)

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
