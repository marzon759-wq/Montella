# Wendigo 3.0.0 – The Perfect Predator

**Minecraft 1.21.1 · Forge 52.1+ · Java 21 · GeckoLib 4.7.4 or newer (4.x) required · Simple Voice Chat optional**

It is still the same Wendigo: the deer skull, the antlers, the silhouette at the tree line. What changed is everything behind the eyes.

## It learns you
- New hunter mind: utility scoring, behaviour trees and plans made of several steps that can span more than one night.
- Keeps a profile for every player: where you live, which door you use, when you sleep, mine and come home, which paths you take, which sounds you react to, how you fight, which traps you walk into.
- What worked on you gets refined. What failed gets used less. It does not repeat the last tactic while it has another option.
- Notices traps and hazards on its way and goes around them.
- The profile is saved with the world and survives restarts.
- It is **not** all-knowing. It works from what it has seen, heard or smelled, and it can be fooled.

## 43 tactics, eight stages of dread
- Calm, suspicion, watched, followed, manipulation, ambush, attack, silence. It may study you for days, and it may leave without attacking.
- Standing between trees, half a face behind a trunk, antlers only, watching through windows, tapping on the glass, breathing at the door, walking on the roof, steps behind you, claw marks, remains near your home.
- Faked wounds, faked retreats and playing dead. Diversions, cut-offs, flanking, mine-exit and homecoming ambushes, drops from trees, splitting groups.

## It uses your house
- Upright door entry: it stops, looks at the lintel, puts its right hand on it, bends knees and spine, tilts the antlers in and steps through on two feet. Under a low ceiling it stays stooped.
- Opens, scratches and breaks doors, breaks glass, snuffs torches and candles, opens chests.
- Climbs walls, trees and roof edges hand over hand, pulls itself up, and climbs back down.
- Block changes respect `mobGriefing` and the config.

## New attacks
- Claws, bite, sweep, overhead, gore, uppercut, rake combo, hook and drag, pounce, pin, two-hand grab, lift, throw, slam, finishers, feeding, carrying the body into the forest.
- Every attack has a wind-up, a contact and a recovery. Damage lands on the contact frame, so you can dodge. Nothing hits through walls.
- You can struggle free, block, flee, hide and wound it. A badly hurt Wendigo limps.

## Model, textures, animation
- Rebuilt on the old model: separate jaws, wet tongue, saliva strands, moving eyes, breathing ribs, shoulder blades, jointed fingers, hooves, layered fur.
- New 2048×2048 textures, with an optional 4096×4096 set (`texture4k`).
- 158 animations, 91 of them new, all used in game.
- Foot and hand contact with the ground, stairs, walls and door frames, weight and momentum, follow-through on antlers, ears, jaw, tongue and saliva.

## Voice
- More lines in all 32 languages, each player hears their own game language.
- New, more natural Turkish and English voices. Some lines start human and do not end that way.
- Voices and steps are muffled by walls and echo in rooms, caves and forests (switches itself off if Sound Physics is installed).
- Copying real voices through Simple Voice Chat stays **off** until the server turns it on.

## Animal decoys
- A decoy now walks and grazes, and something is slightly wrong with it: a stare, a freeze, a turn that is too slow.
- Different endings. If you see through it, the Wendigo changes its plan.

## Atmosphere
- Hoof and hand prints, breath in the cold, moving leaves, distant twigs, a heartbeat, light fog, restrained camera shake.
- The signs are not constant and not always honest, so silence is no guarantee.

## Settings
- New options in `config/wendigo.properties`, also through `/wendigo settings` and `/wendigo set <option> <value>`: `learning`, `dreadPhases`, `grabs`, `finishers`, `playDead`, `breakGlass`, `openChests`, `clawMarks`, `baitAnimals`, `gameSounds`, `texture4k`, `footIk`, `handIk`, `smoothing`, `footprints`, `coldBreath`, `ambience`, `fog`, `cameraShake`, `soundOcclusion`.

## Updating from 2.x
- Replace the old jar. Back up your world first, as with any update.
- Sound credits and licences are in `CREDITS-SOUNDS.txt` inside the jar.
