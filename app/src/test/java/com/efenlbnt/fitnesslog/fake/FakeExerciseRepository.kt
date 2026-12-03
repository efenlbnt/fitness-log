package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [ExerciseRepository] for unit tests.
 *
 * @param exercises Initial data (ids must be set). Archived ones are stored but not emitted.
 * @param isExerciseInUse Decides whether [deleteOrArchive] archives (`true`) or deletes (`false`);
 *   stands in for "used in any workout or routine".
 */
class FakeExerciseRepository(
    exercises: List<Exercise> = emptyList(),
    private val isExerciseInUse: (Long) -> Boolean = { false },
) : ExerciseRepository {

    private val state = MutableStateFlow(exercises)
    private var nextId = (exercises.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeExercises(): Flow<List<Exercise>> = state.map { all ->
        all.filterNot { it.isArchived }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    override suspend fun addExercise(exercise: Exercise): Long {
        require(exercise.id == 0L) { "New exercise must have id 0" }
        val id = nextId++
        state.update { it + exercise.copy(id = id) }
        return id
    }

    override suspend fun updateExercise(exercise: Exercise) {
        state.update { all -> all.map { if (it.id == exercise.id) exercise else it } }
    }

    override suspend fun deleteOrArchive(id: Long): ExerciseRemoval = if (isExerciseInUse(id)) {
        state.update { all -> all.map { if (it.id == id) it.copy(isArchived = true) else it } }
        ExerciseRemoval.ARCHIVED
    } else {
        state.update { all -> all.filterNot { it.id == id } }
        ExerciseRemoval.DELETED
    }
}
