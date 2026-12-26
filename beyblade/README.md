# Beyblade Metal Fight (Forge 1.21.1 ve 1.20.1)

`beyblade_mod-1.21.1-forge-2.14.0-R24.jar` dosyasından geri çıkarılan, derlenebilir proje. GeckoLib gerekir (1.21.1: 4.7+, 1.20.1: 4.4+).

    gradle build                       # 1.21.1 jar: build/1.21.1/libs/
    gradle build -Pmc=1.20.1           # 1.20.1 jar: build/1.20.1/libs/ (Java 17 gerekir)
    BEY_AUTOTEST=fx gradle runClient   # efektleri oynatır, run/<sürüm>/screenshots içine çeker
    BEY_AUTOTEST=play gradle runClient # gerçek oyuncu testi: normal dünya, her eşya elde, fırlatma, menüler

Sürüm çıkarmadan önce `play` senaryosu iki sürümde de çalıştırılmalı.

- `src/main`: iki sürümün ortak kodu; `src/forge-1.21.1` ve `src/forge-1.20.1`: yalnızca sürüme özel kısımlar

- `client/fx/FxParticles`: toz, kıvılcım, kor ve taş parçacıkları
- `client/fx/ImpactBursts`: çarpışma, duvar, iniş ve büyük vuruşlarda ne saçılacağı
- `client/fx/SpinAura`: dönerken çıkan alev / rüzgâr / yıldırım (her bey için tek satır ayar)
- `client/fx/WindFunnel`: hortum
- `client/ClashFx`: çarpışmanın ışığı ve şok halkaları
- `client/LibraHud`: sol üst panel (ayrıntı: Tab basılı)
- `tools/gen_fx.py`: yeni efekt dokularını üretir
