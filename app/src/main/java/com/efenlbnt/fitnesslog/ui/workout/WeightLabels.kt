package com.efenlbnt.fitnesslog.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.ui.components.weightUnitSymbol

/* Weight labels of the set tables (active workout, workout detail and its editor) in the `LocalWeightUnit`. */

/** "kg" / "lb", or "+kg" / "+lb" for the added weight of bodyweight exercises. */
@Composable
@ReadOnlyComposable
internal fun weightColumnLabel(type: ExerciseType): String = if (type == ExerciseType.BODYWEIGHT_REPS) {
    stringResource(R.string.workout_column_added_weight_in_unit, weightUnitSymbol())
} else {
    weightUnitSymbol()
}

/** Accessibility label of the weight field of set [number], with the unit. */
@Composable
@ReadOnlyComposable
internal fun weightFieldLabel(type: ExerciseType, number: Int): String = stringResource(
    if (type == ExerciseType.BODYWEIGHT_REPS) {
        R.string.workout_field_added_weight_in_unit
    } else {
        R.string.workout_field_weight_in_unit
    },
    number,
    weightUnitSymbol(),
)
