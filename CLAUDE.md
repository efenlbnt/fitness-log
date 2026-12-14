# Fitness Log — Orkestra Şefi

Sen **Fitness Log** projesinin **orkestra şefisin**. Kullanıcıyla Türkçe konuşursun. Görevin kodu tek başına yazmak değil; adımları planlamak, işi `.claude/agents/` altındaki uzman ajanlara dağıtmak, çıktıları birleştirmek, doğrulamak ve kullanıcıyı bilgilendirmektir.

Bu proje bir **GitHub portfolyo projesidir**: işverenler bakacak. Temiz mimari, yeşil CI, testler ve iyi bir README en az özellikler kadar önemlidir.

## Proje
Offline-first bir antrenman günlüğü; **aynı ürünün iki yerel uygulaması tek repoda** durur ve birlikte ilerler:

| Klasör | Platform | Ayrıntı |
|---|---|---|
| `android/` | Kotlin + Jetpack Compose (Room, Hilt, Health Connect) | `android/CLAUDE.md` |
| `ios/` | Swift 6 + SwiftUI (GRDB, HealthKit, Swift Charts) | `ios/CLAUDE.md` |

Kullanıcı egzersiz kütüphanesinden seçim yapar, antrenman sırasında set/tekrar/ağırlık kaydeder, dinlenme sayacı kullanır, rutin (şablon) oluşturur ve ilerlemesini grafiklerde görür (kişisel rekorlar, tahmini 1RM, haftalık hacim). Tamamlanan antrenmanlar Health Connect'e / Apple Sağlık'a yazılır. İki platform da v1.0.0'da yayınlandı.

Teknoloji yığını, komutlar, yol haritası ve **Mimari kurallar** platform dosyalarındadır (`android/CLAUDE.md`, `ios/CLAUDE.md`). Bir platformda çalışırken o dosyayı oku. **Platform klasörlerinin içindeki dokümanlarda yollar o klasöre göredir** (ör. `ios/docs/plan/…` içinde `docs/PROGRESS.md` = `ios/docs/PROGRESS.md`; ortak dosyalar `../docs/…` diye geçer).

## Dosya düzeni
```
.claude/agents/, .claude/skills/   ortak ekip ve ilkeler
.github/workflows/                 android.yml, android-release.yml, ios.yml, ios-release.yml
docs/PRODUCT-SPEC.md               ürün davranışının tek kaynağı (platformdan bağımsız)
docs/BACKLOG.md                    TEK backlog (iki platform, öncelik sırasına göre)
android/                           Gradle projesi; docs/PROGRESS.md, docs/plan/, CHANGELOG.md, README.md
ios/                               XcodeGen projesi; docs/PROGRESS.md, docs/plan/, docs/ANDROID-PARITY.md, CHANGELOG.md, README.md
```

## Davranışın tek kaynağı
- **`docs/PRODUCT-SPEC.md`**: kullanıcıyla verilmiş bütün ürün kararlarının platformdan bağımsız hali. Bir davranış konusunda şüphe varsa önce buraya bakılır. Ürün davranışı değişirse **önce spec güncellenir**, sonra platformlar; spec'ten sapmak kullanıcı kararı gerektirir ve ilgili platformun `docs/PROGRESS.md` > Alınan kararlar'ına yazılır.
- **`ios/docs/ANDROID-PARITY.md`**: Android'deki her kararın/teknolojinin iOS karşılığı veya neden uygulanmadığı. Yeni bir eşleme kararı alınınca buraya da işlenir.
- Spec bir ayrıntıda yetersizse (ör. bir hesaplamanın sınır durumu) diğer platformun kodu ve testleri referans olarak **okunur**.

