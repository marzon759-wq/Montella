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
cp -r out/BP out/pack/LanetliZarlar_BP && cp -r out/RP out/pack/LanetliZarlar_RP
rm -f dist/LanetliZarlar.mcaddon dist/LanetliZarlar_BP.mcpack dist/LanetliZarlar_RP.mcpack
(cd out/pack && zip -qrD ../../dist/LanetliZarlar.mcaddon LanetliZarlar_BP LanetliZarlar_RP)
# the two packs on their own too, for a phone that will not take the .mcaddon
(cd out/pack/LanetliZarlar_BP && zip -qrD ../../../dist/LanetliZarlar_BP.mcpack .)
(cd out/pack/LanetliZarlar_RP && zip -qrD ../../../dist/LanetliZarlar_RP.mcpack .)
echo "built $(du -h dist/LanetliZarlar.mcaddon | cut -f1) dist/LanetliZarlar.mcaddon"
