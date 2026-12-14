package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FinishWorkoutUseCaseTest {

    private val now = Instant.ofEpochSecond(5_000)
    private val clock = MutableClock(now)
    private val restTimer = RestTimerImpl(clock).apply { start(90) }

    private fun workoutOf(vararg exercises: WorkoutExercise) =
        Workout(id = 1, startedAt = Instant.ofEpochSecond(1_000), exercises = exercises.toList())

    @Test
    fun withoutCompletedSets_returnsNoCompletedSets_andChangesNothing() = runTest {
        val notCompleted = WorkoutSet(id = 1, order = 0, weightKg = 60.0, reps = 8)
        val workout = workoutOf(
            WorkoutExercise(id = 1, exercise = bench, order = 0, sets = listOf(notCompleted)),
            WorkoutExercise(id = 2, exercise = plank, order = 1, sets = listOf(WorkoutSet(id = 2, order = 0))),
        )
        val repository = FakeWorkoutRepository(workouts = listOf(workout))

        val result = FinishWorkoutUseCase(repository, restTimer, clock)(workout.id)

        assertEquals(FinishWorkoutResult.NO_COMPLETED_SETS, result)
        assertEquals(workout, repository.observeWorkout(workout.id).first())
        assertNotNull(restTimer.state.value)
    }

    @Test
    fun keepsOnlyCompletedSets_dropsExercisesLeftEmpty_finishesNow_andStopsTimer() = runTest {
        val done = WorkoutSet(id = 1, order = 0, weightKg = 60.0, reps = 8, completed = true)
        val benchExercise = WorkoutExercise(
            id = 1,
            exercise = bench,
            order = 0,
            sets = listOf(done, WorkoutSet(id = 2, order = 1, weightKg = 60.0, reps = 8)),
        )
        val pullUpNotCompleted = WorkoutSet(id = 3, order = 0, reps = 10)
        val workout = workoutOf(
            benchExercise,
            WorkoutExercise(id = 2, exercise = pullUp, order = 1, sets = listOf(pullUpNotCompleted)),
            WorkoutExercise(id = 3, exercise = plank, order = 2),
        )
        val repository = FakeWorkoutRepository(workouts = listOf(workout))

        val result = FinishWorkoutUseCase(repository, restTimer, clock)(workout.id)

        assertEquals(FinishWorkoutResult.FINISHED, result)
        assertEquals(
            workout.copy(finishedAt = now, exercises = listOf(benchExercise.copy(sets = listOf(done)))),
            repository.observeWorkout(workout.id).first(),
        )
        assertNull(restTimer.state.value)
    }

    @Test
    fun unknownWorkout_isNoOp_andReturnsNotFound() = runTest {
        val workout = workoutOf()
        val repository = FakeWorkoutRepository(workouts = listOf(workout))

        val result = FinishWorkoutUseCase(repository, restTimer, clock)(workoutId = 42)

        assertEquals(FinishWorkoutResult.NOT_FOUND, result)
        assertEquals(listOf(workout), listOfNotNull(repository.observeActiveWorkout().first()))
        assertNotNull(restTimer.state.value)
    }
}
