package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.domain.repository.NotificationStatus

/** [NotificationStatus] that tests switch with [enabled]. */
class FakeNotificationStatus(var enabled: Boolean = true) : NotificationStatus {
    override fun areEnabled(): Boolean = enabled
}
