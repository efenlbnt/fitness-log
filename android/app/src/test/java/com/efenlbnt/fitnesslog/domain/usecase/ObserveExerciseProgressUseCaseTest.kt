package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.ProgressRange
import com.efenlbnt.fitnesslog.domain.model.at
import com.efenlbnt.fitnesslog.domain.model.finishedWorkout
import com.efenlbnt.fitnesslog.domain.model.performed
import com.efenlbnt.fitnesslog.domain.model.squat
import com.efenlbnt.fitnesslog.domain.model.workoutSet
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveExerciseProgressUseCaseTest {

    // Heaviest bench, three months ago.
    private val old = finishedWorkout(1, at("2026-09-01"), performed(bench, workoutSet(120.0, 1)))
    private val recent = finishedWorkout(2, at("2026-11-20"), performed(bench, workoutSet(100.0, 5)))
    private val useCase = ObserveExerciseProgressUseCase(
        FakeWorkoutRepository(workouts = listOf(old, recent)),
        MutableClock(at("2026-12-04", hour = 12)),
    )

    @Test
    fun historyIsLimitedToTheRange_butRecordsAreAllTime() = runTest {
        val progress = useCase(bench.id, ProgressRange.MONTH, ZoneOffset.UTC).first()

        assertEquals(listOf(recent.id), progress.oneRepMaxHistory.map { it.workoutId })
        assertEquals(old.id, progress.records?.heaviestWeight?.workoutId)
    }

    @Test
    fun exerciseWithoutScoringSets_hasNoHistoryAndNoRecords() = runTest {
        val progress = useCase(squat.id, ProgressRange.ALL, ZoneOffset.UTC).first()

        assertEquals(ExerciseProgress(oneRepMaxHistory = emptyList(), records = null), progress)
    }
}
