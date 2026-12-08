# Ruh Savaşçıları: Android uygulaması

`../ruh-savascilari/index.html` oyununu Capacitor ile Android uygulamasına çevirir.

- Paket adı: `com.ruhsavascilari.game` (Google Play'de kalıcıdır)
- Hedef API: 37, en düşük Android: 8.0 (API 26)
- Dikey ekran, tam ekran; geri tuşu açık menüyü kapatır, yoksa oyunu arka plana alır.
- Yazı tipi uygulamanın içinde; oyun internetsiz çalışır.

## Yeni sürüm derlemek

1. Oyunu değiştirdiysen web dosyalarını yenile:
   ```bash
   ./build-web.sh
   npx -y -p node@24 node node_modules/@capacitor/cli/bin/capacitor sync android
   ```
2. `android/app/build.gradle` içinde `versionCode` değerini 1 artır (2, 3, …), `versionName`'i güncelle.
3. Derle (Android SDK ve JDK 21 gerekir):
   ```bash
   cd android && ./gradlew bundleRelease
   ```
   Google Play'e yüklenecek dosya: `android/app/build/outputs/bundle/release/app-release.aab`

## İmza anahtarı

Derleme, `keys/keystore.properties` ve `keys/upload-key.jks` dosyalarını kullanır. Bu klasör Git'e **eklenmez**.
Anahtarı ve şifresini güvenli bir yerde sakla; Android Studio'da derlersen bu iki dosyayı `keys/` klasörüne koy.

## Mağaza malzemeleri (`store/`)

- `icon-512.png`: Play ikonu
- `feature-graphic-1024x500.png`: tanıtım görseli
- `screenshots/`: 1080×1920 ekran görüntüleri
- `magaza-metni.md`: açıklamalar ve form cevapları
- `gizlilik-politikasi.html`: gizlilik politikası
