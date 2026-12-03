package com.efenlbnt.fitnesslog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.efenlbnt.fitnesslog.data.local.entity.ExerciseEntity
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ExerciseDao {

    /** Non-archived exercises, sorted by name. */
    @Query("SELECT * FROM exercise WHERE is_archived = 0 ORDER BY name COLLATE NOCASE")
    abstract fun observeActive(): Flow<List<ExerciseEntity>>

    @Insert
    abstract suspend fun insert(exercise: ExerciseEntity): Long

    @Update
    abstract suspend fun update(exercise: ExerciseEntity)

    /** `true` if any workout or routine references the exercise with [id]. */
    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM workout_exercise WHERE exercise_id = :id)
            OR EXISTS(SELECT 1 FROM routine_exercise WHERE exercise_id = :id)
        """,
    )
    abstract suspend fun isReferenced(id: Long): Boolean

    @Query("UPDATE exercise SET is_archived = 1 WHERE id = :id")
    abstract suspend fun archive(id: Long)

    @Query("DELETE FROM exercise WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    /** Archives the exercise if a workout or routine references it, otherwise deletes it. */
    @Transaction
    open suspend fun deleteOrArchive(id: Long): ExerciseRemoval = if (isReferenced(id)) {
        archive(id)
        ExerciseRemoval.ARCHIVED
    } else {
        deleteById(id)
        ExerciseRemoval.DELETED
    }
}
