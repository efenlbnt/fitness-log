package com.efenlbnt.fitnesslog.ui.settings

import android.app.Application
import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.domain.model.ThemeMode
import com.efenlbnt.fitnesslog.domain.model.UserSettings
import com.efenlbnt.fitnesslog.domain.model.WeightUnit
import com.efenlbnt.fitnesslog.domain.repository.HealthSyncRepository
import com.efenlbnt.fitnesslog.domain.repository.SettingsRepository
import com.efenlbnt.fitnesslog.domain.repository.WorkoutExporter
import com.efenlbnt.fitnesslog.fake.FakeHealthConnectGateway
import com.efenlbnt.fitnesslog.fake.FakeHealthSyncRepository
import com.efenlbnt.fitnesslog.fake.FakeNotificationStatus
import com.efenlbnt.fitnesslog.fake.FakeSettingsRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ActionHandled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.AppLanguageRead
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.DefaultRestSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.DynamicColorToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ExportClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ExportFileChosen
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GitHubClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GrantPermissionClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.InstallClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.LanguageSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.NotificationPermissionResult
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.NotificationSettingsClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.PermissionRequestFinished
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderDayToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderTimeSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ScreenResumed
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.SyncToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ThemeModeSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.WeeklyStreakTargetSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.WeightUnitSelected
import java.io.IOException
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Robolectric only for `android.util.Log` (a failed export is logged). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val gateway = FakeHealthConnectGateway()
    private lateinit var healthSync: FakeHealthSyncRepository
    private val settingsRepository = FakeSettingsRepository()
    private val exporter = FakeWorkoutExporter()
    private val notifications = FakeNotificationStatus()
    private lateinit var viewModel: SettingsViewModel

    private val state get() = viewModel.uiState.value
    private val requestPermissions = SettingsAction.RequestHealthConnectPermissions(gateway.requiredPermissions)

    /**
     * Creates the ViewModel, keeps its state collected and, if [resumed], sends [ScreenResumed].
     *
     * @param wrapHealthSync Wraps [healthSync], e.g. to make a write fail.
     */
    private fun TestScope.createViewModel(
        syncEnabled: Boolean = false,
        resumed: Boolean = true,
        settings: SettingsRepository = settingsRepository,
        wrapHealthSync: (HealthSyncRepository) -> HealthSyncRepository = { it },
    ) {
        healthSync = FakeHealthSyncRepository(enabled = syncEnabled)
        viewModel = SettingsViewModel(
            gateway,
            wrapHealthSync(healthSync),
            settings,
            exporter,
            notifications,
            CLOCK,
            zone = { ZONE },
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        if (resumed) viewModel.onEvent(ScreenResumed)
    }

    private fun available(isSyncEnabled: Boolean, hasPermissions: Boolean) =
        HealthConnectUiState.Available(isSyncEnabled = isSyncEnabled, hasPermissions = hasPermissions)

    @Test
    fun healthConnectSection_isHiddenUntilTheScreenIsResumed() = runTest {
        createViewModel(resumed = false)
        assertNull(state.healthConnect)
        assertEquals(emptyList<String>(), gateway.calls)

        viewModel.onEvent(ScreenResumed)

        assertEquals(available(isSyncEnabled = false, hasPermissions = true), state.healthConnect)
    }

    @Test
    fun notInstalled_showsNotInstalled() = runTest {
        gateway.availability = HealthConnectAvailability.NOT_INSTALLED

        createViewModel()

        assertEquals(HealthConnectUiState.NotInstalled, state.healthConnect)
    }

    @Test
    fun notSupported_hidesTheSection_withoutAskingForPermissions() = runTest {
        gateway.availability = HealthConnectAvailability.NOT_SUPPORTED

        createViewModel()

        assertNull(state.healthConnect)
        assertEquals(listOf("availability"), gateway.calls)
    }

    @Test
    fun resume_readsPermissionsAgain_andRevokedPermissionPausesSync() = runTest {
        createViewModel(syncEnabled = true)
        assertEquals(available(isSyncEnabled = true, hasPermissions = true), state.healthConnect)

        gateway.permissionsGranted = false
        viewModel.onEvent(ScreenResumed)

        val healthConnect = state.healthConnect as HealthConnectUiState.Available
        assertTrue(healthConnect.isPaused)
        assertEquals(emptyList<Boolean>(), healthSync.setEnabledCalls)
    }

    @Test
    fun turningSyncOff_disablesIt() = runTest {
        createViewModel(syncEnabled = true)

        viewModel.onEvent(SyncToggled(false))

        assertEquals(listOf(false), healthSync.setEnabledCalls)
        assertEquals(available(isSyncEnabled = false, hasPermissions = true), state.healthConnect)
    }

    @Test
    fun turningSyncOn_withPermissions_enablesItWithoutAsking() = runTest {
        createViewModel()

        viewModel.onEvent(SyncToggled(true))

        assertEquals(listOf(true), healthSync.setEnabledCalls)
        assertEquals(available(isSyncEnabled = true, hasPermissions = true), state.healthConnect)
        assertNull(state.pendingAction)
    }

    @Test
    fun failedSyncWrite_showsTheGenericError() = runTest {
        createViewModel(
            wrapHealthSync = { fake ->
                object : HealthSyncRepository by fake {
                    override suspend fun setEnabled(enabled: Boolean) = throw IOException("disk full")
                }
            },
        )

        viewModel.onEvent(SyncToggled(true))

        assertEquals(SettingsMessage.GenericError, state.userMessage?.message)
        assertEquals(available(isSyncEnabled = false, hasPermissions = true), state.healthConnect)
    }

    @Test
    fun turningSyncOn_withoutPermissions_requestsThem_andEnablesSyncOnceAllAreGranted() = runTest {
        gateway.permissionsGranted = false
        createViewModel()

        viewModel.uiState.test {
            assertEquals(available(isSyncEnabled = false, hasPermissions = false), awaitItem().healthConnect)

            viewModel.onEvent(SyncToggled(true))
            assertEquals(requestPermissions, awaitItem().pendingAction)
            assertEquals(emptyList<Boolean>(), healthSync.setEnabledCalls)

            viewModel.onEvent(ActionHandled)
            assertNull(awaitItem().pendingAction)

            gateway.permissionsGranted = true
            viewModel.onEvent(PermissionRequestFinished)
            assertEquals(available(isSyncEnabled = true, hasPermissions = true), expectMostRecentItem().healthConnect)
        }
        assertEquals(listOf(true), healthSync.setEnabledCalls)
    }

    /** Acceptance criterion: the app keeps working when the permission is denied. */
    @Test
    fun deniedPermission_showsAMessage_andLeavesSyncOff() = runTest {
        gateway.permissionsGranted = false
        createViewModel()

        repeat(2) {
            viewModel.onEvent(SyncToggled(true))
            viewModel.onEvent(ActionHandled)
            viewModel.onEvent(PermissionRequestFinished)

            assertEquals(SettingsMessage.HealthConnectPermissionDenied, state.userMessage?.message)
            assertEquals(available(isSyncEnabled = false, hasPermissions = false), state.healthConnect)
            viewModel.onEvent(MessageShown(state.userMessage!!.id))
            assertNull(state.userMessage)
        }
        assertEquals(emptyList<Boolean>(), healthSync.setEnabledCalls)
    }

    /**
     * The permission screen's result is not trusted (it once closed early on an emulator without reporting the
     * grant): after it returns, the permissions are read from Health Connect again.
     */
    @Test
    fun permissionRequestFinished_readsPermissionsAgain_andEnablesSyncIfGrantedMeanwhile() = runTest {
        gateway.permissionsGranted = false
        createViewModel()
        viewModel.onEvent(SyncToggled(true))
        viewModel.onEvent(ActionHandled)
        gateway.calls.clear()

        gateway.permissionsGranted = true
        viewModel.onEvent(PermissionRequestFinished)

        assertEquals(listOf("availability", "hasPermissions"), gateway.calls)
        assertEquals(listOf(true), healthSync.setEnabledCalls)
        assertEquals(available(isSyncEnabled = true, hasPermissions = true), state.healthConnect)
        assertNull(state.userMessage)
    }

    @Test
    fun pausedSync_permissionRequestEndingWithoutGrant_staysPaused_andShowsAMessage() = runTest {
        gateway.permissionsGranted = false
        createViewModel(syncEnabled = true)

        viewModel.onEvent(GrantPermissionClicked)
        viewModel.onEvent(ActionHandled)
        viewModel.onEvent(PermissionRequestFinished)

        assertEquals(SettingsMessage.HealthConnectPermissionDenied, state.userMessage?.message)
        assertTrue((state.healthConnect as HealthConnectUiState.Available).isPaused)
        assertEquals(emptyList<Boolean>(), healthSync.setEnabledCalls)
    }

    @Test
    fun pausedSync_grantingPermissionAgain_enablesSyncAgain() = runTest {
        gateway.permissionsGranted = false
        createViewModel(syncEnabled = true)
        assertTrue((state.healthConnect as HealthConnectUiState.Available).isPaused)

        viewModel.onEvent(GrantPermissionClicked)
        assertEquals(requestPermissions, state.pendingAction)
        viewModel.onEvent(ActionHandled)
        gateway.permissionsGranted = true
        viewModel.onEvent(PermissionRequestFinished)

        // Enabling again queues every finished workout, so changes made while paused are written too.
        assertEquals(listOf(true), healthSync.setEnabledCalls)
        assertFalse((state.healthConnect as HealthConnectUiState.Available).isPaused)
    }

    @Test
    fun installClicked_asksToOpenThePlayStore_untilHandled() = runTest {
        gateway.availability = HealthConnectAvailability.NOT_INSTALLED
        createViewModel()

        viewModel.onEvent(InstallClicked)
        assertEquals(SettingsAction.OpenHealthConnectInstall, state.pendingAction)

        viewModel.onEvent(ActionHandled)
        assertNull(state.pendingAction)
    }

    // --- Preferences ---

    @Test
    fun settings_areShownOnceRead() = runTest {
        createViewModel()

        assertEquals(UserSettings(), state.settings)
    }

    @Test
    fun preferenceEvents_storeTheSettings() = runTest {
        createViewModel()

        viewModel.onEvent(WeightUnitSelected(WeightUnit.LB))
        viewModel.onEvent(ThemeModeSelected(ThemeMode.DARK))
        viewModel.onEvent(DynamicColorToggled(false))
        viewModel.onEvent(DefaultRestSelected(150))
        viewModel.onEvent(WeeklyStreakTargetSelected(3))

        val expected = UserSettings(
            weightUnit = WeightUnit.LB,
            themeMode = ThemeMode.DARK,
            dynamicColor = false,
            defaultRestSec = 150,
            weeklyStreakTargetDays = 3,
        )
        assertEquals(expected, settingsRepository.settings.value)
        assertEquals(expected, state.settings)
        assertNull(state.userMessage)
    }

    @Test
    fun failedWrite_showsTheGenericError() = runTest {
        val failing = object : SettingsRepository by settingsRepository {
            override suspend fun setWeightUnit(unit: WeightUnit) = throw IOException("disk full")
        }
        createViewModel(settings = failing)

        viewModel.onEvent(WeightUnitSelected(WeightUnit.LB))

        assertEquals(SettingsMessage.GenericError, state.userMessage?.message)
        assertEquals(WeightUnit.KG, state.settings?.weightUnit)
    }

    // --- Language ---

    @Test
    fun language_isTheOneReadByTheScreen() = runTest {
        createViewModel()
        assertEquals(AppLanguage.SYSTEM, state.language)

        viewModel.onEvent(AppLanguageRead(AppLanguage.TURKISH))

        assertEquals(AppLanguage.TURKISH, state.language)
        assertNull(state.pendingAction)
    }

    @Test
    fun selectingAnotherLanguage_showsIt_andAsksToApplyIt() = runTest {
        createViewModel()
        viewModel.onEvent(AppLanguageRead(AppLanguage.TURKISH))

        viewModel.onEvent(LanguageSelected(AppLanguage.ENGLISH))

        assertEquals(AppLanguage.ENGLISH, state.language)
        assertEquals(SettingsAction.ApplyLanguage(AppLanguage.ENGLISH), state.pendingAction)
    }

    @Test
    fun selectingALanguage_storesItsTagCopy() = runTest {
        createViewModel()
        viewModel.onEvent(AppLanguageRead(AppLanguage.SYSTEM))

        viewModel.onEvent(LanguageSelected(AppLanguage.TURKISH))
        assertEquals("tr", settingsRepository.settings.value.appLanguageTag)

        viewModel.onEvent(LanguageSelected(AppLanguage.SYSTEM))
        assertNull(settingsRepository.settings.value.appLanguageTag)
    }

    /** On Android 13+ the language can be changed in the system settings: the copy follows what is read. */
    @Test
    fun languageReadOnResume_updatesTheCopyIfItDiffers() = runTest {
        settingsRepository.setAppLanguageTag("tr")
        createViewModel()

        viewModel.onEvent(AppLanguageRead(AppLanguage.ENGLISH))
        assertEquals("en", settingsRepository.settings.value.appLanguageTag)

        viewModel.onEvent(AppLanguageRead(AppLanguage.SYSTEM))
        assertNull(settingsRepository.settings.value.appLanguageTag)
    }

    @Test
    fun languageReadOnResume_matchingTheCopy_writesNothing() = runTest {
        settingsRepository.setAppLanguageTag("en")
        var writes = 0
        val counting = object : SettingsRepository by settingsRepository {
            override suspend fun setAppLanguageTag(tag: String?) {
                writes++
                settingsRepository.setAppLanguageTag(tag)
            }
        }
        createViewModel(settings = counting)

        viewModel.onEvent(AppLanguageRead(AppLanguage.ENGLISH))

        assertEquals(0, writes)
    }

    @Test
    fun selectingTheCurrentLanguage_doesNothing() = runTest {
        createViewModel()
        viewModel.onEvent(AppLanguageRead(AppLanguage.ENGLISH))

        viewModel.onEvent(LanguageSelected(AppLanguage.ENGLISH))

        assertNull(state.pendingAction)
    }

    // --- Reminder ---

    @Test
    fun turningReminderOn_asksForTheNotificationPermissionFirst() = runTest {
        createViewModel()

        viewModel.onEvent(ReminderToggled(true))

        assertEquals(SettingsAction.RequestNotificationPermission, state.pendingAction)
        assertFalse(settingsRepository.settings.value.reminder.enabled)
    }

    @Test
    fun permissionGranted_withoutDays_enablesTheReminderOnToday() = runTest {
        createViewModel()

        viewModel.onEvent(ReminderToggled(true))
        viewModel.onEvent(ActionHandled)
        viewModel.onEvent(NotificationPermissionResult(granted = true))

        val expected = ReminderSettings(enabled = true, days = setOf(TODAY.dayOfWeek))
        assertEquals(expected, settingsRepository.settings.value.reminder)
        assertEquals(expected, state.settings?.reminder)
    }

    @Test
    fun permissionGranted_keepsTheSelectedDaysAndTime() = runTest {
        val reminder = ReminderSettings(days = setOf(DayOfWeek.MONDAY), time = LocalTime.of(7, 15))
        settingsRepository.setReminder(reminder)
        createViewModel()

        viewModel.onEvent(ReminderToggled(true))
        viewModel.onEvent(ActionHandled)
        viewModel.onEvent(NotificationPermissionResult(granted = true))

        assertEquals(reminder.copy(enabled = true), settingsRepository.settings.value.reminder)
    }

    @Test
    fun permissionDenied_leavesTheReminderOff_andOffersTheNotificationSettings() = runTest {
        createViewModel()

        viewModel.onEvent(ReminderToggled(true))
        viewModel.onEvent(ActionHandled)
        viewModel.onEvent(NotificationPermissionResult(granted = false))

        assertEquals(ReminderSettings(), settingsRepository.settings.value.reminder)
        assertEquals(SettingsMessage.NotificationPermissionDenied, state.userMessage?.message)

        viewModel.onEvent(MessageShown(state.userMessage!!.id))
        viewModel.onEvent(NotificationSettingsClicked)
        assertNull(state.userMessage)
        assertEquals(SettingsAction.OpenNotificationSettings, state.pendingAction)
    }

    @Test
    fun turningReminderOff_keepsItsDaysAndTime() = runTest {
        val reminder = ReminderSettings(enabled = true, days = setOf(DayOfWeek.FRIDAY), time = LocalTime.of(20, 0))
        settingsRepository.setReminder(reminder)
        createViewModel()

        viewModel.onEvent(ReminderToggled(false))

        assertEquals(reminder.copy(enabled = false), settingsRepository.settings.value.reminder)
        assertNull(state.pendingAction)
    }

    @Test
    fun reminderDaysAndTime_areStored() = runTest {
        settingsRepository.setReminder(ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY)))
        createViewModel()

        viewModel.onEvent(ReminderDayToggled(DayOfWeek.THURSDAY))
        viewModel.onEvent(ReminderDayToggled(DayOfWeek.MONDAY))
        viewModel.onEvent(ReminderTimeSelected(LocalTime.of(6, 45)))

        assertEquals(
            ReminderSettings(enabled = true, days = setOf(DayOfWeek.THURSDAY), time = LocalTime.of(6, 45)),
            settingsRepository.settings.value.reminder,
        )
    }

    /** Removing the last day keeps the reminder on (the screen shows a hint); nothing is scheduled without days. */
    @Test
    fun removingTheLastDay_keepsTheReminderOnWithoutDays() = runTest {
        settingsRepository.setReminder(ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY)))
        createViewModel()

        viewModel.onEvent(ReminderDayToggled(DayOfWeek.MONDAY))

        assertEquals(ReminderSettings(enabled = true, days = emptySet()), state.settings?.reminder)
    }

    // --- CSV export ---

    @Test
    fun exportClicked_asksForAFileNamedAfterToday() = runTest {
        createViewModel()

        viewModel.onEvent(ExportClicked)

        assertEquals(SettingsAction.ChooseExportFile("fitness-log-2026-12-05.csv"), state.pendingAction)
    }

    @Test
    fun exportFileChosen_writesTheWorkouts_andShowsTheCount() = runTest {
        exporter.result = { 12 }
        createViewModel()

        viewModel.onEvent(ExportFileChosen(EXPORT_URI))

        assertEquals(listOf(EXPORT_URI), exporter.uris)
        assertEquals(SettingsMessage.Exported(12), state.userMessage?.message)
    }

    @Test
    fun exportWithoutWorkouts_reportsZero() = runTest {
        exporter.result = { 0 }
        createViewModel()

        viewModel.onEvent(ExportFileChosen(EXPORT_URI))

        assertEquals(SettingsMessage.Exported(0), state.userMessage?.message)
    }

    @Test
    fun failedExport_showsTheGenericError() = runTest {
        exporter.result = { throw IOException("no space left") }
        createViewModel()

        viewModel.onEvent(ExportFileChosen(EXPORT_URI))

        assertEquals(SettingsMessage.GenericError, state.userMessage?.message)
    }

    @Test
    fun cancelledExport_showsNothing() = runTest {
        exporter.result = { throw CancellationException("cancelled") }
        createViewModel()

        viewModel.onEvent(ExportFileChosen(EXPORT_URI))

        assertNull(state.userMessage)
    }

    // --- About ---

    @Test
    fun gitHubClicked_asksToOpenTheLink() = runTest {
        createViewModel()

        viewModel.onEvent(GitHubClicked)

        assertEquals(SettingsAction.OpenGitHub, state.pendingAction)
    }

    @Test
    fun sameErrorTwiceInARow_isShownTwice() = runTest {
        exporter.result = { throw IOException("no space left") }
        createViewModel()

        viewModel.onEvent(ExportFileChosen(EXPORT_URI))
        val first = state.userMessage!!
        viewModel.onEvent(MessageShown(first.id))
        assertNull(state.userMessage)
        viewModel.onEvent(ExportFileChosen(EXPORT_URI))
        val second = state.userMessage!!

        assertEquals(SettingsMessage.GenericError, second.message)
        assertTrue(second.id != first.id)
    }

    @Test
    fun messageShown_ofAnOlderMessage_keepsTheNewerOne() = runTest {
        exporter.result = { throw IOException("no space left") }
        createViewModel()
        viewModel.onEvent(ExportFileChosen(EXPORT_URI))
        val first = state.userMessage!!
        viewModel.onEvent(ExportFileChosen(EXPORT_URI))
        val second = state.userMessage!!

        viewModel.onEvent(MessageShown(first.id))

        assertEquals(second, state.userMessage)
    }

    // --- Notifications off while the reminder is on ---

    @Test
    fun reminderOn_notificationsOff_warnsAndKeepsTheReminderOn() = runTest {
        settingsRepository.setReminder(ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY)))
        notifications.enabled = false

        createViewModel()

        assertTrue(state.reminderNotificationsOff)
        assertTrue(state.settings!!.reminder.enabled)
    }

    @Test
    fun reminderOff_notificationsOff_doesNotWarn() = runTest {
        notifications.enabled = false

        createViewModel()

        assertFalse(state.reminderNotificationsOff)
    }

    @Test
    fun reminderOn_notificationsAllowed_doesNotWarn() = runTest {
        settingsRepository.setReminder(ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY)))

        createViewModel()

        assertFalse(state.reminderNotificationsOff)
    }

    @Test
    fun resume_readsNotificationsAgain_soTheWarningFollowsTheSystemSettings() = runTest {
        settingsRepository.setReminder(ReminderSettings(enabled = true, days = setOf(DayOfWeek.MONDAY)))
        createViewModel()
        assertFalse(state.reminderNotificationsOff)

        notifications.enabled = false
        viewModel.onEvent(ScreenResumed)
        assertTrue(state.reminderNotificationsOff)

        notifications.enabled = true
        viewModel.onEvent(ScreenResumed)
        assertFalse(state.reminderNotificationsOff)
    }

    /** The settings and the Health Connect section are independent: changing one keeps the other. */
    @Test
    fun changingASetting_keepsTheHealthConnectSection() = runTest {
        createViewModel(syncEnabled = true)

        viewModel.onEvent(WeightUnitSelected(WeightUnit.LB))

        assertEquals(available(isSyncEnabled = true, hasPermissions = true), state.healthConnect)
        assertEquals(emptyList<Boolean>(), healthSync.setEnabledCalls)
    }

    private class FakeWorkoutExporter : WorkoutExporter {
        var result: suspend () -> Int = { 0 }
        val uris = mutableListOf<String>()

        override suspend fun exportCsv(destinationUri: String): Int {
            uris += destinationUri
            return result()
        }
    }

    private companion object {
        val ZONE: ZoneId = ZoneOffset.ofHours(3)

        /** 2026-12-05 in [ZONE], still 2026-12-04 in UTC. */
        val CLOCK: Clock = Clock.fixed(Instant.parse("2026-12-04T22:30:00Z"), ZoneOffset.UTC)
        val TODAY: LocalDate = LocalDate.of(2026, 12, 5)
        const val EXPORT_URI = "content://documents/document/42"
    }
}
