package com.efenlbnt.fitnesslog

import android.app.Application
import com.efenlbnt.fitnesslog.data.restalarm.RestAlarmSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class FitnessLogApplication : Application() {

    @Inject
    lateinit var restAlarmSync: RestAlarmSync

    /** Lives as long as the process. */
    private val applicationScope = MainScope()

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { restAlarmSync.run() }
    }
}
