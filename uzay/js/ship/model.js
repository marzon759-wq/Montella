import * as THREE from 'three';
import { toCreasedNormals, mergeVertices } from '../../lib/BufferGeometryUtils.js';
import { NOISE } from '../core/glsl.js';
import { rng, clamp, lerp } from '../core/util.js';

// Keşif gemisi: metre cinsinden, burun -Z, sağ +X. Bütün gövde tek geometri + tek malzeme.
// Köşe öznitelikleri: aCol = doğrusal renk + ortam örtmesi (AO), aMat = (doku seçimi, metal, pürüz, tür)
export const KIND = { hull: 0, window: 1, engine: 2, red: 3, green: 4, strobe: 5, warm: 6, decal: 7 };
const C = (h) => { const c = new THREE.Color(h); return [c.r, c.g, c.b]; };
const PAL = { hull: C(0xc2bfb7), hull2: C(0xa9a8a3), tile: C(0x34353a), dark: C(0x3c3f45), metal: C(0x8d8b88), bell: C(0x6b6058), accent: C(0xd2561c), black: C(0x0c0d10), gold: C(0xb98a48), rad: C(0x232a38) };
const M = { hull: [0, .12, .5, 0], tile: [1, 0, .82, 0], dark: [0, .35, .55, 0], metal: [.5, .95, .34, 0], bell: [.5, .9, .42, 0], accent: [0, .05, .45, 0], glass: [.5, 0, .06, 1], glow: [.5, 0, 1, 2], rad: [.5, .6, .3, 0] };

// ---- Dokular: RG = normal, B = pürüz sapması, A = açıklık ----
function finish(size, h, tint, rough, k) {
  const d = new Uint8Array(size * size * 4), at = (x, y) => h[((y + size) % size) * size + (x + size) % size];
  for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
    const i = y * size + x, nx = (at(x - 1, y) - at(x + 1, y)) * k, ny = (at(x, y - 1) - at(x, y + 1)) * k, l = 1 / Math.hypot(nx, ny, 1);
    d[i * 4] = (nx * l * .5 + .5) * 255; d[i * 4 + 1] = (ny * l * .5 + .5) * 255; d[i * 4 + 2] = clamp(rough[i]) * 255; d[i * 4 + 3] = clamp(tint[i]) * 255;
  }
  const t = new THREE.DataTexture(d, size, size); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = 4; t.needsUpdate = true; return t;
}
function panelTexture(size) {
  const r = rng(77), n = size * size, h = new Float32Array(n).fill(1), tint = new Float32Array(n).fill(.8), rough = new Float32Array(n).fill(.5), px = size / 512;
  const rects = []; (function cut(x, y, w, hh, d) {
    const big = Math.max(w, hh); if (d > 0 && (big > 150 || (big > 46 && r() < .8))) { const f = .3 + r() * .4; if (w > hh * (.7 + r() * .6)) { const a = Math.round(w * f / 8) * 8 || 8; cut(x, y, a, hh, d - 1); cut(x + a, y, w - a, hh, d - 1); } else { const a = Math.round(hh * f / 8) * 8 || 8; cut(x, y, w, a, d - 1); cut(x, y + a, w, hh - a, d - 1); } } else rects.push([x, y, w, hh]);
  })(0, 0, 512, 512, 9);
  for (const [x, y, w, hh] of rects) {
    if (w < 4 || hh < 4) continue; const c = .80 + (r() - .5) * .16 - (r() < .1 ? .2 : 0), ro = .5 + (r() - .5) * .5, lift = r() < .18 ? .55 : 0, riv = r() < .7, vent = r() < .1 && w > 26 && hh > 26;
    for (let yy = y * px | 0; yy < (y + hh) * px; yy++) for (let xx = x * px | 0; xx < (x + w) * px; xx++) {
      const i = yy * size + xx, u = xx / px - x, v = yy / px - y, e = Math.min(u, v, w - u, hh - v); let H = 1 + lift, T = c, R = ro;
      if (e < 1.5) { H = 0; T *= .45; R = .8; } else if (e < 3) { T *= .9; H = .8 + lift * .6; } // derz
      if (riv && e > 4 && e < 6.2) { const s = (Math.min(v, hh - v) < 7 ? u : v) % 11; if (s > 4.4 && s < 6.6) { H += .5; T *= .72; } } // perçin
      if (vent && e > 8) { const s = v % 6; if (s < 3) { H -= .9; T *= .35; } }
      h[i] = H; tint[i] = T; rough[i] = R;
    }
  }
  return finish(size, h, tint, rough, 1.1);
}
function tileTexture(size) { // şaşırtmalı ısı karoları
  const r = rng(5), n = size * size, h = new Float32Array(n), tint = new Float32Array(n), rough = new Float32Array(n), N = 16, s = size / N, id = Array.from({ length: N * N }, () => [r(), r()]);
  for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
    const row = y / s | 0, xx = (x + (row & 1) * s * .5) % size, col = xx / s | 0, u = xx / s - col, v = y / s - row, e = Math.min(u, v, 1 - u, 1 - v), q = id[row * N + col], i = y * size + x;
    h[i] = e < .06 ? 0 : .9 + q[0] * .5; tint[i] = e < .06 ? .3 : .62 + q[1] * .34 + (q[0] > .94 ? .4 : 0); rough[i] = .35 + q[0] * .4;
  }
  return finish(size, h, tint, rough, .9);
}
function decalTexture() {
  const c = document.createElement('canvas'); c.width = 512; c.height = 128; const g = c.getContext('2d');
  g.fillStyle = '#fff'; g.font = '700 92px "Arial Narrow", Arial, sans-serif'; g.textBaseline = 'middle'; g.fillText('UFUK', 8, 60); g.font = '600 34px Arial, sans-serif'; g.fillText('KEŞİF', 268, 38); g.fillText('07', 268, 82); g.fillRect(268, 104, 150, 6);
  const t = new THREE.CanvasTexture(c); t.anisotropy = 4; return t;
}

