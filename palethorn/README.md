# Palethorn (Solgundiken) — Minecraft 1.20.1 Forge

![Palethorn](docs/palethorn.jpg)

Gözsüz, solgun, sırtı iğneli, dört uzun bıçak uzuv üstünde yürüyen bir avcı. Görmez; adımlarını duyar.

## Kurulum
1. Minecraft 1.20.1 için Forge 47.x kur.
2. `dist/palethorn-1.20.1-forge-1.0.0.jar` dosyasını `mods` klasörüne at. Başka mod gerekmez. Çok oyunculuda hem sunucuda hem oyuncularda olmalı.

## Yaratık
- **Duyarak avlanır.** Yaklaşık menziller: eğilme 4–7, durma 12, yürüme 24, koşma 42 blok.
- **Pusuya yatar.** Önce uzaktan çevrende dolanır, ona bakarsan donar; sonra kükrer ve saldırır.
- **Saldırılar:** sağ/sol saplama, yere çakma, sıçrama, bıçağa geçirip kaldırma ve fırlatma. Havadayken 16 hasar verirsen bırakır. Yaralar kanatır.
- **Kaçış zor:** duvara tırmanır, 1×2 tünele katlanıp girer, tahta kapı kırar. Canı %35'in altına inince azgınlaşır.
- **Geceleri** (varsayılan: 2. günden sonra) seyrek doğar, topraktan çıkar; gündüz yeniden gömülür. 160 canı vardır.

## Eşyalar
Kara Bıçak, Fildişi İğne (fırlatılır) ve Solgun Deri düşürür. Bunlardan **Kazıklayan** silahı yapılır; sağ tık ileri atılır. Yaratık yumurtası ve üç ilerleme de vardır.

## Komutlar (hile izni gerekir)
| Komut | Ne yapar |
|---|---|
| `/summon palethorn:palethorn` | çağırır |
| `/palethorn act <ad>` | en yakındakine bir hareket yaptırır (`roar`, `slam`, `impale`, `leap`, `emerge`…; Tab ile listelenir) |
| `/palethorn hunt` / `calm` | avı başlatır / durdurur |

## Ayarlar
`config/palethorn-common.toml`: can, hasar, duyma, pusu, kazığa geçirme, kapı kırma, doğma sıklığı ve ilk gece.
`config/palethorn-client.toml`: ıslak parıltı (gölgelendirici paketiyle bozuk görünürse kapat) ve ayrıntı mesafesi.

## Kaynaktan derleme
Java 17 ve Gradle 8 ile `gradle build` → `build/libs`. Model, doku ve sesler `tools/` içindeki betiklerle üretilir (`build.py 2048`, `gen_sounds.py`, `gen_assets.py`).

---
**English:** an eyeless ambush hunter for Forge 1.20.1 with its own sculpted mesh, procedural four-blade walking, wall climbing and eleven keyframed actions. Drop the jar from `dist/` into `mods` (client and server); no dependencies. It hunts by sound: sneak to survive.
