package com.efenlbnt.fitnesslog.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.CenteredLazyColumn
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.ScrollableCenteredBox
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import java.time.LocalDate

/** The progress tab, connected to [ProgressViewModel]. */
@Composable
fun ProgressScreen(modifier: Modifier = Modifier, viewModel: ProgressViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProgressScreen(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(uiState: ProgressUiState, onEvent: (ProgressUiEvent) -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(text = stringResource(R.string.progress_title)) }) },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .fillMaxSize()
        when {
            uiState.isLoading -> Box(contentModifier)

            !uiState.hasData -> ScrollableCenteredBox(modifier = contentModifier) {
                PlaceholderContent(
                    icon = Icons.Filled.Star,
                    title = stringResource(R.string.progress_empty_title),
                    description = stringResource(R.string.progress_empty_description),
                )
            }

            else -> CenteredLazyColumn(
                modifier = contentModifier,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "summary") { WeekSummary(uiState) }
                item(key = "volume") { WeeklyVolumeSection(uiState.weeklyVolumes) }
                item(key = "one-rep-max") { OneRepMaxSection(uiState = uiState, onEvent = onEvent) }
                uiState.records?.let { records ->
                    item(key = "records") { RecordsSection(records) }
                }
            }
        }
    }
}

private val previewToday = LocalDate.of(2026, 12, 4)

private val previewState = ProgressUiState(
    isLoading = false,
    workoutsThisWeek = 3,
    volumeThisWeekKg = 4_250.0,
    streakWeeks = 5,
    streakDaysThisWeek = 2,
    weeklyVolumes = listOf(3_100, 0, 3_900, 4_400, 3_600, 4_800, 5_100, 2_200, 5_400, 5_900, 6_200, 4_250)
        .mapIndexed { index, kg -> DatedValue(previewToday.minusWeeks(11L - index), kg.toDouble()) },
    exercises = listOf(ExerciseOption(1, "Bench Press"), ExerciseOption(2, "Squat")),
    selectedExerciseId = 1,
    oneRepMaxHistory = listOf(92.5, 95.0, 94.0, 97.5, 100.0, 99.0, 102.5, 105.0)
        .mapIndexed { index, kg -> DatedValue(previewToday.minusDays(7L * (7 - index)), kg) },
    records = ExerciseRecords(
        heaviestWeight = DatedValue(previewToday, 90.0),
        estimatedOneRepMax = DatedValue(previewToday, 105.0),
        workoutVolume = DatedValue(previewToday.minusWeeks(2), 3_240.0),
    ),
)

@PreviewLightDark
@Composable
private fun ProgressScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            ProgressScreen(uiState = previewState, onEvent = {})
        }
    }
}

@PreviewWideLightDark
@Composable
private fun ProgressScreenWidePreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            ProgressScreen(uiState = previewState, onEvent = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun ProgressScreenEmptyPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            ProgressScreen(uiState = ProgressUiState(isLoading = false), onEvent = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun ProgressScreenNoWeightRepsPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            ProgressScreen(
                uiState = previewState.copy(
                    exercises = emptyList(),
                    selectedExerciseId = null,
                    oneRepMaxHistory = emptyList(),
                    records = null,
                ),
                onEvent = {},
            )
        }
    }
}
