# Beyblade Metal Fight (librabeyblade) — 2.8.0

Forge **1.20.1** and **1.21.1**, now animated with **GeckoLib 4**.

## Kurulum / Install

1. Forge + **GeckoLib** (Forge sürümü, aynı Minecraft sürümü için) kur.
2. `dist/` içinden doğru jar'ı `mods/` klasörüne at:
   - `beyblade_mod-1.20.1-forge-2.14.0.jar` — Minecraft 1.20.1, Forge 47+, GeckoLib 4.4+
   - `beyblade_mod-1.21.1-forge-2.14.0.jar` — Minecraft 1.21.1, Forge 52+, GeckoLib 4.7+

## 2.14: Güçlü L-Drago Destruction, sessiz güç çalma, gerçek hasar yok

- L-Drago Destruction artık Lightning L-Drago'dan güçlü. Her çarpışmada rakibin dönüşünü efektsiz ve sessizce çalar.
- Çarpışmalardaki yıldız parlamaları ve halkaları kaldırıldı.
- Sahanın dışında çarpışmalar ve hamleler bloklara zarar vermiyor. Yerde yalnızca kırık taş ve toprak izleri kalıyor, bir süre sonra kayboluyor.

## 2.13.2: Lightning'de V (Blader Ruhu) düzeltmesi

- Lightning L-Drago'nun panelinde 6. yetenekten sonra bir hata çizimi kesiyordu; [V] Blader Ruhu satırı görünmüyordu. Artık diğer beylerdeki gibi görünüyor.

## 2.13.1: Eagle'ın kaçış manevrası

- Kartal Kaçışı artık seçilen bir yetenek değil. Bir rakip Eagle'a doğru hızla hücum edince Eagle son anda yana kaçıp rakibin yanından dolanır; saldırı boşa gider.

## 2.13: 3D kartal, Yükselen Kartal, katı stadyum

- Earth Eagle'ın ruhu animedeki gibi mor bir 3D kartal.
- Yükselen Kartal: rakibi kenara iter, altına girip duvar boyunca kaldırır ve göğe fırlatır.
- Lightning L-Drago her çarpışmada dönüş çalar, havayı fırtınaya çevirir; düz ejderha resmi kaldırıldı.
- Beyler kenarda dönüp durmuyor, daha çok çarpışıyor; stadyum zemini ve duvarları katı.

## 2.12.1: büyü çemberi kaldırıldı

- Yıldızlı büyü çemberi (halkaları ve rünleriyle) hiçbir yerde görünmüyor.

## 2.12: üç başlı ejderha, çarpışma çeşitleri, Ryuga'nın eldiveni

- Lightning L-Drago'nun ejderhası üç başlı.
- Yeni çarpışmalar: havadan ezme, kombo ve eşit güç patlaması.
- Karanlık Güç daha güçlü: ele geçirilen bey mora boyanır, rakibin ekranı kararır. Kara delik ve kaya fırlatan ışık sütunu var.
- Yeni eşya, Ejderha Eldiveni: bileğe takılan bey elle ya da fırlatıcıyla atılabilir.

## 2.11: Lightning L-Drago 100HF

- Yeni bey: Lightning L-Drago 100HF. Anime üstten görünümü ve oyuncağın parçaları: mavi yüz cıvatası, şeffaf çark, metal çark, mavi 100 track ve HF alt uç.
- Bütün güçleri mor karanlık güçle: mor ejderha ruhu ve mor alevler.
- 6. yetenek, Karanlık Güç: rakibi ele geçirir, dönüşünü emer, kendi takım arkadaşına fırlatır ve sonunda patlatır.
- Yaşam Yok Edici gökyüzüne uzanan mor bir ışık sütunuyla biter; şok dalgası bütün sahayı çatlatır.

