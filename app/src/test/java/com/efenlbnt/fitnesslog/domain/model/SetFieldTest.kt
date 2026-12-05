package com.efenlbnt.fitnesslog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SetFieldTest {

    private val empty = WorkoutSet(order = 0)

    @Test
    fun weightReps_needsWeightAndReps() {
        val type = ExerciseType.WEIGHT_REPS

        assertEquals(setOf(SetField.WEIGHT, SetField.REPS), empty.missingFields(type))
        assertEquals(setOf(SetField.REPS), empty.copy(weightKg = 60.0).missingFields(type))
        assertEquals(setOf(SetField.WEIGHT), empty.copy(reps = 8).missingFields(type))
        assertEquals(emptySet<SetField>(), empty.copy(weightKg = 60.0, reps = 8).missingFields(type))
    }

    @Test
    fun weightReps_zeroWeightCountsAsFilled() {
        assertEquals(emptySet<SetField>(), empty.copy(weightKg = 0.0, reps = 8).missingFields(ExerciseType.WEIGHT_REPS))
    }

    @Test
    fun bodyweightReps_needsOnlyReps_addedWeightIsOptional() {
        val type = ExerciseType.BODYWEIGHT_REPS

        assertEquals(setOf(SetField.REPS), empty.missingFields(type))
        assertEquals(setOf(SetField.REPS), empty.copy(weightKg = 10.0).missingFields(type))
        assertEquals(emptySet<SetField>(), empty.copy(reps = 12).missingFields(type))
    }

    @Test
    fun duration_needsOnlyDuration_ignoringWeightAndReps() {
        val type = ExerciseType.DURATION

        assertEquals(setOf(SetField.DURATION), empty.copy(weightKg = 20.0, reps = 5).missingFields(type))
        assertEquals(emptySet<SetField>(), empty.copy(durationSec = 60).missingFields(type))
    }
}
