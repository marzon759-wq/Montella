# CurseForge'a yükleme rehberi (Shadow Pet 1.0.0)

## 1. Projeyi oluştur
CurseForge'da **Create Project → Minecraft → Mods** yolunu izle.

| Alan | Ne yazılacak |
|---|---|
| Project name | Shadow Pet |
| Summary | `curseforge_description.md` içindeki "Summary" kutusu |
| Logo / avatar | `release_icon_400.png` (400×400) |
| Description | `curseforge_description.md` içindeki "Description" kutusu. Türkçe metni de istersen altına ekle. |
| Main category | Mobs |
| Diğer kategoriler | Adventure and RPG, Utility & QoL |
| License | All Rights Reserved (mod dosyasındaki lisans bu; istersen değiştir) |

## 2. Dosyaları yükle
Her sürüm için **ayrı dosya** yükle. İkisi de `../dist/` klasöründe.

**shadowpet-1.20.1-forge-1.0.0.jar**
- Release type: Release
- Game version: 1.20.1
- Mod loader: Forge
- Java: 17
- Changelog: `changelog_1.0.0.md`
- Relations: yok (başka mod gerekmiyor)

**shadowpet-1.21.1-forge-1.0.0.jar**
- Release type: Release
- Game version: 1.21.1
- Mod loader: Forge
- Java: 21
- Changelog: `changelog_1.0.0.md`
- Relations: yok

## 3. Galeri
`gallery` klasöründeki görselleri **Images** sekmesinden yükle. Başlıklar dosya adlarında yazıyor. İlk görsel `01_...` olsun; bu görsel proje sayfasının kapağı olur.

**Video:** CurseForge dosya olarak video kabul etmez, yalnızca YouTube bağlantısı kabul eder. İstersen test videosunu (`shadowpet_test_video.mp4`) YouTube'a yükleyip bağlantısını açıklamaya ekleyebilirsin.

## 4. Gönder ve onayı bekle
CurseForge her yeni projeyi ve dosyayı elle inceler. Onay genelde birkaç saat ile birkaç gün sürer.

## Yayınlamadan önce bilmen gerekenler
- **Çok oyunculu test:** Mod iki gerçek oyuncuyla hiç denenmedi. Yayınlamadan önce bir arkadaşınla aynı sunucuda kısa bir oyun oyna ve onun gölgesine emir vermeyi dene; işe yaramaması gerekir.
- **Sesler:** Sesler Minecraft'ın kendi seslerinin perdesi ve şiddeti değiştirilerek yapıldı, modun içinde ses dosyası yok. Bu yüzden lisans sorunu yok, ama sesler kulakla kontrol edilmedi.
- **Test kodu:** Jar içinde bir geliştirici test sınıfı (`dev/AutoTest`) var. Oyun özel bir ayarla başlatılmadıkça hiçbir şey yapmaz.
- **Sürüm güncelleme:** Bir sonraki sürümde `forge-1.20.1/gradle.properties` ve `forge-1.21.1/gradle.properties` içindeki `mod_version` değerini artır (örneğin 1.0.1), sonra `bash tools/build_all.sh` çalıştır.
