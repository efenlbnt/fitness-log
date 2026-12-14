package com.efenlbnt.fitnesslog.ui.records

import androidx.annotation.StringRes
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.RecordType

/** Short label of the record type, the same in the celebration and on the progress tab: "Heaviest set". */
@StringRes
internal fun RecordType.labelRes(): Int = when (this) {
    RecordType.HEAVIEST_WEIGHT -> R.string.record_type_heaviest_weight
    RecordType.ESTIMATED_ONE_REP_MAX -> R.string.record_type_estimated_one_rep_max
    RecordType.WORKOUT_VOLUME -> R.string.record_type_workout_volume
}
