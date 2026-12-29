// The little world that lives on the trunk: shapes, merge pen, critters, buildings and the scene pieces of every season.
// Everything is merged into one vertex-coloured mesh per trunk segment; movement runs in the vertex shader (see tree.js).
import * as THREE from 'three';
import { TAU, SEASONS, clamp, lerp } from './config.js';
import { lathe, lump, noise } from './kit.js';

export const MAX_R = 3.77;                 // nothing on the trunk reaches further out (platforms live at 4.6)
const BEND = 3.25;                         // local x is arc length at this radius

// ---------- shapes: plain indexed arrays, v = 0 bottom .. 1 top for colour gradients ----------
function shape(g) {
  if (!g.attributes.normal) g.computeVertexNormals();
  g.computeBoundingBox();
  const pos = g.attributes.position.array, nor = g.attributes.normal.array, n = pos.length / 3;
  const y0 = g.boundingBox.min.y, h = g.boundingBox.max.y - y0 || 1, v = new Float32Array(n);
  for (let i = 0; i < n; i++) v[i] = (pos[i * 3 + 1] - y0) / h;
  return { pos, nor, v, n, idx: g.index ? Array.from(g.index.array) : Array.from({ length: n }, (_, i) => i) };
}
// Surface from a function (u,v) -> [x,y,z]; faces +z when x grows with u and y with v
function sheet(nu, nv, f) {
  const p = [], idx = [];
  for (let j = 0; j <= nv; j++) for (let i = 0; i <= nu; i++) p.push(...f(i / nu, j / nv));
  for (let j = 0; j < nv; j++) for (let i = 0; i < nu; i++) { const a = j * (nu + 1) + i, b = a + nu + 1; idx.push(a, a + 1, b + 1, a, b + 1, b); }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3));
  g.setIndex(idx); g.computeVertexNormals();
  return g;
}
function fan(pts, c) {
  const g = new THREE.BufferGeometry(), idx = [];
  pts.forEach((_, i) => idx.push(0, i + 1, (i + 1) % pts.length + 1));
  g.setAttribute('position', new THREE.Float32BufferAttribute([c, ...pts].flat(), 3));
  g.setIndex(idx); g.computeVertexNormals();
  return g;
}
// Box with rounded (chamfered, smooth shaded) edges: 24 vertices, 44 triangles
function roundBox(r = 0.13) {
  const p = [], n = [], idx = [], h = 0.5, i = 0.5 - r, id = {};
  for (const sx of [-1, 1]) for (const sy of [-1, 1]) for (const sz of [-1, 1]) [[h, i, i], [i, h, i], [i, i, h]].forEach((q, a) => { id[[sx, sy, sz, a]] = p.length / 3; p.push(q[0] * sx, q[1] * sy, q[2] * sz); const m = [0.18, 0.18, 0.18]; m[a] = 1; n.push(m[0] * sx, m[1] * sy, m[2] * sz); });
  const tri = (a, b, c) => { const P = (k) => new THREE.Vector3(p[k * 3], p[k * 3 + 1], p[k * 3 + 2]), A = P(a), N = P(b).sub(A).cross(P(c).sub(A)); idx.push(a, ...(N.dot(A.add(P(b)).add(P(c))) > 0 ? [b, c] : [c, b])); };
  const quad = (a, b, c, d) => { tri(a, b, c); tri(a, c, d); };
  for (let a = 0; a < 3; a++) for (const s of [-1, 1]) { const at = (u, v) => { const k = [0, 0, 0]; k[a] = s; k[(a + 1) % 3] = u; k[(a + 2) % 3] = v; return id[[...k, a]]; }; quad(at(-1, -1), at(1, -1), at(1, 1), at(-1, 1)); }
  for (let a = 0; a < 3; a++) for (const u of [-1, 1]) for (const v of [-1, 1]) { const b = (a + 1) % 3, c = (a + 2) % 3, at = (w, f) => { const k = [0, 0, 0]; k[a] = w; k[b] = u; k[c] = v; return id[[...k, f]]; }; quad(at(-1, b), at(1, b), at(1, c), at(-1, c)); }
  for (const x of [-1, 1]) for (const y of [-1, 1]) for (const z of [-1, 1]) tri(id[[x, y, z, 0]], id[[x, y, z, 1]], id[[x, y, z, 2]]);
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(n, 3)); g.setIndex(idx);
  return g;
}
const flat = (g) => { g = g.index ? g.toNonIndexed() : g; g.computeVertexNormals(); return g; };
export function createShapes() {
  const T = THREE, S = {
    ball: new T.SphereGeometry(1, 11, 7), orb: new T.SphereGeometry(1, 7, 4), bead: new T.SphereGeometry(1, 5, 3),
    dome: new T.SphereGeometry(1, 13, 4, 0, TAU, 0, Math.PI / 2),
    box: new T.BoxGeometry(1, 1, 1), rbox: roundBox(),
    rod: new T.CylinderGeometry(1, 1, 1, 5, 1, true), stick: new T.CylinderGeometry(0.6, 1, 1, 6, 1, true),
    drum: new T.LatheGeometry([[0, 0], [0.92, 0], [1, 0.05], [1, 0.95], [0.92, 1], [0, 1]].map((q) => new T.Vector2(...q)), 12),
    cone: new T.ConeGeometry(1, 1, 12, 1, true), spike: new T.ConeGeometry(1, 1, 5, 1, true),
    hoop: new T.TorusGeometry(1, 0.16, 5, 15), loop: new T.TorusGeometry(1, 0.14, 3, 10), arch: new T.TorusGeometry(1, 0.16, 5, 8, Math.PI),
    disc: new T.CircleGeometry(1, 14), dot: new T.CircleGeometry(1, 6), half: new T.CircleGeometry(1, 8, 0, Math.PI),
    corbel: lump(lathe([[0, -1], [0.3, -0.88], [0.56, -0.55], [0.86, -0.24], [1, -0.05], [0.96, 0.05], [0, 0.07]], 15, 8), 0.06, 2.5),
    moss: lump(new T.SphereGeometry(1, 9, 5), 0.32, 2.4),
    rock: lump(new T.SphereGeometry(1, 7, 5), 0.22, 1.7),
    leaf: fan([[0, 0, 0], [-0.24, -0.14, 0.01], [-0.36, -0.42, -0.02], [-0.24, -0.76, -0.04], [0, -1, -0.12], [0.24, -0.76, -0.04], [0.36, -0.42, -0.02], [0.24, -0.14, 0.01]], [0, -0.42, 0.12]),
    flower: fan(Array.from({ length: 15 }, (_, i) => { const a = i / 15 * TAU, k = i % 3, r = [0.42, 0.98, 0.98][k]; return [Math.cos(a) * r, Math.sin(a) * r, k ? 0.2 : 0.02]; }), [0, 0, 0]),
    star: fan(Array.from({ length: 10 }, (_, i) => { const a = i / 10 * TAU + Math.PI / 2, r = i % 2 ? 0.45 : 1; return [Math.cos(a) * r, Math.sin(a) * r, 0]; }), [0, 0, 0.22]),
    shingle: sheet(3, 1, (u, v) => { const x = u * 2 - 1, e = 0.72 + 0.28 * Math.sqrt(1 - x * x * 0.96); return [x * 0.56, -e * (1 - v), 0.1 * (1 - x * x) + 0.07 * (1 - v)]; }),
    straw: sheet(3, 1, (u, v) => { const x = u * 2 - 1; return [x * 0.6 * (1 - 0.15 * (1 - v)), -(1 - v) * (0.8 + 0.25 * noise(u * 9, 3, 1)), 0.12 * (1 - x * x) + 0.05 * (1 - v)]; }),
    cap: lathe([[0, -0.1], [0.5, -0.14], [0.94, -0.12], [1.02, 0], [0.9, 0.24], [0.5, 0.48], [0, 0.56]], 12, 8),
    flame: lathe([[0, -0.5], [0.34, -0.42], [0.5, -0.12], [0.3, 0.3], [0.08, 0.75], [0, 1]], 7, 6),
    pumpkin: (() => { const g = new T.SphereGeometry(1, 24, 7), p = g.attributes.position; for (let i = 0; i < p.count; i++) { const x = p.getX(i), y = p.getY(i), z = p.getZ(i), a = Math.atan2(z, x), k = 1 - 0.13 * (0.5 - 0.5 * Math.cos(a * 8)) ** 2; p.setXYZ(i, x * k, y * (0.82 - 0.16 * Math.exp(-(x * x + z * z) * 9)), z * k); } g.computeVertexNormals(); return g; })(),
    snow: lump(lathe([[0, 1], [0.12, 0.86], [0.34, 0.5], [0.72, 0.2], [1.02, 0.06], [1.04, -0.1], [0.86, -0.1], [0.7, 0]], 14, 9), 0.09, 3.2),
    crystal: flat(lathe([[0, 0], [0.8, 0.02], [1, 1.5], [0, 2.4]], 6, 3)),
    cloth: sheet(4, 2, (u, v) => [u - 0.5, v - 1, Math.sin(u * 9) * 0.06 * (1.2 - v)]),
    curtain: sheet(4, 2, (u, v) => { const w = 0.45 + 0.55 * v * v; return [u * w, v, Math.cos(u * 19) * 0.05]; }),
    gear: (() => { const s = new T.Shape(); for (let i = 0; i < 32; i++) { const a = i / 32 * TAU, r = i % 4 < 2 ? 1 : 0.8; s[i ? 'lineTo' : 'moveTo'](Math.cos(a) * r, Math.sin(a) * r); } return new T.ExtrudeGeometry(s, { depth: 0.16, bevelEnabled: false }); })(),
  };
  for (const k in S) S[k] = shape(S[k]);
  return S;
}

// ---------- merge pen ----------
const MAX_V = 60000;
export const B = {
  pos: new Float32Array(MAX_V * 3), nor: new Int8Array(MAX_V * 4), col: new Uint8Array(MAX_V * 4), fx: new Uint8Array(MAX_V * 4),
  piv: new Int16Array(MAX_V * 4), idx: new Uint16Array(MAX_V * 6), v: 0, i: 0,
};
const H = { pos: new Float32Array(30000), col: new Uint8Array(30000), v: 0 };
const colors = new Map();
export const C = (hex) => { let c = colors.get(hex); if (!c) colors.set(hex, c = new THREE.Color(hex)); return c; };
export const enc = (x) => Math.round(Math.sqrt(clamp(x, 0, 1)) * 255);      // sqrt coded: no banding in dark gradients
export const mixHex = (a, b, t) => '#' + C(a).clone().lerp(C(b), t).getHexString();
// Movement kinds, decoded in the vertex shader
export const ANIM = { sway: 0, spin: 1, swing: 2, breathe: 3, puff: 4, crawl: 5, orbit: 6, fall: 7, bob: 8 };

const m1 = new THREE.Matrix4(), m2 = new THREE.Matrix4(), nm = new THREE.Matrix3(), qt = new THREE.Quaternion(), eu = new THREE.Euler(), v1 = new THREE.Vector3(), v2 = new THREE.Vector3(), v3 = new THREE.Vector3();
const ZERO = [0, 0, 0];
const compose = (m, x, y, z, sx, sy, sz, r) => m.compose(v1.set(x, y, z), qt.setFromEuler(eu.set(r[0], r[1], r[2])), v2.set(sx, sy, sz));

// k(shape, x,y,z, size|[sx,sy,sz], bottomColour, topColour, {r:[rx,ry,rz], glow, sway, ph, shade})
// Local x follows the round trunk, y up, z outward. place = {th, y, r, max}
export function makePen(S, place, m = new THREE.Matrix4(), anim = null) {
  const { th, y: y0, r: r0, max = MAX_R, bend: bw = BEND } = place;
  const bend = (v) => { const a = th + v.x / bw, r = Math.min(max, r0 + v.z); return v.set(Math.sin(a) * r, y0 + v.y, Math.cos(a) * r); };
  function k(name, x, y, z, s, c0, c1 = c0, o = {}) {
    const p = S[name], A = C(c0), D = C(c1), sh = o.shade ?? 1, base = B.v, arr = typeof s !== 'number';
    if (B.v + p.n > MAX_V) return k;
    m2.multiplyMatrices(m, compose(m1, x, y, z, arr ? s[0] : s, arr ? s[1] : s, arr ? s[2] : s, o.r || ZERO));
    nm.getNormalMatrix(m2);
    const sway = Math.round(clamp(anim ? anim.amp : o.sway || 0, 0, 1) * 255), glow = Math.round((o.glow || 0) * 255), ph = Math.round((anim ? anim.ph : o.ph || 0) * 255) & 255, mode = anim ? anim.mode : 0;
    let cr = 0, cg = 0, cb = 0;
    for (let i = 0; i < p.n; i++) {
      const i3 = i * 3, q = B.v * 4, a3 = B.v * 3, t = p.v[i];
      v1.set(p.pos[i3], p.pos[i3 + 1], p.pos[i3 + 2]).applyMatrix4(m2);
      const a = th + v1.x / bw, sn = Math.sin(a), cs = Math.cos(a), r = Math.min(max, r0 + v1.z);
      B.pos[a3] = sn * r; B.pos[a3 + 1] = y0 + v1.y; B.pos[a3 + 2] = cs * r;
      v2.set(p.nor[i3], p.nor[i3 + 1], p.nor[i3 + 2]).applyMatrix3(nm).normalize();
      B.nor[q] = (v2.x * cs + v2.z * sn) * 127; B.nor[q + 1] = v2.y * 127; B.nor[q + 2] = (v2.z * cs - v2.x * sn) * 127;
      cr = lerp(A.r, D.r, t) * sh; cg = lerp(A.g, D.g, t) * sh; cb = lerp(A.b, D.b, t) * sh;
      B.col[q] = enc(cr); B.col[q + 1] = enc(cg); B.col[q + 2] = enc(cb); B.col[q + 3] = 255;
      B.fx[q] = sway; B.fx[q + 1] = glow; B.fx[q + 2] = ph; B.fx[q + 3] = mode;
      if (anim) { B.piv[q] = anim.p[0]; B.piv[q + 1] = anim.p[1]; B.piv[q + 2] = anim.p[2]; }
      B.v++;
    }
    for (const i of p.idx) B.idx[B.i++] = base + i;
    return k;
  }
  // child pen; an animated child turns/moves around its own origin
  k.at = (x, y, z, s = 1, r = ZERO) => makePen(S, place, m.clone().multiply(compose(new THREE.Matrix4(), x, y, z, s, s, s, r)), anim);
  k.anim = (mode, amp = 0.5, ph = 0) => { const p = bend(new THREE.Vector3().setFromMatrixPosition(m)); return makePen(S, place, m, { mode, amp, ph, p: [p.x * 1000, p.y * 1000, p.z * 1000] }); };
  k.halo = (x, y, z, r, hex, power = 0.4) => {
    const c = C(hex), n = 12, steps = [[0, 1], [0.28, 0.46], [0.6, 0.12], [1, 0]];
    v3.setFromMatrixScale(m); const sc = v3.x;
    const add = (u, w, p) => {
      if (H.v * 3 + 3 > H.pos.length) return;
      v1.set(x, y, z).applyMatrix4(m); v1.x += u * sc; v1.y += w * sc; const a = th + v1.x / bw, rr = Math.min(max, r0 + v1.z);
      H.pos.set([Math.sin(a) * rr, y0 + v1.y, Math.cos(a) * rr], H.v * 3); H.col.set([enc(c.r * p), enc(c.g * p), enc(c.b * p)], H.v * 3); H.v++;
    };
    for (let i = 0; i < n; i++) {
      const a = i / n * TAU, b = (i + 1) / n * TAU, ax = Math.cos(a) * r, ay = Math.sin(a) * r, bx = Math.cos(b) * r, by = Math.sin(b) * r;
      for (let j = 0; j < 3; j++) {
        const [u, p] = steps[j], [w, q] = steps[j + 1];
        add(ax * u, ay * u, p * power); add(ax * w, ay * w, q * power); add(bx * w, by * w, q * power);
        if (j) { add(ax * u, ay * u, p * power); add(bx * w, by * w, q * power); add(bx * u, by * u, p * power); }
      }
    }
    return k;
  };
  // tube through local points, r = number or function of t
  k.tube = (pts, r, c0, c1 = c0, o = {}) => {
    const n = o.seg || Math.max(4, pts.length * 2), sides = o.sides || 5, cv = new THREE.CatmullRomCurve3(pts.map((q) => new THREE.Vector3(...q)));
    const rad = typeof r === 'number' ? () => r : r, p = [], idx = [], P = new THREE.Vector3(), D = new THREE.Vector3(), X = new THREE.Vector3(), Y = new THREE.Vector3();
    for (let i = 0; i <= n; i++) {
      const t = i / n; cv.getPoint(t, P); cv.getTangent(t, D);
      X.set(-D.y, D.x, 0); if (X.lengthSq() < 1e-4) X.set(1, 0, 0); X.normalize(); Y.crossVectors(D, X).normalize();
      const R = rad(t);
      for (let j = 0; j <= sides; j++) { const a = j / sides * TAU, u = Math.cos(a) * R, w = Math.sin(a) * R; p.push(P.x + X.x * u + Y.x * w, P.y + X.y * u + Y.y * w, P.z + X.z * u + Y.z * w); }
    }
    for (let i = 0; i < n; i++) for (let j = 0; j < sides; j++) { const a = i * (sides + 1) + j, b = a + sides + 1; idx.push(a, a + 1, b + 1, a, b + 1, b); }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); g.setIndex(idx); g.computeVertexNormals();
    S._tube = shape(g); if (!o.grad) S._tube.v.fill(0.5);
    return k('_tube', 0, 0, 0, 1, c0, c1, o);
  };
  k.sheet = (nu, nv, f, c0, c1 = c0, o = {}) => { S._sheet = shape(sheet(nu, nv, f)); return k('_sheet', 0, 0, 0, 1, c0, c1, o); };
  return k;
}
// Sort triangles into angular sectors and store them twice in a row: one draw range then covers only the side facing the camera
export const SECTORS = 16;
export function sectorIndex(geo, idx, count, pos) {
  const n = count / 3, sec = new Uint8Array(n), first = new Uint32Array(SECTORS * 2 + 1), out = new Uint16Array(count * 2);
  for (let t = 0; t < n; t++) { const a = idx[t * 3] * 3, b = idx[t * 3 + 1] * 3, th = Math.atan2(pos[a] + pos[b], pos[a + 2] + pos[b + 2]); sec[t] = Math.floor((th / TAU + 1) * SECTORS) % SECTORS; first[sec[t] + 1]++; }
  for (let i = 0; i < SECTORS; i++) first[i + 1] += first[i];
  const fill = first.slice(0, SECTORS);
  for (let t = 0; t < n; t++) { const k = fill[sec[t]]++ * 3; out[k] = idx[t * 3]; out[k + 1] = idx[t * 3 + 1]; out[k + 2] = idx[t * 3 + 2]; }
  out.copyWithin(count, 0, count);
  for (let i = 0; i <= SECTORS; i++) first[SECTORS + i] = n + first[i];
  geo.setIndex(new THREE.BufferAttribute(out, 1)); geo.userData.first = first;
}
// Draw only `half` sectors to each side of angle th
export function faceCamera(geo, th, half) {
  const f = geo.userData.first; if (!f) return;
  const a = (((Math.round(th / TAU * SECTORS) - half) % SECTORS) + SECTORS) % SECTORS;
  geo.setDrawRange(f[a] * 3, (f[a + half * 2] - f[a]) * 3);
}
export function bakeDeco(sphereY, sphereR) {
  const at = (a, n, norm) => new THREE.BufferAttribute(a.slice(0, B.v * n), n, norm), deco = new THREE.BufferGeometry(), glow = new THREE.BufferGeometry();
  deco.setAttribute('position', at(B.pos, 3, false)); deco.setAttribute('normal', at(B.nor, 4, true)); deco.setAttribute('color', at(B.col, 4, true));
  deco.setAttribute('fx', at(B.fx, 4, false)); deco.setAttribute('piv', at(B.piv, 4, false));
  sectorIndex(deco, B.idx, B.i, B.pos);
  glow.setAttribute('position', new THREE.BufferAttribute(H.pos.slice(0, H.v * 3), 3)); glow.setAttribute('color', new THREE.BufferAttribute(H.col.slice(0, H.v * 3), 3, true));
  deco.boundingSphere = glow.boundingSphere = new THREE.Sphere(new THREE.Vector3(0, sphereY, 0), sphereR);
  B.v = B.i = H.v = 0; B.piv.fill(0);
  return { deco, glow };
}

