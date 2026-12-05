package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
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
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.FinishConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RepsChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.WeightChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartClicked
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule

/**
 * Base of the workout tab tests: runs [ActiveWorkoutViewModel] and [WorkoutStartViewModel] against the real use
 * cases and [FakeWorkoutRepository], wired like `WorkoutScreen` does (finished workouts are passed from the former to
 * the latter). The main dispatcher is unconfined, so every event (including its database writes) has been fully
 * handled when `onEvent` returns.
 */
// Abstract only so that it is not run as a test class itself.
@Suppress("UnnecessaryAbstractClass")
@OptIn(ExperimentalCoroutinesApi::class)
abstract class WorkoutTabTestBase {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    protected val clock = MutableClock(Instant.ofEpochSecond(1_000))
    protected val restTimer = RestTimerImpl(clock)
    protected val routineRepository = FakeRoutineRepository()
    protected val settings = FakeSettingsRepository()
    protected val locale = MutableStateFlow(Locale.ENGLISH)

    protected lateinit var repository: WorkoutRepository
    protected lateinit var activeViewModel: ActiveWorkoutViewModel
    protected lateinit var startViewModel: WorkoutStartViewModel

    /** Creates both ViewModels and keeps their `uiState` subscribed for the whole test. */
    protected fun TestScope.createViewModels(
        repository: WorkoutRepository = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank)),
        language: String = "en",
        detectNewRecords: DetectNewRecordsUseCase = DetectNewRecordsUseCase(repository),
        routines: RoutineRepository = routineRepository,
    ) {
        this@WorkoutTabTestBase.repository = repository
        locale.value = Locale.forLanguageTag(language)
        activeViewModel = ActiveWorkoutViewModel(
            observeActiveWorkout = ObserveActiveWorkoutUseCase(repository),
            addExercisesToWorkout = AddExercisesToWorkoutUseCase(repository),
            completeSet = CompleteSetUseCase(repository, restTimer, settings),
            finishWorkout = FinishWorkoutUseCase(repository, restTimer, clock),
            discardWorkout = DiscardWorkoutUseCase(repository, restTimer),
            repository = repository,
            settingsRepository = settings,
            locale = locale,
        )
        startViewModel = WorkoutStartViewModel(
            startWorkout = StartWorkoutUseCase(repository, clock),
            startWorkoutFromRoutine = StartWorkoutFromRoutineUseCase(repository, routines, clock),
            saveWorkoutAsRoutine = SaveWorkoutAsRoutineUseCase(repository, routines),
            detectNewRecords = detectNewRecords,
            routineRepository = routines,
            locale = locale,
        )
        val unconfined = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(unconfined) { activeViewModel.uiState.collect {} }
        backgroundScope.launch(unconfined) { startViewModel.uiState.collect {} }
        backgroundScope.launch(unconfined) { activeViewModel.finishedWorkouts.collect(startViewModel::onEvent) }
    }

    /** Starts a workout with [exercises] (one empty set each). */
    protected fun TestScope.createActiveWorkout(
        vararg exercises: Long,
        language: String = "en",
        history: List<Workout> = emptyList(),
    ) {
        createViewModels(FakeWorkoutRepository(listOf(bench, pullUp, plank), history), language)
        startViewModel.onEvent(StartClicked)
        if (exercises.isNotEmpty()) activeViewModel.onEvent(ExercisesPicked(exercises.toList()))
    }

    protected val state get() = activeViewModel.uiState.value

    protected val active get() = state as ActiveWorkoutUiState.Active

    protected val startState get() = startViewModel.uiState.value

    protected fun sets(exerciseIndex: Int = 0) = active.exercises[exerciseIndex].sets

    protected fun setId(exerciseIndex: Int = 0, setIndex: Int = 0) = sets(exerciseIndex)[setIndex].setId

    protected suspend fun stored(setId: Long): WorkoutSet = repository.observeActiveWorkout().first()!!
        .exercises.flatMap { it.sets }.single { it.id == setId }

    /** Logs one completed bench press set per (weight, reps) pair in the first exercise, then finishes. */
    protected fun finishWithBench(vararg sets: Pair<Double, Int>) {
        repeat(sets.size - 1) { activeViewModel.onEvent(AddSetClicked(active.exercises[0].workoutExerciseId)) }
        sets.forEachIndexed { index, (weight, reps) ->
            val id = setId(setIndex = index)
            activeViewModel.onEvent(WeightChanged(id, weight.toString()))
            activeViewModel.onEvent(RepsChanged(id, reps.toString()))
            activeViewModel.onEvent(SetCheckToggled(id))
        }
        activeViewModel.onEvent(FinishConfirmed)
    }

    /** Bench press 3 × 8 with 120 s rest, then pull-ups 2 sets without targets. */
    protected val pushDay = Routine(
        name = "Push Day",
        exercises = listOf(
            RoutineExercise(exercise = bench, order = 0, targetSets = 3, targetReps = 8, restSec = 120),
            RoutineExercise(exercise = pullUp, order = 1, targetSets = 2),
        ),
    )

    /** A finished workout with one bench press set per (weight, reps) pair. */
    protected fun finishedBench(vararg sets: Pair<Double, Int>) = Workout(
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
