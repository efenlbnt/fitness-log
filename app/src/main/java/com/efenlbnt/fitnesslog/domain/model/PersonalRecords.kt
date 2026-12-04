package com.efenlbnt.fitnesslog.domain.model

import java.time.Instant

/*
 * Personal records and estimated one-rep max (e1RM).
 *
 * Only [ExerciseType.WEIGHT_REPS] exercises have records and an e1RM, and only their "scoring" sets count: completed
 * sets with both weight and reps filled (the same sets that count towards volume). Exercises are matched by
 * [Exercise.id]; if an exercise occurs more than once in a workout, its occurrences count together.
 */

/** Divisor of the Epley formula `w × (1 + r / 30)`. */
private const val EPLEY_REPS_DIVISOR = 30.0

/**
 * Values closer than this count as equal when comparing records. Floating point can compute mathematically equal
 * values differently in the last digit (e.g. e1RM of 70 × 10 is 93.33333333333333 but of 80 × 5 93.33333333333334).
 * Weights have at most 2 decimals, so real differences are far larger.
 */
internal const val RECORD_EPSILON_KG = 1e-6

/** `true` if this value is greater than [other] by more than [RECORD_EPSILON_KG]: the strict "breaks a record" test. */
internal fun Double.beats(other: Double): Boolean = this - other > RECORD_EPSILON_KG

/**
 * Estimated one-rep max in kg by the Epley formula `weightKg × (1 + reps / 30)`. A single rep is a real 1RM, so for
 * `reps == 1` it is [weightKg] itself (Epley would give 3% more).
 */
fun estimatedOneRepMaxKg(weightKg: Double, reps: Int): Double =
    if (reps == 1) weightKg else weightKg * (1 + reps / EPLEY_REPS_DIVISOR)

/** The kinds of personal record kept per [ExerciseType.WEIGHT_REPS] exercise. */
enum class RecordType {
    /** Highest weight of a single set. */
    HEAVIEST_WEIGHT,

    /** Highest [estimatedOneRepMaxKg] of a single set. */
    ESTIMATED_ONE_REP_MAX,

    /** Highest volume (Σ weight × reps) of the exercise within one workout. */
    WORKOUT_VOLUME,
}

/**
 * A record value and where it was set.
 *
 * @property valueKg The record in kg.
 * @property workoutId The workout that first reached this value (a later tie does not take it over).
 * @property achievedAt [Workout.startedAt] of that workout.
 */
data class RecordValue(
    val valueKg: Double,
    val workoutId: Long,
    val achievedAt: Instant,
)

/** All-time records of one [ExerciseType.WEIGHT_REPS] exercise, see [RecordType]. */
data class PersonalRecords(
    val heaviestWeight: RecordValue,
    val estimatedOneRepMax: RecordValue,
    val workoutVolume: RecordValue,
)

/**
 * A record broken by a workout.
 *
 * @property valueKg The new record in kg.
 * @property previousKg The record before this workout in kg; always less than [valueKg] (by more than
 * [RECORD_EPSILON_KG]).
 */
data class NewRecord(
    val exercise: Exercise,
    val type: RecordType,
    val valueKg: Double,
    val previousKg: Double,
)

/**
 * Records of every [ExerciseType.WEIGHT_REPS] exercise with at least one scoring set in [workouts] (finished
 * workouts), keyed by [Exercise.id]. Workouts are processed by [Workout.startedAt] (then id), and a record only moves
 * to a later workout if it is strictly greater ([beats]), so ties keep the earlier workout.
 */
fun personalRecords(workouts: List<Workout>): Map<Long, PersonalRecords> {
    val records = mutableMapOf<Long, PersonalRecords>()
    workouts.sortedWith(compareBy<Workout> { it.startedAt }.thenBy { it.id }).forEach { workout ->
        workout.weightRepsBests().forEach { (exerciseId, best) ->
            val heaviest = RecordValue(best.heaviestKg, workout.id, workout.startedAt)
            val oneRepMax = RecordValue(best.oneRepMaxKg, workout.id, workout.startedAt)
            val volume = RecordValue(best.volumeKg, workout.id, workout.startedAt)
            val current = records[exerciseId]
            records[exerciseId] = if (current == null) {
                PersonalRecords(heaviest, oneRepMax, volume)
            } else {
                PersonalRecords(
                    heaviestWeight = higher(current.heaviestWeight, heaviest),
                    estimatedOneRepMax = higher(current.estimatedOneRepMax, oneRepMax),
                    workoutVolume = higher(current.workoutVolume, volume),
                )
            }
        }
    }
    return records
}

