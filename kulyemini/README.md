# Küllerin Yemini

Android için üstten bakışlı, hikâyeli bir roguelike RPG. Türkçe, çevrimdışı, reklamsız.

- 6 sınıf: Savaşçı, Büyücü, Elf Okçu, Gölge, Derviş, Şaman. Her birinin 3 yeteneği ve 1 yemin gücü var.
- 5 diyar, her seferde farklı dizilen odalar, 30 lütuf, seçkin düşmanlar, 5 hükümdar.
- Kararlar seferler arasında kalıcıdır; kimin yaşayacağını, son savaşı ve 5 sondan hangilerinin açılacağını belirler.

## Derleme

```
npm install
sh tools/build.sh   # src/ -> www/game.js
sh tools/apk.sh     # dist/KullerinYemini.apk (Android SDK 35 ve JDK 17+)
```

`android/` ayrıca Android Studio ile açılacak bir Gradle projesidir. İmza için `android/imza.properties` içine `dosya`, `sifre`, `takma` yazın; bu dosya ve anahtar depoya konmaz. Güncellemelerin eski sürümün üstüne kurulması için hep aynı anahtar kullanılmalıdır.

Tarayıcıda denemek için `www/` klasörünü bir yerel sunucudan açın. Klavye: WASD, J vur, Space kaç, U/I/O yetenek, P yemin gücü, Q iksir, E etkileşim, Esc menü.

## Kaynak düzeni

| Dosya | İş |
|---|---|
| `src/kosu.js` | Sefer akışı, oda türleri, köy, sınıf seçimi |
| `src/son.js` | Önsöz, hükümdar sahneleri, son savaş, sonlar |
| `src/olay.js`, `src/oda.js` | Hikâye olayları, oda üretimi |
| `src/sinif.js`, `src/lutuf.js` | Sınıflar, lütuflar |
| `src/game.js`, `src/bosses.js`, `src/dragon.js` | Dövüş |
| `src/gfx.js`, `src/world.js`, `src/actor.js` | Görüntü, dünya, karakterler |
