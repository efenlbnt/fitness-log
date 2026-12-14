package com.efenlbnt.fitnesslog.ui.settings

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The stateless settings screen. It needs no Hilt: the debug-only tools are the footer of the connected screen. The
 * Health Connect tests leave the settings unread (`settings = null`), so that section is at the top.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsUiEvent>()
    private var licensesClicks = 0

    private fun setContent(healthConnect: HealthConnectUiState?, settings: UserSettings? = null) {
        composeRule.setContent {
            FitnessLogTheme(dynamicColor = false) {
                Surface {
                    SettingsScreen(
                        uiState = SettingsUiState(settings = settings, healthConnect = healthConnect),
                        appVersion = APP_VERSION,
                        onEvent = { events += it },
                        onLicensesClick = { licensesClicks++ },
                        showDynamicColor = true,
                    )
                }
            }
        }
    }

    private fun string(@StringRes id: Int): String =
        ApplicationProvider.getApplicationContext<Application>().getString(id)

    /** The node showing the text of [id] (in the merged tree, e.g. the whole button or switch row). */
    private fun node(@StringRes id: Int) = composeRule.onNode(hasText(string(id)))

    private val syncSwitch
        get() = composeRule.onNode(isToggleable() and hasText(string(R.string.settings_health_connect_sync_title)))

    /** Acceptance criterion: without Health Connect the setting is hidden… */
    @Test
    fun healthConnectNotSupported_hidesTheSection() {
        setContent(healthConnect = null)

        node(R.string.settings_title).assertIsDisplayed()
        node(R.string.settings_health_connect_header).assertDoesNotExist()
        syncSwitch.assertDoesNotExist()
    }

    /** …or disabled, with a way to install it. */
    @Test
    fun healthConnectNotInstalled_disablesTheSwitch_andOffersInstalling() {
        setContent(healthConnect = HealthConnectUiState.NotInstalled)

        syncSwitch.assertIsNotEnabled().assertIsOff()
        node(R.string.settings_health_connect_not_installed).assertIsDisplayed()
        node(R.string.settings_health_connect_install).performClick()

        assertEquals(listOf(SettingsUiEvent.InstallClicked), events)
    }

    @Test
    fun availableWithPermission_switchTogglesSync_andNoGrantButton() {
        setContent(healthConnect = HealthConnectUiState.Available(isSyncEnabled = false, hasPermissions = true))

        syncSwitch.assertIsEnabled().performClick()

        assertEquals(listOf(SettingsUiEvent.SyncToggled(true)), events)
        node(R.string.settings_health_connect_grant).assertDoesNotExist()
    }

    @Test
    fun pausedSync_showsPermissionNeeded_andGrantButton() {
        setContent(healthConnect = HealthConnectUiState.Available(isSyncEnabled = true, hasPermissions = false))

        node(R.string.settings_health_connect_permission_needed).assertIsDisplayed()
        node(R.string.settings_health_connect_grant).performClick()

        assertEquals(listOf(SettingsUiEvent.GrantPermissionClicked), events)
    }

    @Test
    fun allSectionHeaders_areShown() {
        setContent(
            healthConnect = HealthConnectUiState.Available(isSyncEnabled = false, hasPermissions = true),
            settings = UserSettings(),
        )

        listOf(
            R.string.settings_appearance_header,
            R.string.settings_workout_header,
            R.string.settings_reminder_header,
            R.string.settings_health_connect_header,
            R.string.settings_data_header,
            R.string.settings_about_header,
        ).forEach { header -> node(header).performScrollTo().assertIsDisplayed() }
        node(R.string.settings_dynamic_color_title).assertExists()
        composeRule.onNode(hasText(APP_VERSION)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun selectingLb_sendsTheWeightUnit() {
        setContent(healthConnect = null, settings = UserSettings())

        node(R.string.weight_unit_lb).performScrollTo().performClick()

        assertEquals(listOf(SettingsUiEvent.WeightUnitSelected(WeightUnit.LB)), events)
    }

    @Test
    fun reminderOff_hidesDaysAndTime_andTheSwitchTurnsItOn() {
        setContent(healthConnect = null, settings = UserSettings())

        node(R.string.settings_reminder_days_title).assertDoesNotExist()
        composeRule.onNode(isToggleable() and hasText(string(R.string.settings_reminder_title)))
            .performScrollTo()
            .performClick()

        assertEquals(listOf(SettingsUiEvent.ReminderToggled(true)), events)
    }

    @Test
    fun reminderOnWithoutDays_showsTheHint() {
        setContent(healthConnect = null, settings = UserSettings(reminder = ReminderSettings(enabled = true)))

        node(R.string.settings_reminder_days_title).performScrollTo().assertIsDisplayed()
        node(R.string.settings_reminder_no_days).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun exportAndLicenses_sendTheirEvents() {
        setContent(healthConnect = null, settings = UserSettings())

        node(R.string.settings_export_title).performScrollTo().performClick()
        node(R.string.settings_licenses_title).performScrollTo().performClick()

        assertEquals(listOf(SettingsUiEvent.ExportClicked), events)
        assertEquals(1, licensesClicks)
    }

    private companion object {
        const val APP_VERSION = "9.8.7"
    }
}
