package com.efenlbnt.fitnesslog.ui.exercises

import androidx.annotation.StringRes
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup

@StringRes
fun MuscleGroup.labelRes(): Int = when (this) {
    MuscleGroup.CHEST -> R.string.muscle_group_chest
    MuscleGroup.BACK -> R.string.muscle_group_back
    MuscleGroup.SHOULDERS -> R.string.muscle_group_shoulders
    MuscleGroup.BICEPS -> R.string.muscle_group_biceps
    MuscleGroup.TRICEPS -> R.string.muscle_group_triceps
    MuscleGroup.FOREARMS -> R.string.muscle_group_forearms
    MuscleGroup.CORE -> R.string.muscle_group_core
    MuscleGroup.QUADS -> R.string.muscle_group_quads
    MuscleGroup.HAMSTRINGS -> R.string.muscle_group_hamstrings
    MuscleGroup.GLUTES -> R.string.muscle_group_glutes
    MuscleGroup.CALVES -> R.string.muscle_group_calves
    MuscleGroup.FULL_BODY -> R.string.muscle_group_full_body
}

@StringRes
fun Equipment.labelRes(): Int = when (this) {
    Equipment.BARBELL -> R.string.equipment_barbell
    Equipment.DUMBBELL -> R.string.equipment_dumbbell
    Equipment.KETTLEBELL -> R.string.equipment_kettlebell
    Equipment.MACHINE -> R.string.equipment_machine
    Equipment.CABLE -> R.string.equipment_cable
    Equipment.BODYWEIGHT -> R.string.equipment_bodyweight
    Equipment.RESISTANCE_BAND -> R.string.equipment_resistance_band
    Equipment.OTHER -> R.string.equipment_other
}

@StringRes
fun ExerciseType.labelRes(): Int = when (this) {
    ExerciseType.WEIGHT_REPS -> R.string.exercise_type_weight_reps
    ExerciseType.BODYWEIGHT_REPS -> R.string.exercise_type_bodyweight_reps
    ExerciseType.DURATION -> R.string.exercise_type_duration
}

@StringRes
fun ExerciseLibraryMessage.textRes(): Int = when (this) {
    ExerciseLibraryMessage.EXERCISE_DELETED -> R.string.exercises_message_deleted
    ExerciseLibraryMessage.EXERCISE_ARCHIVED -> R.string.exercises_message_archived
    ExerciseLibraryMessage.GENERIC_ERROR -> R.string.error_generic
}
