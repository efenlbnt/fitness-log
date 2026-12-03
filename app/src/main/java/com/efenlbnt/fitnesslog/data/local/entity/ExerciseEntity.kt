package com.efenlbnt.fitnesslog.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup

@Entity(tableName = "exercise")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "name_tr") val nameTr: String?,
    @ColumnInfo(name = "muscle_group") val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    val type: ExerciseType,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
)
