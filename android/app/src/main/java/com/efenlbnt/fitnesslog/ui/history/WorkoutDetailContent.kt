package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.ui.components.CenteredLazyColumn
import com.efenlbnt.fitnesslog.ui.components.HeaderCell
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.SetTableRow
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatDuration
import com.efenlbnt.fitnesslog.ui.components.formatWeight
import com.efenlbnt.fitnesslog.ui.components.weightColumnLabel

internal val SetNumberColumnWidth = 48.dp
private val SetRowMinHeight = 40.dp

/** Read-only workout: date, times, duration, volume, note and a set table per exercise. */
@Composable
internal fun WorkoutDetailContent(workout: WorkoutDetailUi, modifier: Modifier = Modifier) {
    CenteredLazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "summary") { WorkoutSummary(workout = workout) }
        workout.note?.let { note ->
            item(key = "note") { WorkoutNote(note = note) }
        }
        items(items = workout.exercises, key = { it.workoutExerciseId }) { exercise ->
            DetailExerciseCard(exercise = exercise)
        }
    }
}

@Composable
private fun WorkoutSummary(workout: WorkoutDetailUi) {
    val locale = currentLocale()
    val start = formatTime(workout.startedAt, locale)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = formatFullDate(workout.startedAt, locale), style = MaterialTheme.typography.titleMedium)
        Text(
            text = workout.finishedAt?.let {
                stringResource(R.string.workout_detail_time_range, start, formatTime(it, locale))
            } ?: start,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            workout.duration?.let {
                StatTile(
                    label = stringResource(R.string.workout_detail_duration),
                    value = durationText(it),
                    modifier = Modifier.weight(1f),
                )
            }
            StatTile(
                label = stringResource(R.string.workout_detail_volume),
                value = if (workout.volumeKg > 0) {
                    volumeText(workout.volumeKg)
                } else {
                    stringResource(R.string.workout_previous_none)
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun WorkoutNote(note: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.workout_detail_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = note, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun DetailExerciseCard(exercise: DetailExerciseUi) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = exercise.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            if (exercise.volumeKg > 0) {
                Text(
                    text = volumeText(exercise.volumeKg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SetTableHeader(type = exercise.type)
        exercise.sets.forEachIndexed { index, set ->
            DetailSetRow(number = index + 1, set = set, type = exercise.type)
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Header of a set table: "Set", then "kg"/"+kg" (or lb) and "Reps" or the duration (one column, or with
 * [splitDuration] the minutes and seconds columns of the editor), then [trailingWidth] of empty space for row
 * actions.
 */
@Composable
internal fun SetTableHeader(type: ExerciseType, splitDuration: Boolean = false, trailingWidth: Dp = 0.dp) {
    SetTableRow {
        HeaderCell(
            text = stringResource(R.string.workout_column_set),
            modifier = Modifier.width(SetNumberColumnWidth),
        )
        when (type) {
            ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS -> {
                HeaderCell(text = weightColumnLabel(type), modifier = Modifier.weight(1f))
                HeaderCell(text = stringResource(R.string.workout_column_reps), modifier = Modifier.weight(1f))
            }

            ExerciseType.DURATION -> if (splitDuration) {
                HeaderCell(text = stringResource(R.string.workout_column_minutes), modifier = Modifier.weight(1f))
                HeaderCell(text = stringResource(R.string.workout_column_seconds), modifier = Modifier.weight(1f))
            } else {
                HeaderCell(
                    text = stringResource(R.string.workout_detail_column_duration),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (trailingWidth > 0.dp) Spacer(modifier = Modifier.width(trailingWidth))
    }
}

/** Values as in the active workout: weight with the locale's decimal separator, "+" for added weight, m:ss. */
@Composable
private fun DetailSetRow(number: Int, set: WorkoutSet, type: ExerciseType) {
    val locale = currentLocale()
    val unit = LocalWeightUnit.current
    val none = stringResource(R.string.workout_previous_none)
    SetTableRow(
        modifier = Modifier
            .heightIn(min = SetRowMinHeight)
            .semantics(mergeDescendants = true) {},
    ) {
        SetCell(text = number.toString(), modifier = Modifier.width(SetNumberColumnWidth))
        when (type) {
            ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS -> {
                val weight = set.weightKg?.takeIf { type == ExerciseType.WEIGHT_REPS || it > 0 }?.let {
                    val formatted = formatWeight(it, unit, locale)
                    if (type == ExerciseType.BODYWEIGHT_REPS) "+$formatted" else formatted
                }
                SetCell(text = weight ?: none, modifier = Modifier.weight(1f))
                SetCell(text = set.reps?.toString() ?: none, modifier = Modifier.weight(1f))
            }

            ExerciseType.DURATION ->
                SetCell(text = set.durationSec?.let(::formatDuration) ?: none, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SetCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
}
