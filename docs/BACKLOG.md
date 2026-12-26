# Fitness Log — Backlog

İki platformun **tek** backlog'u: kapsam dışı ama ileride yapılabilecek fikirler ve bilinen teknik borç, **öncelik sırasına göre**. Gruplar önem sırasıyla, her grubun içi de yukarıdan aşağıya sıralıdır; sıradaki iş en üstteki maddedir.

**Etiketler:** `[A+iOS]` iki platformda da yapılacak · `[A]` yalnız Android · `[iOS]` yalnız iOS. Bir madde bir platformda bitince etiketi kalan platforma daraltılır; iki platformda da bitince silinir. `[iOS]` etiketli ürün maddelerinin Android'de de geçerli olup olmadığı işe başlarken kontrol edilir. Android maddelerinin iOS'ta neden geçersiz olduğu ya da nasıl karşılandığı `../ios/docs/ANDROID-PARITY.md` §4'tedir.

**Yeni madde eklerken:** önceliğine göre doğru gruba ve grubun içinde doğru sıraya yaz; emin değilsen grubun sonuna ekle ve kullanıcıya sor. Öncelik sırası 2026-12-14'te belirlendi; 1. grup 2026-12-17'de kod incelemesiyle yeniden sıralandı ve büyük kısmı Adım 11'de (v1.0.1) bitirildi (ölçüt: önce veri kaybı ve yanlış davranış, sonra ucuz kullanıcı kazanımları, sonra büyük özellikler, en sonda görünmeyen teknik borç).

## 1. Doğruluk ve veri bütünlüğü
Yanlış davranış, veri kaybı riski ve kullanıcının güvendiği şeylerin (sayaç, hatırlatıcı, senkron) sessizce bozulması.

