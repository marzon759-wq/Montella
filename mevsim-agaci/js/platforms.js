// Visuals of all platform types. One InstancedMesh per look; see bent.js for the coordinates and the material.
import * as THREE from 'three';
import { ORBIT_R, SEASONS, TAU, clamp, lerp, makeRng, seasonNumber } from './config.js';
import { noise } from './kit.js';
import { KIND, C, mix, Builder, raw, rim, pad, limb, place, blob, torus, crystal, shade, sheet, orient, leaf, flower, clump, puffStar, smile, bentMaterial, bentUniforms, createBatches } from './bent.js';

const SHARDS = 48, POP_AHEAD = 9.5, SOLID = 2.2, CYCLE = 3.2;
const BARK = { kind: KIND.bark, rough: 0.85 }, TUBE = { ...BARK, grain: 'uv' };

// ---------- the branch: 5 seasons x 3 variants ----------
const TOPS = [   // landing cover: top, edge, blade colours
  ['#b4ea5c', '#4fa53a', ['#8fdc4a', '#5cb83e', '#c9f07a']], ['#8fe03c', '#2a8a34', ['#6fd236', '#2f9e3c', '#b4ea4e']],
  ['#ffc93a', '#c8641a', ['#ffb52e', '#d9761c', '#ffe07a']], ['#ffffff', '#a9d0f5', ['#e8f6ff']], ['#2fe0c8', '#1558c8', ['#4ff0d8', '#5a7bff', '#c070ff']],
];
function dalGeo(s, variant) {
  const S = SEASONS[s], b = new Builder(), rng = makeRng(77 + s * 131 + variant * 977), m = variant === 1 ? -1 : 1, snow = s === 3, star = s === 4;
  const wood = mix(S.bark, star ? '#b59cff' : '#ffb877', 0.42), dark = mix(S.bark, '#1c1028', 0.35), W = shade(wood, dark, -0.12, -0.72);
  // log along the arc
  b.add(pad([[0, -0.09], [0.6, -0.09], [0.94, -0.12], [1.02, -0.28], [0.94, -0.48], [0.62, -0.62], [0, -0.68]], variant === 1 ? 1.1 : 1.04, 0.5, { n: 26, res: 11, top: -0.09,
    warp: (a, t) => { const q = noise(Math.cos(a) * 3 + variant * 9, t * 5, Math.sin(a) * 3 + s); return [q * 0.05, t > 0.45 ? q * 0.09 - 0.06 * Math.cos(a * 2 + variant) : 0]; } }), { ...BARK, color: W });
  // limb growing out of the trunk with a side root
  const lx = [0.3, 0.05, -0.32][variant] * m, D = shade(wood, dark, -0.3, -1.5);
  b.add(limb([[lx * 1.5, -1.5, -1.95, 0.56], [lx * 1.2, -1.1, -1.25, 0.36], [lx * 0.7, -0.62, -0.55, 0.3], [lx * 0.3, -0.4, 0.05, 0.24]], 8, 9), { ...TUBE, color: D, stretch: 0, gu: 2.2, gv: 1.6 });
  b.add(limb([[lx * 1.5 + 0.42 * m, -1.05, -1.8, 0.2], [lx + 0.3 * m, -0.8, -1.05, 0.13], [lx * 0.6 + 0.12 * m, -0.52, -0.4, 0.1]], 5, 6), { ...TUBE, color: D, stretch: 0, gu: 1.6 });
  // side twigs
  const tw = [];
  for (const [x, e, l] of variant ? [[-0.45 * m, -m, 1], [0.35 * m, m, 0.8]] : [[-0.45, -1, 1]]) {
    tw.push([x + e * 0.3 * l, -0.78 - 0.1 * l, 0.62]);
    b.add(limb([[x, -0.42, 0.25, 0.12], [x + e * 0.12 * l, -0.66, 0.5, 0.075], [...tw[tw.length - 1], 0.035]], 5, 6), { ...TUBE, color: D, stretch: x });
  }
  // knot hole with a lip
  const kx = [0.42, -0.35, 0.05][variant] * m;
  b.add(place(torus(0.1, 0.038, 14, 7), kx, -0.4, 0.475, 1.15, 0.9, 1, 0.25), { ...BARK, color: wood, stretch: kx }).add(blob(kx, -0.4, 0.46, 0.09, 0.07, 0.03, 10, 6), { color: mix(dark, '#000000', 0.45), stretch: kx });

  // cover: moss, dry grass, snow drape or star moss, hanging softly over the edge
  const lobes = 5 + variant, hang = snow ? 0.17 : 0.1, [ct, ce, cb] = TOPS[s];
  b.add(pad([[0, 0], [0.5, 0], [0.86, 0], [0.98, -0.045], [1.02, -0.13], [0.99, -0.21], [0.9, -0.2], [0, -0.12]], 1.05, snow ? 0.67 : 0.62, { n: 38, e: 2.8, res: 10,
    warp: (a, t) => { const w = clamp((t - 0.42) * 3.2, 0, 1), l = Math.max(0, Math.sin(a * lobes + variant * 1.7)) ** 1.5 + 0.5 * Math.max(0, Math.sin(a * (lobes * 2 + 1) + 2)); return [w * 0.02 * Math.sin(a * 9), t < 0.93 ? -w * hang * l : 0]; } }),
  { kind: snow ? KIND.snow : KIND.moss, rough: snow ? 0.5 : 0.9, color: shade(ct, ce, -0.02, -0.34), glow: star ? 0.14 : snow ? 0.08 : 0.04 });
  if (snow) for (let k = 0; k < 7; k++) {   // soft drips
    const [x, z] = rim(0.35 + (k / 6) * 2.45, 1.04, 0.66, 2.8), l = 0.12 + 0.17 * rng();
    b.add(limb([[x, -0.08, z * 0.93, 0.17], [x, -0.24, z * 0.97, 0.1], [x, -0.26 - l, z, 0.045]], 5, 7), { kind: KIND.snow, rough: 0.45, color: shade('#ffffff', '#a9d6ff', -0.15, -0.5), stretch: x, glow: 0.06 });
  } else {
    // individual blades: short upright ones on the rim, longer ones hanging over it
    for (let i = 0; i < 88; i++) {
      const [x, z] = rim(-0.25 + (i / 87) * (Math.PI + 0.5) + rng() * 0.03, 1.0, 0.59, 2.8), up = i % 2;
      const g = sheet(up ? 0.12 + rng() * 0.13 : 0.16 + rng() * 0.2, 0.02, { nu: 2, nv: 1, curl: up ? -0.5 : -0.1, tip: 0.5, base: 0.8 });
      b.add(orient(g, [x, up ? -0.035 : -0.07, z * (up ? 0.97 : 1.04)], up ? [x * 0.25 + (rng() - 0.5) * 0.8, 1.1, 0.55] : [(rng() - 0.5) * 0.7, -1, 0.35], [x * 0.2, up ? 0.3 : 0.6, 1]),
        { color: mix(cb[i % 3], ce, up ? 0.05 : 0.25), stretch: x, sway: 0.25, glow: star ? 0.25 : 0.08 });
    }
    // small flowers along the back and rim so the middle stays clear
    for (let i = 0; i < 4 + variant; i++) {
      const x = rng() * 1.7 - 0.85, z = i % 2 ? 0.55 : -0.42;
      if (s === 2 && i % 2) { b.add(limb([[x, -0.05, z, 0.03], [x, 0.08, z, 0.025]], 2, 6), { color: '#fff0d0', stretch: x }).add(pad([[0, 0], [0.6, -0.03], [1, -0.09], [0.5, -0.09], [0, -0.08]], 0.075, 0.075, { n: 9, e: 2, res: 6 }).translate(x, 0.14, z), { color: '#d9482b', stretch: x }); continue; }
      const col = [['#ffffff', '#ffe25c', '#c79bff'], ['#ffffff', '#ff6f8f', '#ffd23f'], ['#ff8a3c', '#ff8a3c', '#ff8a3c'], 0, ['#e6b8ff', '#aef6ff', '#fff3a0']][s][i % 3];
      flower(b, [x, 0.05, z], [0.1, 0.55, 0.85], 0.105, { color: col, centre: col === '#ffe25c' ? '#ff9a2e' : '#ffc02e', petals: 5, wid: 0.62, stretch: x, sway: 0.2, glow: star ? 0.9 : 0.15 });
    }
  }

  // end decorations
  const big = [[1, 0.84], [1.12, 0.52], [0.72, 0.95]][variant];
  for (const e of [-1, 1]) {
    const k = big[e === m ? 0 : 1], X = (o) => e * (1.04 + o * k), st = { stretch: e, rng };
    if (k < 0.6 && !star) {   // sawn end: pale rings and a sprout
      b.add(limb([[e * 0.86, -0.3, 0.02, 0.27], [e * 1.2, -0.3, 0.12, 0.25]], 4, 12), { ...TUBE, color: W, stretch: e, gv: 1.4 });
      const r0 = C('#f4cf94'), r1 = C('#c98a4c');
      b.add(place(new THREE.RingGeometry(0.001, 0.235, 18, 5), e * 1.215, -0.3, 0.13, 1, 1, 1, 0, e, 0), { color: (x, y, z, ny, i) => (Math.floor(i / 19) % 2 ? r1 : r0), stretch: e, rough: 0.8 });
      if (snow) b.add(blob(e * 1.12, -0.06, 0.1, 0.2, 0.1, 0.24, 12, 7), { kind: KIND.snow, color: '#ffffff', stretch: e, glow: 0.08 });
      else for (let i = 0; i < 4; i++) leaf(b, [e * 1.12, -0.1, 0.2], [e * (i - 0.5) * 0.7, 0.6 - i * 0.25, 0.7], 0.3, 0.1, S.leaf[s === 0 ? 2 : i % 3], { stretch: e, sway: 0.7 });
    } else if (s === 0) {   // cherry blossom made of real petals over a rosy core
      for (const [o, y, z, r, n] of [[0.14, -0.14, 0.06, 0.33, 12], [0.02, -0.42, 0.34, 0.27, 8], [0.36, -0.4, 0.2, 0.22, 5]]) clump(b, [X(o), y, z], r * k, n, { ...st, core: '#e8709c', back: -0.35, each: (p, d, i, lit) =>
        flower(b, p, [d.x, d.y + 0.15, d.z + 0.25], 0.19 * Math.max(0.85, k), { color: C(['#fff6fa', '#ffc0d8', '#ff9ec4'][i % 3]).multiplyScalar(lit), inner: '#ff6fa5', centre: '#ffd24a', spin: i, wid: 0.52, open: 0.4, stretch: e, sway: 0.5 }) });
      for (let i = 0; i < 4; i++) leaf(b, [X(0.1), -0.34, 0.2], [e * (0.3 + i * 0.35), 0.5 - i * 0.45, 0.7], 0.28, 0.1, ['#8fd45f', '#6fbf45'][i % 2], { stretch: e, sway: 0.7 });
    } else if (s < 3) {
      const col = s === 1 ? ['#3fae49', '#58c44a', '#86d94c', '#2f9a44'] : ['#ff7a1f', '#f0502a', '#ffb52e', '#e03a2a'], core = s === 1 ? '#1d6b34' : '#a32f1c';
      for (const [o, y, z, r, n] of [[0.14, -0.13, 0.02, 0.34, 24], [0.04, -0.42, 0.32, 0.28, 16], [0.38, -0.4, 0.12, 0.24, 12]]) clump(b, [X(o), y, z], r * k, n, { ...st, colors: col, core, len: 0.33 * k, wid: s === 1 ? 0.115 : 0.135 });
      if (s === 2) for (let i = 0; i < 2; i++) { const x = X(0.06 + i * 0.2), y = -0.68 - i * 0.05; b.add(blob(x, y, 0.42, 0.075, 0.1, 0.075, 10, 7), { color: shade('#e8a04a', '#9a5520', y + 0.08, y - 0.1), stretch: e, rough: 0.35, sway: 0.5 }).add(blob(x, y + 0.06, 0.42, 0.088, 0.055, 0.088, 10, 6), { color: '#6b3d22', stretch: e, sway: 0.5 }); }
      else if (variant === 1) for (let i = 0; i < 5; i++) b.add(blob(X(0.05 + i * 0.08), -0.52 - (i % 2) * 0.1, 0.52 - i * 0.05, 0.06, 0.065, 0.06, 9, 7), { color: '#ff3d55', stretch: e, rough: 0.25, sway: 0.5, glow: 0.1 });
      else flower(b, [X(0.1), -0.2, 0.42 * k], [0.2 * e, 0.4, 1], 0.2, { color: '#fff7d6', inner: '#ffd96a', petals: 7, stretch: e, sway: 0.5 });
    } else if (snow) {   // fir tufts under snow pillows
      for (const [o, y, z, r, n] of [[0.14, -0.2, 0.04, 0.33, 30], [0.08, -0.46, 0.32, 0.26, 20], [0.4, -0.42, 0.12, 0.2, 12]]) {
        clump(b, [X(o), y, z], r * k, n, { ...st, colors: ['#2f7d78', '#3b9488', '#246468'], core: '#1b4d56', len: 0.3 * k, wid: 0.045, kind: 0, curl: 0.15 });
        b.add(pad([[0, 0], [0.6, -0.05], [1, -0.3], [0.96, -0.5], [0.5, -0.42], [0, -0.4]].map(([q, h]) => [q, h * r * k * 2.4]), r * k * 1.02, r * k, { n: 16, e: 2, res: 8, warp: (a, t) => [0, t > 0.5 && t < 0.95 ? -0.07 * Math.max(0, Math.sin(a * 4 + o * 20)) : 0] }).translate(X(o), y + r * k * 1.12, z + 0.02), { kind: KIND.snow, rough: 0.5, color: shade('#ffffff', '#a9d0f5', y + r, y - 0.1), stretch: e, sway: 0.5, glow: 0.08 });
      }
      for (let i = 0; i < 3; i++) b.add(blob(X(i * 0.1), -0.42 - (i % 2) * 0.09, 0.6, 0.06, 0.06, 0.06, 9, 7), { color: '#ff2f48', stretch: e, rough: 0.2, sway: 0.5, glow: 0.15 });
    } else {   // crystals and glow bulbs
      const cs = ['#7df9ff', '#ff8df2', '#ffe97d', '#9d8bff'];
      for (let i = 0; i < 8; i++) {
        const o = [0.05, 0.16, 0.0, 0.24, 0.1, 0.28, -0.04, 0.2][i], y = [-0.2, -0.28, -0.42, -0.4, -0.5, -0.22, -0.3, -0.46][i], z = [0.0, 0.25, 0.42, 0.1, 0.2, -0.2, 0.5, 0.36][i], c = cs[(i + variant) % 4], l = (0.55 - (i % 3) * 0.13) * k;
        b.add(place(crystal(0.1 * k, l), X(o), y, z, 1, 1, 1, 0.25 + z * 0.9, 0, -e * (0.25 + i * 0.22)), { color: shade(mix(c, '#ffffff', 0.12), mix(c, '#2a1a90', 0.4), y + l * 0.7, y - l * 0.3), stretch: e, glow: 0.35, rough: 0.15, sway: 0.15, flat: true });
      }
      for (let i = 0; i < 3; i++) b.add(limb([[X(0.1 * i), -0.4, 0.4, 0.018], [X(0.1 * i + 0.05), -0.66 - 0.08 * i, 0.5, 0.012]], 3, 5), { color: '#6f8cff', stretch: e, sway: 0.7 }).add(blob(X(0.1 * i + 0.05), -0.7 - 0.08 * i, 0.5, 0.06, 0.07, 0.06, 9, 7), { color: '#38e0ff', stretch: e, glow: 1.0, sway: 0.7 });
    }
  }
  for (const [x, y, z] of tw) {
    if (snow || star) b.add(blob(x, y, z, 0.07, 0.06, 0.07, 9, 6), { color: snow ? '#ffffff' : '#ffe97d', stretch: x, glow: star ? 1.5 : 0.1 });
    else for (let i = 0; i < 3; i++) leaf(b, [x, y, z], [(i - 1) * 0.9, -0.6, 0.3], 0.24, 0.08, S.leaf[s === 0 ? 2 : i], { stretch: x, sway: 0.8 });
  }
  if (variant === 2 && !snow) for (let i = 0; i < 3; i++) {   // hanging strands
    const x = [-0.7, 0.1, 0.62][i], l = [0.45, 0.32, 0.55][i];
    b.add(limb([[x, -0.4, 0.42, 0.02], [x + 0.03, -0.5 - l * 0.6, 0.46, 0.017], [x, -0.55 - l, 0.44, 0.012]], 5, 5), { color: star ? '#7a7bff' : '#5b8a3a', stretch: x, sway: 0.8 });
    for (let j = 0; j < 4; j++) leaf(b, [x, -0.52 - l * j / 3.4, 0.45], [j % 2 ? 1 : -1, -0.6, 0.3], 0.17, 0.05, S.leaf[s === 0 ? 2 : j % 3], { stretch: x, sway: 0.8, glow: star ? 0.6 : 0.05 });
  }
  return b.build();
}