## 2.10: 3D Pegasus ve aslan, sahayı kaplayan kum
Pegasus ve Leone'nin ruhları artık GeckoLib ile yapılmış 3D modeller: kanat çırpan bir at ve kükreyen bir aslan.
Pegasus'un yıldız işaretleri kaldırıldı. Libra'nın Inferno Blast'ı bütün sahayı 12 saniyeliğine kuma çeviriyor:
kumun üstündeki rakipler yarı hızda ilerliyor ve dönüşlerini kaybediyor.

## 2.9: her beyin kendi alt parçası

Her beyin stock track ve bottom'u kutu fotoğraflarına göre kendi şekliyle, pürüzsüz modellendi; Leone, Libra, Eagle ve Tempo alçaldı.

## 2.8.2: altıgen alt blok

Track ve bottom kutu fotoğraflarındaki gibi tekerin altında tek parça altıgen bir blok, altında beyin ucu.

## 2.8.1: daha ince alt parçalar

Track ve bottom gerçek oyuncaklardaki gibi teker genişliğinin yaklaşık yarısına indirildi.

## 2.8: parçalar gerçek oyuncak gibi

- **Face (face bolt):** beyin renginde dolu bir başlık, üstünde yüz çıkartması, altında dişli vida mili; mil
  clear wheel ve metal wheel'in içinden geçip track'e oturur.
- **Clear Wheel:** artık şeffaf renkli plastik; alttaki metal wheel içinden görünür, kalınlığı olan üç loblu bir halka.
- **Metal Wheel:** gümüş metal teker, ortada clear wheel'in oturduğu göbek.
- **Track:** üç loblu tekerlek yuvası, ortada vida deliği, yuvayı tutan üç tırnak, tekerleğin altında renkli flanş,
  yivli gövde, yanlarda üç kılavuz çıkıntı ve bottom'a kilitlenen üç loblu ayak.
- **Bottom:** üç loblu, renkli sırtlı kilit kenarı ve üç kilit tırnağı; altında uç tipine göre (sharp, flat, ball,
  wide defense, rubber…) temas ucu.
- Parçaların dış hatlarındaki duvarlar artık parçanın kendi kalınlığında bitiyor (parçalar ayrıldığında sarkmıyor).

## 2.7: saha değişiyor, gerçek alt parçalar, stratejik komutlar

- **Özel hamleler sahayı değiştirir:** Libra'nın Inferno Blast'i ve Sonic Wave'i zemini kuma çevirir (dalgalı kum
  tepecikleri); L-Drago'nun ateşi zemini eritir (parlayan çatlaklı magma); dalış hamleleri, Rock Crusher, Life
  Destructor, Judgment, kılıç darbeleri krater açar (etrafında moloz halkası); diğer vuruşlar zemini çatlatır.
  Bölge oluşurken sahadan parçalar kopup savrulur, sekip zeminde kalır, sonra ufalanır. Bölgeler ~1 dakika kalır,
  yeni raunt tamir edilmiş sahada başlar.
- **Leone 100 Fang Fury:** her diş sahadan bir parça koparır, havaya kaldırır ve dalgalı yayla rakibe fırlatır;
  parça çarpınca paramparça olur.
- **Zemin bölgeleri maçı etkiler** (bölgeyi yapan bey etkilenmez): kum yavaşlatır ve dönüşü daha hızlı bitirir;
  magma dönüş yakar; krater beyleri çukuruna çeker ve dönüş kaybettirir; çatlak zemin hızlı giden beyi sarsıp zıplatır.
- **Stratejik komutlar:** *Sahanın Etrafında Dön* kenarda hız biriktirir: sonraki çarpışma %70'e kadar sert vurur,
  merkezdekini yerinden söker, rüzgârı yanından geçtiği beyleri sürükler ve dönüşlerini aşındırır; ama dönüş harcar
  ve saldırı komutundaki bir rakip yakalarsa dengesi bozulur. *Merkezi Tut* ortaya yerleşir: %40'a kadar az dönüş
  kaybı, %50'ye kadar az itilme, yakındakileri eğime iter; ama %15 hafif vurur. Taş-kağıt-makas: merkez saldırıya,
  kenar turu merkeze, saldırı kenar turuna üstün. Kenar turu sahada parlayan bir rüzgâr izi, merkez tutuş ışık
  halkası bırakır.
