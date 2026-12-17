package com.efenlbnt.fitnesslog.fake

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeWorkoutRepositoryTest {

    private val bench = Exercise(
        id = 1,
        name = "Bench Press",
        muscleGroup = MuscleGroup.CHEST,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
    )
    private val squat = bench.copy(id = 2, name = "Squat", muscleGroup = MuscleGroup.QUADS)
    private val deadlift = bench.copy(id = 3, name = "Deadlift", muscleGroup = MuscleGroup.BACK)

    private val repository = FakeWorkoutRepository(exercises = listOf(bench, squat))

    @Test
    fun activeWorkout_isEmittedUntilFinished_thenAppearsInHistory() = runTest {
        repository.observeActiveWorkout().test {
            assertNull(awaitItem())

            val id = repository.createWorkout(Instant.ofEpochSecond(100))
            assertEquals(id, awaitItem()?.id)

            repository.finishWorkout(id, Instant.ofEpochSecond(200))
            assertNull(awaitItem())
        }
        val history = repository.observeFinishedWorkouts().first()
        assertEquals(listOf(Instant.ofEpochSecond(200)), history.map { it.finishedAt })
    }

    @Test
    fun observeActiveWorkout_withTwoUnfinishedWorkouts_emitsMostRecentlyStarted() = runTest {
        val newer = repository.createWorkout(Instant.ofEpochSecond(300))
        repository.createWorkout(Instant.ofEpochSecond(100))

        assertEquals(newer, repository.observeActiveWorkout().first()?.id)
    }

    @Test
    fun observeFinishedWorkouts_sortsNewestFirst() = runTest {
        val older = repository.createWorkout(Instant.ofEpochSecond(100))
        repository.finishWorkout(older, Instant.ofEpochSecond(150))
        val newer = repository.createWorkout(Instant.ofEpochSecond(300))
        repository.finishWorkout(newer, Instant.ofEpochSecond(350))

        assertEquals(listOf(newer, older), repository.observeFinishedWorkouts().first().map { it.id })
    }

    @Test
    fun observeFinishedWorkouts_withEqualStartedAt_ordersByIdDescending() = runTest {
        val first = repository.createWorkout(Instant.ofEpochSecond(100))
        repository.finishWorkout(first, Instant.ofEpochSecond(150))
        val second = repository.createWorkout(Instant.ofEpochSecond(100))
        repository.finishWorkout(second, Instant.ofEpochSecond(160))

        assertEquals(listOf(second, first), repository.observeFinishedWorkouts().first().map { it.id })
    }

    @Test
    fun addExerciseAndAddSet_appendToEnd_andIgnoreGivenOrder() = runTest {
        val workoutId = repository.createWorkout(Instant.ofEpochSecond(100))
        val benchEntry = repository.addExercise(workoutId, bench.id)
        repository.addExercise(workoutId, squat.id)

        repository.addSet(benchEntry, WorkoutSet(order = 99, weightKg = 60.0, reps = 10))
        val secondSet = repository.addSet(benchEntry, WorkoutSet(order = 99, weightKg = 70.0, reps = 8))
        repository.updateSet(WorkoutSet(id = secondSet, order = 0, weightKg = 72.5, reps = 8, completed = true))

        val workout = repository.observeWorkout(workoutId).first()
        assertNotNull(workout)
        assertEquals(listOf(0 to "Bench Press", 1 to "Squat"), workout!!.exercises.map { it.order to it.exercise.name })
        val sets = workout.exercises.first().sets
        assertEquals(listOf(0, 1), sets.map { it.order })
        assertEquals(listOf(60.0, 72.5), sets.map { it.weightKg })
        assertEquals(listOf(false, true), sets.map { it.completed })
    }

    @Test
    fun deleteWorkout_removesItWithExercisesAndSets() = runTest {
        val workoutId = repository.createWorkout(Instant.ofEpochSecond(100))
        val entry = repository.addExercise(workoutId, bench.id)
        val setId = repository.addSet(entry, WorkoutSet(order = 0, reps = 5))

        repository.observeWorkout(workoutId).test {
            assertEquals(1, awaitItem()?.exercises?.size)

            repository.deleteWorkout(workoutId)
            assertNull(awaitItem())
        }
        // Ids are not reused after the cascade delete.
        val newWorkout = repository.createWorkout(Instant.ofEpochSecond(200))
        val newEntry = repository.addExercise(newWorkout, bench.id)
        assertEquals(entry + 1, newEntry)
        assertEquals(setId + 1, repository.addSet(newEntry, WorkoutSet(order = 0, reps = 5)))
    }

    @Test
    fun observePreviousSets_usesCompletedSetsOfLatestFinishedWorkoutWithAny_andIgnoresActiveWorkout() = runTest {
        suspend fun workout(startedAt: Long, finish: Boolean, vararg sets: WorkoutSet) {
            val id = repository.createWorkout(Instant.ofEpochSecond(startedAt))
            val entry = repository.addExercise(id, bench.id)
            sets.forEach { repository.addSet(entry, it) }
            if (finish) repository.finishWorkout(id, Instant.ofEpochSecond(startedAt + 50))
        }
        workout(100, finish = true, WorkoutSet(order = 0, weightKg = 50.0, reps = 10, completed = true))
        workout(
            200,
            finish = true,
            WorkoutSet(order = 0, weightKg = 60.0, reps = 8, completed = true),
            WorkoutSet(order = 0, weightKg = 65.0, reps = 6),
            WorkoutSet(order = 0, weightKg = 62.5, reps = 7, completed = true),
        )
        workout(300, finish = true, WorkoutSet(order = 0, weightKg = 70.0, reps = 5))
        workout(400, finish = false, WorkoutSet(order = 0, weightKg = 100.0, reps = 1, completed = true))

        val previous = repository.observePreviousSets(setOf(bench.id, squat.id)).first()

        assertEquals(setOf(bench.id), previous.keys)
        assertEquals(listOf(60.0 to 8, 62.5 to 7), previous.getValue(bench.id).map { it.weightKg to it.reps })
    }

    @Test
    fun createWorkoutAndAddExercise_storeNameTargetRepsAndRestSec_defaultingToNull() = runTest {
        val named = repository.createWorkout(Instant.ofEpochSecond(100), name = "Push Day")
        repository.addExercise(named, bench.id, targetReps = 8, restSec = 120)
        repository.addExercise(named, bench.id)
        val unnamed = repository.createWorkout(Instant.ofEpochSecond(200))

        val workout = repository.observeWorkout(named).first()!!
        assertEquals("Push Day", workout.name)
        assertEquals(listOf(8 to 120, null to null), workout.exercises.map { it.targetReps to it.restSec })
        assertNull(repository.observeWorkout(unnamed).first()!!.name)
    }

    // The tests below run the same scenarios as WorkoutRepositoryImplTest so that the fake stays faithful.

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
    }

    @Test
    fun updateFinishedWorkout_ofActiveWorkout_failsAndChangesNothing() = runTest {
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000))
        val active = repository.observeWorkout(id).first()!!

        val result = runCatching { repository.updateFinishedWorkout(active.copy(name = "Renamed")) }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(active, repository.observeWorkout(id).first())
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

    /** Bench Press (2 sets) and Squat (1 set), finished; same data as in WorkoutRepositoryImplTest. */
    private suspend fun finishedWorkout(): Workout {
        val id = repository.createWorkout(Instant.ofEpochMilli(1_000), name = "Push")
        val benchEntry = repository.addExercise(id, bench.id)
        repository.addSet(benchEntry, WorkoutSet(order = 0, weightKg = 60.0, reps = 10, completed = true))
        repository.addSet(benchEntry, WorkoutSet(order = 0, weightKg = 65.0, reps = 8, completed = true))
        val squatEntry = repository.addExercise(id, squat.id, targetReps = 5, restSec = 180)
        repository.addSet(squatEntry, WorkoutSet(order = 0, weightKg = 100.0, reps = 5, completed = true))
        repository.finishWorkout(id, Instant.ofEpochMilli(5_000))
        return repository.observeWorkout(id).first()!!
    }
}