// ---------- the other looks ----------
function mantarGeo() {
  const b = new Builder(), o = new THREE.Color(), hi = C('#ff5a42'), mid = C('#ee2b32'), lo = C('#a80f2c');
  const prof = [[0, 0], [0.42, 0], [0.72, -0.03], [0.93, -0.15], [1.05, -0.36], [1.07, -0.52], [1.0, -0.6], [0.9, -0.585]];
  b.add(pad([...prof, [0, -0.5]], 1.05, 0.78, { n: 40, e: 2.2, res: 16 }), { rough: 0.3, glow: 0.06, color: (x, y) => { const t = clamp(-y / 0.55, 0, 1); return t < 0.5 ? o.copy(hi).lerp(mid, t * 2) : o.copy(mid).lerp(lo, t * 2 - 1); } });
  // gills: a pleated ring under the cap
  const G = 72, pos = [], idx = [], g0 = C('#ffe9cc'), g1 = C('#c98f6c');
  for (let k = 0; k < 3; k++) for (let i = 0; i < G; i++) { const r = [0.95, 0.62, 0.28][k], [x, z] = rim((i / G) * TAU, 1.05 * r, 0.78 * r, 2.2); pos.push(x, [-0.592, -0.62, -0.56][k] - (i % 2 ? 0 : 0.055), z); }
  for (let k = 0; k < 2; k++) for (let i = 0; i < G; i++) { const j = (i + 1) % G, a = k * G + i, c = k * G + j; idx.push(a, c, a + G, c, c + G, a + G); }
  b.add(raw(pos, idx), { color: (x, y, z, ny, i) => (i % 2 ? g1 : g0) });
  // raised creamy warts sitting on the dome
  const Q = new THREE.Quaternion(), Z = new THREE.Vector3(0, 0, 1), N = new THREE.Vector3();
  for (const [a, y, r] of [[1.62, -0.33, 0.215], [2.3, -0.27, 0.16], [0.88, -0.38, 0.175], [2.75, -0.42, 0.13], [0.38, -0.24, 0.13], [1.18, -0.13, 0.115], [2.0, -0.09, 0.1], [2.02, -0.5, 0.075], [1.22, -0.53, 0.07], [3.4, -0.25, 0.13], [-0.25, -0.42, 0.12]]) {
    let k = 1; while (prof[k + 1][1] > y) k++;
    const A = prof[k], B = prof[k + 1], q = lerp(A[0], B[0], (y - A[1]) / (B[1] - A[1])), [x, z] = rim(a, 1.05 * q, 0.78 * q, 2.2);
    N.set(Math.cos(a) * 0.78, (B[0] - A[0]) / (A[1] - B[1]) * 0.8, Math.sin(a) * 1.05).normalize();
    b.add(new THREE.SphereGeometry(1, 14, 8).applyMatrix4(new THREE.Matrix4().compose(new THREE.Vector3(x, y, z), Q.setFromUnitVectors(Z, N), new THREE.Vector3(r, r * 0.94, 0.085))), { color: shade('#ffffff', '#f3dcc0', y + r, y - r), stretch: x, rough: 0.6, glow: 0.06 });
  }
  b.add(limb([[0, -0.5, 0.05, 0.27], [0, -0.85, 0.04, 0.26], [0, -1.2, -0.25, 0.33], [0, -1.42, -0.85, 0.4], [0, -1.45, -1.8, 0.5]], 12, 14), { color: shade('#fff4de', '#cf9f78', -0.65, -1.6), stretch: 0, rough: 0.8 });
  // ruffled skirt
  const ruf = (a, t) => (t > 0.4 && t < 0.85 ? [0.07 * Math.sin(a * 8), 0.03 * Math.sin(a * 8 + 1)] : [0, 0]);
  b.add(pad([[0, -0.72], [0.6, -0.72], [0.9, -0.82], [1.05, -0.98], [0.96, -0.97], [0.6, -0.85], [0, -0.85]], 0.42, 0.42, { n: 32, e: 2, res: 9, warp: ruf }).translate(0, 0, 0.04), { color: shade('#fffaf0', '#e9c6a0', -0.72, -0.98), stretch: 0, glow: 0.05 });
  // baby mushrooms at the foot
  for (const [x, y, z, r] of [[0.5, -1.02, -0.75, 0.2], [-0.45, -1.15, -0.65, 0.15]]) {
    b.add(limb([[x * 0.5, y - 0.3, z - 0.2, r * 0.5], [x, y - 0.14, z, r * 0.36], [x, y, z, r * 0.3]], 5, 8), { color: '#ffeed4', stretch: 0 });
    b.add(pad([[0, 0.16], [0.6, 0.1], [1, -0.05], [0.96, -0.14], [0, -0.06]], r, r, { n: 14, e: 2, res: 8, top: 0.2 }).translate(x, y, z), { color: shade('#ff5a42', '#b8142e', y + 0.14, y - 0.12), stretch: 0, rough: 0.35 });
    b.add(blob(x, y + 0.07, z + r * 0.75, r * 0.24, r * 0.22, 0.03, 8, 6), { color: '#fff8ea', stretch: 0 });
  }
  return b.build();
}

