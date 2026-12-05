package com.efenlbnt.fitnesslog.ui.components

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppLocaleTest {

    private val turkish = Locale.forLanguageTag("tr")

    @Test
    fun followsCreatedAppCompatActivities_andIgnoresOtherActivities() {
        val appLocale = AppLocale(ApplicationProvider.getApplicationContext())
        val initial = Locale.getDefault()
        assertNotEquals(turkish, initial)
        assertEquals(initial, appLocale.locale.value)

        // Below Android 13 only AppCompat activities get the in-app language; others keep the system's.
        Robolectric.buildActivity(TurkishComponentActivity::class.java).create()
        assertEquals(initial, appLocale.locale.value)

        Robolectric.buildActivity(TurkishAppCompatActivity::class.java).create()
        assertEquals(turkish, appLocale.locale.value)
    }
}

/** Resources in Turkish, as if the in-app language had been applied to this activity. */
private fun Context.inTurkish(): Context =
    createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag("tr")) })

class TurkishComponentActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inTurkish())
}

class TurkishAppCompatActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.inTurkish())

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_FitnessLog)
        super.onCreate(savedInstanceState)
    }
}
