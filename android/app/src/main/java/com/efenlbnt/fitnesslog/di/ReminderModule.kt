package com.efenlbnt.fitnesslog.di

import com.efenlbnt.fitnesslog.data.reminder.NotificationReminderNotifier
import com.efenlbnt.fitnesslog.data.reminder.ReminderNotifier
import com.efenlbnt.fitnesslog.data.reminder.ReminderScheduler
import com.efenlbnt.fitnesslog.data.reminder.SystemNotificationStatus
import com.efenlbnt.fitnesslog.data.reminder.WorkManagerReminderScheduler
import com.efenlbnt.fitnesslog.domain.repository.NotificationStatus
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {

    @Binds
    abstract fun bindReminderScheduler(impl: WorkManagerReminderScheduler): ReminderScheduler

    @Binds
    abstract fun bindReminderNotifier(impl: NotificationReminderNotifier): ReminderNotifier

    @Binds
    abstract fun bindNotificationStatus(impl: SystemNotificationStatus): NotificationStatus
}
