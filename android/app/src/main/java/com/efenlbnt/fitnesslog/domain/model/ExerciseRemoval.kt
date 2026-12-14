package com.efenlbnt.fitnesslog.domain.model

/** Outcome of removing an exercise from the library. */
enum class ExerciseRemoval {
    /** The exercise was not used anywhere and was deleted permanently. */
    DELETED,

    /** The exercise is used in a workout or routine, so it was hidden from the library but kept for history. */
    ARCHIVED,
}
