package com.efenlbnt.fitnesslog.ui.routines

import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTextInput
import com.efenlbnt.fitnesslog.MainActivity
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.testutil.GrantPermissionsRule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Creating and reordering a routine through the whole app (Hilt, navigation, Room) on Robolectric, with an empty
 * in-memory database (`TestDatabaseModule`). Rows are reordered with the TalkBack "move up" action of the drag
 * handle, since a real drag gesture is unreliable on Robolectric. Runs on a phone-sized screen: on Robolectric's
 * default 470dp height the second exercise is scrolled out of the picker and the editor.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class RoutineFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val permissions = GrantPermissionsRule(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var exerciseRepository: ExerciseRepository

    @Inject
    lateinit var routineRepository: RoutineRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        runBlocking {
            exerciseRepository.addExercise(exercise("Bench Press", MuscleGroup.CHEST))
            exerciseRepository.addExercise(exercise("Pull-up", MuscleGroup.BACK))
        }
    }

    @OptIn(ExperimentalTestApi::class) // performCustomAccessibilityActionWithLabel
    @Test
    fun createRoutine_showsItsCard_andReorderingIsSaved() {
        click(hasText(string(R.string.workout_new_routine)) and hasClickAction())
        input(hasSetTextAction() and hasText(string(R.string.routine_editor_name_label)), "Upper Body")
        click(hasText(string(R.string.routine_editor_add_exercise)) and hasClickAction())
        click(hasText("Bench Press"))
        click(hasText("Pull-up"))
        click(hasText(string(R.string.exercise_picker_add_count, 2)))
        composeRule.waitUntilExactlyOneExists(reorderHandle("Pull-up"))
        assertRowOrder("Bench Press", "Pull-up")
        click(hasText(string(R.string.routine_editor_save)) and hasClickAction())

        // Back on the start screen; tapping the card opens the editor with the saved order.
        click(hasText("Bench Press, Pull-up") and hasText("Upper Body"))
        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.routine_editor_title_edit)))
        composeRule.waitUntilExactlyOneExists(reorderHandle("Pull-up"))
        assertRowOrder("Bench Press", "Pull-up")

        composeRule.onNode(reorderHandle("Pull-up"))
            .performCustomAccessibilityActionWithLabel(string(R.string.routine_editor_move_up))
        composeRule.waitForIdle()
        assertRowOrder("Pull-up", "Bench Press")
        click(hasText(string(R.string.routine_editor_save)) and hasClickAction())

        composeRule.waitUntilExactlyOneExists(hasText("Pull-up, Bench Press") and hasText("Upper Body"))
        val saved = runBlocking { routineRepository.observeRoutines().first() }.single()
        assertEquals(
            listOf("Pull-up" to 0, "Bench Press" to 1),
            saved.exercises.map { it.exercise.name to it.order },
        )
    }

    private fun exercise(name: String, muscleGroup: MuscleGroup) = Exercise(
        name = name,
        muscleGroup = muscleGroup,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )

    private fun string(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    private fun reorderHandle(exerciseName: String) =
        hasContentDescription(string(R.string.routine_editor_reorder, exerciseName))

    /** Asserts the editor shows the rows top to bottom in this order. */
    private fun assertRowOrder(first: String, second: String) {
        val firstTop = composeRule.onNode(reorderHandle(first)).fetchSemanticsNode().boundsInRoot.top
        val secondTop = composeRule.onNode(reorderHandle(second)).fetchSemanticsNode().boundsInRoot.top
        assertTrue("$first should be above $second", firstTop < secondTop)
    }

    /** Waits for the single node matching [matcher] (screens load asynchronously), then clicks it. */
    private fun click(matcher: SemanticsMatcher) {
        composeRule.waitUntilExactlyOneExists(matcher)
        composeRule.onNode(matcher).performClick()
    }

    private fun input(matcher: SemanticsMatcher, text: String) {
        composeRule.waitUntilExactlyOneExists(matcher)
        composeRule.onNode(matcher).performTextInput(text)
    }
}
