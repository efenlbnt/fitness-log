package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.model.estimatedOneRepMaxKg
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.AddExercisesToWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.CompleteSetUseCase
import com.efenlbnt.fitnesslog.domain.usecase.DetectNewRecordsUseCase
import com.efenlbnt.fitnesslog.domain.usecase.DiscardWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.FinishWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.ObserveActiveWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.SaveWorkoutAsRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutFromRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import com.efenlbnt.fitnesslog.fake.FakeRoutineRepository
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.testutil.MutableClock
import com.efenlbnt.fitnesslog.ui.records.RecordBadgeUi
import com.efenlbnt.fitnesslog.ui.records.RecordCelebration
import com.efenlbnt.fitnesslog.ui.routines.RoutineNameError
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DiscardClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.DurationChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.FinishClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.FinishConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RecordCelebrationDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RepsChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SaveRoutineConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.StartClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.StartRoutineClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutUiEvent.WeightChanged
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Runs the ViewModel against the real use cases and [FakeWorkoutRepository]. The main dispatcher is unconfined,
 * so every event (including its database writes) has been fully handled when [WorkoutViewModel.onEvent] returns.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock(Instant.ofEpochSecond(1_000))
    private val restTimer = RestTimerImpl(clock)
    private val routineRepository = FakeRoutineRepository()
    private val settings = FakeSettingsRepository()
    private val locale = MutableStateFlow(Locale.ENGLISH)

    private lateinit var repository: WorkoutRepository
    private lateinit var viewModel: WorkoutViewModel

    /** Creates the ViewModel and keeps [WorkoutViewModel.uiState] subscribed for the whole test. */
    private fun TestScope.createViewModel(
        repository: WorkoutRepository = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank)),
        language: String = "en",
        detectNewRecords: DetectNewRecordsUseCase = DetectNewRecordsUseCase(repository),
    ) {
        this@WorkoutViewModelTest.repository = repository
        locale.value = Locale.forLanguageTag(language)
        viewModel = WorkoutViewModel(
            observeActiveWorkout = ObserveActiveWorkoutUseCase(repository),
            startWorkout = StartWorkoutUseCase(repository, clock),
            startWorkoutFromRoutine = StartWorkoutFromRoutineUseCase(repository, routineRepository, clock),
            addExercisesToWorkout = AddExercisesToWorkoutUseCase(repository),
            completeSet = CompleteSetUseCase(repository, restTimer, settings),
            finishWorkout = FinishWorkoutUseCase(repository, restTimer, clock),
            discardWorkout = DiscardWorkoutUseCase(repository, restTimer),
            saveWorkoutAsRoutine = SaveWorkoutAsRoutineUseCase(repository, routineRepository),
            detectNewRecords = detectNewRecords,
            repository = repository,
            routineRepository = routineRepository,
            settingsRepository = settings,
            locale = locale,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    /** Starts a workout with [exercises] (one empty set each). */
    private fun TestScope.createActiveWorkout(
        vararg exercises: Long,
        language: String = "en",
        history: List<Workout> = emptyList(),
    ) {
        createViewModel(FakeWorkoutRepository(listOf(bench, pullUp, plank), history), language)
        viewModel.onEvent(StartClicked)
        if (exercises.isNotEmpty()) viewModel.onEvent(ExercisesPicked(exercises.toList()))
    }

    private val state get() = viewModel.uiState.value

    private val active get() = state as WorkoutUiState.Active

    private fun sets(exerciseIndex: Int = 0) = active.exercises[exerciseIndex].sets

    private fun setId(exerciseIndex: Int = 0, setIndex: Int = 0) = sets(exerciseIndex)[setIndex].setId

    private suspend fun stored(setId: Long): WorkoutSet = repository.observeActiveWorkout().first()!!
        .exercises.flatMap { it.sets }.single { it.id == setId }

    // region Loading, starting, exercises

    @Test
    fun state_isLoadingUntilTheDatabaseAnswers_thenFollowsTheActiveWorkout() = runTest {
        val activeWorkout = MutableSharedFlow<Workout?>(replay = 1)
        val fake = FakeWorkoutRepository()
        createViewModel(
            object : WorkoutRepository by fake {
                override fun observeActiveWorkout(): Flow<Workout?> = activeWorkout
            },
        )
        assertEquals(WorkoutUiState.Loading, state)

        activeWorkout.emit(null)
        assertEquals(WorkoutUiState.NoActiveWorkout(isStarting = false), state)

        activeWorkout.emit(Workout(id = 7, startedAt = clock.instant()))
        assertEquals(WorkoutUiState.Active(workoutId = 7, startedAt = clock.instant(), exercises = emptyList()), state)
    }

    @Test
    fun start_opensAnEmptyWorkout_andStartingAgainKeepsIt() = runTest {
        createViewModel()

        viewModel.onEvent(StartClicked)
        val workoutId = active.workoutId
        assertEquals(clock.instant(), active.startedAt)
        assertTrue(active.exercises.isEmpty())

        viewModel.onEvent(StartClicked)
        assertEquals(workoutId, active.workoutId)
    }

    @Test
    fun exercisesPicked_areAppendedInPickedOrder_eachWithOneEmptySet() = runTest {
        createActiveWorkout(plank.id, bench.id)

        assertEquals(listOf("Plank", "Bench Press"), active.exercises.map { it.name })
        active.exercises.forEach { exercise ->
            val set = exercise.sets.single()
            assertEquals(1, set.number)
            assertFalse(set.completed)
            assertEquals(SetInput(), viewModel.setInputs[set.setId] ?: SetInput())
        }
    }

    @Test
    fun removeExercise_removesItWithItsSets() = runTest {
        createActiveWorkout(bench.id, pullUp.id)
        val removedSetId = setId(exerciseIndex = 0)

        viewModel.onEvent(RemoveExerciseClicked(active.exercises[0].workoutExerciseId))

        assertEquals(listOf("Pull-up"), active.exercises.map { it.name })
        assertFalse(removedSetId in viewModel.setInputs)
    }

    @Test
    fun addAndDeleteSet_renumbersTheRemainingSets() = runTest {
        createActiveWorkout(bench.id)
        val workoutExerciseId = active.exercises[0].workoutExerciseId
        viewModel.onEvent(AddSetClicked(workoutExerciseId))
        viewModel.onEvent(AddSetClicked(workoutExerciseId))
        assertEquals(listOf(1, 2, 3), sets().map { it.number })
        val (first, second, third) = sets().map { it.setId }

        viewModel.onEvent(DeleteSetClicked(first))

        assertEquals(listOf(second to 1, third to 2), sets().map { it.setId to it.number })
        assertFalse(first in viewModel.setInputs)
    }

    @Test
    fun exercisesPicked_beforeTheActiveWorkoutHasLoaded_areStillAdded() = runTest {
        // E.g. the process died on the picker: the recreated ViewModel gets the result before its first emission.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val inProgress = Workout(id = 1, startedAt = clock.instant())
        createViewModel(FakeWorkoutRepository(listOf(bench, pullUp, plank), listOf(inProgress)))
        assertEquals(WorkoutUiState.Loading, state)

        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        advanceUntilIdle()

        assertEquals(listOf("Bench Press"), active.exercises.map { it.name })
    }

    // endregion

    // region Entering values

    @Test
    fun typedValues_keepTheirText_andAreSavedParsed() = runTest {
        createActiveWorkout(bench.id, plank.id)
        val benchSet = setId(exerciseIndex = 0)
        val plankSet = setId(exerciseIndex = 1)

        viewModel.onEvent(WeightChanged(benchSet, "82,5"))
        viewModel.onEvent(RepsChanged(benchSet, "8"))
        viewModel.onEvent(DurationChanged(plankSet, "1:30"))

        assertEquals(SetInput(weight = "82,5", reps = "8"), viewModel.setInputs[benchSet])
        assertEquals(SetInput(duration = "1:30"), viewModel.setInputs[plankSet])
        assertEquals(WorkoutSet(id = benchSet, order = 0, weightKg = 82.5, reps = 8), stored(benchSet))
        assertEquals(90, stored(plankSet).durationSec)
    }

    @Test
    fun unparseableText_isKeptInTheField_butSavedAsNull() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "80"))

        viewModel.onEvent(WeightChanged(id, "80kg"))

        assertEquals("80kg", viewModel.setInputs.getValue(id).weight)
        assertNull(stored(id).weightKg)
    }

    // endregion

    // region Completing sets

    @Test
    fun complete_fillsEmptyFieldsFromPreviousWorkout_andWritesValuesBackToTheFields() = runTest {
        createActiveWorkout(bench.id, language = "tr", history = listOf(finishedBench(82.5 to 8)))
        val id = setId()
        assertEquals(82.5, sets().single().hint?.weightKg)
        viewModel.onEvent(RepsChanged(id, "10"))

        viewModel.onEvent(SetCheckToggled(id))

        assertTrue(sets().single().completed)
        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 82.5, reps = 10, completed = true), stored(id))
        // Typed reps are kept; the weight taken from the hint is written back in the Turkish format.
        assertEquals(SetInput(weight = "82,5", reps = "10"), viewModel.setInputs[id])
        assertNotNull(restTimer.state.value)
    }

    @Test
    fun hint_isThePreviousWorkoutsSameSet_otherwiseTheSetAbove() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 8, 85.0 to 6)))
        val workoutExerciseId = active.exercises[0].workoutExerciseId
        viewModel.onEvent(AddSetClicked(workoutExerciseId))
        viewModel.onEvent(AddSetClicked(workoutExerciseId))
        viewModel.onEvent(WeightChanged(setId(setIndex = 1), "90"))

        val hints = sets().map { it.hint?.weightKg to it.hint?.reps }

        // Sets 1 and 2 have a previous set; set 3 falls back to set 2 as entered (90 typed, reps empty).
        assertEquals(listOf(80.0 to 8, 85.0 to 6, 90.0 to null), hints)
    }

    @Test
    fun complete_withoutHint_marksMissingFields_untilTheyAreEdited() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()

        viewModel.onEvent(SetCheckToggled(id))

        assertFalse(sets().single().completed)
        assertEquals(setOf(SetField.WEIGHT, SetField.REPS), sets().single().missingFields)
        assertFalse(stored(id).completed)

        viewModel.onEvent(WeightChanged(id, "60"))
        assertEquals(setOf(SetField.REPS), sets().single().missingFields)
    }

    @Test
    fun clearingARequiredFieldOfACompletedSet_uncompletesIt() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "60"))
        viewModel.onEvent(RepsChanged(id, "8"))
        viewModel.onEvent(SetCheckToggled(id))
        assertTrue(stored(id).completed)

        viewModel.onEvent(RepsChanged(id, ""))

        assertFalse(sets().single().completed)
        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0), stored(id))
    }

    @Test
    fun clearingAnOptionalField_keepsTheSetCompleted() = runTest {
        // Bodyweight exercise: the (added) weight is optional.
        createActiveWorkout(pullUp.id)
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "10"))
        viewModel.onEvent(RepsChanged(id, "8"))
        viewModel.onEvent(SetCheckToggled(id))

        viewModel.onEvent(WeightChanged(id, ""))

        assertEquals(WorkoutSet(id = id, order = 0, reps = 8, completed = true), stored(id))
    }

    @Test
    fun editRightAfterCompleting_buildsOnTheCompletedSet_soDatabaseAndUiAgree() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        createViewModel()
        viewModel.onEvent(StartClicked)
        advanceUntilIdle()
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        advanceUntilIdle()
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "60"))
        viewModel.onEvent(RepsChanged(id, "8"))
        advanceUntilIdle()

        // The edit arrives before the completion's database write has run.
        viewModel.onEvent(SetCheckToggled(id))
        viewModel.onEvent(RepsChanged(id, "10"))
        advanceUntilIdle()

        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0, reps = 10, completed = true), stored(id))
        assertTrue(sets().single().completed)
        assertEquals(SetInput(weight = "60", reps = "10"), viewModel.setInputs[id])
    }

    @Test
    fun completedDuration_isWrittenBackInSeconds() = runTest {
        createActiveWorkout(plank.id)
        val id = setId()
        viewModel.onEvent(DurationChanged(id, "1:30"))

        viewModel.onEvent(SetCheckToggled(id))

        assertEquals(SetInput(duration = "90"), viewModel.setInputs[id])
    }

    @Test
    fun togglingACompletedSet_uncompletesItAndKeepsItsValues() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "60"))
        viewModel.onEvent(RepsChanged(id, "8"))
        viewModel.onEvent(SetCheckToggled(id))

        viewModel.onEvent(SetCheckToggled(id))

        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0, reps = 8, completed = false), stored(id))
    }

    // endregion

    // region Weight unit and language

    @Test
    fun weightTypedInPounds_isSavedInKg_andStillShowsAsTypedAfterCompleting() = runTest {
        settings.setWeightUnit(WeightUnit.LB)
        createActiveWorkout(bench.id)
        val id = setId()

        viewModel.onEvent(WeightChanged(id, "135"))
        viewModel.onEvent(RepsChanged(id, "5"))
        viewModel.onEvent(SetCheckToggled(id))

        assertEquals(WeightUnit.LB.toKg(135.0), stored(id).weightKg!!, 0.0)
        assertEquals(SetInput(weight = "135", reps = "5"), viewModel.setInputs[id])
    }

    @Test
    fun completingFromTheHint_inPounds_savesTheHintsKg_andShowsThemInPounds() = runTest {
        settings.setWeightUnit(WeightUnit.LB)
        createActiveWorkout(bench.id, history = listOf(finishedBench(100.0 to 5)))
        val id = setId()

        viewModel.onEvent(SetCheckToggled(id))

        assertEquals(100.0, stored(id).weightKg!!, 0.0)
        assertEquals(SetInput(weight = "220.46", reps = "5"), viewModel.setInputs[id])
    }

    @Test
    fun changingTheUnit_rewritesTheWeightTexts_withoutWriting() = runTest {
        val writes = mutableListOf<WorkoutSet>()
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        createViewModel(
            object : WorkoutRepository by fake {
                override suspend fun updateSet(set: WorkoutSet) {
                    writes += set
                    fake.updateSet(set)
                }
            },
        )
        viewModel.onEvent(StartClicked)
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "60"))
        writes.clear()

        settings.setWeightUnit(WeightUnit.LB)
        assertEquals("132.28", viewModel.setInputs.getValue(id).weight)
        settings.setWeightUnit(WeightUnit.KG)
        assertEquals("60", viewModel.setInputs.getValue(id).weight)

        assertTrue(writes.isEmpty())
        assertEquals(60.0, stored(id).weightKg!!, 0.0)
    }

    @Test
    fun changingTheLanguage_renamesExercises_andRewritesTheDecimalSeparator() = runTest {
        val benchTr = bench.copy(nameTr = "Bench Press TR")
        createViewModel(FakeWorkoutRepository(exercises = listOf(benchTr)))
        viewModel.onEvent(StartClicked)
        viewModel.onEvent(ExercisesPicked(listOf(benchTr.id)))
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "82.5"))

        locale.value = Locale.forLanguageTag("tr")

        assertEquals("Bench Press TR", active.exercises.single().name)
        assertEquals("82,5", viewModel.setInputs.getValue(id).weight)
        assertEquals(82.5, stored(id).weightKg!!, 0.0)
    }

    @Test
    fun changingTheLanguage_resortsTheRoutines() = runTest {
        routineRepository.saveRoutine(Routine(name = "Core"))
        routineRepository.saveRoutine(Routine(name = "Çekiş"))
        createViewModel()
        val names = { (state as WorkoutUiState.NoActiveWorkout).routines.map { it.name } }
        // English sorts "Ç" as a "C" with an accent; in Turkish it is a letter of its own after "C".
        assertEquals(listOf("Çekiş", "Core"), names())

        locale.value = Locale.forLanguageTag("tr")

        assertEquals(listOf("Core", "Çekiş"), names())
    }

    // endregion

    // region Finish and discard

    @Test
    fun finish_withoutCompletedSets_offersToDiscard() = runTest {
        createActiveWorkout(bench.id)

        viewModel.onEvent(FinishClicked)
        assertEquals(WorkoutDialog.NoCompletedSets, active.dialog)

        viewModel.onEvent(DialogDismissed)
        assertNull(active.dialog)
    }

    @Test
    fun finish_confirmed_deletesIncompleteSets_andReturnsToStart() = runTest {
        createActiveWorkout(bench.id, plank.id)
        val workoutId = active.workoutId
        val benchSetId = setId(exerciseIndex = 0)
        viewModel.onEvent(AddSetClicked(active.exercises[0].workoutExerciseId))
        viewModel.onEvent(WeightChanged(benchSetId, "60"))
        viewModel.onEvent(RepsChanged(benchSetId, "8"))
        viewModel.onEvent(SetCheckToggled(benchSetId))

        viewModel.onEvent(FinishClicked)
        assertEquals(WorkoutDialog.ConfirmFinish(incompleteSetCount = 2), active.dialog)

        viewModel.onEvent(FinishConfirmed)

        assertEquals(WorkoutUiState.NoActiveWorkout(userMessage = WorkoutMessage.WORKOUT_SAVED), state)
        val finished = repository.observeFinishedWorkouts().first().single()
        assertEquals(workoutId, finished.id)
        assertEquals(clock.instant(), finished.finishedAt)
        // Only the completed bench set is kept; the plank had no completed set and is removed.
        assertEquals(listOf(listOf(benchSetId)), finished.exercises.map { exercise -> exercise.sets.map { it.id } })
    }

    @Test
    fun discard_asksFirst_thenDeletesTheWorkout() = runTest {
        createActiveWorkout(bench.id)

        viewModel.onEvent(DiscardClicked)
        assertEquals(WorkoutDialog.ConfirmDiscard, active.dialog)

        viewModel.onEvent(DiscardConfirmed)

        assertEquals(WorkoutUiState.NoActiveWorkout(), state)
        assertNull(repository.observeActiveWorkout().first())
        assertTrue(repository.observeFinishedWorkouts().first().isEmpty())
    }

    // endregion

    // region Routines

    @Test
    fun startRoutine_opensItsExercisesAndSets_namedAfterIt_withTargetRepsAsHint() = runTest {
        val routineId = routineRepository.saveRoutine(pushDay)
        createViewModel()

        viewModel.onEvent(StartRoutineClicked(routineId))

        assertEquals("Push Day", active.name)
        assertEquals(listOf("Bench Press", "Pull-up"), active.exercises.map { it.name })
        assertEquals(listOf(3, 2), active.exercises.map { it.sets.size })
        assertEquals(listOf(8, 8, 8), sets(exerciseIndex = 0).map { it.hint?.reps })
        assertEquals(listOf(null, null), sets(exerciseIndex = 1).map { it.hint?.reps })
    }

    @Test
    fun startRoutine_completingASet_usesTargetReps_andTheExercisesRestTime() = runTest {
        val routineId = routineRepository.saveRoutine(pushDay)
        createViewModel()
        viewModel.onEvent(StartRoutineClicked(routineId))
        val id = setId()
        viewModel.onEvent(WeightChanged(id, "60"))

        viewModel.onEvent(SetCheckToggled(id))

        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0, reps = 8, completed = true), stored(id))
        assertEquals(RestTimerState(endsAt = clock.instant().plusSeconds(120), totalSec = 120), restTimer.state.value)
    }

    @Test
    fun startRoutine_thatNoLongerExists_staysOnTheStartScreen() = runTest {
        createViewModel()

        viewModel.onEvent(StartRoutineClicked(routineId = 42))

        assertEquals(WorkoutUiState.NoActiveWorkout(), state)
    }

    @Test
    fun saveAsRoutine_afterFinishing_validatesTheName_andSavesTheWorkoutAsRoutine() = runTest {
        val routineId = routineRepository.saveRoutine(pushDay)
        createViewModel()
        viewModel.onEvent(StartRoutineClicked(routineId))
        viewModel.onEvent(WeightChanged(setId(), "60"))
        viewModel.onEvent(SetCheckToggled(setId()))
        viewModel.onEvent(FinishConfirmed)
        assertEquals(WorkoutMessage.WORKOUT_SAVED, startState.userMessage)

        // The snackbar action opens the dialog with the workout's name; the snackbar is then done.
        viewModel.onEvent(SaveAsRoutineClicked)
        viewModel.onEvent(MessageShown)
        assertEquals(SaveAsRoutineDialog(), startState.saveAsRoutine)
        assertNull(startState.userMessage)
        assertEquals("Push Day", viewModel.routineName)

        viewModel.onEvent(RoutineNameChanged("   "))
        viewModel.onEvent(SaveRoutineConfirmed)
        assertEquals(SaveAsRoutineDialog(RoutineNameError.BLANK), startState.saveAsRoutine)

        viewModel.onEvent(RoutineNameChanged("x".repeat(51)))
        assertEquals(SaveAsRoutineDialog(), startState.saveAsRoutine)
        viewModel.onEvent(SaveRoutineConfirmed)
        assertEquals(SaveAsRoutineDialog(RoutineNameError.TOO_LONG), startState.saveAsRoutine)

        viewModel.onEvent(RoutineNameChanged("  Push Day (heavy) "))
        viewModel.onEvent(SaveRoutineConfirmed)

        assertNull(startState.saveAsRoutine)
        assertEquals(WorkoutMessage.ROUTINE_SAVED, startState.userMessage)
        val saved = routineRepository.observeRoutines().first().single { it.id != routineId }
        assertEquals("Push Day (heavy)", saved.name)
        // Only the bench press had a completed set, so the pull-up was removed when finishing.
        assertEquals(
            listOf(RoutineExercise(exercise = bench, order = 0, targetSets = 1, targetReps = 8, restSec = 120)),
            saved.exercises.map { it.copy(id = 0) },
        )
    }

    @Test
    fun saveAsRoutine_ofAnEmptyWorkout_startsWithAnEmptyName_andCanBeDismissed() = runTest {
        createActiveWorkout(bench.id)
        viewModel.onEvent(WeightChanged(setId(), "60"))
        viewModel.onEvent(RepsChanged(setId(), "8"))
        viewModel.onEvent(SetCheckToggled(setId()))
        viewModel.onEvent(FinishConfirmed)

        viewModel.onEvent(SaveAsRoutineClicked)
        assertEquals("", viewModel.routineName)

        viewModel.onEvent(DialogDismissed)
        assertNull(startState.saveAsRoutine)
        assertTrue(routineRepository.observeRoutines().first().isEmpty())
    }

    @Test
    fun finish_ofAWorkoutDiscardedMeanwhile_showsNoMessage_andOffersNoRoutine() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        createViewModel()
        viewModel.onEvent(StartClicked)
        advanceUntilIdle()
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        advanceUntilIdle()
        viewModel.onEvent(WeightChanged(setId(), "60"))
        viewModel.onEvent(RepsChanged(setId(), "8"))
        viewModel.onEvent(SetCheckToggled(setId()))
        advanceUntilIdle()

        // Both requests are queued before either runs; the discard comes first.
        viewModel.onEvent(DiscardConfirmed)
        viewModel.onEvent(FinishConfirmed)
        advanceUntilIdle()
        viewModel.onEvent(SaveAsRoutineClicked)

        assertEquals(WorkoutUiState.NoActiveWorkout(), state)
        assertTrue(repository.observeFinishedWorkouts().first().isEmpty())
    }

    @Test
    fun startingAWorkout_forgetsTheFinishedOne_andItsMessage() = runTest {
        createActiveWorkout(bench.id)
        viewModel.onEvent(WeightChanged(setId(), "60"))
        viewModel.onEvent(RepsChanged(setId(), "8"))
        viewModel.onEvent(SetCheckToggled(setId()))
        viewModel.onEvent(FinishConfirmed)

        // E.g. the snackbar is still visible when the next workout is started and then discarded.
        viewModel.onEvent(StartClicked)
        viewModel.onEvent(DiscardConfirmed)
        viewModel.onEvent(SaveAsRoutineClicked)

        assertEquals(WorkoutUiState.NoActiveWorkout(), state)
    }

    private val startState get() = state as WorkoutUiState.NoActiveWorkout

    /** Bench press 3 × 8 with 120 s rest, then pull-ups 2 sets without targets. */
    private val pushDay = Routine(
        name = "Push Day",
        exercises = listOf(
            RoutineExercise(exercise = bench, order = 0, targetSets = 3, targetReps = 8, restSec = 120),
            RoutineExercise(exercise = pullUp, order = 1, targetSets = 2),
        ),
    )

    // endregion

    // region Records

    @Test
    fun finish_breakingTheEstimated1rmRecord_celebratesWithEveryBrokenRecord() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 5)))

        finishWithBench(85.0 to 5)

        val expected = RecordCelebration(
            listOf(
                RecordBadgeUi("Bench Press", RecordType.HEAVIEST_WEIGHT, valueKg = 85.0, previousKg = 80.0),
                RecordBadgeUi(
                    "Bench Press",
                    RecordType.ESTIMATED_ONE_REP_MAX,
                    valueKg = estimatedOneRepMaxKg(85.0, 5),
                    previousKg = estimatedOneRepMaxKg(80.0, 5),
                ),
                RecordBadgeUi("Bench Press", RecordType.WORKOUT_VOLUME, valueKg = 425.0, previousKg = 400.0),
            ),
        )
        assertEquals(expected, startState.celebration)
        assertEquals(WorkoutMessage.WORKOUT_SAVED, startState.userMessage)
    }

    @Test
    fun finish_breakingOnlyTheVolumeRecord_doesNotCelebrate() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 5)))
        val workoutId = active.workoutId

        // Same best set (weight and e1RM tie), but more volume.
        finishWithBench(80.0 to 5, 60.0 to 5)

        assertEquals(listOf(RecordType.WORKOUT_VOLUME), DetectNewRecordsUseCase(repository)(workoutId).map { it.type })
        assertEquals(WorkoutUiState.NoActiveWorkout(userMessage = WorkoutMessage.WORKOUT_SAVED), state)
    }

    @Test
    fun finish_breakingOnlyTheHeaviestWeightRecord_doesNotCelebrate() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 10)))
        val workoutId = active.workoutId

        // Heavier, but the single rep estimates a lower 1RM than 80 kg × 10.
        finishWithBench(85.0 to 1)

        assertEquals(listOf(RecordType.HEAVIEST_WEIGHT), DetectNewRecordsUseCase(repository)(workoutId).map { it.type })
        assertEquals(WorkoutUiState.NoActiveWorkout(userMessage = WorkoutMessage.WORKOUT_SAVED), state)
    }

    @Test
    fun finish_ofTheFirstWorkout_doesNotCelebrate() = runTest {
        createActiveWorkout(bench.id)

        finishWithBench(100.0 to 5)

        assertEquals(WorkoutUiState.NoActiveWorkout(userMessage = WorkoutMessage.WORKOUT_SAVED), state)
    }

    @Test
    fun dismissingTheCelebration_clearsIt_andKeepsTheMessageForAfterwards() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 5)))
        finishWithBench(85.0 to 5)
        assertNotNull(startState.celebration)

        viewModel.onEvent(RecordCelebrationDismissed)

        assertEquals(WorkoutUiState.NoActiveWorkout(userMessage = WorkoutMessage.WORKOUT_SAVED), state)
    }

    @Test
    fun finish_whenDetectingRecordsFails_stillFinishes_withoutCelebration() = runTest {
        val fake = FakeWorkoutRepository(listOf(bench, pullUp, plank), listOf(finishedBench(80.0 to 5)))
        val failing = object : WorkoutRepository by fake {
            override fun observeFinishedWorkouts(): Flow<List<Workout>> = flow { error("Database closed") }
        }
        createViewModel(fake, detectNewRecords = DetectNewRecordsUseCase(failing))
        viewModel.onEvent(StartClicked)
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val workoutId = active.workoutId

        finishWithBench(85.0 to 5)

        assertEquals(WorkoutUiState.NoActiveWorkout(userMessage = WorkoutMessage.WORKOUT_SAVED), state)
        assertNotNull(repository.observeFinishedWorkouts().first().find { it.id == workoutId }?.finishedAt)
        viewModel.onEvent(SaveAsRoutineClicked)
        assertEquals(SaveAsRoutineDialog(), startState.saveAsRoutine)
    }

    @Test
    fun startingAWorkout_whileRecordsAreDetected_dropsTheCelebrationAndMessage() = runTest {
        val fake = FakeWorkoutRepository(listOf(bench, pullUp, plank), listOf(finishedBench(80.0 to 5)))
        val detectionMayRun = CompletableDeferred<Unit>()
        val gated = object : WorkoutRepository by fake {
            override fun observeFinishedWorkouts(): Flow<List<Workout>> = flow {
                detectionMayRun.await()
                emitAll(fake.observeFinishedWorkouts())
            }
        }
        createViewModel(fake, detectNewRecords = DetectNewRecordsUseCase(gated))
        viewModel.onEvent(StartClicked)
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        finishWithBench(85.0 to 5)

        // The next workout is started (and discarded) before the records of the finished one are known.
        viewModel.onEvent(StartClicked)
        viewModel.onEvent(DiscardConfirmed)
        detectionMayRun.complete(Unit)

        assertEquals(WorkoutUiState.NoActiveWorkout(), state)
    }

    /** Logs one completed bench press set per (weight, reps) pair in the first exercise, then finishes. */
    private fun finishWithBench(vararg sets: Pair<Double, Int>) {
        repeat(sets.size - 1) { viewModel.onEvent(AddSetClicked(active.exercises[0].workoutExerciseId)) }
        sets.forEachIndexed { index, (weight, reps) ->
            val id = setId(setIndex = index)
            viewModel.onEvent(WeightChanged(id, weight.toString()))
            viewModel.onEvent(RepsChanged(id, reps.toString()))
            viewModel.onEvent(SetCheckToggled(id))
        }
        viewModel.onEvent(FinishConfirmed)
    }

    // endregion

    /** A finished workout with one bench press set per (weight, reps) pair. */
    private fun finishedBench(vararg sets: Pair<Double, Int>) = Workout(
        id = 100,
        startedAt = Instant.EPOCH,
        finishedAt = Instant.EPOCH.plusSeconds(3_600),
        exercises = listOf(
            WorkoutExercise(
                id = 100,
                exercise = bench,
                order = 0,
                sets = sets.mapIndexed { index, (weight, reps) ->
                    WorkoutSet(id = 100L + index, order = index, weightKg = weight, reps = reps, completed = true)
                },
            ),
        ),
    )
}
