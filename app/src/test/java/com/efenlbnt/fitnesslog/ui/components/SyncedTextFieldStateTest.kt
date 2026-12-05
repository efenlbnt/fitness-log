package com.efenlbnt.fitnesslog.ui.components

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * [rememberSyncedTextFieldState] through the set table's weight field. The ViewModel is stood in for by a text state
 * that [accept]s each reported edit synchronously, like the ViewModels do.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SyncedTextFieldStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var text by mutableStateOf("")
    private val reported = mutableListOf<String>()
    private var accept: (String) -> Boolean = { true }

    private val field: SemanticsNodeInteraction
        get() = composeRule.onNode(hasContentDescription(LABEL) and hasSetTextAction())

    @Test
    fun typingInTheMiddle_isReported_andTheCursorStaysThere() {
        show("80")

        field.performTextInputSelection(TextRange(1))
        field.performTextInput("2")
        composeRule.waitForIdle()

        assertEquals(listOf("820"), reported)
        assertEquals("820", text)
        field.assert(hasEditableText("820"))
        assertEquals(TextRange(2), field.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun viewModelRewrite_isShown_andNotReportedBack() {
        show("82,5")

        // E.g. kg -> lb: the ViewModel rewrites the weight from the stored kg.
        composeRule.runOnIdle { text = "181,88" }
        composeRule.waitForIdle()

        field.assert(hasEditableText("181,88"))
        assertEquals(emptyList<String>(), reported)
    }

    @Test
    fun editTheViewModelDidNotTake_isReplacedByItsText() {
        accept = { typed -> typed.all { it.isDigit() } }
        show("12")

        field.performTextInput("a")
        composeRule.waitForIdle()

        assertEquals(listOf("12a"), reported)
        field.assert(hasEditableText("12"))
    }

    private fun show(initial: String) {
        text = initial
        composeRule.setContent {
            FitnessLogTheme(dynamicColor = false) {
                SetValueField(
                    value = text,
                    onValueChange = { typed ->
                        reported += typed
                        if (accept(typed)) text = typed
                    },
                    placeholder = null,
                    isError = false,
                    label = LABEL,
                    keyboardType = KeyboardType.Decimal,
                )
            }
        }
    }

    private fun hasEditableText(value: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(value))

    private companion object {
        const val LABEL = "Weight"
    }
}
