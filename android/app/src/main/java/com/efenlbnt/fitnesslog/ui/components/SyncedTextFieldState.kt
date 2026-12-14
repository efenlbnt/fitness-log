package com.efenlbnt.fitnesslog.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow

/**
 * A [TextFieldState] for a text owned by a ViewModel (the project's text field pattern: the ViewModel holds the
 * text as synchronously updated Compose state and stays the single source of truth).
 *
 * The user's edits are reported through [onTextChange]. When [text] changes for any other reason (the ViewModel
 * rewrote it, e.g. weights after a unit change, or rejected an edit), the field takes it over with the cursor at the
 * end; such a rewrite is not reported back. The echo of the user's own edit is recognized, so the cursor stays where
 * the user is typing.
 *
 * The field state lives as long as the composable, like the internal state of a value based text field; the
 * ViewModel keeps the text across configuration changes.
 */
@Composable
internal fun rememberSyncedTextFieldState(text: String, onTextChange: (String) -> Unit): TextFieldState {
    val synced = remember { TextSync(text) }
    val currentOnTextChange by rememberUpdatedState(onTextChange)
    // Read in composition, so an edit the ViewModel did not take (text stays the same) still recomposes here.
    val lastKnown = synced.lastKnown
    SideEffect { if (text != lastKnown) synced.receive(text) }
    LaunchedEffect(synced) {
        snapshotFlow { synced.state.text.toString() }.collect { typed ->
            if (synced.takeEdit(typed)) currentOnTextChange(typed)
        }
    }
    return synced.state
}

/**
 * Keeps [state] and the ViewModel's text apart from each other's echoes. [lastKnown] is the latest text both sides
 * agree on: the last edit reported to the ViewModel or the last text received from it.
 */
internal class TextSync(initialText: String) {

    val state = TextFieldState(initialText)

    var lastKnown by mutableStateOf(initialText)
        private set

    /**
     * Takes over [text] from the ViewModel. The field may be ahead of [lastKnown] (typed, not yet reported); a text
     * equal to [lastKnown] is then only the echo of an older edit and is ignored, so typing is not undone.
     */
    fun receive(text: String) {
        if (text == lastKnown) return
        lastKnown = text
        if (state.text.toString() != text) state.setTextAndPlaceCursorAtEnd(text)
    }

    /** Returns whether [typed], the current field text, is a new edit to report (not a text [receive]d). */
    fun takeEdit(typed: String): Boolean {
        if (typed == lastKnown) return false
        lastKnown = typed
        return true
    }
}
