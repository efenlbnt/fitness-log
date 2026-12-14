package com.efenlbnt.fitnesslog.data.reminder

import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The first reminder of [reminder] strictly after [now]: the earliest selected day at [ReminderSettings.time] in
 * [zone], or `null` if the reminder is off or has no days.
 *
 * Daylight saving: a time skipped by a gap is moved forward by the gap's length (02:30 becomes 03:30); a time that
 * occurs twice in an overlap uses the first occurrence.
 */
fun nextReminderAt(now: Instant, zone: ZoneId, reminder: ReminderSettings): ZonedDateTime? {
    if (!reminder.enabled || reminder.days.isEmpty()) return null
    val today = now.atZone(zone).toLocalDate()
    // Today's time may have passed, so the same weekday a week later (offset 7) is the last candidate.
    return (0L..DAYS_PER_WEEK)
        .map { today.plusDays(it) }
        .filter { it.dayOfWeek in reminder.days }
        .map { ZonedDateTime.of(it, reminder.time, zone) }
        .first { it.toInstant().isAfter(now) }
}

private const val DAYS_PER_WEEK = 7L