// ---- Geometri kurucu ----
class Builder {
  constructor() { this.pos = []; this.nor = []; this.uv = []; this.col = []; this.mat = []; }
  // p: indekssiz üçgen konumları
  tris(p, col, mat, crease = .6, uv = null, solid = true) {
    if (solid) { let v = 0; for (let i = 0; i < p.length; i += 9) v += p[i] * (p[i + 4] * p[i + 8] - p[i + 5] * p[i + 7]) + p[i + 1] * (p[i + 5] * p[i + 6] - p[i + 3] * p[i + 8]) + p[i + 2] * (p[i + 3] * p[i + 7] - p[i + 4] * p[i + 6]); if (v < 0) for (let i = 0; i < p.length; i += 9) for (let k = 0; k < 3; k++) { const t = p[i + 3 + k]; p[i + 3 + k] = p[i + 6 + k]; p[i + 6 + k] = t; } }
    const q = []; for (let i = 0; i < p.length; i += 9) { const ax = p[i + 3] - p[i], ay = p[i + 4] - p[i + 1], az = p[i + 5] - p[i + 2], bx = p[i + 6] - p[i], by = p[i + 7] - p[i + 1], bz = p[i + 8] - p[i + 2]; if (Math.hypot(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx) > 1e-7) for (let k = 0; k < 9; k++) q.push(p[i + k]); }
    let g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(q, 3)); if (crease > 0) g = toCreasedNormals(g, crease); else g.computeVertexNormals();
    const N = g.attributes.normal.array, S = 1 / 3.2;
    for (let i = 0; i < q.length; i += 9) {
      const nx = Math.abs(N[i] + N[i + 3] + N[i + 6]), ny = Math.abs(N[i + 1] + N[i + 4] + N[i + 7]), nz = Math.abs(N[i + 2] + N[i + 5] + N[i + 8]);
      for (let k = 0; k < 3; k++) {
        const x = q[i + k * 3], y = q[i + k * 3 + 1], z = q[i + k * 3 + 2]; this.pos.push(x, y, z); this.nor.push(N[i + k * 3], N[i + k * 3 + 1], N[i + k * 3 + 2]);
        if (uv) this.uv.push(uv[(i / 3 + k) * 2], uv[(i / 3 + k) * 2 + 1]); else if (nx > ny && nx > nz) this.uv.push(z * S, y * S); else if (ny > nz) this.uv.push(z * S, x * S + .37); else this.uv.push(x * S, y * S);
        this.col.push(...col, 1); this.mat.push(...mat);
      }
    }
  }
  // Üç.js geometrisi + dönüşüm
  geo(g, m4, col, mat, crease = .6, mirror = false) {
    const n = g.index ? g.toNonIndexed() : g.clone(); n.applyMatrix4(m4); const p = Array.from(n.attributes.position.array); this.tris(p, col, mat, crease);
    if (mirror) this.tris(p.map((v, i) => i % 3 ? v : -v), col, mat, crease); g.dispose(); n.dispose();
  }
  box(x, y, z, w, h, d, col, mat, mirror = false, rx = 0, ry = 0, rz = 0) { this.geo(new THREE.BoxGeometry(w, h, d), mtx(x, y, z, rx, ry, rz), col, mat, .5, mirror); }
  // rings: [[ [x,y,z], ... ], ...] kapalı halkalar arasında örtü
  loft(rings, col, mat, { crease = .6, mirror = false, cap = true, closeRing = true } = {}) {
    const p = [], tri = (a, b, c) => p.push(...a, ...b, ...c), n = rings[0].length;
    for (let i = 0; i < rings.length - 1; i++) for (let j = 0; j < (closeRing ? n : n - 1); j++) { const k = (j + 1) % n, a = rings[i][j], b = rings[i][k], c = rings[i + 1][k], d = rings[i + 1][j]; tri(a, b, c); tri(a, c, d); }
    if (cap) for (const [r, f] of [[rings[0], 0], [rings.at(-1), 1]]) { const c = [0, 1, 2].map((k) => r.reduce((s, v) => s + v[k], 0) / n); for (let j = 0; j < n; j++) f ? tri(c, r[j], r[(j + 1) % n]) : tri(c, r[(j + 1) % n], r[j]); }
    this.tris(p, col, mat, crease); if (mirror) this.tris(p.map((v, i) => i % 3 ? v : -v), col, mat, crease);
  }
  lathe(profile, seg, m4, col, mat, mirror, crease = .5) { // kapalı profil [r,z]
    const rings = []; for (let i = 0; i <= seg; i++) { const a = i / seg * Math.PI * 2; rings.push(profile.map(([r, z]) => [Math.cos(a) * r, Math.sin(a) * r, z])); }
    const p = []; for (let i = 0; i < seg; i++) for (let j = 0; j < profile.length; j++) { const k = (j + 1) % profile.length, a = rings[i][j], b = rings[i][k], c = rings[i + 1][k], d = rings[i + 1][j]; p.push(...a, ...b, ...c, ...a, ...c, ...d); }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); this.geo(g, m4, col, mat, crease, mirror);
  }
  build(ao = true) {
    let g = new THREE.BufferGeometry(); const S = (k, a, n) => g.setAttribute(k, new THREE.Float32BufferAttribute(a, n));
    S('position', this.pos, 3); S('normal', this.nor, 3); S('uv', this.uv, 2); S('aCol', this.col, 4); S('aMat', this.mat, 4);
    g = mergeVertices(g, 1e-4); if (ao) bakeAO(g, this.pos); g.computeBoundingSphere(); return g;
  }
}
const mtx = (x, y, z, rx = 0, ry = 0, rz = 0) => new THREE.Matrix4().makeRotationFromEuler(new THREE.Euler(rx, ry, rz)).setPosition(x, y, z);

