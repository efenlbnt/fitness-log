package com.efenlbnt.fitnesslog.ui.exercises

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.AddClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorDeleteClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorDismissed
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorEquipmentChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorMuscleGroupChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorNameChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorSaveClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorTypeChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.ExerciseClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.MuscleGroupFilterClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.QueryChanged
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Collator
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Exercise library: search, muscle group filter, grouped list and the add/edit custom exercise editor.
 *
 * @param currentLocale Returns the app language, read whenever the list is rebuilt. Turkish shows
 * `nameTr ?: name`, any other language shows `name`; sorting uses a [Collator] for this locale.
 * Tests pass a fixed locale through this internal constructor.
 *
 * Text field values ([query], [editorName]) are Compose state updated synchronously in [onEvent], not part of
 * [uiState]: a `TextField` fed from the asynchronous `combine(...).stateIn(...)` pipeline can lose or reorder
 * characters while typing (see "Effective state management for TextField in Compose").
 */
@HiltViewModel
class ExerciseLibraryViewModel internal constructor(
    private val repository: ExerciseRepository,
    private val currentLocale: () -> Locale,
) : ViewModel() {

    @Inject
    constructor(repository: ExerciseRepository) : this(repository, { Locale.getDefault() })

    /** `null` until the repository emits for the first time. */
    private val exercises: StateFlow<List<Exercise>?> = repository.observeExercises()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Search text for the search field. Mirrored into [queryFlow], which drives filtering. */
    var query by mutableStateOf("")
        private set
    private val queryFlow = MutableStateFlow("")

    /** Name field of the editor; only meaningful while [ExerciseLibraryUiState.editor] is non-null. */
    var editorName by mutableStateOf("")
        private set

    private val muscleGroupFilter = MutableStateFlow<MuscleGroup?>(null)
    private val editor = MutableStateFlow<ExerciseEditorState?>(null)
    private val userMessage = MutableStateFlow<ExerciseLibraryMessage?>(null)

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        exercises,
        queryFlow,
        muscleGroupFilter,
        editor,
        userMessage,
    ) { exercises, query, muscleGroup, editor, message ->
        ExerciseLibraryUiState(
            isLoading = exercises == null,
            hasExercises = !exercises.isNullOrEmpty(),
            selectedMuscleGroup = muscleGroup,
            groups = exercises.orEmpty().toGroups(query, muscleGroup, currentLocale()),
            editor = editor,
            userMessage = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ExerciseLibraryUiState())

    fun onEvent(event: ExerciseLibraryUiEvent) {
        when (event) {
            is QueryChanged -> updateQuery(event.query)

            is MuscleGroupFilterClicked -> toggleFilter(event.muscleGroup)

            AddClicked -> openAddEditor()

            is ExerciseClicked -> openEditor(event.exerciseId)

            is EditorNameChanged -> updateEditorName(event.name)

            is EditorMuscleGroupChanged ->
                updateEditor { copy(muscleGroup = event.muscleGroup, isMuscleGroupMissing = false) }

            is EditorEquipmentChanged -> updateEditor { copy(equipment = event.equipment, isEquipmentMissing = false) }

            is EditorTypeChanged -> updateEditor { copy(type = event.type) }

            EditorSaveClicked -> save()

            EditorDeleteClicked -> delete()

            EditorDismissed -> editor.value = null

            MessageShown -> userMessage.value = null
        }
    }

    private fun updateQuery(value: String) {
        query = value
        queryFlow.value = value
    }

    private fun updateEditorName(value: String) {
        if (editor.value == null) return
        editorName = value
        updateEditor { copy(nameError = null) }
    }

    private fun toggleFilter(muscleGroup: MuscleGroup) {
        muscleGroupFilter.update { current -> if (current == muscleGroup) null else muscleGroup }
    }

    /** Applies [change] to the open editor; ignored when the editor is closed. */
    private fun updateEditor(change: ExerciseEditorState.() -> ExerciseEditorState) {
        editor.update { it?.change() }
    }

    private fun openAddEditor() {
        editorName = ""
        editor.value = ExerciseEditorState(mode = ExerciseEditorMode.Add)
    }

    private fun openEditor(exerciseId: Long) {
        val exercise = exercises.value?.find { it.id == exerciseId } ?: return
        if (!exercise.isCustom) return
        editorName = exercise.name
        editor.value = ExerciseEditorState(
            mode = ExerciseEditorMode.Edit(exercise.id),
            muscleGroup = exercise.muscleGroup,
            equipment = exercise.equipment,
            type = exercise.type,
        )
    }

    private fun save() {
        val form = editor.value ?: return
        val editedId = (form.mode as? ExerciseEditorMode.Edit)?.exerciseId
        val name = editorName.trim()
        val nameError = validateName(name, editedId)
        val muscleGroup = form.muscleGroup
        val equipment = form.equipment
        if (nameError != null || muscleGroup == null || equipment == null) {
            editor.value = form.copy(
                nameError = nameError,
                isMuscleGroupMissing = muscleGroup == null,
                isEquipmentMissing = equipment == null,
            )
            return
        }
        val exercise = Exercise(
            id = editedId ?: 0,
            name = name,
            nameTr = null,
            muscleGroup = muscleGroup,
            equipment = equipment,
            type = form.type,
            isCustom = true,
        )
        // Close first so a second tap cannot save twice while the write is in progress.
        editor.value = null
        viewModelScope.launch {
            if (editedId == null) repository.addExercise(exercise) else repository.updateExercise(exercise)
        }
    }

    private fun validateName(name: String, editedId: Long?): ExerciseNameError? {
        val normalized = name.normalizeForSearch()
        val isDuplicate = exercises.value.orEmpty().any { other ->
            other.id != editedId &&
                (other.name.normalizeForSearch() == normalized || other.nameTr?.normalizeForSearch() == normalized)
        }
        return when {
            name.isEmpty() -> ExerciseNameError.BLANK
            name.length > EXERCISE_NAME_MAX_LENGTH -> ExerciseNameError.TOO_LONG
            isDuplicate -> ExerciseNameError.DUPLICATE
            else -> null
        }
    }

    private fun delete() {
        val exerciseId = (editor.value?.mode as? ExerciseEditorMode.Edit)?.exerciseId ?: return
        editor.value = null
        viewModelScope.launch {
            userMessage.value = when (repository.deleteOrArchive(exerciseId)) {
                ExerciseRemoval.DELETED -> ExerciseLibraryMessage.EXERCISE_DELETED
                ExerciseRemoval.ARCHIVED -> ExerciseLibraryMessage.EXERCISE_ARCHIVED
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private const val TURKISH = "tr"

/** Filters by [muscleGroup] (all if `null`) AND [query], then groups in [MuscleGroup] order. */
private fun List<Exercise>.toGroups(query: String, muscleGroup: MuscleGroup?, locale: Locale): List<ExerciseGroup> {
    val normalizedQuery = query.normalizeForSearch()
    val useTurkishNames = locale.language == TURKISH
    val collator = Collator.getInstance(locale)
    val byMuscleGroup = filter { muscleGroup == null || it.muscleGroup == muscleGroup }
        .filter { it.matches(normalizedQuery) }
        .groupBy { it.muscleGroup }
    return MuscleGroup.entries.mapNotNull { group ->
        byMuscleGroup[group]?.let { exercises ->
            ExerciseGroup(
                muscleGroup = group,
                exercises = exercises
                    .map { it.toListItem(useTurkishNames) }
                    .sortedWith(compareBy(collator) { it.displayName }),
            )
        }
    }
}

/** Searches both names; [normalizedQuery] must already be normalized. An empty query matches everything. */
private fun Exercise.matches(normalizedQuery: String): Boolean = normalizedQuery.isEmpty() ||
    name.normalizeForSearch().contains(normalizedQuery) ||
    nameTr?.normalizeForSearch()?.contains(normalizedQuery) == true

private fun Exercise.toListItem(useTurkishNames: Boolean) = ExerciseListItem(
    id = id,
    displayName = if (useTurkishNames) nameTr ?: name else name,
    equipment = equipment,
    isCustom = isCustom,
)
