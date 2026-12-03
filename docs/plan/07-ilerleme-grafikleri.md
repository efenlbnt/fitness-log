# Adım 07 — İlerleme grafikleri ve kişisel rekorlar

**Proje:** Fitness Log · **Bağımlılık:** Adım 06 · **Tahmini süre:** 1.5 gün

## Hedef
Portfolyonun en göz alıcı ekranı: egzersiz bazlı ilerleme grafikleri ve kişisel rekorlar.

## Görevler
Gruplar sırayla yürür (A → B → C). Aynı gruptaki görevler paralel ajanlara verilebilir.

### Grup A (tek görev)
- [ ] **T1** · `android-architect` — Use case'ler: tahmini 1RM (Epley: w × (1 + r/30)), egzersiz başına en iyi set / en yüksek 1RM / en yüksek hacim, haftalık toplam hacim, antrenman serisi (streak).

### Grup B (paralel çalışabilir)
- [ ] **T2** · `compose-ui` — İlerleme ekranı: özet kartları (bu hafta antrenman, hacim, streak), Vico ile haftalık hacim bar grafiği, egzersiz seçip 1RM çizgi grafiği (zaman aralığı: 1A/3A/1Y/Tümü).
- [ ] **T3** · `compose-ui` — Antrenman bitince yeni rekor kırıldıysa kutlama animasyonu ve rozet.
- [ ] **T4** · `android-test` — 1RM, PR tespiti ve streak hesaplama testleri (sınır durumlar: boş veri, aynı gün iki antrenman).

### Kapanış
- [ ] **T5** · `code-reviewer` — Adımın diff'ini incele; kritik bulgular ilgili ajana düzelttirilir.

## Kabul kriterleri
- [ ] Grafikler boş veri ile çökmüyor ve anlamlı boş durum gösteriyor
- [ ] PR tespiti testlerle doğrulanmış
- [ ] Ekran görüntüsü/GIF `docs/media/` altında
- [ ] Lint, test ve build yeşil
- [ ] `docs/PROGRESS.md` güncellendi

## Şefe notlar
- Demo için ayarlarda (sadece debug build) 'örnek veri üret' butonu eklemek README ekran görüntüleri için çok faydalı.
