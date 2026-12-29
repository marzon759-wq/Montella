import test from 'node:test';
import assert from 'node:assert/strict';
import { createBus, DUR, STOMP_V, ORBIT_R } from '../js/config.js';
import { createRules, resetRules, stepRules, noteSlam, moveEnemy, CHEST_SEEDS } from '../js/entity-rules.js';

const DT = 1 / 60;
function setup({ items = [], enemies = [], player = {} } = {}) {
  const bus = createBus(), log = [], knocked = [];
  for (const n of ['collect', 'power', 'stomp', 'hit', 'shieldBreak', 'chest']) bus.on(n, (d) => log.push({ n, ...d }));
  const p = { theta: 0, y: 0, vy: 5, alive: true, hp: 3, maxHp: 3, fever: 0, feverT: 0, mode: 'air', flyT: 0, magnetT: 0, shield: false, invulnT: 0, ...player };
  const s = createRules(), level = { items, enemies };
  return { p, s, level, log, knocked, step: (time = 0, dt = DT) => stepRules(s, level, p, time, dt, bus, { knock: (e, d) => knocked.push([e, d]) }) };
}
let id = 0;
const item = (type, theta = 0, y = 0.45) => ({ id: ++id, type, theta, y, taken: false });
const enemy = (type, o = {}) => ({ id: ++id, type, theta: 0, y: 0.45, theta0: 0, range: 0, speed: 1, t0: 0, dead: false, ...o });
const names = (g) => g.log.map((l) => l.n);

test('seeds are collected once and combo counts within 1.6 s', () => {
  const g = setup({ items: [item('tohum')] }), wait = (t) => { for (; t > 0; t -= DT) g.step(); };
  g.step(); g.step();
  assert.equal(g.log.length, 1);
  wait(1.4); g.level.items.push(item('tohum')); g.step();
  wait(1.7); assert.equal(g.p.combo, 0); g.level.items.push(item('tohum')); g.step();
  assert.deepEqual(g.log.map((l) => l.combo), [1, 2, 1]);
  resetRules(g.s);
  g.level.items.push(item('tohum')); g.step(0);
  assert.equal(g.log[3].combo, 1);
});

test('item radius works across the angle seam, and out of reach is ignored', () => {
  const g = setup({ items: [item('tohum', -Math.PI + 0.05), item('tohum', 0)], player: { theta: Math.PI * 5 - 0.05 } });
  g.step();
  assert.deepEqual(g.level.items.map((i) => i.taken), [true, false]);
});

test('power-ups', () => {
  const g = setup({ items: [item('ucus'), item('kalkan'), item('miknatis')] });
  g.step();
  assert.equal(g.p.flyT, DUR.ucus); assert.equal(g.p.shield, true); assert.equal(g.p.magnetT, DUR.miknatis);
  assert.deepEqual(g.log.map((l) => l.type), ['ucus', 'kalkan', 'miknatis']);
});

test('magnet pulls near seeds only, and catches a seed while the player climbs', () => {
  const near = item('tohum', 3.5 / ORBIT_R), far = item('tohum', 6 / ORBIT_R), pow = item('kalkan', 2 / ORBIT_R);
  const g = setup({ items: [near, far, pow], player: { magnetT: 9 } });
  for (let i = 0; i < 90; i++) { g.p.y += 8 * DT; g.step(i * DT); }
  assert.equal(near.taken, true); assert.equal(far.taken, false);
  assert.equal(far.theta, 6 / ORBIT_R); assert.equal(pow.theta, 2 / ORBIT_R);
  const h = setup({ items: [item('tohum', 2 / ORBIT_R)] });
  for (let i = 0; i < 60; i++) h.step(i * DT);
  assert.equal(h.level.items[0].theta, 2 / ORBIT_R);
});

test('stomp kills and bounces, even on a very fast fall', () => {
  for (const vy of [-3, -13, -30]) for (const dt of [1 / 60, 1 / 30]) for (let k = 0; k < 10; k++) {
    const g = setup({ enemies: [enemy('ari', { y: 0 })], player: { y: 2 + k * 0.07, vy } });
    for (let i = 0; i < 90 && !g.log.length; i++) { g.p.y += g.p.vy * dt; g.step(0, dt); }
    assert.deepEqual(names(g), ['stomp'], `vy ${vy} dt ${dt} k ${k}`);
    assert.equal(g.p.vy, STOMP_V); assert.equal(g.level.enemies[0].dead, true); assert.equal(g.p.airJumps, 1);
  }
});

test('rising into an enemy hits once; diken cannot be stomped', () => {
  const g = setup({ enemies: [enemy('ari')] });
  g.step(); g.step();
  assert.deepEqual(names(g), ['hit']); assert.equal(g.log[0].shielded, false);
  const h = setup({ enemies: [enemy('diken', { y: 0 })], player: { y: 0.05, vy: -5 } });
  h.step();
  assert.deepEqual(names(h), ['hit']);
  const below = setup({ enemies: [enemy('diken', { y: 0 })], player: { y: -0.4, vy: 5 } });
  below.step();
  assert.deepEqual(names(below), []);
});

test('shield absorbs one hit, then a moment of safety', () => {
  const g = setup({ enemies: [enemy('diken', { y: 0 })], player: { shield: true, vy: -4 } });
  g.step(); g.step();
  assert.deepEqual(names(g), ['hit', 'shieldBreak']);
  assert.equal(g.log[0].shielded, true); assert.equal(g.p.shield, false);
  assert.equal(g.p.invulnT, 1.2); assert.equal(g.p.vy, 11);
  g.p.invulnT = 0; g.step();
  assert.equal(g.log[2].shielded, false);
});

