package com.efenlbnt.fitnesslog.di

import com.efenlbnt.fitnesslog.data.lifecycle.ForegroundReturns
import com.efenlbnt.fitnesslog.data.lifecycle.ProcessForegroundReturns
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
