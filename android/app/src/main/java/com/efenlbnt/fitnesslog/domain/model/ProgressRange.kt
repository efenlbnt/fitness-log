package com.efenlbnt.fitnesslog.domain.model

import java.time.LocalDate

private const val QUARTER_MONTHS = 3L

/** Time range of the e1RM chart: 1M / 3M / 1Y / All. */
enum class ProgressRange {
    MONTH,
    THREE_MONTHS,
    YEAR,
    ALL,
    ;

    /**
     * First day included when the range ends with [today], e.g. 2026-11-04 for [MONTH] on 2026-12-04; `null` for
     * [ALL].
     */
    fun startDate(today: LocalDate): LocalDate? = when (this) {
        MONTH -> today.minusMonths(1)
        THREE_MONTHS -> today.minusMonths(QUARTER_MONTHS)
        YEAR -> today.minusYears(1)
        ALL -> null
    }
}
