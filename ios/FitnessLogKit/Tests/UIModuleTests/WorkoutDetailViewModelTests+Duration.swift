import Domain
import Foundation
import TestSupport
import Testing

@testable import UI

/// Geçmiş düzenlemede süre girişi (spec §5): dakika + saniye alanları. Fikstür `WorkoutDetailViewModelTests`'te
/// (Plank 60 sn).
extension WorkoutDetailViewModelTests {
    @Test func editingOpensWithTheDurationSplitIntoMinutesAndSeconds() async throws {
        let loaded = try await makeLoadedViewModel()
        let viewModel = loaded.viewModel
        let observation = loaded.observation
        defer { observation.cancel() }

        let plankSetId = try startEditing(viewModel).exercises[1].sets[0].id

        #expect(viewModel.inputs[plankSetId]?.minutes == "1")
        #expect(viewModel.inputs[plankSetId]?.seconds == "0")
    }

    @Test(arguments: [("1", "30", 90), ("", "90", 90), ("2", "", 120), ("1", "90", 150)])
    func savingStoresMinutesTimesSixtyPlusSeconds(minutes: String, seconds: String, durationSec: Int) async throws {
        let loaded = try await makeLoadedViewModel()
        let viewModel = loaded.viewModel
        let observation = loaded.observation
        let id = loaded.workoutId
        defer { observation.cancel() }
        let plankSetId = try startEditing(viewModel).exercises[1].sets[0].id

        viewModel.onEvent(.setTextChanged(setId: plankSetId, field: .minutes, text: minutes))
        viewModel.onEvent(.setTextChanged(setId: plankSetId, field: .seconds, text: seconds))
        viewModel.onEvent(.saveTapped)
        await viewModel.lastTask?.value

        #expect(viewModel.uiState.edit == nil)
        #expect(try await stored(id)?.exercises[1].sets.map(\.durationSec) == [durationSec])

        // Yeniden açılınca düzeltilmiş gösterilir.
        let parts = SetInputFormat.durationParts(durationSec)
        _ = try startEditing(viewModel)
        #expect(viewModel.inputs[plankSetId]?.minutes == parts.minutes)
        #expect(viewModel.inputs[plankSetId]?.seconds == parts.seconds)
    }

    /// İkisi de boş ya da toplam 0: süre eksik işaretlenir (iki alan birlikte) ve hiçbir şey kaydedilmez.
    @Test(arguments: [("", ""), ("0", "0"), ("", "0")])
    func anEmptyOrZeroDurationIsMarkedAndNotSaved(minutes: String, seconds: String) async throws {
        let loaded = try await makeLoadedViewModel()
        let viewModel = loaded.viewModel
        let observation = loaded.observation
        let id = loaded.workoutId
        defer { observation.cancel() }
        let original = try #require(try await stored(id))
        let plankSetId = try startEditing(viewModel).exercises[1].sets[0].id

        viewModel.onEvent(.setTextChanged(setId: plankSetId, field: .minutes, text: minutes))
        viewModel.onEvent(.setTextChanged(setId: plankSetId, field: .seconds, text: seconds))
        viewModel.onEvent(.saveTapped)
        await viewModel.lastTask?.value

        #expect(viewModel.uiState.edit?.exercises[1].sets.map(\.missingFields) == [[.duration]])
        #expect(viewModel.uiState.message?.kind == .missingValues)
        #expect(try await stored(id) == original)

        // Alanlardan biri düzenlenince işaret kalkar.
        viewModel.onEvent(.setTextChanged(setId: plankSetId, field: .seconds, text: "5"))
        #expect(viewModel.uiState.edit?.exercises[1].sets.map(\.missingFields) == [[]])
    }
}
