// Fındık the squirrel, v2. One smooth skinned body whose fur, face and clothes are painted in the shader, instanced fur
// shells on top, a thin dark hull behind, and one skinned "gear" mesh per outfit. Feet at the group origin, +Z = camera.
// Emotions are shader uniforms (lids, iris, eye shape) plus brow, ear and mouth joints.
import * as THREE from 'three';
import { clamp, lerp, damp, TAU } from './config.js';

// colors: fur, dark (back, paws, ear tips), belly, tip (tail end), scarf, scarf2 (stripes), line (outline), iris
// cloth: painted clothes. pat: 0 plain, 1 hoops, 2 buttons, 3 knitted pattern, 4 stars, 5 panel seams
export const SKINS = [
  { id: 'findik', name: 'Fındık', cost: 0, colors: { fur: '#f0741c', dark: '#a83c12', belly: '#fff0d6', tip: '#ffdc9e', scarf: '#0fb5a4', scarf2: '#fff3cf', line: '#4a1a10', iris: '#7a3f12' } },
  { id: 'kestane', name: 'Kestane', cost: 60, colors: { fur: '#9c4524', dark: '#5e2314', belly: '#ffdcb0', tip: '#e79a55', scarf: '#ffb81f', scarf2: '#fff1c2', line: '#32100c', iris: '#2f7a2c' }, cloth: { top: '#4f9b34', top2: '#2f6e25', pat: 0, sleeve: '#5fae3e', pants: '#6b4326', boot: '#4a2c18' } },
  { id: 'kar', name: 'Kar Tanesi', cost: 150, colors: { fur: '#eef5ff', dark: '#9fc3ea', belly: '#ffffff', tip: '#b5dcff', scarf: '#ef3050', scarf2: '#ffffff', line: '#3b5684', iris: '#1f7fd6' }, cloth: { top: '#d92544', top2: '#ffffff', pat: 3, sleeve: '#d92544', glove: '#ffffff', boot: '#7d4a30' } },
  { id: 'gece', name: 'Gece', cost: 300, colors: { fur: '#5a55bd', dark: '#322c78', belly: '#d5cfff', tip: '#a39cff', scarf: '#ff3d5e', scarf2: '#ff8a7a', line: '#1a1446', iris: '#ffb01f' }, cloth: { top: '#24213f', top2: '#4a4580', pat: 0, sleeve: '#24213f', glove: '#3a3568', pants: '#24213f', boot: '#15132a' } },
  { id: 'korsan', name: 'Kaptan', cost: 400, colors: { fur: '#d98a3d', dark: '#8a4a1e', belly: '#ffeccb', tip: '#fff0cf', scarf: '#d8232f', scarf2: '#ffffff', line: '#3d1c12', iris: '#1d7f8c' }, cloth: { top: '#fdf6e6', top2: '#d8232f', pat: 1, sleeve: '#25366e', pants: '#2b2438', boot: '#4a2817' } },
  { id: 'seftali', name: 'Şeftali', cost: 500, colors: { fur: '#ff9a80', dark: '#ea5a76', belly: '#fff3e2', tip: '#ffe6b0', scarf: '#ff6fae', scarf2: '#ffffff', line: '#7a2540', iris: '#c23a72' }, cloth: { top: '#ff7fb5', top2: '#ffd1e6', pat: 0, boot: '#ff7fb5' } },
  { id: 'ari', name: 'Bal Arısı', cost: 700, colors: { fur: '#ffb52e', dark: '#c26a12', belly: '#fff4d0', tip: '#fff0b0', scarf: '#ffcf1f', scarf2: '#3a2413', line: '#3a1f0e', iris: '#8a4a10' }, cloth: { top: '#ffcf1f', top2: '#33210f', pat: 1, sleeve: '#33210f', glove: '#fff4d0', boot: '#33210f', tail: '#33210f' } },
  { id: 'yildiz', name: 'Yıldız Tozu', cost: 900, glow: 0.4, colors: { fur: '#9b6bff', dark: '#e04fc8', belly: '#e6fbff', tip: '#7df9ff', scarf: '#ffe45c', scarf2: '#ff8fe0', line: '#2b1266', iris: '#18b9d8' }, cloth: { top: '#3a2a9c', top2: '#ffe45c', pat: 4, sleeve: '#4a36b8', boot: '#ffcf3a' } },
  { id: 'viking', name: 'Viking', cost: 1400, colors: { fur: '#d4552a', dark: '#7e2a18', belly: '#ffe6c8', tip: '#ffc27a', scarf: '#8a6a4a', scarf2: '#e8d8b8', line: '#38150f', iris: '#2f73c4' }, cloth: { top: '#5b7f92', top2: '#38566a', pat: 5, sleeve: '#c9b48c', glove: '#6b4326', pants: '#6b4326', boot: '#4a2c18' } },
  { id: 'astronot', name: 'Astronot', cost: 2500, colors: { fur: '#f58a34', dark: '#b34d18', belly: '#fff2de', tip: '#ffe2b0', scarf: '#ff7a1f', scarf2: '#ffffff', line: '#2a3550', iris: '#1f8fd6' }, cloth: { top: '#f4f7fc', top2: '#ff7a1f', pat: 5, sleeve: '#f4f7fc', glove: '#ff7a1f', pants: '#f4f7fc', boot: '#5a6a88' } },
];

const HEAD_Y = 0.44, TAIL_N = 8, TAIL_L = 0.142, TAIL_LEN = TAIL_N * TAIL_L;
// Tail poses: angle of each joint from straight up (negative = backward).
const TAIL_REST = [-1.8, -1.15, -0.45, 0.0, 0.14, -0.1, -0.75, -1.5];
const TAIL_UP = [-1.5, -1.75, -1.95, -2.1, -2.2, -2.25, -2.35, -2.45];     // rising: drags behind
const TAIL_DOWN = [-1.1, -0.45, -0.15, 0, 0.05, 0.1, 0.1, 0.1];            // falling: blown straight up
const TAIL_CURL = [-0.95, -0.35, 0.1, 0.75, 1.35, 1.8, 2.2, 2.6];          // slam: over the head like an acorn cap
const TAIL_OUT = [-1.6, -1.6, -1.55, -1.5, -1.5, -1.5, -1.5, -1.5];        // twirl: a rotor blade

// What a surface is, read by the shader. 1-7 are painted from their local position.
const P = { HEAD: 1, TORSO: 2, TAIL: 3, ARM: 4, LEG: 5, EAR: 6, EYE: 7, KNIT: 8, CLOTH: 9, METAL: 10, GLOW: 11, FUR: 12, CREAM: 13, DARK: 14, PAD: 15 };

// ---------- geometry helpers ----------
const V = new THREE.Vector3(), N = new THREE.Vector3(), M = new THREE.Matrix4(), C = new THREE.Color(), C2 = new THREE.Color();
function place(g, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0) {
  return g.applyMatrix4(M.makeRotationFromEuler(new THREE.Euler(rx, ry, rz))).translate(x, y, z);
}
let Q = 1;                      // detail: outfits and props use a little less than the body
const seg = (n) => Math.max(5, Math.round(n * Q));
const torus = (R, r, a, b, arc = TAU) => new THREE.TorusGeometry(R, r, Math.max(4, seg(a)), seg(b), arc);
const ball = (rx, ry = rx, rz = rx, w = 14, h = 10) => new THREE.SphereGeometry(1, seg(w), Math.max(4, Math.round(h * Q))).scale(rx, ry, rz);
const dome = (rx, ry, rz, w = 20, h = 4) => new THREE.SphereGeometry(1, w, h, 0, TAU, 0, Math.PI / 2).rotateX(Math.PI / 2).scale(rx, ry, rz);
// Smooth normals, also across seams.
function weld(g) {
  g.computeVertexNormals();
  const p = g.attributes.position, n = g.attributes.normal, map = new Map(), q = (v) => Math.round(v * 5e3 + 0.137);
  const key = (i) => `${q(p.getX(i))},${q(p.getY(i))},${q(p.getZ(i))}`;
  for (let i = 0; i < p.count; i++) { const k = key(i); N.fromBufferAttribute(n, i); map.has(k) ? map.get(k).add(N) : map.set(k, N.clone()); }
  for (let i = 0; i < p.count; i++) { N.copy(map.get(key(i))).normalize(); n.setXYZ(i, N.x, N.y, N.z); }
  return g;
}
function warp(g, f) {           // f changes V in place
  const p = g.attributes.position;
  for (let i = 0; i < p.count; i++) { V.fromBufferAttribute(p, i); f(V, i); p.setXYZ(i, V.x, V.y, V.z); }
  return weld(g);
}
// Box with soft corners (a super-ellipsoid)
const rbox = (w, h, d, e = 0.32, s = 14) => warp(new THREE.SphereGeometry(1, seg(s) & ~1, Math.max(4, seg(s) - 4) & ~1), (v) => {
  const m = (a) => Math.sign(a) * Math.pow(Math.abs(a), e); v.set(m(v.x) * w / 2, m(v.y) * h / 2, m(v.z) * d / 2);
});
// Curved lock of fur: base at the origin, along +Y, bending toward +Z
const lock = (len, r, bend = 0.3, side = 5, flat = 0.7) => warp(new THREE.CylinderGeometry(1, 1, 1, Math.min(5, side), 3, true).translate(0, 0.5, 0), (v) => {
  const t = clamp(v.y, 0, 1), k = r * Math.pow(1 - t, 0.75) * (0.75 + t * 0.9); v.set(v.x * k, t * len, v.z * k * flat + bend * len * t * t);
});
const lathe = (pts, sides = 24, n = 14) => weld(new THREE.LatheGeometry(new THREE.SplineCurve(pts.map(([r, y]) => new THREE.Vector2(r, y))).getPoints(Math.round(n * Q)).map((q) => q.set(Math.max(0, q.x), q.y)), seg(sides)));
function tube(pts, r, rows = 12, sides = 6) {      // r = number or f(t)
  const curve = new THREE.CatmullRomCurve3(pts.map((q) => new THREE.Vector3(...q))), g = new THREE.TubeGeometry(curve, rows, 1, sides), c = new THREE.Vector3();
  return warp(g, (v, i) => { const t = Math.floor(i / (sides + 1)) / rows; curve.getPointAt(t, c); v.sub(c).multiplyScalar(typeof r === 'number' ? r : r(t)).add(c); });
}
function star(R, depth = 0.03, inner = 0.48) {
  const s = new THREE.Shape();
  for (let i = 0; i <= 10; i++) { const a = i / 10 * TAU + Math.PI / 2, r = i % 2 ? R * inner : R; i ? s.lineTo(Math.cos(a) * r, Math.sin(a) * r) : s.moveTo(Math.cos(a) * r, Math.sin(a) * r); }
  return weld(new THREE.ExtrudeGeometry(s, { depth, bevelEnabled: false }).translate(0, 0, -depth / 2));
}

// Collects parts into one skinned geometry.
// o: { bone: index | f(y)->[a,b,weightOfB], part, c, c2 (colour bottom, top), fur: length | f(x,y,z), line: outline? }
class Builder {
  constructor() { this.a = { position: [], normal: [], color: [], uv: [], aux: [], skinIndex: [], skinWeight: [] }; this.idx = []; this.line = []; this.shell = []; }
  add(g, o) {
    const { bone = 0, part = P.CLOTH, c = '#ffffff', c2 = c, fur = 0 } = o, A = this.a, base = A.position.length / 3;
    g.computeBoundingBox();
    const { min, max } = g.boundingBox, p = g.attributes.position, n = g.attributes.normal, uv = g.attributes.uv, h = Math.max(1e-5, max.y - min.y);
    // uv in fur-texture tiles: whole numbers around, so the seam closes
    const su = Math.max(1, Math.round((max.x - min.x + max.z - min.z) * 0.5 * Math.PI / 0.4)), sv = Math.max(0.3, h * 1.3 / 0.4);
    const line = o.line ?? (Q === 1 || Math.max(h, max.x - min.x, max.z - min.z) > 0.09);    // no outline on tiny outfit bits
    C.set(c); C2.set(c2);
    const len = [];
    for (let i = 0; i < p.count; i++) {
      const x = p.getX(i), y = p.getY(i), z = p.getZ(i), t = (y - min.y) / h, f = typeof fur === 'function' ? fur(x, y, z) : fur;
      A.position.push(x, y, z); A.normal.push(n.getX(i), n.getY(i), n.getZ(i));
      A.color.push(lerp(C.r, C2.r, t), lerp(C.g, C2.g, t), lerp(C.b, C2.b, t));
      if (part === P.KNIT) A.uv.push(uv.getX(i), uv.getY(i)); else A.uv.push(uv ? uv.getX(i) * su : 0, uv ? uv.getY(i) * sv : 0);
      A.aux.push(part, f); len.push(f);
      const b = typeof bone === 'function' ? bone(y) : [bone, 0, 0];
      A.skinIndex.push(b[0], b[1], 0, 0); A.skinWeight.push(1 - b[2], b[2], 0, 0);
    }
    const ix = g.index ? g.index.array : Array.from({ length: p.count }, (_, i) => i);
    for (let i = 0; i < ix.length; i += 3) for (let k = 0; k < 3; k++) {
      const q = base + ix[i + k]; this.idx.push(q);
      if (line) this.line.push(q);
      if (part !== P.EYE && len[ix[i]] + len[ix[i + 1]] + len[ix[i + 2]] > 0.012) this.shell.push(q);
    }
    g.dispose();
    return this;
  }
  build() {
    const size = { position: 3, normal: 3, color: 3, uv: 2, aux: 2, skinIndex: 4, skinWeight: 4 }, attr = {};
    for (const k in size) attr[k] = k === 'skinIndex' ? new THREE.Uint16BufferAttribute(this.a[k], 4) : new THREE.Float32BufferAttribute(this.a[k], size[k]);
    const mk = (g, index) => { for (const k in attr) g.setAttribute(k, attr[k]); g.setIndex(index); return g; };
    const out = { main: mk(new THREE.BufferGeometry(), this.idx), line: mk(new THREE.BufferGeometry(), this.line) };
    if (this.shell.length) {
      const s = out.shell = mk(new THREE.InstancedBufferGeometry(), this.shell);
      s.setAttribute('layer', new THREE.InstancedBufferAttribute(new Float32Array([0.33, 0.67, 1]), 1)); s.instanceCount = 3;
    }
    return out;
  }
}

