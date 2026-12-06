#!/bin/bash
# plays the add-on in the stand-in world (tools/sim/mock.mjs): see tools/sim/test.ts for what is checked
set -e
cd "$(dirname "$0")/../.."
npx esbuild tools/sim/test.ts --bundle --format=esm --platform=node --outfile=out/test.mjs \
  --alias:@minecraft/server=./tools/sim/mock.mjs --alias:@minecraft/server-ui=./tools/sim/mock-ui.mjs --log-level=warning
node out/test.mjs