function yaprakGeo() {
  const b = new Builder(), NU = 34, NV = 14, W = NV + 1, off = (NU + 1) * W, pos = [], uv = [], idx = [], o = new THREE.Color();
  // big leaf along the arc, its front half hanging down so the painted veins face the camera
  const half = (u) => Math.min(1, Math.sqrt(Math.max(0, (u + 1.03) * 2.2))) * Math.max(0.015, 1 - Math.max(0, (u + 0.35) / 1.35) ** 1.7);
  for (const side of [0, 1]) for (let i = 0; i <= NU; i++) for (let j = 0; j <= NV; j++) {
    const u = (i / NU) * 2 - 1, v = (j / NV) * 2 - 1, h = half(u), f = Math.max(0, v), saw = 1 + 0.17 * f * f * (Math.abs(Math.sin(u * 7.2)) + 0.3 * Math.abs(Math.sin(u * 21))), tip = u > 0.8 ? (u - 0.8) * 1.3 : 0;
    pos.push(u * 1.13 - tip * 0.1, (v < 0 ? 0.03 : -0.05) * v * v - 0.8 * f * f * h * saw + tip * 0.5 - side * 0.04 - 0.02 * Math.sin(u * 14) * f, (v > 0 ? 0.62 * Math.sin(f * 1.4) * Math.min(1, h * 1.2) + Math.max(0, f - 0.75) * 0.35 * h : 0.6 * v * h) - side * 0.03);
    uv.push((u + 1) / 2, v);
  }
  for (let i = 0; i < NU; i++) for (let j = 0; j < NV; j++) { const a = i * W + j, q = a + W; idx.push(a, a + 1, q, q, a + 1, q + 1, off + a, off + q, off + a + 1, off + q, off + q + 1, off + a + 1); }
  const top = C('#ffd036'), mid = C('#ff8a1a'), edge = C('#d9331c');
  b.add(raw(pos, idx, uv), { kind: KIND.leaf, grain: 'uv', glow: 0.12, sway: 0.2, rough: 0.5, color: (x, y, z, ny, i) => { const v = ((i % off) % W) / NV * 2 - 1, k = clamp(Math.abs(v) + noise(x * 4, v * 3, 2) * 0.22, 0, 1); return i >= off ? o.copy(edge).multiplyScalar(0.8) : k < 0.45 ? o.copy(top).lerp(mid, k / 0.45) : o.copy(mid).lerp(edge, (k - 0.45) / 0.55); } });
  // stalk: a curl in the air and a hold on the bark
  b.add(limb([[-0.9, -0.02, 0.05, 0.055], [-1.16, 0.03, 0.12, 0.05], [-1.34, 0.22, 0.14, 0.05], [-1.36, 0.36, 0.12, 0.08]], 10, 8), { color: shade('#d9622a', '#8a2a18', 0.3, -0.1), stretch: -1, glow: 0.06 });
  b.add(limb([[-0.95, -0.02, 0.05, 0.05], [-1.1, -0.14, -0.4, 0.055], [-0.9, -0.38, -1.1, 0.07], [-0.7, -0.5, -1.85, 0.13]], 10, 7), { ...TUBE, color: '#8a2f1a', stretch: -1 });
  return b.build();
}

function buzGeo() {
  const b = new Builder(), rng = makeRng(5), ice = { kind: KIND.ice, rough: 0.08, glow: 0.1 };
  b.add(pad([[0, 0], [0.5, 0], [0.9, -0.005], [1.02, -0.09], [1.0, -0.28], [0.84, -0.46], [0.45, -0.58], [0, -0.6]], 1.03, 0.68, { n: 36, e: 3.2, res: 14, warp: (a, t) => { const q = noise(Math.cos(a) * 2.4, t * 3, Math.sin(a) * 2.4); return [q * 0.05 * t, t > 0.5 ? q * 0.1 : 0]; } }), { ...ice, color: shade('#7fdcff', '#1272dc', 0, -0.5) });
  for (const [x, z, len, r] of [[-0.86, 0.32, 0.5, 0.11], [-0.62, 0.5, 0.85, 0.14], [-0.33, 0.54, 0.42, 0.1], [-0.06, 0.52, 1.0, 0.16], [0.28, 0.54, 0.55, 0.12], [0.56, 0.5, 0.88, 0.14], [0.85, 0.34, 0.4, 0.1], [0.12, 0.3, 0.7, 0.1], [-0.45, 0.25, 0.6, 0.09]]) {
    const pts = []; for (let i = 0; i <= 8; i++) { const t = i / 8; pts.push([x + Math.sin(t * 3) * 0.02, -0.34 - len * t, z, r * (1 - t) ** 0.8 * (1 + 0.13 * Math.sin(t * 16)) + 0.012]); }
    b.add(limb(pts, 9, 8), { ...ice, stretch: x, color: shade('#2f9cf5', '#bdf3ff', -0.35, -0.34 - len), glow: 0.18 });
  }
  for (let i = 0; i < 5; i++) { const [x, z] = rim([0, 0.35, 1.35, 2.75, 3.1][i], 0.97, 0.62, 3), r = 0.1 + rng() * 0.09; b.add(blob(x, -0.045, z, r * 1.6, 0.075, r, 12, 7, 0, -x * 0.6), { kind: KIND.snow, rough: 0.55, color: shade('#ffffff', '#c2e2ff', 0, -0.1), stretch: x, glow: 0.1 }); }   // snow cushions
  b.add(limb([[0, -0.3, -0.2, 0.3], [0.05, -0.6, -0.9, 0.3], [0, -0.95, -1.85, 0.55]], 7, 9), { ...ice, color: '#4aa8f2', stretch: 0 });
  for (const e of [-1, 1]) for (let i = 0; i < 3; i++) b.add(place(crystal(0.075, 0.34 - i * 0.07), e * (0.98 + i * 0.04), -0.2 - i * 0.07, 0.12 + i * 0.16, 1, 1, 1, 0.3 * i, 0, -e * (0.6 + i * 0.35)), { color: shade('#ffffff', '#6cc8fa', 0.1, -0.4), stretch: e, rough: 0.1, glow: 0.3, flat: true });
  return b.build();
}

