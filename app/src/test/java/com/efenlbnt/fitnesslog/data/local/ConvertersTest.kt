package com.efenlbnt.fitnesslog.data.local

import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun instants_areStoredAsEpochMillis_nullStaysNull() {
        val instant = Instant.parse("2026-12-05T18:30:15.250Z")

        assertEquals(instant.toEpochMilli(), converters.instantToMillis(instant))
        assertEquals(instant, converters.millisToInstant(instant.toEpochMilli()))
        assertNull(converters.instantToMillis(null))
        assertNull(converters.millisToInstant(null))
    }

    /** Stored rows keep their meaning if constants are reordered or added: the column holds the name. */
    @Test
    fun enums_areStoredByName_andReadBack() {
        MuscleGroup.entries.forEach {
            assertEquals(it.name, converters.muscleGroupToString(it))
            assertEquals(it, converters.stringToMuscleGroup(it.name))
        }
        Equipment.entries.forEach {
            assertEquals(it.name, converters.equipmentToString(it))
            assertEquals(it, converters.stringToEquipment(it.name))
        }
        ExerciseType.entries.forEach {
            assertEquals(it.name, converters.exerciseTypeToString(it))
            assertEquals(it, converters.stringToExerciseType(it.name))
        }
    }
}
