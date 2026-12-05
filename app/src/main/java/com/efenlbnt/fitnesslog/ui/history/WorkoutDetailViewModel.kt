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
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.model.displayName
import com.efenlbnt.fitnesslog.domain.model.duration
import com.efenlbnt.fitnesslog.domain.model.missingFields
import com.efenlbnt.fitnesslog.domain.model.volumeKg
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.SaveEditedWorkoutResult
import com.efenlbnt.fitnesslog.domain.usecase.SaveEditedWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.SaveWorkoutAsRoutineUseCase
import com.efenlbnt.fitnesslog.ui.components.AppLocale
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.components.WeightInputFormat
import com.efenlbnt.fitnesslog.ui.components.formatWeight
import com.efenlbnt.fitnesslog.ui.components.parseDurationSec
import com.efenlbnt.fitnesslog.ui.components.parseReps
import com.efenlbnt.fitnesslog.ui.components.parseWeightKg
import com.efenlbnt.fitnesslog.ui.components.runWrite
import com.efenlbnt.fitnesslog.ui.components.toInput
import com.efenlbnt.fitnesslog.ui.components.validateRoutineName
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
 * Weights are edited in the unit from the settings and saved in kg. A weight text that still shows the stored value
 * is saved as that value, so opening and saving the editor (or changing the unit meanwhile) does not drift it.
 *
 * @param zone Time zone for the shown times, read when needed, and [locale] the app language for exercise names and
 * the decimal separator of weights. Tests pass their own values through this internal constructor.
 */
// Repositories, use cases and the values tests replace, all injected by Hilt.
@Suppress("LongParameterList")
@HiltViewModel
class WorkoutDetailViewModel internal constructor(
    private val workoutId: Long,
    repository: WorkoutRepository,
    private val saveEditedWorkout: SaveEditedWorkoutUseCase,
    private val saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
    private val zone: () -> ZoneId,
    settingsRepository: SettingsRepository,
    locale: StateFlow<Locale>,
) : ViewModel() {

    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        repository: WorkoutRepository,
        saveEditedWorkout: SaveEditedWorkoutUseCase,
        saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
        settingsRepository: SettingsRepository,
        appLocale: AppLocale,
    ) : this(
        savedStateHandle.toRoute<WorkoutDetailRoute>().workoutId,
        repository,
        saveEditedWorkout,
        saveWorkoutAsRoutine,
        { ZoneId.systemDefault() },
        settingsRepository,
        appLocale.locale,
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

    /** kg until the settings have been read; the editor is rewritten once they are. */
    private val weightFormat: StateFlow<WeightInputFormat> =
        combine(settingsRepository.settings.map { it.weightUnit }, locale, ::WeightInputFormat)
            .stateIn(viewModelScope, SharingStarted.Eagerly, WeightInputFormat(WeightUnit.KG, locale.value))

    /** Unit and locale the editor's names and weight texts are written in. */
    private var editFormat = weightFormat.value

    /**
     * kg of each editor set's weight text, by [EditSetRow.key], updated as it is typed; `null` if empty or not
     * parseable. Weight texts are rewritten from these and saved as these, so they never drift by being re-parsed.
     */
    private val weightKgByKey = mutableMapOf<Long, Double?>()

    /** `null` until the first emission (loading); then the workout, which itself may be `null`. */
    private val stored: StateFlow<Stored?> = repository.observeWorkout(workoutId)
        .map(::Stored)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val screen = MutableStateFlow(ScreenState())

    val uiState: StateFlow<WorkoutDetailUiState> = combine(stored, screen, locale) { stored, screen, locale ->
        val workout = stored?.workout
        when {
            stored == null -> WorkoutDetailUiState.Loading

            workout == null -> WorkoutDetailUiState.NotFound

            else -> WorkoutDetailUiState.Loaded(
                workout = workout.toDetailUi(zone(), locale),
                edit = screen.edit,
                saveAsRoutine = screen.saveAsRoutine,
                message = screen.message,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), WorkoutDetailUiState.Loading)

    init {
        viewModelScope.launch { weightFormat.collect(::rewriteEditor) }
    }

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
        val format = weightFormat.value
        editFormat = format
        editBase = workout
        name = workout.name.orEmpty()
        note = workout.note.orEmpty()
        rows.clear()
        weightKgByKey.clear()
        workout.exercises.forEach { workoutExercise ->
            workoutExercise.sets.forEach { weightKgByKey[it.id] = it.weightKg }
            rows += EditExerciseRow(
                workoutExerciseId = workoutExercise.id,
                name = workoutExercise.exercise.displayName(format.locale),
                type = workoutExercise.exercise.type,
                sets = workoutExercise.sets.map { EditSetRow(key = it.id, input = it.toInput(format)) },
            )
        }
        initialEdit = currentEdit()
        screen.update { it.copy(edit = WorkoutEditState()) }
    }

    /**
     * Rewrites the open editor in a new unit or language: exercise names and weight texts. The initial values are
     * rewritten the same way, so this alone is not an unsaved change; nothing is saved.
     */
    private fun rewriteEditor(format: WeightInputFormat) {
        val base = editBase ?: return
        if (format == editFormat) return
        editFormat = format
        val exercisesById = base.exercises.associateBy { it.id }
        val storedSets = base.exercises.flatMap { it.sets }.associateBy { it.id }
        fun EditExerciseRow.rewrite(weightKg: (Long) -> Double?) = copy(
            name = exercisesById.getValue(workoutExerciseId).exercise.displayName(format.locale),
            sets = sets.map { set ->
                val weight = weightKg(set.key)?.let { formatWeight(it, format) } ?: set.input.weight
                set.copy(input = set.input.copy(weight = weight))
            },
        )
        rows.indices.forEach { index -> rows[index] = rows[index].rewrite { weightKgByKey[it] } }
        initialEdit = initialEdit.copy(rows = initialEdit.rows.map { row -> row.rewrite { storedSets[it]?.weightKg } })
    }

    private fun changeSetValue(setKey: Long, field: SetField, text: String) {
        val index = rows.indexOfFirst { row -> row.sets.any { it.key == setKey } }
        if (index < 0) return
        if (field == SetField.WEIGHT) {
            val storedKg = editBase?.exercises?.flatMap { it.sets }?.find { it.id == setKey }?.weightKg
            weightKgByKey[setKey] = editedWeightKg(text, storedKg, editFormat)
        }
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
                        val stored = storedSets[set.key] ?: WorkoutSet(order = setIndex)
                        set.input.applyTo(stored, row.type, weightKgByKey[set.key])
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
        weightKgByKey.clear()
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

/**
 * Parses the fields the exercise [type] uses into [set], with the already parsed [weightKg]; texts that cannot be
 * parsed become empty values.
 */
private fun SetInput.applyTo(set: WorkoutSet, type: ExerciseType, weightKg: Double?): WorkoutSet = when (type) {
    ExerciseType.WEIGHT_REPS, ExerciseType.BODYWEIGHT_REPS -> set.copy(weightKg = weightKg, reps = parseReps(reps))
    ExerciseType.DURATION -> set.copy(durationSec = parseDurationSec(duration))
}

/**
 * kg of the weight [text] written in [format]: [storedKg] if the text shows it (so a weight typed back to its stored
 * value does not drift through rounding to 2 decimals or the unit conversion), otherwise the parsed text.
 */
private fun editedWeightKg(text: String, storedKg: Double?, format: WeightInputFormat): Double? =
    if (storedKg != null && text == formatWeight(storedKg, format)) storedKg else parseWeightKg(text, format.unit)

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
