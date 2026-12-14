package com.efenlbnt.fitnesslog.data.local.relation

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity

/** A set from a previous workout together with the exercise it belongs to. */
data class PreviousSetRow(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @Embedded val set: WorkoutSetEntity,
)
