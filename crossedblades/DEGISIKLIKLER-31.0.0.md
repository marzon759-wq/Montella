# Crossed Blades 31.0.0

Temel: 30.0.0. Sesler, modeller, dokular ve tuşlar değişmedi.

## 1. Dünyayı parçalayan hamleler

Bu hamleler artık gerçek araziyi değiştiriyor. Açılan yarıktan yürünebiliyor. Ağaçlar tek parça devriliyor, kayalar havaya uçuyor.

| Karakter | Hamle | Dünyaya etkisi |
|---|---|---|
| Garou • Kozmik Korku | Yıldız Çöküşü | Tek yumrukla dağı ikiye ayırır |
| | U • Gama Işını Patlaması | Önündeki her şeyi 72 blok boyunca deler |
| | Nükleer Yumruk | Uzakta büyük krater açar |
| Garou • Boynuzlu, Uyanmış | U ve Yıkım Çekici | Krater açar, tepeyi yarar |
| Garou • Yarı Canavar, Sarmal, Kanatlı | Dalga, U | Ağaç biçer, tünel açar, krater bırakır |
| Jin Mu-Won • Kuzey Duvarı | U | Sıradağı boydan boya keser |
| Jin Mu-Won • On Bin Gölge | U | Yatay kesişle ormanı biçer, dağı yarar |
| Jin Mu-Won • Kar Çiçeği | Dalga, U | Bel hizasında ağaçları biçer |
| Luffy • Gear 3, Gear 4 | U, ağır vuruş | Tünel ve krater |
| Luffy • Gear 5 / Dev | U • Bajrang Gun | Tepeyi deler, 15 blok yarıçaplı krater açar |
| Ichigo • Dangai | Ağır vuruş | Tekniksiz tek savuruşla dağı yarar |
| Ichigo • Mugetsu, gerçek Bankai | U | Dev dikey kesiş |
| Ichigo • Shikai ve sonrası | Getsuga, Cero | Yarık ve tünel |
| Aizen • 4. formdan sonrakiler | Dalga, U | Kelebek dağı yarar, Canavar dev krater açar |
| Sung Jin-Woo • Hükümdar formları | U | Krater; Yeni Zaman Çizgisi dağı yarar |
| Wang Ling | Dalga, ağır vuruş, U | Avuç krateri, kılıç yarığı, uzay çöküşü |
| Ayna Muhafızı | Işın; Altın Taç'ta ağır vuruş ve U | Işın tünel açar, Taç Çöküşü krater bırakır |
| Denji • Hibrit, Apex | Dönen testere, Overdrive | Ağaç biçer; Apex tepeyi yarar |

Erken formlar hikâyedeki güçlerine göre küçük etki yapar (küçük çukur, kısa yarık). E Sınıfı Jin-Woo ve insan Ichigo normal hamleleriyle araziyi yarmaz.

Ç bitiricileri de düştüğü yeri formun gücüne göre parçalıyor.

- Kapatmak: `/gamerule denjiTerrainDamage false`. Azaltmak: `config/denji-common.toml` içinde `destruction` (0 ile 1 arası).
- Sandık, fırın gibi bloklar, sıvılar ve çok sert bloklar kırılmaz.

## 2. Gear 5: lastik beden, lastik dünya

- Luffy'nin bedeni yürürken, vururken ve darbe alınca esner. Darbe yiyince gözleri yuvasından fırlar.
- Vurduğu rakip ezilir, uzar ve sallanır.
- Zemin lastik gibi dalgalanır. Üstündekiler havaya fırlar, düşen seker.
- Oklar Luffy'ye çarpınca geri döner. Yakından vuran da geri itilir. Düşme hasarı almaz.
- **Kaminari • Şimşek** (eski "Dawn Stamp" özel yeteneği): gökten inen şimşeği tutup rakibe fırlatır.
- **Lastik Dünya** (eski "Dawn Whip Spin"): toprağı dalgalandırıp çevredeki herkesi havaya atar.

## 3. Uzun dövüş, güçlü Ç

- Kimsenin azami canı değişmedi. Dövüşçülere ve rakiplere gelen her darbe azaltıldı ve bir üst sınıra bağlandı.
- Dövüş sırasında can yenilenmesi yavaşladı.
- Ç isabet ederse dövüşçünün azami canının yaklaşık yarısını, diğer canlılardan en az 70 can alır.
- Kısa sürede üst üste gelen vuruşların toplamı da sınırlı: seri vuruş artık rakibi eritmiyor.
- Yapay rakip Ç'den daha az kaçıyor (eskiden %24–32, şimdi %8–12).

Oyun içinde ölçülen süreler (hiç durmadan vuran, Ç kullanmayan bir test oyuncusu, 80 canlı rakip):

