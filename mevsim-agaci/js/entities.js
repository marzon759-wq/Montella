// Seeds, power-ups and enemies: visuals (everything instanced, ~14 draw calls) on top of entity-rules.js.
import * as THREE from 'three';
import { ORBIT_R, TAU, wrapAngle, makeRng } from './config.js';
import { createRules, resetRules, stepRules } from './entity-rules.js';

const VIEW = 19;                 // draw only this close to the player (height)
const SIDE = 2.6;                // ...and not hidden behind the trunk (radians from the camera)

// ---- geometry helpers ----
const M = new THREE.Matrix4(), Q = new THREE.Quaternion(), E = new THREE.Euler(), P = new THREE.Vector3(), S = new THREE.Vector3();
const place = (x, y, z, rx = 0, ry = 0, rz = 0, sx = 1, sy = sx, sz = sx) =>
  new THREE.Matrix4().compose(new THREE.Vector3(x, y, z), new THREE.Quaternion().setFromEuler(new THREE.Euler(rx, ry, rz)), new THREE.Vector3(sx, sy, sz));

// parts: [geometry, colour | (x,y,z of the triangle in part space) => colour, matrix]. One vertex-coloured geometry out.
function merge(parts, flat = false) {
  const pos = [], nor = [], col = [], c = new THREE.Color();
  for (const [src, colour, m] of parts) {
    const g = src.index ? src.toNonIndexed() : src.clone();
    const local = g.attributes.position.array.slice();
    if (m) g.applyMatrix4(m);
    if (flat) g.computeVertexNormals();
    const p = g.attributes.position.array, n = g.attributes.normal.array;
    for (let i = 0; i < p.length; i += 9) {
      const f = typeof colour === 'function'
        ? colour((local[i] + local[i + 3] + local[i + 6]) / 3, (local[i + 1] + local[i + 4] + local[i + 7]) / 3, (local[i + 2] + local[i + 5] + local[i + 8]) / 3)
        : colour;
      c.set(f);
      for (let k = 0; k < 9; k++) { pos.push(p[i + k]); nor.push(n[i + k]); }
      col.push(c.r, c.g, c.b, c.r, c.g, c.b, c.r, c.g, c.b);
    }
  }
  const out = new THREE.BufferGeometry();
  out.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
  out.setAttribute('normal', new THREE.Float32BufferAttribute(nor, 3));
  out.setAttribute('color', new THREE.Float32BufferAttribute(col, 3));
  return out;
}
const ball = (w = 10, h = 8) => new THREE.SphereGeometry(1, w, h);
const box = () => new THREE.BoxGeometry(1, 1, 1);
const lathe = (pts, n) => new THREE.LatheGeometry(pts.map(([x, y]) => new THREE.Vector2(x, y)), n);

// White eyes, pupils looking slightly inward, and a thick angry V of brows. Faces +z.
function angryFace(x, y, z, r, brow, pupil = '#1d1428') {
  const parts = [];
  for (const s of [-1, 1]) {
    parts.push([ball(10, 8), '#ffffff', place(s * x, y, z, 0, 0, 0, r, r, r * 0.6)]);
    parts.push([ball(8, 6), pupil, place(s * x * 0.86, y - r * 0.1, z + r * 0.42, 0, 0, 0, r * 0.55, r * 0.6, r * 0.32)]);
    parts.push([ball(5, 4), '#ffffff', place(s * x * 0.86 + r * 0.2, y + r * 0.18, z + r * 0.72, 0, 0, 0, r * 0.16)]);
    parts.push([box(), brow, place(s * x * 0.95, y + r * 0.85, z + r * 0.38, 0.2, 0, s * 0.5, r * 2.1, r * 0.5, r * 0.55)]);
  }
  return parts;
}

