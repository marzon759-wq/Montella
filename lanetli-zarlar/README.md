# Lanetli Zarlar / Cursed Dice

Minecraft **Bedrock (PE)** için bir add-on. Zarı at: **1 lanet, 20 mucize**, aradaki her şey sürpriz.

![Kapak](images/kapak_tr.png)

## Kurulum

1. `dist/LanetliZarlar.mcaddon` dosyasını telefona, tablete ya da bilgisayara indir.
2. Dosyaya dokun (Windows'ta çift tıkla). Minecraft açılır ve iki paketi kendisi yükler.
3. Bir dünya oluştururken (ya da var olan dünyanın ayarlarında) **Davranış Paketleri** bölümünden
   **Lanetli Zarlar (Davranış)** paketini etkinleştir. Kaynak paketi kendiliğinden eklenir.
4. Dünyaya ilk girişte eline **Zar Defteri** ve bir **Lanetli Zar** verilir.

- `.mcaddon` açılmazsa `dist/LanetliZarlar_BP.mcpack` ve `dist/LanetliZarlar_RP.mcpack` dosyalarını tek tek aç
  (önce RP, sonra BP).
- Gereken sürüm: Minecraft **1.21.0 veya daha yeni** (Android, iOS, Windows, konsollar).
- Deneysel ayar gerekmez.
- Dil: oyunun dili neyse yazılar o dilde. Türkçe, İngilizce, Almanca, İspanyolca, Fransızca, Portekizce ve Rusça var.
  Diğer dillerde yazılar İngilizce görünür.

## Nasıl oynanır

- Zarı eline al ve **kullan** (sağ tık / dokun). Zar fırlar, seker, yuvarlanır. Durunca sayı yukarı çıkar ve sonuç olur.
- Her sayı bir **sonuç havuzu** açar ve aynı sayı her seferinde başka bir şey yapabilir. Toplam **60 sonuç** var:

| Sayı | Havuz | Kaç sonuç |
|---|---|---|
| 1 | Kritik Lanetler | 5 |
| 2-8 | Lanetler | 14 |
| 9-12 | Tuhaflıklar | 15 |
| 13-16 | Ödüller | 12 |
| 17-19 | Büyük Ödüller | 9 |
| 20 | Mucizeler | 5 |

- Henüz görmediğin sonuçların gelme ihtimali üç kat fazladır.
- Bazı sonuçlar oyunu değiştirir:
  - **Tekrar At:** zar kendi kendine yeniden atılır.
  - **Şanslı Seri / Lanetli Seri:** sonraki üç atışa +3 ya da -3 eklenir.
  - **Gölge İkizi:** senin zırhını giymiş bir kopya belirir. Yenilince duman olur, zırh düşürmez.
  - **Kayıp Eşya:** bir eşyan uzağa saklanır, kıvılcımları takip edersin.
- Her yeni sonuç **Zar Defteri**'ne yazılır. Defterde 6 havuzun her biri için ayrı sayfa, istatistikler, zarlar ve tarifler var.
- Bir seferde tek zar atılır ve atışlar arasında kısa bir bekleme var.

![Sonuçlar](images/sonuclar_tr.png)

## Zarlar

![Zarlar](images/zarlar_tr.png)

| Eşya | Ne yapar | Tarif (çalışma masası) |
|---|---|---|
| **Lanetli Zar** | 1-20 arası bir sonuç, eline geri döner | köşelerde 4 kemik, kenarlarda 4 ametist parçası, ortada örümcek gözü |
| **Altın Zar** | iki kez atılır, yüksek olan sayılır, geri döner | ortada Lanetli Zar, köşelerde 4 altın blok, kenarlarda 4 altın külçe |
| **Kara Zar** | ya 1 ya 20, etkisi İKİ KAT, bir atışta kırılır | ortada Lanetli Zar, köşelerde 4 ağlayan obsidyen, kenarlarda 4 ender incisi |
| **Uğur Tılsımı** | sol elde tutulunca her atışa +2 | üstte ip; ortada altın külçe, tavşan ayağı, altın külçe; altta zümrüt |
| **Zar Defteri** | istatistikler, sonuç tablosu, tarifler | kitap + kemik |

Cadılar öldüklerinde %25 ihtimalle Lanetli Zar düşürür.

Notlar: TNT oyuncuya zarar verir ama blokları kırmaz. Kemik Kafes 10 saniye sonra kendiliğinden kalkar.
"Kayıp Yolcu" ve "Fırtına Çağrısı" sadece Overworld'de çalışır; başka boyutlarda yerlerine başka bir sonuç gelir.

## Geliştirme

```bash
./build.sh            # paketleri, script'i ve dist/LanetliZarlar.mcaddon dosyasını üretir
tools/sim/run.sh      # add-on'u sahte bir oyun dünyasında oynatıp test eder
python3 tools/preview.py   # images/ altındaki görselleri yeniden çizer
```

- `src/` oyun içi script (TypeScript, `@minecraft/server` 1.11.0 kararlı API)
- `tools/build_packs.py` model, animasyon, doku, parçacık, tarif ve dil dosyalarını üretir
- `tools/lang.py` arayüz metinleri, `tools/lang_outcomes.py` 60 sonucun adı ve açıklaması, 7 dilde
- `tools/gen_sounds.py` sesler (sıfırdan sentezlenir)