| Dövüş | Önceki ayarla | 31.0.0 |
|---|---|---|
| Kozmik Garou – Shinigami rakip | 13 sn | 29 sn |
| Shinigami – Shinigami rakip | 25 sn | 44 sn sonunda rakipte 16 can kaldı |
| Hiç karşılık vermeyen Jin Mu-Won – Mugetsu rakip | 17 sn | 29 sn |

"Önceki ayar" bu sürüm hazırlanırken denenen ilk değerlerdir. 30.0.0'ın kendisi ölçülmedi.

## 4. Formlar artık görevle açılıyor

Her form, hikâyedeki karşılığına uyan görevlerle ve sırayla açılıyor. Son görev bitince karakter o forma hemen dönüşür. Bazı formlarda diğer görevler bitince **ölümcül darbe almak** gerekir: karakter ölmez, yeni formuyla ayağa kalkar.

- İlerlemeyi form menüsünün (O) altında görürsün. Kilitli formlarda kilit işareti var.
- Yaratıcı modda bütün formlar açık.
- Eski ustalık puanı taşınmaz, herkes baştan başlar. Yetkili oyuncu `/denji forms unlock` ile hepsini açar, `/denji forms reset` ile sıfırlar.

### Denji

Baştan açık: **Denji • İnsan**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Denji • Hibrit | Denji parçalanır, Pochita onun kalbi olur. | Düşman yen 12 · Diğerleri bitince ölümcül darbe al 1 |
| Denji • Apex | Kalbi defalarca parçalanan testere yeniden çalışır. | Düşman yen 60 · Güçlü düşman (40+ can) 8 · Rakip dövüşçü yen 3 · Diğerleri bitince ölümcül darbe al 1 |

### Ichigo

Baştan açık: **Kurosaki**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Shinigami | Rukia’nın gücüyle Shinigami olur. | Düşman yen 15 · Ölümsüz yen 8 |
| Shikai | Urahara’nın eğitiminde Zangetsu’nun adını duyar. | Saldırandan sıyrıl 15 · Darbe karşıla 5 · Güçlü düşman (40+ can) 3 |
| Bankai | Bankai için kılıcının ruhuyla yüzleşir. | Çömelip meditasyon 60 sn · Hasar almadan vuruş 20 · Rakip dövüşçü yen 1 |
| Hollow Mask | İçindeki Hollow’u bastırıp maskeyi takar. | Canın azken yen 6 · Ölümsüz yen 25 · Hasara dayan 80 |
| Vasto Lorde | Ulquiorra karşısında ölür, Hollow uyanır. | Rakip dövüşçü yen 2 · Diğerleri bitince ölümcül darbe al 1 |
| Dangai | Dangai’de zamanın dışında eğitim görür. | Çömelip meditasyon 180 sn · Hasar almadan vuruş 30 · Güçlü düşman (40+ can) 12 |
| Mugetsu | Son Getsuga: gücünün tamamını tek darbeye verir. | Rakip dövüşçü yen 3 · Boss yen 1 · Ç ile bitir 6 |
| Fullbring | Güçsüzken Fullbring’i öğrenir. | Düşman yen 40 · Koş 1500 blok |
| Fullbring Bankai | Ginjo ile eğitimde Fullbring tamamlanır. | Darbe karşıla 20 · Hasara dayan 120 · Rakip dövüşçü yen 2 |
| True Shikai | Kraliyet Sarayı’nda kılıcı yeniden dövülür. | Zirvede meditasyon (Y 140+) 90 sn · Düşman yen 60 · Elinde Nether Yıldızı ile çömel 1 |
| Horn of Salvation | Quincy ve Hollow kanı birlikte uyanır. | Canın azken yen 12 · Ölümsüz yen 50 · Rakip dövüşçü yen 3 |
| True Bankai | Yhwach’a karşı gerçek Bankai. | Boss yen 1 · Hasar almadan vuruş 40 · Rakip dövüşçü yen 4 |
| Horned Bankai | Kırılan Bankai boynuzla geri döner. | Boss yen 2 · Ç ile bitir 15 · Diğerleri bitince ölümcül darbe al 1 |

### Ayna Muhafızı

Baştan açık: **Berrak Cam**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Mor Serap | Yanılsama, karşılamayla ustalaşır. | Hasar almadan vuruş 15 · Darbe karşıla 8 |
| Altın Taç | Taç, geceyi tek başına geçenindir. | Gece gök altında meditasyon 90 sn · Ç ile bitir 6 · Rakip dövüşçü yen 3 |

### Aizen

