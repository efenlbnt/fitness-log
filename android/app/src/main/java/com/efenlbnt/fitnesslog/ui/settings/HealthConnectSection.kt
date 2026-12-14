package com.efenlbnt.fitnesslog.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GrantPermissionClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.InstallClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.SyncToggled

/** The Health Connect group of the settings screen. */
@Composable
internal fun HealthConnectSection(
    state: HealthConnectUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(text = stringResource(R.string.settings_health_connect_header))
        when (state) {
            is HealthConnectUiState.Available -> {
                SwitchSettingRow(
                    title = stringResource(R.string.settings_health_connect_sync_title),
                    description = stringResource(R.string.settings_health_connect_sync_description),
                    checked = state.isSyncEnabled,
                    onCheckedChange = { onEvent(SyncToggled(it)) },
                )
                if (state.isPaused) {
                    PermissionNeededCard(onGrantClick = { onEvent(GrantPermissionClicked) })
                }
            }

            HealthConnectUiState.NotInstalled -> {
                SwitchSettingRow(
                    title = stringResource(R.string.settings_health_connect_sync_title),
                    description = stringResource(R.string.settings_health_connect_not_installed),
                    checked = false,
                    onCheckedChange = {},
                    enabled = false,
                )
                FilledTonalButton(
                    onClick = { onEvent(InstallClicked) },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                ) {
                    Text(text = stringResource(R.string.settings_health_connect_install))
                }
            }
        }
    }
}

@Composable
private fun PermissionNeededCard(onGrantClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The text next to it says the same.
                Icon(imageVector = Icons.Filled.Warning, contentDescription = null)
                Text(
                    text = stringResource(R.string.settings_health_connect_permission_needed),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(
                onClick = onGrantClick,
                modifier = Modifier.align(Alignment.End),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(text = stringResource(R.string.settings_health_connect_grant))
            }
        }
    }
}
