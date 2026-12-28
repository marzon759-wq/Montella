// The giant endless trunk. Every ring segment is one merged vertex-coloured mesh plus one additive halo mesh.
// Geometries are built once per season variant (time-sliced), so recycling a segment only swaps a pointer.
// Bark takes its colour from the world height in the vertex shader, so season borders blend smoothly.
import * as THREE from 'three';
import { TAU, SEASONS, SEASON_H, clamp, lerp, makeRng } from './config.js';

const SEG_H = 10;                 // SEASON_H / SEG_H is an integer: segments line up with the seasons
const PER_SEASON = SEASON_H / SEG_H;
const SLOTS = 5;                  // covers cameraY-14 .. cameraY+26
const RIDGES = 18, STEP = TAU / RIDGES;
const TWIST = STEP * 3;           // ridge twist per segment; the crack pattern repeats every 3 ridges
const TURN = STEP * 12;           // segment n is turned by n*TURN, so vines and ridges join at the borders
const VARIANTS = 3;               // plus one transition variant per season
const LIP = [0.1, 0.85, 1.6];     // where the first bark plate of ridge j%3 starts
const CORE_R = 2.74;

// ---------- primitive shapes (indexed, plain arrays) ----------
function proto(g, flat = false) {
  if (flat && g.index) g = g.toNonIndexed();
  if (flat) g.computeVertexNormals();
  const pos = g.attributes.position.array, nor = g.attributes.normal.array, n = pos.length / 3;
  const idx = g.index ? Array.from(g.index.array) : Array.from({ length: n }, (_, i) => i);
  g.computeBoundingBox();
  const y0 = g.boundingBox.min.y, h = g.boundingBox.max.y - y0 || 1;
  const v = new Float32Array(n);
  for (let i = 0; i < n; i++) v[i] = (pos[i * 3 + 1] - y0) / h;   // 0 bottom .. 1 top, for gradients
  return { pos, nor, idx, v, n };
}
// Fan around a centre point, facing +z (pts run counter clockwise)
function fan(pts, c) {
  const p = [];
  pts.forEach((a, i) => p.push(...c, ...a, ...pts[(i + 1) % pts.length]));
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3));
  g.computeVertexNormals();
  return proto(g);
}
const star = (n) => Array.from({ length: n }, (_, i) => {
  const a = i / n * TAU, dip = i % 3 === 0, r = dip ? 0.5 : 0.98;   // three points per petal
  return [Math.cos(a) * r, Math.sin(a) * r, dip ? 0 : 0.16];
});
function makeProtos() {
  const lathe = (pts, n) => proto(new THREE.LatheGeometry(pts.map((p) => new THREE.Vector2(p[0], p[1])), n));
  return {
    ball: proto(new THREE.SphereGeometry(1, 8, 5)),
    bead: proto(new THREE.SphereGeometry(1, 6, 3)),
    pebble: proto(new THREE.IcosahedronGeometry(1, 0), true),
    bud: proto(new THREE.OctahedronGeometry(1, 0), true),
    dome: proto(new THREE.SphereGeometry(1, 9, 2, 0, TAU, 0, Math.PI / 2)),
    cone: proto(new THREE.ConeGeometry(1, 1, 6, 1, true)),
    rod: proto(new THREE.CylinderGeometry(0.7, 1, 1, 6, 1, true)),
    pipe: proto(new THREE.CylinderGeometry(1, 1, 1, 6, 1)),
    box: proto(new THREE.BoxGeometry(1, 1, 1)),
    hoop: proto(new THREE.TorusGeometry(1, 0.2, 4, 11)),
    arch: proto(new THREE.TorusGeometry(1, 0.2, 4, 8, Math.PI)),
    disc: proto(new THREE.CircleGeometry(1, 12)),
    halfDisc: proto(new THREE.CircleGeometry(1, 8, 0, Math.PI)),
    crystal: lathe([[0, 0], [0.75, 0.05], [1, 1.5], [0, 2.4]], 5),
    cap: lathe([[0.1, -0.1], [0.95, -0.12], [1, 0.05], [0.72, 0.36], [0, 0.5]], 8),   // shelf mushroom
    leaf: fan([[0, 0, 0], [-0.3, -0.2, 0], [-0.34, -0.55, -0.02], [0, -1, -0.08], [0.34, -0.55, -0.02], [0.3, -0.2, 0]], [0, -0.45, 0.13]),
    flower: fan(star(15), [0, 0, 0.02]),
  };
}

// ---------- merge helper: appends shapes into scratch arrays, then bakes a compact geometry ----------
const MAX_V = 40000;
const S = {
  pos: new Float32Array(MAX_V * 3), nor: new Int8Array(MAX_V * 4), col: new Uint8Array(MAX_V * 4),
  fx: new Uint8Array(MAX_V * 4), idx: new Uint16Array(MAX_V * 3), v: 0, i: 0,
};
const H = { pos: new Float32Array(9000 * 3), col: new Uint8Array(9000 * 3), v: 0 };   // halos (non indexed)
const nm = new THREE.Matrix3(), V = new THREE.Vector3(), N = new THREE.Vector3();
const colorCache = new Map();
const C = (hex) => { let c = colorCache.get(hex); if (!c) colorCache.set(hex, c = new THREE.Color(hex)); return c; };
const g8 = (x) => Math.round(clamp(x, 0, 1) * 255);

