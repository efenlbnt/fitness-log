package com.efenlbnt.fitnesslog.ui.exercises

import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup

/** Maximum length of a custom exercise name, after trimming. */
const val EXERCISE_NAME_MAX_LENGTH = 50

/**
 * State of the exercise library screen.
 *
 * @property isLoading `true` until the first list of exercises arrives.
 * @property hasExercises `true` if the library has at least one (non-archived) exercise, regardless of search/filter.
 * The search text is not part of this state: it is [ExerciseLibraryViewModel.query].
 *
 * @property groups Exercises matching the search text and [selectedMuscleGroup], grouped in [MuscleGroup] order.
 * Empty while [hasExercises] is `true` means "no results".
 * @property editor Add/edit sheet state; `null` when the sheet is closed.
 * @property userMessage One-off message to show (e.g. in a snackbar); send [ExerciseLibraryUiEvent.MessageShown]
 * with its id once it has been shown.
 */
data class ExerciseLibraryUiState(
    val isLoading: Boolean = true,
    val hasExercises: Boolean = false,
    val selectedMuscleGroup: MuscleGroup? = null,
    val groups: List<ExerciseGroup> = emptyList(),
    val editor: ExerciseEditorState? = null,
    val userMessage: ExerciseLibraryUserMessage? = null,
)

/** Exercises of one muscle group, sorted by [ExerciseListItem.displayName]. */
data class ExerciseGroup(
    val muscleGroup: MuscleGroup,
    val exercises: List<ExerciseListItem>,
)

/** A library row. [displayName] is already resolved for the app language. */
data class ExerciseListItem(
    val id: Long,
    val displayName: String,
    val equipment: Equipment,
    val isCustom: Boolean,
)

/** Whether the editor creates a new custom exercise or edits an existing one. */
sealed interface ExerciseEditorMode {
    data object Add : ExerciseEditorMode

    data class Edit(val exerciseId: Long) : ExerciseEditorMode
}

/**
 * Form state of the add/edit custom exercise sheet. Errors are set when saving and cleared when the
 * corresponding field changes. The name text is [ExerciseLibraryViewModel.editorName].
 */
data class ExerciseEditorState(
    val mode: ExerciseEditorMode,
    val muscleGroup: MuscleGroup? = null,
    val equipment: Equipment? = null,
    val type: ExerciseType = ExerciseType.WEIGHT_REPS,
    val nameError: ExerciseNameError? = null,
    val isMuscleGroupMissing: Boolean = false,
    val isEquipmentMissing: Boolean = false,
)

enum class ExerciseNameError {
    /** Empty after trimming. */
    BLANK,

    /** Longer than [EXERCISE_NAME_MAX_LENGTH] after trimming. */
    TOO_LONG,

    /** Matches the name (English or Turkish) of another active exercise, ignoring case and Turkish dotted/dotless i. */
    DUPLICATE,
}

/** One-off messages shown to the user. */
enum class ExerciseLibraryMessage {
    EXERCISE_DELETED,
    EXERCISE_ARCHIVED,

    /** Saving or deleting an exercise failed. */
    GENERIC_ERROR,
}

/**
 * A [message] waiting to be shown. Every message gets a new [id], so the same message twice in a row (e.g. two
 * deletions while the first snackbar is still visible) is still a new state and is shown again.
 */
data class ExerciseLibraryUserMessage(val message: ExerciseLibraryMessage, val id: Long)
