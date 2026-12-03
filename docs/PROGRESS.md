# Fitness Log — İlerleme

Durumlar: ⏳ Bekliyor · 🚧 Devam ediyor · ✅ Tamamlandı · ⏸️ Ertelendi

| # | Adım | Durum | Tarih | Not |
|---|---|---|---|---|
| 01 | Proje iskeleti ve CI | ✅ Tamamlandı | 2026-12-03 | Lint/test/build + 2/2 cihaz testi yeşil; SDK 37'ye yükseltildi |
| 02 | Domain modeli ve Room veritabanı | ✅ Tamamlandı | 2026-12-03 | Room v1 (6 tablo), DAO testleri Robolectric ile CI'da; fake repository'ler `src/test/.../fake` |
| 03 | Egzersiz kütüphanesi | ✅ Tamamlandı | 2026-12-03 | 64 hazır egzersiz (seed), 5. sekme, arama + filtre, özel egzersiz ekle/düzenle/sil; 66 unit + 2 cihaz testi yeşil |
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
- 2026-12-03 — Egzersiz kütüphanesi (kullanıcı kararları): alt barda 5. sekme (Antrenman, Egzersizler, Geçmiş, İlerleme, Ayarlar); düzenleme/silme sadece özel egzersizlerde; `deleteOrArchive` `ExerciseRemoval` (DELETED/ARCHIVED) döndürür, UI'da ayrı snackbar mesajı.
- 2026-12-03 — Seed: `assets/exercises.json` (64 egzersiz) `RoomDatabase.Callback.onCreate` ile tek transaction'da yüklenir; ekstra bayrak yok. Adım 02 sürümü kurulu cihazlarda seed gelmez → uygulamayı yeniden kur.
- 2026-12-03 — Kütüphane kuralları: görünen ad Türkçede `nameTr ?: name`, diğer dillerde `name`; grup içi sıralama `Collator` ile; arama `name` + `nameTr` içinde, büyük/küçük harf ve Türkçe I/ı/İ/i duyarsız; kas grubu filtresi tek seçim. Özel egzersiz adı kırpılır, en fazla 50 karakter, mevcut `name`/`nameTr` ile aynı olamaz; alan değişince o alanın hatası temizlenir.
- 2026-12-03 — **TextField deseni:** TextField değerleri (arama, form adları) ViewModel'de senkron Compose `mutableStateOf` ile tutulur (Google "Effective state management for TextField"); geri kalan her şey `StateFlow<UiState>`. Sebep: değer async `combine/stateIn` hattından dönünce hızlı yazımda harfler karışıyordu ("press" → "pessr"). Adım 04 ve 09'daki formlar da bu deseni kullanır.
- 2026-12-03 — Gradle daemon JVM'i Temurin 21'e sabitlendi (`gradle/gradle-daemon-jvm.properties` + `settings.gradle.kts`'de foojay-resolver-convention 1.0.0; kullanıcı onayı). Sebep: Android Studio JBR'ı 25'e çıktı, detekt 1.23.8 onda çalışmıyor. CI zaten Temurin 21. Gradle'ı başlatmak için JAVA_HOME (JBR) yine gerekli.
- 2026-12-03 — Ekran görüntüleri İngilizce, `docs/media/NN-*.png` adlandırması, 1200 px yüksekliğe küçültülmüş.
- Yerelde `local.properties` (`sdk.dir=$HOME/Library/Android/sdk`) gerekli; gitignore'da olduğu için temiz checkout'ta yeniden oluşturulmalı.
- Yerelde komut satırında Java yok: gradle komutları `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` ile çalıştırılıyor.

## Son oturum
2026-12-03 — Adım 01 tamamlandı: Compose iskeleti, Hilt, type-safe navigasyonlu 4 sekme, M3 tema, ktlint/detekt, GitHub Actions, README/LICENSE. Code review: onay, kritik bulgu yok. Ardından compileSdk/targetSdk 37'ye yükseltildi.
2026-12-03 — Adım 02 tamamlandı: domain modelleri + repository arayüzleri, Room v1 + DAO'lar + Hilt, fake repository'ler, Robolectric DAO testleri. Code review bulguları (CI JDK 21, fake/gerçek sözleşme uyumu) düzeltildi.
2026-12-03 — Adım 03 tamamlandı: seed (64 egzersiz), Egzersizler sekmesi (arama, kas grubu filtresi, gruplu liste, boş durumlar), özel egzersiz bottom sheet'i (doğrulama, silme onayı, arşiv mesajı), 22 ViewModel testi + seed testleri. Emülatörde uçtan uca denendi; TextField harf karışması hatası bulunup düzeltildi. Code review: düzeltmelerle onay, kritik bulgu yok.
Ertelenen sorular: antrenmana ad/routineId (Adım 05/06), not düzenleme (Adım 04/06), silmede geri al yaklaşımı (Adım 06).
Sıradaki: Adım 04 — Aktif antrenman kaydı akışı.
