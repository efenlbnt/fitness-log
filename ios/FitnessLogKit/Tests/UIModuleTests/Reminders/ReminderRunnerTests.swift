import Domain
import Foundation
import Synchronization
import TestSupport
import Testing

@testable import UI

/// Çalıştırıcı, gerçek `RescheduleReminders` ve fake'lerle. Saat İstanbul'da 2026-12-07 pazartesi 10:00'da başlar;
/// hatırlatıcı pazartesi 18:00. Açılışta tek çalıştırma olur (`replaceCount == 1`), sonrakiler yalnızca tetiklerden.
@MainActor
struct ReminderRunnerTests {
    private static let timeChange = Notification.Name("ReminderRunnerTests.timeChange")

    private let calendar: Calendar
    private let now: Date
    private let clockNow: MutableNow
    private let workouts = FakeWorkoutRepository(store: InMemoryStore())
    private let scheduler = FakeReminderScheduler()
    private let settings = FakeSettingsRepository(
        initial: UserSettings(reminder: ReminderSettings(isEnabled: true, days: [.monday])))
    private let notificationCenter = NotificationCenter()

    init() throws {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = try #require(TimeZone(identifier: "Europe/Istanbul"))
        self.calendar = calendar
        now = try #require(calendar.date(from: DateComponents(year: 2026, month: 12, day: 7, hour: 10)))
        clockNow = MutableNow(now)
    }

    private func at(day: Int, hour: Int) -> Date {
        calendar.date(from: DateComponents(year: 2026, month: 12, day: day, hour: hour)) ?? .distantPast
    }

    private func startRunner() -> Task<Void, Never> {
        startRunner(makeRunner())
    }

    private func startRunner(_ runner: ReminderRunner) -> Task<Void, Never> {
        Task { await runner.run() }
    }

    private func makeRunner() -> ReminderRunner {
        let clock = AppClock { [clockNow] in clockNow.value.withLock { $0 } }
        return ReminderRunner(
            settingsRepository: settings,
            workoutRepository: workouts,
            rescheduleReminders: RescheduleReminders(
                settingsRepository: settings, workoutRepository: workouts, scheduler: scheduler, clock: clock),
            calendar: calendar,
            notificationCenter: notificationCenter,
            timeChangeNotifications: [Self.timeChange],
            readRetryDelay: .milliseconds(10)
        )
    }

    @Test func foregroundReschedulesWithTheCurrentTime() async throws {
        let runner = makeRunner()
        let task = startRunner(runner)
        defer { task.cancel() }
        try await eventually { scheduler.replaceCount == 1 }

        clockNow.value.withLock { $0 = at(day: 7, hour: 19) }
        runner.foreground()

        try await eventually { scheduler.pending == [at(day: 14, hour: 18)] }
    }

    @Test func deletingTodaysWorkoutRestoresTodaysReminderAndUndoRemovesItAgain() async throws {
        let id = try await workouts.createWorkout(startedAt: now, name: nil)
        try await workouts.finishWorkout(id: id, finishedAt: now.addingTimeInterval(60))
        let runner = startRunner()
        defer { runner.cancel() }
        try await eventually { scheduler.pending == [at(day: 14, hour: 18)] }
        let workout = try #require(try await firstFinished())

        try await workouts.deleteWorkout(id: id)
        try await eventually { scheduler.pending == [at(day: 7, hour: 18), at(day: 14, hour: 18)] }

        try await workouts.restoreWorkout(workout)
        try await eventually { scheduler.pending == [at(day: 14, hour: 18)] }
    }

    private func firstFinished() async throws -> Workout? {
        for try await finished in workouts.observeFinishedWorkouts() { return finished.first }
        return nil
    }

    @Test func schedulesOnStartAndAgainWhenTheReminderChanges() async throws {
        let runner = startRunner()
        defer { runner.cancel() }
        try await eventually { scheduler.pending == [at(day: 7, hour: 18), at(day: 14, hour: 18)] }
        #expect(scheduler.replaceCount == 1)

        settings.updateReminder { _ in ReminderSettings(isEnabled: true, days: [.tuesday], hour: 8) }

        try await eventually { scheduler.pending == [at(day: 8, hour: 8), at(day: 15, hour: 8)] }
    }

    @Test func startingAWorkoutTodayRemovesTodaysReminder() async throws {
        let runner = startRunner()
        defer { runner.cancel() }
        try await eventually { scheduler.replaceCount == 1 }

        _ = try await workouts.createWorkout(startedAt: now, name: nil)

        try await eventually { scheduler.pending == [at(day: 14, hour: 18)] }
    }

    @Test func timeChangeNotificationReschedulesWithTheCurrentTime() async throws {
        let runner = startRunner()
        defer { runner.cancel() }
        try await eventually { scheduler.replaceCount == 1 }

        clockNow.value.withLock { $0 = at(day: 7, hour: 19) }

        // Gözlemci henüz abone olmamış olabilir: koşul sağlanana kadar yeniden gönderilir.
        try await eventually {
            notificationCenter.post(name: Self.timeChange, object: nil)
            return scheduler.pending == [at(day: 14, hour: 18)]
        }
    }
}

private final class MutableNow: Sendable {
    let value: Mutex<Date>

    init(_ date: Date) {
        value = Mutex(date)
    }
}