// bark: colour is a brightness (1 = the season's bark colour). sway/glow 0..1, phase for blinking and swaying
function vert(x, y, z, nx, ny, nz, r, g, b, bark, sway, glow, phase) {
  const i = S.v++, a = i * 3, q = i * 4, k = bark ? 0.5 : 1;
  S.pos[a] = x; S.pos[a + 1] = y; S.pos[a + 2] = z;
  S.nor[q] = nx * 127; S.nor[q + 1] = ny * 127; S.nor[q + 2] = nz * 127;
  S.col[q] = g8(r * k); S.col[q + 1] = g8(g * k); S.col[q + 2] = g8(b * k); S.col[q + 3] = 255;
  S.fx[q] = bark ? 255 : 0; S.fx[q + 1] = g8(sway); S.fx[q + 2] = g8(glow); S.fx[q + 3] = g8(phase);
}
// c0/c1 = bottom/top colour: hex string, or a number = bark brightness
function put(p, m, c0, c1 = c0, o = {}) {
  const bark = typeof c0 === 'number', base = S.v;
  const A = bark ? null : C(c0), B = bark ? null : C(c1), e = o.shade ?? 1, w = o.sway || 0, ph = o.phase || 0;
  nm.getNormalMatrix(m);
  for (let i = 0; i < p.n; i++) {
    V.fromArray(p.pos, i * 3).applyMatrix4(m);
    N.fromArray(p.nor, i * 3).applyMatrix3(nm).normalize();
    const t = p.v[i];
    if (bark) { const k = lerp(c0, c1, t); vert(V.x, V.y, V.z, N.x, N.y, N.z, k, k, k, 1, w, 0, ph); }
    else vert(V.x, V.y, V.z, N.x, N.y, N.z, lerp(A.r, B.r, t) * e, lerp(A.g, B.g, t) * e, lerp(A.b, B.b, t) * e, 0, w, o.glow || 0, ph);
  }
  for (const i of p.idx) S.idx[S.i++] = base + i;
}
const qa = new THREE.Vector3(), qb = new THREE.Vector3(), qn = new THREE.Vector3();
// Flat quad a b c d (counter clockwise from outside); k = brightness or [r,g,b]; k2 for the c,d edge
function quad(a, b, c, d, k, k2 = k) {
  qa.set(c[0] - a[0], c[1] - a[1], c[2] - a[2]); qb.set(d[0] - b[0], d[1] - b[1], d[2] - b[2]);
  qn.crossVectors(qa, qb).normalize();
  const i = S.v;
  [a, b, c, d].forEach((p, n) => {
    const s = n > 1 ? k2 : k;
    if (typeof s === 'number') vert(p[0], p[1], p[2], qn.x, qn.y, qn.z, s, s, s, 1, 0, 0, 0);
    else vert(p[0], p[1], p[2], qn.x, qn.y, qn.z, s[0], s[1], s[2], 0, 0, 0, 0);
  });
  for (const o of [0, 1, 2, 0, 2, 3]) S.idx[S.i++] = i + o;
}
const M0 = new THREE.Matrix4(), E = new THREE.Euler(), Q = new THREE.Quaternion(), P3 = new THREE.Vector3(), S3 = new THREE.Vector3();
const local = (x, y, z, sx = 1, sy = sx, sz = sx, rx = 0, ry = 0, rz = 0) =>
  new THREE.Matrix4().compose(P3.set(x, y, z), Q.setFromEuler(E.set(rx, ry, rz)), S3.set(sx, sy, sz));
// Frame on the bark: x = right, y = up, z = outward
const frame = (th, y, r) => new THREE.Matrix4().makeRotationY(th).multiply(M0.makeTranslation(0, y, r));
const at = (f, ...a) => f.clone().multiply(local(...a));

// Soft additive disc
function halo(f, z, r, hex, power) {
  const c = C(hex), n = 12, steps = [[0, 1], [0.3, 0.46], [0.6, 0.12], [1, 0]];
  const add = (x, y, p) => {
    V.set(x, y, z).applyMatrix4(f); V.toArray(H.pos, H.v * 3);
    H.col[H.v * 3] = g8(c.r * p); H.col[H.v * 3 + 1] = g8(c.g * p); H.col[H.v * 3 + 2] = g8(c.b * p); H.v++;
  };
  for (let i = 0; i < n; i++) {
    const a = i / n * TAU, b = (i + 1) / n * TAU;
    const ax = Math.cos(a) * r, ay = Math.sin(a) * r, bx = Math.cos(b) * r, by = Math.sin(b) * r;
    for (let j = 0; j < 3; j++) {
      const [u, p] = steps[j], [w, q] = steps[j + 1];
      add(ax * u, ay * u, p * power); add(ax * w, ay * w, q * power); add(bx * w, by * w, q * power);
      if (j) { add(ax * u, ay * u, p * power); add(bx * w, by * w, q * power); add(bx * u, by * u, p * power); }
    }
  }
}
function bake(sphereY, sphereR) {
  const attr = (a, n, norm) => new THREE.BufferAttribute(a.slice(0, S.v * n), n, norm);
  const solid = new THREE.BufferGeometry(), glow = new THREE.BufferGeometry();
  solid.setAttribute('position', attr(S.pos, 3, false));
  solid.setAttribute('normal', attr(S.nor, 4, true));
  solid.setAttribute('color', attr(S.col, 4, true));
  solid.setAttribute('fx', attr(S.fx, 4, true));
  solid.setIndex(new THREE.BufferAttribute(S.idx.slice(0, S.i), 1));
  glow.setAttribute('position', new THREE.BufferAttribute(H.pos.slice(0, H.v * 3), 3));
  glow.setAttribute('color', new THREE.BufferAttribute(H.col.slice(0, H.v * 3), 3, true));
  solid.boundingSphere = glow.boundingSphere = new THREE.Sphere(new THREE.Vector3(0, sphereY, 0), sphereR);
  S.v = S.i = H.v = 0;
  return { solid, glow };
}

// ---------- bark ----------
// Season dressing of the upper end of a bark plate: [colour, chance]
const TOPPING = { bahar: ['#6f9a4a', 0.35], yaz: ['#4f8436', 0.6], sonbahar: ['#a8763a', 0.3], kis: ['#e9f4ff', 0.85], yildiz: ['#6a58c4', 0.4] };
const PROFILE = [[-1, 0], [-0.74, 0.8], [0, 1], [0.74, 0.8], [1, 0]];
function plate(rng, j, y0, y1, season, radius = null) {
  const h = 0.3 + rng() * 0.2, tone = 0.86 + rng() * 0.36, bend = (rng() - 0.5) * 0.07, len = y1 - y0;
  const cut = Math.min(0.3, len * 0.2), slant = (rng() - 0.5) * 0.35, grid = [];
  const rows = [[0.03, 0.35, 0.04, 1], [cut * 0.8, 0.92, 0.9, 1], [len * 0.5, 1, 1.05, 0.3], [len - cut, 0.93, 1, 1], [len - 0.03, 0.5, 0.12, 1]];
  for (const [dy, w, z, sl] of rows) grid.push(PROFILE.map(([u, k]) => {
    const y = y0 + dy + u * slant * sl;
    const th = (j + 0.5) * STEP + TWIST * y / SEG_H + u * w * STEP * 0.475 + bend * Math.sin(dy / len * 3.1);
    const r = (radius ? radius(y) : CORE_R) + h * k * z;
    return [Math.sin(th) * r, y, Math.cos(th) * r];
  }));
  const top = TOPPING[season], dressed = rng() < top[1], tc = C(top[0]), side = rng() < 0.5 ? 1 : 2;
  const mossy = !radius && season !== 'kis' && rng() < 0.16;
  for (let r = 0; r < 4; r++) for (let c = 0; c < 4; c++) {
    const edge = c === 0 || c === 3;
    let k = tone * (edge ? 0.62 : c === 1 ? 1.06 : 0.96), k2 = k;
    if (r === 0) { k *= 0.55; k2 = k * 1.5; }
    if (r === 3) { k *= 1.14; k2 = k; }
    if (r === 2 && !edge) k2 *= 1.12;
    if (dressed && (r === 3 || (r === 2 && mossy && c === side))) {
      const e = (edge ? 0.72 : 1) * (0.88 + 0.12 * tone); k = k2 = [tc.r * e, tc.g * e, tc.b * e];
    }
    quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c], k, k2);
  }
}
function core(y0, y1, rows, radius) {
  const n = 36, p = (i, y) => { const a = i / n * TAU + TWIST * y / SEG_H, r = radius(y) - (i % 2 ? 0 : 0.06); return [Math.sin(a) * r, y, Math.cos(a) * r]; };
  for (let r = 0; r < rows; r++) for (let i = 0; i < n; i++) {
    const a = lerp(y0, y1, r / rows), b = lerp(y0, y1, (r + 1) / rows);
    quad(p(i, a), p(i + 1, a), p(i + 1, b), p(i, b), 0.4);
  }
}

