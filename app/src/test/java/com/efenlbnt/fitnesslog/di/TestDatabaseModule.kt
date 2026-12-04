package com.efenlbnt.fitnesslog.di

import android.content.Context
import androidx.room.Room
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.dao.ExerciseDao
import com.efenlbnt.fitnesslog.data.local.dao.HealthSyncQueueDao
import com.efenlbnt.fitnesslog.data.local.dao.RoutineDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutSetDao
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/**
 * Replaces [DatabaseModule] in `@HiltAndroidTest`s: a fresh, empty in-memory database per test (no seed data, so
 * each test inserts exactly the exercises it needs).
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FitnessLogDatabase =
        Room.inMemoryDatabaseBuilder(context, FitnessLogDatabase::class.java).build()

    @Provides
    fun provideExerciseDao(database: FitnessLogDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun provideWorkoutDao(database: FitnessLogDatabase): WorkoutDao = database.workoutDao()

    @Provides
    fun provideWorkoutSetDao(database: FitnessLogDatabase): WorkoutSetDao = database.workoutSetDao()

    @Provides
    fun provideRoutineDao(database: FitnessLogDatabase): RoutineDao = database.routineDao()

    @Provides
    fun provideHealthSyncQueueDao(database: FitnessLogDatabase): HealthSyncQueueDao = database.healthSyncQueueDao()
}