// Voksel ızgarasında kısa ışınlarla köşe başına ortam örtmesi
function bakeAO(g, tri) {
  const s = .16, nx = 72, ny = 40, nz = 90, ox = -5.76, oy = -3.2, oz = -7.2, V = new Uint8Array(nx * ny * nz), put = (x, y, z) => { const i = (x - ox) / s | 0, j = (y - oy) / s | 0, k = (z - oz) / s | 0; if (i >= 0 && j >= 0 && k >= 0 && i < nx && j < ny && k < nz) V[(k * ny + j) * nx + i] = 1; };
  for (let i = 0; i < tri.length; i += 9) { const e = Math.max(Math.hypot(tri[i + 3] - tri[i], tri[i + 4] - tri[i + 1], tri[i + 5] - tri[i + 2]), Math.hypot(tri[i + 6] - tri[i], tri[i + 7] - tri[i + 1], tri[i + 8] - tri[i + 2]), Math.hypot(tri[i + 6] - tri[i + 3], tri[i + 7] - tri[i + 4], tri[i + 8] - tri[i + 5])), n = Math.min(24, Math.ceil(e / s)) || 1; for (let a = 0; a <= n; a++) for (let b = 0; b <= n - a; b++) { const u = a / n, v = b / n, w = 1 - u - v; put(tri[i] * w + tri[i + 3] * u + tri[i + 6] * v, tri[i + 1] * w + tri[i + 4] * u + tri[i + 7] * v, tri[i + 2] * w + tri[i + 5] * u + tri[i + 8] * v); } }
  const D = []; for (let i = 0; i < 22; i++) { const y = 1 - (i + .5) / 11, r = Math.sqrt(1 - y * y), a = i * 2.39996; D.push([Math.cos(a) * r, y, Math.sin(a) * r]); }
  const P = g.attributes.position.array, N = g.attributes.normal.array, A = g.attributes.aCol.array;
  for (let i = 0, c = P.length / 3; i < c; i++) {
    const a = N[i * 3], b = N[i * 3 + 1], e = N[i * 3 + 2], x = P[i * 3] + a * .3, y = P[i * 3 + 1] + b * .3, z = P[i * 3 + 2] + e * .3; let open = 0, tot = 0;
    for (const d of D) { const w = d[0] * a + d[1] * b + d[2] * e; if (w < .15) continue; tot += w; let hit = 0; for (let q = 1; q <= 9; q++) { const l = q * .19, I = (x + d[0] * l - ox) / s | 0, J = (y + d[1] * l - oy) / s | 0, K = (z + d[2] * l - oz) / s | 0; if (I < 0 || J < 0 || K < 0 || I >= nx || J >= ny || K >= nz) break; if (V[(K * ny + J) * nx + I]) { hit = 1 - q / 14; break; } } open += w * (1 - hit); }
    A[i * 4 + 3] = tot ? lerp(.12, 1, open / tot) : 1;
  }
}

// Gövde kesiti: z -> [yarı genişlik, tepe, dip, omuz oranı, kenar y, dip oranı]
const ST = [[-6.35, .30, -.16, .34, .55, -.25, .6], [-6.0, .66, .04, .46, .6, -.22, .62], [-5.2, 1.0, .30, .58, .62, -.18, .66], [-4.35, 1.24, .52, .66, .62, -.12, .7], [-3.35, 1.43, 1.12, .72, .56, -.04, .72], [-2.0, 1.56, 1.27, .76, .55, 0, .74], [0, 1.62, 1.26, .78, .56, .02, .76], [2.4, 1.6, 1.18, .74, .58, .04, .76], [4.0, 1.42, 1.0, .6, .6, .08, .74], [4.5, 1.3, .9, .5, .6, .1, .72]];
function station(z) { let i = 0; while (i < ST.length - 2 && z > ST[i + 1][0]) i++; const a = ST[i], b = ST[i + 1], t = clamp((z - a[0]) / (b[0] - a[0])); return a.map((v, k) => lerp(v, b[k], t)); }
// Sağ yarı profil: 0 dip orta,1 dip köşe,2 kenar alt,3 kenar üst,4 omuz,5 tepe orta
function profile(z) { const [, w, t, b, tf, cy, bf] = station(z); return [[0, -b], [w * bf, -b], [w, cy - .1], [w, cy + .12], [w * tf, t - .02], [0, t]]; }
function surf(z, seg, t, off = 0) { const f = (zz) => { const p = profile(zz), a = p[seg], b = p[seg + 1]; return [lerp(a[0], b[0], t), lerp(a[1], b[1], t), zz]; }; const P = f(z), Z = f(z + .05), Y = f(z - .05), p = profile(z), e = [p[seg + 1][0] - p[seg][0], p[seg + 1][1] - p[seg][1], 0], d = [Z[0] - Y[0], Z[1] - Y[1], .1]; let n = [e[1] * d[2] - e[2] * d[1], e[2] * d[0] - e[0] * d[2], e[0] * d[1] - e[1] * d[0]]; const l = Math.hypot(...n); n = n.map((v) => v / l); return P.map((v, k) => v + n[k] * off); }
function bevelRing(h, amt = .1) { // yarım profili pahlayıp aynala
  const o = [h[0]]; for (let i = 1; i < h.length - 1; i++) { const [a, b, c] = [h[i - 1], h[i], h[i + 1]], la = Math.hypot(a[0] - b[0], a[1] - b[1]), lc = Math.hypot(c[0] - b[0], c[1] - b[1]), u = Math.min(.45, amt / la), v = Math.min(.45, amt / lc), A = [lerp(b[0], a[0], u), lerp(b[1], a[1], u)], B = [lerp(b[0], c[0], v), lerp(b[1], c[1], v)]; o.push(A, [(A[0] + B[0]) * .25 + b[0] * .5, (A[1] + B[1]) * .25 + b[1] * .5], B); } o.push(h.at(-1));
  return [...o, ...o.slice(1, -1).reverse().map(([x, y]) => [-x, y])];
}

