package com.efenlbnt.fitnesslog.data.health

import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import com.efenlbnt.fitnesslog.domain.model.Workout
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseSessionMapperTest {

    /** Central Europe switches to summer time at 01:00 UTC on this day (+01:00 → +02:00). */
    private val berlin = ZoneId.of("Europe/Berlin").rules
    private val beforeDstSwitch = Instant.parse("2026-03-29T00:30:00Z")
    private val afterDstSwitch = Instant.parse("2026-03-29T01:45:00Z")

    @Test
    fun finishedWorkout_isAManualStrengthSessionKeyedByWorkoutId_withOffsetsAtStartAndEnd() {
        val workout = Workout(
            id = 42,
            startedAt = beforeDstSwitch,
            finishedAt = afterDstSwitch,
            note = "Felt strong",
            name = "Push",
        )

        val record = workout.toExerciseSessionRecord(version = 9_000, zoneRules = berlin)

        assertEquals(ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, record.exerciseType)
        assertEquals(beforeDstSwitch, record.startTime)
        assertEquals(afterDstSwitch, record.endTime)
        assertEquals(ZoneOffset.ofHours(1), record.startZoneOffset)
        assertEquals(ZoneOffset.ofHours(2), record.endZoneOffset)
        assertEquals("Push", record.title)
        assertEquals("Felt strong", record.notes)
        assertEquals("workout-42", record.metadata.clientRecordId)
        assertEquals(9_000L, record.metadata.clientRecordVersion)
        assertEquals(Metadata.RECORDING_METHOD_MANUAL_ENTRY, record.metadata.recordingMethod)
    }

    @Test
    fun workoutWithoutNameAndNote_hasNoTitleAndNotes() {
        val workout = Workout(id = 1, startedAt = beforeDstSwitch, finishedAt = afterDstSwitch)

        val record = workout.toExerciseSessionRecord(version = 1, zoneRules = berlin)

        assertNull(record.title)
        assertNull(record.notes)
    }

    @Test
    fun workoutNotFinishingAfterItsStart_lastsOneSecond() {
        val atStart = Workout(id = 1, startedAt = afterDstSwitch, finishedAt = afterDstSwitch)
        val beforeStart = atStart.copy(finishedAt = afterDstSwitch.minusSeconds(60))

        listOf(atStart, beforeStart).forEach { workout ->
            val record = workout.toExerciseSessionRecord(version = 1, zoneRules = berlin)

            assertEquals(afterDstSwitch, record.startTime)
            assertEquals(afterDstSwitch.plusSeconds(1), record.endTime)
        }
    }
}
