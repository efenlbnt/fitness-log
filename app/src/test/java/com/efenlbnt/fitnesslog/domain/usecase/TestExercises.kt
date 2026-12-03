package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup

/** One exercise per [ExerciseType], shared by the use case tests. */
internal val bench = Exercise(
    id = 1,
    name = "Bench Press",
    muscleGroup = MuscleGroup.CHEST,
    equipment = Equipment.BARBELL,
    type = ExerciseType.WEIGHT_REPS,
    isCustom = false,
)
internal val pullUp = bench.copy(
    id = 2,
    name = "Pull-up",
    muscleGroup = MuscleGroup.BACK,
    equipment = Equipment.BODYWEIGHT,
    type = ExerciseType.BODYWEIGHT_REPS,
)
internal val plank = bench.copy(
    id = 3,
    name = "Plank",
    muscleGroup = MuscleGroup.CORE,
    equipment = Equipment.BODYWEIGHT,
    type = ExerciseType.DURATION,
)
