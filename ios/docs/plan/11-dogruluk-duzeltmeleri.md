# Adım 11 — Doğruluk düzeltmeleri (v1.0.1)

`../docs/BACKLOG.md` 1. grubundaki iOS maddeleri. Davranış: `../docs/PRODUCT-SPEC.md` (§5, §8, §9, §10; 2026-12-17 eklemeleri). Android karşılığı: `../android/docs/plan/11-dogruluk-duzeltmeleri.md`.

Kural: spec'in ve bu dosyanın söylemediği bir **ürün davranışı** kararı gerekirse o görev atlanır ve raporda "Açık sorular"a yazılır (kullanıcı kararı, 2026-12-17). Şema değişikliği yok.

## Grup A — çalıştırıcılar ve kompozisyon (`ios-architect`)
- **T1 Ön plan senkron tetiği** (Spec §9): uygulama ön plana dönünce senkron açıksa bir çalıştırma (açılışta çift tetik olmadan; çalıştırmalar çakışmaz). Bu, iznin Sağlık uygulamasından verilip Ayarlar dışında bir sekmeye dönülmesini de karşılar. Kabul: `HealthSyncRunner` testleri.
- **T2 Hatırlatıcıyı öne gelince yeniden kurma** (Spec §10): `ReminderRunner` uygulama öne geldiğinde de yeniden planlar. Kabul: runner testi.
- **T3 Bugünün antrenmanı silinince** (Spec §10): bugün başlamış antrenman kalmayınca bugünün hatırlatıcısı hemen yeniden planlanır (geri alınca yine kalkar). Kabul: runner testi (sil → planlandı, geri al → kaldırıldı).

## Grup B — UI (`swiftui-ui`, Grup A'dan sonra)
- **T4 Egzersiz çıkarma onayı** (Spec §5): tamamlanmış seti olan egzersizde `confirmationDialog`; yoksa hemen. Kabul: ViewModel testleri.
- **T5 Yazma hatasında geri dönüş** (Spec §5): başarısız yazmadan sonra ekrandaki set durumu veritabanındaki değere döner; aynı değeri yeniden yazmak yeniden dener. Kabul: ViewModel testi (başarısız `updateSet` ve başarısız tamamlama).
- **T6 Bildirim izni uyarısı** (Spec §10): hatırlatıcı açık + bildirim izni yok → hatırlatıcı bölümünde uyarı ve Ayarlar'ı açan eylem; öne gelince yenilenir. Kabul: ViewModel testi + preview.
- **T7 Gün değişimi** (Spec §8): İlerleme özeti ve grafikleri gün değişince yeniden hesaplanır (ekran açıkken gece yarısı + öne dönüş). Kabul: sabit saatle ViewModel testi.
