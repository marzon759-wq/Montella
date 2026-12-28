import test from 'node:test';
import assert from 'node:assert/strict';
import { createLevel } from '../js/level.js';
import { ORBIT_R, GRAVITY, JUMP_V, BOOST_V, RESIN_V, SEASON_H, seasonNumber, wrapAngle } from '../js/config.js';

const TOP = 1500;
const build = (seed, top = TOP) => { const l = createLevel(seed); l.generate(top); return l; };

// ---- independent simulated player: 60 Hz, at most 1.3 rad/s. Strict on the target (feet centre on it),
// generous on everything that could get in the way (player.js lets the edge of the body land too) ----
const DT = 1 / 60, SPEED = 1.3;
const at = (p, t) => (p.type === 'hareketli' ? p.theta0 + Math.sin(t * p.moveSpeed + p.t0) * p.moveAmp : p.theta);
const solid = (p, t) => p.type !== 'yildiz' || (t + p.t0) % 3.2 < 2.2;
const V = { mantar: BOOST_V, recine: RESIN_V };
const WAITS = new Set(['dal', 'buz', 'recine', 'hareketli', 'mantar']);

function hitEnemy(enemies, th, y, t) {
  for (const e of enemies) {
    const eth = e.theta0 + Math.sin(t * e.speed + e.t0) * e.range;
    const bob = e.type === 'baykus' ? 0.6 : 0;
    if (Math.abs(wrapAngle(eth - th)) * ORBIT_R < 0.7 && y < e.y + 0.7 + bob && y + 0.9 > e.y - bob) return true;
  }
  return false;
}
// Where to aim on q: the centre, or the free side of a caterpillar.
function aim(q, enemies) {
  const s = enemies.find((e) => e.type === 'diken' && Math.abs(e.y - q.y) < 0.01 && Math.abs(wrapAngle(e.theta - q.theta)) * ORBIT_R < q.w / 2);
  return s ? -Math.sign(wrapAngle(s.theta - q.theta)) * (0.45 / ORBIT_R) : 0;
}
function jump(p, q, start, t, plats, enemies, off) {
  let th = at(p, t) + start, y = p.y, vy = V[p.type] || JUMP_V;
  for (let i = 0; i < 150; i++) {
    t += DT; vy -= GRAVITY * DT;
    const ny = y + vy * DT, d = wrapAngle(at(q, t) + off - th);
    th += Math.max(-SPEED * DT, Math.min(SPEED * DT, d));
    if (hitEnemy(enemies, th, ny, t)) return null;
    if (vy < 0) for (const r of plats) {
      if (y >= r.y && ny < r.y && solid(r, t) && Math.abs(wrapAngle(at(r, t) - th)) * ORBIT_R <= r.w / 2 + (r === q ? 0 : 0.4)) return r;   // where it really came down
    }
    y = ny;
    if (y < q.y - 0.5 && vy < 0) return null;
  }
  return null;
}
// Aiming at q from p: the platform reached (q, or always the same one above p), or null. Must work whatever the
// arrival time; where bouncing in place is possible, waiting is allowed.
function edge(p, q, plats, enemies) {
  const v = V[p.type] || JUMP_V;
  if (q.y - p.y > v * v / (2 * GRAVITY)) return null;
  let to = null;
  const off = aim(q, enemies), own = aim(p, enemies), h = p.w / 2 / ORBIT_R * 0.6;
  for (const start of WAITS.has(p.type) ? [own] : [0, -h, h]) {
    for (let s = 0; s < 7; s++) {
      const t0 = 50 + s * 0.93;
      if (!WAITS.has(p.type)) {
        if (!solid(p, t0)) continue;
        const r = jump(p, q, start, t0, plats, enemies, off);
        if (!r || (to && r !== to) || (r !== q && r.y <= p.y)) return null;
        to = r;
        continue;
      }
      let ok = null;
      for (let k = 0; k < 9 && !(ok && (ok === q || ok.y > p.y)); k++) ok = jump(p, q, start, t0 + k * 2 * v / GRAVITY, plats, enemies, off);
      if (!ok || (to && ok !== to) || (ok !== q && ok.y <= p.y)) return null;
      to = ok;
    }
  }
  return to;
}

test('reachable from bottom to top, whatever the timing, without touching an enemy', () => {
  let all = 0, got = 0;
  for (let seed = 1; seed <= 30; seed++) {
    const { platforms: P, enemies: E } = build(seed * 7919);
    const ok = new Set([P[0]]);
    let best = 0;
    for (let i = 0; i < P.length; i++) {
      const p = P[i];
      if (!ok.has(p)) continue;
      best = p.y;
      const near = P.filter((r) => r.y > p.y - 1 && r.y < p.y + 9);
      const foes = E.filter((e) => e.y > p.y - 3 && e.y < p.y + 11);
      for (const q of near) {
        if (q.y <= p.y || ok.has(q)) continue;
        const r = edge(p, q, near, foes);
        if (r) ok.add(r);
      }
    }
    assert.ok(best > TOP - 9, `seed ${seed}: stuck at ${best}`);
    all += P.length; got += ok.size;
  }
  assert.ok(got / all > 0.93, `only ${got}/${all} platforms reachable`);
});

