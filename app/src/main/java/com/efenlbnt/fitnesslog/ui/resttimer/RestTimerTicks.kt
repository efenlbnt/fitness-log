package com.efenlbnt.fitnesslog.ui.resttimer

import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import java.time.Duration
import java.time.Instant

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60

/** What the banner does with a finished timer. */
internal enum class RestTimerFinishAction {
    /** The banner watched the countdown reach zero: signal the end, then dismiss. */
    VIBRATE_AND_DISMISS,

    /** The timer was already over when the banner looked (e.g. back from the background): dismiss silently. */
    DISMISS,
}

/**
 * Decides what to do at [now]; `null` while the rest is still running.
 *
 * @param hasShownCountdown Whether the banner has already shown this timer running since it (re)started watching.
 */
internal fun RestTimerState.finishAction(now: Instant, hasShownCountdown: Boolean): RestTimerFinishAction? = when {
    !isFinished(now) -> null
    hasShownCountdown -> RestTimerFinishAction.VIBRATE_AND_DISMISS
    else -> RestTimerFinishAction.DISMISS
}

/** Delay until [RestTimerState.remainingSec] changes next, so the displayed seconds flip on time. */
internal fun RestTimerState.millisUntilNextTick(now: Instant): Long {
    val partialSecond = Duration.between(now, endsAt).toMillis() % MILLIS_PER_SECOND
    return if (partialSecond > 0) partialSecond else MILLIS_PER_SECOND
}

/** `m:ss`, e.g. `1:05`. */
internal fun formatRemaining(remainingSec: Int): String {
    val seconds = remainingSec % SECONDS_PER_MINUTE
    return "${remainingSec / SECONDS_PER_MINUTE}:${seconds.toString().padStart(2, '0')}"
}

/** Share of the rest still left, in `0..1`; `0` if [totalSec] is not positive. */
internal fun restProgress(remainingSec: Int, totalSec: Int): Float =
    if (totalSec > 0) (remainingSec.toFloat() / totalSec).coerceIn(0f, 1f) else 0f