// ---------- shaders ----------
// Tiling field of little hair cones; its mipmaps melt into a soft edge at game size.
function furTexture() {
  const S = 128, d = new Uint8Array(S * S);
  let r = 7; const rnd = () => (r = (r * 16807) % 2147483647) / 2147483647;
  for (let k = 0; k < 760; k++) {
    const x = rnd() * S, y = rnd() * S, h = 0.45 + 0.55 * rnd(), R = 3.6;
    for (let j = -4; j <= 4; j++) for (let i = -4; i <= 4; i++) {
      const X = Math.floor(x) + i, Y = Math.floor(y) + j, q = Math.hypot(X - x, (Y - y) * 0.8), v = h * (1 - q / R) * 330;
      const at = ((Y + S) % S) * S + (X + S) % S; if (v > d[at]) d[at] = Math.min(255, v);
    }
  }
  const t = new THREE.DataTexture(d, S, S, THREE.RedFormat);
  t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter;
  t.generateMipmaps = true; t.unpackAlignment = 1; t.needsUpdate = true;
  return t;
}

const PAINT = /* glsl */`
varying vec3 vP; varying vec2 vAux; varying vec2 vFuv; varying float vLayer;
uniform vec3 cFur, cDark, cBelly, cTip, cScarf, cScarf2, cLine, cIris;
uniform vec4 kTop, kTop2, kSleeve, kGlove, kPants, kBoot, kTail;
uniform vec4 uEye, uLook; uniform float uPat, uTime, uFever, uFlash, uGlow; uniform sampler2D tFur;
float cloth, unlit, glow, gloss;
float band(float a, float w){ return smoothstep(w, -w, a); }
float ell(vec2 p, vec2 r){ return length(p / r) - 1.0; }
float line2(vec2 p, vec2 a, vec2 b){ vec2 d = b - a; return length(p - a - d * clamp(dot(p - a, d) / dot(d, d), 0.0, 1.0)); }
vec3 weave(vec3 c, vec2 p){ return c * (0.975 + 0.025 * sin(p.x * 210.0) * sin(p.y * 210.0)); }
vec3 garment(vec3 p){
  vec3 c = kTop.rgb; float a = atan(p.x, p.z);
  if (uPat < 0.5) c = mix(c, kTop2.rgb, band(abs(p.y - 0.035) - 0.012, 0.006));
  else if (uPat < 1.5) c = mix(c, kTop2.rgb, smoothstep(-0.12, 0.12, sin(p.y * 62.0)));
  else if (uPat < 3.5) { float v = p.y * 21.0; float z = abs(fract(a * 1.9099) - 0.5) * 2.0;
    c = mix(c, kTop2.rgb, step(0.5, fract(v)) * band(abs(z - fract(v * 0.5) * 1.4) - 0.28, 0.06)); c *= 0.86 + 0.14 * abs(sin(a * 34.0 + abs(sin(p.y * 170.0)) * 1.2)); }
  else if (uPat < 4.5) { vec2 g = vec2(a * 2.2, p.y * 13.0), f = fract(g) - 0.5; vec2 id = floor(g);
    float r = length(f) * (1.0 + 0.45 * cos(atan(f.y, f.x) * 5.0)); float s = band(r - 0.19, 0.05) * step(0.35, fract(sin(dot(id, vec2(12.9, 78.2))) * 43758.5));
    c = mix(mix(c, c * 0.6, smoothstep(0.25, -0.05, p.y)), kTop2.rgb, s); glow = max(glow, s * 0.9); }
  else { c = mix(c, kTop2.rgb, band(abs(p.y - 0.02) - 0.02, 0.005)); c *= 1.0 - 0.3 * band(abs(abs(p.x) - 0.11) - 0.003, 0.003); }
  return c;
}
vec3 eye(vec3 p){
  float s = sign(vAux.y); vec2 e = p.xy / vec2(0.098, 0.124);
  float r = length(e), aa = 0.05, m = uEye.x;
  vec3 dark = vec3(0.05, 0.02, 0.03), lid = mix(cFur, cBelly, 0.25);
  unlit = 0.7; gloss = 1.0;
  vec3 c;
  if (m < 0.5) {
    c = mix(vec3(0.80, 0.86, 0.95), vec3(1.0), smoothstep(0.75, 0.0, e.y));            // white, shaded by the lid
    vec2 q = e - uLook.xy; float R = 0.84 * uLook.z, d = length(q * vec2(1.0, 0.92));
    vec3 ir = mix(cIris * 0.32, cIris * 1.35 + 0.1, smoothstep(0.55, -0.75, q.y / uLook.z));
    ir *= 0.86 + 0.14 * sin(atan(q.y, q.x) * 26.0);
    ir = mix(ir, cIris * 0.18, smoothstep(R * 0.8, R, d));
    ir = mix(ir, dark, band(length(q * vec2(1.0, 0.9) - vec2(0.0, 0.03)) - 0.56 * uLook.z * uLook.w, aa));
    ir += cIris * 0.9 * band(ell(q - vec2(0.0, -0.52 * uLook.z), vec2(0.36, 0.14) * uLook.z), 0.6) * 0.6;
    c = mix(c, ir, band(d - R, aa));
    c = mix(c, vec3(1.35), band(ell(e - uLook.xy * 0.6 - vec2(-0.27, 0.40), vec2(0.25, 0.27) * mix(0.62, 1.0, uLook.z)), 0.12));
    c = mix(c, vec3(1.25), band(ell(e - uLook.xy * 0.6 - vec2(0.32, -0.33), vec2(0.12, 0.13)), 0.2));
    c = mix(c, vec3(1.1), band(ell(e - uLook.xy * 0.6 - vec2(0.13, 0.50), vec2(0.07)), 0.3) * 0.8);
    float top = uEye.y + uEye.z * s * e.x - 0.12 * e.x * e.x, bot = uEye.w + 0.2 * e.x * e.x;
    float k = max(smoothstep(-aa, aa, e.y - top), smoothstep(aa, -aa, e.y - bot));
    c = mix(c, lid * (0.85 + 0.2 * e.y), k);
    c = mix(c, dark, max(band(abs(e.y - top) - 0.07, aa), band(abs(e.y - bot) - 0.035, aa) * step(-0.98, uEye.w)) * step(r, 1.0));
    c = mix(c, dark, smoothstep(0.86, 0.94, r + 0.05 * e.y) * (1.0 - k * 0.6));
  } else {
    c = cBelly; unlit = 0.35; gloss = 0.0;
    float d;
    if (m < 1.5) d = max(abs(length(e - vec2(0.0, -0.42)) - 0.72) - 0.125, -0.32 - e.y);                      // happy arc
    else if (m < 2.5) { vec2 q = vec2(e.x * s, e.y); d = min(line2(q, vec2(0.5, 0.42), vec2(-0.42, 0.0)), line2(q, vec2(0.5, -0.42), vec2(-0.42, 0.0))) - 0.12; } // > <
    else { c = vec3(1.0); float a = atan(e.y, e.x) * s + uTime * 7.0; d = r < 0.86 ? (0.5 - abs(fract(r * 2.4 - a / 6.2832) - 0.5)) * 0.42 - 0.095 : 0.0; } // dizzy spiral
    c = mix(c, dark, band(d, aa));
  }
  return c;
}
vec3 paint(){
  vec3 p = vP, c; int id = int(vAux.x + 0.5);
  cloth = 0.0; unlit = 0.0; glow = 0.0; gloss = 0.0;
  float ax = abs(p.x), zig = 0.012 * sin(atan(p.x, p.y - 0.2) * 34.0) + 0.006 * sin(p.y * 160.0 + p.x * 90.0);
  if (id == 1) {                       // head: cream mask, blush, forehead stripes
    c = mix(cFur, cDark, smoothstep(0.34, 0.5, p.y) * 0.45 + smoothstep(-0.02, -0.25, p.z) * 0.5);
    float f = min(ell(vec2(ax - 0.132, p.y - 0.215), vec2(0.112, 0.148)), min(ell(vec2(ax - 0.15, p.y - 0.075), vec2(0.155, 0.115)), ell(vec2(p.x, p.y - 0.09), vec2(0.12, 0.095)))) * 0.12;
    c = mix(c, cDark, band(abs(ax - 0.05 * step(0.02, ax)) - 0.012 - (p.y - 0.4) * 0.12, 0.012) * smoothstep(0.34, 0.4, p.y) * step(0.0, p.z) * 0.6);
    c = mix(c, cBelly, band(f + zig * 0.7, 0.012) * smoothstep(0.0, 0.08, p.z));
    c = mix(c, vec3(1.0, 0.27, 0.25), band(ell(vec2(ax - 0.232, p.y - 0.085), vec2(0.062, 0.044)), 0.5) * 0.75 * step(0.0, p.z));
    c *= 0.72 + 0.28 * smoothstep(-0.08, 0.06, p.y);
    c = mix(c, cDark * 0.6, band(abs(ax - 0.06) - 0.004, 0.004) * band(abs(p.y - 0.112) - 0.004, 0.004) * step(0.2, p.z));
  } else if (id == 2) {
    c = mix(cFur, cDark, smoothstep(0.03, -0.17, p.z) * 0.6);
    c = mix(c, cBelly, band(ell(vec2(p.x, p.y - 0.1), vec2(0.135, 0.185)) * 0.13 + zig, 0.014) * step(0.0, p.z));
    if (kTop.a > 0.5) { c = weave(garment(p), p.xy); cloth = 1.0; if (kPants.a > 0.5 && p.y < 0.02) c = weave(kPants.rgb, p.xy); }
    c *= 0.62 + 0.38 * smoothstep(0.3, 0.16, p.y) * smoothstep(-0.13, 0.03, p.y);
  } else if (id == 3) {                // tail: dark root, glowing middle, pale tip, a stripe down the back
    float u = clamp(p.y / ${TAIL_LEN.toFixed(3)}, 0.0, 1.0), a = atan(p.x, p.z), z = 0.035 * cos(a * 8.0) + 0.02 * cos(a * 19.0 + 1.0);
    c = mix(cDark, cFur, smoothstep(0.02, 0.24, u + z * 0.6));
    c = mix(c, cDark, smoothstep(-0.55, -1.0, cos(a) + z * 3.0) * 0.55);
    c = mix(c, mix(cFur, cTip, 0.55), smoothstep(0.35, 0.95, cos(a) + z * 3.0) * smoothstep(0.15, 0.5, u) * 0.75);
    if (kTail.a > 0.5) c = mix(c, kTail.rgb, smoothstep(-0.15, 0.15, sin((u + z * 0.3) * 27.0)) * step(u, 0.8));
    c = mix(c, cTip, smoothstep(0.70, 0.76, u + z));
    c *= 0.93 + 0.13 * sin(a * 23.0 + u * 9.0) * smoothstep(0.1, 0.4, u);
    c *= mix(0.7, 1.0, smoothstep(0.0, 0.2, u));
  } else if (id == 4) {
    c = mix(cFur, cDark, smoothstep(-0.115, -0.15, p.y + zig * 0.6));
    if (kSleeve.a > 0.5 && p.y > -0.135) { c = weave(kSleeve.rgb, p.xy); c = mix(c, c * 0.6, band(abs(p.y + 0.128) - 0.008, 0.004)); cloth = 1.0; }
    if (kGlove.a > 0.5 && p.y <= -0.135) { c = kGlove.rgb; cloth = 1.0; }
    c *= 0.75 + 0.25 * smoothstep(0.03, -0.05, p.y);
  } else if (id == 5) {
    c = mix(cFur, cDark, smoothstep(-0.02, -0.05, p.y + zig * 0.5));
    if (kPants.a > 0.5 && p.y > -0.035) { c = weave(kPants.rgb, p.xy); cloth = 1.0; }
    if (kBoot.a > 0.5 && p.y <= -0.035) { c = mix(kBoot.rgb, kBoot.rgb * 0.5, step(p.y, -0.1)); c = mix(c, kBoot.rgb * 1.5 + 0.06, band(abs(p.y + 0.042) - 0.007, 0.003)); cloth = 1.0; gloss = 0.4; }
    c *= 0.72 + 0.28 * smoothstep(-0.12, 0.0, p.y);
  } else if (id == 6) {
    c = mix(cFur, cDark, smoothstep(0.09, 0.17, p.y + zig));
    float i = ell(vec2(ax * 1.0 - p.y * 0.05, p.y - 0.045), vec2(0.05, 0.095));
    c = mix(c, mix(vec3(0.75, 0.16, 0.18), vec3(1.0, 0.42, 0.40), smoothstep(-0.03, 0.1, p.y)), band(i, 0.12) * step(-0.012, p.z));
  } else if (id == 7) c = eye(p);
  else if (id == 8) {                  // knitted: V stitches along uv; blue channel of the colour = striped
    vec2 k = vFuv * vec2(1.0, 1.0); float st = step(0.5, fract(k.y * 2.5 + 0.1)) * step(0.5, vColor.b);
    c = mix(cScarf, cScarf2, st); vec2 q = k * vec2(30.0, 15.0); if (vColor.b < 0.5) q = k.yx * vec2(9.0, 44.0);
    float v = abs(fract(q.x) - 0.5); c *= 0.70 + 0.34 * smoothstep(0.1, 0.42, abs(fract(q.y + v) - 0.5) * 2.0) * (0.75 + 0.5 * smoothstep(0.02, 0.18, v)); c *= 1.08;
  }
  else if (id == 12) c = mix(cDark, cFur * 1.06, vColor.r);
  else if (id == 13) c = cBelly * (0.72 + 0.3 * vColor.r);
  else if (id == 14) c = cDark * (0.75 + 0.35 * vColor.r);
  else if (id == 15) c = mix(vec3(0.95, 0.45, 0.45), cBelly, 0.15);
  else { c = vColor.rgb; if (id == 10) gloss = 0.75; if (id == 11) { glow = 1.0; unlit = 1.0; } }
  float gold = uFever * (id == 7 ? 0.0 : id < 7 || id > 11 ? 1.0 : 0.25);
  float lum = dot(c, vec3(0.35, 0.5, 0.15));
  c = mix(c, mix(vec3(0.85, 0.13, 0.0), vec3(1.0, 0.62, 0.05), smoothstep(0.02, 0.6, lum)), gold * 0.85);
  return c;
}`;

