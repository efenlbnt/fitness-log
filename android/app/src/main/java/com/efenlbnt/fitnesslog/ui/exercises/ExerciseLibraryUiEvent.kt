package com.efenlbnt.fitnesslog.ui.exercises

import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup

/** User actions on the exercise library screen and its add/edit sheet. */
sealed interface ExerciseLibraryUiEvent {
    data class QueryChanged(val query: String) : ExerciseLibraryUiEvent

    /** Selects [muscleGroup] as the filter, or clears the filter if it is already selected. */
    data class MuscleGroupFilterClicked(val muscleGroup: MuscleGroup) : ExerciseLibraryUiEvent

    /** Opens the editor for a new custom exercise. */
    data object AddClicked : ExerciseLibraryUiEvent

    /** Opens the editor for the exercise if it is custom; built-in exercises are read-only and ignored. */
    data class ExerciseClicked(val exerciseId: Long) : ExerciseLibraryUiEvent

    data class EditorNameChanged(val name: String) : ExerciseLibraryUiEvent

    data class EditorMuscleGroupChanged(val muscleGroup: MuscleGroup) : ExerciseLibraryUiEvent

    data class EditorEquipmentChanged(val equipment: Equipment) : ExerciseLibraryUiEvent

    data class EditorTypeChanged(val type: ExerciseType) : ExerciseLibraryUiEvent

    /** Validates the form; if valid, saves the exercise and closes the editor. */
    data object EditorSaveClicked : ExerciseLibraryUiEvent

    /** Deletes (or archives, if used) the exercise being edited and closes the editor. */
    data object EditorDeleteClicked : ExerciseLibraryUiEvent

    data object EditorDismissed : ExerciseLibraryUiEvent

    /**
     * The message with [messageId] has been shown; clears [ExerciseLibraryUiState.userMessage] unless a newer
     * message has replaced it meanwhile.
     */
    data class MessageShown(val messageId: Long) : ExerciseLibraryUiEvent
}
