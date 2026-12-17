import SwiftUI
import UI

@main
struct FitnessLogApp: App {
    private let container = AppContainer()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            RootView(dependencies: container.dependencies)
        }
        // Yalnızca arka plandan dönüş: kontrol merkezi/uyarı gibi inactive→active geçişleri tetiklemez; açılış
        // tetikleri çalıştırıcıların kendisindedir.
        .onChange(of: scenePhase) { old, phase in
            if old == .background, phase == .active { container.appDidBecomeActive() }
        }
    }
}