function buildHull(detail) {
  const B = new Builder(), r = rng(1234), seg = detail ? 24 : 16;
  // 1. Gövde
  const zs = []; for (let i = 0; i < ST.length - 1; i++) { const n = Math.ceil((ST[i + 1][0] - ST[i][0]) / .55); for (let k = 0; k < n; k++) zs.push(lerp(ST[i][0], ST[i + 1][0], k / n)); } zs.push(4.5);
  const ring = (z) => bevelRing(profile(z)).map(([x, y]) => [x, y, z]), NZ = -5.32;
  B.loft([...zs.filter((z) => z < NZ - .1), NZ].map(ring), PAL.tile, M.tile, { crease: .45 }); B.loft([NZ, ...zs.filter((z) => z > NZ + .1)].map(ring), PAL.hull, M.hull, { crease: .45 });
  // Isı kalkanı: burun ve karın karoları (yüzeye oturan kabuk)
  const shell = (z0, z1, s0, t0, s1, t1, off, col, mat, both = true) => { const n = Math.max(1, Math.round((z1 - z0) / .45)), pts = [t0 + s0]; for (let s = s0 + 1; s <= s1 + (t1 > 0 ? 0 : -1); s++) pts.push(s); pts.push(s1 + t1); const p = [], at = (z, v) => { const s = Math.min(4, Math.floor(v - 1e-6 < 0 ? 0 : v === s1 + t1 && t1 === 0 ? v - 1e-6 : v)); return surf(z, s, v - s, off); }; for (let i = 0; i < n; i++) for (let j = 0; j < pts.length - 1; j++) { const a = lerp(z0, z1, i / n), b = lerp(z0, z1, (i + 1) / n), e = 1e-4, P = at(a, pts[j] + e), Q = at(a, pts[j + 1] - e), R = at(b, pts[j + 1] - e), S = at(b, pts[j] + e); p.push(...P, ...Q, ...R, ...P, ...R, ...S); } B.tris(p, col, mat, .5, null, false); if (both) { const m = []; for (let i = 0; i < p.length; i += 9) m.push(-p[i], p[i + 1], p[i + 2], -p[i + 6], p[i + 7], p[i + 8], -p[i + 3], p[i + 4], p[i + 5]); B.tris(m, col, mat, .5, null, false); } };
  shell(-5.4, 4.4, 0, 0, 1, .86, .022, PAL.tile, M.tile);
  // Vurgu şeritleri
  shell(-5.3, -5.12, 3, 0, 5, 0, .010, PAL.accent, M.accent);
  shell(-1.35, -1.12, 3, .0, 4, 0, .010, PAL.accent, M.accent); shell(-1.02, -.96, 3, .0, 4, 0, .010, PAL.accent, M.accent);
  // Radyatörler
  shell(-.1, 3.3, 4, .12, 4, .62, .03, PAL.rad, M.rad); for (let z = 0; z < 3.3; z += .22) { const a = surf(z, 4, .12, .05), b = surf(z, 4, .62, .05); B.box((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, z, Math.abs(a[0] - b[0]), .035, .03, PAL.metal, M.metal, true, 0, 0, Math.atan2(a[1] - b[1], a[0] - b[0])); }
  // 2. Kokpit camları: [z0,z1, segment, t0,t1]
  const pane = (a, b, c, d, glass = true) => { const P = [a, b, c, d]; // dörtgen: çerçeve + cam
    const cen = [0, 1, 2].map((k) => (P[0][k] + P[1][k] + P[2][k] + P[3][k]) / 4), u = P[1].map((v, k) => v - P[0][k]), w = P[3].map((v, k) => v - P[0][k]); let n = [u[1] * w[2] - u[2] * w[1], u[2] * w[0] - u[0] * w[2], u[0] * w[1] - u[1] * w[0]]; const l = Math.hypot(...n); n = n.map((v) => v / l); if (n[1] * 1 + n[0] * Math.sign(cen[0]) * .4 < 0) n = n.map((v) => -v);
    const ins = (p, f, o) => p.map((v, k) => lerp(v, cen[k], f) + n[k] * o), t = [], quad = (A, B2, C2, D) => t.push(...A, ...B2, ...C2, ...A, ...C2, ...D);
    const ring = (f0, o0, f1, o1) => { for (let i = 0; i < 4; i++) { const j = (i + 1) % 4; quad(ins(P[i], f0, o0), ins(P[j], f0, o0), ins(P[j], f1, o1), ins(P[i], f1, o1)); } };
    ring(-.06, 0, -.04, .045); ring(-.04, .045, .10, .045); ring(.10, .045, .13, .012);
    const orient = (t) => { for (let i = 0; i < t.length; i += 9) { const a = [t[i + 3] - t[i], t[i + 4] - t[i + 1], t[i + 5] - t[i + 2]], b = [t[i + 6] - t[i], t[i + 7] - t[i + 1], t[i + 8] - t[i + 2]], m = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]], c = [0, 1, 2].map((k) => (t[i + k] + t[i + 3 + k] + t[i + 6 + k]) / 3 - cen[k] + n[k] * .3); if (m[0] * c[0] + m[1] * c[1] + m[2] * c[2] < 0) for (let k = 0; k < 3; k++) { const q = t[i + 3 + k]; t[i + 3 + k] = t[i + 6 + k]; t[i + 6 + k] = q; } } return t; };
    B.tris(orient(t), PAL.dark, M.dark, .3, null, false);
    const g = []; const q = P.map((p) => ins(p, .12, .016)); g.push(...q[0], ...q[1], ...q[2], ...q[0], ...q[2], ...q[3]); B.tris(orient(g), PAL.black, glass ? M.glass : M.dark, .3, null, false); };
  for (const m of [1, -1]) {
    const X = (p) => [p[0] * m, p[1], p[2]], q = (z0, z1, s, t0, t1, k0 = t0, k1 = t1) => pane(X(surf(z0, s, t0, .004)), X(surf(z0, s, t1, .004)), X(surf(z1, s, k1, .004)), X(surf(z1, s, k0, .004)));
    q(-4.22, -3.44, 4, .06, .93); q(-4.1, -3.42, 3, .52, .92, .38, .92); q(-3.2, -2.5, 3, .38, .88); q(-2.3, -1.75, 3, .42, .86);
  }
  // 3. Kanatlar: gövdeyle kaynaşan kırık delta
  const wing = [[1.1, -2.9, 4.0, .02, .42], [1.6, -1.95, 4.05, .0, .34], [2.4, -.1, 4.1, -.06, .27], [3.3, 1.35, 4.2, -.14, .19], [4.1, 2.5, 4.3, -.22, .12]];
  const foil = (x, le, te, y, h) => { const c = te - le, P = (f, k) => [x, y + h * k, le + c * f]; return [P(0, 0), P(.03, .34), P(.16, .62), P(.42, .72), P(.72, .5), P(.985, .12), P(1, 0), P(.985, -.1), P(.72, -.3), P(.42, -.38), P(.16, -.36), P(.03, -.24)]; };
  const fine = []; for (let i = 0; i < wing.length - 1; i++) for (let k = 0; k < 3; k++) fine.push(wing[i].map((v, j) => lerp(v, wing[i + 1][j], k / 3))); fine.push(wing.at(-1));
  B.loft(fine.map((w) => foil(...w)), PAL.hull2, M.hull, { crease: .5, mirror: true });
  B.loft(fine.map(([x, le, te, y, h]) => foil(x, le - .015, te - .5, y - .012, h * 1.02).map(([a, b, c]) => [a, Math.min(b, y + h * .12), c])), PAL.tile, M.tile, { crease: .5, mirror: true });
  B.loft([0, .33, .66, 1].map((k) => { const x = lerp(1.75, 4.1, k), i = wing.findIndex((w) => w[0] > x + 1e-6), j = i < 1 ? wing.length - 1 : i, t = (x - wing[j - 1][0]) / (wing[j][0] - wing[j - 1][0]), w = wing[j - 1].map((v, q) => lerp(v, wing[j][q], t)); return foil(x, w[1] - .02, w[1] + .34, w[3], w[4] * .8); }), PAL.accent, M.accent, { crease: .5, mirror: true });
  for (const [x, z, w] of [[2.72, 4.0, .55], [3.5, 4.12, .62]]) B.box(x, -.13 - (x - 2.7) * .1, z, w, .07, .42, PAL.dark, M.dark, true, 0, 0, -.1); // elevonlar
  // Kanatçıklar
  const fin = (k) => { const x = 4.08 + k * .5, y = -.22 + k * 1.35, le = lerp(2.45, 3.75, k), te = lerp(4.3, 4.85, k), h = lerp(.075, .03, k), P = (f, s) => [x + h * s, y, lerp(le, te, f)]; return [P(0, 0), P(.12, .9), P(.5, 1), P(1, .1), P(1, -.1), P(.5, -1), P(.12, -.9)]; };
  B.loft([-.05, .25, .5, .78].map(fin), PAL.hull, M.hull, { crease: .5, mirror: true }); B.loft([.78, .9, 1].map(fin), PAL.accent, M.accent, { crease: .5, mirror: true });
  // 4. Motor beşikleri
  const nac = [[-1.35, .16, .1, .0], [-1.1, .34, .27, .01], [-.3, .5, .42, .04], [.9, .6, .52, .08], [2.8, .62, .55, .1], [3.9, .58, .52, .1], [4.35, .5, .46, .1]], NX = 2.16, NY = .34;
  const nring = (z, w, h, dy) => { const o = [], b = .42; for (const [sx, sy] of [[1, 1], [-1, 1], [-1, -1], [1, -1]]) { const pts = [[1, 1 - b], [1 - b * .33, 1 - b * .33], [1 - b, 1]]; for (const p of (sx * sy > 0 ? pts : pts.slice().reverse())) o.push([NX + p[0] * sx * w, NY + dy + p[1] * sy * h, z]); } return o; };
  const nf = []; for (let i = 0; i < nac.length - 1; i++) { const n = Math.ceil((nac[i + 1][0] - nac[i][0]) / .6); for (let k = 0; k < n; k++) nf.push(nac[i].map((v, j) => lerp(v, nac[i + 1][j], k / n))); } nf.push(nac.at(-1));
  B.loft(nf.map((n) => nring(...n)), PAL.hull, M.hull, { crease: .5, mirror: true });
  B.loft([[-1.365, .175, .115, .0], [-1.1, .355, .285, .01], [-.8, .42, .345, .02]].map((n) => nring(...n)), PAL.tile, M.tile, { crease: .5, mirror: true });
  for (const z of [1.15, 1.4, 3.35]) B.loft([[z, .63, .56, .095], [z + (z < 3 ? .1 : .26), .635, .565, .1]].map((n) => nring(...n)), z < 3 ? PAL.accent : PAL.dark, z < 3 ? M.accent : M.dark, { crease: .5, mirror: true });
  // Lüleler: çan + içerde parlayan boğaz
  const bell = (x, y, z, R, L, mirror) => {
    B.lathe([[R * .62, 0], [R * .66, L * .25], [R * .84, L * .62], [R, L], [R * .95, L + .015], [R * .78, L * .6], [R * .5, L * .16], [.02, L * .15], [.02, 0]], seg, mtx(x, y, z), PAL.bell, M.bell, mirror);
    for (const f of [.34, .56, .8]) { const q = lerp(.68, 1, (f - .25) / .75) * R; B.lathe([[q * .93, L * f], [q + .035, L * f], [q + .035, L * f + .045], [q * .95, L * f + .045]], seg, mtx(x, y, z), PAL.metal, M.metal, mirror); }
    B.lathe([[.0, L * .2], [R * .54, L * .2], [R * .54, L * .17], [0, L * .17]], seg, mtx(x, y, z), PAL.black, M.glow, mirror);
    for (let i = 0; i < 6; i++) { const a = i / 6 * 6.283 + .3; B.geo(new THREE.CylinderGeometry(.03, .03, L * .5, 5), mtx(x + Math.cos(a) * R * .74, y + Math.sin(a) * R * .74, z + L * .2, Math.PI / 2, 0, 0), PAL.metal, M.metal, .5, mirror); }
  };
  bell(NX, NY + .1, 4.34, .5, .86, true); bell(.52, .22, 4.48, .31, .55, true);
  B.box(0, .22, 4.55, .3, .5, .16, PAL.dark, M.dark); B.box(0, .62, 4.45, 1.5, .1, .3, PAL.metal, M.metal); B.box(0, -.18, 4.45, 1.6, .1, .3, PAL.metal, M.metal);
  // 5. Sırt omurgası, kenetlenme halkası, antenler
  B.loft([[-1.0, .1, 1.22], [-.7, .3, 1.42], [2.6, .3, 1.36], [3.7, .22, 1.12], [4.3, .12, .9]].map(([z, w, t]) => [[w, t - .3, z], [w, t - .08, z], [w * .7, t, z], [-w * .7, t, z], [-w, t - .08, z], [-w, t - .3, z]]), PAL.dark, M.dark, { crease: .4 });
  B.lathe([[.34, 0], [.5, 0], [.5, .1], [.44, .15], [.34, .15]], seg, mtx(0, 1.25, -1.62, -Math.PI / 2), PAL.metal, M.metal); B.lathe([[0, 0], [.35, 0], [.35, .08], [0, .1]], seg, mtx(0, 1.25, -1.62, -Math.PI / 2), PAL.dark, M.dark);
  for (let i = 0; i < 4; i++) { const a = i * 1.571 + .785; B.box(Math.cos(a) * .42, 1.41, -1.62 + Math.sin(a) * .42, .1, .07, .1, PAL.gold, M.metal, false, 0, -a, 0); }
  B.loft([0, 1].map((k) => { const y = 1.3 + k * .72, z = 2.0 + k * .55, l = lerp(.8, .3, k), h = lerp(.045, .015, k); return [[0, y, z], [h, y, z + l * .3], [0, y, z + l], [-h, y, z + l * .3]]; }), PAL.hull, M.hull, { crease: .3 }); // anten kılıcı
  B.geo(new THREE.SphereGeometry(.3, 14, 5, 0, 6.283, 0, 1.05), mtx(.72, 1.33, 2.85, 2.6, 0, .35), PAL.hull, M.hull, .8); B.geo(new THREE.CylinderGeometry(.03, .05, .3, 6), mtx(.7, 1.22, 2.85), PAL.metal, M.metal);
  for (const [x, z, l] of [[-.5, -.55, .9], [-.62, -.4, .6], [1.05, -4.9, .7]]) B.geo(new THREE.CylinderGeometry(.008, .018, l, 5), mtx(x, x > 1 ? .1 : 1.25 + l / 2, x > 1 ? z - l / 2 : z, x > 1 ? Math.PI / 2 : .25, 0, 0), PAL.metal, M.metal);
  // Burun alıcıları
  B.geo(new THREE.SphereGeometry(.16, 12, 8), mtx(0, -.5, -5.72), PAL.black, [.5, 0, .1, 0], 1); B.box(0, .02, -6.28, .34, .05, .12, PAL.metal, M.metal);
  // 6. RCS blokları
  const rcs = (x, y, z, ry) => { B.box(x, y, z, .1, .2, .34, PAL.dark, M.dark, true, 0, ry); for (const [dy, dz, rx, rz] of [[.12, 0, 0, 0], [-.12, 0, Math.PI, 0], [0, -.09, 0, -Math.PI / 2], [0, .09, 0, -Math.PI / 2]]) B.geo(new THREE.CylinderGeometry(.05, .028, .08, 8), mtx(x + (rz ? .08 : 0), y + dy, z + dz, rx, ry, rz), PAL.bell, M.bell, .5, true); };
  rcs(1.07, -.13, -5.0, .1); rcs(2.79, .44, 3.48, 0);
  // 7. Makine ayrıntıları: siperlerde küçük kutular, borular
  const gb = (x, y, z, sx, sz, n, s) => { for (let i = 0; i < n; i++) { const w = s * (.3 + r()), d = s * (.4 + r() * 1.6), h = s * (.2 + r() * .5); B.box(x + (r() - .5) * sx, y + h * .3, z + (r() - .5) * sz, w, h, d, r() < .15 ? PAL.gold : r() < .5 ? PAL.dark : PAL.hull2, r() < .4 ? M.metal : M.dark, true); } };
  const k = detail > 1 ? 1.5 : detail ? 1 : .55; gb(.16, 1.38, 1.0, .2, 3, 22 * k, .13); gb(1.66, .3, 1.6, .2, 4, 26 * k, .17); gb(2.16, .96, 2.4, .5, 1.2, 14 * k, .14); gb(1.0, 1.1, 3.8, .5, .7, 14 * k, .14); gb(2.16, -.2, 3.2, .7, 1.6, 10 * k, .16);
  for (const [x, y] of [[1.66, .56], [1.72, .5], [1.78, .44]]) B.geo(new THREE.CylinderGeometry(.03, .03, 4.4, 6), mtx(x, y, 1.6, Math.PI / 2), x > 1.7 ? PAL.gold : PAL.metal, M.metal, .8, true);
  // Seyir ışıkları
  const lamp = (x, y, z, s, kind) => B.geo(new THREE.SphereGeometry(s, 8, 6), mtx(x, y, z), PAL.black, [.5, 0, .3, kind], 1);
  lamp(4.6, 1.12, 4.45, .055, KIND.green); lamp(-4.6, 1.12, 4.45, .055, KIND.red); lamp(4.12, -.22, 2.62, .05, KIND.green); lamp(-4.12, -.22, 2.62, .05, KIND.red); lamp(0, 2.05, 2.75, .045, KIND.strobe); lamp(0, -.8, .6, .05, KIND.strobe);
  // Yan ışık şeritleri ve ambar kapağı lombozları
  for (const z of [.3, .75, 1.2]) B.box(1.0, .92, z - 1.5, .02, .05, .2, PAL.black, [.5, 0, .5, KIND.warm], true, 0, 0, .55);
  // Gövde yazısı (motor beşiği yanlarında)
  for (const m of [1, -1]) { const X = 2.803 * m, z0 = m > 0 ? 3.22 : 1.62, z1 = m > 0 ? 1.62 : 3.22, P = [[X, .24, z0], [X, .24, z1], [X, .64, z1], [X, .64, z0]]; B.tris([...P[0], ...P[1], ...P[2], ...P[0], ...P[2], ...P[3]], PAL.dark, [0, 0, .6, KIND.decal], .1, [0, 0, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1], false); }
  return B.build();
}

