// Visuals of the 7 platform types. One InstancedMesh per look, so the whole module costs about 8-10 draw calls.
// Geometry is modelled "flat" and bent around the tree in the vertex shader:
//   x = along the arc (-1..1 is the platform span at w = 2), y = up (0 = top surface), z = outward (0 = ORBIT_R, trunk at -1.6).
// Attribute aS = (stretch, glow, sway): stretch says how much a vertex follows the platform width, so tufts,
// dots and drips keep their shape while the pad itself gets longer.
import * as THREE from 'three';
import { ORBIT_R, SEASONS, TAU, clamp, lerp, makeRng, seasonNumber } from './config.js';

const CAP = 40, SHARDS = 48, POP_AHEAD = 9.5, SOLID = 2.2, CYCLE = 3.2;
const C = (c) => new THREE.Color(c);
const mix = (a, b, t) => C(a).lerp(C(b), clamp(t, 0, 1));
const WHITE = '#ffffff';

// ---------- geometry helpers ----------
// opt: color = Color | (x, y, z, ny, i) => Color; stretch = number (rigid, follows that spot) or omitted (follows its own x)
class Builder {
  constructor() { this.p = []; this.n = []; this.c = []; this.s = []; this.idx = []; }
  add(geo, { color, stretch, glow = 0.1, sway = 0, flat = false } = {}) {
    if (flat && geo.index) geo = geo.toNonIndexed();
    if (flat || !geo.attributes.normal) geo.computeVertexNormals();
    const P = geo.attributes.position, N = geo.attributes.normal, base = this.p.length / 3;
    const fn = typeof color === 'function' ? color : null, fixed = fn ? null : C(color);
    for (let i = 0; i < P.count; i++) {
      const x = P.getX(i), y = P.getY(i), z = P.getZ(i);
      this.p.push(x, y, z);
      this.n.push(N.getX(i), N.getY(i), N.getZ(i));
      const c = fn ? fn(x, y, z, N.getY(i), i) : fixed;
      this.c.push(c.r, c.g, c.b);
      this.s.push(stretch === undefined ? clamp(x, -1, 1) : stretch, glow, sway);
    }
    if (geo.index) for (let i = 0; i < geo.index.count; i++) this.idx.push(base + geo.index.getX(i));
    else for (let i = 0; i < P.count; i++) this.idx.push(base + i);
    return this;
  }
  build() {
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.Float32BufferAttribute(this.p, 3));
    g.setAttribute('normal', new THREE.Float32BufferAttribute(this.n, 3));
    g.setAttribute('color', new THREE.Float32BufferAttribute(this.c, 3));
    g.setAttribute('aS', new THREE.Float32BufferAttribute(this.s, 3));
    g.setIndex(this.idx);
    return g;
  }
}
const raw = (pos, idx) => {
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
  g.setIndex(idx);
  return g;
};
// Closed rounded slab: rings of a superellipse. profile = [[radius, y], ...] from the top centre to the bottom centre.
function pad(profile, hx, hz, n = 24, e = 2.6, warp) {
  const pos = [0, profile[0][1], 0], idx = [];
  const rings = profile.slice(1, -1);
  rings.forEach(([r, y], k) => {
    for (let i = 0; i < n; i++) {
      const a = (i / n) * TAU, ca = Math.cos(a), sa = Math.sin(a);
      const x = Math.sign(ca) * Math.abs(ca) ** (2 / e) * hx * r, z = Math.sign(sa) * Math.abs(sa) ** (2 / e) * hz * r;
      pos.push(x, y + (warp ? warp(a, k, i) : 0), z);
    }
  });
  const last = pos.length / 3;
  pos.push(0, profile[profile.length - 1][1], 0);
  for (let i = 0; i < n; i++) {
    const j = (i + 1) % n;
    idx.push(0, 1 + j, 1 + i);
    for (let k = 0; k < rings.length - 1; k++) {
      const a = 1 + k * n + i, b = 1 + k * n + j;
      idx.push(a, b, a + n, b, b + n, a + n);
    }
    const o = 1 + (rings.length - 1) * n;
    idx.push(last, o + i, o + j);
  }
  return raw(pos, idx);
}
// Tapered tube through points [x, y, z, r]
const V = (a) => new THREE.Vector3(a[0], a[1], a[2]);
function limb(points, segs = 8, sides = 7) {
  const curve = new THREE.CatmullRomCurve3(points.map(V)), fr = curve.computeFrenetFrames(segs, false);
  const pos = [], idx = [], P = new THREE.Vector3();
  for (let i = 0; i <= segs; i++) {
    const t = i / segs, f = t * (points.length - 1), k = Math.min(points.length - 2, Math.floor(f));
    const r = lerp(points[k][3], points[k + 1][3], f - k);
    curve.getPoint(t, P);
    for (let j = 0; j < sides; j++) {
      const a = (j / sides) * TAU, u = Math.cos(a) * r, v = Math.sin(a) * r, N = fr.normals[i], B = fr.binormals[i];
      pos.push(P.x + N.x * u + B.x * v, P.y + N.y * u + B.y * v, P.z + N.z * u + B.z * v);
    }
    if (i < segs) for (let j = 0; j < sides; j++) {
      const a = i * sides + j, b = i * sides + ((j + 1) % sides);
      idx.push(a, b, a + sides, b, b + sides, a + sides);
    }
  }
  for (const [ring, flip] of [[0, 1], [segs, 0]]) {      // end caps
    for (let j = 1; j < sides - 1; j++) { const o = ring * sides; idx.push(o, flip ? o + j + 1 : o + j, flip ? o + j : o + j + 1); }
  }
  return raw(pos, idx);
}
const place = (g, x, y, z, sx = 1, sy = sx, sz = sx, rx = 0, ry = 0, rz = 0) =>
  g.applyMatrix4(new THREE.Matrix4().compose(new THREE.Vector3(x, y, z), new THREE.Quaternion().setFromEuler(new THREE.Euler(rx, ry, rz, 'YXZ')), new THREE.Vector3(sx, sy, sz)));
