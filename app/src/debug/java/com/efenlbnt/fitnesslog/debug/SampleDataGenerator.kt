package com.efenlbnt.fitnesslog.debug

import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.model.weekStart
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import com.efenlbnt.fitnesslog.domain.usecase.DiscardWorkoutUseCase
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.flow.first

/** What [SampleDataGenerator.generate] wrote. */
data class SampleDataSummary(val workouts: Int, val routines: Int)

/**
 * Debug builds only: fills the app with ~12 weeks of realistic sample data (for screenshots and manual testing),
 * written through the domain repositories. The data is the same on every run relative to today (fixed seed).
 */
class SampleDataGenerator @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
    private val discardWorkout: DiscardWorkoutUseCase,
    private val clock: Clock,
) {

    /**
     * Deletes all workouts and routines. The in-progress workout is discarded like from the workout screen, so the
     * rest timer (and its alarm) stops too. The exercise library is not changed.
     */
    suspend fun clear() {
        workoutRepository.observeFinishedWorkouts().first().forEach { workoutRepository.deleteWorkout(it.id) }
        var active = workoutRepository.observeActiveWorkout().first()
        while (active != null) {
            discardWorkout(active.id)
            active = workoutRepository.observeActiveWorkout().first()
        }
        routineRepository.observeRoutines().first().forEach { routineRepository.deleteRoutine(it.id) }
    }

    /**
     * [clear]s, then writes the Push / Pull / Legs routines and finished workouts on past days of the last 12
     * weeks (see [DAYS_PER_WEEK]), rotating through the routines. Built-in exercises are looked up by their English
     * name; missing ones are skipped. Today gets no workout, and the last [NO_DIP_DAYS] days get no lighter day (so
     * the charts end on an upward trend).
     */
    suspend fun generate(zone: ZoneId, weekFields: WeekFields): SampleDataSummary {
        clear()
        val builtIn = exerciseRepository.observeExercises().first().filterNot { it.isCustom }.associateBy { it.name }
        val routines = PROGRAM.map { routine ->
            val exercises = routine.exercises.mapNotNull { plan -> builtIn[plan.name]?.let { plan to it } }
            ResolvedRoutine(routine.name, exercises)
        }
        routines.forEach { (name, exercises) -> routineRepository.saveRoutine(routine(name, exercises)) }

        val random = Random(SEED)
        val today = clock.instant().atZone(zone).toLocalDate()
        val dates = workoutDates(today, weekFields, random)
        val spanDays = ChronoUnit.DAYS.between(dates.first(), today).toDouble()
        dates.forEachIndexed { index, date ->
            val progress = ChronoUnit.DAYS.between(dates.first(), date) / spanDays
            val allowDip = ChronoUnit.DAYS.between(date, today) > NO_DIP_DAYS
            val startedAt = date.atTime(startTime(random)).atZone(zone).toInstant()
            writeWorkout(routines[index % routines.size], startedAt, progress, allowDip, random)
        }
        return SampleDataSummary(workouts = dates.size, routines = routines.size)
    }

    private suspend fun writeWorkout(
        routine: ResolvedRoutine,
        startedAt: Instant,
        progress: Double,
        allowDip: Boolean,
        random: Random,
    ) {
        val (name, exercises) = routine
        val id = workoutRepository.createWorkout(startedAt, name)
        val minutes = random.nextLong(MIN_DURATION_MINUTES, MAX_DURATION_MINUTES + 1)
        workoutRepository.finishWorkout(id, startedAt.plus(Duration.ofMinutes(minutes)))
        workoutRepository.updateFinishedWorkout(
            Workout(
                id = id,
                startedAt = startedAt,
                name = name,
                exercises = exercises.mapIndexed { order, (plan, exercise) ->
                    WorkoutExercise(
                        exercise = exercise,
                        order = order,
                        sets = sets(plan, exercise.type, progress, allowDip, random),
                        targetReps = plan.targetReps,
                        restSec = plan.restSec,
                    )
                },
            ),
        )
    }
}

/**
 * An exercise of a sample routine. [start] and [end] are the values at the first and the last workout: kilograms for
 * [ExerciseType.WEIGHT_REPS] (done for [targetReps]), reps for [ExerciseType.BODYWEIGHT_REPS], seconds for
 * [ExerciseType.DURATION].
 */
private data class ExercisePlan(
    val name: String,
    val sets: Int,
    val targetReps: Int?,
    val restSec: Int,
    val start: Double,
    val end: Double,
)

private data class RoutinePlan(val name: String, val exercises: List<ExercisePlan>)

/** A [RoutinePlan] with the plan's exercises that exist in the library. */
private data class ResolvedRoutine(val name: String, val exercises: List<Pair<ExercisePlan, Exercise>>)

