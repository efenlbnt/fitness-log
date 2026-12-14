package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.data.local.dao.ExerciseDao
import com.efenlbnt.fitnesslog.data.mapper.toDomain
import com.efenlbnt.fitnesslog.data.mapper.toEntity
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseRemoval
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExerciseRepositoryImpl @Inject constructor(
    private val exerciseDao: ExerciseDao,
) : ExerciseRepository {

    override fun observeExercises(): Flow<List<Exercise>> =
        exerciseDao.observeActive().map { list -> list.map { it.toDomain() } }

    override suspend fun addExercise(exercise: Exercise): Long = exerciseDao.insert(exercise.toEntity())

    override suspend fun updateExercise(exercise: Exercise) = exerciseDao.update(exercise.toEntity())

    override suspend fun deleteOrArchive(id: Long): ExerciseRemoval = exerciseDao.deleteOrArchive(id)
}
