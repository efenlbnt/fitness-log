import Domain
import Foundation
import Observation
import Synchronization
import TestSupport
import Testing

@testable import UI

/// İlerleme: gün değişince "bugün"e bağlı değerler yeniden hesaplanır (spec §8). Saat ilerletilebilir.
/// Başlangıç: 15 Aralık 2026 salı 12:00 (İstanbul); Türkçe takvimde hafta 14 Aralık pazartesi başlar.
@MainActor
struct ProgressDayChangeTests {
    private let workouts: FakeWorkoutRepository
    private let exercises: FakeExerciseRepository
    private let now = MutableNow(istanbulDate(2026, 12, 15, hour: 12))

    init() {
        let store = InMemoryStore()
        exercises = FakeExerciseRepository(store: store)
        workouts = FakeWorkoutRepository(store: store)
    }

    private func makeViewModel() -> ProgressViewModel {
        ProgressViewModel(
            repository: workouts, clock: AppClock { [now] in now.value.withLock { $0 } },
            calendar: historyCalendar(), locale: Locale(identifier: "tr_TR"))
    }

    private func thisWeekCount(_ viewModel: ProgressViewModel) -> Int? {
        guard case .loaded(let overview) = viewModel.uiState.content else { return nil }
        return overview.thisWeek.workoutCount
    }

    @Test func crossingMidnightIntoANewWeekRecomputesTheSummary() async throws {
        let benchId = try await addLibraryExercise("Bench Press", to: exercises)
        try await addFinishedWorkout(
            startedAt: istanbulDate(2026, 12, 15, hour: 7), exerciseId: benchId,
            sets: [completedSet(weightKg: 80, reps: 5)], to: workouts)
        let viewModel = makeViewModel()
        let observation = Task { await viewModel.observeWorkouts() }
        defer { observation.cancel() }
        try await eventually { thisWeekCount(viewModel) == 1 }
        let changed = Mutex(false)
        withObservationTracking {
            _ = viewModel.uiState
        } onChange: {
            changed.withLock { $0 = true }
        }

        // Pazartesi 21 Aralık 00:05: yeni hafta; veri değişmedi.
        now.value.withLock { $0 = istanbulDate(2026, 12, 21).addingTimeInterval(300) }
        viewModel.refreshDay()

        #expect(changed.withLock { $0 })
        #expect(thisWeekCount(viewModel) == 0)
    }

    @Test func refreshingWithinTheSameDayDoesNotInvalidateTheState() async throws {
        let benchId = try await addLibraryExercise("Bench Press", to: exercises)
        try await addFinishedWorkout(
            startedAt: istanbulDate(2026, 12, 15, hour: 7), exerciseId: benchId,
            sets: [completedSet(weightKg: 80, reps: 5)], to: workouts)
        let viewModel = makeViewModel()
        let observation = Task { await viewModel.observeWorkouts() }
        defer { observation.cancel() }
        try await eventually { thisWeekCount(viewModel) == 1 }
        let changed = Mutex(false)
        withObservationTracking {
            _ = viewModel.uiState
        } onChange: {
            changed.withLock { $0 = true }
        }

        now.value.withLock { $0 = istanbulDate(2026, 12, 15, hour: 20) }
        viewModel.refreshDay()

        #expect(!changed.withLock { $0 })
    }
}

/// İlerletilebilir "şimdi".
private final class MutableNow: Sendable {
    let value: Mutex<Date>

    init(_ date: Date) {
        value = Mutex(date)
    }
}
