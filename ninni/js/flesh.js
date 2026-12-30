// Et: kemik + yumuşak hacimlerden tek parça, derili (skinned) organik model üretir
import * as THREE from 'three';
const { max, min, abs, sqrt, exp, floor } = Math;
export const NOISE = `
float h3(vec3 p){p=fract(p*.3183099+.1);p*=17.;return fract(p.x*p.y*p.z*(p.x+p.y+p.z));}
float n3(vec3 x){vec3 i=floor(x),f=fract(x);f=f*f*(3.-2.*f);return mix(mix(mix(h3(i),h3(i+vec3(1,0,0)),f.x),mix(h3(i+vec3(0,1,0)),h3(i+vec3(1,1,0)),f.x),f.y),mix(mix(h3(i+vec3(0,0,1)),h3(i+vec3(1,0,1)),f.x),mix(h3(i+vec3(0,1,1)),h3(i+vec3(1,1,1)),f.x),f.y),f.z);}
float fbm(vec3 p){return n3(p)*.5+n3(p*2.03)*.25+n3(p*4.1)*.125+n3(p*8.2)*.0625;}`;

// p: {b, a, c, r, r2, k, col, glow, sub}
function prep(prims) { return prims.map(p => { const a = p.a, c = p.c || p.a, r = p.r, r2 = p.r2 ?? r, d = [c[0] - a[0], c[1] - a[1], c[2] - a[2]]; return { ...p, a, d, r, dr: r2 - r, l2: d[0] ** 2 + d[1] ** 2 + d[2] ** 2, k: p.k ?? .08, sq: p.sq }; }); }
function dist(p, x, y, z) {
  let px = x - p.a[0], py = y - p.a[1], pz = z - p.a[2]; const h = p.l2 ? min(1, max(0, (px * p.d[0] + py * p.d[1] + pz * p.d[2]) / p.l2)) : 0;
  px -= p.d[0] * h; py -= p.d[1] * h; pz -= p.d[2] * h; const r = p.r + p.dr * h;
  if (p.sq) { const [sx, sy, sz] = p.sq, q = sqrt((px / sx) ** 2 + (py / sy) ** 2 + (pz / sz) ** 2); return (q - r) * min(sx, sy, sz); }
  return sqrt(px * px + py * py + pz * pz) - r;
}
function field(ps, x, y, z) {
  let d = 1e3; for (const p of ps) { const e = dist(p, x, y, z), k = p.k, h = max(0, k - abs(p.sub ? d + e : d - e)) / k, s = h * h * k * .25; d = p.sub ? max(d, -e) + s : min(d, e) - s; } return d;
}
export function mirror(list) { const o = []; for (const p of list) { o.push(p); if (p.b?.endsWith('L') || p.m) { const f = v => v && [-v[0], v[1], v[2]]; o.push({ ...p, b: p.b.endsWith('L') ? p.b.slice(0, -1) + 'R' : p.b, a: f(p.a), c: f(p.c) }); } } return o; }