function heroMaterial(uniforms, shell) {
  const m = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.8, metalness: 0, ...(shell ? { transparent: true, depthWrite: false } : {}) });
  m.onBeforeCompile = (s) => {
    Object.assign(s.uniforms, uniforms);
    s.vertexShader = s.vertexShader
      .replace('#include <common>', `#include <common>\nattribute vec2 aux; ${shell ? 'attribute float layer; uniform float uTime;' : ''} varying vec3 vP; varying vec2 vAux, vFuv; varying float vLayer;`)
      .replace('#include <begin_vertex>', `#include <begin_vertex>\nvP = position; vAux = aux; vFuv = uv; vLayer = 0.0;
        ${shell ? 'vLayer = layer; transformed += normal * aux.y * layer; transformed.y -= aux.y * layer * layer * 0.35; transformed.x += sin(uTime * 3.0 + position.y * 9.0) * aux.y * layer * layer * 0.12;' : ''}`);
    s.fragmentShader = s.fragmentShader
      .replace('#include <common>', '#include <common>')
      .replace('#include <clipping_planes_pars_fragment>', '#include <clipping_planes_pars_fragment>\n' + PAINT)
      .replace('#include <color_fragment>', `diffuseColor.rgb = paint();
        ${shell ? `if (cloth > 0.5 || vAux.y < 0.004) discard;
          float hair = texture2D(tFur, vFuv).r;
          diffuseColor.a = smoothstep(vLayer * 0.62 - 0.2, vLayer * 0.62 + 0.12, hair) * (1.0 - 0.35 * vLayer) * smoothstep(0.004, 0.012, vAux.y);
          diffuseColor.rgb *= 0.86 + 0.32 * vLayer * hair + 0.05 * vLayer;
          if (diffuseColor.a < 0.02) discard;` : 'if (cloth < 0.5 && vAux.y > 0.004 && vAux.x < 6.5) diffuseColor.rgb *= 0.86 + 0.2 * texture2D(tFur, vFuv).r;'}`)
      .replace('#include <roughnessmap_fragment>', 'float roughnessFactor = mix(0.82, 0.22, gloss);')
      .replace('#include <opaque_fragment>', `
        float rimF = pow(1.0 - saturate(dot(normal, normalize(vViewPosition))), 2.6);
        vec3 base = diffuseColor.rgb;
        outgoingLight = max(outgoingLight, base * 0.5);
        outgoingLight += (base * 0.75 + 0.06) * rimF * (0.6 + 0.4 * normal.y) * (1.0 - unlit);
        outgoingLight = mix(outgoingLight, base * 1.05, unlit);
        outgoingLight = mix(outgoingLight, base * (1.05 + rimF * 0.7), uGlow * (0.8 + 0.2 * sin(uTime * 3.0)) * (1.0 - unlit));
        outgoingLight += base * glow * 1.3;
        outgoingLight += uFever * (1.0 - unlit) * (base * (0.12 + 0.08 * sin(uTime * 14.0)) + vec3(1.7, 0.62, 0.05) * rimF * 0.8);
        outgoingLight = mix(outgoingLight, vec3(1.5, 1.35, 1.25), uFlash * 0.75);
        #include <opaque_fragment>`);
  };
  m.customProgramCacheKey = () => 'findik2' + (shell ? 's' : '');
  return m;
}
function lineMaterial(width) {
  const m = new THREE.MeshBasicMaterial({ side: THREE.BackSide });
  m.onBeforeCompile = (s) => {
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute vec2 aux;')
      .replace('#include <begin_vertex>', `vec3 transformed = position + normal * (${width.toFixed(4)} + max(0.0, aux.y) * 0.95);`);
  };
  m.customProgramCacheKey = () => 'findik2line' + width;
  return m;
}
// Small unlit effect shaders share this wrapper.
const FX_END = '\n#include <tonemapping_fragment>\n#include <colorspace_fragment>\n}';
function fxMaterial(frag, extra = {}, head = '', vert = '') {
  return new THREE.ShaderMaterial({
    transparent: true, depthWrite: false, ...extra, uniforms: { uTime: { value: 0 }, uA: { value: 1 }, uB: { value: 0 } },
    vertexShader: `uniform float uTime, uB; varying vec3 vN, vV, vP; varying vec2 vUv; ${head}
      void main(){ vec3 p = position; ${vert} vP = position; vUv = uv; vec4 mv = modelViewMatrix * vec4(p,1.); vN = normalize(normalMatrix*normal); vV = normalize(-mv.xyz); gl_Position = projectionMatrix*mv; }`,
    fragmentShader: `uniform float uTime, uA, uB; varying vec3 vN, vV, vP; varying vec2 vUv;
      float h1(float n){ return fract(sin(n) * 43758.5453); }
      float ns(vec2 p){ vec2 i = floor(p), f = fract(p); f = f*f*(3.-2.*f); float n = i.x + i.y*57.; return mix(mix(h1(n),h1(n+1.),f.x), mix(h1(n+57.),h1(n+58.),f.x), f.y); }
      void main(){ vec3 n = normalize(vN), v = normalize(vV); float fr = pow(1. - abs(dot(n, v)), 2.2); vec4 o;\n${frag}\ngl_FragColor = o;${FX_END}`,
  });
}

// ---------- skeleton ----------
const B = {}; // bone name -> index
function buildBones() {
  const bones = [], inv = [];
  const add = (name, parent, x, y, z) => {
    const b = new THREE.Bone(); b.position.set(x, y, z);
    if (parent) bones[B[parent]].add(b);
    B[name] = bones.push(b) - 1; inv.push(new THREE.Matrix4());
    return b;
  };
  add('body', null, 0, 0.12, 0);
  add('head', 'body', 0, HEAD_Y - 0.12, 0.02);
  add('hair', 'head', 0, 0, 0);                     // shrunk under hats
  for (const [s, k] of [[1, 'R'], [-1, 'L']]) {     // R = the +X side
    add('arm' + k, 'body', s * 0.15, 0.225, 0.04);
    add('leg' + k, 'body', s * 0.105, 0.0, 0.03);
    add('ear' + k, 'head', s * 0.178, 0.375, -0.02);
    const e = add('eye' + k, 'head', s * 0.137, 0.212, 0.243); e.rotation.set(-0.06, s * 0.4, 0);
    add('brow' + k, 'head', s * 0.125, 0.365, 0.235).rotation.set(-0.35, s * 0.42, 0);
  }
  add('smile', 'head', 0, 0.082, 0.337);
  add('open', 'head', 0, 0.057, 0.318).rotation.x = 0.18;
  for (const k of ['a', 'b']) { add(k + '0', 'body', k === 'a' ? -0.085 : -0.12, 0.275, k === 'a' ? 0.19 : 0.165); add(k + '1', k + '0', 0, -0.075, 0); add(k + '2', k + '1', 0, -0.075, 0); }
  inv[B.a1].makeTranslation(0, 0.075, 0); inv[B.a2].makeTranslation(0, 0.15, 0); inv[B.b1].copy(inv[B.a1]); inv[B.b2].copy(inv[B.a2]);
  for (let i = 0; i < TAIL_N; i++) {
    add('tail' + i, i ? 'tail' + (i - 1) : 'body', 0, i ? TAIL_L : 0.05, i ? 0 : -0.12);
    inv[B.tail0 + i].makeTranslation(0, -i * TAIL_L, 0);      // modelled straight, along +Y
  }
  return { bones, inv };
}
const tailBone = (y) => { const f = clamp(y / TAIL_L - 0.5, 0, TAIL_N - 1), i = Math.min(TAIL_N - 2, Math.floor(f)), w = f - i; return [B.tail0 + i, B.tail0 + i + 1, w * w * (3 - 2 * w)]; };
const tailFat = (u) => 0.045 + 0.19 * Math.pow(Math.sin(Math.PI * Math.min(1, Math.pow(u, 0.74) * 0.97)), 0.7);

// ---------- body ----------
const bump = (v, x, y, z, r, a) => a * Math.exp(-((Math.abs(v.x) - x) ** 2 + (v.y - y) ** 2 + (v.z - z) ** 2) / (r * r));
function buildBody() {
  const b = new Builder(), W = '#ffffff', LOCK = { c: '#555555', c2: W };        // locks: root darker
  // torso: pear
  b.add(warp(ball(0.205, 0.22, 0.18, 18, 12), (v) => { const k = 1 - Math.max(0, v.y) * 1.15 + bump(v, 0, -0.05, 0.16, 0.12, 0.06); v.x *= k; v.z *= k; v.y += 0.13; }),
    { bone: B.body, part: P.TORSO, fur: 0.018 });
  for (const [x, y, a, l] of [[0, 0.255, 0, 0.1], [0.045, 0.265, 0.35, 0.085], [-0.045, 0.265, -0.35, 0.085], [0.02, 0.21, 0.15, 0.08], [-0.025, 0.205, -0.15, 0.08]])
    b.add(place(lock(l, 0.032, 0.25), x, y, 0.135 + (0.26 - y) * 0.5, Math.PI - 0.55, 0, a), { bone: B.body, part: P.CREAM, ...LOCK, line: false });

  // head: sculpted cheeks, muzzle, brow ridge and eye sockets
  b.add(warp(ball(0.315, 0.265, 0.275, 28, 17), (v) => {
    const y = v.y / 0.265, k = 1 + 0.08 * Math.exp(-((y + 0.35) ** 2) * 5) - 0.09 * Math.max(0, y) ** 2;
    v.x *= k; v.y += 0.195; v.z += 0.01;
    const l = V2.set(v.x, v.y - 0.17, v.z).normalize(), d = bump(v, 0.17, 0.07, 0.2, 0.11, 0.038) + bump(v, 0.0, 0.085, 0.27, 0.085, 0.062) + bump(v, 0.1, 0.35, 0.18, 0.09, 0.012) - bump(v, 0.137, 0.215, 0.245, 0.085, 0.02);
    v.addScaledVector(l, d);
  }), { bone: B.head, part: P.HEAD, fur: (x, y, z) => 0.024 * clamp(Math.max((0.13 - z) / 0.1, (Math.abs(x) - 0.25) / 0.04, (y - 0.385) / 0.05), 0, 1) });
  b.add(warp(ball(0.042, 0.03, 0.03, 14, 9), (v) => { v.x *= 1 + v.y * 8; v.y += 0.142; v.z += 0.34; }), { bone: B.head, part: P.METAL, c: '#3a1016', c2: '#7a2c34', line: false });
  b.add(place(ball(0.014, 0.007, 0.006, 8, 5), -0.008, 0.157, 0.364, -0.5), { bone: B.head, part: P.GLOW, c: '#cfcfcf', line: false });
  for (const s of [1, -1]) {
    for (const [y, r, l] of [[0.1, -0.15, 0.15], [0.05, 0.25, 0.135], [0.145, -0.5, 0.1]])       // cheek tufts
      b.add(place(lock(l, 0.042, -0.15), s * 0.285, y, 0.06, 0, 0, s * (-Math.PI / 2 - r)), { bone: B.head, part: r === 0.25 ? P.CREAM : P.FUR, ...LOCK });
    for (const [r, l] of [[0.14, 0.2], [-0.06, 0.215], [-0.26, 0.18]])                           // whiskers
      b.add(place(new THREE.ConeGeometry(0.0052, l, 4, 1).translate(0, l / 2, 0), s * 0.105, 0.095 - r * 0.06, 0.285, 0.12, 0, s * (-Math.PI / 2 + r)), { bone: B.head, part: P.CLOTH, c: '#5a3428', c2: '#fff4e4', line: false });
  }
  for (const [x, z, a, l] of [[0, 0.09, 0.1, 0.13], [0.05, 0.07, -0.55, 0.105], [-0.05, 0.07, 0.65, 0.11], [0.02, 0.0, -0.2, 0.1], [-0.03, -0.02, 0.3, 0.1]])
    b.add(place(lock(l, 0.034, 0.5), x, 0.435, z, 0.05, 0, a), { bone: B.hair, part: P.FUR, ...LOCK });

  for (const [s, k] of [[1, 'R'], [-1, 'L']]) {
    const ear = B['ear' + k], arm = B['arm' + k], leg = B['leg' + k];
    b.add(warp(ball(0.088, 0.135, 0.05, 12, 9), (v) => { const t = Math.max(0, v.y / 0.135); v.x *= 1 - 0.6 * t * t; if (v.z > 0) v.z -= bump(v, 0, 0.0, 0.05, 0.07, 0.045); v.y += 0.05; }),
      { bone: ear, part: P.EAR, fur: (x, y, z) => (z < 0.005 ? 0.014 : 0) });
    for (const [x, a, l] of [[0, 0, 0.13], [0.022, -0.35, 0.09], [-0.022, 0.35, 0.09]]) b.add(place(lock(l, 0.026, -0.2), x, 0.15, 0, 0, 0, a), { bone: ear, part: P.DARK, ...LOCK });
    for (const [x, a] of [[0.02, -0.3], [-0.02, 0.25]]) b.add(place(lock(0.075, 0.018, 0.3), x, -0.02, 0.035, 0.1, 0, a), { bone: ear, part: P.CREAM, ...LOCK, line: false });

    b.add(dome(0.098, 0.124, 0.05, 24, 4), { bone: B['eye' + k], part: P.EYE, fur: s, line: false });    // aux.y = side here
    b.add(warp(new THREE.CapsuleGeometry(0.016, 0.085, 3, 6).rotateZ(Math.PI / 2), (v) => { v.y += 0.012 - v.x * v.x * 4; const t = 1 - Math.abs(v.x) * 5; v.z *= 0.8; v.y *= 0.8 + 0.3 * t; }), { bone: B['brow' + k], part: P.DARK, c: '#000000', line: false });

    // arm hangs along -Y, with a paw: palm, three fingers and a thumb
    b.add(warp(ball(0.056, 0.115, 0.056, 11, 7), (v) => { const f = 1 + clamp(-v.y, -0.1, 0.1) * 1.4; v.x *= f; v.z *= f; v.y -= 0.075; }), { bone: arm, part: P.ARM, fur: 0.012 });
    b.add(place(ball(0.053, 0.05, 0.05, 10, 6), 0, -0.185, 0.005), { bone: arm, part: P.ARM });
    for (const x of [-0.029, 0, 0.029]) b.add(place(ball(0.02, 0.034, 0.022, 7, 4), x, -0.226 + Math.abs(x) * 0.25, 0.012, 0, 0, x * 6), { bone: arm, part: P.ARM });
    b.add(place(ball(0.018, 0.028, 0.02, 7, 4), -s * 0.047, -0.182, 0.025, 0, 0, -s * 0.9), { bone: arm, part: P.ARM });
    b.add(place(dome(0.03, 0.025, 0.012, 10, 2), 0, -0.19, 0.048), { bone: arm, part: P.PAD, line: false });
    for (const a of [0.3, -0.25]) b.add(place(lock(0.075, 0.025, 0.2, 5), s * 0.045, -0.07, -0.02, 0, 0, s * (-2.1 + a)), { bone: arm, part: P.FUR, ...LOCK });
    // leg: round thigh, long foot, three toes
    b.add(warp(ball(0.092, 0.1, 0.105, 12, 7), (v) => { v.y -= 0.025; v.z += 0.01; }), { bone: leg, part: P.LEG, fur: 0.014 });
    b.add(warp(ball(0.066, 0.044, 0.112, 12, 7), (v) => { v.x *= 1 + v.z * 1.6; if (v.y < -0.022) v.y = -0.022 + (v.y + 0.022) * 0.4; v.x += s * 0.01; v.y -= 0.083; v.z += 0.06; }), { bone: leg, part: P.LEG });
    for (const x of [-0.043, 0, 0.043]) b.add(place(ball(0.027, 0.029, 0.036, 7, 5), s * 0.01 + x, -0.084, 0.165 - Math.abs(x) * 0.5), { bone: leg, part: P.LEG });
  }

  // mouths
  const ink = { part: P.CLOTH, c: '#4a1820', line: false };
  for (const s of [1, -1]) b.add(place(torus(0.028, 0.0075, 5, 9, Math.PI), s * 0.028, 0.012, -0.006, 0, s * 0.25, Math.PI), { bone: B.smile, ...ink });
  for (const s of [1, -1]) b.add(place(rbox(0.019, 0.032, 0.014, 0.45, 8), s * 0.0105, -0.026, -0.004), { bone: B.smile, part: P.GLOW, c: '#b9b4a8', line: false });
  b.add(warp(dome(0.058, 0.056, 0.022, 20, 3), (v) => { if (v.y > 0) v.y *= 0.55; }), { bone: B.open, ...ink });
  b.add(warp(dome(0.049, 0.047, 0.026, 18, 3), (v) => { if (v.y > 0) v.y *= 0.55; }), { bone: B.open, part: P.CLOTH, c: '#7a1428', c2: '#a02840', line: false });
  b.add(place(dome(0.033, 0.024, 0.016, 12, 3), 0, -0.026, 0.017), { bone: B.open, part: P.CLOTH, c: '#ff6f80', c2: '#ff93a0', line: false });
  for (const s of [1, -1]) b.add(place(rbox(0.021, 0.026, 0.012, 0.45, 8), s * 0.0115, 0.014, 0.024), { bone: B.open, part: P.GLOW, c: '#c4beb2', line: false });

  // tail: a smooth plume with locks of fur along it
  const rows = 16, round = 15;
  b.add(warp(new THREE.CylinderGeometry(1, 1, TAIL_LEN, round, rows).translate(0, TAIL_LEN / 2, 0), (v) => {
    const u = clamp(v.y / TAIL_LEN, 0, 1), a = Math.atan2(v.x, v.z), r = Math.hypot(v.x, v.z) < 0.01 ? 0 : tailFat(u) * (1 + 0.05 * Math.cos(a * 5 + u * 5));
    v.set(Math.sin(a) * r, u * TAIL_LEN + (r ? 0 : u > 0.5 ? 0.02 : 0), Math.cos(a) * r);
  }), { bone: tailBone, part: P.TAIL, fur: (x, y) => 0.06 * clamp(y / 0.25, 0.1, 1) });
  for (let i = 0; i < 26; i++) {
    const u = 0.2 + 0.78 * (i / 25), a = i * 2.39996, r = tailFat(u) * 0.86, l = 0.13 + 0.05 * Math.sin(i * 1.7) + 0.05 * u, t = 0.62 - 0.45 * u * u;
    b.add(place(lock(l, 0.05, -0.25, 6), 0, 0, 0, t).translate(0, 0, r).rotateY(a).translate(0, u * TAIL_LEN - 0.04, 0), { bone: tailBone, part: P.TAIL, line: false });
  }
  for (let i = 0; i < 5; i++) b.add(place(lock(0.15, 0.05, 0.25, 6), 0, 0, 0, 0.28).translate(0, 0, 0.025).rotateY(i / 5 * TAU).translate(0, TAIL_LEN - 0.04, 0), { bone: tailBone, part: P.TAIL });
  return b;
}
const V2 = new THREE.Vector3();

