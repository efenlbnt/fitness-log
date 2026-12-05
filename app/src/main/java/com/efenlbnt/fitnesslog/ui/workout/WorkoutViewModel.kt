package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.ActiveWorkout
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.model.displayName
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.AddExercisesToWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.CompleteSetResult
import com.efenlbnt.fitnesslog.domain.usecase.CompleteSetUseCase
import com.efenlbnt.fitnesslog.domain.usecase.DetectNewRecordsUseCase
import com.efenlbnt.fitnesslog.domain.usecase.DiscardWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.FinishWorkoutResult
import com.efenlbnt.fitnesslog.domain.usecase.FinishWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.ObserveActiveWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.SaveWorkoutAsRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutFromRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutUseCase
import com.efenlbnt.fitnesslog.ui.components.AppLocale
import com.efenlbnt.fitnesslog.ui.records.RecordCelebration
import com.efenlbnt.fitnesslog.ui.records.toCelebration
import com.efenlbnt.fitnesslog.ui.routines.RoutineSummaryUi
import com.efenlbnt.fitnesslog.ui.routines.validateRoutineName
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DiscardClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.FinishClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.FinishConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RecordCelebrationDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SaveRoutineConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SetValueChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.StartClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.StartRoutineClicked
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Collator
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The workout tab: starting a workout and logging the active one.
 *
 * Every edit is parsed and written to the database right away, so nothing is lost if the process dies (finishing
 * reads the stored workout). Writes run one at a time in the order they were made.
 *
 * Set field texts ([setInputs]) are Compose state updated synchronously in [onEvent], not part of [uiState] (see
 * "TextField pattern" in `docs/PROGRESS.md`). A set's texts are initialized from the database the first time the
 * set is seen; after that the typed text wins (it may not be parseable, e.g. "82,"), except that completing a set
 * writes the saved values back. The same goes for the routine name field ([routineName]).
 *
 * Weights are typed in the unit from the settings and stored in kg. When the unit or the app language changes, the
 * weight texts are rewritten from the stored values without writing anything, so the stored kg do not drift.
 *
 * @param locale App language, for exercise names, the order of routines and the decimal separator of weights. Tests
 * pass their own flow through this internal constructor.
 */
