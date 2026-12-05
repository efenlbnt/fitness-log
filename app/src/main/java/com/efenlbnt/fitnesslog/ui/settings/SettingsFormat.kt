package com.efenlbnt.fitnesslog.ui.settings

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

/** Choices offered for the default rest, in seconds; `0` turns the rest timer off. */
internal val DEFAULT_REST_OPTIONS_SEC = listOf(0, 30, 45, 60, 90, 120, 150, 180, 240, 300)

private const val SECONDS_PER_MINUTE = 60

/** "Off", "45 s", "2 min", "1 min 30 s". */
@Composable
@ReadOnlyComposable
internal fun restDurationText(seconds: Int): String {
    val minutes = seconds / SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    return when {
        seconds <= 0 -> stringResource(R.string.settings_rest_off)
        minutes == 0 -> stringResource(R.string.settings_rest_seconds, rest)
        rest == 0 -> stringResource(R.string.settings_rest_minutes, minutes)
        else -> stringResource(R.string.settings_rest_minutes_seconds, minutes, rest)
    }
}

@Composable
@ReadOnlyComposable
internal fun themeModeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    },
)

/** Languages are named in their own language, so they can be found whatever the current one is. */
@Composable
@ReadOnlyComposable
internal fun appLanguageLabel(language: AppLanguage): String = stringResource(
    when (language) {
        AppLanguage.SYSTEM -> R.string.settings_language_system
        AppLanguage.TURKISH -> R.string.settings_language_turkish
        AppLanguage.ENGLISH -> R.string.settings_language_english
    },
)

@Composable
@ReadOnlyComposable
internal fun weightUnitLabel(unit: WeightUnit): String = stringResource(
    when (unit) {
        WeightUnit.KG -> R.string.weight_unit_kg
        WeightUnit.LB -> R.string.weight_unit_lb
    },
)

/** The seven days starting with the first day of the week of [locale]. */
internal fun daysOfWeek(locale: Locale): List<DayOfWeek> {
    val first = WeekFields.of(locale).firstDayOfWeek
    return List(DayOfWeek.entries.size) { first.plus(it.toLong()) }
}

/** "18:00" or "6:00 PM", as the clock is set on the device for [locale]. */
internal fun formatReminderTime(time: LocalTime, locale: Locale, is24Hour: Boolean): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm"), locale)
        .format(time)
