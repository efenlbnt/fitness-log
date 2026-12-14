package com.efenlbnt.fitnesslog.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ProgressRange
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatEstimatedKg
import com.efenlbnt.fitnesslog.ui.components.formatVolume
import com.efenlbnt.fitnesslog.ui.components.rememberSyncedTextFieldState
import com.efenlbnt.fitnesslog.ui.components.weightText
import com.efenlbnt.fitnesslog.ui.components.weightUnitSymbol
import com.efenlbnt.fitnesslog.ui.progress.ProgressUiEvent.ExerciseSelected
import com.efenlbnt.fitnesslog.ui.progress.ProgressUiEvent.RangeSelected

private val CHART_HEIGHT = 200.dp

@Composable
internal fun WeeklyVolumeSection(weeks: List<DatedValue>) {
    SectionCard(
        title = stringResource(R.string.progress_volume_chart_title),
        subtitle = stringResource(R.string.progress_volume_chart_subtitle_in_unit, weightUnitSymbol()),
    ) {
        if (weeks.none { it.valueKg > 0 }) {
            SectionMessage(stringResource(R.string.progress_volume_chart_empty))
        } else {
            val locale = currentLocale()
            val unit = LocalWeightUnit.current
            val description = stringResource(
                R.string.progress_volume_chart_description_with_unit,
                weightText(formatVolume(weeks.maxOf { it.valueKg }, unit, locale)),
                weightText(formatVolume(weeks.last().valueKg, unit, locale)),
            )
            WeeklyVolumeChart(
                weeks = weeks,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CHART_HEIGHT)
                    .semantics { contentDescription = description },
            )
        }
    }
}

@Composable
internal fun OneRepMaxSection(uiState: ProgressUiState, onEvent: (ProgressUiEvent) -> Unit) {
    SectionCard(
        title = stringResource(R.string.progress_one_rep_max_title),
        subtitle = stringResource(R.string.progress_one_rep_max_subtitle_in_unit, weightUnitSymbol())
            .takeIf { uiState.exercises.isNotEmpty() },
    ) {
        val selected = uiState.exercises.find { it.id == uiState.selectedExerciseId }
        if (selected == null) {
            SectionMessage(stringResource(R.string.progress_one_rep_max_no_exercises))
            return@SectionCard
        }
        ExercisePicker(
            exercises = uiState.exercises,
            selected = selected,
            onSelect = { onEvent(ExerciseSelected(it)) },
        )
        RangeChips(selected = uiState.range, onSelect = { onEvent(RangeSelected(it)) })
        val history = uiState.oneRepMaxHistory
        when {
            history.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CHART_HEIGHT),
                contentAlignment = Alignment.Center,
            ) {
                SectionMessage(stringResource(R.string.progress_range_empty))
            }

            else -> {
                val locale = currentLocale()
                val unit = LocalWeightUnit.current
                val description = stringResource(
                    R.string.progress_one_rep_max_chart_description_with_unit,
                    selected.displayName,
                    weightText(formatEstimatedKg(history.first().valueKg, unit, locale)),
                    weightText(formatEstimatedKg(history.last().valueKg, unit, locale)),
                    weightText(formatEstimatedKg(history.maxOf { it.valueKg }, unit, locale)),
                )
                OneRepMaxChart(
                    points = history,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT)
                        .semantics { contentDescription = description },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePicker(exercises: List<ExerciseOption>, selected: ExerciseOption, onSelect: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            state = rememberSyncedTextFieldState(selected.displayName, onTextChange = {}),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            readOnly = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            label = { Text(text = stringResource(R.string.progress_exercise_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            exercises.forEach { exercise ->
                DropdownMenuItem(
                    text = { Text(text = exercise.displayName) },
                    onClick = {
                        expanded = false
                        onSelect(exercise.id)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun RangeChips(selected: ProgressRange, onSelect: (ProgressRange) -> Unit) {
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProgressRange.entries.forEach { range ->
            val description = stringResource(range.descriptionRes)
            FilterChip(
                selected = range == selected,
                onClick = { onSelect(range) },
                label = { Text(text = stringResource(range.labelRes)) },
                modifier = Modifier.semantics { contentDescription = description },
            )
        }
    }
}

private val ProgressRange.labelRes: Int
    get() = when (this) {
        ProgressRange.MONTH -> R.string.progress_range_month
        ProgressRange.THREE_MONTHS -> R.string.progress_range_three_months
        ProgressRange.YEAR -> R.string.progress_range_year
        ProgressRange.ALL -> R.string.progress_range_all
    }

private val ProgressRange.descriptionRes: Int
    get() = when (this) {
        ProgressRange.MONTH -> R.string.progress_range_month_description
        ProgressRange.THREE_MONTHS -> R.string.progress_range_three_months_description
        ProgressRange.YEAR -> R.string.progress_range_year_description
        ProgressRange.ALL -> R.string.progress_range_all_description
    }
