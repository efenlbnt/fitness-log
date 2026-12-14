package com.efenlbnt.fitnesslog.ui.exercisepicker

import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseGroup

/**
 * Key under which the picker puts the chosen exercise ids (`LongArray`, in selection order) into the
 * `SavedStateHandle` of the previous back stack entry. The receiver clears it after use.
 */
const val PICKED_EXERCISE_IDS = "picked_exercise_ids"

/**
 * State of the exercise picker. The search text is [ExercisePickerViewModel.query].
 *
 * @property hasExercises `true` if the library has at least one exercise, regardless of search/filter.
 * @property groups Exercises matching the search text and [selectedMuscleGroup], as in the exercise library.
 * @property selectedIds Selected exercise ids in the order they were selected.
 */
data class ExercisePickerUiState(
    val isLoading: Boolean = true,
    val hasExercises: Boolean = false,
    val selectedMuscleGroup: MuscleGroup? = null,
    val groups: List<ExerciseGroup> = emptyList(),
    val selectedIds: List<Long> = emptyList(),
)

sealed interface ExercisePickerUiEvent {
    data class QueryChanged(val query: String) : ExercisePickerUiEvent

    /** Selects [muscleGroup] as the filter, or clears the filter if it is already selected. */
    data class MuscleGroupFilterClicked(val muscleGroup: MuscleGroup) : ExercisePickerUiEvent

    /** Selects the exercise, or deselects it if it is selected. */
    data class ExerciseToggled(val exerciseId: Long) : ExercisePickerUiEvent
}
