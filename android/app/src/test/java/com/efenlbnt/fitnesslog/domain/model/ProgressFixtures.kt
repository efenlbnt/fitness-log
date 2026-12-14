package com.efenlbnt.fitnesslog.domain.model

import com.efenlbnt.fitnesslog.domain.usecase.bench
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/*
 * Builders shared by the progress tests (records, e1RM, streak, weekly volume).
 */

/** A second [ExerciseType.WEIGHT_REPS] exercise. */
internal val squat = bench.copy(id = 4, name = "Squat")

/** A set, completed unless [completed] says otherwise. */
internal fun workoutSet(weightKg: Double?, reps: Int?, completed: Boolean = true) =
    WorkoutSet(order = 0, weightKg = weightKg, reps = reps, completed = completed)

internal fun performed(exercise: Exercise, vararg sets: WorkoutSet) =
    WorkoutExercise(exercise = exercise, order = 0, sets = sets.toList())

/** A finished, one hour long workout with [exercises] in the given order. */
internal fun finishedWorkout(id: Long, startedAt: Instant, vararg exercises: WorkoutExercise) = Workout(
    id = id,
    startedAt = startedAt,
    finishedAt = startedAt.plus(Duration.ofHours(1)),
    exercises = exercises.mapIndexed { index, exercise -> exercise.copy(order = index) },
)

/** [hour]:00 UTC on [date] (e.g. "2026-11-30"). */
internal fun at(date: String, hour: Int = 18): Instant =
    LocalDate.parse(date).atTime(hour, 0).toInstant(ZoneOffset.UTC)
