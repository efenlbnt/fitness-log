package com.efenlbnt.fitnesslog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetValues
import com.efenlbnt.fitnesslog.data.local.relation.PreviousSetRow
import kotlinx.coroutines.flow.Flow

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

    /** Deletes the sets of the workout's exercises that are not completed. */
    @Query(
        """
        DELETE FROM workout_set WHERE completed = 0 AND workout_exercise_id IN
            (SELECT id FROM workout_exercise WHERE workout_id = :workoutId)
        """,
    )
    abstract suspend fun deleteNotCompletedSetsOf(workoutId: Long)

    /**
     * For each of [exerciseIds]: the completed sets of that exercise from the most recently started finished
     * workout in which it has at least one completed set. Ordered by exercise id, then by the position of the
     * workout exercise and of the set.
     */
    @Query(
        """
        SELECT we.exercise_id, ws.* FROM workout_set AS ws
        INNER JOIN workout_exercise AS we ON we.id = ws.workout_exercise_id
        WHERE ws.completed = 1 AND we.exercise_id IN (:exerciseIds) AND we.workout_id = (
            SELECT w.id FROM workout AS w
            INNER JOIN workout_exercise AS prev_we ON prev_we.workout_id = w.id
            INNER JOIN workout_set AS prev_ws ON prev_ws.workout_exercise_id = prev_we.id
            WHERE w.finished_at IS NOT NULL AND prev_we.exercise_id = we.exercise_id AND prev_ws.completed = 1
            ORDER BY w.started_at DESC, w.id DESC
            LIMIT 1
        )
        ORDER BY we.exercise_id, we.position, ws.position
        """,
    )
    abstract fun observePreviousSets(exerciseIds: List<Long>): Flow<List<PreviousSetRow>>
}
