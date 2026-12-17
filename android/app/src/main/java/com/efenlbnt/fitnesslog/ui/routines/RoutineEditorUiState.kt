package com.efenlbnt.fitnesslog.ui.routines

import com.efenlbnt.fitnesslog.domain.model.DEFAULT_REST_SEC
import com.efenlbnt.fitnesslog.domain.model.RoutineLimits
import com.efenlbnt.fitnesslog.ui.components.RoutineNameError

/** Allowed target sets per routine exercise; a newly added exercise gets [DEFAULT_TARGET_SETS]. */
internal val TARGET_SETS_RANGE = RoutineLimits.TARGET_SETS
internal const val DEFAULT_TARGET_SETS = 3

/** Allowed target reps; an empty field means "no target". */
internal val TARGET_REPS_RANGE = RoutineLimits.TARGET_REPS

/** Allowed rest time in seconds; an empty field means the default rest time from the settings. */
internal val REST_SEC_RANGE = RoutineLimits.REST_SEC

private const val MAX_NUMBER_DIGITS = 3

/** Text the reps and rest fields take: at most [MAX_NUMBER_DIGITS] digits; the range is checked by the row. */
internal fun isNumberFieldText(text: CharSequence): Boolean =
    text.length <= MAX_NUMBER_DIGITS && text.all { it in '0'..'9' }

/**
 * State of the routine editor. The name and the exercise rows are not part of it: see
 * [RoutineEditorViewModel.name] and [RoutineEditorViewModel.exercises].
 *
 * @property isNew `true` when creating a routine; the delete action is only offered for existing ones.
 * @property isLoading `true` while the routine to edit is being read.
 * @property isMissing The routine to edit does not exist (anymore), e.g. it was deleted.
 * @property nameError Set when saving with an invalid name; cleared when the name changes.
 * @property showNoExercisesError Set when saving without exercises; cleared when exercises are added.
 * @property dialog Confirmation dialog to show, `null` if none.
 * @property isSaving `true` while the routine is being saved or deleted; saving again is ignored meanwhile.
 * @property isClosed The editor is done (saved, deleted or left); the screen should navigate back.
 * @property writeFailed Saving or deleting failed unexpectedly and the editor stays open; show a message once, then
 * send [RoutineEditorUiEvent.ErrorShown].
 * @property defaultRestSec Rest time from the settings, used for rows with an empty rest field (shown as placeholder).
 */
data class RoutineEditorUiState(
    val isNew: Boolean,
    val isLoading: Boolean = false,
    val isMissing: Boolean = false,
    val nameError: RoutineNameError? = null,
    val showNoExercisesError: Boolean = false,
    val dialog: RoutineEditorDialog? = null,
    val isSaving: Boolean = false,
    val isClosed: Boolean = false,
    val writeFailed: Boolean = false,
    val defaultRestSec: Int = DEFAULT_REST_SEC,
)

sealed interface RoutineEditorDialog {
    /** Asks before deleting the routine being edited. */
    data object ConfirmDelete : RoutineEditorDialog

    /** Asks before leaving with unsaved changes. */
    data object DiscardChanges : RoutineEditorDialog
}

/**
 * An exercise row of the editor, in the order shown.
 *
 * @property key Unique within the editor (the same exercise may be added twice); stable while reordering.
 * @property name Exercise name, already resolved for the app language.
 * @property showsReps `false` for duration exercises: they have no target reps, so the field is hidden and
 * nothing is saved for it.
 * @property reps Target reps field text as typed (digits only); empty means no target.
 * @property rest Rest time field text in seconds as typed (digits only); empty means the default rest time.
 */
data class RoutineExerciseRow(
    val key: Long,
    val exerciseId: Long,
    val name: String,
    val targetSets: Int,
    val showsReps: Boolean = true,
    val reps: String = "",
    val rest: String = "",
) {
    val isRepsValid: Boolean
        get() = !showsReps || reps.isEmpty() || reps.toIntOrNull()?.let { it in TARGET_REPS_RANGE } == true

    val isRestValid: Boolean get() = rest.isEmpty() || rest.toIntOrNull()?.let { it in REST_SEC_RANGE } == true
}
