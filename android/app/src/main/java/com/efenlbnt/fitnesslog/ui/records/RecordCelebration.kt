package com.efenlbnt.fitnesslog.ui.records

import com.efenlbnt.fitnesslog.domain.model.NewRecord
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.domain.model.displayName
import java.util.Locale

/**
 * The celebration shown after finishing a workout that broke an estimated 1RM record.
 *
 * @property records Every record the workout broke (all [RecordType]s), in the order of [NewRecord]s.
 */
data class RecordCelebration(val records: List<RecordBadgeUi>)

/** A broken record. [exerciseName] is already resolved for the app language; values are in kg. */
data class RecordBadgeUi(
    val exerciseName: String,
    val type: RecordType,
    val valueKg: Double,
    val previousKg: Double,
)

/** The celebration for these records, or `null` if none of them is an [RecordType.ESTIMATED_ONE_REP_MAX] record. */
internal fun List<NewRecord>.toCelebration(locale: Locale): RecordCelebration? {
    if (none { it.type == RecordType.ESTIMATED_ONE_REP_MAX }) return null
    return RecordCelebration(
        records = map { record ->
            RecordBadgeUi(
                exerciseName = record.exercise.displayName(locale),
                type = record.type,
                valueKg = record.valueKg,
                previousKg = record.previousKg,
            )
        },
    )
}
