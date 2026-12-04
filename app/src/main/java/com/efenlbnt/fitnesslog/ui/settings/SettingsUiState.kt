package com.efenlbnt.fitnesslog.ui.settings

/**
 * State of the settings screen.
 *
 * @property healthConnect The Health Connect section; `null` hides it (still loading, or the device cannot run
 * Health Connect).
 * @property pendingAction Activity work the screen must do (permission request, Play Store); send
 * [SettingsUiEvent.ActionHandled] once it has been started.
 * @property userMessage One-off message to show in a snackbar; send [SettingsUiEvent.MessageShown] once shown.
 */
data class SettingsUiState(
    val healthConnect: HealthConnectUiState? = null,
    val pendingAction: SettingsAction? = null,
    val userMessage: SettingsMessage? = null,
)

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
}

/** One-off messages shown to the user. */
enum class SettingsMessage {
    /** The Health Connect permission request ended without every required permission. */
    PERMISSION_DENIED,
}
