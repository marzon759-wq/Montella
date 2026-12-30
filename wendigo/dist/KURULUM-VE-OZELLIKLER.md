# Wendigo 3.0.0 – The Perfect Predator

## Kurulum
1. Minecraft Java 1.20.1 için **Forge 47.1 veya üstünü** (47.x) kur. Java 17 gerekir.
2. `mods` klasörüne şunları koy:
   - `wendigo-1.20.1-forge-3.0.0.jar`
   - **GeckoLib 4** (Forge 1.20.1, 4.7.4 veya üstü) – zorunlu
   - Simple Voice Chat – isteğe bağlı, yalnızca gerçek ses taklidi için
3. Eski `wendigo-…-2.1.0.jar` dosyasını sil. İki sürüm bir arada durmamalı.
4. Çok oyunculuda mod hem sunucuda hem oyuncularda kurulu olmalı.
5. Eski dünyanı açmadan önce yedeğini al.

Hızlı denemek için (hile açıkken): `/wendigo summon`, sonra `/wendigo hunt`.

## Nerede karşına çıkar
Geceleri ve fırtınada, soğuk biyomlarda ve yaşanan yüzey evlerinin çevresinde. Ateşten hâlâ çekinir. Her biyomda istersen `anyBiome`, gündüz de istersen `daytime` ayarını aç.

## Yenilikler

**Seni öğrenen avcı.** Evini, kullandığın kapıyı, uyku, maden ve dönüş saatlerini, yollarını, tepki verdiğin sesleri, dövüş biçimini ve düştüğün tuzakları her oyuncu için ayrı tutar. İşe yarayan taktiği geliştirir, başarısız olanı azaltır. Bilgiler dünyayla kaydedilir. Her şeyi bilmez: gördüğüne, duyduğuna ve kokuya dayanır, kandırılabilir.

**43 taktik, sekiz korku aşaması.** Sakinlik, şüphe, izlenme, takip, kandırma, pusu, saldırı ve sessizlik. Seni günlerce izleyebilir, bazen de saldırmadan gider. Ağaç arkasından yarım yüz, yalnız boynuzlar, camdan bakma, cama vurma, kapıda nefes, çatıda adım, sahte yara, sahte kaçış, ölü taklidi, maden çıkışında ve eve dönüşte pusu bunlardan bazıları.

**Eve giriş.** Kapıda durur, lentoya bakar, sağ elini üst kenara koyar, dizlerini ve sırtını büker, boynuzlarını eğer ve iki ayağıyla girer. Tavan alçaksa içeride eğik kalır. Kapıyı açar, tırmalar ya da kırar, camı kırar, meşale ve mumları söndürür, sandıkları açar.

**Tırmanma.** Duvara, ağaca ve çatı kenarına ellerini sırayla atarak çıkar, kendini yukarı çeker, aynı şekilde iner.

**Saldırılar.** Pençe, ısırma, süpürme, tepeden vuruş, boynuzlama, üstüne atlama, yere bastırma, iki elle yakalama, kaldırma, fırlatma, yere çarpma, sürükleme, bitirişler, beslenme ve cesedi ormana taşıma. Hasar yalnızca temas anında verilir; kaçınabilir, kalkanla engelleyebilir, çırpınıp kurtulabilirsin.

**Görünüm.** Eski siluet korundu. Ayrı çene, ıslak dil, salya iplikleri, hareketli göz, nefes alan kaburga, eklemli parmak ve katmanlı kürk eklendi. Doku 2048×2048; isteğe bağlı 4096×4096 dokular için `texture4k` ayarını aç. Toplam 158 animasyonun 91'i yeni.

**Ses.** 32 dilde daha çok replik, Türkçe ve İngilizcede daha doğal sesler. Her oyuncu kendi oyun dilini duyar. Sesler duvar arkasında boğuklaşır; oda, mağara ve ormanda yankılanır.

**Hayvan yemi.** Yürüyen, otlayan ama bir tuhaflığı olan hayvanlar. Fark edersen Wendigo planını değiştirir.

**Atmosfer.** Toynak ve el izleri, soğukta nefes, kıpırdayan yapraklar, uzaktan dal sesi, kalp atışı, hafif sis. İşaretler her zaman gelmez ve her zaman doğru değildir.

## Komutlar
| Komut | Ne yapar |
|---|---|
| `/wendigo summon`, `/wendigo here` | Yakına ya da bulunduğun yere çağırır |
| `/wendigo hunt` | Avı başlatır |
| `/wendigo lure` | Hayvan yemi yollar |
| `/wendigo omen` | Bir uğursuzluk işareti bırakır |
| `/wendigo memory`, `/wendigo forget` | Öğrendiklerini gösterir / siler |
| `/wendigo anim <ad>` | Bir animasyonu oynatır |
| `/wendigo voice test` | Ses taklidini dener |
| `/wendigo settings` | Ayarları listeler |
| `/wendigo set <ayar> <değer>` | Ayar değiştirir |
| `/wendigo remove` | Wendigo'ları kaldırır |

`settings` dışındakiler yetki ister.

## Ayarlar (`config/wendigo.properties`)
| Ayar | Varsayılan | Anlamı |
|---|---|---|
| `spawnRate` | 1 | 0–3 arası ortaya çıkma sıklığı |
| `damage` | 1.0 | Hasar çarpanı |
| `learning` | açık | Oyuncuları öğrenip hatırlama |
| `dreadPhases` | açık | Saldırıdan önceki uzun gerilim |
| `grabs`, `finishers`, `kidnap` | açık | Yakalama, bitiriş, kaçırma |
| `playDead` | açık | Ölü taklidi |
| `houseVisits`, `climbing` | açık | Eve girme, tırmanma |
| `breakGlass`, `openChests`, `douse`, `clawMarks` | açık | Cam, sandık, ışık ve iz bırakma |
| `decoys`, `baitAnimals` | açık | Hayvan yemi |
| `voiceMimic`, `chatMimic`, `gameSounds`, `echoes` | açık | Ses taklitleri |
| `realVoice` | **kapalı** | Simple Voice Chat'teki gerçek sesleri taklit etme |
| `texture4k` | kapalı | 4096 dokular (daha çok ekran kartı belleği ister) |
| `footIk`, `handIk`, `smoothing` | açık | Ayak ve el teması, yumuşak geçiş |
| `footprints`, `coldBreath`, `ambience`, `fog`, `cameraShake`, `soundOcclusion` | açık | Atmosfer efektleri |

Dünyanı korumak için `/gamerule mobGriefing false` yeterli: blok kırmaz ve değiştirmez.

`realVoice` açılırsa oyunculara sohbette haber verilir ve kayıtlar yalnızca bellekte tutulur, diske yazılmaz.

Bilgisayarın zorlanırsa önce `footIk`, `handIk`, `smoothing` ve `soundOcclusion` ayarlarını kapat, parçacıkları azalt.
