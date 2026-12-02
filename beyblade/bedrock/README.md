# Beyblade Metal Fight - Bedrock add-on

The Bedrock (MCPE) port of the Java mod, built from the Java sources:

- `tools/build_packs.py` converts the models (`tools/gen_models.py`: Java meshes -> Bedrock cube geometry), the
  GeckoLib animations, textures, sounds, recipes and texts into `out/BP` and `out/RP`.
- `tools/gen_ts_data.py` reads the beys, parts and move timings from the Java code into `src/data.gen.ts`.
- `src/` is the Script API (`@minecraft/server` 1.11.0) game: battle physics, special moves, world impact, menus.
- `tools/sim/` runs the script headless in a stand-in world (`./build.sh --sim`).
- `tools/preview/` renders the Bedrock models with three.js (`python3 tools/preview/lineup.py <dir>`).

Build: `npm install && ./build.sh --sim` -> `out/Beyblade_Bedrock_v1.0.1.mcaddon`. MCPEDL page text: `MCPEDL.md`.
