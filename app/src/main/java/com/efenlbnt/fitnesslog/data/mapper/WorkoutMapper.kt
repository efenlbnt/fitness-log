package com.efenlbnt.fitnesslog.data.mapper

import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetValues
import com.efenlbnt.fitnesslog.data.local.relation.WorkoutExerciseWithDetails
import com.efenlbnt.fitnesslog.data.local.relation.WorkoutWithExercises
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet

/** Room's @Relation does not guarantee order, so exercises and sets are sorted by position here. */
fun WorkoutWithExercises.toDomain(): Workout = Workout(
    id = workout.id,
    startedAt = workout.startedAt,
    finishedAt = workout.finishedAt,
    note = workout.note,
    name = workout.name,
    exercises = exercises.map { it.toDomain() }.sortedBy { it.order },
)

fun WorkoutExerciseWithDetails.toDomain(): WorkoutExercise = WorkoutExercise(
    id = workoutExercise.id,
    exercise = exercise.toDomain(),
    order = workoutExercise.order,
    targetReps = workoutExercise.targetReps,
    restSec = workoutExercise.restSec,
    sets = sets.map { it.toDomain() }.sortedBy { it.order },
)

fun WorkoutSetEntity.toDomain(): WorkoutSet = WorkoutSet(
    id = id,
    order = order,
    weightKg = weightKg,
    reps = reps,
    durationSec = durationSec,
    rpe = rpe,
    completed = completed,
)

fun WorkoutSet.toEntity(workoutExerciseId: Long): WorkoutSetEntity = WorkoutSetEntity(
    id = id,
    workoutExerciseId = workoutExerciseId,
    order = order,
    weightKg = weightKg,
    reps = reps,
    durationSec = durationSec,
    rpe = rpe,
    completed = completed,
)

fun WorkoutSet.toValues(): WorkoutSetValues = WorkoutSetValues(
    id = id,
    weightKg = weightKg,
    reps = reps,
    durationSec = durationSec,
    rpe = rpe,
    completed = completed,
)