// rows of big petals around a rounded pad
function petalRows(b, rows, hx, hz, skip) {
  const o = new THREE.Color();
  for (const [n, len, wid, y, c0, c1, off, lift, up] of rows) {
    const A = C(c0), B = C(c1);
    for (let i = 0; i < n; i++) {
      const a = ((i + off) / n) * TAU + Math.PI / 2, [x, z] = rim(a, hx, hz), dx = Math.cos(a), dz = Math.sin(a);
      if (skip && Math.abs(x) < skip && z > 0) continue;
      b.add(orient(sheet(len, wid, { nu: 5, nv: 4, curl: -0.33, cup: 0.35, tip: 1.2, base: 0.5 }), [x, y, z], [dx * 0.8, lift, dz * 0.8], up ? [0, 1, 0.15] : [dx, 0.8, dz]), { kind: KIND.petal, grain: 'uv', stretch: x, sway: 0.18, glow: 0.08, rough: 0.55, color: (px, py, pz, ny, k) => o.copy(A).lerp(B, Math.floor(k / 5) / 5) });
    }
  }
}
// Smiling flower glider; its vine rail is a separate mesh because the rail does not move.
function hareketliGeo() {
  const b = new Builder();
  petalRows(b, [[14, 0.62, 0.23, -0.14, '#5a1fc4', '#9a55ff', 0.5, -0.75], [14, 0.5, 0.19, -0.09, '#8a3dff', '#d3a4ff', 0, -0.35]], 0.86, 0.44, 0.24);
  b.add(pad([[0, 0], [0.5, 0], [0.88, -0.005], [1, -0.09], [0.95, -0.22], [0.6, -0.36], [0, -0.4]], 0.95, 0.55, { n: 34, e: 2.5, res: 11 }), { color: shade('#ffe94a', '#ff9d12', -0.02, -0.3), kind: KIND.moss, rough: 0.6, glow: 0.1 });
  for (let i = 0; i < 16; i++) { const [x, z] = rim(-0.1 + i * 0.224, 0.93, 0.53, 2.5); if (Math.abs(x) > 0.3) b.add(blob(x, -0.03, z, 0.045, 0.045, 0.045, 7, 5), { color: '#ff8a1c', stretch: x, glow: 0.2 }); }
  b.add(blob(0, -0.4, 0.4, 0.42, 0.36, 0.34, 22, 14), { color: shade('#ffe860', '#ff9f1c', -0.15, -0.75), stretch: 0, glow: 0.1, rough: 0.45 });
  for (const e of [-1, 1]) {
    b.add(blob(e * 0.155, -0.36, 0.705, 0.062, 0.088, 0.035), { color: '#2a1238', stretch: 0, rough: 0.15 }).add(blob(e * 0.155 + 0.02, -0.325, 0.735, 0.022, 0.026, 0.012, 7, 5), { color: '#ffffff', stretch: 0, glow: 0.8 });
    b.add(blob(e * 0.28, -0.47, 0.645, 0.062, 0.04, 0.03, 9, 6, 0, e * 0.7), { color: '#ff7d6b', stretch: 0, glow: 0.1 });
    b.add(limb([[e * 0.45, -0.2, -0.3, 0.06], [e * 0.45, -0.38, -0.75, 0.055], [e * 0.45, -0.6, -0.95, 0.05]], 6, 7), { color: '#4d8f35', stretch: e * 0.45 });
    b.add(place(torus(0.15, 0.055, 18, 8), e * 0.45, -0.55, -0.93), { color: '#ffb51f', stretch: e * 0.45, rough: 0.3 });
  }
  smile(b, 0, -0.475, 0.722, 0.1, 0);
  return b.build();
}
function vineGeo() {
  const b = new Builder();
  for (const k of [0, 1]) { const pts = []; for (let i = 0; i <= 30; i++) pts.push([(i / 30) * 2 - 1, -0.68 + Math.sin(i * 0.9 + k * Math.PI) * 0.05, -0.95 + Math.cos(i * 0.9 + k * Math.PI) * 0.05, 0.05]); b.add(limb(pts, 56, 6), { color: k ? '#7fc93a' : '#b6e84e', rough: 0.6, glow: 0.08 }); }
  for (let i = 0; i < 16; i++) { const u = -0.94 + i * (1.88 / 15); leaf(b, [u, -0.68, -0.89], [0.5, i % 2 ? 0.8 : -0.8, 0.6], 0.27, 0.085, i % 2 ? '#8fe04a' : '#4fae3a', { stretch: u, sway: 0.4 }); }
  for (const e of [-1, 1]) {   // buds on both ends show where it turns back
    b.add(limb([[e, -0.68, -0.95, 0.08], [e * 1.12, -0.78, -1.3, 0.12], [e * 1.1, -1.0, -1.9, 0.2]], 7, 8), { ...TUBE, color: '#4c9a30', stretch: e });
    b.add(blob(e, -0.68, -0.9, 0.17, 0.2, 0.17, 14, 9), { color: shade('#d9b0ff', '#6421d6', -0.5, -0.88), stretch: e, rough: 0.45, glow: 0.1 });
    for (let i = 0; i < 4; i++) { const c = Math.cos(i * 1.57 + 0.4), n = Math.sin(i * 1.57 + 0.4); b.add(orient(sheet(0.24, 0.09, { curl: 0.5 }), [e, -0.86, -0.9], [c, 0.9, n], [-c, 0.4, -n]), { color: '#5fb83c', stretch: e }); }
  }
  return b.build();
}

function recineGeo() {
  const b = new Builder(), amber = shade('#ffac00', '#d95200', -0.02, -0.6), R = { kind: KIND.resin, rough: 0.06, glow: 0.12 }, shine = { color: '#fffbe6', glow: 0.9 };
  b.add(pad([[0, 0], [0.55, 0], [0.88, -0.01], [1.02, -0.11], [1.04, -0.27], [0.92, -0.43], [0.5, -0.52], [0, -0.52]], 1.03, 0.68, { n: 44, e: 2.3, res: 14, warp: (a, t) => { const l = Math.max(0, Math.sin(a * 6 + 0.6)); return [0.03 * Math.sin(a * 5) * t, t > 0.5 && t < 0.95 ? -0.13 * l * l : 0]; } }), { ...R, color: amber });
  for (const [x, z, len, r] of [[-0.84, 0.3, 0.42, 0.12], [-0.47, 0.54, 0.95, 0.16], [-0.1, 0.58, 0.36, 0.12], [0.28, 0.56, 0.7, 0.145], [0.66, 0.45, 1.1, 0.14], [0.94, 0.16, 0.35, 0.1]]) {
    const y = -0.32 - len, pts = [];   // one honey thread ending in a drop
    for (let i = 0; i <= 9; i++) { const t = i / 9; pts.push([x, lerp(-0.2, y - r, t), z - 0.05 * (1 - t), r * (1.55 * (1 - t) ** 3 + 0.36 + 0.75 * Math.exp(-(((t - 0.88) / 0.13) ** 2)))]); }
    b.add(limb(pts, 16, 10), { ...R, color: shade('#ffa000', '#e05c00', -0.2, y - r), stretch: x, sway: 0.1 }).add(blob(x - r * 0.4, y + r * 0.35, z + r * 0.85, r * 0.17, r * 0.34, r * 0.12, 8, 6, 0, 0, -0.25), { ...shine, stretch: x, sway: 0.1 });
  }
  for (const [x, y, r] of [[0.08, -0.25, 0.075], [0.2, -0.18, 0.045], [-0.68, -0.25, 0.055], [-0.28, -0.24, 0.05], [0.5, -0.27, 0.06], [-0.2, -0.33, 0.03]]) b.add(blob(x, y, 0.66, r, r, r * 0.55), { color: '#ffdf7a', stretch: x, glow: 0.35, rough: 0.05 }).add(blob(x - r * 0.35, y + r * 0.4, 0.66 + r * 0.45, r * 0.24, r * 0.24, r * 0.15, 6, 4), { ...shine, stretch: x });   // bubbles
  for (const [x0, x1] of [[-0.62, -0.2], [0.42, 0.68]]) b.add(limb([[x0, -0.1, 0.66, 0.018], [(x0 + x1) / 2, -0.085, 0.685, 0.03], [x1, -0.1, 0.67, 0.018]], 6, 6), { ...shine, stretch: x0 });
  b.add(limb([[0, -0.32, -0.2, 0.26], [0.05, -0.5, -0.9, 0.24], [0, -0.66, -1.8, 0.48]], 8, 10), { ...R, color: amber, stretch: 0 });
  return b.build();
}