// ---------- decoration ----------
const IVY = {
  bahar: { stem: '#5f7a3c', leaf: ['#6fa84a', '#8cbf5a', '#5b9446'], step: 0.42, size: 0.4 },
  yaz: { stem: '#4a6b2c', leaf: ['#357f3a', '#4f9f3f', '#2c6e38', '#72b347'], step: 0.27, size: 0.52 },
  sonbahar: { stem: '#6e4426', leaf: ['#d4672a', '#b8402c', '#d99a35', '#a5562a'], step: 0.31, size: 0.47 },
  kis: { stem: '#77799a', leaf: ['#7fa3b8', '#9dbccd', '#5f8a94'], step: 0.72, size: 0.34 },
  yildiz: { stem: '#5a48b0', leaf: ['#4a7fc8', '#8a55c8', '#4fa3c4'], step: 0.44, size: 0.4 },
};
const MUSH = { bahar: ['#d9a88a', '#f3dcc4'], yaz: ['#c9843e', '#efcf98'], sonbahar: ['#a8542e', '#e8b47c'], kis: ['#8f9cc0', '#e6eefc'], yildiz: ['#5a4fc0', '#8fe6f0'] };
const MOSS = { bahar: ['#5f8a3e', '#86b257'], yaz: ['#3f7030', '#6ba044'], sonbahar: ['#7d6a30', '#a98f42'], kis: ['#c4daf0', '#ffffff'], yildiz: ['#4a3f9c', '#7a62cc'] };
const DOOR = { bahar: '#b8607a', yaz: '#3f8a78', sonbahar: '#b0632c', kis: '#4a6cae', yildiz: '#6d48c0' };
const ROOF = { bahar: '#c96a86', yaz: '#c9803a', sonbahar: '#9a4430', kis: '#5f78b8', yildiz: '#6a4cc0' };
const SNOW = ['#dcecff', '#ffffff'];

