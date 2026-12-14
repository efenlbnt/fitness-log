package com.efenlbnt.fitnesslog.ui.exercisepicker

import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.fake.FakeExerciseRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.ExerciseToggled
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.MuscleGroupFilterClicked
import com.efenlbnt.fitnesslog.ui.exercisepicker.ExercisePickerUiEvent.QueryChanged
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExercisePickerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = listOf(
        exercise(1, "Bench Press", "Göğüs Pres", MuscleGroup.CHEST),
        exercise(2, "Incline Dumbbell Press", null, MuscleGroup.CHEST),
        exercise(3, "Pull-up", "Barfiks", MuscleGroup.BACK),
        exercise(4, "Overhead Press", null, MuscleGroup.SHOULDERS),
    )

    private val locale = MutableStateFlow(Locale.ENGLISH)
    private lateinit var viewModel: ExercisePickerViewModel

    private fun TestScope.createViewModel(exercises: List<Exercise> = library) {
        viewModel = ExercisePickerViewModel(FakeExerciseRepository(exercises), locale)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private val state get() = viewModel.uiState.value

    private fun groupIds() = state.groups.map { group -> group.muscleGroup to group.exercises.map { it.id } }

    @Test
    fun languageChange_rebuildsTheList_withTheNewNamesAndOrder() = runTest {
        createViewModel()
        val chestNames = { state.groups.first { it.muscleGroup == MuscleGroup.CHEST }.exercises.map { it.displayName } }
        assertEquals(listOf("Bench Press", "Incline Dumbbell Press"), chestNames())

        locale.value = Locale.forLanguageTag("tr")

        assertEquals(listOf("Göğüs Pres", "Incline Dumbbell Press"), chestNames())
        viewModel.onEvent(ExerciseToggled(2))
        assertEquals(listOf(2L), state.selectedIds)
    }

    @Test
    fun selection_keepsSelectionOrder_andTogglingAgainDeselects() = runTest {
        createViewModel()

        viewModel.onEvent(ExerciseToggled(3))
        viewModel.onEvent(ExerciseToggled(1))
        viewModel.onEvent(ExerciseToggled(4))
        assertEquals(listOf(3L, 1L, 4L), state.selectedIds)

        viewModel.onEvent(ExerciseToggled(1))
        assertEquals(listOf(3L, 4L), state.selectedIds)

        // Selecting again appends it at the end.
        viewModel.onEvent(ExerciseToggled(1))
        assertEquals(listOf(3L, 4L, 1L), state.selectedIds)
    }

    @Test
    fun searchAndMuscleGroupFilter_narrowTheList_butKeepTheSelection() = runTest {
        createViewModel()
        viewModel.onEvent(ExerciseToggled(3))

        viewModel.onEvent(QueryChanged("press"))
        assertEquals("press", viewModel.query)
        assertEquals(
            listOf(MuscleGroup.CHEST to listOf(1L, 2L), MuscleGroup.SHOULDERS to listOf(4L)),
            groupIds(),
        )

        viewModel.onEvent(MuscleGroupFilterClicked(MuscleGroup.CHEST))
        assertEquals(listOf(MuscleGroup.CHEST to listOf(1L, 2L)), groupIds())
        assertEquals(listOf(3L), state.selectedIds)

        viewModel.onEvent(MuscleGroupFilterClicked(MuscleGroup.CHEST))
        assertNull(state.selectedMuscleGroup)
    }

    @Test
    fun search_alsoMatchesTheTurkishName() = runTest {
        createViewModel()

        viewModel.onEvent(QueryChanged("barfiks"))

        assertEquals(listOf(MuscleGroup.BACK to listOf(3L)), groupIds())
    }

    @Test
    fun emptyLibrary_isLoadedWithoutExercises() = runTest {
        createViewModel(exercises = emptyList())

        assertFalse(state.isLoading)
        assertFalse(state.hasExercises)
        assertTrue(state.groups.isEmpty())
    }

    private fun exercise(id: Long, name: String, nameTr: String?, muscleGroup: MuscleGroup) = Exercise(
        id = id,
        name = name,
        nameTr = nameTr,
        muscleGroup = muscleGroup,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )
}