Baştan açık: **Kaptan**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| İhanet | Soul Society’ye ihanet eder. | Düşman yen 20 · Rakip dövüşçü yen 1 |
| Hueco Mundo | Hueco Mundo’nun gecesine yerleşir. | Gece gök altında meditasyon 60 sn · Enderman yen 10 |
| Teğmen | Kyōka Suigetsu’yu kimse göremeden kurar. | Darbe karşıla 15 · Hasar almadan vuruş 25 |
| Koza | Hōgyoku’yu bedenine alır. | Elinde Ender Gözü ile çömel 8 · Hasara dayan 100 |
| Üçüncü Füzyon | Hōgyoku ölüme yaklaştıkça yanıt verir. | Canın azken yen 8 · Güçlü düşman (40+ can) 10 · Çömelip meditasyon 90 sn |
| Kelebek | Kozadan kelebek kanatlarıyla çıkar. | Zirvede meditasyon (Y 140+) 120 sn · Rakip dövüşçü yen 3 · Ç ile bitir 8 |
| Canavar | Yenildiği anda Hōgyoku onu yeniden biçimlendirir. | Elinde Nether Yıldızı ile çömel 1 · Diğerleri bitince ölümcül darbe al 1 |
| Muken | Muken’in dibinde yıllarca mühürlü kalır. | Yer altında meditasyon (Y 0 altı) 240 sn · Hasara dayan 250 · Rakip dövüşçü yen 5 |

### Luffy

Baştan açık: **East Blue**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Gear 2 | Aokiji’ye yenilince kanını hızlandırmayı bulur. | Koş 1200 blok · Hasar almadan vuruş 12 |
| Gear 3 | Kemiklerine hava üfler, dev yumruk doğar. | Güçlü düşman (40+ can) 5 · Düşman yen 30 |
| Nightmare | Thriller Bark’ta yüz gölgeyi içine alır. | Ölümsüz yen 40 · Gece gök altında meditasyon 60 sn |
| Yeni Dünya | Rusukaina’da Rayleigh ile iki yıl Haki çalışır. | Çömelip meditasyon 120 sn · Saldırandan sıyrıl 20 · Darbe karşıla 15 |
| Gear 4 / Boundman | Kaslarına hava ve Haki doldurur: Boundman. | Güçlü düşman (40+ can) 12 · Darbe karşıla 20 · Rakip dövüşçü yen 2 |
| Gear 4 / Snakeman | Katakuri’ye karşı geleceği görmeyi öğrenir. | Saldırandan sıyrıl 40 · Hasar almadan vuruş 30 · Rakip dövüşçü yen 3 |
| Gear 4 / Tankman | Cracker’ın bisküvilerini yer, darbeleri göğsüyle emer. | Hasara dayan 200 · Ç ile bitir 8 |
| Gear 5 | Kaido onu yener. Kalbi Kurtuluş Davulları’nı çalar. | Rakip dövüşçü yen 5 · Hasara dayan 200 · Diğerleri bitince ölümcül darbe al 1 |
| Gear 5 / Dev | Beden de dünya da lastikse, dev olmak da mümkündür. | Boss yen 1 · Ç ile bitir 12 · Hasar almadan vuruş 35 |

### Jin Mu-Won

Baştan açık: **Kar Çiçeği**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Kuzey Duvarı | Kuzey Duvarı’nın karında yıllarca tek başına çalışır. | Karlı yerde meditasyon 180 sn · Düşman yen 40 · Darbe karşıla 15 |
| On Bin Gölge | Karanlıkta yazılı On Bin Gölge sanatını çözer. | Yer altında meditasyon (Y 0 altı) 240 sn · Canın azken yen 10 · Rakip dövüşçü yen 5 |

### Sung Jin-Woo

Baştan açık: **E Sınıfı**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Sistem Oyuncusu | Çifte zindanda ölür, Sistem onu oyuncu seçer. | Düşman yen 6 · Diğerleri bitince ölümcül darbe al 1 |
| Suikastçı | Günlük görev: koş, çalış, asla atlama. | Koş 2500 blok · Düşman yen 30 |
| Sınıf Değişimi | Sınıf değişimi görevinde şövalyeleri yener. | Güçlü düşman (40+ can) 5 · Hasar almadan vuruş 20 |
| Nekromant | Ölülere ilk kez “Kalk” der. | Ölümsüz yen 50 · Rakip dövüşçü yen 1 |
| Kızıl Kapı | Kızıl Kapı’nın karında kapana kısılır. | Karlı yerde düşman yen 25 · Karlı yerde meditasyon 60 sn |
| İblis Kalesi | İblis Kalesi’ni kat kat tırmanır. | Nether’da düşman yen 50 · Güçlü düşman (40+ can) 10 |
| S Sınıfı | Yeniden ölçülür: S sınıfı. | Rakip dövüşçü yen 3 · Ç ile bitir 8 |
| Kara Kalp | Kalbi durur, yerine Kara Kalp atar. | Boss yen 1 · Diğerleri bitince ölümcül darbe al 1 |
| Gölge Hükümdarı | Ashborn mirasını ona bırakır. | Düşman yen 150 · Rakip dövüşçü yen 4 · Boss yen 1 |
| Ruhani Beden | Bedeni artık bir Hükümdar’ın kabıdır. | Hasara dayan 300 · Rakip dövüşçü yen 5 · Elinde Nether Yıldızı ile çömel 1 |
| Yeni Zaman Çizgisi | Reenkarnasyon Kupası ile zamanı geri alır. | End’de meditasyon 180 sn · Boss yen 2 |

