package com.efenlbnt.fitnesslog.domain.model

/**
 * A workout whose Health Connect record is out of date: it was finished, edited, deleted or restored since the last
 * successful sync.
 *
 * @property version Grows every time the workout is queued again. Used as the record's client version, and to
 * leave the entry in place if the workout was queued again while it was being synced.
 */
data class PendingHealthSync(
    val workoutId: Long,
    val version: Long,
)