function yildizGeo() {
  const b = new Builder(), gold = (y, r) => shade('#ffd83a', '#ff8a00', y + r * 0.8, y - r * 0.8), a0 = C('#fff6c8'), p = C('#ff4fd8'), q = C('#3a55ff'), o = new THREE.Color();
  b.add(pad([[0, 0], [0.5, 0], [0.88, 0], [1.0, -0.06], [0.97, -0.15], [0.7, -0.33], [0, -0.42]], 1.0, 0.62, { n: 36, e: 2.4, res: 12 }), { rough: 0.2, glow: 0.2, color: (x, y) => (y > -0.03 ? a0 : o.copy(p).lerp(q, clamp(-y / 0.36 + x * 0.15, 0, 1))) });
  const edge = [], orb = [];   // golden rim and an orbit ring with little planets
  for (let i = 0; i <= 40; i++) { const a = (i / 40) * TAU, [x, z] = rim(a, 1.0, 0.62, 2.4); edge.push([x, -0.09, z, 0.045]); orb.push([Math.cos(a) * 1.12, -0.42 + Math.sin(a) * 0.13 + Math.cos(a) * 0.06, Math.sin(a) * 0.72, 0.018]); }
  b.add(limb(edge, 48, 7), { color: '#ffc93a', rough: 0.25, glow: 0.45 }).add(limb(orb, 48, 5), { color: '#aef6ff', glow: 1.1 });
  for (const [i, r, c] of [[3, 0.075, '#ff8df2'], [16, 0.09, '#7df9ff'], [7, 0.045, '#fff3a0']]) b.add(blob(orb[i][0], orb[i][1], orb[i][2], r), { color: c, stretch: clamp(orb[i][0], -1, 1), glow: 0.8, rough: 0.2 });
  b.add(puffStar(0.62, 0.2, { n: 40, rings: 5 }).translate(0, -0.5, 0.6), { color: gold(-0.5, 0.6), stretch: 0, glow: 0.3, rough: 0.25 }).add(puffStar(0.34, 0.08).translate(0, -0.5, 0.745), { color: '#ffe873', stretch: 0, glow: 0.3 });
  for (const e of [-1, 1]) {
    b.add(place(puffStar(0.3, 0.12), e * 0.86, -0.22, 0.42, 1, 1, 1, 0, e * 0.4, -e * 0.25), { color: gold(-0.22, 0.3), stretch: e * 0.86, glow: 0.3, rough: 0.25 });
    for (const [x, y, l, c] of [[0.5, -0.5, 0.34, e < 0 ? '#7defff' : '#ff8be8'], [0.76, -0.6, 0.2, '#fff6b8']]) b.add(limb([[e * x, -0.25, 0.3, 0.012], [e * x, y - l * 0.3, 0.3, 0.012]], 2, 5), { color: '#ffe08a', stretch: e * x, glow: 0.5, sway: 0.25 }).add(place(crystal(l * 0.33, l), e * x, y - l, 0.3), { color: c, stretch: e * x, flat: true, glow: 0.8, rough: 0.1, sway: 0.25 });
  }
  return b.build();
}

// Dry hollow log with a gaping crack; gold glitters inside. A slam smashes it.
function catlakGeo() {
  const b = new Builder(), rng = makeRng(31);
  b.add(pad([[0, 0], [0.55, 0], [0.92, -0.01], [1.02, -0.12], [1.04, -0.4], [1.0, -0.68], [0.8, -0.82], [0, -0.86]], 1.0, 0.56, { n: 32, e: 3.4, res: 13, warp: (a, t) => { const q = noise(Math.cos(a) * 3, t * 3, Math.sin(a) * 3); return [q * 0.05 * t, t > 0.5 ? q * 0.08 : 0]; } }), { ...BARK, color: shade('#ecd3ac', '#8d6a4a', -0.05, -0.8) });
  for (const e of [-1, 1]) b.add(place(torus(0.27, 0.085, 20, 8), e * 1.02, -0.42, 0.06, 1, 1.05, 1.5, 0, e * 1.05), { color: shade('#ffe2ae', '#c08a52', -0.1, -0.75), stretch: e, rough: 0.8 }).add(blob(e * 1.0, -0.42, 0.05, 0.07, 0.27, 0.25, 12, 8, 0, e * -0.45), { color: '#2a1710', stretch: e });   // hollow ends
  // the breach: dark hollow, splinters around it, treasure inside
  const br = [], pos = [0, -0.42, 0.6], idx = [];
  for (let i = 0; i < 22; i++) { const a = (i / 22) * TAU, q = i % 2 ? 1 : 0.66 + rng() * 0.2, x = Math.cos(a) * 0.42 * q, y = -0.42 + Math.sin(a) * 0.27 * q; br.push([x, y, a]); pos.push(x, y, 0.605); idx.push(0, 1 + i, 1 + ((i + 1) % 22)); }
  b.add(raw(pos, idx), { color: (x, y, z, ny, i) => C(i ? '#1c0d08' : '#8a4406'), stretch: 0, glow: 0.2 });
  for (let i = 1; i < 22; i += 2) { const [x, y, a] = br[i]; b.add(orient(sheet(0.17 + rng() * 0.12, 0.05, { nu: 2, nv: 1, curl: 0.35, tip: 0.45, base: 1 }), [x * 1.08, -0.42 + (y + 0.42) * 1.1, 0.59], [-Math.cos(a), -Math.sin(a), 0.5], [0, 0, 1]), { color: i % 4 > 1 ? '#ffe0ac' : '#d9a56a', stretch: 0 }); }
  for (const [x, y, r] of [[-0.14, -0.5, 0.1], [0.05, -0.53, 0.115], [0.2, -0.49, 0.09], [-0.03, -0.4, 0.085], [0.11, -0.38, 0.06]]) b.add(blob(x, y, 0.6, r * 0.8, r, 0.06, 12, 8, 0, 0, x * 2), { color: shade('#ffd02a', '#ff8400', y + r, y - r), stretch: 0, glow: 0.45, rough: 0.2 });
  b.add(puffStar(0.13, 0.03, { points: 4, inner: 0.25, n: 24, rings: 2 }).translate(-0.05, -0.31, 0.68), { color: '#fffbe0', stretch: 0, glow: 2 });
  // cracks running from it, along the front and over the top
  const crack = (pts, w) => {
    const p = [], id = [], m = pts.length - 1;
    pts.forEach(([x, y, z], i) => { const r = w * (1 - i / m) + 0.008, q = pts[Math.min(i + 1, m)], o = pts[Math.max(0, i - 1)], up = y > -0.03, dx = q[0] - o[0], dy = up ? o[2] - q[2] : q[1] - o[1], l = Math.hypot(dx, dy) || 1, ex = dy / l * r, ey = dx / l * r; p.push(x - ex, y + (up ? 0 : ey), z - (up ? ey : 0), x + ex, y - (up ? 0 : ey), z + (up ? ey : 0)); if (i < m) { const a = i * 2; id.push(a, a + 1, a + 2, a + 1, a + 3, a + 2); } });
    b.add(raw(p, id), { color: '#24110a' });
  };
  crack([[0.36, -0.36, 0.61], [0.5, -0.24, 0.61], [0.6, -0.34, 0.61], [0.76, -0.2, 0.6], [0.9, -0.28, 0.56]], 0.05);
  crack([[-0.36, -0.42, 0.61], [-0.5, -0.56, 0.61], [-0.62, -0.42, 0.61], [-0.8, -0.52, 0.6]], 0.05);
  crack([[-0.2, 0.008, 0.5], [-0.34, 0.008, 0.2], [-0.22, 0.008, -0.05], [-0.36, 0.008, -0.3]], 0.055);
  crack([[0.12, 0.008, 0.5], [0.3, 0.008, 0.15], [0.42, 0.008, 0.2], [0.6, 0.008, -0.1]], 0.05);
  for (const x of [-0.72, 0.74]) for (const d of [-0.055, 0.055]) {   // rope bandages: someone tried to hold it together
    const pts = []; for (let i = 0; i <= 16; i++) { const [z, y] = rim((i / 16) * TAU, 0.6, 0.465, 3.4); pts.push([x + d, y - 0.43, z, 0.04]); }
    b.add(limb(pts, 26, 6), { color: d < 0 ? '#c94f3c' : '#e0705a', stretch: x, rough: 0.9 });
  }
  b.add(limb([[0.1, -1.3, -1.9, 0.42], [0.05, -0.95, -1.1, 0.26], [0, -0.6, -0.4, 0.22]], 7, 9), { ...TUBE, color: shade('#c9a77e', '#6d4d35', -0.6, -1.4), stretch: 0, gu: 1.6, gv: 1.4 });
  return b.build();
}

// Flower on a coil spring
function yayGeo() {
  const b = new Builder();
  petalRows(b, [[13, 0.5, 0.2, -0.13, '#d91c5c', '#ff5f86', 0.5, -0.35, 1], [13, 0.44, 0.17, -0.08, '#ff4f7d', '#ffb3c4', 0, 0.05, 1]], 0.66, 0.36);
  b.add(pad([[0, 0], [0.6, 0], [0.92, -0.01], [1, -0.08], [0.9, -0.18], [0, -0.24]], 0.74, 0.44, { n: 30, e: 2.4, res: 10 }), { color: shade('#fff06a', '#ffae14', 0, -0.18), kind: KIND.moss, rough: 0.6, glow: 0.1 });
  for (let i = 0; i < 18; i++) { const [x, z] = rim((i / 18) * TAU, 0.7, 0.4, 2.4); b.add(blob(x, -0.035, z, 0.05, 0.04, 0.05, 7, 5), { color: '#ff8a1c', stretch: x, glow: 0.15 }); }
  const pts = []; for (let i = 0; i <= 60; i++) { const t = i / 60, a = t * 4 * TAU, r = 0.27 + 0.13 * t; pts.push([Math.cos(a) * r, -0.2 - t * 0.98, Math.sin(a) * r, 0.065]); }
  b.add(limb(pts, 96, 8), { color: shade('#a8ffb0', '#16a06a', -0.25, -1.2), stretch: 0, rough: 0.18, glow: 0.08 });
  b.add(pad([[0, -1.16], [0.7, -1.16], [1, -1.2], [0.85, -1.34], [0, -1.44]], 0.52, 0.52, { n: 22, e: 2, res: 8, top: -1.16 }), { color: shade('#8fdc4a', '#2f8a3a', -1.16, -1.4), kind: KIND.moss, stretch: 0 });   // saucer
  for (let i = 0; i < 7; i++) { const a = 0.1 + i * 0.49, c = Math.cos(a), n = Math.sin(a); leaf(b, [c * 0.42, -1.2, n * 0.42], [c, 0.25, n], 0.42, 0.15, i % 2 ? '#6fd04f' : '#3fae49', { stretch: 0, face: [0, 1, 0.3] }); }
  b.add(limb([[0, -1.3, 0, 0.18], [0, -1.42, -0.6, 0.2], [0, -1.6, -1.85, 0.4]], 7, 9), { ...TUBE, color: '#4c8a34', gu: 1.5, stretch: 0 });
  return b.build();
}

