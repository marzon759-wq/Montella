# Derleme
Java 21 ve Gradle 8.14 gerekir. Bu klasörde `gradle build` çalıştır; JAR `build/libs` içine çıkar.

- `src/main`: mod
- `src/dev`: oyun içi testler ve sahneler (JAR'a girmez)
- `tools`: model, animasyon, doku ve kürk üreten Python betikleri

Oyun içi testler: `WENDIGO_TRIALS=all gradle -Ptests runServer`
