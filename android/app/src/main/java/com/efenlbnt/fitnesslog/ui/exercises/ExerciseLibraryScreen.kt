package com.efenlbnt.fitnesslog.ui.exercises

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.ui.components.PlaceholderContent
import com.efenlbnt.fitnesslog.ui.components.PreviewWideLightDark
import com.efenlbnt.fitnesslog.ui.components.ScrollableCenteredBox
import com.efenlbnt.fitnesslog.ui.components.centeredContentWidth
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.AddClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.ExerciseClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.MuscleGroupFilterClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.QueryChanged
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme

@Composable
fun ExerciseLibraryRoute(
    modifier: Modifier = Modifier,
    viewModel: ExerciseLibraryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseLibraryScreen(
        uiState = uiState,
        query = viewModel.query,
        editorName = viewModel.editorName,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

/**
 * @param query Search field text and [editorName] the editor's name field text. They are passed separately from
 * [uiState] because text fields must be fed from state that updates synchronously with typing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    uiState: ExerciseLibraryUiState,
    query: String,
    editorName: String,
    onEvent: (ExerciseLibraryUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    uiState.userMessage?.let { userMessage ->
        val text = stringResource(userMessage.message.textRes())
        // A new message (new id) cancels this effect, which dismisses the snackbar still on screen.
        LaunchedEffect(userMessage) {
            snackbarHostState.showSnackbar(text)
            onEvent(MessageShown(userMessage.id))
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(text = stringResource(R.string.exercises_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEvent(AddClicked) }) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.exercises_add))
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                    description = stringResource(R.string.exercises_empty_description),
                )
            }

            else -> Column(modifier = contentModifier.centeredContentWidth()) {
                ExerciseSearchField(
                    query = query,
                    onQueryChange = { onEvent(QueryChanged(it)) },
                )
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
                    ExerciseList(
                        groups = uiState.groups,
                        onExerciseClick = { onEvent(ExerciseClicked(it)) },
                    )
                }
            }
        }
    }

    ExerciseEditorSheet(state = uiState.editor, name = editorName, onEvent = onEvent)
}

private val previewGroups = listOf(
    ExerciseGroup(
        muscleGroup = MuscleGroup.CHEST,
        exercises = listOf(
            ExerciseListItem(id = 1, displayName = "Bench Press", equipment = Equipment.BARBELL, isCustom = false),
            ExerciseListItem(id = 2, displayName = "Cable Fly", equipment = Equipment.CABLE, isCustom = false),
            ExerciseListItem(id = 3, displayName = "Floor Press", equipment = Equipment.DUMBBELL, isCustom = true),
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
private fun ExerciseLibraryScreenPreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExerciseLibraryScreen(
            uiState = ExerciseLibraryUiState(isLoading = false, hasExercises = true, groups = previewGroups),
            query = "",
            editorName = "",
            onEvent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ExerciseLibraryScreenNoResultsPreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExerciseLibraryScreen(
            uiState = ExerciseLibraryUiState(
                isLoading = false,
                hasExercises = true,
                selectedMuscleGroup = MuscleGroup.CHEST,
            ),
            query = "squat",
            editorName = "",
            onEvent = {},
        )
    }
}

@PreviewWideLightDark
@Composable
private fun ExerciseLibraryScreenWidePreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExerciseLibraryScreen(
            uiState = ExerciseLibraryUiState(isLoading = false, hasExercises = true, groups = previewGroups),
            query = "",
            editorName = "",
            onEvent = {},
        )
    }
}

@PreviewWideLightDark
@Composable
private fun ExerciseLibraryScreenNoResultsWidePreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExerciseLibraryScreen(
            uiState = ExerciseLibraryUiState(isLoading = false, hasExercises = true),
            query = "squat",
            editorName = "",
            onEvent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ExerciseLibraryScreenEmptyPreview() {
    FitnessLogTheme(dynamicColor = false) {
        ExerciseLibraryScreen(
            uiState = ExerciseLibraryUiState(isLoading = false, hasExercises = false),
            query = "",
            editorName = "",
            onEvent = {},
        )
    }
}