test('flying knocks bees away without touching vy, and passes over diken', () => {
  const g = setup({ enemies: [enemy('baykus'), enemy('diken', { y: 0 })], player: { flyT: 1, vy: 13 } });
  g.step();
  assert.deepEqual(names(g), ['stomp']); assert.equal(g.p.vy, 13);
  assert.equal(g.level.enemies[1].dead, false);
});

test('a dead player touches nothing; enemies still patrol around their base', () => {
  const ari = enemy('ari', { theta0: 1, range: 0.5, speed: 2 }), owl = enemy('baykus', { y: 5 });
  const g = setup({ items: [item('tohum')], enemies: [ari, owl, enemy('diken')], player: { alive: false } });
  let lo = 9, hi = -9;
  for (let t = 0; t < 20; t += 0.05) { g.step(t); lo = Math.min(lo, owl.y); hi = Math.max(hi, owl.y); }
  g.step(0.4);
  assert.equal(ari.theta, 1 + Math.sin(0.8) * 0.5);
  assert.ok(lo > 4.39 && lo < 4.45 && hi < 5.61 && hi > 5.55);
  assert.equal(g.log.length, 0);
});

test('fever doubles seeds and kills on touch; the meter only fills outside it', () => {
  const g = setup({ items: [item('tohum')], enemies: [enemy('diken', { y: 0 })], player: { feverT: 3, vy: 2 } });
  g.step();
  assert.deepEqual(names(g), ['collect', 'stomp']); assert.equal(g.log[0].value, 2); assert.equal(g.p.fever, 0);
  const h = setup({ items: [item('tohum'), item('altin')] }); h.step();
  assert.deepEqual(h.log.map((l) => l.value), [1, 10]); assert.ok(h.p.fever > 0.1);
});

test('heart heals, or pays 15 seeds when full', () => {
  const g = setup({ items: [item('kalp')], player: { hp: 1 } }); g.step();
  assert.equal(g.p.hp, 2); assert.deepEqual(names(g), ['power']);
  const h = setup({ items: [item('kalp')] }); h.step();
  assert.equal(h.log[0].value, 15);
});

test('slam: shock wave kills all near, opens the chest, and all loot comes home', () => {
  const near = enemy('diken', { theta: 1.5 / ORBIT_R, y: 0 }), far = enemy('diken', { theta: 2.4 / ORBIT_R, y: 0 });
  const c = item('sandik', -1.2 / ORBIT_R, 0), g = setup({ items: [c], enemies: [near, far] });
  g.step(); assert.equal(c.taken, false);
  noteSlam(g.s, { x: 0, y: 0, z: ORBIT_R }); g.step();
  assert.deepEqual(names(g), ['stomp', 'chest']); assert.equal(near.dead, true); assert.equal(far.dead, false);
  for (let i = 0; i < 240; i++) { g.p.y += 6 * DT; g.step(i * DT); }
  assert.equal(g.log.filter((l) => l.n === 'collect').length, CHEST_SEEDS);
});

test('stomped snail becomes a shell that clears its platform', () => {
  const home = { id: 9, theta: 0, y: 0, w: 6 }, sn = enemy('salyangoz', { theta: 0.05, theta0: 0.05, y: 0, platformId: 9 }), other = enemy('diken', { theta: 0.5, y: 0 });
  const g = setup({ enemies: [sn, other], player: { y: 0.6, vy: -8 } });
  g.level.platforms = [home];
  g.step(); assert.equal(sn.shell, true); assert.equal(sn.dead, false); assert.equal(g.p.vy, STOMP_V);
  g.p.y = 6;
  for (let i = 0; i < 180; i++) g.step(i * DT);
  assert.equal(other.dead, true); assert.equal(sn.dead, true);
});

test('spitter lobs one blob per cycle after a warning, and it hurts', () => {
  const e = enemy('tukuren', { theta: 3 / ORBIT_R, y: 0 }), g = setup({ enemies: [e], player: { y: 0 } });
  let warned = 0, shots = 0, was = false;
  for (let i = 0; i < 60 * 5; i++) { g.p.y = 0; g.step(i * DT); if (!g.log.length && e.charge > 0.5) warned++; const on = g.s.shots.some((b) => b.on); if (on && !was) shots++; was = on; }
  assert.ok(warned > 15); assert.equal(shots, 1); assert.equal(g.log[0].n, 'hit'); assert.equal(g.log[0].enemy, e);
});

test('faded ghost is harmless; penguin rests at both ends within its range', () => {
  const gh = enemy('hayalet', { t0: 4.3 }), g = setup({ enemies: [gh], player: { y: 0 } });
  g.step(0); assert.equal(g.log.length, 0);
  g.step(2.5); assert.equal(g.log[0].n, 'hit');
  const p = enemy('penguen', { range: 0.4, speed: 2 }); let still = 0, max = 0;
  for (let t = 0; t < 10; t += DT) { const a = p.theta; moveEnemy(p, t); if (Math.abs(p.theta - a) < 1e-6) still++; max = Math.max(max, Math.abs(p.theta)); }
  assert.ok(Math.abs(max - 0.4) < 1e-6 && still > 100);
});