// ---- models ----
function seedGeo() {
  const body = lathe([[0, -0.32], [0.07, -0.27], [0.18, -0.13], [0.215, 0.02], [0.19, 0.12]], 8);
  const cap = lathe([[0.235, 0.06], [0.25, 0.12], [0.18, 0.22], [0, 0.26]], 8);
  return merge([
    [body, (x, y) => (y > -0.02 ? '#ffd21f' : y > -0.2 ? '#ffc400' : '#ffe773')],
    [cap, (x, y) => (y < 0.12 ? '#e07b00' : '#f59a12')],
    [new THREE.CylinderGeometry(0.03, 0.04, 0.12, 5), '#b85c00', place(0.02, 0.3, 0, 0, 0, -0.2)],
  ], true);
}

function dandelionGeo() {
  const parts = [
    [new THREE.CylinderGeometry(0.03, 0.045, 0.62, 5), '#4fb83d', place(0, -0.42, 0, 0, 0, 0.05)],
    [ball(8, 5), '#6fd04f', place(0.15, -0.6, 0, 0, 0, 0.5, 0.17, 0.05, 0.08)],
    [ball(8, 5), '#6fd04f', place(-0.14, -0.55, 0, 0, 0, -0.6, 0.15, 0.05, 0.08)],
    [ball(8, 6), '#ffb84d', place(0, 0.08, 0, 0, 0, 0, 0.13)],
  ];
  const n = 64, dir = new THREE.Vector3(), up = new THREE.Vector3(0, 1, 0), one = new THREE.Vector3(1, 1, 1);
  for (let i = 0; i < n; i++) {          // stalks ending in a splayed tuft
    const y = 1 - (2 * (i + 0.5)) / n, r = Math.sqrt(1 - y * y), a = i * 2.39996;
    dir.set(Math.cos(a) * r, y, Math.sin(a) * r);
    const q = new THREE.Quaternion().setFromUnitVectors(up, dir), far = i % 2 ? 0.27 : 0.33;
    const at = (d) => new THREE.Matrix4().compose(dir.clone().multiplyScalar(d).add(new THREE.Vector3(0, 0.08, 0)), q, one);
    parts.push([new THREE.CylinderGeometry(0.007, 0.01, far - 0.1, 3, 1, true), '#8fcdf0', at(far / 2 + 0.05)]);
    for (let k = 0; k < 6; k++) {
      const spike = place(0, 0, 0, 0, (k / 6) * TAU, 0).multiply(place(0, 0, 0, 0, 0, 0.85)).multiply(place(0, 0.065, 0));
      parts.push([new THREE.ConeGeometry(0.02, 0.13, 3, 1, true), (k + i) % 4 ? '#ffffff' : '#c4ebff', at(far).multiply(spike)]);
    }
  }
  return merge(parts);
}

function shieldGeo() {
  const body = lathe([[0, -0.36], [0.06, -0.3], [0.2, -0.18], [0.255, 0], [0.24, 0.12]], 14);
  const cap = lathe([[0.27, 0.05], [0.305, 0.1], [0.28, 0.2], [0.17, 0.3], [0, 0.34]], 14);
  return merge([
    [body, (x, y) => (y > -0.05 ? '#ffb04a' : '#ff9230')],
    [cap, (x, y) => (Math.floor(Math.atan2(x, 1) * 9 + y * 22) & 1 ? '#9c5228' : '#bf6c38')],
    [new THREE.CylinderGeometry(0.035, 0.045, 0.14, 6), '#7a4126', place(0.02, 0.4, 0, 0, 0, -0.25)],
    [ball(8, 6), '#ffe9c4', place(-0.11, -0.03, 0.2, 0, 0, 0.15, 0.04, 0.1, 0.03)],
  ]);
}

