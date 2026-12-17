package com.efenlbnt.fitnesslog.domain.repository

/** Whether the system lets the app show notifications. */
interface NotificationStatus {
    /** `false` if notifications are turned off in the system settings or (Android 13+) the permission is denied. */
    fun areEnabled(): Boolean
}
