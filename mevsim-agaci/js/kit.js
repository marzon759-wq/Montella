// Shared modelling kit: soft, smooth, gradient-painted toy shapes. Everyone uses these so the world looks like one thing.
import * as THREE from 'three';

// Lit material with a soft coloured rim. opts: any MeshStandardMaterial options + rim (0..1), rimColor.
export function toyMaterial(opts = {}) {
  const { rim = 0.35, rimColor = '#fff1d6', ...rest } = opts;
  const m = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.72, metalness: 0, ...rest });
  const uRim = { value: new THREE.Color(rimColor).multiplyScalar(rim) };
  m.userData.uRim = uRim;
  m.onBeforeCompile = (sh) => {
    sh.uniforms.uRim = uRim;
    sh.fragmentShader = sh.fragmentShader
      .replace('#include <common>', '#include <common>\nuniform vec3 uRim;')
      .replace('#include <opaque_fragment>', 'float rimF = pow(1.0 - saturate(dot(normal, normalize(vViewPosition))), 3.0);\noutgoingLight += uRim * rimF * (0.35 + 0.65 * diffuseColor.rgb);\n#include <opaque_fragment>');
  };
  m.customProgramCacheKey = () => 'toy1';
  return m;
}

// Vertical colour gradient (local y), optionally darker in creases via ao(x,y,z) -> 0..1
export function paint(geo, bottom, top = bottom, ao = null) {
  const a = new THREE.Color(bottom), b = new THREE.Color(top), c = new THREE.Color();
  geo.computeBoundingBox();
  const { min, max } = geo.boundingBox, p = geo.attributes.position, h = Math.max(1e-5, max.y - min.y);
  const out = new Float32Array(p.count * 3);
  for (let i = 0; i < p.count; i++) {
    c.copy(a).lerp(b, (p.getY(i) - min.y) / h);
    if (ao) c.multiplyScalar(ao(p.getX(i), p.getY(i), p.getZ(i)));
    c.toArray(out, i * 3);
  }
  geo.setAttribute('color', new THREE.BufferAttribute(out, 3));
  return geo;
}

// Merge painted geometries into one (position, normal, color [, uv dropped]). Consumes the inputs.
export function merge(list) {
  let nv = 0, ni = 0;
  for (const g of list) { nv += g.attributes.position.count; ni += g.index ? g.index.count : g.attributes.position.count; }
  const pos = new Float32Array(nv * 3), nor = new Float32Array(nv * 3), col = new Float32Array(nv * 3).fill(1), idx = new (nv > 65535 ? Uint32Array : Uint16Array)(ni);
  let v = 0, k = 0;
  for (const g of list) {
    const n = g.attributes.position.count;
    if (!g.attributes.normal) g.computeVertexNormals();
    pos.set(g.attributes.position.array, v * 3); nor.set(g.attributes.normal.array, v * 3);
    if (g.attributes.color) col.set(g.attributes.color.array, v * 3);
    if (g.index) for (let i = 0; i < g.index.count; i++) idx[k++] = g.index.getX(i) + v; else for (let i = 0; i < n; i++) idx[k++] = i + v;
    v += n; g.dispose();
  }
  const out = new THREE.BufferGeometry();
  out.setAttribute('position', new THREE.BufferAttribute(pos, 3));
  out.setAttribute('normal', new THREE.BufferAttribute(nor, 3));
  out.setAttribute('color', new THREE.BufferAttribute(col, 3));
  out.setIndex(new THREE.BufferAttribute(idx, 1));
  return out;
}

// Smooth value noise, -1..1
const hash = (x, y, z) => { let h = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 1274126177); h = Math.imul(h ^ (h >>> 13), 1103515245); return ((h ^ (h >>> 16)) >>> 0) / 2147483648 - 1; };
export function noise(x, y, z) {
  const X = Math.floor(x), Y = Math.floor(y), Z = Math.floor(z), s = (t) => t * t * (3 - 2 * t), u = s(x - X), v = s(y - Y), w = s(z - Z), L = (a, b, t) => a + (b - a) * t;
  return L(L(L(hash(X, Y, Z), hash(X + 1, Y, Z), u), L(hash(X, Y + 1, Z), hash(X + 1, Y + 1, Z), u), v), L(L(hash(X, Y, Z + 1), hash(X + 1, Y, Z + 1), u), L(hash(X, Y + 1, Z + 1), hash(X + 1, Y + 1, Z + 1), u), v), w);
}
// Push vertices along their normal by noise, then smooth the normals. Gives organic lumps instead of perfect spheres.
export function lump(geo, amount = 0.05, freq = 2) {
  const p = geo.attributes.position, n = geo.attributes.normal;
  for (let i = 0; i < p.count; i++) {
    const x = p.getX(i), y = p.getY(i), z = p.getZ(i), d = noise(x * freq, y * freq, z * freq) * amount;
    p.setXYZ(i, x + n.getX(i) * d, y + n.getY(i) * d, z + n.getZ(i) * d);
  }
  geo.computeVertexNormals();
  return geo;
}
export const ball = (r = 1, sx = 1, sy = 1, sz = 1, seg = 20) => new THREE.SphereGeometry(r, seg, Math.ceil(seg * 0.7)).scale(sx, sy, sz);
// Solid of revolution from [radius, y] points, smoothed
export function lathe(points, seg = 24, smooth = 18) {
  const c = new THREE.SplineCurve(points.map(([r, y]) => new THREE.Vector2(r, y)));
  return new THREE.LatheGeometry(c.getPoints(smooth).map((q) => q.set(Math.max(0, q.x), q.y)), seg);
}
// Tube along points with a radius function r(t); closed round ends
export function taperTube(points, r, seg = 24, sides = 10) {
  const curve = new THREE.CatmullRomCurve3(points.map((q) => new THREE.Vector3(...q)));
  const g = new THREE.TubeGeometry(curve, seg, 1, sides), p = g.attributes.position, c = new THREE.Vector3();
  for (let i = 0; i <= seg; i++) {
    const t = i / seg, end = Math.min(1, Math.sqrt(Math.max(0, 1 - Math.max(0, 1 - Math.min(t, 1 - t) * seg / 2) ** 2)) + 1e-3);
    curve.getPointAt(t, c);
    for (let j = 0; j <= sides; j++) { const k = i * (sides + 1) + j, R = r(t) * end; p.setXYZ(k, c.x + (p.getX(k) - c.x) * R, c.y + (p.getY(k) - c.y) * R, c.z + (p.getZ(k) - c.z) * R); }
  }
  g.computeVertexNormals();
  return g;
}
