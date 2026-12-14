package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.data.reminder.ReminderScheduler
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings

/** Records calls in order, e.g. `ensureScheduled(ReminderSettings(...))`. */
class FakeReminderScheduler : ReminderScheduler {

    val calls = mutableListOf<String>()

    override fun reschedule(reminder: ReminderSettings) {
        calls += "reschedule($reminder)"
    }

    override fun ensureScheduled(reminder: ReminderSettings) {
        calls += "ensureScheduled($reminder)"
    }
}
