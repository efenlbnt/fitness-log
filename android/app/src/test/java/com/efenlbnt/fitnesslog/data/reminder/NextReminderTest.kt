package com.efenlbnt.fitnesslog.data.reminder

import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextReminderTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")
    private val berlin = ZoneId.of("Europe/Berlin")

    private fun reminder(vararg days: DayOfWeek, time: LocalTime = LocalTime.of(18, 0)) =
        ReminderSettings(enabled = true, days = days.toSet(), time = time)

    /** [local] in [zone] as an instant; 2026-12-07 is a Monday. */
    private fun at(local: String, zone: ZoneId = istanbul) = LocalDateTime.parse(local).atZone(zone).toInstant()

    private fun zoned(local: String, zone: ZoneId = istanbul) = LocalDateTime.parse(local).atZone(zone)

    @Test
    fun disabled_isNull() {
        val settings = reminder(MONDAY).copy(enabled = false)

        assertNull(nextReminderAt(at("2026-12-07T10:00"), istanbul, settings))
    }

    @Test
    fun noDays_isNull() {
        assertNull(nextReminderAt(at("2026-12-07T10:00"), istanbul, reminder()))
    }

    @Test
    fun selectedToday_beforeTime_isToday() {
        val next = nextReminderAt(at("2026-12-07T10:00"), istanbul, reminder(MONDAY))

        assertEquals(zoned("2026-12-07T18:00"), next)
    }

    @Test
    fun selectedToday_atTime_isNextWeek() {
        val next = nextReminderAt(at("2026-12-07T18:00"), istanbul, reminder(MONDAY))

        assertEquals(zoned("2026-12-14T18:00"), next)
    }

    @Test
    fun selectedToday_afterTime_isNextWeek() {
        val next = nextReminderAt(at("2026-12-07T18:00:01"), istanbul, reminder(MONDAY))

        assertEquals(zoned("2026-12-14T18:00"), next)
    }

    @Test
    fun severalDays_isNearestSelectedDay() {
        val next = nextReminderAt(at("2026-12-07T19:00"), istanbul, reminder(MONDAY, WEDNESDAY, FRIDAY))

        assertEquals(zoned("2026-12-09T18:00"), next)
    }

    @Test
    fun wrapsAroundTheWeek() {
        val next = nextReminderAt(at("2026-12-12T09:00"), istanbul, reminder(MONDAY, WEDNESDAY))

        assertEquals(zoned("2026-12-14T18:00"), next)
    }

    @Test
    fun dayAndTimeAreInTheGivenZone() {
        // 22:30 on Sunday in UTC is already 01:30 on Monday in Istanbul (UTC+3).
        val now = at("2026-12-06T22:30", ZoneOffset.UTC)

        val next = nextReminderAt(now, istanbul, reminder(MONDAY, SUNDAY, time = LocalTime.of(7, 0)))

        assertEquals(zoned("2026-12-07T07:00"), next)
    }

    @Test
    fun daylightSavingGap_movesForward() {
        // Berlin skips 02:00–03:00 on Sunday 2026-03-29.
        val next = nextReminderAt(at("2026-03-28T12:00", berlin), berlin, reminder(SUNDAY, time = LocalTime.of(2, 30)))

        assertEquals(ZonedDateTime.of(LocalDateTime.parse("2026-03-29T03:30"), berlin), next)
        assertEquals(ZoneOffset.ofHours(2), next!!.offset)
    }

    @Test
    fun daylightSavingOverlap_usesFirstOccurrence() {
        // Berlin repeats 02:00–03:00 on Sunday 2026-10-25 (+02:00, then +01:00).
        val next = nextReminderAt(at("2026-10-24T12:00", berlin), berlin, reminder(SUNDAY, time = LocalTime.of(2, 30)))

        assertEquals(LocalDateTime.parse("2026-10-25T02:30"), next!!.toLocalDateTime())
        assertEquals(ZoneOffset.ofHours(2), next.offset)
    }

    @Test
    fun keepsLocalTimeAcrossDaylightSavingChange() {
        // Planned on Saturday before the switch to summer time; the reminder stays at 18:00 local time.
        val next = nextReminderAt(at("2026-03-28T19:00", berlin), berlin, reminder(MONDAY))

        assertEquals(ZonedDateTime.of(LocalDateTime.parse("2026-03-30T18:00"), berlin), next)
    }
}
