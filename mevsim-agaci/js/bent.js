// Toolkit for instanced models that are bent around the tree in the vertex shader (used by platforms.js and gadgets.js).
//   x = along the arc (-1..1 is a platform's span at w = 2), y = up, z = outward (0 = ORBIT_R, trunk surface at -1.6).
// Vertex attributes: aS = (stretch, glow, sway); stretch says how much a vertex follows the platform width, so flowers
// and drips keep their shape while the pad gets longer. aG = (grain u, grain v, kind, roughness) drives the painted detail.
// Instance attributes: iD = (extra half width, flash, phase, alpha), iB = (dip, mode, tilt, -);
//   mode 0 = bends like a branch held by the trunk, 1 = compresses like a coil, 2 = wheel (dip = angle, extra = extra radius).
import * as THREE from 'three';
import { ORBIT_R, TAU, clamp, lerp } from './config.js';
import { toyMaterial, taperTube } from './kit.js';

export const KIND = { plain: 0, bark: 1, moss: 2, snow: 3, ice: 4, resin: 5, leaf: 6, inlay: 7, plank: 8, petal: 9 };
export const C = (c) => new THREE.Color(c);
export const mix = (a, b, t) => C(a).lerp(C(b), clamp(t, 0, 1));
const V3 = (a) => (a.isVector3 ? a : new THREE.Vector3(a[0], a[1], a[2]));

// add() options: color = Color | (x, y, z, ny, i) => Color; stretch = number (rigid, follows that spot) or omitted (follows its own x);
//   grain = 'uv' (scaled by gu, gv) or omitted (derived from the position)
export class Builder {
  constructor() { this.p = []; this.n = []; this.c = []; this.s = []; this.g = []; this.idx = []; }
  add(geo, { color = '#fff', stretch, glow = 0, sway = 0, kind = 0, rough = 0.7, grain, gu = 1, gv = 1, flat = false } = {}) {
    if (flat && geo.index) geo = geo.toNonIndexed();
    if (flat || !geo.attributes.normal) geo.computeVertexNormals();
    const P = geo.attributes.position, N = geo.attributes.normal, U = geo.attributes.uv, base = this.p.length / 3;
    const fn = typeof color === 'function' ? color : null, fixed = fn ? null : C(color);
    for (let i = 0; i < P.count; i++) {
      const x = P.getX(i), y = P.getY(i), z = P.getZ(i), c = fn ? fn(x, y, z, N.getY(i), i) : fixed;
      this.p.push(x, y, z);
      this.n.push(N.getX(i), N.getY(i), N.getZ(i));
      this.c.push(c.r, c.g, c.b);
      this.s.push(stretch === undefined ? clamp(x, -1, 1) : stretch, glow, sway);
      if (grain === 'uv' && U) this.g.push(U.getX(i) * gu, U.getY(i) * gv, kind, rough); else this.g.push(x, y - z * 0.8, kind, rough);
    }
    const n = geo.index ? geo.index.count : P.count;
    for (let i = 0; i < n; i++) this.idx.push(base + (geo.index ? geo.index.getX(i) : i));
    geo.dispose();
    return this;
  }
  build() {
    const g = new THREE.BufferGeometry();
    for (const [k, a, n] of [['position', this.p, 3], ['normal', this.n, 3], ['color', this.c, 3], ['aS', this.s, 3], ['aG', this.g, 4]]) g.setAttribute(k, new THREE.Float32BufferAttribute(a, n));
    g.setIndex(this.idx);
    return g;
  }
}
export const raw = (pos, idx, uv) => {
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
  if (uv) g.setAttribute('uv', new THREE.Float32BufferAttribute(uv, 2));
  g.setIndex(idx);
  return g;
};
// Point on a rounded-rectangle outline
export const rim = (a, hx, hz, e = 2.6) => { const c = Math.cos(a), s = Math.sin(a), r = (Math.abs(c) ** e + Math.abs(s) ** e) ** (-1 / e); return [c * r * hx, s * r * hz]; };
// Closed soft slab. profile = [[radius, y], ...] from the top centre to the bottom centre, smoothed into `res` rings.
// warp(a, t) -> [radius share, dy]
export function pad(profile, hx, hz, { n = 32, e = 2.6, res = 12, warp, top = 0 } = {}) {
  const pts = new THREE.SplineCurve(profile.map(([r, y]) => new THREE.Vector2(r, y))).getPoints(res);
  const pos = [0, profile[0][1], 0], idx = [], m = pts.length - 2;
  for (let k = 0; k < m; k++) for (let i = 0; i < n; i++) {
    const q = pts[k + 1], a = (i / n) * TAU, [x, z] = rim(a, hx, hz, e), w = warp ? warp(a, (k + 1) / res) : null, r = Math.max(0, q.x) * (w ? 1 + w[0] : 1);
    pos.push(x * r, Math.min(top, q.y) + (w ? w[1] : 0), z * r);
  }
  const last = pos.length / 3, o = 1 + (m - 1) * n;
  pos.push(0, profile[profile.length - 1][1], 0);
  for (let i = 0; i < n; i++) {
    const j = (i + 1) % n;
    idx.push(0, 1 + j, 1 + i, last, o + i, o + j);
    for (let k = 0; k < m - 1; k++) { const a = 1 + k * n + i, b = 1 + k * n + j; idx.push(a, b, a + n, b, b + n, a + n); }
  }
  return raw(pos, idx);
}
// Tapered tube through [x, y, z, r] points, round ends, grain running along it
export function limb(points, seg = 8, sides = 8) {
  const m = points.length - 1;
  return taperTube(points.map((q) => [q[0], q[1], q[2]]), (t) => { const f = t * m, k = Math.min(m - 1, Math.floor(f)); return lerp(points[k][3], points[k + 1][3], f - k); }, seg, sides);
}
export const place = (g, x, y, z, sx = 1, sy = sx, sz = sx, rx = 0, ry = 0, rz = 0) =>
  g.applyMatrix4(new THREE.Matrix4().compose(new THREE.Vector3(x, y, z), new THREE.Quaternion().setFromEuler(new THREE.Euler(rx, ry, rz, 'YXZ')), new THREE.Vector3(sx, sy, sz)));
