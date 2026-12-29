// Barrel cannon, climbing vine, wind column and tunnel doors: visuals only. The player's motion lives in player.js.
import * as THREE from 'three';
import { ORBIT_R, TAU, clamp, damp, makeRng, seasonAt, wrapAngle } from './config.js';
import { barrelAngle } from './player.js';
import { KIND, C, mix, Builder, limb, blob, torus, pad, place, leaf, flower, puffStar, shade, smile, bentMaterial, bentUniforms, createBatches, deformWith } from './bent.js';

// ---------- models ----------
function barrelGeo() {     // centre = pivot, mouth up
  const b = new Builder(), N = 48, o = new THREE.Color(), prof = [], P = (y) => 0.5 + 0.13 * (1 - (y / 0.68) ** 2);
  for (let i = 0; i <= 12; i++) { const y = -0.68 + i * 0.113; prof.push(new THREE.Vector2(P(y), y)); }
  const a = C('#e08a36'), d = C('#9c4a1c');   // staves in two browns, painted darker toward the ends
  b.add(new THREE.LatheGeometry(prof, N), { kind: KIND.bark, grain: 'uv', gu: 7, gv: 0.6, rough: 0.6, stretch: 0, color: (x, y, z, ny, i) => o.copy(Math.floor(((i / 13) | 0) / 4) % 2 ? a : d).multiplyScalar(1.05 - 0.3 * Math.abs(y)) });
  b.add(place(new THREE.CircleGeometry(0.5, 24), 0, -0.68, 0, 1, 1, 1, Math.PI / 2), { color: '#7a4422', stretch: 0 });
  b.add(new THREE.LatheGeometry([[0, 0.1], [0.38, 0.12], [0.43, 0.66], [0.5, 0.71], [0.55, 0.67]].map((q) => new THREE.Vector2(...q)), 28), { color: (x, y) => mix('#1a0c10', '#ffb257', clamp((y - 0.45) * 4, 0, 1)), stretch: 0 });
  for (const y of [-0.52, -0.02, 0.5]) {      // iron hoops with rivets
    b.add(place(torus(P(y) + 0.012, 0.042, 40, 8), 0, y, 0, 1, 1, 1.7, Math.PI / 2), { color: shade('#9fb4c8', '#46566e', y + 0.06, y - 0.06), rough: 0.22, stretch: 0 });
    for (let i = 0; i < 10; i++) { const t = (i / 10) * TAU + 0.3, R = P(y) + 0.05; b.add(blob(Math.cos(t) * R, y, Math.sin(t) * R, 0.026, 0.026, 0.026, 6, 4), { color: '#dfeaf5', rough: 0.2, stretch: 0 }); }
  }
  // glowing arrow over a cheeky face
  const ar = new THREE.Shape([[0, 0.24], [0.2, 0.02], [0.085, 0.02], [0.085, -0.13], [-0.085, -0.13], [-0.085, 0.02], [-0.2, 0.02]].map((q) => new THREE.Vector2(...q)));
  b.add(new THREE.ExtrudeGeometry(ar, { depth: 0.04, bevelSize: 0.035, bevelThickness: 0.03, bevelSegments: 2 }).translate(0, 0.24, 0.58), { color: '#ffb000', glow: 0.55, stretch: 0 });
  for (const e of [-1, 1]) {
    b.add(blob(e * 0.17, -0.2, 0.6, 0.1, 0.12, 0.05, 12, 8), { color: '#fffdf4', stretch: 0, rough: 0.3 }).add(blob(e * 0.155, -0.19, 0.645, 0.05, 0.068, 0.03, 10, 7), { color: '#2a1420', stretch: 0, rough: 0.15 }).add(blob(e * 0.155 + 0.018, -0.165, 0.672, 0.017, 0.02, 0.01, 6, 4), { color: '#fff', glow: 0.8, stretch: 0 });
    b.add(limb([[e * 0.28, -0.03, 0.6, 0.022], [e * 0.08, -0.08, 0.65, 0.028]], 3, 6), { color: '#5a2c18', stretch: 0 });
    b.add(place(new THREE.CylinderGeometry(0.13, 0.13, 0.2, 16), e * 0.68, -0.02, 0, 1, 1, 1, 0, 0, Math.PI / 2), { color: '#ffc93a', rough: 0.25, stretch: 0 });
  }
  smile(b, 0, -0.36, 0.63, 0.13, 0, '#5a1f1a', 0.022, 0.5);
  b.add(limb([[0.2, -0.62, 0.1, 0.03], [0.42, -0.86, 0.2, 0.028], [0.62, -0.76, 0.28, 0.024], [0.66, -0.6, 0.3, 0.02]], 10, 6), { color: '#ffe9c0', stretch: 0 });   // fuse
  return b.build();
}
function mountGeo() {      // fork that carries the barrel
  const b = new Builder();
  b.add(blob(0, -0.1, -1.55, 0.55, 0.6, 0.25, 18, 10), { color: '#6b7f98', rough: 0.35, stretch: 0 });
  for (const e of [-1, 1]) b.add(limb([[0, -0.1, -1.5, 0.16], [e * 0.6, -0.12, -1.1, 0.11], [e * 0.86, -0.06, -0.5, 0.09], [e * 0.82, -0.02, 0.05, 0.12]], 12, 8), { color: shade('#a9bccf', '#4d5d78', 0.1, -0.25), rough: 0.3, stretch: 0 });
  for (let i = 0; i < 6; i++) { const a = i * TAU / 6; b.add(blob(Math.cos(a) * 0.38, -0.1 + Math.sin(a) * 0.42, -1.36, 0.06, 0.06, 0.05, 8, 5), { color: '#ffc93a', rough: 0.25, stretch: 0 }); }
  return b.build();
}
function vineGeo() {       // one unit of vine, y 0..1; the strands meet the next unit exactly
  const b = new Builder(), rng = makeRng(12);
  for (let k = 0; k < 3; k++) {
    const g = new THREE.CylinderGeometry(1, 1, 1, 7, 12, true).translate(0, 0.5, 0), p = g.attributes.position, r = [0.075, 0.06, 0.045][k];
    for (let i = 0; i < p.count; i++) { const a = p.getY(i) * TAU + k * TAU / 3; p.setXYZ(i, Math.cos(a) * 0.085 + p.getX(i) * r, p.getY(i), Math.sin(a) * 0.085 + p.getZ(i) * r); }
    b.add(g, { color: ['#5fae34', '#8ed645', '#3c8a3a'][k], stretch: 0, rough: 0.5, glow: 0.06 });
  }
  for (let i = 0; i < 9; i++) { const a = i * 2.4, y = 0.05 + i * 0.105, c = Math.cos(a), s = Math.sin(a) * 0.8 + 0.25; leaf(b, [c * 0.1, y, s * 0.1], [c, 0.25 - rng() * 0.7, s], 0.42 + rng() * 0.12, 0.15, ['#58c44a', '#2f9a44', '#a4e24e'][i % 3], { stretch: 0, face: [0, 1, 0.5], glow: 0.08 }); }
  b.add(limb([[0.08, 0.5, 0.1, 0.014], [0.3, 0.62, 0.22, 0.012], [0.33, 0.8, 0.24, 0.01]], 6, 5), { color: '#a4e24e', stretch: 0 });
  b.add(blob(0.33, 0.84, 0.24, 0.065, 0.085, 0.065, 9, 7), { color: '#ffc21f', glow: 1.0, stretch: 0 });   // glow tip: "climb me"
  flower(b, [-0.12, 0.3, 0.17], [-0.4, 0.2, 1], 0.17, { color: '#fff', inner: '#ffb3e0', stretch: 0, glow: 0.2 });
  return b.build();
}
function vineEndGeo() {    // crown at the top; flipped it is the curl at the bottom
  const b = new Builder();
  b.add(limb([[0, 0, 0, 0.16], [0.02, 0.2, -0.1, 0.15], [0, 0.4, -0.7, 0.16], [0, 0.35, -1.7, 0.3]], 12, 9), { color: '#4c8f35', kind: KIND.bark, grain: 'uv', stretch: 0 });
  for (let i = 0; i < 9; i++) { const a = (i / 9) * TAU; leaf(b, [Math.cos(a) * 0.1, 0.1, Math.sin(a) * 0.1], [Math.cos(a), -0.25, Math.sin(a)], 0.55, 0.19, i % 2 ? '#58c44a' : '#8ed645', { stretch: 0, face: [0, 1, 0.3] }); }
  flower(b, [0, 0.16, 0.2], [0, 0.35, 1], 0.4, { petals: 7, nu: 4, color: '#ffd23f', inner: '#ff8a1c', centre: '#fff6b8', stretch: 0, glow: 0.35 });
  return b.build();
}
function frameGeo() {      // round tunnel door, centre at the origin, opening radius 0.8; mouth at z -0.75
  const b = new Builder(), rng = makeRng(8), Z = -0.85;
  b.add(place(new THREE.CylinderGeometry(0.95, 1.25, 0.95, 40, 1, true), 0, 0, Z - 0.42, 1, 1, 1, Math.PI / 2), { color: '#7a5236', kind: KIND.bark, rough: 0.85, stretch: 0 });
  for (let k = 0; k < 2; k++) {               // two roots winding around each other
    const pts = []; for (let i = 0; i <= 48; i++) { const a = (i / 48) * TAU, w = a * 6 + k * Math.PI, R = 0.95 + Math.cos(w) * 0.075; pts.push([Math.cos(a) * R, Math.sin(a) * R, Z + Math.sin(w) * 0.075, 0.105]); }
    b.add(limb(pts, 96, 8), { color: k ? '#c98a52' : '#8f5a36', kind: KIND.bark, grain: 'uv', gu: 12, gv: 0.7, stretch: 0 });
  }
  b.add(torus(0.81, 0.045, 48, 8).translate(0, 0, Z + 0.04), { color: '#ffd23f', rough: 0.2, glow: 0.6, stretch: 0 });
  for (let i = 0; i < 12; i++) {              // rune stones
    const a = (i / 12) * TAU + 0.13, c = Math.cos(a), s = Math.sin(a);
    b.add(blob(c * 1.17, s * 1.17, Z - 0.02, 0.15 + rng() * 0.03, 0.13, 0.13, 12, 8, 0, 0, a), { color: shade('#d9d3e8', '#80789c', s * 1.17 + 0.12, s * 1.17 - 0.14), stretch: 0 });
    b.add(blob(c * 1.17, s * 1.17, Z + 0.11, 0.035, 0.06, 0.02, 8, 6, 0, 0, a - 0.5), { color: '#2fc8ff', glow: 0.7, stretch: 0 });
  }
  for (let i = 0; i < 16; i++) { const a = 0.35 + i * 0.17, c = Math.cos(a), s = Math.sin(a); leaf(b, [c * 1.25, s * 1.22, Z - 0.05], [c + (rng() - 0.5), s * 0.6 - 0.2, 0.5], 0.4, 0.14, ['#6fd04f', '#3fae49', '#b5e550'][i % 3], { stretch: 0, face: [c * 0.4, s * 0.4, 1] }); }
  for (const [x, y, r, c] of [[-0.95, 0.95, 0.2, '#ff9ec4'], [-0.7, 1.12, 0.15, '#fff'], [1.0, 0.86, 0.17, '#ffd23f'], [1.15, -0.62, 0.14, '#ff9ec4']]) flower(b, [x, y, Z + 0.1], [x * 0.3, 0.2, 1], r, { color: c, nu: 3, stretch: 0, glow: 0.15 });
  // door step
  b.add(pad([[0, 0], [0.9, 0], [1, -0.08], [0.85, -0.2], [0, -0.22]], 0.75, 0.3, { n: 24 }).translate(0, -0.93, Z + 0.1), { color: '#cfc4dd', stretch: 0, kind: KIND.plank });
  return b.build();
}
// wind: streak ribbons on a unit column. position = (angle, 0..1 height, radius), side in uv.y
function windGeo() {
  const pos = [], nor = [], uv = [], idx = [], N = 18, S = 28;
  for (let k = 0; k < N; k++) for (let i = 0; i <= S; i++) for (const e of [-1, 1]) {
    const t = i / S, id = pos.length / 3;
    pos.push((k / N) * TAU + t * (2.6 + (k % 3) * 0.7), t, 0.55 + 0.45 * ((k * 7) % N) / N); nor.push(k / N, e, (k % 4) / 4); uv.push(t, e);
    if (i < S && e > 0) idx.push(id - 1, id, id + 1, id, id + 2, id + 1);
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(nor, 3)); g.setAttribute('uv', new THREE.Float32BufferAttribute(uv, 2)); g.setIndex(idx);
  return g;
}
const TAIL = '\n#include <tonemapping_fragment>\n#include <colorspace_fragment>\n';
const windMat = (u) => new THREE.ShaderMaterial({
  uniforms: u, transparent: true, depthWrite: false, side: THREE.DoubleSide,
  vertexShader: `attribute vec4 iD; uniform float uTime; varying vec2 vUv; varying vec4 vW;   // iD = half width, height, phase, alpha
    void main() { float a = position.x - uTime * (1.5 + normal.z) + iD.z, y = position.y + normal.y * (0.05 + 0.05 * normal.z) * min(1.0, 5.0 / iD.y) * (1.0 + iD.x * 0.5);
      float r = position.z * (1.0 + 0.08 * sin(position.y * 14.0 - uTime * 4.0)); vec2 q = vec2(cos(a) * iD.x, sin(a) * 0.75) * r; float t = q.x / ${ORBIT_R}, R = ${ORBIT_R} + q.y;
      vUv = uv; vW = vec4(normal.x, normal.z, 0.55 + 0.45 * sin(a), iD.w);
      gl_Position = projectionMatrix * viewMatrix * instanceMatrix * vec4(sin(t) * R, y * iD.y, cos(t) * R - ${ORBIT_R}, 1.0); }`,
  fragmentShader: `uniform float uTime; uniform vec3 uWind; varying vec2 vUv; varying vec4 vW;
    void main() { float s = fract(vUv.x * 2.0 - uTime * (0.9 + vW.y * 0.6) + vW.x * 7.0), k = smoothstep(0.0, 0.75, s) * smoothstep(1.0, 0.93, s), e = 1.0 - vUv.y * vUv.y;
      float a = (0.12 + k * 0.75) * e * smoothstep(0.0, 0.1, vUv.x) * smoothstep(1.0, 0.85, vUv.x) * vW.z * vW.w;
      gl_FragColor = vec4(mix(uWind, vec3(1.25), 0.35 + k * 0.65), a);${TAIL}}`,
});
const swirlMat = (u) => new THREE.ShaderMaterial({
  uniforms: u,
  vertexShader: 'attribute vec4 iD; varying vec2 vUv; varying vec4 vD; void main() { vUv = uv * 2.0 - 1.0; vD = iD; gl_Position = projectionMatrix * viewMatrix * instanceMatrix * vec4(position, 1.0); }',
  fragmentShader: `uniform float uTime; varying vec2 vUv; varying vec4 vD;   // vD.x: 0 entry, 1 exit; vD.y flash
    void main() { float r = length(vUv), a = atan(vUv.y, vUv.x), d = mix(1.0, -1.0, vD.x), s = sin(a * 3.0 * d + 9.0 * log(r + 0.12) * d + uTime * 3.5), f = sin(a * 5.0 * d + 15.0 * log(r + 0.1) * d + uTime * 5.0);
      vec3 lo = mix(vec3(0.05, 0.02, 0.3), vec3(0.35, 0.08, 0.02), vD.x), hi = mix(vec3(0.15, 0.75, 1.5), vec3(1.6, 0.7, 0.1), vD.x);
      vec3 c = mix(lo, hi, smoothstep(-0.2, 0.9, s) * 0.85); c += hi * pow(max(f, 0.0), 8.0) * 0.6; c = mix(c, vec3(1.7, 1.6, 1.5), smoothstep(0.32, 0.02, r) * (0.75 + 0.25 * sin(uTime * 4.0))); c *= 1.0 - 0.45 * smoothstep(0.75, 1.0, r); c += hi * vD.y;
      gl_FragColor = vec4(c, 1.0);${TAIL}}`,
});

