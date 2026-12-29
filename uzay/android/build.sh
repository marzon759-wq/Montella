#!/usr/bin/env bash
# APK derler (Gradle gerekmez). SDK=<build-tools 35 (android-15 klasörü), android-35 ve platform-tools içeren klasör>  bash android/build.sh [çıktı.apk]
set -euo pipefail
A=$(cd "$(dirname "$0")" && pwd); U=$(dirname "$A"); BT=${BT:-$SDK/android-15}; JAR=${JAR:-$SDK/android-35/android.jar}
OUT=${1:-$U/../dist/sonsuz-ufuk-1.0.apk}; KEY=${KEY:-$A/ufuk.keystore}; W=$(mktemp -d); trap 'rm -rf "$W"' EXIT
mkdir -p "$W/assets/www" "$W/cls" "$W/gen"
cp -r "$U"/{index.html,css,js,lib} "$W/assets/www/"; cp -r "$A/font" "$W/assets/www/"
# Çevrimdışı yazı tipi: Google bağlantısı yerine gömülü dosya
sed -i "/fonts.gstatic.com/d; s#https://fonts.googleapis.com/css2[^']*#font/font.css#" "$W/assets/www/js/ui/dom.js"
grep -q "font/font.css" "$W/assets/www/js/ui/dom.js"; ! grep -rq "fonts.googleapis" "$W/assets/www"
"$BT/aapt2" compile --dir "$A/res" -o "$W/res.zip"
"$BT/aapt2" link -o "$W/a.apk" -I "$JAR" --manifest "$A/AndroidManifest.xml" -A "$W/assets" --java "$W/gen" "$W/res.zip"
javac -nowarn --release 11 -encoding UTF-8 -cp "$JAR" -d "$W/cls" $(find "$A/java" "$W/gen" -name '*.java')
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$JAR" --output "$W" $(find "$W/cls" -name '*.class')
(cd "$W" && zip -q a.apk classes.dex)
"$BT/zipalign" -f -p 4 "$W/a.apk" "$W/b.apk"
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass sonsuzufuk -alias ufuk -keyalg RSA -keysize 3072 -validity 12000 -dname "CN=Sonsuz Ufuk"
mkdir -p "$(dirname "$OUT")"; java -jar "$BT/lib/apksigner.jar" sign --ks "$KEY" --ks-pass pass:sonsuzufuk --out "$OUT" "$W/b.apk"; rm -f "$OUT.idsig"
java -jar "$BT/lib/apksigner.jar" verify "$OUT" && ls -l "$OUT"