const ball = (x, y, z, sx, sy, sz, w = 9, h = 6, ...rot) => place(new THREE.SphereGeometry(1, w, h), x, y, z, sx, sy, sz, ...rot);
const rock = (x, y, z, r, detail = 1, sy = 1) => place(new THREE.IcosahedronGeometry(1, detail), x, y, z, r, r * sy, r);
const shade = (top, bottom, y0, y1) => { const a = C(top), b = C(bottom), o = new THREE.Color(); return (x, y) => o.copy(b).lerp(a, clamp((y - y1) / (y0 - y1), 0, 1)); };
// Bevelled star facing outward (+z)
function star(x, y, z, r, depth, rot = 0, inner = 0.5) {
  const pos = [0, 0, depth, 0, 0, -depth], idx = [];
  for (let i = 0; i < 10; i++) {
    const a = rot + (i / 10) * TAU, q = i % 2 ? r * inner : r;
    pos.push(Math.sin(a) * q, Math.cos(a) * q, 0);
  }
  for (let i = 0; i < 10; i++) { const a = 2 + i, b = 2 + ((i + 1) % 10); idx.push(0, b, a, 1, a, b); }
  return place(raw(pos, idx), x, y, z);
}
// Little folded leaf, tip pointing along +y before rotation
function leaflet(x, y, z, len, wid, rx, ry, rz) {
  const g = raw([0, 0, 0, -wid, len * 0.45, 0.02, 0, len * 0.45, 0.1 * len + 0.03, wid, len * 0.45, 0.02, 0, len, 0, 0, len * 0.45, -0.03],
    [0, 2, 1, 0, 3, 2, 1, 2, 4, 2, 3, 4, 0, 1, 5, 0, 5, 3, 1, 4, 5, 5, 4, 3]);
  return place(g, x, y, z, 1, 1, 1, rx, ry, rz);
}

// ---------- the seven looks ----------
const CAPS = [   // colour of the soft landing strip on a branch: top, edge
  ['#a6e36a', '#5fb548'], ['#8ee04a', '#2f9440'], ['#ffcb45', '#e07a1c'], ['#ffffff', '#b9dcf8'], ['#a8fbff', '#4aa8ff'],
];
function dalGeo(s, variant) {
  const S = SEASONS[s], b = new Builder(), rng = makeRng(77 + s * 13 + variant * 101), m = variant ? -1 : 1;
  const wood = mix(S.bark, s === 4 ? '#a48cff' : '#ffb877', 0.42), dark = mix(S.bark, '#1c1028', 0.25), snow = s === 3;
  // log along the arc, with chunky bark facets
  b.add(pad([[0, -0.1], [0.94, -0.1], [1, -0.26], [0.93, -0.46], [0.6, -0.62], [0, -0.66]], 1.02, 0.52, 16, 2.4,
    (a, k, i) => (k ? (i % 2 ? 0.03 : -0.03) : 0)), { color: shade(wood, dark, -0.15, -0.62), flat: true });
  // limb growing out of the trunk
  b.add(limb([[0.35 * m, -1.35, -1.9, 0.5], [0.22 * m, -0.98, -1.2, 0.38], [0.04 * m, -0.52, -0.5, 0.31], [0, -0.4, 0.1, 0.24]], 6, 7),
    { color: shade(wood, dark, -0.3, -1.4), stretch: 0, flat: true });
  // side twig
  b.add(limb([[-0.42 * m, -0.45, 0.2, 0.13], [-0.52 * m, -0.68, 0.48, 0.09], [-0.5 * m, -0.86, 0.62, 0.05]], 3, 5), { color: shade(wood, dark, -0.4, -0.9), stretch: -0.45 * m, flat: true });
  // landing strip: moss, or a thick snow cap
  const drip = (a, k, i) => (k === 3 ? -(snow ? 0.13 : 0.08) * (1 + Math.sin(i * 2.4 + variant * 2)) : 0);
  b.add(pad([[0, 0], [0.55, 0], [0.92, 0], [1, -0.07], [1.0, -0.17], [0.9, -0.17], [0, -0.13]], 1.03, snow ? 0.66 : 0.62, 26, 2.8, drip),
    { color: shade(CAPS[s][0], CAPS[s][1], -0.05, -0.3), glow: s === 4 ? 0.45 : 0.16 });

  const leaf = S.leaf, L = (k) => leaf[k % leaf.length];
  for (const e of [-1, 1]) {
    const big = e === m ? 1.12 : 0.9, X = (o) => e * (1.02 + o);
    if (s === 4) {                       // star season: glowing crystal buds
      const spikes = [[0.12, -0.12, 0.05, 0.4, -0.6], [0.2, -0.34, 0.25, 0.34, -1.2], [0.05, -0.42, 0.4, 0.3, -1.9], [0.16, -0.3, -0.25, 0.3, -1.0]];
      spikes.forEach(([o, y, z, r, tilt], k) => b.add(place(new THREE.OctahedronGeometry(1), X(o * big), y, z, r * 0.42, r * big, r * 0.42, 0.3 * (k - 1), 0, e * tilt),
        { color: shade(mix(L(k), WHITE, 0.45), L(k), y + 0.2, y - 0.2), stretch: e, glow: 0.6, sway: 0.3, flat: true }));
      continue;
    }
    // three soft clumps, highest one just peeping over the strip
    const puffs = [[0.16, -0.16, 0.0, 0.33, 0], [0.02, -0.4, 0.34, 0.3, 1], [0.3, -0.42, 0.14, 0.26, s === 0 ? 0 : 2], [0.12, -0.42, -0.3, 0.27, 1]];
    puffs.forEach(([o, y, z, r, k]) => {
      const g = rock(X(o * big), y, z, r * big, z > 0.3 ? 2 : 1, 0.92), P = g.attributes.position;
      for (let i = 0; i < P.count; i++) {   // lumpy, same offset for equal positions so there are no cracks
        const q = 1 + 0.1 * Math.sin(P.getX(i) * 17 + P.getY(i) * 23 + P.getZ(i) * 19);
        P.setXYZ(i, X(o * big) + (P.getX(i) - X(o * big)) * q, y + (P.getY(i) - y) * q, z + (P.getZ(i) - z) * q);
      }
      const col = snow ? shade(WHITE, '#8fc6f5', y + r * 0.35, y - r) : shade(mix(L(k), WHITE, 0.22), mix(L(k), '#40102a', s === 1 ? 0.3 : 0.16), y + r * 0.8, y - r);
      b.add(g, { color: col, stretch: e, glow: snow ? 0.32 : 0.2, sway: 0.5 });
    });
    if (s === 0) for (let k = 0; k < 3; k++) {   // blossoms
      const x = X([0.16, 0.0, 0.34][k] * big), y = [-0.05, -0.4, -0.38][k], z = [0.36, 0.68, 0.42][k];
      b.add(star(x, y, z, 0.17, 0.035, rng() * 2, 0.62), { color: '#fff4f8', stretch: e, glow: 0.35, sway: 0.5, flat: true });
      b.add(rock(x, y, z + 0.035, 0.05, 0), { color: '#ffc02e', stretch: e, glow: 0.3, sway: 0.5 });
    }
    if (s === 1 || s === 2) for (let k = 0; k < 5; k++) {   // pointed leaves poking out
      b.add(leaflet(X(0.12 + 0.05 * k), -0.3 + 0.05 * (k % 3), 0.3 - 0.12 * k, 0.44, 0.13, 0.75, 0, -e * (0.5 + k * 0.62)),
        { color: mix(L(k + 1), WHITE, 0.1), stretch: e, glow: 0.18, sway: 0.7, flat: true });
    }
    if (snow) b.add(rock(X(0.02), -0.62, 0.42, 0.08, 1), { color: '#ff4d5e', stretch: e, glow: 0.2, sway: 0.5 })
      .add(rock(X(0.12), -0.7, 0.46, 0.08, 1), { color: '#e8304a', stretch: e, glow: 0.2, sway: 0.5 });
  }
  return b.build();
}

