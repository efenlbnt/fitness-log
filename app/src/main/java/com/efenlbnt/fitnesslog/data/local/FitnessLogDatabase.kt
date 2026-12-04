package com.efenlbnt.fitnesslog.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.efenlbnt.fitnesslog.data.local.dao.ExerciseDao
import com.efenlbnt.fitnesslog.data.local.dao.HealthSyncQueueDao
import com.efenlbnt.fitnesslog.data.local.dao.RoutineDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutSetDao
import com.efenlbnt.fitnesslog.data.local.entity.ExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.HealthSyncQueueEntity
import com.efenlbnt.fitnesslog.data.local.entity.RoutineEntity
import com.efenlbnt.fitnesslog.data.local.entity.RoutineExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutExerciseEntity
import com.efenlbnt.fitnesslog.data.local.entity.WorkoutSetEntity

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        HealthSyncQueueEntity::class,
    ],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        // v2: workout.name, workout_exercise.target_reps and workout_exercise.rest_sec (all nullable).
        AutoMigration(from = 1, to = 2),
        // v3: health_sync_queue table.
        AutoMigration(from = 2, to = 3),
    ],
)
@TypeConverters(Converters::class)
abstract class FitnessLogDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun routineDao(): RoutineDao
    abstract fun healthSyncQueueDao(): HealthSyncQueueDao

    companion object {
        const val NAME = "fitness_log.db"
    }
}
