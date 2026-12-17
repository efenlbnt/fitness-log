# Adım 11 — Doğruluk düzeltmeleri (v1.0.1)

`../docs/BACKLOG.md` 1. grubundaki Android maddeleri. Davranış: `../docs/PRODUCT-SPEC.md` (§3, §4, §5, §6, §7, §8, §9, §10; 2026-12-17 eklemeleri). iOS karşılığı: `../ios/docs/plan/11-dogruluk-duzeltmeleri.md`.

Kural: spec'in ve bu dosyanın söylemediği bir **ürün davranışı** kararı gerekirse o görev atlanır ve raporda "Açık sorular"a yazılır (kullanıcı kararı, 2026-12-17). Şema değişikliği yok.

## Grup A — veri ve domain (`android-data-layer`)
- **T1 Transaction'lar** (Spec §3): egzersiz ekleme (egzersiz + ilk boş set; birden çok egzersiz tek transaction), bitirme (tamamlanmamış setleri ve setsiz egzersizleri silme + finish + kuyruk) ve rutinden başlatma tek transaction'da. Use case'lerdeki tek tek yazma döngüleri repository'nin transaction'lı metotlarına taşınır. ViewModel'in kullandığı tek çağrılı metotların (`addSet`, `updateSet`, `deleteSet`, `removeExercise`) imzası değişmez. Kabul: her yol için "ortasında hata olursa hiçbir şey yazılmaz" testi (Room in-memory); `FakeWorkoutRepository` aynı sözleşmeye uyar; mevcut testler geçer.
- **T2 Rutin aralıkları** (Spec §6): set 1..10, tekrar 1..100, dinlenme 0..600 domain'de tek tanım; rutin editörü ve `SaveWorkoutAsRoutineUseCase` onu kullanır; kaydetme değerleri aralığa çeker (iOS referansı: `RoutineLimits.swift`). Kabul: 12 setli / 150 tekrarlı / 900 sn dinlenmeli antrenman → 10 / 100 / 600; DURATION'da tekrar `null`.
- **T3 Geçmiş sırası** (Spec §7): `observeFinished*` sorgularında `started_at DESC, id DESC`. Kabul: aynı başlangıçlı iki antrenman için DAO testi.
- **T4 Ön plan senkron tetiği** (Spec §9): uygulama ön plana dönünce (process `ON_START`, ilk açılış hariç çift tetik olmadan) senkron açıksa bir çalıştırma. Kabul: `HealthConnectSyncRunner` testi (ön plan sinyali → bir çalıştırma; senkron kapalıyken yok; çalıştırmalar çakışmaz).
- **T5 Dinlenme bildirimi** (Spec §5): sayaç başlayınca/atlanınca gösterilmiş "Dinlenme bitti" bildirimi kaldırılır; exact alarm izni değişince (`ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` ve/veya ön plana dönüş) çalışan sayacın alarmı yeniden kurulur. Kabul: `RestAlarmSync` testleri.

## Grup B — UI (`compose-ui`, Grup A'dan sonra)
- **T6 Egzersiz çıkarma onayı** (Spec §5): tamamlanmış seti olan egzersizde onay diyaloğu; yoksa hemen. Kabul: ViewModel testleri (iki dal + onay/vazgeç).
- **T7 Yazma hatasında geri dönüş** (Spec §5): başarısız yazmadan sonra `sets`/`setInputs` veritabanındaki değere döner; aynı değeri yeniden yazmak yeniden dener. Kabul: ViewModel testi (başarısız `updateSet` ve başarısız tamamlama).
- **T8 Ayarlar snackbar'ı** (Spec §4 son madde): aynı hata art arda gelince ikincisi de gösterilir (egzersiz kütüphanesindeki id yaklaşımı). Kabul: ViewModel testi.
- **T9 Bildirim izni uyarısı** (Spec §10): hatırlatıcı açık + bildirim izni yok → hatırlatıcı bölümünde uyarı ve sistem bildirim ayarlarını açan eylem; `ON_RESUME`'da yenilenir. Kabul: ViewModel testi + light/dark preview.
- **T10 Gün değişimi** (Spec §8): İlerleme özeti ve grafikleri gün değişince yeniden hesaplanır (ekran açıkken gece yarısı + öne dönüş). Kabul: sahte saatle ViewModel testi.
