// Endless level generator. Pure: no Three.js, no DOM.
// The tree is built from hand-designed set pieces (PIECES below). Each piece first lays its share of the main path, where every
// step stays inside a jump envelope derived from the physics (plain bounces only), then hangs its detours, gadgets,
// enemies and loot around it. A piece that does not fit is undone and another one is tried.
import {
  ORBIT_R, GRAVITY, JUMP_V, BOOST_V, RESIN_V, SEASON_H, SEASONS, BOSSES, TAU,
  arenaY, clamp, lerp, wrapAngle, makeRng,
} from './config.js';

const SIDE_SPEED = 1.3;     // rad/s a relaxed thumb manages
const MIN_GAP = 1.35;       // vertical room between platforms that overlap sideways
const HISTORY = 30;         // main steps remembered
const ENEMY_FROM = 30;
const MAX_IN_WINDOW = 10;   // platforms per 14 units before detours stop being added
const CLOUD_V = 15;

const half = (w) => w / 2 / ORBIT_R;
const amp = (p) => p.moveAmp || 0;
const launchV = (type) => (type === 'mantar' ? BOOST_V : type === 'recine' ? RESIN_V : type === 'bulut' ? CLOUD_V : JUMP_V);
const apex = (type) => launchV(type) ** 2 / (2 * GRAVITY);
const maxRise = (type) => (type === 'mantar' ? 6.3 : type === 'recine' ? 1.5 : type === 'bulut' ? 2.9 : 2.5);
// Seconds from take-off until the feet come down through `rise`.
const airTime = (type, rise) => { const v = launchV(type); return (v + Math.sqrt(Math.max(0, v * v - 2 * GRAVITY * rise))) / GRAVITY; };
const canWait = (type) => type !== 'yaprak' && type !== 'yildiz' && type !== 'mantar' && type !== 'cark';

// Default platform mix of a season; types not introduced yet are left out.
const MIX = {
  bahar: { dal: 0.86, catlak: 0.14 },
  yaz: { dal: 0.34, recine: 0.26, hareketli: 0.3, yay: 0.1 },
  sonbahar: { dal: 0.4, yaprak: 0.5, catlak: 0.1 },
  kis: { dal: 0.3, buz: 0.52, bulut: 0.18 },
  yildiz: { yildiz: 0.36, hareketli: 0.22, dal: 0.14, bulut: 0.2, buz: 0.08 },
};
const LOOP_MIX = { dal: 0.2, recine: 0.1, hareketli: 0.2, yaprak: 0.15, buz: 0.15, bulut: 0.1, catlak: 0.1 };   // spice for later loops
const SIDE_MIX = {
  bahar: { dal: 0.5, mantar: 0.3, catlak: 0.2 },
  yaz: { dal: 0.3, hareketli: 0.3, mantar: 0.2, yay: 0.2 },
  sonbahar: { yaprak: 0.5, dal: 0.25, mantar: 0.15, catlak: 0.1 },
  kis: { buz: 0.45, dal: 0.2, mantar: 0.15, bulut: 0.2 },
  yildiz: { yildiz: 0.4, hareketli: 0.25, mantar: 0.15, bulut: 0.2 },
};
const FLYERS = { bahar: ['ari'], yaz: ['ari'], sonbahar: ['baykus', 'orumcek'], kis: ['baykus'], yildiz: ['ari', 'baykus', 'hayalet'] };

// Little pictures drawn with seeds.
const SHAPES = {
  heart: ['.x.x.', 'xxxxx', 'xxxxx', '.xxx.', '..x..'],
  star: ['..x..', '.xxx.', 'xxxxx', '.x.x.', 'x...x'],
  arrow: ['..x..', '.xxx.', 'x.x.x', '..x..', '..x..'],
  F: ['xxxx', 'x...', 'xxx.', 'x...', 'x...'],
  smile: ['.x.x.', '.....', 'x...x', '.xxx.'],
  leaf: ['...xx', '.xxxx', 'xxxx.', 'xxx..', 'x....'],
  flake: ['x.x.x', '.xxx.', 'xx.xx', '.xxx.', 'x.x.x'],
};

