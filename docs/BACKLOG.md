# Fitness Log — Backlog

Kapsam dışı ama ileride yapılabilecek fikirler.

- Wear OS eşlik uygulaması
- Bulut yedekleme (Firebase/Supabase)
- Plaka hesaplayıcı (barbell plate calculator)
- Süperset ve drop set desteği
- Uygulama launcher ikonu (adaptive icon) ve sekmeler için özel vector ikonlar (dambıl vb.) — Adım 10 adayı
- Room eklenince yedekleme kuralları (`dataExtractionRules` / `fullBackupContent`) kararı — Adım 02 adayı
- detekt 2.x kararlı çıkınca `dev.detekt` plugin'ine geçiş (Gradle 10 deprecation uyarıları)
- Compose'a özel detekt kuralları (`io.nlopez.compose.rules:detekt`)
- CI'da hata durumunda `app/build/reports/**` dosyalarını artifact olarak yükleme
- Hilt Kotlin 2.5 metadata desteği gelince Kotlin 2.5.x'e geçiş
- CI'da Robolectric android-all jar'larını (`~/.m2/repository/org/robolectric`) cache'leme
- İleride sürükle-bırak sıralama gelirse `(parent_id, position)` unique index'i (migration ile)
- Migration testleri için `app/schemas`'ı test asset'i olarak bağlama (`MigrationTestHelper`, ilk şema değişikliğinde)
