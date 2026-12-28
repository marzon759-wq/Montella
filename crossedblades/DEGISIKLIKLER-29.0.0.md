# Crossed Blades 29.0.0 – Garou güncellemesi

Temel: 28.0.0. Bu sürümde yalnızca Garou (8 form) değişti. Tuş atamaları, modeller ve model dokuları aynı kaldı.

## Animasyon
- Sekiz formun bütün hareketleri yeniden kuruldu: hazırlık, hızlanma, temas, toparlanma. Güç ayaktan kalçaya, omuza ve ele geçiyor.
- Her formun duruşu, yürüyüşü, koşusu ve saldırı karakteri ayrı. Parmaklar ayrı kemiklerle açılıp kapanıyor.
- Takla, düşüş, yuvarlanarak kalkma ve duvardan sekme eklendi. Birinci şahıs kol hareketleri ayrı hazırlandı.

## Dövüş
- Yönlü kaçış, son anda kaçışta (mükemmel kaçış) karşı saldırı penceresi, savuşturma, vuruş çarpışması ve gard kırma.
- Sonuç rakibin ne yaptığına bağlı: üstüne gelene, saldırıya hazırlanana ve arkası dönük olana verilen hasar farklı.
- Gard sınırsız değil: yıpranır, sonra kırılır.
- Fırlatılan rakip duvara çarpınca ek hasar alır.

## Sekiz form
| Form | Karakter | U | Ç (son vuruş) |
|---|---|---|---|
| Garou | su akışı, gelen darbeyi saptırıp geri verme | Su Akışı Kaya Kıran | Ters Şelale |
| Kızıl Garou | avcı, arkaya geçme, yaralı rakibe ek hasar | Kızıl Kasırga | Avcının Dişi |
| Yarı Canavar | pençeler, dövüştükçe artan vahşet | Kasırga Demir Kesen | Son Isırık |
| Sarmal | çeken ve döndüren girdaplar | Çapraz Ejder Dişi | Kükreyen Yumruk |
| Uyanmış Garou | gölge kopyalar, mor çatlaklar | Canavar Felaketi | Tanrı Katili |
| Boynuzlu Canavar | ağır adımlar, yer çatlatma | Yeryüzü Yarığı | Tektonik Çöküş |
| Kanatlı Canavar | dört kol, göğe taşıma ve çakılma | Gökyüzü Yıkımı | Son Dalış |
| Kozmik Korku | yıldızlı beden, geçitler, füzyon, ışın | Gama Işını Patlaması | Kozmik Çarpışma |

## Efektler
- İzler gerçek el, dirsek, diz ve ayak kemiklerinden çıkıyor ve yavaş yavaş dağılıyor.
- Yıldırım, gölge kopya, şok dalgası, zemin çatlağı, taş parçaları, hız çizgisi, kontrast karesi ve bükülme. Hepsi forma göre farklı.
- Kozmik Korku'nun gövdesinde hareket eden yıldızlar ve bulutsular var.

## Dönüşümler
- Her formun kendi dönüşümü var. Eski beden parça parça çözülürken yenisi altından çıkıyor.

## Kopya ve uyum
- Tekrar gördüğü saldırıya karşı savunması artıyor. Yeterince tanıdığında otomatik sıyrılabiliyor.
- Görerek öğreniyor. İleri formlar kilitlenmeden de öğreniyor. Forma göre 2 ile 8 arasında kopya saklıyor, dünyadan çıkınca silinmiyor.
- Kopya kendi bedeniyle yapılıyor (kılıç tekniği elle ya da pençeyle). Kozmik Korku daha güçlü kopyalıyor.
- Form menüsünde kayıtlı kopyaya tıklamak sıradaki kopyayı seçiyor.

## Ayarlar
- Form menüsünün altında üç anahtar: Efekt (Düşük, Orta, Yüksek, Ultra), Sarsıntı, Flaş. `config/denji-client.toml` içinde de var.
- Çevre yıkımı çarpanı: `config/denji-common.toml` içinde `destruction` (0 ile 1 arası).

## Sesler
- 30 yeni ses, her biri 3 çeşit. Kaynaklar CC0 kayıtlar ve sentez.
- Garou'nun gerçek seslendirmesi yok: dağıtılabilir lisanslı bir kayıt bulunamadı.

## Düzeltilen hatalar
- Uçuşa izin vermeyen sunucular, Garou'nun havada tuttuğu oyuncuyu "çok uzun süre havada kaldı" diye atıyordu. Artık atmıyor.
- Menüdeki anahtarlara hızlı tıklanınca ayar eski değerine dönebiliyordu.

## Test edilenler (gerçek oyun içinde)
- Sekiz formun her birinde 17 hareket ve dönüşüm: yandan kaydedilip kare kare incelendi, hata kaydı yok.
- Kopya: Denji, Ichigo, Aizen (iki tür), Luffy, Jin Mu-Won, Sung Jin-Woo ve Wang Ling'den 15 teknik, Yarı Canavar ve Kozmik Korku ile. Hepsi hasar verdi. Hareketli rakiple denenen 7 teknik rakibi 5-15 blok itti.
- Gerçek sunucuda iki oyuncu: 90-91, 92-95, 94-Ichigo, 96-Luffy, 97-94, 97-Jin eşleşmeleri.
- Sunucu yükü: iki Garou ve 16 zombi ile en çok 12 ms/tick, 20 TPS.
- Birinci şahıs: 90, 95, 97. Form menüsü ve üç anahtar.

## Test edilmeyenler
- Birinci şahısta 91, 92, 93, 94, 96.
- 90, 91, 93, 94, 95, 96 ile kopya kullanımı.
- Kopyaların dünyadan çıkıp girince kalması kodda var, oyunda ayrıca denenmedi.
- İkiden fazla Garou'nun aynı anda dövüşmesi ve gerçek ekran kartında FPS.
- Ses karışımı kulakla dinlenmedi.
- Duvardan sekme animasyonu ve yıkım çarpanının ara değerleri.
