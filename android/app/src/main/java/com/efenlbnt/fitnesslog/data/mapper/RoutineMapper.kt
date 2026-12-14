package com.efenlbnt.fitnesslog.data.mapper

import com.efenlbnt.fitnesslog.data.local.entity.RoutineEntity
import com.efenlbnt.fitnesslog.data.local.entity.RoutineExerciseEntity
import com.efenlbnt.fitnesslog.data.local.relation.RoutineExerciseWithExercise
import com.efenlbnt.fitnesslog.data.local.relation.RoutineWithExercises
import com.efenlbnt.fitnesslog.domain.model.Routine
import com.efenlbnt.fitnesslog.domain.model.RoutineExercise

/** Room's @Relation does not guarantee order, so exercises are sorted by position here. */
fun RoutineWithExercises.toDomain(): Routine = Routine(
    id = routine.id,
    name = routine.name,
    note = routine.note,
    exercises = exercises.map { it.toDomain() }.sortedBy { it.order },
)

fun RoutineExerciseWithExercise.toDomain(): RoutineExercise = RoutineExercise(
    id = routineExercise.id,
    exercise = exercise.toDomain(),
    order = routineExercise.order,
    targetSets = routineExercise.targetSets,
    targetReps = routineExercise.targetReps,
    restSec = routineExercise.restSec,
)

fun Routine.toEntity(): RoutineEntity = RoutineEntity(id = id, name = name, note = note)

fun RoutineExercise.toEntity(routineId: Long): RoutineExerciseEntity = RoutineExerciseEntity(
    id = id,
    routineId = routineId,
    exerciseId = exercise.id,
    order = order,
    targetSets = targetSets,
    targetReps = targetReps,
    restSec = restSec,
)