function magnetGeo() {
  const parts = [], red = '#f0202e', tip = '#f4f8ff';
  for (let i = 0; i < 6; i++) {          // petals behind
    const a = (i / 6) * TAU + TAU / 12;
    parts.push([ball(9, 6), i & 1 ? '#ff9db0' : '#ffb9c6', place(Math.cos(a) * 0.32, 0.05 + Math.sin(a) * 0.32, -0.1, 0, 0, a, 0.22, 0.16, 0.06)]);
  }
  // the horseshoe: half torus + two legs with white tips, opening upward
  parts.push([new THREE.TorusGeometry(0.21, 0.095, 8, 14, Math.PI), red, place(0, 0.02, 0.06, 0, 0, Math.PI)]);
  for (const s of [-1, 1]) {
    parts.push([new THREE.CylinderGeometry(0.095, 0.095, 0.2, 10), red, place(s * 0.21, 0.12, 0.06)]);
    parts.push([new THREE.CylinderGeometry(0.1, 0.1, 0.14, 10), tip, place(s * 0.21, 0.28, 0.06)]);
  }
  parts.push([ball(8, 6), '#ffd23f', place(0, 0.08, 0.02, 0, 0, 0, 0.1, 0.1, 0.07)]);
  parts.push([new THREE.CylinderGeometry(0.035, 0.045, 0.42, 5), '#4fb83d', place(0, -0.45, -0.05)]);
  for (const s of [-1, 1]) parts.push([ball(8, 5), '#6fd04f', place(s * 0.15, -0.5, -0.05, 0, 0, s * 0.6, 0.16, 0.05, 0.08)]);
  return merge(parts);
}

function haloGeo() {             // ring with little sun rays, tinted per instance
  const parts = [[new THREE.TorusGeometry(0.72, 0.035, 5, 30), '#ffffff']];
  for (let i = 0; i < 10; i++) {
    const a = (i / 10) * TAU;
    parts.push([new THREE.ConeGeometry(0.05, 0.13, 4), '#ffffff', place(Math.cos(a) * 0.85, Math.sin(a) * 0.85, 0, 0, 0, a - Math.PI / 2)]);
  }
  return merge(parts);
}

function beeGeo() {              // flies toward +z
  const Y = '#ffc91f', K = '#33203a';
  const body = ball(14, 12);          // stripe limits below = this sphere's rings
  body.rotateX(Math.PI / 2);
  return merge([
    [body, (x, y, z) => ((z > -0.7 && z < -0.26) || (z > 0 && z < 0.5) || z < -0.87 ? K : Y), place(0, 0, -0.08, 0, 0, 0, 0.35, 0.34, 0.43)],
    [ball(12, 9), Y, place(0, 0.05, 0.3, 0, 0, 0, 0.27, 0.26, 0.23)],
    [new THREE.ConeGeometry(0.075, 0.24, 7), '#e02a3c', place(0, -0.02, -0.58, -Math.PI / 2)],
    ...angryFace(0.125, 0.08, 0.47, 0.105, K),
    [box(), K, place(0, -0.085, 0.51, 0, 0, 0, 0.12, 0.025, 0.03)],
    [box(), '#ffffff', place(0.035, -0.105, 0.52, 0, 0, 0, 0.03, 0.04, 0.02)],
    ...[-1, 1].flatMap((s) => [
      [new THREE.CylinderGeometry(0.014, 0.018, 0.22, 4), K, place(s * 0.1, 0.36, 0.33, 0.3, 0, -s * 0.4)],
      [ball(6, 5), K, place(s * 0.15, 0.46, 0.37, 0, 0, 0, 0.045)],
      [ball(6, 4), '#ff7d4d', place(s * 0.19, -0.03, 0.44, 0, s * 0.6, 0, 0.045, 0.03, 0.02)],
    ]),
  ]);
}
// Wings hinge at the origin and reach toward +x.
const beeWingGeo = () => merge([
  [ball(10, 6), '#ffffff', place(0.25, 0, 0, 0, 0, 0, 0.27, 0.025, 0.15)],
  [ball(8, 6), '#dff3ff', place(0.15, -0.07, 0, 0, 0, -0.35, 0.19, 0.022, 0.1)],
]);

