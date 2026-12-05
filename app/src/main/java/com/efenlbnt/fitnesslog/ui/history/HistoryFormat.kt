package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatVolume
import com.efenlbnt.fitnesslog.ui.components.weightText
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAccessor
import java.util.Locale

private const val MINUTES_PER_HOUR = 60

/** "4,250 kg" or, in lb, "9,370 lb". */
@Composable
@ReadOnlyComposable
internal fun volumeText(kg: Double): String = weightText(formatVolume(kg, LocalWeightUnit.current, currentLocale()))

/** "1 h 5 min" or "45 min" (rounded down to whole minutes). */
@Composable
@ReadOnlyComposable
internal fun durationText(duration: Duration): String {
    val totalMinutes = duration.toMinutes().coerceAtLeast(0)
    val hours = totalMinutes / MINUTES_PER_HOUR
    val minutes = totalMinutes % MINUTES_PER_HOUR
    return if (hours > 0) {
        stringResource(R.string.history_duration_hours_minutes, hours, minutes)
    } else {
        stringResource(R.string.history_duration_minutes, minutes)
    }
}

/** "Friday, December 4, 2026" / "4 Aralık 2026 Cuma". */
internal fun formatFullDate(temporal: TemporalAccessor, locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(temporal)

/** "6:05 PM" / "18:05". */
internal fun formatTime(temporal: TemporalAccessor, locale: Locale): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(temporal)
