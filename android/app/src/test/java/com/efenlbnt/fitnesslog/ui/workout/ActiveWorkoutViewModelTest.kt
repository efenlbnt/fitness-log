package com.efenlbnt.fitnesslog.ui.workout

import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DiscardClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DurationMinutesChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.DurationSecondsChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ErrorShown
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.FinishClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.FinishConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RemoveExerciseConfirmed
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.RepsChanged
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.SetCheckToggled
import com.efenlbnt.fitnesslog.ui.workout.ActiveWorkoutUiEvent.WeightChanged
import com.efenlbnt.fitnesslog.ui.workout.WorkoutStartUiEvent.StartClicked
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The workout in progress ([ActiveWorkoutViewModel]); see [WorkoutTabTestBase] for the setup. */
@OptIn(ExperimentalCoroutinesApi::class)
class ActiveWorkoutViewModelTest : WorkoutTabTestBase() {

    // region Loading, exercises

    @Test
    fun state_isLoadingUntilTheDatabaseAnswers_thenFollowsTheActiveWorkout() = runTest {
        val activeWorkout = MutableSharedFlow<Workout?>(replay = 1)
        val fake = FakeWorkoutRepository()
        createViewModels(
            object : WorkoutRepository by fake {
                override fun observeActiveWorkout(): Flow<Workout?> = activeWorkout
            },
        )
        assertEquals(ActiveWorkoutUiState.Loading, state)

        activeWorkout.emit(null)
        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)

