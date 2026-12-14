package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.data.local.dao.RoutineDao
import com.efenlbnt.fitnesslog.data.mapper.toDomain
import com.efenlbnt.fitnesslog.data.mapper.toEntity
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoutineRepositoryImpl @Inject constructor(
    private val routineDao: RoutineDao,
) : RoutineRepository {

    override fun observeRoutines(): Flow<List<Routine>> =
        routineDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeRoutine(id: Long): Flow<Routine?> = routineDao.observeById(id).map { it?.toDomain() }

    override suspend fun saveRoutine(routine: Routine): Long = routineDao.saveRoutine(
        routine = routine.toEntity(),
        exercises = routine.exercises.map { it.toEntity(routineId = routine.id) },
    )

    override suspend fun deleteRoutine(id: Long) = routineDao.deleteById(id)
}
