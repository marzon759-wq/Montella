# Shadow Pet

*Your shadow peels itself off the ground and becomes a living companion.*

A Forge mod for **Minecraft 1.20.1** (Forge 47.x) and **Minecraft 1.21.1** (Forge 52.x).
Every player gets exactly one shadow. It walks with you in its own way, has a personality, grows through
three stages and helps you, but never fights for you, never dies, and never creates items.

---

## Install

| Minecraft | Forge         | Java | Jar                                   |
|-----------|---------------|------|---------------------------------------|
| 1.20.1    | 47.x         | 17   | `dist/shadowpet-1.20.1-forge-1.0.0.jar` |
| 1.21.1    | 52.x         | 21   | `dist/shadowpet-1.21.1-forge-1.0.0.jar` |

1. Install the matching Forge version.
2. Put the jar into `.minecraft/mods/`. On a server, put it into the server's `mods/` folder.
   Players need it too, because the mod adds an entity, a renderer and a menu.
3. Start the game. Your shadow stands up a couple of seconds after you join a world.

No other mods are needed.

## Build from source

You need JDK 17 for 1.20.1 and JDK 21 for 1.21.1, plus Gradle 8.x (8.8 or newer, the repository does not ship a wrapper).

```bash
cd shadowpet/forge-1.20.1 && gradle build     # -> build/libs/shadowpet-1.20.1-forge-1.0.0.jar
cd shadowpet/forge-1.21.1 && gradle build     # -> build/libs/shadowpet-1.21.1-forge-1.0.0.jar
# or both at once, jars copied to shadowpet/dist/
bash shadowpet/tools/build_all.sh
```

`forge-1.20.1/gradle.properties` lists the JDK paths used here
(`org.gradle.java.installations.paths`). Change them if your JDKs live elsewhere, or remove the line and let Gradle
find them. `gradle runClient` / `gradle runServer` start a development game.

### Source layout

```
shadowpet/
  common/src/main/java/...      all game code, shared by both versions
  common/src/main/resources/    mods.toml, textures, sounds.json, en_us / tr_tr language files
  forge-1.20.1/                 Gradle project + compat package (APIs that changed between versions)
  forge-1.21.1/                 Gradle project + compat package
  tools/                        texture and language generators, build_all.sh
```

| Package    | What it holds |
|------------|---------------|
| `entity`   | `ShadowEntity` (the body, synced animation state) and `ShadowBrain` (all behaviour, server only) |
| `game`     | `ShadowData` (save data on the player), `ShadowManager` (one shadow per player), `Abilities`, commands, events |
| `client`   | model, renderer, glow/aura/rune layer, menu screen, client status |
| `net`      | one small packet type, used both ways |
| `compat`   | the few classes that differ between 1.20.1 and 1.21.1 (in each `forge-*` project) |
| `dev`      | the automatic in-game test, which does nothing unless started with `-Dshadowpet.autotest` |

---

## Playing

* **Right-click your shadow**, or press **G**, to open its menu. You can change the key under Controls → Shadow Pet.
* `/shadowpet` shows its state. `/shadowpet follow|stay|protect|scout|mark|vanish|appear` gives orders by command.
* `/shadowpet toggle` puts your own shadow to rest, or wakes it. Its progress is kept.

### Behaviour

* **Follows you naturally.** It keeps its distance (config) and stays on the side away from the sun, like a real
  shadow. In the dark it walks a little ahead. It catches up, and if it falls far behind or gets stuck, it
  dissolves and reforms beside you.
* **Idle life.** It sits, stretches, looks around, waves, crouches, lies flat on the ground, sinks into the floor and
  rises again, walks in circles, patrols, mirrors you and copies your head turns. What it picks depends on its
  personality, its stage, the light and your orders.
* **Looks at mobs**, and investigates dropped items and pokes at them.
* **Points at items:** see Item Finder below.
* **Hides behind blocks** now and then: it ducks behind a nearby wall and peeks out.
* **Reacts to danger:**
  * it flinches when you get hurt
  * it turns toward hostiles that approach
  * it cowers from a Warden
  * it is wary of a hissing Creeper
* **Strange mobs:**
  * it stares back at an Enderman, then shivers
  * it points at Phantoms
  * it waves at an Allay
  * it shivers near Witches, Evokers and Vexes
