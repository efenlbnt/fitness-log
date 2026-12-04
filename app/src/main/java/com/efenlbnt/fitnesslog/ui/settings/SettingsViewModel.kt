package com.efenlbnt.fitnesslog.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.repository.HealthConnectGateway
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ActionHandled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GrantPermissionClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.InstallClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.PermissionRequestFinished
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ScreenResumed
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.SyncToggled
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Settings screen: the Health Connect sync switch and its permission state.
 *
 * Health Connect availability and permissions are not observable, so they are read on [ScreenResumed] (the user
 * may install Health Connect or revoke the permission in its app meanwhile); until the first one the section is
 * hidden. Starting the permission request and opening the Play Store are Activity work: the ViewModel asks for
 * them through [SettingsUiState.pendingAction].
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val gateway: HealthConnectGateway,
    private val healthSync: HealthSyncRepository,
) : ViewModel() {

    /** `null` until the first [refresh]. */
    private val access = MutableStateFlow<HealthConnectAccess?>(null)
    private val pendingAction = MutableStateFlow<SettingsAction?>(null)
    private val userMessage = MutableStateFlow<SettingsMessage?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        healthSync.isEnabled,
        access,
        pendingAction,
        userMessage,
    ) { isEnabled, access, action, message ->
        SettingsUiState(
            healthConnect = access?.toUiState(isEnabled),
            pendingAction = action,
            userMessage = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SettingsUiState())

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            ScreenResumed -> viewModelScope.launch { refresh() }
            is SyncToggled -> viewModelScope.launch { toggleSync(event.enabled) }
            GrantPermissionClicked -> requestPermissions()
            PermissionRequestFinished -> viewModelScope.launch { onPermissionRequestFinished() }
            InstallClicked -> pendingAction.value = SettingsAction.OpenHealthConnectInstall
            ActionHandled -> pendingAction.value = null
            MessageShown -> userMessage.value = null
        }
    }

    private suspend fun refresh() {
        val availability = gateway.availability()
        val hasPermissions = availability == HealthConnectAvailability.AVAILABLE && gateway.hasPermissions()
        access.value = HealthConnectAccess(availability, hasPermissions)
    }

    private suspend fun toggleSync(enabled: Boolean) {
        when {
            !enabled -> healthSync.setEnabled(false)
            gateway.hasPermissions() -> enableSync()
            else -> requestPermissions()
        }
    }

    private fun requestPermissions() {
        pendingAction.value = SettingsAction.RequestHealthConnectPermissions(gateway.requiredPermissions)
    }

    /**
     * Reads the permissions again instead of trusting the returned set, which can be incomplete (e.g. when the
     * permission screen closes early), so the screen always shows the real state.
     */
    private suspend fun onPermissionRequestFinished() {
        refresh()
        if (access.value?.hasPermissions == true) {
            healthSync.setEnabled(true)
        } else {
            userMessage.value = SettingsMessage.PERMISSION_DENIED
        }
    }

    /** Only called with every permission granted; marks them granted first so the "paused" state never flashes. */
    private suspend fun enableSync() {
        access.update { it?.copy(hasPermissions = true) }
        healthSync.setEnabled(true)
    }

    private data class HealthConnectAccess(
        val availability: HealthConnectAvailability,
        val hasPermissions: Boolean,
    ) {
        fun toUiState(isSyncEnabled: Boolean): HealthConnectUiState? = when (availability) {
            HealthConnectAvailability.AVAILABLE -> HealthConnectUiState.Available(isSyncEnabled, hasPermissions)
            HealthConnectAvailability.NOT_INSTALLED -> HealthConnectUiState.NotInstalled
            HealthConnectAvailability.NOT_SUPPORTED -> null
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
