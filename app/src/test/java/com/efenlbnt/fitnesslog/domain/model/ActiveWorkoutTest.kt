package com.efenlbnt.fitnesslog.domain.model

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActiveWorkoutTest {

    private val bench = Exercise(
        id = 1,
        name = "Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )

    private fun activeWorkout(
        sets: List<WorkoutSet>,
        previous: List<WorkoutSet>?,
    ): Pair<ActiveWorkout, WorkoutExercise> {
        val workoutExercise = WorkoutExercise(id = 10, exercise = bench, order = 0, sets = sets)
        val workout = Workout(id = 1, startedAt = Instant.EPOCH, exercises = listOf(workoutExercise))
        val previousSets = previous?.let { mapOf(bench.id to it) }.orEmpty()
        return ActiveWorkout(workout, previousSets) to workoutExercise
    }

    @Test
    fun hintFor_prefersPreviousWorkoutSetAtSameIndex() {
        val previous = listOf(
            WorkoutSet(id = 1, order = 0, weightKg = 60.0, reps = 8, completed = true),
            WorkoutSet(id = 2, order = 1, weightKg = 62.5, reps = 6, completed = true),
        )
        val (active, exercise) = activeWorkout(
            sets = listOf(WorkoutSet(id = 3, order = 0, weightKg = 70.0, reps = 5), WorkoutSet(id = 4, order = 1)),
            previous = previous,
        )

        assertEquals(previous[0], active.hintFor(exercise, 0))
        assertEquals(previous[1], active.hintFor(exercise, 1))
    }

    @Test
    fun hintFor_withoutPreviousSet_usesEnteredValuesOfSetAbove_evenIfNotCompleted() {
        val above = WorkoutSet(id = 2, order = 1, weightKg = 70.0, reps = 5)
        val (active, exercise) = activeWorkout(
            sets = listOf(WorkoutSet(id = 1, order = 0), above, WorkoutSet(id = 3, order = 2)),
            previous = listOf(WorkoutSet(id = 9, order = 0, weightKg = 60.0, reps = 8, completed = true)),
        )

        assertEquals(above, active.hintFor(exercise, 2))
    }

    @Test
    fun hintFor_firstSetWithoutHistory_isNull() {
        val (active, exercise) = activeWorkout(sets = listOf(WorkoutSet(id = 1, order = 0)), previous = null)

        assertNull(active.hintFor(exercise, 0))
        assertNull(active.previousSet(bench.id, 0))
    }
}
