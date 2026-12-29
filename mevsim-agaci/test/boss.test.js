import test from 'node:test';
import assert from 'node:assert/strict';
import * as P from '../js/player.js';
import { createFight, startFight, stepFight, stepBarrier, resetFight, fighting, beamDistance, SPECS, ATTACKS, INTRO, MIN_TELE } from '../js/boss-rules.js';
import { createLevel } from '../js/level.js';
import { ORBIT_R, ARENA_H, BOSSES, GRAVITY, JUMP_V, TAU, arenaY, createBus, makeRng, wrapAngle, clamp } from '../js/config.js';

const DT = 1 / 60;
// Same rules as player.js; used if that file has no hurt() yet.
const hurt = P.hurt || ((p, bus, enemy) => { if (p.invulnT > 0) return; p.hp--; p.invulnT = 1.8; p.vy = Math.max(p.vy, 10); bus.emit('hit', { enemy, shielded: false, hp: p.hp }); });

function world(n) {
  const y = arenaY(n), ring = { id: 1, type: 'halka', theta: 0, y, w: TAU * ORBIT_R, broken: false, visible: true, landedAt: -1 };
  const arena = { n, y, boss: BOSSES[n % 5], state: 'wait' };
  return { arena, level: { platforms: [ring], items: [], enemies: [], gadgets: [], arenas: [arena] } };
}
function newPlayer(y) { const p = P.createPlayer(); p.y = p.maxY = y; p.hp = 1e9; return p; }

// An average player: sees things 0.2 s late, moves imprecisely, sometimes doesn't bother.
function play(n, seed, { skill = 0.8, limit = 160 } = {}) {
  const { arena, level } = world(n), bus = createBus(), p = newPlayer(arena.y), b = createFight(), rng = makeRng(seed);
  let hits = 0, t = 0, goal = 0, think = 0, introHit = 0, last = null, teleT = 0, shortest = 9;
  const kinds = new Set();
  bus.on('hit', () => { hits++; if (b.state === 'intro') introHit++; });
  bus.on('bossAttack', (e) => kinds.add(e.kind));
  startFight(b, arena, p, bus);
  while (fighting(b) && t < limit) {
    t += DT;
    if ((think -= DT) <= 0) {
      think = 0.2;
      const d = wrapAngle(p.theta - b.theta);
      if (b.state === 'weak') goal = b.theta;
      else {
        goal = p.theta;
        let best = -1e9;
        if (rng() < skill) for (let k = -3; k <= 3; k++) {
          const c = p.theta + k * 0.28;
          let s = -Math.abs(k) * 0.3 + rng() * 0.6 - Math.max(0, 0.45 - Math.abs(wrapAngle(c - b.theta))) * (b.y < 2.5 ? 12 : 1);
          if (b.markT >= 0) s -= Math.max(0, 0.4 - Math.abs(wrapAngle(c - b.markTheta))) * 15;
          for (const h of b.hazards) if (h.on && h.type !== 'leke' && h.type !== 'dalga') s -= Math.max(0, 0.28 - Math.abs(wrapAngle(c - (h.type === 'kar' ? h.vt : h.theta)))) * 14;
          if (b.beam || b.beamWarn > 0) s -= Math.max(0, 0.6 - Math.abs(wrapAngle(c - b.beamTheta))) * 12;
          if (s > best) { best = s; goal = c; }
        }
      }
      goal += (rng() - 0.5) * 0.12;
    }
    // An air jump over a wave or a rushing boss, most of the time
    let action = null;
    const py = p.y - arena.y;
    if (p.vy < -5 && py < 1.6 && rng() < skill) for (const h of b.hazards) if (h.on && h.type === 'dalga' && Math.abs(wrapAngle(p.theta + p.vtheta * 0.1 - h.theta - h.vt * 0.15)) < 0.2) action = 'tap';
    if (b.state === 'act' && b.y < 1 && Math.abs(b.vt) > 0.8 && p.vy < 0 && py < 3 && Math.abs(wrapAngle(p.theta - b.theta)) < 0.55 && rng() < skill) action = 'tap';
    if (b.state === 'weak' && p.vy < 1 && py > 2.6 && Math.abs(wrapAngle(p.theta - b.theta)) < 0.2 && rng() < 0.02) action = 'slam';
    const drive = clamp(wrapAngle(goal - p.theta), -1.6 * DT, 1.6 * DT), before = p.y;
    P.updatePlayer(p, drive, level.platforms, t, DT, bus, level, action);
    stepBarrier(level, p, before, bus);
    stepFight(b, level, p, DT, bus, hurt);
    if (b.state === 'tele') teleT += DT; else { if (last === 'tele') shortest = Math.min(shortest, teleT); teleT = 0; }
    last = b.state;
    for (const v of [p.y, p.theta, b.y, b.theta]) assert.ok(Number.isFinite(v));
    assert.ok(p.y >= arena.y - 0.5 && p.y <= arena.y + ARENA_H);
  }
  return { t, hits, introHit, shortest, kinds, b, p, level, arena };
}