// ---------- palettes ----------
const BARK = Object.fromEntries(SEASONS.map((s) => [s.id, s.bark]));
const SNOW = ['#c3d9f2', '#ffffff'];
export const STYLE = {
  bahar: { wall: [['#d9b99a', '#f6e6d0'], ['#d8a8a4', '#f3d3cc']], trim: '#7d5138', roof: [['#a94664', '#d9778f'], ['#3f7f78', '#6cb0a2'], ['#6f5aa8', '#9a86cf']], door: ['#3f8a7c', '#b84c68', '#4f74b0'], leaf: ['#5f9a40', '#7fb850', '#4c8538'], bloom: ['#f29dbd', '#f9c3d6', '#ee86ad', '#fff0f4'], lamp: '#ffc45a', cloth: ['#e88aa6', '#fff1e2', '#8fc4d8', '#f3cf72'], moss: ['#4d7a34', '#8bb85a'] },
  yaz: { wall: [['#b98a4c', '#e2bd78'], ['#c49a5a', '#ecd096']], trim: '#6b4524', roof: [['#a8772e', '#dcb35c'], ['#93702f', '#cfa654']], door: ['#2f8f86', '#d0702f', '#3a78b4'], leaf: ['#2f7a38', '#4c9c3e', '#6fb345'], bloom: ['#f0503c', '#f8a02c', '#ffd24a', '#f56f8c'], lamp: '#ffd060', cloth: ['#f0863c', '#38a8a8', '#f6d45a', '#e8566a'], moss: ['#356b2c', '#74a845'] },
  sonbahar: { wall: [['#a86a3c', '#d8a468'], ['#9c5a3c', '#cf9068']], trim: '#54301e', roof: [['#8a3424', '#c25a34'], ['#6d4426', '#a87440']], door: ['#8a3a2c', '#5f6a34', '#a8662a'], leaf: ['#cf6426', '#b23c28', '#d99a35', '#9c4a24'], bloom: ['#e8a030', '#d86a2c', '#c04a30'], lamp: '#ffb040', cloth: ['#b8472e', '#d99a40', '#7a7038', '#8a4a5a'], moss: ['#6d6430', '#b09a48'] },
  kis: { wall: [['#6f5a58', '#a08478'], ['#7f8fb0', '#b8c8e0']], trim: '#4c4458', roof: [['#4a6296', '#7a95c8'], ['#80405a', '#b06a80']], door: ['#a83c4c', '#3f6a9c', '#3f7a68'], leaf: ['#3f6f68', '#5a8f84', '#7fa8a0'], bloom: ['#c83c50', '#e86a74'], lamp: '#ffcf70', cloth: ['#c04458', '#f2f6ff', '#4a78b8', '#3f8a70'], moss: ['#b8cfec', '#f6fbff'] },
  yildiz: { wall: [['#4a3f8c', '#7d6cc8'], ['#54407e', '#8f70b8']], trim: '#c9a45c', roof: [['#3a2f8a', '#6a58d0'], ['#7a3a90', '#b468c8']], door: ['#7a48c0', '#3a7ab0', '#a84890'], leaf: ['#3f74b8', '#7a4cb8', '#4a9cb8'], bloom: ['#9ff4ff', '#ffb0f8', '#ffe9a0'], lamp: '#8feaff', cloth: ['#6a58d0', '#e8c868', '#b468c8', '#58b8d8'], moss: ['#3f3a98', '#7a6ae0'] },
};

