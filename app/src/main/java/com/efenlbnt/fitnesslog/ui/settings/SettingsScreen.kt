package com.efenlbnt.fitnesslog.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.health.connect.client.PermissionController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ActionHandled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.PermissionRequestFinished
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ScreenResumed
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
private const val PLAY_STORE_PACKAGE = "com.android.vending"
private const val HEALTH_CONNECT_MARKET_URI =
    "market://details?id=$HEALTH_CONNECT_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
private const val HEALTH_CONNECT_WEB_URI = "https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE"

/** The settings tab, connected to [SettingsViewModel]; does the Activity work it asks for. */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    // The permission can be revoked, or Health Connect installed, while the app is in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(ScreenResumed) }
    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { viewModel.onEvent(PermissionRequestFinished) }
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState.pendingAction?.let { action ->
        LaunchedEffect(action) {
            when (action) {
                is SettingsAction.RequestHealthConnectPermissions -> permissionLauncher.launch(action.permissions)
                SettingsAction.OpenHealthConnectInstall -> context.openHealthConnectInPlayStore()
            }
            viewModel.onEvent(ActionHandled)
        }
    }
    SettingsScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        // Sample data tools in debug builds; nothing in release builds (see the debug and release source sets).
        footer = { DebugSettingsSection() },
    )
}

/** @param footer Drawn below the settings; the connected screen puts the debug-only tools here. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    uiState.userMessage?.let { message ->
        val text = stringResource(
            when (message) {
                SettingsMessage.PERMISSION_DENIED -> R.string.settings_health_connect_permission_denied
            },
        )
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(text)
            onEvent(MessageShown)
        }
    }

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
                .verticalScroll(rememberScrollState()),
        ) {
            uiState.healthConnect?.let { HealthConnectSection(state = it, onEvent = onEvent) }
            footer()
        }
    }
}

/**
 * Opens Health Connect in the Play Store app, or on the Play Store website if the app is missing. Does nothing if
 * there is no browser either.
 */
private fun Context.openHealthConnectInPlayStore() {
    val playStore = Intent(Intent.ACTION_VIEW, Uri.parse(HEALTH_CONNECT_MARKET_URI))
        .setPackage(PLAY_STORE_PACKAGE)
        .putExtra("overlay", true)
        .putExtra("callerId", packageName)
    if (!tryStartActivity(playStore)) {
        tryStartActivity(Intent(Intent.ACTION_VIEW, Uri.parse(HEALTH_CONNECT_WEB_URI)))
    }
}

/** Returns `false` if no installed app can handle [intent]. */
private fun Context.tryStartActivity(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (ignored: ActivityNotFoundException) {
    false
}

@PreviewLightDark
@Composable
private fun SettingsScreenSyncOnPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            SettingsScreen(
                uiState = SettingsUiState(
                    healthConnect = HealthConnectUiState.Available(isSyncEnabled = true, hasPermissions = true),
                ),
                onEvent = {},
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
                    healthConnect = HealthConnectUiState.Available(isSyncEnabled = true, hasPermissions = false),
                ),
                onEvent = {},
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
                uiState = SettingsUiState(healthConnect = HealthConnectUiState.NotInstalled),
                onEvent = {},
            )
        }
    }
}
