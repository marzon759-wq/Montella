# FENER — Android için 2D sonsuz koşu oyunu

Gece şehrinin damlarında koşan küçük bir ışık ruhusun. Boşluklardan atla, kırmızı dikenlere değme,
kıvılcımları topla. Ne kadar uzağa gidersen o kadar hızlanırsın.

- **Dokun:** zıpla (parmağını erken kaldırırsan daha alçak zıplar)
- **Havadayken tekrar dokun:** çift zıplama
- **Skor:** gidilen metre + her kıvılcım için 10 puan. En iyi skor telefona kaydedilir.

Oyunda hiç resim ya da ses dosyası yok. Karakter, şehir, ay, dikenler ve sesler kodla üretiliyor.
Bu yüzden kurulum yalnızca bir klasörü kopyalamaktan ibaret.

---

## Kurulum (ilk kez, yaklaşık 30–60 dakika, çoğu indirme süresi)

### 1. Unity'yi kur
1. <https://unity.com/download> adresinden **Unity Hub**'ı indir ve kur, ücretsiz hesap aç.
2. Unity Hub > **Installs** > **Install Editor** > **Unity 6 (LTS)** sürümünü seç.
3. Modül ekranında **Android Build Support** kutusunu işaretle. Altındaki
   **OpenJDK** ve **Android SDK & NDK Tools** da işaretli olsun.
4. Kur ve bekle.

### 2. Projeyi oluştur
1. Unity Hub > **Projects** > **New project**.
2. Şablon olarak **Universal 2D** seç, adını `Fener` koy, **Create project**'e bas.

### 3. Oyun dosyalarını ekle
1. Bu depodaki `fener/Assets/Fener` klasörünü al (ya da sana gönderilen `Fener-Unity.zip`'i aç).
2. Unity açıkken, alttaki **Project** penceresinde **Assets** klasörünün içine sürükle bırak.
3. Unity birkaç saniye düşünür. Sağ altta dönen simge durunca hazırdır.

### 4. Bilgisayarda dene
1. Üst menüde yeni bir **Fener** menüsü görünür. **Fener > 1 - Oyunu Sahneye Ekle**'ye tıkla.
2. Ortadaki üst kısımdaki **▶ (Play)** düğmesine bas.
3. **Game** penceresine tıkla. **Boşluk** tuşu ya da **fare tıklaması** ile zıpla.
4. Durdurmak için ▶ düğmesine tekrar bas.

> İpucu: Game penceresinin üstündeki çözünürlük menüsünden **1920x1080** ya da **16:9** seç.
> Telefon gibi yatay görünür.

### 5. Telefona yükle
1. Telefonda **Ayarlar > Telefon hakkında > Yapım numarası**'na 7 kez dokun. Geliştirici modu açılır.
2. **Ayarlar > Geliştirici seçenekleri > USB hata ayıklama**'yı aç.
3. Telefonu USB ile bilgisayara bağla. Telefon izin sorarsa **İzin ver** de.
4. Unity'de **Fener > 2 - Android Ayarlarını Yap**'a tıkla (ilk seferde birkaç dakika sürebilir).
5. **File > Build Profiles** > **Android** seçili olsun > **Build And Run**. Dosya adı sorarsa `Fener.apk` yaz.
6. Birkaç dakika sonra oyun telefonda açılır.

---

## Bir şey ters giderse

- **Kırmızı hata yazısı (Console penceresi):** yazının tamamını kopyalayıp Claude'a yapıştır.
- **Fener menüsü görünmüyor:** Console'da kırmızı bir hata vardır. Onu Claude'a yapıştır.
- **Android'e geçemedi uyarısı:** Unity Hub > Installs > dişli simgesi > **Add modules** >
  Android Build Support'u kur.
- **Telefon görünmüyor:** kabloyu değiştir (bazı kablolar yalnızca şarj eder) ve USB hata ayıklamayı kontrol et.

## Kod bilmeden ayar yapmak

Sahnede **Fener Oyun** objesine tıkla. Sağdaki **Inspector**'da şunları değiştirebilirsin:
**Start Speed** (başlangıç hızı), **Max Speed** (en yüksek hız), **Acceleration** (hızlanma),
**Meters To Max Difficulty** (oyunun ne kadar sürede zorlaşacağı).

Zıplama ayarları **Player.cs** dosyasının en üstündedir: `jumpVelocity`, `maxJumps` (3 yaparsan üçlü zıplama).

## Dosyalar

| Dosya | Ne yapar |
|---|---|
| `Scripts/FenerGame.cs` | Oyunun beyni: zemin, dikenler, kıvılcımlar, şehir, skor, yazılar |
| `Scripts/Player.cs` | Fener'in hareketi, zıplaması, ölümü |
| `Scripts/Art.cs` | Şekilleri ve sesleri kodla üretir |
| `Scripts/FenerInput.cs` | Dokunma / fare / klavye |
| `Scripts/ParallaxLayer.cs` | Kayan arka plan katmanları |
| `Scripts/Coin.cs`, `Scripts/Hazard.cs` | Kıvılcım ve diken |
| `Editor/FenerSetup.cs` | Unity'deki "Fener" menüsü |
