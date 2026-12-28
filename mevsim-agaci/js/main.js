import * as THREE from 'three';
import { ORBIT_R, FALL_LIMIT, polar, createBus, seasonNumber, seasonAt } from './config.js';
import { createLevel } from './level.js';
import { createPlayer, updatePlayer, updatePlatforms } from './player.js';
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
const save = { best: 0, seeds: 0, skins: [SKINS[0].id], skin: SKINS[0].id, music: true, sfx: true, played: 0 };
try { Object.assign(save, JSON.parse(localStorage.getItem(KEY) || '{}')); } catch { /* private mode */ }
const store = () => { try { localStorage.setItem(KEY, JSON.stringify(save)); } catch { /* private mode */ } };

// ---- scene ----
const canvas = document.getElementById('game');
const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance' });
const scene = new THREE.Scene();
const camera = new THREE.PerspectiveCamera(55, 1, 0.1, 200);
let ratio = Math.min(devicePixelRatio || 1, 2);
function resize() {
  const w = innerWidth, h = innerHeight;
  renderer.setPixelRatio(ratio);
  renderer.setSize(w, h, false);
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
const squirrel = createSquirrel();
scene.add(squirrel.group);
const fx = createFx(scene, camera, bus);
const rig = createCameraRig(camera);
const audio = createAudio(bus);
const ui = createUI(bus);
const input = createInput(canvas);

// ---- run state ----
let mode = 'menu';            // menu | play | dying | over | paused
let level, player, firstBranch, time = 0, deadT = 0, runSeeds = 0, combo = 0, season = 0, recordShown = false;
const pos = new THREE.Vector3();

function newRun(seed = (Math.random() * 2 ** 32) >>> 0) {
  level = createLevel(seed);
  level.generate(40);
  firstBranch = [level.platforms[0]];   // in the menu he just hops on this one
  player = createPlayer();
  time = 0; deadT = 0; runSeeds = 0; combo = 0; season = 0; recordShown = false;
  for (const m of [platformView, entities, tree, sky, fx, squirrel, input]) m.reset();
  squirrel.setSkin(save.skin);
  audio.setSeason(0);
  rig.snap(player);
}
function play() {
  audio.unlock();
  newRun();
  mode = 'play';
  ui.showHud();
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
  store();
  ui.showGameOver({ height, best: save.best, seeds: runSeeds, isRecord, totalSeeds: save.seeds, reason: die.reason });
}
function pause() { if (mode === 'play') { mode = 'paused'; audio.setPaused(true); ui.showPause(); } }

bus.on('land', (e) => { platformView.onLand(e.platform); squirrel.onLand(e.kind); });
bus.on('break', (e) => platformView.onBreak(e.platform));
bus.on('collect', (e) => { runSeeds++; combo = e.combo || 0; });
bus.on('hit', (e) => { if (!e.shielded) die('enemy'); });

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
  save.seeds -= s.cost; save.skins.push(id); save.skin = id; squirrel.setSkin(id); store(); ui.showMenu({ ...save });
});
addEventListener('visibilitychange', () => { if (document.hidden) { pause(); if (mode !== 'paused') audio.setPaused(true); } else if (mode !== 'paused') audio.setPaused(false); });
addEventListener('keydown', (e) => { if (e.key === 'Escape' || e.key === 'p') pause(); });
audio.setMusic(save.music); audio.setSfx(save.sfx);

// ---- loop ----
function step(dt) {
  if (mode === 'paused') return;
  time += dt;
  if (mode === 'play' || mode === 'dying' || mode === 'menu') {
    updatePlatforms(level.platforms, time);
    const drive = mode === 'play' ? input.consume() : 0;
    updatePlayer(player, drive, mode === 'dying' ? [] : mode === 'menu' ? firstBranch : level.platforms, time, dt, bus);
    level.generate(player.maxY + 40);
    level.prune(rig.y - 16);
  }
  if (mode === 'play') {
    const n = seasonNumber(player.maxY);
    if (n !== season) { season = n; const s = seasonAt(player.maxY); bus.emit('season', { season: s, number: n }); audio.setSeason(n); ui.showSeason(s); }
    if (!recordShown && save.best > 0 && player.maxY > save.best) { recordShown = true; bus.emit('record', { height: save.best }); ui.showToast('Yeni rekor!'); }
    if (player.y < rig.y - FALL_LIMIT) die('fall');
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
  platformView.sync(level.platforms, player.y, time, dt);
  entities.update(level, player, time, dt);
  fx.update(player, pos, time, dt);
  if (mode === 'play') ui.update({ height: Math.floor(player.maxY), seeds: runSeeds, combo, player, season: seasonAt(player.maxY) });
}

let last = 0, slow = 0;
function frame(now) {
  requestAnimationFrame(frame);
  const raw = Math.min(0.1, (now - last) / 1000); last = now;
  // Slow phone: lower the resolution in steps instead of dropping frames.
  slow = raw > 0.024 ? slow + 1 : Math.max(0, slow - 0.5);
  if (slow > 70 && ratio > 1) { ratio = Math.max(1, ratio - 0.35); slow = 0; resize(); }
  for (let left = raw; left > 1e-4; left -= 1 / 60) step(Math.min(left, 1 / 60));
  renderer.render(scene, camera);
}

menu();
requestAnimationFrame((t) => { last = t; frame(t); });

// Hooks for tests
window.__game = { get mode() { return mode; }, get player() { return player; }, get level() { return level; }, get time() { return time; }, renderer, scene, rig, step, play, newRun, save, bus };
