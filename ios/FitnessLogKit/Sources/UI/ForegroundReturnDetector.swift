import SwiftUI

/// Arka plandan ön plana dönüşü sahne evresi değişimlerinden ayırır. iOS'ta dönüş `background → inactive → active`
/// olarak iki ayrı değişimdir; bu yüzden yalnızca önceki evre değil, "arka plana girildi" bilgisi tutulur.
/// Soğuk açılışı (`.background` görülmeden `.active`) ve `active → inactive → active` geçişlerini saymaz.
public struct ForegroundReturnDetector: Sendable {
    private var wasInBackground = false

    public init() {}

    /// Yeni evreyi işler; arka plandan ön plana dönüldüyse `true` döner.
    public mutating func phaseChanged(to phase: ScenePhase) -> Bool {
        switch phase {
        case .background:
            wasInBackground = true
            return false
        case .active:
            defer { wasInBackground = false }
            return wasInBackground
        default:
            return false
        }
    }
}
