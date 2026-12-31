# GELGİT ÇANI / TIDEBELL

Minecraft **Forge 1.20.1** için hikâyeli, özgün bir korsan macerası. Başka mod gerekmez.
An original story-driven pirate adventure for Minecraft Forge 1.20.1. No other mods needed. Voices are Turkish, subtitles Turkish / English.

Yedi yıl önce deniz çekildi ve dönmedi. Çakır Reis o gece dümendeydi. Şimdi kuru deniz tabanını geçecek, kurmalı tayfayla dövüşecek
ve zamanı durduran Amiral Sarkaç'ın karşısına çıkacak. İki son var.

## Kurulum
1. Minecraft 1.20.1 için Forge 47 veya üstünü kur.
2. `dist/tidebell-1.20.1-forge-1.0.0.jar` dosyasını `mods` klasörüne koy.
3. Bir dünya aç, sohbetteki bağlantıya tıkla ya da `/gelgit basla` yaz (hile izni gerekmez).

Mod kendi boyutunu eklediği için oyun, dünyayı ilk yeniden açışta "deneysel ayarlar" uyarısı verebilir; devam et de, bir daha sormaz.
Dövüşte yenilirsen aynı yerden sürer, her yenilgi bir sonraki denemeyi biraz kolaylaştırır; Amiral, ulaştığın evreden devam eder.

## Tuşlar (Ayarlar > Kontroller'den değişir)
| Tuş | Hareket |
|---|---|
| Sol tık | Kılıç, üç vuruşluk seri |
| R | Döner ağır darbe |
| Sağ tık (basılı) | Savunma; tam vuruş anında basarsan savuşturma |
| Sol Alt | Yuvarlanma (alevli darbeler savunulmaz, kaçılır) |
| G / H | Tabanca / merhem |
| Boşluk (basılı) | Ara sahneyi geç |

## Komutlar
- `/gelgit basla`, `/gelgit bitir`, `/gelgit bolum 1..5` (`/tidebell start | stop | chapter`)

Hikâye kendi boyutunda geçer; asıl dünyana dokunmaz, bitince eski yerine dönersin. Bir dünyada hikâyeyi aynı anda bir oyuncu oynar.

## Geliştirme
`gradle build` (JDK 17). Modeller, dokular, sesler ve diller `tools/` içindeki betiklerden üretilir:
`gen_rigs.py`, `gen_sounds.py`, `gen_lang.py`, `gen_voices.py <Piper ses klasörü>`; `preview.py` modelleri ve animasyonları oyunu açmadan gösterir.
`TIDEBELL_AUTOTEST=play:0 gradle runClient` hikâyeyi baştan sona kendi kendine oynar.

Hikâye, karakterler, müzik ve efektler bu mod için sıfırdan yapıldı. Konuşmalar Piper'ın `tr_TR-dfki-medium` sesiyle üretildi.
