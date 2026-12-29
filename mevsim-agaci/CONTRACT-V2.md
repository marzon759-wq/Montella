# Mevsim Ağacı v2 — additions to CONTRACT.md (this file wins where they differ)

The user's verdict on v1: "mechanics, graphics, gameplay, variety and MODELLING are far too simple". v2 must be a
clear leap in all of them. v1 exports stay; what follows is added.

## Look
No more faceted low-poly. Smooth, rounded, detailed, richly painted models like a polished 3D mobile platformer:
smooth normals, gradients, painted creases (AO), secondary details, layered silhouettes, textures drawn on canvas where useful.
Use js/kit.js (toyMaterial, paint, merge, lump, lathe, taperTube, ball, noise). Lit objects use toyMaterial (or patch the same rim into their own).
Set castShadow/receiveShadow on meshes: one directional shadow map exists on high quality. If you deform in the vertex
shader, supply a customDepthMaterial or don't cast. Renderer: ACES tone mapping, sRGB, optional bloom (threshold about 1: things meant
to glow use emissive / colours > 1). Custom ShaderMaterials must end with `#include <tonemapping_fragment>` and
`#include <colorspace_fragment>` so they work both directly and through a render target.
Budget at the highest quality: 160 draw calls and 320k triangles in total (tree 90k, platforms 60k, sky 45k, entities+gadgets 60k, squirrel 25k, boss 30k).

## Controls (one thumb)
drag = move · TAP = air jump / leave a vine / fire the barrel · quick FLICK DOWN = slam.
input.consume() unchanged; plus input.takeAction() -> null | 'tap' | 'slam' (keys: Space/Up = tap, Down/S = slam).
A tap is under 220 ms with under 12 px travel; a drag must never fire one by accident.

## Player (player.js) `updatePlayer(p, drive, platforms, time, dt, bus, level, action)` ; `createPlayer(mods)`
mods = {hp, airV, magnetDur, flyDur, feverDur, shield} (all optional; stored on p.mods; defaults from config).
New fields: mode 'air'|'fici'|'sarmasik'|'kovuk', gadget (object or null), modeT (s in mode), airJumps (left, refilled to 1 on landing/stomp/gadget exit),
  slam:bool, hp, maxHp, slowT, fever 0..1, feverT, combo, comboT.
