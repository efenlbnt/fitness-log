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
import org.junit.Assert.assertNull
import org.junit.Test

class DiscardWorkoutUseCaseTest {

    @Test
    fun deletesWorkout_keepsHistory_andStopsTimer() = runTest {
        val finished = Workout(id = 1, startedAt = Instant.ofEpochSecond(100), finishedAt = Instant.ofEpochSecond(200))
        val completedSet = WorkoutSet(id = 1, order = 0, completed = true)
        val active = Workout(
            id = 2,
            startedAt = Instant.ofEpochSecond(1_000),
            exercises = listOf(WorkoutExercise(id = 1, exercise = bench, order = 0, sets = listOf(completedSet))),
        )
        val repository = FakeWorkoutRepository(workouts = listOf(finished, active))
        val restTimer = RestTimerImpl(MutableClock()).apply { start(90) }

        DiscardWorkoutUseCase(repository, restTimer)(active.id)

        assertNull(repository.observeWorkout(active.id).first())
        assertNull(repository.observeActiveWorkout().first())
        assertEquals(listOf(finished), repository.observeFinishedWorkouts().first())
        assertNull(restTimer.state.value)
    }
}