/**
 * The records [workout] breaks compared to the [finishedWorkouts] that started before it ([Workout.startedAt]
 * strictly earlier; the workout itself is ignored if it is in the list).
 *
 * A record is broken only if the workout's best is strictly greater ([beats]) than the earlier record; doing an
 * exercise for the first time breaks nothing. All three [RecordType]s are reported, ordered by the exercise's first
 * position in the workout and then by [RecordType] order; empty if nothing was broken.
 */
fun newRecords(workout: Workout, finishedWorkouts: List<Workout>): List<NewRecord> {
    val before = personalRecords(finishedWorkouts.filter { it.startedAt < workout.startedAt })
    return workout.weightRepsBests().flatMap { (exerciseId, best) ->
        val previous = before[exerciseId] ?: return@flatMap emptyList()
        listOf(
            NewRecord(best.exercise, RecordType.HEAVIEST_WEIGHT, best.heaviestKg, previous.heaviestWeight.valueKg),
            NewRecord(
                best.exercise,
                RecordType.ESTIMATED_ONE_REP_MAX,
                best.oneRepMaxKg,
                previous.estimatedOneRepMax.valueKg,
            ),
            NewRecord(best.exercise, RecordType.WORKOUT_VOLUME, best.volumeKg, previous.workoutVolume.valueKg),
        ).filter { it.valueKg.beats(it.previousKg) }
    }
}

/**
 * The [ExerciseType.WEIGHT_REPS] exercises with at least one scoring set in [workouts], each once, most recently
 * performed first. These are the exercises that have records and an e1RM history.
 */
fun exercisesWithOneRepMax(workouts: List<Workout>): List<Exercise> =
    workouts.sortedWith(compareByDescending<Workout> { it.startedAt }.thenByDescending { it.id })
        .flatMap { workout -> workout.weightRepsBests().values.map { it.exercise } }
        .distinctBy { it.id }

/** Best values of one exercise within one workout. */
internal data class ExerciseBest(
    val exercise: Exercise,
    val heaviestKg: Double,
    val oneRepMaxKg: Double,
    val volumeKg: Double,
)

/**
 * Exercise id → best values for each [ExerciseType.WEIGHT_REPS] exercise of this workout with at least one scoring
 * set, in the order of first occurrence.
 */
internal fun Workout.weightRepsBests(): Map<Long, ExerciseBest> =
    exercises.filter { it.exercise.type == ExerciseType.WEIGHT_REPS }
        .groupBy { it.exercise.id }
        .mapNotNull { (exerciseId, occurrences) ->
            val sets = occurrences.flatMap { it.sets }.mapNotNull { it.weightAndReps() }
            if (sets.isEmpty()) return@mapNotNull null
            exerciseId to ExerciseBest(
                exercise = occurrences.first().exercise,
                heaviestKg = sets.maxOf { (weightKg, _) -> weightKg },
                oneRepMaxKg = sets.maxOf { (weightKg, reps) -> estimatedOneRepMaxKg(weightKg, reps) },
                volumeKg = sets.sumOf { (weightKg, reps) -> weightKg * reps },
            )
        }
        .toMap()

/** Weight and reps of a scoring set (completed, both filled), otherwise `null`. */
private fun WorkoutSet.weightAndReps(): Pair<Double, Int>? =
    if (completed && weightKg != null && reps != null) weightKg to reps else null

/** The greater record; on a tie (see [beats]) the [current] (earlier) one. */
private fun higher(current: RecordValue, candidate: RecordValue): RecordValue =
    if (candidate.valueKg.beats(current.valueKg)) candidate else current
