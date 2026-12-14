package com.efenlbnt.fitnesslog.data.restalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Notifies the end of a rest, unless the app is in the foreground where the rest timer banner already does. */
class RestOverAlarmHandler @Inject constructor(
    private val appVisibility: AppVisibility,
    private val notifier: RestOverNotifier,
) {
    fun onAlarm() {
        if (!appVisibility.isInForeground) notifier.show()
    }
}

/** Receives the alarm set by [RestAlarmScheduler]; also runs in a fresh process if the app's was killed. */
@AndroidEntryPoint
class RestOverReceiver : BroadcastReceiver() {

    @Inject
    lateinit var handler: RestOverAlarmHandler

    override fun onReceive(context: Context, intent: Intent) {
        handler.onAlarm()
    }
}
