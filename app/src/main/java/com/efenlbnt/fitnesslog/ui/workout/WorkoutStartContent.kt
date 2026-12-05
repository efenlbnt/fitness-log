package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.CenteredLazyColumn
import com.efenlbnt.fitnesslog.ui.components.EmptyListMessage
import com.efenlbnt.fitnesslog.ui.components.ListLoadingIndicator
import com.efenlbnt.fitnesslog.ui.routines.RoutineCard
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartRoutineClicked

/** Start screen (no active workout): start an empty workout, or start / create / edit a routine. */
@Composable
internal fun WorkoutStartContent(
    uiState: WorkoutStartUiState,
    onEvent: (WorkoutStartUiEvent) -> Unit,
    onNewRoutineClick: () -> Unit,
    onEditRoutineClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    CenteredLazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "start-empty") {
            StartEmptyWorkout(enabled = !uiState.isStarting, onStartClick = { onEvent(StartClicked) })
        }
        item(key = "routines-header") {
            Row(
                modifier = Modifier.padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.workout_routines_title),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                TextButton(
                    onClick = onNewRoutineClick,
                    contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Text(
                        text = stringResource(R.string.workout_new_routine),
                        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                    )
                }
            }
        }
        when {
            uiState.isLoading -> item(key = "routines-loading") { ListLoadingIndicator() }

            uiState.routines.isEmpty() -> item(key = "routines-empty") {
                EmptyListMessage(
                    icon = Icons.AutoMirrored.Filled.List,
                    title = stringResource(R.string.workout_routines_empty_title),
                    description = stringResource(R.string.workout_routines_empty_description),
                )
            }

            else -> items(items = uiState.routines, key = { it.id }) { routine ->
                RoutineCard(
                    routine = routine,
                    onStartClick = { onEvent(StartRoutineClicked(routine.id)) },
                    onEditClick = { onEditRoutineClick(routine.id) },
                )
            }
        }
    }
}

@Composable
private fun StartEmptyWorkout(enabled: Boolean, onStartClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.workout_start_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.workout_start_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onStartClick, enabled = enabled, modifier = Modifier.padding(top = 8.dp)) {
            Text(text = stringResource(R.string.workout_start))
        }
    }
}

/** Shows [message] in a snackbar, then sends [MessageShown]. "Workout saved" offers to save it as a routine. */
@Composable
internal fun UserMessageEffect(
    message: WorkoutMessage,
    snackbarHostState: SnackbarHostState,
    onEvent: (WorkoutStartUiEvent) -> Unit,
) {
    val text = stringResource(
        when (message) {
            WorkoutMessage.WORKOUT_SAVED -> R.string.workout_message_saved
            WorkoutMessage.ROUTINE_SAVED -> R.string.workout_message_routine_saved
            WorkoutMessage.FAILED -> R.string.error_generic
        },
    )
    val actionLabel = if (message == WorkoutMessage.WORKOUT_SAVED) {
        stringResource(R.string.workout_save_as_routine)
    } else {
        null
    }
    LaunchedEffect(message) {
        val result = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = actionLabel,
            withDismissAction = actionLabel != null,
            // With an action the default would be indefinite.
            duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) onEvent(SaveAsRoutineClicked)
        onEvent(MessageShown)
    }
}
