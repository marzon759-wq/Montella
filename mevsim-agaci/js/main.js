import * as THREE from 'three';
import { ORBIT_R, FALL_LIMIT, BASE_HP, AIRJUMP_V, DUR, polar, createBus, seasonNumber, seasonAt } from './config.js';
import { createLevel } from './level.js';
import { createPlayer, updatePlayer, updatePlatforms, rescue } from './player.js';
import { createGadgets } from './gadgets.js';
import { createBoss } from './boss.js';
import { createRender } from './render.js';
import { UPGRADES, fillMissions, track, rotate } from './meta.js';
import { createInput } from './input.js';
import { createPlatformView } from './platforms.js';
import { createTree } from './tree.js';
import { createSquirrel, SKINS } from './squirrel.js';
import { createSky } from './sky.js';
import { createEntities } from './entities.js';
import { createAudio } from './audio.js';
import { createUI } from './ui.js';
import { createFx } from './fx.js';
import { createCameraRig } from './camera.js';

// ---- save ----
const KEY = 'mevsim-agaci-1';
const save = { best: 0, seeds: 0, skins: [SKINS[0].id], skin: SKINS[0].id, music: true, sfx: true, played: 0, upgrades: {}, missions: [], doneMissions: [], quality: 'auto' };
try { Object.assign(save, JSON.parse(localStorage.getItem(KEY) || '{}')); } catch { /* private mode */ }
fillMissions(save);
const store = () => { try { localStorage.setItem(KEY, JSON.stringify(save)); } catch { /* private mode */ } };

// ---- scene ----
const canvas = document.getElementById('game');
const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance' });
const scene = new THREE.Scene();
const camera = new THREE.PerspectiveCamera(55, 1, 0.1, 200);
let ratio = Math.min(devicePixelRatio || 1, 2);
const view = createRender(renderer, scene, camera);
let tier = 'high';
const setTier = (t) => { tier = t; view.setQuality(t); };
const startTier = () => save.quality !== 'auto' ? save.quality : save.autoTier || (navigator.deviceMemory <= 4 ? 'mid' : 'high');
setTier(startTier());
function resize() {
  const w = innerWidth, h = innerHeight;
  view.resize(w, h, ratio);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
}
addEventListener('resize', resize);
resize();

const bus = createBus();
const sky = createSky(scene, camera);
const tree = createTree(scene);
const platformView = createPlatformView(scene);
const entities = createEntities(scene, bus);
const gadgets = createGadgets(scene);
const boss = createBoss(scene, bus);
const squirrel = createSquirrel();
scene.add(squirrel.group);
const fx = createFx(scene, camera, bus);
const rig = createCameraRig(camera);
const audio = createAudio(bus);
const ui = createUI(bus);
const input = createInput(canvas);

// ---- run state ----
let mode = 'menu';            // menu | play | dying | over | paused
let level, player, firstBranch, time = 0, deadT = 0, runSeeds = 0, combo = 0, season = 0, recordShown = false, freeze = 0, worldT = 0, mood = 0, stats = {};
const pos = new THREE.Vector3();

function newRun(seed = (Math.random() * 2 ** 32) >>> 0) {
  level = createLevel(seed);
  level.generate(40);
  firstBranch = [level.platforms[0]];   // in the menu he just hops on this one
  const up = (id) => save.upgrades[id] || 0;
  player = createPlayer({ hp: BASE_HP + up('can'), airV: AIRJUMP_V + up('zipla') * 0.9, magnetDur: DUR.miknatis + up('miknatis') * 3, flyDur: DUR.ucus + up('ucus') * 0.6, feverDur: DUR.cilgin + up('cilgin') * 1.5, shield: up('kalkan') > 0 });
  time = 0; worldT = 0; freeze = 0; mood = 0; sky.setMood(0); stats = {}; deadT = 0; runSeeds = 0; combo = 0; season = 0; recordShown = false;
  for (const m of [platformView, entities, gadgets, boss, tree, sky, fx, squirrel, input]) m.reset();
  squirrel.setSkin(save.skin);
  audio.setSeason(0);
  rig.snap(player);
}
function play() {
  audio.unlock();
  newRun();
  mode = 'play';
  ui.showHud(save.played === 0);
  bus.emit('start');
  ui.showSeason(seasonAt(0));
}
function menu() { newRun(); mode = 'menu'; audio.setPaused(false); ui.showMenu({ ...save }); }
function die(reason) {
  if (mode !== 'play') return;
  mode = 'dying'; deadT = 0; player.alive = false;
  if (reason === 'enemy') player.vy = 9;
  squirrel.onDeath();
  bus.emit('death', { reason });
  die.reason = reason;
}
function finish() {
  mode = 'over';
  const height = Math.floor(player.maxY), isRecord = height > save.best;
  save.best = Math.max(save.best, height);
  save.seeds += runSeeds; save.played++;
  const missions = save.missions.map((m) => ({ ...m }));
  rotate(save);
  store();
  ui.showGameOver({ height, best: save.best, seeds: runSeeds, isRecord, totalSeeds: save.seeds, reason: die.reason, missions, stats });
}
function pause() { if (mode === 'play') { mode = 'paused'; audio.setPaused(true); ui.showPause(); } }

