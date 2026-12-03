package com.efenlbnt.fitnesslog.domain.repository

import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {

    /**
     * Emits all non-archived exercises (built-in and custom), sorted by [Exercise.name] case-insensitively.
     * Search, filtering and locale-aware sorting by the displayed name (e.g. `nameTr`) are done by the caller.
     */
    fun observeExercises(): Flow<List<Exercise>>

    /** Inserts [exercise] (its `id` must be 0) and returns the generated id. */
    suspend fun addExercise(exercise: Exercise): Long

    /** Updates the exercise with the same `id` as [exercise]. */
    suspend fun updateExercise(exercise: Exercise)

    /**
     * Removes the exercise with [id] from the library: archives it if it is used in any workout or routine
     * (history and charts are kept), otherwise deletes it permanently. Returns which of the two happened.
     */
    suspend fun deleteOrArchive(id: Long): ExerciseRemoval
}
