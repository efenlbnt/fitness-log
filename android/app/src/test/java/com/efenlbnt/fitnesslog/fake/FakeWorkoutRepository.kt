package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [WorkoutRepository] for unit tests.
 *
 * @param exercises Exercises that [addExercise] can look up by id (stands in for the exercise table).
 * @param workouts Initial data (all ids must be set; exercises and sets sorted by `order`).
 */
class FakeWorkoutRepository(
    private val exercises: List<Exercise> = emptyList(),
    workouts: List<Workout> = emptyList(),
) : WorkoutRepository {

    private val state = MutableStateFlow(workouts)
    private var nextWorkoutId = (workouts.maxOfOrNull { it.id } ?: 0) + 1
    private var nextWorkoutExerciseId =
        (workouts.flatMap { it.exercises }.maxOfOrNull { it.id } ?: 0) + 1
    private var nextSetId =
        (workouts.flatMap { it.exercises }.flatMap { it.sets }.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeActiveWorkout(): Flow<Workout?> =
        state.map { all -> all.filter { it.finishedAt == null }.maxByOrNull { it.startedAt } }

    override fun observeFinishedWorkouts(): Flow<List<Workout>> =
        state.map { all ->
            all.filter { it.finishedAt != null }
                .sortedWith(compareByDescending<Workout> { it.startedAt }.thenByDescending { it.id })
        }

    override fun observeFinishedWorkouts(from: Instant, until: Instant): Flow<List<Workout>> =
        observeFinishedWorkouts().map { finished -> finished.filter { it.startedAt >= from && it.startedAt < until } }

    override fun observeWorkout(id: Long): Flow<Workout?> = state.map { all -> all.find { it.id == id } }

    override fun observePreviousSets(exerciseIds: Set<Long>): Flow<Map<Long, List<WorkoutSet>>> =
        state.map { all ->
            val finished = all.filter { it.finishedAt != null }
                .sortedWith(compareByDescending<Workout> { it.startedAt }.thenByDescending { it.id })
            exerciseIds.sorted().mapNotNull { exerciseId ->
                finished.firstNotNullOfOrNull { workout ->
                    workout.exercises.filter { it.exercise.id == exerciseId }
                        .flatMap { exercise -> exercise.sets.filter { it.completed } }
                        .ifEmpty { null }
                }?.let { exerciseId to it }
            }.toMap()
        }

    override suspend fun createWorkout(startedAt: Instant, name: String?): Long {
        val id = nextWorkoutId++
        state.update { it + Workout(id = id, startedAt = startedAt, name = name) }
        return id
    }

    /** Like Room, writes nothing if an exercise is unknown. */
    override suspend fun createWorkoutFromRoutine(startedAt: Instant, routine: Routine): Long {
        routine.exercises.forEach { requireKnownExercise(it.exercise.id) }
        val workoutId = createWorkout(startedAt, routine.name)
        routine.exercises.forEach { routineExercise ->
            val workoutExerciseId = addExercise(
                workoutId,
                routineExercise.exercise.id,
                routineExercise.targetReps,
                routineExercise.restSec,
            )
            repeat(routineExercise.targetSets) { addSet(workoutExerciseId, WorkoutSet(order = it)) }
        }
        return workoutId
    }

    override suspend fun finishWorkoutKeepingCompletedSets(workoutId: Long, finishedAt: Instant) {
        state.update { all ->
            all.map { workout ->
                if (workout.id != workoutId) return@map workout
                val kept = workout.exercises
                    .map { exercise -> exercise.copy(sets = exercise.sets.filter { it.completed }) }
                    .filter { it.sets.isNotEmpty() }
                workout.copy(exercises = kept, finishedAt = finishedAt)
            }
        }
    }

    override suspend fun finishWorkout(workoutId: Long, finishedAt: Instant) {
        state.update { all -> all.map { if (it.id == workoutId) it.copy(finishedAt = finishedAt) else it } }
    }

    override suspend fun deleteWorkout(workoutId: Long) {
        state.update { all -> all.filterNot { it.id == workoutId } }
    }

    override suspend fun updateFinishedWorkout(workout: Workout) {
        require(state.value.any { it.id == workout.id && it.finishedAt != null }) {
            "No finished workout with id ${workout.id}"
        }
        val exercises = workout.exercises.map { exercise ->
            exercise.copy(
                id = exercise.id.ifZero { nextWorkoutExerciseId++ },
                sets = exercise.sets.map { it.copy(id = it.id.ifZero { nextSetId++ }) }.sortedBy { it.order },
            )
        }.sortedBy { it.order }
        state.update { all ->
            all.map { stored ->
                if (stored.id != workout.id) return@map stored
                stored.copy(name = workout.name, note = workout.note, exercises = exercises)
            }
        }
    }

    /** Unlike Room, does not check that the referenced exercises still exist. */
    override suspend fun restoreWorkout(workout: Workout) {
        require(state.value.none { it.id == workout.id }) { "Workout ${workout.id} already exists" }
        state.update { it + workout }
    }

    /** Like Room, writes nothing if an exercise is unknown. */
    override suspend fun addExercisesWithEmptySet(workoutId: Long, exerciseIds: List<Long>) {
        exerciseIds.forEach { requireKnownExercise(it) }
        exerciseIds.forEach { addSet(addExercise(workoutId, it), WorkoutSet(order = 0)) }
    }

    override suspend fun addExercise(workoutId: Long, exerciseId: Long, targetReps: Int?, restSec: Int?): Long {
        val exercise = requireKnownExercise(exerciseId)
        require(state.value.any { it.id == workoutId }) { "Unknown workout $workoutId" }
        val id = nextWorkoutExerciseId++
        state.update { all ->
            all.map { workout ->
                if (workout.id != workoutId) return@map workout
                val order = (workout.exercises.maxOfOrNull { it.order } ?: -1) + 1
                val added = WorkoutExercise(id, exercise, order, targetReps = targetReps, restSec = restSec)
                workout.copy(exercises = workout.exercises + added)
            }
        }
        return id
    }

    override suspend fun removeExercise(workoutExerciseId: Long) {
        state.update { all ->
            all.map { workout -> workout.copy(exercises = workout.exercises.filterNot { it.id == workoutExerciseId }) }
        }
    }

    override suspend fun addSet(workoutExerciseId: Long, set: WorkoutSet): Long {
        require(set.id == 0L) { "New set must have id 0" }
        require(state.value.any { w -> w.exercises.any { it.id == workoutExerciseId } }) {
            "Unknown workout exercise $workoutExerciseId"
        }
        val id = nextSetId++
        updateWorkoutExercises { workoutExercise ->
            if (workoutExercise.id != workoutExerciseId) return@updateWorkoutExercises workoutExercise
            val order = (workoutExercise.sets.maxOfOrNull { it.order } ?: -1) + 1
            workoutExercise.copy(sets = workoutExercise.sets + set.copy(id = id, order = order))
        }
        return id
    }

    override suspend fun updateSet(set: WorkoutSet) {
        updateWorkoutExercises { workoutExercise ->
            workoutExercise.copy(
                sets = workoutExercise.sets.map { if (it.id == set.id) set.copy(order = it.order) else it },
            )
        }
    }

    override suspend fun deleteSet(setId: Long) {
        updateWorkoutExercises { workoutExercise ->
            workoutExercise.copy(sets = workoutExercise.sets.filterNot { it.id == setId })
        }
    }

    private fun requireKnownExercise(exerciseId: Long): Exercise =
        requireNotNull(exercises.find { it.id == exerciseId }) { "Unknown exercise $exerciseId" }

    private fun updateWorkoutExercises(transform: (WorkoutExercise) -> WorkoutExercise) {
        state.update { all -> all.map { workout -> workout.copy(exercises = workout.exercises.map(transform)) } }
    }

    private fun Long.ifZero(newId: () -> Long): Long = if (this == 0L) newId() else this
}
