# Kesintili (Preemptive) EDF Çizelgelemeli Tavuk Çiftliği Simülasyonu

Gerçek Zamanlı Sistemler (Real-Time Systems) dersi kapsamında Java ile geliştirilmiş eşzamanlı (multithreaded) simülasyon uygulaması.

## Sistem Özeti

- **Paylaşılan Kaynak & Zamanlayıcı (`FeederMonitor`):** Aynı anda en fazla **3** tavuğun yem yiyebildiği monitör yapısı (`ReentrantLock` ve `Condition` ile senkronize).
- **İş Parçacıkları (`Chicken`):** Her tavuk bağımsız bir iş parçacığı olarak çalışır ve `SATIATED` (`TOK`), `HUNGRY` (`ACIKTI`), `EATING` (`YİYOR`) ve `DEAD` (`ÖLÜ`) durumları arasında geçiş yapar.
- **Zaman Parametreleri:**
  - C: Tam doyma süresi (sn)
  - T: Tam tok kalma süresi (sn)
  - S: Açlık ölüm eşiği / deadline süresi (sn)
- **Kesintili (Preemptive) EDF:** Yemlik doluyken dışarıda bekleyen tavukların kalan deadline süreleri içeride yiyenlerden daha erken ise, içerideki en geç deadline'lı tavuk kovulur ve yediği süreye oranla kısmi tokluk ($T_{\text{yeni}}$) kazanır.
- **Görselleştirme & Grafik:** 10 tavuk için anlık durum paneli ve 3 ilerleme çubuğu; 90 saniye sonunda `0-90 sn` ve `-100%` ile `+100%` doygunluk ekseninde 10 renkli çizgi grafiği.

## Proje Yapısı

- `ChickenState.java` — Tavuk durumları ve Türkçe etiketleri
- `ChickenParams.java` — Tavukların $C, T, S$ parametreleri
- `Chicken.java` — Tavuk yaşam döngüsü, kısmi tokluk ve geçmiş kaydı
- `FeederMonitor.java` — `ReentrantLock` / `Condition` monitörü, EDF seçimi ve preemption mantığı
- `SatietyChartPanel.java` — 90 saniyelik doygunluk/açlık çizgi grafiği bileşeni
- `SimulationApp.java` — Swing arayüzü, 1 saniyelik zamanlayıcı ve ana çalıştırıcı

## Derleme ve Çalıştırma

```bash
javac *.java
java SimulationApp
```
