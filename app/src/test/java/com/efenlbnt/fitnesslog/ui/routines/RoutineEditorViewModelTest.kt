package com.efenlbnt.fitnesslog.ui.routines

import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import com.efenlbnt.fitnesslog.fake.FakeExerciseRepository
import com.efenlbnt.fitnesslog.fake.FakeRoutineRepository
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.ui.components.ROUTINE_NAME_MAX_LENGTH
import com.efenlbnt.fitnesslog.ui.components.RoutineNameError
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.BackClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DeleteClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DeleteConfirmed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DialogDismissed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.DiscardConfirmed
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ErrorShown
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExerciseMoved
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExerciseRemoved
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.ExercisesPicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.NameChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.RestChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.SaveClicked
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.TargetRepsChanged
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.TargetSetsChanged
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Runs the ViewModel against [FakeRoutineRepository] and [FakeExerciseRepository]. The main dispatcher is
 * unconfined, so loading, picking and saving have finished when the constructor / [RoutineEditorViewModel.onEvent]
 * returns.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RoutineEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val pushDay = Routine(
        id = 7,
        name = "Push Day",
        note = "Heavy week",
        exercises = listOf(
            RoutineExercise(id = 1, exercise = bench, order = 0, targetSets = 4, targetReps = 8, restSec = 120),
            RoutineExercise(id = 2, exercise = plank, order = 1, targetSets = 3),
        ),
    )

    private val exerciseRepository = FakeExerciseRepository(listOf(bench, pullUp, plank))
    private var routineRepository = FakeRoutineRepository()
    private val settings = FakeSettingsRepository()
    private val locale = MutableStateFlow(Locale.ENGLISH)
    private lateinit var viewModel: RoutineEditorViewModel

    private fun createViewModel(routineId: Long = 0) {
        viewModel = RoutineEditorViewModel(routineId, routineRepository, exerciseRepository, settings, locale)
    }

    private val state get() = viewModel.uiState.value

    private fun rowKey(index: Int) = viewModel.exercises[index].key

    private suspend fun storedRoutines() = routineRepository.observeRoutines().first()

    /** Exercise rows without their (generated) keys. */
    private fun rowsWithoutKeys() = viewModel.exercises.map { it.copy(key = 0) }

    /** Stored exercises without their (generated) ids. */
    private fun Routine.exercisesWithoutIds() = exercises.map { it.copy(id = 0) }

    @Test
    fun newRoutine_save_storesTrimmedNameTargetsAndShownOrder_thenCloses() = runTest {
        createViewModel()
        assertTrue(state.isNew)
        assertFalse(state.isLoading)

        viewModel.onEvent(NameChanged("  Push Day  "))
        viewModel.onEvent(ExercisesPicked(listOf(bench.id, pullUp.id)))
        viewModel.onEvent(TargetSetsChanged(rowKey(0), 5))
        viewModel.onEvent(TargetRepsChanged(rowKey(0), "8"))
        viewModel.onEvent(RestChanged(rowKey(0), "90"))
        viewModel.onEvent(SaveClicked)

        assertTrue(state.isClosed)
        assertFalse(state.isSaving)
        val saved = storedRoutines().single()
        assertEquals("Push Day", saved.name)
        assertNull(saved.note)
        assertEquals(
            listOf(
                RoutineExercise(exercise = bench, order = 0, targetSets = 5, targetReps = 8, restSec = 90),
                // Newly added: 3 sets, no target reps, default rest.
                RoutineExercise(exercise = pullUp, order = 1, targetSets = 3, targetReps = null, restSec = null),
            ),
            saved.exercisesWithoutIds(),
        )
    }

    @Test
    fun restPlaceholder_isTheDefaultRestFromTheSettings_andFollowsItsChanges() = runTest {
        settings.setDefaultRestSec(120)
        createViewModel()
        assertEquals(120, state.defaultRestSec)

        settings.setDefaultRestSec(45)

        assertEquals(45, state.defaultRestSec)
    }

    @Test
    fun languageChange_renamesTheRows_withoutCountingAsAChange() = runTest {
        val benchTr = bench.copy(nameTr = "Göğüs Pres")
        val routine = pushDay.copy(exercises = listOf(pushDay.exercises[0].copy(exercise = benchTr)))
        routineRepository = FakeRoutineRepository(listOf(routine))
        createViewModel(routine.id)
        assertEquals(listOf("Bench Press"), viewModel.exercises.map { it.name })

        locale.value = Locale.forLanguageTag("tr")

        assertEquals(listOf("Göğüs Pres"), viewModel.exercises.map { it.name })
        viewModel.onEvent(BackClicked)
        assertNull(state.dialog)
        assertTrue(state.isClosed)
    }

    @Test
    fun existingRoutine_loadsNameAndRowsInOrder() = runTest {
        routineRepository = FakeRoutineRepository(listOf(pushDay))
        createViewModel(pushDay.id)

        assertFalse(state.isNew)
        assertFalse(state.isLoading)
        assertFalse(state.isMissing)
        assertEquals("Push Day", viewModel.name)
        assertEquals(
            listOf(
                RoutineExerciseRow(
                    key = 0,
                    exerciseId = bench.id,
                    name = "Bench Press",
                    targetSets = 4,
                    reps = "8",
                    rest = "120",
                ),
                RoutineExerciseRow(key = 0, exerciseId = plank.id, name = "Plank", targetSets = 3, showsReps = false),
            ),
            rowsWithoutKeys(),
        )
    }

    @Test
    fun existingRoutine_save_replacesItUnderTheSameId_andKeepsTheNote() = runTest {
        routineRepository = FakeRoutineRepository(listOf(pushDay))
        createViewModel(pushDay.id)

        viewModel.onEvent(NameChanged("Push Day B"))
        viewModel.onEvent(ExerciseRemoved(rowKey(1)))
        viewModel.onEvent(ExercisesPicked(listOf(pullUp.id)))
        viewModel.onEvent(SaveClicked)

        assertTrue(state.isClosed)
        val saved = storedRoutines().single()
        assertEquals(pushDay.id, saved.id)
        assertEquals("Push Day B", saved.name)
        assertEquals("Heavy week", saved.note)
        assertEquals(
            listOf(
                RoutineExercise(exercise = bench, order = 0, targetSets = 4, targetReps = 8, restSec = 120),
                RoutineExercise(exercise = pullUp, order = 1, targetSets = 3),
            ),
            saved.exercisesWithoutIds(),
        )
    }

    @Test
    fun exerciseMoved_savesTheShownOrder_andReopeningTheRoutineKeepsIt() = runTest {
        createViewModel()
        viewModel.onEvent(NameChanged("Full Body"))
        viewModel.onEvent(ExercisesPicked(listOf(bench.id, pullUp.id, plank.id)))
        val (benchKey, pullUpKey, plankKey) = viewModel.exercises.map { it.key }

        // Plank to the top, then Bench Press one down: Plank, Pull-up, Bench Press.
        viewModel.onEvent(ExerciseMoved(fromKey = plankKey, toKey = benchKey))
        viewModel.onEvent(ExerciseMoved(fromKey = benchKey, toKey = pullUpKey))
        assertEquals(listOf(plankKey, pullUpKey, benchKey), viewModel.exercises.map { it.key })
        viewModel.onEvent(SaveClicked)

        val saved = storedRoutines().single()
        assertEquals(
            listOf(plank.id to 0, pullUp.id to 1, bench.id to 2),
            saved.exercises.map { it.exercise.id to it.order },
        )

        createViewModel(saved.id)
        assertEquals(listOf("Plank", "Pull-up", "Bench Press"), viewModel.exercises.map { it.name })
    }

    @Test
    fun sameExercisePickedTwice_addsTwoRows_andSavesBoth() = runTest {
        createViewModel()
        viewModel.onEvent(NameChanged("Bench Twice"))

        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))

        assertEquals(listOf(bench.id, bench.id), viewModel.exercises.map { it.exerciseId })
        assertNotEquals(rowKey(0), rowKey(1))

        // Each row is edited and moved on its own.
        viewModel.onEvent(TargetSetsChanged(rowKey(1), 5))
        viewModel.onEvent(ExerciseMoved(fromKey = rowKey(1), toKey = rowKey(0)))
        viewModel.onEvent(SaveClicked)

        assertEquals(
            listOf(
                RoutineExercise(exercise = bench, order = 0, targetSets = 5),
                RoutineExercise(exercise = bench, order = 1, targetSets = 3),
            ),
            storedRoutines().single().exercisesWithoutIds(),
        )
    }

    @Test
    fun durationExercise_hidesReps_andSavesNoTargetReps() = runTest {
        createViewModel()
        viewModel.onEvent(NameChanged("Core"))
        viewModel.onEvent(ExercisesPicked(listOf(plank.id, bench.id)))
        assertEquals(listOf(false, true), viewModel.exercises.map { it.showsReps })

        // Even if reps reach a duration row, they are neither validated nor saved.
        viewModel.onEvent(TargetRepsChanged(rowKey(0), "0"))
        viewModel.onEvent(TargetRepsChanged(rowKey(1), "8"))
        viewModel.onEvent(SaveClicked)

        assertTrue(state.isClosed)
        assertEquals(
            listOf(plank.id to null, bench.id to 8),
            storedRoutines().single().exercises.map { it.exercise.id to it.targetReps },
        )
    }

    @Test
    fun exercisesPickedWhileLoading_areAppendedAfterTheLoadedRows() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val slowRepository = FakeRoutineRepository(listOf(pushDay))
        routineRepository = slowRepository
        // Reading the routine takes a while, so the picker result arrives first.
        val delayed = object : RoutineRepository by slowRepository {
            override fun observeRoutine(id: Long): Flow<Routine?> = flow {
                delay(1_000)
                emitAll(slowRepository.observeRoutine(id))
            }
        }
        viewModel = RoutineEditorViewModel(pushDay.id, delayed, exerciseRepository, settings, locale)

        viewModel.onEvent(ExercisesPicked(listOf(pullUp.id)))
        assertTrue(state.isLoading)
        advanceUntilIdle()

        assertFalse(state.isLoading)
        assertEquals(listOf(bench.id, plank.id, pullUp.id), viewModel.exercises.map { it.exerciseId })
    }

    @Test
    fun delete_isNotOfferedForAMissingRoutine() = runTest {
        createViewModel(routineId = 99)

        viewModel.onEvent(DeleteClicked)

        assertNull(state.dialog)
    }

    @Test
    fun targetSets_areKeptBetweenOneAndTen() = runTest {
        createViewModel()
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        assertEquals(3, viewModel.exercises.single().targetSets)

        viewModel.onEvent(TargetSetsChanged(rowKey(0), 0))
        assertEquals(1, viewModel.exercises.single().targetSets)

        viewModel.onEvent(TargetSetsChanged(rowKey(0), 11))
        assertEquals(10, viewModel.exercises.single().targetSets)
    }

    @Test
    fun save_withBlankName_showsBlankError_andSavesNothing() = runTest {
        createViewModel()
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        viewModel.onEvent(NameChanged("   "))

        viewModel.onEvent(SaveClicked)

        assertEquals(RoutineNameError.BLANK, state.nameError)
        assertFalse(state.isClosed)
        assertTrue(storedRoutines().isEmpty())

        // Typing clears the error.
        viewModel.onEvent(NameChanged("P"))
        assertNull(state.nameError)
    }

    @Test
    fun nameError_isOnlyShownAfterSave() = runTest {
        createViewModel()

        viewModel.onEvent(NameChanged("a".repeat(ROUTINE_NAME_MAX_LENGTH + 1)))

        assertNull(state.nameError)
    }

    @Test
    fun save_withNameLongerThan50_showsTooLongError_but50AfterTrimmingIsSaved() = runTest {
        createViewModel()
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))

        viewModel.onEvent(NameChanged("a".repeat(51)))
        viewModel.onEvent(SaveClicked)
        assertEquals(RoutineNameError.TOO_LONG, state.nameError)
        assertTrue(storedRoutines().isEmpty())

        viewModel.onEvent(NameChanged("  " + "a".repeat(50) + "  "))
        viewModel.onEvent(SaveClicked)
        assertNull(state.nameError)
        assertTrue(state.isClosed)
        assertEquals("a".repeat(50), storedRoutines().single().name)
    }

    @Test
    fun save_withoutExercises_showsError_untilAnExerciseIsAdded() = runTest {
        createViewModel()
        viewModel.onEvent(NameChanged("Empty"))

        viewModel.onEvent(SaveClicked)

        assertTrue(state.showNoExercisesError)
        assertNull(state.nameError)
        assertFalse(state.isClosed)
        assertTrue(storedRoutines().isEmpty())

        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        assertFalse(state.showNoExercisesError)
    }

    @Test
    fun save_withRepsOrRestOutOfRange_savesNothing() = runTest {
        createViewModel()
        viewModel.onEvent(NameChanged("Push"))
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val key = rowKey(0)

        for ((reps, rest) in listOf("0" to "", "101" to "", "" to "601")) {
            viewModel.onEvent(TargetRepsChanged(key, reps))
            viewModel.onEvent(RestChanged(key, rest))
            viewModel.onEvent(SaveClicked)

            assertFalse("reps=$reps rest=$rest", state.isClosed)
            assertTrue("reps=$reps rest=$rest", storedRoutines().isEmpty())
            // The row shows its own error; the name and exercise errors stay off.
            assertNull(state.nameError)
            assertFalse(state.showNoExercisesError)
        }

        // Range limits are valid.
        viewModel.onEvent(TargetRepsChanged(key, "100"))
        viewModel.onEvent(RestChanged(key, "0"))
        viewModel.onEvent(SaveClicked)
        assertTrue(state.isClosed)
        val saved = storedRoutines().single().exercises.single()
        assertEquals(100, saved.targetReps)
        assertEquals(0, saved.restSec)
    }

    @Test
    fun repsAndRestFields_ignoreNonDigitsAndMoreThanThreeDigits() = runTest {
        createViewModel()
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))
        val key = rowKey(0)
        viewModel.onEvent(TargetRepsChanged(key, "12"))
        viewModel.onEvent(RestChanged(key, "90"))

        viewModel.onEvent(TargetRepsChanged(key, "12a"))
        viewModel.onEvent(RestChanged(key, "1000"))

        assertEquals("12", viewModel.exercises.single().reps)
        assertEquals("90", viewModel.exercises.single().rest)
    }

    @Test
    fun delete_asksFirst_andDeletesOnlyWhenConfirmed() = runTest {
        routineRepository = FakeRoutineRepository(listOf(pushDay))
        createViewModel(pushDay.id)

        viewModel.onEvent(DeleteClicked)
        assertEquals(RoutineEditorDialog.ConfirmDelete, state.dialog)
        viewModel.onEvent(DialogDismissed)
        assertNull(state.dialog)
        assertEquals(listOf(pushDay.id), storedRoutines().map { it.id })

        viewModel.onEvent(DeleteClicked)
        viewModel.onEvent(DeleteConfirmed)

        assertNull(state.dialog)
        assertTrue(state.isClosed)
        assertTrue(storedRoutines().isEmpty())
    }

    @Test
    fun delete_isNotOfferedForANewRoutine() = runTest {
        createViewModel()

        viewModel.onEvent(DeleteClicked)

        assertNull(state.dialog)
    }

    @Test
    fun back_withoutChanges_closesRightAway() = runTest {
        routineRepository = FakeRoutineRepository(listOf(pushDay))
        createViewModel(pushDay.id)
        // Changed and changed back counts as unchanged.
        viewModel.onEvent(NameChanged("Push"))
        viewModel.onEvent(NameChanged("Push Day"))

        viewModel.onEvent(BackClicked)

        assertNull(state.dialog)
        assertTrue(state.isClosed)
    }

    @Test
    fun back_onANewEmptyRoutine_closesRightAway() = runTest {
        createViewModel()

        viewModel.onEvent(BackClicked)

        assertTrue(state.isClosed)
    }

    @Test
    fun back_withChanges_asksToDiscard_andDiscardClosesWithoutSaving() = runTest {
        routineRepository = FakeRoutineRepository(listOf(pushDay))
        createViewModel(pushDay.id)
        viewModel.onEvent(ExerciseMoved(fromKey = rowKey(1), toKey = rowKey(0)))

        viewModel.onEvent(BackClicked)
        assertEquals(RoutineEditorDialog.DiscardChanges, state.dialog)
        assertFalse(state.isClosed)

        viewModel.onEvent(DialogDismissed)
        assertNull(state.dialog)
        assertFalse(state.isClosed)

        viewModel.onEvent(BackClicked)
        viewModel.onEvent(DiscardConfirmed)
        assertNull(state.dialog)
        assertTrue(state.isClosed)
        assertEquals(pushDay, storedRoutines().single())
    }

    @Test
    fun missingRoutine_isReported_cannotBeSaved_andBackCloses() = runTest {
        createViewModel(routineId = 99)

        assertTrue(state.isMissing)
        assertFalse(state.isLoading)

        viewModel.onEvent(SaveClicked)
        assertFalse(state.isClosed)
        assertTrue(storedRoutines().isEmpty())

        viewModel.onEvent(BackClicked)
        assertNull(state.dialog)
        assertTrue(state.isClosed)
    }

    @Test
    fun failedSave_keepsTheEditorOpenWithItsValues_andShowsTheError() = runTest {
        val failing = object : RoutineRepository by routineRepository {
            override suspend fun saveRoutine(routine: Routine): Long = error("Disk full")
        }
        viewModel = RoutineEditorViewModel(0, failing, exerciseRepository, settings, locale)
        viewModel.onEvent(NameChanged("Push Day"))
        viewModel.onEvent(ExercisesPicked(listOf(bench.id)))

        viewModel.onEvent(SaveClicked)

        assertTrue(state.writeFailed)
        assertFalse(state.isClosed)
        assertFalse(state.isSaving)
        assertEquals("Push Day", viewModel.name)
        assertEquals(1, viewModel.exercises.size)
        viewModel.onEvent(ErrorShown)
        assertFalse(state.writeFailed)
    }

    @Test
    fun failedDelete_keepsTheEditorOpen_andShowsTheError() = runTest {
        routineRepository = FakeRoutineRepository(listOf(pushDay))
        val failing = object : RoutineRepository by routineRepository {
            override suspend fun deleteRoutine(id: Long) {
                error("Disk full")
            }
        }
        viewModel = RoutineEditorViewModel(pushDay.id, failing, exerciseRepository, settings, locale)

        viewModel.onEvent(DeleteClicked)
        viewModel.onEvent(DeleteConfirmed)

        assertTrue(state.writeFailed)
        assertFalse(state.isClosed)
        assertFalse(state.isSaving)
        assertEquals(listOf(pushDay.id), storedRoutines().map { it.id })
    }
}
