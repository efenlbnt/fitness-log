package com.efenlbnt.fitnesslog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetValues

@Dao
abstract class WorkoutSetDao {

    @Query("SELECT MAX(position) FROM workout_set WHERE workout_exercise_id = :workoutExerciseId")
    abstract suspend fun maxOrder(workoutExerciseId: Long): Int?

    @Insert
    abstract suspend fun insert(set: WorkoutSetEntity): Long

    /**
     * Inserts [set] under its `workoutExerciseId` at position max+1 (0 if none); `set.order` is
     * ignored. Returns the new row id.
     */
    @Transaction
    open suspend fun addSet(set: WorkoutSetEntity): Long {
        val order = (maxOrder(set.workoutExerciseId) ?: -1) + 1
        return insert(set.copy(id = 0, order = order))
    }

    /** Updates the values of the set with `values.id`; its workout exercise and position stay unchanged. */
    @Update(entity = WorkoutSetEntity::class)
    abstract suspend fun updateValues(values: WorkoutSetValues)

    @Query("DELETE FROM workout_set WHERE id = :id")
    abstract suspend fun deleteById(id: Long)
}
