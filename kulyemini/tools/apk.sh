#!/bin/sh
# Gradle olmadan APK: yalnızca Android SDK (build-tools 35, platform 35) ve JDK 17+ gerekir.
# İmza: android/imza.properties (dosya, sifre, takma). Kullanım: sh tools/apk.sh
set -e
cd "$(dirname "$0")/.."; SDK=${ANDROID_HOME:-/opt/android}; BT=$SDK/build-tools/35.0.0; PJ=$SDK/platforms/android-35/android.jar
M=android/app/src/main; O=android/build/el; rm -rf "$O"; mkdir -p "$O/sinif" "$O/gen" "$O/dex" "$O/assets" dist
sh tools/build.sh; cp -r www "$O/assets/www"
$BT/aapt2 compile --dir $M/res -o "$O/res.zip"
sed 's/<manifest /<manifest package="com.marzon.kulyemini" /' $M/AndroidManifest.xml > "$O/AndroidManifest.xml"
$BT/aapt2 link -o "$O/ham.apk" -I "$PJ" --manifest "$O/AndroidManifest.xml" -A "$O/assets" --java "$O/gen" --min-sdk-version 24 --target-sdk-version 35 --version-code 1 --version-name 1.0 -0 ogg -0 glb -0 woff2 -0 png "$O/res.zip"
javac -nowarn --release 17 -cp "$PJ" -d "$O/sinif" $(find $M/java "$O/gen" -name '*.java')
$BT/d8 --release --min-api 24 --lib "$PJ" --output "$O/dex" $(find "$O/sinif" -name '*.class')
(cd "$O/dex" && zip -q ../ham.apk classes.dex)
$BT/zipalign -f -P 16 4 "$O/ham.apk" "$O/hizali.apk"
P=android/imza.properties; g() { sed -n "s/^$1=//p" $P; }
SIFRE=$(g sifre) $BT/apksigner sign --ks "$(g dosya)" --ks-key-alias "$(g takma)" --ks-pass env:SIFRE --out dist/KullerinYemini.apk "$O/hizali.apk"; rm -f dist/*.idsig
ls -la dist