bus.on('land', (e) => { platformView.onLand(e.platform); squirrel.onLand(e.kind); });
bus.on('break', (e) => platformView.onBreak(e.platform));
// Missions count events; the reward is paid at once.
function count(stat, n = 1) {
  if (mode !== 'play') return;
  for (const m of track(save, stats, stat, n)) { save.seeds += m.reward; ui.showMission(m); bus.emit('mission', { mission: m }); store(); }
}
bus.on('collect', (e) => { const v = e.value ?? 1; runSeeds += v; combo = e.combo || 0; count('seeds', v); count('combo', combo); if (e.item?.type === 'altin') count('golds'); });
bus.on('hit', (e) => { if (e.shielded) return; freeze = 0.07; if (player.hp <= 0) die('enemy'); });
bus.on('airjump', () => count('airjumps'));
bus.on('slamLand', () => { freeze = 0.04; count('slams'); });
bus.on('stomp', () => { freeze = 0.045; count('stomps'); });
bus.on('chest', () => count('chests'));
bus.on('barrelFire', () => count('barrels'));
bus.on('fever', (e) => { if (e.on) count('fevers'); });
bus.on('mode', (e) => { if (e.mode === 'sarmasik') count('vines'); if (e.mode === 'kovuk') count('tunnels'); });
bus.on('bossStart', (e) => ui.showBoss(e));
bus.on('bossHit', () => { freeze = 0.09; });
bus.on('bossDown', () => { freeze = 0.18; squirrel.cheer(2.5); count('bosses'); });

ui.on('play', play);
ui.on('restart', () => { audio.setPaused(false); play(); });
ui.on('home', menu);
ui.on('pause', pause);
ui.on('resume', () => { if (mode === 'paused') { mode = 'play'; input.reset(); audio.setPaused(false); ui.showHud(); } });
ui.on('music', (v) => { save.music = v; audio.setMusic(v); store(); });
ui.on('sfx', (v) => { save.sfx = v; audio.setSfx(v); store(); });
ui.on('skin', (id) => { if (save.skins.includes(id)) { save.skin = id; squirrel.setSkin(id); store(); ui.showMenu({ ...save }); } });
ui.on('buy', (id) => {
  const s = SKINS.find((k) => k.id === id);
  if (!s || save.skins.includes(id) || save.seeds < s.cost) return;
  save.seeds -= s.cost; save.skins.push(id); bus.emit('ui', { name: 'buy' }); save.skin = id; squirrel.setSkin(id); store(); ui.showMenu({ ...save });
});
ui.on('upgrade', (id) => {
  const u = UPGRADES.find((k) => k.id === id), lv = save.upgrades[id] || 0;
  if (!u || lv >= u.costs.length || save.seeds < u.costs[lv]) return;
  save.seeds -= u.costs[lv]; save.upgrades[id] = lv + 1; bus.emit('ui', { name: 'upgrade' }); store(); ui.showMenu({ ...save });
});
ui.on('quality', (q) => { save.quality = q; save.autoTier = null; setTier(startTier()); store(); });
addEventListener('visibilitychange', () => { if (document.hidden) { pause(); if (mode !== 'paused') audio.setPaused(true); } else if (mode !== 'paused') audio.setPaused(false); });
addEventListener('keydown', (e) => { if (e.key === 'Escape' || e.key === 'p') pause(); });
audio.setMusic(save.music); audio.setSfx(save.sfx);