function buildGear() { // iniş takımı + biniş merdiveni; ayak tabanı y = -2.05
  const B = new Builder(), G = -2.05;
  const leg = (x, z, m) => {
    B.geo(new THREE.CylinderGeometry(.085, .1, 1.1, 10), mtx(x, -1.02, z, 0, 0, 0), PAL.hull2, M.hull, .7, m); B.geo(new THREE.CylinderGeometry(.055, .055, .9, 10), mtx(x, -1.55, z), PAL.metal, [.5, 1, .15, 0], .7, m);
    B.geo(new THREE.CylinderGeometry(.035, .035, 1.15, 7), mtx(x, -1.12, z + .38, .72), PAL.metal, M.metal, .7, m); B.geo(new THREE.CylinderGeometry(.03, .03, .7, 6), mtx(x + (x ? .16 : .12), -1.35, z, 0, 0, .4), PAL.gold, M.metal, .7, m);
    B.loft([[0, .34], [.07, .34], [.15, .2], [.19, .1]].map(([h, s]) => { const o = []; for (let i = 0; i < 10; i++) { const a = i / 10 * 6.283; o.push([x + Math.cos(a) * s, G + h, z + Math.sin(a) * s * 1.25]); } return o; }), PAL.dark, M.dark, { mirror: m });
    for (const s of [-1, 1]) if (!m || s > 0) B.box(x + s * .3, -.95, z, .035, .62, 1.0, PAL.hull, M.hull, m, 0, 0, s * .22);
    B.box(x, -.74, z, .5, .08, .95, PAL.black, M.dark, m);
  };
  leg(0, -4.1, false); leg(1.75, 2.3, true);
  // rampa: gövde altından öne iner
  B.box(0, -1.42, -1.55, .95, .07, 2.0, PAL.dark, M.dark, false, .69); for (let i = 0; i < 7; i++) { const t = i / 6 - .5; B.box(0, -1.38 + t * 1.12, -1.55 - t * -1.36, .9, .03, .05, PAL.metal, M.metal, false, .69); }
  for (const x of [-.46, .46]) B.box(x, -1.36, -1.55, .03, .04, 1.9, PAL.black, [.5, 0, .5, KIND.warm], false, .69);
  B.box(0, -.77, -.75, .9, .03, .8, PAL.black, [.5, 0, .5, KIND.warm]);
  return B.build();
}

