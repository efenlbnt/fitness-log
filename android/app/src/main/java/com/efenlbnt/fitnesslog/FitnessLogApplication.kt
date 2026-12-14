package com.efenlbnt.fitnesslog

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.efenlbnt.fitnesslog.data.health.HealthConnectSyncRunner
import com.efenlbnt.fitnesslog.data.reminder.ReminderSync
import com.efenlbnt.fitnesslog.data.restalarm.RestAlarmSync
import com.efenlbnt.fitnesslog.di.ApplicationScope
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class FitnessLogApplication :
    Application(),
    Configuration.Provider {

    @Inject
    lateinit var restAlarmSync: RestAlarmSync

    @Inject
    lateinit var healthConnectSyncRunner: HealthConnectSyncRunner

    @Inject
    lateinit var reminderSync: ReminderSync

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    /** WorkManager is initialized on demand (its default initializer is removed in the manifest) with Hilt workers. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { restAlarmSync.run() }
        // Off the main thread (scope dispatcher): checking Health Connect's availability queries the package manager.
        applicationScope.launch { healthConnectSyncRunner.run() }
        applicationScope.launch { reminderSync.run() }
    }
}
