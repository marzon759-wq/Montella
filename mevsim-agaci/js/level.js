// Endless level generator. Pure: no Three.js, no DOM.
// A main path is laid step by step from patterns, always inside a jump envelope derived from the physics.
// Detours, enemies and power-ups are added a few steps later, once the path around them is known.
import { ORBIT_R, GRAVITY, JUMP_V, BOOST_V, RESIN_V, SEASON_H, SEASONS, clamp, lerp, wrapAngle, makeRng } from './config.js';

const SIDE_SPEED = 1.3;     // rad/s a relaxed thumb manages
const MIN_GAP = 1.35;       // vertical room between platforms that overlap sideways
const LOOKAHEAD = 5;        // main steps known before a step gets its extras
const HISTORY = 28;         // main steps remembered
const ENEMY_FROM = 44;
const MAX_IN_WINDOW = 8;    // platforms per 14 units before detours stop being added

const half = (w) => w / 2 / ORBIT_R;
const amp = (p) => p.moveAmp || 0;
const launchV = (type) => (type === 'mantar' ? BOOST_V : type === 'recine' ? RESIN_V : JUMP_V);
const apex = (type) => launchV(type) ** 2 / (2 * GRAVITY);
const maxRise = (type) => (type === 'mantar' ? 6.3 : type === 'recine' ? 1.5 : 2.5);
// Seconds from take-off until the feet come down through `rise`.
const airTime = (type, rise) => { const v = launchV(type); return (v + Math.sqrt(Math.max(0, v * v - 2 * GRAVITY * rise))) / GRAVITY; };
// Sideways angle a jump may ask for, centre to centre, at the worst phase of moving platforms.
function sideRoom(a, b, k) {
  const start = half(a.w) * (a.type === 'yaprak' || a.type === 'yildiz' ? 0.7 : 0.35); // no second bounce to line up
  return SIDE_SPEED * k * airTime(a.type, b.y - a.y) - start - amp(a) - amp(b) + half(b.w) * 0.6;
}
const canReach = (a, b, k) => b.y - a.y <= maxRise(a.type) && b.y - a.y > -3 && Math.abs(wrapAngle(b.theta - a.theta)) <= sideRoom(a, b, k);
const canWait = (type) => type === 'dal' || type === 'buz' || type === 'recine' || type === 'hareketli';

// Main path mix per season; mushrooms come from patterns.
const MIX = {
  bahar: { dal: 1 },
  yaz: { dal: 0.34, recine: 0.3, hareketli: 0.36 },
  sonbahar: { dal: 0.42, yaprak: 0.58 },
  kis: { dal: 0.35, buz: 0.65 },
  yildiz: { yildiz: 0.42, hareketli: 0.24, dal: 0.12, buz: 0.08, yaprak: 0.08, recine: 0.06 },
};
const LOOP_MIX = { dal: 0.2, recine: 0.15, hareketli: 0.25, yaprak: 0.2, buz: 0.2 };   // spice for later loops
const SIDE_MIX = {
  bahar: { dal: 0.45, mantar: 0.55 },
  yaz: { dal: 0.4, hareketli: 0.35, mantar: 0.25 },
  sonbahar: { yaprak: 0.55, dal: 0.25, mantar: 0.2 },
  kis: { buz: 0.55, dal: 0.25, mantar: 0.2 },
  yildiz: { yildiz: 0.45, hareketli: 0.3, mantar: 0.25 },
};
const ENEMIES = { bahar: ['ari'], yaz: ['ari'], sonbahar: ['baykus'], kis: ['diken', 'diken', 'baykus'], yildiz: ['ari', 'baykus', 'diken'] };

