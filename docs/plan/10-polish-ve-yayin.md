# Adım 10 — Cila, testler, README ve sürüm

**Proje:** Fitness Log · **Bağımlılık:** Adım 09 · **Tahmini süre:** 1–2 gün

## Hedef
Portfolyoya hazır: tutarlı UI, yeşil CI, güçlü README, indirilebilir APK.

## Görevler
Gruplar sırayla yürür (A → B → C). Aynı gruptaki görevler paralel ajanlara verilebilir.

### Grup A (paralel çalışabilir)
- [ ] **T1** · `compose-ui` — UI turu: boş durumlar, yükleme durumları, geçiş animasyonları, tablet/yatay düzen kontrolü, uygulama ikonu (adaptive) ve splash.
- [ ] **T2** · `android-test` — Eksik testleri tamamla; kritik akış için uçtan uca Compose testi (antrenman başlat → set kaydet → bitir → geçmişte gör).

### Grup B (paralel çalışabilir)
- [ ] **T3** · `android-architect` — Release build: R8/minify, imzalama için `keystore.properties` (gitignore'da), GitHub Actions'ta tag push'unda imzalı APK'yı GitHub Release'e yükleyen iş akışı.
- [ ] **T4** · `docs-writer` — Final README: ekran görüntüleri/GIF, özellikler, mimari Mermaid diyagramı, teknoloji gerekçeleri, APK indirme linki. CHANGELOG `v1.0.0`.

### Kapanış
- [ ] **T5** · `code-reviewer` — Adımın diff'ini incele; kritik bulgular ilgili ajana düzelttirilir.

## Kabul kriterleri
- [ ] `v1.0.0` tag'i ile GitHub Release'te APK var
- [ ] README'de en az 4 ekran görüntüsü ve 1 GIF
- [ ] detekt/ktlint uyarısı yok
- [ ] Lint, test ve build yeşil
- [ ] `docs/PROGRESS.md` güncellendi

## Kullanıcıdan beklenen
- İmzalama anahtarı (keystore) oluşturmak ve GitHub Secrets'a eklemek senin işin — şef adımları anlatır
- Ekran kaydı/GIF için emülatörden kayıt al