// ---------- outfits ----------
function addScarf(b, len = 0.225) {
  b.add(warp(place(torus(0.152, 0.05, 10, 26), 0, 0.3, 0.015, Math.PI / 2 + 0.12), (v) => { v.y += 0.012 * Math.sin(Math.atan2(v.x, v.z) * 3 + 1); }), { bone: B.body, part: P.KNIT, c: '#ffff00' });
  b.add(place(rbox(0.1, 0.085, 0.07, 0.6), -0.1, 0.285, 0.165, 0, -0.4, 0.2), { bone: B.body, part: P.KNIT, c: '#ffff00' });
  for (const [k, l] of [['a', len], ['b', len * 0.8]]) {
    const chain = (y) => { const f = clamp(-y / 0.075 - 0.4, 0, 1.999), i = Math.floor(f); return [B[k + i], B[k + (i + 1)], f - i]; };
    b.add(warp(new THREE.BoxGeometry(0.088, l, 0.028, 4, 8, 1).translate(0, -l / 2, 0), (v) => { const t = -v.y / l; v.x *= 0.78 + 0.35 * t; if (Math.abs(v.x) > 0.04) v.z *= 0.6; }), { bone: chain, part: P.KNIT, c: '#ffffff' });
    for (let i = -2; i < 3; i++) b.add(place(lock(0.038, 0.009, 0, 4, 1), i * 0.02, -l + 0.004, 0, Math.PI), { bone: chain, part: P.KNIT, c: '#ffff00', line: false });
  }
}
const beltAt = (b, y, c, r = 0.205) => b.add(place(torus(1, 0.09, 6, 26).scale(r, r * 0.9, 0.24), 0, y, 0.004, Math.PI / 2), { bone: B.body, c });
const buckle = (b, y, z = 0.2) => b.add(place(rbox(0.07, 0.055, 0.025), 0, y, z), { bone: B.body, part: P.METAL, c: '#e8a41a', c2: '#ffe27a' });
function addSatchel(b, c = '#7a4524', c2 = '#a9683a') {
  b.add(place(torus(1, 0.062, 5, 28).scale(0.2, 0.235, 0.2), 0, 0.135, 0.01, 0, Math.PI / 2 - 0.0, 0).rotateY(0).applyMatrix4(M.makeRotationZ(-0.0)).applyMatrix4(M.makeRotationY(0.95)), { bone: B.body, c });
  b.add(place(rbox(0.075, 0.125, 0.15), 0.215, 0.015, 0.03, 0, 0, 0.12), { bone: B.body, c, c2 });
  b.add(place(rbox(0.03, 0.08, 0.158), 0.255, 0.05, 0.03, 0, 0, 0.12), { bone: B.body, c: c2, c2: '#c98650' });
  b.add(place(ball(0.018, 0.022, 0.018, 8, 6), 0.274, 0.012, 0.03), { bone: B.body, part: P.METAL, c: '#ffcf3a' });
}
const leafGeo = (l, w) => warp(new THREE.SphereGeometry(1, 12, 8).scale(w, l / 2, 0.012).translate(0, l / 2, 0), (v) => { const t = v.y / l; v.x *= 1.3 - 0.85 * t; v.z += t * t * l * 0.3 - Math.abs(v.x) * 0.25; });
const flower = (b, bone, R, m, petal, core = '#ffc928') => {          // m: matrix placing it, facing +Z
  for (let i = 0; i < 5; i++) { const a = i / 5 * TAU; b.add(place(ball(R * 0.55, R * 0.55, R * 0.22, 8, 5), Math.cos(a) * R * 0.62, Math.sin(a) * R * 0.62, 0).applyMatrix4(m), { bone, c: petal, line: false }); }
  b.add(ball(R * 0.36, R * 0.36, R * 0.35, 8, 6).applyMatrix4(m), { bone, c: core, line: false });
};
const HATS = ['kestane', 'kar', 'korsan', 'yildiz', 'viking'];
const OUTFIT = {
  findik(b) { addScarf(b); addSatchel(b); },
  kestane(b) {              // forest archer: feathered cap, leaf collar
    b.add(warp(lathe([[0.235, 0], [0.225, 0.05], [0.17, 0.14], [0.08, 0.2], [0, 0.225]], 24), (v) => { const t = v.y / 0.225; v.z = v.z * (1.05 + 0.2 * (1 - t)) - t * t * 0.1; v.y += 0.375; }), { bone: B.head, c: '#2f7a28', c2: '#6cc23f' });
    b.add(warp(lathe([[0.2, 0.0], [0.27, 0.0], [0.292, 0.035], [0.275, 0.05], [0.22, 0.035], [0.2, 0.0]], 28), (v) => { const a = Math.atan2(v.x, v.z); v.z *= 1.12; v.y += 0.385 + 0.05 * Math.abs(Math.sin(a)) - 0.03 * Math.cos(a) - 0.0; }), { bone: B.head, c: '#235f20', c2: '#4f9b34' });
    b.add(place(warp(leafGeo(0.3, 0.036), (v) => { v.x += v.y * v.y * 1.1; }), 0.17, 0.44, -0.02, -0.5, 0.5, -0.3), { bone: B.head, c: '#d8232f', c2: '#ff8a3a' });
    for (let i = 0; i < 9; i++) { const a = i / 9 * TAU + 0.2; b.add(leafGeo(0.13, 0.042).rotateX(Math.PI - 0.95).translate(0, 0.3, 0.12).rotateY(a), { bone: B.body, c: i % 2 ? '#8fd450' : '#5fae3e', c2: '#2f6e25' }); }
    beltAt(b, 0.035, '#5a3218'); buckle(b, 0.035); addSatchel(b);
  },
  kar(b) {                  // bobble hat, ear flaps, knitted jumper
    b.add(warp(new THREE.SphereGeometry(1, 26, 10, 0, TAU, 0, Math.PI / 2).scale(0.24, 0.2, 0.225), (v) => { v.y += 0.4; v.z -= 0.005; }), { bone: B.head, part: P.KNIT, c: '#ffffff' });
    b.add(place(torus(0.228, 0.043, 9, 28), 0, 0.405, 0.0, Math.PI / 2 - 0.08), { bone: B.head, c: '#dfe9f7', c2: '#ffffff' });
    b.add(place(ball(0.08, 0.08, 0.08, 14, 10), 0, 0.635, -0.01), { bone: B.head, c: '#dfe9f7', c2: '#ffffff', fur: 0.03 });
    addScarf(b, 0.25);
    for (const s of [1, -1]) b.add(place(torus(0.05, 0.02, 7, 14), 0, -0.135, 0, Math.PI / 2), { bone: B[s > 0 ? 'armR' : 'armL'], c: '#ffffff' });
    b.add(place(torus(1, 0.13, 7, 24).scale(0.2, 0.175, 0.24), 0, -0.02, 0, Math.PI / 2), { bone: B.body, c: '#ffffff' });
  },
  gece(b) {                 // ninja: headband with a moon plate, sash, sword on the back
    b.add(place(torus(1, 0.105, 7, 32).scale(0.292, 0.272, 0.36), 0, 0.352, 0.002, Math.PI / 2 - 0.16), { bone: B.head, c: '#c81f45', c2: '#ff4a66' });
    b.add(place(rbox(0.15, 0.085, 0.035), 0, 0.388, 0.258, -0.5), { bone: B.head, part: P.METAL, c: '#8a94b8', c2: '#e6ecff' });
    const s = new THREE.Shape(); s.absarc(0, 0, 0.032, 0.9, TAU - 0.9, false); s.absarc(0.018, 0, 0.026, TAU - 1.27, 1.27, true);
    b.add(place(weld(new THREE.ExtrudeGeometry(s, { depth: 0.012, bevelEnabled: false, curveSegments: 9 })), 0, 0.39, 0.278, -0.5), { bone: B.head, part: P.GLOW, c: '#ffcf4a', line: false });
    for (const a of [0.5, -0.1]) b.add(place(warp(new THREE.BoxGeometry(0.06, 0.3, 0.014, 2, 8, 1).translate(0, -0.15, 0), (v) => { v.z += Math.sin(v.y * 16) * 0.02; v.x *= 1 - v.y; }), 0.02, 0.34, -0.29, 0.75, 0, 0.6 + a), { bone: B.head, c: '#a81838', c2: '#ff4a66' });
    b.add(place(rbox(0.09, 0.07, 0.05), 0.02, 0.345, -0.29), { bone: B.head, c: '#ff4a66' });
    b.add(place(torus(0.15, 0.042, 8, 22), 0, 0.3, 0.015, Math.PI / 2 + 0.12), { bone: B.body, c: '#1c1930', c2: '#3a3568' });
    beltAt(b, 0.035, '#c81f45');
    const sword = (g) => place(g, 0, 0, 0, 0, 0, -0.75).translate(0.03, 0.17, -0.215);
    b.add(sword(tube([[0, -0.3, 0], [0.012, 0, 0], [0, 0.2, 0]], 0.022, 10, 8)), { bone: B.body, part: P.METAL, c: '#15132a', c2: '#3a3568' });
    b.add(sword(new THREE.CylinderGeometry(0.052, 0.052, 0.014, 14).translate(0, 0.21, 0)), { bone: B.body, part: P.METAL, c: '#ffcf3a' });
    b.add(sword(new THREE.CylinderGeometry(0.021, 0.021, 0.15, 10).translate(0, 0.29, 0)), { bone: B.body, c: '#ffffff', c2: '#ff4a66' });
  },
  korsan(b) {               // captain: cocked hat with skull, coat, sash, cutlass
    b.add(warp(lathe([[0.215, 0], [0.225, 0.07], [0.19, 0.15], [0.08, 0.175], [0, 0.175]], 26), (v) => { v.y += 0.4; }), { bone: B.head, c: '#1c2038', c2: '#39406a' });
    const brim = lathe([[0.19, 0.0], [0.33, 0.0], [0.36, 0.0], [0.33, 0.022], [0.19, 0.022]], 36);
    b.add(warp(brim, (v) => { const a = Math.atan2(v.x, v.z), r = Math.hypot(v.x, v.z), k = clamp((r - 0.19) / 0.17, 0, 1), up = 0.5 + 0.5 * Math.cos(a * 3 + Math.PI * 0); v.multiplyScalar(1); const q = 0.19 + (r - 0.19) * (1 - 0.72 * up); v.x *= q / r; v.z *= q / r; v.y += 0.405 + k * (0.03 + 0.17 * up); }), { bone: B.head, c: '#1c2038', c2: '#4a527f' });
    b.add(place(ball(0.044, 0.04, 0.022, 12, 8), 0, 0.535, 0.262, -0.1), { bone: B.head, c: '#ffffff', line: false });
    b.add(place(rbox(0.045, 0.03, 0.03), 0, 0.498, 0.26, -0.1), { bone: B.head, c: '#ffffff', line: false });
    for (const s of [1, -1]) { b.add(place(ball(0.012, 0.014, 0.01, 8, 5), s * 0.018, 0.533, 0.282), { bone: B.head, c: '#1c2038', line: false }); b.add(place(rbox(0.13, 0.018, 0.016, 0.5, 8), 0, 0.5, 0.252, 0, 0, s * 0.5), { bone: B.head, c: '#ffffff', line: false }); }
    b.add(place(torus(0.034, 0.009, 6, 14), 0.045, -0.035, 0.03, 0, 0.5), { bone: B.earR, part: P.METAL, c: '#ffcf3a' });
    // open coat, gold buttons
    b.add(warp(new THREE.CylinderGeometry(0.16, 0.25, 0.3, 26, 6, true, 0.42, TAU - 0.84), (v) => { v.y += 0.13; v.z = v.z * 0.92; if (v.y < 0) { v.x *= 1.05; } }), { bone: B.body, c: '#1c2854', c2: '#34509c' });
    for (const s of [1, -1]) { b.add(tube([[s * 0.07, 0.28, 0.14], [s * 0.095, 0.13, 0.205], [s * 0.1, -0.02, 0.212]], 0.014, 8, 6), { bone: B.body, part: P.METAL, c: '#e8a41a', c2: '#ffe27a' }); b.add(place(rbox(0.09, 0.03, 0.09), s * 0.0, -0.005, 0), { bone: B[s > 0 ? 'armR' : 'armL'], part: P.METAL, c: '#ffcf3a' }); b.add(place(torus(0.052, 0.016, 6, 14), 0, -0.135, 0, Math.PI / 2), { bone: B[s > 0 ? 'armR' : 'armL'], part: P.METAL, c: '#ffcf3a' }); }
    beltAt(b, 0.02, '#c81f2b', 0.215); buckle(b, 0.02, 0.21);
    addScarf(b, 0.12);
    b.add(tube([[-0.23, 0.05, 0.05], [-0.28, -0.03, -0.05], [-0.3, -0.03, -0.2]], (t) => 0.024 * (1.05 - t), 10, 6), { bone: B.body, part: P.METAL, c: '#9aa6bd', c2: '#eef3ff' });
    b.add(place(ball(0.045, 0.04, 0.03, 10, 7), -0.225, 0.065, 0.065), { bone: B.body, part: P.METAL, c: '#ffcf3a' });
  },
  seftali(b) {              // spring fairy: flower crown, layered tutu, bow on the tail
    const m = new THREE.Matrix4(), cols = ['#ffffff', '#ff6fa8', '#ffd166', '#ff9ecb', '#c6a4ff'];
    b.add(place(torus(1, 0.06, 5, 30).scale(0.262, 0.245, 0.26), 0, 0.392, 0.0, Math.PI / 2 - 0.12), { bone: B.head, c: '#4f9b34' });
    for (let i = 0; i < 11; i++) { const a = i / 11 * TAU; m.makeTranslation(0, 0.4 + 0.03 * Math.cos(a), 0.262).premultiply(M.makeRotationY(a)); m.multiply(new THREE.Matrix4().makeRotationX(-0.5)); flower(b, B.head, i % 2 ? 0.05 : 0.066, m.clone(), cols[i % 5], i % 5 === 2 ? '#ff8a3a' : '#ffc928'); }
    for (const [y, r, c, c2] of [[0.02, 0.33, '#ff8fc4', '#ff5fa6'], [0.045, 0.285, '#ffd9ec', '#ff9ecb']])
      b.add(warp(new THREE.RingGeometry(0.16, r, 48, 4).rotateX(-Math.PI / 2), (v) => { const a = Math.atan2(v.x, v.z), k = (Math.hypot(v.x, v.z) - 0.16) / (r - 0.16); v.y = y + 0.05 * k * (1 - k) - 0.045 * k * k + Math.sin(a * 13) * 0.022 * k; }), { bone: B.body, c, c2, line: false });
    for (const [y, r, c] of [[0.01, 0.325, '#e84f94'], [0.035, 0.28, '#ff8fc4']])     // undersides
      b.add(warp(new THREE.RingGeometry(0.16, r, 48, 3).rotateX(Math.PI / 2), (v) => { const a = Math.atan2(v.x, v.z), k = (Math.hypot(v.x, v.z) - 0.16) / (r - 0.16); v.y = y + 0.05 * k * (1 - k) - 0.045 * k * k + Math.sin(a * 13) * 0.022 * k; }), { bone: B.body, c, line: false });
    const bow = (bone, g) => { for (const s of [1, -1]) { b.add(g(place(warp(ball(0.075, 0.05, 0.025, 12, 8), (v) => { v.y *= 0.45 + Math.abs(v.x + 0.075) * 5; }), 0.075, 0, 0).scale(s, 1, 1)), { bone, c: '#ff4f9a', c2: '#ff9ecb' }); } b.add(g(ball(0.028, 0.03, 0.03, 10, 7)), { bone, c: '#ff4f9a' }); };
    // mirrored half needs its winding flipped back
    bow(B.body, (g) => fixWinding(g).translate(0, 0.27, 0.19)); bow(B.tail4, (g) => fixWinding(g).translate(0, 4 * TAIL_L, 0.265));
  },
  ari(b) {                  // honey-bee suit: hood band, antennae, wings
    b.add(place(torus(1, 0.1, 7, 32).scale(0.292, 0.272, 0.3), 0, 0.355, -0.005, Math.PI / 2 - 0.05), { bone: B.head, c: '#33210f' });
    for (const s of [1, -1]) {
      b.add(tube([[s * 0.07, 0.42, 0.06], [s * 0.1, 0.56, 0.08], [s * 0.17, 0.64, 0.13]], 0.012, 10, 6), { bone: B.head, c: '#33210f' });
      b.add(place(ball(0.038, 0.038, 0.038, 12, 8), s * 0.175, 0.65, 0.135), { bone: B.head, part: P.METAL, c: '#ff9f1a', c2: '#ffd94a' });
      for (const [l, w, a, y] of [[0.36, 0.105, 1.0, 0.24], [0.25, 0.08, 1.75, 0.18]]) {
        b.add(place(ball(w, l / 2, 0.012, 16, 8).translate(0, l / 2, 0), s * 0.04, y, -0.17, -0.25, 0, -s * a), { bone: B.body, part: P.METAL, c: '#bfeaff', c2: '#ffffff' });
        b.add(place(tube([[0, 0.02, 0.012], [w * 0.4, l * 0.5, 0.016], [0, l * 0.85, 0.012]], 0.006, 8, 4), s * 0.04, y, -0.165, -0.25, 0, -s * a), { bone: B.body, c: '#6fb8e0', line: false });
      }
    }
    for (let i = 0; i < 12; i++) b.add(lock(0.1, 0.04, 0.2).rotateX(Math.PI - 0.9).translate(0, 0.32, 0.13).rotateY(i / 12 * TAU), { bone: B.body, c: '#ffffff', c2: '#fff0b8' });
    b.add(place(rbox(0.09, 0.1, 0.07), 0.22, 0.03, 0.09, 0, 0.6), { bone: B.body, c: '#e8901a', c2: '#ffc23a' });      // honey pot
    b.add(place(torus(0.038, 0.014, 6, 14), 0.22, 0.085, 0.09, Math.PI / 2), { bone: B.body, c: '#fff4d0' });
  },
  yildiz(b) {               // star wizard: bent hat, cape, wand
    b.add(warp(lathe([[0.215, 0], [0.19, 0.1], [0.125, 0.26], [0.065, 0.4], [0.0, 0.5]], 24, 20), (v) => { const t = v.y / 0.5; v.x += t * t * 0.17; v.z -= t * t * 0.08; v.y = v.y * (1 - 0.18 * t * t) + 0.4 + 0.012 * Math.sin(v.y * 60); }), { bone: B.head, c: '#3a2a9c', c2: '#8a5cff' });
    b.add(warp(lathe([[0.18, 0.0], [0.34, -0.012], [0.37, 0.0], [0.34, 0.018], [0.18, 0.03]], 34), (v) => { const a = Math.atan2(v.x, v.z); v.y += 0.4 + 0.03 * Math.cos(a * 2); }), { bone: B.head, c: '#2c1f80', c2: '#5a40d0' });
    b.add(place(torus(0.21, 0.022, 7, 28), 0, 0.432, 0, Math.PI / 2), { bone: B.head, part: P.METAL, c: '#ffcf3a' });
    b.add(place(star(0.06, 0.025), 0, 0.5, 0.2, -0.3), { bone: B.head, part: P.GLOW, c: '#ffd84a', line: false });
    b.add(place(star(0.034, 0.02), 0.1, 0.62, 0.118, -0.3, 0.4, 0.3), { bone: B.head, part: P.GLOW, c: '#7df9ff', line: false });
    b.add(place(star(0.03, 0.02), -0.09, 0.59, 0.12, -0.3, -0.5, 0.1), { bone: B.head, part: P.GLOW, c: '#ff8fe0', line: false });
    b.add(place(star(0.05, 0.03), 0.18, 0.81, -0.08, 0, 0, 0.2), { bone: B.head, part: P.GLOW, c: '#ffd84a' });
    b.add(place(torus(0.15, 0.04, 8, 24), 0, 0.3, 0.015, Math.PI / 2 + 0.12), { bone: B.body, c: '#ff6fd8', c2: '#ffb0ec' });
    b.add(place(ball(0.036, 0.042, 0.025, 12, 8), 0, 0.27, 0.175), { bone: B.body, part: P.GLOW, c: '#49d8ff' });
    b.add(warp(new THREE.CylinderGeometry(0.15, 0.3, 0.36, 26, 6, true, 1.35, TAU - 2.7), (v) => { v.y += 0.12; v.z *= 1; const t = clamp((0.3 - v.y) / 0.36, 0, 1); const a = Math.atan2(v.x, v.z), r = Math.hypot(v.x, v.z) + Math.cos(a * 9) * 0.02 * t; v.x = Math.sin(a) * r; v.z = Math.cos(a) * r; }), { bone: B.body, c: '#7a4cf0', c2: '#3a2a9c' });
    b.add(place(new THREE.CylinderGeometry(0.01, 0.014, 0.26, 8), 0, -0.2, 0.1, Math.PI / 2 - 0.2), { bone: B.armR, c: '#7a4524' });
    b.add(place(star(0.075, 0.035), 0, -0.225, 0.25, 0, 0, 0.2), { bone: B.armR, part: P.GLOW, c: '#ffd84a' });
  },
  viking(b) {               // horned helmet, braids, fur collar, round shield
    b.add(warp(new THREE.SphereGeometry(1, 28, 10, 0, TAU, 0, Math.PI / 2).scale(0.262, 0.2, 0.245), (v) => { v.y += 0.385; }), { bone: B.head, part: P.METAL, c: '#6f7f98', c2: '#dbe6f5' });
    b.add(place(torus(1, 0.095, 7, 30).scale(0.262, 0.246, 0.3), 0, 0.388, 0, Math.PI / 2 - 0.08), { bone: B.head, part: P.METAL, c: '#c98a1a', c2: '#ffd95a' });
    b.add(place(torus(0.21, 0.02, 6, 16, Math.PI), 0, 0.39, 0, 0, Math.PI / 2), { bone: B.head, part: P.METAL, c: '#ffd95a' });
    for (let i = 0; i < 12; i++) { const a = (i + 0.5) / 12 * TAU; b.add(place(ball(0.013, 0.013, 0.013, 7, 5), Math.sin(a) * 0.288, 0.39 + 0.022 * Math.cos(a), Math.cos(a) * 0.27), { bone: B.head, part: P.METAL, c: '#fff0b0', line: false }); }
    for (const s of [1, -1]) {
      b.add(tube([[s * 0.2, 0.48, 0.0], [s * 0.33, 0.52, 0.01], [s * 0.39, 0.64, 0.03], [s * 0.35, 0.77, 0.05]], (t) => 0.056 * (1 - t) ** 0.8 + 0.002, 14, 10), { bone: B.head, c: '#e6cf9f', c2: '#fffbea' });
      b.add(place(torus(0.056, 0.016, 6, 14), s * 0.225, 0.488, 0.0, 0, s * 1.3), { bone: B.head, part: P.METAL, c: '#ffd95a' });
      for (let i = 0; i < 4; i++) b.add(place(ball(0.042 - i * 0.004, 0.034, 0.036 - i * 0.004, 9, 6), s * (0.285 + 0.004 * i), 0.035 - i * 0.05, 0.1), { bone: B.head, c: '#ffb648', c2: '#ffe08a' });
      b.add(place(rbox(0.045, 0.022, 0.045, 0.6, 8), s * 0.297, -0.142, 0.1), { bone: B.head, c: '#d8232f' });
      b.add(place(lock(0.06, 0.02, 0, 6), s * 0.297, -0.15, 0.1, Math.PI), { bone: B.head, c: '#ffb648' });
    }
    for (let k = 0; k < 2; k++) for (let i = 0; i < 13; i++) b.add(lock(0.12, 0.045, 0.2).rotateX(Math.PI - 1.1 + k * 0.3).translate(0, 0.325 - k * 0.03, 0.12).rotateY((i + k * 0.5) / 13 * TAU), { bone: B.body, c: k ? '#fff4e0' : '#c9a878', c2: k ? '#b08a5a' : '#6b4a2e', line: k > 0 });
    beltAt(b, 0.03, '#4a2c18', 0.215); buckle(b, 0.03, 0.21);
    const sh = (g) => g.rotateX(-Math.PI / 2 - 0.1).translate(0.02, 0.13, -0.235);
    b.add(sh(lathe([[0, 0.035], [0.1, 0.03], [0.2, 0.005], [0.2, -0.015], [0, -0.01]], 28)), { bone: B.body, c: '#b82a2a', c2: '#e04a3a' });
    b.add(sh(torus(0.2, 0.016, 6, 28).rotateX(Math.PI / 2)), { bone: B.body, part: P.METAL, c: '#c98a1a', c2: '#ffd95a' });
    b.add(sh(ball(0.055, 0.045, 0.055, 14, 8).translate(0, 0.03, 0)), { bone: B.body, part: P.METAL, c: '#8a94a8', c2: '#eef3ff' });
  },
  astronot(b) {             // space suit: neck ring, chest panel, jet pack (the glass bowl is a separate mesh)
    b.add(place(torus(0.205, 0.036, 10, 30), 0, 0.315, 0.01, Math.PI / 2 + 0.05), { bone: B.body, part: P.METAL, c: '#8896b4', c2: '#e6eefb' });
    b.add(place(torus(0.2, 0.014, 6, 30), 0, 0.352, 0.01, Math.PI / 2 + 0.05), { bone: B.body, part: P.METAL, c: '#ff7a1f' });
    b.add(place(rbox(0.15, 0.1, 0.045), 0, 0.15, 0.178, -0.12), { bone: B.body, c: '#c3cede', c2: '#ffffff' });
    [['#ff4a4a', -0.045, 0.165], ['#ffd84a', 0, 0.165], ['#4aff9a', 0.045, 0.165]].forEach(([c, x, y]) => b.add(place(ball(0.014, 0.014, 0.01, 9, 6), x, y, 0.203), { bone: B.body, part: P.GLOW, c, line: false }));
    b.add(place(rbox(0.1, 0.024, 0.012, 0.4, 8), 0, 0.128, 0.203, -0.12), { bone: B.body, part: P.GLOW, c: '#2fa8e8', line: false });
    b.add(place(rbox(0.25, 0.25, 0.12), 0, 0.17, -0.205), { bone: B.body, c: '#aebbd2', c2: '#ffffff' });
    for (const s of [1, -1]) {
      b.add(place(new THREE.CapsuleGeometry(0.052, 0.15, 6, 14), s * 0.085, 0.16, -0.275), { bone: B.body, part: P.METAL, c: '#ff5a1a', c2: '#ffa04a' });
      b.add(place(new THREE.CylinderGeometry(0.03, 0.046, 0.05, 14), s * 0.085, 0.025, -0.275), { bone: B.body, part: P.METAL, c: '#4a5670', c2: '#8896b4' });
      b.add(place(torus(0.055, 0.018, 7, 16), 0, -0.135, 0, Math.PI / 2), { bone: B[s > 0 ? 'armR' : 'armL'], part: P.METAL, c: '#8896b4', c2: '#e6eefb' });
      b.add(tube([[s * 0.08, 0.13, 0.19], [s * 0.19, 0.08, 0.16], [s * 0.21, 0.1, 0.0], [s * 0.13, 0.12, -0.18]], 0.013, 14, 6), { bone: B.body, c: '#ff7a1f' });
      b.add(place(ball(0.045, 0.045, 0.03, 12, 8), s * 0.058, -0.03, 0), { bone: B[s > 0 ? 'armR' : 'armL'], c: s > 0 ? '#d8232f' : '#2f73c4' });
      b.add(place(new THREE.CylinderGeometry(0.05, 0.05, 0.035, 16), s * 0.385, 0.2, 0.0, 0, 0, Math.PI / 2), { bone: B.head, part: P.METAL, c: '#ff7a1f', c2: '#ffb06a' });
    }
    b.add(tube([[0.39, 0.22, 0], [0.4, 0.42, -0.02], [0.4, 0.5, -0.02]], 0.008, 8, 5), { bone: B.head, part: P.METAL, c: '#c3cede' });
    b.add(place(ball(0.026, 0.026, 0.026, 10, 7), 0.4, 0.515, -0.02), { bone: B.head, part: P.GLOW, c: '#ff4a4a' });
  },
};
function fixWinding(g) {       // after a mirroring scale
  if (weld(g) && g.index) { const p = g.attributes.position, n = g.attributes.normal, i = g.index.array; let s = 0; for (let k = 0; k < p.count; k++) s += (p.getX(k) - 0.075 * Math.sign(p.getX(k))) * n.getX(k) + p.getY(k) * n.getY(k) + p.getZ(k) * n.getZ(k); if (s < 0) { i.reverse(); weld(g); } }
  return g;
}

