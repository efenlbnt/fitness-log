# Adım 04 — Aktif antrenman kaydı akışı

**Proje:** Fitness Log · **Bağımlılık:** Adım 03 · **Tahmini süre:** 2 gün

## Hedef
Uygulamanın kalbi: antrenmanı başlat, egzersiz ekle, set kaydet, dinlenme sayacı, antrenmanı bitir.

## Görevler
Gruplar sırayla yürür (A → B → C). Aynı gruptaki görevler paralel ajanlara verilebilir.

### Grup A (tek görev)
- [ ] **T1** · `android-architect` — Use case'ler: `StartWorkout`, `AddExerciseToWorkout`, `LogSet`, `FinishWorkout`, `DiscardWorkout`. Devam eden antrenmanın uygulama kapanınca kaybolmaması (DB'de `finishedAt = null`).

### Grup B (paralel çalışabilir)
- [ ] **T2** · `compose-ui` — Aktif antrenman ekranı: süre sayacı, egzersiz kartları, set satırları (ağırlık/tekrar giriş, tamamla checkbox'ı, önceki antrenmandaki değerleri ipucu olarak göster), egzersiz ekle, bitir/iptal diyalogları.
- [ ] **T3** · `compose-ui` — Dinlenme sayacı: set tamamlanınca otomatik başlayan, +/-15 sn ayarlanabilen, bitince titreşim veren üst banner.
- [ ] **T4** · `android-test` — Use case testleri + ViewModel state geçiş testleri (Turbine).

### Grup C (tek görev)
- [ ] **T5** · `data-layer` — Dinlenme sayacı uygulama arka plandayken de bitince bildirim göstersin (foreground service veya AlarmManager — architect kararı).

### Kapanış
- [ ] **T6** · `code-reviewer` — Adımın diff'ini incele; kritik bulgular ilgili ajana düzelttirilir.

## Kabul kriterleri
- [ ] Uygulama öldürülüp açılınca devam eden antrenman kaldığı yerden sürüyor
- [ ] Önceki ağırlık/tekrar ipuçları doğru
- [ ] Kritik akış için en az bir Compose UI testi
- [ ] Lint, test ve build yeşil
- [ ] `docs/PROGRESS.md` güncellendi

## Şefe notlar
- Bu adım büyük: A grubu bitmeden B'yi başlatma; arayüzler net olsun.
