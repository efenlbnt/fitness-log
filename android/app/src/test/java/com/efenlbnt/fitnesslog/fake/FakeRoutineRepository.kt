package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [RoutineRepository] for unit tests.
 *
 * @param routines Initial data (routine and routine-exercise ids must be set).
 */
class FakeRoutineRepository(
    routines: List<Routine> = emptyList(),
) : RoutineRepository {

    private val state = MutableStateFlow(routines.map(::sortExercises))
    private var nextRoutineId = (routines.maxOfOrNull { it.id } ?: 0) + 1
    private var nextRoutineExerciseId =
        (routines.flatMap { it.exercises }.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeRoutines(): Flow<List<Routine>> =
        state.map { all -> all.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }) }

    override fun observeRoutine(id: Long): Flow<Routine?> = state.map { all -> all.find { it.id == id } }

    override suspend fun saveRoutine(routine: Routine): Long {
        require(routine.id == 0L || state.value.any { it.id == routine.id }) { "Unknown routine ${routine.id}" }
        val id = if (routine.id == 0L) nextRoutineId++ else routine.id
        val stored = sortExercises(
            routine.copy(
                id = id,
                exercises = routine.exercises.map { it.copy(id = nextRoutineExerciseId++) },
            ),
        )
        state.update { all -> all.filterNot { it.id == id } + stored }
        return id
    }

    override suspend fun deleteRoutine(id: Long) {
        state.update { all -> all.filterNot { it.id == id } }
    }

    private fun sortExercises(routine: Routine): Routine =
        routine.copy(exercises = routine.exercises.sortedBy { it.order })
}
