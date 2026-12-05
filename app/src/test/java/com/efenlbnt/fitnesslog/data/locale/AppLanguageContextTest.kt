package com.efenlbnt.fitnesslog.data.locale

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The SDK level is a parameter: Robolectric only has the API 37 jar here. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class AppLanguageContextTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun beforeAndroid13_withTag_stringsAreInThatLanguage() {
        val localized = localizedContext(context, "tr", Build.VERSION_CODES.S_V2)

        assertEquals("Antrenman zamanı", localized.getString(R.string.reminder_notification_title))
        assertEquals("Time to work out", context.getString(R.string.reminder_notification_title))
    }

    @Test
    fun withoutTag_orOnAndroid13_theContextIsUnchanged() {
        assertSame(context, localizedContext(context, null, Build.VERSION_CODES.S_V2))
        assertSame(context, localizedContext(context, "tr", Build.VERSION_CODES.TIRAMISU))
    }
}