// Sleepy cloud
function bulutGeo() {
  const b = new Builder(), opt = { rough: 0.95, glow: 0.16, color: shade('#ffffff', '#9fc0f5', -0.05, -0.85), kind: KIND.snow };
  const flat = (g) => { const p = g.attributes.position; for (let i = 0; i < p.count; i++) { const y = p.getY(i); if (y > -0.12) p.setY(i, -0.12 * Math.exp(-(y + 0.12) / 0.12)); } g.computeVertexNormals(); return g; };
  for (const [x, y, z, r] of [[0, -0.38, 0.1, 0.55], [-0.48, -0.34, 0.12, 0.42], [0.5, -0.33, 0.12, 0.44], [-0.88, -0.36, 0.02, 0.29], [0.9, -0.38, 0.02, 0.3], [-0.25, -0.36, -0.28, 0.42], [0.3, -0.36, -0.28, 0.42], [-0.3, -0.62, 0.22, 0.3], [0.28, -0.63, 0.2, 0.32], [0.66, -0.55, 0.22, 0.24], [-0.68, -0.55, 0.2, 0.22]]) b.add(flat(blob(x, y, z, r, r * 0.85, r, 14, 9)), opt);
  b.add(pad([[0, 0], [0.6, 0], [0.92, -0.02], [1, -0.14], [0.8, -0.3], [0, -0.32]], 0.9, 0.46, { n: 30, e: 2.2, res: 9 }), opt);
  for (const e of [-1, 1]) { smile(b, e * 0.2, -0.34, 0.645, 0.09, 0, '#4a5a94', 0.022, 0.55); b.add(blob(e * 0.34, -0.46, 0.575, 0.085, 0.052, 0.04, 12, 7, 0, e * 0.35), { color: '#ff9dbb', stretch: 0, glow: 0.12 }); }   // closed eyes, cheeks
  b.add(blob(0, -0.5, 0.645, 0.045, 0.055, 0.025, 10, 7), { color: '#5a4a84', stretch: 0 }).add(place(puffStar(0.14, 0.05, { n: 24, rings: 3 }), 0.86, -0.1, 0.36, 1, 1, 1, 0, 0.4, -0.3), { color: '#ffe27a', stretch: 0.86, glow: 0.6 });
  for (const [x, y, z, r] of [[0.1, -0.5, -0.75, 0.26], [-0.05, -0.55, -1.15, 0.22], [0.08, -0.62, -1.5, 0.28]]) b.add(blob(x, y, z, r, r * 0.8, r), { ...opt, stretch: 0 });   // mist tether
  return b.build();
}

// Ferris wheel gondola; a fork holds it to the wheel rim
function carkGeo() {
  const b = new Builder(), red = C('#ff5a4d'), cream = C('#fff3da'), low = C('#b52a3a'), o = new THREE.Color(), n = 48;
  b.add(pad([[0, 0], [0.6, 0], [0.9, -0.005], [1, -0.07], [0.96, -0.15], [0, -0.16]], 0.98, 0.6, { n: 32, e: 2.8, res: 10 }), { color: shade('#ffd84a', '#e88a12', -0.02, -0.15), rough: 0.45, kind: KIND.plank, glow: 0.05 });
  b.add(pad([[0, -0.12], [0.92, -0.12], [0.96, -0.2], [0.92, -0.45], [0.72, -0.7], [0.4, -0.8], [0, -0.82]], 0.98, 0.58, { n, e: 2.8, res: 10, top: -0.12 }), { rough: 0.38, color: (x, y, z, ny, i) => o.copy(Math.floor(((i + n - 1) % n) / 4) % 2 ? red : cream).lerp(low, clamp((-y - 0.35) * 0.9, 0, 0.45)) });
  for (let i = 0; i < 15; i++) { const a = -0.2 + i * 0.253, [x, z] = rim(a, 1.0, 0.61, 2.8); b.add(blob(x, -0.17, z, 0.105, 0.1, 0.045, 8, 5, 0, Math.PI / 2 - a), { color: i % 2 ? '#2fb8b0' : '#fff3da', stretch: x, rough: 0.4 }); if (i % 2 === 0) b.add(blob(x * 1.015, -0.29, z * 1.03, 0.04, 0.045, 0.04, 6, 4), { color: '#ffc22e', stretch: x, glow: 0.8 }); }
  b.add(puffStar(0.2, 0.06, { rings: 3 }).translate(0, -0.5, 0.56), { color: '#ffd23f', stretch: 0, glow: 0.3, rough: 0.3 });
  for (const e of [-1, 1]) b.add(limb([[e * 0.5, -0.3, -0.45, 0.055], [e * 0.36, -0.2, -0.8, 0.055], [0, -0.02, -1.0, 0.06]], 7, 7), { color: '#2a8f98', stretch: e * 0.3, rough: 0.35 });
  return b.add(blob(0, 0, -0.98, 0.14, 0.14, 0.12), { color: '#ffd23f', stretch: 0, rough: 0.25 }).build();
}
// Wheel in its own plane; here aS.x = share of the extra radius a vertex takes
function wheelGeo(spokes) {
  const b = new Builder(), Z = -1.0;
  for (const [r, t, z, c] of [[1, 0.075, 0, '#ff6a5a'], [0.9, 0.04, 0.05, '#ffd23f'], [0.5, 0.045, 0, '#2fb8b0']]) b.add(torus(r, t, 72, 8).translate(0, 0, Z + z), { color: c, stretch: r, rough: 0.35, glow: 0.05 });
  for (let i = 0; i < spokes; i++) {
    const a = (i / spokes) * TAU, c = Math.cos(a), s = Math.sin(a), g = new THREE.CylinderGeometry(0.026, 0.045, 0.86, 7, 5).translate(0, 0.55, 0).rotateZ(a - Math.PI / 2).translate(0, 0, Z), n = g.attributes.position.count, at = b.s.length;
    b.add(g, { color: i % 2 ? '#fff3da' : '#2fb8b0', rough: 0.4 });
    for (let k = 0; k < n; k++) b.s[at + k * 3] = clamp(b.p[at + k * 3] * c + b.p[at + k * 3 + 1] * s, 0, 1);
    b.add(blob(c, s, Z + 0.09, 0.08, 0.08, 0.06, 10, 7), { color: i % 2 ? '#ffc22e' : '#ff4fc4', stretch: 1, glow: 0.6 }).add(blob(c * 0.5, s * 0.5, Z + 0.05, 0.055, 0.055, 0.05, 8, 6), { color: '#ffd23f', stretch: 0.5, rough: 0.3 });
  }
  b.add(place(new THREE.CylinderGeometry(0.2, 0.34, 1.0, 20, 1), 0, 0, Z - 0.45, 1, 1, 1, Math.PI / 2), { ...BARK, color: '#8a5a3a', stretch: 0 });
  b.add(blob(0, 0, Z + 0.03, 0.27, 0.27, 0.15, 22, 12), { color: '#ffc93a', stretch: 0, rough: 0.25 });
  return b.add(puffStar(0.2, 0.07, { rings: 3 }).translate(0, 0, Z + 0.17), { color: '#ff5a4d', stretch: 0, rough: 0.3, glow: 0.1 }).build();
}