        activeWorkout.emit(Workout(id = 7, startedAt = clock.instant()))
        assertEquals(
            ActiveWorkoutUiState.Active(workoutId = 7, startedAt = clock.instant(), exercises = emptyList()),
            state,
        )
    }

    @Test
    fun exercisesPicked_areAppendedInPickedOrder_eachWithOneEmptySet() = runTest {
        createActiveWorkout(plank.id, bench.id)

        assertEquals(listOf("Plank", "Bench Press"), active.exercises.map { it.name })
        active.exercises.forEach { exercise ->
            val set = exercise.sets.single()
            assertEquals(1, set.number)
            assertFalse(set.completed)
            assertEquals(SetInput(), activeViewModel.setInputs[set.setId] ?: SetInput())
        }
    }

    @Test
    fun removeExercise_removesItWithItsSets() = runTest {
        createActiveWorkout(bench.id, pullUp.id)
        val removedSetId = setId(exerciseIndex = 0)

        activeViewModel.onEvent(RemoveExerciseClicked(active.exercises[0].workoutExerciseId))

        assertEquals(listOf("Pull-up"), active.exercises.map { it.name })
        assertFalse(removedSetId in activeViewModel.setInputs)
    }

    @Test
    fun removeExercise_withACompletedSet_asksFirst_andRemovesOnlyWhenConfirmed() = runTest {
        createActiveWorkout(bench.id, pullUp.id)
        val workoutExerciseId = active.exercises[0].workoutExerciseId
        completeBenchSet(setId(exerciseIndex = 0))

        activeViewModel.onEvent(RemoveExerciseClicked(workoutExerciseId))

        assertEquals(WorkoutDialog.ConfirmRemoveExercise(workoutExerciseId, "Bench Press"), active.dialog)
        assertEquals(listOf("Bench Press", "Pull-up"), active.exercises.map { it.name })

        activeViewModel.onEvent(RemoveExerciseConfirmed)

        assertNull(active.dialog)
        assertEquals(listOf("Pull-up"), active.exercises.map { it.name })
    }

    @Test
    fun removeExercise_withACompletedSet_staysWhenTheDialogIsDismissed() = runTest {
        createActiveWorkout(bench.id)
        completeBenchSet(setId())

        activeViewModel.onEvent(RemoveExerciseClicked(active.exercises[0].workoutExerciseId))
        activeViewModel.onEvent(DialogDismissed)

        assertNull(active.dialog)
        assertEquals(listOf("Bench Press"), active.exercises.map { it.name })
    }

    @Test
    fun removeExercise_withOnlyOpenSets_removesItAtOnce() = runTest {
        createActiveWorkout(bench.id)
        activeViewModel.onEvent(WeightChanged(setId(), "80"))

        activeViewModel.onEvent(RemoveExerciseClicked(active.exercises[0].workoutExerciseId))

        assertNull(active.dialog)
        assertEquals(emptyList<String>(), active.exercises.map { it.name })
    }

    @Test
    fun addAndDeleteSet_renumbersTheRemainingSets() = runTest {
        createActiveWorkout(bench.id)
        val workoutExerciseId = active.exercises[0].workoutExerciseId
        activeViewModel.onEvent(AddSetClicked(workoutExerciseId))
        activeViewModel.onEvent(AddSetClicked(workoutExerciseId))
        assertEquals(listOf(1, 2, 3), sets().map { it.number })
        val (first, second, third) = sets().map { it.setId }

        activeViewModel.onEvent(DeleteSetClicked(first))

        assertEquals(listOf(second to 1, third to 2), sets().map { it.setId to it.number })
        assertFalse(first in activeViewModel.setInputs)
    }

    @Test
    fun exercisesPicked_beforeTheActiveWorkoutHasLoaded_areStillAdded() = runTest {
        // E.g. the process died on the picker: the recreated ViewModel gets the result before its first emission.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val inProgress = Workout(id = 1, startedAt = clock.instant())
        createViewModels(FakeWorkoutRepository(listOf(bench, pullUp, plank), listOf(inProgress)))
        assertEquals(ActiveWorkoutUiState.Loading, state)

        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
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

        activeViewModel.onEvent(WeightChanged(benchSet, "82,5"))
        activeViewModel.onEvent(RepsChanged(benchSet, "8"))
        activeViewModel.onEvent(DurationSecondsChanged(plankSet, "90"))

        assertEquals(SetInput(weight = "82,5", reps = "8"), activeViewModel.setInputs[benchSet])
        assertEquals(SetInput(durationSeconds = "90"), activeViewModel.setInputs[plankSet])
        assertEquals(WorkoutSet(id = benchSet, order = 0, weightKg = 82.5, reps = 8), stored(benchSet))
        assertEquals(90, stored(plankSet).durationSec)
    }

    @Test
    fun typedDuration_isSavedAsMinutesTimesSixtyPlusSeconds_anEmptyFieldCountsAsZero() = runTest {
        createActiveWorkout(plank.id)
        val id = setId()

        activeViewModel.onEvent(DurationMinutesChanged(id, "2"))
        assertEquals(120, stored(id).durationSec)

        activeViewModel.onEvent(DurationSecondsChanged(id, "15"))
        assertEquals(135, stored(id).durationSec)
        assertEquals(SetInput(durationMinutes = "2", durationSeconds = "15"), activeViewModel.setInputs[id])

        activeViewModel.onEvent(DurationMinutesChanged(id, ""))
        assertEquals(15, stored(id).durationSec)

        activeViewModel.onEvent(DurationSecondsChanged(id, ""))
        assertNull(stored(id).durationSec)
    }

    @Test
    fun unparseableText_isKeptInTheField_butSavedAsNull() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "80"))

        activeViewModel.onEvent(WeightChanged(id, "80kg"))

        assertEquals("80kg", activeViewModel.setInputs.getValue(id).weight)
        assertNull(stored(id).weightKg)
    }

    // endregion

    // region Completing sets

    @Test
    fun complete_fillsEmptyFieldsFromPreviousWorkout_andWritesValuesBackToTheFields() = runTest {
        createActiveWorkout(bench.id, language = "tr", history = listOf(finishedBench(82.5 to 8)))
        val id = setId()
        assertEquals(82.5, sets().single().hint?.weightKg)
        activeViewModel.onEvent(RepsChanged(id, "10"))

        activeViewModel.onEvent(SetCheckToggled(id))

        assertTrue(sets().single().completed)
        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 82.5, reps = 10, completed = true), stored(id))
        // Typed reps are kept; the weight taken from the hint is written back in the Turkish format.
        assertEquals(SetInput(weight = "82,5", reps = "10"), activeViewModel.setInputs[id])
        assertNotNull(restTimer.state.value)
    }

    @Test
    fun hint_isThePreviousWorkoutsSameSet_otherwiseTheSetAbove() = runTest {
        createActiveWorkout(bench.id, history = listOf(finishedBench(80.0 to 8, 85.0 to 6)))
        val workoutExerciseId = active.exercises[0].workoutExerciseId
        activeViewModel.onEvent(AddSetClicked(workoutExerciseId))
        activeViewModel.onEvent(AddSetClicked(workoutExerciseId))
        activeViewModel.onEvent(WeightChanged(setId(setIndex = 1), "90"))

        val hints = sets().map { it.hint?.weightKg to it.hint?.reps }

        // Sets 1 and 2 have a previous set; set 3 falls back to set 2 as entered (90 typed, reps empty).
        assertEquals(listOf(80.0 to 8, 85.0 to 6, 90.0 to null), hints)
    }

    @Test
    fun complete_withoutHint_marksMissingFields_untilTheyAreEdited() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()

        activeViewModel.onEvent(SetCheckToggled(id))

        assertFalse(sets().single().completed)
        assertEquals(setOf(SetField.WEIGHT, SetField.REPS), sets().single().missingFields)
        assertFalse(stored(id).completed)

        activeViewModel.onEvent(WeightChanged(id, "60"))
        assertEquals(setOf(SetField.REPS), sets().single().missingFields)
    }

    @Test
    fun clearingARequiredFieldOfACompletedSet_uncompletesIt() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "60"))
        activeViewModel.onEvent(RepsChanged(id, "8"))
        activeViewModel.onEvent(SetCheckToggled(id))
        assertTrue(stored(id).completed)

        activeViewModel.onEvent(RepsChanged(id, ""))

        assertFalse(sets().single().completed)
        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0), stored(id))
    }

    @Test
    fun clearingAnOptionalField_keepsTheSetCompleted() = runTest {
        // Bodyweight exercise: the (added) weight is optional.
        createActiveWorkout(pullUp.id)
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "10"))
        activeViewModel.onEvent(RepsChanged(id, "8"))
        activeViewModel.onEvent(SetCheckToggled(id))

        activeViewModel.onEvent(WeightChanged(id, ""))

        assertEquals(WorkoutSet(id = id, order = 0, reps = 8, completed = true), stored(id))
    }

    @Test
    fun editRightAfterCompleting_buildsOnTheCompletedSet_soDatabaseAndUiAgree() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        createViewModels()
        startViewModel.onEvent(StartClicked)
        advanceUntilIdle()
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        advanceUntilIdle()
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "60"))
        activeViewModel.onEvent(RepsChanged(id, "8"))
        advanceUntilIdle()

        // The edit arrives before the completion's database write has run.
        activeViewModel.onEvent(SetCheckToggled(id))
        activeViewModel.onEvent(RepsChanged(id, "10"))
        advanceUntilIdle()

        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0, reps = 10, completed = true), stored(id))
        assertTrue(sets().single().completed)
        assertEquals(SetInput(weight = "60", reps = "10"), activeViewModel.setInputs[id])
    }

    /** A finished workout with one completed plank set of [durationSec]. */
    private fun finishedPlank(durationSec: Int) = Workout(
        id = 100,
        startedAt = Instant.EPOCH,
        finishedAt = Instant.EPOCH.plusSeconds(3_600),
        exercises = listOf(
            WorkoutExercise(
                id = 100,
                exercise = plank,
                order = 0,
                sets = listOf(WorkoutSet(id = 100, order = 0, durationSec = durationSec, completed = true)),
            ),
        ),
    )

    @Test
    fun completedDuration_isWrittenBackNormalizedToMinutesAndSeconds() = runTest {
        createActiveWorkout(plank.id)
        val id = setId()
        activeViewModel.onEvent(DurationSecondsChanged(id, "90"))

        activeViewModel.onEvent(SetCheckToggled(id))

        assertEquals(90, stored(id).durationSec)
        assertTrue(stored(id).completed)
        assertEquals(SetInput(durationMinutes = "1", durationSeconds = "30"), activeViewModel.setInputs[id])
    }

    @Test
    fun completedDuration_belowOneMinuteLeavesMinutesEmpty_andAFullMinuteShowsZeroSeconds() = runTest {
        createActiveWorkout(plank.id)
        val workoutExerciseId = active.exercises[0].workoutExerciseId
        activeViewModel.onEvent(AddSetClicked(workoutExerciseId))
        val (short, fullMinutes) = sets().map { it.setId }
        activeViewModel.onEvent(DurationMinutesChanged(short, "0"))
        activeViewModel.onEvent(DurationSecondsChanged(short, "45"))
        activeViewModel.onEvent(DurationMinutesChanged(fullMinutes, "2"))

        activeViewModel.onEvent(SetCheckToggled(short))
        activeViewModel.onEvent(SetCheckToggled(fullMinutes))

        assertEquals(SetInput(durationSeconds = "45"), activeViewModel.setInputs[short])
        assertEquals(SetInput(durationMinutes = "2", durationSeconds = "0"), activeViewModel.setInputs[fullMinutes])
    }

    @Test
    fun completeDuration_withBothFieldsEmpty_takesTheHint() = runTest {
        createActiveWorkout(plank.id, history = listOf(finishedPlank(90)))
        val id = setId()
        assertEquals(90, sets().single().hint?.durationSec)

        activeViewModel.onEvent(SetCheckToggled(id))

        assertEquals(WorkoutSet(id = id, order = 0, durationSec = 90, completed = true), stored(id))
        assertEquals(SetInput(durationMinutes = "1", durationSeconds = "30"), activeViewModel.setInputs[id])
    }

    @Test
    fun completeDuration_withOneFieldFilled_doesNotTakeTheHint() = runTest {
        createActiveWorkout(plank.id, history = listOf(finishedPlank(90)))
        val id = setId()
        activeViewModel.onEvent(DurationMinutesChanged(id, "2"))

        activeViewModel.onEvent(SetCheckToggled(id))

        // The empty seconds field is 0, not the 30 of the hint.
        assertEquals(WorkoutSet(id = id, order = 0, durationSec = 120, completed = true), stored(id))
    }

    @Test
    fun completeDuration_withZeroInTotal_isRejectedAndMarked_evenWithAHint() = runTest {
        createActiveWorkout(plank.id, history = listOf(finishedPlank(90)))
        val id = setId()
        activeViewModel.onEvent(DurationSecondsChanged(id, "0"))

        activeViewModel.onEvent(SetCheckToggled(id))

        assertFalse(sets().single().completed)
        assertEquals(setOf(SetField.DURATION), sets().single().missingFields)
        assertEquals(WorkoutSet(id = id, order = 0), stored(id))
        assertEquals(SetInput(durationSeconds = "0"), activeViewModel.setInputs[id])
        assertNull(restTimer.state.value)

        // Editing either field clears the mark of both.
        activeViewModel.onEvent(DurationMinutesChanged(id, "1"))
        assertEquals(emptySet<SetField>(), sets().single().missingFields)
    }

    @Test
    fun completeDuration_withBothFieldsEmptyAndNoHint_isMarkedMissing() = runTest {
        createActiveWorkout(plank.id)

        activeViewModel.onEvent(SetCheckToggled(setId()))

        assertFalse(sets().single().completed)
        assertEquals(setOf(SetField.DURATION), sets().single().missingFields)
    }

    @Test
    fun zeroingTheDurationOfACompletedSet_uncompletesIt() = runTest {
        createActiveWorkout(plank.id)
        val id = setId()
        activeViewModel.onEvent(DurationSecondsChanged(id, "30"))
        activeViewModel.onEvent(SetCheckToggled(id))

        activeViewModel.onEvent(DurationSecondsChanged(id, "0"))

        assertEquals(WorkoutSet(id = id, order = 0), stored(id))
    }

    @Test
    fun togglingACompletedSet_uncompletesItAndKeepsItsValues() = runTest {
        createActiveWorkout(bench.id)
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "60"))
        activeViewModel.onEvent(RepsChanged(id, "8"))
        activeViewModel.onEvent(SetCheckToggled(id))

        activeViewModel.onEvent(SetCheckToggled(id))

        assertEquals(WorkoutSet(id = id, order = 0, weightKg = 60.0, reps = 8, completed = false), stored(id))
    }

    // endregion

    // region Weight unit and language

    @Test
    fun weightTypedInPounds_isSavedInKg_andStillShowsAsTypedAfterCompleting() = runTest {
        settings.setWeightUnit(WeightUnit.LB)
        createActiveWorkout(bench.id)
        val id = setId()

        activeViewModel.onEvent(WeightChanged(id, "135"))
        activeViewModel.onEvent(RepsChanged(id, "5"))
        activeViewModel.onEvent(SetCheckToggled(id))

        assertEquals(WeightUnit.LB.toKg(135.0), stored(id).weightKg!!, 0.0)
        assertEquals(SetInput(weight = "135", reps = "5"), activeViewModel.setInputs[id])
    }

    @Test
    fun completingFromTheHint_inPounds_savesTheHintsKg_andShowsThemInPounds() = runTest {
        settings.setWeightUnit(WeightUnit.LB)
        createActiveWorkout(bench.id, history = listOf(finishedBench(100.0 to 5)))
        val id = setId()

        activeViewModel.onEvent(SetCheckToggled(id))

        assertEquals(100.0, stored(id).weightKg!!, 0.0)
        assertEquals(SetInput(weight = "220.46", reps = "5"), activeViewModel.setInputs[id])
    }

    @Test
    fun changingTheUnit_rewritesTheWeightTexts_withoutWriting() = runTest {
        val writes = mutableListOf<WorkoutSet>()
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        createViewModels(
            object : WorkoutRepository by fake {
                override suspend fun updateSet(set: WorkoutSet) {
                    writes += set
                    fake.updateSet(set)
                }
            },
        )
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "60"))
        writes.clear()

        settings.setWeightUnit(WeightUnit.LB)
        assertEquals("132.28", activeViewModel.setInputs.getValue(id).weight)
        settings.setWeightUnit(WeightUnit.KG)
        assertEquals("60", activeViewModel.setInputs.getValue(id).weight)

        assertTrue(writes.isEmpty())
        assertEquals(60.0, stored(id).weightKg!!, 0.0)
    }

    @Test
    fun changingTheLanguage_renamesExercises_andRewritesTheDecimalSeparator() = runTest {
        val benchTr = bench.copy(nameTr = "Bench Press TR")
        createViewModels(FakeWorkoutRepository(exercises = listOf(benchTr)))
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(benchTr.id)))
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "82.5"))

        locale.value = Locale.forLanguageTag("tr")

        assertEquals("Bench Press TR", active.exercises.single().name)
        assertEquals("82,5", activeViewModel.setInputs.getValue(id).weight)
        assertEquals(82.5, stored(id).weightKg!!, 0.0)
    }

    // endregion

    // region Finish and discard

    @Test
    fun finish_withoutCompletedSets_offersToDiscard() = runTest {
        createActiveWorkout(bench.id)

        activeViewModel.onEvent(FinishClicked)
        assertEquals(WorkoutDialog.NoCompletedSets, active.dialog)

        activeViewModel.onEvent(DialogDismissed)
        assertNull(active.dialog)
    }

    @Test
    fun finish_confirmed_deletesIncompleteSets_andReturnsToStart() = runTest {
        createActiveWorkout(bench.id, plank.id)
        val workoutId = active.workoutId
        val benchSetId = setId(exerciseIndex = 0)
        activeViewModel.onEvent(AddSetClicked(active.exercises[0].workoutExerciseId))
        activeViewModel.onEvent(WeightChanged(benchSetId, "60"))
        activeViewModel.onEvent(RepsChanged(benchSetId, "8"))
        activeViewModel.onEvent(SetCheckToggled(benchSetId))

        activeViewModel.onEvent(FinishClicked)
        assertEquals(WorkoutDialog.ConfirmFinish(incompleteSetCount = 2), active.dialog)

        activeViewModel.onEvent(FinishConfirmed)

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertEquals(WorkoutStartUiState(userMessage = WorkoutMessage.WORKOUT_SAVED), startState)
        val finished = repository.observeFinishedWorkouts().first().single()
        assertEquals(workoutId, finished.id)
        assertEquals(clock.instant(), finished.finishedAt)
        // Only the completed bench set is kept; the plank had no completed set and is removed.
        assertEquals(listOf(listOf(benchSetId)), finished.exercises.map { exercise -> exercise.sets.map { it.id } })
    }

    @Test
    fun discard_asksFirst_thenDeletesTheWorkout() = runTest {
        createActiveWorkout(bench.id)

        activeViewModel.onEvent(DiscardClicked)
        assertEquals(WorkoutDialog.ConfirmDiscard, active.dialog)

        activeViewModel.onEvent(DiscardConfirmed)

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertEquals(WorkoutStartUiState(), startState)
        assertNull(repository.observeActiveWorkout().first())
        assertTrue(repository.observeFinishedWorkouts().first().isEmpty())
    }

    @Test
    fun setCompletedRightAfterFinishConfirmed_doesNotRestartTheRestTimer() = runTest {
        val openSet = startQueuedWorkoutWithACompletedAndAnOpenSet()

        // The tick arrives before the finished workout has left the screen; its write runs after finishing.
        activeViewModel.onEvent(FinishConfirmed)
        activeViewModel.onEvent(SetCheckToggled(openSet))
        advanceUntilIdle()

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertNull(restTimer.state.value)
    }

    @Test
    fun setCompletedRightAfterDiscardConfirmed_doesNotRestartTheRestTimer() = runTest {
        val openSet = startQueuedWorkoutWithACompletedAndAnOpenSet()

        activeViewModel.onEvent(DiscardConfirmed)
        activeViewModel.onEvent(SetCheckToggled(openSet))
        advanceUntilIdle()

        assertEquals(ActiveWorkoutUiState.NoActiveWorkout, state)
        assertNull(restTimer.state.value)
    }

    @Test
    fun setCompletedRightAfterFinishConfirmed_withoutCompletedSets_startsTheRestTimer() = runTest {
        val openSet = startQueuedWorkoutWithACompletedAndAnOpenSet()
        activeViewModel.onEvent(SetCheckToggled(setId(setIndex = 0)))
        advanceUntilIdle()
        restTimer.skip()

        // Finishing changes nothing (no completed set), so the workout goes on.
        activeViewModel.onEvent(FinishConfirmed)
        activeViewModel.onEvent(SetCheckToggled(openSet))
        advanceUntilIdle()

        assertEquals(WorkoutDialog.NoCompletedSets, active.dialog)
        assertTrue(stored(openSet).completed)
        assertNotNull(restTimer.state.value)
    }

    @Test
    fun setCompletedRightAfterAFailedDiscard_startsTheRestTimer() = runTest {
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        val openSet = startQueuedWorkoutWithACompletedAndAnOpenSet(
            object : WorkoutRepository by fake {
                override suspend fun deleteWorkout(workoutId: Long): Unit = error("Disk full")
            },
        )
        restTimer.skip()

        activeViewModel.onEvent(DiscardConfirmed)
        activeViewModel.onEvent(SetCheckToggled(openSet))
        advanceUntilIdle()

        assertTrue(active.writeFailed)
        assertTrue(stored(openSet).completed)
        assertNotNull(restTimer.state.value)
    }

    // endregion

    // region Write errors

    @Test
    fun failedWrite_showsTheError_untilItIsShown_andLaterWritesStillRun() = runTest {
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        var failUpdates = true
        createViewModels(
            object : WorkoutRepository by fake {
                override suspend fun updateSet(set: WorkoutSet) {
                    if (failUpdates) error("Disk full")
                    fake.updateSet(set)
                }
            },
        )
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val id = setId()

        activeViewModel.onEvent(WeightChanged(id, "60"))

        assertTrue(active.writeFailed)
        assertNull(stored(id).weightKg)
        activeViewModel.onEvent(ErrorShown)
        assertFalse(active.writeFailed)

        failUpdates = false
        activeViewModel.onEvent(RepsChanged(id, "8"))
        assertFalse(active.writeFailed)
        // The failed weight was taken back, so only the reps are stored.
        assertEquals(WorkoutSet(id = id, order = 0, reps = 8), stored(id))
    }

    @Test
    fun failedUpdate_putsTheSetBackToItsStoredValues_andTheSameValueIsWrittenAgain() = runTest {
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        var failUpdates = false
        createViewModels(
            object : WorkoutRepository by fake {
                override suspend fun updateSet(set: WorkoutSet) {
                    if (failUpdates) error("Disk full")
                    fake.updateSet(set)
                }
            },
        )
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "50"))
        failUpdates = true

        activeViewModel.onEvent(WeightChanged(id, "60"))

        assertTrue(active.writeFailed)
        assertEquals(SetInput(weight = "50"), activeViewModel.setInputs[id])
        assertEquals(50.0, stored(id).weightKg)
        activeViewModel.onEvent(ErrorShown)

        failUpdates = false
        activeViewModel.onEvent(WeightChanged(id, "60"))

        assertFalse(active.writeFailed)
        assertEquals(SetInput(weight = "60"), activeViewModel.setInputs[id])
        assertEquals(60.0, stored(id).weightKg)
    }

    @Test
    fun failedUpdate_keepsANewerQueuedEditOfTheSet_andWritesIt() = runTest {
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        val firstWrite = CompletableDeferred<Unit>()
        var updates = 0
        createViewModels(
            object : WorkoutRepository by fake {
                override suspend fun updateSet(set: WorkoutSet) {
                    if (updates++ == 0) firstWrite.await()
                    fake.updateSet(set)
                }
            },
        )
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "60"))
        activeViewModel.onEvent(WeightChanged(id, "70"))

        firstWrite.completeExceptionally(IllegalStateException("Disk full"))

        assertTrue(active.writeFailed)
        assertEquals(SetInput(weight = "70"), activeViewModel.setInputs[id])
        assertEquals(70.0, stored(id).weightKg)
    }

    @Test
    fun failedCompletion_unchecksTheSet_andCompletingAgainRetries() = runTest {
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        var failUpdates = false
        createViewModels(
            object : WorkoutRepository by fake {
                override suspend fun updateSet(set: WorkoutSet) {
                    if (failUpdates && set.completed) error("Disk full")
                    fake.updateSet(set)
                }
            },
        )
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val id = setId()
        activeViewModel.onEvent(WeightChanged(id, "80"))
        activeViewModel.onEvent(RepsChanged(id, "5"))
        failUpdates = true

        activeViewModel.onEvent(SetCheckToggled(id))

        assertTrue(active.writeFailed)
        assertFalse(sets().single().completed)
        assertFalse(stored(id).completed)
        assertEquals(SetInput(weight = "80", reps = "5"), activeViewModel.setInputs[id])
        assertNull(restTimer.state.value)

        failUpdates = false
        activeViewModel.onEvent(SetCheckToggled(id))

        assertTrue(sets().single().completed)
        assertTrue(stored(id).completed)
    }

    @Test
    fun failedFinish_keepsTheWorkoutInProgress_andShowsTheError() = runTest {
        val fake = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank))
        createViewModels(
            object : WorkoutRepository by fake {
                override suspend fun finishWorkoutKeepingCompletedSets(workoutId: Long, finishedAt: Instant) {
                    error("Disk full")
                }
            },
        )
        startViewModel.onEvent(StartClicked)
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))

        finishWithBench(80.0 to 5)

        assertTrue(active.writeFailed)
        assertNull(startState.userMessage)
        assertNotNull(repository.observeActiveWorkout().first())
    }

    // endregion

    /**
     * Starts a bench press workout whose first set is completed and whose second set has values but is open, and
     * returns the open set's id. Events are queued (not handled inside `onEvent`), so two events sent in a row are
     * both handled before any of their writes runs.
     */
    private fun TestScope.startQueuedWorkoutWithACompletedAndAnOpenSet(
        repository: WorkoutRepository = FakeWorkoutRepository(exercises = listOf(bench, pullUp, plank)),
    ): Long {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        createViewModels(repository)
        startViewModel.onEvent(StartClicked)
        advanceUntilIdle()
        activeViewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        advanceUntilIdle()
        activeViewModel.onEvent(AddSetClicked(active.exercises[0].workoutExerciseId))
        advanceUntilIdle()
        completeBenchSet(setId(setIndex = 0))
        val openSet = setId(setIndex = 1)
        activeViewModel.onEvent(WeightChanged(openSet, "80"))
        activeViewModel.onEvent(RepsChanged(openSet, "5"))
        advanceUntilIdle()
        return openSet
    }

    private fun completeBenchSet(id: Long) {
        activeViewModel.onEvent(WeightChanged(id, "80"))
        activeViewModel.onEvent(RepsChanged(id, "5"))
        activeViewModel.onEvent(SetCheckToggled(id))
    }
}
