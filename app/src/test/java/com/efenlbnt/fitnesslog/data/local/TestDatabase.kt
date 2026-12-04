package com.efenlbnt.fitnesslog.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.data.local.entity.ExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.RoutineExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity
import com.efenlbnt.fitnesslog.domain.model.Equipment
import com.efenlbnt.fitnesslog.domain.model.ExerciseType
import com.efenlbnt.fitnesslog.domain.model.MuscleGroup
import java.time.Instant

/** Shared setup for Robolectric-based Room tests. */
fun inMemoryDatabase(): FitnessLogDatabase = Room
    .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), FitnessLogDatabase::class.java)
    .allowMainThreadQueries()
    .build()

/** Number of rows in [table], optionally filtered by a raw SQL [where] clause. */
fun FitnessLogDatabase.count(table: String, where: String = "1"): Int =
    query("SELECT COUNT(*) FROM $table WHERE $where", null).use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }

fun exerciseEntity(name: String, isArchived: Boolean = false) = ExerciseEntity(
    name = name,
    nameTr = null,
    muscleGroup = MuscleGroup.CHEST,
    equipment = Equipment.BARBELL,
    type = ExerciseType.WEIGHT_REPS,
    isCustom = false,
    isArchived = isArchived,
)

fun workoutEntity(startedAtMillis: Long, finishedAtMillis: Long? = null) = WorkoutEntity(
    startedAt = Instant.ofEpochMilli(startedAtMillis),
    finishedAt = finishedAtMillis?.let(Instant::ofEpochMilli),
    note = null,
    name = null,
)

fun setEntity(
    workoutExerciseId: Long,
    order: Int = 0,
    weightKg: Double? = 60.0,
    reps: Int? = 8,
    completed: Boolean = false,
) = WorkoutSetEntity(
    workoutExerciseId = workoutExerciseId,
    order = order,
    weightKg = weightKg,
    reps = reps,
    durationSec = null,
    rpe = null,
    completed = completed,
)

fun routineExerciseEntity(exerciseId: Long, order: Int, targetSets: Int = 3) = RoutineExerciseEntity(
    routineId = 0,
    exerciseId = exerciseId,
    order = order,
    targetSets = targetSets,
    targetReps = 10,
    restSec = 90,
)
