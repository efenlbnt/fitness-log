package com.efenlbnt.fitnesslog.ui.progress

import com.efenlbnt.fitnesslog.domain.model.ProgressRange

sealed interface ProgressUiEvent {
    data class ExerciseSelected(val exerciseId: Long) : ProgressUiEvent

    data class RangeSelected(val range: ProgressRange) : ProgressUiEvent
}
