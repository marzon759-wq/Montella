// Pure rules for items and enemies: movement, attacks, magnet, collisions, combo, fever gain. Runs in node, no Three.js.
import { ORBIT_R, STOMP_V, DUR, TAU, wrapAngle, clamp } from './config.js';
import { hurt } from './player.js';

export const REACH = 22;         // things further than this from the player (height) are asleep
export const ITEM_R = 0.75;
export const STOMP_HALF_W = 0.78; // a stomp is wider than a hit: feels fair
export const COMBO_GAP = 1.6;
export const MAGNET_R = 4.5;
export const FLY_PULL_R = 2.8;
export const SLAM_R = 1.8;       // shock wave
export const CHEST_R = 1.6;
export const CHEST_SEEDS = 12;
export const SPIT_EVERY = 2.6;
export const SPIT_WARN = 0.8;    // the plant swells for this long before it spits
export const SPIT_G = 11;
export const GHOST_CYCLE = 5.4;
const BODY = 0.45;               // player's body centre above the feet

// r = hit circle, h = its centre above enemy.y (ground dwellers: y = platform top)
export const KINDS = {
  ari:       { r: 0.55, h: 0,    fly: true },
  baykus:    { r: 0.56, h: 0,    fly: true },
  diken:     { r: 0.52, h: 0.32, ground: true, spiky: true },
  salyangoz: { r: 0.5,  h: 0.4,  ground: true },
  tukuren:   { r: 0.52, h: 0.62, ground: true },
  orumcek:   { r: 0.54, h: 0,    fly: true },
  penguen:   { r: 0.5,  h: 0.38, ground: true },
  hayalet:   { r: 0.52, h: 0,    fly: true },
};
const kindOf = (e) => KINDS[e.type] || KINDS.ari;
const NONE = {};

export const createRules = () => ({
  combo: 0, comboLeft: 0, prevY: null, slam: null, nextId: 5e6,
  shots: Array.from({ length: 14 }, () => ({ on: false, theta: 0, y: 0, vx: 0, vy: 0, t: 0, id: 0, from: null })),
});
export function resetRules(s) { s.combo = s.comboLeft = 0; s.prevY = s.slam = null; for (const b of s.shots) b.on = false; }
// 'slamLand' -> handled in the next step
export function noteSlam(s, d) { s.slam = { theta: d.x === undefined ? null : Math.atan2(d.x, d.z), y: d.y }; }

