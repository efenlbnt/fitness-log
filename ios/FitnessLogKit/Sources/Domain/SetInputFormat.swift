import Foundation

/// Set alanlarına yazılan metni ayrıştırır ve değerleri alanlarda gösterilecek metne çevirir. Ayrıştırma
/// cihaz dilinden bağımsızdır (iki ondalık ayırıcı da kabul edilir). Ağırlık alanı seçili birimde (`WeightUnit`)
/// yazılır ve gösterilir; değer her zaman kg'dır.
public enum SetInputFormat {
    /// `,` veya `.` ayırıcılı, en fazla 2 ondalıklı ağırlığı ("82", "82,5", "82.25", yazarken "82,") yazıldığı
    /// birimde ayrıştırır; baştaki/sondaki boşluk yok sayılır. Geçersizse (fazla ondalık dahil) `nil`: alan bu
    /// girdiyi kabul etmemelidir. Geçerlilik birimden bağımsızdır.
    public static func parseWeight(_ text: String) -> Double? {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.wholeMatch(of: /[0-9]+([.,][0-9]{0,2})?/) != nil else { return nil }
        return Double(trimmed.replacingOccurrences(of: ",", with: "."))
    }

    /// `unit` biriminde yazılmış ağırlık (`parseWeight`) kg olarak, yuvarlanmadan ("135" lb → 61.23496995).
    public static func parseWeightKg(_ text: String, unit: WeightUnit) -> Double? {
        parseWeight(text).map(unit.toKg)
    }

    /// Pozitif tam sayı tekrarı ayrıştırır; aksi halde `nil`.
    public static func parseReps(_ text: String) -> Int? {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.wholeMatch(of: /[0-9]+/) != nil, let reps = Int(trimmed), reps > 0 else { return nil }
        return reps
    }

    /// Dakika ve saniye alanlarının metnini (yalnız rakam) saniye olarak ayrıştırır: `dakika × 60 + saniye`; boş
    /// alan 0 sayılır, saniye 59'u aşabilir ("" + "90" → 90). İkisi de boşsa, toplam 0 ise ya da metin rakam
    /// dışı karakter içeriyorsa `nil`.
    public static func parseDurationSec(minutes: String, seconds: String) -> Int? {
        guard !(minutes.isEmpty && seconds.isEmpty), let mins = durationPart(minutes), let secs = durationPart(seconds)
        else { return nil }
        let (minuteSeconds, multiplyOverflow) = mins.multipliedReportingOverflow(by: secondsPerMinute)
        let (total, addOverflow) = minuteSeconds.addingReportingOverflow(secs)
        guard !multiplyOverflow, !addOverflow, total > 0 else { return nil }
        return total
    }

    private static func durationPart(_ text: String) -> Int? {
        text.wholeMatch(of: /[0-9]*/) == nil ? nil : (text.isEmpty ? 0 : Int(text))
    }

    /// Sürenin dakika ve saniye alanlarında gösterilecek metni: 90 → "1" / "30". Dakika 0 ise dakika boştur;
    /// saniye her zaman doludur (120 → "2" / "0").
    public static func durationParts(_ seconds: Int) -> (minutes: String, seconds: String) {
        let minutes = seconds / secondsPerMinute
        return (minutes == 0 ? "" : "\(minutes)", "\(seconds % secondsPerMinute)")
    }

    /// `unit` biriminde, en fazla 2 ondalıklı, gereksiz ondalıksız ağırlık; ondalık ayırıcı `locale`'inki: "80",
    /// "82,5" (tr), "82.5" (en). 61.23496995 kg lb'de "135" olur (birim değişimi kaydırmaz).
    public static func formatWeight(_ weightKg: Double, unit: WeightUnit, locale: Locale) -> String {
        let hundredths = Int64((unit.fromKg(weightKg) * 100).rounded(.toNearestOrEven))
        let whole = hundredths / 100
        let fraction = abs(hundredths % 100)
        guard fraction != 0 else { return "\(whole)" }
        let separator = locale.decimalSeparator ?? "."
        let decimals = fraction % 10 == 0 ? "\(fraction / 10)" : (fraction < 10 ? "0\(fraction)" : "\(fraction)")
        return "\(whole)\(separator)\(decimals)"
    }

    /// Süre dakika:saniye olarak, ör. "1:30", "0:45".
    public static func formatDuration(_ seconds: Int) -> String {
        let secs = seconds % secondsPerMinute
        return "\(seconds / secondsPerMinute):\(secs < 10 ? "0" : "")\(secs)"
    }

    private static let secondsPerMinute = 60
}
