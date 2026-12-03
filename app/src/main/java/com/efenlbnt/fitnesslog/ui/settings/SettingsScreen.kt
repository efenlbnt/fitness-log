package com.efenlbnt.fitnesslog.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        icon = Icons.Filled.Settings,
        title = stringResource(R.string.settings_title),
        description = stringResource(R.string.settings_placeholder),
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            SettingsScreen()
        }
    }
}
