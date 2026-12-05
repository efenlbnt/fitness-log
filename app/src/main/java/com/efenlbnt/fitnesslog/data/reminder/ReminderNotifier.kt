package com.efenlbnt.fitnesslog.data.reminder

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

/** Shows the workout reminder notification. */
interface ReminderNotifier {
    /** Does nothing without the notification permission (Android 13+). */
    fun show()
}

class NotificationReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appLanguageContext: AppLanguageContext,
) : ReminderNotifier {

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
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(strings.getString(R.string.reminder_notification_title))
            .setContentText(strings.getString(R.string.reminder_notification_text))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    /** Creating an existing channel again only updates its name and description (read from [strings]). */
    private fun createChannel(strings: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            strings.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = strings.getString(R.string.reminder_channel_description)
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
        const val CHANNEL_ID = "workout_reminder"

        /** Different from the rest timer's notification id, so neither replaces the other. */
        const val NOTIFICATION_ID = 2
    }
}
