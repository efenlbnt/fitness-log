package com.efenlbnt.fitnesslog.ui.components

import com.efenlbnt.fitnesslog.domain.model.WorkoutSet

/** Text currently in the fields of a set row, exactly as typed. */
data class SetInput(
    val weight: String = "",
    val reps: String = "",
    val duration: String = "",
)

internal fun WorkoutSet.toInput(format: WeightInputFormat) = SetInput(
    weight = weightKg?.let { formatWeight(it, format) }.orEmpty(),
    reps = reps?.toString().orEmpty(),
    // Seconds, not "1:30": the number keyboard has no ":" and editing "1:30" would break it.
    duration = durationSec?.toString().orEmpty(),
)
