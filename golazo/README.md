# GOLAZO: Gerçekçi Futbol (Minecraft 1.20.1 Forge)

11'e 11 futbol: insan modelli animasyonlu futbolcular, gerçek top fiziği, yayın kamerası, kurallar, stadyum ve taraftar.
Bütün model, animasyon, doku ve sesler özgündür. Kadrolar ve reklamlar uydurmadır; gerçek oyuncu ya da marka yoktur.

## Kurulum
1. Minecraft 1.20.1 için Forge 47.x kur.
2. `dist/golazo-1.20.1-forge-1.0.0.jar` dosyasını `mods` klasörüne at. Başka mod gerekmez.
3. Sunucuda hem sunucuya hem bütün oyunculara kurulmalı.

## Oynanış
Bir dünyaya gir, **M** tuşuna bas, takımları seç, **MAÇA BAŞLA**. Stadyum kendi boyutunda kurulur; maçtan çıkınca eski yerine dönersin.

| Tuş | Top sendeyken | Top rakipteyken |
|---|---|---|
| WASD / Shift | koş / depar | koş / depar |
| Sağ tık | pas (basılı tut: uzun) | ayakta müdahale |
| Sol tık | şut (basılı tut: sert ve yüksek) | kayarak müdahale |
| Boşluk | havadan pas, orta | |
| E | ara pası | |
| F | çalım | |
| Q | | oyuncu değiştir |
| Ctrl | şutla birlikte: plase (falsolu) | |
| C | kamera: Yayın / Yakın / Oyuncu | |
| M | menü, maçtan çık | |

Tuşlar Seçenekler > Kontroller > GOLAZO Futbol bölümünden değişir.
Zorluklar: Amatör, Pro, Efsane. Arkadaşların menüden **Maça Katıl** ile aynı takıma ya da karşına geçebilir.

## Dünyanda serbest oyun
Yaratıcı mod sekmesi **GOLAZO Futbol**: top (vur, üstünden koş), kale (golü algılar), düdük (menüyü açar), saha çimi, koltuklar, tribün blokları.

## Komutlar
- `/golazo mac <ev> <deplasman>` (veya `start`)
- `/golazo katil home|away` (veya `join`), `/golazo cik` (veya `leave`)
- `/golazo build_stadium_here confirm`: bulunduğun yere stadyum yapar. **174 x 134 blokluk alanı siler, geri alınamaz.**

## Derleme
`gradle build` (Java 17). Dokular, sesler ve veri dosyaları: `python3 tools/gen_textures.py`, `gen_sounds.py`, `gen_data.py` (numpy, Pillow, ffmpeg).
Minecraft'sız testler `tools/test` içinde: `SimTest` (istatistik), `HumanTest` (rastgele tuşlar), `PlayTest` (zorluk dengesi).

---
**English:** realistic 11-a-side football for Forge 1.20.1. Drop the jar into `mods`, press **M** in a world and kick off. RMB pass/tackle, LMB shoot/slide (hold for power), Space lob, E through ball, F skill, Q switch, Shift sprint, Ctrl finesse, C camera. All assets are original; squads and adverts are made up.
