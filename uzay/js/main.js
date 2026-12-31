import * as THREE from 'three';
import { createEngine } from './core/engine.js';
import { createEnv } from './core/env.js';
import { BODIES, SYSTEMS } from './data/bodies.js';
import { createBus, clamp, damp, smooth } from './core/util.js';
import { gradeOf } from './core/grade.js';
import * as STUB from './core/stubs.js';

// Orkestra: mod makinesi (menu -> space <-> entry <-> surface/atmo) ve modüllerin bağlanması.
const q = new URLSearchParams(location.search);
const only = q.get('only')?.split(',');           // geliştirme: yalnız bu modülleri yükle
const dev = q.has('dev') || q.has('auto');
const MODULES = { controls: './ui/controls.js', hud: './ui/hud.js', audio: './audio/audio.js', missions: './game/missions.js', ship: './ship/ship.js', planets: './space/planets.js', cosmos: './space/cosmos.js', objects: './space/objects.js', terrain: './surface/terrain.js', sky: './surface/sky.js', events: './surface/events.js', landmarks: './surface/landmarks.js', explorer: './surface/explorer.js', cloudworld: './surface/cloudworld.js' };
const M = {}, bar = document.getElementById('bootbar'), msg = document.getElementById('bootmsg');
let done = 0; const total = Object.keys(MODULES).length;
await Promise.all(Object.entries(MODULES).map(async ([k, path]) => {
  try { if (only && !only.includes(k)) throw 0; M[k] = await import(path); }
  catch (e) { if (e) console.error('modül yüklenemedi:', k, e); M[k] = STUB[k]; }
  bar.value = ++done / total;
}));
// Bir modülün kurucusu patlarsa oyun yedekle sürer
const make = (k, fn, ...a) => { try { return M[k][fn](...a); } catch (e) { console.error('modül kurulamadı:', k, e); return STUB[k][fn](...a); } };

const store = { get(k, d) { try { return JSON.parse(localStorage.getItem('ufuk.' + k)) ?? d; } catch { return d; } }, set(k, v) { try { localStorage.setItem('ufuk.' + k, JSON.stringify(v)); } catch { /* yok */ } } };
const phone = matchMedia('(pointer:coarse)').matches;
const canvas = document.getElementById('gl');
let engine;
try { engine = createEngine(canvas, q.get('q') || store.get('quality', phone ? 'medium' : 'high')); }
catch (e) { msg.textContent = 'Bu cihazda WebGL 2 açılamadı. Tarayıcıyı güncelleyip yeniden dene.'; bar.remove(); throw e; }
const camera = new THREE.PerspectiveCamera(62, 1, .5, 150000);
const state = { mode: 'menu', system: null, systemId: null, body: null, bodies: [], near: null, nearDist: Infinity, canLand: false, target: null, warping: false, paused: false, surface: null, time: 0 };
const ctx = { THREE, renderer: engine.renderer, engine, quality: engine.quality, fx: engine.fx, camera, scene: null, bus: createBus(), state, store, ui: document.getElementById('ui'), BODIES, SYSTEMS, game: null };
ctx.input = make('controls', 'createInput', ctx);
ctx.audio = make('audio', 'createAudio', ctx);
ctx.missions = make('missions', 'createMissions', ctx);
let ship, space = null, surf = null, cine = null, trans = 0, transGoal = 0, pending = null, shake = 0;
const tmp = new THREE.Vector3(), tmp2 = new THREE.Vector3();
const safe = (o, f, ...a) => { try { return o?.[f]?.(...a); } catch (e) { if (!o.__err) { o.__err = 1; console.error('güncelleme hatası', f, e); } } };

function clearWorld() {
  if (space) { ['planets', 'cosmos', 'objects'].forEach((k) => { space[k]?.group && space.scene.remove(space[k].group); safe(space[k], 'dispose'); }); space = null; }
  if (surf) { ['terrain', 'sky', 'events', 'landmarks', 'explorer', 'cloud'].forEach((k) => { surf[k]?.group && surf.scene.remove(surf[k].group); safe(surf[k], 'dispose'); }); surf = null; }
  state.surface = null; engine.renderer.renderLists.dispose();
}
function setGrade(id, surface) {
  const g = gradeOf(id), f = engine.fx; Object.assign(f, { contrast: g.contrast, saturation: g.saturation, rays: g.rays, halo: g.halo }); f.shadow.setRGB(...g.shadow); f.high.setRGB(...g.high);
  engine.view.ao = surface; engine.sun.on = 1;
}
function setCam(near, far, fov) { camera.near = near; camera.far = far; camera.fov = fov; camera.updateProjectionMatrix(); }

