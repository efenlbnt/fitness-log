package com.efenlbnt.fitnesslog.ui

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FitnessLogAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Before
    fun setUp() {
        composeRule.setContent {
            FitnessLogTheme {
                FitnessLogApp()
            }
        }
    }

    @Test
    fun startsOnWorkoutTab() {
        composeRule.onNodeWithText(string(R.string.workout_placeholder)).assertIsDisplayed()
        tab(R.string.nav_workout).assertIsSelected()
    }

    @Test
    fun clickingEachTabShowsItsScreen() {
        val tabs = listOf(
            R.string.nav_history to R.string.history_placeholder,
            R.string.nav_progress to R.string.progress_placeholder,
            R.string.nav_settings to R.string.settings_placeholder,
            R.string.nav_workout to R.string.workout_placeholder,
        )

        tabs.forEach { (label, placeholder) ->
            tab(label).performClick()

            tab(label).assertIsSelected()
            composeRule.onNodeWithText(string(placeholder)).assertIsDisplayed()
        }
    }

    // Nav bar items merge their label into a clickable node; screen titles with the same text are not clickable.
    private fun tab(@StringRes label: Int) = composeRule.onNode(hasText(string(label)) and hasClickAction())
}
