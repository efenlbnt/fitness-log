package com.efenlbnt.fitnesslog.data.mapper

import com.efenlbnt.fitnesslog.data.local.entity.ExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetValues
import com.efenlbnt.fitnesslog.data.local.relation.WorkoutExerciseWithDetails
import com.efenlbnt.fitnesslog.data.local.relation.WorkoutWithExercises
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.Exercise
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.Workout
import com.efenlbnt.fitnesslog.domain.model.WorkoutExercise
import com.efenlbnt.fitnesslog.domain.model.WorkoutSet
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Several fields share a type (`targetReps`/`restSec`, `weightKg`/`rpe`, `reps`/`durationSec`), so a swapped
 * mapping would still compile; every field gets a distinct value here.
 */
class WorkoutMapperTest {

    private val exerciseEntity = ExerciseEntity(
        id = 4,
        name = "Plank",
        nameTr = "Plank Duruşu",
        muscleGroup = MuscleGroup.CORE,
        equipment = Equipment.BODYWEIGHT,
        type = ExerciseType.DURATION,
        isCustom = true,
        isArchived = true,
    )

    private val exercise = Exercise(
        id = 4,
        name = "Plank",
        nameTr = "Plank Duruşu",
        muscleGroup = MuscleGroup.CORE,
        equipment = Equipment.BODYWEIGHT,
        type = ExerciseType.DURATION,
        isCustom = true,
        isArchived = true,
    )

    private val setEntity = WorkoutSetEntity(
        id = 11,
        workoutExerciseId = 3,
        order = 1,
        weightKg = 82.5,
        reps = 8,
        durationSec = 45,
        rpe = 7.5,
        completed = true,
    )

    private val set = WorkoutSet(
        id = 11,
        order = 1,
        weightKg = 82.5,
        reps = 8,
        durationSec = 45,
        rpe = 7.5,
        completed = true,
    )

    @Test
    fun workoutSet_mapsEveryFieldBothWays() {
        assertEquals(set, setEntity.toDomain())
        assertEquals(setEntity, set.toEntity(workoutExerciseId = 3))
    }

    @Test
    fun workoutSetValues_carryTheValuesButNotThePosition() {
        assertEquals(
            WorkoutSetValues(id = 11, weightKg = 82.5, reps = 8, durationSec = 45, rpe = 7.5, completed = true),
            set.toValues(),
        )
    }

    @Test
    fun workout_mapsEveryFieldBothWays_andSortsExercisesAndSetsByPosition() {
        val firstSet = setEntity.copy(id = 10, order = 0, weightKg = 80.0)
        val relation = WorkoutWithExercises(
            workout = WorkoutEntity(
                id = 7,
                startedAt = Instant.ofEpochMilli(1_000),
                finishedAt = Instant.ofEpochMilli(5_000),
                note = "Felt strong",
                name = "Core Day",
            ),
            exercises = listOf(
                WorkoutExerciseWithDetails(
                    workoutExercise = workoutExerciseEntity(id = 9, order = 1),
                    exercise = exerciseEntity,
                    sets = emptyList(),
                ),
                WorkoutExerciseWithDetails(
                    workoutExercise = workoutExerciseEntity(id = 3, order = 0),
                    exercise = exerciseEntity,
                    sets = listOf(setEntity, firstSet),
                ),
            ),
        )

        val workout = relation.toDomain()

        val expected = Workout(
            id = 7,
            startedAt = Instant.ofEpochMilli(1_000),
            finishedAt = Instant.ofEpochMilli(5_000),
            note = "Felt strong",
            name = "Core Day",
            exercises = listOf(
                WorkoutExercise(
                    id = 3,
                    exercise = exercise,
                    order = 0,
                    sets = listOf(firstSet.toDomain(), set),
                    targetReps = 12,
                    restSec = 60,
                ),
                WorkoutExercise(id = 9, exercise = exercise, order = 1, targetReps = 12, restSec = 60),
            ),
        )
        assertEquals(expected, workout)
        assertEquals(relation.workout, workout.toEntity())
        assertEquals(workoutExerciseEntity(id = 3, order = 0), workout.exercises[0].toEntity(workoutId = 7))
    }

    private fun workoutExerciseEntity(id: Long, order: Int) = WorkoutExerciseEntity(
        id = id,
        workoutId = 7,
        exerciseId = 4,
        order = order,
        targetReps = 12,
        restSec = 60,
    )
}
