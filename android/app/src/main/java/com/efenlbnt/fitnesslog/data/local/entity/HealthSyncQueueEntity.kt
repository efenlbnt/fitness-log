package com.efenlbnt.fitnesslog.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A workout whose Health Connect record is out of date (added in v3). There is deliberately no foreign key to
 * `workout`: the row of a deleted workout must stay, so its record gets deleted too.
 */
@Entity(tableName = "health_sync_queue")
data class HealthSyncQueueEntity(
    @PrimaryKey @ColumnInfo(name = "workout_id") val workoutId: Long,
    val version: Long,
)
