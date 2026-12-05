package com.efenlbnt.fitnesslog.ui.components

import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The bookkeeping behind [rememberSyncedTextFieldState], in the orders the field and the ViewModel can interleave.
 * `takeEdit` is what the field reports, `receive` is the ViewModel text seen in composition.
 */
class TextSyncTest {

    @Test
    fun viewModelRewrite_replacesTheText_cursorAtTheEnd_andIsNotReportedBack() {
        val sync = TextSync("82,5")

        // E.g. kg -> lb: the weight is rewritten from the stored kg.
        sync.receive("181,88")

        assertEquals("181,88", sync.state.text.toString())
        assertEquals(TextRange(6), sync.state.selection)
        // The field's change notification for the rewrite is not a user edit.
        assertFalse(sync.takeEdit("181,88"))
    }

    @Test
    fun echoOfTheReportedEdit_keepsTheCursorWhereTheUserTyped() {
        val sync = TextSync("80")
        sync.state.edit {
            insert(1, "2")
            placeCursorBeforeCharAt(2)
        }

        assertTrue(sync.takeEdit("820"))
        sync.receive("820")

        assertEquals("820", sync.state.text.toString())
        assertEquals(TextRange(2), sync.state.selection)
    }

    @Test
    fun echoOfAnOlderEdit_doesNotUndoTextTypedSince() {
        val sync = TextSync("")
        sync.state.setTextAndPlaceCursorAtEnd("8")
        assertTrue(sync.takeEdit("8"))
        // Typed again before the ViewModel's "8" reached composition.
        sync.state.edit { append("2") }

        sync.receive("8")

        assertEquals("82", sync.state.text.toString())
        assertTrue(sync.takeEdit("82"))
    }

    @Test
    fun editTheViewModelDidNotTake_isReplacedByItsText() {
        val sync = TextSync("12")
        sync.state.edit { append("a") }
        assertTrue(sync.takeEdit("12a"))

        // The ViewModel kept "12".
        sync.receive("12")

        assertEquals("12", sync.state.text.toString())
        assertFalse(sync.takeEdit("12"))
    }
}