function decorate(D, rng, ctx) {
  const pick = (a) => a[Math.floor(rng() * a.length)];
  const R = (a, b) => a + rng() * (b - a);
  const taken = [];                                    // occupied spots {th,y,r}
  const free = (th, y, r) => taken.every((t) => {
    let d = th - t.th; d -= TAU * Math.round(d / TAU);
    const x = d * 3.2, z = y - t.y, s = r + t.r;
    return x * x + z * z > s * s;
  });
  const leaf = (f, x, y, z, size, rz, c, sway = 0.25) =>
    put(D.leaf, at(f, x, y, z, size, size, size, R(-0.5, 0.05), R(-0.4, 0.4), rz), c, c, { sway, phase: rng(), shade: R(0.85, 1.12) });
  const flower = (f, x, y, z, s, c, mid = '#ffd76a') => {
    const m = at(f, x, y, z, s, s, s, R(-0.4, 0.1), R(-0.4, 0.4), rng() * TAU);
    put(D.flower, m, c); put(D.bud, m.multiply(local(0, 0, 0.12, 0.3, 0.3, 0.18)), mid);
  };
  const blossomColor = () => pick(['#f29dbd', '#f7bfd2', '#ee86ad', '#fbe3ea']);

  const parts = {
    // ---- homes ----
    window(f, s) {
      const z = 0.42, lit = pick(['#ffc861', '#ffb347', '#ffd982']), kind = rng();
      put(D.hoop, at(f, 0, 0, z, 0.56, 0.62, 0.75), 0.9, 1.5);
      if (kind < 0.3) {                                // dark hollow, somebody looks out
        put(D.disc, at(f, 0, 0, z - 0.06, 0.55, 0.6, 1), '#1d1016', '#3a2018', { glow: 0.8 });
        const phase = R(0.1, 1), c = s === 'yildiz' ? '#8ff6ff' : '#ffe27a';
        for (const k of [-1, 1]) {
          put(D.disc, at(f, k * 0.19, 0.02, z + 0.03, 0.15, 0.18, 1), c, c, { glow: 1, phase });
          put(D.disc, at(f, k * 0.17, 0, z + 0.045, 0.07, 0.1, 1), '#1d1016', '#1d1016', { glow: 0.8 });
        }
      } else {
        put(D.disc, at(f, 0, 0, z - 0.06, 0.55, 0.6, 1), '#ff9a3c', lit, { glow: 0.95 });
        put(D.box, at(f, 0, 0, z, 0.07, 1.12, 0.09), 0.75, 1.1);
        put(D.box, at(f, 0, 0.02, z, 1.02, 0.07, 0.09), 1);
        halo(f, z + 0.14, 1.5, '#ff9d3a', 0.42);
      }
      // sill with a flower box / snow / pumpkins
      put(D.box, at(f, 0, -0.68, z + 0.05, 1.15, 0.12, 0.34), 0.95, 1.35);
      if (s === 'kis') {
        put(D.ball, at(f, 0, -0.6, z + 0.05, 0.58, 0.1, 0.18), ...SNOW);
        put(D.arch, at(f, 0, 0.06, z + 0.06, 0.62, 0.64, 0.6), ...SNOW);
      } else for (let i = -2; i <= 2; i++) {
        const x = i * 0.22, zz = z + 0.1;
        if (s === 'sonbahar') { if (i % 2 === 0) parts.pumpkin(at(f, x * 1.1, -0.53, zz, 0.55)); continue; }
        leaf(f, x, -0.42, zz, 0.26, i * -0.3 + R(-0.3, 0.3), pick(IVY[s].leaf), 0);
        if (i % 2) flower(f, x, -0.42, zz + 0.08, 0.16, s === 'yaz' ? pick(['#f0b63a', '#e87a4a']) : s === 'yildiz' ? '#a58cff' : blossomColor());
      }
      if (kind > 0.6) {                                // small pointed awning
        put(D.cone, at(f, 0, 0.92, z - 0.12, 0.92, 0.72, 0.42), ROOF[s]);
        if (s === 'kis') put(D.cone, at(f, 0, 1.06, z - 0.1, 0.68, 0.58, 0.36), ...SNOW);
      }
    },
    door(f, s) {
      const z = 0.4, c = DOOR[s];
      put(D.arch, at(f, 0, 0.15, z, 0.5, 0.5, 0.8), 1.4);
      for (const k of [-1, 1]) put(D.box, at(f, k * 0.5, -0.24, z, 0.19, 0.82, 0.26), 0.95, 1.35);
      put(D.halfDisc, at(f, 0, 0.14, z + 0.02, 0.46, 0.46, 1), c);
      put(D.box, at(f, 0, -0.25, z - 0.08, 0.9, 0.8, 0.2), c, c, { shade: 0.95 });
      for (const k of [-1, 1]) put(D.box, at(f, k * 0.15, -0.2, z + 0.025, 0.025, 0.86, 0.02), c, c, { shade: 0.6 });
      put(D.disc, at(f, 0, 0.2, z + 0.05, 0.19), '#ffb347', '#ffe08a', { glow: 0.95 });
      put(D.hoop, at(f, 0, 0.2, z + 0.05, 0.2, 0.2, 0.3), 1.4);
      put(D.bead, at(f, 0.3, -0.25, z + 0.07, 0.055), '#ffd76a', '#fff0b0');
      halo(f, z + 0.16, 1.0, '#ff9d3a', 0.34);
      put(D.dome, at(f, 0, -0.82, z - 0.14, 0.72, 0.14, 0.46), 1.0, 1.45);         // step
      put(D.ball, at(f, 0, -0.83, z - 0.14, 0.72, 0.13, 0.44), 0.7, 0.9);
      if (s === 'kis') { put(D.arch, at(f, 0, 0.2, z, 0.59, 0.59, 0.7), ...SNOW); put(D.dome, at(f, 0, -0.77, z - 0.14, 0.66, 0.13, 0.42), ...SNOW); }
      parts.lantern(at(f, 0.85, 0.42, 0.02, 0.9), s);
    },
    lantern(f, s) {
      const c = s === 'yildiz' ? '#7feaff' : '#ffc45a';
      put(D.rod, at(f, 0, 0.36, 0.28, 0.05, 0.55, 0.05, 1.35), 0.9, 1.2);
      put(D.pipe, at(f, 0, 0.24, 0.5, 0.012, 0.2, 0.012), '#4a3a34');
      put(D.pipe, at(f, 0, 0, 0.5, 0.13, 0.26, 0.13), c, '#fff0b8', { glow: 0.99 });
      put(D.cone, at(f, 0, 0.19, 0.5, 0.21, 0.16, 0.21), '#5a4438', '#7a5c48');
      put(D.pipe, at(f, 0, -0.15, 0.5, 0.16, 0.05, 0.16), '#5a4438', '#7a5c48');
      halo(f, 0.6, 0.9, c, 0.42);
    },
    ladder(f) {                                        // rope ladder
      for (const k of [-1, 1]) put(D.pipe, at(f, k * 0.24, 0, 0.42, 0.03, 1.9, 0.03), '#b99a68');
      for (let i = 0; i < 7; i++) put(D.box, at(f, 0, 0.8 - i * 0.27, 0.44, 0.6, 0.08, 0.08, 0, 0, R(-0.08, 0.08)), 1.2, 1.5);
    },
    // ---- bark things ----
    knot(f) {
      const s = R(0.8, 1.15);
      put(D.hoop, at(f, 0, 0, 0.3, 0.42 * s, 0.52 * s, 0.75), 0.75, 1.35);
      put(D.ball, at(f, 0, 0, 0.24, 0.38 * s, 0.48 * s, 0.15), 0.42, 0.55);
      put(D.hoop, at(f, 0.02, -0.02, 0.35, 0.21 * s, 0.27 * s, 0.35), 0.7, 1.1);
    },
    shrooms(f, s) {
      const [c0, c1] = MUSH[s], n = 3 + (rng() > 0.5 ? 1 : 0), dir = pick([-1, 1]), star = s === 'yildiz';
      for (let i = 0; i < n; i++) {
        const w = R(0.34, 0.46) * (1 - i * 0.13), x = dir * (i * 0.24 - 0.25), y = i * 0.36 - 0.5;
        put(D.cap, at(f, x, y, 0.26, w, w * 0.8, w * 0.8, 0.12), c1, c0, { glow: star ? 0.35 : 0 });
        if (s === 'kis') put(D.dome, at(f, x, y + w * 0.16, 0.26, w * 0.86, w * 0.4, w * 0.7), ...SNOW);
        else for (let k = -1; k <= 1; k++) put(D.bud, at(f, x + k * w * 0.45, y + w * 0.26 - Math.abs(k) * 0.03, 0.26 + w * 0.5, w * 0.1), c1, c1, { glow: star ? 0.8 : 0 });
      }
      if (star) halo(f, 0.6, 0.9, '#5fd8ff', 0.2);
    },
    moss(f, s) {
      for (let i = 0; i < 7; i++) { const a = i * 2.4, r = 0.15 * Math.sqrt(i), k = R(0.26, 0.36) * (1 - i * 0.07); put(D.bead, at(f, Math.cos(a) * r * 1.3, Math.sin(a) * r, 0.24, k, k * 0.8, 0.16), ...MOSS[s]); }
    },
    twig(f, s) {
      const d = pick([-1, 1]);
      put(D.rod, at(f, d * 0.2, 0.1, 0.32, 0.085, 0.75, 0.085, 0.45, 0, -d), 0.8, 1.1);
      put(D.rod, at(f, d * 0.42, 0.36, 0.44, 0.045, 0.4, 0.045, 0.2, 0, -d * 0.2), 0.9, 1.1);
      if (s === 'kis') {
        put(D.ball, at(f, d * 0.3, 0.26, 0.42, 0.28, 0.07, 0.09, 0, 0, d * 0.5), ...SNOW);
        for (let i = 0; i < 5; i++) put(D.bead, at(f, d * R(0.35, 0.65), R(0.35, 0.75), 0.5, 0.075), '#a8344a', '#e0566a');
        return;
      }
      for (let i = 0; i < 8; i++) leaf(f, d * R(0.3, 0.66), R(0.25, 0.7), R(0.42, 0.52), R(0.28, 0.4), R(-2.6, 2.6), pick(IVY[s].leaf));
      if (s === 'bahar') for (let i = 0; i < 5; i++) flower(f, d * R(0.28, 0.7), R(0.25, 0.7), 0.56, R(0.14, 0.19), blossomColor());
      if (s === 'sonbahar') for (let i = 0; i < 2; i++) parts.acorn(at(f, d * (0.35 + i * 0.25), 0.05 - i * 0.05, 0.5, 0.9));
    },
    strand(f, s) {                                     // hanging leaves, gently swaying
      const I = IVY[s], n = 2 + (rng() > 0.4 ? 1 : 0);
      for (let k = 0; k < n; k++) {
        const x = (k - (n - 1) / 2) * 0.36, len = Math.round(R(4, 8)), phase = rng();
        for (let i = 0; i < len; i++) {
          const sz = 0.38 * (1 - i * 0.06), odd = i % 2 ? 1 : -1, c = pick(I.leaf);
          put(D.leaf, at(f, x + odd * 0.08, 0.6 - i * 0.25, 0.42, sz, sz, sz, -0.25, 0, odd * 0.5), c, c, { sway: 0.15 + i * 0.1, phase, shade: 1 - i * 0.03 });
        }
        if (s === 'bahar' || s === 'yildiz') {
          const star = s === 'yildiz';
          put(D.flower, at(f, x, 0.5 - len * 0.25, 0.46, 0.17), star ? '#9ff4ff' : blossomColor(), undefined, { sway: 0.15 + len * 0.1, phase, glow: star ? 0.9 : 0 });
        }
      }
      for (let i = 0; i < 6; i++) leaf(f, R(-0.5, 0.5), 0.75 + R(-0.05, 0.12), 0.44, R(0.32, 0.44), R(-1.2, 1.2), pick(I.leaf), 0.1);
    },
    // ---- season specials ----
    blossom(f, s) {
      for (let i = 0; i < 6; i++) leaf(f, R(-0.5, 0.5), R(-0.3, 0.4), 0.36, 0.4, i * 1.05, pick(IVY[s].leaf));
      for (let i = 0; i < 12; i++) { const a = i * 2.4, r = 0.17 * Math.sqrt(i); flower(f, Math.cos(a) * r, Math.sin(a) * r * 0.8, 0.58 - r * 0.35, R(0.17, 0.24), blossomColor()); }
    },
    nest(f) {
      put(D.bead, at(f, 0, -0.12, 0.34, 0.46, 0.22, 0.34), '#6a4c2c', '#8f6c40');
      put(D.hoop, at(f, 0, 0, 0.34, 0.42, 0.32, 0.8, Math.PI / 2), '#7a5a34', '#b08a54');
      for (let i = -1; i <= 1; i++) put(D.bead, at(f, i * 0.19, 0.1, 0.36 + (i ? 0 : 0.08), 0.13, 0.17, 0.13), '#8fc4d4', '#c8ecf2');
      for (let i = 0; i < 7; i++) put(D.rod, at(f, R(-0.4, 0.4), R(-0.14, 0.03), 0.56, 0.022, 0.45, 0.022, 0, 0, R(1, 2)), '#a07c48', '#c49c60');
    },
    hive(f) {
      put(D.rod, at(f, 0, 0.62, 0.22, 0.07, 0.5, 0.07, 1.3), 0.8, 1.1);
      [[0.2, 0.48], [0.31, 0.28], [0.36, 0.06], [0.32, -0.16], [0.2, -0.35]].forEach(([r, y], i) =>
        put(D.ball, at(f, 0, y, 0.34, r, 0.155, r * 0.95), i % 2 ? '#b87a28' : '#c98f38', i % 2 ? '#d99f42' : '#e6b758'));
      put(D.disc, at(f, 0, -0.03, 0.69, 0.1, 0.11, 1), '#3a2010');
      put(D.ball, at(f, 0.12, -0.5, 0.36, 0.05, 0.14, 0.05), '#e89a20', '#ffc850');
      for (const [x, y] of [[0.5, 0.3], [-0.48, -0.2]]) {
        put(D.ball, at(f, x, y, 0.5, 0.09, 0.065, 0.065), '#e8a820', '#ffd860'); put(D.ball, at(f, x + 0.03, y, 0.5, 0.025, 0.072, 0.072), '#3a2618');
        put(D.disc, at(f, x - 0.01, y + 0.08, 0.52, 0.06, 0.045, 1), '#ffffff');
      }
    },
    sunflower(f) {
      for (let i = 0; i < 4; i++) leaf(f, R(-0.2, 0.2), -0.1, 0.36, 0.5, i * 1.6 + 0.6, pick(IVY.yaz.leaf));
      const m = at(f, 0, 0, 0.5, 0.46, 0.46, 0.4, -0.15);
      put(D.flower, m, '#d98f1f', '#f0b83a');
      put(D.flower, m.clone().multiply(local(0, 0, 0.04, 0.88, 0.88, 0.85, 0, 0, 0.31)), '#e8a52c', '#f6cc50');
      put(D.dome, m.multiply(local(0, 0, 0.06, 0.4, 0.3, 0.4, Math.PI / 2)), '#5a3518', '#7a4a22');
    },
    pumpkin(f) {
      for (let i = 0; i < 5; i++) { const a = i / 5 * TAU; put(D.bead, at(f, Math.sin(a) * 0.12, 0, Math.cos(a) * 0.12, 0.16, 0.2, 0.16), '#a8481c', '#e0812e'); }
      put(D.rod, at(f, 0.02, 0.23, 0, 0.04, 0.14, 0.04, 0, 0, -0.3), '#5f6a2c', '#7f8a3c');
    },
    acorn(f) {
      put(D.bead, at(f, 0, -0.08, 0, 0.13, 0.19, 0.13), '#a86a2c', '#d89a4c');
      put(D.dome, at(f, 0, 0, 0, 0.17, 0.13, 0.17), '#5f3c20', '#8a5c34');
      put(D.pipe, at(f, 0, 0.16, 0, 0.02, 0.1, 0.02), '#5f3c20');
    },
    shelf(f, s) {                                      // little ledge with things on it
      put(D.dome, at(f, 0, -0.2, 0.12, 0.7, 0.12, 0.46), 1.1, 1.4); put(D.ball, at(f, 0, -0.22, 0.12, 0.7, 0.16, 0.44), 0.6, 0.9);
      if (s === 'kis') {
        put(D.dome, at(f, 0, -0.15, 0.12, 0.74, 0.2, 0.48), ...SNOW);
        put(D.ball, at(f, 0, 0.14, 0.34, 0.24, 0.23, 0.2), ...SNOW); put(D.ball, at(f, 0, 0.46, 0.34, 0.17), ...SNOW);        // snowman
        put(D.cone, at(f, 0, 0.45, 0.55, 0.035, 0.16, 0.035, Math.PI / 2), '#e08030');
        for (const k of [-1, 1]) put(D.pebble, at(f, k * 0.065, 0.51, 0.49, 0.028), '#2a2a3a');
        put(D.hoop, at(f, 0, 0.31, 0.34, 0.15, 0.15, 0.24, Math.PI / 2), '#b03a50', '#d05068');
        parts.icicles(at(f, 0, -0.34, 0.02), s);
      } else { parts.pumpkin(at(f, -0.26, 0.1, 0.32, 1.1)); parts.pumpkin(at(f, 0.24, 0.03, 0.38, 0.75)); parts.acorn(at(f, 0.5, 0.05, 0.26, 0.9)); }
    },
    icicles(f) {
      for (let i = -3; i <= 3; i++) { const l = R(0.3, 0.85) * (i % 2 ? 0.7 : 1); put(D.cone, at(f, i * 0.16, -l / 2, 0.36, 0.085, l, 0.085, Math.PI), '#f2faff', '#8cc4ea', { glow: 0.25 }); }
      for (let i = -2; i <= 2; i++) put(D.bead, at(f, i * 0.23, 0.04, 0.3, 0.22, 0.13, 0.2), ...SNOW);
    },
    snow(f) { for (let i = -2; i <= 2; i++) put(D.bead, at(f, i * 0.26, -Math.abs(i) * 0.05 + R(-0.04, 0.04), 0.24, R(0.22, 0.34), R(0.14, 0.22), 0.24), '#bcd4ee', '#ffffff'); },
    crystals(f) {
      const c = pick([['#3fb4e0', '#b8fbff'], ['#b04fe0', '#ffc0fb'], ['#5a6cf0', '#c0ccff']]);
      for (let i = 0; i < 6; i++) {
        const u = [0, -1, 1, -0.5, 0.5, 0][i], k = [0.21, 0.13, 0.14, 0.16, 0.15, 0.12][i] * R(0.9, 1.1);
        put(D.crystal, at(f, u * 0.22, -0.3 - (i === 5) * 0.12, i === 5 ? 0.34 : 0.2 + (1 - Math.abs(u)) * 0.06, k, k * 1.25, k, 0.35 + (i === 5) * 0.4, R(0, 1), -u * 0.85), c[0], c[1], { glow: 0.55 });
      }
      halo(f, 0.7, 1.2, c[0], 0.4);
    },
    rune(f) {                                          // glowing carved sign on a smooth stone
      const c = pick(['#7df9ff', '#ff9df4', '#ffe97d']), k = Math.floor(rng() * 4);
      put(D.ball, at(f, 0, 0, 0.26, 0.5, 0.62, 0.16), 0.55, 0.8);
      const bar = (x, y, l, r) => put(D.box, at(f, x, y, 0.43, 0.08, l, 0.05, 0, 0, r), c, c, { glow: 0.95 });
      if (k === 0) { bar(0, 0, 0.72, 0); bar(0.13, 0.17, 0.36, 0.8); bar(-0.13, -0.05, 0.36, 0.8); }
      if (k === 1) { bar(-0.12, 0.1, 0.42, -0.6); bar(0.12, 0.1, 0.42, 0.6); bar(0, -0.18, 0.36, 0); }
      if (k === 2) { put(D.hoop, at(f, 0, 0.08, 0.43, 0.2, 0.2, 0.2), c, c, { glow: 0.95 }); bar(0, -0.26, 0.28, 0); }
      if (k === 3) for (let i = 0; i < 3; i++) bar(0, 0, 0.6, i * Math.PI / 3);
      halo(f, 0.55, 0.95, c, 0.34);
    },
    stars(f) {
      for (let i = 0; i < 5; i++) {
        const x = R(-0.6, 0.6), y = R(-0.6, 0.6), c = pick(['#7df9ff', '#ffe97d', '#ff9df4']);
        put(D.flower, at(f, x, y, 0.5, R(0.08, 0.14)), c, c, { glow: 0.95 }); halo(at(f, x, y, 0), 0.52, 0.4, c, 0.35);
      }
    },
  };

  // Climbing vine; joins the next segment at both ends
  function* vine(th0, dir, amp, thick) {
    const n = 24, r = 3.33, pts = [], sd = Math.sign(dir);
    const p = (t) => ({ th: th0 + dir * t, y: t * SEG_H + Math.sin(t * TAU * 2 + th0) * amp * Math.sin(t * Math.PI), r: r + 0.05 * Math.sin(t * TAU * 3) });
    for (let i = 0; i <= n; i++) pts.push(p(i / n));
    const L = Math.hypot(dir * r, SEG_H), ny = Math.abs(dir) * r / L, nx = -sd * SEG_H / L;
    const corner = (q, u, z) => { const th = q.th + nx * u * thick / r, rr = q.r + z * thick; return [Math.sin(th) * rr, q.y + ny * u * thick, Math.cos(th) * rr]; };
    for (let i = 0; i < n; i++) {
      const a = pts[i], b = pts[i + 1], s = C(IVY[ctx.season(a.y)].stem), c = [s.r, s.g, s.b], dk = c.map((v) => v * 0.6);
      const face = (u0, z0, u1, z1, k) => sd > 0
        ? quad(corner(a, u0, z0), corner(b, u0, z0), corner(b, u1, z1), corner(a, u1, z1), k)
        : quad(corner(a, u1, z1), corner(b, u1, z1), corner(b, u0, z0), corner(a, u0, z0), k);
      if (sd > 0) { face(-1.1, -1, -0.7, 0.7, dk); face(-0.7, 0.7, 0.7, 0.7, c); face(0.7, 0.7, 1.1, -1, c); }
      else { face(1.1, -1, 0.7, 0.7, c); face(0.7, 0.7, -0.7, 0.7, c); face(-0.7, 0.7, -1.1, -1, dk); }
      taken.push({ th: a.th, y: a.y, r: 0.16 });
    }
    yield;
    for (let d = 0.1; d < L;) {
      const q = p(d / L), s = ctx.season(q.y), I = IVY[s], f = frame(q.th, q.y, q.r);
      const side = rng() < 0.5 ? 1 : -1;
      leaf(f, 0, side * 0.05, 0.09, I.size * R(0.8, 1.2), side > 0 ? R(2, 4.2) : R(-1, 1), pick(I.leaf), 0.12);
      if (s === 'bahar' && rng() < 0.3) flower(f, R(-0.15, 0.15), side * -0.16, 0.14, R(0.15, 0.2), blossomColor());
      if (s === 'kis' && rng() < 0.6) put(D.bead, at(f, 0, 0.08, 0.02, 0.24, 0.07, 0.1, 0, 0, sd * 0.8), ...SNOW);
      if (s === 'yildiz' && rng() < 0.35) put(D.bud, at(f, 0.1, -0.12, 0.12, 0.07), '#9ff4ff', '#ffffff', { glow: 0.95 });
      d += I.step * R(0.7, 1.3) * (thick < 0.07 ? 1.5 : 1);
      if (rng() < 0.2) yield;
    }
  }
  // Try to place count parts of the season's list without overlaps
  function* scatter(count, r, size, kinds) {
    for (let i = 0; i < count; i++) for (let t = 0; t < 24; t++) {
      const th = (i + rng()) / count * TAU + t * 0.7, y = R(r, SEG_H - r);
      if (!free(th, y, r)) continue;
      const s = ctx.season(y), list = kinds[s] || kinds.all;
      taken.push({ th, y, r });
      parts[list[(i + ctx.salt) % list.length]](at(frame(th, y, 2.86), 0, 0, 0, size, size, Math.min(size, 1.1)), s);
      yield; break;
    }
  }
  return { parts, vine, scatter, taken, R, pick };
}

