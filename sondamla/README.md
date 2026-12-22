# Son Damla

Tarayıcıda çalışan, hikâyeli bir 2D macera. Türkçe ve seslendirmeli.

Deniz, İnci'nin doğduğu gece çekildi. On dokuz yıl sonra, denizin peşinden giden babasının feneri kapıda bulunur: ıslaktır.
Fenerin ışığı denizin hatırasını geri getirir. Işığın değdiği yerde su vardır, balıklar vardır ve İnci orada yüzebilir.

Beş bölüm, on hatıra incisi, üç son.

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
| Esc | durdur |

Dokunmatik ekran ve oyun kolu da çalışır.

## Yapı

- `js/gfx.js`: kuru dünya, deniz ve ışık ayrı ayrı çizilir; tek bir shader onları birleştirir (su kabarcığı, kırılma, ışık hüzmeleri, parlama)
- `js/art.js`: gökyüzü, katmanlar, zemin, eşyalar. `js/cast.js`: karakterler, balina, Susuzluk
- `js/levels.js`: bölümler ve inci metinleri. `js/game.js`: hareket ve dünya. `js/story.js`: ara sahneler ve sonlar
- `tools/`: dokuları, sesleri ve seslendirmeyi üreten betikler. Kaynaklar: [CREDITS.md](CREDITS.md)

Replikleri değiştirirken `tools/lines.json` ile `js/lines.js` aynı kalmalı.
