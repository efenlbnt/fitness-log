package com.efenlbnt.fitnesslog.ui.settings

import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import java.time.DayOfWeek
import java.time.LocalTime

/** User actions and screen callbacks on the settings screen. */
sealed interface SettingsUiEvent {
    /**
     * The screen is resumed (`ON_RESUME`): Health Connect availability and permissions and whether notifications
     * are allowed are read again.
     */
    data object ScreenResumed : SettingsUiEvent

    /**
     * The screen has read the app language from the platform (on every `ON_RESUME`: on Android 13+ it can also be
     * changed in the system settings).
     */
    data class AppLanguageRead(val language: AppLanguage) : SettingsUiEvent

    data class ThemeModeSelected(val mode: ThemeMode) : SettingsUiEvent

    data class DynamicColorToggled(val enabled: Boolean) : SettingsUiEvent

    /** Asks to apply [language] ([SettingsAction.ApplyLanguage]) unless it is already the current one. */
    data class LanguageSelected(val language: AppLanguage) : SettingsUiEvent

    data class WeightUnitSelected(val unit: WeightUnit) : SettingsUiEvent

    /** @property seconds `0` turns the rest timer off. */
    data class DefaultRestSelected(val seconds: Int) : SettingsUiEvent

    data class WeeklyStreakTargetSelected(val days: Int) : SettingsUiEvent

    /**
     * Turning the reminder off disables it. Turning it on first makes sure notifications are allowed
     * ([SettingsAction.RequestNotificationPermission]).
     */
    data class ReminderToggled(val enabled: Boolean) : SettingsUiEvent

    /**
     * Answer to [SettingsAction.RequestNotificationPermission]. If [granted], the reminder is enabled (on today's
     * day of the week if no day is selected yet); otherwise it stays off and
     * [SettingsMessage.NotificationPermissionDenied] is shown.
     */
    data class NotificationPermissionResult(val granted: Boolean) : SettingsUiEvent

    /** Adds [day] to the reminder days, or removes it if it is selected. */
    data class ReminderDayToggled(val day: DayOfWeek) : SettingsUiEvent

    data class ReminderTimeSelected(val time: LocalTime) : SettingsUiEvent

    /** The action of [SettingsMessage.NotificationPermissionDenied]: asks to open the notification settings. */
    data object NotificationSettingsClicked : SettingsUiEvent

    /** "Export workouts as CSV": asks for a file ([SettingsAction.ChooseExportFile]). */
    data object ExportClicked : SettingsUiEvent

    /** The user created the export file at [uri]: the workouts are written to it. */
    data class ExportFileChosen(val uri: String) : SettingsUiEvent

    data object GitHubClicked : SettingsUiEvent

    /**
     * Turning sync off disables it. Turning it on enables it if the permissions are granted, otherwise requests
     * them ([SettingsAction.RequestHealthConnectPermissions]).
     */
    data class SyncToggled(val enabled: Boolean) : SettingsUiEvent

    /** "Grant permission" while sync is paused: requests the permissions again. */
    data object GrantPermissionClicked : SettingsUiEvent

    /**
     * The permission request has returned. Its result is not trusted: the permissions are read again, and if all
     * are granted sync is enabled (which queues every finished workout again), otherwise
     * [SettingsMessage.HealthConnectPermissionDenied] is shown.
     */
    data object PermissionRequestFinished : SettingsUiEvent

    /** "Install" while Health Connect is missing: asks to open the Play Store. */
    data object InstallClicked : SettingsUiEvent

    /** The current [SettingsUiState.pendingAction] has been started. */
    data object ActionHandled : SettingsUiEvent

    /**
     * The message with [messageId] has been shown; clears [SettingsUiState.userMessage] unless a newer message has
     * replaced it meanwhile.
     */
    data class MessageShown(val messageId: Long) : SettingsUiEvent
}
