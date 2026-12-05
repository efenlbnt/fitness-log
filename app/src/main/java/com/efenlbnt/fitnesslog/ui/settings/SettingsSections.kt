package com.efenlbnt.fitnesslog.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.DefaultRestSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.DynamicColorToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ExportClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GitHubClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.LanguageSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ThemeModeSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.WeeklyStreakTargetSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.WeightUnitSelected

/** Theme, dynamic color (only if [showDynamicColor]) and language. */
@Composable
internal fun AppearanceSection(
    settings: UserSettings,
    language: AppLanguage,
    showDynamicColor: Boolean,
    onEvent: (SettingsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isLanguageDialogVisible by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(text = stringResource(R.string.settings_appearance_header))
        SegmentedSettingRow(
            title = stringResource(R.string.settings_theme_title),
            options = ThemeMode.entries,
            selected = settings.themeMode,
            label = { themeModeLabel(it) },
            onSelect = { onEvent(ThemeModeSelected(it)) },
        )
        if (showDynamicColor) {
            SwitchSettingRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                description = stringResource(R.string.settings_dynamic_color_description),
                checked = settings.dynamicColor,
                onCheckedChange = { onEvent(DynamicColorToggled(it)) },
            )
        }
        ValueSettingRow(
            title = stringResource(R.string.settings_language_title),
            value = appLanguageLabel(language),
            onClick = { isLanguageDialogVisible = true },
        )
    }
    if (isLanguageDialogVisible) {
        ChoiceDialog(
            title = stringResource(R.string.settings_language_title),
            options = AppLanguage.entries,
            selected = language,
            label = { appLanguageLabel(it) },
            onSelect = {
                isLanguageDialogVisible = false
                onEvent(LanguageSelected(it))
            },
            onDismiss = { isLanguageDialogVisible = false },
        )
    }
}

/** Weight unit, default rest and weekly streak goal. */
@Composable
internal fun WorkoutSection(settings: UserSettings, onEvent: (SettingsUiEvent) -> Unit, modifier: Modifier = Modifier) {
    var isRestDialogVisible by rememberSaveable { mutableStateOf(false) }
    var isStreakDialogVisible by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(text = stringResource(R.string.settings_workout_header))
        SegmentedSettingRow(
            title = stringResource(R.string.settings_weight_unit_title),
            options = WeightUnit.entries,
            selected = settings.weightUnit,
            label = { weightUnitLabel(it) },
            onSelect = { onEvent(WeightUnitSelected(it)) },
        )
        ValueSettingRow(
            title = stringResource(R.string.settings_default_rest_title),
            value = restDurationText(settings.defaultRestSec),
            description = stringResource(R.string.settings_default_rest_description),
            onClick = { isRestDialogVisible = true },
        )
        ValueSettingRow(
            title = stringResource(R.string.settings_streak_target_title),
            value = streakTargetText(settings.weeklyStreakTargetDays),
            description = stringResource(R.string.settings_streak_target_description),
            onClick = { isStreakDialogVisible = true },
        )
    }
    if (isRestDialogVisible) {
        ChoiceDialog(
            title = stringResource(R.string.settings_default_rest_title),
            options = DEFAULT_REST_OPTIONS_SEC,
            selected = settings.defaultRestSec,
            label = { restDurationText(it) },
            onSelect = {
                isRestDialogVisible = false
                onEvent(DefaultRestSelected(it))
            },
            onDismiss = { isRestDialogVisible = false },
        )
    }
    if (isStreakDialogVisible) {
        ChoiceDialog(
            title = stringResource(R.string.settings_streak_target_title),
            options = UserSettings.WEEKLY_STREAK_TARGET_RANGE.toList(),
            selected = settings.weeklyStreakTargetDays,
            label = { streakTargetText(it) },
            onSelect = {
                isStreakDialogVisible = false
                onEvent(WeeklyStreakTargetSelected(it))
            },
            onDismiss = { isStreakDialogVisible = false },
        )
    }
}

@Composable
private fun streakTargetText(days: Int): String =
    pluralStringResource(R.plurals.settings_streak_target_value, days, days)

/** CSV export. */
@Composable
internal fun DataSection(onEvent: (SettingsUiEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(text = stringResource(R.string.settings_data_header))
        ValueSettingRow(
            title = stringResource(R.string.settings_export_title),
            description = stringResource(R.string.settings_export_description),
            onClick = { onEvent(ExportClicked) },
        )
    }
}

/** Version, GitHub link and open source licenses. */
@Composable
internal fun AboutSection(
    appVersion: String,
    onEvent: (SettingsUiEvent) -> Unit,
    onLicensesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(text = stringResource(R.string.settings_about_header))
        ValueSettingRow(title = stringResource(R.string.settings_version_title), value = appVersion)
        ValueSettingRow(
            title = stringResource(R.string.settings_github_title),
            value = stringResource(R.string.settings_github_value),
            onClick = { onEvent(GitHubClicked) },
        )
        ValueSettingRow(title = stringResource(R.string.settings_licenses_title), onClick = onLicensesClick)
    }
}