// Boss arena floor: a full ring. The strip runs x = -PI*R..PI*R, so bending closes it.
const RINGS = [
  { top: '#f6d9b0', trim: '#ff8fb8', body: '#a8694c', dark: '#5f3428', gem: '#ff5f9e', glow: 0.25 }, { top: '#ffdf8a', trim: '#ffb300', body: '#8a5a2a', dark: '#4a2e14', gem: '#ff9a1c', glow: 0.45 },
  { top: '#e8b27a', trim: '#ffb52e', body: '#7a3f2a', dark: '#3d1c18', gem: '#ff6a1f', glow: 0.5 }, { top: '#eaf7ff', trim: '#4fc0ff', body: '#7f9fd0', dark: '#3f5590', gem: '#7de4ff', glow: 0.5 },
  { top: '#8a78e8', trim: '#ffd86a', body: '#4a3aa8', dark: '#1f1660', gem: '#7df9ff', glow: 1.1 },
];
function halkaGeo(s) {
  const b = new Builder(), T = RINGS[s], L = Math.PI * ORBIT_R, NX = 96, N = 24, U = 2 * L / N, rng = makeRng(400 + s), O = { stretch: 0 };
  const strip = (pts, cols, opt, wave) => {   // pts [[z, y]]
    const pos = [], idx = [], m = pts.length;
    for (let i = 0; i <= NX; i++) for (let j = 0; j < m; j++) { const x = (i / NX) * 2 * L - L; pos.push(x, pts[j][1] + (wave ? wave(x, j) : 0), pts[j][0]); if (i < NX && j < m - 1) { const a = i * m + j, q = a + m; idx.push(a, a + 1, q, q, a + 1, q + 1); } }
    b.add(raw(pos, idx), { ...opt, stretch: 0, color: (x, y, z, ny, i) => cols[i % m] || cols[0] });
  };
  const sh = (h, l) => l.map((d) => mix(h, T.dark, d));
  strip([[-1.75, 0], [-1.1, 0], [-0.4, 0], [0.3, 0], [0.78, 0], [0.9, -0.03], [0.95, -0.1], [0.92, -0.19]], sh(T.top, [0, 0, 0, 0, 0, 0, 0.15, 0.4]), { kind: KIND.inlay, rough: 0.45 });
  strip([[0.92, -0.17], [0.99, -0.2], [1.01, -0.26], [0.97, -0.32], [0.88, -0.34]], [C(T.trim)], { rough: 0.25, glow: T.glow * 0.35 });
  strip([[0.88, -0.33], [0.86, -0.5], [0.8, -0.68], [0.6, -0.84], [0.1, -0.98], [-0.7, -1.15], [-1.8, -1.6]], sh(T.body, [0, 0.1, 0.25, 0.5, 0.75, 0.9, 1]), s === 3 ? { kind: KIND.ice, rough: 0.15 } : BARK, (x, j) => (j === 3 || j === 2 ? 0.05 * Math.cos(x * TAU / U) : 0));
  for (let i = 0; i < N; i++) {
    const x = i * U - L, mid = x + U / 2, y = -0.72, z = 0.88;
    b.add(limb([[x, -0.42, 0.9, 0.035], [x + U * 0.25, -0.57, 0.9, 0.04], [mid, -0.62, 0.88, 0.045], [x + U * 0.75, -0.57, 0.9, 0.04], [x + U, -0.42, 0.9, 0.035]], 8, 5), { ...O, color: T.trim, rough: 0.3, glow: T.glow * 0.25 });   // swag
    b.add(limb([[x, -0.33, 0.9, 0.09], [x, -0.6, 0.88, 0.075], [x, -0.95, 0.5, 0.1], [x, -1.25, -0.5, 0.14]], 6, 6), { ...TUBE, ...O, color: shade(mix(T.body, '#ffffff', 0.25), T.dark, -0.35, -1.1) });   // post with a jewel
    b.add(blob(x, -0.42, 0.985, 0.095, 0.115, 0.06, 9, 6), { ...O, color: shade(mix(T.gem, '#ffffff', 0.12), mix(T.gem, T.dark, 0.3), -0.34, -0.5), rough: 0.08, glow: T.glow * 0.5 });
    if (s === 0) { flower(b, [mid, y + 0.02, z + 0.06], [0, 0.15, 1], 0.2, { color: i % 2 ? '#ffd3e4' : '#ffffff', inner: '#ff7fb0', spin: i, stretch: 0 }); for (const e of [-1, 1]) leaf(b, [mid + e * 0.1, y, z], [e, -0.25, 0.3], 0.26, 0.09, '#7ecb4a', { ...O, sway: 0.3 }); }
    else if (s === 1) b.add(place(new THREE.CylinderGeometry(0.17, 0.17, 0.08, 6), mid, y - 0.02, z, 1, 1, 1, Math.PI / 2), { ...O, color: '#ffb300', flat: true, rough: 0.2, glow: 0.35 }).add(limb([[mid, y - 0.1, z + 0.03, 0.05], [mid, y - 0.28, z + 0.03, 0.025], [mid, y - 0.36, z + 0.03, 0.055]], 6, 7), { ...O, color: '#ffc21f', kind: KIND.resin, rough: 0.06, glow: 0.25 });
    else if (s === 2) for (let k = -1; k <= 1; k++) leaf(b, [mid, y + 0.1, z + 0.04], [k * 0.9, -0.9, 0.3], 0.36, 0.13, ['#ff7a1f', '#ffc23d', '#e8432e'][(k + 1 + i) % 3], { ...O, sway: 0.4 });
    else if (s === 3) for (const [dx, l] of [[-0.2, 0.3], [0, 0.52], [0.2, 0.36]]) b.add(limb([[mid + dx, y + 0.1, z, 0.075], [mid + dx, y - l * 0.4, z, 0.045], [mid + dx, y - l, z, 0.012]], 5, 7), { ...O, color: shade('#8fd8ff', '#f2fdff', y, y - l), kind: KIND.ice, rough: 0.08, glow: 0.2 });
    else { const h = y - 0.24 - (i % 2) * 0.14; b.add(limb([[mid, y + 0.12, z, 0.012], [mid, h + 0.1, z, 0.012]], 2, 5), { ...O, color: '#ffd86a', glow: 0.5, sway: 0.3 }).add(puffStar(0.15, 0.06, { n: 20, rings: 2 }).translate(mid, h, z), { ...O, color: i % 2 ? '#ffc21f' : '#3fd8ff', glow: 0.6, sway: 0.3 }); }
    if (s < 3) for (let k = 0; k < 3; k++) b.add(orient(sheet(0.13 + rng() * 0.1, 0.035, { nu: 2, nv: 1, tip: 0.5, base: 0.8, curl: -0.3 }), [x + rng() * U, -0.03, 0.88], [(rng() - 0.5) * 0.8, 1, 0.5], [0, 0.2, 1]), { ...O, color: TOPS[s][2][k], sway: 0.2 });
    else if (s === 3) b.add(blob(x + rng() * 0.8, -0.06, 0.86, 0.26 + rng() * 0.2, 0.09, 0.14, 9, 5), { ...O, color: shade('#ffffff', '#b9dcff', 0, -0.14), kind: KIND.snow, glow: 0.08 });
    else b.add(blob(mid, -0.03, 0.9, 0.05, 0.05, 0.05, 8, 6), { ...O, color: '#fff6b8', glow: 1.6 });
  }
  return b.build();
}
const scrapGeo = () => new Builder().add(sheet(0.4, 0.15, { nu: 4, nv: 4, curl: -0.5, cup: 0.5, tip: 0.75 }).translate(0, -0.2, 0), { color: (x, y) => mix('#ffc531', '#e03a1c', Math.abs(x) * 5 + y), stretch: 0, kind: KIND.leaf, grain: 'uv', glow: 0.12 }).build();
const chipGeo = () => new Builder().add(limb([[0, -0.26, 0, 0.02], [0.02, -0.1, 0, 0.06], [-0.01, 0.12, 0, 0.055], [0.02, 0.27, 0, 0.015]], 5, 5), { ...TUBE, color: shade('#ffe0ac', '#a87848', 0.2, -0.25), stretch: 0 }).build();