private val PROGRAM = listOf(
    RoutinePlan(
        "Push",
        listOf(
            ExercisePlan("Bench Press", sets = 4, targetReps = 8, restSec = 120, start = 60.0, end = 80.0),
            ExercisePlan("Overhead Press", sets = 3, targetReps = 8, restSec = 120, start = 35.0, end = 47.5),
            ExercisePlan("Dips", sets = 3, targetReps = 10, restSec = 90, start = 8.0, end = 12.0),
            ExercisePlan("Triceps Pushdown", sets = 3, targetReps = 12, restSec = 60, start = 20.0, end = 30.0),
        ),
    ),
    RoutinePlan(
        "Pull",
        listOf(
            ExercisePlan("Deadlift", sets = 3, targetReps = 5, restSec = 180, start = 100.0, end = 140.0),
            ExercisePlan("Barbell Row", sets = 4, targetReps = 8, restSec = 120, start = 50.0, end = 70.0),
            ExercisePlan("Pull-Up", sets = 3, targetReps = 8, restSec = 90, start = 5.0, end = 10.0),
            ExercisePlan("Barbell Curl", sets = 3, targetReps = 10, restSec = 60, start = 25.0, end = 35.0),
        ),
    ),
    RoutinePlan(
        "Legs",
        listOf(
            ExercisePlan("Squat", sets = 4, targetReps = 6, restSec = 180, start = 80.0, end = 115.0),
            ExercisePlan("Romanian Deadlift", sets = 3, targetReps = 8, restSec = 120, start = 70.0, end = 95.0),
            ExercisePlan("Leg Press", sets = 3, targetReps = 10, restSec = 90, start = 120.0, end = 180.0),
            ExercisePlan("Plank", sets = 3, targetReps = null, restSec = 60, start = 45.0, end = 90.0),
        ),
    ),
)

/**
 * Distinct workout days in each of the last 12 weeks, oldest first, the current week last: 2–3 days with one week
 * off (so the weekly streak breaks there), then 4–5 days (a streak of 5 full weeks, 6 once the current week has
 * 4 days before today).
 */
private val DAYS_PER_WEEK = listOf(2, 3, 2, 0, 3, 3, 4, 5, 4, 5, 4, 5)

private const val SEED = 7L
private const val DAYS_IN_WEEK = 7L
private val START_TIMES = listOf(LocalTime.of(7, 0), LocalTime.of(18, 0))
private const val START_JITTER_STEPS = 18L
private const val MINUTE_STEP = 5L
private const val MIN_DURATION_MINUTES = 45L
private const val MAX_DURATION_MINUTES = 80L

/** Chance that a workout is a lighter day (an off day or a deload), so the e1RM chart is not a straight line. */
private const val DIP_CHANCE = 0.15
private const val DIP_FACTOR = 0.9

/** Workouts this many days before today or later are never lighter days. */
private const val NO_DIP_DAYS = 7L

/** The last set of an exercise falls short by up to this many reps (or 5 s steps for timed holds). */
private const val MAX_LAST_SET_SHORTFALL = 2
private const val WEIGHT_STEP_KG = 2.5
private const val DURATION_STEP_SEC = 5

private fun routine(name: String, exercises: List<Pair<ExercisePlan, Exercise>>) = Routine(
    name = name,
    exercises = exercises.mapIndexed { order, (plan, exercise) ->
        RoutineExercise(
            exercise = exercise,
            order = order,
            targetSets = plan.sets,
            targetReps = plan.targetReps,
            restSec = plan.restSec,
        )
    },
)

/** Days before [today] picked at random within each week of [DAYS_PER_WEEK], oldest first. */
private fun workoutDates(today: LocalDate, weekFields: WeekFields, random: Random): List<LocalDate> {
    val currentWeek = weekStart(today, weekFields)
    return DAYS_PER_WEEK.flatMapIndexed { index, days ->
        val start = currentWeek.minusWeeks((DAYS_PER_WEEK.lastIndex - index).toLong())
        (0 until DAYS_IN_WEEK).shuffled(random).take(days).sorted().map { start.plusDays(it) }
    }.filter { it < today }
}

/** Morning (07:00–08:30) or evening (18:00–19:30) in 5-minute steps. */
private fun startTime(random: Random): LocalTime =
    START_TIMES.random(random).plusMinutes(random.nextLong(START_JITTER_STEPS + 1) * MINUTE_STEP)

/**
 * Completed sets at [progress] (0 = first workout, 1 = today) between the plan's start and end values, sometimes
 * lighter (see [DIP_CHANCE]) if [allowDip].
 */
private fun sets(
    plan: ExercisePlan,
    type: ExerciseType,
    progress: Double,
    allowDip: Boolean,
    random: Random,
): List<WorkoutSet> {
    val dip = if (random.nextDouble() < DIP_CHANCE && allowDip) DIP_FACTOR else 1.0
    val value = (plan.start + (plan.end - plan.start) * progress) * dip
    return List(plan.sets) { order ->
        val shortfall = if (order == plan.sets - 1) random.nextInt(MAX_LAST_SET_SHORTFALL + 1) else 0
        when (type) {
            ExerciseType.WEIGHT_REPS -> WorkoutSet(
                order = order,
                weightKg = (value / WEIGHT_STEP_KG).roundToInt() * WEIGHT_STEP_KG,
                reps = requireNotNull(plan.targetReps) - shortfall,
                completed = true,
            )

            ExerciseType.BODYWEIGHT_REPS -> WorkoutSet(
                order = order,
                reps = value.roundToInt() - shortfall,
                completed = true,
            )

            ExerciseType.DURATION -> WorkoutSet(
                order = order,
                durationSec = ((value / DURATION_STEP_SEC).roundToInt() - shortfall) * DURATION_STEP_SEC,
                completed = true,
            )
        }
    }
}
