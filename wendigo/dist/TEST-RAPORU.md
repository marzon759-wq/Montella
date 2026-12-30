# Wendigo 3.0.0 – Test raporu

Bütün sonuçlar gerçekten çalıştırılan testlerin çıktısıdır. Test ortamı: Forge 47.4.10, Java 17, ekran kartı olmayan 4 çekirdekli bir Linux makinesi.

## Özet
| Test | Sonuç |
|---|---|
| Sunucuda oynanan 112 sahne, 340 denetim | 338 geçti, 2 kaldı (aşağıda) |
| Dünyayı kapatıp açınca öğrenilenlerin kalması | geçti |
| Nihai JAR, gerçek Forge sunucusu, GeckoLib 4.7.4 ve 4.8.6 | ikisinde de açıldı, 20 TPS |
| Nihai JAR, gerçek Forge istemcisi (GeckoLib 4.8.6), sunucuya bağlı | açıldı, model ve animasyonlar doğru, hata yok |
| Ayrı sunucu ve istemci arasında eşzamanlama | konum farkı ortanca 0,09 blok, en çok 1,56 |

**Kalan iki denetim**
1. *Bir av gününde en az 10 farklı taktik.* Son sürümle oynanan 19 günün 17'sinde tuttu, ikisinde 8 ve 9 çıktı. Aralık 8–16. Wendigo'nun o gün uzun süre uzakta kaldığı günlerde sayı düşüyor. Hedefi düşürmedim.
2. *Bir av günü sonuç yazmadan bitti.* Test, Wendigo yüklü alanın dışındayken gün bitince sonucu yazmıyordu. Test düzeltildi, sonraki 8 günde tekrarlamadı.

## Sahnelerin kapsadığı şeyler
| Konu | Denetlenen |
|---|---|
| Taktikler | 43 taktiğin her biri başlıyor, adımlarını oynuyor, blok içine girmiyor, ışınlanmıyor |
| Av günleri | 4 ayrı uzun av (her biri 14.000 tik, yaklaşık 12 dakika): çeşitlilik, tekrar, öğrenme |
| Kapılar | tahta ve taş ev, kulübe, alçak ve yüksek tavan, ikinci giriş, elin üst kenara teması, demir kapı |
| Tırmanma | 4, 7 ve 12 blok duvar, ağaç, saçak, çatıda yürüyüş |
| Saldırılar | 15 vuruş isabet ediyor; aynı 15'inden zamanında kaçınca hasar yok; duvar arkasından vurmuyor; çoklu hedef |
| Yakalama | kaldırma, yere bastırma, çırpınıp kurtulma, taşıma |
| Duyular | duvar arkasını görmüyor, sesi duyuyor |
| Diğer | hayvan yemi, ölü taklidi, tuzaktan kaçınma, pencere, meşale söndürme, `mobGriefing=false` iken hiçbir bloğa dokunmama |

## İstemcide kaydedip gözle incelenenler
Kapıdan giriş, pencerede izleme, tırmanma, çatı, kar üstünde yürüme ve izler, dört ayak üstünde sinsi yürüyüş, kovalama, atlama, iki elle yakalama, kükreme, hayvan yemi.
Tırmanırken el–duvar sapması ortalama 8 cm, en çok 27 cm; pencerede 1–3 cm.

Eşzamanlama, dil ve kare hızı ölçümleri son küçük düzeltmelerden önceki derlemeyle yapıldı; o düzeltmeler bu bölümlere dokunmadı.

Oyun dili çalışırken İngilizceden Türkçeye ve Almancaya çevrildi; sesler de her seferinde o dile geçti.

## Performans
| Ölçüm | 2.1.0 | 3.0.0 |
|---|---|---|
| Kare hızı, Wendigo yok | 31–35 | 33–38 |
| Kare hızı, 1 Wendigo | 13,6–14,2 | 13,6–17,5 |
| Kare hızı, 4 Wendigo | 5,9–6,0 | 6,4–7,9 |

960×540, **ekran kartı olmadan, yazılımla çizim**. Bu sayılar yalnızca iki sürümü karşılaştırır, senin bilgisayarındaki hızı göstermez. Sonuç: 3.0.0, daha ayrıntılı modeline rağmen 2.1.0'dan yavaş değil.
Sunucu: aynı anda 8 sahne oynarken ortalama tik 7–8 ms (sınır 50 ms).

## Denenemeyenler
- **Gerçek ses taklidi** (Simple Voice Chat): burada mikrofon ve ikinci bir oyuncu yok. Derleniyor, kapalı geliyor, gerçek konuşmayla denenmedi.
- **Gerçek ekran kartında kare hızı** ve 4096 dokuların bellek kullanımı.
- **2.1.0 ile oynanmış eski bir dünya**: elimde böyle bir kayıt yoktu. Önce yedek al.
- **Seslerin doğallığı**: konuşma tanıma programıyla ölçüldü, insan kulağıyla değerlendirilmedi. Türkçede anlaşılırlık puanı 0,69'dan 0,99'a çıktı (en iyisi 1).

## Kaynak kod hakkında
Gönderilen zip'te yalnızca derlenmiş JAR vardı. Kaynak kod ondan geri çıkarıldı. "Mevcut 100 oyun testi" de zip'te yoktu, bu yüzden testler sıfırdan yazıldı.

## Testleri çalıştırmak
Testler `src/dev` klasöründe ve JAR'a girmez.
