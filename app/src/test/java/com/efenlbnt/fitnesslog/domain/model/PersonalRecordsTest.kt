package com.efenlbnt.fitnesslog.domain.model

import com.efenlbnt.fitnesslog.domain.usecase.bench
import com.efenlbnt.fitnesslog.domain.usecase.plank
import com.efenlbnt.fitnesslog.domain.usecase.pullUp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalRecordsTest {

    @Test
    fun estimatedOneRepMax_ofSingleRep_isTheWeightItself() {
        assertEquals(100.0, estimatedOneRepMaxKg(weightKg = 100.0, reps = 1), 0.0)
    }

    @Test
    fun estimatedOneRepMax_ofSeveralReps_followsEpley() {
        // 100 × (1 + 10 / 30)
        assertEquals(133.333, estimatedOneRepMaxKg(weightKg = 100.0, reps = 10), 1e-3)
        // 60 × (1 + 5 / 30)
        assertEquals(70.0, estimatedOneRepMaxKg(weightKg = 60.0, reps = 5), 1e-9)
    }

    @Test
    fun estimatedOneRepMax_ofDecimalWeight() {
        assertEquals(102.5, estimatedOneRepMaxKg(weightKg = 102.5, reps = 1), 0.0)
        // 62.5 × (1 + 8 / 30)
        assertEquals(79.1667, estimatedOneRepMaxKg(weightKg = 62.5, reps = 8), 1e-4)
    }

    @Test
    fun personalRecords_attributeEachTypeToTheWorkoutThatSetIt() {
        // Heaviest 120, e1RM 120, volume 120.
        val heavySingle = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(120.0, 1)))
        // Heaviest 100, e1RM 100 × (1 + 8/30) ≈ 126.67, volume 800.
        val strengthDay = finishedWorkout(2, at("2026-11-04"), performed(bench, workoutSet(100.0, 8)))
        // Heaviest 80, e1RM ≈ 106.67, volume 1600.
        val volumeDay = finishedWorkout(
            3,
            at("2026-11-06"),
            performed(bench, workoutSet(80.0, 10), workoutSet(80.0, 10)),
        )

        val records = personalRecords(listOf(volumeDay, heavySingle, strengthDay)).getValue(bench.id)

        assertEquals(RecordValue(120.0, 1, at("2026-11-02")), records.heaviestWeight)
        assertEquals(126.667, records.estimatedOneRepMax.valueKg, 1e-3)
        assertEquals(2L, records.estimatedOneRepMax.workoutId)
        assertEquals(RecordValue(1_600.0, 3, at("2026-11-06")), records.workoutVolume)
    }

    @Test
    fun personalRecords_onTie_keepTheEarliestWorkout_thenTheLowestId() {
        val earliest = finishedWorkout(2, at("2026-11-02"), performed(bench, workoutSet(100.0, 5)))
        val sameStartHigherId = finishedWorkout(3, at("2026-11-02"), performed(bench, workoutSet(100.0, 5)))
        val later = finishedWorkout(1, at("2026-11-04"), performed(bench, workoutSet(100.0, 5)))

        val records = personalRecords(listOf(later, sameStartHigherId, earliest)).getValue(bench.id)

        assertEquals(
            listOf(2L, 2L, 2L),
            listOf(records.heaviestWeight, records.estimatedOneRepMax, records.workoutVolume).map { it.workoutId },
        )
    }

    @Test
    fun personalRecords_onTieWithFloatingPointNoise_keepTheEarlierWorkout() {
        // Both e1RMs are 63 kg, but floating point gives 62.99999999999999 and 63.0.
        assertTrue(estimatedOneRepMaxKg(52.5, 6) > estimatedOneRepMaxKg(45.0, 12))
        val earlier = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(45.0, 12)))
        val later = finishedWorkout(2, at("2026-11-04"), performed(bench, workoutSet(52.5, 6)))

        val records = personalRecords(listOf(later, earlier)).getValue(bench.id)

        assertEquals(1L, records.estimatedOneRepMax.workoutId)
    }

    @Test
    fun personalRecords_ignoreNonScoringSets_andExercisesThatAreNotWeightReps() {
        val workout = finishedWorkout(
            1,
            at("2026-11-02"),
            performed(
                bench,
                workoutSet(100.0, 5),
                workoutSet(200.0, 5, completed = false),
                workoutSet(null, 20),
                workoutSet(150.0, null),
            ),
            // Only a not completed set: no records at all.
            performed(squat, workoutSet(200.0, 5, completed = false)),
            performed(pullUp, workoutSet(20.0, 10)),
            // A stray weight and reps on a duration exercise still do not count.
            performed(plank, workoutSet(50.0, 10)),
        )

        val records = personalRecords(listOf(workout))

        assertEquals(setOf(bench.id), records.keys)
        val benchRecords = records.getValue(bench.id)
        assertEquals(100.0, benchRecords.heaviestWeight.valueKg, 0.0)
        assertEquals(116.667, benchRecords.estimatedOneRepMax.valueKg, 1e-3)
        assertEquals(500.0, benchRecords.workoutVolume.valueKg, 0.0)
    }

    @Test
    fun personalRecords_ofExerciseDoneTwiceInOneWorkout_sumVolume_andTakeMaxWeightAndOneRepMax() {
        val workout = finishedWorkout(
            1,
            at("2026-11-02"),
            performed(bench, workoutSet(100.0, 5)),
            performed(squat, workoutSet(140.0, 5)),
            performed(bench, workoutSet(110.0, 2), workoutSet(60.0, 12)),
        )

        val records = personalRecords(listOf(workout)).getValue(bench.id)

        assertEquals(110.0, records.heaviestWeight.valueKg, 0.0)
        // max(100 × 35/30, 110 × 32/30, 60 × 42/30) = 110 × 32/30
        assertEquals(117.333, records.estimatedOneRepMax.valueKg, 1e-3)
        // 500 + 220 + 720
        assertEquals(1_440.0, records.workoutVolume.valueKg, 0.0)
    }

    @Test
    fun personalRecords_ofNoWorkouts_areEmpty() {
        assertTrue(personalRecords(emptyList()).isEmpty())
    }

    @Test
    fun newRecords_lighterButMoreReps_breaksOnlyTheOneRepMax() {
        // Heaviest 100, e1RM ≈ 116.67, volume 1500.
        val previous = finishedWorkout(
            1,
            at("2026-11-02"),
            performed(bench, workoutSet(100.0, 5), workoutSet(100.0, 5), workoutSet(100.0, 5)),
        )
        // Heaviest 90, e1RM 120, volume 900.
        val workout = finishedWorkout(2, at("2026-11-04"), performed(bench, workoutSet(90.0, 10)))

        val records = newRecords(workout, listOf(previous, workout))

        assertEquals(listOf(RecordType.ESTIMATED_ONE_REP_MAX), records.map { it.type })
        assertEquals(120.0, records.single().valueKg, 1e-9)
        assertEquals(116.667, records.single().previousKg, 1e-3)
    }

    @Test
    fun newRecords_moreSetsAtLowerWeight_breaksOnlyTheVolume() {
        val previous = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(100.0, 5)))
        val workout = finishedWorkout(
            2,
            at("2026-11-04"),
            performed(bench, workoutSet(80.0, 5), workoutSet(80.0, 5)),
        )

        val records = newRecords(workout, listOf(previous))

        assertEquals(listOf(NewRecord(bench, RecordType.WORKOUT_VOLUME, 800.0, 500.0)), records)
    }

    @Test
    fun newRecords_reportsAllBrokenTypes_orderedByFirstExercisePositionThenType() {
        val previous = finishedWorkout(
            1,
            at("2026-11-02"),
            performed(bench, workoutSet(100.0, 5)),
            performed(squat, workoutSet(140.0, 5)),
        )
        val workout = finishedWorkout(
            2,
            at("2026-11-04"),
            performed(squat, workoutSet(150.0, 5)),
            performed(bench, workoutSet(105.0, 5)),
            // Squat again: counts together with its first occurrence, does not move it after bench.
            performed(squat, workoutSet(60.0, 10)),
        )

        val records = newRecords(workout, listOf(previous))

        val types = listOf(RecordType.HEAVIEST_WEIGHT, RecordType.ESTIMATED_ONE_REP_MAX, RecordType.WORKOUT_VOLUME)
        assertEquals(
            types.map { squat to it } + types.map { bench to it },
            records.map { it.exercise to it.type },
        )
        // Squat volume 750 + 600 against 700.
        assertEquals(1_350.0, records[2].valueKg, 0.0)
        assertEquals(700.0, records[2].previousKg, 0.0)
    }

    @Test
    fun newRecords_withoutEarlierHistoryOfTheExercise_areEmpty() {
        val workout = finishedWorkout(2, at("2026-11-04"), performed(bench, workoutSet(100.0, 5)))
        val otherExercise = finishedWorkout(1, at("2026-11-02"), performed(squat, workoutSet(140.0, 5)))

        assertEquals(emptyList<NewRecord>(), newRecords(workout, emptyList()))
        assertEquals(emptyList<NewRecord>(), newRecords(workout, listOf(otherExercise, workout)))
    }

    @Test
    fun newRecords_ofExactRepeat_areEmpty() {
        val previous = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(100.0, 5)))
        val workout = finishedWorkout(2, at("2026-11-04"), performed(bench, workoutSet(100.0, 5)))

        assertEquals(emptyList<NewRecord>(), newRecords(workout, listOf(previous)))
    }

    @Test
    fun newRecords_ofEqualOneRepMaxWithFloatingPointNoise_breakOnlyTheHeaviestWeight() {
        // Both e1RMs are 93.33 kg, but floating point gives 93.33333333333333 and 93.33333333333334.
        assertTrue(estimatedOneRepMaxKg(80.0, 5) > estimatedOneRepMaxKg(70.0, 10))
        val previous = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(70.0, 10)))
        // Heaviest 80 against 70; volume 400 against 700.
        val workout = finishedWorkout(2, at("2026-11-04"), performed(bench, workoutSet(80.0, 5)))

        val records = newRecords(workout, listOf(previous))

        assertEquals(listOf(RecordType.HEAVIEST_WEIGHT), records.map { it.type })
    }

    @Test
    fun newRecords_compareOnlyWithWorkoutsStartedStrictlyBefore() {
        val earlier = finishedWorkout(1, at("2026-11-02"), performed(bench, workoutSet(100.0, 5)))
        val workout = finishedWorkout(2, at("2026-11-04"), performed(bench, workoutSet(105.0, 5)))
        // Heavier, but starting at the same time or later: if either were compared, nothing would be a record.
        val sameStart = finishedWorkout(3, at("2026-11-04"), performed(bench, workoutSet(200.0, 10)))
        val later = finishedWorkout(4, at("2026-11-06"), performed(bench, workoutSet(200.0, 10)))

        val records = newRecords(workout, listOf(later, sameStart, workout, earlier))

        assertEquals(
            listOf(RecordType.HEAVIEST_WEIGHT, RecordType.ESTIMATED_ONE_REP_MAX, RecordType.WORKOUT_VOLUME),
            records.map { it.type },
        )
        assertEquals(listOf(100.0, estimatedOneRepMaxKg(100.0, 5), 500.0), records.map { it.previousKg })
    }
}