// ---------- the world: helpers and scenes. ctx = {rng, season(y)} ----------
export function createWorld(rng) {
  const R = (a, b) => a + rng() * (b - a), pick = (a) => a[Math.floor(rng() * a.length)], chance = (p) => rng() < p;
  const st = (s) => STYLE[s];
  // ---- small stuff ----
  const leaf = (k, x, y, z, sz, rz, c, sway = 0.2) => k('leaf', x, y, z, sz, c, c, { r: [R(-0.5, 0.1), R(-0.5, 0.5), rz], sway, ph: rng(), shade: R(0.85, 1.12) });
  const bloom = (k, x, y, z, sz, c, mid = '#ffd46a', glow = 0) => { const r = [R(-0.4, 0.1), R(-0.4, 0.4), rng() * TAU]; k('flower', x, y, z, sz, c, c, { r, glow }); k('bead', x, y, z + sz * 0.12, [sz * 0.28, sz * 0.28, sz * 0.2], mid, mid, { glow }); };
  const foliage = (k, s, n, w, h, z = 0.12, size = 0.3) => { for (let i = 0; i < n; i++) { const a = rng() * TAU, q = Math.sqrt(rng()); leaf(k, Math.cos(a) * q * w, Math.sin(a) * q * h, z + (1 - q) * 0.12, size * R(0.8, 1.2), R(-1.4, 1.4), pick(st(s).leaf)); } };
  const planks = (k, x, y, z, w, h, d, c, n = 4) => { for (let i = 0; i < n; i++) k('box', x + (i - (n - 1) / 2) * w / n, y, z, [w / n * 0.93, h, d], mixHex(c, '#000000', 0.25), c, { shade: R(0.88, 1.1) }); };
  const ledge = (k, s, y, w, d = 0.62, h = 0.55) => {
    const b = BARK[s];
    k('corbel', 0, y, 0, [w, h, d], mixHex(b, '#000000', 0.45), mixHex(b, '#ffffff', 0.12));
    if (s === 'kis') k('moss', 0, y + 0.03, 0.06, [w * 0.96, 0.1, d * 0.92], ...SNOW); else k('moss', 0, y + 0.02, 0.03, [w * 0.93, 0.07, d * 0.92], ...st(s).moss);
  };
  const lantern = (k, s, x, y, z = 0.3, hang = 0.25) => {
    const c = st(s).lamp, l = k.at(x, y, z).anim(ANIM.swing, 0.12, rng());
    l('rod', 0, -hang / 2, 0, [0.012, hang, 0.012], '#3a2c28');
    l('drum', 0, -hang - 0.24, 0, [0.085, 0.2, 0.085], c, '#fff3c8', { glow: 1 });
    l('cone', 0, -hang - 0.0, 0, [0.14, 0.12, 0.14], '#4a3a34', '#7a6050'); l('drum', 0, -hang - 0.29, 0, [0.11, 0.05, 0.11], '#4a3a34', '#6a5244');
    for (const a of [-1, 1]) l('box', a * 0.075, -hang - 0.14, 0.04, [0.014, 0.2, 0.014], '#4a3a34');
    k.halo(x, y - hang - 0.14, z + 0.12, 0.75, c, 0.3);
  };
  const bracket = (k, s, x, y) => { k.tube([[x, y - 0.25, 0], [x, y - 0.05, 0.18], [x, y, 0.36]], (t) => 0.045 - t * 0.02, st(s).trim); lantern(k, s, x, y, 0.34, 0.16); };
  // Row of coloured bulbs or flags hanging between two points
  const garland = (k, s, x0, y0, x1, y1, z, kind = 'bulb', sag = 0.3) => {
    const pt = (t) => [lerp(x0, x1, t), lerp(y0, y1, t) - sag * 4 * t * (1 - t), z], n = Math.max(4, Math.round(Math.abs(x1 - x0) / 0.24));
    k.tube([0, 0.25, 0.5, 0.75, 1].map(pt), 0.014, '#4a3a34', '#4a3a34', { seg: 12, sides: 4 });
    for (let i = 0; i < n; i++) {
      const [x, y, zz] = pt((i + 0.5) / n), c = s === 'kis' ? ['#ff6a5a', '#ffd35a', '#6ae08a', '#6ab8ff'][i % 4] : s === 'yildiz' ? ['#7df9ff', '#ff9df4', '#ffe97d'][i % 3] : st(s).cloth[i % 4];
      if (kind === 'bulb') { k('orb', x, y - 0.06, zz, [0.05, 0.065, 0.05], c, c, { glow: 0.95, ph: i / n }); k('bead', x, y, zz, 0.028, '#3a3030'); } else if (kind === 'star') k('star', x, y - 0.08, zz, 0.09, c, c, { glow: 0.95, ph: i / n });
      else k('spike', x, y - 0.1, zz, [0.1, 0.2, 0.02], c, c, { r: [Math.PI, 0, 0], sway: 0.2, ph: i / n });
    }
    if (kind === 'bulb') k.halo((x0 + x1) / 2, (y0 + y1) / 2 - sag * 0.6, z + 0.1, Math.abs(x1 - x0) * 0.6, s === 'yildiz' ? '#8f8aff' : '#ffb870', 0.12);
  };
  const smoke = (k, x, y, z) => { for (let i = 0; i < 4; i++) k.at(x, y, z).anim(ANIM.puff, 0.5, i / 4 + rng() * 0.1)('orb', 0, 0, 0, 0.13, '#b9afb8', '#f0eae8'); };
  // ---- inhabitants (origin = neck height) ----
  const critter = (k, kind = pick(['mouse', 'bunny', 'fox', 'bear', 'hedgehog']), arm = true) => {
    const [c, belly] = { mouse: ['#a39aa8', '#e8dfe6'], bunny: ['#e6d3c0', '#fff6ec'], fox: ['#d8702e', '#fff0de'], bear: ['#8a5a3a', '#d8b08a'], hedgehog: ['#d9b48c', '#f6e4cc'], penguin: ['#3a4668', '#f6f9ff'], cat: ['#5a4a7c', '#d8c8f0'] }[kind], dk = mixHex(c, '#000000', 0.25);
    k('ball', 0, -0.3, 0, [0.2, 0.26, 0.17], dk, c); k('orb', 0, -0.3, 0.07, [0.13, 0.19, 0.12], belly);
    k('ball', 0, 0.08, 0.02, [0.22, 0.2, 0.19], c, mixHex(c, '#ffffff', 0.12));
    k('orb', 0, 0.02, 0.16, [0.11, 0.08, 0.09], belly); k(kind === 'penguin' ? 'spike' : 'bead', 0, 0.045, 0.255, kind === 'penguin' ? [0.045, 0.11, 0.045] : [0.032, 0.026, 0.026], kind === 'penguin' ? '#f0a030' : '#3a2028', undefined, { r: kind === 'penguin' ? [Math.PI / 2, 0, 0] : ZERO });
    for (const a of [-1, 1]) {
      k('orb', a * 0.085, 0.11, 0.175, [0.034, 0.045, 0.03], '#1c1420'); k('bead', a * 0.085 + 0.012, 0.13, 0.203, 0.012, '#ffffff', undefined, { glow: 0.6 });
      k('bead', a * 0.135, 0.045, 0.165, [0.035, 0.022, 0.015], '#f08a90');
      if (kind === 'mouse') { k('orb', a * 0.17, 0.26, 0, [0.12, 0.12, 0.045], dk, c); k('orb', a * 0.17, 0.26, 0.035, [0.08, 0.08, 0.02], '#f0a8b0'); }
      if (kind === 'bear') { k('orb', a * 0.15, 0.25, 0, [0.075, 0.075, 0.05], c); k('bead', a * 0.15, 0.25, 0.04, 0.04, belly); }
      if (kind === 'bunny') { k('orb', a * 0.09, 0.4, -0.02, [0.055, 0.22, 0.045], c, belly, { r: [0, 0, -a * 0.2] }); k('bead', a * 0.09, 0.4, 0.02, [0.03, 0.15, 0.02], '#f4b0b4', undefined, { r: [0, 0, -a * 0.2] }); }
      if (kind === 'fox' || kind === 'cat') { k('spike', a * 0.14, 0.29, 0, [0.075, 0.17, 0.05], c, dk, { r: [0, 0, -a * 0.25] }); }
    }
    if (kind === 'hedgehog') for (let i = 0; i < 11; i++) { const a = (i - 5) * 0.3; k('spike', Math.sin(a) * 0.23, 0.1 + Math.cos(a) * 0.2, -0.03, [0.05, 0.16, 0.05], '#6a4a34', '#a88a68', { r: [0, 0, -a] }); }
    if (arm) { const h = k.at(0.17, -0.17, 0.08).anim(ANIM.swing, 0.85, rng()); h('orb', 0.09, 0.12, 0.02, [0.05, 0.15, 0.05], dk, c, { r: [0, 0, -0.6] }); h('bead', 0.17, 0.24, 0.03, 0.055, belly); }
  };
  const owl = (k, c = '#8a6242') => {
    const b = k.anim(ANIM.breathe, 0.35, rng()), lt = mixHex(c, '#fff0d8', 0.6), dk = mixHex(c, '#000000', 0.3);
    b('ball', 0, 0.3, 0, [0.28, 0.36, 0.24], dk, c); b('orb', 0, 0.22, 0.12, [0.19, 0.24, 0.14], lt);
    for (let i = 0; i < 6; i++) b('shingle', (i % 3 - 1) * 0.1, 0.36 - Math.floor(i / 3) * 0.11, 0.24, [0.1, 0.1, 0.2], c, lt);
    for (const a of [-1, 1]) {
      b('orb', a * 0.11, 0.48, 0.17, [0.12, 0.12, 0.07], lt); b('arch', a * 0.11, 0.49, 0.245, [0.065, -0.05, 0.05], '#3a241c'); b('spike', a * 0.17, 0.66, 0.02, [0.07, 0.2, 0.05], c, dk, { r: [0, 0, -a * 0.4] });
      b('orb', a * 0.27, 0.28, 0.02, [0.08, 0.25, 0.17], dk, c, { r: [0, 0, a * 0.15] }); b('bead', a * 0.09, -0.04, 0.16, [0.06, 0.04, 0.08], '#e0963c');
    }
    b('spike', 0, 0.42, 0.26, [0.04, 0.09, 0.05], '#e0963c', undefined, { r: [Math.PI, 0, 0] });
  };
  const ladybird = (k, x, y, z = 0.05) => {
    const l = k.at(x, y, z).anim(ANIM.orbit, 0.35, rng());
    l('dome', 0, 0, 0, [0.1, 0.085, 0.12], '#c02a2a', '#ff6a50', { r: [Math.PI / 2, 0, 0] }); l('orb', 0, 0.12, 0.02, [0.055, 0.045, 0.05], '#2a1c24');
    for (const [a, b] of [[-0.045, 0.03], [0.045, 0.03], [-0.045, -0.05], [0.045, -0.05]]) l('bead', a, b, 0.07, 0.02, '#2a1c24'); l('box', 0, 0, 0.055, [0.01, 0.2, 0.06], '#2a1c24');
  };
  const snail = (k, c = pick(['#c8763c', '#b85a78', '#5f8aa8'])) => {
    const s = k.anim(ANIM.crawl, 0.3, rng()), b = '#d8b488';
    s.tube([[-0.36, 0.03, 0.12], [-0.1, 0.06, 0.12], [0.18, 0.07, 0.12], [0.3, 0.2, 0.13], [0.34, 0.31, 0.14]], (t) => 0.035 + 0.06 * Math.sin(Math.min(1, t * 1.15) * 3), '#b08a60', b);
    s('orb', 0.35, 0.33, 0.14, 0.085, b); for (const a of [-1, 1]) { s('rod', 0.37 + a * 0.035, 0.45, 0.15, [0.012, 0.16, 0.012], b, b, { r: [0, 0, -0.2 - a * 0.2] }); s('bead', 0.385 + a * 0.05, 0.53, 0.15, 0.028, '#2a2028'); }
    s('ball', -0.05, 0.28, 0.12, [0.23, 0.23, 0.14], mixHex(c, '#000000', 0.3), c); for (const [q, z] of [[0.17, 0.2], [0.11, 0.235], [0.05, 0.25]]) s('loop', -0.05, 0.28, z, [q, q, 0.12], mixHex(c, '#ffffff', 0.35));
  };
  const bee = (k, x, y, z, amp = 0.6) => {
    const b = k.at(x, y, z).anim(ANIM.orbit, amp, rng());
    b('orb', 0, 0, 0, [0.075, 0.11, 0.075], '#f0a820', '#ffd85a'); for (const a of [-0.03, 0.035]) b('loop', 0, a, 0, [0.07, 0.07, 0.09], '#3a2418', undefined, { r: [Math.PI / 2, 0, 0] });
    for (const a of [-1, 1]) b('orb', a * 0.1, 0.03, 0.05, [0.08, 0.045, 0.012], '#e8f6ff', '#ffffff', { r: [0, 0, a * 0.4], glow: 0.4 }); b('bead', 0, 0.11, 0.01, 0.05, '#3a2418');
  };
  // ---- building blocks ----
  const pane = (k, w, h, c0 = '#ff9438', c1 = '#ffd680', shape = 'disc') => k(shape, 0, 0, 0.005, [w, h, 1], c0, c1, { glow: 0.95 });
  const curtains = (k, w, h, c) => { for (const a of [-1, 1]) k('curtain', a * w * 0.93, -h * 0.55, 0.025, [-a * w * 0.72, h * 1.35, 0.3 * -a], mixHex(c, '#000000', 0.2), c); };
  // window styles: round | arch | square; o.who = inhabitant
  const windowAt = (k, s, w, o = {}) => {
    const kind = o.kind || pick(['round', 'arch', 'square']), h = o.h || w * 1.15, t = st(s).trim, lt = mixHex(t, '#ffffff', 0.25);
    if (kind === 'round') { pane(k, w, h); k('hoop', 0, 0, 0.02, [w * 1.04, h * 1.04, 0.45], t, lt); }
    if (kind === 'arch') { k('box', 0, -h * 0.38, -0.02, [w * 2, h * 1.1, 0.045], '#ff9438', '#ffb75c', { glow: 0.95 }); k('half', 0, h * 0.16, 0.004, [w, h * 0.72, 1], '#ffb75c', '#ffd680', { glow: 0.95 }); k('arch', 0, h * 0.16, 0.02, [w * 1.05, h * 0.76, 0.45], t, lt); for (const a of [-1, 1]) k('rbox', a * w * 1.05, -h * 0.4, 0.02, [w * 0.32, h * 1.2, 0.13], t, lt); }
    if (kind === 'square') { k('box', 0, 0, -0.02, [w * 2, h * 1.8, 0.045], '#ff9438', '#ffd680', { glow: 0.95 }); for (const a of [-1, 1]) { k('rbox', a * w * 1.04, 0, 0.02, [w * 0.28, h * 2.1, 0.13], t, lt); k('rbox', 0, a * h * 0.94, 0.02, [w * 2.4, w * 0.28, 0.13], t, lt); } }
    if (o.curtain !== false && w > 0.2) curtains(k, w, h, o.cloth || pick(st(s).cloth));
    if (o.who) critter(k.at(0, -h * 0.25, 0.05, w * 2.3), o.who);
    else { k('box', 0, 0, 0.03, [w * 0.11, h * 1.8, 0.035], t, lt); k('box', 0, 0, 0.03, [w * 1.9, w * 0.11, 0.035], lt); }
    if (o.shutters) for (const a of [-1, 1]) planks(k, a * w * 1.65, -0.02, 0, w * 0.85, h * 1.8, 0.05, o.shutters, 3);
    k('rbox', 0, -h * 1.08, 0.08, [w * 2.7, w * 0.26, 0.24], t, lt);
    if (o.box !== false) {
      k('rbox', 0, -h * 1.08 + w * 0.1, 0.13, [w * 2.2, w * 0.45, 0.2], mixHex(t, '#c06a40', 0.4), mixHex(t, '#e89a60', 0.5));
      if (s === 'kis') k('moss', 0, -h * 1.08 + w * 0.35, 0.13, [w * 1.15, w * 0.16, 0.12], ...SNOW);
      else for (let i = 0; i < 6; i++) { const x = (i - 2.5) * w * 0.4; leaf(k, x, -h * 1.08 + w * 0.62, 0.17, w * 0.6, R(-0.6, 0.6) + Math.PI * (i % 2), pick(st(s).leaf), 0.1); if (i % 2) bloom(k, x, -h * 1.08 + w * 0.55, 0.24, w * 0.27, pick(st(s).bloom), '#ffd46a', s === 'yildiz' ? 0.6 : 0); }
    }
    k.halo(0, 0, 0.16, w * 3, '#ff9a40', 0.17);
  };
  const doorAt = (k, s, w = 0.26, h = 0.62, c = pick(st(s).door), round = chance(0.4)) => {   // origin = middle of the threshold
    const t = st(s).trim, lt = mixHex(t, '#ffffff', 0.22), y = h - w;
    if (round) {
      k('disc', 0, h * 0.5, 0.03, [h * 0.5, h * 0.5, 1], mixHex(c, '#000000', 0.3), c); for (let i = -2; i <= 2; i++) k('box', i * h * 0.18, h * 0.5, 0.032, [0.012, h * 0.96 * Math.sqrt(1 - (i * 0.36) ** 2), 0.02], mixHex(c, '#000000', 0.45));
      k('hoop', 0, h * 0.5, 0.03, [h * 0.53, h * 0.53, 0.5], t, lt); k('disc', 0, h * 0.62, 0.05, h * 0.14, '#ffa040', '#ffe08a', { glow: 0.95 }); k('loop', 0, h * 0.62, 0.05, h * 0.15, lt); k('orb', h * 0.3, h * 0.45, 0.07, 0.035, '#d8a030', '#ffe890');
    } else {
      k('half', 0, y, 0.03, [w, w, 1], mixHex(c, '#ffffff', 0.05), mixHex(c, '#ffffff', 0.12)); planks(k, 0, y / 2, 0.01, w * 2, y, 0.04, c, 4);
      k('arch', 0, y, 0.03, [w * 1.12, w * 1.12, 0.55], lt); for (const a of [-1, 1]) k('rbox', a * w * 1.12, y / 2, 0.03, [w * 0.34, y, 0.15], t, lt);
      k('half', 0, y + 0.02, 0.045, [w * 0.55, w * 0.55, 1], '#ffa040', '#ffe08a', { glow: 0.95 }); k('box', 0, y + w * 0.27, 0.055, [0.022, w * 0.55, 0.02], lt);
      for (const a of [0.25, 0.72]) k('box', -w * 0.35, y * a, 0.04, [w * 1.1, 0.03, 0.02], '#3c3036'); k('orb', w * 0.68, y * 0.5, 0.07, 0.035, '#d8a030', '#ffe890');
    }
    k('rbox', 0, -0.03, 0.12, [w * 2.8, 0.09, 0.34], '#7f746c', '#bdb0a4'); k('rbox', 0, -0.1, 0.17, [w * 3.4, 0.09, 0.4], '#6f655e', '#a89c92');
  };
  // Swooping cone roof covered in rows of shingles; hugs the trunk (flattened in z)
  const roof = (k, s, y, w, h, o = {}) => {
    const cols = o.cols || pick(st(s).roof), kind = o.kind || (s === 'yaz' ? 'straw' : 'shingle'), rows = kind === 'straw' ? 4 : Math.max(4, Math.round(h * 5.2)), lean = o.lean ?? R(-0.14, 0.14), d = (o.d || 0.62) / w;
    const prof = (t) => w * (0.02 + 0.98 * Math.pow(1 - t, 1.45)), bendX = (t) => lean * t * t;
    k('cone', lean * 0.3, y + h * 0.36, 0, [w * 0.8, h * 0.95, w * 0.8 * d], mixHex(cols[0], '#000000', 0.55), mixHex(cols[0], '#000000', 0.3));
    for (let i = rows - 1; i >= 0; i--) {
      const t = (i + 0.85) / (rows + 0.5), r = prof(t), step = kind === 'straw' ? 0.17 : 0.2, n = Math.max(3, Math.round(r * 3 / step)), len = h / rows * (kind === 'straw' ? 2 : 1.55), slope = Math.atan2(prof(Math.max(0, t - 0.15)) - r, 0.15 * h);
      for (let j = 0; j < n; j++) {
        const a = ((j + (i % 2) * 0.5 + 0.25) / n - 0.5) * Math.PI * 1.05, c = mixHex(cols[0], cols[1], clamp(R(0.1, 0.75) + t * 0.3, 0, 1));
        k(kind, Math.sin(a) * r + bendX(t), y + h * t, Math.cos(a) * r * d + 0.02, [Math.PI * r / n * 1.12, len, 0.42], mixHex(c, '#ffffff', 0.1), mixHex(c, '#000000', 0.4), { r: [-slope * 0.85 * Math.cos(a), a * 0.8, slope * 0.85 * Math.sin(a) * 0.9] });
      }
    }
    k('orb', bendX(1), y + h * 0.98, 0.02, [0.07, 0.1, 0.07], cols[0], cols[1]);
    if (s === 'kis') {
      k('snow', lean * 0.4, y + h * 0.24, 0.02, [w * 0.86, h * 0.86, w * 0.86 * d], ...SNOW);
      for (let i = -3; i <= 3; i++) { const a = i * 0.38, l = R(0.12, 0.3); k('spike', Math.sin(a) * w * 0.98, y + h * 0.03 - l / 2, Math.cos(a) * w * d, [0.035, l, 0.035], '#f4fbff', '#9accee', { r: [Math.PI, 0, 0], glow: 0.2 }); }
    }
    return { tip: [bendX(1), y + h] };
  };
  const chimney = (k, s, x, y, h = 0.5) => {
    k('rbox', x, y + h / 2, 0.16, [0.2, h, 0.2], '#8a5f50', '#b98a74'); k('rbox', x, y + h, 0.16, [0.28, 0.09, 0.27], '#6f4c42', '#a07a68');
    for (let i = 0; i < 4; i++) k('box', x + R(-0.05, 0.05), y + h * (0.15 + i * 0.2), 0.262, [0.09, 0.05, 0.02], '#d0a488', undefined, { shade: R(0.75, 1.05) });
    if (s === 'kis') k('moss', x, y + h + 0.05, 0.16, [0.16, 0.06, 0.15], ...SNOW); smoke(k, x, y + h + 0.08, 0.18);
  };
  const balcony = (k, s, y, w, z = 0.5) => {
    const t = st(s).trim, lt = mixHex(t, '#ffffff', 0.25), n = Math.round(w / 0.2);
    k('drum', 0, y - 0.1, 0, [w, 0.1, z], t, lt); for (const a of [-0.6, 0.6]) k.tube([[a * w, y - 0.55, 0], [a * w, y - 0.3, z * 0.3], [a * w * 0.96, y - 0.08, z * 0.6]], 0.045, t, lt);
    const pts = []; for (let i = 0; i <= n; i++) { const a = (i / n - 0.5) * Math.PI, x = Math.sin(a) * w * 0.94, zz = Math.cos(a) * z * 0.94; pts.push([x, y + 0.32, zz]); k('rod', x, y + 0.16, zz, [0.025, 0.32, 0.025], t, lt); }
    k.tube(pts, 0.035, lt, lt, { seg: 14 });
    if (s === 'kis') k.tube(pts.map(([x, a, b]) => [x, a + 0.04, b]), 0.035, SNOW[1], SNOW[1], { seg: 14, sides: 5 });
  };
  const ladder = (k, x, y0, y1, w = 0.17, z = 0.16) => { const c = '#a8804c'; for (const a of [-1, 1]) k('rod', x + a * w, (y0 + y1) / 2, z, [0.026, y1 - y0, 0.026], c, '#d0a868'); for (let y = y0 + 0.12; y < y1; y += 0.22) k('rod', x, y, z + 0.015, [0.022, w * 2.2, 0.022], c, '#d8b478', { r: [0, 0, Math.PI / 2 + R(-0.06, 0.06)] }); };
  // Half-round cottage body on a ledge, front depth d. Returns z of the wall at x
  const body = (k, s, w, h, d, cols, y = 0) => { k('drum', 0, y, 0, [w, h, d], cols[0], cols[1]); return (x) => d * Math.sqrt(Math.max(0, 1 - (x / w) ** 2)); };
  const footing = (k, w, d, y = 0) => { for (let i = 0; i < 9; i++) { const a = (i / 8 - 0.5) * 2.7; k('rock', Math.sin(a) * w, y + R(0.02, 0.07), Math.cos(a) * d, [R(0.1, 0.15), R(0.07, 0.11), 0.08], '#6f6862', '#b8aca0', { r: [0, 0, R(-0.4, 0.4)] }); } };
  const turn = (zAt, x, w, d) => Math.atan2(x * d * d, w * w * zAt(x) + 1e-3) * 0.8;     // facing of the wall at x
  const mushroom = (k, x, y, z, s, c0, c1, glow = 0) => { k.tube([[x, y, z], [x + 0.04 * s, y + 0.2 * s, z], [x, y + 0.42 * s, z]], (t) => (0.12 - 0.05 * t) * s, '#d8c4ac', '#fff2e0', { grad: 1, sides: 7 }); k('cap', x, y + 0.42 * s, z, [0.32 * s, 0.4 * s, 0.32 * s], c1, c0, { glow }); for (const [a, b, q] of [[-0.12, 0.52, 0.2], [0.1, 0.56, 0.17], [0, 0.47, 0.28], [0.2, 0.46, 0.18]]) k('bead', x + a * s, y + b * s, z + q * s * 0.9, 0.045 * s, '#fff6ea', undefined, { glow: glow * 0.9 }); };
  const barrel = (k, x, y, z, s, c = '#9a6236') => { k('ball', x, y + 0.2 * s, z, [0.17 * s, 0.26 * s, 0.17 * s], mixHex(c, '#000000', 0.35), c); for (const a of [0.08, 0.32]) k('loop', x, y + a * s, z, [0.15 * s, 0.15 * s, 0.14 * s], '#4c4650', undefined, { r: [Math.PI / 2, 0, 0] }); k('disc', x, y + 0.4 * s, z, 0.1 * s, '#c89058', undefined, { r: [-Math.PI / 2, 0, 0] }); };
  const book = (k, x, y, z, h, c) => { k('box', x, y + h / 2, z, [0.06, h, 0.14], mixHex(c, '#000000', 0.2), c); k('box', x, y + h * 0.78, z + 0.072, [0.062, 0.02, 0.006], '#e8c870'); };
  const hollow = (k, s, w, h, c0 = '#2a1610', c1 = '#5a3018', glow = 0.6) => {   // carved niche with a thick bark lip
    const b = BARK[s]; k('disc', 0, 0, 0.02, [w, h, 1], c1, c0, { glow }); k('hoop', 0, 0, 0.05, [w * 1.08, h * 1.08, 1.25], mixHex(b, '#000000', 0.3), mixHex(b, '#ffffff', 0.18));
    if (s === 'kis') k('arch', 0, h * 0.06, 0.14, [w * 1.08, h * 1.08, 0.7], ...SNOW); else for (let i = 0; i < 4; i++) k('moss', R(-0.8, 0.8) * w, h * R(0.92, 1.1) * (1 - Math.abs(i - 1.5) * 0.08), 0.12, [0.16, 0.07, 0.09], ...st(s).moss);
  };
  const water = (k, x, y0, y1, w, z) => {                   // falling stream: a glossy sheet with drops running down
    k.sheet(4, 6, (u, v) => [x + (u - 0.5) * w * (1.25 - 0.3 * v), lerp(y0, y1, v), z + 0.05 * Math.cos((u - 0.5) * 3) - 0.1 * v * v], '#5fb4dc', '#a8e2f4', { glow: 0.25 });
    const len = y1 - y0; for (let i = 0; i < 9; i++) k.at(x + R(-0.42, 0.42) * w, y1, z + 0.06).anim(ANIM.fall, clamp(len / 4, 0, 1), rng())('orb', 0, 0, 0, [0.035, 0.16, 0.025], '#dff6ff', '#ffffff', { glow: 0.5 });
    for (let i = 0; i < 5; i++) k.at(x + R(-0.6, 0.6) * w, y0, z + 0.08).anim(ANIM.breathe, 1, rng())('orb', 0, 0, 0, R(0.07, 0.12), '#cfeefa', '#ffffff', { glow: 0.35 });
  };
  const barkBranch = (k, s, d, len = 0.7) => { const b = BARK[s]; k.tube([[0, 0, -0.1], [d * len * 0.4, 0.1, 0.28], [d * len * 0.8, 0.16, 0.42], [d * len * 1.15, 0.3, 0.46]], (t) => 0.13 * (1 - t * 0.7), mixHex(b, '#000000', 0.2), mixHex(b, '#ffffff', 0.12), { sides: 8, seg: 9 }); return [d * len * 0.75, 0.24, 0.42]; };

  // ---------- scenes. L: about 2.2 wide, M: about 1.5, S: about 1. Origin in the middle. ----------
  const cottage = (k, s, o = {}) => {
    const w = o.w || R(0.66, 0.8), h = R(0.8, 0.98), d = 0.46, cols = o.cols || pick(st(s).wall), y = -0.85, side = pick([-1, 1]);
    ledge(k, s, y, w * 1.35, 0.68, 0.6);
    const z = body(k, s, w, h, d, cols, y), at = (x, yy, sc = 1) => k.at(x, y + yy, z(x) - 0.01, sc, [0, turn(z, x, w, d), 0]);
    footing(k, w, d, y);
    const t = st(s).trim; for (const x of [-0.93, 0, 0.93]) if (x || !o.plain) { const p = at(x * w, h * 0.5); if (x) p('rbox', 0, 0, 0, [0.08, h, 0.08], t, mixHex(t, '#ffffff', 0.2)); }
    k.tube([-1.5, -0.8, 0, 0.8, 1.5].map((a) => [Math.sin(a) * w * 1.01, y + h - 0.05, Math.cos(a) * d * 1.02]), 0.045, mixHex(t, '#ffffff', 0.15));
    doorAt(at(side * w * 0.4, 0.05), s, 0.17, 0.56); windowAt(at(-side * w * 0.42, h * 0.55), s, 0.16, { who: o.who, kind: o.win, shutters: chance(0.5) ? pick(st(s).door) : null });
    const r = roof(k, s, y + h - 0.04, w * 1.3, R(0.95, 1.2), o.roof); chimney(k, s, -side * w * 0.72, y + h + 0.22, 0.5);
    const dorm = k.at(side * 0.05, y + h + 0.42, 0.42); dorm('ball', 0, 0, -0.08, [0.2, 0.2, 0.18], cols[0], cols[1]); dorm('disc', 0, 0, 0.105, 0.12, '#ff9c40', '#ffe08a', { glow: 0.95 }); dorm('loop', 0, 0, 0.1, 0.13, t); dorm.halo(0, 0, 0.14, 0.4, '#ff9a40', 0.25);
    bracket(k, s, side * w * 1.25, y + h * 0.85);
    if (o.extra) o.extra(k, y, h, w, r.tip, side);
    return { y, h, w };
  };
  const bridge = (k, s) => {                                // two small doors joined by a sagging rope bridge
    const w = 1.05, y = (x) => -0.45 - 0.22 * (1 - (x / w) ** 2), t = '#8a6238';
    for (const a of [-1, 1]) { const c = k.at(a * 1.02, -0.4 + a * 0.02, 0); ledge(c, s, 0, 0.36, 0.55, 0.4); doorAt(c.at(0, 0.03, 0.1), s, 0.19, 0.6); c('rod', -a * 0.27, 0.3, 0.44, [0.035, 0.62, 0.035], t, '#b88a54'); c('bead', -a * 0.27, 0.62, 0.44, 0.05, '#d8a860'); roof(c.at(0, 0, 0), s, 0.68, 0.36, 0.4, { d: 0.42, lean: 0 }); }
    for (let i = 0; i < 11; i++) { const x = (i / 10 - 0.5) * 1.5; k('box', x, y(x) + 0.05, 0.42, [0.12, 0.045, 0.32], '#7a5630', '#b98c54', { shade: R(0.85, 1.1), r: [0, 0, -x * 0.3] }); }
    for (const z of [0.58, 0.28]) k.tube([-0.76, -0.4, 0, 0.4, 0.76].map((x) => [x, y(x) + 0.4 + 0.08 * (x / w) ** 2, z]), 0.022, '#c8a878', '#c8a878', { seg: 10, sides: 5 });
    for (let i = 0; i < 6; i++) { const x = (i / 5 - 0.5) * 1.4; k('rod', x, y(x) + 0.23, 0.58, [0.012, 0.36, 0.012], '#c8a878'); }
    garland(k, s, -0.72, 0.42, 0.72, 0.42, 0.45, s === 'kis' ? 'bulb' : s === 'yildiz' ? 'star' : 'flag', 0.16);
    const c = k.at(R(-0.3, 0.3), -0.02, 0.42, 0.85); critter(c.anim(ANIM.bob, 0.25, rng()), s === 'kis' ? 'penguin' : undefined, false);
  };
  const laundry = (k, s) => {
    const w = 1, wear = ['shirt', 'sock', 'towel', 'pants', 'sock2'];
    for (const a of [-1, 1]) { k.tube([[a * w, -0.1, 0], [a * w, 0.3, 0.3], [a * w * 0.98, 0.5, 0.42]], 0.045, st(s).trim); k('orb', a * w * 0.98, 0.52, 0.42, 0.06, '#c89a5c'); }
    const line = (x) => 0.46 - 0.1 * (1 - x * x); k.tube([-0.98, -0.5, 0, 0.5, 0.98].map((x) => [x, line(x), 0.42]), 0.013, '#e8dcc8', '#e8dcc8', { sides: 4, seg: 10 });
    wear.forEach((q, i) => {
      const x = (i - 2) * 0.36, c = pick(st(s).cloth), p = k.at(x, line(x), 0.43).anim(ANIM.swing, 0.14, i * 0.17), dk = mixHex(c, '#000000', 0.25);
      if (q === 'shirt') { p('cloth', 0, 0, 0, [0.26, 0.38, 0.6], dk, c); for (const a of [-1, 1]) p('cloth', a * 0.17, -0.02, 0, [0.13, 0.15, 0.4], dk, c, { r: [0, 0, a * 0.5] }); } else if (q === 'pants') { p('cloth', 0, 0, 0, [0.24, 0.12, 0.5], c); for (const a of [-1, 1]) p('cloth', a * 0.065, -0.1, 0, [0.11, 0.28, 0.4], dk, c); } else if (q === 'towel') { p('cloth', 0, 0, 0, [0.3, 0.5, 0.8], dk, c); p('box', 0, -0.4, 0.02, [0.3, 0.04, 0.05], '#fff6ea'); } else { p('orb', 0, -0.13, 0, [0.055, 0.14, 0.04], dk, c); p('orb', 0.05, -0.25, 0, [0.1, 0.055, 0.045], dk, c); p('loop', 0, -0.03, 0, [0.05, 0.03, 0.12], '#ffffff'); }
      p('box', 0, 0.01, 0.02, [0.025, 0.08, 0.025], '#d8a860');
    });
    const c = k.at(0.1, -0.62, 0); ledge(c, s, 0, 0.5, 0.5, 0.35); c('drum', -0.12, 0.04, 0.28, [0.17, 0.2, 0.15], '#a8763c', '#d8a860'); c('loop', -0.12, 0.23, 0.28, [0.17, 0.15, 0.16], '#8a5c2c', undefined, { r: [Math.PI / 2, 0, 0] }); for (let i = 0; i < 3; i++) c('moss', -0.2 + i * 0.08, 0.25, 0.28, 0.08, pick(st(s).cloth)); if (s === 'yaz' || s === 'bahar') critter(c.at(0.25, 0.42, 0.28, 0.72), 'mouse');
  };
  const signpost = (k, s) => {
    ledge(k, s, -0.55, 0.42, 0.55, 0.4); k('stick', 0, 0, 0.32, [0.06, 1.15, 0.06], '#6a4a30', '#a87c50');
    [[0.36, 1], [0.08, -1], [-0.17, 1]].forEach(([y, d], i) => { const p = k.at(d * 0.1, y, 0.39, 1, [0, 0, R(-0.1, 0.1)]), c = mixHex(pick(st(s).door), '#e8c898', 0.45); p('rbox', 0, 0, 0, [0.56, 0.2, 0.06], mixHex(c, '#000000', 0.3), c); p('spike', d * 0.33, 0, 0, [0.1, 0.14, 0.03], c, undefined, { r: [0, 0, -d * Math.PI / 2] }); for (let j = 0; j < 3; j++) p('box', -0.15 + j * 0.13, R(-0.01, 0.01), 0.035, [0.08, 0.035, 0.01], '#4a3226'); });
    if (s === 'kis') k('moss', 0, 0.6, 0.32, [0.12, 0.08, 0.12], ...SNOW); else foliage(k.at(0, -0.45, 0.3), s, 7, 0.32, 0.1, 0.1, 0.22); snail(k.at(-0.12, -0.5, 0.36, 0.6));
  };
  const birdhouse = (k, s, x = 0, y = 0, c = pick(st(s).door)) => {
    const p = k.at(x, y, 0.3); k.tube([[x, y - 0.32, -0.05], [x, y - 0.3, 0.2], [x, y - 0.18, 0.3]], 0.05, st(s).trim);
    p('rbox', 0, 0, 0, [0.36, 0.38, 0.32], mixHex(c, '#000000', 0.25), c); for (const a of [-1, 1]) for (let i = 0; i < 3; i++) p('rbox', a * (0.07 + i * 0.085), 0.3 - i * 0.065, 0, [0.13, 0.045, 0.42], pick(st(s).roof)[1], undefined, { r: [0, 0, -a * 0.65] });
    p('disc', 0, 0.03, 0.166, 0.085, '#2a1814'); p('loop', 0, 0.03, 0.165, 0.09, '#f0d8a8'); p('rod', 0, -0.1, 0.2, [0.016, 0.12, 0.016], '#c89a5c', undefined, { r: [Math.PI / 2, 0, 0] });
    if (s === 'kis') p('moss', 0, 0.36, 0, [0.22, 0.09, 0.2], ...SNOW);
    if (chance(0.7)) { const b = p.at(0, 0.02, 0.19).anim(ANIM.bob, 0.2, rng()), q = pick(['#4f9ad0', '#e8703c', '#f0c040']); b('orb', 0, 0, 0, [0.075, 0.08, 0.07], q); b('spike', 0, -0.005, 0.085, [0.022, 0.06, 0.022], '#f0a030', undefined, { r: [Math.PI / 2, 0, 0] }); for (const a of [-1, 1]) b('bead', a * 0.035, 0.03, 0.055, 0.014, '#1c1420'); }
  };
  const mushLamps = (k, s) => { const [a, b] = { bahar: ['#c86a78', '#ffd0b0'], yaz: ['#d08a30', '#ffe8a0'], sonbahar: ['#a8482c', '#ffb868'], kis: ['#5a78b8', '#d0ecff'], yildiz: ['#5a48d0', '#7ff0ff'] }[s]; ledge(k, s, -0.45, 0.62, 0.55, 0.4); const g = s === 'yildiz' ? 0.55 : 0.25; mushroom(k, -0.12, -0.42, 0.26, 1.35, a, b, g); mushroom(k, 0.28, -0.42, 0.3, 0.85, a, b, g); mushroom(k, -0.46, -0.42, 0.24, 0.62, a, b, g); k.halo(-0.1, 0.05, 0.4, 0.9, b, 0.3); if (s !== 'kis') ladybird(k, 0.3, -0.62, 0.42); };
  const knothole = (k, s, who) => { const kind = who || pick({ kis: ['penguin', 'bunny', 'fox'], yildiz: ['cat', 'fox', 'mouse'] }[s] || ['mouse', 'bunny', 'hedgehog', 'fox']); hollow(k, s, 0.42, 0.5, '#ffb050', '#c05a20', 0.75); critter(k.at(0, -0.08, 0.16, 1.15), kind); k('rbox', 0, -0.52, 0.2, [0.95, 0.12, 0.34], st(s).trim, mixHex(st(s).trim, '#ffffff', 0.25)); if (s === 'kis') k('moss', 0.3, -0.45, 0.24, [0.2, 0.05, 0.12], ...SNOW); else for (let i = 0; i < 4; i++) bloom(k, -0.4 + i * 0.27, -0.44, 0.34, 0.09, pick(st(s).bloom)); k.halo(0, 0, 0.25, 0.9, '#ff9a40', 0.28); };
  const owlBranch = (k, s) => { const d = pick([-1, 1]), p = barkBranch(k.at(-d * 0.35, -0.45, 0), s, d); owl(k.at(-d * 0.35 + p[0] * 0.72, -0.45 + p[1], 0.38), { kis: '#b8c0d8', yildiz: '#6a58b0', bahar: '#a07050' }[s]); foliage(k.at(d * 0.45, -0.1, 0.35), s, 7, 0.25, 0.2, 0.05, 0.26); if (s === 'kis') k('moss', d * 0.1, -0.28, 0.38, [0.35, 0.06, 0.12], ...SNOW); const c = s === 'yildiz' ? '#ffe97d' : '#fff6e0'; for (let i = 0; i < 3; i++) { const z = k.at(d * 0.1 + 0.3, 0.45, 0.45).anim(ANIM.puff, 0.55, i / 3), q = 0.09; z('box', 0, q, 0, [q * 2, 0.035, 0.03], c, c, { glow: 0.6 }); z('box', 0, 0, 0, [q * 2.3, 0.035, 0.03], c, c, { glow: 0.6, r: [0, 0, 0.8] }); z('box', 0, -q, 0, [q * 2, 0.035, 0.03], c, c, { glow: 0.6 }); } };
  const waterMill = (k, s) => {
    const frozen = s === 'kis'; water(k, -0.62, -1.05, 1.0, 0.36, 0.34); k('corbel', -0.62, 1.05, 0.1, [0.4, 0.35, 0.42], mixHex(BARK[s], '#000000', 0.35), BARK[s]);
    ledge(k, s, -0.6, 0.72, 0.6, 0.5); const c = k.at(0.42, -0.58, 0), z = body(c, s, 0.45, 0.75, 0.42, st(s).wall[0]); footing(c, 0.45, 0.42); doorAt(c.at(0.1, 0.03, z(0.1)), s, 0.15, 0.5); roof(c, s, 0.7, 0.62, 0.8, { d: 0.6 }); windowAt(c.at(0.02, 0.9, 0.45), s, 0.09, { kind: 'round', box: false, curtain: false });
    const w = k.at(-0.36, -0.42, 0.52).anim(ANIM.spin, frozen ? 0.05 : 0.35, 0), t = '#8a5c34'; w('hoop', 0, 0, 0, [0.46, 0.46, 0.5], t, '#b88850'); w('loop', 0, 0, 0, [0.2, 0.2, 0.5], t); for (let i = 0; i < 8; i++) { const a = i / 8 * TAU; w('box', Math.cos(a) * 0.24, Math.sin(a) * 0.24, 0, [0.44, 0.04, 0.04], '#a87844', undefined, { r: [0, 0, a] }); w('box', Math.cos(a) * 0.5, Math.sin(a) * 0.5, 0, [0.04, 0.2, 0.18], '#7a5030', undefined, { r: [0, 0, a] }); } w('orb', 0, 0, 0.06, 0.08, '#d8a860');
  };
  const spyLadder = (k, s) => {                             // lookout basket with a ladder
    ledge(k, s, 0.05, 0.42, 0.5, 0.4); balcony(k, s, 0.1, 0.42, 0.48); ladder(k, 0.12, -1.0, 0.1, 0.15, 0.34); const c = k.at(-0.05, 0.62, 0.2); critter(c, s === 'kis' ? 'fox' : undefined);
    c.tube([[0.12, 0.08, 0.2], [0.3, 0.12, 0.28]], (t) => 0.05 + t * 0.03, '#a87a30', '#f0c860', { sides: 7 }); roof(k.at(0, 0, 0), s, 1.05, 0.5, 0.45, { d: 0.55, lean: 0 }); for (const a of [-1, 1]) k('rod', a * 0.38, 0.75, 0.22, [0.025, 0.7, 0.025], st(s).trim, '#c89a5c');
  };
  const strands = (k, s) => { for (let q = 0; q < 4; q++) { const x = (q - 1.5) * 0.3, n = Math.round(R(5, 9)), ph = rng(); k.tube([[x, 0.75, 0.1], [x + 0.04, 0.2, 0.2], [x, 0.7 - n * 0.2, 0.22]], 0.014, st(s).leaf[0], undefined, { sides: 4, seg: 5, sway: 0.4, ph }); for (let i = 0; i < n; i++) { const a = i % 2 ? 1 : -1, c = pick(st(s).leaf); k('leaf', x + a * 0.05, 0.75 - i * 0.2, 0.2, 0.32 * (1 - i * 0.05), c, mixHex(c, '#ffffff', 0.12), { r: [-0.2, 0, a * 0.6], sway: 0.15 + i * 0.09, ph }); } if (s !== 'yaz') k('flower', x, 0.68 - n * 0.2, 0.26, 0.12, pick(st(s).bloom), undefined, { sway: 0.15 + n * 0.09, ph, glow: s === 'yildiz' ? 0.8 : 0 }); } foliage(k.at(0, 0.78, 0.05), s, 14, 0.62, 0.16, 0.1, 0.32); };
  const icicles = (k, w = 0.7, n = 9) => { for (let i = 0; i < n; i++) { const x = (i / (n - 1) - 0.5) * 2 * w, l = R(0.2, 0.7); k('spike', x, -l / 2, 0.2 + R(-0.04, 0.06), [0.055, l, 0.055], '#f4fbff', '#86bfe6', { r: [Math.PI, 0, 0], glow: 0.25 }); } k('moss', 0, 0.04, 0.12, [w * 1.12, 0.13, 0.24], ...SNOW); };
  const fairyArch = (k, s) => { garland(k, s, -0.9, 0.35, 0, 0.5, 0.3, 'bulb', 0.24); garland(k, s, 0, 0.5, 0.9, 0.35, 0.3, 'bulb', 0.24); for (const [x, y] of [[-0.9, 0.35], [0, 0.5], [0.9, 0.35]]) { k('orb', x, y, 0.22, 0.07, '#c89a5c'); if (s === 'kis') { for (let i = 0; i < 5; i++) leaf(k, x, y, 0.26, 0.24, i * 1.25, pick(st(s).leaf), 0); for (let i = 0; i < 3; i++) k('bead', x + (i - 1) * 0.05, y, 0.34, 0.035, '#d83a4c'); } } };
  const crystalCluster = (k, c = pick([['#3f9ce0', '#b0f4ff'], ['#a04fe0', '#ffb8fb'], ['#5a6cf0', '#b8c8ff']])) => { [0, -1, 1, -0.5, 0.5, 0].forEach((u, i) => { const q = [0.21, 0.12, 0.13, 0.16, 0.15, 0.12][i] * R(0.9, 1.15); k('crystal', u * 0.24, -0.35 - (i === 5) * 0.1, i === 5 ? 0.32 : 0.18, [q, q * 1.3, q], c[0], c[1], { r: [0.3 + (i === 5) * 0.4, R(0, 1), -u * 0.8], glow: 0.5 }); }); for (let i = 0; i < 5; i++) k('rock', (i - 2) * 0.17, -0.4 + Math.abs(i - 2) * 0.03, 0.18, [0.14, 0.1, 0.13], '#2f2866', '#6a5cb0'); k.halo(0, 0, 0.45, 1, c[0], 0.38); };
  const runeStone = (k) => { const c = pick(['#7df9ff', '#ff9df4', '#ffe97d']), n = Math.floor(rng() * 4), bar = (x, y, l, r) => k('rbox', x, y, 0.29, [0.075, l, 0.05], c, c, { glow: 0.95, r: [0, 0, r] }); k('ball', 0, 0, 0.08, [0.46, 0.62, 0.2], '#2c2460', '#7466bc'); k('hoop', 0, 0, 0.17, [0.4, 0.54, 0.22], '#c9a45c', '#f0d890'); if (n === 0) { bar(0, 0, 0.66, 0); bar(0.12, 0.15, 0.32, 0.8); bar(-0.12, -0.05, 0.32, 0.8); } if (n === 1) { bar(-0.11, 0.1, 0.38, -0.6); bar(0.11, 0.1, 0.38, 0.6); bar(0, -0.17, 0.34, 0); } if (n === 2) { k('loop', 0, 0.08, 0.29, 0.18, c, c, { glow: 0.95 }); bar(0, -0.23, 0.26, 0); } if (n === 3) for (let i = 0; i < 3; i++) bar(0, 0, 0.54, i * Math.PI / 3); k.halo(0, 0, 0.42, 0.9, c, 0.3); };
  const critters = (k, s) => { k('moss', 0, 0, 0.02, [0.55, 0.34, 0.13], ...st(s).moss); k('moss', 0.3, 0.22, 0.02, [0.32, 0.2, 0.1], ...st(s).moss); if (s === 'kis') { icicles(k.at(0, -0.15, 0.02), 0.4, 6); return; } if (s === 'yildiz') { for (let i = 0; i < 5; i++) k('star', R(-0.4, 0.4), R(-0.2, 0.3), 0.17, 0.08, pick(st(s).bloom), undefined, { glow: 0.95, ph: rng() }); return; } ladybird(k, -0.2, 0.05, 0.16); ladybird(k, 0.32, 0.2, 0.13); for (let i = 0; i < 5; i++) bloom(k, R(-0.45, 0.45), R(-0.15, 0.25), 0.18, 0.09, pick(st(s).bloom)); };

  const P = {
    // bahar
    flowerCottage: (k, s) => cottage(k, s, { who: 'bunny', extra: (q, y, h, w) => { for (let i = 0; i < 16; i++) { const a = R(-1.2, 1.2), t = rng(); bloom(q, Math.sin(a) * w * (1.25 - t), y + h + t * 0.8, 0.62 * Math.cos(a) * (1 - t) + 0.12, 0.1, pick(st(s).bloom)); } } }),
    teapotHome: (k, s) => { ledge(k, s, -0.7, 0.85, 0.65, 0.5); const c = pick([['#5a9a9c', '#a8dcd4'], ['#c86a84', '#f6b8c4']]); k('ball', 0, -0.15, 0.05, [0.66, 0.58, 0.55], ...c); k.tube([[0.55, -0.25, 0.15], [0.85, -0.1, 0.18], [0.95, 0.22, 0.18]], (t) => 0.13 - t * 0.05, ...c); k('hoop', -0.72, -0.1, 0.1, [0.25, 0.3, 0.5], ...c); k('dome', 0, 0.36, 0.05, [0.42, 0.2, 0.36], ...c); k('orb', 0, 0.62, 0.05, 0.1, '#ffd070', '#fff0b8'); k('hoop', 0, 0.36, 0.05, [0.42, 0.36, 0.22], '#fff2e0', undefined, { r: [Math.PI / 2, 0, 0] }); doorAt(k.at(-0.2, -0.66, 0.53), s, 0.15, 0.5); windowAt(k.at(0.25, -0.08, 0.53, 1, [0, 0.3, 0]), s, 0.14, { kind: 'round', who: 'mouse' }); for (let i = 0; i < 6; i++) bloom(k, -0.5 + i * 0.2, 0.16 + Math.sin(i) * 0.05, 0.52 - Math.abs(i - 2.5) * 0.04, 0.09, pick(st(s).bloom)); smoke(k, 0.95, 0.35, 0.2); },
    waterMill, bridge, laundry, signpost, mushLamps, knothole, owlBranch, spyLadder, strands, critters, fairyArch,
    birdhouses: (k, s) => { birdhouse(k, s, -0.3, 0.25); birdhouse(k, s, 0.32, -0.15); foliage(k.at(-0.2, -0.35, 0.05), s, 9, 0.4, 0.2, 0.1, 0.28); },
    nest: (k, s) => { const d = pick([-1, 1]); barkBranch(k.at(-d * 0.4, -0.3, 0), s, d); const c = k.at(0.05 * d, -0.1, 0.36); c('ball', 0, 0, 0, [0.36, 0.17, 0.28], '#5a3f26', '#8f6c40'); c('hoop', 0, 0.08, 0, [0.32, 0.25, 0.9], '#7a5a34', '#b89058', { r: [Math.PI / 2, 0, 0] }); for (let i = 0; i < 9; i++) c('rod', R(-0.3, 0.3), R(-0.05, 0.1), 0.26, [0.012, 0.36, 0.012], '#a88450', '#d8b478', { r: [0, 0, R(1, 2.1)] }); for (let i = -1; i <= 1; i++) { const b = c.at(i * 0.19, 0.2, 0.04 + (i ? 0 : 0.06)).anim(ANIM.bob, 0.45, i * 0.3 + 0.4); b('orb', 0, 0, 0, [0.1, 0.11, 0.1], '#e8b040', '#ffe070'); for (const a of [-1, 1]) b('bead', a * 0.04, 0.03, 0.085, 0.017, '#1c1420'); b('spike', 0, -0.01, 0.12, [0.035, 0.08, 0.03], '#f08030', undefined, { r: [Math.PI / 2, 0, 0] }); } foliage(k.at(d * 0.5, 0.1, 0.3), s, 6, 0.2, 0.2, 0.05, 0.26); for (let i = 0; i < 4; i++) bloom(k, d * R(0.35, 0.65), R(0, 0.3), 0.48, 0.12, pick(st('bahar').bloom)); },
    blossomBough: (k, s) => { const d = pick([-1, 1]); barkBranch(k.at(-d * 0.5, -0.35, 0), s, d, 0.85); foliage(k.at(d * 0.1, 0.05, 0.25), s, 12, 0.55, 0.32, 0.05, 0.3); for (let i = 0; i < 16; i++) bloom(k, d * R(-0.35, 0.65), R(-0.3, 0.4), R(0.42, 0.56), R(0.11, 0.18), pick(st(s).bloom)); },
    flowerCart: (k, s) => { ledge(k, s, -0.5, 0.72, 0.6, 0.45); k('rbox', 0, -0.18, 0.3, [0.9, 0.24, 0.34], '#3f7f78', '#7cc0b0'); for (const a of [-0.28, 0.28]) { k('hoop', a, -0.34, 0.5, [0.15, 0.15, 0.3], '#8a5a34'); for (let i = 0; i < 3; i++) k('box', a, -0.34, 0.5, [0.28, 0.022, 0.02], '#b88850', undefined, { r: [0, 0, i * 1.05] }); } for (const a of [-1, 1]) k('rod', a * 0.42, 0.25, 0.3, [0.022, 0.75, 0.022], '#e8dcc8'); for (let i = 0; i < 6; i++) k('shingle', (i - 2.5) * 0.17, 0.72, 0.28, [0.17, 0.32, 0.5], i % 2 ? '#fff2e6' : '#e07890', undefined, { r: [-0.9, 0, 0] }); for (let i = 0; i < 18; i++) { const x = R(-0.4, 0.4), y = R(0, 0.24); if (i % 2) leaf(k, x, y, 0.38, 0.2, R(-2, 2), pick(st(s).leaf), 0.05); else bloom(k, x, y, 0.46, 0.12, pick([...st(s).bloom, '#f8c84a', '#b88ae8'])); } },
    // yaz
    tikiHut: (k, s) => { const w = 0.72, y = -0.75, d = 0.44; ledge(k, s, y, 1, 0.68, 0.5); const z = body(k, s, w, 0.85, d, st(s).wall[0], y); for (let i = 0; i < 15; i++) { const a = (i / 14 - 0.5) * 2.9, x = Math.sin(a) * w; k('rod', x, y + 0.43, Math.cos(a) * d, [0.052, 0.86, 0.052], '#a8783a', '#e4c078', { shade: R(0.88, 1.08) }); } for (const q of [0.2, 0.68]) k.tube([-1.4, -0.7, 0, 0.7, 1.4].map((a) => [Math.sin(a) * w * 1.06, y + q, Math.cos(a) * (d + 0.05)]), 0.024, '#7a5428'); doorAt(k.at(-0.2, y + 0.05, z(0.2) + 0.04), s, 0.17, 0.6); windowAt(k.at(0.34, y + 0.48, z(0.34) + 0.03, 1, [0, 0.4, 0]), s, 0.15, { kind: 'square', who: 'mouse' }); roof(k, s, y + 0.8, 0.98, 1.0, { kind: 'straw' }); for (let i = 0; i < 7; i++) bloom(k, -0.6 + i * 0.2, y + 0.84 - 0.08 * Math.cos((i - 3) * 0.5), 0.58 - Math.abs(i - 3) * 0.05, 0.09, pick(st(s).bloom)); for (const a of [-1, 1]) { const t = k.at(a * 0.96, y + 0.35, 0.25); t('stick', 0, 0, 0, [0.04, 0.7, 0.04], '#7a5428', '#c89a5c'); t.at(0, 0.45, 0).anim(ANIM.breathe, 1, rng())('flame', 0, 0.05, 0, [0.12, 0.16, 0.12], '#ff7a20', '#ffe070', { glow: 1 }); t.halo(0, 0.5, 0.1, 0.6, '#ff8a30', 0.35); } },
    honeyFactory: (k, s) => {
      ledge(k, s, -0.95, 1.05, 0.66, 0.4); const gold = ['#b8761c', '#f0b840'], brass = ['#8a5c28', '#e0a850'];
      k('drum', -0.42, -0.92, 0.12, [0.42, 0.95, 0.4], ...brass); k('dome', -0.42, 0.02, 0.12, [0.42, 0.3, 0.4], ...brass); for (const y of [-0.75, -0.42, -0.1]) k('loop', -0.42, y, 0.12, [0.42, 0.4, 0.26], '#6a4420', '#a87838', { r: [Math.PI / 2, 0, 0] }); k('disc', -0.42, -0.4, 0.535, [0.17, 0.24, 1], '#ff9a18', '#ffd860', { glow: 0.85 }); k('hoop', -0.42, -0.4, 0.53, [0.18, 0.25, 0.4], '#6a4420', '#c89048');
      for (let i = 0; i < 3; i++) k.at(-0.42 + (i - 1) * 0.08, -0.58, 0.55).anim(ANIM.puff, 0.12, i / 3)('bead', 0, 0, 0, 0.04, '#fff0a0', undefined, { glow: 0.9 });
      k.tube([[-0.42, 0.3, 0.12], [-0.4, 0.62, 0.2], [0, 0.72, 0.26], [0.36, 0.58, 0.26], [0.42, 0.3, 0.28]], 0.075, brass[0], brass[1], { sides: 8, seg: 14, grad: 1 }); for (const [x, y] of [[-0.42, 0.34], [0.42, 0.32]]) k('drum', x, y, 0.2, [0.13, 0.07, 0.13], '#6a4420', '#c89048');
      const hx = [[0, 0], [1, 0], [2, 0], [0.5, 0.87], [1.5, 0.87], [0.5, -0.87], [1.5, -0.87]]; hx.forEach(([a, b], i) => { const x = 0.2 + a * 0.24, y = 0.02 + b * 0.24; k('cone', x, y, 0.18, [0.145, 0.1, 0.145], ...gold, { r: [Math.PI / 2, 0, 0] }); k('dot', x, y, 0.235, 0.1, i % 3 ? '#ffa820' : '#7a4210', i % 3 ? '#ffd050' : '#a86018', { glow: i % 3 ? 0.7 : 0.1 }); });
      const g1 = k.at(-0.75, 0.42, 0.2).anim(ANIM.spin, 0.3, 0), g2 = k.at(-0.98, 0.1, 0.2).anim(ANIM.spin, 0.42, 0.5); g1('gear', 0, 0, 0, [0.24, 0.24, 0.5], ...brass); g1('orb', 0, 0, 0.1, 0.07, '#6a4420'); g2('gear', 0, 0, 0, [0.17, 0.17, 0.5], '#6a5a50', '#b8a898'); g2('orb', 0, 0, 0.1, 0.05, '#4a3a30');
      for (let i = 0; i < 3; i++) { const x = 0.12 + i * 0.32; k('drum', x, -0.92, 0.38, [0.12, 0.24, 0.12], '#f09a18', '#ffcc50', { glow: 0.35 }); k('drum', x, -0.68, 0.38, [0.13, 0.05, 0.13], '#e8dcc0', '#fff6e0'); k('box', x, -0.8, 0.5, [0.12, 0.08, 0.01], '#fff2d8'); }
      k.at(0.42, 0.3, 0.3).anim(ANIM.fall, 0.22, 0)('orb', 0, 0, 0, [0.05, 0.09, 0.05], '#ffb020', '#ffe070', { glow: 0.7 }); bee(k, 0.6, 0.55, 0.5); bee(k, -0.1, 0.25, 0.6); bee(k, 0.3, -0.35, 0.62); k.halo(-0.42, -0.4, 0.6, 0.8, '#ffa020', 0.3); smoke(k, -0.42, 0.34, 0.2);
    },
    hammock: (k, s) => { for (const a of [-1, 1]) { barkBranch(k.at(a * 0.95, 0.15, -0.05, 0.6), s, -a, 0.4); k.tube([[a * 0.88, 0.3, 0.3], [a * 0.6, 0.0, 0.42]], 0.018, '#e8d8b0', undefined, { sides: 4, seg: 3 }); } const h = k.at(0, 0.32, 0.3).anim(ANIM.swing, 0.1, rng()), y = (u) => -0.55 + 0.3 * (u * 2 - 1) ** 2; for (let i = 0; i < 6; i++) h.sheet(8, 1, (u, v) => { const q = (i + v) / 6; return [(u - 0.5) * 1.3, y(u) + (q - 0.35) * 0.3 * (0.4 + 0.6 * Math.sin(u * Math.PI)), 0.12 + 0.1 * Math.sin(q * 3) * Math.sin(u * Math.PI)]; }, i % 2 ? '#fff0d0' : '#e8683c'); const c = h.at(-0.3, -0.24, 0.16, 0.85, [0, 0, 0.9]); critter(c, 'bear', false); h('cap', -0.42, -0.05, 0.22, [0.22, 0.18, 0.2], '#e8c878', '#c89a48', { r: [0, 0, 0.7] }); foliage(k.at(-0.9, 0.3, 0.05), s, 8, 0.3, 0.25, 0.1, 0.34); foliage(k.at(0.9, 0.3, 0.05), s, 8, 0.3, 0.25, 0.1, 0.34); },
    surfRack: (k, s) => { ledge(k, s, -0.7, 0.7, 0.55, 0.4); [['#e8566a', '#ffd0a0'], ['#2f9aa8', '#d8f4e0'], ['#f0a030', '#fff0b0']].forEach((c, i) => { const p = k.at((i - 1) * 0.38, -0.1 + (i % 2) * 0.1, 0.26, 1, [-0.06, 0, (i - 1) * -0.09]); p('ball', 0, 0, 0, [0.17, 0.62, 0.05], c[0], c[1]); p('box', 0, 0, 0.045, [0.03, 1.02, 0.015], '#fff6ea'); p('star', 0, 0.22, 0.06, 0.09, '#fff6ea'); }); k('rod', 0, -0.2, 0.34, [0.03, 1.25, 0.03], '#7a5428', '#c89a5c', { r: [0, 0, Math.PI / 2] }); snail(k.at(0.35, -0.66, 0.34, 0.6)); },
    juiceBar: (k, s) => { ledge(k, s, -0.55, 0.85, 0.65, 0.45); k('drum', 0, -0.52, 0.05, [0.68, 0.42, 0.45], '#8a5c2c', '#c8924c'); k('drum', 0, -0.12, 0.05, [0.76, 0.07, 0.53], '#d8a860', '#f0cc88'); for (let i = 0; i < 9; i++) { const a = (i / 8 - 0.5) * 2.6; k('rod', Math.sin(a) * 0.69, -0.32, 0.05 + Math.cos(a) * 0.46, [0.045, 0.38, 0.045], '#a8783a', '#e4c078'); } [['#f0862c', -0.35], ['#e8506a', 0.05], ['#8ac840', 0.4]].forEach(([c, x]) => { k('drum', x, -0.05, 0.42, [0.06, 0.17, 0.06], c, mixHex(c, '#ffffff', 0.4), { glow: 0.2 }); k('rod', x + 0.03, 0.16, 0.42, [0.01, 0.16, 0.01], '#ffffff', undefined, { r: [0, 0, -0.3] }); }); critter(k.at(-0.15, 0.32, 0.2, 1.05), 'fox'); k('rod', 0.42, 0.3, 0.2, [0.03, 0.9, 0.03], '#e8dcc8'); for (let i = 0; i < 9; i++) { const a = (i / 8 - 0.5) * 3; k('shingle', 0.2 + Math.sin(a) * 0.1, 0.92, 0.16 + Math.cos(a) * 0.05, [0.3, 0.8, 0.35], i % 2 ? '#fff4e0' : '#f08a3c', undefined, { r: [-0.9 * Math.cos(a), a * 0.8, 1.0 * Math.sin(a)] }); } k('orb', 0.2, 0.94, 0.18, 0.06, '#ffd060'); },
    hive: (k, s) => { barkBranch(k.at(-0.3, 0.55, 0), s, 1, 0.45); [[0.17, 0.42], [0.28, 0.27], [0.35, 0.09], [0.36, -0.09], [0.29, -0.27], [0.17, -0.42]].forEach(([r, y], i) => k('ball', 0, y, 0.3, [r, 0.12, r * 0.95], i % 2 ? '#a8681c' : '#b87a28', i % 2 ? '#e8ac40' : '#f2c258')); k('disc', 0, -0.06, 0.65, [0.1, 0.12, 1], '#2f1808'); k('loop', 0, -0.06, 0.645, [0.11, 0.13, 0.3], '#8a5418'); bee(k, 0.5, 0.3, 0.45, 0.5); bee(k, -0.5, -0.1, 0.45, 0.8); bee(k, 0.35, -0.5, 0.45, 0.4); k.at(0.08, -0.52, 0.32).anim(ANIM.fall, 0.12, 0)('orb', 0, 0, 0, [0.04, 0.08, 0.04], '#ffb020', '#ffd860', { glow: 0.6 }); },
    sunflowers: (k, s) => { for (const [x, y, q] of [[-0.28, 0.2, 1], [0.32, -0.12, 0.82], [-0.1, -0.5, 0.6]]) { k.tube([[x * 0.4, -0.85, 0], [x * 0.9, y - 0.4, 0.2], [x, y, 0.3]], 0.035, '#3f7a30', '#6fae48'); const p = k.at(x, y, 0.36, q, [-0.1, x * 0.4, 0]); for (let i = 0; i < 14; i++) { const a = i / 14 * TAU; p('leaf', Math.cos(a) * 0.14, Math.sin(a) * 0.14, (i % 2) * 0.03, [0.2, 0.3, 0.25], '#ffd050', '#e8921c', { r: [0, 0, a + Math.PI / 2] }); } p('dome', 0, 0, 0.01, [0.18, 0.1, 0.18], '#4a2a14', '#8a5426', { r: [Math.PI / 2, 0, 0] }); for (let i = 0; i < 12; i++) { const a = i * 2.4, r = 0.045 * Math.sqrt(i); p('bead', Math.cos(a) * r, Math.sin(a) * r, 0.1, 0.018, '#c8883c'); } } foliage(k.at(0, -0.6, 0.05), s, 9, 0.5, 0.25, 0.1, 0.4); },
    // sonbahar
    pumpkinHome: (k, s) => { ledge(k, s, -0.75, 0.95, 0.68, 0.5); k('pumpkin', 0, -0.2, 0.02, [0.82, 0.78, 0.62], '#a8461a', '#f08a34'); k.tube([[0, 0.38, 0.05], [0.04, 0.6, 0.06], [0.2, 0.75, 0.08]], (t) => 0.13 - 0.06 * t, '#4f5a24', '#8a9440', { grad: 1 }); doorAt(k.at(-0.18, -0.72, 0.56), s, 0.18, 0.6); windowAt(k.at(0.36, -0.12, 0.54, 1, [0, 0.4, 0]), s, 0.15, { kind: 'round', who: 'hedgehog' }); chimney(k, s, -0.42, 0.22, 0.45); for (let i = 0; i < 5; i++) leaf(k, 0.05 + R(-0.2, 0.2), 0.5, 0.2, 0.3, R(-2, 2), '#7a8a38'); bracket(k, s, -0.95, 0.1); k('pumpkin', 0.8, -0.62, 0.4, 0.17, '#a8461a', '#f0943c'); k('pumpkin', -0.72, -0.64, 0.42, 0.14, '#b85a1c', '#f4a848'); ladybird(k, 0.55, 0.25, 0.42); },
    library: (k, s) => { hollow(k, s, 0.8, 0.95, '#7a4420', '#c87830', 0.45); const shelf = '#6a3f22'; for (let r = 0; r < 3; r++) { const y = -0.62 + r * 0.46, w = [0.52, 0.72, 0.55][r]; k('rbox', 0, y, 0.14, [w * 2, 0.06, 0.26], shelf, '#a8703c'); for (let x = -w + 0.08; x < w - 0.06;) { if (chance(0.12)) { x += 0.12; continue; } book(k, x, y + 0.03, 0.14, R(0.22, 0.33), pick(['#a83a34', '#3f6a78', '#c8923c', '#5f7038', '#7a4a78', '#d8c8a0'])); x += 0.068; } } ladder(k, 0.35, -0.95, 0.75, 0.12, 0.34); owl(k.at(-0.3, -0.16, 0.34, 0.62), '#7a5638'); lantern(k, s, 0, 0.92, 0.32, 0.12); k.halo(0, 0, 0.4, 1.2, '#ff9a40', 0.28); k('rbox', 0, -1.02, 0.24, [1.5, 0.1, 0.36], shelf, '#a8703c'); for (let i = 0; i < 4; i++) k('box', -0.55, -0.93 + i * 0.05, 0.3, [0.26 - i * 0.02, 0.045, 0.18], pick(['#a83a34', '#3f6a78', '#c8923c', '#5f7038']), undefined, { r: [0, R(-0.3, 0.3), 0] }); },
    windmill: (k, s) => { ledge(k, s, -0.9, 0.62, 0.6, 0.4); k('drum', 0, -0.88, 0, [0.46, 1.1, 0.42], ...st(s).wall[0]); footing(k, 0.46, 0.42, -0.88); doorAt(k.at(0, -0.85, 0.41), s, 0.15, 0.48); windowAt(k.at(0.05, -0.12, 0.42), s, 0.09, { kind: 'round', curtain: false, box: false }); roof(k, s, 0.18, 0.56, 0.62, { d: 0.5, lean: 0 }); const w = k.at(0, 0.28, 0.6).anim(ANIM.spin, 0.12, 0); for (let i = 0; i < 4; i++) { const p = w.at(0, 0, 0, 1, [0, 0, i * Math.PI / 2 + 0.3]); p('box', 0, 0.42, 0, [0.04, 0.8, 0.03], '#6a4428', '#a87a48'); p('cloth', 0.1, 0.8, 0.01, [0.2, 0.62, 0.3], '#e8c890', '#fff0d0'); for (let j = 0; j < 4; j++) p('box', 0.1, 0.25 + j * 0.17, 0.03, [0.21, 0.02, 0.02], '#8a5c34'); } w('orb', 0, 0, 0.04, 0.09, '#d8a048'); },
    acornStore: (k, s) => { ledge(k, s, -0.5, 0.75, 0.62, 0.45); barrel(k, -0.45, -0.46, 0.28, 1.1); k('drum', 0.12, -0.46, 0.3, [0.24, 0.24, 0.2], '#9a6a34', '#d8a45c'); for (let i = 0; i < 7; i++) acorn(k, 0.12 + Math.cos(i * 2.4) * 0.13, -0.16 + (i % 3) * 0.06, 0.32 + Math.sin(i * 2.4) * 0.08, 0.7); acorn(k, -0.45, 0.06, 0.3, 1.1); acorn(k, 0.52, -0.33, 0.36, 1.2); critter(k.at(0.42, 0.08, 0.16, 0.95), 'mouse'); for (let i = 0; i < 6; i++) k('shingle', (i - 2.5) * 0.24, 0.72, 0.1, [0.24, 0.45, 0.6], i % 2 ? '#e8c890' : '#a8442c', undefined, { r: [-0.95, 0, 0] }); },
    pumpkins: (k, s) => { ledge(k, s, -0.35, 0.62, 0.55, 0.4); const face = k.at(-0.15, -0.05, 0.28); face('pumpkin', 0, 0, 0, [0.34, 0.34, 0.27], '#a8461a', '#f08a34'); face('stick', 0, 0.32, 0, [0.05, 0.14, 0.05], '#4f5a24', '#8a9440'); for (const a of [-1, 1]) face('spike', a * 0.12, 0.05, 0.24, [0.06, 0.1, 0.03], '#ffb030', '#ffe070', { glow: 1 }); face('arch', 0, -0.05, 0.24, [0.14, -0.1, 0.12], '#ffc040', undefined, { glow: 1 }); face.halo(0, 0, 0.35, 0.6, '#ff8a20', 0.35); k('pumpkin', 0.32, -0.15, 0.32, 0.2, '#b85a1c', '#f4a848'); k('stick', 0.32, 0.04, 0.32, [0.035, 0.1, 0.035], '#4f5a24'); foliage(k.at(0.1, -0.3, 0.3), s, 7, 0.5, 0.08, 0.12, 0.22); },
    bakery: (k, s) => { hollow(k, s, 0.55, 0.55, '#ffb050', '#a84a18', 0.7); k('rbox', 0, -0.42, 0.24, [1.3, 0.12, 0.42], '#8a5a30', '#d8a060'); for (let i = 0; i < 3; i++) { const x = (i - 1) * 0.38; k('drum', x, -0.36, 0.3, [0.15, 0.08, 0.13], '#c88838', '#e8b868'); k('dome', x, -0.29, 0.3, [0.14, 0.09, 0.12], '#c87830', '#f0b860'); k.at(x, -0.18, 0.32).anim(ANIM.puff, 0.2, i / 3)('bead', 0, 0, 0, 0.07, '#fff6ec', undefined, { glow: 0.2 }); } critter(k.at(0, 0.02, 0.15, 1.1), 'bear'); k('drum', 0, 0.24, 0.17, [0.16, 0.12, 0.15], '#f0e8e0', '#ffffff'); k('moss', 0, 0.42, 0.17, [0.22, 0.13, 0.2], '#f0e8e0', '#ffffff'); for (let i = 0; i < 7; i++) k('shingle', (i - 3) * 0.2, 0.82, 0.14, [0.2, 0.36, 0.5], i % 2 ? '#fff0d8' : '#b8502c', undefined, { r: [-1, 0, 0] }); k.halo(0, 0, 0.3, 1, '#ff9a40', 0.25); },
    // kis
    logCabin: (k, s) => { const w = 0.76, y = -0.8, d = 0.46; ledge(k, s, y, 1.05, 0.68, 0.5); body(k, s, w * 0.95, 0.9, d * 0.95, ['#4a342c', '#6a4c3c'], y); for (let r = 0; r < 6; r++) k.tube([-1.55, -0.8, 0, 0.8, 1.55].map((a) => [Math.sin(a) * w, y + 0.09 + r * 0.155, Math.cos(a) * d]), 0.085, r % 2 ? '#7a5644' : '#8a6450', undefined, { sides: 7, seg: 12 }); doorAt(k.at(-0.3, y + 0.05, d * 0.93 + 0.06), s, 0.17, 0.62, '#a83c4c', false); k('hoop', -0.3, y + 0.5, d * 0.93 + 0.13, [0.1, 0.1, 0.9], '#2f6a4c', '#5a9a70'); windowAt(k.at(0.28, y + 0.5, d * 0.93 + 0.08, 1, [0, 0.25, 0]), s, 0.17, { kind: 'square', who: 'bunny' }); roof(k, s, y + 0.86, 1.02, 0.95); chimney(k, s, 0.5, y + 1.15, 0.5); garland(k, s, -0.95, y + 0.9, 0.95, y + 0.9, 0.62, 'bulb', 0.1); },
    igloo: (k, s) => { ledge(k, s, -0.55, 0.95, 0.66, 0.45); k('dome', 0, -0.52, 0, [0.78, 0.82, 0.58], '#a8c4e8', '#f2f9ff'); for (let r = 0; r < 4; r++) { const t = r / 4 * 1.35, q = Math.cos(t), y = -0.52 + Math.sin(t) * 0.82, n = 9 - r * 2; for (let i = 0; i < n; i++) { const a = ((i + 0.5 + (r % 2) * 0.3) / n - 0.5) * 2.9; k('rbox', Math.sin(a) * 0.76 * q, y + 0.1, Math.cos(a) * 0.56 * q, [2.0 * q / n, 0.19, 0.12], '#b8d2f0', '#ffffff', { r: [-t, a * 0.75, 0], shade: R(0.9, 1) }); } } k('hoop', 0, -0.28, 0.52, [0.26, 0.28, 1.6], '#c8def6', '#ffffff'); k('disc', 0, -0.28, 0.56, [0.24, 0.26, 1], '#ff9438', '#ffc870', { glow: 0.85 }); critter(k.at(0, -0.24, 0.58, 0.7), 'penguin'); k.halo(0, -0.25, 0.7, 0.9, '#ffa050', 0.35); k('rod', 0.5, 0.42, 0.15, [0.02, 0.7, 0.02], '#6a4c3c'); k('cloth', 0.66, 0.76, 0.15, [0.3, 0.2, 0.5], '#a83c4c', '#e86a78', { sway: 0.4 }); windowAt(k.at(0.42, 0.0, 0.42, 1, [0, 0.5, 0]), s, 0.08, { kind: 'round', curtain: false, box: false }); },
    iceFall: (k, s) => { for (let i = 0; i < 9; i++) { const x = (i - 4) * 0.14, l = R(1.0, 1.7) - Math.abs(i - 4) * 0.13; k('spike', x, 0.75 - l / 2, 0.16 + 0.1 * Math.cos((i - 4) * 0.4), [0.12, l, 0.11], '#eefaff', '#6fb0e0', { r: [Math.PI, 0, 0], glow: 0.2 }); } k('moss', 0, 0.78, 0.12, [0.8, 0.18, 0.34], ...SNOW); ledge(k, s, -0.72, 0.65, 0.6, 0.35); k('disc', 0, -0.62, 0.3, [0.45, 0.25, 1], '#8fd0f0', '#d8f4ff', { r: [-1.3, 0, 0], glow: 0.3 }); for (let i = 0; i < 4; i++) k('crystal', -0.4 + i * 0.26, -0.7, 0.3, [0.06, 0.09, 0.06], '#6ab8e8', '#e8fbff', { glow: 0.3, r: [0.3, 0, R(-0.4, 0.4)] }); },
    snowman: (k, s) => { ledge(k, s, -0.55, 0.6, 0.58, 0.4); k('ball', 0, -0.28, 0.3, [0.29, 0.27, 0.24], ...SNOW); k('ball', 0, 0.08, 0.3, [0.21, 0.2, 0.19], ...SNOW); k('ball', 0, 0.36, 0.3, [0.16, 0.155, 0.15], ...SNOW); k('spike', 0, 0.35, 0.5, [0.03, 0.17, 0.03], '#f08030', undefined, { r: [Math.PI / 2, 0, 0] }); for (const a of [-1, 1]) { k('bead', a * 0.06, 0.41, 0.435, 0.022, '#22202c'); k.tube([[a * 0.18, 0.12, 0.3], [a * 0.34, 0.2, 0.32], [a * 0.42, 0.34, 0.33]], 0.018, '#5a4038', undefined, { sides: 5 }); } for (const y of [0.0, 0.12]) k('bead', 0, y, 0.49, 0.024, '#22202c'); k('hoop', 0, 0.22, 0.3, [0.15, 0.14, 0.4], '#a83c4c', '#e06070', { r: [Math.PI / 2, 0, 0] }); k('cloth', 0.1, 0.22, 0.46, [0.1, 0.26, 0.3], '#a83c4c', '#e06070'); k('drum', 0, 0.47, 0.3, [0.2, 0.035, 0.19], '#2c3048', '#4a5070'); k('drum', 0, 0.5, 0.3, [0.13, 0.17, 0.12], '#2c3048', '#4a5070'); k('drum', 0, 0.51, 0.3, [0.135, 0.045, 0.125], '#c04458'); },
    pineLedge: (k, s) => { ledge(k, s, -0.85, 0.62, 0.58, 0.4); k('stick', 0, -0.72, 0.28, [0.08, 0.3, 0.08], '#5a4038'); for (let r = 0; r < 4; r++) { const y = -0.45 + r * 0.3, w = 0.46 - r * 0.1; k('cone', 0, y + 0.1, 0.28, [w * 0.85, 0.45, w * 0.7], '#1f4a40', '#3f7a64'); for (let i = 0; i < 9 - r; i++) { const a = ((i + 0.5) / (9 - r) - 0.5) * 3; k('shingle', Math.sin(a) * w * 0.5, y + 0.18, 0.28 + Math.cos(a) * w * 0.42, [0.17, 0.3, 0.5], '#5a9a80', '#2a5f50', { r: [-0.75 * Math.cos(a), a * 0.7, 0.75 * Math.sin(a)] }); if (i % 2 === r % 2) k('orb', Math.sin(a) * w * 0.95, y - 0.06, 0.28 + Math.cos(a) * w * 0.72, 0.045, pick(['#ff6a5a', '#ffd35a', '#6ab8ff']), undefined, { glow: 0.8, ph: rng() }); } k('moss', R(-0.1, 0.1), y + 0.2, 0.3, [w * 0.45, 0.07, w * 0.4], ...SNOW); } k('star', 0, 0.84, 0.3, 0.15, '#ffd050', '#fff0a0', { glow: 1 }); k.halo(0, 0.84, 0.4, 0.5, '#ffd050', 0.4); for (const [x, c] of [[-0.35, '#c04458'], [0.36, '#4a78b8'], [0.14, '#d8a83c']]) { k('rbox', x, -0.72, 0.4, [0.18, 0.17, 0.16], c, mixHex(c, '#ffffff', 0.2)); k('box', x, -0.72, 0.4, [0.04, 0.18, 0.17], '#fff2d8'); } },
    cocoaStand: (k, s) => { hollow(k, s, 0.55, 0.52, '#ffb050', '#a84a18', 0.7); critter(k.at(0, -0.02, 0.16, 1.05), 'fox'); k('rbox', 0, -0.42, 0.26, [1.3, 0.14, 0.42], '#7a4a40', '#c08a70'); k('moss', 0.42, -0.33, 0.3, [0.2, 0.05, 0.12], ...SNOW); for (const x of [-0.42, -0.12, 0.2]) { k('drum', x, -0.35, 0.36, [0.085, 0.15, 0.08], '#a83c4c', '#e87a80'); k('loop', x + 0.1, -0.27, 0.36, [0.04, 0.05, 0.1], '#a83c4c'); k('moss', x, -0.2, 0.36, [0.075, 0.04, 0.07], '#fff6ea'); k.at(x, -0.1, 0.36).anim(ANIM.puff, 0.22, x + 0.5)('bead', 0, 0, 0, 0.06, '#ffffff', undefined, { glow: 0.2 }); } for (let i = 0; i < 7; i++) k('shingle', (i - 3) * 0.2, 0.78, 0.14, [0.2, 0.36, 0.5], i % 2 ? '#f4f8ff' : '#a83c4c', undefined, { r: [-1, 0, 0] }); k('moss', 0, 0.8, 0.12, [0.72, 0.09, 0.18], ...SNOW); },
    sledSkis: (k, s) => { for (const a of [-1, 1]) k('ball', a * 0.12 + 0.35, 0.05, 0.2, [0.05, 0.75, 0.025], '#3f6a9c', '#8fc0f0', { r: [0, 0, a * 0.2] }); const p = k.at(-0.25, 0, 0.24, 1, [0, 0, 0.25]); for (let i = -1; i <= 1; i++) p('rbox', i * 0.14, 0, 0, [0.12, 0.95, 0.05], '#8a4a34', '#d08a5a'); for (const y of [-0.28, 0.28]) p('rbox', 0, y, 0.04, [0.5, 0.08, 0.05], '#c04458'); for (const a of [-1, 1]) p.tube([[a * 0.24, -0.5, 0.02], [a * 0.24, 0.3, 0.1], [a * 0.2, 0.6, 0.02]], 0.022, '#c8d0e0'); ledge(k, s, -0.66, 0.62, 0.5, 0.35); k('moss', -0.25, 0.48, 0.26, [0.24, 0.07, 0.08], ...SNOW); },
    icicleShelf: (k) => icicles(k.at(0, 0.3, 0.05)),
    fireHollow: (k, s) => { hollow(k, s, 0.52, 0.5, '#6a2a18', '#ff8a30', 0.7); for (let i = 0; i < 3; i++) k('rod', (i - 1) * 0.14, -0.33, 0.14, [0.05, 0.4, 0.05], '#5a3828', '#8a5a40', { r: [0, 0, 1.2 + i * 0.35] }); for (const [x, q] of [[0, 1], [-0.13, 0.65], [0.14, 0.7]]) k.at(x, -0.24, 0.17).anim(ANIM.breathe, 1, rng())('flame', 0, 0.12 * q, 0, [0.22 * q, 0.3 * q, 0.14], '#ff6a18', '#ffe070', { glow: 1 }); k('rbox', 0, 0.62, 0.2, [1.3, 0.1, 0.32], '#6a4638', '#a87a60'); k('moss', 0, 0.68, 0.2, [0.6, 0.05, 0.14], ...SNOW); for (let i = 0; i < 4; i++) { const x = (i - 1.5) * 0.3, p = k.at(x, 0.56, 0.38).anim(ANIM.swing, 0.1, i * 0.2), c = ['#c04458', '#3f7a68', '#4a78b8', '#d8a83c'][i]; p('orb', 0, -0.14, 0, [0.06, 0.14, 0.045], c); p('orb', 0.05, -0.26, 0, [0.1, 0.055, 0.05], c); p('drum', 0, -0.06, 0, [0.07, 0.06, 0.05], '#ffffff'); } k.halo(0, -0.1, 0.3, 1, '#ff7a28', 0.45); },
    // yildiz
    observatory: (k, s) => { ledge(k, s, -0.95, 0.95, 0.68, 0.45); const w = 0.68; k('drum', 0, -0.92, 0, [w, 0.95, 0.48], ...st(s).wall[0]); footing(k, w, 0.48, -0.92); for (const y of [-0.05, -0.72]) k.tube([-1.5, -0.75, 0, 0.75, 1.5].map((a) => [Math.sin(a) * w * 1.03, y, Math.cos(a) * 0.5]), 0.045, '#a8823c', '#f0d080', { seg: 12 }); k('dome', 0, 0, 0, [0.7, 0.72, 0.56], '#38509c', '#90b0f0'); for (const a of [-1.1, -0.55, 0.55, 1.1]) k.tube([0, 0.4, 0.8, 1.2, 1.5].map((t) => [Math.sin(a) * Math.cos(t) * 0.71, Math.sin(t) * 0.73, Math.cos(a) * Math.cos(t) * 0.57]), 0.022, '#e0bc68', undefined, { sides: 5, seg: 7 }); k.sheet(2, 6, (u, v) => { const t = 0.15 + v * 1.2, a = (u - 0.5) * 0.5; return [Math.sin(a) * Math.cos(t) * 0.72, Math.sin(t) * 0.74, Math.cos(a) * Math.cos(t) * 0.585]; }, '#ffd070', '#fff0b0', { glow: 0.9 }); const p = k.at(0.02, 0.42, 0.56, 1, [-0.12, 0, -0.75]); p('drum', 0, -0.1, 0, [0.13, 0.5, 0.13], '#a8823c', '#f0d080'); p('drum', 0, 0.36, 0, [0.17, 0.14, 0.17], '#7a5a28', '#ffe8a0'); doorAt(k.at(-0.22, -0.88, 0.46), s, 0.17, 0.58); windowAt(k.at(0.32, -0.42, 0.43, 1, [0, 0.35, 0]), s, 0.14, { kind: 'arch', who: 'cat' }); for (let i = 0; i < 4; i++) k('star', -0.5 + i * 0.33, 0.88 + (i % 2) * 0.16, 0.3, 0.07, '#ffe97d', undefined, { glow: 1, ph: rng() }); k.halo(0, 0.35, 0.5, 0.9, '#ffd070', 0.25); },
    wizardTower: (k, s) => cottage(k, s, { w: 0.55, who: 'cat', win: 'arch', roof: { cols: ['#4a3498', '#8a68e0'], lean: 0.32 }, extra: (q, y, h, w, tip) => { q('star', tip[0], tip[1] + 0.1, 0.1, 0.14, '#ffe97d', undefined, { glow: 1 }); q.halo(tip[0], tip[1] + 0.1, 0.15, 0.5, '#ffe97d', 0.4); for (let i = 0; i < 7; i++) { const t = R(0.1, 0.7), a = R(-1, 1); q('star', Math.sin(a) * w * 1.1 * (1 - t), y + h + t * 1.1, 0.66 * (1 - t) * Math.cos(a) + 0.1, 0.05, '#ffe9a0', undefined, { glow: 0.9 }); } } }),
    orrery: (k0) => { const k = k0.at(0, 0, 0.26); k('disc', 0, 0, 0.06, 0.85, '#1c1650', '#3f348c'); k('hoop', 0, 0, 0.08, [0.88, 0.88, 0.5], '#8a6a30', '#f0d080'); for (let i = 0; i < 14; i++) { const a = rng() * TAU, r = Math.sqrt(rng()) * 0.78; k('bead', Math.cos(a) * r, Math.sin(a) * r, 0.08, R(0.012, 0.024), '#e8f4ff', undefined, { glow: 0.95 }); } k('ball', 0, 0, 0.24, 0.17, '#ff9a30', '#ffe88a', { glow: 0.95 }); k.halo(0, 0, 0.42, 0.8, '#ffb040', 0.45); [[0.33, 0.07, '#7df0e0', 0.3], [0.5, 0.1, '#f08ab8', 0.18], [0.7, 0.085, '#8aa8ff', 0.1]].forEach(([r, q, c, v], i) => { k('loop', 0, 0, 0.16, [r, r, 0.07], '#c9a45c'); const p = k.at(0, 0, 0.24).anim(ANIM.spin, v, i * 0.37); p('ball', r, 0, 0, q, mixHex(c, '#200840', 0.4), c); if (i === 1) p('loop', r, 0, 0, [q * 1.6, q * 0.6, 0.2], '#ffe0a0', undefined, { r: [0.5, 0, 0.4] }); }); },
    portal: (k, s) => { hollow(k, s, 0.62, 0.82, '#2a1a78', '#7a3fe0', 0.8); for (let i = 0; i < 3; i++) { const p = k.at(0, 0, 0.09 + i * 0.03).anim(ANIM.spin, 0.12 + i * 0.1, i * 0.3); for (let j = 0; j < 5; j++) { const a = j / 5 * TAU, r = 0.5 - i * 0.14; p('orb', Math.cos(a) * r, Math.sin(a) * r, 0, [0.16 - i * 0.03, 0.045, 0.015], ['#6ae8ff', '#c07aff', '#ffb0f8'][i], '#ffffff', { glow: 0.95, r: [0, 0, a + 1.9] }); } } k('orb', 0, 0, 0.16, 0.1, '#ffffff', '#c8f8ff', { glow: 1 }); for (const a of [-1, 1]) { k('drum', a * 0.86, -0.95, 0.1, [0.12, 1.4, 0.12], '#4a3f8c', '#8f80d8'); k('rbox', a * 0.86, 0.5, 0.1, [0.32, 0.12, 0.3], '#a8823c', '#f0d080'); k.at(a * 0.86, 0.78, 0.18).anim(ANIM.bob, 0.35, 0.5 + a * 0.2)('crystal', 0, -0.15, 0, [0.09, 0.13, 0.09], '#5ae0ff', '#e0ffff', { glow: 0.7 }); } k.halo(0, 0, 0.3, 1.3, '#8a5aff', 0.45); },
    crystals: (k) => crystalCluster(k), runeStone: (k) => runeStone(k),
    floatCrystals: (k, s) => { ledge(k, s, -0.55, 0.55, 0.55, 0.4); k('hoop', 0, -0.44, 0.28, [0.34, 0.26, 0.5], '#8a6a30', '#f0d080', { r: [Math.PI / 2, 0, 0] }); k('disc', 0, -0.43, 0.28, [0.32, 0.24, 1], '#5ad8ff', '#c0f8ff', { r: [-Math.PI / 2, 0, 0], glow: 0.8 }); [[0, 0.05, 0.16, '#5ac8ff'], [-0.34, 0.3, 0.09, '#d07aff'], [0.36, 0.2, 0.1, '#ff9ae8'], [0.12, 0.62, 0.07, '#8affe0']].forEach(([x, y, q, c], i) => { const p = k.at(x, y, 0.32).anim(ANIM.bob, 0.6, i * 0.27); p('crystal', 0, -q * 1.2, 0, [q, q * 1.1, q], mixHex(c, '#3020a0', 0.4), c, { glow: 0.6 }); p('crystal', 0, -q * 1.2, 0, [q, q * 0.4, q], mixHex(c, '#3020a0', 0.6), mixHex(c, '#3020a0', 0.4), { glow: 0.6, r: [Math.PI, 0, 0] }); }); k.halo(0, 0.05, 0.45, 1, '#6ab0ff', 0.4); },
    potions: (k, s) => { hollow(k, s, 0.62, 0.6, '#2a1c60', '#5a3a9c', 0.5); for (const y of [-0.38, 0.08]) { k('rbox', 0, y, 0.16, [1.1, 0.06, 0.28], '#5a3f6a', '#a880b8'); for (let i = 0; i < 4; i++) { const x = (i - 1.5) * 0.25, c = pick(['#5af0c0', '#ff7ad0', '#ffc04a', '#6ab0ff', '#b8f05a']), q = R(0.8, 1.15); if (i % 2) { k('ball', x, y + 0.13 * q, 0.2, 0.095 * q, c, mixHex(c, '#ffffff', 0.5), { glow: 0.65 }); } else k('cone', x, y + 0.13 * q, 0.2, [0.1 * q, 0.22 * q, 0.1 * q], c, mixHex(c, '#ffffff', 0.5), { glow: 0.65 }); k('rod', x, y + 0.27 * q, 0.2, [0.028, 0.1, 0.028], '#d8e8ff'); k('bead', x, y + 0.33 * q, 0.2, 0.036, '#a8784c'); } } k.halo(0, 0, 0.35, 0.9, '#a070ff', 0.3); },
    starCluster: (k) => { for (let i = 0; i < 8; i++) { const x = R(-0.7, 0.7), y = R(-0.6, 0.6), c = pick(['#7df9ff', '#ffe97d', '#ff9df4']), q = R(0.06, 0.13); k.at(x, y, 0.3).anim(ANIM.bob, 0.3, rng())('star', 0, 0, 0, q, c, undefined, { glow: 1 }); k.halo(x, y, 0.34, q * 3.5, c, 0.35); } },
    moonNook: (k, s) => { for (let i = 0; i < 1; i++) k.sheet(16, 3, (u, v) => { const a = -2.2 + u * 4.4, w = 0.3 * Math.cos(a * 0.7), r = 0.55 + (v - 0.5) * w; return [-Math.cos(a) * r + 0.1, Math.sin(a) * r * -1, 0.26 + 0.12 * Math.sin(v * 3.14)]; }, '#ffc860', '#fff2b0', { glow: 0.75 }); const c = k.at(-0.08, -0.16, 0.4, 0.8); critter(c, 'mouse', true); k('spike', -0.08, 0.12, 0.42, [0.13, 0.3, 0.12], '#4a3498', '#8a68e0'); k('bead', -0.08, 0.28, 0.42, 0.045, '#ffffff'); k.halo(0, 0, 0.4, 1.1, '#ffd070', 0.32); for (let i = 0; i < 4; i++) k('star', 0.35 + R(-0.1, 0.3), -0.4 + i * 0.27, 0.3, 0.07, '#ffe97d', undefined, { glow: 1, ph: rng() }); },
  };
  function acorn(k, x, y, z, q) { k('orb', x, y - 0.06 * q, z, [0.1 * q, 0.14 * q, 0.1 * q], '#9a5a20', '#dca050'); k('dome', x, y, z, [0.125 * q, 0.1 * q, 0.125 * q], '#54341c', '#8a5f38'); k('rod', x, y + 0.12 * q, z, [0.014, 0.08 * q, 0.014], '#54341c'); }

  // Boss arena: carved ring, columns with torches, banners with the boss emblem and a throne alcove.
  const EMBLEM = {
    bahar: (k, c) => { for (const q of [0.24, 0.16, 0.08]) k('loop', 0, 0, 0, [q, q, 0.15], c); k.tube([[-0.24, -0.2, 0], [0.1, -0.25, 0], [0.32, -0.12, 0]], 0.03, c); },
    yaz: (k, c) => { for (const a of [-1, 0, 1]) k('spike', a * 0.16, 0.08, 0, [0.1, 0.32 - Math.abs(a) * 0.08, 0.03], c); k('rbox', 0, -0.12, 0, [0.5, 0.12, 0.06], c); for (const a of [-1, 0, 1]) k('bead', a * 0.16, -0.12, 0.04, 0.035, '#e8566a'); },
    sonbahar: (k, c) => { for (const a of [-1, 1]) { k('loop', a * 0.12, 0.06, 0, 0.11, c); k('bead', a * 0.12, 0.06, 0.01, 0.05, c, c, { glow: 0.8 }); k('spike', a * 0.2, 0.25, 0, [0.06, 0.18, 0.02], c, c, { r: [0, 0, -a * 0.4] }); } k('spike', 0, -0.06, 0.01, [0.05, 0.14, 0.03], c, c, { r: [Math.PI, 0, 0] }); },
    kis: (k, c) => { for (let i = 0; i < 3; i++) k('rbox', 0, 0, 0, [0.05, 0.56, 0.04], c, c, { r: [0, 0, i * Math.PI / 3] }); for (let i = 0; i < 6; i++) { const a = i * Math.PI / 3; for (const b of [-1, 1]) k('box', Math.sin(a) * 0.2 + Math.sin(a + b * 0.8) * 0.05, Math.cos(a) * 0.2 + Math.cos(a + b * 0.8) * 0.05, 0, [0.03, 0.13, 0.03], c, c, { r: [0, 0, -a - b * 0.8] }); } },
    yildiz: (k, c) => { k.sheet(12, 1, (u, v) => { const a = -2 + u * 4, r = 0.25 + (v - 0.5) * 0.16 * Math.cos(a * 0.75); return [-Math.cos(a) * r + 0.04, -Math.sin(a) * r, 0]; }, c, c, { glow: 0.6 }); k('star', 0.13, 0.02, 0, 0.1, c, c, { glow: 0.8 }); },
  };
  const arena = {
    ring(pen, s, y, up = 1) {
      const b = BARK[s], g = { bahar: '#c98a9c', yaz: '#d8a03c', sonbahar: '#b8743c', kis: '#8fb0dc', yildiz: '#c9a45c' }[s], k = pen(0, y);
      const band = (y0, z, w, c0, c1) => k.tube(Array.from({ length: 25 }, (_, i) => [(i / 24 - 0.5) * TAU * 3.25, y0, z]), w, c0, c1, { seg: 60, sides: 6, grad: 1 });
      band(0, 0.32, 0.2, mixHex(b, '#000000', 0.45), mixHex(b, '#ffffff', 0.15)); band(up * 0.42, 0.3, 0.1, mixHex(g, '#000000', 0.35), g);
      for (let i = 0; i < 24; i++) { const x = (i / 24 - 0.5) * TAU * 3.25; k('rbox', x, up * 0.22, 0.34, [0.34, 0.24, 0.26], mixHex(b, '#000000', 0.35), mixHex(b, '#ffffff', 0.22)); if (i % 2) k('orb', x, up * 0.22, 0.47, [0.07, 0.07, 0.04], g, mixHex(g, '#ffffff', 0.4)); }
    },
    column(pen, s, th, y0, y1) {
      const b = BARK[s], k = pen(th, y0), h = y1 - y0, dk = mixHex(b, '#000000', 0.35), lt = mixHex(b, '#ffffff', 0.2);
      k('drum', 0, 0, 0.06, [0.24, h, 0.34], dk, lt); for (const a of [0, 1]) k.tube(Array.from({ length: 13 }, (_, i) => { const t = i / 12, q = (t * h * 0.42 + a / 2) % 1; return [(q - 0.5) * 0.5, t * h, 0.08 + 0.34 * Math.sqrt(Math.max(0, 1 - (q * 2 - 1) ** 2))]; }).reduce((l, p) => (l.length && Math.abs(l[l.length - 1][0] - p[0]) > 0.3 ? l : [...l, p]), []), 0.04, dk, lt, { sides: 5, seg: 14 });
      for (const y of [0.1, h - 0.1]) { k('rbox', 0, y, 0.14, [0.66, 0.2, 0.6], dk, lt); }
    },
    torch(pen, s, th, y) {
      const c = { bahar: ['#ff6a9a', '#ffe0b0'], yaz: ['#ff8a18', '#ffe070'], sonbahar: ['#ff6a18', '#ffd060'], kis: ['#4aa8ff', '#e0f8ff'], yildiz: ['#a04aff', '#a0ffff'] }[s], k = pen(th, y);
      k.tube([[0, -0.2, 0.36], [0, 0, 0.5], [0, 0.12, 0.54]], 0.05, '#3a3038', '#6a5a60'); k('cone', 0, 0.2, 0.55, [0.17, 0.22, 0.15], '#8a6a38', '#4a3a34', { r: [Math.PI, 0, 0] }); k('loop', 0, 0.31, 0.55, [0.16, 0.14, 0.3], '#c9a45c', undefined, { r: [Math.PI / 2, 0, 0] });
      for (const [x, q, p] of [[0, 1, 0], [-0.07, 0.6, 0.4], [0.07, 0.65, 0.7]]) k.at(x, 0.36, 0.56).anim(ANIM.breathe, 1, p)('flame', 0, 0.14 * q, 0, [0.2 * q, 0.3 * q, 0.17 * q], c[0], c[1], { glow: 1 }); k.halo(0, 0.5, 0.65, 1.0, c[0], 0.3);
    },
    banner(pen, s, th, y, len = 2.2) {
      const k = pen(th, y), c = { bahar: '#a83a62', yaz: '#a8641c', sonbahar: '#7a2a24', kis: '#2f4f8c', yildiz: '#4a2a8c' }[s], g = { bahar: '#ffd0dc', yaz: '#ffd860', sonbahar: '#ffb850', kis: '#d8f0ff', yildiz: '#ffe97d' }[s];
      k('rod', 0, 0, 0.34, [0.04, 1.15, 0.04], '#8a6a38', '#e0bc68', { r: [0, 0, Math.PI / 2] }); for (const a of [-1, 1]) k('orb', a * 0.6, 0, 0.34, 0.08, '#e0bc68');
      const cloth = (w, z, col, l) => k.sheet(6, 8, (u, v) => { const x = (u - 0.5) * w, tail = (1 - Math.abs(u * 2 - 1)) * 0.3 * (1 - v); return [x, -(1 - v) * l - tail + 0.02, z + 0.03 * Math.sin(u * 9 + v * 4) * (1 - v)]; }, mixHex(col, '#000000', 0.3), col, { sway: 0.06, ph: th % 1 });
      cloth(0.94, 0.3, g, len); cloth(0.8, 0.325, c, len - 0.05); EMBLEM[s](k.at(0, -len * 0.45, 0.39, 1.05), g);
    },
    throne(pen, s, th, y) {
      const k = pen(th, y).at(0, 0, 0.13), b = BARK[s], g = STYLE[s].roof[0], gold = ['#8a6a30', '#f0d080'], h = 2.5, w = 0.78;
      k('box', 0, h * 0.42, 0.2, [w * 2, h * 0.86, 0.04], '#120a14', '#2c1a28'); k('half', 0, h * 0.84, 0.221, [w, w * 1.1, 1], '#2c1a28', '#4a2a3a'); k('arch', 0, h * 0.84, 0.1, [w * 1.1, w * 1.22, 1.5], mixHex(b, '#000000', 0.2), mixHex(b, '#ffffff', 0.3)); k('arch', 0, h * 0.84, 0.2, [w * 0.98, w * 1.08, 0.5], ...gold);
      for (const a of [-1, 1]) { k('rbox', a * w * 1.1, h * 0.42, 0.12, [0.26, h * 0.88, 0.34], mixHex(b, '#000000', 0.35), mixHex(b, '#ffffff', 0.25)); k('rbox', a * w * 1.1, h * 0.86, 0.16, [0.36, 0.14, 0.42], ...gold); }
      k('rbox', 0, 0.38, 0.28, [0.95, 0.2, 0.55], ...g); for (const a of [-1, 1]) { k('rbox', a * 0.46, 0.6, 0.3, [0.16, 0.5, 0.5], ...gold); k('orb', a * 0.46, 0.88, 0.48, 0.1, ...gold); } k('rbox', 0, 1.1, 0.14, [0.9, 1.35, 0.16], ...gold); k('rbox', 0, 1.05, 0.2, [0.68, 1.1, 0.12], ...g); for (let i = 0; i < 5; i++) k('spike', (i - 2) * 0.2, 1.95 - Math.abs(i - 2) * 0.07, 0.16, [0.09, 0.42, 0.07], ...gold);
      EMBLEM[s](k.at(0, 1.2, 0.3, 0.95), '#ffe9a0'); k('rbox', 0, 0.08, 0.26, [1.7, 0.18, 0.7], mixHex(b, '#000000', 0.4), mixHex(b, '#ffffff', 0.12)); k.halo(0, 1.3, 0.35, 1.5, STYLE[s].lamp, 0.22);
    },
  };
  return { P, R, pick, chance, leaf, bloom, foliage, critter, lantern, mushroom, windowAt, doorAt, roof, balcony, ladybird, snail, owl, garland, footing, arena, smoke, planks };
}