function buildSpace(systemId, nearId) {
  clearWorld();
  const system = SYSTEMS[systemId], scene = new THREE.Scene(); ctx.scene = scene;
  Object.assign(state, { mode: 'space', system, systemId, body: null, target: null, near: null, canLand: false });
  const planets = make('planets', 'createPlanets', ctx, system), cosmos = make('cosmos', 'createCosmos', ctx, system), objects = make('objects', 'createObjects', ctx, system);
  scene.add(planets.group, cosmos.group, objects.group, ship.object);
  // cosmos yıldız/kara deliği, planets diğerlerini verir
  state.bodies = system.bodies.map((id) => planets.bodies.find((b) => b.id === id) || { id, def: BODIES[id], position: new THREE.Vector3(...BODIES[id].pos), radius: BODIES[id].radius });
  space = { scene, planets, cosmos, objects };
  setCam(.5, 150000, 62); setGrade('space', false);
  const b = state.bodies.find((x) => x.id === (nearId || system.start.near)), star = state.bodies[0];
  const dist = b.radius * (b.def.kind === 'blackhole' ? 7 : b.def.kind === 'pulsar' ? 9 : 3.1) + 30;
  let spot = null, room = -1; // gündüz tarafında, uydulara en uzak açı
  for (const a of b === star ? [0] : [.95, -.95, .6, -.6, 1.25, -1.25]) {
    const p = b === star ? new THREE.Vector3(.8, .25, .7) : new THREE.Vector3().subVectors(star.position, b.position).normalize().applyAxisAngle(new THREE.Vector3(0, 1, 0), a);
    if (b !== star) p.y += .22;
    p.normalize().multiplyScalar(dist).add(b.position);
    const free = Math.min(...state.bodies.map((o) => o === b ? 1e9 : p.distanceTo(o.position) - o.radius));
    if (free > room * 1.25) { room = free; spot = p; }
  }
  ship.setMode('space'); ship.place(spot, b.position);
  ctx.input.setMode('space');
  ctx.bus.emit('space:enter', { system, near: b });
}

function buildSurface(bodyId) {
  clearWorld();
  const body = BODIES[bodyId], scene = new THREE.Scene(), env = createEnv(body); ctx.scene = scene;
  state.body = body; surf = { scene, env, body, events: null };
  if (body.land === 'surface') {
    setCam(.1, 12000, 66); state.mode = 'surface';
    surf.terrain = make('terrain', 'createTerrain', ctx, env, body);
    surf.sky = make('sky', 'createSky', ctx, env, body);
    surf.events = make('events', 'createEvents', ctx, env, body, surf.terrain);
    surf.landmarks = make('landmarks', 'createLandmarks', ctx, env, body, surf.terrain);
    surf.explorer = make('explorer', 'createExplorer', ctx, env, body, surf.terrain, surf.landmarks);
    scene.add(surf.terrain.group, surf.sky.group, surf.events.group, surf.landmarks.group, surf.explorer.group);
    ctx.input.setMode('walk');
  } else {
    setCam(.5, 30000, 64); state.mode = 'atmo';
    surf.cloud = surf.events = make('cloudworld', 'createCloudWorld', ctx, env, body);
    scene.add(surf.cloud.group, ship.object);
    ship.setMode('atmo'); ship.place(new THREE.Vector3(0, 600, 0), new THREE.Vector3(0, 560, -1000));
    ctx.input.setMode('atmo');
  }
  setGrade(bodyId, body.land === 'surface');
  state.surface = surf;
  ctx.bus.emit('surface:enter', { body });
}