function mantarGeo() {
  const b = new Builder();
  const cap = [[0, 0], [0.45, 0], [0.74, -0.025], [0.93, -0.13], [1.04, -0.32], [1.06, -0.5], [0.98, -0.62], [0.82, -0.6], [0.3, -0.5], [0, -0.5]];
  b.add(pad(cap, 1.04, 0.76, 26, 2.2),
    { color: (() => { const a = C('#ff4a3d'), d = C('#c4102a'), g = C('#ffe9c9'), g2 = C('#d9ab86'), o = new THREE.Color(); return (x, y, z, ny) => (ny < -0.35 ? o.copy(g2).lerp(g, clamp(Math.hypot(x, z), 0, 1)) : o.copy(d).lerp(a, clamp((y + 0.6) / 0.5, 0, 1))); })(), glow: 0.26 });
  // white dots on the front and shoulders
  const Q0 = new THREE.Quaternion(), Z = new THREE.Vector3(0, 0, 1), N = new THREE.Vector3();
  for (const [a, y, r] of [[1.62, -0.3, 0.23], [2.35, -0.26, 0.17], [0.85, -0.36, 0.19], [2.8, -0.4, 0.14], [0.35, -0.22, 0.14], [1.18, -0.12, 0.12], [2.0, -0.09, 0.11], [3.4, -0.25, 0.13], [-0.25, -0.42, 0.12]]) {
    const k = y > -0.13 ? 2 : y > -0.32 ? 3 : 4, A = cap[k], B = cap[k + 1], t = (y - A[1]) / (B[1] - A[1]), q = lerp(A[0], B[0], t);
    const c = Math.cos(a), sn = Math.sin(a), x = Math.sign(c) * Math.abs(c) ** (1 / 1.1) * 1.04 * q, z = Math.sign(sn) * Math.abs(sn) ** (1 / 1.1) * 0.76 * q;
    N.set(c * 0.76, (B[0] - A[0]) / (A[1] - B[1]) * 0.76, sn * 1.04).normalize();
    const g = new THREE.SphereGeometry(1, 9, 6).applyMatrix4(new THREE.Matrix4().compose(new THREE.Vector3(x, y, z), Q0.setFromUnitVectors(Z, N), new THREE.Vector3(r, r, 0.07)));
    b.add(g, { color: '#fffdf4', stretch: x, glow: 0.4 });
  }
  b.add(limb([[0, -0.42, 0.1, 0.34], [0, -0.95, 0.06, 0.33], [0, -1.32, -0.45, 0.4], [0, -1.4, -1.8, 0.5]], 8, 9), { color: shade('#fff6e2', '#e8c49c', -0.6, -1.6), stretch: 0, glow: 0.25 });
  b.add(pad([[0, -0.68], [0.8, -0.7], [1, -0.82], [0.7, -0.8], [0, -0.78]], 0.5, 0.48, 12, 2, (a, k, i) => (k === 1 && i % 2 ? -0.07 : 0)), { color: '#ffe2b8', stretch: 0 });
  return b.build();
}

