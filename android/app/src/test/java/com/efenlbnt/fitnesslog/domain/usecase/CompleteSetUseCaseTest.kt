package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.domain.model.DEFAULT_REST_SEC
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.RestTimerState
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompleteSetUseCaseTest {

    // One empty, stored set per exercise type: bench (WEIGHT_REPS), pull-up (BODYWEIGHT_REPS), plank (DURATION).
    private val benchSet = WorkoutSet(id = 1, order = 0)
    private val pullUpSet = WorkoutSet(id = 2, order = 0)
    private val plankSet = WorkoutSet(id = 3, order = 0)
    private val workout = Workout(
        id = 1,
        startedAt = Instant.EPOCH,
        exercises = listOf(
            WorkoutExercise(id = 1, exercise = bench, order = 0, sets = listOf(benchSet)),
            WorkoutExercise(id = 2, exercise = pullUp, order = 1, sets = listOf(pullUpSet)),
            WorkoutExercise(id = 3, exercise = plank, order = 2, sets = listOf(plankSet)),
        ),
    )

    private val now = Instant.ofEpochSecond(1_000)
    private val clock = MutableClock(now)
    private val repository = FakeWorkoutRepository(workouts = listOf(workout))
    private val restTimer = RestTimerImpl(clock)
    private val settings = FakeSettingsRepository()
    private val completeSet = CompleteSetUseCase(repository, restTimer, settings)

    private suspend fun stored(setId: Long): WorkoutSet =
        repository.observeWorkout(workout.id).first()!!.exercises.flatMap { it.sets }.single { it.id == setId }

    private val defaultRest =
        RestTimerState(endsAt = now.plusSeconds(DEFAULT_REST_SEC.toLong()), totalSec = DEFAULT_REST_SEC)

    @Test
    fun save_failingSettingsRead_writesNothing() = runTest {
        val failingSettings = object : SettingsRepository by settings {
            override val settings: StateFlow<UserSettings> get() = error("Could not read the settings")
        }
        val useCase = CompleteSetUseCase(repository, restTimer, failingSettings)

        val failure = runCatching { useCase.save(benchSet.copy(weightKg = 60.0, reps = 8, completed = true), null) }

        assertTrue(failure.isFailure)
        assertEquals(benchSet, stored(benchSet.id))
        assertNull(restTimer.state.value)
    }

    // WEIGHT_REPS

    @Test
    fun weightReps_emptyFieldsAreFilledFromHint_savedAsCompleted_andRestTimerStarts() = runTest {
        val hint = WorkoutSet(id = 9, order = 0, weightKg = 60.0, reps = 8, completed = true)

        val result = completeSet(benchSet, ExerciseType.WEIGHT_REPS, hint, restSec = null)

        val expected = benchSet.copy(weightKg = 60.0, reps = 8, completed = true)
        assertEquals(CompleteSetResult.Completed(expected), result)
        assertEquals(expected, stored(benchSet.id))
        assertEquals(defaultRest, restTimer.state.value)
    }

    @Test
    fun weightReps_typedValueIsNotOverwrittenByHint_otherFieldIsFilled() = runTest {
        val typed = benchSet.copy(weightKg = 70.0)
        val hint = WorkoutSet(id = 9, order = 0, weightKg = 60.0, reps = 8)

        val result = completeSet(typed, ExerciseType.WEIGHT_REPS, hint, restSec = null)

        assertEquals(CompleteSetResult.Completed(benchSet.copy(weightKg = 70.0, reps = 8, completed = true)), result)
    }

    @Test
    fun weightReps_withoutHint_missingWeightAndReps_savesNothing_andTimerStaysOff() = runTest {
        val result = completeSet(benchSet, ExerciseType.WEIGHT_REPS, previous = null, restSec = null)

        assertEquals(CompleteSetResult.MissingValues(setOf(SetField.WEIGHT, SetField.REPS)), result)
        assertEquals(benchSet, stored(benchSet.id))
        assertNull(restTimer.state.value)
    }

    @Test
    fun weightReps_hintWithoutReps_reportsOnlyReps_andSavesNothing() = runTest {
        // The hint can be a not completed set above with only a weight entered.
        val hint = WorkoutSet(id = 9, order = 0, weightKg = 60.0)

        val result = completeSet(benchSet, ExerciseType.WEIGHT_REPS, hint, restSec = null)

        assertEquals(CompleteSetResult.MissingValues(setOf(SetField.REPS)), result)
        assertEquals(benchSet, stored(benchSet.id))
        assertNull(restTimer.state.value)
    }

    // BODYWEIGHT_REPS

    @Test
    fun bodyweightReps_onlyRepsRequired_addedWeightStaysEmpty() = runTest {
        val hint = WorkoutSet(id = 9, order = 0, reps = 10, completed = true)

        val result = completeSet(pullUpSet, ExerciseType.BODYWEIGHT_REPS, hint, restSec = null)

        val expected = pullUpSet.copy(reps = 10, completed = true)
        assertEquals(CompleteSetResult.Completed(expected), result)
        assertEquals(expected, stored(pullUpSet.id))
        assertEquals(defaultRest, restTimer.state.value)
    }

    @Test
    fun bodyweightReps_addedWeightIsFilledFromHint() = runTest {
        val hint = WorkoutSet(id = 9, order = 0, weightKg = 10.0, reps = 6, completed = true)

        val result = completeSet(pullUpSet.copy(reps = 8), ExerciseType.BODYWEIGHT_REPS, hint, restSec = null)

        assertEquals(CompleteSetResult.Completed(pullUpSet.copy(weightKg = 10.0, reps = 8, completed = true)), result)
    }

    @Test
    fun bodyweightReps_missingReps_isReportedEvenWithWeight() = runTest {
        val result =
            completeSet(pullUpSet.copy(weightKg = 10.0), ExerciseType.BODYWEIGHT_REPS, previous = null, restSec = null)

        assertEquals(CompleteSetResult.MissingValues(setOf(SetField.REPS)), result)
        assertEquals(pullUpSet, stored(pullUpSet.id))
        assertNull(restTimer.state.value)
    }

    // DURATION

    @Test
    fun duration_onlyDurationIsFilledFromHint_weightAndRepsAreIgnored() = runTest {
        val hint = WorkoutSet(id = 9, order = 0, weightKg = 20.0, reps = 5, durationSec = 60, completed = true)

        val result = completeSet(plankSet, ExerciseType.DURATION, hint, restSec = null)

        val expected = plankSet.copy(durationSec = 60, completed = true)
        assertEquals(CompleteSetResult.Completed(expected), result)
        assertEquals(expected, stored(plankSet.id))
        assertEquals(defaultRest, restTimer.state.value)
    }

    @Test
    fun duration_missingDuration_isReported_weightAndRepsDoNotCount() = runTest {
        val typed = plankSet.copy(weightKg = 20.0, reps = 5)

        val result = completeSet(typed, ExerciseType.DURATION, previous = null, restSec = null)

        assertEquals(CompleteSetResult.MissingValues(setOf(SetField.DURATION)), result)
        assertEquals(plankSet, stored(plankSet.id))
        assertNull(restTimer.state.value)
    }

    // prepare (used by the ViewModel to update its state before saving)

    @Test
    fun prepare_fillsAndChecksLikeInvoke_butSavesNothing_andTimerStaysOff() = runTest {
        val hint = WorkoutSet(id = 9, order = 0, weightKg = 60.0, reps = 8, completed = true)

        val completed = completeSet.prepare(benchSet, ExerciseType.WEIGHT_REPS, hint)
        val missing = completeSet.prepare(benchSet, ExerciseType.WEIGHT_REPS, previous = null)

        assertEquals(
            CompleteSetResult.Completed(benchSet.copy(weightKg = 60.0, reps = 8, completed = true)),
            completed,
        )
        assertEquals(CompleteSetResult.MissingValues(setOf(SetField.WEIGHT, SetField.REPS)), missing)
        assertEquals(benchSet, stored(benchSet.id))
        assertNull(restTimer.state.value)
    }

    // Rest timer

    @Test
    fun exerciseRestTime_isUsedInsteadOfTheDefault() = runTest {
        completeSet(benchSet.copy(weightKg = 60.0, reps = 8), ExerciseType.WEIGHT_REPS, previous = null, restSec = 120)

        assertEquals(RestTimerState(endsAt = now.plusSeconds(120), totalSec = 120), restTimer.state.value)
    }

    @Test
    fun withoutExerciseRestTime_theDefaultRestSettingIsUsed_andZeroMeansNoTimer() = runTest {
        val filled = benchSet.copy(weightKg = 60.0, reps = 8)
        settings.setDefaultRestSec(45)

        completeSet(filled, ExerciseType.WEIGHT_REPS, previous = null, restSec = null)
        assertEquals(RestTimerState(endsAt = now.plusSeconds(45), totalSec = 45), restTimer.state.value)

        settings.setDefaultRestSec(0)
        completeSet(filled, ExerciseType.WEIGHT_REPS, previous = null, restSec = null)
        assertNull(restTimer.state.value)
    }

    @Test
    fun exerciseRestTime_winsOverTheDefaultRestSetting_includingZero() = runTest {
        val filled = benchSet.copy(weightKg = 60.0, reps = 8)
        settings.setDefaultRestSec(45)

        completeSet(filled, ExerciseType.WEIGHT_REPS, previous = null, restSec = 120)
        assertEquals(RestTimerState(endsAt = now.plusSeconds(120), totalSec = 120), restTimer.state.value)

        completeSet(filled, ExerciseType.WEIGHT_REPS, previous = null, restSec = 0)
        assertNull(restTimer.state.value)
    }

    @Test
    fun zeroRestTime_startsNoTimer_andStopsARunningOne() = runTest {
        restTimer.start(30)

        val filled = benchSet.copy(weightKg = 60.0, reps = 8)

        val result = completeSet(filled, ExerciseType.WEIGHT_REPS, previous = null, restSec = 0)

        assertEquals(CompleteSetResult.Completed(filled.copy(completed = true)), result)
        assertNull(restTimer.state.value)
    }

    @Test
    fun runningRestTimer_isRestartedWithDefaultRest() = runTest {
        restTimer.start(30)
        clock.advanceBy(Duration.ofSeconds(10))

        completeSet(benchSet.copy(weightKg = 60.0, reps = 8), ExerciseType.WEIGHT_REPS, previous = null, restSec = null)

        val restartedAt = now.plusSeconds(10)
        assertEquals(
            RestTimerState(endsAt = restartedAt.plusSeconds(DEFAULT_REST_SEC.toLong()), totalSec = DEFAULT_REST_SEC),
            restTimer.state.value,
        )
    }
}
