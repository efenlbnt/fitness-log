package com.efenlbnt.fitnesslog.data.mapper

import com.efenlbnt.fitnesslog.data.local.entity.ExerciseEntity
import com.efenlbnt.fitnesslog.domain.model.Exercise

fun ExerciseEntity.toDomain(): Exercise = Exercise(
    id = id,
    name = name,
    nameTr = nameTr,
    muscleGroup = muscleGroup,
    equipment = equipment,
    type = type,
    isCustom = isCustom,
    isArchived = isArchived,
)

fun Exercise.toEntity(): ExerciseEntity = ExerciseEntity(
    id = id,
    name = name,
    nameTr = nameTr,
    muscleGroup = muscleGroup,
    equipment = equipment,
    type = type,
    isCustom = isCustom,
    isArchived = isArchived,
)
