import SwiftUI
import Testing

@testable import UI

struct ForegroundReturnDetectorTests {
    private func results(_ phases: [ScenePhase]) -> [Bool] {
        var detector = ForegroundReturnDetector()
        return phases.map { detector.phaseChanged(to: $0) }
    }

    @Test func backgroundToActiveCounts() {
        #expect(results([.background, .active]) == [false, true])
    }

    @Test func backgroundThroughInactiveToActiveCounts() {
        #expect(results([.background, .inactive, .active]) == [false, false, true])
    }

    @Test func coldLaunchDoesNotCount() {
        #expect(results([.active]) == [false])
    }

    @Test func activeThroughInactiveToActiveDoesNotCount() {
        #expect(results([.active, .inactive, .active]) == [false, false, false])
    }

    @Test func consecutiveReturnsEachCountOnce() {
        let phases: [ScenePhase] = [.active, .inactive, .background, .inactive, .active, .inactive, .active]
        #expect(results(phases) == [false, false, false, false, true, false, false])
        #expect(
            results([.background, .inactive, .active, .background, .active]) == [false, false, true, false, true])
    }
}