// ---- loop ----
function step(dt) {
  if (mode === 'paused') return;
  if ((freeze -= dt) > 0) return;             // hit-stop: a few frames of impact
  time += dt;
  worldT += player.slowT > 0 ? dt * 0.5 : dt;  // hourglass slows the world, not Fındık
  if (mode === 'play' || mode === 'dying' || mode === 'menu') {
    updatePlatforms(level.platforms, worldT);
    const drive = mode === 'play' ? input.consume() : 0, action = mode === 'play' ? input.takeAction() : null;
    updatePlayer(player, drive, mode === 'dying' ? [] : mode === 'menu' ? firstBranch : level.platforms, worldT, dt, bus, level, action);
    level.generate(player.maxY + 40);
    level.prune(rig.y - 16);
  }
  if (mode === 'play') {
    const n = seasonNumber(player.maxY);
    if (n !== season) { season = n; const s = seasonAt(player.maxY); bus.emit('season', { season: s, number: n }); audio.setSeason(n); ui.showSeason(s); }
    if (!recordShown && save.best > 0 && player.maxY > save.best) { recordShown = true; bus.emit('record', { height: save.best }); ui.showToast('Yeni rekor!'); }
    count('height', Math.floor(player.maxY));
    // The ring floor of an arena goes all the way round: nobody can fall there.
    const overRing = level.arenas.some((a) => player.y > a.y - 0.6 && player.y < a.y + 14);
    if (!overRing && player.y < rig.y - FALL_LIMIT) {
      if (--player.hp <= 0) die('fall');
      else { rescue(player, rig.y - FALL_LIMIT + 0.5); bus.emit('rescue', { hp: player.hp }); }
    }
    const b = boss.active;
    rig.setArena(b ? b.arena : null);
    mood += ((b ? 1 : 0) - mood) * Math.min(1, dt * 2);
    sky.setMood(mood);
  }
  if (mode === 'dying' && (deadT += dt) > 1.1) finish();
  const p = polar(player.theta, ORBIT_R);
  pos.set(p.x, player.y, p.z);
  squirrel.group.position.copy(pos);
  squirrel.group.rotation.y = player.theta;
  squirrel.update(player, time, dt);
  if (mode === 'menu') rig.menu(time); else rig.update(player, time, dt);
  sky.update(rig.y, player.theta, time, dt);
  tree.update(rig.y, time, dt);
  const wdt = player.slowT > 0 ? dt * 0.5 : dt;
  platformView.sync(level.platforms, player.y, worldT, wdt);
  gadgets.update(level, player, worldT, dt);
  entities.update(level, player, worldT, wdt);
  if (mode === 'play') boss.update(level, player, worldT, wdt);
  fx.update(player, pos, time, dt);
  if (mode === 'play') ui.update({ height: Math.floor(player.maxY), seeds: runSeeds, combo, player, season: seasonAt(player.maxY), boss: boss.active });
}

let last = 0, slow = 0;
function frame(now) {
  requestAnimationFrame(frame);
  const raw = Math.min(0.1, (now - last) / 1000); last = now;
  // Slow phone: lower the resolution in steps instead of dropping frames.
  slow = raw > 0.024 ? slow + 1 : Math.max(0, slow - 0.5);
  if (slow > 60 && save.quality === 'auto') {
    slow = 0;
    if (tier === 'high') { setTier('mid'); save.autoTier = tier; } else if (ratio > 1.25) { ratio = Math.max(1.25, ratio - 0.35); resize(); } else if (tier === 'mid') { setTier('low'); save.autoTier = tier; } else if (ratio > 1) { ratio = 1; resize(); }
  }
  for (let left = raw; left > 1e-4; left -= 1 / 60) step(Math.min(left, 1 / 60));
  view.render(raw);
}

menu();
requestAnimationFrame((t) => { last = t; frame(t); });

// Hooks for tests
window.__game = { get mode() { return mode; }, get player() { return player; }, get level() { return level; }, get time() { return time; }, renderer, scene, rig, boss, setTier, get stats() { return stats; }, get worldT() { return worldT; }, step, play, newRun, save, bus };
