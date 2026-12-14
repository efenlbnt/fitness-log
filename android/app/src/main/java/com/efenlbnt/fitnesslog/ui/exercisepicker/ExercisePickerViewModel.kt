package com.efenlbnt.fitnesslog.ui.exercisepicker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.ui.components.AppLocale
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.ExerciseToggled
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.MuscleGroupFilterClicked
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.QueryChanged
import com.efenlbnt.fitnesslog.ui.exercises.toGroups
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * Multi-select exercise picker with the exercise library's search and muscle group filter.
 *
 * @param locale App language for display names and sorting (see the exercise library); the list is rebuilt when it
 * changes. Tests pass their own flow through this internal constructor.
 *
 * The search text ([query]) is Compose state updated synchronously in [onEvent] (TextField pattern).
 */
@HiltViewModel
class ExercisePickerViewModel internal constructor(
    repository: ExerciseRepository,
    locale: Flow<Locale>,
) : ViewModel() {

    @Inject
    constructor(repository: ExerciseRepository, appLocale: AppLocale) : this(repository, appLocale.locale)

    /** `null` until the repository emits for the first time. */
    private val exercises: StateFlow<List<Exercise>?> = repository.observeExercises()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var query by mutableStateOf("")
        private set
    private val queryFlow = MutableStateFlow("")

    private val muscleGroupFilter = MutableStateFlow<MuscleGroup?>(null)
    private val selectedIds = MutableStateFlow<List<Long>>(emptyList())

    val uiState: StateFlow<ExercisePickerUiState> = combine(
        exercises,
        queryFlow,
        muscleGroupFilter,
        selectedIds,
        locale,
    ) { exercises, query, muscleGroup, selected, locale ->
        ExercisePickerUiState(
            isLoading = exercises == null,
            hasExercises = !exercises.isNullOrEmpty(),
            selectedMuscleGroup = muscleGroup,
            groups = exercises.orEmpty().toGroups(query, muscleGroup, locale),
            selectedIds = selected,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ExercisePickerUiState())

    fun onEvent(event: ExercisePickerUiEvent) {
        when (event) {
            is QueryChanged -> {
                query = event.query
                queryFlow.value = event.query
            }

            is MuscleGroupFilterClicked ->
                muscleGroupFilter.update { current -> if (current == event.muscleGroup) null else event.muscleGroup }

            is ExerciseToggled -> selectedIds.update { selected ->
                if (event.exerciseId in selected) selected - event.exerciseId else selected + event.exerciseId
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
