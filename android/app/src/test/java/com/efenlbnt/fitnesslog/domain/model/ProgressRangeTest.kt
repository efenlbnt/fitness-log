package com.efenlbnt.fitnesslog.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressRangeTest {

    @Test
    fun startDate_goesBackOneMonthThreeMonthsOrOneYear() {
        val today = LocalDate.of(2026, 12, 4)

        assertEquals(LocalDate.of(2026, 11, 4), ProgressRange.MONTH.startDate(today))
        assertEquals(LocalDate.of(2026, 9, 4), ProgressRange.THREE_MONTHS.startDate(today))
        assertEquals(LocalDate.of(2025, 12, 4), ProgressRange.YEAR.startDate(today))
    }

    @Test
    fun startDate_onADayTheEarlierMonthDoesNotHave_isThatMonthsLastDay() {
        assertEquals(LocalDate.of(2026, 2, 28), ProgressRange.MONTH.startDate(LocalDate.of(2026, 3, 31)))
        assertEquals(LocalDate.of(2028, 2, 29), ProgressRange.MONTH.startDate(LocalDate.of(2028, 3, 31)))
        assertEquals(LocalDate.of(2026, 4, 30), ProgressRange.THREE_MONTHS.startDate(LocalDate.of(2026, 7, 31)))
        assertEquals(LocalDate.of(2027, 2, 28), ProgressRange.YEAR.startDate(LocalDate.of(2028, 2, 29)))
    }

    @Test
    fun startDate_acrossTheYearBoundary() {
        assertEquals(LocalDate.of(2025, 12, 15), ProgressRange.MONTH.startDate(LocalDate.of(2026, 1, 15)))
        assertEquals(LocalDate.of(2025, 11, 28), ProgressRange.THREE_MONTHS.startDate(LocalDate.of(2026, 2, 28)))
    }

    @Test
    fun startDate_ofAll_isNull() {
        assertNull(ProgressRange.ALL.startDate(LocalDate.of(2026, 12, 4)))
    }
}