export const blob = (x, y, z, sx, sy = sx, sz = sx, w = 12, h = 8, ...rot) => place(new THREE.SphereGeometry(1, w, h), x, y, z, sx, sy, sz, ...rot);
export const torus = (R, r, seg = 24, sides = 8) => new THREE.TorusGeometry(R, r, sides, seg);
export const crystal = (r, h, sides = 6) => new THREE.LatheGeometry([[0, -h * 0.1], [r * 0.8, 0], [r, h * 0.35], [r * 0.55, h * 0.72], [0, h]].map(([a, y]) => new THREE.Vector2(a, y)), sides);
export const shade = (top, bottom, y0, y1) => { const a = C(top), b = C(bottom), o = new THREE.Color(); return (x, y) => o.copy(b).lerp(a, clamp((y - y1) / (y0 - y1), 0, 1)); };
// Curved sheet growing along +y, facing +z: petals, leaves, blades. uv = (along, across -1..1)
export function sheet(len, wid, { nu = 3, nv = 2, curl = 0, cup = 0, tip = 0.8, base = 0.15 } = {}) {
  const pos = [], uv = [], idx = [];
  for (let i = 0; i <= nu; i++) for (let j = 0; j <= nv; j++) {
    const u = i / nu, v = (j / nv) * 2 - 1, w = wid * (base * (1 - u) + Math.max(0, Math.sin(Math.PI * u ** tip)) ** 0.8 * (1 - base * 0.5) + 0.02);
    pos.push(v * w, len * u * (1 - Math.abs(curl) * u * 0.25), curl * len * u * u + cup * wid * v * v * Math.sin(Math.PI * u));
    uv.push(u, v);
    if (i < nu && j < nv) { const a = i * (nv + 1) + j, q = a + nv + 1; idx.push(a, a + 1, q, a + 1, q + 1, q); }
  }
  return raw(pos, idx, uv);
}
// Put a sheet at pos with its length along dir and its face toward `face`
const _x = new THREE.Vector3(), _y = new THREE.Vector3(), _z = new THREE.Vector3();
export function orient(g, pos, dir, face) {
  _y.copy(V3(dir)).normalize(); _x.crossVectors(_y, V3(face)).normalize(); _z.crossVectors(_x, _y);
  return g.applyMatrix4(new THREE.Matrix4().makeBasis(_x, _y, _z).setPosition(V3(pos)));
}
export const leaf = (b, pos, dir, len, wid, color, opt = {}) => b.add(orient(sheet(len, wid, { curl: -0.4, cup: 0.4 }), pos, dir, opt.face || [0, 0.4, 1]), { color, kind: KIND.leaf, grain: 'uv', rough: 0.55, glow: 0.04, ...opt });
// Real little flower: curved petals around a domed centre
export function flower(b, pos, n, r, { petals = 5, color = '#fff', inner = color, centre = '#ffc02e', open = 0.35, wid = 0.5, spin = 0, nu = 2, stretch, glow = 0.1, sway = 0, eye = 0.24 } = {}) {
  const N = V3(n).clone().normalize(), P = V3(pos), A = new THREE.Vector3(0, 1, 0).cross(N); if (A.lengthSq() < 0.01) A.set(1, 0, 0); A.normalize();
  const B = new THREE.Vector3().crossVectors(N, A), d = new THREE.Vector3(), f = new THREE.Vector3(), a0 = C(inner), a1 = C(color), o = new THREE.Color(), ct = Math.cos(open), st = Math.sin(open);
  for (let k = 0; k < petals; k++) {
    const a = spin + (k / petals) * TAU;
    d.copy(A).multiplyScalar(Math.cos(a)).addScaledVector(B, Math.sin(a)); f.copy(N).multiplyScalar(ct).addScaledVector(d, -st); d.multiplyScalar(ct).addScaledVector(N, st);
    b.add(orient(sheet(r, r * wid, { nu, curl: -0.25, cup: 0.35, tip: 1.35, base: 0.3 }), P, d, f), { kind: KIND.petal, grain: 'uv', stretch, glow, sway, rough: 0.6, color: (x, y, z, ny, i) => o.copy(a0).lerp(a1, clamp(Math.floor(i / 3) / nu * 1.4, 0, 1)) });
  }
  return b.add(blob(P.x + N.x * r * 0.08, P.y + N.y * r * 0.08, P.z + N.z * r * 0.08, r * eye, r * eye, r * eye, 5, 3), { color: centre, stretch, glow: glow + 0.1, sway });
}
// Bushy clump: a dark core wrapped in layered leaves (or whatever `each` draws)
export function clump(b, c, R, count, { len = 0.3, wid = 0.13, colors, core, rng, stretch, sway = 0.5, back = -0.55, sy = 0.9, kind = KIND.leaf, curl = 0.35, each }) {
  if (core) b.add(blob(c[0], c[1], c[2], R * 0.86, R * 0.86 * sy, R * 0.86, 10, 7), { color: core, stretch, sway });
  const d = new THREE.Vector3(), n = new THREE.Vector3(), down = new THREE.Vector3();
  for (let i = 0; i < count; i++) {
    const h = 1 - ((i + 0.5) / count) * 1.85, a = i * 2.39996 + rng() * 0.5, q = Math.sqrt(Math.max(0, 1 - h * h));
    d.set(Math.cos(a) * q, h, Math.sin(a) * q);
    if (d.z < back) continue;
    const p = [c[0] + d.x * R * 0.8, c[1] + d.y * R * 0.8 * sy, c[2] + d.z * R * 0.8], lit = 0.62 + 0.42 * clamp(d.y * 0.6 + 0.6 + d.z * 0.1, 0, 1);
    if (each) { each(p, d, i, lit); continue; }
    down.set(d.x * 0.9 + (rng() - 0.5) * 0.9, d.y * 0.5 - 0.45 + rng() * 0.3, d.z * 0.7); n.copy(d); n.y += 0.35;
    b.add(orient(sheet(len * (0.8 + rng() * 0.45), wid, { curl: -curl, cup: 0.45, tip: 0.72 }), p, down, n), { color: C(colors[Math.floor(rng() * colors.length)]).multiplyScalar(lit * (0.9 + rng() * 0.2)), kind, grain: 'uv', stretch, sway, glow: 0.05, rough: 0.55 });
  }
}
// Puffy star facing +z
export function puffStar(r, depth, { inner = 0.52, n = 30, points = 5, rings = 4 } = {}) {
  const pos = [0, 0, depth, 0, 0, -depth * 0.6], idx = [];
  for (const s of [1, -0.6]) for (let k = 1; k <= rings; k++) for (let i = 0; i < n; i++) {
    const a = (i / n) * TAU, q = k / rings, d = Math.abs(((i / n) * points + 0.5) % 1 - 0.5) * 2, R = r * (inner + (1 - inner) * (1 - Math.sqrt(d * d * 0.96 + 0.04 * d)) ** 1.15) * q;
    pos.push(Math.sin(a) * R, Math.cos(a) * R, depth * s * Math.max(0, 1 - q ** 2.6) ** 0.6);
  }
  for (const s of [0, 1]) for (let i = 0; i < n; i++) {
    const o = 2 + s * rings * n, j = (i + 1) % n;
    s ? idx.push(1, o + i, o + j) : idx.push(0, o + j, o + i);
    for (let k = 0; k < rings - 1; k++) { const a = o + k * n + i, c = o + k * n + j; s ? idx.push(a, a + n, c, c, a + n, c + n) : idx.push(a, c, a + n, c, c + n, a + n); }
  }
  return raw(pos, idx);
}
export const smile = (b, x, y, z, w, stretch, color = '#3a1a4a', t = 0.018, dip = 0.35) =>
  b.add(limb([[x - w, y, z, t], [x - w * 0.5, y - w * dip, z + 0.012, t * 1.25], [x + w * 0.5, y - w * dip, z + 0.012, t * 1.25], [x + w, y, z, t]], 8, 6), { color, stretch, rough: 0.4 });

