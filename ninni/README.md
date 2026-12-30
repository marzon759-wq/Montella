# Altmış Milyon Yıllık Ninni

Tarayıcıda çalışan, Türkçe, hikâyeli 3B oyun. Hikâye, canlılar, dünyalar ve ezgi bu proje için özgün olarak yazıldı.
Modeller, animasyonlar, dokular ve sesler dosyadan okunmaz; hepsi açılışta kodla üretilir. Tek bağımlılık three.js (CDN).

## Çalıştırma

```bash
cd ninni && python3 -m http.server 8000
```

Sonra `http://localhost:8000` adresini aç.

## Kontroller

| | Klavye | Telefon |
|---|---|---|
| Yürü / süzül | WASD | Sol yarıda parmağı sürükle |
| Bak | Fare | Sağ yarıda sürükle |
| Etkileşim | E | Sağdaki düğme |
| Özel güç | F | Sağdaki düğme |
| Yüksel / alçal | Boşluk / C | Sağdaki düğmeler |
| Renkler | 1-4 | Renkli düğmeler |
| Duraklat | Esc | Duraklat |

## Dosyalar

- `js/engine.js` çizim, girdi, kamera, ara sahne yönetmeni, arayüz
- `js/flesh.js` kemik ve yumuşak hacimlerden organik model üretici, ters kinematik, yürüyüş
- `js/creatures.js` canlılar ve animasyonları
- `js/world.js` gök, arazi, su, tanecikler, ateş
- `js/audio.js` ses sentezi ve müzik
- `js/koz.js`, `js/agir.js`, `js/fener.js`, `js/gemi.js` bölümler ve sonlar
