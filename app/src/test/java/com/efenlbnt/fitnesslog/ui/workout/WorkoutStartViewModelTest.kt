package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.model.estimatedOneRepMaxKg
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.DetectNewRecordsUseCase
import com.efenlbnt.fitnesslog.domain.usecase.SaveWorkoutAsRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutFromRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.StartWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.ui.components.RoutineNameError
import com.efenlbnt.fitnesslog.ui.records.RecordBadgeUi
import com.efenlbnt.fitnesslog.ui.records.RecordCelebration
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.FinishConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RepsChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.WeightChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.RecordCelebrationDismissed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.SaveRoutineConfirmed
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartClicked
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartRoutineClicked
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The start screen of the workout tab ([WorkoutStartViewModel]): starting, routines, and what follows finishing a
 * workout; see [WorkoutTabTestBase] for the setup.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutStartViewModelTest : WorkoutTabTestBase() {

    // region Loading and starting

    @Test
    fun routines_areLoadingUntilTheDatabaseAnswers() = runTest {
        val routines = MutableSharedFlow<List<Routine>>(replay = 1)
        val viewModel = WorkoutStartViewModel(
            startWorkout = StartWorkoutUseCase(FakeWorkoutRepository(), clock),
            startWorkoutFromRoutine = StartWorkoutFromRoutineUseCase(FakeWorkoutRepository(), routineRepository, clock),
            saveWorkoutAsRoutine = SaveWorkoutAsRoutineUseCase(FakeWorkoutRepository(), routineRepository),
            detectNewRecords = DetectNewRecordsUseCase(FakeWorkoutRepository()),
            routineRepository = object : RoutineRepository by routineRepository {
                override fun observeRoutines(): Flow<List<Routine>> = routines
            },
            locale = locale,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertEquals(WorkoutStartUiState(isLoading = true), viewModel.uiState.value)

        routines.emit(emptyList())

        assertEquals(WorkoutStartUiState(), viewModel.uiState.value)
    }

    @Test
    fun start_opensAnEmptyWorkout_andStartingAgainKeepsIt() = runTest {
        createViewModels()

        startViewModel.onEvent(StartClicked)
        val workoutId = active.workoutId
        assertEquals(clock.instant(), active.startedAt)
        assertTrue(active.exercises.isEmpty())

        startViewModel.onEvent(StartClicked)
        assertEquals(workoutId, active.workoutId)
    }

    @Test
    fun failedStart_showsFailed_andStartingIsPossibleAgain() = runTest {
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        var failCreate = true
        createViewModels(
            object : WorkoutRepository by fake {
                override suspend fun createWorkout(startedAt: Instant, name: String?): Long {
                    if (failCreate) error("Disk full")
                    return fake.createWorkout(startedAt, name)
                }
            },
        )

        startViewModel.onEvent(StartClicked)

        assertEquals(WorkoutStartUiState(userMessage = WorkoutMessage.FAILED), startState)
        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)

        startViewModel.onEvent(MessageShown)
        failCreate = false
        startViewModel.onEvent(StartClicked)
        assertTrue(state is ActiveWorkoutUiState.Active)
    }

    // endregion

    // region Routines

    @Test
    fun changingTheLanguage_resortsTheRoutines() = runTest {
        routineRepository.saveRoutine(Routine(name = "Core"))
        routineRepository.saveRoutine(Routine(name = "Çekiş"))
        createViewModels()
        val names = { startState.routines.map { it.name } }
        // English sorts "Ç" as a "C" with an accent; in Turkish it is a letter of its own after "C".
        assertEquals(listOf("Çekiş", "Core"), names())

        locale.value = Locale.forLanguageTag("tr")

        assertEquals(listOf("Core", "Çekiş"), names())
    }

    @Test
    fun startRoutine_opensItsExercisesAndSets_namedAfterIt_withTargetRepsAsHint() = runTest {
        val routineId = routineRepository.saveRoutine(pushDay)
        createViewModels()

        startViewModel.onEvent(StartRoutineClicked(routineId))

        assertEquals("Push Day", active.name)
        assertEquals(listOf("Bench Press", "Pull-up"), active.exercises.map { it.name })
        assertEquals(listOf(3, 2), active.exercises.map { it.sets.size })
        assertEquals(listOf(8, 8, 8), sets(exerciseIndex = 0).map { it.hint?.reps })
        assertEquals(listOf(null, null), sets(exerciseIndex = 1).map { it.hint?.reps })
    }

    @Test
    fun startRoutine_completingASet_usesTargetReps_andTheExercisesRestTime() = runTest {
        val routineId = routineRepository.saveRoutine(pushDay)
        createViewModels()
        startViewModel.onEvent(StartRoutineClicked(routineId))
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "60"))

        activeViewModel.onEvent(SetCheckToggled(id))

        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0, reps = 8, completed = true), stored(id))
        assertEquals(RestTimerState(endsAt = clock.instant().plusSeconds(120), totalSec = 120), restTimer.state.value)
    }

    @Test
    fun startRoutine_thatNoLongerExists_staysOnTheStartScreen() = runTest {
        createViewModels()

        startViewModel.onEvent(StartRoutineClicked(routineId = 42))

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertEquals(WorkoutStartUiState(), startState)
    }

    @Test
    fun saveAsRoutine_afterFinishing_validatesTheName_andSavesTheWorkoutAsRoutine() = runTest {
        val routineId = routineRepository.saveRoutine(pushDay)
        createViewModels()
        startViewModel.onEvent(StartRoutineClicked(routineId))
        activeViewModel.onEvent(WeightChanged(setId(), "60"))
        activeViewModel.onEvent(SetCheckToggled(setId()))
        activeViewModel.onEvent(FinishConfirmed)
        assertEquals(WorkoutMessage.WORKOUT_SAVED, startState.userMessage)

        // The snackbar action opens the dialog with the workout's name; the snackbar is then done.
        startViewModel.onEvent(SaveAsRoutineClicked)
        startViewModel.onEvent(MessageShown)
        assertEquals(SaveAsRoutineDialog(), startState.saveAsRoutine)
        assertNull(startState.userMessage)
        assertEquals("Push Day", startViewModel.routineName)

        startViewModel.onEvent(RoutineNameChanged("   "))
        startViewModel.onEvent(SaveRoutineConfirmed)
        assertEquals(SaveAsRoutineDialog(RoutineNameError.BLANK), startState.saveAsRoutine)

        startViewModel.onEvent(RoutineNameChanged("x".repeat(51)))
        assertEquals(SaveAsRoutineDialog(), startState.saveAsRoutine)
        startViewModel.onEvent(SaveRoutineConfirmed)
        assertEquals(SaveAsRoutineDialog(RoutineNameError.TOO_LONG), startState.saveAsRoutine)

        startViewModel.onEvent(RoutineNameChanged("  Push Day (heavy) "))
        startViewModel.onEvent(SaveRoutineConfirmed)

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
        activeViewModel.onEvent(WeightChanged(setId(), "60"))
        activeViewModel.onEvent(RepsChanged(setId(), "8"))
        activeViewModel.onEvent(SetCheckToggled(setId()))
        activeViewModel.onEvent(FinishConfirmed)

        startViewModel.onEvent(SaveAsRoutineClicked)
        assertEquals("", startViewModel.routineName)

        startViewModel.onEvent(WorkoutStartUiEvent.DialogDismissed)
        assertNull(startState.saveAsRoutine)
        assertTrue(routineRepository.observeRoutines().first().isEmpty())
    }

    @Test
    fun failedSaveAsRoutine_showsFailed() = runTest {
        val failingRoutines = object : RoutineRepository by routineRepository {
            override suspend fun saveRoutine(routine: Routine): Long = error("Disk full")
        }
        createViewModels(routines = failingRoutines)
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        finishWithBench(60.0 to 8)

        startViewModel.onEvent(SaveAsRoutineClicked)
        startViewModel.onEvent(RoutineNameChanged("Push Day"))
        startViewModel.onEvent(SaveRoutineConfirmed)

        assertNull(startState.saveAsRoutine)
        assertEquals(WorkoutMessage.FAILED, startState.userMessage)
    }

    @Test
    fun finish_ofAWorkoutDiscardedMeanwhile_showsNoMessage_andOffersNoRoutine() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        createViewModels()
        startViewModel.onEvent(StartClicked)
        advanceUntilIdle()
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        advanceUntilIdle()
        activeViewModel.onEvent(WeightChanged(setId(), "60"))
        activeViewModel.onEvent(RepsChanged(setId(), "8"))
        activeViewModel.onEvent(SetCheckToggled(setId()))
        advanceUntilIdle()

        // Both requests are queued before either runs; the discard comes first.
        activeViewModel.onEvent(DiscardConfirmed)
        activeViewModel.onEvent(FinishConfirmed)
        advanceUntilIdle()
        startViewModel.onEvent(SaveAsRoutineClicked)

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertEquals(WorkoutStartUiState(), startState)
        assertTrue(repository.observeFinishedWorkouts().first().isEmpty())
    }

    @Test
    fun startingAWorkout_forgetsTheFinishedOne_andItsMessage() = runTest {
        createActiveWorkout(bench.id)
        activeViewModel.onEvent(WeightChanged(setId(), "60"))
        activeViewModel.onEvent(RepsChanged(setId(), "8"))
        activeViewModel.onEvent(SetCheckToggled(setId()))
        activeViewModel.onEvent(FinishConfirmed)

        // E.g. the snackbar is still visible when the next workout is started and then discarded.
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(DiscardConfirmed)
        startViewModel.onEvent(SaveAsRoutineClicked)

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertEquals(WorkoutStartUiState(), startState)
    }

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
        assertEquals(WorkoutStartUiState(userMessage = WorkoutMessage.WORKOUT_SAVED), startState)
    }

    @Test
    fun finish_breakingOnlyTheHeaviestWeightRecord_doesNotCelebrate() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 10)))
        val workoutId = active.workoutId

        // Heavier, but the single rep estimates a lower 1RM than 80 kg × 10.
        finishWithBench(85.0 to 1)

        assertEquals(listOf(RecordType.HEAVIEST_WEIGHT), DetectNewRecordsUseCase(repository)(workoutId).map { it.type })
        assertEquals(WorkoutStartUiState(userMessage = WorkoutMessage.WORKOUT_SAVED), startState)
    }

    @Test
    fun finish_ofTheFirstWorkout_doesNotCelebrate() = runTest {
        createActiveWorkout(bench.id)

        finishWithBench(100.0 to 5)

        assertEquals(WorkoutStartUiState(userMessage = WorkoutMessage.WORKOUT_SAVED), startState)
    }

    @Test
    fun dismissingTheCelebration_clearsIt_andKeepsTheMessageForAfterwards() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 5)))
        finishWithBench(85.0 to 5)
        assertNotNull(startState.celebration)

        startViewModel.onEvent(RecordCelebrationDismissed)

        assertEquals(WorkoutStartUiState(userMessage = WorkoutMessage.WORKOUT_SAVED), startState)
    }

    @Test
    fun finish_whenDetectingRecordsFails_stillFinishes_withoutCelebration() = runTest {
        val fake = FakeWorkoutRepository(listOf(bench, pullUp, plank), listOf(finishedBench(80.0 to 5)))
        val failing = object : WorkoutRepository by fake {
            override fun observeFinishedWorkouts(): Flow<List<Workout>> = flow { error("Database closed") }
        }
        createViewModels(fake, detectNewRecords = DetectNewRecordsUseCase(failing))
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val workoutId = active.workoutId

        finishWithBench(85.0 to 5)

        assertEquals(WorkoutStartUiState(userMessage = WorkoutMessage.WORKOUT_SAVED), startState)
        assertNotNull(repository.observeFinishedWorkouts().first().find { it.id == workoutId }?.finishedAt)
        startViewModel.onEvent(SaveAsRoutineClicked)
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
        createViewModels(fake, detectNewRecords = DetectNewRecordsUseCase(gated))
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        finishWithBench(85.0 to 5)

        // The next workout is started (and discarded) before the records of the finished one are known.
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(DiscardConfirmed)
        detectionMayRun.complete(Unit)

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertEquals(WorkoutStartUiState(), startState)
    }

    // endregion
}