// ---------- builders (generators: they yield so the work can be spread over frames) ----------
function* buildSegment(D, si, variant) {
  const rng = makeRng(si * 977 + variant * 131 + 7);
  const a = SEASONS[si].id, b = SEASONS[(si + 1) % SEASONS.length].id, moving = variant === VARIANTS;
  const season = (y) => moving && rng() < THREE.MathUtils.smoothstep(y, -2, 10) ? b : a;
  core(0, SEG_H, 3, () => CORE_R);
  for (let j = 0; j < RIDGES; j++) {
    const lip = LIP[j % 3], end = SEG_H + lip, n = 4 + Math.floor(rng() * 2), cuts = [lip];
    for (let i = 1; i < n; i++) cuts.push(lerp(lip, end, (i + (rng() - 0.5) * 0.5) / n));
    cuts.push(end);
    for (let i = 0; i < n; i++) plate(rng, j, cuts[i], cuts[i + 1], season(cuts[i]));
    yield;
  }
  const d = decorate(D, rng, { season, salt: variant });
  yield* d.vine(0.4, TURN, 0.35, 0.11);
  yield* d.vine(2.9, TURN - TAU, 0.3, 0.068);
  yield* d.scatter(5, 1.1, 1.15, { all: variant % 2 ? ['window', 'door', 'window'] : ['door', 'window', 'window'] });
  yield* d.scatter(5, 0.8, 1.2, {
    bahar: ['blossom', 'nest', 'blossom', 'twig'], yaz: ['hive', 'strand', 'sunflower'], sonbahar: ['shelf', 'strand', 'shelf', 'twig'],
    kis: ['shelf', 'icicles', 'snow'], yildiz: ['crystals', 'rune', 'crystals'],
  });
  yield* d.scatter(7, 0.6, 1.1, {
    bahar: ['shrooms', 'twig', 'strand', 'lantern'], yaz: ['strand', 'shrooms', 'ladder', 'twig', 'lantern'], sonbahar: ['twig', 'shrooms', 'strand', 'lantern'],
    kis: ['icicles', 'twig', 'shrooms', 'lantern'], yildiz: ['rune', 'shrooms', 'stars', 'strand'],
  });
  yield* d.scatter(8, 0.42, 1, { bahar: ['moss', 'knot'], yaz: ['moss', 'moss', 'knot'], sonbahar: ['knot', 'moss'], kis: ['snow', 'knot'], yildiz: ['stars', 'moss', 'knot'] });
  return bake(SEG_H / 2 + 0.6, 7.3);
}