function yaprakGeo() {
  const b = new Builder(), NU = 18, NV = 8;
  // big leaf lying along the arc, its front half hanging down so the veins face the camera
  // round at the stalk, tapering to a pointed tip
  const half = (u) => Math.min(1, Math.sqrt(Math.max(0, (u + 1.03) * 2.2))) * Math.max(0.02, 1 - Math.max(0, (u + 0.35) / 1.35) ** 1.7);
  const pt = (u, v, lift = 0) => {
    const h = half(u), tooth = v > 0 ? 1 + 0.2 * v * Math.abs(Math.sin(u * 7.2)) : 1;
    const f = Math.max(0, v), z = v > 0 ? 0.62 * Math.sin(f * 1.35) * Math.min(1, h * 1.2) : 0.6 * v * h;
    return [u * 1.12, -0.03 * Math.abs(v) - 0.78 * f * f * h * tooth + (Math.abs(u) > 0.85 ? (Math.abs(u) - 0.85) * 0.5 : 0) + lift, z + lift * 1.2 * f];
  };
  const pos = [], idx = [];
  for (const side of [0, 1]) for (let i = 0; i <= NU; i++) for (let j = 0; j <= NV; j++) {
    const [x, y, z] = pt((i / NU) * 2 - 1, (j / NV) * 2 - 1);
    pos.push(x, y - side * 0.045, z - side * 0.03);
  }
  const W = NV + 1, off = (NU + 1) * W;
  for (let i = 0; i < NU; i++) for (let j = 0; j < NV; j++) {
    const a = i * W + j, q = a + W;
    idx.push(a, a + 1, q, q, a + 1, q + 1, off + a, off + q, off + a + 1, off + q, off + q + 1, off + a + 1);
  }
  const top = C('#ffd23a'), mid = C('#ff9a1c'), edge = C('#e8401f'), o = new THREE.Color();
  b.add(raw(pos, idx), { glow: 0.22, sway: 0.15, color: (x, y, z, ny, i) => { const v = ((i % off) % W) / NV * 2 - 1, k = Math.abs(v); return i >= off ? o.copy(edge) : k < 0.5 ? o.copy(top).lerp(mid, k * 2) : o.copy(mid).lerp(edge, k * 2 - 1); } });
  // raised veins
  const vein = (u0, v0, u1, v1, w) => {
    const p = [], id = [], n = 5;
    for (let i = 0; i <= n; i++) {
      const t = i / n, u = lerp(u0, u1, t), v = lerp(v0, v1, Math.pow(t, 0.8)), r = w * (1 - t * 0.7), d = v0 === v1;
      p.push(...pt(u - (d ? 0 : r), v - (d ? r * 1.6 : 0), 0.022), ...pt(u + (d ? 0 : r), v + (d ? r * 1.6 : 0), 0.022));
      if (i < n) { const a = i * 2; d ? id.push(a, a + 1, a + 2, a + 1, a + 3, a + 2) : id.push(a, a + 2, a + 1, a + 1, a + 2, a + 3); }
    }
    b.add(raw(p, id), { color: '#a3261c', glow: 0.1, sway: 0.15 });
  };
  vein(-1, 0.1, 0.95, 0.1, 0.05);
  for (const u of [-0.72, -0.36, 0, 0.36]) { vein(u, 0.12, u + 0.3, 0.9, 0.034); vein(u, 0.08, u + 0.26, -0.85, 0.03); }
  b.add(limb([[-0.98, 0.0, 0.05, 0.05], [-1.14, -0.12, -0.4, 0.06], [-0.9, -0.35, -1.1, 0.08], [-0.7, -0.5, -1.8, 0.12]], 7, 5), { color: '#a3341c', stretch: -1 });
  b.add(limb([[-0.95, -0.02, 0.06, 0.045], [-1.2, 0.06, 0.12, 0.05], [-1.36, 0.3, 0.14, 0.075]], 4, 5), { color: '#b5361c', stretch: -1, glow: 0.2 });
  return b.build();
}

function buzGeo() {
  const b = new Builder(), rng = makeRng(5), o = new THREE.Color();
  const lo = C('#1f98f2'), hi = C('#a6efff'), top = C('#f2fdff');
  let tint = 0;
  const icy = (x, y, z, ny, i) => { if (i % 3 === 0) tint = rng() * 0.6; return ny > 0.8 ? top : o.copy(lo).lerp(hi, clamp(1 + y * 1.1, 0, 1) * 0.55 + tint * 0.75); };
  b.add(pad([[0, 0], [0.5, 0], [0.93, 0], [1.03, -0.12], [0.95, -0.34], [0.7, -0.52], [0, -0.56]], 1.02, 0.68, 13, 3, (a, k, i) => (k > 2 ? (i % 3) * 0.05 - 0.05 : 0)), { color: icy, flat: true, glow: 0.38 });
  // icicles
  for (const [x, z, len, r] of [[-0.86, 0.3, 0.5, 0.12], [-0.6, 0.48, 0.85, 0.15], [-0.3, 0.5, 0.46, 0.12], [-0.04, 0.5, 1.02, 0.17], [0.3, 0.5, 0.6, 0.13], [0.58, 0.46, 0.92, 0.15], [0.86, 0.3, 0.42, 0.11]]) {
    b.add(place(new THREE.ConeGeometry(r, len, 5, 1, true), x, -0.34 - len / 2, z, 1, 1, 1, Math.PI, rng() * 3), { stretch: x, flat: true, glow: 0.42, color: shade('#4fc0ff', '#f4feff', -0.3, -0.34 - len) });
  }
  // glints and cracks on the front, frosty lumps along the rim
  for (const [x, y, w, h, r] of [[-0.55, -0.2, 0.05, 0.3, -0.5], [-0.42, -0.2, 0.025, 0.24, -0.5], [0.42, -0.2, 0.05, 0.32, -0.5], [0.12, -0.24, 0.02, 0.2, 0.4]]) {
    b.add(place(new THREE.PlaneGeometry(w, h), x, y, 0.72, 1, 1, 1, 0.25, 0, r), { color: WHITE, stretch: x, glow: 0.6 });
  }
  for (const [x, z, r] of [[-0.93, 0.25, 0.13], [-0.8, 0.45, 0.09], [0.9, 0.3, 0.14], [0.74, 0.5, 0.08]]) b.add(rock(x, -0.06, z, r, 0, 0.8), { color: WHITE, stretch: x, glow: 0.3, flat: true });
  // frozen foot on the bark
  b.add(limb([[0, -0.3, -0.2, 0.3], [0.05, -0.55, -0.9, 0.3], [0, -0.9, -1.8, 0.5]], 3, 6), { color: icy, stretch: 0, flat: true, glow: 0.18 });
  return b.build();
}

