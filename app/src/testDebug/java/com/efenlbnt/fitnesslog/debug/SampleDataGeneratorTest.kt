package com.efenlbnt.fitnesslog.debug

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.count
import com.efenlbnt.fitnesslog.data.local.seed.ExerciseSeedCallback
import com.efenlbnt.fitnesslog.data.repository.ExerciseRepositoryImpl
import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.data.repository.RoutineRepositoryImpl
import com.efenlbnt.fitnesslog.data.repository.WorkoutRepositoryImpl
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.usecase.DiscardWorkoutUseCase
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Runs the generator against a seeded in-memory database through the real repositories. */
@RunWith(RobolectricTestRunner::class)
class SampleDataGeneratorTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var workoutRepository: WorkoutRepositoryImpl
    private lateinit var generator: SampleDataGenerator
    private val clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val restTimer = RestTimerImpl(clock)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FitnessLogDatabase::class.java)
            .addCallback(ExerciseSeedCallback(context))
            .allowMainThreadQueries()
            .build()
        workoutRepository =
            WorkoutRepositoryImpl(db, db.workoutDao(), db.workoutSetDao(), db.healthSyncQueueDao(), clock)
        generator = SampleDataGenerator(
            workoutRepository = workoutRepository,
            routineRepository = RoutineRepositoryImpl(db.routineDao()),
            exerciseRepository = ExerciseRepositoryImpl(db.exerciseDao()),
            discardWorkout = DiscardWorkoutUseCase(workoutRepository, restTimer),
            clock = clock,
        )
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun generate_writesRoutinesAndFinishedWorkoutsWithCompletedSets() = runTest {
        val summary = generator.generate(ZONE, WEEK_FIELDS)

        assertEquals(SampleDataSummary(workouts = 40, routines = 3), summary)
        assertEquals(40, db.count("workout"))
        assertEquals(0, db.count("workout", "finished_at IS NULL"))
        assertNull(workoutRepository.observeActiveWorkout().first())
        assertEquals(160, db.count("workout_exercise"))
        assertEquals(520, db.count("workout_set"))
        assertEquals(0, db.count("workout_set", "completed = 0"))
        assertEquals(3, db.count("routine"))
        assertEquals(12, db.count("routine_exercise"))
        val today = NOW.atZone(ZONE).toLocalDate()
        val workouts = workoutRepository.observeFinishedWorkouts().first()
        assertTrue(workouts.all { it.startedAt.atZone(ZONE).toLocalDate() < today })
    }

    @Test
    fun generate_twice_replacesDataWithTheSameWorkouts() = runTest {
        generator.generate(ZONE, WEEK_FIELDS)
        val first = workoutRepository.observeFinishedWorkouts().first().map { it.withoutIds() }

        generator.generate(ZONE, WEEK_FIELDS)
        val second = workoutRepository.observeFinishedWorkouts().first().map { it.withoutIds() }

        assertEquals(first, second)
        assertEquals(3, db.count("routine"))
    }

    @Test
    fun generate_lastWorkoutOfEachWeightedExercise_hasItsHighestWeight() = runTest {
        generator.generate(ZONE, WEEK_FIELDS)

        // Newest first; no lighter days in the last week, so every chart ends at its top.
        val setsByExercise = workoutRepository.observeFinishedWorkouts().first()
            .flatMap { it.exercises }
            .filter { it.exercise.type == ExerciseType.WEIGHT_REPS }
            .groupBy({ it.exercise.name }, { exercise -> exercise.sets.maxOf { it.weightKg ?: 0.0 } })
        setsByExercise.forEach { (name, weightsNewestFirst) ->
            assertEquals(name, weightsNewestFirst.max(), weightsNewestFirst.first(), 0.0)
        }
    }

    @Test
    fun clear_deletesWorkoutsAndRoutinesButKeepsTheExerciseLibrary_andStopsTheRestTimer() = runTest {
        val exercises = db.count("exercise")
        generator.generate(ZONE, WEEK_FIELDS)
        workoutRepository.createWorkout(NOW)
        restTimer.start(90)

        generator.clear()

        assertEquals(0, db.count("workout"))
        assertEquals(0, db.count("workout_exercise"))
        assertEquals(0, db.count("workout_set"))
        assertEquals(0, db.count("routine"))
        assertEquals(0, db.count("routine_exercise"))
        assertEquals(exercises, db.count("exercise"))
        assertTrue(exercises > 0)
        assertNull(restTimer.state.value)
    }

    private fun Workout.withoutIds() = copy(
        id = 0,
        exercises = exercises.map { exercise -> exercise.copy(id = 0, sets = exercise.sets.map { it.copy(id = 0) }) },
    )

    private companion object {
        val NOW: Instant = Instant.parse("2026-12-04T19:00:00Z")
        val ZONE: ZoneId = ZoneId.of("Europe/Istanbul")
        val WEEK_FIELDS: WeekFields = WeekFields.of(Locale.US)
    }
}
