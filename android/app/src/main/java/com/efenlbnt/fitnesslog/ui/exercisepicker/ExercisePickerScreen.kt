package com.efenlbnt.fitnesslog.ui.exercisepicker

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.ScrollableCenteredBox
import com.efenlbnt.fitnesslog.ui.components.centeredContentWidth
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.ExerciseToggled
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.MuscleGroupFilterClicked
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.QueryChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseGroup
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseListItem
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseSearchField
import com.efenlbnt.fitnesslog.ui.exercises.MuscleGroupFilterRow
import com.efenlbnt.fitnesslog.ui.exercises.labelRes
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

/**
 * The exercise picker, connected to [ExercisePickerViewModel].
 *
 * @param onExercisesPicked Called with the selected exercise ids, in selection order.
 */
@Composable
fun ExercisePickerScreen(
    onCloseClick: () -> Unit,
    onExercisesPicked: (LongArray) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExercisePickerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExercisePickerScreen(
        uiState = uiState,
        query = viewModel.query,
        onEvent = viewModel::onEvent,
        onCloseClick = onCloseClick,
        onAddClick = { onExercisesPicked(uiState.selectedIds.toLongArray()) },
        modifier = modifier,
    )
}

/** @param query Search field text, passed separately from [uiState] (see [ExercisePickerViewModel.query]). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerScreen(
    uiState: ExercisePickerUiState,
    query: String,
    onEvent: (ExercisePickerUiEvent) -> Unit,
    onCloseClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.exercise_picker_title)) },
                navigationIcon = {
                    IconButton(onClick = onCloseClick) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.exercise_picker_close),
                        )
                    }
                },
            )
        },
        bottomBar = {
            val count = uiState.selectedIds.size
            // Keeps the add button above the keyboard while searching.
            Surface(tonalElevation = 3.dp, modifier = Modifier.imePadding()) {
                Button(
                    onClick = onAddClick,
                    enabled = count > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Text(
                        text = if (count > 0) {
                            stringResource(R.string.exercise_picker_add_count, count)
                        } else {
                            stringResource(R.string.exercise_picker_add)
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .fillMaxSize()
        when {
            uiState.isLoading -> Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            !uiState.hasExercises -> ScrollableCenteredBox(modifier = contentModifier) {
                PlaceholderContent(
                    icon = Icons.AutoMirrored.Filled.List,
                    title = stringResource(R.string.exercises_empty_title),
                    description = stringResource(R.string.exercise_picker_empty_description),
                )
            }

            else -> Column(modifier = contentModifier.centeredContentWidth()) {
                ExerciseSearchField(query = query, onQueryChange = { onEvent(QueryChanged(it)) })
                MuscleGroupFilterRow(
                    selected = uiState.selectedMuscleGroup,
                    onClick = { onEvent(MuscleGroupFilterClicked(it)) },
                )
                if (uiState.groups.isEmpty()) {
                    ScrollableCenteredBox {
                        PlaceholderContent(
                            icon = Icons.Filled.Search,
                            title = stringResource(R.string.exercises_no_results_title),
                            description = stringResource(R.string.exercises_no_results_description),
                        )
                    }
                } else {
                    PickerList(
                        groups = uiState.groups,
                        selectedIds = uiState.selectedIds,
                        onToggle = { onEvent(ExerciseToggled(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerList(
    groups: List<ExerciseGroup>,
    selectedIds: List<Long>,
    onToggle: (Long) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        groups.forEach { group ->
            stickyHeader(key = "header-${group.muscleGroup.name}", contentType = "header") {
                Surface(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(group.muscleGroup.labelRes()),
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            items(items = group.exercises, key = { it.id }, contentType = { "exercise" }) { exercise ->
                PickerRow(
                    exercise = exercise,
                    selected = exercise.id in selectedIds,
                    onToggle = { onToggle(exercise.id) },
                )
            }
        }
    }
}

@Composable
private fun PickerRow(
    exercise: ExerciseListItem,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    ListItem(
        modifier = Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() }),
        leadingContent = { Checkbox(checked = selected, onCheckedChange = null) },
        supportingContent = { Text(text = stringResource(exercise.equipment.labelRes())) },
    ) {
        Text(text = exercise.displayName)
    }
}

private val previewGroups = listOf(
    ExerciseGroup(
        muscleGroup = MuscleGroup.CHEST,
        exercises = listOf(
            ExerciseListItem(id = 1, displayName = "Bench Press", equipment = Equipment.BARBELL, isCustom = false),
            ExerciseListItem(id = 2, displayName = "Cable Fly", equipment = Equipment.CABLE, isCustom = false),
        ),
    ),
    ExerciseGroup(
        muscleGroup = MuscleGroup.BACK,
        exercises = listOf(
            ExerciseListItem(id = 4, displayName = "Deadlift", equipment = Equipment.BARBELL, isCustom = false),
            ExerciseListItem(id = 5, displayName = "Pull-up", equipment = Equipment.BODYWEIGHT, isCustom = false),
        ),
    ),
)

@PreviewLightDark
@Composable
private fun ExercisePickerScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExercisePickerScreen(
            uiState = ExercisePickerUiState(
                isLoading = false,
                hasExercises = true,
                groups = previewGroups,
                selectedIds = listOf(5, 1),
            ),
            query = "",
            onEvent = {},
            onCloseClick = {},
            onAddClick = {},
        )
    }
}

@PreviewWideLightDark
@Composable
private fun ExercisePickerScreenWidePreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExercisePickerScreen(
            uiState = ExercisePickerUiState(
                isLoading = false,
                hasExercises = true,
                groups = previewGroups,
                selectedIds = listOf(5, 1),
            ),
            query = "",
            onEvent = {},
            onCloseClick = {},
            onAddClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ExercisePickerScreenEmptyPreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExercisePickerScreen(
            uiState = ExercisePickerUiState(isLoading = false, hasExercises = false),
            query = "",
            onEvent = {},
            onCloseClick = {},
            onAddClick = {},
        )
    }
}