While feverT>0: unlimited air jumps, invulnerable, seeds count double, magnet on. player.js starts fever when p.fever>=1 (fever=0, feverT=feverDur; emits 'fever' {on:true}/{on:false}).
`rescue(p, y)` exported: after a fall that costs a heart: puts p at height y, vy 20, invulnT 2.5, mode 'air' ('rescue' event is main's).
`hurt(p, bus, enemy)` exported, used by entities.js and boss.js for ALL damage: ignores when invulnT/feverT/flyT>0 or mode 'kovuk'/'fici'; shield first ('hit' {shielded:true} + 'shieldBreak');
  else hp-=1, invulnT=1.8, vy=max(vy,10), slam=false, emits 'hit' {enemy, shielded:false, hp}. main ends the run at hp 0.
Events: 'airjump' {} · 'slamStart' {} · 'slamLand' {platform,x,y,z} · 'fever' · 'mode' {mode, gadget, from} (on every mode change) · 'barrelFire' {gadget, angle}

## Platforms: new types (besides v1)
'catlak' cracked log: normal bounce; a SLAM smashes it (broken, 'break' {platform, slam:true}, player keeps falling with vy -6; usually loot/shortcut below) ·
'yay' spring flower: JUMP_V, but a slam on it launches with 24 · 'bulut' cloud: sinks softly 0.3 s under the feet, then launches with 15 ·
'cark' ferris seat: theta = theta0 + cos(a)*radius/ORBIT_R, y = y0 + sin(a)*radius, a = t0 + time*moveSpeed (fields theta0,y0,radius,moveSpeed,cx group id `wheel`) ·
'halka' full ring floor of a boss arena (w = TAU*ORBIT_R), normal bounce, unbreakable.
`updatePlatforms` moves cark too (landing must cope with vertical motion).

## Gadgets: level.gadgets [] (visuals + pull-in logic in gadgets.js, player motion in player.js)
{ id, type, theta, y, used:false, ... }
'fici' barrel cannon: player within 0.8 enters; it swings, angle = sin(time*speed+t0)*amp (0 = up, + = right); tap fires (auto after 3 s) with speed 24 along angle (vtheta & vy); used once ·
'sarmasik' vine {h}: touching it (|dx|<0.45, inside y..y+h, not slamming, released >0.5 s ago) = climb at CLIMB_V automatically; drag past 0.7 units or tap = leap off (vy 12, sideways the way the drag goes); top end = leap ·
'ruzgar' wind column {h, w}: inside it vy is pushed toward WIND_V ·
'kovuk' tunnel door {exitTheta, exitY}: touching it going in = vanish into the trunk, travel 1.1 s (y and theta eased to the exit), pop out with vy 15.
Entering is detected in player.js. gadgets.js only draws and animates.

## Items: new 'altin' golden acorn (worth 10 seeds, rare, off the beaten path) · 'zaman' hourglass (slowT=DUR.zaman; main runs enemies/platforms at 0.5 speed) ·
'sandik' chest (stands on a platform; y = platform top; opens on a slam landing within 1.6 units, or by a stomp-height touch? NO: slam only; 12 seeds burst out + sometimes a power-up) · 'kalp' heart (+1 hp up to maxHp, else 15 seeds)
Events: 'collect' {item, combo, value} (value = seeds gained, also for altin and chest) · 'chest' {item}
Fever meter: +0.02 per seed, +0.12 per stomp, +0.1 per chest (entities.js / boss.js add to p.fever only when feverT<=0).

## Enemies: new (stompable unless noted; one hp unless noted)
'salyangoz' (bahar) walks on its platform (theta0±range, y=platform top); first stomp = hides and shell slides off along the platform killing others, knocks chests ·
'tukuren' (yaz) spitting pitcher plant on a platform: every 2.6 s a slow visible arc blob · 'orumcek' (sonbahar) hangs on a thread, moves vertically y0±range ·
'penguen' (kis) belly-slides to and fro fast on a platform · 'hayalet' (yildiz) fades in and out (harmless and unstompable when faded), drifts toward the player slowly ·
v1's ari, baykus, diken stay. A slam kills any enemy, diken too, with a shock wave radius 1.8.
Fields as v1, plus platformId when it lives on a platform.

## Boss (boss.js, new) `createBoss(scene, bus)` -> { update(level, player, time, dt), reset(), get active() -> null | {id, name, hp, maxHp, y, theta, arena} }
Each season n has an arena: 'halka' at arenaY(n) + 4-7 ordinary small platforms above it up to +8, made by level.js, which also pushes level.arenas {n, y, boss: BOSSES[n%5], state:'wait'}.
No enemies, wheels or gadgets inside arenaY-3 .. arenaY+ARENA_H+1. While state !== 'done' the barrier at arena.y+ARENA_H reflects the player (boss.js clamps y/vy and draws it).
Player lands on the ring -> state 'fight': intro 1.6 s, then telegraphed attack patterns, 3 hp in the first loop (+1 per loop), weak moments clearly shown; stomp = 1, slam = 2 damage. On win: burst of seeds
(it adds items to level.items), a heart, barrier dissolves, state 'done', a 'ruzgar' gadget (w 5) pushed to level.gadgets from the ring up to the next season's start.
Boss attacks hurt through hurt(). 60-90 s at most: gets tired (longer weak moments) as time passes.
Events: 'bossStart' {id,name,maxHp} · 'bossHit' {hp} · 'bossDown' {id,x,y,z} · 'bossAttack' {kind} · 'barrierHit' {x,y,z}
Camera: rig.setArena(arena|null): during a fight it frames the ring floor to barrier (y eases to arena.y+2.2 or so, still following theta).

## UI
showMenu(save): save now has { best, seeds, skins, skin, music, sfx, played, upgrades:{id:level}, missions:[{id,value}], doneMissions:[], quality:'auto'|'high'|'low' } ; data in meta.js (UPGRADES, MISSIONS, missionById).
update({height, seeds, combo, player, season, boss}) boss = boss.active or null. Hearts, fever meter, power timers, boss bar.
showMission(mission) toast-like card on completion. showBoss({name}) big intro banner. showGameOver also gets {missions, stats}. showHud(first:boolean) first = tutorial hints step by step (sürükle → dokun: havada zıpla → aşağı kaydır: çakıl).
ui.on names added: 'upgrade'(id) 'quality'(value).

## render.js `createRender(renderer, scene, camera)` -> { render(dt), resize(w,h,ratio), setQuality('high'|'mid'|'low') }
high = bloom + shadows, mid = shadows only at 1024, low = neither. main.js owns auto-downgrading.
Other new modules: gadgets.js `createGadgets(scene)` -> { update(level, player, time, dt), reset() }.