// ---------- material: the kit's toy look + bend, painted detail per kind, fake reflections, glow, flash, fade ----------
const RR = ORBIT_R.toFixed(3);
const HEAD = `attribute vec3 aS; attribute vec4 iD, iB; uniform float uTime; float bs, bc, wc, ws;
  vec3 bendArc(vec3 p) { float a = p.x / ${RR}; bs = sin(a); bc = cos(a); return vec3(bs * (${RR} + p.z), p.y, bc * (${RR} + p.z) - ${RR}); }\n`;
const DEFORM = HEAD + /* glsl */`
  vec3 deform(vec3 p) {
    wc = 1.0; ws = 0.0;
    if (iB.y > 1.5) {
      float l = length(p.xy); if (l > 1e-4) p.xy += p.xy / l * aS.x * iD.x;
      wc = cos(iB.x); ws = sin(iB.x); p.xy = vec2(p.x * wc - p.y * ws, p.x * ws + p.y * wc);
    } else {
      p.x += aS.x * iD.x;
      float wz = smoothstep(-1.7, -0.4, p.z), wy = 1.0 - clamp(-p.y / 1.2, 0.0, 1.0);
      p.y += iB.x * mix(wz, wy, iB.y) + iB.z * p.x * wz;
      float sw = aS.z * sin(uTime * 2.1 + iD.z + p.x * 2.0) * 0.06;
      p.x += sw * 0.7; p.y += sw + aS.z * iB.x * 0.35;
    }
    return bendArc(p);
  }`;
