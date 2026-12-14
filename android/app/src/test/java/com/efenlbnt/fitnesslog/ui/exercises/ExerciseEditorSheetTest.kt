package com.efenlbnt.fitnesslog.ui.exercises

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorDismissed
import com.efenlbnt.fitnesslog.ui.exercises.ExerciseLibraryUiEvent.EditorSaveClicked
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The stateless add/edit exercise sheet. The ViewModel is stood in for by a state that closes the editor
 * (`state = null`) on [EditorSaveClicked] and [EditorDismissed], like a valid save and a dismiss do; every event the
 * sheet sends is recorded.
 *
 * A tall screen, so the whole form fits and the scrim stays visible above the sheet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp")
class ExerciseEditorSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<ExerciseLibraryUiEvent>()

    private val title get() = hasText(string(R.string.exercises_editor_title_add))

    @Test
    fun save_closesTheSheetAndSendsSaveOnce() {
        showSheet(validForm)

        composeRule.onNode(hasText(string(R.string.exercises_editor_save)) and hasClickAction())
            .performScrollTo()
            .performClick()

        composeRule.waitUntilDoesNotExist(title)
        assertEquals(listOf(EditorSaveClicked), events)
    }

    @Test
    fun scrimTap_sendsOneDismiss() {
        showSheet(validForm)
        composeRule.onNode(title).assertIsDisplayed()

        // The sheet's window: the scrim fills it, the sheet is anchored at the bottom, so its top edge is scrim.
        composeRule.onNode(isRoot() and hasAnyDescendant(title)).performTouchInput { click(Offset(centerX, 1f)) }

        composeRule.waitUntilDoesNotExist(title)
        assertEquals(listOf(EditorDismissed), events)
    }

    @Test
    fun nameError_isShownUnderTheNameField() {
        var state by mutableStateOf(validForm.copy(nameError = ExerciseNameError.BLANK))
        setSheet(state = { state }, name = "")
        composeRule.onNode(hasText(string(R.string.exercises_editor_name_error_blank))).assertIsDisplayed()

        state = validForm.copy(nameError = ExerciseNameError.DUPLICATE)
        composeRule.onNode(hasText(string(R.string.exercises_editor_name_error_duplicate))).assertIsDisplayed()
        composeRule.onNode(hasText(string(R.string.exercises_editor_name_error_blank))).assertDoesNotExist()

        state = validForm.copy(nameError = ExerciseNameError.TOO_LONG)
        val tooLong = context.getString(R.string.exercises_editor_name_error_too_long, EXERCISE_NAME_MAX_LENGTH)
        composeRule.onNode(hasText(tooLong)).assertIsDisplayed()

        state = validForm
        composeRule.onNode(hasText(tooLong)).assertDoesNotExist()
    }

    /** Opens the sheet with [initial]; it closes when the sheet sends save or dismiss. */
    private fun showSheet(initial: ExerciseEditorState) {
        var state: ExerciseEditorState? by mutableStateOf(initial)
        setSheet(state = { state }, name = "Floor Press") { event ->
            if (event == EditorSaveClicked || event == EditorDismissed) state = null
        }
    }

    private fun setSheet(
        state: () -> ExerciseEditorState?,
        name: String,
        onEvent: (ExerciseLibraryUiEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            FitnessLogTheme(dynamicColor = false) {
                ExerciseEditorSheet(
                    state = state(),
                    name = name,
                    onEvent = { event ->
                        events += event
                        onEvent(event)
                    },
                )
            }
        }
    }

    private val validForm = ExerciseEditorState(
        mode = ExerciseEditorMode.Add,
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.DUMBBELL,
    )

    private val context: Application get() = ApplicationProvider.getApplicationContext()

    private fun string(@StringRes id: Int): String = context.getString(id)
}