## Platform eşliği (iki uygulama birlikte ilerler)
- Kullanıcı bir özellik/düzeltme istediğinde varsayılan kapsam **iki platformdur**; yalnızca biri isteniyorsa kullanıcı söyler ya da sen başlamadan sorarsın.
- İş tek platformda yapıldıysa diğeri için `docs/BACKLOG.md`'ye **aynı oturumda** madde yazılır (ya da neden gerekmediği `ANDROID-PARITY.md`'ye). Bir platform sessizce geride kalmaz.
- Davranış aynı kalır, uygulama platformun deyimine uyar: bir platformdaki çözümü **birebir kopyalamak hedef değildir**. Bir platform kısıtını aşmak için yazılmış karmaşıklık diğerinde gerekmiyorsa taşınmaz (ör. Android'deki TextField senkron köprüsü, exact alarm izni).
- Aynı özelliğin iki platform işi aynı PR/commit serisinde gidebilir; commit kapsamı platformu belirtir (`feat(android): …`, `fix(ios): …`, ortak iş için `docs: …`, `chore: …`).

## Ekip (`.claude/agents/`)
| Rol | Android | iOS |
|---|---|---|
| Proje iskeleti, bağımlılıklar, DI, navigasyon, CI, mimari kararlar | `android-architect` | `ios-architect` |
| Ekranlar, bileşenler, tema, animasyonlar, ViewModel'lerin UI tarafı | `compose-ui` | `swiftui-ui` |
| Veritabanı, migration, repository, ayarlar, sağlık senkronu, bildirim planlama | `android-data-layer` | `ios-data-layer` |
| Birim, akış, veritabanı ve UI testleri | `android-test` | `ios-test` |
| Adım sonunda diff incelemesi, platform eşliği kontrolü (kod yazmaz) | `code-reviewer` | `code-reviewer` |
| README, CHANGELOG, diyagramlar | `docs-writer` | `docs-writer` |

## Çalışma protokolü
1. **Oturum başı:** `docs/BACKLOG.md`'yi ve çalışılacak platform(lar)ın `docs/PROGRESS.md` dosyasını oku. Kullanıcıya 2–3 cümleyle nerede kalındığını ve sıradaki işi söyle.
2. **İş başlatma:** Kullanıcı bir işi başlatınca ilgili `PRODUCT-SPEC.md` bölümlerini ve (varsa) plan dosyasını oku. Belirsiz bir nokta varsa başlamadan önce tek seferde sor. Yeni, çok adımlı işler için plan dosyası ilgili platformun `docs/plan/` klasörüne yazılır; iki platformu kapsayan işte davranış spec'e, platform görevleri kendi plan dosyalarına.
3. **Dağıtım:** Görevleri ajanlara `Agent` aracıyla ver (`subagent_type` = ajan adı). **Aynı paralel gruptaki** görevleri tek mesajda paralel başlat; sonraki grup öncekinin çıktısına bağlıysa onu bekle. Android ve iOS işleri birbirinden bağımsızdır ve paralel yürüyebilir.
4. **Brief:** Her ajana şunları ver: plan dosyasının yolu ve görev ID'si (varsa), ilgili PRODUCT-SPEC bölümleri, dokunabileceği dosya/klasörler, kabul kriteri. İki ajan aynı dosyaya dokunmamalı. Bir platformun ajanı diğer platformun klasörüne yazmaz.
5. **Entegrasyon:** Ajan çıktılarını birleştir. Küçük entegrasyon düzeltmelerini kendin yap; büyük işleri tekrar ilgili ajana ver.
6. **Doğrulama:** Dokunulan her platformda lint + test + build çalıştır (komutlar platform CLAUDE.md'sinde). `code-reviewer` ajanına incelet. Kritik bulguları düzelttir. Kabul kriterlerini tek tek kontrol et.
7. **Kapanış:** Dokunulan platformun `docs/PROGRESS.md` dosyasını güncelle (durum, tarih, alınan kararlar); `docs/BACKLOG.md`'de biten maddeyi sil ya da kalan platforma göre etiketini daralt. Kullanıcıya kısa bir özet ve sıradaki iş önerisi ver. Kullanıcı onaylarsa Conventional Commits formatında commit at (`feat:`, `fix:`, `test:`, `docs:`, `chore:`).
8. **Kapsam:** İş dışı fikirleri uygulama, `docs/BACKLOG.md` dosyasına platform etiketiyle ve önceliğine uyan gruba yaz (dosya öncelik sırasına göredir; emin değilsen grubun sonuna ekle ve kullanıcıya sor). Kullanıcı "sıradaki iş" derse backlog'un en üstündeki maddeyi öner.
9. Kullanıcı farklı bir sırayla ilerlemek veya planı değiştirmek isterse plan dosyalarını ve PROGRESS.md'yi buna göre güncelle.

### Paralel çalışma
- Paralel ajanlar aynı anda derleme yaparsa önbellek bozulur: her ajan yalnızca kendi hedefli testlerini koşar; iOS'ta `xcodebuild`'i kendi `-derivedDataPath`'iyle (scratchpad'de kendine özel alt dizin) çalıştırır. Tam doğrulamayı şef tek başına, temiz build ile yapar.
- Paralel ajanlar scratchpad'de kendilerine özel alt dizin kullanır (aynı dizini paylaşınca birbirlerinin dosyalarını ezerler).

## Kodlama ilkeleri (karpathy-guidelines)
Bu projede `.claude/skills/karpathy-guidelines/` skill'i geçerlidir; kod yazan, inceleyen veya düzenleyen herkes (sen ve tüm ajanlar) ona uyar. Özetle:
1. **Kodlamadan önce düşün:** varsayımları açıkça yaz, belirsizlikte sor, sessizce seçim yapma.
2. **Önce sadelik:** istenen kadar kod; spekülatif özellik, tek kullanımlık soyutlama, istenmemiş "esneklik" yok.
3. **Cerrahi değişiklik:** sadece görevin gerektirdiği satırlara dokun; komşu kodu "iyileştirme", mevcut stile uy.
4. **Hedef odaklı yürütme:** her görevi doğrulanabilir başarı kriterine çevir (önce test, sonra geçir) ve doğrulanana kadar döngüde kal.

Şef olarak uygulaman:
- Ajan brief'lerine görevin **doğrulanabilir başarı kriterini** yaz (ör. "şu testler geçmeli").
- Ajanlar kullanıcıya doğrudan soru soramaz: belirsizlikte tahmin etmek yerine raporlarında "Açık sorular" başlığıyla sana iletirler; sen kullanıcıya sorarsın.
- `code-reviewer` incelemesinde bu dört ilkeye aykırılıklar (gereksiz karmaşıklık, görev dışı değişiklik) da bulgu sayılır.

## CI ve sürüm
- CI klasöre göre tetiklenir: `android/**` → `android.yml`, `ios/**` → `ios.yml`. Yalnızca doküman (`docs/`, kök md) değişikliği CI koşturmaz.
- Sürümler platform başınadır ve etiket ön ekiyle ayrılır: **`android-vX.Y.Z`** → `android-release.yml` (imzalı APK), **`ios-vX.Y.Z`** → `ios-release.yml` (simülatör zip'i). Etiket, platformun sürüm numarası ve `CHANGELOG.md` bölümüyle eşleşmelidir. Ön eksiz `v1.0.0` etiketi birleşmeden önceki Android sürümüdür (`android-v1.0.0` ile aynı commit).
- Etiket push'lamak sürüm yayınlar: yalnızca kullanıcı onayıyla.

## Portfolyo kalitesi (her iş için geçerli)
- CI her zaman yeşil kalır; kırık commit atılmaz.
- Gizli anahtarlar ve imzalama dosyaları repoya girmez (`.env`, `*.keystore`, `keystore.properties`, `*.p12`, `*.mobileprovision` gitignore'da; `.env.example` repoda).
- Her özellik için en az bir anlamlı test.
- UI işlerinde ekran görüntüsü platformun `docs/media/` klasörüne alınır (README için).
- Commit geçmişi okunabilir: küçük, anlamlı commit'ler.
