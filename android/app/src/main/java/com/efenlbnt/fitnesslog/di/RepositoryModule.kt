package com.efenlbnt.fitnesslog.di

import com.efenlbnt.fitnesslog.data.export.CsvWorkoutExporter
import com.efenlbnt.fitnesslog.data.repository.ExerciseRepositoryImpl
import com.efenlbnt.fitnesslog.data.repository.HealthSyncRepositoryImpl
import com.efenlbnt.fitnesslog.data.repository.RoutineRepositoryImpl
import com.efenlbnt.fitnesslog.data.repository.SettingsRepositoryImpl
import com.efenlbnt.fitnesslog.data.repository.WorkoutRepositoryImpl
import com.efenlbnt.fitnesslog.domain.repository.ExerciseRepository
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import com.efenlbnt.fitnesslog.domain.repository.RoutineRepository
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutExporter
import com.efenlbnt.fitnesslog.domain.repository.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindRoutineRepository(impl: RoutineRepositoryImpl): RoutineRepository

    @Binds
    @Singleton
    abstract fun bindHealthSyncRepository(impl: HealthSyncRepositoryImpl): HealthSyncRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    abstract fun bindWorkoutExporter(impl: CsvWorkoutExporter): WorkoutExporter
}
