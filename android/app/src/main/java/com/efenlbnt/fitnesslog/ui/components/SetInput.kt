package com.efenlbnt.fitnesslog.ui.components

import com.efenlbnt.fitnesslog.domain.model.SetField
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet

/** Text currently in the fields of a set row, exactly as typed. A duration is typed as minutes and seconds. */
data class SetInput(
    val weight: String = "",
    val reps: String = "",
    val durationMinutes: String = "",
    val durationSeconds: String = "",
)

/** A text field of a set row and the value ([setField]) it is a part of. */
enum class SetInputField(val setField: SetField) {
    WEIGHT(SetField.WEIGHT),
    REPS(SetField.REPS),
    DURATION_MINUTES(SetField.DURATION),
    DURATION_SECONDS(SetField.DURATION),
}

internal fun SetInput.with(field: SetInputField, text: String): SetInput = when (field) {
    SetInputField.WEIGHT -> copy(weight = text)
    SetInputField.REPS -> copy(reps = text)
    SetInputField.DURATION_MINUTES -> copy(durationMinutes = text)
    SetInputField.DURATION_SECONDS -> copy(durationSeconds = text)
}

/** Whether neither duration field has text; only then the hint stands in for the duration. */
internal val SetInput.isDurationEmpty: Boolean get() = durationMinutes.isEmpty() && durationSeconds.isEmpty()

/**
 * Placeholders of the duration fields for a hint of [hintSec] seconds: split like a stored duration (empty minutes
 * have none), and `null` as soon as either field has text.
 */
internal fun SetInput.durationPlaceholders(hintSec: Int?): DurationParts? =
    hintSec?.takeIf { isDurationEmpty }?.let(::splitDuration)

internal fun WorkoutSet.toInput(format: WeightInputFormat): SetInput {
    val duration = durationSec?.let(::splitDuration)
    return SetInput(
        weight = weightKg?.let { formatWeight(it, format) }.orEmpty(),
        reps = reps?.toString().orEmpty(),
        durationMinutes = duration?.minutes.orEmpty(),
        durationSeconds = duration?.seconds.orEmpty(),
    )
}
