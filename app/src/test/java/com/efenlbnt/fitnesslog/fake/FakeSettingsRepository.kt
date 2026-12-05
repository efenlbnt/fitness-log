package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [SettingsRepository] for unit tests, with the same coercion as the real one. */
class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {

    private val state = MutableStateFlow(initial)

    override val settings: StateFlow<UserSettings> = state.asStateFlow()

    override suspend fun setWeightUnit(unit: WeightUnit) = state.update { it.copy(weightUnit = unit) }

    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }

    override suspend fun setDynamicColor(enabled: Boolean) = state.update { it.copy(dynamicColor = enabled) }

    override suspend fun setDefaultRestSec(seconds: Int) = state.update {
        it.copy(defaultRestSec = seconds.coerceIn(UserSettings.DEFAULT_REST_SEC_RANGE))
    }

    override suspend fun setWeeklyStreakTargetDays(days: Int) = state.update {
        it.copy(weeklyStreakTargetDays = days.coerceIn(UserSettings.WEEKLY_STREAK_TARGET_RANGE))
    }

    override suspend fun setReminder(reminder: ReminderSettings) = state.update { it.copy(reminder = reminder) }

    override suspend fun updateReminder(transform: (ReminderSettings) -> ReminderSettings) =
        state.update { it.copy(reminder = transform(it.reminder)) }

    override suspend fun setAppLanguageTag(tag: String?) = state.update { it.copy(appLanguageTag = tag) }
}
