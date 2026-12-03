package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        icon = Icons.Filled.DateRange,
        title = stringResource(R.string.history_title),
        description = stringResource(R.string.history_placeholder),
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun HistoryScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            HistoryScreen()
        }
    }
}