* **Weather:** in a thunderstorm it keeps watching the sky, and it flinches when lightning strikes nearby.
* **Stillness:** if you stand still for a while, it turns and looks at you.
* **Being looked at:** if you look straight at it for a while, it bows, salutes, waves or tilts its head, depending on
  its personality.
* **Sleeping:** while you sleep it sits or lies beside the bed.
* **Mysterious movements:** it turns its head too far, splits into after-images, levitates (Ancient only) and sinks into the ground.

### Personalities

Rolled once, when the shadow first appears, and kept.

| Personality | Character |
|-------------|-----------|
| **Curious**    | Pokes at dropped things, stares at every creature, tilts its head at Creepers. Eyes: pale cyan. |
| **Protective** | Stands between you and danger, keeps watch, guards you when you are hurt. Eyes: amber. |
| **Playful**    | Waves, hops, runs circles round you, hides and peeks out, giggles. Eyes: green. |
| **Mysterious** | Copies you, turns its head too far, sinks away, splits into after-images. Eyes: violet. |

### Interactions

* **Sneak:** it crouches with you and looks where you look. When you stand up again (after sneaking for at least
  about a second) it answers with a gesture that fits its personality: a salute, hop, head tilt or bow.
* **Menu** (right-click or G):
  * Follow, Stay, Protect, Scout, Mark, Vanish/Reappear
  * stage, experience bar, personality, current orders and every ability's cooldown
* **Damage reaction:** when you are hurt it flinches. A Protective shadow, or any shadow in Protect mode, comes
  closer and guards you.
* **Vanish / Reappear:** it sinks into your own shadow and travels unseen until you call it back.

### Orders

| Order        | Effect |
|--------------|--------|
| **Follow**   | The default: it walks with you. |
| **Stay**     | It waits at that spot, even across dimensions, until you call it. It is kept in its own dimension and reforms there when the area is loaded. |
| **Protect**  | It stays close and watches. Awakened shadows grip mobs that attack you. |

### Evolution

The shadow gains experience by spending time with you, more of it in the dark. It also gains experience from what it
does: scouting, finding items, warning you, rescuing you, and from hostile mobs you kill near it (capped per minute,
so mob farms do not evolve it).

| Stage | Needs (default) | Look | Unlocks |
|-------|-----------------|------|---------|
| **1. Basic Shadow**    | –        | dark silhouette, faint glowing eyes | following, gestures, reactions |
| **2. Awakened Shadow** | 250 XP   | brighter eyes, glowing markings, swirling aura | Shadow Scout, Item Finder, Warning System with direction, Shadow Mark, Shadow Grip |
| **3. Ancient Shadow**  | 1000 XP  | gold eyes, runes, floating shards | Emergency Rescue; Scout reaches 50% further; Marks last twice as long; Grip also gives Weakness |

Evolving plays an animation: the shadow rises, spins and bursts with particles, with a title message and a sound.

### Abilities

All cooldowns can be configured. With `difficultyScaling` on they are ×0.5 on Peaceful, ×0.75 on Easy, ×1 on Normal and ×1.4 on Hard.

| Ability | Stage | Cooldown | What it does |
|---------|-------|----------|--------------|
| **Shadow Scout**     | 2 | 60 s  | It runs ahead in the direction you look (16 blocks, 24 when Ancient). It looks around and comes back with a report in chat: hostiles, animals, spawners, chests, ores, lava, and whether it is dark there. It automatically marks the most interesting find. |
| **Item Finder**      | 2 | –     | Valuable items on the ground within 16 blocks: enchanted or rare items, diamonds, emeralds, gold, netherite, pearls, golden apples and so on, plus any items you add in the config. It points at them, makes them sparkle and tells you the item and distance. It never picks up or touches items. |
| **Warning System**   | 1 / 2 | – | It turns toward hostiles approaching you. From Awakened on, a hostile behind you or a Creeper about to explode is also shown in the action bar with its direction (an arrow) and distance. |
| **Light Detection**  | 1 | –     | The shadow senses light: it is bold in the dark and thin in sunlight (shown in the menu), it walks ahead of you in the dark, and it gains more experience there. Scout reports say whether the scouted place is dark. |
| **Shadow Mark**      | 2 | 20 s  | It marks the block you look at (up to 48 blocks) with a column of particles only you can see. It lasts 60 s (120 s when Ancient) and survives relogging. |
| **Shadow Grip**      | 2, Protect mode | 12 s | A mob that hurts you is gripped by shadow: Slowness II for 3 s, plus Weakness when Ancient. It never deals damage. |
| **Emergency Rescue** | 3 | 600 s | When you are about to die (low health while attacked, burning or drowning, in lava, or falling into the void), it pulls you to safety. It moves you to the last safe ground or away from the attacker, puts out fire, and makes mobs lose track of you. |

