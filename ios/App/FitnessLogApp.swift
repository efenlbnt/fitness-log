import SwiftUI
import UI

@main
struct FitnessLogApp: App {
    private let container = AppContainer()
    @Environment(\.scenePhase) private var scenePhase
    @State private var foregroundReturn = ForegroundReturnDetector()

    var body: some Scene {
        WindowGroup {
            RootView(dependencies: container.dependencies)
        }
        // Yalnızca arka plandan dönüş (background → inactive → active dahil): kontrol merkezi/uyarı gibi
        // inactive→active geçişleri tetiklemez; açılış tetikleri çalıştırıcıların kendisindedir.
        .onChange(of: scenePhase) { _, phase in
            if foregroundReturn.phaseChanged(to: phase) { container.appDidBecomeActive() }
        }
    }
}