export function createLevel(seed) {
  const rng = makeRng(seed);
  const between = (a, b) => a + (b - a) * rng();
  const chance = (p) => rng() < p;
  const sign = () => (rng() < 0.5 ? -1 : 1);
  const int = (a, b) => a + Math.floor(rng() * (b - a + 1));
  const oneOf = (list) => list[Math.floor(rng() * list.length)];
  const pick = (weights) => {
    let sum = 0, last = null;
    for (const k in weights) sum += weights[k];
    let r = rng() * sum;
    for (const k in weights) { last = k; if ((r -= weights[k]) < 0) break; }
    return last;
  };

  const level = { platforms: [], items: [], enemies: [], gadgets: [], arenas: [], generate, prune };
  const KINDS = ['platforms', 'items', 'enemies', 'gadgets'];

  // Everything a rejected piece must give back. Arrays are copied for the snapshot, objects are never edited.
  let S = {
    nextId: 1, wheels: 0, bad: false,
    path: [], near: [],                                    // main platforms; all platforms
    platforms: [], items: [], enemies: [], gadgets: [],    // made, but something lower may still appear
    leaves: 0, sinceStart: 0, golds: 0, heart: false, heartAt: between(24, 38),
    powerY: between(16, 24), chestY: 26, lastPower: '',
  };
  const snapshot = () => { const c = { ...S }; for (const k in c) if (Array.isArray(c[k])) c[k] = c[k].slice(); return c; };

  const stands = new WeakMap();     // platform -> where the player stands when something else lives on it (angle offset)
  const seen = new Set(['dal']);    // mechanics already introduced
  let season = 0, limit = -1, teaching = false, from = 0;   // from = index in path where the current piece starts
  let lessons = [], recent = [], hot = 0;

  const last = () => S.path[S.path.length - 1];
  const mains = () => S.path.slice(from);
  const cap = () => arenaY(season) - 3.2;                   // nothing but plain branches above this
  const seasonId = () => SEASONS[season % SEASONS.length].id;
  const loop = () => Math.floor(season / SEASONS.length);
  // 0 at the bottom, towards 1 with height; dips at each season start.
  function hard(y) {
    const base = 1 - Math.exp(-Math.max(0, y - 25) / 330);
    return base * (season === 0 ? 1 : lerp(0.65, 1, clamp((y - season * SEASON_H) / 25, 0, 1)));
  }
  const known = (mix) => { const m = {}; for (const k in mix) if (seen.has(k)) m[k] = mix[k]; return m; };

  // ---- geometry ----
  const stand = (p) => stands.get(p) || 0;
  const guarded = (p) => stands.has(p);
  // Sideways angle a jump may ask for, at the worst phase of moving platforms.
  function sideRoom(a, b, k) {
    const start = half(a.w) * (canWait(a.type) || a.type === 'mantar' ? 0.35 : 0.7);   // 0.7: no second bounce to line up
    return SIDE_SPEED * k * airTime(a.type, b.y - a.y) - (guarded(a) ? 0.1 : start) - amp(a) - amp(b) + (guarded(b) ? 0.05 : half(b.w) * 0.6);
  }
  const canReach = (a, b, k, drop = 3) => b.y - a.y <= maxRise(a.type) && b.y - a.y > -drop
    && Math.abs(wrapAngle(b.theta + stand(b) - a.theta - stand(a))) <= sideRoom(a, b, k);
  function overlaps(p) {
    for (const q of S.near) {
      if (q.type === 'halka') { if (Math.abs(q.y - p.y) < MIN_GAP) return true; continue; }
      const wheel = q.type === 'cark';
      const dy = Math.abs((wheel ? q.y0 : q.y) - p.y) - (wheel ? q.radius : 0);
      const reach = wheel ? half(q.w + p.w) + q.radius / ORBIT_R : half(q.w + p.w) + amp(q);
      if (dy < MIN_GAP && Math.abs(wrapAngle((wheel ? q.theta0 : q.theta) - p.theta)) < reach + amp(p) + 0.12) return true;
    }
    return false;
  }
  function crowded(y) {
    let n = 0;
    for (const q of S.near) if (Math.abs(q.y - y) < 7) n++;
    return n >= MAX_IN_WINDOW;
  }
  // Every detour must lead back to the main path.
  const rejoins = (p, drop) => S.path.some((m) => m.type !== 'yildiz' && m.type !== 'halka' && !guarded(m) && m.y > p.y - drop
    && canReach(p, m, canWait(p.type) ? 0.75 : 0.62, drop));
  const point = (theta, y) => ({ type: 'dal', theta, y, w: 0.3 });
  const exitOK = (theta, y) => S.path.some((m) => m.type !== 'yildiz' && !guarded(m) && m.y < y + 1 && canReach(point(theta, y), m, 0.7, 4.8));
  const baseOK = (theta, y) => S.near.some((m) => m.type !== 'cark' && y - m.y > -1.5 && canReach(m, point(theta, y), 0.95));
  // A jump may not end with the head in an animal: those need clear space underneath.
  const underGuard = (p) => p.type === 'mantar' && S.path.some((m) => guarded(m) && m.y > p.y && m.y < p.y + 9.8 && Math.abs(wrapAngle(m.theta - p.theta)) < 1.15);

  // The band of angles the main path needs between two heights.
  function band(y0, y1) {
    const pad = (p) => amp(p) + Math.abs(stand(p)) + (canWait(p.type) ? 0.24 : 0.19 + half(p.w) * 0.65);
    let lo = Infinity, hi = -Infinity, calm = false;
    for (let i = 0; i < S.path.length; i++) {
      const m = S.path[i], n = S.path[i + 1] || m;
      if (m.type === 'halka' || n.type === 'halka' || y1 < m.y || y0 > m.y + apex(m.type) + 0.9) continue;
      lo = Math.min(lo, m.theta - pad(m), n.theta - pad(n));
      hi = Math.max(hi, m.theta + pad(m), n.theta + pad(n));
      if (!canWait(m.type)) calm = true;
    }
    return { lo, hi, calm, wide: hi - lo };
  }
  const beside = (y0, y1, dir, gap) => { const b = band(y0, y1); return dir > 0 ? b.hi + gap : b.lo - gap; };

  // ---- things ----
  function platform(type, theta, y, w) {
    const p = { id: S.nextId++, type, theta, y, w, broken: false, visible: true, landedAt: -1 };
    if (type === 'hareketli') {
      const d = hard(y);
      p.theta0 = theta;
      p.t0 = between(0, TAU);
      p.moveAmp = between(0.2, lerp(0.3, 0.42, d));
      p.moveSpeed = between(0.8, lerp(1.0, 1.4, d));
    } else if (type === 'yildiz') p.t0 = between(0, 3.2);
    return p;
  }
  function add(p) { S.platforms.push(p); S.near.push(p); if (S.near.length > 110) S.near.splice(0, 30); return p; }
  function item(type, theta, y) {
    if (y > cap()) return false;
    S.items.push({ id: S.nextId++, type, theta, y, taken: false });
    return true;
  }
  const seed1 = (theta, y) => item('tohum', theta, y);
  function gadget(type, theta, y, more) {
    if (y + (more.h || 0) > cap() || (more.exitY || 0) > cap() + 1.6) return null;
    const g = { id: S.nextId++, type, theta, y, used: false, ...more };
    S.gadgets.push(g);
    return g;
  }
  function enemy(type, theta, y, range, speed, more) {
    const reach = type === 'orumcek' ? range : 0;
    if (teaching && !teaching.foes || y < ENEMY_FROM || y + reach > cap() - 0.6) return null;
    const e = { id: S.nextId++, type, theta, y, theta0: theta, range, speed, t0: between(0, TAU), dead: false, ...more };
    S.enemies.push(e);
    return e;
  }

  // ---- main path ----
  function defaultType() {
    if (teaching && (season === 0 || chance(0.4))) return 'dal';
    return pick(known(loop() && chance(Math.min(0.4, 0.2 * loop())) ? LOOP_MIX : MIX[seasonId()]));
  }
  function fitType(type, a) {
    if (type === 'yaprak' && S.leaves >= 2 + Math.round(hard(a.y) * 2)) return 'dal';
    // A leaf or a blinking star gives no time to wait, so what follows it must simply be there.
    if (type === 'yildiz' && !canWait(a.type) && a.type !== 'mantar') return 'dal';
    if (type === 'hareketli' && !canWait(a.type)) return 'dal';
    if (type === a.type && (type === 'recine' || type === 'mantar')) return 'dal';
    return type;
  }
  // One step up. turn: -1..1 of a comfortable gap, rise: 0..1. Options: w, up (exact rise), seeds, row, guard, force, near (widest turn).
  function M(turn, rise = 0.5, type = '', o = {}) {
    const a = last(), d = hard(a.y);
    type = o.force ? type : fitType(type || defaultType(), a);
    let up = o.up || lerp(lerp(1.6, 1.85, d), lerp(2.0, 2.45, d), clamp(rise + between(-0.15, 0.15), 0, 1));
    if (a.type === 'recine') up = Math.min(up, between(1.4, 1.5));
    if (a.type === 'mantar') up = lerp(5.2, 6.2, rise);
    let w = lerp(2.75, 1.85, d) * between(0.94, 1.08) * (type === 'buz' ? 1.12 : 1);
    if (type === 'mantar') w = Math.max(1.7, w * 0.8);
    if (type === 'yay') w = Math.max(2, w);
    if (o.w) w = o.w;
    else if (season && S.sinceStart < 3) w = Math.max(w, 2.6);

    let guard = o.guard;
    if (guard) {          // head room for whoever jumps from two steps below
      const c = S.path[S.path.length - 2], need = c && c.type !== 'halka' ? c.y + apex(c.type) + 1.1 - a.y : 0;
      if (need > maxRise(a.type) || !canWait(a.type) || guarded(a) || a.y + up < ENEMY_FROM || a.y + Math.max(up, need) > cap() - 0.6) guard = '';
      else {
        up = Math.max(up, need);
        w = Math.max(w, guard === 'diken' ? (type === 'buz' ? 3.1 : 2.8) : 4.5);
      }
    }
    const p = platform(type, a.theta, a.y + up, w);
    const far = Math.sign(turn) || 1;
    if (guard) stands.set(p, -far * (guard === 'diken' ? 0.45 : 1.25) / ORBIT_R);
    const shift = stand(a) - stand(p);
    let room = sideRoom(a, p, lerp(0.6, 0.82, d));
    if (room < 0.2 && p.moveAmp) { p.moveAmp = 0.15; room = sideRoom(a, p, lerp(0.6, 0.82, d)); }
    room = Math.max(0, room);
    const reach = lerp(0.42, 1.0, d) * (a.type === 'mantar' ? 1.25 : 1);
    p.theta = a.theta + clamp(clamp(turn * reach, -(o.near || 9), o.near || 9), shift - room, shift + room);
    if (p.moveAmp) p.theta0 = p.theta;
    if (p.y > arenaY(season) - 1.45 || overlaps(p)) S.bad = true;
    S.leaves = type === 'yaprak' ? S.leaves + 1 : 0;
    S.sinceStart++;
    add(p);
    S.path.push(p);
    if (guard === 'diken') enemy('diken', p.theta + far * half(w - 0.8), p.y, 0, 0, { platformId: p.id });
    else if (guard) {
      const r = Math.min(0.8, w / 2 - 1.45);
      enemy(guard, p.theta + far * (w / 2 - 0.5 - r) / ORBIT_R, p.y, r / ORBIT_R, guard === 'penguen' ? lerp(1.7, 2.4, d) : lerp(0.7, 1.1, d), { platformId: p.id });
    }
    if (o.seeds) arc(a, p, o.seeds);
    if (o.row && !guard) row(p, o.row);
    return p;
  }
  // n steps with little sideways drift: a pillar other things can be built around.
  function strip(n, o = {}) {
    let dir = o.dir || sign();
    for (let i = 0; i < n; i++, dir = -dir) M(dir * (o.turn || 0.5), 0.5, o.type || '', { seeds: o.seeds && i % 2 ? o.seeds : 0 });
  }

  // ---- seeds ----
  function arc(a, b, n) {         // along the real jump curve from a to b
    const v = launchV(a.type), t = airTime(a.type, b.y - a.y);
    const start = a.theta + stand(a), turn = wrapAngle(b.theta + stand(b) - start);
    for (let i = 1; i <= n; i++) { const s = i / (n + 1); seed1(start + turn * s, a.y + v * t * s - GRAVITY * (t * s) ** 2 / 2 + 0.5); }
  }
  const column = (theta, y, n, gap = 0.95) => { for (let i = 0; i < n; i++) seed1(theta, y + i * gap); };
  const row = (p, n) => { for (let i = 0; i < n; i++) seed1(p.theta + (i - (n - 1) / 2) * 0.15, p.y + 0.6); };
  const ring = (theta, y, r, n) => { for (let i = 0; i < n; i++) seed1(theta + Math.sin(i / n * TAU) * r / ORBIT_R, y + Math.cos(i / n * TAU) * r); };
  const helix = (theta, y, h, r, n) => { for (let i = 0; i < n; i++) seed1(theta + Math.sin(i * 0.75) * r / ORBIT_R, y + (i / n) * h); };
  function shape(name, theta, y) {
    const rows = SHAPES[name];
    if (y + rows.length * 0.6 > cap()) return;
    rows.forEach((line, i) => { for (let j = 0; j < line.length; j++) if (line[j] === 'x') seed1(theta + (j - (line.length - 1) / 2) * 0.13, y + (rows.length - 1 - i) * 0.6); });
  }

  // ---- loot ----
  function gold(theta, y) {
    if (S.golds < 3 && item('altin', theta, y)) { S.golds++; return; }
    ring(theta, y, 0.6, 6);
  }
  function chest(p, off = 0) {
    if (p.y < S.chestY - 14 || !item('sandik', p.theta + off, p.y)) { row(p, 4); return; }
    S.chestY = p.y + between(24, 32);
  }
  function power(theta, y) {
    const w = { kalkan: 0.3, miknatis: 0.3, ucus: 0.22, zaman: y > 80 ? 0.2 : 0 };
    delete w[S.lastPower];
    const type = pick(w);
    if (!item(type, theta, y)) return;
    S.lastPower = type;
    S.powerY = Math.max(S.powerY, y - 12) + between(34, 50);
  }
  function heart(theta, y) { if (item('kalp', theta, y)) S.heart = true; }
  const into = (y) => y - season * SEASON_H;
  // Whatever is due by now goes on a detour platform.
  function loot(p) {
    if (!p) return;
    if (p.type === 'mantar') { column(p.theta, p.y + 2.2, 6); return; }
    const firm = p.type === 'dal' || p.type === 'buz' || p.type === 'yay' || p.type === 'bulut';
    if (firm && p.y >= S.chestY) chest(p);
    else if (!S.heart && into(p.y) >= S.heartAt) heart(p.theta, p.y + 0.8);
    else if (p.y >= S.powerY) power(p.theta, p.y + 0.8);
    else if (chance(0.25)) ring(p.theta, p.y + 1.5, 0.75, 8);
    else row(p, 3);
  }

  // ---- detours, gadgets ----
  function side(a, dir, o = {}) {
    if (!a || !o.must && crowded(a.y + 2)) return null;
    for (let i = 0; i < 10; i++) {
      const y = a.y + Math.min(maxRise(a.type), between(o.lo ?? 1.5, o.hi ?? 2.3));
      if (y > last().y) continue;
      let type = o.type || (teaching ? 'dal' : pick(known(SIDE_MIX[seasonId()])) || 'dal');
      if (type === 'yildiz' && !canWait(a.type)) type = 'dal';
      const p = platform(type, 0, y, o.w || (type === 'mantar' ? 1.6 : between(1.6, 2.1)));
      p.theta = a.theta + stand(a) + (i > 5 && i % 2 && !o.strict ? -dir : dir) * (between(0.55, 1.05) + (o.far || 0));
      if (p.moveAmp) p.theta0 = p.theta;
      if (canReach(a, p, 0.8) && !overlaps(p) && !underGuard(p) && rejoins(p, o.drop || 1)) return add(p);
    }
    return null;
  }
  // A platform only gadgets or a chain of moves lead to; one can always drop back to the path from it.
  function isle(theta, y, type = 'dal', w = 1.9) {
    if (y > last().y || y > cap()) return null;
    for (const d of [0, 0.15, -0.15, 0.3, -0.3]) {
      const p = platform(type, theta + d, y, w);
      if (!overlaps(p) && rejoins(p, 4.8)) return add(p);
    }
    return null;
  }
  function vine(theta, y, h) {
    return baseOK(theta, y + 0.4) && exitOK(theta, y + h) ? gadget('sarmasik', theta, y, { h }) : null;
  }
  function wind(theta, y, h, w) {
    return baseOK(theta, y + 0.4) && exitOK(theta, y + h + 0.8) ? gadget('ruzgar', theta, y, { h, w }) : null;
  }
  const barrel = (theta, y, chained) => (chained || baseOK(theta, y)) && exitOK(theta, y + 1.5)
    ? gadget('fici', theta, y, { amp: between(0.25, 0.4), speed: between(1.5, lerp(1.8, 2.4, hard(y))), t0: between(0, TAU) }) : null;
  function door(p, exit) { return p && gadget('kovuk', p.theta, p.y, { exitTheta: exit.theta, exitY: exit.y + 0.3 }); }
  function wheel(y0, dir, r = 2.3, seats = 5) {
    if (y0 + r > last().y || y0 + r > cap()) return false;
    const w = 1.5, b = band(y0 - r - 0.6, y0 + r + 0.6);
    const theta0 = dir > 0 ? b.hi + 0.14 + (r + w / 2) / ORBIT_R : b.lo - 0.14 - (r + w / 2) / ORBIT_R;
    for (const q of S.near) if (Math.abs(q.y - y0) < r + 1.3 && Math.abs(wrapAngle(q.theta - theta0)) < half(q.w + w) + r / ORBIT_R + amp(q) + 0.08) return false;
    if (!S.path.some((m) => Math.abs(m.y - y0) < r && Math.abs(wrapAngle(m.theta - theta0)) < 1.5)) return false;
    const id = ++S.wheels, speed = dir * lerp(0.5, 0.8, hard(y0)), phase = between(0, TAU);
    for (let i = 0; i < seats; i++) {
      const t0 = phase + i / seats * TAU;
      const p = platform('cark', theta0 + Math.cos(t0) * r / ORBIT_R, y0 + Math.sin(t0) * r, w);
      add(Object.assign(p, { theta0, y0, radius: r, moveSpeed: speed, t0, wheel: id }));
    }
    return { theta: theta0, y: y0, r };
  }

  // ---- enemies ----
  // Bees and owls patrol beside the path. They may lean into it only where the player can wait for a gap.
  function flyer(type, y, dir) {
    if (!seen.has(type) && !teaching) return null;
    const d = hard(y), tall = type === 'baykus' ? 1.8 : 1.2;
    const vertical = type === 'orumcek' ? between(1, 1.7) : 0;
    y = Math.min(y, last().y - tall - vertical - 0.1);
    const b = band(y - tall - vertical, y + tall + vertical);
    const range = type === 'ari' ? between(0.4, 0.6) : type === 'baykus' ? between(0.45, 0.7) : type === 'hayalet' ? 0.3 : 0;
    if (!isFinite(b.wide) || b.wide + 2 * range > 5.4) return null;
    const lean = b.calm || type === 'orumcek' ? 0 : lerp(0.08, 0.25, d);
    const gap = type === 'orumcek' ? 0.06 : type === 'hayalet' ? 0.8 : range - lean;
    const theta = dir > 0 ? b.hi + gap : b.lo - gap;
    for (const q of S.near) {        // keep off detours that give no time to wait
      if (!canWait(q.type) && y + vertical + tall > q.y && y - vertical < q.y + 4.2
        && Math.abs(wrapAngle((q.theta0 ?? q.theta) - theta)) < range + 0.2 + half(q.w) * 0.65 + (q.radius || 0) / ORBIT_R) return null;
    }
    const speed = type === 'ari' ? lerp(1.0, 1.45, d) : type === 'baykus' ? lerp(0.65, 0.95, d) : type === 'orumcek' ? lerp(0.9, 1.4, d) : lerp(0.5, 0.8, d);
    return enemy(type, theta, y, vertical || range, speed, type === 'orumcek' ? { y0: y } : null);
  }
  // Someone living on a detour platform; never in the way of the main path.
  function tenant(p, type) {
    if (!p || !seen.has(type) && !teaching) return null;
    const walks = type === 'salyangoz' || type === 'penguen';
    const b = band(p.y - 0.4, p.y + 1), body = 0.7 / ORBIT_R, mid = (b.lo + b.hi) / 2;
    const range = walks ? Math.max(0, half(p.w) - 0.5 / ORBIT_R) : 0;
    const at = wrapAngle(p.theta - mid) + mid;
    if (at - range - body < b.hi && at + range + body > b.lo) return null;
    return enemy(type, p.theta, p.y, range, type === 'penguen' ? 2 : walks ? 0.9 : 1, { platformId: p.id });
  }
  const anyFlyer = (y, dir) => { const list = FLYERS[seasonId()].filter((t) => seen.has(t)); return list.length ? flyer(oneOf(list), y, dir) : null; };

  // ---- the set pieces ----
  // run() returns false when something essential did not fit. h = rough height, heat = tension, needs = what must be known already,
  // teach = what it introduces (then everything else in it stays plain; foes allows its own enemy).
  const PIECES = {
    // -- plain climbing, always with a twist
    meadow: { h: 13, heat: 0, only: true, run() {
      const dir = sign();
      for (const t of [0.5, 0.8, 0.9, -0.6, -0.9, -0.7, 0.8]) M(dir * t, 0.3, 'dal', { seeds: 2 });
      shape('arrow', last().theta, last().y + 1.4);
    } },
    spiral: { h: 11, heat: 1, run() {
      const dir = sign(), n = int(5, 6);
      for (let i = 0; i < n; i++) M(dir * between(0.75, 1), 0.5, '', { seeds: i % 2 ? 4 : 0 });
      const ms = mains(), s = side(ms[1], -dir);
      if (s) { arc(ms[1], s, 3); loot(s); }
    } },
    zigzag: { h: 10, heat: 1, run() {
      let dir = sign();
      for (let i = 0; i < 5; i++, dir = -dir) M(dir * between(0.8, 1), between(0.4, 0.9), '', { seeds: i % 2 ? 3 : 0 });
      loot(side(mains()[2], dir));
      if (chance(0.6)) anyFlyer(mains()[3].y + 1, dir);
    } },
    stairs: { h: 10, heat: 1, run() {        // two one way, a long hop back
      const dir = sign();
      for (const t of [0.55, 0.55, -1, 0.55, -1]) M(dir * t, t < 0 ? 0.2 : 0.7, '', { seeds: t < 0 ? 4 : 0 });
      loot(side(mains()[2], dir));
      if (chance(0.5)) anyFlyer(mains()[3].y + 1.2, dir);
    } },
    picture: { h: 8, heat: 0, run() {        // a picture of seeds to jump through
      const p = M(sign() * 0.5, 0.3, 'dal', { w: 3 });
      strip(3, { turn: 0.35, type: 'dal' });
      shape({ bahar: 'heart', yaz: 'smile', sonbahar: 'leaf', kis: 'flake', yildiz: 'star' }[seasonId()], p.theta, p.y + 1.2);
    } },
    initial: { h: 7, heat: 0, needs: ['mantar'], run() {
      const p = M(sign() * 0.5, 0.3, 'dal', { w: 3.2 });
      strip(2, { turn: 0.4, type: 'dal' });
      shape(chance(0.5) ? 'F' : 'arrow', p.theta, p.y + 1.2);
      loot(side(p, sign()));
    } },
    garden: { h: 7, heat: 0, run() {         // breather
      const p = M(sign() * 0.5, 0.3, 'dal', { w: 3.4, row: 5 });
      M(sign() * 0.7, 0.4, 'dal', { seeds: 2 });
      M(sign() * 0.7, 0.4, 'dal');
      if (!S.heart && into(p.y) > 12) heart(p.theta, p.y + 1.6);
      loot(side(p, sign(), { type: 'dal' }));
    } },
    forkRich: { h: 11, heat: 1, needs: ['mantar'], run() {      // the plain way, or treats behind an animal
      const dir = sign();
      M(dir * 0.2, 0.4, 'dal', { w: 3 });
      M(dir * 0.9, 0.5); M(dir * 0.5, 0.5); M(-dir * 0.8, 0.5); M(-dir * 0.6, 0.5);
      const ms = mains();
      const a = side(ms[0], -dir, { must: true, strict: true, drop: 2.6, type: 'dal' });
      if (!a) return false;
      arc(ms[0], a, 4);
      const b = side(a, -dir, { must: true, w: 2.1 });
      if (b) { arc(a, b, 3); if (b.type === 'dal' || b.type === 'buz') chest(b); else loot(b); }
      if (!tenant(a, seasonId() === 'yaz' ? 'tukuren' : seasonId() === 'kis' ? 'penguen' : 'salyangoz')) loot(a);
      gold((b || a).theta - dir * 0.2, (b || a).y + 4.4);
    } },

    // -- mushrooms
    launch: { h: 11, heat: 0, teach: 'mantar', run() {
      const dir = sign();
      M(-dir * 0.6, 0.3, 'dal');
      const m = M(dir * 0.6, 0.4, 'mantar', { force: true });
      M(dir * between(0.5, 1), between(0.3, 0.8), 'dal', { w: 2.7 });
      column(m.theta, m.y + 2.2, 6);
      const catchA = side(m, -dir, { lo: 1.7, hi: 2.2, type: 'dal', drop: 2.6, must: true });
      if (catchA) row(catchA, 3);
      side(m, dir, { lo: 3.4, hi: 4.0, type: 'dal', drop: 2.6, must: true });
    } },
    mushroomSteps: { h: 17, heat: 1, needs: ['mantar', 'catlak'], run() {   // two launches in a row, with catches on both flights
      const dir = sign();
      M(dir * 0.5, 0.4);
      const a = M(-dir * 0.6, 0.4, 'mantar', { force: true });
      M(-dir * 0.8, 0.3, 'dal', { w: 2.4, seeds: 5 });
      const b = M(dir * 0.7, 0.4, 'mantar', { force: true });
      M(dir * 0.9, 0.3, 'dal', { w: 2.4, seeds: 5 });
      for (const m of [a, b]) {
        side(m, dir, { lo: 1.6, hi: 2.2, type: 'dal', drop: 2.6, must: true });
        side(m, -dir, { lo: 3.4, hi: 4.0, type: 'dal', drop: 2.6, must: true });
      }
      gold(b.theta - dir * 0.25, b.y + 8.6);
    } },

    // -- vines
    vineFirst: { h: 11, heat: 0, teach: 'sarmasik', run() {
      const dir = sign();
      strip(5, { type: 'dal', turn: 0.45 });
      const ms = mains(), y = ms[0].y + 1.1, h = ms[4].y - y + 0.4;
      const theta = beside(y, y + h, dir, 0);
      if (!vine(theta, y, h)) return false;
      column(theta, y + 1, Math.floor(h));
      chest(ms[3]);
    } },
    vineBees: { h: 13, heat: 2, needs: ['sarmasik', 'ari'], run() {
      const dir = sign();
      strip(6, { turn: 0.5 });
      const ms = mains(), y = ms[0].y + 1.2, h = ms[5].y - y + 0.3, theta = beside(y, y + h, dir, 0.05);
      if (!vine(theta, y, h)) return false;
      for (let i = 0; i < 6; i++) seed1(theta + (i % 2 ? 0.16 : -0.16), y + 1 + i * 1.4);
      for (const f of [0.35, 0.75]) if (y + h * f < last().y - 1.3) enemy('ari', theta + dir * between(0.5, 0.6), y + h * f, 0.42, 1.2);
      flyer('ari', ms[2].y + 1, -dir);
      gold(theta + dir * 0.35, y + h + 1.8);
    } },
    vineDuo: { h: 14, heat: 1, needs: ['sarmasik', 'catlak'], run() {        // from one vine to the next, treasure at the top
      const dir = sign();
      strip(6, { turn: 0.4 });
      const ms = mains(), y = ms[0].y + 1.2, x = beside(y, ms[5].y, dir, 0.02);
      if (!vine(x, y, 4.2)) return false;
      const y2 = y + 4.4, h2 = ms[5].y - y2 - 0.4, x2 = x + dir * 0.55;
      if (h2 < 2.5 || !exitOK(x2, y2 + h2) || !gadget('sarmasik', x2, y2, { h: h2 })) return false;
      column(x, y + 1, 4); column(x2, y2 + 0.8, 4);
      const p = isle(x2 + dir * 0.45, Math.min(cap(), ms[5].y - 0.1));
      if (p) chest(p);
      ring((x + x2) / 2, y2 + 0.4, 0.5, 6);
    } },

    // -- cracked logs
    crackRoom: { h: 9, heat: 0, teach: 'catlak', run() {
      const dir = sign();
      M(dir * 0.5, 0.4, 'dal');
      M(-dir * 0.8, 0.6, 'dal'); M(-dir * 0.5, 0.7, 'dal'); M(dir * 0.7, 0.6, 'dal');
      const room = side(mains()[0], dir, { must: true, strict: true, drop: 2.6, type: 'dal', w: 2.5, far: 0.1, lo: 1.45, hi: 1.7 });
      if (!room) return false;
      const lid = platform('catlak', room.theta, room.y + 2.05, 2.7);
      if (lid.y > last().y || overlaps(lid) || !rejoins(lid, 4.8)) return false;
      add(lid);
      column(lid.theta, lid.y + 0.8, 2);
      chest(room);
      seed1(room.theta - 0.2, room.y + 0.6); seed1(room.theta + 0.2, room.y + 0.6);
    } },
    crackTower: { h: 13, heat: 1, needs: ['catlak', 'salyangoz'], run() {    // smash through two lids
      const dir = sign();
      M(dir * 0.4, 0.4, 'dal');
      M(-dir * 0.7, 0.6); M(dir * 0.4, 0.6); M(-dir * 0.5, 0.6); M(dir * 0.6, 0.6); M(-dir * 0.4, 0.5);
      const room = side(mains()[0], dir, { must: true, strict: true, drop: 2.6, type: 'dal', w: 2.4, far: 0.15, lo: 1.45, hi: 1.7 });
      if (!room) return false;
      for (const k of [2.1, 4.2]) {
        const lid = platform('catlak', room.theta, room.y + k, 2.4);
        if (lid.y > last().y || overlaps(lid) || !rejoins(lid, 4.8)) return false;
        add(lid);
        row(lid, 3);
      }
      gold(room.theta, room.y + 0.9);
    } },
    crackShaft: { h: 11, heat: 1, needs: ['catlak'], run() {      // cracked logs on the path itself, a floor of loot under them
      let dir = sign();
      for (let i = 0; i < 5; i++, dir = -dir) M(dir * 0.75, 0.7, i % 2 ? 'catlak' : 'dal', { w: 2.4 });
      const ms = mains();
      loot(side(ms[0], wrapAngle(ms[1].theta - ms[0].theta) > 0 ? -1 : 1));
      loot(side(ms[2], wrapAngle(ms[3].theta - ms[2].theta) > 0 ? -1 : 1));
    } },

    // -- animals on ledges
    snailLedge: { h: 8, heat: 1, teach: 'salyangoz', foes: true, run() {
      const dir = sign();
      M(-dir * 0.5, 0.5, 'dal');
      M(dir * 0.5, 1, 'dal', { guard: 'salyangoz' });
      if (!guarded(last())) return false;
      M(-dir * 0.8, 0.5, 'dal', { seeds: 3 });
      M(dir * 0.7, 0.5, 'dal', { w: 2.7 });
      chest(last(), dir * 0.12);
    } },
    snailParade: { h: 12, heat: 2, needs: ['salyangoz', 'mantar', 'catlak'], run() {
      const dir = sign();
      M(-dir * 0.4, 0.6);
      M(dir * 0.5, 1, 'dal', { guard: 'salyangoz' });
      M(-dir * 0.7, 0.6, 'dal', { seeds: 3 }); M(-dir * 0.6, 0.6, 'dal');
      M(dir * 0.5, 1, 'dal', { guard: 'salyangoz' });
      M(-dir * 0.8, 0.5);
      const l = side(mains()[2], -dir, { type: 'dal', w: 2.9 });
      if (l) { tenant(l, 'salyangoz'); chest(l); }
    } },
    penguinLedge: { h: 8, heat: 1, teach: 'penguen', foes: true, run() {
      const dir = sign();
      M(-dir * 0.5, 0.6, 'dal');
      M(dir * 0.5, 1, 'buz', { guard: 'penguen' });
      if (!guarded(last())) return false;
      M(-dir * 0.8, 0.5, 'dal', { seeds: 3 });
      M(dir * 0.6, 0.5, 'dal', { row: 3 });
    } },
    penguinRink: { h: 12, heat: 2, needs: ['penguen', 'buz'], run() {
      const dir = sign();
      M(dir * 0.4, 0.5);
      M(dir * 0.5, 1, 'buz', { guard: 'penguen' });
      M(-dir * 0.8, 0.5, 'dal', { seeds: 3 });
      M(dir * 0.5, 0.6, 'buz');
      M(-dir * 0.5, 1, 'buz', { guard: 'penguen' });
      M(dir * 0.8, 0.4, '', { seeds: 3 });
      const l = side(mains()[2], -dir, { type: 'buz', w: 3 });
      if (l) { tenant(l, 'penguen'); loot(l); }
    } },
    thorns: { h: 11, heat: 2, teach: 'diken', foes: true, run() {            // prickly caterpillars: land on the free half
      const dir = sign();
      M(-dir * 0.6, 0.7);
      M(dir * 0.8, 1, seasonId() === 'kis' ? 'buz' : 'dal', { guard: 'diken' });
      if (!guarded(last())) return false;
      M(-dir * 0.8, 0.6, 'dal', { seeds: 3 }); M(-dir * 0.5, 0.7, 'dal');
      if (!teaching) M(-dir * 0.7, 1, 'dal', { guard: 'diken' });
      M(dir * 0.7, 0.4, 'dal', { seeds: 3 });
      loot(side(mains()[2], dir));
    } },

    // -- spring flowers
    trampoline: { h: 11, heat: 0, teach: 'yay', run() {      // slam it: the column leads to a golden acorn
      const dir = sign();
      const f = M(dir * 0.5, 0.3, 'yay', { w: 2.4, force: true });
      strip(4, { turn: 0.6, dir: -dir, type: '' });
      column(f.theta, f.y + 2, 7, 0.9);
      gold(f.theta, f.y + 9);
      loot(isle(f.theta + dir * 0.75, f.y + 6.6));
    } },
    flowerSky: { h: 13, heat: 1, needs: ['yay', 'fici'], run() {            // flowers up the side; each slam skips floors
      const dir = sign();
      strip(6, { turn: 0.45 });
      const a = side(mains()[0], dir, { type: 'yay', must: true, strict: true, drop: 2.6, w: 2 });
      if (!a) return false;
      const b = isle(a.theta + dir * 0.1, a.y + 7.6, 'yay', 2);
      column(a.theta, a.y + 1.6, 5);
      if (b) gold(b.theta, b.y + 5.5); else gold(a.theta, a.y + 9.2);
      const c = isle(a.theta + dir * 0.6, a.y + 5, 'dal', 2);
      if (c) chest(c);
    } },

    // -- barrels
    barrelFirst: { h: 13, heat: 0, teach: 'fici', run() {
      const dir = sign();
      strip(6, { turn: 0.5 });
      const ms = mains(), y = ms[0].y + 2, theta = beside(y - 1, y + 7, dir, 0.12);
      if (!barrel(theta, y)) return false;
      column(theta, y + 1.6, 7, 1);
      loot(isle(theta + dir * 0.35, ms[5].y - 0.5));
    } },
    barrelRelay: { h: 16, heat: 2, needs: ['fici', 'yay'], run() {
      const dir = sign();
      strip(8, { turn: 0.45 });
      const y = mains()[0].y + 1.8, theta = beside(y, last().y, dir, 0.12);
      if (!barrel(theta, y) || !barrel(theta + dir * 0.12, y + 5, true)) return false;
      const third = barrel(theta, y + 10, true);
      column(theta, y + 1.2, 3, 1.1); column(theta + dir * 0.06, y + 6.3, 3, 1.1);
      gold(theta + dir * 0.1, y + (third ? 15 : 11));
      const p = isle(theta + dir * 0.55, Math.min(last().y, y + 12));
      if (p) chest(p);
    } },
    barrelAim: { h: 12, heat: 1, needs: ['fici'], run() {        // two seed rings, left and right: choose the moment
      const dir = sign();
      strip(5, { turn: 0.5 });
      const y = mains()[0].y + 1.9, theta = beside(y - 1, y + 5, dir, 0.15);
      if (!barrel(theta, y)) return false;
      ring(theta - 0.35, y + 5, 0.7, 8); ring(theta + 0.35, y + 5, 0.7, 8);
      gold(theta + dir * 0.5, y + 7.5);
      loot(isle(theta + dir * 0.6, y + 4.2));
    } },

    // -- ferris wheels
    wheelFirst: { h: 13, heat: 1, teach: 'cark', run() {
      const dir = sign();
      strip(6, { turn: 0.4, type: '' });
      const w = wheel(mains()[2].y + 1.2, dir, 2.3, 5);
      if (!w) return false;
      ring(w.theta, w.y, 1.1, 8);
      gold(w.theta, w.y + w.r + 2.4);
    } },
    wheelTwin: { h: 17, heat: 2, needs: ['cark', 'hayalet'], run() {         // two wheels, one on each side of the path
      const dir = sign();
      strip(8, { turn: 0.45 });
      const ms = mains(), w = wheel(ms[2].y + 0.6, dir, 2.2, 4);
      if (!w) return false;
      const v = wheel(ms[5].y + 0.4, -dir, 2.4, 5);
      ring(w.theta, w.y, 1, 8);
      if (v) { ring(v.theta, v.y, 1, 8); gold(v.theta, v.y); } else gold(w.theta, w.y + 4.4);
      const p = isle(w.theta, w.y + w.r + 2.6);
      if (p) chest(p);
    } },

    // -- summer
    resinRun: { h: 9, heat: 1, teach: 'recine', run() {
      let dir = sign();
      for (const t of ['recine', 'dal', 'recine', 'dal', 'dal']) M((dir = -dir) * 0.8, 0.4, t, { seeds: t === 'dal' ? 3 : 0 });
      loot(side(mains()[1], dir));
      loot(side(mains()[3], -dir));
    } },
    carousel: { h: 11, heat: 1, teach: 'hareketli', run() {
      let dir = sign();
      for (const t of ['hareketli', 'dal', 'hareketli', 'dal', 'hareketli', 'dal']) M((dir = -dir) * 0.7, 0.4, t, { seeds: t === 'dal' ? 3 : 0 });
      loot(side(mains()[1], dir));
    } },
    beeGarden: { h: 12, heat: 2, teach: 'ari', foes: true, run() {
      const dir = sign();
      for (const t of [0.6, 0.6, -0.7, -0.7, 0.6, 0.6]) M(dir * t, 0.5, '', { seeds: t > 0 ? 2 : 0 });
      const ms = mains();
      const bee = flyer('ari', ms[1].y + 1.4, -dir) || flyer('ari', ms[2].y + 1.4, dir);
      if (!bee) return false;
      if (teaching) ring(bee.theta0, bee.y + 1.4, 0.6, 6);
      else { flyer('ari', ms[3].y + 1.5, dir); loot(side(ms[2], dir)); }
    } },
    spitterDuel: { h: 11, heat: 2, teach: 'tukuren', foes: true, run() {     // one on each side, the path runs between
      const dir = sign();
      for (const t of [0.4, -0.7, 0.7, -0.7, 0.6]) M(dir * t, 0.6, '', { seeds: 2 });
      const ms = mains();
      const p = side(ms[1], -dir, { type: 'dal', must: true, w: 1.8, far: 0.2 });
      if (!tenant(p, 'tukuren')) return false;
      if (teaching) { loot(side(ms[2], dir, { type: 'dal' })); return true; }
      tenant(side(ms[2], dir, { type: 'dal', must: true, w: 1.8, far: 0.2 }), 'tukuren');
      gold(p.theta, p.y + 4.3);
      return true;
    } },

    // -- autumn
    leafBridge: { h: 9, clean: true, heat: 1, teach: 'yaprak', run() {        // a level row of leaves: keep going
      const dir = sign(), a = M(-dir * 0.5, 0.5, 'dal', { w: 2.8 });
      for (let i = 0; i < 4; i++) M(dir * 1.2, 0, 'yaprak', { force: true, w: 2, up: i ? 0.45 : 1.6, near: 0.76, seeds: 3 });
      M(dir * 0.8, 0.3, 'dal', { w: 2.8 });
      M(-dir * 0.7, 0.5, 'dal');
      loot(side(a, -dir));
    } },
    leafFall: { h: 12, heat: 2, needs: ['yaprak', 'baykus'], run() {
      const dir = sign();
      for (let i = 0; i < 6; i++) M(dir * (i % 3 === 2 ? -0.9 : 0.7), 0.5, i % 3 === 2 ? 'dal' : 'yaprak', { seeds: 2 });
      flyer('baykus', mains()[3].y, -dir);
      loot(side(mains()[2], dir)); loot(side(mains()[2], -dir));
    } },
    owlWatch: { h: 11, heat: 2, teach: 'baykus', foes: true, run() {
      const dir = sign();
      for (const t of [0.5, -0.7, 0.6, -0.8, 0.7]) M(dir * t, 0.6, '', { seeds: 2 });
      const ms = mains();
      const o = flyer('baykus', ms[1].y + 1.6, dir) || flyer('baykus', ms[1].y + 1.6, -dir);
      if (!o) return false;
      gold(o.theta0 + Math.sign(o.theta0 - ms[1].theta) * 0.2, o.y + 2.2);
      if (!teaching) flyer('baykus', ms[3].y + 0.6, -dir);
    } },
    windHelix: { h: 13, heat: 0, teach: 'ruzgar', run() {
      const dir = sign(), w = 2;
      strip(6, { turn: 0.45, type: '' });
      const ms = mains(), y = ms[0].y + 0.8, h = ms[5].y - y - 0.8;
      const theta = beside(y, y + h, dir, w / 2 / ORBIT_R - 0.1);
      if (!wind(theta, y, h, w)) return false;
      helix(theta, y + 0.8, h - 0.8, 0.7, 14);
      loot(isle(theta + dir * 0.5, ms[5].y - 0.4));
    } },
    windTwins: { h: 15, heat: 1, needs: ['ruzgar', 'orumcek'], run() {       // hop from one draught into the other
      const dir = sign(), w = 1.8;
      strip(7, { turn: 0.4 });
      const ms = mains(), y = ms[0].y + 0.8, mid = ms[3].y, top = ms[6].y - 0.8;
      const a = beside(y, top, dir, 0.1), b = beside(y, top, -dir, 0.1);
      if (!wind(a, y, mid - y + 0.8, w) || !wind(b, mid - 0.4, top - mid + 0.4, w)) return false;
      helix(a, y + 0.8, mid - y, 0.6, 8); helix(b, mid + 0.4, top - mid, 0.6, 8);
      gold(b - dir * 0.3, top + 1.6);
      const p = isle(a + dir * 0.2, mid + 2.2);
      if (p) chest(p);
    } },
    spiderHall: { h: 13, heat: 2, teach: 'orumcek', foes: true, run() {      // straight up between hanging threads
      const dir = sign();
      strip(6, { turn: 0.4, seeds: 3, type: '' });
      const ms = mains();
      if (!flyer('orumcek', ms[2].y + 1, dir)) return false;
      if (!teaching) flyer('orumcek', ms[3].y + 1, -dir);
      loot(side(ms[3], teaching ? -dir : dir));
    } },

    // -- winter
    iceSlalom: { h: 10, heat: 1, teach: 'buz', run() {
      let dir = sign();
      for (let i = 0; i < 5; i++, dir = -dir) M(dir * 0.9, 0.3, 'buz', { seeds: i % 2 ? 4 : 0, w: teaching ? 2.9 : 0 });
      loot(side(mains()[2], dir)); loot(side(mains()[1], -dir));
    } },
    cloudStairs: { h: 14, heat: 0, teach: 'bulut', run() {       // long soft hops, one way round
      const dir = sign();
      M(-dir * 0.5, 0.4, 'dal');
      for (let i = 0; i < 4; i++) M(dir * 0.9, 1, 'bulut', { force: true, up: i ? 2.65 : 2, w: 2.2, seeds: 4 });
      M(dir * 0.6, 0.6, 'dal');
      loot(side(mains()[2], -dir, { type: 'bulut', must: true }));
    } },
    cloudLoft: { h: 12, heat: 1, needs: ['bulut', 'kovuk'], run() {          // a private stairway of clouds
      const dir = sign();
      strip(5, { turn: 0.6 });
      let c = side(mains()[0], dir, { type: 'bulut', must: true, strict: true, drop: 2.6 });
      if (!c) return false;
      for (let i = 0; i < 2; i++) { const n = side(c, dir, { type: 'bulut', must: true, lo: 2.2, hi: 2.8, drop: 4.8 }); if (!n) break; arc(c, n, 3); c = n; }
      gold(c.theta + dir * 0.2, c.y + 5.5);
    } },
    tunnel: { h: 17, heat: 1, teach: 'kovuk', run() {            // a door in the trunk skips the whole climb
      const dir = sign();
      const a = M(dir * 0.4, 0.4, 'dal', { w: 2.8 });
      for (const t of [0.7, 0.8, -0.8, 0.8, -0.7, -0.8]) M(dir * t, 0.6, '', { seeds: 2 });
      const end = M(dir * 0.5, 0.5, 'dal', { w: 3, row: 3 });
      const p = side(a, -dir, { type: 'dal', w: 2, must: true, strict: true, drop: 2.6 });
      if (!p || end.y - p.y < 11.7 || !door(p, end)) return false;
      if (!teaching) { anyFlyer(mains()[3].y + 1, dir); loot(side(mains()[4], dir)); }
    } },
    tunnelVault: { h: 17, heat: 1, needs: ['kovuk', 'penguen'], run() {      // the door hides on a detour and opens into a vault
      const dir = sign();
      strip(8, { turn: 0.5 });
      const ms = mains();
      const p = side(ms[0], dir, { type: 'dal', w: 1.9, must: true, strict: true, drop: 2.6 });
      const vault = p && isle(ms[7].theta - dir * 1.05, Math.min(cap() - 1, ms[7].y - 0.3), 'dal', 2.6);
      if (!vault || vault.y - p.y < 11.7 || !door(p, vault)) return false;
      chest(vault);
      gold(vault.theta - dir * 0.3, vault.y + 4.4);
      ring(vault.theta, vault.y + 2.2, 0.9, 8);
    } },

    // -- stars
    starRun: { h: 12, heat: 1, teach: 'yildiz', run() {
      const dir = sign();
      for (let i = 0; i < 6; i++) M(dir * Math.sin(1 + i) * 0.9, 0.5, i % 2 ? 'dal' : 'yildiz', { seeds: i % 2 ? 3 : 1 });
      loot(side(mains()[3], dir));
    } },
    constellation: { h: 13, heat: 2, needs: ['yildiz', 'hareketli'], run() {
      const dir = sign(), p = M(dir * 0.5, 0.4, 'dal', { w: 2.8 });
      shape('star', p.theta, p.y + 1.1);
      for (let i = 0; i < 5; i++) M(dir * (i % 2 ? -0.8 : 0.8), 0.6, i % 2 ? 'dal' : 'yildiz', { seeds: 2 });
      M(-dir * 0.7, 0.5, 'hareketli');
      loot(side(mains()[2], -dir)); loot(side(p, -dir));
    } },
    ghostDrift: { h: 11, heat: 2, teach: 'hayalet', foes: true, run() {
      const dir = sign();
      for (const t of [0.6, -0.6, 0.7, -0.7, 0.6]) M(dir * t, 0.6, '', { seeds: 2 });
      const ms = mains();
      if (!flyer('hayalet', ms[2].y + 1, dir)) return false;
      if (!teaching) flyer('hayalet', ms[3].y + 1, -dir);
      loot(side(ms[1], -dir));
    } },
  };
  // Pieces that feel at home in a season come up more often there; ONLY_HOME ones hardly anywhere else.
  const HOME = {
    bahar: ['launch', 'mushroomSteps', 'vineFirst', 'vineBees', 'vineDuo', 'crackRoom', 'crackTower', 'snailLedge', 'snailParade', 'garden'],
    yaz: ['trampoline', 'flowerSky', 'barrelFirst', 'barrelRelay', 'barrelAim', 'resinRun', 'carousel', 'beeGarden', 'spitterDuel', 'vineBees'],
    sonbahar: ['leafBridge', 'leafFall', 'owlWatch', 'windHelix', 'windTwins', 'spiderHall', 'crackShaft', 'crackTower', 'wheelFirst'],
    kis: ['iceSlalom', 'cloudStairs', 'cloudLoft', 'tunnel', 'tunnelVault', 'penguinLedge', 'penguinRink', 'thorns', 'windHelix'],
    yildiz: ['starRun', 'constellation', 'ghostDrift', 'wheelFirst', 'wheelTwin', 'barrelRelay', 'flowerSky', 'windTwins', 'cloudLoft', 'thorns'],
  };
  const ONLY_HOME = {
    iceSlalom: 'kis', penguinLedge: 'kis', penguinRink: 'kis', spiderHall: 'sonbahar', leafBridge: 'sonbahar', leafFall: 'sonbahar',
    owlWatch: 'sonbahar', ghostDrift: 'yildiz', starRun: 'yildiz', constellation: 'yildiz', resinRun: 'yaz', spitterDuel: 'yaz',
    snailLedge: 'bahar', snailParade: 'bahar',
  };
  // First loop: what each season introduces, one at a time.
  const LESSONS = [
    ['meadow', 'vineFirst', 'crackRoom', 'launch', 'snailLedge'],
    ['trampoline', 'beeGarden', 'barrelFirst', 'resinRun', 'spitterDuel'],
    ['leafBridge', 'windHelix', 'owlWatch', 'spiderHall', 'thorns'],
    ['iceSlalom', 'tunnel', 'penguinLedge', 'cloudStairs'],
    ['starRun', 'carousel', 'wheelFirst', 'ghostDrift'],
  ];

  function run(name, asLesson) {
    const P = PIECES[name], back = snapshot();
    from = S.path.length;
    teaching = asLesson && P.teach ? P : false;
    S.bad = false;
    const ok = P.run() !== false && !S.bad;
    if (ok) finish(P);
    teaching = false;
    if (!ok) { S = back; return false; }
    if (P.teach) seen.add(P.teach);
    recent.push(name);
    if (recent.length > 9) recent.shift();
    hot = P.heat;
    return true;
  }

  // After a piece: a few more detours, and whatever loot is overdue.
  function finish(P) {
    const ms = mains(), top = last().y;
    for (let i = 0; i < ms.length - 1; i++) {
      if (P.clean || ms[i].y < 10 || !chance(teaching ? 0.12 : 0.24)) continue;
      const dir = wrapAngle(ms[i + 1].theta - ms[i].theta) > 0 ? -1 : 1, s = side(ms[i], dir);
      if (s) { arc(ms[i], s, 2); loot(s); }
    }
    if (!teaching && P.heat && chance(lerp(0.15, 0.7, hard(top)))) anyFlyer(ms[ms.length >> 1].y + 1, sign());
    const free = ms.filter((m) => canWait(m.type) && m.type !== 'hareketli' && m.type !== 'catlak' && !guarded(m) && m.y < cap() - 1.3);
    if (!free.length) return;
    if (top > S.chestY + 5) {
      const base = ms.find((m) => m.y >= S.chestY - 4 && !guarded(m) && m !== last());
      const s = base && side(base, sign(), { type: 'dal', must: true });
      if (s) chest(s); else { const m = oneOf(free); chest(m, sign() * half(m.w) * 0.5); }
    }
    if (top > S.powerY + 4) { const m = oneOf(free); power(m.theta, m.y + 1.2); }
    if (!S.heart && into(top) > S.heartAt + 4) { const m = free[0]; heart(m.theta + sign() * 0.3, m.y + 2.6); }
    const want = into(top) > 28 ? 2 : into(top) > 16 ? 1 : 0;
    for (const m of free) if (S.golds < want && m.y + 4.6 < cap()) gold(m.theta + sign() * 0.35, m.y + 4.6);   // needs the air jump
  }

  function choose() {
    const id = seasonId(), y = last().y, room = arenaY(season) - 1.5 - y;
    const w = {};
    for (const name in PIECES) {
      const P = PIECES[name];
      if (P.only || P.h > room + 1 || recent.includes(name)) continue;
      if (P.teach && !seen.has(P.teach) || P.needs && P.needs.some((n) => !seen.has(n))) continue;
      if (ONLY_HOME[name] && ONLY_HOME[name] !== id && !(loop() && chance(0.15))) continue;
      if (P.heat === 2 && y < 45) continue;
      let k = HOME[id].includes(name) ? 3 : ONLY_HOME[name] ? 1 : 0.6;
      if (hot === 2) k *= [2.5, 1, 0.3][P.heat];           // breathe out after a tense one
      else if (hot === 0) k *= [0.3, 1, 1 + hard(y)][P.heat];
      w[name] = k;
    }
    return pick(w);
  }

  function nextPiece() {
    const goal = arenaY(season) - 1.95, left = goal - last().y;
    for (let i = 0; i < lessons.length; i++) {
      if (PIECES[lessons[i]].h > left + 1.5) continue;
      for (let k = 0; k < 6; k++) if (run(lessons[i], true)) { lessons.splice(i, 1); return; }
    }
    if (left > 7) for (let k = 0; k < 10; k++) { const name = choose(); if (name && run(name, false)) return; }
    // Too little room for a piece: plain steps up to the ring.
    from = S.path.length;
    if (left > 0.5 || last().type === 'recine') {
      const n = Math.max(1, Math.ceil((left - 0.4) / 2.2));
      let dir = sign();
      for (let i = 0; i < Math.min(n, 3); i++, dir = -dir) M(dir * 0.6, 0.5, 'dal', { up: clamp(left / n, 1.4, 2.3), w: i === n - 1 ? 3.2 : 2.6, seeds: 2, force: true });
      finish({ heat: 0 });
      return;
    }
    arena();
  }

  // The boss ring, a few perches, then nothing until the next season's first branch.
  function arena() {
    const n = season, y = arenaY(n), theta = last().theta;
    const floor = add(platform('halka', theta, y, TAU * ORBIT_R));
    S.path.push(floor);
    const low = int(2, 3), high = int(2, 3), base = theta + Math.PI / low, turn = sign() * 0.8;
    for (let i = 0; i < low; i++) add(platform('dal', base + i * TAU / low, y + between(2.1, 2.3), 2.4));
    for (let i = 0; i < high; i++) add(platform('dal', base + (i % low) * TAU / low + (i >= low ? -turn : turn), y + 4.3 + (i % 2) * 0.3, 2.1));
    if (chance(0.6)) add(platform('dal', base + turn * 0.06, y + 6.6, 1.9));
    season = n + 1;
    const start = add(platform('dal', theta, season * SEASON_H, 3.6));
    S.path.push(start);
    row(start, 5);
    // exitTheta/exitY: the next season's first branch, so the wind can rise right under it.
    level.arenas.push({ n, y, boss: BOSSES[n % BOSSES.length], state: 'wait', theta, exitTheta: theta, exitY: start.y });
    Object.assign(S, { sinceStart: 0, golds: 0, heart: false, heartAt: between(12, 36), leaves: 0 });
    hot = 2;
    if (season < LESSONS.length) lessons = lessons.concat(shuffled(LESSONS[season]));
  }
  function shuffled(list) {       // the first one stays first
    const l = list.slice();
    for (let i = l.length - 1; i > 1; i--) { const j = 1 + Math.floor(rng() * i); [l[i], l[j]] = [l[j], l[i]]; }
    return l;
  }

  // ---- public ----
  function flush() {
    for (const kind of KINDS) {
      const list = S[kind];
      if (!list.length) continue;
      list.sort((p, q) => p.y - q.y || p.id - q.id);
      let n = 0;
      while (n < list.length && list[n].y <= limit) level[kind].push(list[n++]);
      if (n) S[kind] = list.slice(n);
    }
  }
  function generate(untilY) {
    while (limit < untilY) {
      nextPiece();
      if (S.path.length > HISTORY) S.path = S.path.slice(-HISTORY);
      limit = last().y;                         // everything later starts above this
      flush();
    }
  }
  const topOf = (o) => (o.radius ? o.y0 + o.radius : Math.max(o.y + (o.h || 0), o.exitY || 0));
  function prune(belowY) {
    for (const kind of KINDS) {
      const list = level[kind];
      let n = 0;
      for (let i = 0; i < list.length; i++) if (topOf(list[i]) >= belowY) list[n++] = list[i];
      list.length = n;
    }
  }

  S.path.push(add(platform('dal', 0, 0, 3)));
  lessons = LESSONS[0].slice();
  generate(14);
  return level;
}
