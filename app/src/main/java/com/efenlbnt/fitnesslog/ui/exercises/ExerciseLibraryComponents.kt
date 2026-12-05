package com.efenlbnt.fitnesslog.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.ui.components.rememberSyncedTextFieldState

/** Room for the FAB (56dp) plus its 16dp margins, so the last row is not covered. */
private val ListBottomPadding = 88.dp

@Composable
internal fun ExerciseSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        state = rememberSyncedTextFieldState(query, onQueryChange),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(text = stringResource(R.string.exercises_search_placeholder)) },
        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.exercises_search_clear),
                    )
                }
            }
        } else {
            null
        },
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        // Results update while typing; the search action only hides the keyboard.
        onKeyboardAction = { keyboardController?.hide() },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@Composable
internal fun MuscleGroupFilterRow(
    selected: MuscleGroup?,
    onClick: (MuscleGroup) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = MuscleGroup.entries, key = { it.name }) { muscleGroup ->
            val isSelected = muscleGroup == selected
            FilterChip(
                selected = isSelected,
                onClick = { onClick(muscleGroup) },
                label = { Text(text = stringResource(muscleGroup.labelRes())) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
internal fun ExerciseList(
    groups: List<ExerciseGroup>,
    onExerciseClick: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = ListBottomPadding),
    ) {
        groups.forEach { group ->
            stickyHeader(key = "header-${group.muscleGroup.name}", contentType = "header") {
                MuscleGroupHeader(muscleGroup = group.muscleGroup)
            }
            items(items = group.exercises, key = { it.id }, contentType = { "exercise" }) { exercise ->
                ExerciseRow(exercise = exercise, onClick = { onExerciseClick(exercise.id) })
            }
        }
    }
}

@Composable
private fun MuscleGroupHeader(muscleGroup: MuscleGroup) {
    Surface(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(muscleGroup.labelRes()),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Only custom exercises are clickable (to edit); built-in ones are read-only. */
@Composable
private fun ExerciseRow(
    exercise: ExerciseListItem,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = if (exercise.isCustom) {
            Modifier.clickable(onClickLabel = stringResource(R.string.exercises_edit_action), onClick = onClick)
        } else {
            Modifier
        },
        supportingContent = { Text(text = stringResource(exercise.equipment.labelRes())) },
        trailingContent = if (exercise.isCustom) {
            { CustomExerciseLabel() }
        } else {
            null
        },
    ) {
        Text(text = exercise.displayName)
    }
}

@Composable
private fun CustomExerciseLabel() {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = stringResource(R.string.exercises_custom_label),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
