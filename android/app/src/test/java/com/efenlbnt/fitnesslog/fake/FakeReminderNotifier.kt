package com.efenlbnt.fitnesslog.fake

import com.efenlbnt.fitnesslog.data.reminder.ReminderNotifier

/** Counts the reminder notifications that would have been shown. */
class FakeReminderNotifier : ReminderNotifier {

    var shown = 0
        private set

    override fun show() {
        shown++
    }
}
