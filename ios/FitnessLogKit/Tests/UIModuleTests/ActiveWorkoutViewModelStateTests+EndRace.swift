import Domain
import Foundation
import TestSupport
import Testing

@testable import UI

/// `ActiveWorkoutViewModel`: bitir/iptal onayından sonra, antrenman gözlemi boşalmadan basılan tik (spec §5:
/// "Finish/Discard sayacı durdurur"). Gözlem elle beslenen bir diziyle tutulur: antrenman bir kez yayılır, bittiği
/// ya da iptal edildiği hiç yayılmaz. Kurulum ve yardımcılar `ActiveWorkoutViewModelStateTests.swift`'te.
extension ActiveWorkoutViewModelStateTests {
    @Test(arguments: [ActiveWorkoutUiEvent.finishConfirmed, .discardConfirmed])
    func tickRightAfterEndingTheWorkoutStartsNoRestTimer(end: ActiveWorkoutUiEvent) async throws {
        let session = try await sessionWithHeldObservation()
        defer { session.observation.cancel() }
        let (viewModel, setId) = (session.viewModel, session.setId)

        viewModel.onEvent(end)
        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(try await storedWorkout() == nil)
        #expect(restTimer.state == nil)
    }

    @Test func tickRightAfterAFinishThatFindsNoCompletedSetsStartsTheRestTimer() async throws {
        // Onaydan sonra, bitirme yazılmadan hemen önce setler tamamlanmamış hale gelir: antrenman sürer.
        let session = try await sessionWithHeldObservation { base, workoutId in
            let workout = try await currentValue(base.observeWorkout(id: workoutId))
            for var set in workout?.exercises.flatMap(\.sets) ?? [] {
                set.completed = false
                try await base.updateSet(set)
            }
        }
        defer { session.observation.cancel() }
        let (viewModel, setId) = (session.viewModel, session.setId)

        viewModel.onEvent(.finishConfirmed)
        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.dialog == .noCompletedSets)
        #expect(try await storedSet(id: setId)?.completed == true)
        #expect(restTimer.state != nil)
    }

    @Test(arguments: [ActiveWorkoutUiEvent.finishConfirmed, .discardConfirmed])
    func tickAfterAFailedEndStartsTheRestTimer(end: ActiveWorkoutUiEvent) async throws {
        let session = try await sessionWithHeldObservation()
        defer { session.observation.cancel() }
        let (viewModel, setId) = (session.viewModel, session.setId)

        session.repository.setFailsWrites(true)
        viewModel.onEvent(end)
        await viewModel.lastWrite?.value
        #expect(viewModel.uiState.message?.kind == .genericError)

        session.repository.setFailsWrites(false)
        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(try await storedSet(id: setId)?.completed == true)
        #expect(restTimer.state != nil)
    }

    /// Bench Press'li devam eden antrenman: ilk set tamamlanmış, ikincisi (dönen id) 60 kg × 5 ile tiklenmeye
    /// hazır. ViewModel antrenmanı bir kez görür; sonraki değişiklikler ona yayılmaz. `beforeFinish` için bkz.
    /// `StubWorkoutRepository`.
    private func sessionWithHeldObservation(
        beforeFinish: (@Sendable (FakeWorkoutRepository, Int64) async throws -> Void)? = nil
    ) async throws -> HeldSession {
        let workoutId = try await StartWorkout(repository: workouts, clock: clock)()
        let workoutExerciseId = try await workouts.addExercise(
            workoutId: workoutId, exerciseId: addBenchPress(), targetReps: nil, restSec: nil)
        _ = try await workouts.addSet(
            workoutExerciseId: workoutExerciseId, set: completedSet(weightKg: 60, reps: 5))
        let setId = try await workouts.addSet(
            workoutExerciseId: workoutExerciseId, set: WorkoutSet(position: 0, weightKg: 60, reps: 5))
        let (reads, continuation) = AsyncThrowingStream<Workout?, any Error>.makeStream()
        let repository = StubWorkoutRepository(base: workouts, activeWorkout: reads, beforeFinish: beforeFinish)
        let viewModel = makeViewModel(repository: repository)
        let observation = Task { await viewModel.observeActiveWorkout() }
        continuation.yield(try await storedWorkout())
        try await eventually { active(viewModel)?.exercises.first?.sets.count == 2 }
        return HeldSession(viewModel: viewModel, observation: observation, setId: setId, repository: repository)
    }
}

private struct HeldSession {
    let viewModel: ActiveWorkoutViewModel
    let observation: Task<Void, Never>
    let setId: Int64
    let repository: StubWorkoutRepository
}
