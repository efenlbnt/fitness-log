# Adım 06 — Antrenman geçmişi ve detay

**Proje:** Fitness Log · **Bağımlılık:** Adım 05 · **Tahmini süre:** 1 gün

## Hedef
Geçmiş antrenmanların takvim/liste görünümü, detay ekranı, düzenleme ve silme.

## Görevler
Gruplar sırayla yürür (A → B → C). Aynı gruptaki görevler paralel ajanlara verilebilir.

### Grup A (paralel çalışabilir)
- [ ] **T1** · `compose-ui` — Geçmiş ekranı: aylık takvim (antrenman olan günler işaretli) + liste; detay ekranı (egzersizler, setler, toplam hacim, süre).
- [ ] **T2** · `data-layer` — Tarih aralığına göre sorgular, toplam hacim hesaplayan sorgu/fonksiyon, silme (geri al Snackbar'ı ile).

### Grup B (tek görev)
- [ ] **T3** · `android-test` — Hacim hesaplama ve tarih aralığı testleri.

### Kapanış
- [ ] **T4** · `code-reviewer` — Adımın diff'ini incele; kritik bulgular ilgili ajana düzelttirilir.

## Kabul kriterleri
- [ ] Silinen antrenman Snackbar'dan geri alınabiliyor
- [ ] Hacim = Σ(ağırlık × tekrar), sadece tamamlanan setler
- [ ] Lint, test ve build yeşil
- [ ] `docs/PROGRESS.md` güncellendi
