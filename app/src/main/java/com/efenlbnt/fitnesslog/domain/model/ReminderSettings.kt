package com.efenlbnt.fitnesslog.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Weekly workout reminder: a notification at [time] (local) on each of [days], skipped on days with a workout.
 *
 * @property enabled The reminder is only scheduled when this is `true` and [days] is not empty.
 */
data class ReminderSettings(
    val enabled: Boolean = false,
    val days: Set<DayOfWeek> = emptySet(),
    val time: LocalTime = DEFAULT_TIME,
) {
    companion object {
        val DEFAULT_TIME: LocalTime = LocalTime.of(18, 0)
    }
}
