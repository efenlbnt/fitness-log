package com.efenlbnt.fitnesslog.ui.progress

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

@Composable
fun ProgressScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        icon = Icons.Filled.Star,
        title = stringResource(R.string.progress_title),
        description = stringResource(R.string.progress_placeholder),
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun ProgressScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            ProgressScreen()
        }
    }
}
