#!/usr/bin/env bash
# Builds the Bedrock add-on from the Java mod: models -> game data -> packs -> script -> Beyblade.mcaddon
# usage: ./build.sh [--sim]   (--sim also runs the script in the stand-in world)
set -euo pipefail
cd "$(dirname "$0")"
VERSION=$(python3 -c "import tools.build_packs as b; print('.'.join(map(str, b.VERSION)))" 2>/dev/null || echo 1.0.0)
python3 tools/build_packs.py
python3 tools/gen_ts_data.py
npx tsc -p . --noEmit
npx esbuild src/main.ts --bundle --format=esm --target=es2020 --external:@minecraft/server --external:@minecraft/server-ui \
    --outfile=out/BP/scripts/main.js --log-level=warning
if [[ "${1:-}" == "--sim" ]]; then
    npx esbuild src/main.ts --bundle --format=esm --target=es2020 --external:@minecraft/server --external:@minecraft/server-ui \
        --outfile=out/sim/main.mjs --log-level=warning
    sed -i "s#\"@minecraft/server\"#\"$PWD/tools/sim/mc-server.mjs\"#; s#\"@minecraft/server-ui\"#\"$PWD/tools/sim/mc-server-ui.mjs\"#" out/sim/main.mjs
    node tools/sim/run.mjs "$PWD/out/sim/main.mjs" "$PWD/out"
fi
rm -f out/*.mcpack out/*.mcaddon
(cd out/BP && zip -qr ../Beyblade_BP.mcpack .)
(cd out/RP && zip -qr ../Beyblade_RP.mcpack .)
(cd out && zip -q "Beyblade_Bedrock_v${VERSION}.mcaddon" Beyblade_BP.mcpack Beyblade_RP.mcpack)
ls -la out/*.mcaddon
