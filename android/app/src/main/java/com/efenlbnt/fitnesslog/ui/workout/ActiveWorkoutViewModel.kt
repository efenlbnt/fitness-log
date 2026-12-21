package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efenlbnt.fitnesslog.domain.model.ActiveWorkout
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.model.displayName
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.AddExercisesToWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.CompleteSetResult
import com.efenlbnt.fitnesslog.domain.usecase.CompleteSetUseCase
import com.efenlbnt.fitnesslog.domain.usecase.DiscardWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.FinishWorkoutResult
import com.efenlbnt.fitnesslog.domain.usecase.FinishWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.ObserveActiveWorkoutUseCase
import com.efenlbnt.fitnesslog.ui.components.AppLocale
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.components.SetInputField
import com.efenlbnt.fitnesslog.ui.components.WeightInputFormat
import com.efenlbnt.fitnesslog.ui.components.formatWeight
import com.efenlbnt.fitnesslog.ui.components.isDurationEmpty
import com.efenlbnt.fitnesslog.ui.components.parseDurationSec
import com.efenlbnt.fitnesslog.ui.components.parseReps
import com.efenlbnt.fitnesslog.ui.components.parseWeightKg
import com.efenlbnt.fitnesslog.ui.components.runWrite
import com.efenlbnt.fitnesslog.ui.components.toInput
import com.efenlbnt.fitnesslog.ui.components.with
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DiscardClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ErrorShown
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.FinishClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.FinishConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RemoveExerciseConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.SetValueChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.WorkoutFinished
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The workout in progress: logging sets, finishing and discarding it. Starting a workout and what follows finishing
 * one are handled by [WorkoutStartViewModel]; finished workouts are reported to it through [finishedWorkouts].
 *
 * Every edit is parsed and written to the database right away, so nothing is lost if the process dies (finishing
 * reads the stored workout). Writes run one at a time in the order they were made; a failed write shows
 * [ActiveWorkoutUiState.Active.writeFailed] and puts the set back to its last stored values, so the screen never
 * shows an unsaved value as saved.
 *
 * Set field texts ([setInputs]) are Compose state updated synchronously in [onEvent], not part of [uiState] (see
 * "TextField pattern" in `docs/PROGRESS.md`). A set's texts are initialized from the database the first time the
 * set is seen; after that the typed text wins (it may not be parseable, e.g. "82,"), except that completing a set
 * writes the saved values back.
 *
 * Weights are typed in the unit from the settings and stored in kg. When the unit or the app language changes, the
 * weight texts are rewritten from the stored values without writing anything, so the stored kg do not drift.
 *
 * @param locale App language, for exercise names and the decimal separator of weights. Tests pass their own flow
 * through this internal constructor.
 */
