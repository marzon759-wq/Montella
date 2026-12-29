# Crossed Blades V34 – değişiklikler

Forge 1.20.1 · Java 17 · GeckoLib 4.8.6. Orijinal V33 dosyasına dokunulmadı. V34, V33'ün üstüne yalnızca değişen sınıflar ve 20 animasyon dosyası konarak üretildi.

## 20 bitiriş (Ç) ve temas zamanları

20 tick = 1 saniye. Hasar yalnızca gerçek temas olduğunda, o tick'te işler. Süre, klibin toplam uzunluğudur.

### Jin Mori

| Form | Bitiriş | Temas tick'leri | Süre | Hareket |
|---|---|---|---|---|
| 98 | Ejder Kapanı | 5, 10, 18 | 33 | Yakın mesafede üç tekme: sağ, sol, sağ. Son tekme yana ve yukarı fırlatır |
| 99 | Kızıl Basınç | 7, 12, 15, 19, 27 | 39 | İki avuç, iki tekme, havalanıp aşağı ezen beşinci vuruş |
| 100 | Kralın Hükmü | 9, 23 | 40 | Asa darbesi, hedefin üstünden aşma, sırtı dönük bitirici saplama |
| 101 | Gök Zırhı | 6, 16, 28 | 43 | Asayla itiş, yandan kaldırış, zırh ağırlığıyla yere çakış |
| 102 | Şimşek Adımı | 4, 8, 13, 19 | 32 | Hedefin çevresinde üçgen çizen dört tekme |
| 103 | Dağ Kıran | 10, 31 | 50 | Savunma kıran dürtüş, uzun hazırlık, yerde ilerleyen fay |
| 104 | Tepmesiz Darbe | 11 | 29 | Tek ve sessiz tekme |
| 105 | Mavi Ufuk | 8, 20, 29 | 46 | Bulutla çekiş, asayla havaya kaldırış, 4 blok yükseklikten topuk |
| 106 | On Dokuz Gök | 6, 14, 22, 27, 36 | 52 | Asa kafesi; hedef havada tutulur, uzayan asa fırlatır |
| 107 | Sonsuz Devir | 6, 17, 26, 37 | 58 | Tekmeyle havaya, iki asa çemberi, havadan son tekme. İyileştirme korunur |

### Luffy

| Form | Bitiriş | Temas tick'leri | Süre | Hareket |
|---|---|---|---|---|
| 50 | East Blue Storm | 6, 13, 21, 30 | 45 | Yükselen üç yumruk ve çift el. Haki yok |
| 51 | Grizzly Magnum | 23 | 42 | İki kol geriye gerilir, birlikte kapanır |
| 52 | Jet Gatling | 4, 7, 10, 13, 16, 19, 23, 28 | 44 | Yedi seri yumruk, uzaklaştıran sekizinci |
| 53 | Gigant Axe | 26 | 48 | Bacak göğe uzanır, dev ayak iner |
| 54 | Nightmare Storm | 8, 15, 24, 34 | 52 | Ağır sağ, sol, kaldırış, yere gömme |
| 55 | King Kong Gun | 32 | 54 | Sekerek yükselme, şişen kol, havadan tek yumruk |
| 56 | Cannonball | 10 (içine alma), 25 (fırlatma) | 43 | Hedef karna gömülür, tek seferde fırlar |
| 57 | King Cobra | 9, 18, 33 | 49 | Yön değiştiren kol. İlk iki vuruş savunmayı bozar |
| 58 | Dawn Cymbal | 7, 20, 27 | 50 | Yer lastikleşip zıplatır, eller zil gibi kapanır, birlikte fırlatır |
| 59 | Bajrang Gun | 36 | 64 | Göğe uzanan tek dev yumruk, büyük çukur |

99'un son vuruşunu 25 yerine 27. tick'e aldım. Havadan iniş 25'te yarım kalıyordu.

## Dövüş

- Her bitirişin tek bir sunucu zaman çizelgesi var; eski ortak beş vuruşluk döngü bu 20 formda çalışmıyor.
- Hedef kaçarsa karakter peşinden kaymıyor, tekniği olduğu yerde boşa bitiriyor. Iskalamada hasar ve çarpma efekti yok.
- Hedef ölürse veya kaybolursa vuruşlar duruyor. Toparlanma sırasında oyuncu yürüyüp pozdan çıkabiliyor.
- Bu formları kullanan rakipler de aynı çizelgeyi kullanıyor.
- Çukurlar küçüldü ve vuranın ayağının altına açılmıyor. Dünya hasarı kapalıyken yerde geçici çatlak ve toz çıkıyor.