// One use case per action, all injected by Hilt.
@Suppress("LongParameterList")
@HiltViewModel
class WorkoutViewModel internal constructor(
    observeActiveWorkout: ObserveActiveWorkoutUseCase,
    private val startWorkout: StartWorkoutUseCase,
    private val startWorkoutFromRoutine: StartWorkoutFromRoutineUseCase,
    private val addExercisesToWorkout: AddExercisesToWorkoutUseCase,
    private val completeSet: CompleteSetUseCase,
    private val finishWorkout: FinishWorkoutUseCase,
    private val discardWorkout: DiscardWorkoutUseCase,
    private val saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
    private val detectNewRecords: DetectNewRecordsUseCase,
    private val repository: WorkoutRepository,
    routineRepository: RoutineRepository,
    settingsRepository: SettingsRepository,
    private val locale: StateFlow<Locale>,
) : ViewModel() {

    @Inject
    constructor(
        observeActiveWorkout: ObserveActiveWorkoutUseCase,
        startWorkout: StartWorkoutUseCase,
        startWorkoutFromRoutine: StartWorkoutFromRoutineUseCase,
        addExercisesToWorkout: AddExercisesToWorkoutUseCase,
        completeSet: CompleteSetUseCase,
        finishWorkout: FinishWorkoutUseCase,
        discardWorkout: DiscardWorkoutUseCase,
        saveWorkoutAsRoutine: SaveWorkoutAsRoutineUseCase,
        detectNewRecords: DetectNewRecordsUseCase,
        repository: WorkoutRepository,
        routineRepository: RoutineRepository,
        settingsRepository: SettingsRepository,
        appLocale: AppLocale,
    ) : this(
        observeActiveWorkout,
        startWorkout,
        startWorkoutFromRoutine,
        addExercisesToWorkout,
        completeSet,
        finishWorkout,
        discardWorkout,
        saveWorkoutAsRoutine,
        detectNewRecords,
        repository,
        routineRepository,
        settingsRepository,
        appLocale.locale,
    )

    /**
     * Latest values of each set of the active workout, by set id. This ViewModel is the only writer of sets, so
     * these are newer than (or equal to) what the database last emitted; writes are built from them.
     */
    private val sets = mutableMapOf<Long, WorkoutSet>()

    private val inputs = mutableStateMapOf<Long, SetInput>()

    /** Field texts by set id. A set without an entry has empty fields. */
    val setInputs: Map<Long, SetInput> get() = inputs

    /** kg until the settings have been read; the texts are rewritten once they are. */
    private val weightFormat: StateFlow<WeightInputFormat> =
        combine(settingsRepository.settings.map { it.weightUnit }, locale, ::WeightInputFormat)
            .stateIn(viewModelScope, SharingStarted.Eagerly, WeightInputFormat(WeightUnit.KG, locale.value))

    private val missingFields = MutableStateFlow<Map<Long, Set<SetField>>>(emptyMap())
    private val dialog = MutableStateFlow<WorkoutDialog?>(null)
    private val writeMutex = Mutex()

    /** The start screen without its routines, which come from the database. */
    private val startScreen = MutableStateFlow(WorkoutUiState.NoActiveWorkout())

    /** The workout finished last, for "save as routine"; `null` once saved or when a new workout is started. */
    private var finishedWorkout: Workout? = null

    /** Text of the name field in [SaveAsRoutineDialog]. */
    var routineName by mutableStateOf("")
        private set

    /** `null` until the first emission (loading); then the active workout, which itself may be `null`. */
    private val activeWorkout: StateFlow<Loaded?> = observeActiveWorkout()
        .map { active ->
            syncSets(active)
            Loaded(active)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val current: ActiveWorkout? get() = activeWorkout.value?.workout

    val uiState: StateFlow<WorkoutUiState> = combine(
        activeWorkout,
        startScreen,
        missingFields,
        dialog,
        combine(routineRepository.observeRoutines(), locale, ::Pair),
    ) { loaded, start, missing, dialog, (routines, locale) ->
        val active = loaded?.workout
        when {
            loaded == null -> WorkoutUiState.Loading
            active == null -> start.copy(routines = routines.toSummaries(locale))
            else -> active.toUiState(missing, dialog, locale)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), WorkoutUiState.Loading)

    init {
        viewModelScope.launch { weightFormat.collect(::rewriteWeights) }
    }

    @Suppress("CyclomaticComplexMethod") // Flat dispatch: one branch per event, the logic is in the handlers.
    fun onEvent(event: WorkoutUiEvent) {
        when (event) {
            StartClicked -> start { startWorkout() }
            is StartRoutineClicked -> start { startWorkoutFromRoutine(event.routineId) }
            is ExercisesPicked -> addExercises(event.exerciseIds)
            is SetValueChanged -> changeInput(event.setId, event.field, event.text)
            is SetCheckToggled -> toggleCompleted(event.setId)
            is AddSetClicked -> write { repository.addSet(event.workoutExerciseId, WorkoutSet(order = 0)) }
            is DeleteSetClicked -> write { repository.deleteSet(event.setId) }
            is RemoveExerciseClicked -> write { repository.removeExercise(event.workoutExerciseId) }
            FinishClicked -> askToFinish()
            FinishConfirmed -> finish()
            DiscardClicked -> dialog.value = WorkoutDialog.ConfirmDiscard
            DiscardConfirmed -> discard()
            DialogDismissed -> dismissDialog()
            SaveAsRoutineClicked -> openSaveAsRoutine()
            is RoutineNameChanged -> changeRoutineName(event.text)
            SaveRoutineConfirmed -> saveAsRoutine()
            MessageShown -> startScreen.update { it.copy(userMessage = null) }
            RecordCelebrationDismissed -> startScreen.update { it.copy(celebration = null) }
        }
    }

    /** Takes over sets seen for the first time and forgets removed ones. */
    private fun syncSets(active: ActiveWorkout?) {
        val stored = active?.workout?.exercises.orEmpty().flatMap { it.sets }
        val format = weightFormat.value
        stored.filter { it.id !in sets }.forEach { set ->
            sets[set.id] = set
            inputs[set.id] = set.toInput(format)
        }
        val storedIds = stored.mapTo(HashSet()) { it.id }
        (sets.keys - storedIds).forEach { id ->
            sets.remove(id)
            inputs.remove(id)
        }
        missingFields.update { missing -> missing.filterKeys { it in storedIds } }
    }

    /**
     * Runs [startBlock] unless a workout is already being started. Forgets the workout finished last together with
     * its message and dialog, so they do not come back once the new workout ends.
     */
    private fun start(startBlock: suspend () -> Unit) {
        if (startScreen.value.isStarting) return
        startScreen.value = WorkoutUiState.NoActiveWorkout(isStarting = true)
        finishedWorkout = null
        viewModelScope.launch {
            try {
                startBlock()
            } finally {
                startScreen.update { it.copy(isStarting = false) }
            }
        }
    }

    /**
     * The workout id is read inside the write queue after the active workout has loaded: the picker result can
     * arrive right after the process was recreated, before the first emission.
     */
    private fun addExercises(exerciseIds: List<Long>) {
        write {
            val workoutId = activeWorkout.filterNotNull().first().workout?.workout?.id ?: return@write
            addExercisesToWorkout(workoutId, exerciseIds)
        }
    }

    /** Writes the weight texts from the latest values in [format]; nothing is saved. */
    private fun rewriteWeights(format: WeightInputFormat) {
        sets.forEach { (id, set) ->
            val weight = set.weightKg?.let { formatWeight(it, format) }.orEmpty()
            inputs[id] = (inputs[id] ?: SetInput()).copy(weight = weight)
        }
    }

    private fun changeInput(setId: Long, field: SetField, text: String) {
        val stored = sets[setId] ?: return
        val type = current?.locate(setId)?.first?.exercise?.type ?: return
        val input = inputs[setId] ?: SetInput()
        inputs[setId] = when (field) {
            SetField.WEIGHT -> input.copy(weight = text)
            SetField.REPS -> input.copy(reps = text)
            SetField.DURATION -> input.copy(duration = text)
        }
        missingFields.update { missing ->
            val remaining = missing[setId].orEmpty() - field
            if (remaining.isEmpty()) missing - setId else missing + (setId to remaining)
        }
        val updated = when (field) {
            SetField.WEIGHT -> stored.copy(weightKg = parseWeightKg(text, weightFormat.value.unit))
            SetField.REPS -> stored.copy(reps = parseReps(text))
            SetField.DURATION -> stored.copy(durationSec = parseDurationSec(text))
        }
        val clearedRequired = field in type.requiredFields() && updated.valueOf(field) == null
        save(if (clearedRequired) updated.copy(completed = false) else updated)
    }

    private fun toggleCompleted(setId: Long) {
        val stored = sets[setId] ?: return
        if (stored.completed) save(stored.copy(completed = false)) else complete(stored)
    }

    /** Updates [sets] and the texts right away, like [save], so later edits build on the completed set. */
    private fun complete(set: WorkoutSet) {
        val active = current ?: return
        val (workoutExercise, index) = active.locate(set.id) ?: return
        val hint = active.hintFor(workoutExercise, index)
        when (val result = completeSet.prepare(set, workoutExercise.exercise.type, hint)) {
            is CompleteSetResult.Completed -> {
                sets[set.id] = result.set
                inputs[set.id] = result.set.toInput(weightFormat.value)
                missingFields.update { it - set.id }
                write { completeSet.save(result.set, workoutExercise.restSec) }
            }

            is CompleteSetResult.MissingValues -> missingFields.update { it + (set.id to result.fields) }
        }
    }

    private fun askToFinish() {
        val active = current ?: return
        val all = active.workout.exercises.flatMap { it.sets }.map { sets[it.id] ?: it }
        dialog.value = if (all.none { it.completed }) {
            WorkoutDialog.NoCompletedSets
        } else {
            WorkoutDialog.ConfirmFinish(incompleteSetCount = all.count { !it.completed })
        }
    }

    private fun finish() {
        val workout = current?.workout ?: return
        dialog.value = null
        write {
            when (finishWorkout(workout.id)) {
                FinishWorkoutResult.FINISHED -> {
                    finishedWorkout = workout
                    // Detecting records only reads, so it does not hold up the write queue.
                    viewModelScope.launch { reportFinished(workout.id) }
                }

                FinishWorkoutResult.NO_COMPLETED_SETS -> dialog.value = WorkoutDialog.NoCompletedSets

                // Discarded meanwhile: there is nothing to report or to save as a routine.
                FinishWorkoutResult.NOT_FOUND -> Unit
            }
        }
    }

    /**
     * Shows the "workout saved" message together with the record celebration, if any, so the snackbar does not
     * appear before the celebration. Skipped if another workout was started meanwhile ([start] forgets
     * [finishedWorkout]), so neither ends up on that workout's start screen.
     */
    private suspend fun reportFinished(workoutId: Long) {
        val celebration = recordCelebration(workoutId)
        if (finishedWorkout?.id != workoutId) return
        startScreen.update { it.copy(userMessage = WorkoutMessage.WORKOUT_SAVED, celebration = celebration) }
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

    private fun dismissDialog() {
        dialog.value = null
        startScreen.update { it.copy(saveAsRoutine = null) }
    }

    /** The name field starts with the workout's name (the routine it was started from), if it has one. */
    private fun openSaveAsRoutine() {
        val workout = finishedWorkout ?: return
        routineName = workout.name.orEmpty()
        startScreen.update { it.copy(saveAsRoutine = SaveAsRoutineDialog()) }
    }

    private fun changeRoutineName(text: String) {
        routineName = text
        startScreen.update { it.copy(saveAsRoutine = it.saveAsRoutine?.copy(nameError = null)) }
    }

    /** Validates like the routine editor; closes the dialog right away, so the routine cannot be saved twice. */
    private fun saveAsRoutine() {
        val workout = finishedWorkout ?: return
        val name = routineName.trim()
        val nameError = validateRoutineName(name)
        if (nameError != null) {
            startScreen.update { it.copy(saveAsRoutine = SaveAsRoutineDialog(nameError)) }
            return
        }
        finishedWorkout = null
        startScreen.update { it.copy(saveAsRoutine = null) }
        viewModelScope.launch {
            saveWorkoutAsRoutine(workout.id, name)
            startScreen.update { it.copy(userMessage = WorkoutMessage.ROUTINE_SAVED) }
        }
    }

    private fun discard() {
        val workoutId = current?.workout?.id ?: return
        dialog.value = null
        write { discardWorkout(workoutId) }
    }

    private fun save(set: WorkoutSet) {
        if (sets[set.id] == set) return
        sets[set.id] = set
        write { repository.updateSet(set) }
    }

    /** Runs [block] after all writes started before it. */
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { writeMutex.withLock { block() } }
    }

    private class Loaded(val workout: ActiveWorkout?)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun ActiveWorkout.toUiState(
    missing: Map<Long, Set<SetField>>,
    dialog: WorkoutDialog?,
    locale: Locale,
) = WorkoutUiState.Active(
    workoutId = workout.id,
    startedAt = workout.startedAt,
    name = workout.name,
    exercises = workout.exercises.map { workoutExercise ->
        ActiveExerciseUi(
            workoutExerciseId = workoutExercise.id,
            name = workoutExercise.exercise.displayName(locale),
            type = workoutExercise.exercise.type,
            sets = workoutExercise.sets.mapIndexed { index, set ->
                SetRowUi(
                    setId = set.id,
                    number = index + 1,
                    completed = set.completed,
                    previous = previousSet(workoutExercise.exercise.id, index),
                    hint = hintFor(workoutExercise, index),
                    missingFields = missing[set.id].orEmpty(),
                )
            },
        )
    },
    dialog = dialog,
)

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

/** The exercise containing the set with [setId] and the set's index in it. */
private fun ActiveWorkout.locate(setId: Long): Pair<WorkoutExercise, Int>? = workout.exercises.firstNotNullOfOrNull {
    val index = it.sets.indexOfFirst { set -> set.id == setId }
    if (index >= 0) it to index else null
}

/** Fields that must have a value for a completed set (same rules as [CompleteSetUseCase]). */
private fun ExerciseType.requiredFields(): Set<SetField> = when (this) {
    ExerciseType.WEIGHT_REPS -> setOf(SetField.WEIGHT, SetField.REPS)
    ExerciseType.BODYWEIGHT_REPS -> setOf(SetField.REPS)
    ExerciseType.DURATION -> setOf(SetField.DURATION)
}

private fun WorkoutSet.valueOf(field: SetField): Any? = when (field) {
    SetField.WEIGHT -> weightKg
    SetField.REPS -> reps
    SetField.DURATION -> durationSec
}

internal fun WorkoutSet.toInput(format: WeightInputFormat) = SetInput(
    weight = weightKg?.let { formatWeight(it, format) }.orEmpty(),
    reps = reps?.toString().orEmpty(),
    // Seconds, not "1:30": the number keyboard has no ":" and editing "1:30" would break it.
    duration = durationSec?.toString().orEmpty(),
)
