#!/bin/bash
# builds the Bedrock add-on: the lines, the structures (from the Java world's export), the packs, the script, the .mcaddon
set -e
cd "$(dirname "$0")"
EXPORT=${1:-../forge-1.20.1/run/export}
python3 tools/gen_lines.py
python3 tools/build_structures.py "$EXPORT"
python3 tools/build_packs.py
npx tsc -p . --noEmit
mkdir -p out/BP/scripts
npx esbuild src/main.ts --bundle --format=esm --target=es2020 --external:@minecraft/server --external:@minecraft/server-ui --outfile=out/BP/scripts/main.js --log-level=warning
cd out
rm -f ../BloodSea2_Bedrock.mcaddon
mkdir -p pack && rm -rf pack/*
cp -r BP "pack/Blood Sea II BP" && cp -r RP "pack/Blood Sea II RP"
(cd pack && zip -qr ../../BloodSea2_Bedrock.mcaddon "Blood Sea II BP" "Blood Sea II RP")
cd .. && python3 tools/build_world.py && cd out
echo "built $(du -h ../BloodSea2_Bedrock.mcaddon | cut -f1) BloodSea2_Bedrock.mcaddon"
