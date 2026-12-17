package com.efenlbnt.fitnesslog.di

import com.efenlbnt.fitnesslog.data.lifecycle.ProcessForegroundReturns
import com.efenlbnt.fitnesslog.domain.repository.ForegroundReturns
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AppLifecycleModule {

    @Binds
    abstract fun bindForegroundReturns(impl: ProcessForegroundReturns): ForegroundReturns
}
