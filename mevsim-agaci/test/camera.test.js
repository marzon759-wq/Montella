import test from 'node:test';
import assert from 'node:assert/strict';
import { createCameraRig } from '../js/camera.js';
import { ORBIT_R, GRAVITY, JUMP_V, BOOST_V, FLY_V, FALL_LIMIT, wrapAngle } from '../js/config.js';

const DT = 1 / 60;
function fakeCamera(aspect) {
  return {
    aspect, fov: 55, position: { x: 0, y: 0, z: 0, set(x, y, z) { this.x = x; this.y = y; this.z = z; } },
    rotation: { x: 0, y: 0, z: 0, set(x, y, z, o) { this.x = x; this.y = y; this.z = z; this.order = o; } }, updateProjectionMatrix() {},
  };
}
// World -> screen (-1..1). Inverse of R = Ry*Rx*Rz.
function project(c, x, y, z) {
  let dx = x - c.position.x, dy = y - c.position.y, dz = z - c.position.z;
  const { x: rx, y: ry, z: rz } = c.rotation;
  [dx, dz] = [dx * Math.cos(ry) - dz * Math.sin(ry), dx * Math.sin(ry) + dz * Math.cos(ry)];
  [dy, dz] = [dy * Math.cos(rx) + dz * Math.sin(rx), -dy * Math.sin(rx) + dz * Math.cos(rx)];
  [dx, dy] = [dx * Math.cos(rz) + dy * Math.sin(rz), -dx * Math.sin(rz) + dy * Math.cos(rz)];
  const t = Math.tan(c.fov * Math.PI / 360);
  return { x: dx / (-dz * t * c.aspect), y: dy / (-dz * t) };
}
const at = (c, p, dy = 0) => project(c, Math.sin(p.theta) * ORBIT_R, p.y + dy, Math.cos(p.theta) * ORBIT_R);
const player = () => ({ theta: 0, y: 0, vy: JUMP_V, vtheta: 0, alive: true, flyT: 0 });
const ASPECTS = [390 / 844, 360 / 640, 412 / 915, 320 / 780, 768 / 1024, 1, 844 / 390, 1920 / 1080];

for (const aspect of ASPECTS) test(`player stays on screen, aspect ${aspect.toFixed(2)}`, () => {
  const c = fakeCamera(aspect), rig = createCameraRig(c), p = player();
  rig.snap(p);
  let floor = 0, last = rig.y, low = 0, n = 0, t = 0;
  for (let i = 0; i < 60 * 90; i++, t += DT) {
    p.vtheta = Math.sin(t * 0.7) * 4;
    p.theta = wrapAngle(p.theta + p.vtheta * DT);
    if (p.flyT > 0) { p.vy = FLY_V; p.flyT -= DT; } else p.vy -= GRAVITY * DT;
    p.y += p.vy * DT;
    if (p.vy < 0 && p.y <= floor) {           // bounce; sometimes boosted or flying
      p.y = floor; n++;
      p.vy = n % 5 === 0 ? BOOST_V : JUMP_V;
      if (n % 11 === 0) p.flyT = 2.4;
      floor += p.flyT > 0 ? 33 : p.vy === BOOST_V ? 7.5 : 2.3;
    }
    rig.update(p, t, DT);
    assert.ok(rig.y >= last && rig.y >= p.y - 4, 'followed height');
    last = rig.y;
    const feet = at(c, p), head = at(c, p, 0.9);
    assert.ok(feet.y > -1 && head.y < 0.75, `vertical ${feet.y} ${head.y} at ${t}`);
    assert.ok(Math.abs(feet.x) < 0.5, `horizontal ${feet.x}`);
    low += feet.y;
  }
  assert.ok(low / 5400 < (aspect < 0.5 ? -0.04 : -0.03), `low on the screen: ${low / 5400}`);
});

test('visible area and the death line', () => {
  for (const aspect of ASPECTS) {
    const c = fakeCamera(aspect), rig = createCameraRig(c);
    rig.snap(player());
    assert.ok(Math.abs(project(c, 2.95, 0, ORBIT_R).x) <= 1, 'width 2.95');
    const edge = (sign) => { let a = 0, b = sign * 30; for (let i = 0; i < 40; i++) { const m = (a + b) / 2; if (Math.abs(project(c, 0, m, ORBIT_R).y) < 1) a = m; else b = m; } return a; };
    assert.ok(edge(1) - edge(-1) >= 13, 'height 13');
    assert.ok(edge(-1) < -6.1 && edge(-1) > -7.5, `bottom ${edge(-1)}`);
    assert.ok(project(c, 0, -FALL_LIMIT + 0.9, ORBIT_R).y < -0.99, 'head has left the screen at death');
  }
});

test('no jump at the PI wrap; moves right on screen toward its motion', () => {
  const c = fakeCamera(0.46), rig = createCameraRig(c), p = player();
  p.theta = 3; p.vy = 0; p.vtheta = 3;
  rig.snap(p);
  let prev = 0;
  for (let i = 0; i < 600; i++) {
    p.theta = wrapAngle(p.theta + 3 * DT);
    rig.update(p, i * DT, DT);
    const x = at(c, p).x;
    assert.ok(x > 0 && Math.abs(x - prev) < 0.07);
    prev = x;
  }
});

test('snap clears everything; menu keeps the bounce between logo and buttons', () => {
  const c = fakeCamera(390 / 844), rig = createCameraRig(c), p = player();
  p.y = 50; p.vtheta = 5; p.flyT = 1; p.vy = 13;
  for (let i = 0; i < 60; i++) rig.update(p, i, DT);
  rig.snap(player());
  assert.equal(rig.y, 0); assert.equal(c.rotation.z, 0); assert.equal(c.fov, 55);
  for (let t = 0; t < 60; t += 0.1) {
    rig.menu(t);
    assert.ok(Math.abs(project(c, 0, 1.75, ORBIT_R).y) < 0.15);
    assert.ok(project(c, 0, 0, ORBIT_R).y > -0.35 && project(c, 0, 4.15, ORBIT_R).y < 0.47);
  }
});

test('arena view shows floor and barrier, eases in and out, punch is short', () => {
  for (const aspect of ASPECTS) {
    const c = fakeCamera(aspect), rig = createCameraRig(c), p = player(), arena = { y: 52 };
    c.userData = {}; p.y = 52; p.vy = 0; rig.snap(p); rig.setArena(arena);
    let py = c.position.y;
    const move = () => { assert.ok(Math.abs(c.position.y - py) < 0.4, `smooth ${c.position.y - py}`); py = c.position.y; };
    for (let i = 0; i < 120; i++) { rig.update(p, i * DT, DT); move(); }
    assert.ok(project(c, 0, 52, ORBIT_R).y > -0.95 && project(c, 0, 63, ORBIT_R).y < 1);
    assert.ok(rig.y >= 52 && rig.y - FALL_LIMIT < 48);
    if (aspect < 0.6) assert.ok(Math.abs(project(c, 4.2, 53, ORBIT_R).x) < 1);
    c.userData.punch = 4; rig.update(p, 2, DT); assert.ok(c.fov < 53);
    for (let i = 0; i < 60; i++) rig.update(p, 2, DT);
    assert.ok(Math.abs(c.fov - 55) < 0.1);
    rig.setArena(null); p.y = 60; py = c.position.y;
    for (let i = 0; i < 180; i++) { p.y += 8 * DT; rig.update(p, i * DT, DT); move(); assert.ok(at(c, p, 0.9).y < 0.95 && at(c, p).y > -1); }
    assert.ok(rig.y >= p.y - 4);
  }
});
