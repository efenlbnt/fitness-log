package com.efenlbnt.fitnesslog.data.reminder

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.efenlbnt.fitnesslog.domain.repository.NotificationStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Also covers the denied Android 13+ permission: the system then reports notifications as disabled. */
class SystemNotificationStatus @Inject constructor(
    @ApplicationContext private val context: Context,
) : NotificationStatus {

    override fun areEnabled(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()
}
