package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.CenteredLazyColumn
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ErrorShown

/* Parts of the workout tab while a workout is in progress. */

/** Shows the generic error in a snackbar, then sends [ErrorShown]. */
@Composable
internal fun WriteErrorEffect(snackbarHostState: SnackbarHostState, onEvent: (ActiveWorkoutUiEvent) -> Unit) {
    val text = stringResource(R.string.error_generic)
    LaunchedEffect(Unit) {
        snackbarHostState.showSnackbar(message = text)
        onEvent(ErrorShown)
    }
}

@Composable
internal fun WorkoutMenu(onDiscardClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.workout_more_options),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_discard)) },
                onClick = {
                    expanded = false
                    onDiscardClick()
                },
                leadingIcon = { Icon(imageVector = Icons.Filled.Delete, contentDescription = null) },
            )
        }
    }
}

@Composable
internal fun ActiveWorkoutContent(
    exercises: List<ActiveExerciseUi>,
    setInputs: Map<Long, SetInput>,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
    onAddExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CenteredLazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(items = exercises, key = { it.workoutExerciseId }) { exercise ->
            ExerciseCard(exercise = exercise, setInputs = setInputs, onEvent = onEvent)
        }
        item(key = "add-exercises") {
            Button(onClick = onAddExercisesClick, modifier = Modifier.fillMaxWidth()) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Text(text = stringResource(R.string.workout_add_exercises), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Centered icon, title, description and a call-to-action button. */
@Composable
internal fun WorkoutMessage(
    icon: ImageVector,
    title: String,
    description: String,
    buttonText: String,
    buttonEnabled: Boolean,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onButtonClick, enabled = buttonEnabled, modifier = Modifier.padding(top = 16.dp)) {
            Text(text = buttonText)
        }
    }
}
