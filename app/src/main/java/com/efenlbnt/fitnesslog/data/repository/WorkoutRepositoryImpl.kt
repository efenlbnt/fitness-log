package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.data.local.dao.WorkoutDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutSetDao
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.mapper.toDomain
import com.efenlbnt.fitnesslog.data.mapper.toEntity
import com.efenlbnt.fitnesslog.data.mapper.toValues
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkoutRepositoryImpl @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val workoutSetDao: WorkoutSetDao,
) : WorkoutRepository {

    override fun observeActiveWorkout(): Flow<Workout?> = workoutDao.observeActive().map { it?.toDomain() }

    override fun observeFinishedWorkouts(): Flow<List<Workout>> =
        workoutDao.observeFinished().map { list -> list.map { it.toDomain() } }

    override fun observeFinishedWorkouts(from: Instant, until: Instant): Flow<List<Workout>> =
        workoutDao.observeFinishedBetween(from, until).map { list -> list.map { it.toDomain() } }

    override fun observeWorkout(id: Long): Flow<Workout?> = workoutDao.observeById(id).map { it?.toDomain() }

    override fun observePreviousSets(exerciseIds: Set<Long>): Flow<Map<Long, List<WorkoutSet>>> =
        workoutSetDao.observePreviousSets(exerciseIds.toList()).map { rows ->
            rows.groupBy(keySelector = { it.exerciseId }, valueTransform = { it.set.toDomain() })
        }

    override suspend fun createWorkout(startedAt: Instant, name: String?): Long =
        workoutDao.insertWorkout(WorkoutEntity(startedAt = startedAt, finishedAt = null, note = null, name = name))

    override suspend fun finishWorkout(workoutId: Long, finishedAt: Instant) =
        workoutDao.finish(workoutId, finishedAt)

    override suspend fun deleteWorkout(workoutId: Long) = workoutDao.deleteWorkout(workoutId)

    override suspend fun updateFinishedWorkout(workout: Workout) =
        workoutDao.updateFinished(workout.id, workout.name, workout.note, workout.exerciseEntities())

    override suspend fun restoreWorkout(workout: Workout) =
        workoutDao.restore(workout.toEntity(), workout.exerciseEntities())

    override suspend fun addExercise(workoutId: Long, exerciseId: Long, targetReps: Int?, restSec: Int?): Long =
        workoutDao.addExercise(workoutId, exerciseId, targetReps, restSec)

    override suspend fun removeExercise(workoutExerciseId: Long) =
        workoutDao.deleteWorkoutExercise(workoutExerciseId)

    override suspend fun addSet(workoutExerciseId: Long, set: WorkoutSet): Long =
        workoutSetDao.addSet(set.toEntity(workoutExerciseId))

    override suspend fun updateSet(set: WorkoutSet) = workoutSetDao.updateValues(set.toValues())

    override suspend fun deleteSet(setId: Long) = workoutSetDao.deleteById(setId)
}

private fun Workout.exerciseEntities() = exercises.map { exercise ->
    exercise.toEntity(workoutId = id) to exercise.sets.map { it.toEntity(workoutExerciseId = exercise.id) }
}