const smooth = (a, b, v) => { const t = clamp((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };
const addFever = (p, v) => { if (!(p.feverT > 0)) p.fever = Math.min(1, (p.fever || 0) + v); };
const arc = (a, b) => wrapAngle(a - b) * ORBIT_R;     // surface distance, signed

// ---- movement. Also leaves what the visuals need: dir, charge (0..1 telegraph), pose, alpha ----
export function moveEnemy(e, time, dt = 0, p = null) {
  if (e.baseY === undefined) { e.baseY = e.y0 ?? e.y; e.dir = 1; e.charge = 0; }
  const a = time * e.speed + e.t0;
  switch (e.type) {
    case 'ari': case 'salyangoz':
      e.theta = e.theta0 + Math.sin(a) * e.range;
      e.dir = clamp(Math.cos(a) * 3, -1, 1) * Math.sign(e.range * e.speed || 1);
      break;
    case 'baykus':
      e.theta = e.theta0 + Math.sin(a) * e.range;
      e.dir = clamp(Math.cos(a) * 3, -1, 1) * Math.sign(e.range * e.speed || 1);
      e.y = e.baseY + Math.sin(time * 1.7 + e.t0 * 1.3) * 0.6;
      break;
    case 'orumcek':
      e.y = e.baseY + Math.sin(a) * e.range;
      e.dir = Math.cos(a);
      break;
    case 'penguen': {             // slides, then stands at the end and winds up for the next slide
      const f = clamp(Math.sin(a) * 1.25, -1, 1);
      e.theta = e.theta0 + f * (1.5 - 0.5 * f * f) * e.range;
      const u = ((a % TAU) + TAU) % Math.PI / Math.PI;   // 0.295..0.705 = standing still at an end
      e.pose = smooth(0.27, 0.36, u) * (1 - smooth(0.62, 0.7, u));   // 1 = upright
      e.charge = smooth(0.48, 0.62, u) * (1 - smooth(0.7, 0.72, u));
      const going = Math.cos(a) >= 0 ? 1 : -1;
      e.dir = u > 0.42 && u < 0.5 ? -Math.sign(Math.sin(a)) : going;
      break;
    }
    case 'tukuren':
      e.charge = smooth(SPIT_EVERY - SPIT_WARN, SPIT_EVERY, (((time + e.t0) % SPIT_EVERY) + SPIT_EVERY) % SPIT_EVERY);
      break;
    case 'hayalet': {
      const u = (((time + e.t0) % GHOST_CYCLE) + GHOST_CYCLE) % GHOST_CYCLE;
      e.alpha = smooth(0, 0.7, u) * (1 - smooth(3.3, 4, u));
      e.charge = 1 - smooth(0, 0.9, u);
      if (p && p.alive && dt) {      // drifts to the player, but stays around its home
        const dx = arc(p.theta, e.theta), dy = p.y + BODY - e.y, k = 0.35 + 0.65 * e.alpha, reach = (e.range || 0.5) * ORBIT_R + 1.6;
        if (Math.abs(dx) < 7) {
          e.theta += clamp(dx, -0.75 * k, 0.75 * k) * dt / ORBIT_R;
          const off = arc(e.theta, e.theta0);
          if (Math.abs(off) > reach) e.theta = e.theta0 + Math.sign(off) * reach / ORBIT_R;
          e.y = clamp(e.y + clamp(dy, -0.5 * k, 0.5 * k) * dt, e.baseY - 1.4, e.baseY + 1.4);
          e.dir = clamp(dx, -1, 1);
        }
      }
      break;
    }
  }
}
export const isSolid = (e) => e.type !== 'hayalet' || (e.alpha ?? 1) > 0.6;

// ---- kills ----
function kill(e, p, bus, fx, dir, by) {
  e.dead = true;
  if (fx.knock) fx.knock(e, dir, by);
  addFever(p, 0.12);
  bus.emit('stomp', { enemy: e, by });
}
function intoShell(e, level, p, bus, dir) {
  e.shell = true; e.shellT = 0; e.fallV = 0; e.slideV = dir * 6.5; e.home = floorOf(e, level);
  addFever(p, 0.12);
  bus.emit('stomp', { enemy: e, by: 'stomp' });
}
function floorOf(e, level) {
  const list = level.platforms || [];
  for (let i = 0; i < list.length; i++) if (list[i].id === e.platformId) return list[i];
  return null;
}
function slideShell(s, e, level, p, dt, bus, fx) {
  e.shellT += dt;
  e.theta += (e.slideV * dt) / ORBIT_R;
  const f = e.home, on = f && !f.broken ? Math.abs(arc(e.theta, f.theta)) < f.w / 2 + 0.15 : !f && e.shellT < 0.5;
  if (!on || e.fallV) { e.fallV += 26 * dt; e.y -= e.fallV * dt; }
  if (e.fallV > 24) { e.dead = true; return; }
  for (const o of level.enemies) {
    if (o === e || o.dead || o.shell || !isSolid(o)) continue;
    if (Math.abs(arc(o.theta, e.theta)) < 0.85 && Math.abs(o.y + kindOf(o).h - e.y - 0.35) < 0.8) kill(o, p, bus, fx, Math.sign(e.slideV), 'shell');
  }
  for (let i = 0, n = level.items.length; i < n; i++) {
    const it = level.items[i];
    if (it.type === 'sandik' && !it.taken && Math.abs(arc(it.theta, e.theta)) < 0.85 && Math.abs(it.y - e.y) < 0.6) openChest(s, it, level, p, bus);
  }
}

// ---- chest ----
const LOOT = ['miknatis', 'kalkan', 'zaman', 'ucus'];
export function openChest(s, it, level, p, bus) {
  it.taken = true; it.openT = 0;
  addFever(p, 0.1);
  for (let i = 0; i < CHEST_SEEDS; i++) {
    const k = (i / (CHEST_SEEDS - 1)) * 2 - 1;
    level.items.push({ id: s.nextId++, type: 'tohum', theta: it.theta, y: it.y + 0.55, taken: false, vx: k * 4.2, vy: 9.5 - Math.abs(k) * 3 + (i % 3) * 0.9, t: 0 });
  }
  const loot = it.loot ?? (it.id % 3 === 0 ? LOOT[Math.floor(it.id / 3) % LOOT.length] : null);
  if (loot) level.items.push({ id: s.nextId++, type: loot, theta: it.theta, y: it.y + 0.6, taken: false, vx: 0, vy: 10, t: 0 });
  bus.emit('chest', { item: it });
}

// ---- items ----
// Loot flies out for 0.6 s, then comes to the player by itself. true = still in the air.
function burst(it, dt) {
  if (it.burst && it.vx === undefined) { it.vx = it.burst.dx / 0.4; it.vy = it.burst.dy / 0.4 + 4; }
  if (it.vx === undefined || it.homing) return false;
  it.t = (it.t || 0) + dt;
  it.theta += (it.vx * dt) / ORBIT_R; it.y += it.vy * dt;
  it.vy -= 20 * dt; it.vx *= 1 - 1.5 * dt;
  if (it.t >= 0.6) it.homing = true;
  return it.t < 0.4;
}
// item.pull = seconds it has been attracted (0/undefined = resting).
function attract(it, p, dt) {
  const dx = arc(p.theta, it.theta), dy = p.y + BODY - it.y, d = Math.hypot(dx, dy);
  const range = it.homing ? 99 : p.magnetT > 0 || p.feverT > 0 ? MAGNET_R : p.flyT > 0 ? FLY_PULL_R : 0;
  if (d > range && !(it.pull > 0 && d < 7)) { it.pull = 0; return; }
  it.pull = (it.pull || 0) + dt;
  const step = Math.min(1, ((it.homing ? 2 : 5) + it.pull * 45) * dt / (d || 1));
  it.theta += (dx * step) / ORBIT_R;
  it.y += dy * step;
}
function gain(s, it, p, bus, seeds, fever) {
  s.combo = s.comboLeft > 0 ? s.combo + 1 : 1;
  s.comboLeft = COMBO_GAP;
  p.combo = s.combo; p.comboT = COMBO_GAP;
  const value = seeds * (p.feverT > 0 ? 2 : 1);
  addFever(p, fever);
  bus.emit('collect', { item: it, combo: s.combo, value });
}
function take(s, it, p, bus) {
  it.taken = true;
  const mods = p.mods || NONE;
  switch (it.type) {
    case 'tohum': gain(s, it, p, bus, 1, 0.02); return;
    case 'altin': gain(s, it, p, bus, 10, 0.1); return;
    case 'kalp':
      if (!(p.hp < p.maxHp)) { gain(s, it, p, bus, 15, 0.1); return; }
      p.hp++; break;
    case 'ucus': p.flyT = mods.flyDur ?? DUR.ucus; p.slam = false; break;
    case 'kalkan': p.shield = true; break;
    case 'miknatis': p.magnetT = mods.magnetDur ?? DUR.miknatis; break;
    case 'zaman': p.slowT = DUR.zaman; break;
  }
  bus.emit('power', { type: it.type, item: it });
}

// ---- projectiles ----
function spit(s, e, p) {
  const dx = arc(p.theta, e.theta), dy = p.y + BODY - (e.y + 0.95);
  if (Math.abs(dx) > 6 || dy > 7 || dy < -6) return;
  let b = null;
  for (const c of s.shots) if (!c.on) { b = c; break; }
  if (!b) return;
  const T = 1.15;                   // slow lob to where the player is now
  b.on = true; b.t = 0; b.theta = e.theta; b.y = e.y + 0.95; b.id = e.id; b.from = e;
  b.vx = clamp(dx / T, -4, 4); b.vy = clamp((dy + 0.5 * SPIT_G * T * T) / T, 3.5, 12);
}
function moveShots(s, p, dt, bus, fx, safe) {
  for (const b of s.shots) {
    if (!b.on) continue;
    b.t += dt; b.vy -= SPIT_G * dt; b.y += b.vy * dt; b.theta += (b.vx * dt) / ORBIT_R;
    if (b.t > 3.2) { b.on = false; continue; }
    const dx = arc(p.theta, b.theta), dy = p.y + BODY - b.y;
    if (!p.alive || p.mode === 'kovuk' || dx * dx + dy * dy > 0.23) continue;
    b.on = false;
    if (fx.splat) fx.splat(b);
    if (!safe) hurt(p, bus, b.from);
  }
}

// What a contact means: null | 'stomp' | 'knock' (flown or fevered through) | 'slam' | 'hurt'. prev = feet height one step ago.
export function contact(e, p, prev) {
  if (e.shell || !isSolid(e)) return null;
  const k = kindOf(e), c = e.y + k.h, dx = arc(p.theta, e.theta);
  if (Math.abs(dx) > 1.1 || Math.abs(p.y - c) > 3) return null;
  const top = Math.max(prev, p.y) + BODY, low = p.y + BODY;
  const dy = c > top ? c - top : c < low ? low - c : 0;      // to the swept body
  const d2 = dx * dx + dy * dy;
  if (p.slam) return d2 < 0.72 ? 'slam' : null;
  if (p.feverT > 0) return d2 < 0.6 ? 'knock' : null;
  if (p.flyT > 0) return k.fly && d2 < ITEM_R * ITEM_R ? 'knock' : null;
  if (!k.spiky && p.vy < 0 && Math.abs(dx) < STOMP_HALF_W && prev >= c && p.y <= c + 0.35) return 'stomp';
  // Never through the floor: rising from below its platform is safe until the feet are nearly through.
  if (k.ground && p.y <= e.y - 0.2) return null;
  const now = low - c;
  return dx * dx + now * now < k.r * k.r ? 'hurt' : null;
}

// fx: { knock(enemy, dir, by), splat(shot) } start the animations; both optional.
export function stepRules(s, level, p, time, dt, bus, fx = NONE) {
  const { items, enemies } = level;
  const prev = s.prevY !== null && Math.abs(s.prevY - p.y) < 1.3 ? s.prevY : p.y - Math.min(0, p.vy) * dt;
  s.prevY = p.y;
  if (s.comboLeft > 0 && (s.comboLeft -= dt) <= 0) s.combo = 0;
  p.combo = s.combo; p.comboT = Math.max(0, s.comboLeft);

  for (let i = 0; i < enemies.length; i++) {
    const e = enemies[i];
    if (e.dead || Math.abs(e.y - p.y) > REACH) continue;
    if (e.shell) { slideShell(s, e, level, p, dt, bus, fx); continue; }
    moveEnemy(e, time, dt, p);
    const dx = arc(p.theta, e.theta), dy = p.y - e.y;
    e.alert = p.alive && dx * dx + dy * dy < 20;
    if (e.type === 'tukuren') {
      const n = Math.floor((time + e.t0) / SPIT_EVERY);
      if (e.shotN !== undefined && n > e.shotN && p.alive) { e.recoil = 1; spit(s, e, p); }
      e.shotN = n;
      e.recoil = Math.max(0, (e.recoil || 0) - dt * 3);
    }
    if (e.platformId !== undefined && !e.floor) e.floor = floorOf(e, level) || NONE;
    if (e.floor && e.floor.broken && kindOf(e).ground) kill(e, p, bus, fx, e.id & 1 ? 1 : -1, 'slam');  // its floor was smashed
  }

  const calm = p.mode === 'fici' || p.mode === 'kovuk';
  moveShots(s, p, dt, bus, fx, calm);
  const sl = s.slam; s.slam = null;
  if (!p.alive) return;

  if (sl) {
    const th = sl.theta === null ? p.theta : sl.theta, y = sl.y ?? p.y;
    for (const e of enemies) {
      if (e.dead || e.shell || !isSolid(e)) continue;
      const dx = arc(e.theta, th);
      if (Math.abs(dx) < SLAM_R && Math.abs(e.y + kindOf(e).h - y - 0.4) < 1.3) kill(e, p, bus, fx, dx < 0 ? -1 : 1, 'slam');
    }
    for (let i = 0, n = items.length; i < n; i++) {
      const it = items[i];
      if (it.type === 'sandik' && !it.taken && Math.abs(arc(it.theta, th)) < CHEST_R && Math.abs(it.y - y) < 0.8) openChest(s, it, level, p, bus);
    }
    for (const b of s.shots) if (b.on && Math.abs(arc(b.theta, th)) < SLAM_R && Math.abs(b.y - y) < SLAM_R) { b.on = false; if (fx.splat) fx.splat(b); }
  }
  if (p.mode === 'kovuk') return;

  for (let i = 0; i < items.length; i++) {
    const it = items[i];
    if (it.taken) { if (it.openT !== undefined) it.openT += dt; continue; }
    if (it.type === 'sandik' || (!it.homing && Math.abs(it.y - p.y) > REACH)) continue;
    if (burst(it, dt)) continue;
    if (it.homing || it.type === 'tohum' || it.type === 'altin') attract(it, p, dt);
    const dx = arc(p.theta, it.theta), dy = p.y + BODY - it.y;
    if (dx * dx + dy * dy < ITEM_R * ITEM_R) take(s, it, p, bus);
  }
  if (calm) return;

  for (let i = 0; i < enemies.length; i++) {
    const e = enemies[i];
    if (e.dead || Math.abs(e.y - p.y) > REACH) continue;
    const c = contact(e, p, prev);
    if (!c) continue;
    if (c === 'hurt') { hurt(p, bus, e); if (!p.alive) return; continue; }
    const dir = arc(e.theta, p.theta) < 0 ? -1 : 1;
    if (c === 'stomp') {
      p.vy = STOMP_V; p.airJumps = 1;
      if (e.type === 'salyangoz') { intoShell(e, level, p, bus, dir); continue; }
    }
    kill(e, p, bus, fx, dir, c === 'knock' ? 'fever' : c);
  }
}