function owlGeo() {
  const D = '#6a4a78', L = '#e9cfd8', O = '#ff9a1f';
  const parts = [
    [ball(14, 11), (x, y, z) => (z > 0.55 && y < 0.2 ? (Math.round(y * 9 + 40) & 1 ? L : '#cfa9bb') : D), place(0, 0, 0, 0, 0, 0, 0.47, 0.49, 0.42)],
    ...[-1, 1].flatMap((s) => [
      [ball(12, 7), '#f7e6d4', place(s * 0.17, 0.13, 0.31, 0, s * 0.3, 0, 0.2, 0.2, 0.1)],
      [ball(10, 6), '#ffc91f', place(s * 0.16, 0.12, 0.385, 0, s * 0.2, 0, 0.135, 0.135, 0.06)],
      [ball(8, 6), '#1d1428', place(s * 0.145, 0.11, 0.43, 0, 0, 0, 0.07, 0.075, 0.03)],
      [ball(5, 4), '#ffffff', place(s * 0.145 + 0.025, 0.145, 0.455, 0, 0, 0, 0.02)],
      [box(), '#33203a', place(s * 0.17, 0.27, 0.41, 0.2, 0, s * 0.42, 0.32, 0.085, 0.1)],
      [new THREE.ConeGeometry(0.11, 0.27, 5), '#523660', place(s * 0.29, 0.5, 0.06, 0, 0, -s * 0.45)],
      [ball(6, 5), O, place(s * 0.15, -0.49, 0.12, 0, 0, 0, 0.09, 0.05, 0.12)],
    ]),
    [new THREE.ConeGeometry(0.065, 0.16, 5), O, place(0, 0.01, 0.46, Math.PI - 0.25)],
  ];
  return merge(parts);
}
const owlWingGeo = () => merge([
  [ball(10, 7), '#523660', place(0.2, -0.05, 0, 0, 0, -0.15, 0.25, 0.17, 0.05)],
  [ball(8, 6), '#7d5a8c', place(0.38, -0.1, 0, 0, 0, -0.5, 0.15, 0.09, 0.045)],
  [ball(8, 6), '#7d5a8c', place(0.3, -0.18, 0, 0, 0, -0.9, 0.14, 0.08, 0.045)],
]);

const SPIKE = '#ff3355', WORM = '#8e2bb0';
function spikes(r, list) {       // list of [angle around x-y plane, tilt in z]
  return list.map(([a, t]) => {
    const d = new THREE.Vector3(Math.sin(a) * Math.cos(t), Math.cos(a) * Math.cos(t), Math.sin(t));
    const m = new THREE.Matrix4().compose(d.clone().multiplyScalar(r + 0.07), new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 1, 0), d), new THREE.Vector3(1, 1, 1));
    return [new THREE.ConeGeometry(0.06, 0.24, 5), (x, y) => (y > 0 ? '#ffd9e0' : SPIKE), m];
  });
}
const wormSegGeo = () => merge([
  [ball(10, 8), (x, y) => (y < -0.45 ? '#d56be0' : WORM), place(0, 0, 0, 0, 0, 0, 0.215)],
  ...spikes(0.2, [[0, 0], [0, 0.75], [0, -0.75], [0.1, 1.25]]),
  [ball(6, 4), '#4d1466', place(0, -0.2, 0.1, 0, 0, 0, 0.05)],
  [ball(6, 4), '#4d1466', place(0, -0.2, -0.1, 0, 0, 0, 0.05)],
]);
const wormHeadGeo = () => merge([   // face toward +z
  [ball(12, 9), '#c2264f', place(0, 0, 0, 0, 0, 0, 0.27)],
  ...spikes(0.26, [[0, 0], [0.75, 0], [-0.75, 0], [0.4, -0.7], [-0.4, -0.7]]),
  ...angryFace(0.105, 0.03, 0.22, 0.095, '#4d1466'),
  [box(), '#4d1466', place(0, -0.125, 0.245, 0.4, 0, 0, 0.13, 0.03, 0.03)],
  ...[-1, 1].map((s) => [new THREE.ConeGeometry(0.02, 0.06, 4), '#ffffff', place(s * 0.04, -0.155, 0.25, Math.PI)]),
]);

function glowTexture() {
  const c = document.createElement('canvas'); c.width = c.height = 64;
  const g = c.getContext('2d'), r = g.createRadialGradient(32, 32, 0, 32, 32, 32);
  r.addColorStop(0, 'rgba(255,255,255,0.95)'); r.addColorStop(0.45, 'rgba(255,255,255,0.5)'); r.addColorStop(1, 'rgba(255,255,255,0)');
  g.fillStyle = r; g.fillRect(0, 0, 64, 64);
  return new THREE.CanvasTexture(c);
}

