# Montella Fest

Forza Horizon tarzında, tamamen çevrimdışı çalışan açık dünya mobil yarış oyunu.
Godot 4.6.2 (Mobile/Vulkan) ile yapıldı; modeller Blender'da Python koduyla üretildi.

![Sahil](screenshots/sahil-sprinti.jpg)
![Gece kasabası](screenshots/gece-kasabasi.jpg)

## Kurulum (Android)
`dist/MontellaFest.apk` dosyasını telefona atıp açın, "bilinmeyen kaynak" iznini verin.
Android 7.0+, 64 bit ARM işlemci ve Vulkan desteği gerekir.

## İçerik
- 3 × 3 km harita: sahil, kasaba, festival alanı, çöl kanyonu, orman ve karlı yanardağ
- Sürüşü farklı 6 kurgusal araç (4 ayrı motor sesi); 12 boya, araç başına 4 dalda 3 yükseltme
- 8 yarış, 7 rakip, 3 zorluk; sürüş çizgisi, geri sarma
- 5 radar, 4 drift bölgesi, 5 tehlike rampası, 25 XP panosu, yetenek zinciri
- Gece/gündüz, yağmur, trafik, GPS'li harita, fotoğraf modu, Türkçe/İngilizce

## Kontroller
| | Dokunmatik | Klavye | Gamepad |
|---|---|---|---|
| Direksiyon | ◀ ▶ (veya sürükleme / telefonu eğme) | A D / oklar | Sol çubuk |
| Gaz / fren | Sağdaki pedallar | W S / oklar | RT / LT |
| El freni | (P) | Boşluk | A |
| Geri sar / sıfırla | Düğmeler | R / T | – |
| Kamera / harita | Düğme / mini harita | C / M | – |
| Etkinliğe gir | Ekrandaki pano | E / Enter | – |

Takılma olursa Ayarlar > Grafik'i düşürün. Oyun çözünürlüğü ve gerekirse kaliteyi kendisi de düşürür.

## Kaynaktan derleme
```
pip install bpy numpy scipy pillow
python3 blender/cars.py export      # araçlar
python3 tools/placement.py          # yollar ve yerleşim (sonra tools/lampmap.py)
python3 tools/audio.py              # sesler
godot --headless --path game --import
godot --headless --path game --export-release Android ../dist/MontellaFest.apk
```
Dışa aktarma için kendi imza anahtarınızı `GODOT_ANDROID_KEYSTORE_RELEASE_*` değişkenleriyle verin.
Dokular ve arazi depoda hazırdır; `tools/textures.py` ve `tools/worldgen.py` yalnızca baştan üretmek içindir.

## Testler
```
godot --headless --path game --fixed-fps 60 -- --race=0,5   # yarışları otomatik bitirir
godot --headless --path game --fixed-fps 60 -- --free=1     # menü, dokunma, garaj, geri sarma, kayıt
godot --headless --path game --fixed-fps 60 -- --phys=1     # hızlanma, fren, yol tutuş
godot --headless --path game --fixed-fps 60 -- --chaos=1    # rastgele arazi sürüşü
```