## Görünüm

- Sarı patlamalar bitirişlerden, Mori'nin sıradan vuruşlarından ve Luffy'nin vuruş ile zemin efektlerinden kaldırıldı. Yerlerine forma özel renk ve şekiller geldi.
- Luffy'nin gerilen kollarındaki kalın ışık ve üst üste halkalar inceltildi.
- Luffy ve Mori'nin sert vuruşlarında ekranı kapatan dev toprak parçaları azaltıldı.
- İzler gerçek el, ayak ve asa konumunu izliyor.
- Efekt kalitesi: `/cbefekt dusuk`, `/cbefekt orta`, `/cbefekt yuksek`. Uzaktaki efektler kendiliğinden azalıyor.

## Genel hareket (Mori ve Luffy'nin 20 formu)

Bunlar hazır kliplerin üstüne binen, gerçek hıza tepki veren katmanlar:

- Kalkış, fren, dönüş ve darbede gövde yaslanması.
- İnişte dizlerin yükü alması, kolların gövdeden sonra gelmesi, düşerken açılması.
- Hareketler arasında yumuşak geçiş; büyüyen yumruk ve asa aniden küçülmüyor.
- Saç, etek, kuşak, atkı ve pelerin yaylı fizikle hareket ediyor. 107'nin dört ipeği birbirinden bağımsız.

## Düzeltilen V33 hatası

Bitiriş hedefinin kimlik numarası bazı form numaralarıyla çakışınca oyun çöküyordu (`WangLens.reach`). Düzeltildi.

## Değişmeyenler

- Dönüşüm, savunma, kaçınma, savuşturma, kombo ve yetenek **klipleri** yeniden çizilmedi; dosyada V33 ile aynılar. Yalnızca yukarıdaki katmanlardan etkileniyorlar.
- Yeni ses dosyası eklenmedi. Moddaki Japonca sesler ve efektler yeniden zamanlandı.
- Diğer karakterlerin animasyonları, modelleri ve dokuları aynı. Menü, tuş ve kayıt sistemi değişmedi.

## Testler

Gerçek Forge 47.4.10 istemcisinde, tek oyunculu dünyada otomatik senaryolarla yapıldı.

| Test | Kapsam | Sonuç |
|---|---|---|
| Duran hedef (son derlemede de) | 20 form | Temas tick'leri tabloyla aynı |
| Iskalama | 20 form | Hasar 0, karakter normale dönüyor |
| Hareketli, havadaki, duvar önündeki hedef; demir golem | 20 form | Tick'ler tutuyor, duvara gömülen hedef yok |
| Ölen hedef, savunan rakip, aktif rakip | 20 form | Takılma yok; savunma hasarı düşürüyor |
| Görüntü, yandan | 20 form | Kareler tek tek incelendi |
| Birinci şahıs | 51, 59, 100, 106 ve 105 ıskalama | 59'un yumruğu ekranı kapatmıyor. 100'ün son vuruşu sırt dönük olduğundan birinci şahısta görünmüyor (kamera bilerek çevrilmiyor) |
| Dünya hasarı kapalı | 53, 59, 103, 107 | Zemin bozulmuyor, geçici çatlak ve toz çıkıyor |
| Düşük kalite | 54, 59, 106, 107 | Efektler azalıyor, hareket okunuyor |
| Koşu, zıplama, iniş, hasar alma | 50, 98, 100, 107 | Ayaklar yerde, takılma yok |

Hareketli/havadaki/duvar/golem/ölen/savunan hedef testleri son efekt ve gövde düzeltmelerinden önceki derlemelerde koştu; bu düzeltmeler hasar koduna dokunmadı.

**Yapılmayan testler:** iki gerçek oyuncuyla çok oyunculu, ayrı sunucu, FPS ölçümü, orta kalite, ayak kaymasının sayısal ölçümü, efektsiz animasyon karşılaştırması, sesin kulakla dinlenmesi, başka modlarla uyum.