### Wang Ling

Baştan açık: **Mühürlü**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Çatlak Mühür | Tılsım taşıdığı güçten çatlamaya başlar. | Hasara dayan 60 · Düşman yen 25 |
| Jingke | Şeftali ağacından kılıç Jingke uyanır. | Güçlü düşman (40+ can) 6 · Hasar almadan vuruş 20 |
| Mühürsüz | Tılsım çıkarılır. | Canın azken yen 8 · Darbe karşıla 20 · Rakip dövüşçü yen 2 |
| Kılıç Daosu | Kılıç Daosu’nu göğe yakın kavrar. | Zirvede meditasyon (Y 140+) 150 sn · Hasar almadan vuruş 35 · Ç ile bitir 8 |
| Ölümsüz Kral | Ölümsüz Kral uzay ve zamana hükmeder. | End’de meditasyon 180 sn · Boss yen 1 · Rakip dövüşçü yen 5 |

### Garou

Baştan açık: **Garou**

| Form | Hikâyedeki karşılığı | Görevler |
|---|---|---|
| Kızıl Garou | Kahraman avı başlar, saçı kana boyanır. | Düşman yen 25 · Saldırandan sıyrıl 15 |
| Yarı Canavar | Ölümün eşiğinde her dövüşte biraz daha canavarlaşır. | Hasara dayan 100 · Canın azken yen 6 |
| Sarmal | Gördüğü sanatları tek sarmalda birleştirir. | Darbe karşıla 20 · Hasar almadan vuruş 25 · Rakip dövüşçü yen 1 |
| Uyanmış Garou | Yenilir, sınırlayıcısı kırılır ve yeniden kalkar. | Güçlü düşman (40+ can) 12 · Diğerleri bitince ölümcül darbe al 1 |
| Boynuzlu Canavar | Bedeni mutlak kötülüğün biçimini alır. | Hasara dayan 200 · Rakip dövüşçü yen 3 · Düşman yen 80 |
| Kanatlı Canavar | Gökyüzünden avlanan kanatlı canavar. | Havadayken yen 20 · Zirvede meditasyon (Y 140+) 120 sn · Rakip dövüşçü yen 4 |
| Kozmik Korku | Yenildiği anda gökten bir el uzanır ve gücünü verir. | Boss yen 1 · Rakip dövüşçü yen 5 · Diğerleri bitince ölümcül darbe al 1 |

## 5. Düzeltilen hatalar

- Uçuşa izin vermeyen sunucuda uzun havada kalan Ç sırasında oyuncunun "uçuyor" diye atılması.
- Wang Ling'in iki formunda Ç sonrası dalgaların ikinci kez tam hasar vermesi.

## 6. Test edilenler

- 25 formun Ç'si yapay rakibe karşı denendi. Hepsi canın yaklaşık yarısını aldı.
- İki oyunculu ayrı sunucu: 58, 62, 66, 96, 97, 48 ve 82 numaralı formların Ç'si, form kilidi komutları, 2 oyuncu ve 16 zombiyle sunucu yükü (ortalama tik 7–9 ms).
- Dağ yıkımı: 14 hamle filme alınıp bakıldı. En yavaş sunucu tiki 33 ms.
- Yeniden doğuş: Hibrit, Gear 5, Sistem Oyuncusu ve Kozmik Korku.

## 7. Test edilmeyenler

- Görevlerin her biri tek tek oynanarak bitirilmedi. Sayaçlar ve dört yeniden doğuş denendi.
- Diğer formların çevre etkileri aynı kodu kullanıyor ama tek tek izlenmedi.
- Başka modlarla birlikte çalışma, gerçek ekran kartında FPS ve ikiden fazla oyuncu denenmedi.
- Jar'ın kendisi normal bir Minecraft kurulumunda açılmadı. Testler aynı kodla geliştirme ortamında yapıldı.

## 8. Kaynaklar

Garou, Jin Mu-Won ve Gear 5'in hamleleri web aramasıyla araştırıldı. Ichigo, Aizen, Denji, Jin-Woo ve Wang Ling'in hamleleri ile görev hikâyelerinin çoğu genel bilgiye dayanıyor, bölüm bölüm doğrulanmadı. Görev sayıları oyun için belirlendi.
