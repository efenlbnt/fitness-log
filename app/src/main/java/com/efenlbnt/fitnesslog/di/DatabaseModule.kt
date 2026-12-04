package com.efenlbnt.fitnesslog.di

import android.content.Context
import androidx.room.Room
import com.efenlbnt.fitnesslog.data.local.FitnessLogDatabase
import com.efenlbnt.fitnesslog.data.local.dao.ExerciseDao
import com.efenlbnt.fitnesslog.data.local.dao.HealthSyncQueueDao
import com.efenlbnt.fitnesslog.data.local.dao.RoutineDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutDao
import com.efenlbnt.fitnesslog.data.local.dao.WorkoutSetDao
import com.efenlbnt.fitnesslog.data.local.seed.ExerciseSeedCallback
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FitnessLogDatabase =
        Room.databaseBuilder(context, FitnessLogDatabase::class.java, FitnessLogDatabase.NAME)
            .addCallback(ExerciseSeedCallback(context))
            .build()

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