// Vine: iD.x = this unit's start above the vine's foot, iB = (pull, player height on the vine, vine length, wind phase)
const VINE = deformWith(`vec3 deform(vec3 p) { wc = 1.0; ws = 0.0; float h = p.y * (iB.w > 0.0 ? iB.w : 1.0) + iD.x, k = sin(3.14159 * clamp(h / iB.z, 0.0, 1.0)), d = h - iB.y;
  p.y *= iB.w > 0.0 ? iB.w : 1.0;
  p.x += k * (sin(uTime * 1.25 + iD.z + h * 0.5) * 0.17 + sin(uTime * 2.7 + h * 1.3) * 0.04) + iB.x * exp(-d * d * 0.35) * min(1.0, k * 3.0); p.z += k * sin(uTime * 0.9 + h * 0.6) * 0.08; return bendArc(p); }`);

// ---------- view ----------
export function createGadgets(scene) {
  const u = bentUniforms(); u.uWind = { value: C('#bff0ff') };
  const solid = bentMaterial(u), vineM = bentMaterial(u, { deform: VINE, key: 'V' }), B = createBatches(scene);
  const barrel = B.add(barrelGeo(), solid, 6), mount = B.add(mountGeo(), solid, 6), vine = B.add(vineGeo(), vineM, 48), ends = B.add(vineEndGeo(), vineM, 12), frame = B.add(frameGeo(), solid, 8);
  const wind = B.add(windGeo(), windMat(u), 5, { order: 4 }), swirl = B.add(new THREE.CircleGeometry(0.86, 40), swirlMat(u), 8);
  const bits = B.add(leaf(new Builder(), [0, -0.14, 0], [0, 1, 0], 0.3, 0.1, '#fff', { stretch: 0, face: [0, 0, 1] }).build(), solid, 90, { cast: false });
  const spark = B.add(new Builder().add(puffStar(0.1, 0.03, { points: 4, inner: 0.3, n: 16, rings: 2 }), { color: '#ffb428', glow: 1.6, stretch: 0 }).build(), solid, 40, { cast: false });
  const st = new Map(), tint = new THREE.Color();    // small state per gadget id
  bits.mesh.setColorAt(0, tint);                     // allocates instanceColor
  const state = (g) => { let s = st.get(g.id); if (!s) st.set(g.id, s = { pop: 0, used: g.used, fire: 9, kick: 0, kv: 0, bend: 0, angle: 0, flash: 0, seen: 0 }); return s; };
  let stamp = 0;

  function update(level, player, time, dt) {
    const list = level.gadgets || [], py = player.y, near = (y, m) => y > py - 12 - m && y < py + 21;
    u.uTime.value = time; stamp++;
    u.uWind.value.set(seasonAt(py).accent).lerp(tint.set('#dff8ff'), 0.72);
    B.begin();
    for (let i = 0; i < list.length; i++) {
      const g = list[i], span = Math.max(g.h || 0, 0);
      if (!near(g.y, span) && !(g.type === 'kovuk' && near(g.exitY, 0))) continue;
      const s = state(g), mine = player.gadget === g;
      s.seen = stamp; s.pop = Math.min(1, s.pop + dt * 2.6);
      const q = s.pop - 1, sc = Math.max(0.001, 1 + 2.4 * q * q * q + 1.4 * q * q);
      if (g.type === 'fici') {
        if (g.used && !s.used) { s.used = true; s.fire = 0; s.kv = 9; }
        s.fire += dt;
        if (!g.used) s.angle = barrelAngle(g, time); else s.angle = damp(s.angle, 0.35 * Math.sin(s.fire * 5) * Math.exp(-s.fire * 1.5), 5, dt);
        s.kv += (-190 * s.kick - 9 * s.kv) * dt; s.kick += s.kv * dt;       // recoil along the bore, squashing
        const a = s.angle, k = s.kick, hum = mine ? Math.sin(time * 40) * 0.02 : 0, puff = mine ? 1.06 : 1;
        B.put(mount, g.theta, g.y, 0, g.theta, 0, sc, sc, sc, 0, 0, 1, 1);
        B.put(barrel, g.theta - Math.sin(a) * k * 0.9 / ORBIT_R, g.y - Math.cos(a) * k * 0.9, 0, g.theta, -a + hum, sc * puff * (1 + k * 0.5), sc * (1 - k * 0.7) * puff, sc * puff * (1 + k * 0.5), 0, g.used ? 0 : (mine ? 0.05 : 0.012) * (1 + Math.sin(time * 6)), 1, 1);
        if (!g.used) for (let j = 0; j < 5; j++) {  // fuse sparks
          const t = (time * (mine ? 3 : 1.8) + j * 0.2) % 1, w = j * 2.4 + Math.floor(time * 2 + j) * 1.7, lx = 0.66 + Math.cos(w) * t * 0.4, ly = -0.58 + t * 0.45 - t * t * 0.3, c = Math.cos(a), n = Math.sin(a);
          B.put(spark, g.theta + (lx * c + ly * n) / ORBIT_R, g.y - lx * n + ly * c, 0, g.theta, w, (1 - t) * 1.3, (1 - t) * 1.3, 1, 0, 0, 0, 1, 0, 0, 0, 0, ORBIT_R + 0.32);
        } else if (s.fire < 0.6) for (let j = 0; j < 14; j++) {   // muzzle burst
          const t = s.fire / 0.6, w = j * 0.449 + 0.1, d = 0.7 + t * 1.9, ang = a + (j / 13 - 0.5) * 1.5;
          B.put(spark, g.theta + Math.sin(ang) * d / ORBIT_R, g.y + Math.cos(ang) * d, 0, g.theta, w + t * 4, (1 - t) * 2.6, (1 - t) * 2.6, 1, 0, 0, 0, 1, 0, 0, 0, 0, ORBIT_R + 0.2);
        }
      } else if (g.type === 'sarmasik') {
        const dx = wrapAngle(player.theta - g.theta) * ORBIT_R, on = Math.abs(dx) < 1.5 && py > g.y - 1.5 && py < g.y + g.h + 1;
        s.bend = damp(s.bend, on ? (mine ? dx : dx * 0.45) : 0, mine ? 16 : 6, dt);
        const n = Math.max(1, Math.round(g.h)), u1 = g.h / n, ph = g.id * 1.3, at = py - g.y + 0.45, fl = mine ? 0.06 : 0.008 + 0.008 * Math.sin(time * 3);
        for (let j = 0; j < n; j++) B.put(vine, g.theta, g.y + j * u1, 0, g.theta, 0, sc, 1, sc, j * u1, fl, ph, 1, s.bend, at, g.h, u1);
        B.put(ends, g.theta, g.y + g.h, 0, g.theta, 0, sc, sc, sc, g.h, fl, ph, 1, 0, at, g.h, 1);
        for (let j = 0; j < 4; j++) { const t = (time * 0.35 + j / 4) % 1, w = Math.sin(t * Math.PI); B.put(spark, g.theta + Math.sin(time * 1.5 + j * 2) * 0.35 / ORBIT_R, g.y + t * g.h, 0, g.theta, time, w * 0.9, w * 0.9, 1, 0, 0, 0, 1, 0, 0, 0, 0, ORBIT_R + 0.35); }
      } else if (g.type === 'ruzgar') {
        const w = g.w || 2, S = seasonAt(g.y);
        B.put(wind, g.theta, g.y, 0, g.theta, 0, 1, 1, 1, w / 2, g.h, g.id, g.used ? 0.25 : s.pop);
        const n = Math.min(26, Math.round(5 + g.h * 0.7 + w * 1.5));
        for (let j = 0; j < n && bits.n < bits.cap; j++) {        // leaves and petals riding up
          const t = (time * (3 + (j % 4) * 0.5) / g.h + j * 0.618) % 1, y = g.y + t * g.h, a = time * (1.6 + (j % 3) * 0.4) + j * 2.4, r = 0.45 + 0.5 * ((j * 0.37) % 1), e = Math.min(1, t * 8, (1 - t) * 8) * s.pop;
          if (!near(y, 0)) continue;
          bits.mesh.setColorAt(bits.n, tint.set(S.leaf[j % 3]));
          B.put(bits, g.theta + Math.cos(a) * w / 2 * r / ORBIT_R, y, a * 1.3, a, j + time * 2, e, e, e, 0, 0.08, 0, 1, 0, 0, 0, 0, ORBIT_R + Math.sin(a) * 0.75 * r);
        }
      } else if (g.type === 'kovuk') {
        const gone = mine && player.modeT < 0.4, come = mine && player.modeT > 0.75;
        s.flash = damp(s.flash, mine ? 1 : 0, 8, dt);
        for (let e = 0; e < 2; e++) {
          const th = e ? g.exitTheta : g.theta, y = (e ? g.exitY : g.y) + 0.95, z = sc * (1 + (e ? come : gone ? 1 : 0) * 0.08 * Math.sin(time * 30) + 0.012 * Math.sin(time * 2 + e));
          if (!near(y, 0)) continue;
          B.put(frame, th, y, 0, th, 0, z, z, z, 0, 0.06 * s.flash, 1, 1);
          B.put(swirl, th, y, 0, th, 0, z, z, z, e, s.flash * 0.7, 0, 1, 0, 0, 0, 0, ORBIT_R - 0.9);
          for (let j = 0; j < 4; j++) {  // motes sucked in at the entry, blown out at the exit
            const t = (time * 0.6 + j / 4) % 1, d = e ? t : 1 - t, a = j * 1.6 + time * (e ? 0.7 : -0.7) + d * 2, k = Math.sin(t * Math.PI) * 0.9;
            B.put(spark, th + Math.cos(a) * d * 1.1 / ORBIT_R, y + Math.sin(a) * d * 1.1, 0, th, a, k, k, 1, 0, 0, 0, 1, 0, 0, 0, 0, ORBIT_R - 0.75 + d * 0.5);
          }
        }
      }
    }
    if ((stamp & 255) === 0) st.forEach((s, id) => { if (stamp - s.seen > 600) st.delete(id); });
    if (bits.n) bits.mesh.instanceColor.needsUpdate = true;
    B.end();
  }
  return { update, reset() { st.clear(); B.clear(); } };
}