export function createHullMaterial(quality) {
  const size = quality.detail > 1 ? 1024 : 512, hull = panelTexture(size), tile = tileTexture(size), decal = decalTexture();
  const u = { uTile: { value: tile }, uDecal: { value: decal }, uT: { value: 0 }, uThr: { value: 0 }, uHeat: { value: 0 }, uFlow: { value: new THREE.Vector3(0, 0, -1) },
    uPDir: { value: new THREE.Vector3(0, -1, 0) }, uPCos: { value: 0 }, uPCol: { value: new THREE.Color(0, 0, 0) }, uSky: { value: new THREE.Color(.006, .008, .012) }, uHemi: { value: 0 }, uIn: { value: 1 }, uSunL: { value: 1 } };
  const m = new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 1, metalness: 1, normalMap: hull, normalScale: new THREE.Vector2(.75, .75) });
  m.onBeforeCompile = (s) => {
    Object.assign(s.uniforms, u);
    s.vertexShader = 'attribute vec4 aCol,aMat;varying vec4 vCol,vMat;varying vec3 vO,vON;\n' + s.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\nvCol=aCol;vMat=aMat;vO=position;vON=normal;');
    s.fragmentShader = `varying vec4 vCol,vMat;varying vec3 vO,vON;uniform sampler2D uTile,uDecal;uniform float uT,uThr,uHeat,uPCos,uHemi,uIn;uniform vec3 uFlow,uPDir,uPCol,uSky;vec4 gD;float gK;\n` + s.fragmentShader
      .replace('void main() {', `${NOISE}
vec3 shipEnv(vec3 d,float r,vec3 pc,vec3 sk){float c=dot(d,uPDir),s=.03+r*r*.9;float e=smoothstep(uPCos-s,uPCos+s,c);return mix(sk,pc,e);}
void main() {`)
      .replace('#include <color_fragment>', `gK=floor(vMat.w+.5);
gD=mix(texture2D(normalMap,vNormalMapUv),texture2D(uTile,vNormalMapUv*1.35),step(.75,vMat.x));if(vMat.x>.25&&vMat.x<.75)gD=vec4(.5,.5,.5,.86);
if(gK==7.&&texture2D(uDecal,vNormalMapUv).a<.45)discard;if(gK==7.)gD=vec4(.5,.5,.5,.8);
float grime=vnoise(vec3(vO.xy*2.6,vO.z*.55));float fine=vnoise(vO*vec3(9.,9.,2.2));
float soot=smoothstep(2.2,5.2,vO.z)*(.35+.65*grime);
float wear=smoothstep(.62,.8,grime*.6+fine*.45);
vec3 base=vCol.rgb*gD.a*1.12;base=mix(base,base*vec3(.80,.74,.66),smoothstep(.35,.85,grime)*.6);base*=1.-soot*.55*(1.-vMat.y);
base=mix(base,vec3(.42,.41,.39)*gD.a,wear*.3*step(vMat.x,.2)*step(gK,.5));
if(vMat.y>.85&&vMat.x>.25&&vO.z>4.3){float h=smoothstep(4.4,5.3,vO.z);base=mix(base,mix(vec3(.55,.36,.2),vec3(.2,.26,.5),h),.45);}
diffuseColor.rgb=base;`)
      .replace('#include <roughnessmap_fragment>', 'float roughnessFactor=clamp(vMat.z+(gD.b-.5)*.42*step(vMat.x,.9)*step(gK,.5)+(grime-.5)*.22*step(gK,.5),.05,1.);')
      .replace('#include <metalnessmap_fragment>', 'float metalnessFactor=vMat.y;')
      .replace('#include <normal_fragment_maps>', 'vec3 mapN=vec3((gD.rg*2.-1.)*normalScale,1.);normal=normalize(tbn*mapN);')
      .replace('#include <emissivemap_fragment>', `
if(gK==1.){vec3 V=normalize(vViewPosition);float f=max(dot(normal,V),0.);vec3 q=vO*vec3(1.,1.4,1.)+normalize(vec3(V.xy,V.z+.2))*.55;
 float lamp=smoothstep(.12,.0,abs(fract(q.z*1.1+.2)-.5)-.05)*smoothstep(.55,.9,vnoise(q*2.3)+.25);float seat=smoothstep(.35,.62,vnoise(q*vec3(2.6,2.,2.6)));
 totalEmissiveRadiance+=uIn*(vec3(1.,.52,.2)*(.10+.75*lamp)*mix(.25,1.,seat)+vec3(.1,.5,.7)*.35*smoothstep(.72,.8,vnoise(q*7.)))*(.35+.65*f);}
else if(gK==2.)totalEmissiveRadiance+=mix(vec3(1.2,.28,.06)*.5,vec3(3.2,6.5,13.),smoothstep(0.,.35,uThr))*(.25+uThr*1.6);
else if(gK==3.)totalEmissiveRadiance+=vec3(7.,.25,.12);
else if(gK==4.)totalEmissiveRadiance+=vec3(.15,6.,1.6);
else if(gK==5.)totalEmissiveRadiance+=vec3(14.)*pow(max(0.,1.-fract(uT*.8)*7.),2.);
else if(gK==6.)totalEmissiveRadiance+=vec3(3.4,1.9,.8)*uIn;
if(uHeat>.001){float w=max(dot(normalize(vON),uFlow),0.);float n=vnoise(vO*2.5+uFlow*uT*3.);totalEmissiveRadiance+=uHeat*(vec3(3.2,.75,.12)*w*w*(.55+n*.8)+vec3(1.8,1.2,.7)*pow(w,8.)*1.5+vec3(.16,.035,.05));}
if(vO.z>4.36&&vMat.y>.85)totalEmissiveRadiance+=vec3(.5,.9,1.8)*uThr*.16*smoothstep(5.4,4.5,vO.z);`)
      .replace('#include <lights_fragment_end>', `#include <lights_fragment_end>
{float ao=vCol.a;vec3 pc=uPCol,sk=uSky;
#if NUM_HEMI_LIGHTS > 0
 pc=mix(pc,hemisphereLights[0].groundColor*.32,uHemi);sk=mix(sk,hemisphereLights[0].skyColor*.32,uHemi);
#endif
 vec3 Nw=normalize(geometryNormal*mat3(viewMatrix)),Rw=normalize(reflect(-geometryViewDir,geometryNormal)*mat3(viewMatrix));
 vec3 dif=shipEnv(Nw,1.,pc,sk);
 reflectedLight.directDiffuse*=mix(.45,1.,ao);reflectedLight.directSpecular*=mix(.3,1.,ao);
 reflectedLight.indirectDiffuse*=ao;reflectedLight.indirectDiffuse+=dif*(1.-uHemi)*material.diffuseColor*ao;
 float gl=gK==1.?1.5:1.;reflectedLight.indirectSpecular+=shipEnv(Rw,material.roughness,pc,sk)*EnvironmentBRDF(geometryNormal,geometryViewDir,material.specularColor,material.specularF90,material.roughness)*ao*gl;}`);
  };
  m.customProgramCacheKey = () => 'ufuk-hull';
  m.addEventListener('dispose', () => { hull.dispose(); tile.dispose(); decal.dispose(); }); // disposeTree yeterli olsun
  return { material: m, u, dispose() { m.dispose(); } };
}