export const deformWith = (body) => HEAD + body;
const FN = /* glsl */`
  varying vec3 vFx, vP; varying vec4 vG; varying float vPh; uniform vec3 uTrim, uGem;
  float h21(vec2 p) { p = fract(p * vec2(123.34, 345.45)); p += dot(p, p + 34.345); return fract(p.x * p.y); }
  float vn(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(h21(i), h21(i + vec2(1, 0)), f.x), mix(h21(i + vec2(0, 1)), h21(i + vec2(1, 1)), f.x), f.y); }
  float crackle(vec2 p) {   // distance to the nearest cell border
    vec2 i = floor(p), f = fract(p); float a = 8.0, b = 8.0;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 g = vec2(x, y), q = g + vec2(h21(i + g), h21(i + g + 17.0)) - f; float d = dot(q, q); if (d < a) { b = a; a = d; } else if (d < b) b = d; }
    return sqrt(b) - sqrt(a);
  }`;
const PAINT = /* glsl */`
  int kind = int(vG.z + 0.5); float hgt = 0.0; vec2 g = vG.xy;
  if (kind == 1) {          // bark: long wavy furrows
    float w = vn(vec2(g.x * 1.7, g.y * 5.0)) * 1.4, a = vn(vec2(g.x * 1.5, g.y * 11.0 + w * 2.0)), c = vn(vec2(g.x * 5.0, g.y * 26.0));
    float f = smoothstep(0.18, 0.62, abs(a - 0.5) * 2.0 + c * 0.22);
    diffuseColor.rgb *= mix(vec3(0.5, 0.42, 0.42), vec3(1.12, 1.08, 1.0), f) * (0.9 + 0.2 * c); hgt = f * 0.014;
  } else if (kind == 2) {   // moss, pollen
    float a = vn(vec2(vP.x * 17.0, (vP.z - vP.y) * 15.0)), c = vn(vec2(vP.x * 5.0, (vP.z - vP.y) * 5.0));
    diffuseColor.rgb *= 0.74 + 0.3 * a + 0.28 * c; hgt = 0.0;
  } else if (kind == 3) {   // snow
    float c = vn(vP.xz * 5.0 + vP.y * 4.0); diffuseColor.rgb *= 0.94 + 0.08 * c; diffuseColor.rgb += step(0.985, h21(floor(vP.xy * 46.0 + vP.z * 30.0))) * 0.3;
  } else if (kind == 6) {   // leaf veins
    float v = abs(g.y), side = abs(fract(g.x * 6.0 - v * 1.15) - 0.5) * 2.0, m = clamp((1.0 - smoothstep(0.03, 0.11, v)) + 0.7 * smoothstep(0.78, 0.95, side) * (1.0 - v * 0.5), 0.0, 1.0);
    diffuseColor.rgb = mix(diffuseColor.rgb * (1.1 - 0.2 * v), diffuseColor.rgb * 0.45 + vec3(0.32, 0.3, 0.1) * step(diffuseColor.r, diffuseColor.g), m * 0.6);
  } else if (kind == 9) {   // petal streaks
    float v = abs(g.y); diffuseColor.rgb *= (0.86 + 0.26 * vn(vec2(g.x * 1.5, g.y * 9.0))) * (1.0 - 0.18 * (1.0 - smoothstep(0.0, 0.12, v)));
  } else if (kind == 7) {   // arena inlay: rings, tiles and diamonds
    float z = vP.z, tile = abs(fract(vP.x * 24.0 / (6.28318 * ${RR})) - 0.5) * 2.0, r = 2.0 - smoothstep(0.03, 0.045, abs(z - 0.62)) - smoothstep(0.03, 0.045, abs(z + 0.55)), seam = smoothstep(0.95, 0.985, tile) * step(-0.55, z) * step(z, 0.62);
    float dia = tile * 0.6 + abs(z - 0.03) * 1.1, gem = smoothstep(0.34, 0.31, dia), gr = smoothstep(0.42, 0.4, dia) - gem, on = step(-0.05, vP.y);
    diffuseColor.rgb *= 0.86 + 0.2 * vn(vP.xz * 9.0); diffuseColor.rgb = mix(diffuseColor.rgb, uTrim, clamp(r + gr, 0.0, 1.0) * on); diffuseColor.rgb = mix(diffuseColor.rgb, uGem, gem * on); diffuseColor.rgb *= 1.0 - 0.45 * seam; hgt = (r + gr) * 0.012 - seam * 0.03;
  } else if (kind == 8) {   // painted planks
    float s = smoothstep(0.9, 0.97, abs(fract(vP.x * 3.0) - 0.5) * 2.0); diffuseColor.rgb *= (0.9 + 0.16 * vn(vec2(vP.x * 14.0, vP.z * 2.0))) * (1.0 - 0.3 * s); hgt = -s * 0.02;
  }
  diffuseColor.rgb *= 0.95 + 0.1 * sin(vPh * 2.7);`;