const groundY = (r) => -1.5 - 0.022 * (r - 3) * (r - 3);
function buildGround(D) {
  const rng = makeRng(4242), d = decorate(D, rng, { season: () => 'bahar', salt: 0 }), { R, pick } = d;
  const flare = (y) => CORE_R + (y < 0 ? 0.23 * y * y : 0);
  core(-3, 0, 4, flare);
  for (let j = 0; j < RIDGES; j++) { plate(rng, j, -1.05, LIP[j % 3], 'bahar', flare); plate(rng, j, -2.4, -1.05, 'bahar', flare); }
  // roots: tapered tubes snaking out into the grass
  for (let k = 0; k < 10; k++) {
    const a0 = k / 10 * TAU + 0.2 + R(-0.12, 0.12), bend = R(-0.35, 0.35), len = R(2.6, 4.6), fat = R(0.4, 0.55), n = 7, seg = 7;
    const mid = (t) => { const r = 2.75 + len * t; return { th: a0 + bend * t * t, r, y: lerp(-0.8, groundY(r) + 0.02, Math.pow(t, 0.6)), w: fat * (1 - t * 0.75) }; };
    const pt = (q, i) => {
      const a = i / seg * TAU, u = Math.cos(a) * q.w * (i % 2 ? 0.86 : 1.05), s = Math.sin(q.th), c = Math.cos(q.th);
      return [s * q.r + c * u, q.y + Math.sin(a) * q.w, c * q.r - s * u];
    };
    for (let i = 0; i < n; i++) for (let j = 0; j < seg; j++) {
      const p = mid(i / n), q = mid((i + 1) / n), up = Math.sin((j + 0.5) / seg * TAU);
      quad(pt(p, j + 1), pt(q, j + 1), pt(q, j), pt(p, j), 0.8 + up * 0.35 + (j % 2) * 0.08);
    }
  }
  // grassy hill, rings of flat faces
  const radii = [2.6, 3.8, 5, 6.4, 8.2, 10.5, 14, 19, 26], n = 40, G = ['#7fb552', '#8cc25a', '#74aa4c'].map(C);
  const gp = (ri, i) => {
    const a = i / n * TAU, w = Math.sin(a * 5 + ri * 2) * 0.09 + Math.sin(a * 3 - ri) * 0.08;
    return [Math.sin(a) * radii[ri], groundY(radii[ri]) + (ri > 1 ? w : 0), Math.cos(a) * radii[ri]];
  };
  for (let r = 0; r < radii.length - 1; r++) for (let i = 0; i < n; i++) {
    const c = pick(G), e = r === 0 ? 0.6 : r === 1 ? 0.8 : 1;
    quad(gp(r, i), gp(r + 1, i), gp(r + 1, i + 1), gp(r, i + 1), [c.r * e, c.g * e, c.b * e]);
  }
  const on = (th, r) => frame(th, groundY(r) + 0.02, r);
  // front door, windows, lantern posts, stepping stones
  const th = 0.55;
  d.parts.door(at(frame(th, -0.6, 3.0), 0, 0, 0, 1.25), 'bahar');
  for (let i = 0; i < 9; i++) put(D.dome, at(on(th - i * 0.045 + (i % 2) * 0.05, 4.4 + i * 0.66), 0, 0, 0, R(0.28, 0.4), 0.09, R(0.22, 0.3), 0, rng() * 3), '#a89c94', '#cfc5bb');
  for (const [t, y] of [[-0.62, -0.45], [2.4, -0.5], [-2.2, -0.6]]) d.parts.window(at(frame(t, y, 2.95), 0, 0, 0, 0.95), 'bahar');
  for (const t of [-0.8, 0.95, 3]) { const f = on(t, 6); put(D.rod, at(f, 0, 0.45, 0, 0.07, 1, 0.07), '#7a5a40', '#9a7452'); d.parts.lantern(at(f, 0, 0.6, -0.35, 1.3), 'bahar'); }
  // grass, flowers, mushrooms, pebbles; the path stays free
  const spread = (r0, r1) => { const t = rng() * TAU, r = R(r0, r1); return on(Math.abs(t - th + 0.15) < 0.24 ? t + 0.5 : t, r); };
  for (let i = 0; i < 110; i++) {
    const f = spread(3.9, 12), c = pick(['#6da646', '#86bf52', '#9acb62']), k = R(0.9, 1.6);
    for (let j = -1; j <= 1; j++) put(D.cone, at(f, j * 0.1, 0.14 * k, 0, 0.06, 0.36 * k, 0.05, R(-0.2, 0.2), rng(), j * -0.35), '#5b9440', c);
  }
  for (let i = 0; i < 80; i++) {
    const f = spread(4.2, 11), h = R(0.22, 0.45), c = pick(['#f29dbd', '#ffffff', '#f6c64e', '#c79af0', '#f77f8f']), s = R(0.17, 0.26);
    put(D.pipe, at(f, 0, h / 2, 0, 0.02, h, 0.02), '#5b9440', '#7cb84c');
    const m = at(f, 0, h, 0, s, s, s, -0.7, R(-0.6, 0.6), 0);
    put(D.flower, m, c); put(D.bud, m.multiply(local(0, 0, 0.12, 0.3, 0.3, 0.2)), c === '#f6c64e' ? '#a8642a' : '#ffd76a');
  }
  for (let i = 0; i < 14; i++) {
    const f = spread(4, 8.5), k = R(0.8, 1.5);
    put(D.rod, at(f, 0, 0.12 * k, 0, 0.09 * k, 0.28 * k, 0.09 * k), '#e6d2bc', '#f7ead8'); put(D.cap, at(f, 0, 0.26 * k, 0, 0.24 * k, 0.34 * k, 0.24 * k), '#f0d8c0', '#c07a58');
    put(D.pebble, at(spread(4, 11), 0, 0.05, 0, R(0.15, 0.36), R(0.1, 0.24), R(0.15, 0.3), 0, rng() * 3), '#8f8a8c', '#b8b2ae');
  }
  return bake(-3, 27);
}