- **Gerçek alt parçalar:** track ve bottom artık gerçek Metal Fight oranlarında (tekerleğin yarısı genişliğinde),
  beyin kendi renginde track ve beyaz/şeffaf kase biçimli bottom; ince sap + top görünümü kaldırıldı.

## 2.6: GeckoLib ejderha, serbest uçuş, dev hortum

- **L-Drago ejderhası GeckoLib modeli:** `geo/ldrago_dragon.geo.json` (kafa + açılan çene, altın alev yele, beyaz
  parlayan gözler, dişler, boynuzlar, pullu yuvarlak gövde halkaları, sırt ve yan alev plakaları, pençeli bacaklar,
  alevli kuyruk) ve 256x256 pürüzsüz doku. Model her karede omurga boyunca yerleştirilir.
- **Serbest dolaşma + dalgalı saldırı:** özel hamlelerde ejderha beyin üzerinde serbestçe süzülür; gövde kafanın
  geçtiği yolu izler (gerçek yılan gibi) ve üzerinde yüzme dalgası koşar. Saldırıda rakibe dalgalı bir yay çizerek
  atılır, sonra geri çekilip dolaşmaya devam eder. Gövde zemine gömülmez.
- **Leone hortumları:** dev hortum ve kafes sütunları daha büyük; merkez çizgisi yukarı doğru koşan tirbuşon dalga
  ile kırbaç gibi kıvrılır, hortum boyunca rüzgar şişkinlikleri yükselir, daha fazla dilimle daha yumuşak.
- **Küçük HUD:** soldaki yetenek paneli %55 boyutunda, daha şeffaf.

## 2.3: yazısız ekran, daha seyrek özel hamleler

- Ekrana gelen tüm yazılar kaldırıldı: özel hamle bandı (cut-in), aksiyon çubuğu mesajları (hamle duyurusu, KO,
  bekleme süresi, fırlatma gücü…), sohbet mesajları ve maç başlıkları. Hamlenin başladığını ses, kamera sarsıntısı
  ve flaş anlatır. (Geri açmak için `Msg.SHOW = true`.) Dönüş/istatistik HUD'u kalıcı gösterge olarak duruyor.
- Özel hamleler animedeki gibi zaman alıyor: bekleme süreleri 2,5 kat, maçın ilk 10 saniyesinde özel hamle yok,
  rakip beyler iki özel hamle arasında en az 20 saniye bekliyor ve daha seyrek deniyor; kalkan/uyanış gibi
  güçlendirmeler 1,5 kat uzun sürüyor.

## 2.2: savaşı hissettir

- **Çarpışma rüzgarı:** iki bey çarpıştığında rüzgar çarpışma çizgisine dik olarak iki yana savrulur (kıvrılan rüzgar
  izleri, zeminde koşan toz halkası), iki beyin enerji renkleri çarpışma noktasında parlar; ağır vuruşlarda hız
  çizgileri, yakındaki eşyalar/moblar savrulur, otlar yatar. Yeni rüzgar sesi.
- **3D L-Drago ejderhası:** düz logo yerine gerçek 3D Doğu ejderhası — pullu, sivrilen yılan gövde, sırt yüzgeçleri,
  pençeli dört bacak, timsah kafa (açılan çene, dişler, parlayan gözler, boynuzlar, bıyıklar), ışıma kabuğu.
  Uyanışta beyin etrafında sarılıp kükrer; Spin Steal'de girdap gibi döner; Wild Fire'da hedefe saldırır;
  Life Destructor'da dev boyutta hedefe atılıp ateş kusar.
