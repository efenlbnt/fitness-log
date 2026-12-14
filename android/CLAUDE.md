# Fitness Log — Android

Bu dosya `android/` klasörünün platform kurallarıdır. Rol, çalışma protokolü, ekip, platform eşliği, kodlama ilkeleri ve sürüm kuralları repo kökündeki `../CLAUDE.md`'dedir; önce onu oku. **Bu dosyadaki ve `android/docs/` altındaki yollar `android/` klasörüne göredir.**

Ortak dosyalar: ürün davranışı `../docs/PRODUCT-SPEC.md` · backlog `../docs/BACKLOG.md` (tek dosya, iki platform) · iOS sürümü `../ios/`.

## Proje
Kotlin + Jetpack Compose ile yazılmış, offline-first bir Android antrenman günlüğü (v1.0.0 yayınlandı; iOS karşılığı `../ios/`). Kullanıcı egzersiz kütüphanesinden seçim yapar, antrenman sırasında set/tekrar/ağırlık kaydeder, dinlenme sayacı kullanır, rutin (şablon) oluşturur ve ilerlemesini grafiklerde görür (kişisel rekorlar, tahmini 1RM, haftalık hacim). Tamamlanan antrenmanlar Health Connect'e yazılır.

## Teknoloji yığını
- Kotlin 2.x, Jetpack Compose (Material 3), Navigation Compose (type-safe routes)
- Mimari: Clean Architecture (data / domain / ui) + MVVM, tek yönlü veri akışı (UiState + UiEvent)
- DI: Hilt · Asenkron: Coroutines + Flow
- Veri: Room (migration'lı) + DataStore (ayarlar)
- Grafik: Vico · Arka plan: WorkManager (hatırlatıcı) · Health Connect
- Test: JUnit5/JUnit4, Turbine, MockK, Room in-memory, Compose UI test
- Kalite: ktlint + detekt, GitHub Actions (build + test + lint), Gradle version catalog

## Komutlar
```bash
./gradlew assembleDebug          # build
./gradlew testDebugUnitTest      # unit testler
./gradlew connectedDebugAndroidTest   # cihaz/emülatör testleri
./gradlew ktlintCheck detekt     # lint
```
(Komutlar `android/` klasöründen çalıştırılır.)

## Yol haritası (v1.0.0, tamamlandı)
01. Proje iskeleti ve CI → `docs/plan/01-proje-iskeleti-ve-ci.md`
02. Domain modeli ve Room veritabanı → `docs/plan/02-domain-ve-veritabani.md`
03. Egzersiz kütüphanesi → `docs/plan/03-egzersiz-kutuphanesi.md`
04. Aktif antrenman kaydı akışı → `docs/plan/04-antrenman-kaydi.md`
05. Rutinler (antrenman şablonları) → `docs/plan/05-rutinler.md`
06. Antrenman geçmişi ve detay → `docs/plan/06-gecmis.md`
07. İlerleme grafikleri ve kişisel rekorlar → `docs/plan/07-ilerleme-grafikleri.md`
08. Health Connect entegrasyonu → `docs/plan/08-health-connect.md`
09. Ayarlar, birimler ve hatırlatıcılar → `docs/plan/09-ayarlar-ve-hatirlatici.md`
10. Cila, testler, README ve sürüm → `docs/plan/10-polish-ve-yayin.md`

İlerleme durumu ve alınan kararlar: `docs/PROGRESS.md` · Sonraki işler: `../docs/BACKLOG.md`

## Mimari kurallar
- Paket yapısı: `data/` (Room entity, DAO, repository impl), `domain/` (model, repository arayüzü, use case), `ui/<feature>/` (Screen, ViewModel, UiState).
- Domain katmanı Android'e bağımlı değildir (saf Kotlin).
- ViewModel'ler `StateFlow<UiState>` sunar; Composable'lar state'i dışarıdan alır (stateless + preview'lı).
- Ağırlık her zaman **kg** olarak saklanır; kg/lb dönüşümü sadece UI'da yapılır.
- Room şeması değişirse migration + migration testi zorunlu; `exportSchema = true`.
- Hardcoded string yok: `strings.xml` (tr + en).
- Her ekran için en az bir `@Preview` (light + dark).
