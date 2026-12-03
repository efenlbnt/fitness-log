# Fitness Log — İlerleme

Durumlar: ⏳ Bekliyor · 🚧 Devam ediyor · ✅ Tamamlandı · ⏸️ Ertelendi

| # | Adım | Durum | Tarih | Not |
|---|---|---|---|---|
| 01 | Proje iskeleti ve CI | ✅ Tamamlandı | 2026-12-03 | Lint/test/build + 2/2 cihaz testi yeşil; SDK 37'ye yükseltildi |
| 02 | Domain modeli ve Room veritabanı | ✅ Tamamlandı | 2026-12-03 | Room v1 (6 tablo), DAO testleri Robolectric ile CI'da; fake repository'ler `src/test/.../fake` |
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
- 2026-12-03 — Domain (kullanıcı kararları): hazır egzersizlerde `name` (en) + `nameTr`, özelde tek `name`; egzersiz tipleri WEIGHT_REPS / BODYWEIGHT_REPS / DURATION (mesafe yok); set: weightKg?, reps?, durationSec?, rpe?, completed; antrenmanda veya rutinde kullanılan egzersiz silinmek istenince arşivlenir, değilse silinir; rutin egzersizi: targetSets, targetReps?, restSec?.
- 2026-12-03 — Veri: ID `Long`, `Instant` epoch ms; enum'lar `name` ile; çocuk tablolar CASCADE, egzersiz referansları RESTRICT; sıra kolonu `position` (SQL'de `order` ayrılmış); sona ekleme max+1; listeler ada göre NOCASE sıralı (Türkçe görünen ada göre sıralama UI'ın işi). Devam eden antrenman `finishedAt = null`.
- 2026-12-03 — DAO testleri Robolectric 4.18.1 ile JVM'de (CI'da koşsun diye, emülatör gerekmez). API 37 Robolectric Java 21 istediği için CI JDK 21'e geçti (bytecode hedefi 17 kaldı).
- 2026-12-03 — detekt `TooManyFunctions` eşiği arayüz/sınıf için 15.
- Yerelde komut satırında Java yok: gradle komutları `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` ile çalıştırılıyor.

## Son oturum
2026-12-03 — Adım 01 tamamlandı: Compose iskeleti, Hilt, type-safe navigasyonlu 4 sekme, M3 tema, ktlint/detekt, GitHub Actions, README/LICENSE. Code review: onay, kritik bulgu yok. Ardından compileSdk/targetSdk 37'ye yükseltildi.
2026-12-03 — Adım 02 tamamlandı: domain modelleri + repository arayüzleri, Room v1 + DAO'lar + Hilt, fake repository'ler, Robolectric DAO testleri. Code review bulguları (CI JDK 21, fake/gerçek sözleşme uyumu) düzeltildi.
Ertelenen sorular: antrenmana ad/routineId (Adım 05/06), not düzenleme (Adım 04/06), silmede geri al yaklaşımı (Adım 06), deleteOrArchive sonucu UI'da ayrı mesaj mı (Adım 03).
Sıradaki: Adım 03 — Egzersiz kütüphanesi.