for (let n = 0; n < 5; n++) test(`${BOSSES[n]}: an average player wins in 25-80 s`, () => {
  let sum = 0, hits = 0, inTime = 0; const N = 40, times = [];
  for (let s = 0; s < N; s++) {
    const r = play(n, s * 71 + 5);
    assert.equal(r.arena.state, 'done', 'beaten');
    assert.equal(r.introHit, 0);
    assert.ok(r.shortest >= MIN_TELE - 0.02, `telegraph ${r.shortest}`);
    assert.ok(r.kinds.size >= 2);
    sum += r.t; hits += r.hits; times.push(r.t); if (r.t > 14 && r.t < 80) inTime++;
  }
  times.sort((a, b) => a - b);
  const mean = sum / N, h = hits / N;
  console.log(`  ${BOSSES[n]}: mean ${mean.toFixed(1)} s (${times[2].toFixed(0)}..${times[N - 3].toFixed(0)}), hits taken ${h.toFixed(2)}`);
  assert.ok(mean > 25 && mean < 80, `mean ${mean}`);
  assert.ok(inTime >= N * 0.9);
  assert.ok(h < 4, `too hard: ${h}`);
});

test('doing nothing gets punished', () => {
  for (let n = 0; n < 5; n++) {
    const { arena, level } = world(n), bus = createBus(), p = newPlayer(arena.y), b = createFight(); let hits = 0;
    bus.on('hit', () => hits++); startFight(b, arena, p, bus);
    for (let t = 0; t < 40 && fighting(b); t += DT) { P.updatePlayer(p, 0, level.platforms, t, DT, bus, level, null); stepFight(b, level, p, DT, bus, hurt); }
    assert.ok(hits >= 1, `${BOSSES[n]} never hits an idle player`);
  }
});

test('stomp = 1 and slam = 2 at any frame rate and fall speed; other states only bounce', () => {
  for (const id of BOSSES) for (const slam of [false, true]) for (const dt of [1 / 120, 1 / 60, 1 / 30]) for (let off = 0; off < 1; off += 0.13) {
    const n = BOSSES.indexOf(id), { arena, level } = world(n), bus = createBus(), p = newPlayer(arena.y), b = createFight();
    startFight(b, arena, p, bus);
    b.state = 'weak'; b.t = 0; b.dur = 99; b.y = 0; b.theta = 0;
    p.theta = (SPECS[id].hw + 0.35) / ORBIT_R * (off - 0.5) * 2; p.y = arena.y + 4 + off; p.vy = slam ? -30 : -1; p.slam = slam;
    b.prevY = p.y - arena.y; b.prevVy = p.vy;
    for (let i = 0; i < 60 && b.state === 'weak'; i++) {
      if (!slam) p.vy -= GRAVITY * dt;
      p.y += p.vy * dt;
      if (p.y <= arena.y) { p.y = arena.y; p.vy = JUMP_V; p.slam = false; }     // the floor may win the same step
      stepFight(b, level, p, dt, bus, hurt);
      if (p.vy > 0 && b.state === 'weak') break;
    }
    assert.equal(b.maxHp - b.hp, slam ? 2 : 1, `${id} slam=${slam} dt=${dt} off=${off}`);
    assert.ok(p.vy >= 13);
  }
  const { arena, level } = world(0), bus = createBus(), p = newPlayer(arena.y), b = createFight();
  startFight(b, arena, p, bus); b.state = 'idle'; b.t = 0; b.theta = p.theta; b.prevY = 3; b.prevVy = -5; p.vy = -5; p.y = arena.y + 2.3;
  stepFight(b, level, p, DT, bus, hurt);
  assert.equal(b.hp, 3); assert.ok(p.vy > 0);
});

