# Sonsuz Ufuk

Telefon için Three.js uzay simülatörü. Derleme adımı ve dış görsel/ses dosyası yok; her şey kodla üretilir.

- Çalıştır: `cd uzay && python3 -m http.server 8000`, sonra `http://localhost:8000`
- Mimari ve modül kuralları: `dev/CONTRACT.md`
- Ekran görüntüsü: `node dev/shot.mjs "auto=surface:mars" cikti.png --n 200`
- Testler: `node dev/test-missions.mjs` (görevler), `node dev/e2e.mjs` (uçtan uca)

Three.js r180, MIT (`lib/LICENSE`).