// Smiling flower glider; its vine rail is a separate mesh because the rail does not move.
function hareketliGeo() {
  const b = new Builder();
  for (let i = 1; i < 15; i++) {   // petals (none in front of the face) all around, drooping
    const a = (i / 15) * TAU + Math.PI / 2 , c = Math.cos(a), s = Math.sin(a), x = Math.sign(c) * Math.abs(c) ** 0.75 * 0.92, z = Math.sign(s) * Math.abs(s) ** 0.75 * 0.5;
    b.add(ball(x, -0.3, z, 0.24, 0.36, 0.13, 7, 5, 0.55, Math.atan2(c, s), 0), { stretch: x, glow: 0.22, sway: 0.15, color: shade(i % 2 ? '#b87bff' : '#9a55ff', i % 2 ? '#7c35e6' : '#6421d6', -0.1, -0.6) });
  }
  b.add(pad([[0, 0], [0.5, 0], [0.9, 0], [1, -0.08], [0.96, -0.2], [0.6, -0.34], [0, -0.38]], 0.98, 0.56, 24, 2.5), { color: shade('#fff07a', '#ffb51f', -0.03, -0.22), glow: 0.25 });
  // face
  b.add(ball(0, -0.42, 0.42, 0.4, 0.33, 0.32, 14, 9), { color: shade('#ffe45c', '#ffae1c', -0.2, -0.75), stretch: 0, glow: 0.25 });
  for (const e of [-1, 1]) {
    b.add(ball(e * 0.15, -0.38, 0.715, 0.055, 0.08, 0.03, 7, 5), { color: '#3a1a4a', stretch: 0 });
    b.add(ball(e * 0.15 + 0.018, -0.35, 0.742, 0.02, 0.025, 0.012, 5, 4), { color: WHITE, stretch: 0, glow: 0.5 });
    b.add(ball(e * 0.27, -0.49, 0.64, 0.06, 0.04, 0.03, 6, 4, 0, e * 0.7), { color: '#ff7d6b', stretch: 0, glow: 0.2 });
    // pulleys that run on the vine
    b.add(limb([[e * 0.45, -0.2, -0.35, 0.07], [e * 0.45, -0.5, -0.85, 0.07]], 1, 5), { color: '#5b2fae', stretch: e * 0.45 });
    b.add(place(new THREE.CylinderGeometry(0.19, 0.19, 0.12, 9), e * 0.45, -0.55, -0.9, 1, 1, 1, Math.PI / 2), { color: '#ffb51f', stretch: e * 0.45, flat: true, glow: 0.2 });
  }
  b.add(limb([[-0.09, -0.5, 0.735, 0.018], [0, -0.55, 0.745, 0.024], [0.09, -0.5, 0.735, 0.018]], 4, 4), { color: '#3a1a4a', stretch: 0 });
  return b.build();
}
function vineGeo() {
  const b = new Builder(), pts = [], N = 26;
  for (let i = 0; i <= N; i++) { const u = (i / N) * 2 - 1; pts.push([u, -0.68 + Math.sin(i * 1.05) * 0.035, -0.95, 0.075]); }
  b.add(limb(pts, 40, 5), { color: shade('#d2ff6e', '#62b82e', -0.62, -0.76), glow: 0.25 });
  for (let i = 0; i < 12; i++) { const u = -0.92 + i * (1.84 / 11); b.add(leaflet(u, -0.68, -0.9, 0.24, 0.075, 0.5, 0, i % 2 ? 2.5 : 0.7), { color: i % 2 ? '#8fe04a' : '#4fae3a', stretch: u, sway: 0.4, glow: 0.2, flat: true }); }
  for (const e of [-1, 1]) {   // buds on both ends show where it turns back
    b.add(limb([[e, -0.68, -0.95, 0.08], [e * 1.12, -0.75, -1.3, 0.12], [e * 1.1, -0.95, -1.9, 0.18]], 4, 6), { color: '#58a834', stretch: e });
    b.add(ball(e, -0.68, -0.93, 0.19, 0.19, 0.19, 8, 6), { color: shade('#c78bff', '#7c35e6', -0.55, -0.85), stretch: e, glow: 0.25 });
  }
  return b.build();
}

