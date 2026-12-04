package com.efenlbnt.fitnesslog.data.health

import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import com.efenlbnt.fitnesslog.domain.model.Workout
import java.time.Duration
import java.time.zone.ZoneRules

/** Health Connect client record id of the workout with [workoutId]; one session per workout. */
fun healthConnectClientRecordId(workoutId: Long): String = "workout-$workoutId"

/**
 * Length of the session written for a workout whose `finishedAt` is not after its `startedAt` (possible after a
 * system clock change). Health Connect requires the end to be after the start; the workout is written anyway
 * rather than dropped, since a write that always fails would stay in the queue forever.
 */
val MIN_SESSION_LENGTH: Duration = Duration.ofSeconds(1)

/**
 * The finished workout as a manually entered strength training session keyed by [healthConnectClientRecordId],
 * with zone offsets from [zoneRules] at its start and end. See [MIN_SESSION_LENGTH].
 */
fun Workout.toExerciseSessionRecord(version: Long, zoneRules: ZoneRules): ExerciseSessionRecord {
    val finishedAt = requireNotNull(finishedAt) { "Workout $id is not finished" }
    val endTime = if (finishedAt.isAfter(startedAt)) finishedAt else startedAt.plus(MIN_SESSION_LENGTH)
    return ExerciseSessionRecord(
        startTime = startedAt,
        startZoneOffset = zoneRules.getOffset(startedAt),
        endTime = endTime,
        endZoneOffset = zoneRules.getOffset(endTime),
        metadata = Metadata.manualEntry(
            clientRecordId = healthConnectClientRecordId(id),
            clientRecordVersion = version,
        ),
        exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        title = name,
        notes = note,
    )
}
