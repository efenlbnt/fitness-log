package com.efenlbnt.fitnesslog.domain.repository

import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

/**
 * User preferences. The app language is not here: it is stored by the platform (per-app language).
 * The Health Connect switch lives in [HealthSyncRepository].
 */
interface SettingsRepository {

    /** Current settings; emits [UserSettings] defaults until the user changes something. */
    val settings: Flow<UserSettings>

    suspend fun setWeightUnit(unit: WeightUnit)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    /** Coerced into [UserSettings.DEFAULT_REST_SEC_RANGE]. */
    suspend fun setDefaultRestSec(seconds: Int)

    /** Coerced into [UserSettings.WEEKLY_STREAK_TARGET_RANGE]. */
    suspend fun setWeeklyStreakTargetDays(days: Int)

    suspend fun setReminder(reminder: ReminderSettings)

    /** Atomically replaces the reminder with [transform] applied to the stored one. */
    suspend fun updateReminder(transform: (ReminderSettings) -> ReminderSettings)

    /** See [UserSettings.appLanguageTag]; `null` for the system language. */
    suspend fun setAppLanguageTag(tag: String?)
}