### Rules it keeps

* **It cannot die.** It takes no damage, can't be pushed or hit by projectiles, and isn't affected by potions. If it
  is removed anyway (`/kill`, an unloaded chunk, a portal), it reforms beside you a moment later.
* **It never duplicates or creates items.** It never picks items up, holds or drops anything, and has no inventory.
* **It never attacks.** Grip only slows, and the Warning System only warns.
* **One shadow per player.** Only the server creates shadows. They are never saved into the world, and a shadow
  whose owner left removes itself.
* **Nobody controls someone else's shadow.** Every order checks that the sender owns the shadow, and
  right-clicking another player's shadow does nothing.
* **Server-authoritative.** All behaviour, cooldowns, experience and abilities run on the server. The client only draws.
* **Survival-safe.** It never breaks or places blocks.
* A name tag works on your own shadow, and the name is remembered.

### Admin commands (permission level 2)

```
/shadowpet admin <player> stage <1-3>
/shadowpet admin <player> xp <amount>
/shadowpet admin <player> personality <curious|protective|playful|mysterious>
/shadowpet admin <player> cooldowns        # clear all cooldowns
/shadowpet admin <player> reset            # forget everything, a new shadow rises
```

---

## Configuration

`config/shadowpet-common.toml` holds the gameplay settings. On a server, the server's copy decides.

| Key | Default | |
|-----|---------|---|
| `general.enabled` | true | Shadows for everyone. Turn off to remove all shadows; progress is kept. |
| `general.followDistance` | 3.0 | Preferred distance from its owner. |
| `general.teleportDistance` | 24 | Beyond this, it reforms beside you. |
| `general.liveliness` | 1.0 | How often it does things on its own (0.25 calm – 2 restless). |
| `general.ambientSounds` | true | Quiet whispers now and then. |
| `abilities.warningMessages` | true | Action-bar warnings. |
| `abilities.warningRange` | 14 | |
| `abilities.scoutCooldown` / `scoutRange` | 60 / 16 | |
| `abilities.itemFinderRange` | 16 | |
| `abilities.markCooldown` / `markDuration` | 20 / 60 | |
| `abilities.shadowGrip` / `shadowGripCooldown` | true / 12 | |
| `abilities.emergencyRescue` / `emergencyRescueCooldown` / `emergencyRescueHealth` | true / 600 / 0.3 | |
| `abilities.difficultyScaling` | true | Cooldowns follow the world difficulty. |
| `abilities.extraValuableItems` | [] | Extra item ids for the Item Finder. |
| `evolution.xpMultiplier` | 1.0 | |
| `evolution.awakenedXp` / `ancientXp` | 250 / 1000 | |

`config/shadowpet-client.toml` holds settings for each player's own computer.

| Key | Default | |
|-----|---------|---|
| `visuals.particles` | ALL | ALL, REDUCED or NONE |
| `visuals.opacity` | 0.9 | How solid the shadow looks (visibility) |
| `visuals.eyeGlow` | 1.0 | Brightness of eyes and markings (0 = off) |
| `visuals.aura` | true | Aura of Awakened and Ancient shadows |
| `visuals.fadeWhenClose` | true | Fade your own shadow when it is right in front of the camera |

---

## Performance

* The brain runs every tick only for the one shadow each player has. Expensive checks are spread out: light every
  20 ticks, threats every 10, strange mobs and item finding every 60.
* Scouting scans blocks in slices (140 blocks per tick) rather than all at once.
* Particles are spawned on the client, either from its own ambient effects or from compact entity events, and they
  obey the particle setting. The server sends no particle packets for the shadow's ambient effects.
* There are no block entities, no world saving of the shadow, and one small packet type.

---

## Tested

TEST_RESULTS_PLACEHOLDER

## Known limitations

LIMITATIONS_PLACEHOLDER
