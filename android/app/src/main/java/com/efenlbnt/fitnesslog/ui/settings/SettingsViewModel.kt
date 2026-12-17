package com.efenlbnt.fitnesslog.ui.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.export.workoutCsvFileName
import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.repository.HealthConnectGateway
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import com.efenlbnt.fitnesslog.domain.repository.NotificationStatus
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutExporter
import com.efenlbnt.fitnesslog.ui.components.runWrite
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ActionHandled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.AppLanguageRead
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.DefaultRestSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.DynamicColorToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ExportClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ExportFileChosen
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GitHubClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GrantPermissionClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.InstallClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.LanguageSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.NotificationPermissionResult
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.NotificationSettingsClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.PermissionRequestFinished
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderDayToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderTimeSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ScreenResumed
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.SyncToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ThemeModeSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.WeeklyStreakTargetSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.WeightUnitSelected
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Settings screen: the user preferences, the workout reminder, CSV export and the Health Connect sync switch.
 *
 * Health Connect availability and permissions are not observable, so they are read on [ScreenResumed] (the user
 * may install Health Connect or revoke the permission in its app meanwhile); until the first one the section is
 * hidden. Activity work (permission requests, the Play Store, the file picker, the app language, links) is asked
 * for through [SettingsUiState.pendingAction]. Failed writes show [SettingsMessage.GenericError].
 *
 * The app language is stored by the platform; a copy is kept in the settings ([SettingsRepository.setAppLanguageTag])
 * for code without an activity before Android 13. It is updated on selection and whenever the language read on
 * resume differs (on Android 13+ it can be changed in the system settings).
 *
 * @param zone Time zone of the local date (export file name, the reminder's default day), read when needed; tests
 * pass a fixed one through this internal constructor.
 */
// Injected collaborators plus the time zone tests replace.
@Suppress("LongParameterList")
@HiltViewModel
class SettingsViewModel internal constructor(
    private val gateway: HealthConnectGateway,
    private val healthSync: HealthSyncRepository,
    private val settingsRepository: SettingsRepository,
    private val exporter: WorkoutExporter,
    private val notifications: NotificationStatus,
    private val clock: Clock,
    private val zone: () -> ZoneId,
) : ViewModel() {

    @Inject
    constructor(
        gateway: HealthConnectGateway,
        healthSync: HealthSyncRepository,
        settingsRepository: SettingsRepository,
        exporter: WorkoutExporter,
        notifications: NotificationStatus,
        clock: Clock,
    ) : this(gateway, healthSync, settingsRepository, exporter, notifications, clock, { ZoneId.systemDefault() })

    /** `null` until the first [refresh]. */
    private val access = MutableStateFlow<HealthConnectAccess?>(null)
    private val language = MutableStateFlow(AppLanguage.SYSTEM)
    private val pendingAction = MutableStateFlow<SettingsAction?>(null)
    private val userMessage = MutableStateFlow<SettingsUserMessage?>(null)
    private var nextMessageId = 0L
    private val notificationsEnabled = MutableStateFlow(true)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        healthSync.isEnabled,
        access,
        language,
        combine(pendingAction, userMessage, notificationsEnabled, ::Triple),
    ) { settings, isSyncEnabled, access, language, (action, message, notificationsEnabled) ->
        SettingsUiState(
            settings = settings,
            language = language,
            healthConnect = access?.toUiState(isSyncEnabled),
            pendingAction = action,
            userMessage = message,
            reminderNotificationsOff = settings.reminder.enabled && !notificationsEnabled,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SettingsUiState())

    @Suppress("CyclomaticComplexMethod") // Flat dispatch: one branch per event, the logic is in the handlers.
    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is AppLanguageRead -> onAppLanguageRead(event.language)

            is ThemeModeSelected -> write { settingsRepository.setThemeMode(event.mode) }

            is DynamicColorToggled -> write { settingsRepository.setDynamicColor(event.enabled) }

            is LanguageSelected -> selectLanguage(event.language)

            is WeightUnitSelected -> write { settingsRepository.setWeightUnit(event.unit) }

            is DefaultRestSelected -> write { settingsRepository.setDefaultRestSec(event.seconds) }

            is WeeklyStreakTargetSelected -> write { settingsRepository.setWeeklyStreakTargetDays(event.days) }

            is ReminderToggled -> toggleReminder(event.enabled)

            is NotificationPermissionResult -> onNotificationPermissionResult(event.granted)

            is ReminderDayToggled -> toggleReminderDay(event.day)

            is ReminderTimeSelected -> updateReminder { it.copy(time = event.time) }

            NotificationSettingsClicked -> pendingAction.value = SettingsAction.OpenNotificationSettings

            ExportClicked -> pendingAction.value = SettingsAction.ChooseExportFile(workoutCsvFileName(today()))

            is ExportFileChosen -> export(event.uri)

            GitHubClicked -> pendingAction.value = SettingsAction.OpenGitHub

            ScreenResumed -> {
                notificationsEnabled.value = notifications.areEnabled()
                viewModelScope.launch { refresh() }
            }

            is SyncToggled -> viewModelScope.launch { toggleSync(event.enabled) }

            GrantPermissionClicked -> requestPermissions()

            PermissionRequestFinished -> viewModelScope.launch { onPermissionRequestFinished() }

            InstallClicked -> pendingAction.value = SettingsAction.OpenHealthConnectInstall

            ActionHandled -> pendingAction.value = null

            is MessageShown -> userMessage.update { current -> current?.takeUnless { it.id == event.messageId } }
        }
    }

    /** Runs the settings write [block]; a failure shows [SettingsMessage.GenericError]. */
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            runWrite(block).onFailure { showMessage(SettingsMessage.GenericError) }
        }
    }

    private fun showMessage(message: SettingsMessage) {
        userMessage.value = SettingsUserMessage(message, nextMessageId++)
    }

    private fun updateReminder(transform: (ReminderSettings) -> ReminderSettings) = write {
        settingsRepository.updateReminder(transform)
    }

    private fun today(): LocalDate = clock.instant().atZone(zone()).toLocalDate()

    private fun onAppLanguageRead(read: AppLanguage) {
        language.value = read
        write {
            if (settingsRepository.settings.first().appLanguageTag != read.tag) {
                settingsRepository.setAppLanguageTag(read.tag)
            }
        }
    }

    /** Updated at once so the choice shows before the activity is recreated with the new language. */
    private fun selectLanguage(selected: AppLanguage) {
        if (selected == language.value) return
        language.value = selected
        pendingAction.value = SettingsAction.ApplyLanguage(selected)
        write { settingsRepository.setAppLanguageTag(selected.tag) }
    }

    private fun toggleReminder(enabled: Boolean) {
        if (enabled) {
            pendingAction.value = SettingsAction.RequestNotificationPermission
        } else {
            updateReminder { it.copy(enabled = false) }
        }
    }

    private fun toggleReminderDay(day: DayOfWeek) = updateReminder { reminder ->
        reminder.copy(days = if (day in reminder.days) reminder.days - day else reminder.days + day)
    }

    /** Without days nothing would be scheduled, so turning the reminder on picks today's day of the week. */
    private fun onNotificationPermissionResult(granted: Boolean) {
        notificationsEnabled.value = notifications.areEnabled()
        if (granted) {
            updateReminder { it.copy(enabled = true, days = it.days.ifEmpty { setOf(today().dayOfWeek) }) }
        } else {
            showMessage(SettingsMessage.NotificationPermissionDenied)
        }
    }

    /** Cancellation (the screen's ViewModel cleared) shows nothing; any other failure the generic error. */
    private fun export(uri: String) {
        viewModelScope.launch {
            runWrite { exporter.exportCsv(uri) }
                .onSuccess { showMessage(SettingsMessage.Exported(it)) }
                .onFailure { e ->
                    Log.w(TAG, "CSV export failed", e)
                    showMessage(SettingsMessage.GenericError)
                }
        }
    }

    private suspend fun refresh() {
        val availability = gateway.availability()
        val hasPermissions = availability == HealthConnectAvailability.AVAILABLE && gateway.hasPermissions()
        access.value = HealthConnectAccess(availability, hasPermissions)
    }

    private suspend fun toggleSync(enabled: Boolean) {
        when {
            !enabled -> setSyncEnabled(false)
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
            setSyncEnabled(true)
        } else {
            showMessage(SettingsMessage.HealthConnectPermissionDenied)
        }
    }

    /** Only called with every permission granted; marks them granted first so the "paused" state never flashes. */
    private suspend fun enableSync() {
        access.update { it?.copy(hasPermissions = true) }
        setSyncEnabled(true)
    }

    /** Stores the sync setting; a failure shows [SettingsMessage.GenericError]. */
    private suspend fun setSyncEnabled(enabled: Boolean) {
        runWrite { healthSync.setEnabled(enabled) }.onFailure { showMessage(SettingsMessage.GenericError) }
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
        const val TAG = "SettingsViewModel"
    }
}