// One use case per action, all injected by Hilt.
@Suppress("LongParameterList")
@HiltViewModel
class ActiveWorkoutViewModel internal constructor(
    observeActiveWorkout: ObserveActiveWorkoutUseCase,
    private val addExercisesToWorkout: AddExercisesToWorkoutUseCase,
    private val completeSet: CompleteSetUseCase,
    private val finishWorkout: FinishWorkoutUseCase,
    private val discardWorkout: DiscardWorkoutUseCase,
    private val repository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    private val locale: StateFlow<Locale>,
) : ViewModel() {

    @Inject
    constructor(
        observeActiveWorkout: ObserveActiveWorkoutUseCase,
        addExercisesToWorkout: AddExercisesToWorkoutUseCase,
        completeSet: CompleteSetUseCase,
        finishWorkout: FinishWorkoutUseCase,
        discardWorkout: DiscardWorkoutUseCase,
        repository: WorkoutRepository,
        settingsRepository: SettingsRepository,
        appLocale: AppLocale,
    ) : this(
        observeActiveWorkout,
        addExercisesToWorkout,
        completeSet,
        finishWorkout,
        discardWorkout,
        repository,
        settingsRepository,
        appLocale.locale,
    )

    /**
     * Latest values of each set of the active workout, by set id. This ViewModel is the only writer of sets, so
     * these are newer than (or equal to) what the database last emitted; writes are built from them.
     */
    private val sets = mutableMapOf<Long, WorkoutSet>()

    /** The values of each set as last stored in the database (initial or written successfully); see [revert]. */
    private val persisted = mutableMapOf<Long, WorkoutSet>()

    private val inputs = mutableStateMapOf<Long, SetInput>()

    /** Field texts by set id. A set without an entry has empty fields. */
    val setInputs: Map<Long, SetInput> get() = inputs

    /** kg until the settings have been read; the texts are rewritten once they are. */
    private val weightFormat: StateFlow<WeightInputFormat> =
        combine(settingsRepository.settings.map { it.weightUnit }, locale, ::WeightInputFormat)
            .stateIn(viewModelScope, SharingStarted.Eagerly, WeightInputFormat(WeightUnit.KG, locale.value))

    private val missingFields = MutableStateFlow<Map<Long, Set<SetField>>>(emptyMap())
    private val dialog = MutableStateFlow<WorkoutDialog?>(null)
    private val writeFailed = MutableStateFlow(false)
    private val writeMutex = Mutex()

    /** Id of the workout last finished or discarded here; read and written only inside the write queue. */
    private var endedWorkoutId: Long? = null

    private val finished = Channel<WorkoutFinished>(Channel.BUFFERED)

    /** Workouts finished here, once each; to be passed to [WorkoutStartViewModel]. */
    val finishedWorkouts: Flow<WorkoutFinished> = finished.receiveAsFlow()

    /** `null` until the first emission (loading); then the active workout, which itself may be `null`. */
    private val activeWorkout: StateFlow<Loaded?> = observeActiveWorkout()
        .map { active ->
            syncSets(active)
            Loaded(active)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val current: ActiveWorkout? get() = activeWorkout.value?.workout

    val uiState: StateFlow<ActiveWorkoutUiState> = combine(
        activeWorkout,
        missingFields,
        dialog,
        writeFailed,
        locale,
    ) { loaded, missing, dialog, writeFailed, locale ->
        val active = loaded?.workout
        when {
            loaded == null -> ActiveWorkoutUiState.Loading
            active == null -> ActiveWorkoutUiState.NoActiveWorkout
            else -> active.toUiState(missing, dialog, writeFailed, locale)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ActiveWorkoutUiState.Loading)

    init {
        viewModelScope.launch { weightFormat.collect(::rewriteWeights) }
    }

    fun onEvent(event: ActiveWorkoutUiEvent) {
        when (event) {
            is ExercisesPicked -> addExercises(event.exerciseIds)
            is SetValueChanged -> changeInput(event.setId, event.field, event.text)
            is SetCheckToggled -> toggleCompleted(event.setId)
            is AddSetClicked -> write { repository.addSet(event.workoutExerciseId, WorkoutSet(order = 0)) }
            is DeleteSetClicked -> write { repository.deleteSet(event.setId) }
            is RemoveExerciseClicked -> askToRemoveExercise(event.workoutExerciseId)
            RemoveExerciseConfirmed -> removeExercise()
            FinishClicked -> askToFinish()
            FinishConfirmed -> finish()
            DiscardClicked -> dialog.value = WorkoutDialog.ConfirmDiscard
            DiscardConfirmed -> discard()
            DialogDismissed -> dialog.value = null
            ErrorShown -> writeFailed.value = false
        }
    }

    /**
     * Takes over sets seen for the first time and forgets removed ones. Once the workout is gone (finished or
     * discarded), an error message of its writes is not shown anymore.
     */
    private fun syncSets(active: ActiveWorkout?) {
        val stored = active?.workout?.exercises.orEmpty().flatMap { it.sets }
        val format = weightFormat.value
        stored.filter { it.id !in sets }.forEach { set ->
            sets[set.id] = set
            persisted[set.id] = set
            inputs[set.id] = set.toInput(format)
        }
        val storedIds = stored.mapTo(HashSet()) { it.id }
        (sets.keys - storedIds).forEach { id ->
            sets.remove(id)
            persisted.remove(id)
            inputs.remove(id)
        }
        missingFields.update { missing -> missing.filterKeys { it in storedIds } }
        if (active == null) writeFailed.value = false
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

    private fun changeInput(setId: Long, inputField: SetInputField, text: String) {
        val stored = sets[setId] ?: return
        val type = current?.locate(setId)?.first?.exercise?.type ?: return
        val input = (inputs[setId] ?: SetInput()).with(inputField, text)
        inputs[setId] = input
        val field = inputField.setField
        missingFields.update { missing ->
            val remaining = missing[setId].orEmpty() - field
            if (remaining.isEmpty()) missing - setId else missing + (setId to remaining)
        }
        val updated = when (field) {
            SetField.WEIGHT -> stored.copy(weightKg = parseWeightKg(text, weightFormat.value.unit))

            SetField.REPS -> stored.copy(reps = parseReps(text))

            SetField.DURATION ->
                stored.copy(durationSec = parseDurationSec(input.durationMinutes, input.durationSeconds))
        }
        val clearedRequired = field in type.requiredFields() && updated.valueOf(field) == null
        save(if (clearedRequired) updated.copy(completed = false) else updated)
    }

    private fun toggleCompleted(setId: Long) {
        val stored = sets[setId] ?: return
        if (stored.completed) save(stored.copy(completed = false)) else complete(stored)
    }

    /**
     * Updates [sets] and the texts right away, like [save], so later edits build on the completed set.
     *
     * A set can be ticked after finishing or discarding was confirmed but before the workout has left the screen.
     * Its write then runs after the workout has ended and is dropped, so the rest timer is not started again.
     *
     * The hint stands in for a duration only while both of its fields are empty: with a text in either, the empty
     * one is 0, and a total of 0 is a missing duration.
     */
    private fun complete(set: WorkoutSet) {
        val active = current ?: return
        val (workoutExercise, index) = active.locate(set.id) ?: return
        val type = workoutExercise.exercise.type
        val typedDuration = type == ExerciseType.DURATION && inputs[set.id]?.isDurationEmpty == false
        val hint = if (typedDuration) null else active.hintFor(workoutExercise, index)
        when (val result = completeSet.prepare(set, type, hint)) {
            is CompleteSetResult.Completed -> {
                sets[set.id] = result.set
                inputs[set.id] = result.set.toInput(weightFormat.value)
                missingFields.update { it - set.id }
                writeSet(result.set) {
                    if (active.workout.id != endedWorkoutId) completeSet.save(result.set, workoutExercise.restSec)
                }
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
                    endedWorkoutId = workout.id
                    finished.send(WorkoutFinished(workout.id, workout.name))
                }

                FinishWorkoutResult.NO_COMPLETED_SETS -> dialog.value = WorkoutDialog.NoCompletedSets

                // Discarded meanwhile: there is nothing to report or to save as a routine.
                FinishWorkoutResult.NOT_FOUND -> Unit
            }
        }
    }

    private fun discard() {
        val workoutId = current?.workout?.id ?: return
        dialog.value = null
        write {
            discardWorkout(workoutId)
            endedWorkoutId = workoutId
        }
    }

    private fun save(set: WorkoutSet) {
        if (sets[set.id] == set) return
        sets[set.id] = set
        writeSet(set) { repository.updateSet(set) }
    }

    /** Like [write] for [block] storing [set]: its values are remembered, or if it fails, taken back. */
    private fun writeSet(set: WorkoutSet, block: suspend () -> Unit) {
        write(onFailure = { revert(set) }) {
            block()
            persisted[set.id] = set
        }
    }

    /**
     * Puts the set back to its stored values after the write of [failed] failed. A newer edit of the set that is
     * waiting in the queue stays: it was built on [failed] and is written next.
     */
    private fun revert(failed: WorkoutSet) {
        val stored = persisted[failed.id] ?: return
        if (sets[failed.id] != failed) return
        sets[failed.id] = stored
        inputs[failed.id] = stored.toInput(weightFormat.value)
    }

    /**
     * Runs [block] after all writes started before it; if it fails, [ActiveWorkoutUiState.Active.writeFailed] and
     * [onFailure].
     */
    private fun write(onFailure: () -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            writeMutex.withLock {
                runWrite(block).onFailure {
                    writeFailed.value = true
                    onFailure()
                }
            }
        }
    }

    private fun askToRemoveExercise(workoutExerciseId: Long) {
        val exercise = current?.workout?.exercises?.firstOrNull { it.id == workoutExerciseId } ?: return
        if (exercise.sets.any { (sets[it.id] ?: it).completed }) {
            dialog.value = WorkoutDialog.ConfirmRemoveExercise(
                workoutExerciseId = workoutExerciseId,
                exerciseName = exercise.exercise.displayName(locale.value),
            )
        } else {
            write { repository.removeExercise(workoutExerciseId) }
        }
    }

    private fun removeExercise() {
        val confirm = dialog.value as? WorkoutDialog.ConfirmRemoveExercise ?: return
        dialog.value = null
        write { repository.removeExercise(confirm.workoutExerciseId) }
    }

    private class Loaded(val workout: ActiveWorkout?)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun ActiveWorkout.toUiState(
    missing: Map<Long, Set<SetField>>,
    dialog: WorkoutDialog?,
    writeFailed: Boolean,
    locale: Locale,
) = ActiveWorkoutUiState.Active(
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
    writeFailed = writeFailed,
)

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
