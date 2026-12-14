package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.displayName
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.usecase.DetectNewRecordsUseCase
import com.efenlbnt.fitnesslog.domain.usecase.SaveWorkoutAsRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutFromRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutUseCase
import com.efenlbnt.fitnesslog.ui.components.AppLocale
import com.efenlbnt.fitnesslog.ui.components.runWrite
import com.efenlbnt.fitnesslog.ui.components.validateRoutineName
import com.efenlbnt.fitnesslog.ui.records.RecordCelebration
import com.efenlbnt.fitnesslog.ui.records.toCelebration
import com.efenlbnt.fitnesslog.ui.routines.RoutineSummaryUi
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.RecordCelebrationDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.SaveRoutineConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartRoutineClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.WorkoutFinished
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Collator
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The start screen of the workout tab: the routines, starting a workout (empty or from a routine), and what follows
 * finishing one (the "workout saved" message, the record celebration and "save as routine"). The workout in progress
 * is handled by [ActiveWorkoutViewModel], which reports finished workouts through [WorkoutFinished].
 *
 * The routine name field text ([routineName]) is Compose state updated synchronously in [onEvent], not part of
 * [uiState] (see "TextField pattern" in `docs/PROGRESS.md`).
 *
 * @param locale App language, for exercise names and the order of routines. Tests pass their own flow through this
 * internal constructor.
 */
@HiltViewModel
class WorkoutStartViewModel internal constructor(
    private val startWorkout: StartWorkoutUseCase,
    private val startWorkoutFromRoutine: StartWorkoutFromRoutineUseCase,
    private val saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
    private val detectNewRecords: DetectNewRecordsUseCase,
    routineRepository: RoutineRepository,
    private val locale: StateFlow<Locale>,
) : ViewModel() {

    @Inject
    constructor(
        startWorkout: StartWorkoutUseCase,
        startWorkoutFromRoutine: StartWorkoutFromRoutineUseCase,
        saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
        detectNewRecords: DetectNewRecordsUseCase,
        routineRepository: RoutineRepository,
        appLocale: AppLocale,
    ) : this(
        startWorkout,
        startWorkoutFromRoutine,
        saveWorkoutAsRoutine,
        detectNewRecords,
        routineRepository,
        appLocale.locale,
    )

    /** The screen without its routines, which come from the database. */
    private val screen = MutableStateFlow(WorkoutStartUiState())

    /** The workout finished last, for "save as routine"; `null` once saved or when a new workout is started. */
    private var finishedWorkout: WorkoutFinished? = null

    /** Text of the name field in [SaveAsRoutineDialog]. */
    var routineName by mutableStateOf("")
        private set

    val uiState: StateFlow<WorkoutStartUiState> = combine(
        screen,
        routineRepository.observeRoutines(),
        locale,
    ) { screen, routines, locale ->
        screen.copy(routines = routines.toSummaries(locale))
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        WorkoutStartUiState(isLoading = true),
    )

    fun onEvent(event: WorkoutStartUiEvent) {
        when (event) {
            StartClicked -> start { startWorkout() }
            is StartRoutineClicked -> start { startWorkoutFromRoutine(event.routineId) }
            is WorkoutFinished -> onWorkoutFinished(event)
            DialogDismissed -> screen.update { it.copy(saveAsRoutine = null) }
            SaveAsRoutineClicked -> openSaveAsRoutine()
            is RoutineNameChanged -> changeRoutineName(event.text)
            SaveRoutineConfirmed -> saveAsRoutine()
            MessageShown -> screen.update { it.copy(userMessage = null) }
            RecordCelebrationDismissed -> screen.update { it.copy(celebration = null) }
        }
    }

    /**
     * Runs [startBlock] unless a workout is already being started. Forgets the workout finished last together with
     * its message and dialog, so they do not come back once the new workout ends.
     */
    private fun start(startBlock: suspend () -> Unit) {
        if (screen.value.isStarting) return
        screen.value = WorkoutStartUiState(isStarting = true)
        finishedWorkout = null
        viewModelScope.launch {
            val failed = runWrite(startBlock).isFailure
            screen.update {
                it.copy(isStarting = false, userMessage = if (failed) WorkoutMessage.FAILED else it.userMessage)
            }
        }
    }

    private fun onWorkoutFinished(workout: WorkoutFinished) {
        finishedWorkout = workout
        // Detecting records only reads; the workout is already saved.
        viewModelScope.launch { reportFinished(workout.workoutId) }
    }

    /**
     * Shows the "workout saved" message together with the record celebration, if any, so the snackbar does not
     * appear before the celebration. Skipped if another workout was started meanwhile ([start] forgets
     * [finishedWorkout]), so neither ends up on that workout's start screen.
     */
    private suspend fun reportFinished(workoutId: Long) {
        val celebration = recordCelebration(workoutId)
        if (finishedWorkout?.workoutId != workoutId) return
        screen.update { it.copy(userMessage = WorkoutMessage.WORKOUT_SAVED, celebration = celebration) }
    }

    /**
     * The celebration for the records the finished workout with [workoutId] broke, `null` if there is none. Failing
     * to detect records only skips the celebration: the workout is already saved.
     */
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun recordCelebration(workoutId: Long): RecordCelebration? = try {
        detectNewRecords(workoutId).toCelebration(locale.value)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** The name field starts with the workout's name (the routine it was started from), if it has one. */
    private fun openSaveAsRoutine() {
        val workout = finishedWorkout ?: return
        routineName = workout.name.orEmpty()
        screen.update { it.copy(saveAsRoutine = SaveAsRoutineDialog()) }
    }

    private fun changeRoutineName(text: String) {
        routineName = text
        screen.update { it.copy(saveAsRoutine = it.saveAsRoutine?.copy(nameError = null)) }
    }

    /** Validates like the routine editor; closes the dialog right away, so the routine cannot be saved twice. */
    private fun saveAsRoutine() {
        val workout = finishedWorkout ?: return
        val name = routineName.trim()
        val nameError = validateRoutineName(name)
        if (nameError != null) {
            screen.update { it.copy(saveAsRoutine = SaveAsRoutineDialog(nameError)) }
            return
        }
        finishedWorkout = null
        screen.update { it.copy(saveAsRoutine = null) }
        viewModelScope.launch {
            val saved = runWrite { saveWorkoutAsRoutine(workout.workoutId, name) }.isSuccess
            screen.update {
                it.copy(userMessage = if (saved) WorkoutMessage.ROUTINE_SAVED else WorkoutMessage.FAILED)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** Sorted by name for [locale] (the repository's case-insensitive order is ASCII only). */
private fun List<Routine>.toSummaries(locale: Locale): List<RoutineSummaryUi> {
    val collator = Collator.getInstance(locale)
    return sortedWith(compareBy(collator) { it.name }).map { routine ->
        RoutineSummaryUi(
            id = routine.id,
            name = routine.name,
            exerciseNames = routine.exercises.map { it.exercise.displayName(locale) },
        )
    }
}
