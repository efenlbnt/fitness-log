package com.efenlbnt.fitnesslog.ui.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

/** Number of exercise names spelled out in the card summary; the rest are shown as "+N". */
private const val SUMMARY_NAME_COUNT = 2

/**
 * A routine as listed on the workout start screen.
 *
 * @property exerciseNames Exercise names in routine order, already resolved for the app language.
 */
data class RoutineSummaryUi(
    val id: Long,
    val name: String,
    val exerciseNames: List<String>,
)

/**
 * Card showing a routine's name, an exercise summary (e.g. "Bench Press, Squat +2") and the exercise count.
 * Tapping the card or the edit button calls [onEditClick]; the start button calls [onStartClick].
 */
@Composable
fun RoutineCard(
    routine: RoutineSummaryUi,
    onStartClick: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onEditClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = routine.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.routine_card_edit, routine.name),
                    )
                }
            }
            if (routine.exerciseNames.isNotEmpty()) {
                Text(
                    text = exerciseSummary(routine.exerciseNames),
                    modifier = Modifier.padding(end = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = pluralStringResource(
                        R.plurals.routine_card_exercise_count,
                        routine.exerciseNames.size,
                        routine.exerciseNames.size,
                    ),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val startDescription = stringResource(R.string.routine_card_start_description, routine.name)
                Button(
                    onClick = onStartClick,
                    modifier = Modifier.semantics { contentDescription = startDescription },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Text(
                        text = stringResource(R.string.routine_card_start),
                        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                    )
                }
            }
        }
    }
}

@Composable
private fun exerciseSummary(names: List<String>): String {
    val shown = names.take(SUMMARY_NAME_COUNT).joinToString(separator = ", ")
    val hiddenCount = names.size - SUMMARY_NAME_COUNT
    return if (hiddenCount > 0) stringResource(R.string.routine_card_summary_more, shown, hiddenCount) else shown
}

@PreviewLightDark
@Composable
private fun RoutineCardPreview() {
    FitnessLogTheme(dynamicColor = false) {
        RoutineCard(
            routine = RoutineSummaryUi(
                id = 1,
                name = "Push Day",
                exerciseNames = listOf("Bench Press", "Overhead Press", "Incline Dumbbell Press", "Triceps Pushdown"),
            ),
            onStartClick = {},
            onEditClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
