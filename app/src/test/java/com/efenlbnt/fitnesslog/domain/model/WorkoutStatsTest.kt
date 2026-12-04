package com.efenlbnt.fitnesslog.domain.model

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutStatsTest {

    private val exercise = Exercise(
        id = 1,
        name = "Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )

    @Test
    fun setVolume_isWeightTimesReps_onlyForCompletedSetsWithBothValues() {
        assertEquals(480.0, WorkoutSet(order = 0, weightKg = 60.0, reps = 8, completed = true).volumeKg, 0.0)
        assertEquals(0.0, WorkoutSet(order = 0, weightKg = 60.0, reps = 8, completed = false).volumeKg, 0.0)
        // Bodyweight set without added weight.
        assertEquals(0.0, WorkoutSet(order = 0, reps = 12, completed = true).volumeKg, 0.0)
        // Duration set.
        assertEquals(0.0, WorkoutSet(order = 0, durationSec = 60, completed = true).volumeKg, 0.0)
    }

    @Test
    fun workoutVolume_sumsSetVolumesOverAllExercises() {
        val workout = Workout(
            startedAt = Instant.EPOCH,
            exercises = listOf(
                WorkoutExercise(
                    exercise = exercise,
                    order = 0,
                    sets = listOf(
                        WorkoutSet(order = 0, weightKg = 60.0, reps = 10, completed = true),
                        WorkoutSet(order = 1, weightKg = 62.5, reps = 8, completed = true),
                        WorkoutSet(order = 2, weightKg = 100.0, reps = 1),
                    ),
                ),
                WorkoutExercise(
                    exercise = exercise.copy(id = 2, type = ExerciseType.BODYWEIGHT_REPS),
                    order = 1,
                    sets = listOf(WorkoutSet(order = 0, weightKg = 10.0, reps = 5, completed = true)),
                ),
            ),
        )

        assertEquals(1_100.0, workout.exercises[0].volumeKg, 0.0)
        assertEquals(1_150.0, workout.volumeKg, 0.0)
    }

    @Test
    fun setVolume_isZeroWhenRepsOrWeightIsMissing() {
        assertEquals(0.0, WorkoutSet(order = 0, weightKg = 60.0, completed = true).volumeKg, 0.0)
        assertEquals(0.0, WorkoutSet(order = 0, reps = 8, completed = true).volumeKg, 0.0)
        // A duration set with a stray weight still has no reps.
        assertEquals(0.0, WorkoutSet(order = 0, weightKg = 20.0, durationSec = 60, completed = true).volumeKg, 0.0)
    }

    @Test
    fun exerciseVolume_countsDecimalWeights_andSkipsIncompleteSets() {
        val workoutExercise = WorkoutExercise(
            exercise = exercise,
            order = 0,
            sets = listOf(
                WorkoutSet(order = 0, weightKg = 42.5, reps = 7, completed = true),
                WorkoutSet(order = 1, weightKg = 17.25, reps = 4, completed = true),
                WorkoutSet(order = 2, weightKg = 1.1, reps = 3, completed = true),
                WorkoutSet(order = 3, weightKg = 50.0, reps = 5, completed = false),
            ),
        )

        // 297.5 + 69 + 3.3
        assertEquals(369.8, workoutExercise.volumeKg, 1e-9)
    }

    @Test
    fun workoutVolume_ofBodyweightAndDurationOnlyExercises_isTheAddedWeightOnly() {
        val workout = Workout(
            startedAt = Instant.EPOCH,
            exercises = listOf(
                WorkoutExercise(
                    exercise = exercise.copy(id = 2, type = ExerciseType.BODYWEIGHT_REPS),
                    order = 0,
                    sets = listOf(
                        WorkoutSet(order = 0, reps = 12, completed = true),
                        WorkoutSet(order = 1, weightKg = 7.5, reps = 6, completed = true),
                    ),
                ),
                WorkoutExercise(
                    exercise = exercise.copy(id = 3, type = ExerciseType.DURATION),
                    order = 1,
                    sets = listOf(WorkoutSet(order = 0, durationSec = 90, completed = true)),
                ),
            ),
        )

        assertEquals(45.0, workout.volumeKg, 0.0)
        assertEquals(0.0, workout.exercises[1].volumeKg, 0.0)
        assertEquals(0.0, Workout(startedAt = Instant.EPOCH).volumeKg, 0.0)
    }

    @Test
    fun duration_isFinishedMinusStarted_orNullWhileInProgress() {
        val started = Instant.ofEpochSecond(1_000)

        assertEquals(
            Duration.ofMinutes(45),
            Workout(startedAt = started, finishedAt = started.plus(Duration.ofMinutes(45))).duration,
        )
        assertNull(Workout(startedAt = started).duration)
    }
}
