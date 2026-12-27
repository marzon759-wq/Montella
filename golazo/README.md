# GOLAZO: Gerçekçi Futbol (Minecraft 1.20.1 Forge)

11'e 11 futbol: insan modelli animasyonlu futbolcular, gerçek top fiziği, yayın kamerası, kurallar, stadyum ve taraftar.
Bütün model, animasyon, doku ve sesler özgündür. Reklamlar uydurmadır. Kulüpler bilinen takımlardan esinlenir, ama adları değiştirilmiştir; armaları ve oyuncu fotoğrafları kullanılmaz. Oyuncu adları uydurmadır ya da değiştirilmiştir.

## Kurulum
1. Minecraft 1.20.1 için Forge 47.x kur.
2. `dist/golazo-1.20.1-forge-1.2.0.jar` dosyasını `mods` klasörüne at. Başka mod gerekmez.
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
| F, Ctrl+F | çalım (aşağıya bak) | |
| 1-6 / fare tekerleği | vuruş stili (aşağıya bak) | |
| Q | | oyuncu değiştir |
| Ctrl | şutla birlikte: plase (falsolu) | |
| C | kamera: Yayın / Yakın / Oyuncu | |
| M | menü, maçtan çık | |

### Oyun kolu
Xbox, PlayStation ve Switch Pro kolları tanınır (USB ya da Bluetooth). Kolu tak, oyuna gir; **Start / Options** maç menüsünü açar. Menüdeki **Oyun Kolu** düğmesi FIFA ve PES düzeni arasında geçer ya da kolu kapatır. Titreşim yoktur.

| Kol (Xbox / PlayStation) | İş |
|---|---|
| Sol çubuk, RT / R2 | koş (az itersen yürür), depar |
| A / ✕ | pas, ayakta müdahale |
| B / ○ (PES düzeninde X / □) | şut, kayarak müdahale |
| X / □ (PES düzeninde B / ○) | havadan pas, orta |
| Y / △ | ara pası |
| LB / L1 | oyuncu değiştir |
| RB / R1 | plase |
| Sağ çubuk | makas, elastico, geri çekme; basınca (R3) sahte şut |
| LT / L2 + sağ çubuk | gökkuşağı, taban kaydırma, rulet; R3 topuk-topuk |
| Yön tuşları | vuruş stili |
| Back / Share | kamera |

Menüde: yön tuşları gezer, A seçer, B kapatır, LB / RB takım değiştirir, Start maçı başlatır.

### Çalımlar
Yön tuşu, oyuncunun koştuğu yöne göredir.

| Yön | F | Ctrl + F |
|---|---|---|
| yön yok | sahte şut | topuk-topuk |
| ileri | makas | gökkuşağı (topu rakibin üstünden aşırır) |
| yana | elastico | taban kaydırma |
| geri | geri çekme | rulet |

Çalım her zaman tutmaz: rakibe tam yaklaşırken yap. Üst üste aynı çalımı denersen rakip alışır.

### Vuruş stilleri
1 Normal, 2 Plase (falsolu, köşeye), 3 Füze (çok sert, havada titrer), 4 Trivela (dış falso), 5 Aşırtma (kaleci öne çıktıysa), 6 Rabona.
Röveşata, vole, uçan kafa ve topuk pası, top uygun yere geldiğinde kendiliğinden çıkar.

### Takımlar
22 milli takım ve 24 kulüp. Menüdeki **Milli / Kulüp** düğmesi listeyi değiştirir, **?** rastgele takım seçer.

Tuşlar Seçenekler > Kontroller > GOLAZO Futbol bölümünden değişir.
Zorluklar: Amatör, Pro, Efsane. Arkadaşların menüden **Maça Katıl** ile aynı takıma ya da karşına geçebilir.

## Dünyanda serbest oyun
Yaratıcı mod sekmesi **GOLAZO Futbol**: top (vur, üstünden koş), kale (golü algılar), düdük (menüyü açar), saha çimi, koltuklar, tribün blokları.

## Komutlar
- `/golazo mac <ev> <deplasman>` (veya `start`)
- `/golazo katil home|away` (veya `join`), `/golazo cik` (veya `leave`)
- `/golazo build_stadium_here confirm`: bulunduğun yere stadyum yapar. **174 x 134 blokluk alanı siler, geri alınamaz.**

## Derleme
`gradle build` (Java 17). Üretilen dosyalar `tools` içindedir: `teams.py` (takımlar), `gen_player.py` (futbolcu modeli), `gen_people.py` (ten, yüz, forma), `gen_textures.py`, `gen_sounds.py`, `gen_data.py` (numpy, scipy, scikit-image, fast-simplification, Pillow, ffmpeg).
Minecraft'sız testler `tools/test` içinde: `SimTest` (istatistik), `HumanTest` (rastgele tuşlar), `PlayTest` (zorluk dengesi), `TrickTest` (çalımlar ve vuruş stilleri), `PassStat` (pasların akıbeti), `model/ContactTest` (ayak topa gerçekten değiyor mu; JOML ister).

---
**English:** realistic 11-a-side football for Forge 1.20.1. Drop the jar into `mods`, press **M** in a world and kick off. RMB pass/tackle, LMB shoot/slide (hold for power), Space lob, E through ball, F or Ctrl+F plus a direction for eight skill moves, 1-6 or wheel for the kick style, Q switch, Shift sprint, Ctrl finesse, C camera. Game controllers work too (FIFA or PES layout, Start opens the menu). All assets are original; adverts are made up. 22 nations and 24 clubs; the clubs are inspired by known sides under altered names, without their crests.
