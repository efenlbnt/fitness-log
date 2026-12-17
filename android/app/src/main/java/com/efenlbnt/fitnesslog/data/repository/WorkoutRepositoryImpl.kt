package com.efenlbnt.fitnesslog.data.repository

import androidx.room.withTransaction
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.dao.HealthSyncQueueDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutSetDao
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.mapper.toDomain
import com.efenlbnt.fitnesslog.data.mapper.toEntity
import com.efenlbnt.fitnesslog.data.mapper.toValues
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Finishing, editing, deleting (only finished workouts) and restoring a workout also queue it for Health Connect,
 * in the same transaction (see [HealthSyncQueueDao]). Changes to the in-progress workout are not queued.
 */
class WorkoutRepositoryImpl @Inject constructor(
    private val database: FitnessLogDatabase,
    private val workoutDao: WorkoutDao,
    private val workoutSetDao: WorkoutSetDao,
    private val healthSyncQueueDao: HealthSyncQueueDao,
    private val clock: Clock,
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

    override suspend fun createWorkoutFromRoutine(startedAt: Instant, routine: Routine): Long =
        database.withTransaction {
            val workoutId = createWorkout(startedAt, routine.name)
            routine.exercises.forEach { routineExercise ->
                val workoutExerciseId = addExercise(
                    workoutId = workoutId,
                    exerciseId = routineExercise.exercise.id,
                    targetReps = routineExercise.targetReps,
                    restSec = routineExercise.restSec,
                )
                repeat(routineExercise.targetSets) { addSet(workoutExerciseId, WorkoutSet(order = it)) }
            }
            workoutId
        }

    override suspend fun finishWorkoutKeepingCompletedSets(workoutId: Long, finishedAt: Instant) =
        database.withTransaction {
            workoutSetDao.deleteNotCompletedSetsOf(workoutId)
            workoutDao.deleteExercisesWithoutSets(workoutId)
            finishWorkout(workoutId, finishedAt)
        }

    override suspend fun finishWorkout(workoutId: Long, finishedAt: Instant) = database.withTransaction {
        workoutDao.finish(workoutId, finishedAt)
        queueForHealthSync(workoutId)
    }

    override suspend fun deleteWorkout(workoutId: Long) = database.withTransaction {
        val wasFinished = workoutDao.isFinished(workoutId) == true
        workoutDao.deleteWorkout(workoutId)
        if (wasFinished) queueForHealthSync(workoutId)
    }

    override suspend fun updateFinishedWorkout(workout: Workout) = database.withTransaction {
        workoutDao.updateFinished(workout.id, workout.name, workout.note, workout.exerciseEntities())
        queueForHealthSync(workout.id)
    }

    override suspend fun restoreWorkout(workout: Workout) = database.withTransaction {
        workoutDao.restore(workout.toEntity(), workout.exerciseEntities())
        queueForHealthSync(workout.id)
    }

    override suspend fun addExercise(workoutId: Long, exerciseId: Long, targetReps: Int?, restSec: Int?): Long =
        workoutDao.addExercise(workoutId, exerciseId, targetReps, restSec)

    override suspend fun addExercisesWithEmptySet(workoutId: Long, exerciseIds: List<Long>) =
        database.withTransaction {
            exerciseIds.forEach { exerciseId ->
                addSet(addExercise(workoutId, exerciseId), WorkoutSet(order = 0))
            }
        }

    override suspend fun removeExercise(workoutExerciseId: Long) =
        workoutDao.deleteWorkoutExercise(workoutExerciseId)

    override suspend fun addSet(workoutExerciseId: Long, set: WorkoutSet): Long =
        workoutSetDao.addSet(set.toEntity(workoutExerciseId))

    override suspend fun updateSet(set: WorkoutSet) = workoutSetDao.updateValues(set.toValues())

    override suspend fun deleteSet(setId: Long) = workoutSetDao.deleteById(setId)

    private suspend fun queueForHealthSync(workoutId: Long) = healthSyncQueueDao.enqueue(workoutId, clock.millis())
}

private fun Workout.exerciseEntities() = exercises.map { exercise ->
    exercise.toEntity(workoutId = id) to exercise.sets.map { it.toEntity(workoutExerciseId = exercise.id) }
}