- **Cut-in:** her özel hamle (kalkan/uyanış dahil) başladığında ekrana eğik bir bant kayar: bey ikonu, hamle adı, bey adı,
  hız çizgileri ve "shing" sesi. F1 ile arayüz gizliyken ve kayıtlarda da görünür.
- **Kamera:** ağır çarpışmada ve özel hamle darbelerinde kamera sarsıntısı + görüş açısı darbesi, büyük patlamalarda beyaz flaş.

## 2.1: özel hamlelerin dünyaya etkisi + yeni sesler

- **Storm Pegasus — Star Blast Attack:** bey gökyüzüne fırlar (~24 blok), Pegasus ruhu kanatlarını açar, hedefin
  üstünde yıldız kilidi belirir, kuyruklu yıldız gibi dalar: krater + şok dalgası.
- **Storm Pegasus — Storm Bringer:** Pegasus rakibin etrafında döner, rakibi içine çekip havaya kaldıran bir kasırga
  (fırtına bulutu, şimşek çatırtıları) ve sonunda yere çakma.
- **Dünyaya etki (`WorldImpact`):** krater (toprak / yanık magma / kum / yıldız / fırtına stili), çimi-çiçeği-yaprağı söken
  ve mobları-eşyaları taşıyan kasırgalar, bitkileri yatıran ve camı kıran şok dalgaları, magma ve kum alanları.
  - L-Drago dalışı: yanan magma krater, Wild Fire: zemin magmaya döner, Spin Steal girdabı her şeyi çeker.
  - Flame Libra Inferno Blast: zemin kuma döner, kum kasırgası yükselir, kum krateri; Sonic Wave halka şok dalgaları.
  - Rock Leone: Gale Force Wall rüzgar duvarı her şeyi dışarı fırlatır; deprem halkaları; dev kasırgalar.
  - Earth Eagle Diving Crush krateri, kasırgalar; Variares şimşek kılıcı krateri; Befall tüy fırtınası;
    Tempo zaman durdurma: çevredeki mobları ve eşyaları dondurur.
  - Tüm blok değişiklikleri **geçicidir**: ~30 saniye sonra dıştan içe kendiliğinden onarılır, dünya kapanırken hepsi
    geri konur. Sandık/blok-varlıkları ve kırılmaz bloklar asla değişmez. Kapatmak için:
    `/gamerule beybladeWorldDamage false`.
- **Sesler:** çarpışma, ağır çarpışma, fırlatma, iniş, krater, enkaz, kasırga, şok dalgası, gökyüzüne fırlama, meteor
  dalışı, aura, şarj, gök gürültüsü — OpenGameArt'tan CC0 gerçek kayıtlarla yeniden yapıldı (`tools/gen_sfx.py`,
  kaynaklar `CREDITS.md`). Animeden ses kullanılmadı; kendi seslerini kaynak paketiyle aynı dosya adlarıyla koyabilirsin.

## 2.0 ile gelenler / What's new

**GeckoLib iskeleti** — her bey aynı iskeleti kullanır:
`root > tilt > motion > spin > { tip_lag > tip, track, wheel, ring, bolt }`

- *Prosedürel* (her kare, `BeyRig`): dönüş, presesyon yalpalaması, gidiş yönüne yatma, vuruş titremesi,
  özel hareketlerde hedefe eğilme. Serbest dönen uçlar (ES, EWD, FD, FS, B:D) gövdeden yavaş döner.
