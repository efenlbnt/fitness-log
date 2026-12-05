package com.efenlbnt.fitnesslog.ui.routines

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import com.efenlbnt.fitnesslog.domain.model.DEFAULT_REST_SEC
import com.efenlbnt.fitnesslog.ui.routines.RoutineEditorUiEvent.TargetRepsChanged
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The reps field of a routine exercise row only takes up to 3 digits, the same rule the ViewModel applies. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class RoutineExerciseCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var row by mutableStateOf(
        RoutineExerciseRow(key = 1, exerciseId = 1, name = "Bench Press", targetSets = 3, reps = "8"),
    )
    private val events = mutableListOf<RoutineEditorUiEvent>()

    private val repsField
        get() = composeRule.onNode(hasContentDescription("Bench Press target reps") and hasSetTextAction())

    @Test
    fun repsField_rejectsNonDigitsAndAFourthDigit() {
        show()

        repsField.performTextInput("a")
        repsField.performTextInput("12")
        repsField.performTextInput("3")
        composeRule.waitForIdle()

        assertEquals(listOf(TargetRepsChanged(key = 1, text = "812")), events)
        repsField.assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("812")))
    }

    private fun show() {
        composeRule.setContent {
            FitnessLogTheme(dynamicColor = false) {
                RoutineExerciseCard(
                    row = row,
                    isDragging = false,
                    onMoveUp = null,
                    onMoveDown = null,
                    defaultRestSec = DEFAULT_REST_SEC,
                    onEvent = { event ->
                        events += event
                        if (event is TargetRepsChanged) row = row.copy(reps = event.text)
                    },
                )
            }
        }
    }
}
