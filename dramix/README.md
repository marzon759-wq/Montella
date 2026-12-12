# DRAMIX — Yapay zekâ kısa dizi platformu (Android)

Kullanıcıların başka yapay zekâ araçlarıyla hazırladığı **dikey (9:16), 1–3 dakikalık bölümlerden oluşan dizileri** yüklediği ve diğer kullanıcıların izlediği sosyal video platformu. Uygulamanın içinde video üretimi yoktur.

| Katman | Teknoloji |
|---|---|
| Android | Kotlin, Jetpack Compose (Material 3), MVVM, Hilt, Coroutines/Flow, Navigation Compose |
| Oynatıcı | Media3 ExoPlayer + 400 MB disk önbelleği (OkHttp) |
| Görseller | Coil 3 (bellek + 250 MB disk önbelleği) |
| Arka plan yükleme | WorkManager (ön plan servisi, ilerleme, otomatik ve elle yeniden deneme) |
| Kimlik doğrulama | Supabase Auth (e-posta + şifre, e-posta doğrulama, PKCE derin bağlantı) |
| Veritabanı | Supabase PostgreSQL + Row Level Security + sütun düzeyinde yetkiler |
| Video depolama | Cloudflare R2 (S3 uyumlu) + R2 özel alan adı üzerinden Cloudflare CDN |
| Kapak / profil fotoğrafı | Supabase Storage (herkese açık, CDN'li bucket'lar) |
| Sunucu mantığı | Supabase Edge Functions (Deno/TypeScript) + PostgreSQL RPC fonksiyonları |
| Diller | İngilizce (varsayılan) ve Türkçe; uygulama içi dil seçimi |

---

## 1. Klasör yapısı

```
dramix/
├── README.md                         ← bu dosya
├── android/                          ← Android Studio'da AÇILACAK proje
│   ├── settings.gradle.kts, build.gradle.kts, gradle/libs.versions.toml
│   ├── local.properties.example      ← Supabase URL/anon key buraya (git'e girmez)
│   ├── keystore.properties.example   ← yayın imzası (git'e girmez)
│   ├── tools/strings.py              ← tüm metinlerin (EN+TR) tek kaynağı
│   └── app/src/main/java/com/dramix/app/
│       ├── DramixApp.kt, MainActivity.kt
│       ├── core/
│       │   ├── config/AppConfig.kt           BuildConfig'ten okunan ayarlar
│       │   ├── network/ConnectivityObserver   çevrimdışı algılama (üst banner)
│       │   ├── result/AppError.kt, UiState    hata eşleme → yerelleştirilmiş mesaj
│       │   ├── util/Format.kt, Validators.kt
│       │   └── designsystem/                  tema, renkler, tipografi, kartlar, durum ekranları
│       ├── di/AppModule.kt                    Supabase, OkHttp, Json, uygulama kapsamı
│       ├── data/
│       │   ├── model/Models.kt                tablolarla birebir @Serializable modeller
│       │   ├── repository/                    Auth, Profile, Content, Social, Creator,
│       │   │                                  Notification, Moderation
│       │   └── upload/                        VideoRules, VideoInspector, UploadWorker,
│       │                                      UploadManager, ProgressRequestBody, ImageCompressor
│       ├── player/                            ExoPlayer fabrikası + önbellek modülü
│       ├── monetization/Monetization.kt       ileride AdMob/Billing için arayüzler (v1: ücretsiz)
│       └── ui/
│           ├── navigation/                    kök, alt bar, rotalar, nav grafiği
│           ├── auth/        giriş, kayıt, şifre sıfırlama, "yapılandırma gerekli" ekranı
│           ├── home/        Keşfet (hero, kategoriler, satırlar), kategori/akış ızgarası
│           ├── series/      dizi detayı + bölüm listesi
│           ├── player/      dikey oynatıcı, yorumlar, bölüm seçici
│           ├── studio/      üretici stüdyosu, dizi editörü, bölüm yükleme/yönetim
│           ├── profile/     profil (kendi/başkası), düzenleme, takipçi listeleri
│           ├── social/      takip akışı, bildirimler, arama, kaydedilenler, geçmiş
│           ├── settings/    ayarlar, dil, gizlilik ve güvenlik, şifre, hesap silme
│           ├── report/      şikâyet + telif bildirimi formu
│           └── admin/       moderasyon paneli
└── supabase/
    ├── config.toml
    ├── .env.example                   ← R2 anahtarları (yalnızca sunucuda)
    ├── migrations/20261212000001_init.sql   şema, RLS, tetikleyiciler, RPC'ler, bucket'lar
    ├── functions/
    │   ├── _shared/                   http, supabase, r2, limits yardımcıları
    │   ├── create-upload/             R2 için kısa ömürlü imzalı PUT URL'si
    │   ├── complete-upload/           R2'de dosyayı doğrular, bölüme bağlar
    │   ├── delete-content/            bölüm/dizi + R2 videolarını siler
    │   ├── delete-account/            hesabı ve tüm içeriği siler (Play zorunluluğu)
    │   └── tests/r2_test.ts
    └── tests/                         şemanın PostgreSQL üzerinde davranış testi
```

