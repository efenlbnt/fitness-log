package com.efenlbnt.fitnesslog.ui.records

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatRecordValue
import com.efenlbnt.fitnesslog.ui.components.weightText
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

/**
 * "New personal record!" with a badge per broken record. Dismissed by its button, back or tapping outside.
 *
 * @param showConfetti Plays [Confetti] over the dialog once; off when the system animations are turned off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordCelebrationDialog(
    celebration: RecordCelebration,
    onDismiss: () -> Unit,
    showConfetti: Boolean = rememberAnimationsEnabled(),
) {
    val title = stringResource(R.string.records_celebration_title)
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            // Announced by TalkBack when the dialog appears.
            modifier = Modifier.semantics { paneTitle = title },
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Box {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = title,
                        modifier = Modifier
                            .padding(top = 16.dp, bottom = 16.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        celebration.records.forEach { record -> RecordBadge(record = record) }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 16.dp),
                    ) {
                        Text(text = stringResource(R.string.records_celebration_dismiss))
                    }
                }
                if (showConfetti) Confetti(modifier = Modifier.matchParentSize())
            }
        }
    }
}

/** Exercise name, "Est. 1RM · 100 kg" and "Previous: 95 kg" (or lb); read by TalkBack as one item. */
@Composable
private fun RecordBadge(record: RecordBadgeUi) {
    val locale = currentLocale()
    val unit = LocalWeightUnit.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = Icons.Filled.Star, contentDescription = null)
            Column {
                Text(text = record.exerciseName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(
                        R.string.records_badge_value,
                        stringResource(record.type.labelRes()),
                        weightText(formatRecordValue(record.type, record.valueKg, unit, locale)),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.records_badge_previous,
                        weightText(formatRecordValue(record.type, record.previousKg, unit, locale)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun RecordCelebrationDialogSinglePreview() {
    FitnessLogTheme(dynamicColor = false) {
        RecordCelebrationDialog(
            celebration = RecordCelebration(
                records = listOf(
                    RecordBadgeUi("Bench Press", RecordType.ESTIMATED_ONE_REP_MAX, valueKg = 100.0, previousKg = 95.0),
                ),
            ),
            onDismiss = {},
            showConfetti = false,
        )
    }
}

@PreviewLightDark
@Composable
private fun RecordCelebrationDialogAllTypesPreview() {
    FitnessLogTheme(dynamicColor = false) {
        RecordCelebrationDialog(
            celebration = RecordCelebration(
                records = listOf(
                    RecordBadgeUi("Bench Press", RecordType.HEAVIEST_WEIGHT, valueKg = 90.0, previousKg = 87.5),
                    RecordBadgeUi("Bench Press", RecordType.ESTIMATED_ONE_REP_MAX, valueKg = 105.0, previousKg = 102.5),
                    RecordBadgeUi("Bench Press", RecordType.WORKOUT_VOLUME, valueKg = 2_250.0, previousKg = 2_100.0),
                    RecordBadgeUi("Squat", RecordType.ESTIMATED_ONE_REP_MAX, valueKg = 140.0, previousKg = 135.0),
                ),
            ),
            onDismiss = {},
            showConfetti = true,
        )
    }
}
