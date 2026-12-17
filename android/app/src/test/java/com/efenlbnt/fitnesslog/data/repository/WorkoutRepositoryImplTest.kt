package com.efenlbnt.fitnesslog.data.repository

import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.count
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutExerciseEntity
import com.efenlbnt.fitnesslog.data.local.exerciseEntity
import com.efenlbnt.fitnesslog.data.local.inMemoryDatabase
import com.efenlbnt.fitnesslog.data.local.setEntity
import com.efenlbnt.fitnesslog.data.local.workoutEntity
import com.efenlbnt.fitnesslog.data.mapper.toDomain
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import com.efenlbnt.fitnesslog.testutil.MutableClock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorkoutRepositoryImplTest {

    private lateinit var db: FitnessLogDatabase
    private lateinit var repository: WorkoutRepositoryImpl

    /** Health Connect queue versions are this clock's millis (or one more than the previous version). */
    private val clock = MutableClock(Instant.ofEpochMilli(NOW_MILLIS))

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        repository = WorkoutRepositoryImpl(db, db.workoutDao(), db.workoutSetDao(), db.healthSyncQueueDao(), clock)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun observeWorkout_rowsInsertedInReverseOrder_areSortedByOrderInDomainModel() = runTest {
        val workoutDao = db.workoutDao()
        val setDao = db.workoutSetDao()
        val benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        val squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
        val workoutId = workoutDao.insertWorkout(workoutEntity(startedAtMillis = 1_000))
        // Insert rows with descending positions so that row-id order and position order disagree.
        workoutDao.insertWorkoutExercise(
            WorkoutExerciseEntity(
                workoutId = workoutId,
                exerciseId = squatId,
                order = 1,
                targetReps = null,
                restSec = null,
            ),
        )
        val benchRowId = workoutDao.insertWorkoutExercise(
            WorkoutExerciseEntity(
                workoutId = workoutId,
                exerciseId = benchId,
                order = 0,
                targetReps = null,
                restSec = null,
            ),
        )
        setDao.insert(setEntity(benchRowId, order = 2, weightKg = 85.0))
        setDao.insert(setEntity(benchRowId, order = 1, weightKg = 80.0))
        setDao.insert(setEntity(benchRowId, order = 0, weightKg = 75.0))

        val workout = repository.observeWorkout(workoutId).first()!!

        assertEquals(listOf("Bench Press", "Squat"), workout.exercises.map { it.exercise.name })
        assertEquals(listOf(0, 1), workout.exercises.map { it.order })
        val sets = workout.exercises.first().sets
        assertEquals(listOf(0, 1, 2), sets.map { it.order })
        assertEquals(listOf(75.0, 80.0, 85.0), sets.map { it.weightKg })
    }

    @Test
    fun observePreviousSets_groupsSetsByExerciseId() = runTest {
        val workoutDao = db.workoutDao()
        val setDao = db.workoutSetDao()
        val benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        val squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
        val workoutId = workoutDao.insertWorkout(workoutEntity(startedAtMillis = 1_000, finishedAtMillis = 2_000))
        val benchRowId = workoutDao.addExercise(workoutId, benchId)
        val squatRowId = workoutDao.addExercise(workoutId, squatId)
        setDao.addSet(setEntity(benchRowId, weightKg = 60.0, completed = true))
        setDao.addSet(setEntity(squatRowId, weightKg = 100.0, completed = true))
        setDao.addSet(setEntity(benchRowId, weightKg = 62.5, completed = true))

        val previous = repository.observePreviousSets(setOf(benchId, squatId)).first()

        assertEquals(setOf(benchId, squatId), previous.keys)
        assertEquals(listOf(0 to 60.0, 1 to 62.5), previous.getValue(benchId).map { it.order to it.weightKg })
        assertEquals(listOf(100.0), previous.getValue(squatId).map { it.weightKg })
    }

    @Test
    fun createWorkoutAndAddExercise_storeNameTargetRepsAndRestSec_defaultingToNull() = runTest {
        val benchId = db.exerciseDao().insert(exerciseEntity("Bench Press"))
        val named = repository.createWorkout(Instant.ofEpochSecond(100), name = "Push Day")
        repository.addExercise(named, benchId, targetReps = 8, restSec = 120)
        repository.addExercise(named, benchId)
        val unnamed = repository.createWorkout(Instant.ofEpochSecond(200))

        val workout = repository.observeWorkout(named).first()!!
        assertEquals("Push Day", workout.name)
        assertEquals(listOf(8 to 120, null to null), workout.exercises.map { it.targetReps to it.restSec })
        assertNull(repository.observeWorkout(unnamed).first()!!.name)
    }

    // The tests below run the same scenarios as FakeWorkoutRepositoryTest so that the fake stays faithful.

    @Test
    fun observeFinishedWorkoutsInRange_includesFromExcludesUntilAndActive_newestFirst() = runTest {
        suspend fun finished(startedAtMillis: Long): Long {
            val id = repository.createWorkout(Instant.ofEpochMilli(startedAtMillis))
            repository.finishWorkout(id, Instant.ofEpochMilli(startedAtMillis + 10))
            return id
        }
        finished(startedAtMillis = 999)
        val atFrom = finished(startedAtMillis = 1_000)
        val beforeUntil = finished(startedAtMillis = 1_999)
        finished(startedAtMillis = 2_000)
        val middle = finished(startedAtMillis = 1_500)
        repository.createWorkout(Instant.ofEpochMilli(1_200))

        val inRange = repository
            .observeFinishedWorkouts(from = Instant.ofEpochMilli(1_000), until = Instant.ofEpochMilli(2_000))
            .first()

        assertEquals(listOf(beforeUntil, middle, atFrom), inRange.map { it.id })
    }

    @Test
    fun updateFinishedWorkout_replacesNameNoteExercisesAndSets_keepsTimesAndExistingIds() = runTest {
        val original = finishedWorkout()
        val deadlift = insertExercise("Deadlift")
        val benchEntry = original.exercises.first()
        val edited = original.copy(
            name = "Push Day",
            note = "Felt strong",
            startedAt = Instant.ofEpochMilli(9_000),
            finishedAt = Instant.ofEpochMilli(9_500),
            exercises = listOf(
                WorkoutExercise(
                    exercise = deadlift,
                    order = 0,
                    sets = listOf(WorkoutSet(order = 0, weightKg = 140.0, reps = 3, completed = true)),
                ),
                benchEntry.copy(
                    order = 1,
                    sets = listOf(
                        benchEntry.sets[1].copy(order = 0, weightKg = 67.5),
                        WorkoutSet(order = 1, weightKg = 70.0, reps = 6, completed = true),
                    ),
                ),
            ),
        )

        repository.updateFinishedWorkout(edited)

        val saved = repository.observeWorkout(original.id).first()!!
        val added = saved.exercises[0]
        val addedSet = saved.exercises[1].sets[1]
        listOf(added.id, added.sets.single().id, addedSet.id).forEach { assertNotEquals(0L, it) }
        val expected = edited.copy(
            startedAt = original.startedAt,
            finishedAt = original.finishedAt,
            exercises = listOf(
                edited.exercises[0].copy(
                    id = added.id,
                    sets = listOf(edited.exercises[0].sets.single().copy(id = added.sets.single().id)),
                ),
                edited.exercises[1].copy(sets = listOf(edited.exercises[1].sets[0], addedSet)),
            ),
        )
        assertEquals(expected, saved)
        assertEquals(70.0 to 6, addedSet.weightKg to addedSet.reps)
        assertEquals(3, db.count("workout_set"))
    }

    @Test
    fun updateFinishedWorkout_ofActiveWorkout_failsAndChangesNothing() = runTest {
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000))
        val active = repository.observeWorkout(id).first()!!

        val result = runCatching { repository.updateFinishedWorkout(active.copy(name = "Renamed")) }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(active, repository.observeWorkout(id).first())
        assertEquals(emptyList<Pair<Long, Long>>(), healthSyncQueue())
    }

    @Test
    fun deleteThenRestoreWorkout_bringsBackIdenticalWorkoutWithSameIds() = runTest {
        val original = finishedWorkout()

        repository.deleteWorkout(original.id)
        assertNull(repository.observeWorkout(original.id).first())
        repository.restoreWorkout(original)

        assertEquals(original, repository.observeWorkout(original.id).first())
        assertEquals(listOf(original), repository.observeFinishedWorkouts().first())
    }

    @Test
    fun restoreWorkout_whenAnExerciseWasDeletedMeanwhile_failsAndWritesNothing() = runTest {
        val original = finishedWorkout()
        repository.deleteWorkout(original.id)
        db.exerciseDao().deleteById(original.exercises.last().exercise.id)
        val queueAfterDelete = healthSyncQueue()
        clock.advanceBy(Duration.ofSeconds(1))

        val result = runCatching { repository.restoreWorkout(original) }

        assertTrue(result.isFailure)
        assertNull(repository.observeWorkout(original.id).first())
        assertEquals(0, db.count("workout_exercise"))
        assertEquals(queueAfterDelete, healthSyncQueue())
    }

    @Test
    fun restoreWorkout_whenTheWorkoutStillExists_failsAndChangesNothing() = runTest {
        val original = finishedWorkout()
        clock.advanceBy(Duration.ofSeconds(1))

        val result = runCatching { repository.restoreWorkout(original.copy(name = "Restored", note = "Changed")) }

        assertTrue(result.isFailure)
        assertEquals(listOf(original), repository.observeFinishedWorkouts().first())
        assertEquals(2, db.count("workout_exercise"))
        assertEquals(3, db.count("workout_set"))
        assertEquals(listOf(original.id to NOW_MILLIS), healthSyncQueue())
    }

    // Health Connect queue: finished workouts are queued on every change, the in-progress one never.

    @Test
    fun finishWorkout_queuesItForHealthConnect() = runTest {
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000))

        repository.finishWorkout(id, Instant.ofEpochMilli(5_000))

        assertEquals(listOf(id to NOW_MILLIS), healthSyncQueue())
    }

    @Test
    fun updateDeleteAndRestoreOfFinishedWorkout_queueItAgainWithGrowingVersions() = runTest {
        val original = finishedWorkout()

        repository.updateFinishedWorkout(original.copy(note = "Edited"))
        assertEquals(listOf(original.id to NOW_MILLIS + 1), healthSyncQueue())

        repository.deleteWorkout(original.id)
        assertEquals(listOf(original.id to NOW_MILLIS + 2), healthSyncQueue())

        repository.restoreWorkout(original)
        assertEquals(listOf(original.id to NOW_MILLIS + 3), healthSyncQueue())
    }

    @Test
    fun changesToTheActiveWorkout_andDiscardingIt_doNotQueueIt() = runTest {
        val benchId = insertExercise("Bench Press").id
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000))
        val entry = repository.addExercise(id, benchId)
        val setId = repository.addSet(entry, WorkoutSet(order = 0, weightKg = 60.0, reps = 10))
        repository.updateSet(WorkoutSet(id = setId, order = 0, weightKg = 62.5, reps = 10, completed = true))
        repository.deleteSet(setId)
        repository.removeExercise(entry)

        repository.deleteWorkout(id)

        assertEquals(emptyList<Pair<Long, Long>>(), healthSyncQueue())
    }

    @Test
    fun addExercisesWithEmptySet_addsEachWithOneEmptySet_inGivenOrder() = runTest {
        val benchId = insertExercise("Bench Press").id
        val squatId = insertExercise("Squat").id
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000))

        repository.addExercisesWithEmptySet(id, listOf(squatId, benchId, squatId))

        val exercises = repository.observeWorkout(id).first()!!.exercises
        assertEquals(listOf("Squat", "Bench Press", "Squat"), exercises.map { it.exercise.name })
        assertEquals(listOf(1, 1, 1), exercises.map { it.sets.size })
        assertEquals(listOf(WorkoutSet(id = exercises[0].sets[0].id, order = 0)), exercises[0].sets)
    }

    @Test
    fun addExercisesWithEmptySet_failingInTheMiddle_writesNothing() = runTest {
        val benchId = insertExercise("Bench Press").id
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000))

        runCatching { repository.addExercisesWithEmptySet(id, listOf(benchId, UNKNOWN_EXERCISE_ID)) }
            .also { assertTrue(it.isFailure) }

        assertEquals(0, db.count("workout_exercise"))
        assertEquals(0, db.count("workout_set"))
    }

    @Test
    fun finishWorkoutKeepingCompletedSets_dropsNotCompletedSetsAndSetlessExercises_finishesAndQueues() = runTest {
        val id = activeWorkoutWithMixedSets()

        repository.finishWorkoutKeepingCompletedSets(id, Instant.ofEpochMilli(5_000))

        val workout = repository.observeWorkout(id).first()!!
        assertEquals(Instant.ofEpochMilli(5_000), workout.finishedAt)
        assertEquals(listOf("Bench Press"), workout.exercises.map { it.exercise.name })
        assertEquals(listOf(true), workout.exercises.single().sets.map { it.completed })
        assertEquals(listOf(id to NOW_MILLIS), healthSyncQueue())
    }

    @Test
    fun finishWorkoutKeepingCompletedSets_failingAtTheEnd_writesNothing() = runTest {
        val id = activeWorkoutWithMixedSets()
        val before = repository.observeWorkout(id).first()
        failOn("BEFORE UPDATE ON workout")

        runCatching { repository.finishWorkoutKeepingCompletedSets(id, Instant.ofEpochMilli(5_000)) }
            .also { assertTrue(it.isFailure) }

        assertEquals(before, repository.observeWorkout(id).first())
        assertEquals(emptyList<Pair<Long, Long>>(), healthSyncQueue())
    }

    @Test
    fun createWorkoutFromRoutine_createsNamedWorkoutWithExercisesAndEmptySets() = runTest {
        val bench = insertExercise("Bench Press")
        val squat = insertExercise("Squat")
        val routine = Routine(
            name = "Push Day",
            exercises = listOf(
                RoutineExercise(exercise = bench, order = 0, targetSets = 2, targetReps = 8, restSec = 120),
                RoutineExercise(exercise = squat, order = 1, targetSets = 1),
            ),
        )

        val id = repository.createWorkoutFromRoutine(Instant.ofEpochMilli(1_000), routine)

        val workout = repository.observeWorkout(id).first()!!
        assertEquals("Push Day", workout.name)
        assertEquals(listOf("Bench Press", "Squat"), workout.exercises.map { it.exercise.name })
        assertEquals(listOf(8 to 120, null to null), workout.exercises.map { it.targetReps to it.restSec })
        assertEquals(listOf(2, 1), workout.exercises.map { it.sets.size })
    }

    @Test
    fun createWorkoutFromRoutine_failingInTheMiddle_writesNothing() = runTest {
        val bench = insertExercise("Bench Press")
        val routine = Routine(
            name = "Push Day",
            exercises = listOf(
                RoutineExercise(exercise = bench, order = 0, targetSets = 2),
                RoutineExercise(exercise = bench.copy(id = UNKNOWN_EXERCISE_ID), order = 1, targetSets = 1),
            ),
        )

        runCatching { repository.createWorkoutFromRoutine(Instant.ofEpochMilli(1_000), routine) }
            .also { assertTrue(it.isFailure) }

        assertEquals(0, db.count("workout"))
        assertEquals(0, db.count("workout_exercise"))
        assertEquals(0, db.count("workout_set"))
    }

    /** Bench Press (completed + not completed set) and Squat (only a not completed set), in progress. */
    private suspend fun activeWorkoutWithMixedSets(): Long {
        val benchId = insertExercise("Bench Press").id
        val squatId = insertExercise("Squat").id
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000))
        val benchEntry = repository.addExercise(id, benchId)
        repository.addSet(benchEntry, WorkoutSet(order = 0, weightKg = 60.0, reps = 10, completed = true))
        repository.addSet(benchEntry, WorkoutSet(order = 0, weightKg = 60.0, reps = 10))
        val squatEntry = repository.addExercise(id, squatId)
        repository.addSet(squatEntry, WorkoutSet(order = 0, weightKg = 100.0, reps = 5))
        return id
    }

    /** Makes the matching write fail inside the transaction, e.g. `BEFORE UPDATE ON workout`. */
    private fun failOn(event: String) {
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_test $event BEGIN SELECT RAISE(ABORT, 'forced failure'); END",
        )
    }

    /** `workoutId to version` of the Health Connect queue rows. */
    private suspend fun healthSyncQueue() =
        db.healthSyncQueueDao().observe().first().map { it.workoutId to it.version }

    private suspend fun insertExercise(name: String): Exercise {
        val entity = exerciseEntity(name)
        return entity.copy(id = db.exerciseDao().insert(entity)).toDomain()
    }

    /** Bench Press (2 sets) and Squat (1 set), finished; same data as in FakeWorkoutRepositoryTest. */
    private suspend fun finishedWorkout(): Workout {
        val benchId = insertExercise("Bench Press").id
        val squatId = insertExercise("Squat").id
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000), name = "Push")
        val benchEntry = repository.addExercise(id, benchId)
        repository.addSet(benchEntry, WorkoutSet(order = 0, weightKg = 60.0, reps = 10, completed = true))
        repository.addSet(benchEntry, WorkoutSet(order = 0, weightKg = 65.0, reps = 8, completed = true))
        val squatEntry = repository.addExercise(id, squatId, targetReps = 5, restSec = 180)
        repository.addSet(squatEntry, WorkoutSet(order = 0, weightKg = 100.0, reps = 5, completed = true))
        repository.finishWorkout(id, Instant.ofEpochMilli(5_000))
        return repository.observeWorkout(id).first()!!
    }

    private companion object {
        const val NOW_MILLIS = 9_000_000L
        const val UNKNOWN_EXERCISE_ID = 9_999L
    }
}
