package com.efenlbnt.fitnesslog.data.restalarm

import org.junit.Assert.assertEquals
import org.junit.Test

class RestOverAlarmHandlerTest {

    private var inForeground = false
    private var shownCount = 0
    private val handler = RestOverAlarmHandler(
        appVisibility = object : AppVisibility {
            override val isInForeground get() = inForeground
        },
        notifier = object : RestOverNotifier {
            override fun show() {
                shownCount++
            }

            override fun cancel() = Unit
        },
    )

    @Test
    fun appInBackground_showsNotification() {
        inForeground = false

        handler.onAlarm()

        assertEquals(1, shownCount)
    }

    @Test
    fun appInForeground_doesNotShowNotification() {
        inForeground = true

        handler.onAlarm()

        assertEquals(0, shownCount)
    }
}
