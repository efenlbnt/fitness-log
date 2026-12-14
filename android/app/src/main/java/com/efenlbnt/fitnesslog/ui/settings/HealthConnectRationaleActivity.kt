package com.efenlbnt.fitnesslog.ui.settings

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.ui.theme.AppThemedContent
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Explains what the app does with Health Connect data. Health Connect opens it from its permission screens (it is
 * declared as the permission rationale activity in the manifest).
 *
 * Like `MainActivity`, an [AppCompatActivity] so it is shown in the in-app language, and themed from the settings
 * (theme and dynamic color) like the rest of the app.
 */
@AndroidEntryPoint
class HealthConnectRationaleActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null).value
            AppThemedContent(settings) { HealthConnectRationaleScreen(onCloseClick = ::finish) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthConnectRationaleScreen(onCloseClick: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.health_connect_rationale_title)) },
                navigationIcon = {
                    IconButton(onClick = onCloseClick) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.health_connect_rationale_close),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text(
                text = stringResource(R.string.health_connect_rationale_intro),
                style = MaterialTheme.typography.bodyLarge,
            )
            RationaleParagraph(
                titleRes = R.string.health_connect_rationale_written_title,
                textRes = R.string.health_connect_rationale_written_text,
            )
            RationaleParagraph(
                titleRes = R.string.health_connect_rationale_read_title,
                textRes = R.string.health_connect_rationale_read_text,
            )
            RationaleParagraph(
                titleRes = R.string.health_connect_rationale_device_title,
                textRes = R.string.health_connect_rationale_device_text,
            )
            RationaleParagraph(
                titleRes = R.string.health_connect_rationale_revoke_title,
                textRes = R.string.health_connect_rationale_revoke_text,
            )
        }
    }
}

@Composable
private fun RationaleParagraph(@StringRes titleRes: Int, @StringRes textRes: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(titleRes),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@PreviewLightDark
@Composable
private fun HealthConnectRationaleScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        HealthConnectRationaleScreen(onCloseClick = {})
    }
}