// ---------- materials ----------
function makeMaterials(uTime) {
  const count = SEASONS.length, solid = new THREE.MeshLambertMaterial({ vertexColors: true });
  solid.onBeforeCompile = (sh) => {
    sh.uniforms.uTime = uTime;
    sh.uniforms.uBark = { value: SEASONS.map((s) => new THREE.Color(s.bark)) };
    sh.vertexShader = sh.vertexShader
      .replace('#include <common>', `#include <common>
        attribute vec4 fx;            // bark, sway, glow, phase
        uniform float uTime; uniform vec3 uBark[${count}]; varying float vGlow;`)
      .replace('#include <color_vertex>', `#include <color_vertex>
        if (fx.x > 0.5) {
          float wy = max(0.0, (modelMatrix * vec4(position, 1.0)).y), sn = floor(wy / ${SEASON_H}.0);
          float st = smoothstep(${SEASON_H - 12}.0, ${SEASON_H}.0, wy - sn * ${SEASON_H}.0);
          int ia = int(mod(sn + 0.5, ${count}.0)), ib = int(mod(sn + 1.5, ${count}.0));
          vColor.rgb *= 2.0 * mix(uBark[ia], uBark[ib], st);
        }
        vGlow = fx.z;
        // a glow of exactly 1 marks blinking eyes, the rest flickers a little
        if (fx.z > 0.998) vColor.rgb *= sin(uTime * 1.7 + fx.w * 40.0) > 0.985 ? 0.05 : 1.0;
        else if (fx.z > 0.5) vColor.rgb *= 0.94 + 0.06 * sin(uTime * 3.0 + position.y * 4.0 + position.x * 3.0);`)
      .replace('#include <begin_vertex>', `#include <begin_vertex>
        transformed += vec3(position.z, 0.0, -position.x) * (0.04 * fx.y * sin(uTime * 1.6 + fx.w * 6.28 + position.y * 0.6));`);
    sh.fragmentShader = sh.fragmentShader
      .replace('#include <common>', '#include <common>\nvarying float vGlow;')
      .replace('#include <opaque_fragment>', '#include <opaque_fragment>\ngl_FragColor.rgb = mix(gl_FragColor.rgb, vColor.rgb, vGlow);');
  };
  const glow = new THREE.MeshBasicMaterial({ vertexColors: true, blending: THREE.AdditiveBlending, transparent: true, depthWrite: false, fog: false });
  // glows fade out where the bark turns away, so they never hang in the sky beside the trunk
  glow.onBeforeCompile = (sh) => {
    sh.vertexShader = sh.vertexShader.replace('#include <project_vertex>', `#include <project_vertex>
      vec3 gn = normalize((modelViewMatrix * vec4(position.x, 0.0, position.z, 0.0)).xyz);
      vColor.rgb *= smoothstep(0.2, 0.75, dot(gn, normalize(-mvPosition.xyz)));`);
  };
  return { solid, glow };
}

