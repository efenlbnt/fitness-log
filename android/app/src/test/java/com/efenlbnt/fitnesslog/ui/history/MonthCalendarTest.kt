package com.efenlbnt.fitnesslog.ui.history

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/** [monthWeeks] with the first day of the week the calendar takes from the locale (as `MonthCalendar` does). */
class MonthCalendarTest {

    private val turkishFirstDay = WeekFields.of(Locale.forLanguageTag("tr-TR")).firstDayOfWeek
    private val usFirstDay = WeekFields.of(Locale.US).firstDayOfWeek

    private val december2026 = YearMonth.of(2026, 12) // 1 December 2026 is a Tuesday.

    @Test
    fun firstDayOfWeek_isMondayForTurkish_andSundayForUsEnglish() {
        assertEquals(DayOfWeek.MONDAY, turkishFirstDay)
        assertEquals(DayOfWeek.SUNDAY, usFirstDay)
    }

    @Test
    fun mondayFirst_padsTheMonthToWholeWeeks() {
        val weeks = monthWeeks(december2026, turkishFirstDay)

        assertEquals(5, weeks.size)
        assertEquals(listOf(null) + (1..6).map { december2026.atDay(it) }, weeks.first())
        assertEquals((28..31).map { december2026.atDay(it) } + List(3) { null }, weeks.last())
        assertAllDaysInOrderInWeeksOfSeven(december2026, weeks)
    }

    @Test
    fun sundayFirst_padsTheMonthToWholeWeeks() {
        val weeks = monthWeeks(december2026, usFirstDay)

        assertEquals(5, weeks.size)
        assertEquals(List(2) { null } + (1..5).map { december2026.atDay(it) }, weeks.first())
        assertEquals((27..31).map { december2026.atDay(it) } + List(2) { null }, weeks.last())
        assertAllDaysInOrderInWeeksOfSeven(december2026, weeks)
    }

    @Test
    fun monthStartingOnTheFirstDayOfWeek_hasNoLeadingPadding() {
        val february2027 = YearMonth.of(2027, 2) // 1 February 2027 is a Monday, 28 days.

        val mondayFirst = monthWeeks(february2027, turkishFirstDay)
        assertEquals(4, mondayFirst.size)
        assertEquals(february2027.atDay(1), mondayFirst.first().first())
        assertEquals(february2027.atDay(28), mondayFirst.last().last())

        val sundayFirst = monthWeeks(february2027, usFirstDay)
        assertEquals(5, sundayFirst.size)
        assertEquals(listOf(null, february2027.atDay(1)), sundayFirst.first().take(2))
        assertAllDaysInOrderInWeeksOfSeven(february2027, sundayFirst)
    }

    private fun assertAllDaysInOrderInWeeksOfSeven(month: YearMonth, weeks: List<List<LocalDate?>>) {
        weeks.forEach { assertEquals(7, it.size) }
        assertEquals((1..month.lengthOfMonth()).map { month.atDay(it) }, weeks.flatten().filterNotNull())
    }
}
