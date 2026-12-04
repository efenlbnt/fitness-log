package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.model.duration
import com.efenlbnt.fitnesslog.domain.model.missingFields
import com.efenlbnt.fitnesslog.domain.model.volumeKg
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.SaveEditedWorkoutResult
import com.efenlbnt.fitnesslog.domain.usecase.SaveEditedWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.SaveWorkoutAsRoutineUseCase
import com.efenlbnt.fitnesslog.ui.exercises.displayName
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.CancelEditClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.EditClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.NameChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.NoteChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveRoutineConfirmed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SetValueChanged
import com.efenlbnt.fitnesslog.ui.navigation.WorkoutDetailRoute
import com.efenlbnt.fitnesslog.ui.routines.validateRoutineName
import com.efenlbnt.fitnesslog.ui.workout.SetInput
import com.efenlbnt.fitnesslog.ui.workout.parseDurationSec
import com.efenlbnt.fitnesslog.ui.workout.parseReps
import com.efenlbnt.fitnesslog.ui.workout.parseWeightKg
import com.efenlbnt.fitnesslog.ui.workout.toInput
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shows a finished workout, edits it and saves it as a routine.
 *
 * Edits stay in this ViewModel until saved with [SaveEditedWorkoutUseCase] (unlike the active workout, nothing is
 * written while typing). The editor texts and rows ([name], [note], [exercises]) and the routine name
 * ([routineName]) are Compose state updated synchronously in [onEvent], not part of [uiState] (see "TextField
 * pattern" in `docs/PROGRESS.md`).
 *
 * @param zone Time zone for the shown times, and [currentLocale] the app language for exercise names and the
 * decimal separator of weights; both read when needed. Tests pass fixed values through this internal constructor.
 */
@HiltViewModel
class WorkoutDetailViewModel internal constructor(
    private val workoutId: Long,
    repository: WorkoutRepository,
    private val saveEditedWorkout: SaveEditedWorkoutUseCase,
    private val saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
    private val zone: () -> ZoneId,
    private val currentLocale: () -> Locale,
) : ViewModel() {

    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        repository: WorkoutRepository,
        saveEditedWorkout: SaveEditedWorkoutUseCase,
        saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
    ) : this(
        savedStateHandle.toRoute<WorkoutDetailRoute>().workoutId,
        repository,
        saveEditedWorkout,
        saveWorkoutAsRoutine,
        { ZoneId.systemDefault() },
        { Locale.getDefault() },
    )

    /** Name field text in edit mode, exactly as typed. */
    var name by mutableStateOf("")
        private set

    /** Note field text in edit mode, exactly as typed. */
    var note by mutableStateOf("")
        private set

    private val rows = mutableStateListOf<EditExerciseRow>()

    /** Exercises and their sets in edit mode, in the order shown (and saved). */
    val exercises: List<EditExerciseRow> get() = rows

    /** Text of the name field in [RoutineNameDialog]. */
    var routineName by mutableStateOf("")
        private set

    /** The stored workout edit mode started from; edits are applied to it when saving. */
    private var editBase: Workout? = null

    /** Editor values when edit mode started, to detect unsaved changes. */
    private var initialEdit = EditSnapshot("", "", emptyList())

    private var nextAddedSetKey = -1L

    /** `null` until the first emission (loading); then the workout, which itself may be `null`. */
    private val stored: StateFlow<Stored?> = repository.observeWorkout(workoutId)
        .map(::Stored)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val screen = MutableStateFlow(ScreenState())

    val uiState: StateFlow<WorkoutDetailUiState> = combine(stored, screen) { stored, screen ->
        val workout = stored?.workout
        when {
            stored == null -> WorkoutDetailUiState.Loading

            workout == null -> WorkoutDetailUiState.NotFound

            else -> WorkoutDetailUiState.Loaded(
                workout = workout.toDetailUi(zone(), currentLocale()),
                edit = screen.edit,
                saveAsRoutine = screen.saveAsRoutine,
                message = screen.message,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), WorkoutDetailUiState.Loading)

    @Suppress("CyclomaticComplexMethod") // Flat dispatch: one branch per event, the logic is in the handlers.
    fun onEvent(event: WorkoutDetailUiEvent) {
        when (event) {
            EditClicked -> startEditing()
            is NameChanged -> name = event.text.take(WORKOUT_NAME_MAX_LENGTH)
            is NoteChanged -> note = event.text.take(WORKOUT_NOTE_MAX_LENGTH)
            is SetValueChanged -> changeSetValue(event.setKey, event.field, event.text)
            is AddSetClicked -> addSet(event.workoutExerciseId)
            is DeleteSetClicked -> deleteSet(event.setKey)
            is RemoveExerciseClicked -> removeExercise(event.workoutExerciseId)
            SaveClicked -> save()
            CancelEditClicked -> cancelEditing()
            DiscardConfirmed -> stopEditing()
            DialogDismissed -> dismissDialog()
            SaveAsRoutineClicked -> openSaveAsRoutine()
            is RoutineNameChanged -> changeRoutineName(event.text)
            SaveRoutineConfirmed -> saveAsRoutine()
            MessageShown -> screen.update { it.copy(message = null) }
        }
    }

    private fun startEditing() {
        val workout = stored.value?.workout ?: return
        if (screen.value.edit != null) return
        val locale = currentLocale()
        editBase = workout
        name = workout.name.orEmpty()
        note = workout.note.orEmpty()
        rows.clear()
        workout.exercises.forEach { workoutExercise ->
            rows += EditExerciseRow(
                workoutExerciseId = workoutExercise.id,
                name = workoutExercise.exercise.displayName(locale),
                type = workoutExercise.exercise.type,
                sets = workoutExercise.sets.map { EditSetRow(key = it.id, input = it.toInput(locale)) },
            )
        }
        initialEdit = currentEdit()
        screen.update { it.copy(edit = WorkoutEditState()) }
    }

    private fun changeSetValue(setKey: Long, field: SetField, text: String) {
        val index = rows.indexOfFirst { row -> row.sets.any { it.key == setKey } }
        if (index < 0) return
        rows[index] = rows[index].let { row ->
            row.copy(
                sets = row.sets.map { set ->
                    if (set.key != setKey) {
                        set
                    } else {
                        set.copy(
                            input = when (field) {
                                SetField.WEIGHT -> set.input.copy(weight = text)
                                SetField.REPS -> set.input.copy(reps = text)
                                SetField.DURATION -> set.input.copy(duration = text)
                            },
                        )
                    }
                },
            )
        }
        updateMissingFields { missing ->
            val remaining = missing[setKey].orEmpty() - field
            if (remaining.isEmpty()) missing - setKey else missing + (setKey to remaining)
        }
    }

    private fun addSet(workoutExerciseId: Long) {
        val index = rows.indexOfFirst { it.workoutExerciseId == workoutExerciseId }
        if (index >= 0) rows[index] = rows[index].let { it.copy(sets = it.sets + EditSetRow(key = nextAddedSetKey--)) }
    }

    private fun deleteSet(setKey: Long) {
        val index = rows.indexOfFirst { row -> row.sets.any { it.key == setKey } }
        if (index < 0) return
        rows[index] = rows[index].copy(sets = rows[index].sets.filterNot { it.key == setKey })
        updateMissingFields { it - setKey }
    }

    private fun removeExercise(workoutExerciseId: Long) {
        val row = rows.firstOrNull { it.workoutExerciseId == workoutExerciseId } ?: return
        rows.remove(row)
        updateMissingFields { missing -> missing - row.sets.map { it.key }.toSet() }
    }

    private fun updateMissingFields(change: (Map<Long, Set<SetField>>) -> Map<Long, Set<SetField>>) {
        screen.update { it.copy(edit = it.edit?.copy(missingFields = change(it.edit.missingFields))) }
    }

    /**
     * Marks the empty required fields, then saves through [SaveEditedWorkoutUseCase], which decides whether the
     * workout can be saved. Without changes it just leaves edit mode.
     */
    private fun save() {
        val edit = screen.value.edit
        val base = editBase
        if (edit == null || base == null || edit.isSaving) return
        if (currentEdit() == initialEdit) stopEditing() else saveEdits(edit, base)
    }

    private fun saveEdits(edit: WorkoutEditState, base: Workout) {
        val edited = applyEdits(base)
        val missing = rows.zip(edited.exercises).flatMap { (row, workoutExercise) ->
            row.sets.zip(workoutExercise.sets).mapNotNull { (setRow, set) ->
                set.missingFields(row.type).takeIf { it.isNotEmpty() }?.let { setRow.key to it }
            }
        }.toMap()
        screen.update { it.copy(edit = edit.copy(missingFields = missing, isSaving = true)) }
        viewModelScope.launch {
            val result = runWrite { saveEditedWorkout(edited) }.getOrNull()
            if (result == SaveEditedWorkoutResult.SAVED) {
                stopEditing()
            } else {
                // A failed write keeps edit mode and its values, so the user can try again.
                screen.update {
                    it.copy(
                        edit = it.edit?.copy(isSaving = false),
                        message = when (result) {
                            SaveEditedWorkoutResult.NO_SETS -> WorkoutDetailMessage.NO_SETS
                            SaveEditedWorkoutResult.MISSING_VALUES -> WorkoutDetailMessage.MISSING_VALUES
                            else -> WorkoutDetailMessage.FAILED
                        },
                    )
                }
            }
        }
    }

    /** [base] with the editor's name, note, exercises and sets (in the editor's order). */
    private fun applyEdits(base: Workout): Workout {
        val storedExercises = base.exercises.associateBy { it.id }
        val storedSets = base.exercises.flatMap { it.sets }.associateBy { it.id }
        return base.copy(
            name = name.trim().ifEmpty { null },
            note = note.trim().ifEmpty { null },
            exercises = rows.mapIndexed { index, row ->
                storedExercises.getValue(row.workoutExerciseId).copy(
                    order = index,
                    sets = row.sets.mapIndexed { setIndex, set ->
                        set.input.applyTo(storedSets[set.key] ?: WorkoutSet(order = setIndex), row.type)
                            .copy(order = setIndex, completed = true)
                    },
                )
            },
        )
    }

    private fun cancelEditing() {
        val edit = screen.value.edit ?: return
        if (edit.isSaving) return
        if (currentEdit() == initialEdit) {
            stopEditing()
        } else {
            screen.update { it.copy(edit = edit.copy(showDiscardDialog = true)) }
        }
    }

    private fun dismissDialog() {
        screen.update { it.copy(edit = it.edit?.copy(showDiscardDialog = false), saveAsRoutine = null) }
    }

    private fun stopEditing() {
        screen.update { it.copy(edit = null) }
        editBase = null
        rows.clear()
    }

    /** The name field starts with the workout's name, if it has one. */
    private fun openSaveAsRoutine() {
        val workout = stored.value?.workout ?: return
        routineName = workout.name.orEmpty()
        screen.update { it.copy(saveAsRoutine = RoutineNameDialog()) }
    }

    private fun changeRoutineName(text: String) {
        routineName = text
        screen.update { it.copy(saveAsRoutine = it.saveAsRoutine?.copy(nameError = null)) }
    }

    /** Validates like the routine editor; closes the dialog right away, so the routine cannot be saved twice. */
    private fun saveAsRoutine() {
        if (screen.value.saveAsRoutine == null) return
        val routine = routineName.trim()
        val nameError = validateRoutineName(routine)
        if (nameError != null) {
            screen.update { it.copy(saveAsRoutine = RoutineNameDialog(nameError)) }
            return
        }
        screen.update { it.copy(saveAsRoutine = null) }
        viewModelScope.launch {
            val saved = runWrite { saveWorkoutAsRoutine(workoutId, routine) }.isSuccess
            screen.update {
                it.copy(message = if (saved) WorkoutDetailMessage.ROUTINE_SAVED else WorkoutDetailMessage.FAILED)
            }
        }
    }

    private fun currentEdit() = EditSnapshot(name, note, rows.toList())

    private class Stored(val workout: Workout?)

    private data class EditSnapshot(val name: String, val note: String, val rows: List<EditExerciseRow>)

    private data class ScreenState(
        val edit: WorkoutEditState? = null,
        val saveAsRoutine: RoutineNameDialog? = null,
        val message: WorkoutDetailMessage? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** Parses the fields the exercise [type] uses into [set]; texts that cannot be parsed become empty values. */
private fun SetInput.applyTo(set: WorkoutSet, type: ExerciseType): WorkoutSet = when (type) {
    ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS ->
        set.copy(weightKg = parseWeightKg(weight), reps = parseReps(reps))

    ExerciseType.DURATION -> set.copy(durationSec = parseDurationSec(duration))
}

private fun Workout.toDetailUi(zone: ZoneId, locale: Locale) = WorkoutDetailUi(
    id = id,
    name = name,
    note = note,
    startedAt = startedAt.atZone(zone).toLocalDateTime(),
    finishedAt = finishedAt?.atZone(zone)?.toLocalDateTime(),
    duration = duration,
    volumeKg = volumeKg,
    exercises = exercises.map { workoutExercise ->
        DetailExerciseUi(
            workoutExerciseId = workoutExercise.id,
            name = workoutExercise.exercise.displayName(locale),
            type = workoutExercise.exercise.type,
            volumeKg = workoutExercise.volumeKg,
            sets = workoutExercise.sets,
        )
    },
)