// ---------- props ----------
const FLUFF = new THREE.Vector3(-0.14, 0.86, -0.02);
function pappusTexture() {     // one parachute seen from above
  const c = document.createElement('canvas'); c.width = c.height = 64; const x = c.getContext('2d'); x.translate(32, 32);
  const g = x.createRadialGradient(0, 0, 2, 0, 0, 31); g.addColorStop(0, 'rgba(255,255,255,.55)'); g.addColorStop(0.6, 'rgba(255,255,255,.16)'); g.addColorStop(1, 'rgba(255,255,255,0)');
  x.fillStyle = g; x.beginPath(); x.arc(0, 0, 31, 0, TAU); x.fill(); x.strokeStyle = '#fff'; x.lineCap = 'round'; x.lineWidth = 2.2;
  for (let i = 0; i < 14; i++) { const a = i / 14 * TAU, r = i % 2 ? 29 : 24; x.beginPath(); x.moveTo(0, 0); x.lineTo(Math.cos(a) * r, Math.sin(a) * r); x.stroke(); }
  return new THREE.CanvasTexture(c);
}

// ---------- the public object ----------
export function createSquirrel() {
  const group = new THREE.Group(), spin = new THREE.Group(), pivot = new THREE.Group();   // spin: around the belly; pivot: yaw + squash
  group.name = 'findik';
  group.scale.setScalar(1.25);      // drawn a bit larger than the hitbox: about 80 px tall on a phone
  group.add(spin); spin.add(pivot);

  const col = () => ({ value: new THREE.Color() }), v4 = () => ({ value: new THREE.Vector4() });
  const uni = {
    cFur: col(), cDark: col(), cBelly: col(), cTip: col(), cScarf: col(), cScarf2: col(), cLine: col(), cIris: col(),
    kTop: v4(), kTop2: v4(), kSleeve: v4(), kGlove: v4(), kPants: v4(), kBoot: v4(), kTail: v4(),
    uEye: { value: new THREE.Vector4(0, 1.2, 0, -1.4) }, uLook: { value: new THREE.Vector4(0, 0, 1, 1) },
    uPat: { value: 0 }, uTime: { value: 0 }, uFever: { value: 0 }, uFlash: { value: 0 }, uGlow: { value: 0 }, tFur: { value: furTexture() },
  };
  const { bones, inv } = buildBones(), skeleton = new THREE.Skeleton(bones, inv), identity = new THREE.Matrix4();
  const skinMat = heroMaterial(uni, false), furMat = heroMaterial(uni, true), line = lineMaterial(0.0135);
  pivot.add(bones[0]);
  function dress(builder) {          // Builder -> meshes on the shared skeleton
    const g = builder.build(), set = new THREE.Group();
    const put = (geo, mat, shadow, order) => { const m = new THREE.SkinnedMesh(geo, mat); m.bind(skeleton, identity); m.frustumCulled = false; m.castShadow = shadow; m.renderOrder = order; set.add(m); };
    put(g.main, skinMat, true, 0); put(g.line, line, false, 0);
    if (g.shell) put(g.shell, furMat, false, 1);
    pivot.add(set);
    return set;
  }
  const outfits = {};
  let body = null, outfit = null, glassOn = false, earScale = 1;
  body = dress(buildBody());
  Q = 0.8;

  const bone = (n) => bones[B[n]];
  const J = { body: bone('body'), head: bone('head'), smile: bone('smile'), open: bone('open'), cloth: ['a0', 'a1', 'a2', 'b0', 'b1', 'b2'].map(bone) };
  const SIDES = [1, -1].map((s) => { const k = s > 0 ? 'R' : 'L'; return { s, arm: bone('arm' + k), leg: bone('leg' + k), ear: bone('ear' + k), brow: bone('brow' + k), by: bone('brow' + k).position.y }; });
  const tail = Array.from({ length: TAIL_N }, (_, i) => ({ b: bone('tail' + i), a: TAIL_REST[i], v: 0, s: 0, sv: 0 }));
  tail[0].b.rotation.order = 'YXZ';

  // ---- props: unskinned, hidden unless needed ----
  const effects = [];
  const fxMesh = (geo, mat, parent, order = 5) => { const m = new THREE.Mesh(geo, mat); m.visible = false; m.renderOrder = order; m.frustumCulled = false; parent.add(m); if (mat.uniforms) effects.push(mat.uniforms.uTime); return m; };
  const toy = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.55 });
  const toyMesh = (list, parent) => {      // list of [geometry, colour, topColour]
    const b = new Builder(); for (const [g, c, c2] of list) b.add(g, { c, c2: c2 || c }); const g = b.build().main;
    for (const k of ['skinIndex', 'skinWeight', 'uv', 'aux']) g.deleteAttribute(k);
    const m = new THREE.Mesh(g, toy); m.visible = false; m.castShadow = true; m.frustumCulled = false; parent.add(m); return m;
  };

  // dandelion clock: stem with a leaf, seeds, layered parachutes that peel off
  const dandelion = toyMesh([
    [tube([[0.01, -0.12, 0], [0.09, 0.4, 0], [FLUFF.x, FLUFF.y, FLUFF.z]], (t) => 0.022 - 0.006 * t, 16, 8), '#4f8f2c', '#9fdc5a'],
    [place(leafGeo(0.2, 0.05), 0.075, 0.28, 0, 0.3, 0.4, -1.1), '#5fae3e', '#a6e05a'],
    [ball(0.07, 0.055, 0.07, 16, 10).translate(FLUFF.x, FLUFF.y, FLUFF.z), '#7a4a1e', '#d99a4a'],
    ...Array.from({ length: 8 }, (_, i) => [place(lock(0.09, 0.022, -0.3, 5), 0, 0, 0, 2.3).translate(0, -0.03, 0.03).rotateY(i / 8 * TAU).translate(FLUFF.x, FLUFF.y, FLUFF.z), '#9fdc5a', '#5fae3e']),
  ], pivot);
  const pap = [], fwd0 = new THREE.Vector3(0, 0, 1), q = new THREE.Quaternion(), rayPts = [];
  for (let i = 0; i < 84; i++) {
    const y = 1 - (i + 0.5) / 84 * 1.85, r = Math.sqrt(1 - y * y), a = i * 2.39996; V.set(Math.cos(a) * r, y, Math.sin(a) * r); q.setFromUnitVectors(fwd0, V);
    pap.push(new THREE.PlaneGeometry(0.17, 0.17).applyQuaternion(q).translate(V.x * 0.335 + FLUFF.x, V.y * 0.335 + FLUFF.y, V.z * 0.335 + FLUFF.z)); rayPts.push(V.x, V.y, V.z);
  }
  const pg = new THREE.BufferGeometry(), pa = { position: [], normal: [], uv: [], dir: [], id: [] }, pi = [];
  pap.forEach((g, i) => { const o = pa.position.length / 3; for (const k of ['position', 'normal', 'uv']) pa[k].push(...g.attributes[k].array); for (let j = 0; j < 4; j++) { pa.dir.push(rayPts[i * 3], rayPts[i * 3 + 1], rayPts[i * 3 + 2]); pa.id.push(i); } pi.push(...g.index.array.map((k) => k + o)); });
  for (const [k, n] of [['position', 3], ['normal', 3], ['uv', 2], ['dir', 3], ['id', 1]]) pg.setAttribute(k, new THREE.Float32BufferAttribute(pa[k], n));
  pg.setIndex(pi);
  const puffMat = fxMaterial('vec4 t = texture2D(tMap, vUv); o = vec4(mix(vec3(.72,.82,1.), vec3(1.25,1.22,1.15), .5 + .5 * normalize(vD).y), t.a * vFade * uA);', { side: THREE.DoubleSide }, 'attribute vec3 dir; attribute float id; varying vec3 vD; varying float vFade;',
    'vD = dir; vFade = 1.; if (mod(id, 7.) < 1.) { float k = fract(uTime * .55 + id * .37); p += dir * k * .12 + vec3(sin(id + uTime * 2.) * .12 * k, -k * 1.5, 0.); vFade = 1. - k; }');
  puffMat.uniforms.tMap = { value: pappusTexture() };
  puffMat.fragmentShader = 'uniform sampler2D tMap; varying vec3 vD; varying float vFade;\n' + puffMat.fragmentShader;
  fxMesh(pg, puffMat, dandelion, 3).visible = true;

  // rescue: a leaf balloon on strings
  const balloon = toyMesh([
    [warp(ball(0.36, 0.42, 0.3, 26, 18), (v) => { const t = v.y / 0.42; v.x *= 1 - 0.38 * Math.max(0, t) ** 2 - 0.12 * Math.max(0, -t); v.z -= 0.03 * Math.exp(-((v.x / 0.03) ** 2)) * Math.sign(v.z); v.y += 1.62; }), '#4fae34', '#c4f06a'],
    ...[-0.6, 0, 0.6].map((a) => [tube([[0, 1.32 + Math.abs(a) * 0.1, 0.27], [Math.sin(a) * 0.16, 1.62, 0.31], [Math.sin(a) * 0.27, 1.8, 0.23]], 0.009, 8, 5), '#eaffb0']),
    [tube([[0, 1.98, 0], [0.03, 2.08, 0], [0.1, 2.12, 0]], 0.02, 8, 6), '#7a5a2a'],
    [tube([[0, 1.2, 0], [0.16, 0.9, 0.04], [0.31, 0.56, 0.05]], 0.008, 8, 5), '#fff4d8'], [tube([[0, 1.2, 0], [-0.16, 0.9, 0.04], [-0.31, 0.56, 0.05]], 0.008, 8, 5), '#fff4d8'],
    [ball(0.045, 0.035, 0.045, 10, 7).translate(0, 1.2, 0), '#ff5f7a', '#ff9aa8'],
  ], pivot);

  // acorn shield: glass nut with a leaf-vein shimmer, scaly cap
  const profile = [[0, -0.17], [0.035, -0.13], [0.16, -0.075], [0.36, 0.03], [0.53, 0.2], [0.625, 0.42], [0.64, 0.65], [0.6, 0.86], [0.545, 1.0]];
  const glassMat = fxMaterial(`float a = atan(vP.x, vP.z);
      vec2 g = vec2(a * 3.8197, vP.y * 6.); g.x += .5 * mod(floor(g.y), 2.); vec2 c = fract(g) - .5; float hex = smoothstep(.36, .5, max(abs(c.x), abs(c.y)));
      float sweep = smoothstep(.25, 0., abs(fract(vP.y * .4 - uTime * .4) - .5));
      float shine = smoothstep(.90, .97, dot(n, normalize(vec3(-.45,.5,.74)))) + .6 * smoothstep(.972, .99, dot(n, normalize(vec3(.5,-.25,.83))));
      vec3 col = mix(vec3(1.,.55,.08), vec3(1.4,1.15,.55), fr);
      o = vec4(mix(col, vec3(1.5), min(1., shine)), min(1., (.09 + fr * 1.05 + hex * (.07 + .35 * sweep) + shine * .75) * uA));`);
  const shell = fxMesh(lathe(profile, 32, 26), glassMat, group);
  const cap = toyMesh([
    [warp(lathe([[0.5, 1.03], [0.63, 1.0], [0.67, 1.05], [0.62, 1.17], [0.45, 1.3], [0.2, 1.37], [0.0, 1.38]], 40, 20), (v) => { const a = Math.atan2(v.x, v.z), k = 1 + 0.03 * Math.abs(Math.sin(a * 10 + v.y * 26)) * Math.abs(Math.sin(a * 10 - v.y * 26)); v.x *= k; v.z *= k; }), '#6b3a18', '#c98a4a'],
    [tube([[0, 1.36, 0], [0.02, 1.46, 0], [0.07, 1.53, 0]], (t) => 0.045 - 0.012 * t, 8, 9), '#7a4a22', '#b98a55'],
    [place(leafGeo(0.26, 0.07), 0.04, 1.44, 0.02, 0.5, 0.3, -0.9), '#5fae3e', '#b5ec6a'],
  ], shell); cap.visible = true; cap.castShadow = false;

  // magnet: a horseshoe circling him, field lines running inward
  const magnet = toyMesh([
    [weld(torus(0.1, 0.038, 10, 20, Math.PI)), '#e0203f', '#ff5a6e'],
    ...[1, -1].flatMap((s) => [[new THREE.CylinderGeometry(0.038, 0.038, 0.07, 12).translate(s * 0.1, -0.035, 0), '#e0203f'], [new THREE.CylinderGeometry(0.039, 0.039, 0.045, 12).translate(s * 0.1, -0.09, 0), '#dfe6f2', '#ffffff']]),
  ], group);
  const field = fxMesh(new THREE.RingGeometry(0.18, 1, 48, 1).rotateX(-Math.PI / 2), fxMaterial(`float r = length(vP.xz), a = atan(vP.x, vP.z);
      float arm = smoothstep(.55, 1., sin(a * 6. + r * 7. + uTime * 7.)), ring = smoothstep(.12, 0., abs(fract(r * 2. + uTime * 1.3) - .5));
      o = vec4(mix(vec3(1.4,.25,.45), vec3(.55,1.,1.5), step(.5, fract(a * .4775 + r * .55 + uTime * .55))), (arm * .75 + ring * .35) * smoothstep(.18, .45, r) * smoothstep(1., .75, r) * uA);`, { side: THREE.DoubleSide, blending: THREE.NormalBlending }), group, 4);

  // fever flames and slam streaks: soft shells of moving noise
  const aura = fxMesh(lathe([[0.12, -0.08], [0.5, 0.08], [0.62, 0.45], [0.55, 0.9], [0.32, 1.35], [0.02, 1.75]], 28, 18), fxMaterial(`float a = atan(vP.x, vP.z), f = ns(vec2(a * 3.8197 + 40., vP.y * 3.2 - uTime * 4.2)) * .65 + ns(vec2(a * 7.6394 + 90., vP.y * 6. - uTime * 6.5)) * .35;
      float k = smoothstep(.3 + vP.y * .22, .75 + vP.y * .16, f + .12 - vP.y * .1) * (1. - pow(abs(dot(n, v)), 1.5) * .45);
      o = vec4(mix(vec3(1.7,.35,.02), vec3(2.,1.2,.2), f), min(1., k * 1.2) * uA);`, { side: THREE.BackSide }, '', 'p.xz *= 1. + sin(uTime * 11. + p.y * 6.) * .05;'), group, -1);
  const streak = fxMesh(lathe([[0.42, 0.1], [0.5, 0.45], [0.42, 1.1], [0.2, 1.9], [0.02, 2.5]], 28, 14), fxMaterial(`float a = atan(vP.x, vP.z), f = ns(vec2(a * 6.3662 + 40., vP.y * .8 - uTime * 9.));
      o = vec4(mix(vec3(1.6,.75,.2), vec3(1.7,1.6,1.3), f), smoothstep(.42, .8, f) * smoothstep(2.4, .6, vP.y) * smoothstep(.1, .5, vP.y) * uA);`, { side: THREE.DoubleSide }), group, 4);

  const bowl = fxMesh(new THREE.SphereGeometry(0.405, 28, 20, 0, TAU, 0, 2.45), fxMaterial('float s = smoothstep(.86, .93, dot(n, normalize(vec3(-.5,.55,.67)))) + smoothstep(.975, .99, dot(n, normalize(vec3(.55,-.1,.83)))) * .6; o = vec4(mix(vec3(.55,.85,1.15), vec3(1.4), max(fr * .6, s)), min(1., .06 + fr * .85 + s * .75));'), J.head, 2);
  bowl.position.set(0, 0.23, 0.01);

  const dizzy = toyMesh(Array.from({ length: 5 }, (_, i) => [star(0.085, 0.05).translate(0, 0, 0.4).rotateY(i / 5 * TAU), i % 2 ? '#ffffff' : '#ffc21f', i % 2 ? '#bfe6ff' : '#fff08a']), J.head);
  dizzy.position.set(0, 0.6, 0);

  Q = 1;

  // ---- animation state: numbers only, nothing is allocated per frame ----
  let face, side, squash, squashV, up, down, fear, fly, dead, deadT, idle, stillT, blinkT, shieldA, magA, happyT, calmT, first, waveA;
  let slam, wasSlam, climb, climbT, wind, windT, airT, airKind, prevJumps, prevVy, prevHp, prevMode, ouchT, rescueT, feverA, tailYaw, hide, cheerT, focus, rescueA, lookX, whirl;
  function reset() {
    face = 0; side = 1; squash = squashV = up = down = fear = fly = deadT = idle = stillT = shieldA = magA = happyT = calmT = waveA = 0; dead = false; first = true; blinkT = 1.5;
    slam = climb = climbT = wind = windT = airT = airKind = ouchT = rescueT = feverA = tailYaw = cheerT = focus = rescueA = lookX = whirl = 0; hide = 1; wasSlam = false; prevJumps = prevHp = undefined; prevVy = 0; prevMode = 'air';
    for (let i = 0; i < TAIL_N; i++) { const t = tail[i]; t.a = TAIL_REST[i]; t.v = t.s = t.sv = 0; }
    spin.position.set(0, 0, 0); spin.rotation.set(0, 0, 0); spin.scale.setScalar(1); spin.visible = true;
    dizzy.visible = dandelion.visible = shell.visible = magnet.visible = field.visible = aura.visible = streak.visible = balloon.visible = false;
    uni.uFever.value = uni.uFlash.value = 0;
  }

  function onLand(kind) {
    squash = wasSlam ? -0.52 : kind === 'mantar' ? -0.5 : kind === 'recine' ? -0.4 : kind === 'yaprak' || kind === 'bulut' ? -0.24 : -0.32; squashV = 0;
    if (kind === 'mantar' || kind === 'yay' || wasSlam) happyT = 0.8;
    airT = 0;
  }
  function onDeath() { dead = true; deadT = 0; }
  function cheer(seconds = 2) { cheerT = seconds; }

  function setSkin(id) {
    const skin = SKINS.find((s) => s.id === id) || SKINS[0], c = skin.colors, k = skin.cloth || {};
    for (const [u, n] of [['cFur', 'fur'], ['cDark', 'dark'], ['cBelly', 'belly'], ['cTip', 'tip'], ['cScarf', 'scarf'], ['cScarf2', 'scarf2'], ['cLine', 'line'], ['cIris', 'iris']]) uni[u].value.set(c[n]);
    for (const [u, n] of [['kTop', 'top'], ['kTop2', 'top2'], ['kSleeve', 'sleeve'], ['kGlove', 'glove'], ['kPants', 'pants'], ['kBoot', 'boot'], ['kTail', 'tail']]) { C.set(k[n] || '#000000'); uni[u].value.set(C.r, C.g, C.b, k[n] ? 1 : 0); }
    uni.uPat.value = k.pat || 0; uni.uGlow.value = skin.glow || 0; line.color.set(c.line);
    if (outfit) outfit.visible = false;
    if (!outfits[skin.id]) { const b = new Builder(); Q = skin.id === 'viking' || skin.id === 'astronot' ? 0.5 : 0.6; OUTFIT[skin.id](b); Q = 1; outfits[skin.id] = dress(b); }   // built on first use
    outfit = outfits[skin.id]; outfit.visible = true;
    bones[B.hair].scale.setScalar(HATS.includes(skin.id) ? 0.0001 : 1);
    glassOn = bowl.visible = skin.id === 'astronot'; earScale = glassOn ? 0.62 : 1;
  }

  const ease = (t) => t * t * (3 - 2 * t);
  function update(p, time, dt) {
    dt = Math.min(dt, 1 / 30);
    uni.uTime.value = time;
    for (let i = 0; i < effects.length; i++) effects[i].value = time;
    const vy = p.vy || 0, mode = p.mode || 'air', isDead = dead || p.alive === false, flying = p.flyT > 0 && !isDead, fever = p.feverT > 0 && !isDead;
    const turn = clamp(p.facing || 0, -1, 1), snap = first, D = isDead ? 1 : 0;
    first = false;

    // ---- what just happened (read from the state, no extra events needed) ----
    if (prevHp !== undefined && p.hp < prevHp) { if (vy > 15) rescueT = 1.7; else ouchT = 0.65; }
    prevHp = p.hp;
    const kicked = vy - prevVy > 4 && !flying && mode === 'air' && prevMode === 'air' && p.landT > 0.03;
    if (mode === 'air' && prevMode === 'air' && vy > 0 && (p.airJumps < prevJumps || (kicked && fever && !(p.airJumps > prevJumps)))) { airT = 0.46; airKind ^= 1; }
    prevJumps = p.airJumps;
    const inWind = p.inWind ?? p.wind;
    windT = inWind || (inWind === undefined && mode === 'air' && !flying && vy > 10.8 && vy < 11.2 && Math.abs(vy - prevVy) < 0.05 && rescueT <= 0) ? windT + dt : 0;
    prevVy = vy;
    if (mode !== prevMode) { if (mode === 'air' && (prevMode === 'kovuk' || prevMode === 'fici')) { squash = -0.45; squashV = 0; happyT = 0.6; hide = 0.25; } prevMode = mode; }
    airT -= dt; ouchT -= dt; rescueT -= dt; happyT -= dt; cheerT -= dt;
    const slamming = !!p.slam && !isDead;

    // ---- blends ----
    const free = !flying && mode === 'air' ? 1 : 0;
    stillT = Math.abs(vy) < 0.05 && free ? stillT + dt : 0;
    idle = damp(idle, stillT > 0.12 ? 1 : 0, 8, dt);
    slam = damp(slam, slamming ? 1 : 0, slamming ? 26 : 16, dt);
    climb = damp(climb, mode === 'sarmasik' ? 1 : 0, 14, dt);
    rescueA = damp(rescueA, rescueT > 0 && !isDead ? 1 : 0, 12, dt);
    wind = damp(wind, windT > 0.12 && !isDead ? 1 : 0, 9, dt);
    up = damp(up, free * (1 - slam) * clamp(vy / 9, 0, 1) * (1 - rescueA), 14, dt);
    down = damp(down, free * (1 - slam) * clamp(-vy / 9, 0, 1), 12, dt);
    fear = damp(fear, free && !isDead && !slamming && !fever ? clamp((-vy - 14.5) / 3, 0, 1) : 0, 12, dt);
    fly = damp(fly, flying ? 1 : 0, 10, dt);
    feverA = damp(feverA, fever && !(p.feverT < 1.5 && Math.sin(time * 18) < 0) ? 1 : 0, 10, dt);
    focus = damp(focus, slamming || vy > 14.5 ? 1 : 0, 10, dt);
    calmT = Math.abs(turn) < 0.08 ? calmT + dt : 0;
    if (Math.abs(turn) > 0.15) side = Math.sign(turn);
    const hang = Math.max(fly, rescueA), flail = Math.max(fear, D), air = airT > 0 ? ease(1 - airT / 0.46) : 0, twirl = airT > 0 && airKind ? 1 : 0;
    whirl = damp(whirl, twirl, 20, dt);

    // At rest still a three-quarter view (~25 degrees); the head turns back. Climbing shows his back.
    const want = side * Math.max(0.4, Math.min(1, Math.abs(turn)));
    face = snap ? want : damp(face, want, 11, dt);
    const yaw = lerp(face * 1.13, side * 2.35, climb);

    // ---- squash & stretch ----
    squashV += (-squash * 520 - squashV * 21) * dt; squash += squashV * dt;
    const stretch = hang > 0.5 || isDead || climb > 0.5 ? 0.02 : clamp(Math.abs(vy) * 0.0085, 0, 0.17) * (1 - fear * 0.4) * (1 - slam) * (1 - wind * 0.7);
    const sy = clamp(1 + squash + idle * Math.sin(time * 3.2) * 0.022 + stretch - slam * 0.1, 0.34, 1.35), sxz = 1 / Math.sqrt(sy);
    pivot.scale.set(sxz, sy, sxz);

    // ---- whole body ----
    pivot.rotation.set(-0.07 * up + 0.1 * down + fear * 0.1 + wind * 0.32, yaw + fear * Math.sin(time * 17) * 0.12 + twirl * air * TAU * side,
      hang * Math.sin(time * 3.4) * 0.13 + fear * Math.sin(time * 13) * 0.12 + wind * Math.sin(time * 2.7) * 0.16);
    group.rotation.z = isDead ? 0 : -turn * 0.1 * (1 - fear) * (1 - climb);
    // spin: a flip in the air, a quick roll into the slam, the tumble of defeat
    let roll = airT > 0 && !twirl ? air * TAU : 0;
    if (isDead) { deadT += dt; roll = deadT * 8.5; } else if (!dead) deadT = 0;
    const a = roll * side;
    spin.rotation.z = -a; spin.position.set(-Math.sin(a) * 0.45, 0.45 - Math.cos(a) * 0.45, 0);
    // hidden in a tunnel or a barrel
    const inside = mode === 'kovuk' || mode === 'fici';
    hide = inside ? damp(hide, 0, 17, dt) : hide + (1 - hide) * (1 - Math.exp(-15 * dt));
    spin.scale.setScalar(Math.max(0.001, hide));

    J.body.rotation.x = 0.06 * down + 0.32 * slam - 0.12 * wind;
    const glance = calmT > 1.2 ? Math.sin(time * 0.9) * 0.16 : 0;
    J.head.rotation.set(-0.16 * up + 0.13 * down - hang * 0.1 - squash * 0.35 + 0.22 * slam - 0.3 * wind - 0.25 * climb,
      lerp(-yaw * 0.6 + glance, -side * 1.05, climb), (side * (0.07 + 0.05 * idle * Math.sin(time * 1.6)) + hang * Math.sin(time * 3.4 + 1) * 0.08) * (1 - slam) + D * Math.sin(time * 22) * 0.12);

    // ---- limbs. lift: 0 hangs, 3.1 straight up; fwd negative = forward ----
    waveA = damp(waveA, idle > 0.6 && Math.sin(time * 0.7) > 0.25 ? 1 : 0, 7, dt);
    climbT += dt * (mode === 'sarmasik' ? clamp(Math.abs(vy) || 7, 3, 9) * 1.9 : 0);
    const cheerA = cheerT > 0 ? 1 : 0, tuck = airT > 0 ? Math.sin(Math.min(1, air) * Math.PI) : 0;
    for (let i = 0; i < 2; i++) {
      const L = SIDES[i], s = L.s, f = time * 24 + i * 2.2, c = Math.sin(climbT + i * Math.PI);
      let lift = 0.45 + up * 1.95 + down * 1.35 - squash * 0.9, fwd = -0.45 + (up + down) * 0.3;
      lift = lerp(lift, 0.38 + Math.sin(time * 3.2) * 0.04, idle); fwd = lerp(fwd, -0.75, idle);
      if (s === side) { lift = lerp(lift, 2.3 + Math.sin(time * 11) * 0.32, waveA); fwd = lerp(fwd, 0, waveA); }
      lift = lerp(lift, 2.5 + Math.sin(time * 16 + i) * 0.25, cheerA); fwd *= 1 - cheerA;
      if (fever && !hang) { lift = lerp(lift, s === side ? 2.75 : 1.2, feverA * 0.8); fwd = lerp(fwd, s === side ? 0 : -0.6, feverA * 0.8); }  // hero fist
      lift = lerp(lift, 1.72 + Math.sin(time * 9 + i) * 0.08, wind); fwd = lerp(fwd, 0.1, wind);
      lift = lerp(lift, 2.35, hang); fwd = lerp(fwd, 0, hang);
      lift = lerp(lift, twirl ? 1.6 : 0.5, tuck); fwd = lerp(fwd, twirl ? 0 : -1.3, tuck);
      lift = lerp(lift, 0.25, slam); fwd = lerp(fwd, -1.55, slam);
      lift = lerp(lift, 0.2, climb); fwd = lerp(fwd, -2.35 + c * 0.55, climb);
      lift = lerp(lift, 1.9 + Math.sin(f) * 0.85, flail); fwd = lerp(fwd, Math.cos(f) * 0.6, flail);
      L.arm.rotation.set(fwd, 0, s * lift);
      L.arm.scale.y = 1 + 0.32 * clamp(Math.max(lift - 1, climb), 0, 1);

      let hip = up * 0.75 - down * 0.5 + up * 0.3 * s * (1 - hang), out = 0.1 + down * 0.3 - squash * 0.5;
      hip = lerp(hip, 0.35 + Math.sin(time * 3.4 + i * 1.4) * 0.4, hang);
      hip = lerp(hip, 0.45, wind); out = lerp(out, 0.85, wind);
      hip = lerp(hip, twirl ? 0.3 : -1.2, tuck);
      hip = lerp(hip, -1.35, slam); out = lerp(out, -0.1, slam);
      hip = lerp(hip, -0.7 - c * 0.6, climb); out = lerp(out, 0.3, climb);
      hip = lerp(hip, Math.sin(f * 0.9 + 1) * 1.0, flail);
      L.leg.rotation.set(hip, 0, s * lerp(out, 0, idle));
      L.leg.position.y = -0.03 * (up + hang) + 0.02 * down + 0.05 * slam;

      const flick = idle * Math.max(0, Math.sin(time * 2.3 + i * 2) - 0.93) * 3;
      L.ear.rotation.set(-0.15 * up + clamp(-vy * 0.012, -0.2, 0.25) - feverA * 0.2, s * 0.25, s * (-0.24 - 0.32 * up + 0.18 * down - 0.35 * fear + squash * 0.6 - slam * 0.5 - wind * 0.3) + flick);
      L.ear.scale.setScalar(earScale);
      // brows: height, then tilt (positive = the inner end drops = fierce)
      const fierce = Math.max(feverA, focus * 0.65) * (1 - D) - fear * 0.6 - (ouchT > 0 ? 0.5 : 0) - rescueA * 0.35;
      L.brow.position.y = L.by + fear * 0.045 + rescueA * 0.03 + up * 0.012 - Math.max(0, fierce) * 0.042 + (happyT > 0 ? 0.02 : 0);
      L.brow.rotation.z = s * (fierce * 0.55 - 0.06);
      L.brow.scale.setScalar(1 + feverA * 0.35);
    }

    // ---- face ----
    blinkT -= dt;
    if (blinkT < 0) blinkT = 1.6 + 1.9 * Math.abs(Math.sin(time * 12.9898));
    const lid = blinkT < 0.13 ? Math.abs(blinkT - 0.065) / 0.065 : 1, joy = (happyT > 0 || flying || cheerT > 0 || wind > 0.6) && !fever && !slamming && fear < 0.4;
    const E = uni.uEye.value, K = uni.uLook.value;
    E.x = isDead ? 3 : ouchT > 0 ? 2 : joy ? 1 : 0;
    const open1 = lerp(lerp(1.15, 0.62, Math.max(focus * 0.8, feverA)), 1.5, Math.max(fear, rescueA));
    E.y = lerp(-0.55, open1, fear > 0.3 ? 1 : lid);
    E.z = Math.max(feverA, focus * 0.7) * 0.42;
    E.w = lerp(-1.4, -0.72, Math.max(feverA, focus * 0.5)) + idle * 0.0;
    lookX = damp(lookX, clamp(turn * 0.16 - Math.sin(face) * 0.05 + (calmT > 1.2 ? Math.sin(time * 0.9 + 0.5) * 0.1 : 0) - climb * side * 0.12, -0.2, 0.2), 9, dt);
    K.set(lookX + fear * Math.sin(time * 31) * 0.03, 0.12 * up - 0.13 * down * (1 - fear) + rescueA * 0.16, lerp(1, 0.56, Math.max(fear, rescueA * 0.5)), 1 - 0.25 * feverA + 0.08 * idle);
    const open = isDead ? 0.7 : ouchT > 0 ? 0.55 : Math.max(fear * 1.3, joy ? 1 : 0, feverA * 1.15, rescueA * 0.5, slam * 0.0, up * 0.55 * (squash < -0.02 ? 0 : 1) * (1 - focus));
    J.open.scale.set(open > 0.12 ? 0.72 + open * 0.42 + feverA * 0.2 : 0.0001, open > 0.12 ? 0.4 + open * 0.75 : 0.0001, open > 0.12 ? 1 : 0.0001);
    J.smile.scale.setScalar(open > 0.12 ? 0.0001 : 1);
    uni.uFever.value = feverA;
    uni.uFlash.value = ouchT > 0.35 ? 0.5 + 0.5 * Math.sin(time * 55) : 0;

    // ---- scarf ends: a wave runs down each chain, blown against the speed ----
    const flap = clamp(-vy * 0.1, -0.22, 1.9) * (1 - idle) * (1 - climb) * (1 - wind) + slam * 0.5 - wind * 0.2;
    for (let i = 0; i < 6; i++) {
      const j = i % 3, k = i < 3 ? 0 : 1.1, w = Math.sin(time * (5 + 5 * (1 - idle)) - j * 1.1 - k) * (0.05 + 0.13 * j) * (1.2 - idle * 0.7);
      J.cloth[i].rotation.set(j ? w * 0.4 : -0.18 - Math.max(0, flap) * 0.3 + k * 0.08, 0, (j ? -flap * 0.18 : -flap * 1.02 - 0.08 - k * 0.32 * (1 - Math.min(1, Math.abs(flap)))) + w);
    }

    // ---- tail: every joint is a spring, softer toward the tip, so the curl follows late ----
    const lean = clamp(p.vtheta || 0, -4, 4), calm = (1 - hang) * (1 - climb);
    const k1 = clamp(vy / 13, 0, 1) * calm * (1 - wind), k2 = Math.max(clamp(-vy / 13, 0, 1.15) * calm, wind * 0.0);
    let prev = 0;
    for (let i = 0; i < TAIL_N; i++) {
      const t = tail[i], u = i / (TAIL_N - 1);
      let goal = TAIL_REST[i] + (TAIL_UP[i] - TAIL_REST[i]) * k1 * 0.6 + (TAIL_DOWN[i] - TAIL_REST[i]) * Math.min(1, k2);
      goal = lerp(goal, TAIL_OUT[i], Math.max(whirl, wind * 0.75)); goal = lerp(goal, TAIL_CURL[i], slam);
      goal += (Math.sin(time * 2.6 - i * 0.7) * 0.08 * (0.4 + u) * (1 + idle) + hang * Math.sin(time * 4 - i * 0.6) * 0.2 * u + flail * Math.sin(time * 19 - i) * 0.2 * u + wind * Math.sin(time * 9 - i) * 0.12 + climb * Math.sin(climbT - i * 0.5) * 0.1 + squash * 0.8 * (0.3 + u)) * (1 - slam);
      const stiff = (300 - 190 * u) * (1 + slam * 0.8), F = 19 - 7 * u + slam * 6;
      t.v += ((goal - t.a) * stiff - t.v * F) * dt; t.a += t.v * dt;
      t.sv += ((Math.sin(time * 2 - i * 0.5) * 0.035 - t.s) * stiff - t.sv * F - lean * 9 * u) * dt; t.s += t.sv * dt;
      if (snap) { t.a = goal; t.v = 0; }
      t.b.rotation.x = t.a - prev; prev = t.a;
      t.b.rotation.z = t.s * 0.6 * (1 - slam);
    }
    // Swing the tail to the side the face looks away from, so the big head never hides it.
    tailYaw = damp(tailYaw, side * (0.95 - 0.55 * Math.abs(face)) * (p.shield ? 0.35 : 1) * (1 - slam) * (1 - climb * 1.6), snap ? 1e3 : 8, dt);
    tail[0].b.rotation.y = tailYaw + (twirl ? air * TAU * 2 * side : 0);

    // ---- props ----
    dandelion.visible = fly > 0.05;
    if (dandelion.visible) { dandelion.position.set(0.345, 0.545, 0.05); dandelion.scale.setScalar(fly); dandelion.rotation.z = Math.sin(time * 3.4 + 0.6) * 0.07; puffMat.uniforms.uA.value = fly; }
    balloon.visible = rescueA > 0.04;
    if (balloon.visible) { balloon.scale.set(1, 0.25 + 0.75 * rescueA, 1).multiplyScalar(0.4 + 0.6 * rescueA); balloon.rotation.z = Math.sin(time * 3.4 + 0.7) * 0.06; }
    dizzy.visible = isDead; dizzy.rotation.set(Math.sin(time * 5) * 0.15, time * 5, 0);

    shieldA = damp(shieldA, p.shield && !inside && !isDead ? 1 : 0, 12, dt);
    shell.visible = shieldA > 0.03;
    if (shell.visible) {
      const k = 1.1 * (0.6 + 0.4 * shieldA) * (1 + Math.sin(time * 4) * 0.02);
      shell.scale.set(k, k * (1 + squash * 0.3), k); shell.position.y = 0.5 - 0.5 * k; shell.rotation.y = time * 0.5;
      glassMat.uniforms.uA.value = shieldA;
    }
    magA = damp(magA, p.magnetT > 0 && !inside && !(p.magnetT < 2 && Math.sin(time * 16) < -0.2) ? 1 : 0, 16, dt);   // last 2 s blink
    magnet.visible = field.visible = magA > 0.03 && !isDead;
    if (magnet.visible) {
      const o = time * 2.2;
      magnet.position.set(Math.sin(o) * 0.72, 0.62 + Math.sin(time * 3) * 0.05, Math.cos(o) * 0.72); magnet.rotation.set(0.2, o, Math.sin(time * 6) * 0.25); magnet.scale.setScalar(magA * 1.15);
      field.position.y = 0.3; field.rotation.set(0.3, 0, 0); field.scale.setScalar(0.95 * magA); field.material.uniforms.uA.value = magA;
    }
    aura.visible = feverA > 0.03 && !inside; aura.material.uniforms.uA.value = feverA;
    streak.visible = slam > 0.1; streak.material.uniforms.uA.value = slam; streak.scale.set(1, 0.4 + 0.6 * slam, 1);
    if (glassOn) bowl.visible = true;

    const blink = p.invulnT > 0 && !isDead && !fever && !flying && mode === 'air' && rescueT <= 0 && ouchT < 0.35;
    spin.visible = hide > 0.04 && (!blink || Math.sin(time * 42) > -0.35);
    wasSlam = slamming;
  }

  reset();
  setSkin(SKINS[0].id);
  return { group, update, onLand, onDeath, reset, setSkin, cheer };
}