// ---------- view ----------
// spring per type: stiffness, damping, landing kick
const SPRING = { dal: [190, 9, -3.6], mantar: [330, 9, -9], yaprak: [210, 12, -5], buz: [260, 16, -2.6], hareketli: [170, 8, -4.2], recine: [80, 7, -3.4], yildiz: [200, 11, -4], catlak: [240, 10, -3.2], yay: [150, 5, -7.5], bulut: [62, 6, -4.2], cark: [150, 8, -3.2], halka: [300, 20, -0.7] };
export function createPlatformView(scene) {
  const uniforms = bentUniforms(), solid = bentMaterial(uniforms), clear = bentMaterial(uniforms, { transparent: true }), B = createBatches(scene);
  const dal = SEASONS.map((_, s) => [0, 1, 2].map((v) => B.add(dalGeo(s, v), solid)));
  const looks = {
    mantar: B.add(mantarGeo(), solid), yaprak: B.add(yaprakGeo(), solid), buz: B.add(buzGeo(), solid), hareketli: B.add(hareketliGeo(), solid), recine: B.add(recineGeo(), solid),
    yildiz: B.add(yildizGeo(), clear), catlak: B.add(catlakGeo(), solid), yay: B.add(yayGeo(), solid), bulut: B.add(bulutGeo(), solid), cark: B.add(carkGeo(), solid),
  };
  const halka = SEASONS.map((_, s) => B.add(halkaGeo(s), solid, 2)), vines = B.add(vineGeo(), solid), wheel4 = B.add(wheelGeo(8), solid, 6), wheel5 = B.add(wheelGeo(10), solid, 6);
  const scraps = B.add(scrapGeo(), solid, SHARDS), chips = B.add(chipGeo(), solid, SHARDS);
  // where the camera was in the last frame, to skip what the trunk or the screen edge hides
  let camAng = 0, camY = 0, camKnown = false;
  const spy = (r, s, cam) => { camAng = Math.atan2(cam.matrixWorld.elements[12], cam.matrixWorld.elements[14]); camY = cam.matrixWorld.elements[13]; camKnown = true; };
  for (const b of B.list) b.mesh.onBeforeRender = spy;
  const hidden = (p) => { if (!camKnown || p.w > 6) return false; let d = Math.abs(p.theta - camAng) % TAU; if (d > Math.PI) d = TAU - d; const back = 1 - Math.cos(d), h = p.y - camY; return d > 2.3 + p.w * 0.5 / ORBIT_R || h > 9.5 + back * 1.5 || h < -10.5 - back * 2; };

  // One small record per live platform, recycled
  const byId = new Map(), live = [], free = [], drawnWheels = [], seats = new Map();
  let stamp = 0, top = 0, fresh = true, now = 0;
  function record(p) {
    let r = byId.get(p.id);
    if (r) return r;
    r = free.pop() || {};
    r.id = p.id; r.pop = 0; r.off = 0; r.vel = 0; r.tilt = 0; r.tv = 0; r.glow = 0; r.hit = p.landedAt; r.seen = stamp; r.fade = p.visible === false ? 0 : 1; r.gone = false;
    const c = (now + (p.t0 || 0)) % CYCLE;
    r.solidT = c < SOLID ? Math.max(0, c) : 0;
    if (fresh) r.pop = -Math.min(0.5, Math.max(0, p.y) * 0.035);   // the first screen grows upward
    if (p.type === 'cark') seats.set(p.wheel, (seats.get(p.wheel) || 0) + 1);
    byId.set(p.id, r); live.push(r);
    return r;
  }
  const kick = (p, r) => { r.vel = (SPRING[p.type] || SPRING.dal)[2]; r.tv = (stamp & 1 ? 1 : -1) * 1.5; r.glow = 0.05; r.hit = p.landedAt; };

  // Flying pieces: leaf scraps or wood splinters
  const shards = Array.from({ length: SHARDS }, () => ({ life: 0, wood: false, x: 0, y: 0, z: 0, vx: 0, vy: 0, vz: 0, rx: 0, ry: 0, rz: 0, spin: 0, size: 1 }));
  let nextShard = 0;
  function onBreak(p) {
    const r = record(p), wood = p.type !== 'yaprak';
    if (r.gone) return;
    r.gone = true;
    for (let i = 0, n = wood ? 22 : 12; i < n; i++) {
      const s = shards[nextShard = (nextShard + 1) % SHARDS], k = (i % 6) / 5 * 2 - 1, th = p.theta + k * p.w * 0.45 / ORBIT_R, out = ORBIT_R + (i % 12 < 6 ? 0.35 : -0.2), v = (wood ? 1.6 : 0.6) + Math.random() * (wood ? 3 : 1.6), side = k * (wood ? 3.2 : 1.4);
      s.life = 1.3 + Math.random() * 0.6; s.wood = wood; s.size = (wood ? 0.7 : 0.9) + Math.random() * 0.9;
      s.x = Math.sin(th) * out; s.z = Math.cos(th) * out; s.y = p.y - 0.15 - (i % 3) * 0.2;
      s.vx = Math.sin(th) * v + Math.cos(th) * side; s.vz = Math.cos(th) * v - Math.sin(th) * side; s.vy = Math.random() * (wood ? 6 : 2.6);
      s.rx = Math.random() * 6; s.ry = th; s.rz = Math.random() * 6; s.spin = (Math.random() - 0.5) * (wood ? 22 : 9);
    }
  }

  function draw(p, r, time, dt) {
    const type = p.type, extra = Math.max(0.6, p.w) / 2 - 1, ph = p.id * 1.7, [k, c] = SPRING[type] || SPRING.dal;
    if (r.off || r.vel) {
      r.vel += (-k * r.off - c * r.vel) * dt; r.off = clamp(r.off + r.vel * dt, -0.55, 0.3);
      if (Math.abs(r.off) < 5e-4 && Math.abs(r.vel) < 5e-3) r.off = r.vel = 0;
    }
    r.tv += (-130 * r.tilt - 5 * r.tv) * dt; r.tilt += r.tv * dt;   // the sideways wobble rings on a little longer
    r.glow = Math.max(0, r.glow - dt * 0.4);
    const t = clamp(r.pop / 0.42, 0, 1) - 1, s = r.pop >= 0.42 ? 1 : Math.max(0.001, 1 + 2.4 * t * t * t + 1.4 * t * t);   // small overshoot
    let rx = 0, rz = 0, sx = s, sy = s, sz = s, flash = r.glow, alpha = 1, b = looks[type], dip = r.off, mode = 0, tilt = r.tilt * 0.55 + Math.sin(time * 1.1 + ph) * 0.006;
    if (type === 'halka') {
      const n = seasonNumber(p.y) % SEASONS.length;
      uniforms.uTrim.value.set(RINGS[n].trim); uniforms.uGem.value.set(RINGS[n].gem);
      B.put(halka[n], p.theta, p.y, 0, p.theta, 0, 1, s, 1, 0, flash * 0.4, 0, 1, dip);
      return;
    }
    if (!b) b = dal[seasonNumber(p.y) % SEASONS.length][(p.id * 7 + (p.id >> 2)) % 3];
    else if (type === 'mantar') { const q = clamp(dip, -0.45, 0.3); sy *= 1 + q * 1.1; sx *= 1 - q * 0.4; sz *= 1 - q * 0.4; dip = q * 0.35; }
    else if (type === 'yaprak') {
      const fit = Math.sin(time * 1.3 + ph) > 0.2 ? 1 : 0.35;   // trembles in little fits
      rz = Math.sin(time * 27 + ph) * 0.022 * fit + Math.sin(time * 1.9 + ph) * 0.03; rx = Math.sin(time * 21 + ph * 2) * 0.03 * fit;
    } else if (type === 'recine') sy *= 1 + Math.sin(time * 1.7 + ph) * 0.025 - r.off * 0.8;   // drips stretch
    else if (type === 'yay') { mode = 1; tilt = r.tilt * 0.9 + Math.sin(time * 2.4 + ph) * 0.03; }
    else if (type === 'bulut') { const q = clamp(dip, -0.4, 0.25); sy *= 1 + q * 0.9 + Math.sin(time * 1.5 + ph) * 0.03; sx *= 1 - q * 0.35; sz *= 1 - q * 0.35; dip = q * 0.8; }
    else if (type === 'hareketli') {
      const v = p.theta0 ?? p.theta;
      rz = -Math.cos(time * (p.moveSpeed || 0) + (p.t0 || 0)) * 0.09;
      B.put(vines, v, p.y, 0, v, 0, s, s, s, Math.max(0.5, (p.moveAmp || 0) * ORBIT_R) - 1, 0, ph, 1);
    } else if (type === 'cark') {
      rz = Math.sin(time * 1.6 + ph) * 0.05 + r.tilt * 0.6; tilt = 0; dip *= 0.7;
      if (!drawnWheels.includes(p.wheel)) {
        drawnWheels.push(p.wheel);
        B.put((seats.get(p.wheel) || 4) % 5 ? wheel4 : wheel5, p.theta0, p.y0, 0, p.theta0, 0, s, s, s, p.radius - 1, 0, 0, 1, p.t0 + time * p.moveSpeed, 2);
      }
    } else if (type === 'yildiz') {
      if (p.visible) r.solidT += dt; else r.solidT = 0;
      r.fade = clamp(r.fade + (p.visible ? dt * 7 : -dt * 6), 0, 1);
      const left = SOLID - r.solidT;                 // blinks faster and faster in its last 0.9 s
      flash += 0.015 + 0.015 * Math.sin(time * 3 + ph);
      let on = 1;
      if (p.visible && left < 0.9) { on = Math.sin((0.9 - left) ** 1.5 * 44) > -0.1 ? 1 : 0.3; flash += on === 1 ? 0.35 : 0; }
      alpha = lerp(0.1, on, r.fade);                 // a faint ghost stays where it will return
      const q = lerp(0.72, 1, r.fade); sx *= q; sy *= q; sz *= q;
    }
    B.put(b, p.theta, p.y, rx, p.theta, rz, sx, sy, sz, extra, flash, ph, alpha, dip, mode, tilt);
  }

  function sync(platforms, playerY, time, dt) {
    now = time; stamp++; uniforms.uTime.value = time; drawnWheels.length = 0;
    top = fresh ? playerY : Math.max(top, playerY);
    B.begin();
    for (let i = 0; i < platforms.length; i++) {
      const p = platforms[i], low = p.type === 'cark' ? p.y0 - p.radius : p.y;   // a wheel appears as a whole
      if (low > top + POP_AHEAD) { const q = byId.get(p.id); if (q) q.seen = stamp; continue; }
      const r = record(p);
      r.seen = stamp;
      if (p.broken || r.gone) continue;
      if (r.hit !== p.landedAt) kick(p, r);
      r.pop += dt;
      if (r.pop <= 0 || p.y < playerY - 10.8 || p.y > playerY + 21 || (p.visible === false && p.type !== 'yildiz')) continue;
      if (p.type !== 'cark' && p.type !== 'hareketli' && hidden(p)) continue;
      draw(p, r, time, dt);
    }
    fresh = false;
    for (let i = live.length - 1; i >= 0; i--) {    // recycle records of pruned platforms
      const r = live[i];
      if (r.seen === stamp) continue;
      byId.delete(r.id); free.push(r);
      live[i] = live[live.length - 1]; live.pop();
    }
    for (let i = 0; i < SHARDS; i++) {
      const s = shards[i];
      if (s.life <= 0) continue;
      s.life -= dt;
      s.vy = Math.max(s.wood ? -14 : -3.4, s.vy - (s.wood ? 20 : 11) * dt); s.vx *= 1 - 1.2 * dt; s.vz *= 1 - 1.2 * dt;
      const flutter = s.wood ? 0 : Math.sin(time * 6 + i) * 1.3, q = s.size * Math.min(1, Math.max(0, s.life * 2.5));
      s.x += (s.vx + Math.cos(s.ry) * flutter) * dt; s.z += (s.vz - Math.sin(s.ry) * flutter) * dt; s.y += s.vy * dt;
      s.rx += s.spin * dt; s.rz += s.spin * 0.6 * dt;
      B.put(s.wood ? chips : scraps, Math.atan2(s.x, s.z), s.y, s.rx, s.ry, s.rz, q, q, q, 0, 0, i, 1, 0, 0, 0, 0, Math.hypot(s.x, s.z));
    }
    B.end();
  }

  return {
    sync,
    onLand(p) { kick(p, record(p)); },
    onBreak,
    reset() {
      for (const r of live) free.push(r);
      live.length = 0; byId.clear(); seats.clear(); fresh = true; top = 0; camKnown = false;
      for (const s of shards) s.life = 0;
      B.clear();
    },
  };
}