## 2. Mimari ve güvenlik

```
Android (Compose UI) ─► ViewModel (StateFlow) ─► Repository ─► Supabase (Auth / PostgREST / Storage / Functions)
                                                       │
                                  UploadWorker ─► create-upload (imzalı URL) ─► Cloudflare R2  ◄─ CDN ◄─ ExoPlayer
                                               └► complete-upload (HEAD ile doğrulama, bölüme bağlama)
```

* **Uygulamada gizli anahtar yok.** Uygulama yalnızca Supabase URL'si ve *anon (publishable)* anahtarını bilir; bu anahtar tasarım gereği herkese açıktır ve tek başına hiçbir yetki vermez. Tüm yetkiler veritabanında **Row Level Security** ve **sütun düzeyinde GRANT** ile denetlenir. Bu iki değer de kaynak koda değil `local.properties`'e yazılır.
* **R2 anahtarları ve `service_role` anahtarı yalnızca Edge Function secret'larındadır.** Uygulama videoyu, sunucunun 1 saatliğine imzaladığı tek bir URL'ye doğrudan R2'ye yükler; video asla veritabanına gitmez.
* **Kullanıcı kendi içeriğini onaylayamaz:** `status`, sayaçlar, `video_url` gibi sütunlara istemcinin yazma yetkisi yoktur; bunlar yalnızca güvenlik tanımlı RPC'ler, tetikleyiciler ve Edge Function'lar üzerinden değişir.
* Video kuralları hem istemcide (`VideoRules.kt`) hem sunucuda (`limits.ts`, `complete-upload`) uygulanır: MP4/MOV, 9:16 (±%2), 60–180 sn, ≤1 GB.
* Yalnızca HTTPS (`network_security_config.xml`), yedekleme kapalı, seçilen fotoğraflar cihazda yeniden kodlanır (EXIF/konum silinir).

### Moderasyon akışı
1. Üretici diziyi oluşturur (taslak), bölümleri yükler, **"İncelemeye gönder"** der → dizi ve bölümler `pending`.
2. Yönetici panelinde (Ayarlar › Moderasyon) videoyu önizler, **Onayla / Reddet (gerekçeli) / Kaldır**.
3. Onaylanan dizi yayına girer; takipçilere yeni bölüm bildirimi gider. Yayındaki diziye eklenen her yeni bölüm de ayrıca onaydan geçer. Yayındaki dizinin başlığı/kapağı/açıklaması değişirse dizi otomatik olarak yeniden incelemeye düşer.
4. Herkes dizi, bölüm, yorum ve kullanıcıyı şikâyet edebilir (uygunsuz içerik, **izinsiz gerçek kişi taklidi**, **telif hakkı** — hak sahibi adı/e-postası/özgün eser bağlantısı ve iyi niyet beyanı zorunlu —, şiddet, çocuk güvenliği, spam).
5. Yönetici şikâyetten içeriği kaldırabilir, yorumu gizleyebilir, **hesabı kısıtlayabilir** (kısıtlı hesabın yayındaki dizileri kalkar; yükleme ve yorum yapamaz). Her işlem `moderation_log` tablosuna yazılır.
6. Üreticiler her dizide hak/rıza beyanını işaretlemek zorundadır; yapay zekâ ile üretilen diziler izleyiciye etiketle gösterilir.

### Para kazanmaya hazır mimari (v1'de görünür buton yok)
* `monetization/Monetization.kt`: `EntitlementService` (premium / ücretli bölüm / üretici aboneliği kararı) ve `AdPlacementService` (bölüm arası reklam). v1'de "her şey ücretsiz, reklam yok" uygulamaları bağlıdır; oynatıcı her bölümden önce `canWatch` çağırır.
* Veritabanında `episodes.is_paid`, `series.monetization_model` ve sunucunun yazdığı `entitlements` tablosu hazırdır.
* İleride: Google Play Billing → satın alma jetonunu bir Edge Function'da doğrula → `entitlements`'a yaz; AdMob → `AdPlacementService`'in gerçek uygulaması; gelir paylaşımı → `views_count`/entitlement verisinden sunucu tarafında hesap.