export function sculpt(prims, boneIdx, cell) {
  const ps = prep(prims), lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9];
  for (const p of ps) if (!p.sub) for (let i = 0; i < 3; i++) { const R = max(p.r, p.r + p.dr) * (p.sq ? p.sq[i] : 1) + cell * 3; lo[i] = min(lo[i], p.a[i] - R, p.a[i] + p.d[i] - R); hi[i] = max(hi[i], p.a[i] + R, p.a[i] + p.d[i] + R); }
  const B = 6, n = lo.map((l, i) => Math.ceil((hi[i] - l) / cell / B) * B + 1), [nx, ny, nz] = n, F = new Float32Array(nx * ny * nz).fill(1), at = (i, j, k) => i + nx * (j + ny * k);
  const rad = B * cell * .5 * 1.7321;
  for (let bk = 0; bk < nz; bk += B) for (let bj = 0; bj < ny; bj += B) for (let bi = 0; bi < nx; bi += B) {
    const c = [lo[0] + (bi + B / 2) * cell, lo[1] + (bj + B / 2) * cell, lo[2] + (bk + B / 2) * cell], ds = ps.map(p => dist(p, ...c)), dm = min(...ds.filter((_, i) => !ps[i].sub));
    if (dm > rad * 1.6 + .25) continue; const use = ps.filter((p, i) => ds[i] * (p.sq ? .7 : 1) < max(dm, 0) + rad * 2 + p.k);
    for (let k = bk; k < min(bk + B, nz); k++) for (let j = bj; j < min(bj + B, ny); j++) for (let i = bi; i < min(bi + B, nx); i++) F[at(i, j, k)] = field(use, lo[0] + i * cell, lo[1] + j * cell, lo[2] + k * cell);
  }
  const pos = [], idx = [], vid = new Int32Array(nx * ny * nz).fill(-1), E = []; for (let a = 0; a < 8; a++) for (const b of [1, 2, 4]) if (!(a & b)) E.push([a, a | b]);
  for (let k = 0; k < nz - 1; k++) for (let j = 0; j < ny - 1; j++) for (let i = 0; i < nx - 1; i++) {
    const v = []; let m = 0; for (let c = 0; c < 8; c++) { v[c] = F[at(i + (c & 1), j + (c >> 1 & 1), k + (c >> 2))]; if (v[c] < 0) m |= 1 << c; } if (m === 0 || m === 255) continue;
    let s = [0, 0, 0], cnt = 0; for (const [a, b] of E) if ((m >> a & 1) !== (m >> b & 1)) { const t = v[a] / (v[a] - v[b]); for (let q = 0; q < 3; q++) { const A = a >> q & 1, D = b >> q & 1; s[q] += A + (D - A) * t; } cnt++; }
    vid[at(i, j, k)] = pos.length / 3; pos.push(lo[0] + (i + s[0] / cnt) * cell, lo[1] + (j + s[1] / cnt) * cell, lo[2] + (k + s[2] / cnt) * cell);
  }
  const quad = (a, b, c, d, f) => f ? idx.push(a, b, c, a, c, d) : idx.push(a, c, b, a, d, c);
  for (let k = 1; k < nz - 1; k++) for (let j = 1; j < ny - 1; j++) for (let i = 1; i < nx - 1; i++) {
    const s = F[at(i, j, k)] < 0;
    if (s !== F[at(i + 1, j, k)] < 0) quad(vid[at(i, j - 1, k - 1)], vid[at(i, j, k - 1)], vid[at(i, j, k)], vid[at(i, j - 1, k)], s);
    if (s !== F[at(i, j + 1, k)] < 0) quad(vid[at(i - 1, j, k - 1)], vid[at(i - 1, j, k)], vid[at(i, j, k)], vid[at(i, j, k - 1)], s);
    if (s !== F[at(i, j, k + 1)] < 0) quad(vid[at(i - 1, j - 1, k)], vid[at(i, j - 1, k)], vid[at(i, j, k)], vid[at(i - 1, j, k)], s);
  }
  const N = pos.length / 3, nor = new Float32Array(N * 3), col = new Float32Array(N * 3), glow = new Float32Array(N), si = new Uint16Array(N * 4), sw = new Float32Array(N * 4), solid = ps.filter(p => !p.sub);
  for (let v = 0; v < N; v++) {
    const x = pos[v * 3], y = pos[v * 3 + 1], z = pos[v * 3 + 2], near = ps.filter(p => dist(p, x, y, z) < .3 + p.k), e = cell * .6, f = (a, b, c) => field(near, a, b, c);
    const g = [f(x + e, y, z) - f(x - e, y, z), f(x, y + e, z) - f(x, y - e, z), f(x, y, z + e) - f(x, y, z - e)], L = Math.hypot(...g) || 1; for (let q = 0; q < 3; q++) nor[v * 3 + q] = g[q] / L;
    // Kıvrımlarda ortam gölgesi
    let ao = 0; for (const h of [.05, .14]) ao += max(0, h - f(x + g[0] / L * h, y + g[1] / L * h, z + g[2] / L * h)) / h; ao = 1 - min(.75, ao * .5);
    const ds = solid.map(p => max(0, dist(p, x, y, z))), dm = min(...ds), W = {}; let ct = 0, c = [0, 0, 0], gl = 0;
    solid.forEach((p, i) => { const w = exp(-(ds[i] - dm) / (cell * 1.5)); if (w < .01) return; ct += w; for (let q = 0; q < 3; q++) c[q] += (p.col || [.6, .5, .45])[q] * w; gl += (p.glow || 0) * w; const wb = exp(-(ds[i] - dm) / (cell * 2.2)), b = boneIdx[p.b]; W[b] = (W[b] || 0) + wb; });
    for (const p of ps) if (p.sub && p.col && dist(p, x, y, z) < cell * 1.2) c = p.col.map(q => q * ct);
    for (let q = 0; q < 3; q++) col[v * 3 + q] = c[q] / ct * ao; glow[v] = gl / ct;
    const top = Object.entries(W).sort((a, b) => b[1] - a[1]).slice(0, 4), t = top.reduce((a, b) => a + b[1], 0); top.forEach(([b, w], i) => { si[v * 4 + i] = +b; sw[v * 4 + i] = w / t; });
  }
  const G = new THREE.BufferGeometry(), A = (n, a, s) => G.setAttribute(n, new THREE.BufferAttribute(a, s)); A('position', new Float32Array(pos), 3); A('normal', nor, 3); A('color', col, 3); A('glow', glow, 1); A('skinIndex', si, 4); A('skinWeight', sw, 4); G.setIndex(idx); return G;
}

