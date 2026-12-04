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
- Room 3 (`androidx.room3`, 3.0.x kararlı) geçişi: yeni artifact grubu ve SQLiteDriver tabanlı API; büyük değişiklik, seed callback'i `onCreate(SQLiteConnection)`'a taşınmalı — Adım 10 sonrası adayı
- Egzersiz kütüphanesi snackbar'ı: aynı mesaj (ör. iki silme) snackbar görünürken tekrar gelirse ikincisi gösterilmiyor → mesaja benzersiz id ekle — Adım 10 adayı
- ViewModel yazma işlemlerinde (ekle/güncelle/sil) Room hatası yakalanmıyor → genel hata mesajı — Adım 10 adayı
- Egzersiz editör sheet'i için Compose UI testi (kaydedince kapanma, scrim'e dokununca tek `EditorDismissed`) — Hilt test altyapısıyla birlikte, Adım 10 adayı
- Uygulama içi dil seçimi gelirse (Adım 09) egzersiz listesinin locale'i `StateFlow` olarak `combine`'a eklenmeli; şu an dil değişiminde liste bir sonraki emisyona kadar eski dilde kalabilir
- RESISTANCE_BAND ekipmanlı hazır egzersizler (seed'de yok)
- Süre girişi için dk/sn ayrı alanlar ya da ":" yazılabilen klavye (sayı klavyesinde ":" yok; şu an saniye giriliyor)
- TextField deseninin `TextFieldState`'e taşınması (değer tabanlı `BasicTextField` bu BOM'da deprecated) — Adım 10 adayı
- Tamamlanmış seti olan egzersizi antrenmandan çıkarırken onay sorulması
- Cihaz testi (`FitnessLogAppTest`) için HiltTestRunner + in-memory DB (`androidx.test:runner` gerekir); şu an gerçek uygulama grafiğiyle salt okuma yapan duman testi, kritik akış Robolectric'te
- Antrenman çoklu yazımlarını (egzersiz + ilk set, bitirirken silme + finish, rutinden başlatma) repository'de `@Transaction`'lı metotlara taşıma — Adım 06/10 adayı
- Aktif antrenman ekranında locale tek kaynaktan (VM `Locale.getDefault()` vs. Composable `LocalConfiguration`) — Adım 09'daki uygulama içi dil seçimiyle birlikte
- Application'da `MainScope()` yerine Hilt'ten `@ApplicationScope CoroutineScope` — Adım 09 (WorkManager) ile birlikte
- Sayaç başlayınca/atlanınca eski "Dinlenme bitti" bildirimini kaldırma; exact alarm izni sonradan verilince çalışan alarmı exact'e çevirme (`ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`)
- Rutin egzersizi için hedef süre (DURATION egzersizleri; şu an yalnızca set sayısı)
- Rutin editöründe kaydedilmemiş değişikliklerin süreç ölümünde korunması (`SavedStateHandle`)
- Rutin aralıklarını (set 1..10, tekrar 1..100, dinlenme 0..600) domain'e taşıma; `SaveWorkoutAsRoutineUseCase` şu an aralık dışı değer yazabiliyor (ör. 12 set) — editör gösteriyor ama artırmaya izin vermiyor
- `RoutineIcons.kt`'deki elle tanımlı ikonları `res/drawable` vektörlerine taşıma (isteğe bağlı)
- `WorkoutViewModel`'i başlat ekranı (rutinler, rutin olarak kaydet) ve aktif antrenman olarak ikiye bölme (büyük; `CyclomaticComplexMethod` suppress'i duruyor) — Adım 10 adayı
- `workout.started_at` index'i (geçmiş tarih aralığı sorgusu için; şema değişikliği gerekir)
- `ui/history`'nin `ui/workout`/`ui/routines`'ten kullandığı ortak parçaları (`SetInput`, ayrıştırıcılar, set tablosu bileşenleri, `RoutineNameField`) `ui/components`'e taşıma — Adım 10 adayı
- Geçmişte düzenlemede egzersiz ekleme ve antrenman tarih/saatini değiştirme
