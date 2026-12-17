import Foundation

#if canImport(UIKit)
    import UIKit
#endif

/// Uygulamanın sistem bildirim ayarları sayfası; `swift test`'in derlendiği macOS'ta yok.
var notificationSettingsURL: URL? {
    #if canImport(UIKit)
        URL(string: UIApplication.openNotificationSettingsURLString)
    #else
        nil
    #endif
}
