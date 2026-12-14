package com.efenlbnt.fitnesslog.data.restalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/** The single system alarm that fires [RestOverReceiver] when a rest is over. */
interface RestAlarmScheduler {

    /** `false` if exact alarms are not allowed (API 31+); alarms are then scheduled inexactly and may be late. */
    val canScheduleExactAlarms: Boolean

    /** Sets the alarm to [at], replacing any earlier one. */
    fun schedule(at: Instant)

    /** Cancels the alarm if it is set. */
    fun cancel()
}

class AlarmManagerRestAlarmScheduler @Inject constructor(
    @ApplicationContext context: Context,
) : RestAlarmScheduler {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    // Always the same PendingIntent, so a new alarm replaces the previous one.
    private val pendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, RestOverReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    override val canScheduleExactAlarms: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun schedule(at: Instant) {
        val triggerAtMillis = at.toEpochMilli()
        if (canScheduleExactAlarms) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    override fun cancel() {
        alarmManager.cancel(pendingIntent)
    }
}
