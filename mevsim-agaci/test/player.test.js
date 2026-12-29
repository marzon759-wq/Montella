import test from 'node:test';
import assert from 'node:assert/strict';
import { createPlayer, updatePlayer, updatePlatforms, hurt, rescue, barrelAngle } from '../js/player.js';
import { createInput, startGesture, moveGesture, endGesture } from '../js/input.js';
import { ORBIT_R, PLAYER_HALF_W, DUR, FLY_V, JUMP_V, SLAM_V, WIND_V, TAU, createBus } from '../js/config.js';

const plat = (o = {}) => ({ id: 1, type: 'dal', theta: 0, y: 0, w: 2, broken: false, visible: true, landedAt: -1, ...o });
function world(platforms, dt = 1 / 60, gadgets, mods) {
  const bus = createBus(), log = [], p = createPlayer(mods);
  const level = gadgets && { gadgets };
  for (const n of ['land', 'break', 'powerEnd', 'airjump', 'slamStart', 'slamLand', 'fever', 'mode', 'barrelFire', 'hit', 'shieldBreak']) bus.on(n, (e) => log.push({ n, ...e }));
  const w = { p, log, bus, names: () => log.map((e) => e.n), time: 0, dt, count: (n) => log.filter((e) => e.n === n).length,
    run(sec, input = 0, action = null) {
      for (let i = Math.round(sec / dt); i > 0; i--) {
        w.time += dt;
        updatePlatforms(platforms, w.time);
        updatePlayer(p, typeof input === 'function' ? input(w.time) : input, platforms, w.time, dt, bus, level, action);
        action = null;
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

test('drag is 1:1, quick, and capped at 3.3 rad/s', () => {
  const w = world([plat({ w: 100 })]);
  w.run(1 / 60, 0.1);
  w.run(0.1);
  assert.ok(Math.abs(w.p.theta - 0.1) < 0.005, `${w.p.theta}`);
  const a = w.p.theta;
  w.run(1 / 60, 5);
  assert.ok(w.p.theta - a <= 3.3 / 60 + 1e-9);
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

test('air jump: once per landing, resets a fast fall, refilled by landing and by a stomp', () => {
  const w = world([plat({ y: -20 })]);
  w.run(1.2);
  assert.ok(w.p.vy < -10);
  w.run(1 / 60, 0, 'tap');
  assert.ok(w.p.vy > 10);
  w.run(0.5); w.run(1 / 60, 0, 'tap');
  assert.equal(w.count('airjump'), 1);
  w.p.vy = 14;                                  // entities.js: stomp
  w.run(0.5); w.run(1 / 60, 0, 'tap');
  assert.equal(w.count('airjump'), 2);
  while (!w.count('land')) w.run(1 / 60);
  assert.equal(w.p.airJumps, 1);
});

test('air jump: airV mod, and a tap right before landing leaves the bounce alone', () => {
  const w = world([plat()], 1 / 60, null, { airV: 15 });
  w.run(0.97, 0); w.run(1 / 60, 0, 'tap'); w.run(0.1);
  assert.equal(w.count('airjump'), 0);
  assert.equal(w.count('land'), 1);
  assert.equal(w.p.airJumps, 1);
  w.run(0.4); w.run(1 / 60, 0, 'tap');
  assert.ok(w.p.vy > 14);
});

test('a tap while still shooting up is buffered, not wasted', () => {
  const w = world([plat()]);
  w.run(1 / 60, 0, 'tap');
  assert.equal(w.count('airjump'), 0);
  w.run(0.12);
  assert.equal(w.count('airjump'), 1);
});

test('slam: hang, dive, higher bounce', () => {
  const w = world([plat({ w: 100 })]);
  w.run(0.4);
  const y = w.p.y;
  w.run(0.05, 0, 'slam');
  assert.equal(w.p.y, y);
  w.run(1 / 30);
  assert.equal(w.p.vy, -SLAM_V);
  while (!w.count('slamLand')) w.run(1 / 60);
  assert.deepEqual(w.names(), ['slamStart', 'land', 'slamLand']);
  assert.ok(w.p.vy === 15 && !w.p.slam);
});

test('slam steers at 40%, and a tap cancels it', () => {
  const w = world([]);
  w.run(1 / 60, 0, 'slam');
  w.run(0.3, 0.02);
  assert.ok(w.p.theta > 0 && w.p.theta <= 0.4 * 0.02 * 18 + 1e-9);
  w.run(1 / 60, 0, 'tap');
  assert.ok(!w.p.slam && w.p.vy > 0);
});

test('slam rebound per platform', () => {
  const v = (type) => { const w = world([plat({ type })]); w.run(0.4); w.run(1 / 60, 0, 'slam'); while (!w.count('slamLand')) w.run(1 / 60); return w.p.vy; };
  assert.deepEqual(['yay', 'mantar', 'recine', 'buz', 'halka', 'catlak'].map(v), [24, 21, 13, 15, 15, -6]);
});

test('cracked log: carries a bounce, breaks under a slam, and the fall goes on', () => {
  const w = world([plat({ type: 'catlak' }), plat({ id: 2, y: -3 })]).run(1.4);
  assert.deepEqual(w.names(), ['land']);
  w.log.length = 0;
  w.run(1 / 60, 0, 'slam');
  while (!w.count('land')) w.run(1 / 60);
  assert.deepEqual(w.names(), ['slamStart', 'break', 'slamLand', 'land']);
  assert.ok(w.log[1].slam && w.log[3].platform.id === 2);
});

test('cloud sinks for 0.3 s, then launches with 15', () => {
  const w = world([plat({ type: 'bulut' })]);
  while (!w.count('land')) w.run(1 / 60);
  w.run(0.2);
  assert.ok(w.p.y < -0.2 && w.p.vy === 0);
  w.run(0.12);
  assert.ok(w.p.vy > 13);
  w.p.maxY = 0; w.run(0.7);
  assert.ok(w.p.maxY > 3.8 && w.count('land') === 1);
});

test('ferris seats: moves on its circle and can be landed on, rising or sinking', () => {
  for (let i = 0; i < 48; i++) for (const dt of [1 / 30, 1 / 60]) {
    const c = plat({ type: 'cark', theta0: 0, y0: 0, radius: 1.8, moveSpeed: 1.2, t0: i * TAU / 48, w: 12 });
    const w = world([c], dt);
    w.p.y = 6; w.p.vy = -5;
    w.run(1.5);
    assert.ok(w.count('land') >= 1, `phase ${i}`);
    assert.ok(Math.abs(Math.hypot(c.theta * ORBIT_R, c.y) - 1.8) < 1e-9);
  }
});

test('halka: the ring floor catches the player at every angle', () => {
  for (let a = -4; a < 4; a += 0.37) {
    const w = world([plat({ type: 'halka', w: TAU * ORBIT_R })]);
    w.p.theta = a;
    assert.equal(w.run(1.1).count('land'), 1);
  }
});

test('hurt: shield, then hearts, with pauses between; safe states', () => {
  const w = world([], 1 / 60, null, { hp: 4, shield: true }), { p, bus } = w, e = { id: 9 };
  assert.equal(p.maxHp, 4);
  p.vy = -9; p.slam = true;
  hurt(p, bus, e);
  assert.ok(p.hp === 4 && !p.shield && !p.slam && p.vy > 0);
  hurt(p, bus, e); assert.equal(p.hp, 4);
  p.invulnT = 0; p.vy = -9; hurt(p, bus, e);
  assert.ok(p.hp === 3 && p.vy === 10 && p.invulnT === 1.8);
  assert.deepEqual(w.names(), ['hit', 'shieldBreak', 'hit']);
  assert.equal(w.log[2].hp, 3);
  for (const o of [{ feverT: 1 }, { flyT: 1 }, { mode: 'kovuk' }, { mode: 'fici' }]) {
    const q = Object.assign(createPlayer(), o);
    hurt(q, bus, e); assert.equal(q.hp, 3);
  }
});

test('hurt knocks the player off a vine', () => {
  const w = world([], 1 / 60, [{ type: 'sarmasik', theta: 0, y: 0, h: 20 }]).run(0.3);
  assert.equal(w.p.mode, 'sarmasik');
  hurt(w.p, w.bus, {});
  assert.ok(w.p.mode === 'air' && w.p.vy === 10);
  w.run(0.2); assert.equal(w.p.mode, 'air');
});

test('rescue', () => {
  const w = world([]).run(1);
  w.run(1 / 60, 0, 'slam');
  rescue(w.p, 5);
  assert.ok(w.p.y === 5 && w.p.vy === 20 && w.p.invulnT === 2.5 && w.p.mode === 'air' && !w.p.slam);
  w.run(0.2); assert.ok(w.p.y > 8);
});

test('fever starts at 1, gives unlimited air jumps, ends; hourglass runs out', () => {
  const w = world([], 1 / 60, null, { feverDur: 2 });
  w.p.fever = 1; w.p.slowT = 0.5;
  w.run(0.3);
  assert.ok(w.p.feverT > 0 && w.p.fever === 0);
  for (let i = 0; i < 4; i++) { w.run(0.3); w.run(1 / 60, 0, 'tap'); }
  assert.equal(w.count('airjump'), 4);
  w.run(1);
  assert.deepEqual(w.log.filter((e) => e.n === 'fever').map((e) => e.on), [true, false]);
  assert.deepEqual(w.log.filter((e) => e.n === 'powerEnd').map((e) => e.type), ['zaman']);
});

test('barrel: pulls in, a tap fires along the angle, only once', () => {
  const g = { type: 'fici', theta: 0.1, y: 2, speed: 2, amp: 0.7, t0: 0, used: false };
  const w = world([], 1 / 60, [g]).run(0.6);
  assert.equal(w.p.mode, 'fici');
  assert.ok(Math.abs(w.p.theta - 0.1) < 0.01);
  w.run(1 / 60, 0, 'tap');
  const e = w.log.find((x) => x.n === 'barrelFire');
  assert.ok(Math.abs(e.angle - barrelAngle(g, w.time)) < 1e-9 && e.angle > 0.3);
  assert.ok(g.used && Math.abs(w.p.vy - 24 * Math.cos(e.angle)) < 1e-9);
  const th = w.p.theta;
  w.run(0.3); assert.ok(w.p.theta - th > 0.3);
  w.run(3);
  assert.deepEqual(w.log.filter((x) => x.n === 'mode').map((x) => [x.from, x.mode, x.gadget === g]), [['air', 'fici', true], ['fici', 'air', true]]);
});

test('barrel fires by itself after 3 s and is not missed by a slam', () => {
  const w = world([], 1 / 30, [{ type: 'fici', theta: 0, y: -6, speed: 2, amp: 0.5, t0: 0 }]);
  w.run(1 / 30, 0, 'slam'); w.run(0.4);
  assert.ok(w.p.mode === 'fici' && !w.p.slam);
  w.run(2.4); assert.equal(w.p.mode, 'fici');
  w.run(0.5); assert.equal(w.count('barrelFire'), 1);
});

test('vine: climbs, leaves by drag, tap, slam or at the top, no instant re-grab', () => {
  const vine = () => { const w = world([], 1 / 60, [{ type: 'sarmasik', theta: 0, y: 0, h: 12 }]).run(0.2); assert.equal(w.p.mode, 'sarmasik'); return w; };
  let w = vine(); const y = w.p.y;
  w.run(0.5); assert.ok(Math.abs(w.p.y - y - 3.5) < 0.15);
  w.run(0.1, -0.05);
  assert.ok(w.p.mode === 'air' && w.p.vy > 9 && w.p.vtheta < 0);
  w = vine(); w.run(1 / 60, 0, 'tap');
  assert.ok(w.p.mode === 'air' && w.p.vy === 12);
  w.run(0.4); assert.equal(w.p.mode, 'air');
  w = vine(); w.run(1 / 60, 0, 'slam');
  assert.ok(w.p.mode === 'air' && w.p.slam);
  w.run(0.2); assert.equal(w.p.mode, 'air');
  w = vine(); w.run(1.75);
  assert.ok(w.p.mode === 'air' && w.p.y > 11 && w.p.airJumps === 1);
});

test('wind lifts to its speed limit, only inside, without a mode', () => {
  const w = world([], 1 / 60, [{ type: 'ruzgar', theta: 0, y: -30, h: 50, w: 3 }]);
  w.p.vy = -20;
  w.run(1); assert.equal(w.p.vy, WIND_V);
  assert.equal(w.count('mode'), 0);
  w.p.theta = 1; w.run(0.2); assert.ok(w.p.vy < WIND_V - 4);
});

test('tunnel: 1.1 s inside, then pops out at the exit', () => {
  const w = world([plat()], 1 / 60, [{ type: 'kovuk', theta: 0, y: 2, exitTheta: 6, exitY: 15 }]);
  w.run(0.5); assert.equal(w.p.mode, 'kovuk');
  while (w.p.mode === 'kovuk') w.run(1 / 60);
  assert.ok(w.p.y === 15 && w.p.vy === 15);
  assert.ok(Math.abs(Math.sin(w.p.theta) - Math.sin(6)) < 1e-9 && Math.abs(w.p.theta) < Math.PI);
  assert.deepEqual(w.log.filter((x) => x.n === 'mode').map((x) => x.mode), ['kovuk', 'air']);
});

// ---- gestures ----
// Plays [dt, dx, dy] steps on one finger.
function gesture(steps, upAfter = 5) {
  let x = 100, y = 100, t = 1000, px = 0; const acts = [], g = startGesture(x, y, t);
  for (const [dt, dx, dy] of steps) { x += dx; y += dy; t += dt; const r = moveGesture(g, x, y, t); px += r.dx; if (r.action) acts.push(r.action); }
  const r = endGesture(g, t + upAfter); px += r.dx; if (r.action) acts.push(r.action);
  return { px, acts };
}
const rep = (n, s) => Array.from({ length: n }, () => s);

test('gesture: tap needs to be short and still', () => {
  assert.deepEqual(gesture([], 80).acts, ['tap']);
  assert.deepEqual(gesture([[20, 4, 3]], 80).acts, ['tap']);
  assert.deepEqual(gesture([], 230).acts, []);
  assert.deepEqual(gesture([[20, 14, 0]]).acts, []);
  assert.deepEqual(gesture([[20, 14, 0], [20, -14, 0]]).acts, [], 'there and back is still a drag');
});

test('gesture: a drag never fires anything, and keeps every pixel', () => {
  let seed = 7; const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
  for (let i = 0; i < 500; i++) {
    const dir = rnd() < 0.5 ? -1 : 1;
    const steps = Array.from({ length: 4 + Math.floor(rnd() * 40) }, () => [4 + rnd() * 14, dir * (4 + rnd() * 20), (rnd() - 0.5) * 6]);
    const r = gesture(steps);
    assert.deepEqual(r.acts, []);
    assert.ok(Math.abs(r.px - steps.reduce((s, e) => s + e[1], 0)) < 1e-6);
  }
});

test('gesture: flick down, alone or in the middle of a drag, fires once and does not steer', () => {
  assert.deepEqual(gesture(rep(6, [10, 2, 12])), { px: 0, acts: ['slam'] });
  const drag = rep(20, [10, 6, 0]);
  const r = gesture([...drag, ...rep(15, [10, 3, 14]), ...drag]);
  assert.deepEqual(r.acts, ['slam']);
  assert.ok(Math.abs(r.px - 240) <= 6, `${r.px}`);
  assert.deepEqual(gesture([...rep(6, [10, 0, 12]), [200, 0, -60], ...rep(6, [10, 0, 12])]).acts, ['slam', 'slam']);
});

test('gesture: slow, diagonal, short or upward moves are not a flick', () => {
  assert.deepEqual(gesture(rep(40, [16, 0, 3])).acts, []);
  assert.deepEqual(gesture(rep(10, [10, 10, 12])), { px: 100, acts: [] });
  assert.deepEqual(gesture(rep(4, [10, 0, 10])).acts, []);
  assert.deepEqual(gesture(rep(10, [10, 0, -14])).acts, []);
});

function inputWorld(t) {
  const c = { clock: 1000 };
  t.mock.method(performance, 'now', () => c.clock);
  const target = () => { const h = {}; return { h, addEventListener: (n, f) => { h[n] = f; } }; };
  const el = { ...target(), style: {}, clientWidth: 400, setPointerCapture() {} };
  globalThis.window = target();
  t.after(() => { delete globalThis.window; });
  c.input = createInput(el);
  c.ev = (type, pointerId, clientX, clientY = 0) => el.h[type]({ type, pointerId, clientX, clientY, button: 0, cancelable: true, preventDefault() {} });
  c.key = (code, o) => window.h.keydown({ code, preventDefault() {}, ...o });
  return c;
}
const near = (a, b) => assert.ok(Math.abs(a - b) < 1e-9, `${a} vs ${b}`);

test('input: full swipe is 2.6 rad, the latest dragging finger steers, reset clears', (t) => {
  const { input, ev } = inputWorld(t);
  ev('pointerdown', 1, 0); ev('pointermove', 1, 400);
  near(input.consume(), 2.6); near(input.consume(), 0);
  ev('pointerdown', 2, 100); ev('pointermove', 2, 140); near(input.consume(), 0.26);
  ev('pointermove', 1, 300); near(input.consume(), 0);
  ev('pointerup', 2, 140); ev('pointermove', 1, 340); near(input.consume(), 0.26);
  ev('pointermove', 1, 380); input.reset(); near(input.consume(), 0);
});

test('input: a second finger taps while the first keeps steering; a cancelled touch is no tap', (t) => {
  const c = inputWorld(t), { input, ev } = c;
  ev('pointerdown', 1, 0); ev('pointermove', 1, 40); input.consume();
  ev('pointerdown', 2, 300); ev('pointermove', 1, 80); c.clock += 60; ev('pointerup', 2, 302);
  near(input.consume(), 0.26);
  assert.equal(input.takeAction(), 'tap');
  assert.equal(input.takeAction(), null);
  ev('pointerup', 1, 80);
  assert.equal(input.takeAction(), null);
  ev('pointerdown', 3, 0); ev('pointercancel', 3, 0);
  assert.equal(input.takeAction(), null);
});

test('input: an old action expires, but survives one slow frame; keys work and do not repeat', (t) => {
  const c = inputWorld(t), { input } = c;
  c.key('Space'); c.clock += 400; assert.equal(input.takeAction(), 'tap', 'slow frame');
  c.key('Space'); c.clock += 400; input.takeAction(); c.clock += 400; assert.equal(input.takeAction(), null);
  c.key('ArrowDown'); c.clock += 100; assert.equal(input.takeAction(), 'slam');
  c.key('KeyS', { repeat: true }); assert.equal(input.takeAction(), null);
  c.key('ArrowUp'); input.reset(); assert.equal(input.takeAction(), null);
  c.key('ArrowRight');
  c.clock += 16; const first = input.consume();
  c.clock += 16; assert.ok(input.consume() > first && first > 0);
});