const LIT = /* glsl */`
  if (hgt != 0.0) {
    vec3 sx = dFdx(-vViewPosition), sy = dFdy(-vViewPosition), r1 = cross(sy, normal), r2 = cross(normal, sx); float det = dot(sx, r1) * faceDirection;
    normal = normalize(abs(det) * normal - sign(det) * (dFdx(hgt) * r1 + dFdy(hgt) * r2));
  }
  vec3 vdir = normalize(vViewPosition); float nv = saturate(dot(normal, vdir));
  if (kind == 4) {          // ice: cracks at two depths, the deeper one shifted by the normal like a lens
    vec2 q = vP.xy * 2.1 + vec2(0.0, vP.z * 1.6); float c1 = crackle(q * 1.3), c2 = crackle(q * 0.8 + normal.xy * 0.9 + 4.0), m = vn(q * 1.5 + normal.xy * 2.0);
    diffuseColor.rgb = mix(diffuseColor.rgb * vec3(0.32, 0.62, 0.95), diffuseColor.rgb, 0.35 + 0.65 * m);
    diffuseColor.rgb = mix(diffuseColor.rgb, vec3(0.93, 1.0, 1.0), clamp(0.7 * (1.0 - smoothstep(0.0, 0.055, c1)) + 0.35 * (1.0 - smoothstep(0.0, 0.16, c2)) + 0.3 * pow(1.0 - nv, 2.0), 0.0, 1.0));
  } else if (kind == 5) {   // honey: light gathers at the thin edges, swirls inside
    float m = vn(vP.xy * 3.0 + normal.xy * 1.6); diffuseColor.rgb = mix(diffuseColor.rgb * vec3(0.95, 0.72, 0.45), diffuseColor.rgb, m); diffuseColor.rgb = mix(diffuseColor.rgb, vec3(1.0, 0.78, 0.18), pow(1.0 - nv, 1.6) * 0.8);
    totalEmissiveRadiance += diffuseColor.rgb * vec3(0.5, 0.26, 0.05) * (0.35 + 0.65 * m);
  }
  totalEmissiveRadiance += diffuseColor.rgb * vFx.x + vec3(1.0, 0.95, 0.8) * vFx.y;
  float gl = clamp(1.0 - vG.w * 2.4, 0.0, 1.0);
  if (gl > 0.0) {           // cheap studio reflection: sky dome plus a soft window
    vec3 rd = reflect(-vdir, normal); float F = 0.06 + 0.94 * pow(1.0 - nv, 4.0);
    totalEmissiveRadiance += gl * (vec3(0.75, 0.9, 1.0) * smoothstep(0.0, 1.0, rd.y) * F * 0.4 + vec3(0.22) * smoothstep(0.62, 0.72, rd.y) * smoothstep(0.55, 0.3, abs(rd.x + 0.25)));
  }
  diffuseColor.a *= vFx.z;`;