// Which scene pieces belong to which season: big, medium, small
export const SCENES = {
  bahar: [['flowerCottage', 'waterMill', 'teapotHome', 'bridge', 'flowerCottage', 'laundry'], ['birdhouses', 'nest', 'flowerCart', 'knothole', 'spyLadder', 'blossomBough', 'signpost', 'owlBranch'], ['mushLamps', 'blossomBough', 'critters', 'strands', 'fairyArch']],
  yaz: [['tikiHut', 'honeyFactory', 'bridge', 'hammock', 'waterMill', 'laundry'], ['juiceBar', 'hive', 'surfRack', 'sunflowers', 'spyLadder', 'knothole'], ['strands', 'critters', 'sunflowers', 'mushLamps', 'hive', 'strands']],
  sonbahar: [['pumpkinHome', 'library', 'windmill', 'bridge', 'pumpkinHome', 'laundry'], ['owlBranch', 'acornStore', 'bakery', 'pumpkins', 'spyLadder', 'knothole', 'signpost'], ['pumpkins', 'strands', 'mushLamps', 'critters', 'fairyArch']],
  kis: [['logCabin', 'igloo', 'bridge', 'logCabin', 'iceFall', 'laundry'], ['snowman', 'pineLedge', 'cocoaStand', 'fireHollow', 'sledSkis', 'owlBranch', 'knothole'], ['icicleShelf', 'fairyArch', 'mushLamps', 'critters', 'icicleShelf']],
  yildiz: [['observatory', 'orrery', 'wizardTower', 'portal', 'bridge', 'observatory'], ['floatCrystals', 'potions', 'moonNook', 'crystals', 'runeStone', 'spyLadder', 'owlBranch'], ['crystals', 'runeStone', 'starCluster', 'mushLamps', 'strands', 'fairyArch']],
};
