# Gökeşiği: sonsuz ve giderek çeşitlenen sürüm

- `gk_mod.js`: modun okunabilir kaynağı (yeni taşlar, bulmacalar, değiştiriciler, bölüm üretici)
- `patch_gokesigi.py`: modu oyunun `assets/game.html` dosyasına gömer
  (`python3 patch_gokesigi.py orijinal/game.html yamali/game.html`)
- `Gokesigi-sonsuz.apk`: yamalı, yeniden imzalanmış APK

## Her bölüm yeni bir şey getirir

| Bölüm | Yeni |
|---|---|
| 4 | Hayalet taşlar: yanıp söner |
| 5 | Ayna bulmacası: mühür karşısındakini değiştirir |
| 6 | Buz taşları: kaygan |
| 7 | Hafıza bulmacası: parlama sırasını tekrarla |
| 8 | Batan taşlar: üstünde durunca iner |
| 9 | Rüzgâr: yana iter |
| 10 | Sıçrama taşları ve zamanlı mühürler |
| 12 | Dönen taşlar: daire çizer |
| 13 | Yüzen mühürler: mühür adaları inip çıkar |
| 14 | Yıldırım taşları: kızarınca üstünde durma |
| 15 | Sis |
| 16 | Gidip gelen taşlar |
| 18 | Kristal kilidi: geçit için kristal topla |
| 21 | Kum saati: kayıt noktaları arası süre sınırlı |

13. bölümden sonra her bölüm bölüm numarasından üretilir ve bunların karışımını kullanır. Bölüm ilerledikçe
bir bölümde daha fazla tür ve değiştirici bir arada gelir. Bulmacalar da birleşir (ör. zamanlı hafıza,
zamanlı ayna). Taşlar küçülür, boşluklar açılır, her şey hızlanır, kızıl taşlar daha çabuk çöker,
kayıt noktaları seyrekleşir.
