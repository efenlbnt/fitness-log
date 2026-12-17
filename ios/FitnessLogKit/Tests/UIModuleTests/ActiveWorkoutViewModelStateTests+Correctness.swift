import Domain
import Foundation
import TestSupport
import Testing

@testable import UI

/// Doğruluk düzeltmeleri (spec §5): egzersiz çıkarma onayı ve yazma hatasında ekranın veritabanındaki değere dönmesi.
extension ActiveWorkoutViewModelStateTests {
    // MARK: - Egzersiz çıkarma onayı

    @Test func removingAnExerciseWithCompletedSetsAsksFirstAndRemovesOnlyAfterConfirmation() async throws {
        let benchId = try await addBenchPress()
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [benchId])
        defer { observation.cancel() }
        try completeFirstSet(viewModel)
        await viewModel.lastWrite?.value
        let exerciseId = try #require(active(viewModel)?.exercises.first?.id)

        viewModel.onEvent(.removeExerciseTapped(workoutExerciseId: exerciseId))
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.dialog == .confirmRemoveExercise(workoutExerciseId: exerciseId, completedSetCount: 1))
        #expect(active(viewModel)?.exercises.count == 1)

        viewModel.onEvent(.removeExerciseConfirmed(workoutExerciseId: exerciseId))
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.dialog == nil)
        try await eventually { active(viewModel)?.exercises.isEmpty == true }
    }

    @Test func confirmationArrivingAfterTheDialogWasDismissedStillRemovesTheExercise() async throws {
        let benchId = try await addBenchPress()
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [benchId])
        defer { observation.cancel() }
        try completeFirstSet(viewModel)
        await viewModel.lastWrite?.value
        let exerciseId = try #require(active(viewModel)?.exercises.first?.id)

        viewModel.onEvent(.removeExerciseTapped(workoutExerciseId: exerciseId))
        viewModel.onEvent(.dialogDismissed)
        viewModel.onEvent(.removeExerciseConfirmed(workoutExerciseId: exerciseId))
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.dialog == nil)
        try await eventually { active(viewModel)?.exercises.isEmpty == true }
    }

    @Test func dismissingTheRemoveExerciseDialogKeepsTheExercise() async throws {
        let benchId = try await addBenchPress()
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [benchId])
        defer { observation.cancel() }
        try completeFirstSet(viewModel)
        await viewModel.lastWrite?.value
        let exerciseId = try #require(active(viewModel)?.exercises.first?.id)

        viewModel.onEvent(.removeExerciseTapped(workoutExerciseId: exerciseId))
        viewModel.onEvent(.dialogDismissed)
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.dialog == nil)
        #expect(active(viewModel)?.exercises.count == 1)
        #expect(try await storedWorkout()?.exercises.count == 1)
    }

    @Test func removingAnExerciseWithoutCompletedSetsIsImmediate() async throws {
        let benchId = try await addBenchPress()
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [benchId])
        defer { observation.cancel() }
        let exerciseId = try #require(active(viewModel)?.exercises.first?.id)
        let setId = try #require(firstSet(viewModel)?.id)
        // Dolu ama tamamlanmamış set onay gerektirmez.
        viewModel.onEvent(.setTextChanged(setId: setId, field: .weight, text: "60"))

        viewModel.onEvent(.removeExerciseTapped(workoutExerciseId: exerciseId))
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.dialog == nil)
        try await eventually { active(viewModel)?.exercises.isEmpty == true }
    }

    // MARK: - Yazma hatasında geri dönüş

    @Test func failedValueWriteRevertsTheFieldTextAndTheSameValueCanBeWrittenAgain() async throws {
        let repository = StubWorkoutRepository(base: workouts)
        let viewModel = makeViewModel(repository: repository)
        let observation = try await activeSession(viewModel, picking: [addBenchPress()])
        defer { observation.cancel() }
        let setId = try #require(firstSet(viewModel)?.id)
        viewModel.onEvent(.setTextChanged(setId: setId, field: .weight, text: "50"))
        await viewModel.lastWrite?.value

        repository.setFailsWrites(true)
        viewModel.onEvent(.setTextChanged(setId: setId, field: .weight, text: "60"))
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.message?.kind == .genericError)
        #expect(viewModel.inputs[setId]?.weight == "50")
        #expect(try await storedSet(id: setId)?.weightKg == 50)

        repository.setFailsWrites(false)
        viewModel.onEvent(.setTextChanged(setId: setId, field: .weight, text: "60"))
        await viewModel.lastWrite?.value

        #expect(viewModel.inputs[setId]?.weight == "60")
        #expect(try await storedSet(id: setId)?.weightKg == 60)
    }

    @Test func failedCompletionRevertsTheTickAndTheFieldsAndCanBeRetried() async throws {
        let repository = StubWorkoutRepository(base: workouts)
        let viewModel = makeViewModel(repository: repository)
        let observation = try await activeSession(viewModel, picking: [addBenchPress()])
        defer { observation.cancel() }
        let setId = try #require(firstSet(viewModel)?.id)
        viewModel.onEvent(.setTextChanged(setId: setId, field: .weight, text: "60"))
        viewModel.onEvent(.setTextChanged(setId: setId, field: .reps, text: "5"))
        await viewModel.lastWrite?.value

        repository.setFailsWrites(true)
        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(viewModel.uiState.message?.kind == .genericError)
        #expect(firstSet(viewModel)?.completed == false)
        #expect(viewModel.inputs[setId]?.weight == "60")
        #expect(try await storedSet(id: setId)?.completed == false)

        repository.setFailsWrites(false)
        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(firstSet(viewModel)?.completed == true)
        #expect(try await storedSet(id: setId)?.completed == true)
    }

    @Test func failedCompletionRestoresFieldsFilledFromTheHint() async throws {
        let repository = StubWorkoutRepository(base: workouts)
        let viewModel = makeViewModel(repository: repository)
        let benchId = try await addBenchPress()
        let observation = try await activeSession(viewModel, picking: [benchId])
        defer { observation.cancel() }
        let setId = try #require(firstSet(viewModel)?.id)
        // İlk set tamamlanıp ikinci set eklenir: ikincinin ipucu ilkinin değerleridir.
        viewModel.onEvent(.setTextChanged(setId: setId, field: .weight, text: "60"))
        viewModel.onEvent(.setTextChanged(setId: setId, field: .reps, text: "5"))
        viewModel.onEvent(.completeTapped(setId: setId))
        let exerciseId = try #require(active(viewModel)?.exercises.first?.id)
        viewModel.onEvent(.addSetTapped(workoutExerciseId: exerciseId))
        await viewModel.lastWrite?.value
        try await eventually { active(viewModel)?.exercises.first?.sets.count == 2 }
        let secondId = try #require(active(viewModel)?.exercises.first?.sets.last?.id)

        repository.setFailsWrites(true)
        viewModel.onEvent(.completeTapped(setId: secondId))
        await viewModel.lastWrite?.value

        #expect(active(viewModel)?.exercises.first?.sets.last?.completed == false)
        #expect(viewModel.inputs[secondId] == SetInputText())
    }
}
