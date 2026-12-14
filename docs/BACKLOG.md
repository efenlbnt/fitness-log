# Fitness Log — Backlog

İki platformun **tek** backlog'u: kapsam dışı ama ileride yapılabilecek fikirler ve bilinen teknik borç. Yeni fikir buraya, doğru bölüme ve platform etiketiyle yazılır.

**Etiketler:** `[A+iOS]` iki platformda da yapılacak · `[A]` yalnız Android · `[iOS]` yalnız iOS. Bir madde bir platformda bitince etiketi kalan platforma daraltılır; iki platformda da bitince silinir. Android maddelerinin iOS'ta neden geçersiz olduğu ya da nasıl karşılandığı `../ios/docs/ANDROID-PARITY.md` §4'tedir.

## Ürün — iki platform
- `[A+iOS]` Saat eşlik uygulaması (Android: Wear OS · iOS: Apple Watch)
- `[A+iOS]` Bulut yedekleme ve cihazlar arası senkron (Android: Firebase/Supabase · iOS: iCloud/CloudKit)
- `[A+iOS]` Plaka hesaplayıcı (barbell plate calculator)
- `[A+iOS]` Süperset ve drop set desteği
- `[A+iOS]` RESISTANCE_BAND ekipmanlı hazır egzersizler (seed'de yok)
- `[A+iOS]` Süre girişi için dk/sn ayrı alanlar (Android'de alternatif: ":" yazılabilen klavye; sayı klavyesinde ":" yok, şu an saniye giriliyor)
- `[A+iOS]` Tamamlanmış seti olan egzersizi antrenmandan çıkarırken onay sorulması
- `[A+iOS]` Rutin egzersizi için hedef süre (DURATION egzersizleri; şu an yalnızca set sayısı)
- `[A+iOS]` Rutin editöründe kaydedilmemiş değişikliklerin süreç ölümünde korunması (Android: `SavedStateHandle` · iOS: state restoration)
- `[A+iOS]` Geçmişte düzenlemede egzersiz ekleme ve antrenman tarih/saatini değiştirme
- `[A+iOS]` BODYWEIGHT_REPS (en çok tekrar) ve DURATION (en uzun süre) egzersizleri için rekorlar ve ilerleme grafiği
- `[A+iOS]` 1RM grafiğinde veri değişince animasyon (Android: `CartesianChartModelProducer`)
- `[A+iOS]` İlerleme özetinde "bugün"ün gece yarısı/hafta dönümünde yeniden hesaplanması (şu an yalnızca DB değişince)
- `[A+iOS]` Antrenmanın yapıldığı saat dilimini (zone) saklama (sağlık verisindeki offset ve seyahat durumları için)
- `[A+iOS]` CSV'de gece yarısını geçen antrenman için bitiş tarihi sütunu (şu an `end_time` yalnızca saat, `duration_min` doğru)
- `[A+iOS]` Hatırlatıcı açıkken bildirim izni sistemden kaldırılırsa Ayarlar'da uyarı
- `[A+iOS]` Aktif antrenmanda yazma hatası olursa iyimser set durumunun DB'ye geri döndürülmesi (şu an yalnızca hata mesajı)
- `[A+iOS]` Büyük ekran düzeni: Android'de tablette alt bar yerine `NavigationSuiteScaffold`/NavigationRail, iOS'ta iPad'de kenar çubuğuna dönüşen sekmeler (`sidebarAdaptable`); detay ekranına geçerken alt/sekme çubuğunun (Android'de kısa animasyonla) gizlenmesi

### iOS'ta not edildi — Android'de geçerli mi bakılacak
- `[iOS]` Rekor rozetinde yeni ve önceki değer biçimlenince aynı görünüyorsa (ör. 1RM 1 ondalıkta eşit) rozeti gizleme veya daha fazla ondalık gösterme
- `[iOS]` Kutlamada başarı titreşimi (`sensoryFeedback(.success)`)
- `[iOS]` Dinlenme sayacının bitiş zamanını kalıcılaştırma (uygulama öldürülse de sürsün)
- `[iOS]` Hatırlatıcıyı uygulama öne geldiğinde de yeniden kurma (14 günlük pencere daha sık tazelensin; izin sistem Ayarları'ndan sonradan verilirse hemen planlansın)
- `[iOS]` Bugünün bitmiş antrenmanı Geçmiş'ten silinince bugünün hatırlatıcısını hemen geri getirme (şimdi bir sonraki tetikte: açılış, ayar veya saat değişimi; Android bildirim anında kontrol ediyor)

## Sağlık senkronu (Android: Health Connect · iOS: HealthKit)
- `[A+iOS]` Uygulama ön plana dönünce (Android'de ayrıca HC'den dışarıdan izin verilince) senkron tetiği; Android'de şu an yalnızca açılış, ayar açma ve kuyruk değişikliği
- `[A+iOS]` Ayarlar'da "verileri yönet" bağlantısı (Android: `getHealthConnectManageDataIntent` · iOS: "Sağlık'ta verileri yönet")
- `[A+iOS]` Egzersiz segmentleri / set-egzersiz ayrıntıları (Android'de set başına zaman damgası tutulmadığı için şu an yok; iOS: workout events/activities) ve kalori/hacim gibi ek kayıtlar
- `[iOS]` İzin Sağlık uygulamasından verilip Ayarlar dışında bir sekmeye dönülünce kuyruğun hemen senkronlanması (şu an Ayarlar açılınca veya sonraki kuyruk girişinde) — ön plana dönüş tetiğiyle birlikte çözülür
- `[iOS]` Ayarlar'daki Sağlık bölümü için XCUITest (izin kartı dahil; şimdilik ViewModel testleri + elle uçtan uca)
- `[iOS]` `SyncHealth` tek değerlik okumaları için gözlem yerine tek seferlik `isEnabled()` / `workout(id:)` (sadeleştirme); aynı desen `HasWorkoutOnDate` ve `ExportWorkoutsCsv`'de
- `[A]` `HealthConnectGatewayImpl.availability()` testi (NOT_INSTALLED dalı yalnızca API 28–33'te; Robolectric'e ek SDK jar'ı gerekir) — iOS'ta uygunluk dalları fake ile test ediliyor
- `[A]` `HealthConnectGatewayImpl` testi için `HealthConnectClient`'ın enjekte edilebilir olması — iOS'ta platform servisleri baştan protokol arkasında

## Android'e özgü

### iOS'ta baştan çözüldü — Android'in eşlik borcu
- `[A]` Antrenman çoklu yazımlarını (egzersiz + ilk set, bitirirken silme + finish, rutinden başlatma) repository'de `@Transaction`'lı metotlara taşıma (Spec §3: çoklu yazma tek transaction)
- `[A]` Rutin aralıklarını (set 1..10, tekrar 1..100, dinlenme 0..600) domain'e taşıma; `SaveWorkoutAsRoutineUseCase` şu an aralık dışı değer yazabiliyor (ör. 12 set) — editör gösteriyor ama artırmaya izin vermiyor
- `[A]` `WorkoutDao.observeFinished*` sorgularına ikincil sıralama (`, id DESC`) — aynı başlangıçlı antrenmanlarda Geçmiş sırası kararlı olsun (Spec §7)
- `[A]` `workout.started_at` index'i (geçmiş tarih aralığı sorgusu için; şema değişikliği gerekir)
- `[A]` 1RM grafiğinde gerçek zaman ekseni (şu an index tabanlı, noktalar eşit aralıklı)
- `[A]` Ayarlar snackbar'ı: `SettingsMessage.GenericError` `data object` → aynı hata art arda gelirse ikincisi gösterilmez (egzersiz kütüphanesindeki id yaklaşımı; Spec §4)
- `[A]` `SaveAsRoutineDialog` workout ve history'de neredeyse aynı → `ui/components`'te tek bileşen (Spec §6)
- `[A]` Sayaç başlayınca/atlanınca eski "Dinlenme bitti" bildirimini kaldırma; exact alarm izni sonradan verilince çalışan alarmı exact'e çevirme (`ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`)
- `[A]` Cihaz testi (`FitnessLogAppTest`) için HiltTestRunner + in-memory DB (`androidx.test:runner` gerekir); şu an gerçek uygulama grafiğiyle salt okuma yapan duman testi, kritik akış Robolectric'te
- `[A]` AboutLibraries lisans metinlerini repoya koyup (`configPath`) build'i ağdan bağımsız yapma
- `[A]` Egzersiz seçici yatay telefonda dar: arama + çipler listeyle birlikte kaysın

### Ürün ve arayüz
- `[A]` Sekmeler için özel vector ikonlar (launcher ikonu Adım 10'da eklendi)
- `[A]` `RoutineIcons.kt`'deki elle tanımlı ikonları `res/drawable` vektörlerine taşıma (isteğe bağlı)
- `[A]` `PlaceholderContent`'in kendisinin kaydırılabilir olması (`ScrollableCenteredBox` sarmalayıcısı kalkar)
- `[A]` Yedekleme kuralları (`dataExtractionRules` / `fullBackupContent`) kararı
- `[A]` Android Auto Backup'a DataStore ayarlarının dahil edilmesi kararı

### Araçlar, testler ve bağımlılıklar
- `[A]` detekt 2.x kararlı çıkınca `dev.detekt` plugin'ine geçiş (Gradle 10 deprecation uyarıları)
- `[A]` Compose'a özel detekt kuralları (`io.nlopez.compose.rules:detekt`)
- `[A]` Hilt Kotlin 2.5 metadata desteği gelince Kotlin 2.5.x'e geçiş
- `[A]` Room 3 (`androidx.room3`, 3.0.x kararlı) geçişi: yeni artifact grubu ve SQLiteDriver tabanlı API; büyük değişiklik, seed callback'i `onCreate(SQLiteConnection)`'a taşınmalı
- `[A]` CI'da Robolectric android-all jar'larını (`~/.m2/repository/org/robolectric`) cache'leme
- `[A]` Hatırlatıcı worker'ının gerçek WorkManager ile testi (`WorkManagerTestInitHelper` + `TestDriver`; şu an fake + Hilt testi)
- `[A]` Testlerdeki `ExperimentalCoroutinesApi` opt-in uyarıları (`ReminderWorkerHiltTest` vb.)
- `[A]` MockK version catalog'da ve `testImplementation`'da var ama hiçbir testte kullanılmıyor → kaldır ya da kullan (`android/CLAUDE.md`'deki "JUnit5/JUnit4, MockK" ifadesi de gerçekte JUnit 4)

## iOS'a özgü

### Fikirler
- `[iOS]` Dinlenme sayacı için Live Activity + Dynamic Island
- `[iOS]` Widget'lar (haftalık seri, son antrenman) ve Kontrol Merkezi kontrolü
- `[iOS]` App Intents / Siri Kısayolları ("antrenman başlat", "rutin başlat")
- `[iOS]` Spotlight'ta egzersiz/rutin arama

### Erişilebilirlik
- `[iOS]` Erişilebilirlik boyutlarında set satırında VoiceOver sırası "önceki, tamamla, ağırlık, tekrar" (tik ilk satırda); alanlar önce okunacak şekilde sıralama
- `[iOS]` Erişilebilirlik boyutlarında set tablosu başlığında "Önceki" sütun başlığı yok

### İncelenecek
- `[iOS]` (Adım 08'de elle denemede görüldü, kök neden bulunmadı): Ayarlar'da örnek veri üretip Sağlık uygulamasına gidip dönünce Antrenman sekmesinde bir kez "Henüz rutin yok" görüldü; antrenman bitirince rutinler göründü. Gözlem kodu (`observeRoutines`, `.task`) doğru görünüyor. Adım 10'da yeniden üretilemedi (bellek içi DB ile 5 senaryo: arka plana alma, Sağlık'a gidip dönme, iki kez üretme). Aday neden (kanıtsız): gözlem okuma hatasında sessizce bitiyor ve liste `.task` yeniden başlayana kadar eskimiş kalıyor; gerçek uygulama `DatabasePool`, testler `DatabaseQueue` kullanıyor. Adım 10'da bu dala `Logger` hata logu eklendi (kategori `WorkoutStart`); tekrar görülürse Console'dan neden okunup gerekirse ReminderRunner'daki gibi yeniden deneme eklenecek

### Kod ve testler
- `[iOS]` CSV'nin `Data`'sının da arka planda üretilmesi ve `WorkoutCsvExport`'ta metin + veri çift kopyasının kaldırılması (kişisel ölçekte etkisiz)
- `[iOS]` XCUITest ortak yardımcı dosyası (`waitFor`, `selectInPicker`, `typeNumber` üç test sınıfında kopya)
- `[iOS]` Preview örnek verisinde sabit egzersiz indeksleri yerine ada göre arama
- `[iOS]` `ScriptedRoutineRepository` test yardımcısını `WorkoutTestSupport.swift`'e taşı (iki test dosyası kullanıyor)
- `[iOS]` Release zip'indeki entitlement kontrolü `lipo -thin arm64` ile fat ikili varsayıyor; tek mimariye geçilirse `lipo -archs` ile dallan

## Altyapı ve CI — iki platform
- `[A+iOS]` CI'da hata durumunda raporları artifact olarak yükleme (Android: `android/app/build/reports/**` · iOS: `.xcresult` paketi)
- `[A+iOS]` İleride sürükle-bırak sıralama gelirse `(parent_id, position)` unique index'i (migration ile)
- `[A+iOS]` CI'a `actionlint` (iş akışı hataları erken yakalansın)
- `[A+iOS]` Üçüncü taraf GitHub Action'larını commit SHA ile sabitleme (Android: setup-android, setup-gradle — `android.yml` ve `android-release.yml` birlikte)
- `[A+iOS]` Release iş akışları: tag'in main üzerinde olması şartı, aynı tag yeniden çalışınca `gh release upload --clobber`, sürüm kodu artış kontrolü (Android: `versionCode` · iOS: build numarası)
- `[A+iOS]` Tek repoda iki platformun sürümü olunca README'lerdeki `releases/latest` bağlantıları ve "Latest release" rozeti yanlış platformu gösterebilir; platforma göre süzülen bağlantıya çevir (ilk `android-v*` / `ios-v*` sürümünde)
