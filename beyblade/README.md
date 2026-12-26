# Beyblade Metal Fight (Forge 1.21.1)

`beyblade_mod-1.21.1-forge-2.14.0-R24.jar` dosyasından geri çıkarılan, derlenebilir proje. GeckoLib 4.7+ gerekir.

    gradle build                       # jar: build/libs/
    BEY_AUTOTEST=fx gradle runClient   # efektleri oynatır, run/screenshots içine çeker

- `client/fx/FxParticles`: toz, kıvılcım, kor ve taş parçacıkları
- `client/fx/ImpactBursts`: çarpışma, duvar, iniş ve büyük vuruşlarda ne saçılacağı
- `client/fx/SpinAura`: dönerken çıkan alev / rüzgâr / yıldırım (her bey için tek satır ayar)
- `client/fx/WindFunnel`: hortum
- `client/ClashFx`: çarpışmanın ışığı ve şok halkaları
- `client/LibraHud`: sol üst panel (ayrıntı: Tab basılı)
- `tools/gen_fx.py`: yeni efekt dokularını üretir
