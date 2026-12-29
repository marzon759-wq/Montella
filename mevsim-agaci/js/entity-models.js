// Sculpted, vertex-painted models for seeds, power-ups and enemies. Geometry and canvas textures only; entities.js animates.
// Everything faces +z, y up, about one unit tall. Built with kit.js: smooth normals, painted creases.
import * as THREE from 'three';
import { TAU, clamp } from './config.js';
import { toyMaterial, paint, merge as join, lump, lathe, taperTube, ball } from './kit.js';

// ---- helpers ----
const V = (x, y, z) => new THREE.Vector3(x, y, z);
// Place a finished part: position, rotation, scale
const at = (g, x, y, z, rx = 0, ry = 0, rz = 0, sx = 1, sy = sx, sz = sx) =>
  g.applyMatrix4(new THREE.Matrix4().compose(V(x, y, z), new THREE.Quaternion().setFromEuler(new THREE.Euler(rx, ry, rz)), V(sx, sy, sz)));
const mix = (a, b, t) => new THREE.Color(a).lerp(new THREE.Color(b), clamp(t, 0, 1));
const step = (a, b, v) => { const t = clamp((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };
// Paint by a function of the vertex position -> THREE.Color
function tint(g, fn) {
  const p = g.attributes.position, out = new Float32Array(p.count * 3);
  for (let i = 0; i < p.count; i++) fn(p.getX(i), p.getY(i), p.getZ(i)).toArray(out, i * 3);
  g.setAttribute('color', new THREE.BufferAttribute(out, 3));
  return g;
}
// Merge, and deepen the colours: filmic tone mapping washes pale paint out
function merge(list) {
  const g = join(list), a = g.attributes.color.array;
  for (let i = 0; i < a.length; i += 3) {
    const l = a[i] * 0.3 + a[i + 1] * 0.59 + a[i + 2] * 0.11;
    for (let k = 0; k < 3; k++) a[i + k] = Math.max(0, l + (a[i + k] - l) * 1.4) * 0.84;
  }
  return g;
}
// Move vertices, then smooth
function shape(g, fn) {
  const p = g.attributes.position, v = V(0, 0, 0);
  for (let i = 0; i < p.count; i++) { v.fromBufferAttribute(p, i); fn(v); p.setXYZ(i, v.x, v.y, v.z); }
  g.computeVertexNormals();
  return g;
}
const both = (fn) => [fn(-1), fn(1)].flat();
// Box with truly round edges: the inner grid lines are pulled out to where the rounding starts
function rbox(w, h, d, r = 0.05, seg = 4) {
  const g = new THREE.BoxGeometry(w, h, d, seg, seg, seg), p = g.attributes.position, n = g.attributes.normal, v = V(0, 0, 0), c = V(0, 0, 0);
  const pull = (q, half) => { const a = Math.abs(q) / half; return a < 1e-6 ? 0 : Math.sign(q) * (half - (1 - a) * 2 * r); };
  for (let i = 0; i < p.count; i++) {
    v.set(pull(p.getX(i), w / 2), pull(p.getY(i), h / 2), pull(p.getZ(i), d / 2));
    c.set(clamp(v.x, r - w / 2, w / 2 - r), clamp(v.y, r - h / 2, h / 2 - r), clamp(v.z, r - d / 2, d / 2 - r));
    v.sub(c); if (v.lengthSq() < 1e-9) v.fromBufferAttribute(n, i);
    v.normalize(); n.setXYZ(i, v.x, v.y, v.z); v.multiplyScalar(r).add(c); p.setXYZ(i, v.x, v.y, v.z);
  }
  return g;
}
const tube = (pts, r0, r1 = r0, seg = 10, sides = 7) => taperTube(pts, (t) => r0 + (r1 - r0) * t, seg, sides);
const leaf = (len, wide, lo, hi) => paint(shape(ball(1, wide, 0.05, len / 2, 8), (v) => {   // pointed, cupped, along +z from the origin
  const t = v.z / len + 0.5; v.x *= 1.15 - t * 0.9; v.y += Math.abs(v.x) * 0.45 - t * t * len * 0.25; v.z += len / 2;
}), lo, hi);
// Curved spike: root at the origin, pointing up
const spike = (h, r, lo, hi, bend = 0.12) => tint(taperTube([[0, -0.03, 0], [0, h * 0.4, bend * h * 0.3], [0, h * 0.75, bend * h], [0, h, bend * h * 2]], (t) => r * (1 - t * 0.93), 6, 7), (x, y) => mix(lo, hi, step(0.25, 0.95, y / h)));
const O = V(0, 0, 0);
const along = (g, d, dist, base = O) => g.applyQuaternion(new THREE.Quaternion().setFromUnitVectors(V(0, 1, 0), d)).translate(d.x * dist + base.x, d.y * dist + base.y, d.z * dist + base.z);

// ---- materials ----
// toyMaterial plus a painted studio reflection (soft window + horizon): reads as polished without an environment map.
export function glossy(opts = {}, shine = 0.6, own = 0.35) {      // own = how much the reflection takes the object's colour
  const m = toyMaterial({ roughness: 0.32, ...opts }), base = m.onBeforeCompile;
  m.onBeforeCompile = (sh) => {
    base(sh);
    sh.fragmentShader = sh.fragmentShader.replace('#include <opaque_fragment>', `{
  vec3 rr = reflect(-normalize(vViewPosition), normal);
  float win = smoothstep(0.42, 0.62, rr.y) * smoothstep(0.98, 0.8, rr.y) * smoothstep(-0.75, -0.5, rr.x) * smoothstep(0.35, 0.05, rr.x);
  float sky = smoothstep(-0.15, 0.9, rr.y) * 0.22 + smoothstep(-0.35, -0.85, rr.y) * 0.12;
  outgoingLight += mix(vec3(1.0), diffuseColor.rgb * 1.6, ${own.toFixed(2)}) * (win + sky) * ${shine.toFixed(2)};
}
#include <opaque_fragment>`);
  };
  m.customProgramCacheKey = () => `toy1g${shine}_${own}`;
  return m;
}
// Sheet ghost: per-instance fade (aFade), hem waving in the vertex shader, bright rim.
export function ghostMaterial() {
  const m = toyMaterial({ transparent: true, roughness: 0.5, emissive: '#3b4fd0', emissiveIntensity: 0.35, rim: 1.1, rimColor: '#9ff6ff' }), base = m.onBeforeCompile;
  const uT = { value: 0 };
  m.userData.uT = uT;
  m.onBeforeCompile = (sh) => {
    base(sh);
    sh.uniforms.uT = uT;
    sh.vertexShader = sh.vertexShader.replace('#include <common>', '#include <common>\nattribute float aFade; varying float vFade; uniform float uT;')
      .replace('#include <begin_vertex>', `#include <begin_vertex>
vFade = aFade;
float hem = smoothstep(0.0, -0.6, position.y);
transformed.x += sin(uT * 4.0 + position.y * 6.0) * 0.07 * hem;
transformed.z += cos(uT * 3.1 + position.y * 5.0) * 0.06 * hem;`);
    sh.fragmentShader = sh.fragmentShader.replace('#include <common>', '#include <common>\nvarying float vFade;')
      .replace('#include <opaque_fragment>', 'diffuseColor.a *= mix(0.12, 0.93, vFade) + rimF * 0.3 * (0.3 + vFade);\n#include <opaque_fragment>');
  };
  m.customProgramCacheKey = () => 'toy1ghost';
  return m;
}

// ---- shared face and limb parts ----
export function eye() {           // unit eyeball looking +z
  const cap = (r, a, c0, c1) => paint(new THREE.SphereGeometry(r, 16, 3, 0, TAU, 0, a).rotateX(Math.PI / 2), c0, c1);
  return merge([
    paint(new THREE.SphereGeometry(1, 14, 8).rotateX(Math.PI / 2), '#e9e2f2', '#ffffff'),
    cap(1.02, 0.74, '#7a2c00', '#4a1500'), cap(1.035, 0.64, '#ffb01f', '#e2620a'), cap(1.05, 0.4, '#140a1c', '#140a1c'),
    at(paint(ball(0.17, 1, 1, 0.5, 8), '#ffffff'), -0.27, 0.36, 0.94), at(paint(ball(0.08, 1, 1, 0.5, 6), '#ffffff'), 0.26, -0.24, 1.0),
  ]);
}
// Upper eyelid: a half dome, near white so it can be tinted. Turn on x to blink, on z to scowl.
export const lid = () => tint(new THREE.SphereGeometry(1.1, 16, 6, 0, TAU, 0, Math.PI / 2), (x, y) => mix('#8f8f9c', '#ffffff', step(0, 0.35, y)));
export const brow = () => tint(taperTube([[-0.5, -0.06, 0], [-0.15, 0.05, 0.02], [0.2, 0.06, 0.02], [0.5, -0.03, 0]], (t) => 0.1 + 0.07 * Math.sin(t * Math.PI), 10, 8), (x, y) => mix('#b9b9c4', '#ffffff', step(-0.1, 0.1, y)));
// Limb: from the origin to (0,1,0), radius 1 at the root. Tinted per instance.
export const limb = () => tint(lathe([[0, -0.06], [0.7, -0.03], [1, 0.08], [0.92, 0.5], [0.8, 0.92], [0.55, 1.03], [0, 1.06]], 9, 9), (x, y) => mix('#a9a4b8', '#ffffff', step(-0.1, 0.5, y)));

// ---- seeds and power-ups ----
export function seed() {          // light: dozens on screen
  const body = lathe([[0, -0.35], [0.045, -0.3], [0.17, -0.17], [0.215, 0], [0.19, 0.13]], 12, 6);
  const cap = shape(lathe([[0.2, 0.05], [0.255, 0.08], [0.25, 0.17], [0.16, 0.26], [0, 0.3]], 12, 5), (v) => { const a = Math.atan2(v.x, v.z), k = 1 + Math.sin(a * 7 + v.y * 40) * 0.035; v.x *= k; v.z *= k; });
  return merge([
    tint(body, (x, y) => mix('#fff0a0', '#ffb400', step(-0.36, -0.12, y)).lerp(new THREE.Color('#d97a00'), step(0.02, 0.12, y) * 0.7)),
    tint(cap, (x, y, z) => mix('#a34a00', '#ff9d1c', step(0.05, 0.24, y)).multiplyScalar(0.86 + 0.14 * Math.sin(Math.atan2(x, z) * 7 + y * 40))),
    paint(tube([[0, 0.27, 0], [0.015, 0.34, 0], [0.06, 0.4, 0]], 0.035, 0.028, 3, 4), '#8a3d00', '#c56a10'),
  ]);
}
function acorn(cLo, cHi, capLo, capHi, seg = 28) {
  const body = lathe([[0, -0.42], [0.035, -0.37], [0.16, -0.25], [0.265, -0.05], [0.26, 0.12]], seg, 16);
  const cap = shape(lathe([[0.22, 0.05], [0.315, 0.07], [0.325, 0.15], [0.25, 0.28], [0.1, 0.35], [0, 0.36]], seg * 2, 16), (v) => {
    const a = Math.atan2(v.x, v.z), k = 1 + 0.045 * Math.sin(a * 11 + v.y * 34) * Math.sin(a * 11 - v.y * 34); v.x *= k; v.z *= k;   // woven scales
  });
  return [
    tint(body, (x, y) => mix(cLo, cHi, step(-0.42, 0, y)).multiplyScalar(1 - 0.45 * step(-0.02, 0.09, y))),
    tint(cap, (x, y, z) => { const a = Math.atan2(x, z); return mix(capLo, capHi, step(0.05, 0.32, y)).multiplyScalar(0.8 + 0.3 * Math.sin(a * 11 + y * 34) * Math.sin(a * 11 - y * 34)); }),
    paint(tube([[0, 0.33, 0], [0.02, 0.42, 0], [0.09, 0.51, 0.01]], 0.045, 0.036, 6, 8), capLo, capHi),
  ];
}
export const shieldAcorn = () => merge(acorn('#ffcf7d', '#e8742a', '#6b3115', '#b5652f'));
export function goldAcorn() {     // the rare one: polished, with a laurel and a jewelled band
  const parts = acorn('#fff3b0', '#ffc21a', '#c96f00', '#ffd23f', 32);
  parts.push(paint(new THREE.TorusGeometry(0.29, 0.035, 8, 32).rotateX(Math.PI / 2).translate(0, 0.055, 0), '#ff9a00', '#fff0a0'));
  for (let i = 0; i < 6; i++) parts.push(paint(ball(0.04, 1, 1, 1, 8).translate(Math.sin((i / 6) * TAU) * 0.32, 0.055, Math.cos((i / 6) * TAU) * 0.32), '#ff3d6e', '#ff9db8'));
  for (const s of [-1, 1]) for (let i = 0; i < 5; i++) {
    const a = 0.35 + i * 0.36;
    parts.push(at(leaf(0.19, 0.055, '#ff9d00', '#ffe873'), s * Math.sin(a) * 0.44, -0.06 - Math.cos(a) * 0.4, 0.02, -Math.PI / 2 + 0.2, 0, s * 0.5));
  }
  return merge(parts);
}

export function dandelion() {
  const parts = [
    paint(tube([[0.05, -0.8, 0], [-0.02, -0.55, 0], [0.02, -0.25, 0], [0, 0.02, 0]], 0.045, 0.03, 10, 8), '#2f8a35', '#8fe05a'),
    at(leaf(0.42, 0.1, '#3a9c3c', '#a5e86a'), 0.02, -0.7, 0, -0.5, 1.3, 0), at(leaf(0.36, 0.09, '#3a9c3c', '#a5e86a'), 0.0, -0.62, 0, -0.6, -1.5, 0),
    tint(lump(ball(0.13, 1, 0.9, 1, 14), 0.03, 14), (x, y) => mix('#c97a1a', '#ffd469', step(-0.1, 0.1, y))).translate(0, 0.08, 0),
  ];
  const n = 46, d = V(0, 0, 0), c = V(0, 0.08, 0);
  for (let i = 0; i < n; i++) {     // stalks ending in feathery parachutes
    const y = 1 - (2 * (i + 0.5)) / n, r = Math.sqrt(1 - y * y), a = i * 2.39996, far = i % 2 ? 0.27 : 0.33;
    d.set(Math.cos(a) * r, y, Math.sin(a) * r);
    parts.push(along(paint(new THREE.CylinderGeometry(0.006, 0.009, far, 3, 1, true), '#9fd8f2').translate(0, far / 2, 0), d, 0, c));
    for (let k = 0; k < 5; k++) {
      const g = new THREE.ConeGeometry(0.017, 0.15, 3, 1, true).translate(0, 0.07, 0).rotateZ(0.95).rotateY((k / 5) * TAU);
      parts.push(along(tint(g, (x, q) => mix('#a5dcff', '#ffffff', q * 14)), d, far, c));
    }
  }
  return merge(parts);
}
export function magnetFlower() {
  const parts = [], red = ['#a30d22', '#ff3a42'];
  for (let ring = 0; ring < 2; ring++) for (let i = 0; i < 7; i++) {
    const a = ((i + ring * 0.5) / 7) * TAU, g = shape(ball(1, 0.13, 0.24, 0.035, 9), (v) => { v.z += v.y * v.y * (ring ? 2.2 : 1.2) - Math.abs(v.x) * 0.3; });
    parts.push(tint(g, (x, y) => mix(ring ? '#ff6f95' : '#ff93ae', '#ffe6ea', step(-0.22, 0.2, y))).translate(0, ring ? 0.24 : 0.33, 0).rotateZ(a).translate(0, 0.06, ring ? -0.06 : -0.13));
  }
  parts.push(tint(new THREE.TorusGeometry(0.215, 0.1, 14, 24, Math.PI).rotateZ(Math.PI).translate(0, 0.03, 0.1), (x, y) => mix(red[0], red[1], step(-0.3, 0, y))));
  parts.push(...both((s) => [
    paint(new THREE.CylinderGeometry(0.1, 0.1, 0.16, 16, 1, true).translate(s * 0.215, 0.11, 0.1), red[1]),
    paint(lathe([[0.1, 0], [0.108, 0.02], [0.108, 0.12], [0.09, 0.15], [0, 0.155]], 16, 14).translate(s * 0.215, 0.19, 0.1), '#b9c6d8', '#ffffff'),
    at(leaf(0.36, 0.09, '#2f8a35', '#a5e86a'), 0, -0.6, 0, -0.5, s * 1.35, 0),
  ]));
  parts.push(tint(lump(ball(0.1, 1, 1, 0.7, 12), 0.03, 20), (x, y) => mix('#e08a00', '#ffe25a', step(-0.08, 0.06, y))).translate(0, 0.07, 0.05));
  parts.push(paint(tube([[0.03, -0.8, -0.04], [-0.02, -0.5, -0.05], [0, -0.1, -0.06]], 0.045, 0.035, 8, 8), '#2f8a35', '#8fe05a'));
  return merge(parts);
}
export function hourglass() {
  const profile = [[0.03, 0], [0.05, 0.03], [0.2, 0.16], [0.23, 0.28], [0.19, 0.37]], gold = ['#c57600', '#ffdf5e'];
  const parts = [
    tint(lathe(profile, 24, 16), (x, y) => mix('#ffb52e', '#bdf3ff', step(0.12, 0.16, y)).lerp(new THREE.Color('#ffffff'), step(0.28, 0.37, y) * 0.6)),
    tint(lathe(profile, 24, 16).rotateX(Math.PI), (x, y) => mix('#ffcf52', '#c9f6ff', step(-0.2, -0.15, y)).multiplyScalar(0.96)),
  ];
  for (const s of [-1, 1]) {
    parts.push(paint(lathe([[0, 0], [0.27, 0], [0.31, 0.03], [0.31, 0.07], [0.26, 0.11], [0, 0.11]], 28, 20).rotateX(s < 0 ? Math.PI : 0).translate(0, s * 0.36, 0), ...gold));
    parts.push(paint(ball(0.06, 1, 0.8, 1, 10).translate(0, s * 0.49, 0), '#0f86d8', '#7fe0ff'));
  }
  for (let i = 0; i < 3; i++) { const a = (i / 3) * TAU + 0.5; parts.push(paint(lathe([[0.025, -0.37], [0.03, -0.2], [0.05, 0], [0.03, 0.2], [0.025, 0.37]], 8, 12).translate(Math.sin(a) * 0.26, 0, Math.cos(a) * 0.26), ...gold)); }
  return merge(parts);
}
export function heart() {
  const g = shape(new THREE.SphereGeometry(1, 32, 24), (v) => {
    const x = v.x, y = v.y, low = Math.max(0, -y);
    v.x = x * (0.46 - 0.12 * low * low); v.y = y * 0.44 + Math.pow(Math.abs(x), 0.85) * 0.24 * (0.55 + 0.45 * y) - 0.08 - low * 0.06; v.z *= 0.25 + 0.03 * y;
  });
  return merge([tint(g, (x, y) => mix('#c4003c', '#ff4d74', step(-0.5, 0.3, y))), at(paint(ball(0.09, 1.3, 0.7, 0.3, 12), '#ffd9e4', '#ffffff'), -0.21, 0.19, 0.2, -0.35, -0.35, 0.6)]);
}
// Chest: origin at the bottom centre; the lid's hinge is its own origin
const WOOD = ['#6f3518', '#c4793a'], GOLD = ['#c06c00', '#ffd84f'];
export const LID_AT = [0, 0.46, -0.31];
export function chestBase() {
  const parts = [paint(rbox(1.02, 0.44, 0.62, 0.07).translate(0, 0.25, 0), '#4a200e', '#6b3417')];
  for (let i = 0; i < 3; i++) for (const s of [-1, 1]) parts.push(paint(rbox(0.96, 0.125, 0.06, 0.028, 2).translate(0, 0.125 + i * 0.135, s * 0.31), WOOD[0], i & 1 ? '#b56a30' : WOOD[1]));
  for (const x of [-0.46, 0.46]) {
    parts.push(paint(rbox(0.14, 0.5, 0.72, 0.035, 3).translate(x, 0.25, 0), ...GOLD));
    for (const y of [0.12, 0.34]) parts.push(paint(ball(0.032, 1, 1, 0.7, 8).translate(x, y, 0.365), '#ffb300', '#fff6c0'));
    for (const z of [-0.22, 0.22]) parts.push(paint(ball(0.08, 1, 0.7, 1, 8).translate(x * 0.87, 0.04, z), ...GOLD));
  }
  parts.push(paint(rbox(1.08, 0.08, 0.7, 0.03, 3).translate(0, 0.445, 0), ...GOLD));
  parts.push(tint(lump(ball(1, 0.44, 0.08, 0.25, 18), 0.03, 9), (x, y) => mix('#ff9a00', '#fff2a0', step(-0.05, 0.09, y))).translate(0, 0.475, 0));   // coins inside
  for (const [x, z, a] of [[-0.24, 0.05, 0.4], [0.15, 0.08, -0.5], [0.3, -0.06, 0.8]]) parts.push(at(paint(new THREE.CylinderGeometry(0.1, 0.1, 0.03, 14), '#ffb300', '#fff2a0'), x, 0.55, z, a, 0, a * 0.7));
  return merge(parts);
}
export function chestLid() {
  const vault = (r, w, x, c0, c1) => {             // barrel top along x, hinge line at z = 0
    const pts = [], n = 18, idx = [];
    for (let k = 0; k < 2; k++) for (let i = 0; i <= n; i++) { const a = (i / n) * Math.PI; pts.push(x + (k ? w : -w) / 2, Math.sin(a) * r * 0.95, 0.31 + Math.cos(a) * r); }
    for (let i = 0; i < n; i++) idx.push(i, i + n + 1, i + 1, i + 1, i + n + 1, i + n + 2);
    const base = pts.length / 3;                    // end caps
    for (let k = 0; k < 2; k++) for (let i = 0; i <= n; i++) { const a = (i / n) * Math.PI; pts.push(x + (k ? w : -w) / 2, Math.sin(a) * r * 0.95, 0.31 + Math.cos(a) * r); }
    for (let i = 1; i < n; i++) { idx.push(base, base + i, base + i + 1); const b = base + n + 1; idx.push(b, b + i + 1, b + i); }
    const out = new THREE.BufferGeometry();
    out.setAttribute('position', new THREE.Float32BufferAttribute(pts, 3)); out.setIndex(idx); out.computeVertexNormals();
    return tint(out, (a, y) => mix(c0, c1, step(-0.02, r, y)));
  };
  const parts = [vault(0.33, 0.94, 0, WOOD[0], '#cf8544'), vault(0.365, 0.15, -0.46, ...GOLD), vault(0.365, 0.15, 0.46, ...GOLD), vault(0.35, 0.13, 0, ...GOLD)];
  for (let i = 1; i < 6; i++) { const a = (i / 6) * Math.PI; parts.push(paint(tube([[-0.4, 0, 0], [0.4, 0, 0]], 0.014, 0.014, 2, 5), '#4a200e').translate(0, Math.sin(a) * 0.312, 0.31 + Math.cos(a) * 0.33)); }
  parts.push(paint(rbox(1.08, 0.07, 0.7, 0.03, 3).translate(0, 0.02, 0.31), ...GOLD));
  parts.push(paint(rbox(0.26, 0.26, 0.09, 0.05, 4).translate(0, 0, 0.67), '#d98500', '#fff0a0'));
  parts.push(paint(ball(0.05, 1, 1, 0.4, 10).translate(0, 0.02, 0.715), '#3a1606'), paint(rbox(0.035, 0.09, 0.03, 0.012, 2).translate(0, -0.045, 0.712), '#3a1606'));
  return merge(parts);
}
export function halo() {          // ring with soft beads, tinted per instance
  const parts = [paint(new THREE.TorusGeometry(0.76, 0.026, 8, 44), '#ffffff')];
  for (let i = 0; i < 8; i++) { const a = (i / 8) * TAU; parts.push(paint(ball(i & 1 ? 0.035 : 0.06, 1, 1, 1, 8).translate(Math.cos(a) * 0.76, Math.sin(a) * 0.76, 0), '#ffffff')); }
  return merge(parts);
}

// ---- enemies ----
export function beeBody() {
  const K = '#2e1a33', parts = [];
  const body = shape(new THREE.SphereGeometry(1, 24, 26).rotateX(Math.PI / 2), (v) => { const k = 1 + 0.12 * Math.sin((v.z + 0.4) * 2); v.x *= 0.39 * k; v.y *= 0.38 * k; v.z *= 0.46; });
  parts.push(tint(body, (x, y, z) => {
    const s = Math.max(step(-0.33, -0.3, z) * step(-0.14, -0.17, z), step(-0.015, 0.015, z) * step(0.17, 0.14, z), step(-0.4, -0.43, z));
    return mix('#f0a000', '#ffe15a', step(-0.2, 0.38, y)).lerp(new THREE.Color(K), s).multiplyScalar(0.8 + 0.2 * step(-0.38, 0.05, y));
  }).translate(0, 0, -0.1));
  parts.push(tint(ball(0.3, 1, 0.96, 0.9, 22), (x, y) => mix('#f09a00', '#ffdc4a', step(-0.25, 0.2, y))).translate(0, 0.05, 0.3));
  for (let i = 0; i < 15; i++) {   // fluffy collar
    const a = (i / 15) * TAU, k = 1 + (i % 3) * 0.12;
    parts.push(paint(ball(0.1 * k, 1, 1, 0.8, 8).translate(Math.cos(a) * 0.29, 0.02 + Math.sin(a) * 0.28, 0.13), '#ffdf9a', '#fffbe8'));
  }
  parts.push(paint(lathe([[0.09, 0], [0.085, 0.05], [0.04, 0.17], [0.004, 0.3]], 12, 12).rotateX(-Math.PI / 2).translate(0, -0.01, -0.53), '#e0203c', '#ff8a7a'));
  parts.push(paint(tube([[-0.085, -0.13, 0.545], [0, -0.095, 0.575], [0.085, -0.13, 0.545]], 0.018, 0.018, 8, 6), '#4a1530'));   // frown
  parts.push(...both((s) => [
    paint(ball(0.06, 1, 0.65, 0.5, 10).translate(s * 0.215, -0.045, 0.49), '#ff6a3c', '#ff9a68'),
    at(spike(0.075, 0.022, '#ffffff', '#ffffff', 0), s * 0.045, -0.105, 0.565, Math.PI),
    paint(tube([[s * 0.09, 0.3, 0.32], [s * 0.13, 0.44, 0.36], [s * 0.2, 0.53, 0.46]], 0.018, 0.014, 8, 6), K),
    paint(ball(0.05, 1, 1, 1, 10).translate(s * 0.205, 0.54, 0.475), '#d0331f', '#ff8a4a'),
    ...[-0.02, 0.1, 0.2].map((z) => paint(tube([[s * 0.2, -0.27, z], [s * 0.27, -0.37, z + 0.02], [s * 0.2, -0.45, z + 0.05]], 0.032, 0.022, 6, 6), K, '#54305c')),
  ]));
  return merge(parts);
}
// Hinged at the origin, reaching +x
export const beeWing = () => {
  const w = (l, h, x, y, a) => at(tint(shape(ball(1, l, 0.018, h, 14), (v) => { v.z *= 1 + v.x * 1.1; }), (px, py, pz) => mix('#8fd6ff', '#ffffff', step(0, 0.35, Math.hypot(px + 0.2, pz)))), x, y, 0, 0, a, 0);
  const vein = (z) => paint(tube([[0.04, 0.02, 0], [0.28, 0.022, z * 0.5], [0.5, 0.02, z]], 0.012, 0.006, 5, 4), '#6fb4e0');
  return merge([w(0.29, 0.15, 0.28, 0, 0), w(0.2, 0.11, 0.17, -0.05, -0.5), vein(0.09), vein(-0.07)]);
};

export function owlBody() {
  const D = ['#4a2f63', '#8a62a0'], parts = [];
  const b = lathe([[0, -0.52], [0.2, -0.5], [0.4, -0.32], [0.47, -0.05], [0.44, 0.2], [0.4, 0.34], [0.26, 0.47], [0, 0.52]], 28, 22).scale(1, 1, 0.92);
  parts.push(tint(b, (x, y, z) => mix(...D, step(-0.5, 0.45, y)).lerp(new THREE.Color('#f0d3d8'), step(0.18, 0.3, z) * step(0.3, 0.05, Math.abs(x)) * step(0.05, -0.05, y) * 0.7)));
  for (let row = 0; row < 4; row++) for (let i = 0, n = 5 - (row > 2 ? 2 : row & 1); i < n; i++) {     // belly scallops
    const a = (i - (n - 1) / 2) * 0.3, y = -0.03 - row * 0.115, r = [0.45, 0.44, 0.4, 0.33][row];
    const g = tint(ball(0.085, 1, 1.05, 0.38, 9), (x, q) => mix('#c98fa6', '#fff0e6', step(-0.02, -0.075, q)));
    parts.push(at(g, Math.sin(a) * r, y, Math.cos(a) * r * 0.92, 0.12 + row * 0.12, a, 0));
  }
  parts.push(...both((s) => [
    at(tint(ball(1, 0.225, 0.235, 0.085, 20), (x, y) => mix('#fff2df', '#c78fae', step(0.13, 0.23, Math.hypot(x, y)))), s * 0.175, 0.15, 0.35, -0.08, s * 0.36, 0),
    paint(taperTube([[s * 0.2, 0.36, 0.05], [s * 0.3, 0.52, 0.04], [s * 0.42, 0.68, -0.02]], (t) => 0.125 * (1 - t * 0.88), 9, 9), '#6a4682', '#3c2452'),
    paint(taperTube([[s * 0.21, 0.38, 0.1], [s * 0.3, 0.52, 0.09], [s * 0.39, 0.63, 0.03]], (t) => 0.07 * (1 - t * 0.85), 7, 7), '#ffb3c4', '#e2788f'),
    ...[-0.075, 0, 0.075].map((d) => paint(taperTube([[s * 0.17 + d * 0.6, -0.5, 0.12], [s * 0.17 + d, -0.54, 0.22], [s * 0.17 + d * 1.3, -0.6, 0.28]], (t) => 0.045 * (1.1 - t * 0.75), 6, 7), '#c95a00', '#ffb03a')),
  ]));
  parts.push(paint(taperTube([[0, 0.12, 0.42], [0, 0.07, 0.5], [0, -0.03, 0.52]], (t) => 0.075 * (1.05 - t * 0.9), 8, 10), '#e06a00', '#ffc04a'));
  for (const [x, a] of [[-0.1, 0.25], [0, 0], [0.1, -0.25]]) parts.push(at(paint(ball(1, 0.09, 0.22, 0.04, 10), '#2f1c45', '#5e3f78'), x, -0.5, -0.32, 0.6, 0, a));
  return merge(parts);
}
export function owlWing() {      // hinge at the origin, reaches +x; used twice per side (arm + tip)
  const parts = [paint(taperTube([[-0.05, 0.02, 0], [0.18, 0.06, 0], [0.42, 0, 0]], (t) => 0.13 * (1 - t * 0.35), 9, 10), '#5b3d75', '#8f69a6').scale(1, 1, 0.55)];
  for (let i = 0; i < 6; i++) parts.push(at(tint(ball(1, 0.065, 0.19, 0.026, 7), (x, y) => mix('#3a2352', '#9a78b4', step(-0.15, 0.12, y))), 0.03 + i * 0.075, -0.13 - Math.sin(i * 0.6) * 0.05, -0.02 + (i & 1) * 0.02, 0, 0, 0.1 + i * 0.12));
  for (let i = 0; i < 4; i++) parts.push(at(paint(ball(1, 0.06, 0.1, 0.03, 6), '#70508c', '#a988c2'), 0.05 + i * 0.1, -0.05, 0.05, 0, 0, 0.15 + i * 0.1));
  return merge(parts);
}

const SPINE = ['#ff2d55', '#fff0c2'];
const ray = (a, t) => V(Math.sin(a) * Math.cos(t), Math.cos(a) * Math.cos(t), Math.sin(t)).normalize();   // a: tilt to the side, t: tilt forward
export function wormSeg() {
  const parts = [tint(ball(0.235, 1, 0.98, 1, 18), (x, y) => mix('#e77be0', '#7a1fa8', step(-0.13, -0.04, y)).lerp(new THREE.Color('#b148dd'), step(0.05, 0.23, y)).multiplyScalar(0.72 + 0.28 * step(0.225, 0.13, Math.abs(x))))];
  for (const [a, t] of [[0, 0.05], [0, 0.95], [0, -0.85], [0.5, 0.5], [-0.5, 0.5], [0.1, 1.5]]) {
    const d = ray(a, t);
    parts.push(along(paint(ball(0.055, 1, 0.5, 1, 8), '#ff9ad0'), d, 0.225), along(spike(a || t > 0.1 || t < 0 ? 0.2 : 0.27, 0.045, ...SPINE), d, 0.225));
  }
  for (const z of [-0.12, 0.12]) parts.push(paint(ball(0.065, 1, 0.9, 1.1, 8).translate(0, -0.22, z), '#3f0f5c', '#6b1f8f'));
  return merge(parts);
}
export function wormHead() {
  const parts = [tint(shape(ball(0.3, 1.02, 0.96, 0.95, 24), (v) => { if (v.y < 0) v.z += Math.max(0, v.z) * 0.12; }), (x, y) => mix('#8f1240', '#ff4a6a', step(-0.25, 0.22, y)))];
  for (const [a, t, h] of [[0, -0.1, 0.32], [0.55, -0.1, 0.27], [-0.55, -0.1, 0.27], [1.15, -0.2, 0.2], [-1.15, -0.2, 0.2], [0.3, -0.75, 0.24], [-0.3, -0.75, 0.24]]) parts.push(along(spike(h, 0.055, '#7a1fa8', '#ffd0ea'), ray(a, t), 0.28));
  parts.push(paint(taperTube([[-0.12, -0.125, 0.265], [0, -0.1, 0.31], [0.12, -0.125, 0.265]], () => 0.035, 10, 8), '#3a0620'));
  parts.push(...both((s) => [
    at(spike(0.1, 0.028, '#ffffff', '#fff3d0', 0), s * 0.065, -0.115, 0.3, Math.PI),
    paint(ball(0.055, 1, 0.7, 0.5, 8).translate(s * 0.215, -0.07, 0.215), '#ff8fb0', '#ffb3c8'),
  ]));
  return merge(parts);
}

export function snailBody() {     // slug foot, neck and head; eyes sit on stalks (drawn separately)
  const slug = shape(taperTube([[0, 0.06, -0.62], [0, 0.09, -0.35], [0, 0.12, 0], [0, 0.15, 0.24], [0, 0.32, 0.42], [0, 0.46, 0.5]], (t) => 0.05 + 0.15 * Math.sin((Math.min(1, t * 1.55) * Math.PI) / 2), 30, 18),
    (v) => { if (v.y < 0.02) { v.y = 0.02 - (0.02 - v.y) * 0.15; v.x *= 1.25; } });
  const parts = [tint(slug, (x, y, z) => mix('#e8a25a', '#ffe0a0', step(0, 0.3, y)).lerp(new THREE.Color('#ffd0b0'), step(0.3, 0.55, y)).multiplyScalar(0.94 + 0.06 * Math.sin(z * 34)))];
  parts.push(tint(ball(0.215, 1.05, 0.95, 1, 20), (x, y) => mix('#f2b070', '#ffe6b0', step(-0.15, 0.15, y))).translate(0, 0.45, 0.52));
  parts.push(paint(taperTube([[-0.08, 0.35, 0.7], [0, 0.375, 0.735], [0.08, 0.35, 0.7]], () => 0.018, 8, 6), '#7a2f1a'));
  parts.push(...both((s) => [
    paint(ball(0.055, 1, 0.7, 0.5, 10).translate(s * 0.145, 0.39, 0.66), '#ff7a6a', '#ffa592'),
    paint(tube([[s * 0.06, 0.31, 0.68], [s * 0.1, 0.25, 0.76], [s * 0.12, 0.24, 0.8]], 0.028, 0.02, 5, 6), '#f2b070', '#ffe0a0'),
  ]));
  for (let i = 0; i < 9; i++) parts.push(...both((s) => paint(ball(0.05, 1, 0.5, 1.2, 7).translate(s * (0.2 - Math.abs(i - 5) * 0.014), 0.035, -0.5 + i * 0.105), '#d98a48', '#ffc88a')));   // frilled skirt
  return merge(parts);
}
export function snailShell() {    // spiral in the y-z plane around the origin, rolls on x
  const pts = [], n = 26;
  for (let i = 0; i <= n; i++) { const t = i / n, a = -t * 2.35 * TAU - 0.5, r = 0.02 + 0.27 * Math.pow(t, 1.15); pts.push([Math.sin((1 - t) * 1.4) * 0.03, Math.cos(a) * r, Math.sin(a) * r]); }
  const seg = 72, sides = 11, g = taperTube(pts, (t) => 0.045 + 0.165 * Math.pow(t, 1.1) * (t > 0.96 ? 1.08 : 1), seg, sides);
  const col = new Float32Array(g.attributes.position.count * 3), hi = new THREE.Color('#ffc36b'), lip = new THREE.Color('#fff0d0'), c = new THREE.Color();
  for (let i = 0; i <= seg; i++) for (let j = 0; j <= sides; j++) {
    const t = i / seg;               // painted growth bands
    c.set('#ff4f8b').lerp(hi, step(0.35, 0.65, Math.sin(t * 92) * 0.5 + 0.5)).lerp(lip, step(0.985, 1, t)).multiplyScalar(0.72 + 0.28 * step(0.35, 0.9, Math.abs(Math.sin((j / sides) * TAU + 0.6))));
    c.toArray(col, (i * (sides + 1) + j) * 3);
  }
  g.setAttribute('color', new THREE.BufferAttribute(col, 3));
  return merge([g, ...both((s) => paint(ball(1, 0.05, 0.14, 0.14, 12).translate(s * 0.075, 0, 0), '#ff9a5a', '#fff0d0'))]);
}

export function plantBase() {     // rosette of leaves around the stem's foot
  const parts = [paint(lump(ball(0.2, 1.1, 0.55, 1.1, 14), 0.04, 8).translate(0, 0.05, 0), '#23632f', '#4fae3f')];
  for (let i = 0; i < 7; i++) parts.push(at(leaf(0.44 + (i % 3) * 0.05, 0.13, '#1f6b33', i & 1 ? '#8fdc4a' : '#62c13f'), 0, 0.06, 0, -0.35 - (i % 2) * 0.3).rotateY((i / 7) * TAU + 0.3));
  return merge(parts);
}
export function plantHead() {     // round pitcher with a puckered mouth toward +z; origin = where the neck joins
  const bulb = shape(new THREE.SphereGeometry(0.36, 28, 20).rotateX(Math.PI / 2), (v) => { v.x *= 1.06; if (v.z > 0.2) { v.x *= 0.9; v.y *= 0.9; } });
  const parts = [tint(bulb, (x, y, z) => {
    const spots = step(0.55, 0.8, Math.sin(x * 17 + 1) * Math.sin(y * 19) * Math.cos(z * 15 + 0.6));
    return mix('#d9e86a', '#58b83a', step(-0.3, 0.12, y)).lerp(new THREE.Color('#e0407c'), spots * 0.85).multiplyScalar(0.8 + 0.2 * step(-0.35, 0, y));
  }).translate(0, 0.16, 0.06)];
  parts.push(tint(new THREE.TorusGeometry(0.15, 0.072, 12, 26), (x, y, z) => mix('#b3123f', '#ff6a8c', step(-0.05, 0.07, z))).translate(0, 0.07, 0.4));
  parts.push(paint(ball(0.15, 1, 1, 0.35, 14).translate(0, 0.07, 0.37), '#2a0616', '#4d0c28'));
  for (let i = 0; i < 6; i++) { const a = (i / 6) * TAU + 0.5; parts.push(at(spike(0.09, 0.026, '#ffffff', '#fffbe0', 0), Math.cos(a) * 0.135, 0.07 + Math.sin(a) * 0.135, 0.43, 0, 0, a + Math.PI / 2)); }
  for (let i = 0; i < 5; i++) parts.push(at(leaf(0.4 - Math.abs(i - 2) * 0.05, 0.1, '#2d8a35', '#b6f060'), (i - 2) * 0.07, 0.46, -0.04, -1.25 + 0.1 * Math.abs(i - 2)));    // crest
  parts.push(...both((s) => at(leaf(0.4, 0.11, '#2d8a35', '#9be34e'), s * 0.24, 0.02, -0.05, 0.1, s * 1.9, 0)));
  return merge(parts);
}
export const blob = () => merge([tint(lump(ball(0.2, 1, 1, 1, 18), 0.05, 7), (x, y) => mix('#7a1fc0', '#d95bff', step(-0.18, 0.16, y))), paint(ball(0.055, 1, 1, 1, 8).translate(0.13, 0.12, 0.1), '#ffc8ff'), paint(ball(0.035, 1, 1, 1, 8).translate(-0.12, -0.05, 0.16), '#ffc8ff')]);

export function spiderBody() {   // hangs upright; abdomen on top, big face below
  const ab = shape(ball(0.38, 1, 1.02, 0.95, 28), (v) => { v.y += Math.max(0, v.y) * 0.12; });
  const parts = [tint(ab, (x, y, z) => {
    const w = Math.abs(Math.sin(y * 13)) * 0.1, mark = z > 0 ? step(0.03, 0, Math.abs(x) - w * step(0.36, 0.2, Math.abs(y))) : 0;
    return mix('#2a1438', '#6b3a86', step(-0.35, 0.35, y)).lerp(new THREE.Color('#ff8a1f'), mark);
  }).translate(0, 0.27, -0.12)];
  for (let i = 0; i < 13; i++) { const a = (i / 13) * TAU; parts.push(at(spike(0.13, 0.05, '#8a56a8', '#d0a0e6', 0.4), Math.sin(a) * 0.2, 0.08, -0.02 + Math.cos(a) * 0.17, Math.cos(a) * 0.9, 0, -Math.sin(a) * 0.9)); }
  parts.push(tint(ball(0.29, 1.08, 0.92, 0.95, 24), (x, y) => mix('#3d1f52', '#7f4a9c', step(-0.25, 0.2, y))).translate(0, -0.12, 0.08));
  parts.push(paint(taperTube([[-0.09, -0.27, 0.315], [0, -0.25, 0.34], [0.09, -0.27, 0.315]], () => 0.016, 8, 6), '#1c0a26'));
  parts.push(...both((s) => [
    at(spike(0.13, 0.04, '#ff8a1f', '#fff3d0', 0.2), s * 0.075, -0.275, 0.3, Math.PI),
    paint(ball(0.05, 1, 1, 0.8, 10).translate(s * 0.255, 0.035, 0.255), '#ff5a1f', '#ffd257'), paint(ball(0.035, 1, 1, 0.8, 8).translate(s * 0.17, 0.115, 0.27), '#ff5a1f', '#ffd257'),
  ]));
  parts.push(paint(ball(0.05, 1, 1.2, 1, 8).translate(0, 0.7, -0.1), '#ffd9a0', '#ffffff'));
  return merge(parts);
}

export function penguinBody() {   // origin at the belly's middle
  const b = lathe([[0, -0.42], [0.2, -0.41], [0.35, -0.27], [0.37, -0.05], [0.31, 0.15], [0.2, 0.29], [0, 0.33]], 28, 20);
  const parts = [tint(b, (x, y, z) => mix('#16264f', '#3f64a8', step(-0.4, 0.3, y)).lerp(mix('#cfe2f7', '#ffffff', step(-0.35, 0, y)), step(0.09, 0.15, z - Math.abs(x) * 0.35)))];
  parts.push(tint(new THREE.TorusGeometry(0.235, 0.075, 10, 26).rotateX(Math.PI / 2).translate(0, 0.21, 0), (x, y, z) => new THREE.Color(Math.sin(Math.atan2(x, z) * 9) > 0 ? '#ff3b4e' : '#ffe9c9').multiplyScalar(0.75 + 0.25 * step(0.14, 0.24, y))));
  parts.push(at(paint(rbox(0.13, 0.32, 0.05, 0.024, 3), '#ffe9c9', '#ff3b4e'), 0.15, 0.05, 0.31, -0.25, 0.2, 0.2));   // scarf tail
  parts.push(...both((s) => [-0.075, 0, 0.075].map((d) => paint(taperTube([[s * 0.15, -0.4, 0.08], [s * 0.16 + d * 0.8, -0.43, 0.2], [s * 0.17 + d * 1.4, -0.435, 0.3]], (t) => 0.05 * (1.1 - t * 0.5), 6, 7), '#d95f00', '#ffa62e'))));
  parts.push(at(paint(ball(1, 0.09, 0.05, 0.17, 10), '#16264f', '#2d4a86'), 0, -0.34, -0.33, 0.5));
  return merge(parts);
}
export function penguinHead() {   // origin at the neck
  const parts = [tint(ball(0.3, 1.04, 0.95, 1, 26), (x, y, z) => mix('#1b2f60', '#4a72b8', step(-0.2, 0.28, y)).lerp(new THREE.Color('#ffffff'), step(0.12, 0.17, z - Math.abs(Math.abs(x) - 0.11) * 0.75 - Math.max(0, y - 0.02) * 0.55))).translate(0, 0.22, 0)];
  parts.push(paint(taperTube([[0, 0.15, 0.25], [0, 0.145, 0.36], [0, 0.11, 0.45]], (t) => 0.085 * (1.05 - t * 0.85), 9, 12), '#e86a00', '#ffb638').scale(1.25, 1, 1));
  parts.push(...both((s) => paint(ball(0.055, 1, 0.65, 0.5, 10).translate(s * 0.215, 0.13, 0.225), '#ff8d9c', '#ffb3bd')));
  for (const [x, a, h] of [[0, 0, 0.2], [-0.05, 0.5, 0.16], [0.05, -0.45, 0.17]]) parts.push(at(spike(h, 0.035, '#2b4684', '#6a96dc', -0.5), x, 0.48, -0.02, -0.4, 0, a));
  return merge(parts);
}
// Flipper: hinge at the origin, hangs down
export const flipper = () => paint(shape(ball(1, 0.055, 0.21, 0.11, 14), (v) => { v.z *= 1 - v.y * 1.1; v.x += v.y * v.y * 0.6; }).translate(0, -0.18, 0), '#12204a', '#3f64a8');

export function ghostBody() {
  const g = shape(lathe([[0, 0.5], [0.2, 0.47], [0.38, 0.29], [0.43, 0.04], [0.42, -0.22], [0.46, -0.46], [0.54, -0.68]], 40, 24), (v) => {
    const h = step(-0.05, -0.68, v.y), a = Math.atan2(v.x, v.z), k = 1 + 0.16 * h * Math.sin(a * 6);
    v.x *= k; v.z *= k * 0.92; v.y += h * 0.12 * Math.cos(a * 6 + 0.6) - h * Math.max(0, -v.z) * 0.35;     // folds, scalloped hem, tail
  });
  const parts = [tint(g, (x, y, z) => mix('#6a4bff', '#d8fbff', step(-0.75, 0.25, y)).multiplyScalar(0.86 + 0.14 * Math.sin(Math.atan2(x, z) * 6) * step(0, -0.5, y)))];
  parts.push(paint(ball(0.095, 0.85, 1.25, 0.35, 14).translate(0, -0.1, 0.405), '#24105c', '#3b1f86'));
  parts.push(paint(ball(0.05, 1, 0.6, 0.4, 8).translate(0, -0.18, 0.425), '#ff6fb0', '#ff9ccb'));
  parts.push(...both((s) => paint(ball(0.06, 1, 0.6, 0.4, 10).translate(s * 0.26, 0, 0.33), '#ff8fd0', '#ffb6e2')));
  return merge(parts);
}

// ---- textures ----
const canvas = (n, draw) => { const c = document.createElement('canvas'); c.width = c.height = n; draw(c.getContext('2d')); const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace; return t; };
const fade = (r, stops) => { for (const [at, a] of stops) r.addColorStop(at, `rgba(255,255,255,${a})`); return r; };
export const glowTexture = () => canvas(64, (g) => {
  g.fillStyle = fade(g.createRadialGradient(32, 32, 0, 32, 32, 32), [[0, 0.9], [0.4, 0.4], [0.75, 0.08], [1, 0]]); g.fillRect(0, 0, 64, 64);
});
export const starTexture = () => canvas(64, (g) => {      // four-point glint
  g.translate(32, 32);
  g.fillStyle = fade(g.createRadialGradient(0, 0, 0, 0, 0, 30), [[0, 1], [0.3, 0.9], [1, 0]]); g.beginPath(); g.moveTo(31, 0);
  for (let i = 1; i <= 4; i++) { const a = (i / 4) * TAU; g.quadraticCurveTo(0, 0, Math.cos(a) * 31, Math.sin(a) * 31); }
  g.fill();
});
export const raysTexture = () => canvas(128, (g) => {
  g.translate(64, 64);
  g.fillStyle = fade(g.createRadialGradient(0, 0, 8, 0, 0, 62), [[0, 0.95], [0.5, 0.4], [1, 0]]);
  for (let i = 0; i < 12; i++) { const a = (i / 12) * TAU, w = i & 1 ? 0.07 : 0.12; g.beginPath(); g.moveTo(0, 0); g.arc(0, 0, i & 1 ? 50 : 63, a - w, a + w); g.fill(); }
});
export const beamTexture = () => canvas(64, (g) => {      // light cone, narrow at the bottom
  for (let y = 0; y < 64; y++) {
    const up = 1 - y / 63, w = 12 + up * 19;
    g.fillStyle = fade(g.createLinearGradient(32 - w, 0, 32 + w, 0), [[0, 0], [0.5, Math.pow(1 - up, 0.8) * 0.75], [1, 0]]); g.fillRect(0, y, 64, 1);
  }
});
export const bubbleTexture = () => canvas(128, (g) => {    // glassy sphere from any side
  const r = g.createRadialGradient(64, 64, 0, 64, 64, 62);
  r.addColorStop(0, 'rgba(190,255,245,0.03)'); r.addColorStop(0.65, 'rgba(170,250,240,0.12)'); r.addColorStop(0.9, 'rgba(180,240,255,0.55)'); r.addColorStop(0.97, 'rgba(255,255,255,0.95)'); r.addColorStop(1, 'rgba(255,255,255,0)');
  g.fillStyle = r; g.fillRect(0, 0, 128, 128);
  g.strokeStyle = 'rgba(255,255,255,0.95)'; g.lineCap = 'round'; g.lineWidth = 8;
  g.beginPath(); g.arc(64, 64, 46, Math.PI * 1.08, Math.PI * 1.36); g.stroke();
  g.beginPath(); g.arc(64, 64, 46, Math.PI * 1.46, Math.PI * 1.48); g.stroke();
  g.strokeStyle = 'rgba(255,190,240,0.5)'; g.lineWidth = 5; g.beginPath(); g.arc(64, 64, 50, Math.PI * 0.1, Math.PI * 0.45); g.stroke();
});
