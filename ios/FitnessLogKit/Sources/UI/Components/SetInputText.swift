import Domain
import Foundation

/// Set satırındaki bir metin alanı. Süre (`SetField.duration`) iki alana yazılır: dakika ve saniye (spec §5).
enum SetInputPart: Sendable, Hashable {
    case weight
    case reps
    case minutes
    case seconds

    /// Alanın yazdığı set değeri.
    var field: SetField {
        switch self {
        case .weight: .weight
        case .reps: .reps
        case .minutes, .seconds: .duration
        }
    }
}

/// Bir set satırının alanlarındaki metin, yazıldığı gibi (ör. ayrıştırılamayan ara hal "82,"). Metnin sahibi
/// ViewModel'dir ve senkron tutulur; asenkron bir akıştan geri beslenmez (spec §11).
struct SetInputText: Equatable {
    var weight = ""
    var reps = ""
    var minutes = ""
    var seconds = ""

    init() {}

    /// Kayıtlı değerlerin alanlarda gösterilecek metni; ağırlık `unit` biriminde. Süre dakika ve saniyeye bölünür
    /// (`SetInputFormat.durationParts`): 90 → "1" / "30".
    init(_ set: WorkoutSet, unit: WeightUnit, locale: Locale) {
        weight = set.weightKg.map { SetInputFormat.formatWeight($0, unit: unit, locale: locale) } ?? ""
        reps = set.reps.map(String.init) ?? ""
        if let parts = set.durationSec.map(SetInputFormat.durationParts) {
            minutes = parts.minutes
            seconds = parts.seconds
        }
    }

    /// Dakika + saniye alanlarının süresi (`SetInputFormat.parseDurationSec(minutes:seconds:)`).
    var durationSec: Int? { SetInputFormat.parseDurationSec(minutes: minutes, seconds: seconds) }

    /// Metni boş olmayan ama bir değere ayrıştırılamayan alanlar (ör. tekrar "0", süre "0" / "0").
    var unparsableFields: Set<SetField> {
        var fields: Set<SetField> = []
        if !weight.isEmpty, SetInputFormat.parseWeight(weight) == nil { fields.insert(.weight) }
        if !reps.isEmpty, SetInputFormat.parseReps(reps) == nil { fields.insert(.reps) }
        if !(minutes.isEmpty && seconds.isEmpty), durationSec == nil { fields.insert(.duration) }
        return fields
    }

    /// Süre ipucunun dakika ve saniye alanlarındaki yer tutucuları. İpucu yalnızca iki alan da boşken uygulanır
    /// (biri doluysa boş olan 0'dır); aksi halde `nil`.
    func durationPlaceholders(hint: WorkoutSet?) -> (minutes: String, seconds: String)? {
        guard minutes.isEmpty, seconds.isEmpty else { return nil }
        return hint?.durationSec.map(SetInputFormat.durationParts)
    }

    subscript(part: SetInputPart) -> String {
        get {
            switch part {
            case .weight: weight
            case .reps: reps
            case .minutes: minutes
            case .seconds: seconds
            }
        }
        set {
            switch part {
            case .weight: weight = newValue
            case .reps: reps = newValue
            case .minutes: minutes = newValue
            case .seconds: seconds = newValue
            }
        }
    }
}

extension SetInputPart {
    /// Alanın yazım sırasında kabul ettiği metin; reddedilen girdi alana hiç yazılmaz. Ağırlık: `,`/`.` ve en
    /// fazla 2 ondalık; tekrar: rakamlar; dakika ve saniye: en fazla 3 rakam.
    func accepts(_ text: String) -> Bool {
        switch self {
        case .weight: text.isEmpty || SetInputFormat.parseWeight(text) != nil
        case .reps: text.wholeMatch(of: /[0-9]*/) != nil
        case .minutes, .seconds: text.wholeMatch(of: /[0-9]{0,3}/) != nil
        }
    }
}

extension WorkoutSet {
    /// `field` değeri `text`'teki alan metinlerinden ayrıştırılmış set (ağırlık `unit` biriminde yazılmış, kg
    /// saklanır); ayrıştırılamayan metin değeri `nil` yapar.
    func with(_ field: SetField, parsedFrom text: SetInputText, unit: WeightUnit) -> WorkoutSet {
        var set = self
        switch field {
        case .weight: set.weightKg = SetInputFormat.parseWeightKg(text.weight, unit: unit)
        case .reps: set.reps = SetInputFormat.parseReps(text.reps)
        case .duration: set.durationSec = text.durationSec
        }
        return set
    }
}