export function createLevel(seed) {
  const rng = makeRng(seed);
  const between = (a, b) => a + (b - a) * rng();
  const chance = (p) => rng() < p;
  const sign = () => (rng() < 0.5 ? -1 : 1);
  const pick = (weights) => {
    let sum = 0, last;
    for (const k in weights) sum += weights[k];
    let r = rng() * sum;
    for (const k in weights) { last = k; if ((r -= weights[k]) < 0) break; }
    return last;
  };

  const level = { platforms: [], items: [], enemies: [], generate, prune };
  const waiting = { platforms: [], items: [], enemies: [] };   // made, but something lower may still appear
  let nextId = 1;

  let path = [];               // latest main platforms
  let near = [];               // latest platforms of both kinds, for overlap tests
  let limit = -1;              // everything up to `limit` is final
  const plan = new WeakMap();  // main platform -> {side, dir, spiky}, kept off the shared objects
  let queue = [], lastPattern = '';
  let leaves = 0, topSeason = 0, sinceStart = 0;
  let powerY = between(17, 26), lastPower = '';
  let enemyY = ENEMY_FROM + between(0, 6);

  const seasonNo = (y) => Math.max(0, Math.floor(y / SEASON_H));
  const seasonId = (y) => SEASONS[seasonNo(y) % SEASONS.length].id;
  // 0 at the bottom, towards 1 with height; dips at each season start.
  function hard(y) {
    const base = 1 - Math.exp(-Math.max(0, y - 25) / 330);
    return base * (y < SEASON_H ? 1 : lerp(0.65, 1, Math.min(1, (y - seasonNo(y) * SEASON_H) / 25)));
  }

  // ---- building blocks ----
  function platform(type, theta, y, w) {
    const p = { id: 0, type, theta, y, w, broken: false, visible: true, landedAt: -1 };
    if (type === 'hareketli') {
      const d = hard(y);
      p.theta0 = theta;
      p.t0 = between(0, Math.PI * 2);
      p.moveAmp = between(0.2, lerp(0.3, 0.42, d));
      p.moveSpeed = between(0.8, lerp(1.0, 1.4, d));
    } else if (type === 'yildiz') p.t0 = between(0, 3.2);
    return p;
  }
  function add(p) { waiting.platforms.push(p); near.push(p); if (near.length > 60) near = near.slice(-44); }
  function item(type, theta, y) { waiting.items.push({ id: 0, type, theta, y, taken: false }); }
  function enemy(type, theta, y, range, speed) { waiting.enemies.push({ id: 0, type, theta, y, theta0: theta, range, speed, t0: between(0, Math.PI * 2), dead: false }); }

  // Seeds along the real jump curve from a to b.
  function arc(a, b, n) {
    const v = launchV(a.type), t = airTime(a.type, b.y - a.y), turn = wrapAngle(b.theta - a.theta);
    for (let i = 1; i <= n; i++) {
      const s = (i / (n + 1)) * t;
      item('tohum', a.theta + turn * (s / t), a.y + v * s - GRAVITY * s * s / 2 + 0.5);
    }
  }
  const column = (p, n) => { for (let i = 0; i < n; i++) item('tohum', p.theta, p.y + 2.2 + i * 0.95); };
  const row = (p, n) => { for (let i = 0; i < n; i++) item('tohum', p.theta + (i - (n - 1) / 2) * 0.15, p.y + 0.6); };
  function power(theta, y) {
    const w = { kalkan: 0.36, miknatis: 0.36, ucus: 0.28 };
    delete w[lastPower];
    lastPower = pick(w);
    item(lastPower, theta, y);
    powerY += between(36, 54);
  }

  // ---- patterns: each queues {turn: -1..1 of the comfortable gap, rise: 0..1, type?, w?, seeds?, side?} ----
  const PATTERNS = {
    spiral() {
      const dir = sign(), n = 4 + (rng() * 3 | 0), odd = chance(0.5) ? 1 : 0;
      for (let i = 0; i < n; i++) queue.push({ turn: dir * between(0.7, 0.95), rise: 0.5, seeds: i % 2 === odd ? 3 : 0, side: i === 2 && 'detour' });
    },
    zigzag() {
      let dir = sign();
      const n = 4 + (rng() * 3 | 0);
      for (let i = 0; i < n; i++, dir = -dir) queue.push({ turn: dir * between(0.75, 1), rise: between(0.4, 0.9), seeds: i % 3 === 1 ? 3 : 0, side: i === 1 && 'detour' });
    },
    wave() {
      const dir = sign(), off = between(0, 1);
      for (let i = 0; i < 6; i++) queue.push({ turn: dir * Math.sin(off + i * 1.05), rise: between(0.2, 0.7), seeds: i === 2 || i === 3 ? 2 : 0, side: i === 4 && 'detour' });
    },
    stairs() {          // two one way, a long hop back
      const dir = sign();
      for (const t of [0.55, 0.55, -1, 0.55, -1]) queue.push({ turn: dir * t, rise: t < 0 ? 0.2 : 0.7, seeds: t < 0 ? 4 : 0, side: t < 0 && 'detour' });
    },
    ladder() {          // nearly straight up, seeds between the rungs
      const dir = sign();
      for (let i = 0; i < 3; i++) queue.push({ turn: dir * (i % 2 ? -0.25 : 0.3), rise: 1, seeds: 2 });
      queue.push({ turn: dir, rise: 0.3, side: 'detour' });
    },
    launch() {          // mushroom with a seed column
      queue.push({ turn: sign() * 0.6, rise: 0.3 });
      queue.push({ turn: sign() * 0.6, rise: 0.4, type: 'mantar', side: 'launch' });
      queue.push({ turn: sign() * between(0.4, 1), rise: between(0.4, 1), type: 'dal', w: 0.5 });
    },
    fork() {            // plain way on one side, treats on the other
      const dir = sign();
      queue.push({ turn: 0.2 * dir, rise: 0.4, type: 'dal', w: 0.7, side: 'fork', dir: -dir });
      queue.push({ turn: 0.9 * dir, rise: 0.5 }, { turn: 0.4 * dir, rise: 0.5 }, { turn: -0.8 * dir, rise: 0.5 }, { turn: -0.6 * dir, rise: 0.5 });
    },
    rest() {            // breather
      queue.push({ turn: sign() * 0.5, rise: 0.3, type: 'dal', w: 0.9, row: 4 });
      queue.push({ turn: sign() * 0.7, rise: 0.5, side: 'detour' });
    },
    signature(id) {     // what the season is about
      let dir = sign();
      if (id === 'yaz') for (const type of ['recine', 'hareketli', 'recine', 'dal', 'hareketli']) queue.push({ type, turn: (dir = -dir) * 0.8, rise: 0.4, seeds: type === 'hareketli' ? 3 : 0 });
      else if (id === 'sonbahar') for (let i = 0; i < 6; i++) queue.push({ type: i % 4 === 3 ? 'dal' : 'yaprak', turn: dir * 0.75, rise: 0.4, seeds: 2 });
      else if (id === 'kis') for (let i = 0; i < 5; i++, dir = -dir) queue.push({ type: 'buz', turn: dir * 0.9, rise: 0.3, seeds: i % 2 ? 3 : 0 });
      else if (id === 'yildiz') for (let i = 0; i < 6; i++) queue.push({ type: i % 2 ? 'hareketli' : 'yildiz', turn: dir * Math.sin(1 + i) * 0.9, rise: 0.5, seeds: i % 2 ? 0 : 3 });
      else { PATTERNS.launch(); queue.push({ turn: dir, rise: 0.5, seeds: 3 }); }
    },
  };
  function choosePattern(y) {
    const id = seasonId(y);
    const w = y < 25
      ? { wave: 1, zigzag: 0.7, spiral: 0.7, rest: 0.5 }
      : { spiral: 1, zigzag: 0.9, wave: 0.8, stairs: 0.9, ladder: 0.5, launch: id === 'bahar' ? 2.2 : 0.7, fork: 1.1, rest: 0.4, signature: 1.2 };
    delete w[lastPattern];
    lastPattern = pick(w);
    PATTERNS[lastPattern](id);
  }

  // ---- main path ----
  function mainType(want, a, y) {
    const loop = Math.floor(seasonNo(y) / SEASONS.length);
    let type = want.type || pick(loop && chance(Math.min(0.4, 0.2 * loop)) ? LOOP_MIX : MIX[seasonId(y)]);
    if (y < 25) type = 'dal';
    if (type === 'mantar' && (a.type === 'mantar' || seasonNo(y + 6.5) !== seasonNo(y))) type = 'dal';
    if (type === 'yaprak' && leaves >= 2 + Math.round(hard(y) * 2)) type = 'dal';
    // A leaf or a blinking star gives no time to wait, so what follows it must simply be there.
    if (type === 'yildiz' && (a.type === 'yildiz' || a.type === 'yaprak')) type = 'dal';
    if (type === 'hareketli' && a.type === 'yaprak') type = 'dal';
    if (type === 'recine' && a.type === 'recine') type = 'dal';
    return type;
  }

  function step() {
    const a = path[path.length - 1];
    if (!queue.length) choosePattern(a.y);
    let want = queue.shift();
    const d = hard(a.y);
    let rise = lerp(lerp(1.6, 1.85, d), lerp(2.0, 2.45, d), clamp(want.rise + between(-0.15, 0.15), 0, 1));
    if (a.type === 'recine') rise = between(1.36, 1.5);
    if (a.type === 'mantar') rise = lerp(5.2, 6.2, want.rise);
    let y = a.y + rise;
    const n = seasonNo(y), fresh = n > topSeason;
    if (fresh) { topSeason = n; sinceStart = 0; queue = []; want = { turn: sign() * 0.5, rise: 0, type: 'dal', row: 5 }; } else sinceStart++;
    const type = mainType(want, a, y);
    let w = lerp(2.75, 1.85, d) * between(0.94, 1.08) * (type === 'buz' ? 1.12 : 1);
    if (type === 'mantar') w = Math.max(1.7, w * 0.8);
    if (want.w) w = Math.max(w, 2.2 + want.w);
    if (n && sinceStart < 3) w = Math.max(w, 2.6);
    if (fresh) w = 3.6;

    // Head room: jumping from two steps below must not touch a caterpillar's feet.
    const c = path[path.length - 2], clearHead = c ? c.y + apex(c.type) + 1.1 : Infinity;
    const spiky = a.y > ENEMY_FROM && y >= enemyY && !fresh && sinceStart > 2 && (type === 'dal' || type === 'buz') && a.type !== 'yaprak' && a.type !== 'mantar' && chance(0.6)
      && ENEMIES[seasonId(y)].includes('diken') && clearHead <= a.y + maxRise(a.type);
    if (spiky) y = Math.max(y, clearHead);
    if (spiky) w = Math.max(w, type === 'buz' ? 3.1 : 2.8);

    const p = platform(type, a.theta, y, w);
    const k = lerp(0.6, 0.82, d);
    let room = sideRoom(a, p, k);
    if (room < 0.15 && p.moveAmp) { p.moveAmp = 0.15; room = sideRoom(a, p, k); }
    if (plan.get(a).spiky) room -= 0.12;      // the player stands off centre there
    const reach = lerp(0.42, 1.0, d) * (a.type === 'mantar' ? 1.25 : 1);
    const turn = clamp(want.turn * reach, -Math.max(0, room), Math.max(0, room));
    p.theta = a.theta + turn;
    if (p.moveAmp) p.theta0 = p.theta;
    leaves = type === 'yaprak' ? leaves + 1 : 0;

    add(p);
    path.push(p);
    if (spiky) {        // on the far side, so the near side is the landing spot
      enemy('diken', p.theta + (turn < 0 ? -1 : 1) * half(w - 0.8), y, 0, 0);
      enemyY = y + enemyGap(y);
    }
    if (want.seeds) arc(a, p, want.seeds);
    if (want.row && !spiky) row(p, want.row);
    plan.set(p, { side: want.side, dir: want.dir, spiky });
    if (path.length > HISTORY) path.shift();
  }
  const enemyGap = (y) => lerp(17, 9, hard(y)) * between(0.85, 1.25);

  // ---- extras around main step i (LOOKAHEAD steps are known above it) ----
  function overlaps(p) {
    for (const q of near) {
      if (Math.abs(q.y - p.y) < MIN_GAP && Math.abs(wrapAngle(q.theta - p.theta)) < half(q.w + p.w) + amp(q) + amp(p) + 0.12) return true;
    }
    return false;
  }
  function crowded(y) {
    let n = 0;
    for (const q of near) if (Math.abs(q.y - y) < 7) n++;
    return n >= MAX_IN_WINDOW;
  }
  // Every detour must lead back to the main path.
  const rejoins = (p, drop) => path.some((m) => m.type !== 'yildiz' && !plan.get(m).spiky && m.y > p.y - drop && canReach(p, m, canWait(p.type) ? 0.75 : 0.62));
  // A mushroom must not fire the player into a caterpillar.
  const underSpikes = (p) => p.type === 'mantar' && path.some((m) => plan.get(m).spiky && m.y > p.y && m.y < p.y + 9.8 && Math.abs(wrapAngle(m.theta - p.theta)) < 0.95);

  function sidePlatform(from, dir, lowRise, highRise, forced) {
    if (crowded(from.y + lowRise)) return null;
    for (let i = 0; i < 10; i++) {
      const y = from.y + Math.min(maxRise(from.type), between(lowRise, highRise));
      let type = forced || pick(SIDE_MIX[seasonId(y)]);
      if (type === 'yildiz' && !canWait(from.type)) type = 'dal';
      const p = platform(type, 0, y, type === 'mantar' ? 1.6 : between(1.6, 2.1));
      p.theta = from.theta + (i > 5 && i % 2 ? -dir : dir) * between(0.55, 1.05);
      if (p.moveAmp) p.theta0 = p.theta;
      if (canReach(from, p, 0.8) && !overlaps(p) && !underSpikes(p) && rejoins(p, forced ? 2.5 : 1)) { add(p); return p; }
    }
    return null;
  }

  function extras(i) {
    const a = path[i], b = path[i + 1];
    const away = plan.get(a).dir || (wrapAngle(b.theta - a.theta) > 0 ? -1 : 1);
    if (plan.get(a).side === 'launch' && a.type === 'mantar') {
      column(a, 6);
      sidePlatform(a, away, 1.7, 2.2, 'dal');      // small catches beside the long flight
      sidePlatform(a, -away, 3.6, 4.2, 'dal');
    } else if (plan.get(a).side && a.y > 8 || a.y > 25 && chance(0.1)) {
      const s = sidePlatform(a, away, 1.5, 2.3);
      if (s) {
        arc(a, s, 3);
        const s2 = s.type !== 'mantar' && chance(plan.get(a).side === 'fork' ? 0.9 : 0.35) ? sidePlatform(s, away, 1.4, 2.2) : null;
        const end = s2 || s;
        if (s2) arc(s, s2, 3);
        if (a.y >= powerY) power(end.theta, end.y + 0.8);
        else if (end.type === 'mantar') column(end, 6);
        else row(end, 3);
      }
    }
    if (a.y > powerY + 7 && !plan.get(a).spiky) power(a.theta, a.y + 1);
    if (a.y >= enemyY) flyer(a, b);
  }

  // Bees and owls patrol beside the path. They may lean into it only where the player can wait for a gap.
  function flyer(a, b) {
    const y = a.y + between(1.5, 2.6), d = hard(y);
    const kinds = ENEMIES[seasonId(y)].filter((t) => t !== 'diken');
    if (y - seasonNo(y) * SEASON_H < 6) return;    // calm season start
    if (seasonId(y) === 'kis' && !chance(0.12)) return;
    const type = kinds[rng() * kinds.length | 0], reachY = type === 'baykus' ? 1.7 : 1.2;
    // Body widths, plus the landing spot where nobody can shuffle back to the middle.
    const room = (p) => amp(p) + (canWait(p.type) ? 0.24 : 0.19 + half(p.w) * 0.65);
    let lo = Infinity, hi = -Infinity, calm = false;
    for (let i = 0; i < path.length - 1; i++) {
      const m = path[i], n = path[i + 1], pm = room(m), pn = room(n);
      if (y < m.y - reachY || y > m.y + apex(m.type) + reachY) continue;
      lo = Math.min(lo, m.theta - pm, n.theta - pn);
      hi = Math.max(hi, m.theta + pm, n.theta + pn);
      if (!canWait(m.type)) calm = true;
    }
    const lean = calm ? 0 : lerp(0.08, 0.24, d);
    const range = type === 'ari' ? between(0.4, 0.6) : between(0.45, 0.7);
    if (hi - lo + 2 * range > 5.6) return;
    const dir = wrapAngle(b.theta - a.theta) > 0 ? 1 : -1;
    const theta = dir > 0 ? hi + range - lean : lo - range + lean;
    // Keep off detours that give no time to wait.
    for (const q of near) {
      if (!canWait(q.type) && y > q.y - reachY && y < q.y + 4.2 && Math.abs(wrapAngle(q.theta - theta)) < range + room(q)) return;
    }
    enemy(type, theta, y, range, type === 'ari' ? lerp(1.0, 1.45, d) : lerp(0.65, 0.95, d));
    enemyY = y + enemyGap(y);
  }

  // ---- public ----
  function flush(kind) {
    const from = waiting[kind];
    if (!from.length) return;
    from.sort((p, q) => p.y - q.y);
    let n = 0;
    while (n < from.length && from[n].y <= limit) {
      from[n].id = nextId++;
      level[kind].push(from[n++]);
    }
    if (n) from.splice(0, n);
  }
  function generate(untilY) {
    while (limit < untilY) {
      step();
      const i = path.length - 1 - LOOKAHEAD;
      if (i < 0) continue;
      extras(i);
      limit = path[i + 1].y;                      // later extras all start above this
      flush('platforms'); flush('items'); flush('enemies');
    }
  }
  function drop(list, belowY) {
    let n = 0;
    for (let i = 0; i < list.length; i++) if (list[i].y >= belowY) list[n++] = list[i];
    list.length = n;
  }
  function prune(belowY) {
    if (level.platforms.length && level.platforms[0].y < belowY) drop(level.platforms, belowY);
    drop(level.items, belowY);
    drop(level.enemies, belowY);
  }

  const first = platform('dal', 0, 0, 3);
  plan.set(first, {});
  add(first);
  path.push(first);
  generate(14);
  return level;
}
