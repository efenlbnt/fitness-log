package com.efenlbnt.fitnesslog.ui.exercises

import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.fake.FakeExerciseRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.AddClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorDeleteClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorEquipmentChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorMuscleGroupChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorNameChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorSaveClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorTypeChanged
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.ExerciseClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.MuscleGroupFilterClicked
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.QueryChanged
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseLibraryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = listOf(
        builtIn(1, "Bench Press", "Göğüs Pres", MuscleGroup.CHEST),
        builtIn(2, "Incline Dumbbell Press", "İncline Dumbbell Press", MuscleGroup.CHEST),
        builtIn(3, "Push-up", "Şınav", MuscleGroup.CHEST),
        builtIn(4, "Cable Crossover", "Çapraz Kablo", MuscleGroup.CHEST),
        builtIn(5, "Lat Pulldown", "Lat Çekiş", MuscleGroup.BACK),
        builtIn(6, "Pull-up", "Barfiks", MuscleGroup.BACK),
        builtIn(7, "Squat", "Squat", MuscleGroup.QUADS),
        Exercise(
            id = 8,
            name = "My Press",
            nameTr = null,
            muscleGroup = MuscleGroup.SHOULDERS,
            equipment = Equipment.DUMBBELL,
            type = ExerciseType.WEIGHT_REPS,
            isCustom = true,
        ),
    )

    private val locale = MutableStateFlow(Locale.ENGLISH)
    private lateinit var repository: FakeExerciseRepository
    private lateinit var viewModel: ExerciseLibraryViewModel

    /**
     * Creates the ViewModel and keeps [ExerciseLibraryViewModel.uiState] subscribed for the whole test.
     *
     * @param wrap Wraps the fake repository, e.g. to make a write fail.
     */
    private fun TestScope.createViewModel(
        language: String = "en",
        isExerciseInUse: (Long) -> Boolean = { false },
        wrap: (ExerciseRepository) -> ExerciseRepository = { it },
    ) {
        repository = FakeExerciseRepository(library, isExerciseInUse)
        locale.value = Locale.forLanguageTag(language)
        viewModel = ExerciseLibraryViewModel(wrap(repository), locale)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private val state get() = viewModel.uiState.value

    private val editor get() = checkNotNull(state.editor) { "editor should be open" }

    /** Groups as (muscle group, exercise ids) to keep assertions short. */
    private fun groupIds() = state.groups.map { group -> group.muscleGroup to group.exercises.map { it.id } }

    private fun groupNames() = state.groups.map { group -> group.muscleGroup to group.exercises.map { it.displayName } }

    private fun search(query: String): List<Long> {
        viewModel.onEvent(QueryChanged(query))
        return state.groups.flatMap { group -> group.exercises.map { it.id } }
    }

    private fun fillValidForm(name: String) {
        viewModel.onEvent(EditorNameChanged(name))
        viewModel.onEvent(EditorMuscleGroupChanged(MuscleGroup.CHEST))
        viewModel.onEvent(EditorEquipmentChanged(Equipment.CABLE))
    }

    private suspend fun storedExercises() = repository.observeExercises().first()

    // region Search and filter

    @Test
    fun searchAndMuscleGroupFilter_areCombinedWithAnd() = runTest {
        createViewModel()

        viewModel.onEvent(QueryChanged("press"))
        assertEquals(
            listOf(MuscleGroup.CHEST to listOf(1L, 2L), MuscleGroup.SHOULDERS to listOf(8L)),
            groupIds(),
        )

        viewModel.onEvent(MuscleGroupFilterClicked(MuscleGroup.CHEST))
        assertEquals(MuscleGroup.CHEST, state.selectedMuscleGroup)
        assertEquals(listOf(MuscleGroup.CHEST to listOf(1L, 2L)), groupIds())
    }

    @Test
    fun clickingSelectedFilterAgain_removesFilter() = runTest {
        createViewModel()
        viewModel.onEvent(QueryChanged("press"))
        viewModel.onEvent(MuscleGroupFilterClicked(MuscleGroup.CHEST))

        viewModel.onEvent(MuscleGroupFilterClicked(MuscleGroup.CHEST))

        assertNull(state.selectedMuscleGroup)
        assertEquals(
            listOf(MuscleGroup.CHEST to listOf(1L, 2L), MuscleGroup.SHOULDERS to listOf(8L)),
            groupIds(),
        )
    }

    @Test
    fun noMatchingExercises_givesEmptyGroupsButHasExercises() = runTest {
        createViewModel()

        viewModel.onEvent(QueryChanged("press"))
        viewModel.onEvent(MuscleGroupFilterClicked(MuscleGroup.BACK))

        assertFalse(state.isLoading)
        assertTrue(state.hasExercises)
        assertTrue(state.groups.isEmpty())
    }

    @Test
    fun search_matchesBothNames_ignoringCaseTurkishIAndSurroundingSpaces() = runTest {
        createViewModel(language = "en")

        // English UI still finds exercises by their Turkish name, and vice versa.
        assertEquals(listOf(6L), search("barfiks"))
        assertEquals(listOf(3L), search("ŞINAV"))
        // Turkish dotted/dotless i are folded to the Latin i.
        assertEquals(listOf(2L), search("İNCLİNE"))
        assertEquals(listOf(2L), search("ınclıne"))
        assertEquals(listOf(6L), search("BARFIKS"))
        // Leading/trailing whitespace is ignored.
        assertEquals(listOf(7L), search("  squat  "))
        // Blank query shows everything.
        assertEquals(library.size, search("   ").size)
    }

    // endregion

    // region Grouping and display names

    @Test
    fun groups_followMuscleGroupEnumOrder_withTurkishNamesSortedInTurkish() = runTest {
        createViewModel(language = "tr")

        assertEquals(
            listOf(
                // "Ç" sorts between "C" and "D" in Turkish (a plain String compare would put it after "Z").
                MuscleGroup.CHEST to listOf("Çapraz Kablo", "Göğüs Pres", "İncline Dumbbell Press", "Şınav"),
                // Sorted by the Turkish display name, not by the English name.
                MuscleGroup.BACK to listOf("Barfiks", "Lat Çekiş"),
                // Custom exercise without nameTr falls back to name.
                MuscleGroup.SHOULDERS to listOf("My Press"),
                MuscleGroup.QUADS to listOf("Squat"),
            ),
            groupNames(),
        )
    }

    @Test
    fun languageChange_rebuildsTheList_withTheNewNamesAndOrder() = runTest {
        createViewModel(language = "en")
        viewModel.onEvent(MuscleGroupFilterClicked(MuscleGroup.BACK))
        assertEquals(listOf(MuscleGroup.BACK to listOf("Lat Pulldown", "Pull-up")), groupNames())

        locale.value = Locale.forLanguageTag("tr")

        assertEquals(listOf(MuscleGroup.BACK to listOf("Barfiks", "Lat Çekiş")), groupNames())
    }

    @Test
    fun groups_inEnglish_showAndSortByEnglishName() = runTest {
        createViewModel(language = "en")

        assertEquals(
            listOf(
                MuscleGroup.CHEST to listOf("Bench Press", "Cable Crossover", "Incline Dumbbell Press", "Push-up"),
                MuscleGroup.BACK to listOf("Lat Pulldown", "Pull-up"),
                MuscleGroup.SHOULDERS to listOf("My Press"),
                MuscleGroup.QUADS to listOf("Squat"),
            ),
            groupNames(),
        )
    }

    // endregion

    // region Add custom exercise

    @Test
    fun save_withEmptyForm_reportsAllErrorsAndAddsNothing() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)

        viewModel.onEvent(EditorSaveClicked)

        assertEquals(ExerciseNameError.BLANK, editor.nameError)
        assertTrue(editor.isMuscleGroupMissing)
        assertTrue(editor.isEquipmentMissing)
        assertEquals(library.size, storedExercises().size)
    }

    @Test
    fun save_withWhitespaceOnlyName_isBlank() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        fillValidForm("   ")

        viewModel.onEvent(EditorSaveClicked)

        assertEquals(ExerciseNameError.BLANK, editor.nameError)
        assertFalse(editor.isMuscleGroupMissing)
        assertFalse(editor.isEquipmentMissing)
        assertEquals(library.size, storedExercises().size)
    }

    @Test
    fun save_withNameLongerThan50_isTooLong() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        fillValidForm("a".repeat(EXERCISE_NAME_MAX_LENGTH + 1))

        viewModel.onEvent(EditorSaveClicked)

        assertEquals(ExerciseNameError.TOO_LONG, editor.nameError)
        assertEquals(library.size, storedExercises().size)
    }

    @Test
    fun save_withNameOfExactly50_isAccepted() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        // Surrounding spaces do not count towards the limit.
        fillValidForm("  " + "a".repeat(EXERCISE_NAME_MAX_LENGTH) + "  ")

        viewModel.onEvent(EditorSaveClicked)

        assertNull(state.editor)
        assertEquals(library.size + 1, storedExercises().size)
    }

    @Test
    fun save_withExistingNameOrTurkishName_inAnyCase_isDuplicate() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)

        for (name in listOf("bench press", "GÖĞÜS PRES", "INCLINE DUMBBELL PRESS", " my press ")) {
            fillValidForm(name)
            viewModel.onEvent(EditorSaveClicked)
            assertEquals("name: '$name'", ExerciseNameError.DUPLICATE, editor.nameError)
        }
        assertEquals(library.size, storedExercises().size)
    }

    @Test
    fun save_withMissingEquipment_flagsOnlyEquipment() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        viewModel.onEvent(EditorNameChanged("Cable Fly"))
        viewModel.onEvent(EditorMuscleGroupChanged(MuscleGroup.CHEST))

        viewModel.onEvent(EditorSaveClicked)

        assertNull(editor.nameError)
        assertFalse(editor.isMuscleGroupMissing)
        assertTrue(editor.isEquipmentMissing)
        assertEquals(library.size, storedExercises().size)
    }

    @Test
    fun save_withMissingMuscleGroup_flagsOnlyMuscleGroup() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        viewModel.onEvent(EditorNameChanged("Cable Fly"))
        viewModel.onEvent(EditorEquipmentChanged(Equipment.CABLE))

        viewModel.onEvent(EditorSaveClicked)

        assertNull(editor.nameError)
        assertTrue(editor.isMuscleGroupMissing)
        assertFalse(editor.isEquipmentMissing)
        assertEquals(library.size, storedExercises().size)
    }

    @Test
    fun save_withValidForm_addsTrimmedCustomExerciseAndClosesEditor() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        fillValidForm("  Cable Fly  ")
        viewModel.onEvent(EditorTypeChanged(ExerciseType.BODYWEIGHT_REPS))

        viewModel.onEvent(EditorSaveClicked)

        assertNull(state.editor)
        val added = storedExercises().single { it.id !in library.map(Exercise::id) }
        assertEquals(
            Exercise(
                id = added.id,
                name = "Cable Fly",
                nameTr = null,
                muscleGroup = MuscleGroup.CHEST,
                equipment = Equipment.CABLE,
                type = ExerciseType.BODYWEIGHT_REPS,
                isCustom = true,
            ),
            added,
        )
        assertTrue(state.groups.single { it.muscleGroup == MuscleGroup.CHEST }.exercises.any { it.id == added.id })
    }

    @Test
    fun changingAField_clearsOnlyThatFieldsError() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        viewModel.onEvent(EditorSaveClicked)

        viewModel.onEvent(EditorNameChanged("Cable Fly"))
        assertNull(editor.nameError)
        assertTrue(editor.isMuscleGroupMissing)
        assertTrue(editor.isEquipmentMissing)

        viewModel.onEvent(EditorMuscleGroupChanged(MuscleGroup.CHEST))
        assertFalse(editor.isMuscleGroupMissing)
        assertTrue(editor.isEquipmentMissing)

        viewModel.onEvent(EditorEquipmentChanged(Equipment.CABLE))
        assertFalse(editor.isEquipmentMissing)
    }

    // endregion

    // region Edit custom exercise

    @Test
    fun editing_andSavingWithOwnName_isNotDuplicate() = runTest {
        createViewModel()
        viewModel.onEvent(ExerciseClicked(8))
        assertEquals(ExerciseEditorMode.Edit(8), editor.mode)
        assertEquals("My Press", viewModel.editorName)

        viewModel.onEvent(EditorSaveClicked)

        assertNull(state.editor)
        assertEquals(library, storedExercises().sortedBy { it.id })
    }

    @Test
    fun editing_updatesExerciseInRepository() = runTest {
        createViewModel()
        viewModel.onEvent(ExerciseClicked(8))

        viewModel.onEvent(EditorNameChanged("Arnold Press"))
        viewModel.onEvent(EditorEquipmentChanged(Equipment.KETTLEBELL))
        viewModel.onEvent(EditorSaveClicked)

        assertNull(state.editor)
        val updated = storedExercises().single { it.id == 8L }
        assertEquals("Arnold Press", updated.name)
        assertEquals(Equipment.KETTLEBELL, updated.equipment)
        assertEquals(MuscleGroup.SHOULDERS, updated.muscleGroup)
        assertTrue(updated.isCustom)
        assertEquals(library.size, storedExercises().size)
    }

    @Test
    fun editing_andSavingWithAnotherExercisesName_isDuplicate() = runTest {
        createViewModel()
        viewModel.onEvent(ExerciseClicked(8))

        viewModel.onEvent(EditorNameChanged("göğüs pres"))
        viewModel.onEvent(EditorSaveClicked)

        assertEquals(ExerciseNameError.DUPLICATE, editor.nameError)
        assertEquals(library, storedExercises().sortedBy { it.id })
    }

    @Test
    fun addAfterEditing_startsWithEmptyName() = runTest {
        createViewModel()
        viewModel.onEvent(ExerciseClicked(8))
        viewModel.onEvent(ExerciseLibraryUiEvent.EditorDismissed)

        viewModel.onEvent(AddClicked)

        assertEquals("", viewModel.editorName)
    }

    @Test
    fun clickingBuiltInExercise_doesNotOpenEditor() = runTest {
        createViewModel()

        viewModel.onEvent(ExerciseClicked(1))

        assertNull(state.editor)
    }

    // endregion

    // region Delete

    @Test
    fun deletingUnusedExercise_showsDeletedMessage_andMessageShownClearsIt() = runTest {
        createViewModel(isExerciseInUse = { false })
        viewModel.onEvent(ExerciseClicked(8))

        viewModel.onEvent(EditorDeleteClicked)

        assertNull(state.editor)
        val message = checkNotNull(state.userMessage)
        assertEquals(ExerciseLibraryMessage.EXERCISE_DELETED, message.message)
        assertTrue(storedExercises().none { it.id == 8L })

        viewModel.onEvent(MessageShown(message.id))

        assertNull(state.userMessage)
    }

    @Test
    fun deletingUsedExercise_showsArchivedMessage() = runTest {
        createViewModel(isExerciseInUse = { true })
        viewModel.onEvent(ExerciseClicked(8))

        viewModel.onEvent(EditorDeleteClicked)

        assertNull(state.editor)
        assertEquals(ExerciseLibraryMessage.EXERCISE_ARCHIVED, state.userMessage?.message)
        assertTrue(state.groups.none { group -> group.exercises.any { it.id == 8L } })
    }

    @Test
    fun deletingAgain_whileFirstMessageIsShowing_showsTheSameMessageAgain() = runTest {
        createViewModel()
        viewModel.onEvent(AddClicked)
        fillValidForm("Cable Press")
        viewModel.onEvent(EditorSaveClicked)
        val addedId = storedExercises().single { it.name == "Cable Press" }.id
        viewModel.onEvent(ExerciseClicked(8))
        viewModel.onEvent(EditorDeleteClicked)
        val first = checkNotNull(state.userMessage)

        // The first snackbar is still visible: MessageShown has not been sent yet.
        viewModel.onEvent(ExerciseClicked(addedId))
        viewModel.onEvent(EditorDeleteClicked)

        val second = checkNotNull(state.userMessage)
        assertEquals(ExerciseLibraryMessage.EXERCISE_DELETED, second.message)
        assertNotEquals(first, second)
    }

    @Test
    fun messageShown_forAnOlderMessage_keepsTheNewerOne() = runTest {
        createViewModel()
        viewModel.onEvent(ExerciseClicked(8))
        viewModel.onEvent(EditorDeleteClicked)
        val stale = checkNotNull(state.userMessage)
        viewModel.onEvent(AddClicked)
        fillValidForm("Cable Press")
        viewModel.onEvent(EditorSaveClicked)
        viewModel.onEvent(ExerciseClicked(storedExercises().single { it.name == "Cable Press" }.id))
        viewModel.onEvent(EditorDeleteClicked)
        val current = checkNotNull(state.userMessage)

        viewModel.onEvent(MessageShown(stale.id))
        assertEquals(current, state.userMessage)

        viewModel.onEvent(MessageShown(current.id))
        assertNull(state.userMessage)
    }

    // endregion

    // region Write errors

    @Test
    fun failedAdd_showsGenericError() = runTest {
        createViewModel(
            wrap = { fake ->
                object : ExerciseRepository by fake {
                    override suspend fun addExercise(exercise: Exercise): Long = throw IOException("disk full")
                }
            },
        )
        viewModel.onEvent(AddClicked)
        fillValidForm("Cable Press")

        viewModel.onEvent(EditorSaveClicked)

        assertNull(state.editor)
        assertEquals(ExerciseLibraryMessage.GENERIC_ERROR, state.userMessage?.message)
        assertEquals(library, storedExercises().sortedBy { it.id })
    }

    @Test
    fun failedUpdate_showsGenericError() = runTest {
        createViewModel(
            wrap = { fake ->
                object : ExerciseRepository by fake {
                    override suspend fun updateExercise(exercise: Exercise) = throw IOException("disk full")
                }
            },
        )
        viewModel.onEvent(ExerciseClicked(8))
        viewModel.onEvent(EditorNameChanged("My Better Press"))

        viewModel.onEvent(EditorSaveClicked)

        assertEquals(ExerciseLibraryMessage.GENERIC_ERROR, state.userMessage?.message)
        assertEquals(library, storedExercises().sortedBy { it.id })
    }

    @Test
    fun failedDelete_showsGenericError() = runTest {
        createViewModel(
            wrap = { fake ->
                object : ExerciseRepository by fake {
                    override suspend fun deleteOrArchive(id: Long): ExerciseRemoval = throw IOException("disk full")
                }
            },
        )
        viewModel.onEvent(ExerciseClicked(8))

        viewModel.onEvent(EditorDeleteClicked)

        assertNull(state.editor)
        assertEquals(ExerciseLibraryMessage.GENERIC_ERROR, state.userMessage?.message)
        assertTrue(storedExercises().any { it.id == 8L })
    }

    // endregion

    private fun builtIn(id: Long, name: String, nameTr: String, muscleGroup: MuscleGroup) = Exercise(
        id = id,
        name = name,
        nameTr = nameTr,
        muscleGroup = muscleGroup,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )
}
