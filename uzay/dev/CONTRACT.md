# Sonsuz Ufuk — module contract

Mobile-first Three.js r180 space simulator (Turkish UI). Plain ES modules, no build step, NO external assets: everything procedural
(no network at runtime, no image/audio files). Read `js/main.js` (orchestra), `js/core/*.js`, `js/core/stubs.js` (shortest example of every
module's interface) and `js/data/bodies.js` (all bodies + parameters) before writing.

## Rules
- Edit ONLY the files you own. Need a change elsewhere? Say so in your final report. No git commands that write. No commits.
- Import `three` as `import * as THREE from 'three'`; GLSL noise from `../core/glsl.js` (`NOISE`, `ENV`), helpers from `../core/util.js`.
  `NOISE` gives hash11/12/13, hash22, hash33, vnoise(vec2|vec3) in 0..1, fbm(p, octaves).
- Factory `createX(ctx, ...)` returns `{group, update(dt,t,...), dispose()}`. dispose frees geometries/materials/textures/render targets and bus listeners (main removes group).
- No allocation in update (reuse vectors). dt may be 0 (paused).
- Renders go to a half-float LINEAR HDR target; the engine does bloom (threshold ≈ .75–1.6 luminance), ACES, vignette, grain.
  So ShaderMaterials output linear HDR colour with NO tone mapping or colour-space chunk; emissive things go 2–20 to glow. Mid-grey sunlit ground ≈ .2–.6.
  THREE.Color from hex is already converted to linear.
- WebGL2 GLSL ES 3 via three's ShaderMaterial (write GLSL1 style varying/texture2D or glsl3; loops with constant bounds). `precision highp float` is three's default. Declare only uniforms you use; must compile on Mali/Adreno/Apple: no `pow` of a negative, no smoothstep(a,b) with a>=b, no normalize(0), no undefined variables, ints vs floats strict. main feeds no depth texture; don't sample the scene.
- Mobile budget at 'medium': whole frame ≤ 16 ms on a mid phone. ctx.quality.detail is 0|1|2 (low/medium/high): scale octaves, instance counts, raymarch steps by it. Total scene ≤ ~150 draw calls and ≤ 250k triangles; use InstancedMesh/Points. Full-screen heavy raymarch: few steps + dither.
- All UI text Turkish, natural and correct. Facts must be true; anything speculative is labelled "sanatçı yorumu".
- The look must be stunning: cinematic, physically motivated light, rich detail near and far, strong silhouettes, subtle colour. Not cartoonish, not noise-soup. Look at your screenshots critically and iterate until it is truly beautiful.

## ctx
`{THREE, renderer, engine, quality, fx, camera, scene, bus, state, store, ui, input, audio, missions, ship, hud, game, BODIES, SYSTEMS}`
(ctx.scene is the active scene at creation time.) `fx`: exposure, bloom, warp, heat, flash, fade, danger 0..1, tint, saturation… (main decays warp/flash/heat).
`state`: mode 'menu'|'space'|'entry'|'surface'|'atmo', system, systemId, body (BODIES entry on surface/atmo), bodies[{id,def,position,radius}], near, nearDist, canLand, target, warping, surface {env,terrain,sky,events,landmarks,explorer,cloud}, time.
`game`: start(systemId), land(), launch(), warp(systemId,nearId?), travel(bodyId) autopilot in-system, trigger(eventName), setQuality(name), pause(bool), toMenu().
`store.get(key,default)/set(key,val)`: localStorage JSON, may silently fail.

## Bus events (ctx.bus.on returns an unsubscribe fn)
space:enter{system,near} · near(bodyEntry) · entry:start{body} · surface:enter{body} · launch{body} · warp:start{system} · menu · resize{w,h}
scan{item} (explorer/ship finished scanning an item) · event:start{name,position?} / event:end{name} (natural events) · lightning{distance,power 0..1} · impact{distance,power} · quake{power}
footstep{surface} · jump · land{speed} · jet{on} · vehicle{mode} · collect{item} · toast{text, kind?} · mission:start{mission} · mission:done{mission} · ui:click · alarm{type} · emergency{} 

## input (js/ui/controls.js)
`move{x,y}` −1..1 (y+ = forward/up), `look{x,y}` radians accumulated this frame (x+ = turn right, y+ = look up), `throttle` 0..1 (persistent lever; settable), `held` Set: 'boost','brake','jump'(jet),'up','down','sprint'; `pressed(a)`/`press(a)` one-frame: 'interact','scan','vehicle','camera','land','launch','map','lamp'; setMode('menu'|'none'|'space'|'atmo'|'walk'|'rover'); update(dt); endFrame().

## Space mode
Units compressed; star at origin; light on a body comes from the star. Camera near .5 far 150000 with an ordinary depth buffer: two surfaces closer than ~1% of distance z-fight, so put clouds INSIDE the planet shader. Backgrounds follow the camera, depthTest off, renderOrder −100.
- planets: `createPlanets(ctx, system)` → {group, bodies:[{id,def,position,radius,object}]} for kinds 'rocky' and 'gas' only.
- cosmos: `createCosmos(ctx, system)` → {group}: background sky + the star / black hole / pulsar at origin (radius def.radius).
- objects: `createObjects(ctx, system)` asteroid belt, comet, station (core team).
- ship: `createShip(ctx)` once → {object, position, velocity, speed, entry 0..1 (main writes: entry plasma), boostAmount 0..1, setMode('space'|'atmo'), place(pos, lookAt), autopilot(bodyEntry|null), autopilotActive, update(dt, world)}; also `export buildShipModel(quality)` → Group (≈12 units long in metres, nose toward −Z, for the landed prop, landing gear down). In space the same model is shown at small scale. Ship drives ctx.camera itself.
  world: space {bodies,target,warping} · cinematic {cinematic:true, look:Vector3, bodies} (main sets position; ship only orients + camera) · atmo {env,floorY,ceilY}.

## Surface mode: 1 unit = 1 m, y up, player starts near (0,h,0); camera near .1 far 12000
- env (js/core/env.js) shared; put `...env.u` (same references!) into your uniforms and use `ENV` GLSL `applyFog(col, worldPos, cameraPosition)`. All surface shaders must apply fog that way. sky module is the writer of uSunDir,uSunColor,uAmbient,uNight,uFogColor(day cycle); events writes uDust,uFlash, env.shake, env.heat, env.wind gusts.
- terrain: `createTerrain(ctx, env, body)` → {group, heightAt(x,z), normalAt(x,z,out), liquidAt(x,z) → liquid level y or null, update(dt,t,playerPos)}. Area around (0,0) radius ~30 m is gentle, dry and safe.
- sky: `createSky(ctx, env, body)` → {group, sun (DirectionalLight w/ shadow at detail≥1), hemi, update(dt,t,camera)}; owns lights and ctx.scene.fog (FogExp2 roughly matching env) for standard materials.
- events: `createEvents(ctx, env, body, terrain)` → {group, active:[names], hazard:null|{type,level 0..1}, trigger(name), update(dt,t,playerPos)}.
- landmarks: `createLandmarks(ctx, env, body, terrain)` → {group, items:[{id,name,info,kind,position,radius,scanned}], update(dt,t,playerPos)}.
- explorer: `createExplorer(ctx, env, body, terrain, landmarks)` → {group, position, velocity, yaw, mode:'walk'|'jet'|'rover', nearItem, scanProgress 0..1, update(dt,t)}; drives ctx.camera.
- cloudworld (gas giants 'clouds', stars 'star'): `createCloudWorld(ctx, env, body)` → {group, active, hazard, items, floorY, ceilY, trigger(name), update(dt,t,shipPos)}; ship flies at 1 unit = 1 m, y between floorY and ceilY (start 600).
- missions: `createMissions(ctx)` → {vitals{suit 0..1, oxygen 0..1, temp °C}, list, current{title,desc,progress 0..1}, codex{bodies:Set-like, items, events}, stats, update(dt,t)}.
- hud: `createHud(ctx)` → {show(mode), update(dt,t), toast(text)}. DOM inside ctx.ui (#ui, pointer-events none; interactive children set auto).

## Testing (software GL, 4 shared cores, other agents work at the same time — be frugal)
`node dev/shot.mjs "auto=surface:mars&only=terrain,sky" $OUT.png --n 60 [--w 390 --h 844] [--eval "JS returning JSON"] [--after 5]`
`auto=space:<system>:<body>` | `auto=surface:<body>` (gas/star bodies too) | `auto=menu`. `only=` loads just those modules, the rest are stubs; include q=low (default in tool), use `&q=high` sometimes. `window.__game` = {ctx, game, state, surf, space, step, draw, advance, THREE}; stub explorer camera: set `__game.surf.explorer.yaw`/`.position`; with `--eval` you may also set env.dayTime. To move the camera freely, set ctx.camera in --eval and use `--after 0`.
Write screenshots to your own subfolder of /tmp/claude-0/s/725509844752/scratchpad/<yourname>/ and view them with Read. Run node --check on your files. Never kill processes you did not start.
Final report: ≤ 15 lines: what is done, known gaps, requests to other modules.
