import Domain
import Foundation
import TestSupport
import Testing

@testable import UI

/// Hatırlatıcı açıkken bildirim izni yoksa uyarı (spec §10); fikstür `SettingsViewModelTests`'te.
extension SettingsViewModelTests {
    private func refreshPermission(_ viewModel: SettingsViewModel) async {
        viewModel.onEvent(.screenActive)
        await viewModel.lastNotificationRefresh?.value
    }

    @Test func enabledReminderWithDeniedPermissionKeepsTheSwitchOnAndWarns() async throws {
        settings.updateReminder { _ in ReminderSettings(isEnabled: true, days: [.monday]) }
        reminders.authorization = .denied

        try await withViewModel { viewModel in
            await refreshPermission(viewModel)

            #expect(viewModel.uiState.reminderNeedsPermission)
            #expect(viewModel.uiState.settings?.reminder.isEnabled == true)
        }
    }

    @Test func warningClearsWhenPermissionComesBackOnForeground() async throws {
        settings.updateReminder { _ in ReminderSettings(isEnabled: true, days: [.monday]) }
        reminders.authorization = .denied

        try await withViewModel { viewModel in
            await refreshPermission(viewModel)
            #expect(viewModel.uiState.reminderNeedsPermission)

            reminders.authorization = .authorized
            await refreshPermission(viewModel)

            #expect(!viewModel.uiState.reminderNeedsPermission)
            #expect(viewModel.uiState.settings?.reminder.isEnabled == true)
        }
    }

    @Test func noWarningWhenTheReminderIsOffOrPermissionWasNotAskedYet() async throws {
        reminders.authorization = .denied
        try await withViewModel { viewModel in
            await refreshPermission(viewModel)
            #expect(!viewModel.uiState.reminderNeedsPermission)
        }

        settings.updateReminder { _ in ReminderSettings(isEnabled: true, days: [.monday]) }
        reminders.authorization = .notDetermined
        try await withViewModel { viewModel in
            await refreshPermission(viewModel)
            #expect(!viewModel.uiState.reminderNeedsPermission)
        }
    }
}