export function createTree(scene) {
  const D = makeProtos(), uTime = { value: 0 }, mat = makeMaterials(uTime);
  const root = new THREE.Group();
  root.name = 'tree';
  scene.add(root);

  // ---- geometry cache, built in the background a little per frame ----
  const cache = new Map(), queue = [];
  let job = null;                                      // the scratch arrays allow one job at a time
  const keyOf = (index) => {
    const turn = Math.floor(index / PER_SEASON), k = index % PER_SEASON;
    return (turn % SEASONS.length) * 10 + (k === PER_SEASON - 1 ? VARIANTS : (k * 2 + turn) % VARIANTS);
  };
  const start = (key) => { job = { key, gen: buildSegment(D, Math.floor(key / 10), key % 10) }; };
  const advance = () => { const r = job.gen.next(); if (r.done) { cache.set(job.key, r.value); job = null; } };
  const finish = () => { while (job) advance(); };
  function geometry(key) {
    if (!cache.has(key)) finish();
    if (!cache.has(key)) { start(key); finish(); }
    return cache.get(key);
  }
  function background(ms) {
    const t = performance.now();
    do {
      while (!job && queue.length) { const k = queue.shift(); if (!cache.has(k)) start(k); }
      if (job) advance();
    } while (job && performance.now() - t < ms);
  }

  const make = (g) => {
    const solid = new THREE.Mesh(g.solid, mat.solid), glow = new THREE.Mesh(g.glow, mat.glow);
    glow.renderOrder = 2;
    solid.matrixAutoUpdate = glow.matrixAutoUpdate = false;
    solid.add(glow); root.add(solid);
    return { solid, glow, index: -1 };
  };
  const ground = make(buildGround(D));
  const slots = [];
  for (let i = 0; i < SLOTS; i++) slots.push(make(geometry(keyOf(i % 3))));
  for (let i = 0; i < PER_SEASON * SEASONS.length; i++) if (!queue.includes(keyOf(i))) queue.push(keyOf(i));

  function place(slot, index) {
    const g = geometry(keyOf(index));
    slot.index = index;
    slot.solid.geometry = g.solid; slot.glow.geometry = g.glow;
    slot.solid.rotation.y = (index % 3) * TURN;        // three turns are full circles
    slot.solid.position.y = index * SEG_H;
    slot.solid.updateMatrix();
    slot.solid.matrixWorldNeedsUpdate = true;
  }
  function layout(cameraY) {
    const first = Math.max(0, Math.floor((cameraY - 14) / SEG_H)), last = Math.max(first, Math.floor((cameraY + 26) / SEG_H));
    for (const s of slots) s.solid.visible = false;
    for (let i = first; i <= last; i++) {
      const s = slots[i % SLOTS];
      if (s.index !== i) place(s, i);
      s.solid.visible = true;
    }
    ground.solid.visible = cameraY < 18;
  }
  layout(0);

  return {
    root,
    update(cameraY, time, dt) {
      uTime.value = time % 3600;
      layout(cameraY);
      if (job || queue.length) background(1.5);
      mat.glow.color.setScalar(0.92 + 0.08 * Math.sin(time * 2.3));
    },
    reset() { layout(0); },
  };
}
