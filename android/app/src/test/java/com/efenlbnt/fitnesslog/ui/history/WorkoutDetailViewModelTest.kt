package com.efenlbnt.fitnesslog.ui.history

import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.SaveEditedWorkoutUseCase
import com.efenlbnt.fitnesslog.domain.usecase.SaveWorkoutAsRoutineUseCase
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import com.efenlbnt.fitnesslog.fake.FakeRoutineRepository
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.ui.components.RoutineNameError
import com.efenlbnt.fitnesslog.ui.components.SetInput
import com.efenlbnt.fitnesslog.ui.components.SetInputField
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.AddSetClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.CancelEditClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DeleteSetClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.EditClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.NameChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.NoteChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.RemoveExerciseClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.RoutineNameChanged
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveAsRoutineClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveClicked
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SaveRoutineConfirmed
import com.efenlbnt.fitnesslog.ui.history.WorkoutDetailUiEvent.SetValueChanged
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Runs the ViewModel against the real use cases, [FakeWorkoutRepository] and [FakeRoutineRepository], in Turkish
 * (decimal comma) and the Istanbul time zone. The main dispatcher is unconfined, so every event (including its
 * database writes) has been handled when [WorkoutDetailViewModel.onEvent] returns.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val benchWithTurkishName = bench.copy(nameTr = "Göğüs Presi")

    private val pushDay = Workout(
        id = 1,
        startedAt = Instant.parse("2026-12-01T15:00:00Z"),
        finishedAt = Instant.parse("2026-12-01T16:10:00Z"),
        name = "Push Day",
        note = "Felt strong",
        exercises = listOf(
            WorkoutExercise(
                id = 10,
                exercise = benchWithTurkishName,
                order = 0,
                sets = listOf(
                    WorkoutSet(id = 100, order = 0, weightKg = 60.0, reps = 8, completed = true),
                    WorkoutSet(id = 101, order = 1, weightKg = 62.5, reps = 6, completed = true),
                ),
            ),
            WorkoutExercise(
                id = 11,
                exercise = plank,
                order = 1,
                sets = listOf(WorkoutSet(id = 110, order = 0, durationSec = 60, completed = true)),
            ),
            WorkoutExercise(
                id = 12,
                exercise = pullUp,
                order = 2,
                sets = listOf(WorkoutSet(id = 120, order = 0, reps = 10, completed = true)),
            ),
        ),
    )

    private val routineRepository = FakeRoutineRepository()
    private val settings = FakeSettingsRepository()
    private val locale = MutableStateFlow(Locale.forLanguageTag("tr"))
    private lateinit var repository: WorkoutRepository
    private lateinit var viewModel: WorkoutDetailViewModel

    /** Creates the ViewModel and keeps [WorkoutDetailViewModel.uiState] subscribed for the whole test. */
    private fun TestScope.createViewModel(
        workoutId: Long = 1,
        repository: WorkoutRepository = FakeWorkoutRepository(workouts = listOf(pushDay)),
    ) {
        this@WorkoutDetailViewModelTest.repository = repository
        viewModel = WorkoutDetailViewModel(
            workoutId = workoutId,
            repository = repository,
            saveEditedWorkout = SaveEditedWorkoutUseCase(repository),
            saveWorkoutAsRoutine = SaveWorkoutAsRoutineUseCase(repository, routineRepository),
            zone = { ZoneId.of("Europe/Istanbul") },
            settingsRepository = settings,
            locale = locale,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private val loaded get() = viewModel.uiState.value as WorkoutDetailUiState.Loaded

    private val edit get() = loaded.edit

    private suspend fun stored() = repository.observeWorkout(1).first()

    // Loading

    @Test
    fun loaded_showsTheWorkoutInTheZoneAndLanguage_withVolumeAndDuration() = runTest {
        createViewModel()

        assertEquals(
            WorkoutDetailUi(
                id = 1,
                name = "Push Day",
                note = "Felt strong",
                startedAt = LocalDateTime.of(2026, 12, 1, 18, 0),
                finishedAt = LocalDateTime.of(2026, 12, 1, 19, 10),
                duration = Duration.ofMinutes(70),
                volumeKg = 855.0,
                exercises = listOf(
                    DetailExerciseUi(10, "Göğüs Presi", ExerciseType.WEIGHT_REPS, 855.0, pushDay.exercises[0].sets),
                    DetailExerciseUi(11, "Plank", ExerciseType.DURATION, 0.0, pushDay.exercises[1].sets),
                    DetailExerciseUi(12, "Pull-up", ExerciseType.BODYWEIGHT_REPS, 0.0, pushDay.exercises[2].sets),
                ),
            ),
            loaded.workout,
        )
        assertNull(edit)
        assertNull(loaded.saveAsRoutine)
        assertNull(loaded.message)
    }

    @Test
    fun untilTheWorkoutIsLoaded_isLoading() = runTest {
        val fake = FakeWorkoutRepository(workouts = listOf(pushDay))
        val neverLoads = object : WorkoutRepository by fake {
            override fun observeWorkout(id: Long): Flow<Workout?> = MutableSharedFlow()
        }
        createViewModel(repository = neverLoads)

        assertEquals(WorkoutDetailUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun unknownWorkout_isNotFound() = runTest {
        createViewModel(workoutId = 99)

        assertEquals(WorkoutDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun workoutDeletedWhileShown_becomesNotFound() = runTest {
        createViewModel()

        repository.deleteWorkout(1)

        assertEquals(WorkoutDetailUiState.NotFound, viewModel.uiState.value)
    }

    // Editing

    @Test
    fun editClicked_fillsTheEditorWithTheStoredValues_withDecimalComma() = runTest {
        createViewModel()

        viewModel.onEvent(EditClicked)

        assertEquals(WorkoutEditState(), edit)
        assertEquals("Push Day", viewModel.name)
        assertEquals("Felt strong", viewModel.note)
        assertEquals(
            listOf(
                EditExerciseRow(
                    workoutExerciseId = 10,
                    name = "Göğüs Presi",
                    type = ExerciseType.WEIGHT_REPS,
                    sets = listOf(
                        EditSetRow(key = 100, input = SetInput(weight = "60", reps = "8")),
                        EditSetRow(key = 101, input = SetInput(weight = "62,5", reps = "6")),
                    ),
                ),
                EditExerciseRow(
                    11,
                    "Plank",
                    ExerciseType.DURATION,
                    // 60 s: a full minute still shows its 0 seconds.
                    listOf(EditSetRow(110, SetInput(durationMinutes = "1", durationSeconds = "0"))),
                ),
                EditExerciseRow(
                    12,
                    "Pull-up",
                    ExerciseType.BODYWEIGHT_REPS,
                    listOf(EditSetRow(120, SetInput(reps = "10"))),
                ),
            ),
            viewModel.exercises,
        )
    }

    @Test
    fun editAndSave_writesTheEditedWorkout_andLeavesEditMode() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        viewModel.onEvent(NameChanged("  Leg Day  "))
        viewModel.onEvent(NoteChanged(""))
        viewModel.onEvent(SetValueChanged(100, SetInputField.WEIGHT, "65,5"))
        viewModel.onEvent(DeleteSetClicked(101))
        viewModel.onEvent(RemoveExerciseClicked(11))
        viewModel.onEvent(AddSetClicked(12))
        val addedKey = viewModel.exercises.last().sets.last().key
        viewModel.onEvent(SetValueChanged(addedKey, SetInputField.WEIGHT, "2,5"))
        viewModel.onEvent(SetValueChanged(addedKey, SetInputField.REPS, "8"))
        viewModel.onEvent(SaveClicked)

        assertEquals(
            pushDay.copy(
                name = "Leg Day",
                note = null,
                exercises = listOf(
                    pushDay.exercises[0].copy(
                        sets = listOf(WorkoutSet(id = 100, order = 0, weightKg = 65.5, reps = 8, completed = true)),
                    ),
                    pushDay.exercises[2].copy(
                        order = 1,
                        sets = listOf(
                            WorkoutSet(id = 120, order = 0, reps = 10, completed = true),
                            // 121: next set id of the fake repository.
                            WorkoutSet(id = 121, order = 1, weightKg = 2.5, reps = 8, completed = true),
                        ),
                    ),
                ),
            ),
            stored(),
        )
        assertNull(edit)
        assertEquals("Leg Day", loaded.workout.name)
        assertTrue(viewModel.exercises.isEmpty())
    }

    @Test
    fun saveWithEmptyRequiredFields_marksThemAndSavesNothing_untilTheyAreEdited() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        viewModel.onEvent(AddSetClicked(10))
        val addedKey = viewModel.exercises.first().sets.last().key
        viewModel.onEvent(SetValueChanged(110, SetInputField.DURATION_MINUTES, ""))
        viewModel.onEvent(SetValueChanged(120, SetInputField.REPS, "0"))
        viewModel.onEvent(SaveClicked)

        assertEquals(
            mapOf(
                addedKey to setOf(SetField.WEIGHT, SetField.REPS),
                110L to setOf(SetField.DURATION),
                120L to setOf(SetField.REPS),
            ),
            edit?.missingFields,
        )
        assertFalse(edit!!.isSaving)
        assertEquals(WorkoutDetailMessage.MISSING_VALUES, loaded.message)
        assertEquals(pushDay, stored())

        // Editing a field clears its error; removing a set or an exercise clears the errors of its sets.
        viewModel.onEvent(SetValueChanged(addedKey, SetInputField.WEIGHT, "50"))
        assertEquals(setOf(SetField.REPS), edit?.missingFields?.get(addedKey))
        viewModel.onEvent(DeleteSetClicked(addedKey))
        viewModel.onEvent(RemoveExerciseClicked(11))
        assertEquals(mapOf(120L to setOf(SetField.REPS)), edit?.missingFields)

        viewModel.onEvent(MessageShown)
        assertNull(loaded.message)
    }

    @Test
    fun editedDuration_isSavedAsMinutesTimesSixtyPlusSeconds() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        viewModel.onEvent(SetValueChanged(110, SetInputField.DURATION_MINUTES, "2"))
        viewModel.onEvent(SetValueChanged(110, SetInputField.DURATION_SECONDS, "75"))
        viewModel.onEvent(SaveClicked)

        assertEquals(195, stored()!!.exercises[1].sets.single().durationSec)
        assertNull(edit)

        // Opening the editor again shows the saved value normalized.
        viewModel.onEvent(EditClicked)
        assertEquals(
            SetInput(durationMinutes = "3", durationSeconds = "15"),
            viewModel.exercises[1].sets.single().input,
        )
    }

    @Test
    fun editedDuration_withAnEmptyFieldCountsItAsZero_andBelowOneMinuteOpensWithEmptyMinutes() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        viewModel.onEvent(SetValueChanged(110, SetInputField.DURATION_MINUTES, ""))
        viewModel.onEvent(SetValueChanged(110, SetInputField.DURATION_SECONDS, "45"))
        viewModel.onEvent(SaveClicked)

        assertEquals(45, stored()!!.exercises[1].sets.single().durationSec)
        viewModel.onEvent(EditClicked)
        assertEquals(SetInput(durationSeconds = "45"), viewModel.exercises[1].sets.single().input)
    }

    @Test
    fun saveWithADurationOfZeroInTotal_marksItAndSavesNothing() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        // Stored as 60 s, shown as "1" / "0": without the minute the total is 0.
        viewModel.onEvent(SetValueChanged(110, SetInputField.DURATION_MINUTES, ""))
        viewModel.onEvent(SaveClicked)

        assertEquals(mapOf(110L to setOf(SetField.DURATION)), edit?.missingFields)
        assertEquals(WorkoutDetailMessage.MISSING_VALUES, loaded.message)
        assertEquals(pushDay, stored())

        // Editing either field clears the mark of both.
        viewModel.onEvent(SetValueChanged(110, SetInputField.DURATION_SECONDS, "30"))
        assertEquals(emptyMap<Long, Set<SetField>>(), edit?.missingFields)
    }

    @Test
    fun saveWithoutAnySetLeft_showsNoSetsAndSavesNothing() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        viewModel.onEvent(DeleteSetClicked(100))
        viewModel.onEvent(DeleteSetClicked(101))
        viewModel.onEvent(RemoveExerciseClicked(11))
        viewModel.onEvent(DeleteSetClicked(120))
        viewModel.onEvent(SaveClicked)

        assertEquals(WorkoutDetailMessage.NO_SETS, loaded.message)
        assertNotNull(edit)
        assertFalse(edit!!.isSaving)
        assertEquals(pushDay, stored())
    }

    @Test
    fun saveWithoutChanges_onlyLeavesEditMode() = runTest {
        val fake = FakeWorkoutRepository(workouts = listOf(pushDay))
        var updateCount = 0
        val countingUpdates = object : WorkoutRepository by fake {
            override suspend fun updateFinishedWorkout(workout: Workout) {
                updateCount++
                fake.updateFinishedWorkout(workout)
            }
        }
        createViewModel(repository = countingUpdates)
        viewModel.onEvent(EditClicked)

        // Changed and changed back.
        viewModel.onEvent(NameChanged("Other"))
        viewModel.onEvent(NameChanged("Push Day"))
        viewModel.onEvent(SetValueChanged(100, SetInputField.WEIGHT, "61"))
        viewModel.onEvent(SetValueChanged(100, SetInputField.WEIGHT, "60"))
        viewModel.onEvent(SaveClicked)

        assertNull(edit)
        assertEquals(0, updateCount)
    }

    @Test
    fun cancelWithoutChanges_leavesEditMode() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        viewModel.onEvent(CancelEditClicked)

        assertNull(edit)
    }

    @Test
    fun cancelWithChanges_asksFirst_andDiscardingKeepsTheStoredWorkout() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)
        viewModel.onEvent(NoteChanged("Changed"))

        viewModel.onEvent(CancelEditClicked)
        assertEquals(true, edit?.showDiscardDialog)

        viewModel.onEvent(DialogDismissed)
        assertEquals(false, edit?.showDiscardDialog)
        assertEquals("Changed", viewModel.note)

        viewModel.onEvent(CancelEditClicked)
        viewModel.onEvent(DiscardConfirmed)
        assertNull(edit)
        assertEquals(pushDay, stored())

        viewModel.onEvent(EditClicked)
        assertEquals("Felt strong", viewModel.note)
    }

    // Weight unit and language

    @Test
    fun editInPounds_showsTheStoredKgInPounds_andSavingOtherChangesKeepsThemExactly() = runTest {
        settings.setWeightUnit(WeightUnit.LB)
        createViewModel()
        viewModel.onEvent(EditClicked)
        assertEquals(listOf("132,28", "137,79"), viewModel.exercises[0].sets.map { it.input.weight })

        viewModel.onEvent(SetValueChanged(100, SetInputField.REPS, "9"))
        viewModel.onEvent(SaveClicked)

        val benchSets = stored()!!.exercises[0].sets
        assertEquals(listOf(60.0 to 9, 62.5 to 6), benchSets.map { it.weightKg to it.reps })
    }

    @Test
    fun weightTypedInPounds_isSavedInKg_andShownAsTypedWhenEditingAgain() = runTest {
        settings.setWeightUnit(WeightUnit.LB)
        createViewModel()
        viewModel.onEvent(EditClicked)

        viewModel.onEvent(SetValueChanged(100, SetInputField.WEIGHT, "135"))
        viewModel.onEvent(SaveClicked)
        viewModel.onEvent(EditClicked)

        assertEquals(WeightUnit.LB.toKg(135.0), stored()!!.exercises[0].sets[0].weightKg!!, 0.0)
        assertEquals("135", viewModel.exercises[0].sets[0].input.weight)
    }

    @Test
    fun changingTheUnitWhileEditing_rewritesTheWeights_withoutCountingAsAChange() = runTest {
        val fake = FakeWorkoutRepository(workouts = listOf(pushDay))
        var updateCount = 0
        val countingUpdates = object : WorkoutRepository by fake {
            override suspend fun updateFinishedWorkout(workout: Workout) {
                updateCount++
                fake.updateFinishedWorkout(workout)
            }
        }
        createViewModel(repository = countingUpdates)
        viewModel.onEvent(EditClicked)

        settings.setWeightUnit(WeightUnit.LB)
        assertEquals(listOf("132,28", "137,79"), viewModel.exercises[0].sets.map { it.input.weight })
        settings.setWeightUnit(WeightUnit.KG)
        assertEquals(listOf("60", "62,5"), viewModel.exercises[0].sets.map { it.input.weight })
        settings.setWeightUnit(WeightUnit.LB)
        viewModel.onEvent(SaveClicked)

        assertNull(edit)
        assertEquals(0, updateCount)
        assertEquals(pushDay, stored())
    }

    @Test
    fun changingTheUnitWhileEditing_convertsATypedWeight() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)
        viewModel.onEvent(SetValueChanged(101, SetInputField.WEIGHT, "70"))

        settings.setWeightUnit(WeightUnit.LB)

        // 70 kg = 154.32 lb; the untouched 60 kg is rewritten from the stored value.
        assertEquals(listOf("132,28", "154,32"), viewModel.exercises[0].sets.map { it.input.weight })
    }

    @Test
    fun changingTheUnitTwiceWhileEditing_keepsATypedWeightExact() = runTest {
        settings.setWeightUnit(WeightUnit.LB)
        createViewModel()
        viewModel.onEvent(EditClicked)
        viewModel.onEvent(SetValueChanged(101, SetInputField.WEIGHT, "135"))

        settings.setWeightUnit(WeightUnit.KG)
        assertEquals("61,23", viewModel.exercises[0].sets[1].input.weight)
        settings.setWeightUnit(WeightUnit.LB)
        assertEquals("135", viewModel.exercises[0].sets[1].input.weight)
        viewModel.onEvent(SaveClicked)

        assertEquals(WeightUnit.LB.toKg(135.0), stored()!!.exercises[0].sets[1].weightKg!!, 0.0)
        assertEquals(60.0, stored()!!.exercises[0].sets[0].weightKg!!, 0.0)
    }

    @Test
    fun changingTheLanguage_renamesTheExercises_andRewritesTheEditor() = runTest {
        createViewModel()
        viewModel.onEvent(EditClicked)

        locale.value = Locale.forLanguageTag("en")

        assertEquals("Bench Press", loaded.workout.exercises[0].name)
        assertEquals("Bench Press", viewModel.exercises[0].name)
        assertEquals(listOf("60", "62.5"), viewModel.exercises[0].sets.map { it.input.weight })
        viewModel.onEvent(CancelEditClicked)
        assertNull(edit)
    }

    // Save as routine

    @Test
    fun saveAsRoutine_withBlankName_showsTheErrorUntilTheNameChanges() = runTest {
        createViewModel()

        viewModel.onEvent(SaveAsRoutineClicked)
        assertEquals("Push Day", viewModel.routineName)
        assertEquals(RoutineNameDialog(), loaded.saveAsRoutine)

        viewModel.onEvent(RoutineNameChanged("   "))
        viewModel.onEvent(SaveRoutineConfirmed)
        assertEquals(RoutineNameDialog(RoutineNameError.BLANK), loaded.saveAsRoutine)
        assertTrue(routineRepository.observeRoutines().first().isEmpty())

        viewModel.onEvent(RoutineNameChanged("P"))
        assertEquals(RoutineNameDialog(), loaded.saveAsRoutine)
    }

    @Test
    fun saveAsRoutine_withValidName_savesTheTrimmedName_andShowsTheMessage() = runTest {
        createViewModel()

        viewModel.onEvent(SaveAsRoutineClicked)
        viewModel.onEvent(RoutineNameChanged("  Push A  "))
        viewModel.onEvent(SaveRoutineConfirmed)

        assertNull(loaded.saveAsRoutine)
        assertEquals(WorkoutDetailMessage.ROUTINE_SAVED, loaded.message)
        val routine = routineRepository.observeRoutines().first().single()
        assertEquals("Push A", routine.name)
        assertEquals(
            listOf(benchWithTurkishName to 2, plank to 1, pullUp to 1),
            routine.exercises.map { it.exercise to it.targetSets },
        )

        viewModel.onEvent(MessageShown)
        assertNull(loaded.message)
    }

    @Test
    fun failedSave_keepsEditModeWithItsValues_andShowsFailed() = runTest {
        val fake = FakeWorkoutRepository(workouts = listOf(pushDay))
        val failingUpdate = object : WorkoutRepository by fake {
            override suspend fun updateFinishedWorkout(workout: Workout) {
                error("Disk full")
            }
        }
        createViewModel(repository = failingUpdate)
        viewModel.onEvent(EditClicked)
        viewModel.onEvent(NameChanged("Push B"))

        viewModel.onEvent(SaveClicked)

        assertEquals(WorkoutDetailMessage.FAILED, loaded.message)
        assertNotNull(edit)
        assertFalse(edit!!.isSaving)
        assertEquals("Push B", viewModel.name)
        assertEquals(pushDay, stored())
    }

    @Test
    fun failedSaveAsRoutine_showsFailed() = runTest {
        val failingRoutines = object : RoutineRepository by routineRepository {
            override suspend fun saveRoutine(routine: Routine): Long =
                error("Disk full")
        }
        val repository = FakeWorkoutRepository(workouts = listOf(pushDay))
        viewModel = WorkoutDetailViewModel(
            workoutId = 1,
            repository = repository,
            saveEditedWorkout = SaveEditedWorkoutUseCase(repository),
            saveWorkoutAsRoutine = SaveWorkoutAsRoutineUseCase(repository, failingRoutines),
            zone = { ZoneId.of("Europe/Istanbul") },
            settingsRepository = settings,
            locale = locale,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onEvent(SaveAsRoutineClicked)
        viewModel.onEvent(RoutineNameChanged("Push A"))
        viewModel.onEvent(SaveRoutineConfirmed)

        assertNull(loaded.saveAsRoutine)
        assertEquals(WorkoutDetailMessage.FAILED, loaded.message)
    }
}
