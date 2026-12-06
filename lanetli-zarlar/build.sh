#!/bin/bash
# builds the Cursed Dice add-on: the packs, the script, and dist/CursedDice.mcaddon
set -e
cd "$(dirname "$0")"
[ -d node_modules ] || npm install --silent
[ -f tools/sounds/crit.ogg ] || python3 tools/gen_sounds.py
npx tsc -p . --noEmit
python3 tools/build_packs.py
npx esbuild src/main.ts --bundle --format=esm --target=es2020 --external:@minecraft/server --external:@minecraft/server-ui --outfile=out/BP/scripts/main.js --log-level=warning
mkdir -p dist out/pack && rm -rf out/pack/*
cp -r out/BP out/pack/CursedDice_BP && cp -r out/RP out/pack/CursedDice_RP
rm -f dist/CursedDice.mcaddon dist/CursedDice_BP.mcpack dist/CursedDice_RP.mcpack
(cd out/pack && zip -qrD ../../dist/CursedDice.mcaddon CursedDice_BP CursedDice_RP)
# the two packs on their own too, for a phone that will not take the .mcaddon
(cd out/pack/CursedDice_BP && zip -qrD ../../../dist/CursedDice_BP.mcpack .)
(cd out/pack/CursedDice_RP && zip -qrD ../../../dist/CursedDice_RP.mcpack .)
echo "built $(du -h dist/CursedDice.mcaddon | cut -f1) dist/CursedDice.mcaddon"