---

## 3. Kurulum — sizin açmanız gereken hesaplar

| Servis | Ne için | Ücret |
|---|---|---|
| **Supabase** (supabase.com) | Auth, PostgreSQL, Storage, Edge Functions | Ücretsiz katmanla başlanabilir |
| **Cloudflare** (cloudflare.com) + bir alan adı | R2 video depolama + CDN | R2: 10 GB ücretsiz, çıkış trafiği (egress) ücretsiz |
| **Google Play Console** | Yayın | Tek seferlik 25 USD |

### 3.1 Supabase
1. Yeni proje oluşturun (bölge: Avrupa — ör. Frankfurt, Türkiye'ye yakın).
2. Supabase CLI'yi kurun ve bağlayın:
   ```bash
   npm i -g supabase
   cd dramix
   supabase login
   supabase link --project-ref <PROJE_REF>
   supabase db push            # migrations/…_init.sql'i uygular
   ```
   (CLI istemezseniz `migrations/20261212000001_init.sql` dosyasını Dashboard › SQL Editor'e yapıştırıp çalıştırın.)
3. **Authentication › URL Configuration**: *Site URL* ve *Redirect URLs* listesine `dramix://auth-callback` ekleyin.
4. **Authentication › Providers › Email**: "Confirm email" açık kalsın. Üretimde **Authentication › SMTP** ile kendi e-posta sağlayıcınızı (Resend, SendGrid, Amazon SES…) bağlayın; Supabase'in yerleşik SMTP'si saatlik çok düşük limitlidir.
5. **Project Settings › API**: `Project URL` ve `anon public` anahtarını alın (3.4'te kullanılacak). `service_role` anahtarını **hiçbir yere kopyalamayın**; Edge Function'lar onu otomatik alır.

### 3.2 Cloudflare R2 + CDN
1. Cloudflare › R2 › **Create bucket**: `dramix-videos`.
2. Bucket › Settings › **Custom Domains** › `videos.alanadiniz.com` bağlayın. Bu alan adı Cloudflare CDN'inden servis edilir; oynatıcı videoları buradan çeker. (r2.dev adresini üretimde kullanmayın; hız limitlidir.)
3. Önerilen: alan adınızda bir **Cache Rule** ile `videos.alanadiniz.com/*` için "Eligible for cache", Edge TTL 1 ay.
4. R2 › **Manage R2 API Tokens** › *Create API token* › izin: **Object Read & Write**, yalnızca `dramix-videos` bucket'ı. Çıkan *Access Key ID* ve *Secret Access Key*'i saklayın. Hesap kimliği (Account ID) R2 ana sayfasında yazar.
5. Edge Function secret'larını girin:
   ```bash
   cp supabase/.env.example supabase/.env       # doldurun, git'e eklemeyin
   supabase secrets set --env-file supabase/.env
   supabase functions deploy create-upload complete-upload delete-content delete-account
   ```

### 3.3 İlk yöneticiyi atama
Uygulamadan normal şekilde kayıt olun, sonra SQL Editor'de:
```sql
update public.profiles set role = 'admin' where username = 'kullanici_adiniz';
```
Uygulamayı yeniden açın: **Profil › Ayarlar › Moderasyon** görünür.

### 3.4 Android projesi
1. Android Studio (Ladybug veya daha yeni) › **Open** › `dramix/android` klasörü.
2. `local.properties.example` dosyasını `local.properties` olarak kopyalayıp doldurun:
   ```properties
   sdk.dir=/Users/siz/Library/Android/sdk
   SUPABASE_URL=https://<PROJE_REF>.supabase.co
   SUPABASE_ANON_KEY=<anon public anahtar>
   SHARE_BASE_URL=https://alanadiniz.com
   PRIVACY_POLICY_URL=https://alanadiniz.com/privacy
   TERMS_URL=https://alanadiniz.com/terms
   ```
   Bu değerler girilmezse uygulama açılır ve "Sunucu yapılandırılmadı" ekranını gösterir.
3. Gerçek cihaz veya emülatörde ▶ Run. JDK 17+ gerekir (Android Studio'nunki yeterli).
4. Komut satırı: `./gradlew testDebugUnitTest assembleDebug lintDebug`

### 3.5 Metinler / diller
Tüm arayüz metinleri `android/tools/strings.py` içindedir (İngilizce + Türkçe). Düzenleyip `python3 tools/strings.py` çalıştırın; `values/` ve `values-tr/` yeniden üretilir ve iki dilde yer tutucuların (`%1$s`) eşleştiği kontrol edilir. Yeni dil eklemek için demete bir sütun ve `write(...)` satırı eklemeniz yeterli.

---

## 4. Google Play'e yayın kontrol listesi
1. **Yayın anahtarı**: `keytool -genkey -v -keystore dramix-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias dramix`, ardından `keystore.properties.example` → `keystore.properties`. Play App Signing'i açın.
2. `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab` (R8 küçültme ve kaynak küçültme açık).
3. `versionCode`/`versionName`'i `app/build.gradle.kts`'te her yayında artırın.
4. **Gizlilik politikası ve kullanım koşulları** sayfalarını yayınlayın (URL'ler `local.properties`'te). İçerik politikası; yapay zekâ içeriği, gerçek kişi taklidi, telif ve çocuk güvenliği kurallarını açıkça içermeli.
5. **Data safety formu**: e-posta, kullanıcı adı, fotoğraf (profil/kapak), videolar, uygulama etkinliği (beğeni, yorum, izleme geçmişi) toplanır; aktarım şifreli; **uygulama içinden hesap silme** mevcut (Ayarlar › Gizlilik ve güvenlik › Hesabı sil). Hesap silme için bir web adresi de istenir.
6. **Kullanıcı tarafından üretilen içerik (UGC) politikası**: şikâyet etme, içerik kaldırma, kullanıcı kısıtlama ve yayın öncesi moderasyon hazır. Kullanım koşullarında kabul edilemez içeriği tanımlayın.
7. **Üretken yapay zekâ / AI içerik etiketleri**: uygulama yapay zekâ içeriğini etiketler; mağaza açıklamasında da belirtin.
8. İçerik derecelendirme anketi (IARC), hedef kitle (13+ veya 18+ önerilir), uygulama erişimi için inceleme ekibine bir test hesabı.
9. Paylaşım linklerinin doğrudan uygulamayı açması için `https://alanadiniz.com/.well-known/assetlinks.json` yayınlayın (SHA-256 parmak izi Play Console › App integrity'de):
   ```json
   [{"relation":["delegate_permission/common.handle_all_urls"],
     "target":{"namespace":"android_app","package_name":"com.dramix.app",
               "sha256_cert_fingerprints":["AA:BB:…"]}}]
   ```
   Aynı adreste `/series/<id>` için uygulama yüklü değilse mağazaya yönlendiren basit bir web sayfası önerilir.

---

## 5. Doğrulananlar ve sınırlar
**Bu depoda otomatik olarak doğrulananlar**
* `./gradlew testDebugUnitTest assembleDebug assembleRelease lintDebug` başarılı: 27 birim testi (video kuralları, doğrulayıcılar, hata eşleme), R8 ile küçültülmüş release derlemesi, lint hatası yok.
* `supabase/tests/run.sh`: migration, Supabase'in `auth`/`storage` şemalarını taklit eden stub'larla **gerçek PostgreSQL 16** üzerinde çalıştırılır ve RLS/izin/tetikleyici/RPC davranışı test edilir (kendi içeriğini onaylayamama, bekleyen içeriğin gizliliği, sayaçlar, bildirimler, yönetici onayı, hesap kısıtlama, anonim erişim…).
* Edge Function'lar `deno check` ile tip kontrolünden ve `functions/tests` testinden geçer (R2 imzalı URL biçimi).

**Sizin hesaplarınızla ilk kez denenecek olanlar**
* Gerçek Supabase projesine ve R2'ye uçtan uca yükleme/oynatma (bu ortamda hesap ve emülatör yoktu). Kurulumdan sonra önerilen duman testi: kayıt → e-posta doğrulama → dizi oluştur → 1–3 dk'lık dikey MP4 yükle → incelemeye gönder → yönetici hesabıyla onayla → ikinci hesapla izle, beğen, yorum yap, takip et.
* Sunucu, video süresini/oranını istemcinin bildirdiği meta veriyle doğrular ve dosya türü/boyutunu R2'den kontrol eder; videonun kendisini çözümlemez. Bu yüzden her içerik zaten insan onayından geçer. Otomatik doğrulama isterseniz ileride bir ffprobe işçisi (ör. Cloudflare Worker veya küçük bir sunucu) eklenebilir.
* Push bildirimleri (FCM) v1'de yok; bildirimler uygulama içi "Bildirimler" sekmesindedir ve sekmeye her dönüşte güncellenir. FCM eklemek için Firebase projesi ve `notifications` tablosuna bağlı bir Database Webhook gerekir.
* Google ile giriş v1'de yok (Supabase'te Google sağlayıcısı + Credential Manager ile eklenebilir).