test('winning leaves seeds, a heart and a wind column; the barrier holds until then', () => {
  const { arena, level } = world(1), bus = createBus(), p = newPlayer(arena.y); let bumps = 0;
  bus.on('barrierHit', () => bumps++);
  p.vy = 25; let y0 = p.y;
  for (let i = 0; i < 120; i++) { y0 = p.y; p.y += p.vy * DT; stepBarrier(level, p, y0, bus); assert.ok(p.y < arena.y + ARENA_H); }
  assert.equal(bumps, 1);
  const r = play(1, 3);
  assert.equal(r.level.items.filter((i) => i.type === 'kalp').length, 1);
  assert.ok(r.level.items.filter((i) => i.type === 'tohum').length >= 12);
  assert.ok(r.level.items.every((x, i, a) => !i || a[i - 1].y <= x.y));
  const g = r.level.gadgets[0];
  assert.equal(g.type, 'ruzgar'); assert.ok(g.y + g.h >= 140);
  r.p.y = arena.y + ARENA_H + 0.3;
  assert.equal(stepBarrier(r.level, r.p, r.p.y - 0.2, bus), null);
});

test('later loops have more hp; reset clears; every attack telegraphs', () => {
  const { arena } = world(6), bus = createBus(), b = createFight();
  startFight(b, arena, newPlayer(arena.y), bus);
  assert.equal(b.maxHp, 4); assert.equal(b.id, 'kralice');
  resetFight(b); assert.equal(b.state, 'off');
  for (const id of BOSSES) { assert.ok(new Set(SPECS[id].cycle).size >= 2); assert.ok(SPECS[id].cycle.some((k) => ATTACKS[k].weak)); for (const k of SPECS[id].cycle) assert.ok(ATTACKS[k].tele >= MIN_TELE); }
  assert.ok(INTRO >= 1.5);
  b.theta = 0; b.y = 4; b.beamTheta = 0.5; assert.ok(beamDistance(b, 0.5, 0) < 0.01);
});

test('after a win the seeds and the wind lead to the next season, from any side of the ring', () => {
  for (const seed of [1, 7, 42]) for (const n of [0, 1, 4]) for (const side of [0, 1.6, 3.1, -2.2]) {
    const level = createLevel(seed); level.generate(arenaY(n) + 60);
    const arena = level.arenas.find((a) => a.n === n), bus = createBus(), p = newPlayer(arena.y), b = createFight();
    p.theta = wrapAngle(arena.exitTheta + side); startFight(b, arena, p, bus);
    b.state = 'weak'; b.t = 0; b.dur = 9; b.y = 0; b.hp = 1; b.theta = p.theta; p.vy = -5; b.prevVy = -5; b.prevY = SPECS[b.id].weakTop + 0.05; p.y = arena.y + b.prevY - 0.1;
    const old = new Set(level.items); let exited = false, t = 0;
    bus.on('land', (e) => { if (e.platform.y >= arena.exitY - 0.01) exited = true; });
    for (; t < 25 && !exited; t += DT) {
      stepFight(b, level, p, DT, bus, hurt);
      assert.equal(arena.state, 'done');
      // follows the new seeds nearest to the wind's side, knows nothing else
      const g = level.gadgets.find((o) => o.type === 'ruzgar' && o.y === arena.y && o.w === 8);
      let goal = p.theta, best = 1e9;
      for (const i of level.items) { if (old.has(i) || i.type !== 'tohum' || i.taken) continue; const d = Math.hypot(wrapAngle(i.theta - p.theta) * ORBIT_R, i.y - p.y - 0.45); if (d < 0.9) i.taken = true; else if (d < best && i.y < arena.y + 2.1) { best = d; goal = i.theta; } }
      if (g && (best > 9 || p.y > arena.y + 4)) goal = g.theta;
      const before = p.y;
      P.updatePlatforms(level.platforms, t);
      P.updatePlayer(p, clamp(wrapAngle(goal - p.theta), -1.6 * DT, 1.6 * DT), level.platforms, t, DT, bus, level, null);
      stepBarrier(level, p, before, bus);
    }
    assert.ok(exited, `seed ${seed} arena ${n} side ${side}: at ${(p.y - arena.y).toFixed(1)} of ${(arena.exitY - arena.y).toFixed(1)}`);
  }
});
