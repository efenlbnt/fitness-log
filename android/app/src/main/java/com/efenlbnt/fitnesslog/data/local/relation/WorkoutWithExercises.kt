package com.efenlbnt.fitnesslog.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.efenlbnt.fitnesslog.data.local.entity.ExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity

/** A workout with its exercises and sets. List order is not guaranteed; mappers sort by position. */
data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        entity = WorkoutExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "workout_id",
    )
    val exercises: List<WorkoutExerciseWithDetails>,
)

data class WorkoutExerciseWithDetails(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(parentColumn = "exercise_id", entityColumn = "id")
    val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "workout_exercise_id")
    val sets: List<WorkoutSetEntity>,
)
