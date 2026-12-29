import test from 'node:test';
import assert from 'node:assert/strict';
import { createLevel } from '../js/level.js';
import { ORBIT_R, GRAVITY, JUMP_V, BOOST_V, RESIN_V, SEASON_H, seasonNumber, wrapAngle, arenaY, ARENA_H, BOSSES } from '../js/config.js';

const TOP = 1500;
const build = (seed, top = TOP) => { const l = createLevel(seed); l.generate(top); return l; };

// ---- independent simulated player: 60 Hz, at most 1.3 rad/s. Strict on the target (feet centre on it),
// generous on everything that could get in the way (player.js lets the edge of the body land too) ----
const DT = 1 / 60, SPEED = 1.3;
const at = (p, t) => (p.type === 'cark' ? p.theta0 + Math.cos(p.t0 + t * p.moveSpeed) * p.radius / ORBIT_R : p.type === 'hareketli' ? p.theta0 + Math.sin(t * p.moveSpeed + p.t0) * p.moveAmp : p.theta);
const solid = (p, t) => p.type !== 'yildiz' || (t + p.t0) % 3.2 < 2.2;
const V = { mantar: BOOST_V, recine: RESIN_V, bulut: 15 };
const WAITS = new Set(['dal', 'buz', 'recine', 'hareketli', 'mantar', 'catlak', 'yay', 'bulut', 'halka']);
const WALKERS = new Set(['diken', 'salyangoz', 'penguen']);
const height = (p, t) => (p.type === 'cark' ? p.y0 + Math.sin(p.t0 + t * p.moveSpeed) * p.radius : p.y);
const free = (l) => l.arenas.map((a) => [a.y - 1, a.y + 18.1]);     // the stretch climbed by beating the boss, on the wind

