package com.efenlbnt.fitnesslog.ui.resttimer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.REST_ADJUST_STEP_SEC
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

private const val TRACK_ALPHA = 0.12f
private const val TICK_ANIMATION_MS = 1_000

/**
 * App-wide rest countdown shown above every tab. Draws behind the status bar and pads its content below it
 * (same insets as a `TopAppBar`), so it can sit in a `Scaffold`'s `topBar` slot.
 *
 * The remaining time is not a live region: TalkBack reads it when focused, not every second. The pane title is
 * announced when the banner appears.
 *
 * @param remainingSec Whole seconds left.
 * @param totalSec Length of the rest, for the progress bar.
 */
@Composable
fun RestTimerBanner(
    remainingSec: Int,
    totalSec: Int,
    onShortenClick: () -> Unit,
    onExtendClick: () -> Unit,
    onSkipClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paneTitle = stringResource(R.string.rest_timer_pane_title)
    val progress by animateFloatAsState(
        targetValue = restProgress(remainingSec, totalSec),
        animationSpec = tween(durationMillis = TICK_ANIMATION_MS, easing = LinearEasing),
        label = "restProgress",
    )
    Surface(
        modifier = modifier.semantics { this.paneTitle = paneTitle },
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.windowInsetsPadding(
                WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(text = stringResource(R.string.rest_timer_label), style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = formatRemaining(remainingSec),
                        // Tabular digits keep the width steady while counting down.
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    )
                }
                AdjustButton(
                    text = stringResource(R.string.rest_timer_shorten, REST_ADJUST_STEP_SEC),
                    description = pluralStringResource(
                        R.plurals.rest_timer_shorten_description,
                        REST_ADJUST_STEP_SEC,
                        REST_ADJUST_STEP_SEC,
                    ),
                    onClick = onShortenClick,
                )
                AdjustButton(
                    text = stringResource(R.string.rest_timer_extend, REST_ADJUST_STEP_SEC),
                    description = pluralStringResource(
                        R.plurals.rest_timer_extend_description,
                        REST_ADJUST_STEP_SEC,
                        REST_ADJUST_STEP_SEC,
                    ),
                    onClick = onExtendClick,
                )
                AdjustButton(
                    text = stringResource(R.string.rest_timer_skip),
                    description = stringResource(R.string.rest_timer_skip_description),
                    onClick = onSkipClick,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                // The remaining time above already says the same; keep TalkBack from announcing each change.
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = TRACK_ALPHA),
                strokeCap = StrokeCap.Butt,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

/** Short visible [text] ("+15 s") with a spelled-out [description] for screen readers. */
@Composable
private fun AdjustButton(text: String, description: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(text = text)
    }
}

@Composable
private fun RestTimerBannerPreview(remainingSec: Int, totalSec: Int) {
    FitnessLogTheme(dynamicColor = false) {
        RestTimerBanner(
            remainingSec = remainingSec,
            totalSec = totalSec,
            onShortenClick = {},
            onExtendClick = {},
            onSkipClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun RestTimerBannerRunningPreview() {
    RestTimerBannerPreview(remainingSec = 83, totalSec = 90)
}

@PreviewLightDark
@Composable
private fun RestTimerBannerAlmostOverPreview() {
    RestTimerBannerPreview(remainingSec = 4, totalSec = 105)
}
