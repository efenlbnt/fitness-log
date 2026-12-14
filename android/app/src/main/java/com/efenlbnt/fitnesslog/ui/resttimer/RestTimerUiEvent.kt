package com.efenlbnt.fitnesslog.ui.resttimer

sealed interface RestTimerUiEvent {
    data object ShortenClicked : RestTimerUiEvent

    data object ExtendClicked : RestTimerUiEvent

    data object SkipClicked : RestTimerUiEvent

    /** The banner has handled the end of the rest (vibrated, or found it already over) and can go away. */
    data object Finished : RestTimerUiEvent
}