function recineGeo() {
  const b = new Builder(), amber = shade('#ffc93a', '#e07400', -0.02, -0.55);
  b.add(pad([[0, 0], [0.55, 0], [0.88, -0.01], [1.0, -0.1], [1.02, -0.26], [0.9, -0.42], [0.5, -0.5], [0, -0.5]], 1.03, 0.68, 26, 2.3, (a, k, i) => (k > 2 && k < 6 ? 0.05 * Math.sin(a * 5) : 0)), { color: amber, glow: 0.38 });
  // drips with fat round ends
  for (const [x, z, len, r] of [[-0.82, 0.28, 0.42, 0.13], [-0.45, 0.5, 0.95, 0.17], [-0.08, 0.54, 0.4, 0.14], [0.3, 0.52, 0.72, 0.16], [0.68, 0.4, 1.12, 0.15], [0.93, 0.15, 0.35, 0.1]]) {
    const y = -0.3 - len;
    b.add(limb([[x, -0.2, z - 0.06, r * 1.5], [x, -0.42, z, r * 0.85], [x, y, z, r * 0.45]], 5, 7), { color: amber, stretch: x, glow: 0.4 });
    b.add(ball(x, y, z, r, r * 1.2, r, 9, 7), { color: shade('#ffb42a', '#d86400', y + r, y - r), stretch: x, glow: 0.45, sway: 0.12 });
    b.add(ball(x - r * 0.35, y + r * 0.3, z + r * 0.82, r * 0.22, r * 0.34, r * 0.15, 5, 4), { color: '#fffbe0', stretch: x, glow: 0.7, sway: 0.12 });
  }
  // wet highlights
  for (const [x, y, z, sx, r] of [[-0.52, -0.13, 0.665, 0.2, 0.05], [-0.22, -0.15, 0.68, 0.05, 0.045], [0.5, -0.13, 0.665, 0.13, 0.045]]) b.add(ball(x, y, z, sx, r, 0.03, 8, 5), { color: '#fffbe0', stretch: x, glow: 0.7 });
  // a leaf caught inside would be hidden: a bubble trio reads better
  for (const [x, y, r] of [[0.08, -0.27, 0.07], [0.2, -0.2, 0.045], [-0.7, -0.27, 0.05]]) b.add(ball(x, y, 0.67, r, r, 0.035, 7, 5), { color: '#ffe58a', stretch: x, glow: 0.5 });
  b.add(limb([[0, -0.32, -0.2, 0.26], [0.05, -0.48, -0.9, 0.24], [0, -0.62, -1.75, 0.45]], 5, 8), { color: amber, stretch: 0, glow: 0.35 });
  b.add(ball(0, -0.72, -1.6, 0.6, 0.45, 0.22, 10, 6), { color: amber, stretch: 0, glow: 0.35 });
  return b.build();
}

function yildizGeo() {
  const b = new Builder(), rng = makeRng(9), o = new THREE.Color(), A = C('#fff6b8'), B = C('#ffd23a'), P = C('#ff8be8'), Q = C('#7defff');
  let t = 0;
  b.add(pad([[0, 0], [0.5, 0], [0.9, 0], [1.02, -0.1], [0.84, -0.26], [0, -0.36]], 1.0, 0.62, 14, 2.4),
    { flat: true, glow: 0.5, color: (x, y, z, ny, i) => { if (i % 3 === 0) t = rng(); return ny > 0.7 ? A : o.copy(P).lerp(Q, t); } });
  const gold = (cy, r) => { let k = 0; return (x, y, z, ny, i) => { if (i % 3 === 0) k = rng(); return o.copy(B).lerp(A, clamp((y - cy) / r * 0.5 + 0.35 + k * 0.4, 0, 1)); }; };
  b.add(star(0, -0.5, 0.62, 0.62, 0.2, 0, 0.52), { color: gold(-0.5, 0.62), stretch: 0, flat: true, glow: 0.75 });
  for (const e of [-1, 1]) {
    b.add(star(e * 0.86, -0.22, 0.42, 0.33, 0.12, e * 0.25, 0.52), { color: gold(-0.22, 0.33), stretch: e * 0.86, flat: true, glow: 0.75 });
    b.add(place(new THREE.OctahedronGeometry(1), e * 0.48, -0.52, 0.3, 0.1, 0.26, 0.1), { color: e < 0 ? '#7defff' : '#ff8be8', stretch: e * 0.48, flat: true, glow: 0.6, sway: 0.2 });
    b.add(place(new THREE.OctahedronGeometry(1), e * 0.74, -0.72, 0.2, 0.05, 0.12, 0.05), { color: '#fff6b8', stretch: e * 0.74, flat: true, glow: 0.8, sway: 0.4 });
  }
  return b.build();
}

function shardGeo() {
  const b = new Builder();
  b.add(leaflet(0, -0.17, 0, 0.36, 0.17, 0, 0, 0), { color: (x) => C(x < 0 ? '#ffb524' : x > 0 ? '#f0561f' : '#ffd23a'), stretch: 0, flat: true, glow: 0.25 });
  return b.build();
}

// ---------- material: Lambert + bend, width, rim light, glow, flash and fade ----------
function makeMaterial(uniforms, transparent) {
  const m = new THREE.MeshLambertMaterial({ vertexColors: true, transparent });
  m.onBeforeCompile = (sh) => {
    Object.assign(sh.uniforms, uniforms);
    sh.vertexShader = sh.vertexShader
      .replace('#include <common>', `#include <common>
        attribute vec3 aS; attribute vec4 iD;   // iD: extra half width, flash, phase, alpha
        uniform float uTime; varying vec3 vFx;`)
      .replace('#include <beginnormal_vertex>', `#include <beginnormal_vertex>
        float bendA = (position.x + aS.x * iD.x) / ${ORBIT_R.toFixed(3)};
        float bs = sin(bendA), bc = cos(bendA);
        objectNormal = vec3(objectNormal.x * bc + objectNormal.z * bs, objectNormal.y, objectNormal.z * bc - objectNormal.x * bs);
        vFx = vec3(aS.y, iD.y, iD.w);`)
      .replace('#include <begin_vertex>', `float swy = aS.z * sin(uTime * 2.1 + iD.z + position.x * 2.0) * 0.06;
        float rad = ${ORBIT_R.toFixed(3)} + position.z;
        vec3 transformed = vec3(bs * rad + swy * 0.6, position.y + swy, bc * rad - ${ORBIT_R.toFixed(3)});`);
    sh.fragmentShader = sh.fragmentShader
      .replace('#include <common>', '#include <common>\nvarying vec3 vFx;')
      .replace('#include <emissivemap_fragment>', `
        float rim = 1.0 - abs(dot(normal, normalize(vViewPosition)));
        totalEmissiveRadiance += diffuseColor.rgb * (vFx.x + rim * rim * rim * 0.45);
        totalEmissiveRadiance += vec3(1.0, 0.97, 0.85) * vFx.y;
        diffuseColor.a *= vFx.z;`);
  };
  m.customProgramCacheKey = () => 'platform';
  return m;
}

