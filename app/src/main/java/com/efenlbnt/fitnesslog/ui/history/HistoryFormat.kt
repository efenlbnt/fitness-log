package com.efenlbnt.fitnesslog.ui.history

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import java.text.NumberFormat
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAccessor
import java.util.Locale
import kotlin.math.roundToLong

private const val MINUTES_PER_HOUR = 60

@Composable
@ReadOnlyComposable
internal fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** Volume rounded to whole kg with the digit grouping of [locale]: "4,250" (en), "4.250" (tr). */
internal fun formatVolume(kg: Double, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale).format(kg.roundToLong())

/** "4,250 kg". */
@Composable
@ReadOnlyComposable
internal fun volumeText(kg: Double): String = stringResource(R.string.history_volume, formatVolume(kg, currentLocale()))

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

/**
 * Formats [temporal] with the locale's best pattern for the ICU [skeleton], e.g. "yMMMM" → "December 2026" /
 * "Aralık 2026", "EEEMMMd" → "Fri, Dec 4" / "4 Ara Cum". The first letter is capitalized.
 */
internal fun formatSkeleton(temporal: TemporalAccessor, skeleton: String, locale: Locale): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        .format(temporal)
        .replaceFirstChar { it.titlecase(locale) }

/** "Friday, December 4, 2026" / "4 Aralık 2026 Cuma". */
internal fun formatFullDate(temporal: TemporalAccessor, locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(temporal)

/** "6:05 PM" / "18:05". */
internal fun formatTime(temporal: TemporalAccessor, locale: Locale): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(temporal)
