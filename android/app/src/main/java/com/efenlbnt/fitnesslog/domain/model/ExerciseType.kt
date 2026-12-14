package com.efenlbnt.fitnesslog.domain.model

/** Determines which [WorkoutSet] fields are meaningful for an exercise. */
enum class ExerciseType {
    /** Weight and reps, e.g. bench press. Uses [WorkoutSet.weightKg] and [WorkoutSet.reps]. */
    WEIGHT_REPS,

    /** Reps with optional added weight, e.g. pull-up. Uses [WorkoutSet.reps] and optionally [WorkoutSet.weightKg]. */
    BODYWEIGHT_REPS,

    /** Timed hold, e.g. plank. Uses [WorkoutSet.durationSec]. */
    DURATION,
}