// ---- Dış komutlar (HUD ve modüller bunları çağırır) ----
const game = ctx.game = {
  start(systemId = 'sol') { fadeTo(() => buildSpace(systemId)); ctx.audio.unlock?.(); },
  land() { if (state.mode !== 'space' || !state.canLand || cine) return false; const b = state.near; cine = { kind: 'entry', t: 0, b, from: ship.position.clone() }; state.mode = 'entry'; ctx.input.setMode('none'); ctx.bus.emit('entry:start', { body: b.def }); return true; },
  launch() { if ((state.mode !== 'surface' && state.mode !== 'atmo') || pending) return false; const id = state.body.id; ctx.bus.emit('launch', { body: state.body }); fadeTo(() => buildSpace(state.systemId || sysOf(id), id)); return true; },
  warp(systemId, nearId) { if (!SYSTEMS[systemId] || cine || pending) return false; if (state.mode !== 'space') { fadeTo(() => buildSpace(systemId, nearId)); return true; } cine = { kind: 'warp', t: 0, systemId, nearId }; state.warping = true; ctx.bus.emit('warp:start', { system: SYSTEMS[systemId] }); return true; },
  travel(bodyId) { const b = state.bodies.find((x) => x.id === bodyId); if (!b || state.mode !== 'space') return false; state.target = b; ship.autopilot(b); return true; }, // aynı sistemde otomatik pilot
  trigger(name) { return surf ? safe(surf.events, 'trigger', name) : null; },
  setQuality(name) { store.set('quality', name); engine.setQuality(name); },
  pause(v) { state.paused = v; },
  toMenu() { fadeTo(() => { buildSpace('sol', 'earth'); state.mode = 'menu'; ctx.input.setMode('menu'); ctx.bus.emit('menu'); }); },
};
const sysOf = (id) => Object.keys(SYSTEMS).find((s) => SYSTEMS[s].bodies.includes(id));
function fadeTo(fn) { pending = fn; transGoal = 1; }

function updateNear() {
  let best = null, bd = Infinity, bs = Infinity; // büyük cisimler daha uzaktan 'en yakın' sayılır
  for (const b of state.bodies) { const d = ship.position.distanceTo(b.position) - b.radius; const k = d / Math.sqrt(b.radius); if (k < bs) { bs = k; bd = d; best = b; } }
  if (state.near !== best) { state.near = best; ctx.bus.emit('near', best); }
  state.nearDist = bd; state.canLand = !!best?.def.land && bd < best.radius * 1.6 + 60 && !cine;
}
const body0 = (u) => state.body.kind === 'star' ? 0 : (1 - .7 * u.uNight.value) * clamp(u.uSunDir.value.y * 8 + .7);
const menuCam = { a: .6 };
function step(dt) {
  if (engine.resize()) ctx.bus.emit('resize', engine.size);
  if (state.paused) dt = 0;
  const t = state.time += dt, fx = engine.fx;
  safe(ctx.input, 'update', dt);
  if (space) {
    safe(space.planets, 'update', dt, t); safe(space.cosmos, 'update', dt, t); safe(space.objects, 'update', dt, t);
    if (state.mode === 'menu') {
      const e = state.bodies.find((b) => b.id === 'earth') || state.bodies[0]; menuCam.a += dt * .02;
      ship.object.visible = false;
      const toSun = tmp2.copy(state.bodies[0].position).sub(e.position).normalize(), a = Math.atan2(toSun.z, toSun.x) + 1.25 + Math.sin(menuCam.a) * .3, tall = engine.size.h > engine.size.w, D = e.radius * (tall ? 3.5 : 2.6);
      camera.position.set(e.position.x + Math.cos(a) * D, e.position.y + e.radius * .35, e.position.z + Math.sin(a) * D);
      camera.up.set(0, 1, 0); camera.lookAt(e.position.x, e.position.y - e.radius * (tall ? .95 : .15), e.position.z);
    } else {
      ship.object.visible = true;
      if (cine?.kind === 'entry') {
        cine.t += dt; const k = clamp(cine.t / 5.5), b = cine.b, dir = tmp2.copy(cine.from).sub(b.position).normalize();
        const d0 = cine.from.distanceTo(b.position), stop = b.radius * 1.03;
        ship.position.copy(dir).multiplyScalar(d0 + (stop - d0) * k * k * (3 - 2 * k)).add(b.position);
        ship.entry = b.def.atmo || b.def.kind !== 'rocky' ? smooth(.35, .9, k) : 0; shake = Math.max(shake, ship.entry * .7);
        safe(ship, 'update', dt, { cinematic: true, look: b.position, bodies: state.bodies });
        if (k >= .86 && !pending) { const id = b.id; fadeTo(() => { cine = null; ship.entry = 0; buildSurface(id); }); }
      } else {
        safe(ship, 'update', dt, { bodies: state.bodies, target: state.target, warping: state.warping });
        updateNear();
        if (cine?.kind === 'warp') { cine.t += dt; fx.warp = damp(fx.warp, cine.t > .8 ? 1 : .3, 3, dt); if (cine.t > 3.6 && !pending) { const c = cine; fx.flash = 1.5; fadeTo(() => { cine = null; state.warping = false; buildSpace(c.systemId, c.nearId); }); } }
      }
    }
  }
  if (surf) {
    const { env } = surf; env.u.uTime.value = t;
    if (surf.explorer) {
      env.heat = 0; safe(surf.explorer, 'update', dt, t); const lavaHeat = env.heat, p = surf.explorer.position;
      safe(surf.terrain, 'update', dt, t, p); safe(surf.events, 'update', dt, t, p); env.heat = Math.max(env.heat, lavaHeat); safe(surf.landmarks, 'update', dt, t, p); safe(surf.sky, 'update', dt, t, camera);
    } else {
      safe(ship, 'update', dt, { env, floorY: surf.cloud.floorY, ceilY: surf.cloud.ceilY });
      safe(surf.cloud, 'update', dt, t, ship.position);
    }
    shake = Math.max(shake, env.shake); env.shake = damp(env.shake, 0, 1.6, dt);
    fx.heat = damp(fx.heat, env.heat, 2, dt);
  } else fx.heat = damp(fx.heat, 0, 3, dt);
  safe(ctx.missions, 'update', dt, t); safe(ctx.audio, 'update', dt, t);
  if (!(cine?.kind === 'warp')) fx.warp = damp(fx.warp, (space && ship.boostAmount || 0) * .35, 3, dt);
  fx.flash = damp(fx.flash, 0, 4, dt);
  // geçiş kararması
  trans = transGoal > trans ? Math.min(1, trans + dt * 1.6) : Math.max(0, trans - dt * .9);
  fx.fade = trans;
  if (pending && trans >= 1) { const f = pending; pending = null; f(); transGoal = 0; safe(hud, 'show', state.mode); }
  if (shake > .001) { const s = shake * (surf?.explorer ? .035 : .02); camera.rotateX((Math.random() - .5) * s); camera.rotateY((Math.random() - .5) * s); shake = damp(shake, 0, 5, dt); }
  if (ctx.input.pressed?.('land')) game.land(); if (ctx.input.pressed?.('launch')) game.launch();
  if (surf) { const u = surf.env.u; engine.sun.dir.copy(u.uSunDir.value); engine.sun.on = body0(u); } else if (space) { engine.sun.dir.copy(state.bodies[0].position).sub(camera.position).normalize(); engine.sun.on = state.bodies[0].def.kind === 'star' ? 1 : 0; }
  camera.updateMatrixWorld();
  safe(hud, 'update', dt, t);
  safe(ctx.input, 'endFrame');
}
const draw = () => engine.render(ctx.scene, camera, state.time);

