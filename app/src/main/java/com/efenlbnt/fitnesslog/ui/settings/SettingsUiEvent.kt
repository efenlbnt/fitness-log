package com.efenlbnt.fitnesslog.ui.settings

/** User actions and screen callbacks on the settings screen. */
sealed interface SettingsUiEvent {
    /** The screen is resumed (`ON_RESUME`): Health Connect availability and permissions are read again. */
    data object ScreenResumed : SettingsUiEvent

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
     * [SettingsMessage.PERMISSION_DENIED] is shown.
     */
    data object PermissionRequestFinished : SettingsUiEvent

    /** "Install" while Health Connect is missing: asks to open the Play Store. */
    data object InstallClicked : SettingsUiEvent

    /** The current [SettingsUiState.pendingAction] has been started. */
    data object ActionHandled : SettingsUiEvent

    /** The current [SettingsUiState.userMessage] has been shown. */
    data object MessageShown : SettingsUiEvent
}
