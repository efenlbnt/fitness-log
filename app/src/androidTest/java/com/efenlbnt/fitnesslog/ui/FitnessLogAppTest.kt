package com.efenlbnt.fitnesslog.ui

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.efenlbnt.fitnesslog.MainActivity
import com.efenlbnt.fitnesslog.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Bottom bar navigation of the real app. The screens use `hiltViewModel()`, so the test starts [MainActivity]
 * in the app's own Hilt graph. It only reads data, and checks the workout and history tabs by their titles, which
 * are shown whatever is stored on the device.
 */
@RunWith(AndroidJUnit4::class)
class FitnessLogAppTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun string(@StringRes id: Int): String = composeRule.activity.getString(id)

    @Test
    fun startsOnWorkoutTab() {
        workoutTitle().assertIsDisplayed()
        tab(R.string.nav_workout).assertIsSelected()
    }

    @Test
    fun clickingEachTabShowsItsScreen() {
        val tabs = listOf(
            R.string.nav_history to R.string.history_title,
            R.string.nav_progress to R.string.progress_placeholder,
            R.string.nav_settings to R.string.settings_placeholder,
        )

        tabs.forEach { (label, content) ->
            tab(label).performClick()

            tab(label).assertIsSelected()
            // Not clickable: the history title has the same text as its tab.
            composeRule.onNode(hasText(string(content)) and !hasClickAction()).assertIsDisplayed()
        }

        tab(R.string.nav_workout).performClick()
        tab(R.string.nav_workout).assertIsSelected()
        workoutTitle().assertIsDisplayed()
    }

    // Nav bar items merge their label into a clickable node; screen titles with the same text are not clickable.
    private fun tab(@StringRes label: Int) = composeRule.onNode(hasText(string(label)) and hasClickAction())

    private fun workoutTitle() = composeRule.onNode(hasText(string(R.string.workout_title)) and !hasClickAction())
}