/** Gemi modeli. Dönüş: Group; ayak tabanı grubun y=0 düzleminde (opts.flight ise ağırlık merkezi 0'da, takım kapalı). */
export function buildShipModel(quality = { detail: 1 }, opts = {}) {
  const g = new THREE.Group(), inner = new THREE.Group(), mat = createHullMaterial(quality), hull = new THREE.Mesh(buildHull(quality.detail), mat.material); g.name = 'ship'; hull.name = 'hull';
  const sh = !!opts.shadow || !opts.flight; hull.castShadow = hull.receiveShadow = sh; inner.add(hull); g.add(inner);
  if (!opts.flight) { const gear = new THREE.Mesh(buildGear(), mat.material); gear.castShadow = gear.receiveShadow = true; inner.add(gear); inner.position.y = 2.05; mat.u.uHemi.value = 1; mat.u.uSky.value.setRGB(0, 0, 0); }
  // Landed kullanımda bir kare güncellemesi: kısa flaş ışığı için zaman
  hull.onBeforeRender = () => { if (!opts.flight) mat.u.uT.value = performance.now() / 1000 % 1000; };
  g.userData = { uniforms: mat.u, length: 11.8, span: 9.2, height: 4.1, inner, dispose() { inner.children.forEach((c) => c.geometry.dispose()); mat.dispose(); } };
  return g;
}
