# Mevsim Ağacı — module contract

Mobile, portrait, one-thumb Three.js (r170, vendored) game. All player-facing text is Turkish.
A little squirrel, **Fındık**, bounces automatically up an endless giant tree. Dragging a thumb
left/right moves Fındık around the trunk (the camera orbits along). Every 70 units the season
changes, and so do the rules: spring is gentle, summer has sticky resin and bees, autumn leaves
crumble, winter is icy, the stars have blinking platforms. Fall = game over. Goal: height + seeds.

Look: bright, chunky, toy-like low-poly; soft rounded shapes, flat/Lambert colours, coloured rim and fog.
Performance budget (mid-range phone, 60 fps): under 120 draw calls and 150k triangles in total.
So: share geometries/materials, use InstancedMesh or merged vertex-coloured geometry, no per-frame allocation,
no post-processing, no realtime shadow maps, no MeshPhysicalMaterial. No external assets: all is code
(canvas textures allowed). Plain ES modules, no build, no minify, short comments. `import * as THREE from 'three'` (import map).
`three/addons` is NOT available.

## Coordinates
Tree axis = Y. Playable things sit on a cylinder of radius ORBIT_R at angle `theta`: x=sin(theta)*R, z=cos(theta)*R (`polar`).
The world is static; player.theta changes and the camera follows. Growing theta = right on screen.
Compare angles only with wrapAngle(a-b). An object facing outward (toward the camera) has rotation.y = theta.
Widths are arc length in units: angular half width = (w/2)/ORBIT_R.

## Shared data (plain objects)
Platform: { id, type, theta, y, w, t0?, moveAmp?, moveSpeed?, theta0?, broken:false, visible:true, landedAt:-1 }
  y = top surface. types:
  'dal' branch · 'mantar' mushroom, BOOST_V · 'yaprak' leaf, breaks on the first landing (that landing still bounces) ·
  'buz' ice, keeps sideways momentum · 'hareketli' moves: theta = theta0 + sin(time*moveSpeed+t0)*moveAmp ·
  'recine' resin, RESIN_V · 'yildiz' solid 2.2 s, gone 1.0 s, cycle offset t0 (visible=false = not solid)
Item: { id, type, theta, y, taken:false }  types 'tohum' (seed, y = centre), 'ucus' (dandelion), 'kalkan' (acorn shield), 'miknatis' (magnet flower)
Enemy: { id, type, theta, y, theta0, range, speed, t0, dead:false }  types 'ari' bee (patrols sideways theta0±range),
  'baykus' owl (patrols slower, bobs vertically), 'diken' spiky caterpillar (stationary, stomp hurts: must be avoided or shield)

Player state (created by player.js):
{ theta, y (feet), vy, vtheta (rad/s), alive, falling, maxY, flyT, magnetT, shield:bool, invulnT, facing (-1..1), landT (s since landing), onIce:bool }

## Events (bus from config.createBus)
'land' {platform, x,y,z, kind} · 'break' {platform} · 'collect' {item, combo} · 'power' {type, item} · 'powerEnd' {type}
'stomp' {enemy} · 'hit' {enemy, shielded:bool} · 'shieldBreak' {} · 'death' {reason:'fall'|'enemy'} · 'season' {season, number}
'record' {height} · 'start' {} · 'ui' {name:'click'}
main.js emits start/season/record/death. player.js emits land/break/powerEnd. entities.js emits collect/power/stomp/hit/shieldBreak.

## Modules and the exact exports
1. level.js (pure) `createLevel(seed)` -> { platforms:[], items:[], enemies:[], generate(untilY), prune(belowY) }
   Appends in ascending y; ids unique. First platform: 'dal', theta 0, y 0, w 3. Always beatable from the previous main-path platform.
2. player.js (pure) `createPlayer()`-> state; `updatePlayer(p, inputDTheta, platforms, time, dt, bus)`; `updatePlatforms(platforms, time)` (moves/blinks)
   input.js `createInput(element)` -> { consume() -> dTheta wanted this frame, reset(), sensitivity }  (touch/mouse drag, arrow keys/A-D too)
3. platforms.js `createPlatformView(scene)` -> { sync(platforms, playerY, time, dt), onLand(platform), onBreak(platform), reset() }
4. tree.js `createTree(scene)` -> { update(cameraY, time, dt), reset() } trunk, bark, vines, foliage; endless; season coloured
5. squirrel.js `createSquirrel()` -> { group, update(playerState, time, dt), onLand(kind), onDeath(), reset(), setSkin(id) } and `SKINS` [{id,name,cost,colors}]
   group origin = feet; main.js sets group.position and group.rotation.y = theta.
6. sky.js `createSky(scene, camera)` -> { update(cameraY, playerTheta, time, dt), reset() } background, fog, lights, clouds, weather
7. entities.js `createEntities(scene, bus)` -> { update(level, player, time, dt), reset() } visuals, movement, magnet AND collisions of items/enemies
8. audio.js `createAudio(bus)` -> { unlock(), setMusic(bool), setSfx(bool), setSeason(number), setPaused(bool) } WebAudio synth only
9. ui.js + index.html + style.css `createUI(bus)` -> { showMenu(save), showHud(), update({height, seeds, combo, player, season}), showSeason(season), showPause(), showGameOver({height, best, seeds, isRecord, totalSeeds, reason}), showToast(text), on(name, fn) }
   ui.on names: 'play' 'pause' 'resume' 'restart' 'home' 'revive'(unused) 'music'(bool) 'sfx'(bool) 'skin'(id) 'buy'(id)
   save (owned by main.js): { best, seeds, skins:[ids], skin:id, music:bool, sfx:bool, played }
10. fx.js `createFx(scene, camera, bus)` -> { update(playerState, playerPos, time, dt), shake(amount), reset() } particles, landing puffs, seed sparkle, trails, rings
    camera.js `createCameraRig(camera)` -> { update(playerState, time, dt), snap(playerState), menu(time), y } (y = followed height, never goes down during a run)

main.js (integrator) wires everything. `time` is game time in seconds (stops when paused), dt is at most 1/30.
