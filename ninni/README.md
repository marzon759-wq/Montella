# Altmış Milyon Yıllık Ninni

Tarayıcıda gerçek zamanlı oynatılan, Türkçe, kadın anlatıcılı 3B animasyon filmi. Hikâye, canlılar, dünyalar ve ezgi bu proje için özgün olarak yazıldı.
Canlılar, açık lisanslı gerçek bir insan ağından biçimlendirilir; hareketler kodla, çekimler sinema kamerasıyla (uzun mercek, 2.39 kadraj, odak kaydırma) oynatılır. Tek bağımlılık three.js (CDN).

## Çalıştırma

```bash
cd ninni && python3 -m http.server 8000
```

Sonra `http://localhost:8000` adresini aç ve "Filmi izle" düğmesine bas. Boşluk ya da Esc duraklatır.

## Tek dosya

`tools/tekdosya.mjs` bütün filmi internetsiz çalışan, çift tıklayınca açılan tek bir HTML dosyasına toplar (esbuild ve three@0.180.0 gerekir).

## Dosyalar

- `js/engine.js` çizim, kamera, çekim listesini oynatan yönetmen (`cine`), arayüz
- `js/film.js` film görüntüsü: ortam gölgesi, sis, ışık huzmesi, odak, renk, gren
- `js/beden.js` beden yükleyici, deri, kürk ve göz malzemeleri, yüz ifadesi
- `js/creatures.js` canlılar ve animasyonları
- `js/flesh.js` ters kinematik, yürüyüş, yumuşak hacim üretici
- `js/world.js` gök, arazi, kaya, su, tanecikler, ateş
- `js/audio.js` müzik, seslendirme, efekt ve ninni korosu
- `js/koz.js`, `js/agir.js`, `js/fener.js`, `js/gemi.js` bölümler; her birinin `run()` işlevi o bölümün çekim listesidir
- `tools/bodies.py` `assets/*.json` bedenlerini üretir, `tools/voices.py` `assets/ses` seslendirmesini üretir

Bir repliği değiştirince `tools/voices.py` yeniden çalıştırılmalı; sesi olmayan replik yalnızca altyazıyla geçer. Anlatıcının sesi `tools/anlatici.wav` örneğinden gelir.

## Kaynaklar

| Kaynak | Kullanım | Lisans |
|---|---|---|
| MakeHuman (ara3d-data paketi) | Beden ağı, biçimler, deri, saç, göz | CC0 |
| CC0 Textures, Texture Haven (aframe-enviropacks) | Kar, kaya, çayır, kabuk, metal | CC0 |
| OpenGameArt: Space Graveyard Ambient Track, Cold Silence, First Light Particles, Pondering the Cosmos (Ruskerdax), Post Apocalyptic Wastelands (Juhani Junkala), Ancient Mysteries | Müzik | CC0 |
| OpenGameArt: 42 Snow and Gravel Footsteps, Storm Arwen 2022, Big Scary Troll Sounds | Efekt | CC0 |
| VoxCPM2 | Kadın anlatıcı; tarifle tasarlanmış yapay ses, gerçek bir kişi taklit edilmedi | Apache 2.0 |
