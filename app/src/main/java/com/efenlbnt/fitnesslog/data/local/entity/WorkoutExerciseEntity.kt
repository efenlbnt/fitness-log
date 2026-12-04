package com.efenlbnt.fitnesslog.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Deleting a workout deletes its workout exercises; an exercise referenced here cannot be deleted
 * (RESTRICT) and is archived instead, so history is kept.
 */
@Entity(
    tableName = "workout_exercise",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("workout_id"), Index("exercise_id")],
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "workout_id") val workoutId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "position") val order: Int,
    /** Copied from the routine exercise (added in v2). */
    @ColumnInfo(name = "target_reps") val targetReps: Int?,
    /** Copied from the routine exercise (added in v2). */
    @ColumnInfo(name = "rest_sec") val restSec: Int?,
)
