package com.efenlbnt.fitnesslog.ui.history

import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.ui.components.RoutineNameError
import com.efenlbnt.fitnesslog.ui.components.SetInput
import java.time.Duration
import java.time.LocalDateTime

/** Maximum length of the workout name and note in the editor; longer input is cut off. */
internal const val WORKOUT_NAME_MAX_LENGTH = 50
internal const val WORKOUT_NOTE_MAX_LENGTH = 500

/**
 * State of the workout detail screen. The texts of the editor and of the "save as routine" dialog are not part of
 * it: see [WorkoutDetailViewModel.name], [WorkoutDetailViewModel.note], [WorkoutDetailViewModel.exercises] and
 * [WorkoutDetailViewModel.routineName].
 */
sealed interface WorkoutDetailUiState {
    data object Loading : WorkoutDetailUiState

    /** The workout does not exist (anymore). */
    data object NotFound : WorkoutDetailUiState

    /**
     * @property workout The stored workout, as shown outside of edit mode.
     * @property edit Edit mode, `null` when only viewing.
     * @property saveAsRoutine The "save as routine" dialog, `null` if it is not open.
     * @property message One-off message to show in a snackbar; send [WorkoutDetailUiEvent.MessageShown] once shown.
     */
    data class Loaded(
        val workout: WorkoutDetailUi,
        val edit: WorkoutEditState? = null,
        val saveAsRoutine: RoutineNameDialog? = null,
        val message: WorkoutDetailMessage? = null,
    ) : WorkoutDetailUiState
}

/**
 * A finished workout for display. Times are in the device's time zone.
 *
 * @property volumeKg Σ(weight × reps) of its completed sets.
 */
data class WorkoutDetailUi(
    val id: Long,
    val name: String?,
    val note: String?,
    val startedAt: LocalDateTime,
    val finishedAt: LocalDateTime?,
    val duration: Duration?,
    val volumeKg: Double,
    val exercises: List<DetailExerciseUi>,
)

/** An exercise of the workout; [name] is already resolved for the app language. */
data class DetailExerciseUi(
    val workoutExerciseId: Long,
    val name: String,
    val type: ExerciseType,
    val volumeKg: Double,
    val sets: List<WorkoutSet>,
)

/**
 * Edit mode.
 *
 * @property missingFields Required fields that are empty, by [EditSetRow.key]; set when saving, a field's error is
 * cleared when it is edited.
 * @property isSaving `true` while the edits are being saved; saving again is ignored meanwhile.
 * @property showDiscardDialog Asks before leaving edit mode with unsaved changes.
 */
data class WorkoutEditState(
    val missingFields: Map<Long, Set<SetField>> = emptyMap(),
    val isSaving: Boolean = false,
    val showDiscardDialog: Boolean = false,
)

/** An exercise in edit mode; [name] is already resolved for the app language. */
data class EditExerciseRow(
    val workoutExerciseId: Long,
    val name: String,
    val type: ExerciseType,
    val sets: List<EditSetRow>,
)

/**
 * A set in edit mode. Every set of a finished workout is completed, so there is no check box.
 *
 * @property key The set id for stored sets, a negative number for sets added while editing.
 * @property input Field texts exactly as typed.
 */
data class EditSetRow(val key: Long, val input: SetInput = SetInput())

/**
 * The "save as routine" dialog.
 *
 * @property nameError Set when saving with an invalid name; cleared when the name changes.
 */
data class RoutineNameDialog(val nameError: RoutineNameError? = null)

enum class WorkoutDetailMessage {
    ROUTINE_SAVED,

    /** Saving the edits failed because no set is left; deleting is done from the menu. */
    NO_SETS,

    /** Saving the edits failed because of empty required fields, which are marked. */
    MISSING_VALUES,

    /** Saving (the edits or the routine) failed unexpectedly; nothing was written. */
    FAILED,
}
