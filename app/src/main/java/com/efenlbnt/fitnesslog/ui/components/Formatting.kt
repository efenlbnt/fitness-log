package com.efenlbnt.fitnesslog.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.RecordType
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale
import kotlin.math.roundToLong

/*
 * Display formatting shared by the screens. Weights are stored in kg; these only format them. Editable fields use
 * their own ungrouped format (see `ui/workout/SetInputFormat.kt`).
 */

private const val WEIGHT_FRACTION_DIGITS = 2
private const val ESTIMATED_FRACTION_DIGITS = 1

@Composable
@ReadOnlyComposable
internal fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** "4,250 kg" for an already formatted [number]. */
@Composable
@ReadOnlyComposable
internal fun kgText(number: String): String = stringResource(R.string.unit_kg, number)

/** Volume rounded to whole kg (half up) with the digit grouping of [locale]: "4,250" (en), "4.250" (tr). */
internal fun formatVolume(kg: Double, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale).format(kg.roundToLong())

/** A lifted weight with at most 2 decimals (half up) and grouping: "1,101.25" (en), "1.101,25" (tr), "80". */
internal fun formatWeightKg(kg: Double, locale: Locale): String = formatDecimal(kg, WEIGHT_FRACTION_DIGITS, locale)

/** An estimate such as the e1RM with at most 1 decimal (half up) and grouping: "107.7" (en), "107,7" (tr). */
internal fun formatEstimatedKg(kg: Double, locale: Locale): String =
    formatDecimal(kg, ESTIMATED_FRACTION_DIGITS, locale)

/** A record value in the format of its [type]: weight, estimate or volume. */
internal fun formatRecordValue(type: RecordType, kg: Double, locale: Locale): String = when (type) {
    RecordType.HEAVIEST_WEIGHT -> formatWeightKg(kg, locale)
    RecordType.ESTIMATED_ONE_REP_MAX -> formatEstimatedKg(kg, locale)
    RecordType.WORKOUT_VOLUME -> formatVolume(kg, locale)
}

/**
 * Formats [temporal] with the locale's best pattern for the ICU [skeleton], e.g. "yMMMM" → "December 2026" /
 * "Aralık 2026", "EEEMMMd" → "Fri, Dec 4" / "4 Ara Cum". The first letter is capitalized.
 */
internal fun formatSkeleton(temporal: TemporalAccessor, skeleton: String, locale: Locale): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        .format(temporal)
        .replaceFirstChar { it.titlecase(locale) }

private fun formatDecimal(value: Double, maxFractionDigits: Int, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = maxFractionDigits
        roundingMode = RoundingMode.HALF_UP
    }.format(value)
