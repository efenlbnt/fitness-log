package com.efenlbnt.fitnesslog.ui.routines

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.displayName
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.ui.components.AppLocale
import com.efenlbnt.fitnesslog.ui.components.runWrite
import com.efenlbnt.fitnesslog.ui.components.validateRoutineName
import com.efenlbnt.fitnesslog.ui.navigation.RoutineEditorRoute
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.BackClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DeleteClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DeleteConfirmed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ErrorShown
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExerciseMoved
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExerciseRemoved
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.NameChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.RestChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.SaveClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.TargetRepsChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.TargetSetsChanged
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Creates or edits a routine. Nothing is written until the user saves.
 *
 * The name and the exercise rows ([name], [exercises]) are Compose state updated synchronously in [onEvent], not
 * part of [uiState]: the rows hold the reps/rest field texts (see "TextField pattern" in `docs/PROGRESS.md`), and
 * drag and drop needs the list reordered in the same frame as the move.
 *
 * @param routineId Routine to edit, `0` for a new one. An existing routine is read once when the editor opens.
 * @param locale App language, for exercise names; the rows are renamed when it changes. Tests pass their own flow
 * through this internal constructor.
 */
@HiltViewModel
class RoutineEditorViewModel internal constructor(
    private val routineId: Long,
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
    settingsRepository: SettingsRepository,
    private val locale: StateFlow<Locale>,
) : ViewModel() {

    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        routineRepository: RoutineRepository,
        exerciseRepository: ExerciseRepository,
        settingsRepository: SettingsRepository,
        appLocale: AppLocale,
    ) : this(
        savedStateHandle.toRoute<RoutineEditorRoute>().routineId,
        routineRepository,
        exerciseRepository,
        settingsRepository,
        appLocale.locale,
    )

    private val isNew = routineId == 0L

    /** Name field text, exactly as typed. */
    var name by mutableStateOf("")
        private set

    private val rows = mutableStateListOf<RoutineExerciseRow>()

    /** Exercise rows in the order shown (and saved). */
    val exercises: List<RoutineExerciseRow> get() = rows

    private val exercisesById = mutableMapOf<Long, Exercise>()
    private var nextRowKey = 1L

    /** Note of the edited routine; not editable here but kept when saving. */
    private var note: String? = null

    /** Name and rows as last loaded, to detect unsaved changes. */
    private var savedName = ""
    private var savedRows = emptyList<RoutineExerciseRow>()

    private val state = MutableStateFlow(RoutineEditorUiState(isNew = isNew, isLoading = !isNew))
    val uiState: StateFlow<RoutineEditorUiState> = state.asStateFlow()

    private val loadJob = viewModelScope.launch { if (!isNew) load() }

    init {
        viewModelScope.launch {
            settingsRepository.settings.map { it.defaultRestSec }.distinctUntilChanged().collect { restSec ->
                state.update { it.copy(defaultRestSec = restSec) }
            }
        }
        viewModelScope.launch { locale.collect(::renameRows) }
    }

    @Suppress("CyclomaticComplexMethod") // Flat dispatch: one branch per event, the logic is in the handlers.
    fun onEvent(event: RoutineEditorUiEvent) {
        when (event) {
            is NameChanged -> changeName(event.name)
            is ExercisesPicked -> addExercises(event.exerciseIds)
            is ExerciseMoved -> move(event.fromKey, event.toKey)
            is ExerciseRemoved -> rows.removeAll { it.key == event.key }
            is TargetSetsChanged -> changeTargetSets(event.key, event.targetSets)
            is TargetRepsChanged -> changeNumber(event.key, event.text) { copy(reps = it) }
            is RestChanged -> changeNumber(event.key, event.text) { copy(rest = it) }
            SaveClicked -> save()
            DeleteClicked -> askToDelete()
            DeleteConfirmed -> delete()
            BackClicked -> back()
            DiscardConfirmed -> state.update { it.copy(dialog = null, isClosed = true) }
            DialogDismissed -> state.update { it.copy(dialog = null) }
            ErrorShown -> state.update { it.copy(writeFailed = false) }
        }
    }

    private fun changeName(value: String) {
        name = value
        state.update { it.copy(nameError = null) }
    }

    private suspend fun load() {
        val routine = routineRepository.observeRoutine(routineId).first()
        if (routine == null) {
            state.update { it.copy(isLoading = false, isMissing = true) }
            return
        }
        name = routine.name
        note = routine.note
        routine.exercises.forEach { routineExercise ->
            rows += newRow(
                exercise = routineExercise.exercise,
                targetSets = routineExercise.targetSets,
                reps = routineExercise.targetReps?.toString().orEmpty(),
                rest = routineExercise.restSec?.toString().orEmpty(),
            )
        }
        savedName = name
        savedRows = rows.toList()
        state.update { it.copy(isLoading = false) }
    }

    /**
     * Waits for the routine to load first: the picker result can arrive right after the process was recreated,
     * before the edited routine has been read.
     */
    private fun addExercises(exerciseIds: List<Long>) {
        viewModelScope.launch {
            loadJob.join()
            val library = exerciseRepository.observeExercises().first().associateBy { it.id }
            exerciseIds.mapNotNull { library[it] }.forEach { exercise ->
                rows += newRow(exercise = exercise, targetSets = DEFAULT_TARGET_SETS)
            }
            if (rows.isNotEmpty()) state.update { it.copy(showNoExercisesError = false) }
        }
    }

    private fun newRow(exercise: Exercise, targetSets: Int, reps: String = "", rest: String = ""): RoutineExerciseRow {
        exercisesById[exercise.id] = exercise
        val showsReps = exercise.type != ExerciseType.DURATION
        return RoutineExerciseRow(
            key = nextRowKey++,
            exerciseId = exercise.id,
            name = exercise.displayName(locale.value),
            targetSets = targetSets,
            showsReps = showsReps,
            reps = if (showsReps) reps else "",
            rest = rest,
        )
    }

    /** Exercise names in [locale]; the saved rows are renamed too, so this alone is not an unsaved change. */
    private fun renameRows(locale: Locale) {
        fun RoutineExerciseRow.renamed() = copy(name = exercisesById.getValue(exerciseId).displayName(locale))
        rows.indices.forEach { rows[it] = rows[it].renamed() }
        savedRows = savedRows.map { it.renamed() }
    }

    private fun move(fromKey: Long, toKey: Long) {
        val from = rows.indexOfFirst { it.key == fromKey }
        val to = rows.indexOfFirst { it.key == toKey }
        if (from < 0 || to < 0 || from == to) return
        rows.add(to, rows.removeAt(from))
    }

    private fun updateRow(key: Long, change: RoutineExerciseRow.() -> RoutineExerciseRow) {
        val index = rows.indexOfFirst { it.key == key }
        if (index >= 0) rows[index] = rows[index].change()
    }

    private fun changeTargetSets(key: Long, targetSets: Int) {
        updateRow(key) { copy(targetSets = targetSets.coerceIn(TARGET_SETS_RANGE)) }
    }

    /** Takes [text] only if [isNumberFieldText]. */
    private fun changeNumber(key: Long, text: String, change: RoutineExerciseRow.(String) -> RoutineExerciseRow) {
        if (isNumberFieldText(text)) updateRow(key) { change(text) }
    }

    private fun save() {
        val current = state.value
        if (current.isLoading || current.isMissing || current.isSaving) return
        val nameError = validateRoutineName(name)
        // Invalid reps/rest fields already show their error, so they only block saving here.
        val hasInvalidRow = rows.any { !it.isRepsValid || !it.isRestValid }
        if (nameError != null || rows.isEmpty() || hasInvalidRow) {
            state.update { it.copy(nameError = nameError, showNoExercisesError = rows.isEmpty()) }
            return
        }
        val routine = Routine(
            id = routineId,
            name = name.trim(),
            note = note,
            exercises = rows.mapIndexed { index, row ->
                RoutineExercise(
                    exercise = exercisesById.getValue(row.exerciseId),
                    order = index,
                    targetSets = row.targetSets,
                    targetReps = if (row.showsReps) row.reps.toIntOrNull() else null,
                    restSec = row.rest.toIntOrNull(),
                )
            },
        )
        state.update { it.copy(isSaving = true) }
        // The editor closes only after the write: closing clears this ViewModel and would cancel it.
        write { routineRepository.saveRoutine(routine) }
    }

    private fun askToDelete() {
        if (!isNew && !state.value.isMissing) state.update { it.copy(dialog = RoutineEditorDialog.ConfirmDelete) }
    }

    private fun delete() {
        if (isNew || state.value.isSaving) return
        state.update { it.copy(dialog = null, isSaving = true) }
        write { routineRepository.deleteRoutine(routineId) }
    }

    /** Runs the save or delete [block], then closes the editor; if it fails, the editor stays open with the error. */
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            val failed = runWrite(block).isFailure
            state.update { it.copy(isSaving = false, isClosed = !failed, writeFailed = failed) }
        }
    }

    private fun back() {
        val current = state.value
        if (current.isSaving) return
        val isEdited = name != savedName || rows.toList() != savedRows
        val hasChanges = !current.isLoading && !current.isMissing && isEdited
        state.update {
            if (hasChanges) it.copy(dialog = RoutineEditorDialog.DiscardChanges) else it.copy(isClosed = true)
        }
    }
}
