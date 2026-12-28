import test from 'node:test';
import assert from 'node:assert/strict';
import { createPlayer, updatePlayer, updatePlatforms } from '../js/player.js';
import { createInput } from '../js/input.js';
import { ORBIT_R, PLAYER_HALF_W, DUR, FLY_V, JUMP_V, createBus } from '../js/config.js';

const plat = (o = {}) => ({ id: 1, type: 'dal', theta: 0, y: 0, w: 2, broken: false, visible: true, landedAt: -1, ...o });
function world(platforms, dt = 1 / 60) {
  const bus = createBus(), log = [], p = createPlayer();
  for (const n of ['land', 'break', 'powerEnd']) bus.on(n, (e) => log.push({ n, ...e }));
  const w = { p, log, time: 0, dt, count: (n) => log.filter((e) => e.n === n).length,
    run(sec, input = 0) {
      for (let i = Math.round(sec / dt); i > 0; i--) {
        w.time += dt;
        updatePlatforms(platforms, w.time);
        updatePlayer(p, typeof input === 'function' ? input(w.time) : input, platforms, w.time, dt, bus);
      }
      return w;
    } };
  return w;
}

test('jump height is about 3.25 at every frame rate, and it keeps bouncing', () => {
  for (const dt of [1 / 30, 1 / 60, 1 / 120]) {
    const w = world([plat()], dt).run(6);
    assert.ok(Math.abs(w.p.maxY - 3.25) < 0.06, `dt ${dt}: ${w.p.maxY}`);
    assert.ok(w.count('land') >= 5);
  }
});

test('mushroom boosts, resin holds back', () => {
  const peak = (type) => { const w = world([plat({ type })]).run(1.1); w.p.maxY = 0; return w.run(1).p.maxY; };
  assert.ok(peak('mantar') > 8);
  assert.ok(peak('recine') < 2.3);
});

test('landing at the edge is forgiving, but not endless', () => {
  const hit = (gap) => { const w = world([plat({ y: -1 })]); w.p.theta = (1 + gap) / ORBIT_R; return w.run(1.5).count('land') > 0; };
  assert.ok(hit(PLAYER_HALF_W));
  assert.ok(!hit(PLAYER_HALF_W + 0.2));
});

test('land event carries the world point and the kind', () => {
  const w = world([plat({ theta: 1 })]);
  w.p.theta = 1;
  w.run(1.1);
  const e = w.log[0];
  assert.equal(e.kind, 'dal');
  assert.ok(Math.abs(e.x - Math.sin(1) * ORBIT_R) < 1e-9 && e.y === 0 && Math.abs(e.z - Math.cos(1) * ORBIT_R) < 1e-9);
});

test('one-way: passes up through a platform and lands on top', () => {
  const w = world([plat(), plat({ id: 2, y: 2.5 })]).run(1);
  assert.equal(w.log[0].platform.id, 2);
});

test('no tunnelling at dt 1/30, also on moving platforms', () => {
  for (let i = 0; i < 60; i++) {
    const pls = [plat({ type: i % 2 ? 'hareketli' : 'dal', theta0: 0, moveAmp: 0.1, moveSpeed: 3, t0: i })];
    const w = world(pls, 1 / 30);
    w.p.y = 20 + i * 0.037; w.p.vy = -26;
    w.run(1.2);
    assert.ok(w.count('land') >= 1, `offset ${i}`);
  }
});

test('leaf bounces once, breaks once', () => {
  const w = world([plat({ type: 'yaprak' })]).run(3);
  assert.deepEqual(w.log.map((e) => e.n), ['land', 'break']);
  assert.ok(w.p.y < -3);
});

test('invisible star platform is not solid; the cycle is 2.2 s on, 1.0 s off', () => {
  const s = plat({ type: 'yildiz', t0: 0 });
  updatePlatforms([s], 2.1); assert.equal(s.visible, true);
  updatePlatforms([s], 2.3); assert.equal(s.visible, false);
  updatePlatforms([s], 3.3); assert.equal(s.visible, true);
  s.t0 = 2.5;
  assert.equal(world([s]).run(1.1).count('land'), 1, 'visible again when the player comes down');
  s.t0 = 1.5;
  assert.equal(world([s]).run(1.1).count('land'), 0);
});

