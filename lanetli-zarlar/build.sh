#!/bin/bash
# builds the Cursed Dice add-on: the packs, the script, and dist/LanetliZarlar.mcaddon
set -e
cd "$(dirname "$0")"
[ -d node_modules ] || npm install --silent
[ -f tools/sounds/crit.ogg ] || python3 tools/gen_sounds.py
npx tsc -p . --noEmit
python3 tools/build_packs.py
npx esbuild src/main.ts --bundle --format=esm --target=es2020 --external:@minecraft/server --external:@minecraft/server-ui --outfile=out/BP/scripts/main.js --log-level=warning
mkdir -p dist out/pack && rm -rf out/pack/*
cp -r out/BP "out/pack/Lanetli Zarlar BP" && cp -r out/RP "out/pack/Lanetli Zarlar RP"
rm -f dist/LanetliZarlar.mcaddon
(cd out/pack && zip -qr ../../dist/LanetliZarlar.mcaddon "Lanetli Zarlar BP" "Lanetli Zarlar RP")
echo "built $(du -h dist/LanetliZarlar.mcaddon | cut -f1) dist/LanetliZarlar.mcaddon"
