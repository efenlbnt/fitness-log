package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

@Composable
fun WorkoutScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        icon = Icons.Filled.PlayArrow,
        title = stringResource(R.string.workout_title),
        description = stringResource(R.string.workout_placeholder),
        modifier = modifier,
    )
}

@PreviewLightDark
@Composable
private fun WorkoutScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            WorkoutScreen()
        }
    }
}
