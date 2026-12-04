package com.efenlbnt.fitnesslog.di

import com.efenlbnt.fitnesslog.data.health.HealthConnectGatewayImpl
import com.efenlbnt.fitnesslog.domain.repository.HealthConnectGateway
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class HealthConnectModule {

    @Binds
    @Singleton
    abstract fun bindHealthConnectGateway(impl: HealthConnectGatewayImpl): HealthConnectGateway
}