// Clear in the middle, bright at the rim, with a shine: reads as a glassy sphere from any side.
function bubbleTexture() {
  const c = document.createElement('canvas'); c.width = c.height = 128;
  const g = c.getContext('2d'), r = g.createRadialGradient(64, 64, 0, 64, 64, 62);
  r.addColorStop(0, 'rgba(190,255,245,0.04)'); r.addColorStop(0.65, 'rgba(170,250,240,0.14)');
  r.addColorStop(0.92, 'rgba(190,255,250,0.65)'); r.addColorStop(0.97, 'rgba(255,255,255,0.95)'); r.addColorStop(1, 'rgba(255,255,255,0)');
  g.fillStyle = r; g.fillRect(0, 0, 128, 128);
  g.strokeStyle = 'rgba(255,255,255,0.95)'; g.lineCap = 'round'; g.lineWidth = 8;
  g.beginPath(); g.arc(64, 64, 46, Math.PI * 1.08, Math.PI * 1.36); g.stroke();
  g.beginPath(); g.arc(64, 64, 46, Math.PI * 1.46, Math.PI * 1.48); g.stroke();
  const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace;
  return t;
}

const SIZE = { ari: 1.42, baykus: 1.32, diken: 1.15 };   // drawn a bit larger than their hit circle: forgiving
const TINT = { tohum: new THREE.Color('#ffd84a'), ucus: new THREE.Color('#3cc4ff'), kalkan: new THREE.Color('#38e0a0'), miknatis: new THREE.Color('#ff5a7a') };

