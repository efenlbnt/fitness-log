package com.efenlbnt.fitnesslog.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.debug.DebugDataResult
import com.efenlbnt.fitnesslog.debug.DebugDataUiEvent
import com.efenlbnt.fitnesslog.debug.DebugDataUiState
import com.efenlbnt.fitnesslog.debug.DebugDataViewModel
import com.efenlbnt.fitnesslog.debug.SampleDataSummary
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

/** Debug builds only: sample data tools at the bottom of the settings screen. Release builds draw nothing. */
@Composable
fun DebugSettingsSection() {
    // Previews of the settings screen have no Hilt; this section has its own preview below.
    if (LocalInspectionMode.current) return
    val viewModel: DebugDataViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DebugSettingsContent(state = state, onEvent = viewModel::onEvent)
}

private enum class PendingAction { GENERATE, CLEAR }

@Composable
private fun DebugSettingsContent(
    state: DebugDataUiState,
    onEvent: (DebugDataUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pending by rememberSaveable { mutableStateOf<PendingAction?>(null) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider()
        Text(text = stringResource(R.string.debug_section_title), style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            onClick = { pending = PendingAction.GENERATE },
            enabled = !state.isRunning,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.debug_generate))
        }
        OutlinedButton(
            onClick = { pending = PendingAction.CLEAR },
            enabled = !state.isRunning,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.debug_clear))
        }
        if (state.isRunning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            state.result?.let { result ->
                Text(
                    text = when (result) {
                        is DebugDataResult.Generated ->
                            stringResource(
                                R.string.debug_result_generated,
                                result.summary.workouts,
                                result.summary.routines,
                            )

                        DebugDataResult.Cleared -> stringResource(R.string.debug_result_cleared)

                        is DebugDataResult.Failed -> stringResource(R.string.debug_result_failed, result.message)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    pending?.let { action ->
        val generate = action == PendingAction.GENERATE
        AlertDialog(
            onDismissRequest = { pending = null },
            title = {
                Text(
                    stringResource(
                        if (generate) R.string.debug_generate_dialog_title else R.string.debug_clear_dialog_title,
                    ),
                )
            },
            text = {
                Text(
                    stringResource(
                        if (generate) R.string.debug_generate_dialog_text else R.string.debug_clear_dialog_text,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        onEvent(if (generate) DebugDataUiEvent.GenerateConfirmed else DebugDataUiEvent.ClearConfirmed)
                    },
                ) {
                    Text(stringResource(if (generate) R.string.debug_dialog_generate else R.string.debug_dialog_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) {
                    Text(stringResource(R.string.debug_dialog_cancel))
                }
            },
        )
    }
}

@PreviewLightDark
@Composable
private fun DebugSettingsContentPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            DebugSettingsContent(
                state = DebugDataUiState(
                    result = DebugDataResult.Generated(SampleDataSummary(workouts = 44, routines = 3)),
                ),
                onEvent = {},
            )
        }
    }
}
