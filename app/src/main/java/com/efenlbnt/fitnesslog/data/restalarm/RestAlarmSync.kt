package com.efenlbnt.fitnesslog.data.restalarm

import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import java.time.Clock
import javax.inject.Inject

/** Keeps the rest alarm in step with [RestTimer.state]. */
class RestAlarmSync @Inject constructor(
    private val restTimer: RestTimer,
    private val scheduler: RestAlarmScheduler,
    private val clock: Clock,
) {
    /**
     * Until cancelled: a running timer sets the alarm to its end (again after every adjustment); no timer or a
     * finished one cancels it.
     */
    suspend fun run() {
        restTimer.state.collect { timer ->
            if (timer != null && !timer.isFinished(clock.instant())) {
                scheduler.schedule(timer.endsAt)
            } else {
                scheduler.cancel()
            }
        }
    }
}
