package com.efenlbnt.fitnesslog.data.mapper

import com.efenlbnt.fitnesslog.data.local.entity.ExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.RoutineEntity
import com.efenlbnt.fitnesslog.data.local.entity.RoutineExerciseEntity
import com.efenlbnt.fitnesslog.data.local.relation.RoutineExerciseWithExercise
import com.efenlbnt.fitnesslog.data.local.relation.RoutineWithExercises
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise
import org.junit.Assert.assertEquals
import org.junit.Test

/** `targetSets`, `targetReps` and `restSec` are all `Int`s; each gets a distinct value so a swap would fail. */
class RoutineMapperTest {

    private val squat = ExerciseEntity(
        id = 5,
        name = "Squat",
        nameTr = "Squat (Çömelme)",
        muscleGroup = MuscleGroup.QUADS,
        equipment = Equipment.BARBELL,
        type = ExerciseType.WEIGHT_REPS,
        isCustom = false,
        isArchived = false,
    )

    @Test
    fun routine_mapsEveryFieldBothWays_andSortsExercisesByPosition() {
        val relation = RoutineWithExercises(
            routine = RoutineEntity(id = 2, name = "Leg Day", note = "Go deep"),
            exercises = listOf(
                RoutineExerciseWithExercise(routineExerciseEntity(id = 8, order = 1), squat),
                RoutineExerciseWithExercise(routineExerciseEntity(id = 6, order = 0), squat),
            ),
        )

        val routine = relation.toDomain()

        assertEquals(
            Routine(
                id = 2,
                name = "Leg Day",
                note = "Go deep",
                exercises = listOf(routineExercise(id = 6, order = 0), routineExercise(id = 8, order = 1)),
            ),
            routine,
        )
        assertEquals(relation.routine, routine.toEntity())
        assertEquals(routineExerciseEntity(id = 6, order = 0), routine.exercises[0].toEntity(routineId = 2))
    }

    private fun routineExerciseEntity(id: Long, order: Int) = RoutineExerciseEntity(
        id = id,
        routineId = 2,
        exerciseId = 5,
        order = order,
        targetSets = 4,
        targetReps = 10,
        restSec = 150,
    )

    private fun routineExercise(id: Long, order: Int) = RoutineExercise(
        id = id,
        exercise = squat.toDomain(),
        order = order,
        targetSets = 4,
        targetReps = 10,
        restSec = 150,
    )
}