msg.textContent = 'Yıldızlar yerleştiriliyor'; await new Promise((r) => setTimeout(r, 30));
ship = ctx.ship = make('ship', 'createShip', ctx);
buildSpace('sol', 'earth'); state.mode = 'menu'; ctx.input.setMode('menu');
const hud = ctx.hud = make('hud', 'createHud', ctx);
hud.show?.('menu');

// Geliştirme: ?auto=space:sol:saturn | ?auto=surface:mars | ?auto=menu
const auto = q.get('auto')?.split(':');
if (auto?.[0] === 'space') buildSpace(auto[1] || 'sol', auto[2]);
if (auto?.[0] === 'surface') { state.systemId = sysOf(auto[1]); state.system = SYSTEMS[state.systemId]; buildSurface(auto[1]); }
if (auto) hud.show?.(state.mode);
window.__game = { ctx, game, state, step, draw, THREE, get surf() { return surf; }, get space() { return space; }, advance(n, dt = 1 / 30) { for (let i = 0; i < n; i++) step(dt); draw(); } };

const boot = document.getElementById('boot'); boot.style.opacity = 0; boot.style.pointerEvents = 'none'; setTimeout(() => boot.remove(), dev ? 0 : 1100);
let last = performance.now();
addEventListener('visibilitychange', () => { last = performance.now(); });
if (!q.has('manual')) engine.renderer.setAnimationLoop((now) => {
  const dt = Math.min((now - last) / 1000, .1); const raw = (now - last) / 1000; last = now;
  if (document.hidden) return; step(Math.min(dt, .05)); draw(); engine.adapt(raw);
});
window.__ready = true;
