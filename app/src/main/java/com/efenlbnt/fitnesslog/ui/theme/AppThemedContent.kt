package com.efenlbnt.fitnesslog.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit

/** The defaults of [enableEdgeToEdge] for the navigation bar (three-button navigation). */
private val LIGHT_NAVIGATION_BAR_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_NAVIGATION_BAR_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

/**
 * Root of an activity's content in the user's theme (theme mode, dynamic color) and weight unit. Nothing is drawn
 * while [settings] is `null` (not read yet; the window background shows meanwhile), so the content never appears
 * in the wrong theme or unit first. The system bars follow the app's theme instead of the system's.
 */
@Composable
fun ComponentActivity.AppThemedContent(settings: UserSettings?, content: @Composable () -> Unit) {
    if (settings == null) return
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    LaunchedEffect(darkTheme) {
        // Same styles as the default enableEdgeToEdge(), but following the app's theme instead of the system's.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(LIGHT_NAVIGATION_BAR_SCRIM, DARK_NAVIGATION_BAR_SCRIM) {
                darkTheme
            },
        )
    }
    FitnessLogTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor) {
        CompositionLocalProvider(LocalWeightUnit provides settings.weightUnit, content = content)
    }
}
