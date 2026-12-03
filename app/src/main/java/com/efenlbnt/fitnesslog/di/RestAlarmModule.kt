package com.efenlbnt.fitnesslog.di

import com.efenlbnt.fitnesslog.data.restalarm.AlarmManagerRestAlarmScheduler
import com.efenlbnt.fitnesslog.data.restalarm.AppVisibility
import com.efenlbnt.fitnesslog.data.restalarm.DataStoreExactAlarmRationale
import com.efenlbnt.fitnesslog.data.restalarm.NotificationRestOverNotifier
import com.efenlbnt.fitnesslog.data.restalarm.ProcessAppVisibility
import com.efenlbnt.fitnesslog.data.restalarm.RestAlarmScheduler
import com.efenlbnt.fitnesslog.data.restalarm.RestOverNotifier
import com.efenlbnt.fitnesslog.domain.repository.ExactAlarmRationale
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RestAlarmModule {

    @Binds
    abstract fun bindRestAlarmScheduler(impl: AlarmManagerRestAlarmScheduler): RestAlarmScheduler

    @Binds
    abstract fun bindRestOverNotifier(impl: NotificationRestOverNotifier): RestOverNotifier

    @Binds
    abstract fun bindAppVisibility(impl: ProcessAppVisibility): AppVisibility

    @Binds
    abstract fun bindExactAlarmRationale(impl: DataStoreExactAlarmRationale): ExactAlarmRationale
}
