import Domain
import Foundation
import TestSupport
import Testing

@testable import UI

/// Egzersiz seçicinin seçim kuralları ve set alanlarının giriş filtresi.
@MainActor
struct ExercisePickerAndSetInputTests {
    @Test func selectionKeepsOrderAndSurvivesSearch() async throws {
        let repository = FakeExerciseRepository()
        for name in ["Bench Press", "Squat", "Deadlift"] {
            _ = try await repository.addExercise(
                Exercise(name: name, muscleGroup: .quads, equipment: .barbell, type: .weightReps, isCustom: false))
        }
        let viewModel = ExercisePickerViewModel(repository: repository, locale: Locale(identifier: "en_US"))
        let observation = Task { await viewModel.observeExercises() }
        defer { observation.cancel() }
        try await eventually { viewModel.uiState.content != .loading }

        viewModel.toggle(id: 3)
        viewModel.toggle(id: 1)
        viewModel.query = "squat"
        viewModel.toggle(id: 2)
        #expect(viewModel.uiState.selectedIds == [3, 1, 2])

        viewModel.toggle(id: 1)
        #expect(viewModel.uiState.selectedIds == [3, 2])
    }

    @Test(arguments: ["", "82", "82,", "82,5", "82.25", "0"])
    func weightFieldAcceptsUpToTwoDecimals(text: String) {
        #expect(SetInputPart.weight.accepts(text))
    }

    @Test(arguments: ["82,555", "8a", ",5", "82.5.1", "-1"])
    func weightFieldRejectsInvalidInput(text: String) {
        #expect(!SetInputPart.weight.accepts(text))
    }

    @Test func repsFieldAcceptsDigitsOnly() {
        #expect(SetInputPart.reps.accepts("12"))
        #expect(!SetInputPart.reps.accepts("1.5"))
    }

    /// Spec §5 "Süre girişi": yalnız rakam, her alan en fazla 3 hane.
    @Test(arguments: [SetInputPart.minutes, .seconds])
    func minutesAndSecondsFieldsAcceptAtMostThreeDigits(part: SetInputPart) {
        #expect(part.accepts(""))
        #expect(part.accepts("0"))
        #expect(part.accepts("90"))
        #expect(part.accepts("999"))
        #expect(!part.accepts("1000"))
        #expect(!part.accepts("1:3"))
        #expect(!part.accepts("1,5"))
        #expect(part.accepted("1234", previous: "12") == "123")
    }

    @Test func rejectedEditKeepsTheLongestValidAppendOrThePreviousText() {
        // Hızlı yazımda birkaç tuş tek değişiklik olarak gelebilir.
        #expect(SetInputPart.weight.accepted("82.555", previous: "8") == "82.55")
        #expect(SetInputPart.weight.accepted("82.5", previous: "82") == "82.5")
        #expect(SetInputPart.weight.accepted("8a2", previous: "82") == "82")
        #expect(SetInputPart.reps.accepted("12x", previous: "1") == "12")
    }

    @Test func storedValuesAreShownInTheLocaleFormat() {
        let set = WorkoutSet(position: 0, weightKg: 82.5, reps: 8, durationSec: 90)

        let text = SetInputText(set, unit: .kg, locale: Locale(identifier: "tr_TR"))

        #expect(text == SetInputText(weight: "82,5", reps: "8", minutes: "1", seconds: "30"))
    }

    /// Düzeltilmiş gösterim: dakika 0 ise dakika boş; tam dakikada saniye "0"; süre yoksa ikisi de boş.
    @Test(arguments: [(90, "1", "30"), (45, "", "45"), (120, "2", "0")])
    func storedDurationIsSplitIntoMinutesAndSeconds(durationSec: Int, minutes: String, seconds: String) {
        let text = SetInputText(WorkoutSet(position: 0, durationSec: durationSec), unit: .kg, locale: .current)

        #expect(text.minutes == minutes)
        #expect(text.seconds == seconds)
        #expect(SetInputText(WorkoutSet(position: 0), unit: .kg, locale: .current) == SetInputText())
    }

    @Test(arguments: [("", "90", 90), ("1", "", 60), ("1", "30", 90), ("2", "90", 210)])
    func durationIsMinutesTimesSixtyPlusSeconds(minutes: String, seconds: String, expected: Int) {
        let text = SetInputText(minutes: minutes, seconds: seconds)

        #expect(text.durationSec == expected)
        #expect(WorkoutSet(position: 0).with(.duration, parsedFrom: text, unit: .kg).durationSec == expected)
        #expect(text.unparsableFields == [])
    }

    /// Toplamı 0 olan dolu metin ayrıştırılamaz sayılır; iki alan da boşsa değer yoktur (yalnızca eksik).
    @Test func zeroDurationIsUnparsableAndEmptyDurationIsJustMissing() {
        for (minutes, seconds) in [("0", "0"), ("0", ""), ("", "0")] {
            let text = SetInputText(minutes: minutes, seconds: seconds)
            #expect(text.durationSec == nil)
            #expect(text.unparsableFields == [.duration])
        }
        #expect(SetInputText().durationSec == nil)
        #expect(SetInputText().unparsableFields == [])
    }

    /// İpucu iki alana aynı kuralla bölünür ve yalnızca iki alan da boşken gösterilir.
    @Test func durationHintIsSplitAndShownOnlyWhileBothFieldsAreEmpty() {
        let hint = WorkoutSet(position: 0, durationSec: 90)

        let placeholders = SetInputText().durationPlaceholders(hint: hint)
        #expect(placeholders?.minutes == "1")
        #expect(placeholders?.seconds == "30")
        let short = SetInputText().durationPlaceholders(hint: WorkoutSet(position: 0, durationSec: 45))
        #expect(short?.minutes.isEmpty == true)
        #expect(short?.seconds == "45")
        #expect(SetInputText(minutes: "1", seconds: "").durationPlaceholders(hint: hint) == nil)
        #expect(SetInputText(minutes: "", seconds: "5").durationPlaceholders(hint: hint) == nil)
        #expect(SetInputText().durationPlaceholders(hint: nil) == nil)
        #expect(SetInputText().durationPlaceholders(hint: WorkoutSet(position: 0, reps: 8)) == nil)
    }

    @Test func storedWeightIsShownInTheSelectedUnit() {
        let set = WorkoutSet(position: 0, weightKg: 135 * WeightUnit.kgPerLb, reps: 8)

        let text = SetInputText(set, unit: .lb, locale: Locale(identifier: "en_US"))

        #expect(text.weight == "135")
        #expect(set.with(.weight, parsedFrom: text, unit: .lb).weightKg == 135 * WeightUnit.kgPerLb)
    }
}

extension SetInputText {
    fileprivate init(weight: String = "", reps: String = "", minutes: String, seconds: String) {
        self.init()
        self.weight = weight
        self.reps = reps
        self.minutes = minutes
        self.seconds = seconds
    }
}