test('no dead ends: every platform leads somewhere higher or back down to one that does', () => {
  let bad = 0, all = 0;
  for (let seed = 1; seed <= 10; seed++) {
    const { platforms: P } = build(seed * 104729, 600);
    for (const p of P) {
      if (p.y > 580) continue;
      all++;
      const near = P.filter((r) => r.y > p.y - 4 && r.y < p.y + 9);
      if (!near.some((q) => q !== p && q.y > p.y - 3 && edge(p, q, near, []))) bad++;
    }
  }
  assert.equal(bad, 0, `${bad}/${all}`);
});

test('deterministic, also when generated in small pieces', () => {
  const a = build(42, 500), b = createLevel(42);
  for (let y = 0; y < 500; y += 0.7) b.generate(y);
  b.generate(500);
  for (const k of ['platforms', 'items', 'enemies']) assert.deepEqual(a[k], b[k]);
  assert.notDeepEqual(a.platforms, build(43, 500).platforms);
});

test('start, unique ids, ascending order, shapes', () => {
  for (let seed = 0; seed < 100; seed++) {
    const l = build(seed);
    const f = l.platforms[0];
    assert.deepEqual([f.type, f.theta, f.y, f.w], ['dal', 0, 0, 3]);
    const ids = new Set();
    for (const k of ['platforms', 'items', 'enemies']) {
      let y = -1;
      for (const o of l[k]) { assert.ok(o.y >= y, k); y = o.y; assert.ok(!ids.has(o.id)); ids.add(o.id); assert.ok(Number.isFinite(o.theta)); }
    }
    for (const p of l.platforms) {
      assert.ok(p.w >= 1.5 && p.broken === false && p.visible === true && p.landedAt === -1);
      if (p.type === 'hareketli') assert.ok(p.theta0 === p.theta && p.moveAmp > 0 && p.moveSpeed > 0 && p.t0 >= 0);
      if (p.y < 25) assert.ok(['dal', 'mantar'].includes(p.type));
    }
  }
});

test('density: 5-9 platforms in a 14-unit window, never empty', () => {
  let sum = 0, n = 0, inside = 0;
  for (let seed = 0; seed < 60; seed++) {
    const { platforms: P } = build(seed);
    for (let y = 0; y < TOP - 14; y += 3.5) {
      const c = P.filter((p) => p.y >= y && p.y < y + 14).length;
      assert.ok(c >= 4 && c <= 11, `seed ${seed} y ${y}: ${c}`);
      sum += c; n++; if (c >= 5 && c <= 9) inside++;
    }
  }
  assert.ok(sum / n > 6 && sum / n < 8.8, `mean ${sum / n}`);
  assert.ok(inside / n > 0.9, `inside ${inside / n}`);
});

test('platforms do not overlap', () => {
  for (let seed = 0; seed < 60; seed++) {
    const { platforms: P } = build(seed);
    for (let i = 0; i < P.length; i++) for (let j = i + 1; j < P.length && P[j].y - P[i].y < 1.3; j++) {
      const a = P[i], b = P[j];
      const gap = Math.abs(wrapAngle(a.theta - b.theta)) - (a.w + b.w) / 2 / ORBIT_R - (a.moveAmp || 0) - (b.moveAmp || 0);
      assert.ok(gap > 0, `seed ${seed} y ${a.y} ${a.type}/${b.type}`);
    }
  }
});

test('enemies: none low down, caterpillars leave room; power-ups and seasons', () => {
  let powers = 0; const kinds = {}, foes = {};
  for (let seed = 0; seed < 60; seed++) {
    const l = build(seed);
    for (const e of l.enemies) {
      assert.ok(e.y > 40);
      foes[e.type] = (foes[e.type] || 0) + 1;
      if (e.type !== 'diken') continue;
      const p = l.platforms.find((q) => q.y === e.y);
      const off = Math.abs(e.theta - p.theta) * ORBIT_R;
      assert.ok(p && off < p.w / 2 && p.w / 2 + off - 0.4 >= 1.4);
    }
    for (const i of l.items) if (i.type !== 'tohum') { powers++; kinds[i.type] = 1; }
    for (let n = 1; n < 20; n++) {
      const p = l.platforms.find((q) => q.y >= n * SEASON_H && q.w === 3.6);
      assert.ok(p && p.type === 'dal' && p.y < n * SEASON_H + 6.5 && seasonNumber(p.y) === n);
    }
  }
  const every = 60 * TOP / powers;
  assert.ok(every > 38 && every < 54, `a power-up every ${every}`);
  assert.equal(Object.keys(kinds).length, 3);
  assert.equal(Object.keys(foes).length, 3);
});

test('prune drops only what is below; per-frame use is cheap', () => {
  const l = createLevel(5), keep = l.platforms;
  const t = performance.now();
  for (let y = 0; y < 3000; y += 0.1) { l.generate(y + 40); l.prune(y - 16); }
  const ms = (performance.now() - t) / 30000;
  assert.equal(l.platforms, keep);
  assert.ok(l.platforms[0].y >= 2983.8 && l.platforms.length < 60);
  assert.ok(ms < 0.2, `${ms} ms per call`);
});
