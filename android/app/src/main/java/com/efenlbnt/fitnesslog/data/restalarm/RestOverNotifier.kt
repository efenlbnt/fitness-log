package com.efenlbnt.fitnesslog.data.restalarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.efenlbnt.fitnesslog.MainActivity
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.data.locale.AppLanguageContext
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Shows and removes the "rest is over" notification. */
interface RestOverNotifier {
    fun show()

    /** Removes the notification if it is shown. */
    fun cancel()
}

class NotificationRestOverNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appLanguageContext: AppLanguageContext,
) : RestOverNotifier {

    override fun show() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val strings = appLanguageContext.get()
        createChannel(strings)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_rest)
            .setContentTitle(strings.getString(R.string.rest_alarm_notification_title))
            .setContentText(strings.getString(R.string.rest_alarm_notification_text))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    override fun cancel() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    /** Creating an existing channel again only updates its name and description (read from [strings]). */
    private fun createChannel(strings: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            strings.getString(R.string.rest_alarm_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = strings.getString(R.string.rest_alarm_channel_description)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN_MS
        }
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    /** Brings back the running [MainActivity] (no second instance), or starts it if there is none. */
    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        ),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val CHANNEL_ID = "rest_timer"
        const val NOTIFICATION_ID = 1

        /** Same two short pulses as the in-app rest timer banner: wait, on, off, on (ms). */
        val VIBRATION_PATTERN_MS = longArrayOf(0, 200, 120, 200)
    }
}