- `[iOS]` **İzleniyor, şu an yapılacak iş yok** (Adım 08'de elle denemede görüldü, kök neden bulunmadı): Ayarlar'da örnek veri üretip Sağlık uygulamasına gidip dönünce Antrenman sekmesinde bir kez "Henüz rutin yok" görüldü; antrenman bitirince rutinler göründü. Gözlem kodu (`observeRoutines`, `.task`) doğru görünüyor. Adım 10'da yeniden üretilemedi (bellek içi DB ile 5 senaryo: arka plana alma, Sağlık'a gidip dönme, iki kez üretme). Aday neden (kanıtsız): gözlem okuma hatasında sessizce bitiyor ve liste `.task` yeniden başlayana kadar eskimiş kalıyor; gerçek uygulama `DatabasePool`, testler `DatabaseQueue` kullanıyor. Adım 10'da bu dala `Logger` hata logu eklendi (kategori `WorkoutStart`); tekrar görülürse Console'dan neden okunup gerekirse ReminderRunner'daki gibi yeniden deneme eklenecek
- `[A+iOS]` Dar pencere (2026-12-19 inceleme bulgusu, çalıştırılarak doğrulanmadı): bitir onayı ile antrenman gözleminin boşalması arasında (milisaniyeler) tamamlanmış bir setin tiki kaldırılır ya da değeri değiştirilirse `updateSet` bitmiş antrenmanın satırına yazar (bitmiş antrenmanda `completed = false` set kalabilir, sağlık kuyruğuna girmez); aynı pencerede "İptal" onaylanırsa bitmiş antrenman silinir. Çözüm adayı: `endedWorkoutId` eşleşince set yazmalarını ve ikinci bitir/iptali de düşür (sayaç için bu guard 2026-12-19'da eklendi)

## 2. Küçük, kullanıcının gördüğü iyileştirmeler
Her biri küçük iş; günlük kullanımda fark edilir.

- `[A+iOS]` Geçmişte düzenlemede egzersiz ekleme ve antrenman tarih/saatini değiştirme
- `[A]` 1RM grafiğinde gerçek zaman ekseni (şu an index tabanlı, noktalar eşit aralıklı)
- `[A+iOS]` CSV'de gece yarısını geçen antrenman için bitiş tarihi sütunu (şu an `end_time` yalnızca saat, `duration_min` doğru)
- `[iOS]` Rekor rozetinde yeni ve önceki değer biçimlenince aynı görünüyorsa (ör. 1RM 1 ondalıkta eşit) rozeti gizleme veya daha fazla ondalık gösterme
- `[iOS]` Erişilebilirlik boyutlarında set satırında VoiceOver sırası "önceki, tamamla, ağırlık, tekrar" (tik ilk satırda); alanlar önce okunacak şekilde sıralama
- `[iOS]` Erişilebilirlik boyutlarında set tablosu başlığında "Önceki" sütun başlığı yok
- `[A]` Egzersiz seçici yatay telefonda dar: arama + çipler listeyle birlikte kaysın
- `[A+iOS]` Ayarlar'da "verileri yönet" bağlantısı (Android: `getHealthConnectManageDataIntent` · iOS: "Sağlık'ta verileri yönet")
- `[A+iOS]` Rutin editöründe kaydedilmemiş değişikliklerin süreç ölümünde korunması (Android: `SavedStateHandle` · iOS: state restoration)
- `[A+iOS]` RESISTANCE_BAND ekipmanlı hazır egzersizler (seed'de yok)
- `[iOS]` Kutlamada başarı titreşimi (`sensoryFeedback(.success)`)
- `[A+iOS]` 1RM grafiğinde veri değişince animasyon (Android: `CartesianChartModelProducer`)
- `[A+iOS]` Dinlenme sayacının bitiş zamanını kalıcılaştırma (uygulama öldürülse de banner sürsün; bildirim zaten geliyor, sayaç iki platformda da bellek içi — Spec §5 bunu kabul ediyor)
- `[iOS]` Egzersiz çıkarma onayı (`confirmationDialog`) ekran köküne bağlı: iPad'de popover "…" menüsüne değil ekrana çapalanıyor (simülatörde doğrulanmadı)

## 3. Yeni özellikler
Kapsamı büyük işler; küçükten büyüğe.

- `[A+iOS]` BODYWEIGHT_REPS (en çok tekrar) ve DURATION (en uzun süre) egzersizleri için rekorlar ve ilerleme grafiği
- `[A+iOS]` Rutin egzersizi için hedef süre (DURATION egzersizleri; şu an yalnızca set sayısı)
- `[A+iOS]` Süperset ve drop set desteği
- `[A+iOS]` Plaka hesaplayıcı (barbell plate calculator)
- `[iOS]` Dinlenme sayacı için Live Activity + Dynamic Island
- `[iOS]` Widget'lar (haftalık seri, son antrenman) ve Kontrol Merkezi kontrolü
- `[A+iOS]` Büyük ekran düzeni: Android'de tablette alt bar yerine `NavigationSuiteScaffold`/NavigationRail, iOS'ta iPad'de kenar çubuğuna dönüşen sekmeler (`sidebarAdaptable`); detay ekranına geçerken alt/sekme çubuğunun (Android'de kısa animasyonla) gizlenmesi
- `[A+iOS]` Antrenmanın yapıldığı saat dilimini (zone) saklama (sağlık verisindeki offset ve seyahat durumları için)
- `[A+iOS]` Egzersiz segmentleri / set-egzersiz ayrıntıları (Android'de set başına zaman damgası tutulmadığı için şu an yok; iOS: workout events/activities) ve kalori/hacim gibi ek kayıtlar
- `[iOS]` App Intents / Siri Kısayolları ("antrenman başlat", "rutin başlat")
- `[iOS]` Spotlight'ta egzersiz/rutin arama
- `[A+iOS]` Bulut yedekleme ve cihazlar arası senkron (Android: Firebase/Supabase · iOS: iCloud/CloudKit)
- `[A+iOS]` Saat eşlik uygulaması (Android: Wear OS · iOS: Apple Watch)

## 4. CI ve sürüm altyapısı
İlk `android-v*` / `ios-v*` sürümünden önce ilk iki madde.

- `[iOS]` CI'da UI testleri aralıklı olarak 5 dk sınırını aştı (2026-12-17, PR #1: `HistoryTests.testHistoryAndDetailScreenshots` ve `RoutineTests.testCreateRoutinesAndStartWorkoutFromOne`, ikisi de klavyede "Done" sonrası): XCUITest "App animations complete notification not received" diye her adımda 60 sn bekledi. Şüpheli, `App` düzeyinde `scenePhase` okuyup her `.active`'de `@State` yazmaktı; `willEnterForegroundNotification`'a geçilince art arda 3 koşuda görülmedi, ama PR #2'nin ilk turunda üçüncü bir testte (`CriticalFlowTests.testLogWorkoutSeeItInHistoryThenBeatItAndSeeTheRecordInProgress`, yine "Done" sonrası) yeniden görüldü: o hipotez yanlış ya da eksik, kök neden bilinmiyor. Adım 11 öncesindeki 8 koşuda hiç yoktu. 2026-12-19'da PR #3'te dördüncü kez görüldü (yine `RoutineTests.testCreateRoutinesAndStartWorkoutFromOne`; yeniden çalıştırıldı). Tekrarlarsa: o anda ekranda hangi animasyonun sürdüğüne bak (xcresult), gerekirse `-retry-tests-on-failure`. 2026-12-22'de main'de beşinci kez (PR #3 birleştirme koşusu, `RoutineTests.testSaveFinishedWorkoutAsRoutine`, `set.1.0.reps`'te "Done" sonrası). 2026-12-26 yerel araştırma (iPhone 17e, yük altında stres testi): takılma yerelde birkaç kez üretildi ama çok seyrek; aday düzeltme (alan başına koşullu klavye araç çubuğu yerine liste düzeyinde tek, koşulsuz "Done") 7 turluk karşılaştırmada (tur başına sürüm başına 20 "Done") düzeltmesiz sürümden ayırt edilemedi (ikisinde de takılma yok), yani kanıtlanmadı ve uygulanmadı; taslak yerel `git stash`'te duruyor. Sonraki adım: süre sınırlı bir denemeyle önce güvenilir bir yeniden üretim kur
- `[iOS]` `ProgressTests.swift` içindeki `generateSampleData()` kopyası hâlâ 3 sn'lik "Sample data written" toast'unu bekliyor (3 test kullanıyor); `SettingsTests`'teki kopya 2026-12-26'da kalıcı sonuca (rutin kartı) bağlandı, aynı düzeltme buraya da uygulanmalı
- `[iOS]` UI testlerinde `scrollTo` sonrası dokunuş, liste hâlâ yavaşlarken yalnızca kaydırmayı durdurabiliyor (2026-12-26'da hatırlatıcı anahtarında yerelde 15 yinelemede 5 kez üretildi; orada yeniden denemeyle çözüldü). Kök çözüm: `scrollTo` öğe çerçevesi iki ardışık okumada aynı kalana kadar beklesin. İlgili: `tapUntilFocused` / `waitFor` beş test dosyasında `fileprivate` kopya, ortak dosyada toplanabilir; `SettingsTests.testPoundsRoundTripInTheActiveWorkoutAndShowInHistory` yük altında bir kez düştü (ağırlık alanı iki dokunuşta odak almadı, neden kanıtlanmadı)
- `[iOS]` CI'da macOS koşucusu atanamayan işler (2026-12-17'de 3 koşuda: "The job was not acquired by Runner of type hosted"); GitHub tarafı, yalnızca yeniden çalıştırmayla geçti. 2026-12-26'da PR #5'te `ui-tests (1/2)` art arda 3 denemede koşucu alamadı (her biri 15 dk bekleyip iptal); PR kullanıcı kararıyla o iş koşmadan birleştirildi, yani `SettingsTests` değişikliği CI'da doğrulanmadı. Sıklaşırsa sürüm akışında başlamayan işler için otomatik yeniden deneme düşün
- `[A+iOS]` Release iş akışları: tag'in main üzerinde olması şartı, aynı tag yeniden çalışınca `gh release upload --clobber`, sürüm kodu artış kontrolü (Android: `versionCode` · iOS: build numarası)
- `[A+iOS]` Tek repoda iki platformun sürümü olunca README'lerdeki `releases/latest` bağlantıları ve "Latest release" rozeti yanlış platformu gösterebilir; platforma göre süzülen bağlantıya çevir (ilk `android-v*` / `ios-v*` sürümünde)
- `[A+iOS]` CI'da hata durumunda raporları artifact olarak yükleme (Android: `android/app/build/reports/**` · iOS: `.xcresult` paketi)
- `[A+iOS]` CI'a `actionlint` (iş akışı hataları erken yakalansın)
- `[A+iOS]` Üçüncü taraf GitHub Action'larını commit SHA ile sabitleme (Android: setup-android, setup-gradle — `android.yml` ve `android-release.yml` birlikte)
- `[A]` CI'da Robolectric android-all jar'larını (`~/.m2/repository/org/robolectric`) cache'leme
- `[iOS]` Release zip'indeki entitlement kontrolü `lipo -thin arm64` ile fat ikili varsayıyor; tek mimariye geçilirse `lipo -archs` ile dallan

## 5. Teknik borç, testler ve araçlar
Kullanıcının görmediği işler; fırsat oldukça ya da ilgili koda dokunulunca.

- `[A+iOS]` Ön plana dönüş kablolamasının uçtan uca testi (Android: `ProcessForegroundReturns` ve `ExactAlarmPermissionReceiver` için Robolectric · iOS: arka plana alıp dönen XCUITest); şu an sinyal fake ile sınanıyor, Android'de her `ON_START`'ın yayılması ve abonelik anındaki yeniden oynatma hiçbir testte yok
- `[A]` Yedekleme kurallarının cihazda denenmesi (`adb shell bmgr backupnow` → kaldır/kur → geri yükle; Android 12+'ta cihazdan cihaza aktarım): kurallar 2026-12-19'da yazıldı, build + lint ile doğrulandı, gerçek yedek/geri yükleme denenmedi
- `[A]` `WorkoutRepository.finishWorkout` ve `addExercise` Adım 11'den sonra yalnızca impl içinden ve testlerden çağrılıyor → arayüzden çıkar (test kurulumları bunları kullanıyor)
- `[iOS]` `ReminderRunner` bugünün antrenmanı silindi mi diye bütün bitmiş antrenmanları (setleriyle) gözlüyor → yalnızca bugünün aralığını gözle
- `[A]` `workout.started_at` index'i (geçmiş tarih aralığı sorgusu için; şema değişikliği gerekir)
- `[A]` `SaveAsRoutineDialog` workout ve history'de neredeyse aynı → `ui/components`'te tek bileşen (Spec §6)
- `[A]` Cihaz testi (`FitnessLogAppTest`) için HiltTestRunner + in-memory DB (`androidx.test:runner` gerekir); şu an gerçek uygulama grafiğiyle salt okuma yapan duman testi, kritik akış Robolectric'te
- `[A]` `HealthConnectGatewayImpl` testi için `HealthConnectClient`'ın enjekte edilebilir olması — iOS'ta platform servisleri baştan protokol arkasında
- `[A]` `HealthConnectGatewayImpl.availability()` testi (NOT_INSTALLED dalı yalnızca API 28–33'te; Robolectric'e ek SDK jar'ı gerekir) — iOS'ta uygunluk dalları fake ile test ediliyor
- `[A]` Hatırlatıcı worker'ının gerçek WorkManager ile testi (`WorkManagerTestInitHelper` + `TestDriver`; şu an fake + Hilt testi)
- `[iOS]` Ayarlar'daki Sağlık bölümü için XCUITest (izin kartı dahil; şimdilik ViewModel testleri + elle uçtan uca)
- `[A+iOS]` Süre girişi (dk + sn alanları) için kalıcı UI testi: aktif antrenman ve Geçmiş'te düzenleme (Android: Robolectric Compose — 4. hanenin ve harfin reddi, iki alanda birlikte hata işareti · iOS: XCUITest; 2026-12-22'de geçici testle simülatörde denendi, Geçmiş düzenleme denenmedi)
- `[A]` AboutLibraries lisans metinlerini repoya koyup (`configPath`) build'i ağdan bağımsız yapma
- `[A]` MockK version catalog'da ve `testImplementation`'da var ama hiçbir testte kullanılmıyor → kaldır ya da kullan (`android/CLAUDE.md`'deki "JUnit5/JUnit4, MockK" ifadesi de gerçekte JUnit 4)
- `[A]` Testlerdeki `ExperimentalCoroutinesApi` opt-in uyarıları (`ReminderWorkerHiltTest` vb.)
- `[iOS]` XCUITest ortak yardımcı dosyası (`waitFor`, `selectInPicker`, `typeNumber` üç test sınıfında kopya)
- `[iOS]` `ScriptedRoutineRepository` test yardımcısını `WorkoutTestSupport.swift`'e taşı (iki test dosyası kullanıyor)
- `[iOS]` Preview örnek verisinde sabit egzersiz indeksleri yerine ada göre arama
- `[iOS]` `SyncHealth` tek değerlik okumaları için gözlem yerine tek seferlik `isEnabled()` / `workout(id:)` (sadeleştirme); aynı desen `HasWorkoutOnDate` ve `ExportWorkoutsCsv`'de
- `[iOS]` CSV'nin `Data`'sının da arka planda üretilmesi ve `WorkoutCsvExport`'ta metin + veri çift kopyasının kaldırılması (kişisel ölçekte etkisiz)
- `[A]` `PlaceholderContent`'in kendisinin kaydırılabilir olması (`ScrollableCenteredBox` sarmalayıcısı kalkar)
- `[A]` Sekmeler için özel vector ikonlar (launcher ikonu Adım 10'da eklendi)
- `[A]` `RoutineIcons.kt`'deki elle tanımlı ikonları `res/drawable` vektörlerine taşıma (isteğe bağlı)
- `[A]` Compose'a özel detekt kuralları (`io.nlopez.compose.rules:detekt`)
- `[A]` detekt 2.x kararlı çıkınca `dev.detekt` plugin'ine geçiş (Gradle 10 deprecation uyarıları)
- `[A]` Hilt Kotlin 2.5 metadata desteği gelince Kotlin 2.5.x'e geçiş
- `[A]` Room 3 (`androidx.room3`, 3.0.x kararlı) geçişi: yeni artifact grubu ve SQLiteDriver tabanlı API; büyük değişiklik, seed callback'i `onCreate(SQLiteConnection)`'a taşınmalı
- `[A+iOS]` İleride sürükle-bırak sıralama gelirse `(parent_id, position)` unique index'i (migration ile)