export function createEntities(scene, bus) {
  const root = new THREE.Group();
  scene.add(root);
  const solid = new THREE.MeshLambertMaterial({ vertexColors: true });
  const gold = new THREE.MeshLambertMaterial({ vertexColors: true, emissive: '#7a4300' });
  const bright = new THREE.MeshLambertMaterial({ vertexColors: true, emissive: '#4a4a52' });

  const pools = [];
  function pool(geo, mat, max, order = 0) {
    const m = new THREE.InstancedMesh(geo, mat, max);
    m.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
    m.frustumCulled = false; m.count = 0; m.renderOrder = order; m.userData.max = max;
    root.add(m); pools.push(m);
    return m;
  }
  const tinted = (m) => { m.setColorAt(0, TINT.tohum); return m; };
  const glow = tinted(pool(new THREE.PlaneGeometry(1, 1), new THREE.MeshBasicMaterial({ map: glowTexture(), transparent: true, depthWrite: false, fog: false }), 140, 1));
  const seed = pool(seedGeo(), gold, 120);
  const halo = tinted(pool(haloGeo(), new THREE.MeshBasicMaterial({ vertexColors: true, fog: false }), 16));
  const power = { ucus: pool(dandelionGeo(), bright, 6), kalkan: pool(shieldGeo(), bright, 6), miknatis: pool(magnetGeo(), bright, 6) };
  const bubble = pool(new THREE.PlaneGeometry(1, 1), new THREE.MeshBasicMaterial({ map: bubbleTexture(), transparent: true, depthWrite: false, fog: false }), 6, 2);
  const bee = pool(beeGeo(), solid, 16);
  const beeWing = pool(beeWingGeo(), new THREE.MeshLambertMaterial({ vertexColors: true, emissive: '#556070', transparent: true, opacity: 0.78, depthWrite: false }), 32, 2);
  const owl = pool(owlGeo(), solid, 16);
  const owlWing = pool(owlWingGeo(), solid, 32);
  const wormSeg = pool(wormSegGeo(), solid, 64);
  const wormHead = pool(wormHeadGeo(), solid, 16);

  // The real camera, one frame late (sprites face it; the menu camera is not at player.theta).
  let camX = 0, camZ = 17.5, camSeen = false;
  glow.onBeforeRender = (r, s, cam) => { camX = cam.position.x; camZ = cam.position.z; camSeen = true; };

  const put = (mesh, m, tint) => {
    if (mesh.count >= mesh.userData.max) return;
    if (tint) mesh.setColorAt(mesh.count, tint);
    mesh.setMatrixAt(mesh.count++, m);
  };
  const mat = (x, y, z, rx, ry, rz, sx, sy = sx, sz = sx) => M.compose(P.set(x, y, z), Q.setFromEuler(E.set(rx, ry, rz, 'YXZ')), S.set(sx, sy, sz));
  const BODY = new THREE.Matrix4(), PART = new THREE.Matrix4();
  // Part placed relative to the enemy's BODY matrix
  const part = (mesh, x, y, z, rx, ry, rz, sx, sy, sz) => put(mesh, PART.multiplyMatrices(BODY, mat(x, y, z, rx, ry, rz, sx, sy, sz)));

  function drawEnemy(type, id, x, y, z, yaw, pitch, roll, scale, time) {
    const ph = id * 1.7;
    if (type === 'ari') {
      BODY.copy(mat(x, y + Math.sin(time * 9 + ph) * 0.05, z, pitch, yaw, roll, scale));
      put(bee, BODY);
      const f = Math.sin(time * 62 + ph) * 0.75 + 0.45;
      part(beeWing, 0.1, 0.27, -0.02, 0, 0.25, f, 1.15);
      part(beeWing, -0.1, 0.27, -0.02, 0, Math.PI - 0.25, f, 1.15);
    } else if (type === 'baykus') {
      const f = Math.sin(time * 9 + ph);
      BODY.copy(mat(x, y - f * 0.05, z, pitch, yaw, roll, scale, scale * (1 + f * 0.03)));
      put(owl, BODY);
      part(owlWing, 0.38, 0.08, -0.02, 0, 0.2, 0.15 + f * 0.7, 1.15);
      part(owlWing, -0.38, 0.08, -0.02, 0, Math.PI - 0.2, 0.15 + f * 0.7, 1.15);
    } else {
      BODY.copy(mat(x, y, z, pitch, yaw, roll, scale));
      for (let i = 0; i < 4; i++) {    // a hump travels along the body
        const w = Math.sin(time * 5 + ph - i * 1.25), lift = Math.max(0, w) * 0.13;
        if (i < 3) part(wormSeg, -0.44 + i * 0.25 + w * 0.025, -0.13 + lift, 0, 0, 0, 0, 0.82 + i * 0.08);
        else part(wormHead, 0.36 + w * 0.04, -0.03 + lift * 0.6, 0.04, 0, Math.sin(time * 1.3 + ph) * 0.25, w * 0.07, 1);
      }
    }
  }

  // Stomped enemies tumble away from a small fixed pool.
  const rnd = makeRng(7);
  const ghosts = Array.from({ length: 8 }, () => ({ t: 9, type: '', id: 0, theta: 0, y: 0, r: 0, vx: 0, vy: 0, spin: 0 }));
  let nextGhost = 0;
  function knock(e, dir) {
    const g = ghosts[nextGhost++ % ghosts.length];
    g.t = 0; g.type = e.type; g.id = e.id; g.theta = e.theta; g.y = e.y; g.r = ORBIT_R;
    g.vx = dir * (0.5 + rnd() * 0.5); g.vy = 3.5; g.spin = -dir * (8 + rnd() * 4);
  }

  const rules = createRules();

  function update(level, player, time, dt) {
    stepRules(rules, level, player, time, dt, bus, knock);
    for (const m of pools) m.count = 0;
    const camA = camSeen ? Math.atan2(camX, camZ) : player.theta;
    if (!camSeen) { camX = Math.sin(camA) * 17.5; camZ = Math.cos(camA) * 17.5; }

    for (let i = 0; i < level.items.length; i++) {
      const it = level.items[i];
      if (it.taken || Math.abs(it.y - player.y) > VIEW || Math.abs(wrapAngle(it.theta - camA)) > SIDE) continue;
      const sx = Math.sin(it.theta), sz = Math.cos(it.theta), ph = it.id * 0.9;
      const pull = Math.min(1, (it.pull || 0) * 4);
      const y = it.y + Math.sin(time * 2.6 + ph) * 0.09 * (1 - pull);
      const x = sx * (ORBIT_R + pull * 0.35), z = sz * (ORBIT_R + pull * 0.35);
      const look = Math.atan2(camX - x, camZ - z), bx = Math.sin(look), bz = Math.cos(look);
      const tint = TINT[it.type];
      if (it.type === 'tohum') {
        const beat = 1 + Math.sin(time * 4 + ph) * 0.1;
        put(glow, mat(x - bx * 0.25, y, z - bz * 0.25, 0, look, 0, (1.45 + pull * 0.4) * beat), tint);
        put(seed, mat(x, y, z, pull * 0.6, time * (3 + pull * 6) + ph, 0.22, 1.3 - pull * 0.25));
        continue;
      }
      const s = 1.38 + Math.sin(time * 3.2 + ph) * 0.05;
      put(glow, mat(x - bx * 0.45, y, z - bz * 0.45, 0, look, 0, 2.5 * s), tint);
      put(halo, mat(x - bx * 0.3, y, z - bz * 0.3, 0, look, time * 0.9 + ph, s), tint);
      const sway = Math.sin(time * 1.9 + ph);
      put(power[it.type], mat(x, y + (it.type === 'ucus' ? 0.12 : 0), z, 0, it.type === 'ucus' ? look + time * 0.8 : look + sway * 0.35, sway * 0.12, s));
      if (it.type === 'kalkan') put(bubble, mat(x + bx * 0.35, y, z + bz * 0.35, 0, look, 0, 1.2 * s * (1 + sway * 0.03), 1.2 * s * (1 - sway * 0.03)));
    }

    for (let i = 0; i < level.enemies.length; i++) {
      const e = level.enemies[i];
      if (e.dead || Math.abs(e.y - player.y) > VIEW || Math.abs(wrapAngle(e.theta - camA)) > SIDE) continue;
      const x = Math.sin(e.theta) * ORBIT_R, z = Math.cos(e.theta) * ORBIT_R;
      let yaw = e.theta, roll = 0;
      if (e.type !== 'diken') {
        // Velocity is a cosine, so it eases through the turn by itself. Never fully sideways: the face stays visible.
        const v = Math.cos(time * e.speed + e.t0) * Math.sign(e.range * e.speed), d = Math.max(-1, Math.min(1, v * 3));
        yaw += d * (e.type === 'ari' ? 1.0 : 0.45);
        roll = e.type === 'ari' ? 0 : -d * 0.14;
      }
      drawEnemy(e.type, e.id, x, e.type === 'diken' ? e.y + 0.39 : e.y, z, yaw, e.type === 'ari' ? 0.12 : 0, roll, SIZE[e.type], time);
    }

    for (let i = 0; i < ghosts.length; i++) {
      const g = ghosts[i];
      if (g.t > 1.1) continue;
      g.t += dt; g.vy -= 22 * dt; g.y += g.vy * dt; g.r += 3.2 * dt; g.theta += g.vx * dt;
      const squash = Math.min(1, g.t * 7);
      const s = SIZE[g.type] * (g.t > 0.8 ? Math.max(0.01, (1.1 - g.t) / 0.3) : 1);
      drawEnemy(g.type, g.id, Math.sin(g.theta) * g.r, g.y, Math.cos(g.theta) * g.r, g.theta, 0, g.spin * g.t * squash, s, time);
    }

    for (const m of pools) {
      m.visible = m.count > 0 || m === glow;   // glow stays on: it reads the camera
      if (!m.count) continue;
      m.instanceMatrix.needsUpdate = true;
      if (m.instanceColor) m.instanceColor.needsUpdate = true;
    }
  }

  function reset() {
    resetRules(rules);
    for (const g of ghosts) g.t = 9;
    for (const m of pools) m.count = 0;
    camSeen = false;
  }
  return { update, reset };
}