export function skin(o = {}) {
  const u = { uGlow: { value: o.glow ?? 1 }, uGC: { value: new THREE.Color(o.gc ?? 0xff7a2a) }, uRim: { value: new THREE.Color(o.rim ?? 0x335577) }, uS: { value: o.scale ?? 14 }, uB: { value: o.bump ?? .5 }, uT: { value: 0 } };
  const m = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: o.rough ?? .62, metalness: 0, transparent: !!o.ghost, opacity: 1, side: THREE.FrontSide, envMapIntensity: o.env ?? .6 }); m.userData.u = u;
  m.onBeforeCompile = s => {
    Object.assign(s.uniforms, u);
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute float glow;varying float vG;varying vec3 vO;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvG=glow;vO=position;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', `#include <common>\nvarying float vG;varying vec3 vO;uniform float uGlow,uS,uB,uT;uniform vec3 uGC,uRim;${NOISE}`)
      .replace('#include <color_fragment>', `#include <color_fragment>\nfloat fb=fbm(vO*uS);diffuseColor.rgb*=.62+.85*fb;diffuseColor.rgb=mix(diffuseColor.rgb,diffuseColor.rgb*vec3(1.25,.72,.68),smoothstep(.55,.75,n3(vO*uS*.22))*.5);`)
      .replace('#include <normal_fragment_maps>', `vec3 bp=vO*uS*2.2;float e0=n3(bp)+.5*n3(bp*2.7);vec3 gr=vec3(n3(bp+vec3(.2,0,0))+.5*n3((bp+vec3(.2,0,0))*2.7),n3(bp+vec3(0,.2,0))+.5*n3((bp+vec3(0,.2,0))*2.7),n3(bp+vec3(0,0,.2))+.5*n3((bp+vec3(0,0,.2))*2.7))-e0;normal=normalize(normal-uB*(viewMatrix*vec4(gr,0.)).xyz);`)
      .replace('#include <emissivemap_fragment>', `float rim=pow(1.-saturate(dot(normal,normalize(vViewPosition))),3.);totalEmissiveRadiance+=uRim*rim;float vein=smoothstep(.42,.6,n3(vO*uS*.8+vec3(0,-uT*.7,0)));totalEmissiveRadiance+=uGC*vG*uGlow*(.45+1.3*vein);${o.ghost ? 'diffuseColor.a=clamp(.34+rim*.7+vG*.4,0.,1.);' : ''}`);
  };
  m.customProgramCacheKey = () => 'skin' + !!o.ghost; return m;
}