const depthMats = new WeakMap();
export const bentUniforms = () => ({ uTime: { value: 0 }, uTrim: { value: C('#ffd23f') }, uGem: { value: C('#ff5f9e') } });
export function bentMaterial(uniforms, { transparent = false, deform = DEFORM, key = '' } = {}) {
  const m = toyMaterial({ transparent, side: THREE.DoubleSide, rim: 0.3 }), base = m.onBeforeCompile;
  m.onBeforeCompile = (sh) => {
    base(sh);
    Object.assign(sh.uniforms, uniforms);
    sh.vertexShader = sh.vertexShader
      .replace('#include <common>', '#include <common>\n' + deform + '\nattribute vec4 aG; varying vec3 vFx, vP; varying vec4 vG; varying float vPh;')
      .replace('#include <beginnormal_vertex>', `vec3 bent = deform(position); vec3 objectNormal = normal;
        objectNormal.xy = vec2(objectNormal.x * wc - objectNormal.y * ws, objectNormal.x * ws + objectNormal.y * wc);
        objectNormal = vec3(objectNormal.x * bc + objectNormal.z * bs, objectNormal.y, objectNormal.z * bc - objectNormal.x * bs);
        vFx = vec3(aS.y, iD.y, iD.w); vG = aG; vP = position + vec3(iB.y > 1.5 ? 0.0 : aS.x * iD.x, 0.0, 0.0); vPh = iD.z;`)
      .replace('#include <begin_vertex>', 'vec3 transformed = bent;');
    sh.fragmentShader = sh.fragmentShader
      .replace('#include <common>', '#include <common>' + FN)
      .replace('#include <color_fragment>', '#include <color_fragment>' + PAINT)
      .replace('#include <roughnessmap_fragment>', 'float roughnessFactor = vG.w;')
      .replace('#include <emissivemap_fragment>', LIT);
  };
  m.customProgramCacheKey = () => 'bent' + key;
  const d = new THREE.MeshDepthMaterial({ depthPacking: THREE.RGBADepthPacking });
  d.onBeforeCompile = (sh) => {
    Object.assign(sh.uniforms, uniforms);
    sh.vertexShader = sh.vertexShader.replace('#include <common>', '#include <common>\n' + deform).replace('#include <begin_vertex>', 'vec3 transformed = deform(position) * step(0.5, iD.w);');
  };
  d.customProgramCacheKey = () => 'bentD' + key;
  depthMats.set(m, d);
  return m;
}

