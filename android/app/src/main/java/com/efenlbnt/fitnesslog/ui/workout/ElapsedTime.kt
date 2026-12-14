package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.efenlbnt.fitnesslog.R
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.delay

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L

/** Time since [startedAt], updated every second: "12:05" or "1:02:03". */
@Composable
internal fun ElapsedTime(startedAt: Instant, modifier: Modifier = Modifier) {
    val now by produceState(initialValue = Instant.now()) {
        while (true) {
            delay(MILLIS_PER_SECOND - System.currentTimeMillis() % MILLIS_PER_SECOND)
            value = Instant.now()
        }
    }
    val text = formatElapsed(Duration.between(startedAt, now).seconds.coerceAtLeast(0))
    val description = stringResource(R.string.workout_elapsed, text)
    Text(
        text = text,
        modifier = modifier.semantics { contentDescription = description },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun formatElapsed(totalSeconds: Long): String {
    val hours = totalSeconds / SECONDS_PER_HOUR
    val minutes = totalSeconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}
