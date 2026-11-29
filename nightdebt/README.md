# Night Debt (Gece Borcu)

A story-driven horror survival mod for 1 to 4 players, Forge 1.20.1 and 1.21.1 (GeckoLib). The story happens in the Hollow (nightdebt:hollow), a world like the overworld with none of its hostile mobs; the story state is kept with the world (WorldStore) and shared by everyone. Every night you sleep through is kept in
the Night Vault under the world. Five acts, three endings. See `release/curseforge_description.md` for the full page.

## Layout
- `common/`: shared code and resources; `forge-1.20.1/`, `forge-1.21.1/`: per-version glue (`compat/`) and builds.
- `tools/`: everything generated:
  - `gen_creatures.py` and `gen_creature_anims.py`: models and animations;
  - `story_text.py`: the EN/TR language files and `Lines.java`;
  - `gen_assets.py`: textures, models and data;
  - `gen_sounds.py` and `gen_music.py`: audio.

## Build
```
cd forge-1.20.1 && gradle build      # Java 17
cd forge-1.21.1 && gradle build      # Java 21
```

## Test
`NIGHTDEBT_AUTOTEST=story NIGHTDEBT_ENDING=dawn|keeper|sleep gradle runClient` plays the whole story by itself and
takes screenshots. Other modes: `menu`, `creatures`, `mut` (the players' change and the Sleepwalker), `mp` (joins a server on 127.0.0.1). Commands: `/nightdebt stage <camps|seal|pillar|night|return|door|vault>`, `/nightdebt down`,
`/nightdebt debt <n>`, `/nightdebt wake <n>`, `/nightdebt crack`, `/nightdebt house`.
