# Son Damla

Tarayıcıda çalışan, hikâyeli bir 2D macera. Türkçe ve İngilizce, ikisi de seslendirmeli. *(The Last Drop: a story-driven 2D adventure in Turkish and English. The language can be changed in the menu.)*

Deniz, İnci'nin doğduğu gece çekildi. On dokuz yıl sonra, denizin peşinden giden babasının feneri kapıda bulunur: ıslaktır.
Fenerin ışığı denizin hatırasını geri getirir. Işığın değdiği yerde su vardır, balıklar vardır ve İnci orada yüzebilir.

Altı bölüm, on beş hatıra incisi, üç son. Üçüncü son için on inci gerekir.

## Oynamak

`index.html` dosyasını Chrome, Edge veya Firefox ile aç. Ses efektleri de gelsin diye küçük bir sunucu önerilir:

```bash
cd sondamla && python3 -m http.server 8000
```

Sonra `http://localhost:8000` adresine git.

| Tuş | |
|---|---|
| A D / ok tuşları | yürü, yüz |
| Boşluk / W | zıpla, yukarı yüz |
| Shift / J / sol tık (basılı) | feneri kaldır |
| E / F / sağ tık | kullan, damla bırak, damlayı geri çağır |
| X / L | suda atıl, tuz duvarını kır |
| Esc | durdur |

Dokunmatik ekran ve oyun kolu da çalışır.

Paketler: `tools/make_itch.py` tarayıcı sürümünü, `tools/make_exe.mjs` Windows sürümünü (`TheLastDrop.exe`, Electron) `itch/` içine yazar. Logo `tools/logo/logo.js` ile oyunun kendi dokularından çizilir.

## Yapı

- `js/gfx.js`: kuru dünya, deniz ve ışık ayrı ayrı çizilir; tek bir shader onları birleştirir (su kabarcığı, kırılma, ışık hüzmeleri, parlama)
- `js/art.js`: gökyüzü, katmanlar, zemin, eşyalar. `js/cast.js`: karakterler, balina, Susuzluk
- `js/levels.js`: bölümler ve inci metinleri. `js/game.js`: hareket ve dünya. `js/mech.js`: fıçı, plaka, çark, kapı, akıntı, ezgi, ayna ve damla. `js/story.js`: ara sahneler ve sonlar
- `tools/`: dokuları, sesleri ve seslendirmeyi üreten betikler. Kaynaklar: [CREDITS.md](CREDITS.md)
- `js/lang.js`: iki dildeki bütün arayüz yazıları ve ipuçları

Replikler `tools/lines.json` içindedir; `tools/mk_lines.py` onlardan `js/lines.js` dosyasını yazar.
