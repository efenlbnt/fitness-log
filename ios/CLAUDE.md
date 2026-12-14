# Fitness Log — iOS

Bu dosya `ios/` klasörünün platform kurallarıdır. Rol, çalışma protokolü, ekip, platform eşliği, kodlama ilkeleri ve sürüm kuralları repo kökündeki `../CLAUDE.md`'dedir; önce onu oku. **Bu dosyadaki ve `ios/docs/` altındaki yollar `ios/` klasörüne göredir.**

Ortak dosyalar: ürün davranışı `../docs/PRODUCT-SPEC.md` · backlog `../docs/BACKLOG.md` (tek dosya, iki platform) · Android sürümü `../android/`.

## Proje
Swift + SwiftUI ile yazılmış, offline-first bir iOS antrenman günlüğü. Yayınlanmış Android uygulamasının (**Fitness Log v1.0.0**, `../android/`, Kotlin + Compose) **yerel iOS karşılığıdır**: aynı ürün, aynı davranış kuralları, iOS'un kendi araçlarıyla. Kullanıcı egzersiz kütüphanesinden seçim yapar, antrenman sırasında set/tekrar/ağırlık kaydeder, dinlenme sayacı kullanır, rutin (şablon) oluşturur ve ilerlemesini grafiklerde görür (kişisel rekorlar, tahmini 1RM, haftalık hacim). Tamamlanan antrenmanlar HealthKit'e (Apple Sağlık) yazılır.

## Davranışın tek kaynağı
- **`../docs/PRODUCT-SPEC.md`**: bütün ürün kararlarının platformdan bağımsız hali (ayrıntı kök `CLAUDE.md`'de).
- **`docs/ANDROID-PARITY.md`**: Android'deki her kararın/teknolojinin iOS karşılığı veya neden uygulanmadığı. Yeni bir eşleme kararı alınınca buraya da işlenir.
- Android kaynak kodu ve dokümanları `../android/` altında (plan dosyaları `../android/docs/plan/`, seed `../android/app/src/main/assets/exercises.json`): bir kuralın ayrıntısı spec'te yetersizse ajanlar oradaki kodu ve testleri **okuyabilir**; iOS ajanları oraya yazmaz.

## Teknoloji yığını
- Swift 6 (strict concurrency), SwiftUI, `NavigationStack` (tip güvenli `Hashable` rotalar), `TabView`
- Mimari: Clean Architecture (Data / Domain / UI) + MVVM, tek yönlü veri akışı (`@Observable` ViewModel, `UiState` + `UiEvent`)
- Modüller: XcodeGen ile üretilen proje + yerel Swift paketi `FitnessLogKit` (`Domain`, `DataLayer`, `UI` hedefleri; test hedefleri `DomainTests`, `DataLayerTests`, `UIModuleTests`); uygulama hedefi yalnızca kompozisyon kökü
- DI: elle kompozisyon kökü (`AppContainer`) + SwiftUI `Environment` · Asenkron: async/await + `AsyncSequence`
- Veri: GRDB (SQLite, sürümlü migration'lar) + `UserDefaults` (ayarlar)
- Grafik: Swift Charts · Bildirim: `UserNotifications` (dinlenme sayacı, hatırlatıcı) · HealthKit
- Test: Swift Testing (birim) + XCTest/XCUITest (UI akışları), in-memory GRDB, fake repository'ler
- Kalite: SwiftLint + swift-format, GitHub Actions (macOS runner: build + test + lint)

## Komutlar
```bash
xcodegen generate                                   # .xcodeproj üret (project.yml'den)
swift test --package-path FitnessLogKit             # paket testleri (macOS'ta, simülatörsüz, hızlı)
xcodebuild -scheme FitnessLog -destination 'platform=iOS Simulator,name=iPhone 17' build
xcodebuild -scheme FitnessLog -destination 'platform=iOS Simulator,name=iPhone 17' test    # XCUITest + paket testleri
swiftlint lint --strict && xcrun swift-format lint --strict --recursive App FitnessLogKit/Sources FitnessLogKit/Tests FitnessLogKit/Package.swift FitnessLogUITests   # lint
```
(Komutlar `ios/` klasöründen çalıştırılır. Xcode 27.2, iOS 27.2 simülatörü. GRDB 7.12.1 `exact` sabit.)

## Yol haritası (v1.0.0, tamamlandı)
01. Proje iskeleti ve CI → `docs/plan/01-proje-iskeleti-ve-ci.md`
02. Domain modeli ve veritabanı → `docs/plan/02-domain-ve-veritabani.md`
03. Egzersiz kütüphanesi → `docs/plan/03-egzersiz-kutuphanesi.md`
04. Aktif antrenman kaydı akışı → `docs/plan/04-antrenman-kaydi.md`
05. Rutinler (antrenman şablonları) → `docs/plan/05-rutinler.md`
06. Antrenman geçmişi ve detay → `docs/plan/06-gecmis.md`
07. İlerleme grafikleri ve kişisel rekorlar → `docs/plan/07-ilerleme-grafikleri.md`
08. HealthKit entegrasyonu → `docs/plan/08-healthkit.md`
09. Ayarlar, birimler ve hatırlatıcılar → `docs/plan/09-ayarlar-ve-hatirlatici.md`
10. Cila, testler, README ve sürüm → `docs/plan/10-polish-ve-yayin.md`

İlerleme durumu ve alınan kararlar: `docs/PROGRESS.md` · Sonraki işler: `../docs/BACKLOG.md`

## iOS'a özgü çalışma notları (kök protokole ek)
- **`project.yml` ve `Package.swift` yalnızca `ios-architect`'indir**; diğer ajanlar yeni dosya/hedef/bağımlılık ihtiyacını raporlarında bildirir.
- Her ajan `xcodebuild`'i kendi `-derivedDataPath`'iyle çalıştırır ve yalnızca kendi hedefli testlerini koşar (`-only-testing:` / `swift test --filter`).
- UI işlerinde doğrulamanın parçası olarak uygulamayı simülatörde uçtan uca dene.

## Mimari kurallar
- Modül yapısı: `FitnessLogKit/Sources/Domain` (model, repository protokolü, use case, saf hesaplar), `Sources/DataLayer` (GRDB kayıtları, DAO/sorgu, migration, repository impl, ayarlar, HealthKit, bildirim planlayıcı), `Sources/UI/<Feature>/` (Screen, ViewModel, UiState), `App/` (kompozisyon kökü, `@main`).
- **Domain katmanı yalnızca `Foundation`'a bağlıdır** (SwiftUI, UIKit, GRDB, HealthKit, UserNotifications import'u yok); `swift test` ile simülatörsüz test edilir.
- ViewModel'ler `@MainActor @Observable` sınıflardır ve tek bir `UiState` değeri sunar; olaylar `onEvent(_:)` ile gelir. View'lar state'i dışarıdan alır (stateless içerik view'ı + preview'lı).
- Zaman `AppClock` (Domain; `now()`, `.system`, `.fixed`) ile enjekte edilir (`Date()` doğrudan çağrılmaz) — testler deterministik olsun.
- Ağırlık her zaman **kg** olarak saklanır; kg/lb dönüşümü sadece UI'da yapılır.
- Veritabanı şeması değişirse yeni migration + migration testi zorunlu; eski migration'lar asla düzenlenmez.
- Hardcoded kullanıcı metni yok: String Catalog (`Localizable.xcstrings`, tr + en).
- Her ekran için en az bir `#Preview` (light + dark).
- Erişilebilirlik: VoiceOver etiketleri, en az 44×44 pt dokunma alanı, Dynamic Type ile bozulmayan düzen.