const q1 = new THREE.Quaternion(), q2 = new THREE.Quaternion(), v1 = new THREE.Vector3(), v2 = new THREE.Vector3(), v3 = new THREE.Vector3(), v4 = new THREE.Vector3();
export class Body {
  // bones: [ad, ebeveyn, [x,y,z]] — duruş anında tüm kemik yönleri sıfırdır
  constructor(bones, geo, mat) {
    this.group = new THREE.Group(); this.b = {}; this.rest = {}; const list = [];
    for (const [n, p, pos] of bones) { const b = new THREE.Bone(); b.name = n; this.b[n] = b; this.rest[n] = new THREE.Vector3(...pos); b.position.copy(this.rest[n]); if (p) { b.position.sub(this.rest[p]); this.b[p].add(b); } else this.group.add(b); b.userData.p = b.position.clone(); list.push(b); }
    this.group.updateMatrixWorld(true); this.mesh = new THREE.SkinnedMesh(geo, mat); this.mesh.castShadow = true; this.mesh.receiveShadow = true; this.mesh.frustumCulled = false; this.group.add(this.mesh); this.mesh.bind(new THREE.Skeleton(list)); this.mat = mat; this.u = mat.userData.u; this.feet = []; this.vel = new THREE.Vector3(); this.t = Math.random() * 9;
  }
  static index(bones) { return Object.fromEntries(bones.map(([n], i) => [n, i])); }
  attach(bone, o, p) { o.position.set(...p).sub(this.rest[bone]); this.b[bone].add(o); return o; }
  mq(b, out) { out.identity(); const s = []; while (b && b !== this.group) { s.push(b); b = b.parent; } while (s.length) out.multiply(s.pop().quaternion); return out; }
  mp(b, out) { out.copy(b.position); let p = b.parent; while (p && p !== this.group) { out.applyQuaternion(p.quaternion).add(p.position); p = p.parent; } return out; }
  aim(b, restDir, dir) { this.mq(b.parent, q1); q2.setFromUnitVectors(v3.copy(restDir).normalize(), v4.copy(dir).normalize()); b.quaternion.copy(q1.invert().multiply(q2)); }
  // İki kemikli ters kinematik; hedef grup uzayında
  ik(A, B, C, target, pole, roll = 0) {
    const R = this.rest, l1 = R[A].distanceTo(R[B]), l2 = R[B].distanceTo(R[C]), a = this.mp(this.b[A], v1).clone(), d = v2.copy(target).sub(a), L = min(d.length(), (l1 + l2) * .998), dir = d.normalize().clone(), x = (l1 * l1 - l2 * l2 + L * L) / (2 * L), y = sqrt(max(0, l1 * l1 - x * x)), po = pole.clone().addScaledVector(dir, -pole.dot(dir)).normalize(), knee = a.clone().addScaledVector(dir, x).addScaledVector(po, y);
    this.aim(this.b[A], R[B].clone().sub(R[A]), knee.clone().sub(a)); this.aim(this.b[B], R[C].clone().sub(R[B]), a.addScaledVector(dir, L).sub(knee)); this.mq(this.b[B], q1); this.b[C].quaternion.copy(q1.invert()); if (roll) this.b[C].quaternion.multiply(q2.setFromAxisAngle(v3.set(1, 0, 0), roll));
  }
  addFoot(A, B, C, pole, phase) { const h = this.rest[C]; this.feet.push({ A, B, C, pole: new THREE.Vector3(...pole), home: new THREE.Vector3(h.x, 0, h.z), ah: h.y, phase, p: null, from: null, to: null, k: 1 }); }
  // Ayaklar yere gerçekten basar: gövde uzaklaşınca adım atılır
  walk(dt, ground, o) {
    const g = this.group, s = g.scale.x, vel = this.vel, sp = vel.length(), stride = o.stride * s;
    for (const f of this.feet) {
      const home = f.home.clone().multiplyScalar(s).applyQuaternion(g.quaternion).add(g.position).addScaledVector(vel, o.lead ?? .22); home.y = ground(home.x, home.z);
      if (!f.p || f.p.distanceTo(home) > stride * 6) { f.p = home.clone(); f.k = 1; }
      if (f.k < 1) { f.k = min(1, f.k + dt / (o.time * (1 - .35 * min(1, sp / (o.max * s))))); const e = f.k * f.k * (3 - 2 * f.k); f.p.lerpVectors(f.from, home, e); f.p.y += Math.sin(Math.PI * f.k) * o.lift * s; if (f.k === 1) o.onStep?.(f.p, sp); }
      else { const d = Math.hypot(f.p.x - home.x, f.p.z - home.z), busy = this.feet.some(q => q !== f && q.phase !== f.phase && q.k < .82); if (!busy && d > (sp > .05 ? stride : stride * .35)) { f.k = 0; f.from = f.p.clone(); } }
    }
    g.updateMatrixWorld(); const lv = vel.x * Math.sin(g.rotation.y) + vel.z * Math.cos(g.rotation.y); for (const f of this.feet) {
      const t = g.worldToLocal(f.p.clone()), sw = f.k < 1 ? Math.sin(Math.PI * f.k) : 0; f.off = max(-1.2, min(1.2, (t.z - f.home.z - (o.lead ?? .22) * lv / s) / o.stride * 2 + min(1, lv / stride))); f.sw = sw; t.y += f.ah;
      // Topuk kalkar, parmak ucu en son ayrılır; inerken topuk önce değer
      const roll = f.k < 1 ? (f.k < .55 ? .75 * Math.sin(f.k / .55 * Math.PI) : -.28 * Math.sin((f.k - .55) / .45 * Math.PI)) * (o.roll ?? 1) : max(0, -f.off - .25) * .45 * (o.roll ?? 1); t.y += max(0, roll) * f.ah * .7; this.ik(f.A, f.B, f.C, t, f.pole, roll);
    }
  }
}
