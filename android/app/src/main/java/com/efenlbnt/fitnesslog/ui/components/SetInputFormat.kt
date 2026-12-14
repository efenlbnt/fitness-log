package com.efenlbnt.fitnesslog.ui.components

import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Digits with an optional "," or "." decimal separator and at most 2 decimals ("82", "82,5", "82.25", "82,"). */
private val WEIGHT_PATTERN = Regex("""[0-9]+([.,][0-9]{0,2})?""")
private val REPS_PATTERN = Regex("""[0-9]+""")

/** "90" (seconds) or "1:30" (minutes:seconds). */
private val SECONDS_PATTERN = Regex("""[0-9]+""")
private val MINUTES_SECONDS_PATTERN = Regex("""([0-9]+):([0-5][0-9])""")

private const val SECONDS_PER_MINUTE = 60

/** Unit and locale (decimal separator) the weight fields are written in. */
internal data class WeightInputFormat(val unit: WeightUnit, val locale: Locale)

/** Parses a weight typed in [unit] with either decimal separator into kg; `null` if it is not a valid weight. */
internal fun parseWeightKg(text: String, unit: WeightUnit): Double? {
    val trimmed = text.trim()
    if (!WEIGHT_PATTERN.matches(trimmed)) return null
    return trimmed.replace(',', '.').toDoubleOrNull()?.let(unit::toKg)
}

/** Parses a positive whole number of reps; `null` otherwise. */
internal fun parseReps(text: String): Int? {
    val trimmed = text.trim()
    if (!REPS_PATTERN.matches(trimmed)) return null
    return trimmed.toIntOrNull()?.takeIf { it > 0 }
}

/** Parses a positive duration given as seconds ("90") or minutes:seconds ("1:30"); `null` otherwise. */
internal fun parseDurationSec(text: String): Int? {
    val trimmed = text.trim()
    val seconds = if (SECONDS_PATTERN.matches(trimmed)) {
        trimmed.toIntOrNull()
    } else {
        MINUTES_SECONDS_PATTERN.matchEntire(trimmed)?.let { match ->
            val (minutes, secs) = match.destructured
            minutes.toIntOrNull()?.let { it * SECONDS_PER_MINUTE + secs.toInt() }
        }
    }
    return seconds?.takeIf { it > 0 }
}

/**
 * Weight in [unit], at most 2 decimals and without needless ones, with the decimal separator of [locale]: "80",
 * "82,5" (tr), "82.5" (en).
 */
internal fun formatWeight(kg: Double, unit: WeightUnit, locale: Locale): String =
    DecimalFormat("0.##", DecimalFormatSymbols.getInstance(locale)).format(unit.fromKg(kg))

/** [formatWeight] in [format]. */
internal fun formatWeight(kg: Double, format: WeightInputFormat): String = formatWeight(kg, format.unit, format.locale)

/** Duration as minutes:seconds, e.g. "1:30" or "0:45". */
internal fun formatDuration(seconds: Int): String =
    String.format(Locale.ROOT, "%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)