- *Keyframe* (`animations/beyblade.animation.json`, 35 animasyon):
  - gövde döngüleri: `spin`, `spin_low`, `spin_dying` (dönüş azaldıkça artan sallantı), `airborne`, `recall`
  - bitişler: `sleep_out` (dengesini kaybedip yan yatar), `burst` (ağır darbeyle yenilince Face Bolt, Energy Ring,
    Fusion Wheel, Spin Track ve Performance Tip ayrı ayrı fırlayıp yere düşer)
  - uç döngüleri: `tip_rubber` (lastik zemine basıp ezilir), `tip_ball` (top yuvarlanır), `tip_bearing`, `tip_sharp`, `tip_flat`
  - tek seferlik: `hit_light`, `hit_heavy`, `hit_wall`, `land`, `launch`, `evade`, `shield_hit`, `grind`, `special_clash`,
    `spirit`, `xtreme_dash`, `rail`
  - özel hareket arketipleri: `sp_awaken`, `sp_dive`, `sp_drill`, `sp_dash`, `sp_vortex`, `sp_guard`, `sp_steal`,
    `sp_levitate`, `sp_finisher`, `sp_upper` — her beyin 5 yeteneği bunlardan birine bağlıdır (`BeyAnims.ability`).
- Mesh'ler parçalara bölünür (bolt / ring / wheel / track / tip) ve her parça kendi kemiğinde çizilir;
  özel parçalı (workbench) beylerde track ve tip torna profilinden çizilir.

**Uçlar (Performance Tip)** — Metal serisinden 14 yeni uç: HF, WF, WSF, RS, RB, RDF, LRF, SD, DS, MS, MB, GB, Q, B:D
(toplam 31 uç). Her uç ailesinin kendi fiziği var (`TipPhysics`):

| Aile | Hareket | Dönüş kaybı | Not |
|---|---|---|---|
| Lastik (RF, R2F, RSF, LRF, RS, RB, RDF, CS) | çiçek deseninde en hızlı sürüş, zemine tutunur | yüksek | lastik dönüş azaldıkça aşınır; LRF sol dönüşte +%30; dönüşlerde duman |
| Düz (F, XF, HF, WF, MF) | çiçek deseni sürüş | orta-yüksek | MF/MS/MB metal: kayar, kıvılcım çıkarır |
| Yarı düz (SF, WSF, RSF) | kontrollü | orta | |
| Sivri (S, ES, CS, DS, MS, B:D) | merkezde durur | düşük | en dengeli |
| Top (B, WB, RB, MB, GB) | yavaş gezinir | orta | darbeleri emer, eğilmeyi toparlar |
| Savunma (D, WD, EWD, SD, DS, RDF) | yavaş | düşük | sahadan atılmaya dirençli |
| Serbest dönen (ES, EWD, FD, FS, B:D) | — | çok düşük | darbelerden daha az dönüş kaybeder |
| Q (Quake) | rastgele zıplar | yüksek | |

**Spin Track** — 9 yeni: 120, 130, 160, CH120, ED145, DF145, AD145, SW145, LW160.
Yeni parçaların hepsinin ikonu, tarifi, stadyum sandığı ganimeti ve TR/EN isimleri var.

## Yapı / Layout

- `common/` — iki sürümün ortak kodu ve varlıkları
- `forge-1.20.1/`, `forge-1.21.1/` — Gradle projeleri ve ince `compat` katmanı
  (GeckoLib 4.4 / 4.8 paketleri, item NBT ↔ data component, vertex API, ağ kanalı, eşzamanlı veri, blok/item imzaları)
- `tools/gen_geo.py` — GeckoLib iskeleti + tüm animasyonlar
- `tools/gen_parts.py` — yeni uç/track ikonları, modelleri, tarifleri, ganimet, dil
- `tools/gen_data121.py` — 1.21'in tekil veri klasörleri (`recipe`, `loot_table`)
- `tools/build_all.sh` — iki jar'ı `dist/` içine üretir

## Derleme / Building

```bash
tools/build_all.sh          # JDK 17 ve JDK 21 gerekir
```

Oyun içi otomatik test: `LIBRA_AUTOTEST=true gradle runClient` (dizilim, özel parçalar, çarpışma, özel hareketler,
burst ve sleep-out ekran görüntüleri `run/screenshots/` içine düşer).