function hitEnemy(enemies, th, y, t) {
  for (const e of enemies) {
    if (e.type === 'hayalet') continue;      // drifts and fades: not a fixed obstacle
    const swing = Math.sin(t * e.speed + e.t0) * e.range, hangs = e.type === 'orumcek';
    const eth = e.theta0 + (hangs ? 0 : swing), ey = e.y + (hangs ? swing : 0);
    const bob = e.type === 'baykus' ? 0.6 : 0;
    if (Math.abs(wrapAngle(eth - th)) * ORBIT_R < 0.7 && y < ey + 0.7 + bob && y + 0.9 > ey - bob) return true;
  }
  return false;
}
// Where to aim on q: the centre, or the free side of whoever lives there.
function aim(q, enemies) {
  const s = enemies.find((e) => WALKERS.has(e.type) && Math.abs(e.y - q.y) < 0.01 && Math.abs(wrapAngle(e.theta - q.theta)) * ORBIT_R < q.w / 2);
  return s ? -Math.sign(wrapAngle(s.theta - q.theta)) * ((s.type === 'diken' ? 0.45 : 1.25) / ORBIT_R) : 0;
}
function jump(p, q, start, t, plats, enemies, off) {
  let th = at(p, t) + start, y = p.y, vy = V[p.type] || JUMP_V;
  for (let i = 0; i < 150; i++) {
    t += DT; vy -= GRAVITY * DT;
    const ny = y + vy * DT, d = wrapAngle(at(q, t) + off - th);
    th += Math.max(-SPEED * DT, Math.min(SPEED * DT, d));
    if (hitEnemy(enemies, th, ny, t)) return null;
    if (vy < 0) for (const r of plats) {
      if (y >= height(r, t - DT) && ny < height(r, t) && solid(r, t) && Math.abs(wrapAngle(at(r, t) - th)) * ORBIT_R <= r.w / 2 + (r === q ? 0 : 0.4)) return r;   // where it really came down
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
  for (let seed = 1; seed <= 16; seed++) {
    const l = build(seed * 7919), { platforms: P, enemies: E } = l;
    const ok = new Set([P[0]]);
    let best = 0;
    for (let i = 0; i < P.length; i++) {
      const p = P[i];
      if (!ok.has(p)) continue;
      best = p.y;
      if (p.type === 'halka') { ok.add(P.find((q) => q.y === l.arenas.find((a) => a.y === p.y).exitY)); continue; }   // boss beaten
      if (p.type === 'cark') continue;                 // never needed
      const near = P.filter((r) => r.y > p.y - 1 && r.y < p.y + 9);
      const foes = E.filter((e) => e.y > p.y - 3 && e.y < p.y + 11);
      for (const q of near) {
        if (q.y <= p.y || ok.has(q)) continue;
        const r = edge(p, q, near, foes);
        if (r) ok.add(r);
      }
    }
    assert.ok(best > TOP - 21, `seed ${seed}: stuck at ${best}`);
    all += P.length; got += ok.size;
  }
  assert.ok(got / all > 0.8, `only ${got}/${all} platforms reachable`);
});

test('no dead ends: every platform leads somewhere higher or back down to one that does', () => {
  let bad = 0, all = 0;
  for (let seed = 1; seed <= 6; seed++) {
    const l = build(seed * 104729, 600), P = l.platforms, F = free(l);
    for (const p of P) {
      if (p.y > 580 || p.type === 'cark' || F.some((f) => p.y > f[0] && p.y < f[1] - 0.2)) continue;
      all++;
      const near = P.filter((r) => r.y > p.y - 5 && r.y < p.y + 9);
      if (!near.some((q) => q !== p && q.type !== 'cark' && q.y > p.y - 4 && edge(p, q, near, []))) bad++;
    }
  }
  assert.equal(bad, 0, `${bad}/${all}`);
});

test('deterministic, also when generated in small pieces', () => {
  const a = build(42, 500), b = createLevel(42);
  for (let y = 0; y < 500; y += 0.7) b.generate(y);
  b.generate(500);
  for (const k of ['platforms', 'items', 'enemies', 'gadgets']) assert.deepEqual(a[k], b[k]);
  assert.notDeepEqual(a.platforms, build(43, 500).platforms);
});

test('start, unique ids, ascending order, shapes', () => {
  for (let seed = 0; seed < 100; seed++) {
    const l = build(seed);
    const f = l.platforms[0];
    assert.deepEqual([f.type, f.theta, f.y, f.w], ['dal', 0, 0, 3]);
    const ids = new Set();
    for (const k of ['platforms', 'items', 'enemies', 'gadgets']) {
      let y = -1;
      for (const o of l[k]) { assert.ok(o.y >= y, k); y = o.y; assert.ok(!ids.has(o.id)); ids.add(o.id); assert.ok(Number.isFinite(o.theta)); }
    }
    for (const p of l.platforms) {
      assert.ok(p.w >= 1.5 && p.broken === false && p.visible === true && p.landedAt === -1);
      if (p.type === 'hareketli') assert.ok(p.theta0 === p.theta && p.moveAmp > 0 && p.moveSpeed > 0 && p.t0 >= 0);
      if (p.y < 20) assert.equal(p.type, 'dal');
    }
  }
});

test('density: mostly 6-12 platforms in a 14-unit window, never empty', () => {
  let sum = 0, n = 0, inside = 0;
  for (let seed = 0; seed < 60; seed++) {
    const l = build(seed), P = l.platforms, F = free(l);
    for (let y = 0; y < TOP - 14; y += 3.5) {
      if (F.some((f) => y + 14 > f[0] && y < f[1])) continue;
      const c = P.filter((p) => p.y >= y && p.y < y + 14).length;
      assert.ok(c >= 5 && c <= 20, `seed ${seed} y ${y}: ${c}`);
      sum += c; n++; if (c >= 6 && c <= 12) inside++;
    }
  }
  assert.ok(sum / n > 7 && sum / n < 11, `mean ${sum / n}`);
  assert.ok(inside / n > 0.9, `inside ${inside / n}`);
});

test('platforms do not overlap', () => {
  for (let seed = 0; seed < 60; seed++) {
    const P = build(seed).platforms.filter((p) => p.type !== 'halka' && p.type !== 'cark');
    for (let i = 0; i < P.length; i++) for (let j = i + 1; j < P.length && P[j].y - P[i].y < 1.3; j++) {
      const a = P[i], b = P[j];
      const gap = Math.abs(wrapAngle(a.theta - b.theta)) - (a.w + b.w) / 2 / ORBIT_R - (a.moveAmp || 0) - (b.moveAmp || 0);
      assert.ok(gap > 0, `seed ${seed} y ${a.y} ${a.type}/${b.type}`);
    }
  }
});

test('seasons: arena, loot, enemies, new things one after another', () => {
  const NEED = {
    platforms: ['mantar', 'yaprak', 'buz', 'hareketli', 'recine', 'yildiz', 'catlak', 'yay', 'bulut', 'cark', 'halka'],
    enemies: ['ari', 'baykus', 'diken', 'salyangoz', 'tukuren', 'orumcek', 'penguen', 'hayalet'],
    gadgets: ['fici', 'sarmasik', 'ruzgar', 'kovuk'],
    items: ['altin', 'zaman', 'sandik', 'kalp', 'ucus', 'kalkan', 'miknatis'],
  };
  for (let seed = 0; seed < 60; seed++) {
    const l = build(seed), count = (type, a, b) => l.items.filter((i) => i.type === type && i.y >= a && i.y < b).length;
    for (const k in NEED) for (const t of NEED[k]) assert.ok(l[k].some((o) => o.type === t), `seed ${seed}: no ${t}`);
    assert.ok(l.gadgets[0].y > 12 && l.gadgets[0].y < 22, `first gadget at ${l.gadgets[0].y}`);
    for (const e of l.enemies) {
      assert.ok(e.y >= 30);
      if (e.platformId) assert.ok(l.platforms.some((p) => p.id === e.platformId && p.y === e.y));
    }
    for (const i of l.items) if (i.type === 'sandik') assert.ok(l.platforms.some((p) => p.y === i.y && Math.abs(p.theta - i.theta) * ORBIT_R < p.w / 2), 'chest stands on something');
    for (let n = 0; n < 20; n++) {
      const a = l.arenas[n], y = arenaY(n), top = y + ARENA_H + 1;
      assert.deepEqual([a.n, a.y, a.boss, a.state], [n, y, BOSSES[n % 5], 'wait']);
      const inside = l.platforms.filter((p) => p.y > y - 3 && p.y <= top);
      assert.equal(inside.filter((p) => p.type === 'halka' && p.y === y).length, 1);
      const above = inside.filter((p) => p.y > y);
      assert.ok(above.length >= 4 && above.length <= 7 && above.every((p) => p.y <= y + 8 && p.type === 'dal'));
      assert.ok(inside.every((p) => p.type !== 'cark'));
      for (const o of [...l.enemies, ...l.gadgets, ...l.items]) assert.ok(o.y + (o.h || 0) <= y - 3 || o.y > top, `${o.type} in arena`);
      const start = l.platforms.find((p) => p.y > y + 9);
      assert.deepEqual([start.type, start.y, start.w, start.theta], ['dal', (n + 1) * SEASON_H, 3.6, a.exitTheta]);
      const from = n * SEASON_H, gold = count('altin', from, from + SEASON_H), kalp = count('kalp', from, from + SEASON_H);
      assert.ok(gold >= 1 && gold <= 3, `seed ${seed} season ${n}: ${gold} gold`);
      assert.ok(kalp <= 1);
    }
    const chests = count('sandik', 0, 1400), powers = ['ucus', 'kalkan', 'miknatis', 'zaman'].reduce((k, t) => k + count(t, 0, 1400), 0);
    assert.ok(chests > 32 && chests < 60, `${chests} chests`);
    assert.ok(count('altin', 0, 1400) >= 38 && count('kalp', 0, 1400) >= 17 && powers > 22, `${count('altin', 0, 1400)} ${count('kalp', 0, 1400)} ${powers}`);
  }
});

test('gadgets let go of the player near a platform', () => {
  for (let seed = 0; seed < 60; seed++) {
    const l = build(seed);
    for (const g of l.gadgets) {
      const y = g.type === 'kovuk' ? g.exitY : g.y + (g.h || 0), th = g.exitTheta ?? g.theta;
      assert.ok(l.platforms.some((p) => p.y < y + 2.5 && p.y > y - 5 && Math.abs(wrapAngle((p.theta0 ?? p.theta) - th)) < 1.35), `seed ${seed} ${g.type} ${g.y}`);
      if (g.type === 'kovuk') assert.ok(g.exitY - g.y >= 11.9 && g.exitY - g.y < 18.5);
    }
  }
});

test('prune drops only what is below; per-frame use is cheap', () => {
  const l = createLevel(5), keep = l.platforms;
  const t = performance.now();
  for (let y = 0; y < 3000; y += 0.1) { l.generate(y + 40); l.prune(y - 16); }
  const ms = (performance.now() - t) / 30000;
  assert.equal(l.platforms, keep);
  assert.ok(l.platforms.every((p) => p.y + (p.radius ? 2 * p.radius : 0) >= 2983.8) && l.platforms.length < 90 && l.arenas.length > 40);
  assert.ok(ms < 0.3, `${ms} ms per call`);
});