// ---------- view ----------
export function createPlatformView(scene) {
  const uniforms = { uTime: { value: 0 } };
  const solidMat = makeMaterial(uniforms, false), clearMat = makeMaterial(uniforms, true);
  const batches = [];
  function batch(geo, mat, cap = CAP) {
    const iD = new THREE.InstancedBufferAttribute(new Float32Array(cap * 4), 4).setUsage(THREE.DynamicDrawUsage);
    geo.setAttribute('iD', iD);
    const mesh = new THREE.InstancedMesh(geo, mat, cap);
    mesh.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
    mesh.frustumCulled = false; mesh.count = 0; mesh.visible = false;
    scene.add(mesh);
    const b = { mesh, iD, cap, n: 0 };
    batches.push(b);
    return b;
  }
  const dal = SEASONS.map((_, s) => [batch(dalGeo(s, 0), solidMat), batch(dalGeo(s, 1), solidMat)]);
  const looks = {
    mantar: batch(mantarGeo(), solidMat), yaprak: batch(yaprakGeo(), solidMat), buz: batch(buzGeo(), clearMat),
    hareketli: batch(hareketliGeo(), solidMat), recine: batch(recineGeo(), solidMat), yildiz: batch(yildizGeo(), clearMat),
  };
  const vines = batch(vineGeo(), solidMat), shardB = batch(shardGeo(), solidMat, SHARDS);

  const M = new THREE.Matrix4(), pos = new THREE.Vector3(), scl = new THREE.Vector3(), quat = new THREE.Quaternion(), eul = new THREE.Euler(0, 0, 0, 'YXZ');
  function put(b, theta, y, rx, ry, rz, sx, sy, sz, extra, flash, phase, alpha, r = ORBIT_R) {
    if (b.n >= b.cap) return;
    pos.set(Math.sin(theta) * r, y, Math.cos(theta) * r);
    eul.set(rx, ry, rz); quat.setFromEuler(eul); scl.set(sx, sy, sz);
    M.compose(pos, quat, scl).toArray(b.mesh.instanceMatrix.array, b.n * 16);
    const a = b.iD.array, o = b.n * 4;
    a[o] = extra; a[o + 1] = flash; a[o + 2] = phase; a[o + 3] = alpha;
    b.n++;
  }

  // One small record per live platform, recycled
  const byId = new Map(), live = [], free = [];
  let stamp = 0, top = 0, fresh = true, now = 0;
  function record(p) {
    let r = byId.get(p.id);
    if (r) return r;
    r = free.pop() || {};
    r.id = p.id; r.pop = 0; r.off = 0; r.vel = 0; r.glow = 0; r.hit = p.landedAt; r.seen = stamp; r.fade = p.visible ? 1 : 0;
    const c = (now + (p.t0 || 0)) % CYCLE;
    r.solidT = c < SOLID ? Math.max(0, c) : 0;
    if (fresh) r.pop = -Math.min(0.5, Math.max(0, p.y) * 0.035);   // the first screen grows upward
    byId.set(p.id, r); live.push(r);
    return r;
  }
  const kick = (p, r) => {
    r.vel = p.type === 'mantar' ? -9 : p.type === 'recine' ? -3.4 : p.type === 'yaprak' ? -5 : -4.2;
    r.glow = 0.05; r.hit = p.landedAt;
  };

  // Falling leaf pieces
  const shards = Array.from({ length: SHARDS }, () => ({ life: 0, x: 0, y: 0, z: 0, vx: 0, vy: 0, vz: 0, rx: 0, ry: 0, rz: 0, spin: 0, size: 1 }));
  let nextShard = 0;
  function onBreak(p) {
    const r = byId.get(p.id);
    if (r && r.gone) return;
    record(p).gone = true;
    for (let i = 0; i < 12; i++) {
      const s = shards[nextShard = (nextShard + 1) % SHARDS], k = (i % 6) / 5 * 2 - 1, th = p.theta + k * p.w * 0.45 / ORBIT_R, out = ORBIT_R + (i < 6 ? 0.35 : -0.2);
      s.life = 1.6 + Math.random() * 0.5; s.size = 0.9 + Math.random() * 0.8;
      s.x = Math.sin(th) * out; s.z = Math.cos(th) * out; s.y = p.y - 0.1 - (i < 6 ? 0.25 : 0);
      const v = 0.6 + Math.random() * 1.6;
      s.vx = Math.sin(th) * v + Math.cos(th) * k * 1.4; s.vz = Math.cos(th) * v - Math.sin(th) * k * 1.4; s.vy = Math.random() * 2.6;
      s.rx = Math.random() * 6; s.ry = th; s.rz = Math.random() * 6; s.spin = (Math.random() - 0.5) * 9;
    }
  }

  function draw(p, r, time, dt) {
    const w = Math.max(0.6, p.w), extra = w / 2 - 1, ph = p.id * 1.7;
    // spring for the dip or squash
    const soft = p.type === 'mantar', k = soft ? 330 : p.type === 'recine' ? 90 : 210, c = soft ? 11 : p.type === 'recine' ? 9 : 14;
    if (r.off || r.vel) {
      r.vel += (-k * r.off - c * r.vel) * dt; r.off += r.vel * dt;
      if (Math.abs(r.off) < 5e-4 && Math.abs(r.vel) < 5e-3) r.off = r.vel = 0;
    }
    r.glow = Math.max(0, r.glow - dt * 0.7);
    // pop in with a small overshoot
    const t = clamp(r.pop / 0.42, 0, 1) - 1, s = r.pop >= 0.42 ? 1 : Math.max(0.001, 1 + 2.4 * t * t * t + 1.4 * t * t);
    let y = p.y + clamp(r.off, -0.5, 0.2), rx = 0, rz = 0, sx = s, sy = s, sz = s, flash = r.glow, alpha = 1, b = looks[p.type];
    if (p.type === 'dal' || !b) {
      b = dal[seasonNumber(p.y) % SEASONS.length][p.id & 1];
      rx = -r.off * 0.35;
    } else if (soft) {                              // squash and stretch
      const q = clamp(r.off, -0.45, 0.3);
      sy *= 1 + q * 1.1; sx *= 1 - q * 0.4; sz *= 1 - q * 0.4; y = p.y + q * 0.45;
    } else if (p.type === 'yaprak') {
      const near = Math.sin(time * 1.3 + ph) > 0.2 ? 1 : 0.35;   // trembles in little fits
      rz = Math.sin(time * 27 + ph) * 0.022 * near + Math.sin(time * 1.9 + ph) * 0.03;
      rx = Math.sin(time * 21 + ph * 2) * 0.03 * near;
    } else if (p.type === 'recine') {
      sy *= 1 + Math.sin(time * 1.7 + ph) * 0.025 - r.off * 0.8;   // drips stretch
    } else if (p.type === 'hareketli') {
      rz = -Math.cos(time * (p.moveSpeed || 0) + (p.t0 || 0)) * 0.09;
      put(vines, p.theta0 ?? p.theta, p.y, 0, p.theta0 ?? p.theta, 0, s, s, s, Math.max(0.5, (p.moveAmp || 0) * ORBIT_R) - 1, 0, ph, 1);
    } else if (p.type === 'yildiz') {
      if (p.visible) r.solidT += dt; else r.solidT = 0;
      r.fade = clamp(r.fade + (p.visible ? dt * 7 : -dt * 6), 0, 1);
      const left = SOLID - r.solidT;                 // blinks faster and faster in its last 0.9 s
      flash += 0.06 + 0.06 * Math.sin(time * 3 + ph);
      let on = 1;
      if (p.visible && left < 0.9) { on = Math.sin((0.9 - left) ** 1.5 * 44) > -0.1 ? 1 : 0.3; flash += on === 1 ? 0.35 : 0; }
      alpha = lerp(0.1, on, r.fade);                 // a faint ghost stays where it will return
      const q = lerp(0.72, 1, r.fade); sx *= q; sy *= q; sz *= q;
    } else if (p.type === 'buz') alpha = 0.93;
    put(b, p.theta, y, rx, p.theta, rz, sx, sy, sz, extra, flash, ph, alpha);
  }

  function sync(platforms, playerY, time, dt) {
    now = time; stamp++; uniforms.uTime.value = time;
    top = fresh ? playerY : Math.max(top, playerY);
    for (let i = 0; i < batches.length; i++) batches[i].n = 0;
    for (let i = 0; i < platforms.length; i++) {
      const p = platforms[i];
      if (p.y > top + POP_AHEAD) { if (byId.has(p.id)) byId.get(p.id).seen = stamp; continue; }
      const r = record(p);
      r.seen = stamp;
      if (p.broken || r.gone) continue;
      if (r.hit !== p.landedAt) kick(p, r);
      r.pop += dt;
      if (r.pop <= 0 || p.y < playerY - 11.5 || p.y > playerY + 23) continue;
      if (!p.visible && p.type !== 'yildiz') continue;
      draw(p, r, time, dt);
    }
    fresh = false;
    for (let i = live.length - 1; i >= 0; i--) {    // recycle records of pruned platforms
      const r = live[i];
      if (r.seen === stamp) continue;
      byId.delete(r.id); r.gone = false; free.push(r);
      live[i] = live[live.length - 1]; live.pop();
    }
    for (let i = 0; i < SHARDS; i++) {
      const s = shards[i];
      if (s.life <= 0) continue;
      s.life -= dt;
      s.vy = Math.max(-3.4, s.vy - 11 * dt); s.vx *= 1 - 1.2 * dt; s.vz *= 1 - 1.2 * dt;
      const flutter = Math.sin(time * 6 + i) * 1.3;
      s.x += (s.vx + Math.cos(s.ry) * flutter) * dt; s.z += (s.vz - Math.sin(s.ry) * flutter) * dt; s.y += s.vy * dt;
      s.rx += s.spin * dt; s.rz += s.spin * 0.6 * dt;
      const q = s.size * Math.min(1, s.life * 2.5);
      put(shardB, Math.atan2(s.x, s.z), s.y, s.rx, s.ry, s.rz, q, q, q, 0, 0, i, 1, Math.hypot(s.x, s.z));
    }
    for (let i = 0; i < batches.length; i++) {
      const b = batches[i];
      b.mesh.count = b.n; b.mesh.visible = b.n > 0;
      if (!b.n) continue;
      b.mesh.instanceMatrix.clearUpdateRanges(); b.mesh.instanceMatrix.addUpdateRange(0, b.n * 16); b.mesh.instanceMatrix.needsUpdate = true;
      b.iD.clearUpdateRanges(); b.iD.addUpdateRange(0, b.n * 4); b.iD.needsUpdate = true;
    }
  }

  return {
    sync,
    onLand(p) { kick(p, record(p)); },
    onBreak,
    reset() {
      for (const r of live) { r.gone = false; free.push(r); }
      live.length = 0; byId.clear(); fresh = true; top = 0;
      for (const s of shards) s.life = 0;
      for (const b of batches) { b.n = b.mesh.count = 0; b.mesh.visible = false; }
    },
  };
}
