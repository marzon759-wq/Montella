import test from 'node:test';
import assert from 'node:assert/strict';
import { createBus, DUR, STOMP_V, ORBIT_R } from '../js/config.js';
import { createRules, resetRules, stepRules } from '../js/entity-rules.js';

const DT = 1 / 60;
function setup({ items = [], enemies = [], player = {} } = {}) {
  const bus = createBus(), log = [], knocked = [];
  for (const n of ['collect', 'power', 'stomp', 'hit', 'shieldBreak']) bus.on(n, (d) => log.push({ n, ...d }));
  const p = { theta: 0, y: 0, vy: 5, alive: true, flyT: 0, magnetT: 0, shield: false, invulnT: 0, ...player };
  const s = createRules(), level = { items, enemies };
  return { p, s, level, log, knocked, step: (time = 0, dt = DT) => stepRules(s, level, p, time, dt, bus, (e, d) => knocked.push([e, d])) };
}
let id = 0;
const item = (type, theta = 0, y = 0.45) => ({ id: ++id, type, theta, y, taken: false });
const enemy = (type, o = {}) => ({ id: ++id, type, theta: 0, y: 0.45, theta0: 0, range: 0, speed: 1, t0: 0, dead: false, ...o });
const names = (g) => g.log.map((l) => l.n);

test('seeds are collected once and combo counts within 1.6 s', () => {
  const g = setup({ items: [item('tohum')] });
  g.step(1); g.step(1.1);
  assert.equal(g.log.length, 1);
  g.level.items.push(item('tohum')); g.step(2.5);
  g.level.items.push(item('tohum')); g.step(4.2);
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
    assert.equal(g.p.vy, STOMP_V); assert.equal(g.level.enemies[0].dead, true); assert.equal(g.knocked.length, 1);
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
