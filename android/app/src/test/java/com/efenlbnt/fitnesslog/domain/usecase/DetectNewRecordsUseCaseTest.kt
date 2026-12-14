package com.efenlbnt.fitnesslog.domain.usecase

import com.efenlbnt.fitnesslog.domain.model.NewRecord
import com.efenlbnt.fitnesslog.domain.model.RecordType
import com.efenlbnt.fitnesslog.domain.model.at
import com.efenlbnt.fitnesslog.domain.model.finishedWorkout
import com.efenlbnt.fitnesslog.domain.model.performed
import com.efenlbnt.fitnesslog.domain.model.squat
import com.efenlbnt.fitnesslog.domain.model.workoutSet
import com.efenlbnt.fitnesslog.fake.FakeWorkoutRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DetectNewRecordsUseCaseTest {

    @Test
    fun reportsStrictlyGreaterBestsAgainstEarlierWorkouts_ignoringTiesAndFirstTimeExercises() = runTest {
        // Bench: heaviest 100, e1RM 100 × (1 + 5/30) ≈ 116.67, volume 500.
        val earlier = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(100.0, 5)))
        val finished = finishedWorkout(
            2,
            at("2026-11-04"),
            // Heaviest 100 (a tie, no record), e1RM 120, volume 600.
            performed(bench, workoutSet(100.0, 6)),
            // Done for the first time: no record.
            performed(squat, workoutSet(140.0, 5)),
        )
        // Started after the finished workout, so it is not compared against even though it is heavier.
        val later = finishedWorkout(3, at("2026-11-06"), performed(bench, workoutSet(150.0, 10)))
        val repository = FakeWorkoutRepository(workouts = listOf(earlier, finished, later))

        val records = DetectNewRecordsUseCase(repository)(finished.id)

        assertEquals(listOf(RecordType.ESTIMATED_ONE_REP_MAX, RecordType.WORKOUT_VOLUME), records.map { it.type })
        assertEquals(listOf(bench, bench), records.map { it.exercise })
        assertEquals(120.0, records[0].valueKg, 1e-9)
        assertEquals(116.667, records[0].previousKg, 1e-3)
        assertEquals(600.0, records[1].valueKg, 1e-9)
        assertEquals(500.0, records[1].previousKg, 1e-9)
    }

    @Test
    fun unknownWorkout_breaksNothing() = runTest {
        val workout = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(100.0, 5)))
        val repository = FakeWorkoutRepository(workouts = listOf(workout))

        assertEquals(emptyList<NewRecord>(), DetectNewRecordsUseCase(repository)(workoutId = 99))
    }
}
