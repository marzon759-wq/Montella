# Wendigo 3.0.0 (Minecraft 1.21.1) – Test raporu

Bütün sonuçlar gerçekten çalıştırılan testlerin çıktısıdır. Ortam: Forge 52.1.24, Java 21, ekran kartı olmayan 4 çekirdekli bir Linux makinesi.

| Test | Sonuç |
|---|---|
| Sunucuda oynanan 112 sahne, 340 denetim | 339 geçti, 1 kaldı (aşağıda) |
| Dünyayı kapatıp açınca öğrenilenlerin kalması | geçti |
| Yayın JAR'ı, gerçek Forge sunucusu 52.1.0 ve 52.1.24, GeckoLib 4.9.6 | ikisinde de açıldı, 20 TPS |
| Yayın JAR'ı, gerçek Forge istemcisi sunucuya bağlı, GeckoLib 4.7.4 | açıldı, model ve kürk doğru |
| İstemcide izlenen sahneler | yere bastırma, kapı, pencere, kar izi, yem koyun, tırmanış, koşu |
| Normal dünya | kamp kuruluyor; cesetler, kan, pençe izi ve eşya ikonları doğru |
| Kapıda el temas hatası | ortanca 0,008 blok (1.20.1 ile aynı) |

**Kalan denetim:** Bir av gününde en az 10 farklı taktik hedefi. Dört avın birinde 9 çıktı. 1.20.1 sürümünde de aynı durum var.

## Kare hızı (yazılımla çizim, 960×540, aynı sahne)
| Sahne | 1.20.1 | 1.21.1 |
|---|---|---|
| Wendigo yok | 98 | 101 |
| Bir Wendigo | 42 | 41 |
| Dört Wendigo | 18 | 20 |

## Denenmeyenler
- Simple Voice Chat ile gerçek ses taklidi (mikrofon gerekir; kapalı gelir).
- 4096 dokular ve gerçek ekran kartı.
- 1.20.1'de oynanmış bir dünyanın 1.21.1'e geçirilmesi.
