package com.efenlbnt.fitnesslog.data.restalarm

import com.efenlbnt.fitnesslog.domain.repository.ForegroundReturns
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Keeps the rest alarm and the "rest is over" notification in step with [RestTimer.state]. */
class RestAlarmSync @Inject constructor(
    private val restTimer: RestTimer,
    private val scheduler: RestAlarmScheduler,
    private val notifier: RestOverNotifier,
    private val foregroundReturns: ForegroundReturns,
    private val clock: Clock,
) {
    /**
     * Until cancelled: a running timer sets the alarm to its end (again after every adjustment); no timer or a
     * finished one cancels it. A shown notification is removed when a timer starts, is adjusted or is skipped
     * (not when the app starts: the process may have been started by the alarm that shows it). The alarm is set
     * again when the app returns to the foreground, since the user may have allowed exact alarms meanwhile.
     */
    suspend fun run(): Unit = coroutineScope {
        launch { foregroundReturns.returns.collect { reschedule() } }
        var hadTimer = false
        restTimer.state.collect { timer ->
            val running = timer != null && !timer.isFinished(clock.instant())
            if (timer != null && running) scheduler.schedule(timer.endsAt) else scheduler.cancel()
            if (running || (timer == null && hadTimer)) notifier.cancel()
            hadTimer = timer != null
        }
    }

    /**
     * Sets the alarm again to the end of a running timer (e.g. after exact alarms were allowed, so it is no longer
     * inexact). Does nothing without a running timer: in a process started only for a broadcast the timer is lost
     * although the alarm may still be set.
     */
    fun reschedule() {
        val timer = restTimer.state.value ?: return
        if (!timer.isFinished(clock.instant())) scheduler.schedule(timer.endsAt)
    }
}
