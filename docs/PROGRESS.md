# Fitness Log — İlerleme

Durumlar: ⏳ Bekliyor · 🚧 Devam ediyor · ✅ Tamamlandı · ⏸️ Ertelendi

| # | Adım | Durum | Tarih | Not |
|---|---|---|---|---|
| 01 | Proje iskeleti ve CI | ✅ Tamamlandı | 2026-12-03 | Lint/test/build + 2/2 cihaz testi yeşil; unit test kaynağı henüz yok (NO-SOURCE), ilk unit testler Adım 02'de |
| 02 | Domain modeli ve Room veritabanı | ⏳ Bekliyor | | |
| 03 | Egzersiz kütüphanesi | ⏳ Bekliyor | | |
| 04 | Aktif antrenman kaydı akışı | ⏳ Bekliyor | | |
| 05 | Rutinler (antrenman şablonları) | ⏳ Bekliyor | | |
| 06 | Antrenman geçmişi ve detay | ⏳ Bekliyor | | |
| 07 | İlerleme grafikleri ve kişisel rekorlar | ⏳ Bekliyor | | |
| 08 | Health Connect entegrasyonu | ⏳ Bekliyor | | |
| 09 | Ayarlar, birimler ve hatırlatıcılar | ⏳ Bekliyor | | |
| 10 | Cila, testler, README ve sürüm | ⏳ Bekliyor | | |

## Alınan kararlar
- 2026-12-03 — Paket adı `com.efenlbnt.fitnesslog`; minSdk 26, JVM target 17.
- 2026-12-03 — AGP 9.5.3 (yerleşik Kotlin), Kotlin 2.4.21, Gradle 9.9.3.
- 2026-12-03 — SDK 37'ye geçildi (kullanıcı onayı): compileSdk android-37.1, targetSdk 37; AndroidX/Compose (BOM 2026.12.00)/Navigation 2.10/Lifecycle 2.11/Vico 3.4 en güncel kararlı sürümlerde. Kotlin 2.4.21'de kalıyor: Hilt 2.61, Kotlin 2.5 metadata'sını desteklemiyor. Compose UI testleri `junit4.v2.createComposeRule` (StandardTestDispatcher) kullanıyor.
- 2026-12-03 — Birim testlerde JUnit 4 (Compose ui-test-junit4 ile aynı); espresso-core artık ui-test 1.13 üzerinden 3.7.0 geliyor (3.5.0 API 35+ cihazlarda çöküyordu).
- 2026-12-03 — Lint: ktlint 1.8.0 (`android_studio` stili, trailing comma zorunlu) + detekt 1.23.8. CI: GitHub Actions, JDK 17, SDK 37.1 sdkmanager ile kuruluyor.
- 2026-12-03 — Tema: turuncu/kömür özel palet + Android 12+ cihazlarda dynamic color (varsayılan açık). Sekme ikonları material-icons-core'dan (PlayArrow, DateRange, Star, Settings).
- Yerelde komut satırında Java yok: gradle komutları `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` ile çalıştırılıyor.

## Son oturum
2026-12-03 — Adım 01 tamamlandı: Compose iskeleti, Hilt, type-safe navigasyonlu 4 sekme, M3 tema, ktlint/detekt, GitHub Actions, README/LICENSE. Code review: onay, kritik bulgu yok. Ardından compileSdk/targetSdk 37'ye yükseltildi.
Sıradaki: Adım 02 — Domain modeli ve Room veritabanı.
