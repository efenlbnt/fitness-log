package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StartWorkoutUseCaseTest {

    private val now = Instant.ofEpochSecond(10_000)
    private val finished =
        Workout(id = 1, startedAt = Instant.ofEpochSecond(100), finishedAt = Instant.ofEpochSecond(200))

    @Test
    fun withoutActiveWorkout_createsOneStartedNow() = runTest {
        val repository = FakeWorkoutRepository(workouts = listOf(finished))

        val id = StartWorkoutUseCase(repository, MutableClock(now))()

        val active = repository.observeActiveWorkout().first()
        assertEquals(id, active?.id)
        assertEquals(now, active?.startedAt)
    }

    @Test
    fun withActiveWorkout_returnsItsId_andCreatesNothing() = runTest {
        val inProgress = Workout(id = 2, startedAt = Instant.ofEpochSecond(300))
        val repository = FakeWorkoutRepository(workouts = listOf(finished, inProgress))

        val id = StartWorkoutUseCase(repository, MutableClock(now))()

        assertEquals(inProgress.id, id)
        // A workout created now would be the most recently started one and thus the active one.
        assertEquals(inProgress, repository.observeActiveWorkout().first())
    }
}