// Pools of instanced looks: begin(), put(...) per object, end()
export function createBatches(scene) {
  const list = [], M = new THREE.Matrix4(), pos = new THREE.Vector3(), scl = new THREE.Vector3(), quat = new THREE.Quaternion(), eul = new THREE.Euler(0, 0, 0, 'YXZ');
  return {
    list,
    add(geo, mat, cap = 40, { cast = true, order = 0 } = {}) {
      const mk = () => new THREE.InstancedBufferAttribute(new Float32Array(cap * 4), 4).setUsage(THREE.DynamicDrawUsage), iD = mk(), iB = mk(), d = depthMats.get(mat);
      geo.setAttribute('iD', iD); geo.setAttribute('iB', iB);
      const mesh = new THREE.InstancedMesh(geo, mat, cap);
      mesh.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
      mesh.frustumCulled = false; mesh.count = 0; mesh.visible = false; mesh.renderOrder = order;
      if (d) mesh.customDepthMaterial = d;
      mesh.castShadow = cast && !!d; mesh.receiveShadow = !!d;
      scene.add(mesh);
      const b = { mesh, iD, iB, cap, n: 0 };
      list.push(b);
      return b;
    },
    begin() { for (let i = 0; i < list.length; i++) list[i].n = 0; },
    put(b, theta, y, rx, ry, rz, sx, sy, sz, d0, d1, d2, d3, b0 = 0, b1 = 0, b2 = 0, b3 = 0, r = ORBIT_R) {
      if (b.n >= b.cap) return;
      pos.set(Math.sin(theta) * r, y, Math.cos(theta) * r);
      eul.set(rx, ry, rz); quat.setFromEuler(eul); scl.set(sx, sy, sz);
      M.compose(pos, quat, scl).toArray(b.mesh.instanceMatrix.array, b.n * 16);
      const a = b.iD.array, c = b.iB.array, o = b.n * 4;
      a[o] = d0; a[o + 1] = d1; a[o + 2] = d2; a[o + 3] = d3; c[o] = b0; c[o + 1] = b1; c[o + 2] = b2; c[o + 3] = b3;
      b.n++;
    },
    end() {
      for (let i = 0; i < list.length; i++) {
        const b = list[i], m = b.mesh.instanceMatrix;
        b.mesh.count = b.n; b.mesh.visible = b.n > 0;
        if (!b.n) continue;
        m.clearUpdateRanges(); m.addUpdateRange(0, b.n * 16); m.needsUpdate = true;
        b.iD.clearUpdateRanges(); b.iD.addUpdateRange(0, b.n * 4); b.iD.needsUpdate = true;
        b.iB.clearUpdateRanges(); b.iB.addUpdateRange(0, b.n * 4); b.iB.needsUpdate = true;
      }
    },
    clear() { for (const b of list) { b.n = b.mesh.count = 0; b.mesh.visible = false; } },
  };
}
