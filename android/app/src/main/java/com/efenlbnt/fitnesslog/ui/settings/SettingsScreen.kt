package com.efenlbnt.fitnesslog.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.health.connect.client.PermissionController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.export.WORKOUT_CSV_MIME_TYPE
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.centeredContentWidth
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ActionHandled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.AppLanguageRead
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ExportFileChosen
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.NotificationPermissionResult
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.NotificationSettingsClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.PermissionRequestFinished
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ScreenResumed
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import java.time.DayOfWeek
import java.time.LocalTime

/**
 * The settings tab, connected to [SettingsViewModel]; does the Activity work it asks for.
 *
 * @param onLicensesClick Opens the open source licenses screen.
 */
@Composable
fun SettingsScreen(
    onLicensesClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    // The permission can be revoked, Health Connect installed or (Android 13+) the app language changed in the
    // system settings while the app is in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onEvent(ScreenResumed)
        viewModel.onEvent(AppLanguageRead(currentAppLanguage()))
    }
    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { viewModel.onEvent(PermissionRequestFinished) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> viewModel.onEvent(NotificationPermissionResult(granted)) }
    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(WORKOUT_CSV_MIME_TYPE),
    ) { uri -> uri?.let { viewModel.onEvent(ExportFileChosen(it.toString())) } }
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState.pendingAction?.let { action ->
        LaunchedEffect(action) {
            when (action) {
                is SettingsAction.RequestHealthConnectPermissions ->
                    healthConnectPermissionLauncher.launch(action.permissions)

                SettingsAction.OpenHealthConnectInstall -> context.openHealthConnectInPlayStore()

                SettingsAction.RequestNotificationPermission -> when (context.notificationAccess()) {
                    NotificationAccess.ALLOWED -> viewModel.onEvent(NotificationPermissionResult(granted = true))

                    NotificationAccess.BLOCKED -> viewModel.onEvent(NotificationPermissionResult(granted = false))

                    NotificationAccess.ASK -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                SettingsAction.OpenNotificationSettings -> context.openNotificationSettings()

                is SettingsAction.ApplyLanguage -> applyAppLanguage(action.language)

                is SettingsAction.ChooseExportFile -> exportFileLauncher.launch(action.fileName)

                SettingsAction.OpenGitHub -> context.openGitHub()
            }
            viewModel.onEvent(ActionHandled)
        }
    }
    SettingsScreen(
        uiState = uiState,
        appVersion = remember(context) { context.appVersionName() },
        onEvent = viewModel::onEvent,
        onLicensesClick = onLicensesClick,
        modifier = modifier,
        // Sample data tools in debug builds; nothing in release builds (see the debug and release source sets).
        footer = { DebugSettingsSection() },
    )
}

/**
 * @param appVersion Shown under "About".
 * @param showDynamicColor Dynamic color exists on Android 12+ only.
 * @param footer Drawn below the settings; the connected screen puts the debug-only tools here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    appVersion: String,
    onEvent: (SettingsUiEvent) -> Unit,
    onLicensesClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    footer: @Composable () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    uiState.userMessage?.let { userMessage -> UserMessageEffect(userMessage, snackbarHostState, onEvent) }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(text = stringResource(R.string.settings_title)) }) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .fillMaxSize()
                .centeredContentWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            uiState.settings?.let { settings ->
                AppearanceSection(
                    settings = settings,
                    language = uiState.language,
                    showDynamicColor = showDynamicColor,
                    onEvent = onEvent,
                )
                WorkoutSection(settings = settings, onEvent = onEvent)
                ReminderSection(
                    reminder = settings.reminder,
                    notificationsOff = uiState.reminderNotificationsOff,
                    onEvent = onEvent,
                )
            }
            uiState.healthConnect?.let { HealthConnectSection(state = it, onEvent = onEvent) }
            DataSection(onEvent = onEvent)
            AboutSection(appVersion = appVersion, onEvent = onEvent, onLicensesClick = onLicensesClick)
            footer()
        }
    }
}

/** Shows [userMessage] in [snackbarHostState], then sends [MessageShown] (and the action's event, if acted on). */
@Composable
private fun UserMessageEffect(
    userMessage: SettingsUserMessage,
    snackbarHostState: SnackbarHostState,
    onEvent: (SettingsUiEvent) -> Unit,
) {
    val message = userMessage.message
    val text = when (message) {
        SettingsMessage.HealthConnectPermissionDenied ->
            stringResource(R.string.settings_health_connect_permission_denied)

        SettingsMessage.NotificationPermissionDenied -> stringResource(R.string.settings_reminder_permission_denied)

        is SettingsMessage.Exported -> if (message.workoutCount == 0) {
            stringResource(R.string.settings_export_empty)
        } else {
            pluralStringResource(R.plurals.settings_export_done, message.workoutCount, message.workoutCount)
        }

        SettingsMessage.GenericError -> stringResource(R.string.error_generic)
    }
    val actionLabel = if (message == SettingsMessage.NotificationPermissionDenied) {
        stringResource(R.string.settings_reminder_permission_settings)
    } else {
        null
    }
    LaunchedEffect(userMessage) {
        val result = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = actionLabel,
            duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        onEvent(MessageShown(userMessage.id))
        if (result == SnackbarResult.ActionPerformed) onEvent(NotificationSettingsClicked)
    }
}

private val previewSettings = UserSettings()

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            SettingsScreen(
                uiState = SettingsUiState(
                    settings = previewSettings,
                    healthConnect = HealthConnectUiState.Available(isSyncEnabled = true, hasPermissions = true),
                ),
                appVersion = "1.0.0",
                onEvent = {},
                onLicensesClick = {},
                showDynamicColor = true,
            )
        }
    }
}

@PreviewWideLightDark
@Composable
private fun SettingsScreenWidePreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            SettingsScreen(
                uiState = SettingsUiState(
                    settings = previewSettings,
                    healthConnect = HealthConnectUiState.Available(isSyncEnabled = true, hasPermissions = true),
                ),
                appVersion = "1.0.0",
                onEvent = {},
                onLicensesClick = {},
                showDynamicColor = true,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenReminderOnPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            SettingsScreen(
                uiState = SettingsUiState(
                    settings = previewSettings.copy(
                        reminder = ReminderSettings(
                            enabled = true,
                            days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                            time = LocalTime.of(18, 30),
                        ),
                    ),
                ),
                appVersion = "1.0.0",
                onEvent = {},
                onLicensesClick = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPermissionNeededPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            SettingsScreen(
                uiState = SettingsUiState(
                    settings = previewSettings,
                    healthConnect = HealthConnectUiState.Available(isSyncEnabled = true, hasPermissions = false),
                ),
                appVersion = "1.0.0",
                onEvent = {},
                onLicensesClick = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenNotInstalledPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            SettingsScreen(
                uiState = SettingsUiState(
                    settings = previewSettings,
                    healthConnect = HealthConnectUiState.NotInstalled,
                ),
                appVersion = "1.0.0",
                onEvent = {},
                onLicensesClick = {},
            )
        }
    }
}
