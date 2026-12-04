package com.efenlbnt.fitnesslog.ui.settings

import app.cash.turbine.test
import com.efenlbnt.fitnesslog.domain.model.HealthConnectAvailability
import com.efenlbnt.fitnesslog.fake.FakeHealthConnectGateway
import com.efenlbnt.fitnesslog.fake.FakeHealthSyncRepository
import com.efenlbnt.fitnesslog.testutil.MainDispatcherRule
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ActionHandled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.GrantPermissionClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.InstallClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.MessageShown
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.PermissionRequestFinished
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ScreenResumed
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.SyncToggled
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

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val gateway = FakeHealthConnectGateway()
    private lateinit var healthSync: FakeHealthSyncRepository
    private lateinit var viewModel: SettingsViewModel

    private val state get() = viewModel.uiState.value
    private val requestPermissions = SettingsAction.RequestHealthConnectPermissions(gateway.requiredPermissions)

    /** Creates the ViewModel, keeps its state collected and, if [resumed], sends [ScreenResumed]. */
    private fun TestScope.createViewModel(syncEnabled: Boolean = false, resumed: Boolean = true) {
        healthSync = FakeHealthSyncRepository(enabled = syncEnabled)
        viewModel = SettingsViewModel(gateway, healthSync)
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

            assertEquals(SettingsMessage.PERMISSION_DENIED, state.userMessage)
            assertEquals(available(isSyncEnabled = false, hasPermissions = false), state.healthConnect)
            viewModel.onEvent(MessageShown)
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

        assertEquals(SettingsMessage.PERMISSION_DENIED, state.userMessage)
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
}
