package com.efenlbnt.fitnesslog.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Settings in the app's single DataStore (`DataStoreModule`). Encoding: enums by `name`, reminder days as
 * comma-separated [DayOfWeek] names (`"MONDAY,THURSDAY"`, empty string = no day), reminder time as minutes after
 * midnight. A missing, unreadable or out-of-range value reads as the [UserSettings] default.
 */
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<UserSettings> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toUserSettings() }
        .distinctUntilChanged()

    override suspend fun setWeightUnit(unit: WeightUnit) {
        dataStore.edit { it[WEIGHT_UNIT] = unit.name }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setDefaultRestSec(seconds: Int) {
        dataStore.edit { it[DEFAULT_REST_SEC] = seconds.coerceIn(UserSettings.DEFAULT_REST_SEC_RANGE) }
    }

    override suspend fun setWeeklyStreakTargetDays(days: Int) {
        dataStore.edit { it[STREAK_TARGET_DAYS] = days.coerceIn(UserSettings.WEEKLY_STREAK_TARGET_RANGE) }
    }

    override suspend fun setReminder(reminder: ReminderSettings) {
        dataStore.edit { it.putReminder(reminder) }
    }

    override suspend fun updateReminder(transform: (ReminderSettings) -> ReminderSettings) {
        dataStore.edit { it.putReminder(transform(it.toUserSettings().reminder)) }
    }

    override suspend fun setAppLanguageTag(tag: String?) {
        dataStore.edit { if (tag == null) it.remove(APP_LANGUAGE_TAG) else it[APP_LANGUAGE_TAG] = tag }
    }

    private fun MutablePreferences.putReminder(reminder: ReminderSettings) {
        this[REMINDER_ENABLED] = reminder.enabled
        this[REMINDER_DAYS] = reminder.days.sorted().joinToString(DAY_SEPARATOR) { day -> day.name }
        this[REMINDER_TIME_MINUTES] = reminder.time.toSecondOfDay() / SECONDS_PER_MINUTE
    }

    private fun Preferences.toUserSettings(): UserSettings {
        val defaults = UserSettings()
        return UserSettings(
            weightUnit = enumValue(WEIGHT_UNIT, defaults.weightUnit),
            themeMode = enumValue(THEME_MODE, defaults.themeMode),
            dynamicColor = value(DYNAMIC_COLOR) ?: defaults.dynamicColor,
            defaultRestSec = value(DEFAULT_REST_SEC)?.takeIf { it in UserSettings.DEFAULT_REST_SEC_RANGE }
                ?: defaults.defaultRestSec,
            weeklyStreakTargetDays = value(STREAK_TARGET_DAYS)?.takeIf { it in UserSettings.WEEKLY_STREAK_TARGET_RANGE }
                ?: defaults.weeklyStreakTargetDays,
            reminder = ReminderSettings(
                enabled = value(REMINDER_ENABLED) ?: defaults.reminder.enabled,
                days = value(REMINDER_DAYS)?.let(::parseDays) ?: defaults.reminder.days,
                time = value(REMINDER_TIME_MINUTES)?.takeIf { it in 0 until MINUTES_PER_DAY }
                    ?.let { LocalTime.ofSecondOfDay(it.toLong() * SECONDS_PER_MINUTE) }
                    ?: defaults.reminder.time,
            ),
            appLanguageTag = value(APP_LANGUAGE_TAG)?.takeIf { it.isNotBlank() },
        )
    }

    private companion object {
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DEFAULT_REST_SEC = intPreferencesKey("default_rest_sec")
        val STREAK_TARGET_DAYS = intPreferencesKey("weekly_streak_target_days")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_DAYS = stringPreferencesKey("reminder_days")
        val REMINDER_TIME_MINUTES = intPreferencesKey("reminder_time_minutes")
        val APP_LANGUAGE_TAG = stringPreferencesKey("app_language_tag")

        const val SECONDS_PER_MINUTE = 60
        const val MINUTES_PER_DAY = 24 * 60
    }
}

private const val DAY_SEPARATOR = ","

/** The value of [key], or `null` if it is missing or stored with another type. */
private inline fun <reified T : Any> Preferences.value(key: Preferences.Key<T>): T? = asMap()[key] as? T

private inline fun <reified E : Enum<E>> Preferences.enumValue(key: Preferences.Key<String>, default: E): E =
    value(key)?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

/** `null` (so the default is used) if any part is not a [DayOfWeek] name. */
private fun parseDays(encoded: String): Set<DayOfWeek>? {
    if (encoded.isEmpty()) return emptySet()
    val days = encoded.split(DAY_SEPARATOR).map { name -> DayOfWeek.entries.firstOrNull { it.name == name } }
    return if (days.any { it == null }) null else days.filterNotNull().toSet()
}
