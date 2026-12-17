package com.efenlbnt.fitnesslog.ui.settings

import com.efenlbnt.fitnesslog.domain.model.UserSettings

/**
 * State of the settings screen.
 *
 * @property settings The stored preferences; `null` until they are read (the settings are not drawn meanwhile, so
 * they never show the defaults first).
 * @property language The app language, as last read from the platform by the screen.
 * @property healthConnect The Health Connect section; `null` hides it (still loading, or the device cannot run
 * Health Connect).
 * @property pendingAction Activity work the screen must do (permission request, Play Store, file picker…); send
 * [SettingsUiEvent.ActionHandled] once it has been started.
 * @property userMessage One-off message to show in a snackbar; send [SettingsUiEvent.MessageShown] once shown.
 * @property reminderNotificationsOff The reminder is on but notifications are not allowed (turned off in the system
 * settings, or the Android 13+ permission was denied), so no reminder can show; the reminder section warns about it.
 */
data class SettingsUiState(
    val settings: UserSettings? = null,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val healthConnect: HealthConnectUiState? = null,
    val pendingAction: SettingsAction? = null,
    val userMessage: SettingsUserMessage? = null,
    val reminderNotificationsOff: Boolean = false,
)

/**
 * In-app language choice. The platform stores it (per-app language); the settings keep a copy of [tag].
 *
 * @property tag BCP 47 language tag, `null` for the device language.
 */
enum class AppLanguage(val tag: String?) {
    /** Follows the device language. */
    SYSTEM(null),
    TURKISH("tr"),
    ENGLISH("en"),
}

sealed interface HealthConnectUiState {
    /** Health Connect is missing or must be updated: the switch is disabled and installing is offered. */
    data object NotInstalled : HealthConnectUiState

    /**
     * @property isSyncEnabled The sync setting, as stored; it stays on if the permission is revoked later.
     * @property hasPermissions Every required Health Connect permission is granted.
     */
    data class Available(val isSyncEnabled: Boolean, val hasPermissions: Boolean) : HealthConnectUiState {
        /** Sync is on but cannot write until the permission is granted again. */
        val isPaused: Boolean get() = isSyncEnabled && !hasPermissions
    }
}

/** Activity work requested by the ViewModel, done by the screen. */
sealed interface SettingsAction {
    /** Launch the permission request for [permissions]; then send [SettingsUiEvent.PermissionRequestFinished]. */
    data class RequestHealthConnectPermissions(val permissions: Set<String>) : SettingsAction

    /** Open the Health Connect page in the Play Store (install or update). */
    data object OpenHealthConnectInstall : SettingsAction

    /**
     * Make sure notifications can be shown, asking for the permission on Android 13+ if needed; then send
     * [SettingsUiEvent.NotificationPermissionResult].
     */
    data object RequestNotificationPermission : SettingsAction

    /** Open the system's notification settings of the app (after the permission was denied). */
    data object OpenNotificationSettings : SettingsAction

    /** Switch the app to [language]; the activity is recreated. */
    data class ApplyLanguage(val language: AppLanguage) : SettingsAction

    /**
     * Let the user create the CSV file, suggesting [fileName]; then send [SettingsUiEvent.ExportFileChosen] with
     * its URI (nothing if the user cancels).
     */
    data class ChooseExportFile(val fileName: String) : SettingsAction

    /** Open the project's GitHub page in the browser. */
    data object OpenGitHub : SettingsAction
}

/** One-off messages shown to the user. */
sealed interface SettingsMessage {
    /** The Health Connect permission request ended without every required permission. */
    data object HealthConnectPermissionDenied : SettingsMessage

    /** Notifications are not allowed, so the reminder stays off; offers to open the notification settings. */
    data object NotificationPermissionDenied : SettingsMessage

    /** The CSV file was written with [workoutCount] workouts (only the header if 0). */
    data class Exported(val workoutCount: Int) : SettingsMessage

    /** Saving a setting or exporting failed. */
    data object GenericError : SettingsMessage
}

/**
 * A [message] waiting to be shown. Every message gets a new [id], so the same message twice in a row (e.g. two
 * failed writes) is shown twice.
 */
data class SettingsUserMessage(val message: SettingsMessage, val id: Long)
