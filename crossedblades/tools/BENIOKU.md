# Derleme

V34, V33 jar dosyasının üstüne kurulur; V33 jar'ı bu depoda yoktur.

- `anim/build.py KAYNAK HEDEF GEO` : 20 bitiriş klibini üretir (hareketler `anim/mori.py` ve `anim/luffy.py` içinde).
- `build.sh` : `degisen_siniflar.txt` içindeki sınıfları derler, `Remap.java` ile SRG adlarına çevirir, `Patch.java` ile Strike, Wang ve Feats sınıflarına küçük ekler yapar, sonucu V33 jar'ının üstüne koyar.
- `env.sh` : yerel Forge, Minecraft ve GeckoLib yolları. Kendi yollarınıza göre değiştirin.
- `probe/` : oyun içi otomatik test sürücüsü. Yayınlanan jar'a girmez.

`../src` klasöründeki kaynaklar V33 jar'ından geri derlenmiştir. Yalnızca `degisen_siniflar.txt` listesindekiler V34'te yeniden derlendi.
