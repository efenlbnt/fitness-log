package com.efenlbnt.fitnesslog.ui.components

import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Digits with an optional "," or "." decimal separator and at most 2 decimals ("82", "82,5", "82.25", "82,"). */
private val WEIGHT_PATTERN = Regex("""[0-9]+([.,][0-9]{0,2})?""")
private val REPS_PATTERN = Regex("""[0-9]+""")

private const val DURATION_PART_MAX_DIGITS = 3
private const val SECONDS_PER_MINUTE = 60

/** Texts of the minutes and the seconds field of a duration. */
internal data class DurationParts(val minutes: String, val seconds: String)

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

/** Whether [text] can be in the minutes or the seconds field of a duration: at most 3 digits, or empty. */
internal fun isDurationPartText(text: CharSequence): Boolean =
    text.length <= DURATION_PART_MAX_DIGITS && text.all { it in '0'..'9' }

/**
 * Seconds of a duration typed as [minutes] and [seconds]: `minutes × 60 + seconds`, where an empty field counts as
 * 0 and the seconds may be above 59 ("90"). `null` if both fields are empty, the total is 0 or too large, or a text
 * has anything but digits. The length is not checked here ([isDurationPartText] limits typing), so a longer
 * duration stored earlier still parses when it is edited.
 */
internal fun parseDurationSec(minutes: String, seconds: String): Int? {
    val mins = durationPart(minutes)
    val secs = durationPart(seconds)
    val total = if (mins != null && secs != null) mins * SECONDS_PER_MINUTE + secs else 0
    return total.takeIf { it in 1..Int.MAX_VALUE }?.toInt()
}

private fun durationPart(text: String): Long? = when {
    text.isEmpty() -> 0
    text.all { it in '0'..'9' } -> text.toIntOrNull()?.toLong()
    else -> null
}

/**
 * [seconds] as the texts of the duration fields, with the seconds below 60: 90 is "1" and "30". The minutes are
 * empty below one minute (45 is "" and "45"); the seconds are always written (120 is "2" and "0").
 */
internal fun splitDuration(seconds: Int): DurationParts {
    val minutes = seconds / SECONDS_PER_MINUTE
    return DurationParts(
        minutes = if (minutes > 0) minutes.toString() else "",
        seconds = (seconds % SECONDS_PER_MINUTE).toString(),
    )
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
