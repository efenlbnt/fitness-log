import Domain
import Foundation
import TestSupport
import Testing

@testable import UI

/// Süre girişi (spec §5): dakika + saniye alanları, `durationSec = dakika × 60 + saniye`.
extension ActiveWorkoutViewModelStateTests {
    @Test func minutesAndSecondsAreSavedAsTheirSumOnEveryChange() async throws {
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [addPlank()])
        defer { observation.cancel() }
        let setId = try #require(firstSet(viewModel)?.id)

        viewModel.onEvent(.setTextChanged(setId: setId, field: .minutes, text: "1"))
        await viewModel.lastWrite?.value
        #expect(try await storedSet(id: setId)?.durationSec == 60)

        viewModel.onEvent(.setTextChanged(setId: setId, field: .seconds, text: "30"))
        await viewModel.lastWrite?.value
        #expect(try await storedSet(id: setId)?.durationSec == 90)

        // Saniye 59'u aşabilir; olduğu gibi toplanır ve yazılan metin yazarken değiştirilmez.
        viewModel.onEvent(.setTextChanged(setId: setId, field: .seconds, text: "90"))
        await viewModel.lastWrite?.value
        #expect(try await storedSet(id: setId)?.durationSec == 150)
        #expect(viewModel.inputs[setId]?.minutes == "1")
        #expect(viewModel.inputs[setId]?.seconds == "90")

        // İki alan da boşalınca değer yok.
        viewModel.onEvent(.setTextChanged(setId: setId, field: .minutes, text: ""))
        viewModel.onEvent(.setTextChanged(setId: setId, field: .seconds, text: ""))
        await viewModel.lastWrite?.value
        #expect(try await storedSet(id: setId) == WorkoutSet(id: setId, position: 0))
    }

    @Test(arguments: [("", "90", 90, "1", "30"), ("2", "", 120, "2", "0"), ("", "45", 45, "", "45")])
    func completingRewritesTheFieldsNormalized(
        minutes: String, seconds: String, durationSec: Int, shownMinutes: String, shownSeconds: String
    ) async throws {
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [addPlank()])
        defer { observation.cancel() }
        let setId = try #require(firstSet(viewModel)?.id)
        viewModel.onEvent(.setTextChanged(setId: setId, field: .minutes, text: minutes))
        viewModel.onEvent(.setTextChanged(setId: setId, field: .seconds, text: seconds))

        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(
            try await storedSet(id: setId)
                == WorkoutSet(id: setId, position: 0, durationSec: durationSec, completed: true))
        #expect(viewModel.inputs[setId]?.minutes == shownMinutes)
        #expect(viewModel.inputs[setId]?.seconds == shownSeconds)
    }

    @Test func completingWithBothFieldsEmptyUsesTheHintSplitIntoBothFields() async throws {
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [addPlankWithPrevious(durationSec: 90)])
        defer { observation.cancel() }
        try await eventually { firstSet(viewModel)?.hint?.durationSec == 90 }
        let setId = try #require(firstSet(viewModel)?.id)

        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(
            try await storedSet(id: setId) == WorkoutSet(id: setId, position: 0, durationSec: 90, completed: true))
        #expect(viewModel.inputs[setId]?.minutes == "1")
        #expect(viewModel.inputs[setId]?.seconds == "30")
    }

    /// İpucu yalnızca iki alan da boşken uygulanır: biri doluysa boş olan 0'dır.
    @Test func completingWithOneFieldFilledDoesNotUseTheHint() async throws {
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [addPlankWithPrevious(durationSec: 90)])
        defer { observation.cancel() }
        try await eventually { firstSet(viewModel)?.hint?.durationSec == 90 }
        let setId = try #require(firstSet(viewModel)?.id)
        viewModel.onEvent(.setTextChanged(setId: setId, field: .minutes, text: "1"))

        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(
            try await storedSet(id: setId) == WorkoutSet(id: setId, position: 0, durationSec: 60, completed: true))
        #expect(viewModel.inputs[setId]?.minutes == "1")
        #expect(viewModel.inputs[setId]?.seconds == "0")
    }

    /// Toplam 0 geçerli süre değildir: ipucu olsa bile tamamlanmaz, süre (iki alan birlikte) eksik işaretlenir.
    @Test(arguments: [("0", ""), ("", "0"), ("0", "0")])
    func completingWithAZeroTotalIsRejectedAndMarksTheDuration(minutes: String, seconds: String) async throws {
        let viewModel = makeViewModel()
        let observation = try await activeSession(viewModel, picking: [addPlankWithPrevious(durationSec: 90)])
        defer { observation.cancel() }
        try await eventually { firstSet(viewModel)?.hint?.durationSec == 90 }
        let setId = try #require(firstSet(viewModel)?.id)
        viewModel.onEvent(.setTextChanged(setId: setId, field: .minutes, text: minutes))
        viewModel.onEvent(.setTextChanged(setId: setId, field: .seconds, text: seconds))

        viewModel.onEvent(.completeTapped(setId: setId))
        await viewModel.lastWrite?.value

        #expect(firstSet(viewModel)?.missingFields == [.duration])
        #expect(firstSet(viewModel)?.completed == false)
        #expect(try await storedSet(id: setId) == WorkoutSet(id: setId, position: 0))
        #expect(viewModel.inputs[setId]?.minutes == minutes)
        #expect(viewModel.inputs[setId]?.seconds == seconds)
        #expect(restTimer.state == nil)

        // Alanlardan biri düzenlenince işaret kalkar.
        viewModel.onEvent(.setTextChanged(setId: setId, field: .seconds, text: "5"))
        #expect(firstSet(viewModel)?.missingFields == [])
    }

    private func addPlank() async throws -> Int64 {
        try await addLibraryExercise("Plank", type: .duration, to: exercises)
    }

    /// Dün `durationSec` süreyle yapılmış Plank ("Önceki" ve ipucu kaynağı).
    private func addPlankWithPrevious(durationSec: Int) async throws -> Int64 {
        let plankId = try await addPlank()
        try await addFinishedWorkout(
            startedAt: now.addingTimeInterval(-86_400), exerciseId: plankId,
            sets: [completedSet(durationSec: durationSec)], to: workouts)
        return plankId
    }
}