test('fly climbs through platforms, then ends with a hop and safety', () => {
  const w = world([plat(), plat({ id: 2, y: 5 })]);
  w.p.flyT = DUR.ucus;
  w.run(1);
  assert.equal(w.p.vy, FLY_V);
  w.run(DUR.ucus - 1 + 0.05);
  assert.equal(w.count('land'), 0);
  assert.deepEqual(w.log.map((e) => e.type), ['ucus']);
  assert.ok(w.p.flyT === 0 && w.p.vy > 0 && w.p.vy < JUMP_V && w.p.invulnT > 0);
  w.run(1);
  assert.equal(w.p.invulnT, 0);
});

test('magnet expires once', () => {
  const w = world([plat()]);
  w.p.magnetT = 0.5;
  w.run(2);
  assert.deepEqual(w.log.filter((e) => e.n === 'powerEnd').map((e) => e.type), ['miknatis']);
});

test('ice keeps sliding, a branch does not, and a counter drag stops it', () => {
  const after = (type, counter = 0) => {
    const w = world([plat({ type, w: 100 })]);
    while (!w.count('land')) w.run(1 / 60, 0.02);
    const a = w.p.theta;
    w.run(0.2, counter / 12);
    w.run(1.3);
    return { moved: w.p.theta - a, p: w.p };
  };
  const ice = after('buz'), wood = after('dal');
  assert.ok(ice.p.onIce && !wood.p.onIce);
  assert.ok(ice.moved > 0.4, `slid ${ice.moved}`);
  assert.ok(wood.moved < 0.06, `slid ${wood.moved}`);
  assert.ok(ice.p.vtheta > 0.2, 'still sliding after the second landing');
  assert.ok(Math.abs(after('buz', -0.45).p.vtheta) < 0.05);
});

test('drag is 1:1, quick, and capped at 3 rad/s', () => {
  const w = world([plat({ w: 100 })]);
  w.run(1 / 60, 0.1);
  w.run(0.13);
  assert.ok(Math.abs(w.p.theta - 0.1) < 0.005, `${w.p.theta}`);
  const a = w.p.theta;
  w.run(1 / 60, 5);
  assert.ok(w.p.theta - a <= 3 / 60 + 1e-9);
});

test('landing works across the PI seam and after full turns', () => {
  const w = world([plat({ theta: Math.PI - 0.05 })]);
  w.p.theta = -Math.PI + 0.05 + Math.PI * 4;
  assert.ok(w.run(1.1).count('land') === 1);
});

test('dead player falls through everything and ignores input', () => {
  const w = world([plat()]);
  w.p.alive = false;
  w.run(2, 0.1);
  assert.ok(w.p.y < -5 && w.p.theta === 0 && w.log.length === 0);
});

test('input: full swipe is 2.6 rad, latest finger steers, keys and reset work', (t) => {
  let clock = 0;
  t.mock.method(performance, 'now', () => clock);
  const target = () => { const h = {}; return { h, addEventListener: (n, f) => { h[n] = f; } }; };
  const el = { ...target(), style: {}, clientWidth: 400, setPointerCapture() {} };
  globalThis.window = target();
  t.after(() => { delete globalThis.window; });
  const input = createInput(el);
  const ev = (type, pointerId, clientX) => el.h[type]({ type, pointerId, clientX, button: 0, cancelable: true, preventDefault() {} });
  const near = (a, b) => assert.ok(Math.abs(a - b) < 1e-9, `${a} vs ${b}`);
  ev('pointerdown', 1, 0); ev('pointermove', 1, 400);
  near(input.consume(), 2.6); near(input.consume(), 0);
  ev('pointerdown', 2, 100); ev('pointermove', 1, 300); near(input.consume(), 0);
  ev('pointermove', 2, 140); near(input.consume(), 0.26);
  ev('pointerup', 2, 140); ev('pointermove', 1, 340); near(input.consume(), 0.26);
  ev('pointermove', 1, 380); input.reset(); near(input.consume(), 0);
  window.h.keydown({ code: 'ArrowRight', preventDefault() {} });
  clock += 16; const first = input.consume();
  clock += 16; assert.ok(input.consume() > first && first > 0);
});
