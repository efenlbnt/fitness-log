package com.efenlbnt.fitnesslog.data.restalarm

import java.time.Instant

/** Records calls; [alarmAt] is the alarm the system would have after them. */
class FakeRestAlarmScheduler(override var canScheduleExactAlarms: Boolean = true) : RestAlarmScheduler {

    val calls = mutableListOf<String>()
    var alarmAt: Instant? = null
        private set

    override fun schedule(at: Instant) {
        calls += "schedule($at)"
        alarmAt = at
    }

    override fun cancel() {
        calls += "cancel"
        alarmAt = null
    }
}
