package com.efenlbnt.fitnesslog.domain.model

import java.time.Duration

/**
 * Weight × reps in kg if the set is completed and both values are filled, otherwise 0. For
 * [ExerciseType.BODYWEIGHT_REPS] only the added weight counts; [ExerciseType.DURATION] sets have no reps and count 0.
 */
val WorkoutSet.volumeKg: Double
    get() = if (completed && weightKg != null && reps != null) weightKg * reps else 0.0

/** Sum of the [WorkoutSet.volumeKg] of its sets. */
val WorkoutExercise.volumeKg: Double
    get() = sets.sumOf { it.volumeKg }

/** Sum of the [WorkoutExercise.volumeKg] of its exercises. */
val Workout.volumeKg: Double
    get() = exercises.sumOf { it.volumeKg }

/** Time from [Workout.startedAt] to [Workout.finishedAt]; `null` while the workout is in progress. */
val Workout.duration: Duration?
    get() = finishedAt?.let { Duration.between(startedAt, it) }
