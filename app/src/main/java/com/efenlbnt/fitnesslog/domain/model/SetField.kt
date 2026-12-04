package com.efenlbnt.fitnesslog.domain.model

/** A value of a set that the exercise type requires. */
enum class SetField {
    WEIGHT,
    REPS,
    DURATION,
}

/**
 * The fields [type] requires that are empty in this set: [ExerciseType.WEIGHT_REPS] weight + reps,
 * [ExerciseType.BODYWEIGHT_REPS] reps (weight is optional added weight), [ExerciseType.DURATION] duration.
 */
fun WorkoutSet.missingFields(type: ExerciseType): Set<SetField> = buildSet {
    when (type) {
        ExerciseType.WEIGHT_REPS -> {
            if (weightKg == null) add(SetField.WEIGHT)
            if (reps == null) add(SetField.REPS)
        }

        ExerciseType.BODYWEIGHT_REPS -> if (reps == null) add(SetField.REPS)

        ExerciseType.DURATION -> if (durationSec == null) add(SetField.DURATION)
    }
}
