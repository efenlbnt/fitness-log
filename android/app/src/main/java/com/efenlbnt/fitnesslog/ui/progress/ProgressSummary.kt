package com.efenlbnt.fitnesslog.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatVolume
import com.efenlbnt.fitnesslog.ui.components.weightText

@Composable
internal fun WeekSummary(uiState: ProgressUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = stringResource(R.string.progress_workouts_this_week),
                value = uiState.workoutsThisWeek.toString(),
            )
            StatTile(
                label = stringResource(R.string.progress_volume_this_week),
                value = weightText(formatVolume(uiState.volumeThisWeekKg, LocalWeightUnit.current, currentLocale())),
            )
        }
        StreakCard(
            weeks = uiState.streakWeeks,
            daysThisWeek = uiState.streakDaysThisWeek,
            targetDays = uiState.streakTargetDays,
        )
    }
}

@Composable
private fun RowScope.StatTile(label: String, value: String) {
    Card(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
    ) {
        StatText(label = label, value = value, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun StreakCard(weeks: Int, daysThisWeek: Int, targetDays: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.progress_streak_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.progress_streak_weeks, weeks, weeks),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Text(
                    text = if (daysThisWeek >= targetDays) {
                        stringResource(R.string.progress_streak_days_reached, daysThisWeek)
                    } else {
                        stringResource(R.string.progress_streak_days, daysThisWeek, targetDays)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LinearProgressIndicator(
                progress = { daysThisWeek.coerceAtMost(targetDays) / targetDays.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            if (weeks == 0) {
                Text(
                    text = stringResource(R.string.progress_streak_hint, targetDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
