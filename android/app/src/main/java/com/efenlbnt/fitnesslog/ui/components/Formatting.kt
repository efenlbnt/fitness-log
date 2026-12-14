package com.efenlbnt.fitnesslog.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale
import kotlin.math.roundToLong

/*
 * Display formatting shared by the screens. Weights are stored in kg; these convert them to the unit they are shown
 * in ([LocalWeightUnit]) and format them. Editable fields use their own ungrouped format (see
 * `ui/workout/SetInputFormat.kt`).
 */

private const val WEIGHT_FRACTION_DIGITS = 2
private const val ESTIMATED_FRACTION_DIGITS = 1

@Composable
@ReadOnlyComposable
internal fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** Symbol of the [LocalWeightUnit]: "kg" or "lb". */
@Composable
@ReadOnlyComposable
internal fun weightUnitSymbol(): String = stringResource(
    when (LocalWeightUnit.current) {
        WeightUnit.KG -> R.string.weight_unit_kg
        WeightUnit.LB -> R.string.weight_unit_lb
    },
)

/** "4,250 kg" / "4,250 lb" for a [number] already converted to the [LocalWeightUnit] and formatted. */
@Composable
@ReadOnlyComposable
internal fun weightText(number: String): String = stringResource(R.string.weight_with_unit, number, weightUnitSymbol())

/** A whole number with the digit grouping of [locale], rounded half up: "4,250" (en), "4.250" (tr). */
internal fun formatWholeNumber(value: Double, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale).format(value.roundToLong())

/** Volume in [unit], rounded to a whole number (half up) with grouping: "4,250" (en), "4.250" (tr). */
internal fun formatVolume(kg: Double, unit: WeightUnit, locale: Locale): String =
    formatWholeNumber(unit.fromKg(kg), locale)

/** A lifted weight in [unit] with at most 2 decimals (half up) and grouping: "1,101.25" (en), "1.101,25" (tr). */
internal fun formatWeightKg(kg: Double, unit: WeightUnit, locale: Locale): String =
    formatDecimal(unit.fromKg(kg), WEIGHT_FRACTION_DIGITS, locale)

/** An estimate such as the e1RM in [unit] with at most 1 decimal (half up) and grouping: "107.7" (en). */
internal fun formatEstimatedKg(kg: Double, unit: WeightUnit, locale: Locale): String =
    formatDecimal(unit.fromKg(kg), ESTIMATED_FRACTION_DIGITS, locale)

/** A record value in [unit] in the format of its [type]: weight, estimate or volume. */
internal fun formatRecordValue(type: RecordType, kg: Double, unit: WeightUnit, locale: Locale): String =
    when (type) {
        RecordType.HEAVIEST_WEIGHT -> formatWeightKg(kg, unit, locale)
        RecordType.ESTIMATED_ONE_REP_MAX -> formatEstimatedKg(kg, unit, locale)
        RecordType.WORKOUT_VOLUME -> formatVolume(kg, unit, locale)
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
