package com.efenlbnt.fitnesslog.di

import com.efenlbnt.fitnesslog.data.repository.RestTimerImpl
import com.efenlbnt.fitnesslog.domain.repository.RestTimer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TimeModule {

    @Binds
    @Singleton
    abstract fun bindRestTimer(impl: RestTimerImpl): RestTimer

    companion object {
        /** Only for instants; when a time zone is needed, read `ZoneId.systemDefault()` at that moment. */
        @Provides
        fun provideClock(): Clock = Clock.systemUTC()
    }
}
