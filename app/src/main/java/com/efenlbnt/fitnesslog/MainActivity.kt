package com.efenlbnt.fitnesslog

import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.ui.FitnessLogApp
import com.efenlbnt.fitnesslog.ui.theme.AppThemedContent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** An [AppCompatActivity] so that the in-app language (`AppCompatDelegate.setApplicationLocales`) applies to it. */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // No keep-on-screen condition: the settings load in milliseconds, and holding the splash screen until the
        // first composition deadlocks Compose UI tests, which wait for the first draw.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null).value
            settings?.themeMode?.let { mode -> LaunchedEffect(mode) { applyNightModeToSystem(mode) } }
            AppThemedContent(settings) { FitnessLogApp() }
        }
    }

    /**
     * Android 12+ persists the app's night mode, so from the next start on the splash screen and the window
     * background already match the app's theme. The change reaches this activity as a `uiMode` configuration change,
     * which it handles itself (manifest) instead of being recreated. Older versions only theme the Compose content.
     */
    private fun applyNightModeToSystem(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (mode) {
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }
}
