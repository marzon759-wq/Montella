// Fındık the squirrel. The whole body is ONE skinned, vertex-coloured mesh (plus an inverted-hull outline),
// so every limb, eye and tail joint can move for 2 draw calls. Feet at the group origin, +Z = toward the camera.
import * as THREE from 'three';
import { clamp, lerp, damp, TAU } from './config.js';

// colors: fur, dark (tail base, paws, ear tips), belly, tip (tail end), scarf, scarf2 (stripes), line (outline)
export const SKINS = [
  { id: 'findik', name: 'Fındık', cost: 0, colors: { fur: '#e8792b', dark: '#b84e1c', belly: '#fff0d2', tip: '#ffd9a0', scarf: '#14b8a6', scarf2: '#e9fff6', line: '#4a1c12' } },
  { id: 'kestane', name: 'Kestane', cost: 60, acc: 'leaf', colors: { fur: '#94492f', dark: '#66291d', belly: '#ffdcb0', tip: '#d98a52', scarf: '#ffb81f', scarf2: '#fff1c2', line: '#32100c' } },
  { id: 'kar', name: 'Kar Tanesi', cost: 150, acc: 'hat', colors: { fur: '#f3f8ff', dark: '#a9c8ea', belly: '#ffffff', tip: '#bfe0ff', scarf: '#ef3e5b', scarf2: '#ffffff', line: '#3b5684' } },
  { id: 'gece', name: 'Gece', cost: 300, acc: 'moon', colors: { fur: '#4d4aa3', dark: '#322c78', belly: '#cfc9ff', tip: '#8f8bf0', scarf: '#ffd23f', scarf2: '#fff6c8', line: '#c3beff' } },
  { id: 'seftali', name: 'Şeftali', cost: 500, acc: 'flower', colors: { fur: '#ff9d85', dark: '#f0637a', belly: '#fff3e2', tip: '#ffe0a8', scarf: '#6fd66b', scarf2: '#f1ffe0', line: '#7a2540' } },
  { id: 'yildiz', name: 'Yıldız Tozu', cost: 900, acc: 'crown', glow: 0.55, colors: { fur: '#9b6bff', dark: '#ff6fd8', belly: '#e6fbff', tip: '#7df9ff', scarf: '#ffe45c', scarf2: '#ff8fe0', line: '#2b1266' } },
];

// Colour slots. The first seven come from the skin, the rest never change.
const SLOTS = ['fur', 'dark', 'belly', 'tip', 'scarf', 'scarf2', 'line'];
const FIXED = { eye: '#2b1220', white: '#ffffff', nose: '#5a2028', pink: '#ff8f9c', mouth: '#a02840', tongue: '#ff7d8c' };
const ALL = [...SLOTS, ...Object.keys(FIXED)];
const UNLIT = { white: 1, eye: 0.6 };        // these ignore the scene light, so eyes stay readable at night

const HEAD_Y = 0.44, TAIL_N = 7, TAIL_L = 0.155;
// Tail rest pose: angle of each joint from straight up (negative = backward): out, up, then the curl.
const TAIL_REST = [-1.75, -1.0, -0.3, 0.12, 0.05, -0.55, -1.35];
const TAIL_UP = [-1.5, -1.75, -1.95, -2.1, -2.2, -2.3, -2.4];     // rising: it drags behind
const TAIL_DOWN = [-1.1, -0.45, -0.15, 0, 0.05, 0.1, 0.1];        // falling: blown straight up

// ---------- geometry helpers ----------
const V = new THREE.Vector3(), N = new THREE.Vector3(), M = new THREE.Matrix4(), C = new THREE.Color();

function place(g, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0) {
  g.applyMatrix4(M.makeRotationFromEuler(new THREE.Euler(rx, ry, rz)));
  g.translate(x, y, z);
  return g;
}
const ball = (rx, ry, rz, w = 12, h = 8) => new THREE.SphereGeometry(1, w, h).scale(rx, ry, rz);
// Half ball bulging toward +Z: for everything that lies on a surface (eyes, cheeks, belly).
const dome = (rx, ry, rz, w = 14, h = 3) => new THREE.SphereGeometry(1, w, h, 0, TAU, 0, Math.PI / 2).rotateX(Math.PI / 2).scale(rx, ry, rz);
const box = (w, h, d) => weld(new THREE.BoxGeometry(w, h, d));
// Same normal for vertices at the same place: no seams in the light or in the outline.
function weld(g) {
  g.computeVertexNormals();
  const p = g.attributes.position, n = g.attributes.normal, map = new Map();
  const key = (i) => `${Math.round(p.getX(i) * 5e3 + 0.137)},${Math.round(p.getY(i) * 5e3 + 0.137)},${Math.round(p.getZ(i) * 5e3 + 0.137)}`;
  for (let i = 0; i < p.count; i++) { const k = key(i); N.fromBufferAttribute(n, i); map.has(k) ? map.get(k).add(N) : map.set(k, N.clone()); }
  for (let i = 0; i < p.count; i++) { N.copy(map.get(key(i))).normalize(); n.setXYZ(i, N.x, N.y, N.z); }
  return g;
}

// Collects parts into one geometry. `slot` = colour name or f(x,y,z)->name; `bone` = index or f(y)->[a,b,weightOfB].
class Builder {
  constructor() { this.pos = []; this.nor = []; this.slot = []; this.unlit = []; this.si = []; this.sw = []; this.idx = []; this.line = []; }
  add(g, slot, bone = 0, outline = true) {
    const base = this.pos.length / 3, p = g.attributes.position, n = g.attributes.normal;
    for (let i = 0; i < p.count; i++) {
      const x = p.getX(i), y = p.getY(i), z = p.getZ(i);
      const s = typeof slot === 'function' ? slot(x, y, z) : slot;
      this.pos.push(x, y, z); this.nor.push(n.getX(i), n.getY(i), n.getZ(i));
      this.slot.push(s); this.unlit.push(UNLIT[s] || 0);
      const b = typeof bone === 'function' ? bone(y) : [bone, 0, 0];
      this.si.push(b[0], b[1], 0, 0); this.sw.push(1 - b[2], b[2], 0, 0);
    }
    const ix = g.index ? g.index.array : Array.from({ length: p.count }, (_, i) => i);
    for (const i of ix) { this.idx.push(base + i); if (outline) this.line.push(base + i); }
    g.dispose();
  }
  // Returns [geometry, outlineGeometry]; both share the vertex buffers.
  build(skinned) {
    const g = new THREE.BufferGeometry(), f = (a, n) => new THREE.Float32BufferAttribute(a, n);
    g.setAttribute('position', f(this.pos, 3));
    g.setAttribute('normal', f(this.nor, 3));
    g.setAttribute('color', f(new Array(this.pos.length).fill(1), 3));
    g.setAttribute('unlit', f(this.unlit, 1));
    if (skinned) { g.setAttribute('skinIndex', new THREE.Uint16BufferAttribute(this.si, 4)); g.setAttribute('skinWeight', f(this.sw, 4)); }
    g.setIndex(this.idx);
    const o = new THREE.BufferGeometry();
    for (const k in g.attributes) o.setAttribute(k, g.attributes[k]);
    o.setIndex(this.line);
    return [g, o];
  }
  // Fixed colours (accessories, dandelion): slots are plain css colours.
  buildPainted() {
    const r = this.build(false), c = r[0].attributes.color;
    this.slot.forEach((s, i) => { C.set(FIXED[s] || s); c.setXYZ(i, C.r, C.g, C.b); });
    return r;
  }
}

// ---------- materials ----------
// Lambert + soft fur rim + a light floor, so the hero reads well in every season.
function furMaterial(uniforms) {
  const m = new THREE.MeshLambertMaterial({ vertexColors: true });
  m.onBeforeCompile = (s) => {
    Object.assign(s.uniforms, uniforms);
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute float unlit; varying float vUnlit;')
      .replace('#include <begin_vertex>', '#include <begin_vertex>\nvUnlit = unlit;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying float vUnlit; uniform float uGlow; uniform float uTime;')
      .replace('#include <opaque_fragment>', `
        float rim = pow(1.0 - clamp(dot(normalize(vViewPosition), normal), 0.0, 1.0), 2.5);
        vec3 base = diffuseColor.rgb;
        outgoingLight = max(outgoingLight, base * 0.62);
        outgoingLight += (base * 0.55 + 0.08) * rim * (0.55 + 0.45 * normal.y);
        outgoingLight = mix(outgoingLight, base * (1.0 + 0.25 * rim), clamp(vUnlit + uGlow * (0.85 + 0.15 * sin(uTime * 3.0)), 0.0, 1.0));
        #include <opaque_fragment>`);
  };
  return m;
}
function lineMaterial(width) {
  const m = new THREE.MeshBasicMaterial({ side: THREE.BackSide });
  m.onBeforeCompile = (s) => {
    s.vertexShader = s.vertexShader.replace('#include <begin_vertex>', `vec3 transformed = position + normal * ${width.toFixed(4)};`);
  };
  m.customProgramCacheKey = () => 'findik-line-' + width;
  return m;
}
// Glassy golden acorn: bright at the edge, clear in the middle.
function shellMaterial() {
  return new THREE.ShaderMaterial({
    transparent: true, depthWrite: false, side: THREE.FrontSide, uniforms: { uTime: { value: 0 }, uA: { value: 1 } },
    vertexShader: `varying vec3 vN, vV; varying vec3 vP;
      void main(){ vP = position; vec4 mv = modelViewMatrix * vec4(position,1.); vN = normalize(normalMatrix*normal); vV = normalize(-mv.xyz); gl_Position = projectionMatrix*mv; }`,
    fragmentShader: `uniform float uTime, uA; varying vec3 vN, vV, vP;
      void main(){
        float f = pow(1. - abs(dot(normalize(vN), normalize(vV))), 2.2);
        float cap = smoothstep(1.03, 1.05, vP.y);
        float a = atan(vP.x, vP.z);
        float scale = step(.5, fract(a*2.5465 + vP.y*9.)) * .5 + step(.5, fract(a*2.5465 - vP.y*9.)) * .5;
        vec3 col = mix(vec3(1.,.72,.2), vec3(.62,.3,.1) * (.8 + scale*.5), cap);
        float band = smoothstep(.06, 0., abs(fract(vP.y*.45 - uTime*.35) - .5)) * .22;
        float shine = smoothstep(.93, .98, dot(normalize(vN), normalize(vec3(-.45,.45,.77))));
        float alpha = mix(.13 + f*1.1 + band, .9, cap) + shine*.7*(1.-cap);
        gl_FragColor = vec4(mix(col, vec3(1.,.97,.85), max(shine*(1.-cap), smoothstep(.35,.8,f)*.75*(1.-cap))), min(1., alpha*uA));
        #include <colorspace_fragment>
      }`,
  });
}

// ---------- the model ----------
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
  for (const [s, k] of [[1, 'R'], [-1, 'L']]) {     // R = the +X side
    add('arm' + k, 'body', s * 0.155, 0.225, 0.05);
    add('leg' + k, 'body', s * 0.105, 0.0, 0.03);
    add('ear' + k, 'head', s * 0.175, 0.385, -0.01);
    const e = add('eye' + k, 'head', s * 0.137, 0.2, 0.262); e.rotation.y = s * 0.44; e.rotation.x = -0.04;
    add('pupil' + k, 'eye' + k, 0, 0, 0.012);
    const h = add('happy' + k, 'head', s * 0.137, 0.2, 0.285); h.rotation.copy(e.rotation);
    const x = add('dead' + k, 'head', s * 0.137, 0.2, 0.285); x.rotation.copy(e.rotation);
  }
  add('smile', 'head', 0, 0.093, 0.332);
  add('open', 'head', 0, 0.068, 0.318);
  add('scarfA', 'body', -0.1, 0.29, 0.17);
  add('scarfB', 'scarfA', 0, -0.13, 0);
  for (let i = 0; i < TAIL_N; i++) {
    add('tail' + i, i ? 'tail' + (i - 1) : 'body', 0, i ? TAIL_L : 0.05, i ? 0 : -0.12);
    inv[B.tail0 + i].makeTranslation(0, -i * TAIL_L, 0);      // the tail is modelled straight, along +Y
  }
  return { bones, inv };
}

function buildBody() {
  const b = new Builder();
  // torso: pear shape
  const torso = ball(0.205, 0.215, 0.18, 13, 8), p = torso.attributes.position;
  for (let i = 0; i < p.count; i++) { const k = 1 - Math.max(0, p.getY(i)) * 1.1; p.setX(i, p.getX(i) * k); p.setZ(i, p.getZ(i) * k); }
  b.add(weld(torso.translate(0, 0.13, 0)), 'fur', B.body);
  b.add(dome(0.142, 0.17, 0.09, 16, 4).translate(0, 0.11, 0.115), 'belly', B.body, false);

  // head: wide, with full cheeks
  const head = ball(0.315, 0.265, 0.275, 18, 11), h = head.attributes.position;
  for (let i = 0; i < h.count; i++) {
    const y = h.getY(i) / 0.265, k = 1 + 0.1 * Math.exp(-((y + 0.35) ** 2) * 5) - 0.1 * Math.max(0, y) ** 2;
    h.setX(i, h.getX(i) * k); if (h.getZ(i) > 0) h.setZ(i, h.getZ(i) * (1 + 0.04 * (k - 1)));
  }
  b.add(weld(head.translate(0, 0.195, 0.01)), 'fur', B.head);
  // cream mask: muzzle, cheek pads and rings behind the eyes
  b.add(dome(0.125, 0.085, 0.1, 16, 4).translate(0, 0.095, 0.235), 'belly', B.head, false);
  for (const s of [1, -1]) {
    b.add(place(dome(0.118, 0.1, 0.05, 16, 3), s * 0.175, 0.085, 0.215, 0.25, s * 0.62, 0), 'belly', B.head, false);
    b.add(place(dome(0.108, 0.135, 0.03, 18, 3), s * 0.134, 0.202, 0.24, -0.04, s * 0.44, 0), 'belly', B.head, false);
    b.add(place(dome(0.047, 0.032, 0.016, 12, 2), s * 0.236, 0.09, 0.232, 0.15, s * 0.75, 0), 'pink', B.head, false);
  }
  b.add(ball(0.04, 0.028, 0.028, 10, 6).translate(0, 0.148, 0.332), 'nose', B.head, false);
  b.add(dome(0.012, 0.007, 0.008, 6, 2).translate(-0.01, 0.161, 0.352), 'white', B.head, false);
  // forelock
  for (const [x, a, l] of [[0, 0.1, 0.12], [0.045, -0.5, 0.09], [-0.045, 0.6, 0.09]])
    b.add(weld(place(new THREE.ConeGeometry(0.035, l, 6, 1), x, 0.47, 0.06, 0.35, 0, a)), 'dark', B.head, false);

  for (const [s, k] of [[1, 'R'], [-1, 'L']]) {
    // ear: rounded blade + pink inside + tuft
    const ear = ball(0.082, 0.125, 0.045, 8, 6), e = ear.attributes.position;
    for (let i = 0; i < e.count; i++) { const t = Math.max(0, e.getY(i) / 0.125); e.setX(i, e.getX(i) * (1 - 0.55 * t * t)); }
    b.add(weld(place(ear, 0, 0.055, 0, 0, s * 0.2, -s * 0.2)), 'fur', B['ear' + k]);
    b.add(place(dome(0.048, 0.08, 0.02, 10, 2), s * 0.012, 0.045, 0.034, 0, s * 0.2, -s * 0.2), 'pink', B['ear' + k], false);
    b.add(weld(place(new THREE.ConeGeometry(0.04, 0.085, 6, 1), s * 0.035, 0.183, 0, 0, 0, -s * 0.24)), 'dark', B['ear' + k]);

    // eyes. Everything local to the eye bone, so a blink is one scale.
    b.add(dome(0.098, 0.123, 0.026, 18, 2), 'eye', B['eye' + k], false);
    b.add(dome(0.088, 0.113, 0.034, 18, 3), 'white', B['eye' + k], false);
    b.add(dome(0.09, 0.115, 0.034, 18, 3), 'eye', B['pupil' + k], false);
    b.add(dome(0.036, 0.042, 0.012, 12, 2).translate(-0.026, 0.045, 0.028), 'white', B['pupil' + k], false);
    b.add(dome(0.019, 0.021, 0.01, 8, 2).translate(0.032, -0.047, 0.026), 'white', B['pupil' + k], false);
    b.add(new THREE.TorusGeometry(0.062, 0.017, 5, 10, Math.PI).scale(1, 1.05, 1).translate(0, -0.025, 0), 'eye', B['happy' + k], false);
    for (const a of [0.8, -0.8]) b.add(place(new THREE.CapsuleGeometry(0.018, 0.13, 1, 5), 0, 0, 0, 0, 0, a), 'eye', B['dead' + k], false);

    // arm hangs along -Y, leg too
    b.add(ball(0.056, 0.115, 0.056, 8, 5).translate(0, -0.085, 0), 'fur', B['arm' + k]);
    b.add(ball(0.053, 0.05, 0.053, 8, 5).translate(0, -0.185, 0.005), 'dark', B['arm' + k]);
    b.add(ball(0.088, 0.1, 0.1, 9, 5).translate(0, -0.03, 0.01), 'fur', B['leg' + k]);
    b.add(ball(0.072, 0.045, 0.115, 9, 5).translate(s * 0.01, -0.075, 0.07), 'dark', B['leg' + k]);
  }

  // mouth: w-shaped smile, and an open one with a buck tooth
  for (const s of [1, -1]) b.add(place(new THREE.TorusGeometry(0.026, 0.0075, 4, 7, Math.PI), s * 0.026, 0.012, -0.004, 0, s * 0.2, Math.PI), 'nose', B.smile, false);
  b.add(new THREE.BoxGeometry(0.026, 0.026, 0.012).translate(0, -0.024, -0.004), 'white', B.smile, false);
  b.add(dome(0.05, 0.05, 0.024, 14, 2), 'mouth', B.open, false);
  b.add(dome(0.03, 0.022, 0.012, 8, 2).translate(0, -0.024, 0.017), 'tongue', B.open, false);
  b.add(new THREE.BoxGeometry(0.03, 0.022, 0.014).translate(0, 0.034, 0.016), 'white', B.open, false);

  // scarf: ring, knot, two-piece striped end
  b.add(place(new THREE.TorusGeometry(0.155, 0.052, 6, 13), 0, 0.3, 0.015, Math.PI / 2 + 0.12, 0, 0), 'scarf', B.body);
  b.add(ball(0.058, 0.052, 0.045, 8, 6).translate(-0.1, 0.285, 0.165), 'scarf', B.body);
  b.add(box(0.085, 0.14, 0.03).translate(0, -0.07, 0.005), 'scarf', B.scarfA);
  b.add(box(0.095, 0.045, 0.034).translate(0, -0.02, 0.005), 'scarf2', B.scarfB);
  b.add(box(0.1, 0.05, 0.03).translate(0, -0.065, 0.005), 'scarf', B.scarfB);

  // tail: one smooth tube with fluffy ridges, skinned along the joints
  const rows = 14, seg = 14, len = TAIL_N * TAIL_L, tail = new THREE.CylinderGeometry(1, 1, len, seg, rows - 1, false), t = tail.attributes.position;
  tail.translate(0, len / 2, 0);
  for (let i = 0; i < t.count; i++) {
    const y = Math.max(0, t.getY(i)), u = Math.min(1, y / len), a = Math.atan2(t.getX(i), t.getZ(i)), r = Math.hypot(t.getX(i), t.getZ(i));
    const fat = 0.05 + 0.195 * Math.pow(Math.sin(Math.PI * Math.min(1, Math.pow(u, 0.78) * 0.985)), 0.62);
    const fluff = 1 + 0.07 * Math.cos(a * 7) * Math.sin(u * 3) + 0.045 * Math.sin(u * rows * 2.1);
    const R = r < 0.01 ? 0 : (u > 0.999 ? 0.02 : fat * fluff);
    t.setXYZ(i, Math.sin(a) * R, u > 0.999 ? len + 0.015 : y, Math.cos(a) * R);
  }
  b.add(weld(tail), (x, y, z) => {
    const u = y / len, zig = 0.03 * Math.cos(Math.atan2(x, z) * 7);
    return u > 0.74 + zig ? 'tip' : (z > 0.09 && u > 0.12 ? 'fur' : (z < -0.13 ? 'dark' : 'fur'));
  }, (y) => {
    const f = clamp(y / TAIL_L - 0.5, 0, TAIL_N - 1), i = Math.min(TAIL_N - 2, Math.floor(f)), w = f - i;
    return [B.tail0 + i, B.tail0 + i + 1, w * w * (3 - 2 * w)];
  });
  return b;
}

// ---------- accessories (on the head bone) ----------
function buildAccessory(kind) {
  const b = new Builder();
  if (kind === 'leaf') {
    for (const [a, r] of [[0.55, 0.3], [-0.7, 0.2]]) {
      const g = new THREE.SphereGeometry(1, 8, 6).scale(r * 0.36, r * 0.55, 0.018).translate(0, r * 0.52, 0), p = g.attributes.position;
      for (let i = 0; i < p.count; i++) { const t = p.getY(i) / r; p.setX(i, p.getX(i) * (1.25 - 0.7 * t)); p.setZ(i, p.getZ(i) + t * t * 0.06); }
      b.add(weld(place(g, 0, 0.44, 0.07, 0.25, 0, a)), a > 0 ? '#6fcf3a' : '#4aa832');
      b.add(place(new THREE.CylinderGeometry(0.006, 0.008, r * 0.8, 4), -Math.sin(a) * r * 0.45, 0.44 + Math.cos(a) * r * 0.45, 0.115, 0.25, 0, a), '#d8f7a0', 0, false);
    }
  } else if (kind === 'hat') {
    const cap = new THREE.SphereGeometry(1, 14, 6, 0, TAU, 0, Math.PI / 2).scale(0.225, 0.2, 0.21);
    b.add(place(cap, 0, 0.4, 0.0, -0.08), (x, y) => (y > 0.47 && y < 0.53 ? '#ffffff' : '#ef3e5b'));
    b.add(place(new THREE.TorusGeometry(0.215, 0.042, 6, 14), 0, 0.41, 0.0, Math.PI / 2 - 0.08), '#ffffff');
    b.add(ball(0.075, 0.075, 0.075, 8, 5).translate(0, 0.64, -0.02), '#ffffff');
  } else if (kind === 'moon') {       // crescent pin + a small star
    const s = new THREE.Shape(); s.absarc(0, 0, 0.1, 0.9, TAU - 0.9, false); s.absarc(0.055, 0, 0.082, TAU - 1.27, 1.27, true);
    const g = new THREE.ExtrudeGeometry(s, { depth: 0.03, bevelEnabled: false, curveSegments: 9 });
    b.add(weld(place(g, 0.0, 0.53, 0.06, -0.15, 0, 0.5)), '#ffe05a');
    b.add(weld(place(star(0.055, 0.03), 0.085, 0.56, 0.08, 0, 0, 0.2)), '#fffbe0');
  } else if (kind === 'flower') {
    for (let i = 0; i < 6; i++) { const a = i / 6 * TAU; b.add(place(ball(0.058, 0.058, 0.022, 7, 4), 0.17 + Math.cos(a) * 0.072, 0.41 + Math.sin(a) * 0.072, 0.185, -0.5, 0.4, 0), '#ffffff'); }
    b.add(place(ball(0.046, 0.046, 0.035, 8, 6), 0.175, 0.415, 0.2, -0.5, 0.4, 0), '#ffc928', 0, false);
  } else if (kind === 'crown') {
    const g = new THREE.CylinderGeometry(0.155, 0.13, 0.15, 20, 1, true), p = g.attributes.position;
    for (let i = 0; i < 21; i++) p.setY(i, i % 4 === 2 ? 0.115 : i % 4 === 0 ? 0.03 : 0.085);    // zigzag top edge
    const inner = g.clone(); inner.scale(0.93, 1, 0.93); inner.index.array.reverse();
    b.add(weld(place(g, 0, 0.505, 0.01, -0.06)), '#ffd02e');
    b.add(weld(place(inner, 0, 0.505, 0.01, -0.06)), '#d99512', 0, false);
    for (let i = 0; i < 5; i++) { const a = (i + 0.5) / 5 * TAU; b.add(ball(0.034, 0.034, 0.034, 7, 5).translate(Math.sin(a) * 0.15, 0.615, 0.005 + Math.cos(a) * 0.15), i % 2 ? '#ff6fd8' : '#7df9ff', 0, false); }
  }
  return b.buildPainted();
}
function star(R, depth = 0.03) {
  const s = new THREE.Shape();
  for (let i = 0; i <= 10; i++) { const a = i / 10 * TAU + Math.PI / 2, r = i % 2 ? R * 0.48 : R; i ? s.lineTo(Math.cos(a) * r, Math.sin(a) * r) : s.moveTo(Math.cos(a) * r, Math.sin(a) * r); }
  return new THREE.ExtrudeGeometry(s, { depth, bevelEnabled: false }).translate(0, 0, -depth / 2);
}

// Dandelion clock on a curved stem, held in the +X paw. Origin = the paw.
const FLUFF = new THREE.Vector3(-0.16, 0.86, -0.02);
function buildDandelion() {
  const b = new Builder();
  const curve = new THREE.QuadraticBezierCurve3(new THREE.Vector3(0.01, -0.1, 0), new THREE.Vector3(0.1, 0.55, 0), FLUFF);
  b.add(new THREE.TubeGeometry(curve, 10, 0.02, 5, false), '#6fbf3f');
  b.add(ball(0.065, 0.055, 0.065, 8, 6).translate(FLUFF.x, FLUFF.y, FLUFF.z), '#a8783f', 0, false);
  const up = new THREE.Vector3(0, 1, 0), q = new THREE.Quaternion(), n = 50;
  for (let i = 0; i < n; i++) {                 // golden-angle sphere of little parachutes
    const y = 1 - (i + 0.5) / n * 1.8, r = Math.sqrt(1 - y * y), a = i * 2.39996;
    V.set(Math.cos(a) * r, y, Math.sin(a) * r); q.setFromUnitVectors(up, V);
    const put = (g, d, col, line) => { g.translate(0, d, 0).applyQuaternion(q).translate(FLUFF.x, FLUFF.y, FLUFF.z); b.add(g, col, 0, line); };
    put(new THREE.ConeGeometry(0.008, 0.28, 3, 1, true), 0.16, '#fff7e0', false);
    put(new THREE.ConeGeometry(0.062, 0.05, 5, 1, true).rotateX(Math.PI), 0.31, i % 3 ? 'white' : '#dbe9ff', false);
  }
  return b.buildPainted();
}

function magnetRing() {
  const b = new Builder();
  for (let i = 0; i < 10; i++) {
    const a = i / 10 * TAU, g = ball(0.05, 0.022, 0.085, 6, 3);
    b.add(place(g, Math.sin(a) * 0.66, 0, Math.cos(a) * 0.66, 0, a), i % 2 ? '#ffffff' : '#ff3f6e');
  }
  return b.buildPainted();
}

// ---------- the public object ----------
export function createSquirrel() {
  const group = new THREE.Group(), spin = new THREE.Group(), pivot = new THREE.Group();   // spin: around the belly; pivot: yaw + squash
  group.name = 'findik';
  group.scale.setScalar(1.25);      // drawn a bit larger than the hitbox: about 65 px tall on a phone
  group.add(spin); spin.add(pivot);

  const uni = { uGlow: { value: 0 }, uTime: { value: 0 } };
  const { bones, inv } = buildBones(), builder = buildBody();
  const [geo, geoLine] = builder.build(true);
  const slotIds = Uint8Array.from(builder.slot, (s) => ALL.indexOf(s));
  const fur = furMaterial(uni), line = lineMaterial(0.026);
  const skeleton = new THREE.Skeleton(bones, inv), identity = new THREE.Matrix4();
  const body = new THREE.SkinnedMesh(geo, fur), hull = new THREE.SkinnedMesh(geoLine, line);
  pivot.add(bones[0]);
  for (const m of [body, hull]) { m.bind(skeleton, identity); m.frustumCulled = false; pivot.add(m); }
  const bone = (n) => bones[B[n]];
  const J = { body: bone('body'), head: bone('head'), smile: bone('smile'), open: bone('open'), scarfA: bone('scarfA'), scarfB: bone('scarfB') };
  const SIDES = [1, -1].map((s) => { const k = s > 0 ? 'R' : 'L'; return { s, arm: bone('arm' + k), leg: bone('leg' + k), ear: bone('ear' + k), eye: bone('eye' + k), pupil: bone('pupil' + k), happy: bone('happy' + k), dead: bone('dead' + k) }; });
  const tail = Array.from({ length: TAIL_N }, (_, i) => ({ b: bone('tail' + i), a: TAIL_REST[i], v: 0, s: 0, sv: 0 }));

  // extras: plain meshes, hidden unless needed
  const solid = furMaterial({ uGlow: { value: 0.25 }, uTime: uni.uTime });
  const painted = ([g, o], parent, outline = true) => {
    const m = new THREE.Mesh(g, solid); if (outline) m.add(new THREE.Mesh(o, line));
    parent.add(m); m.visible = false; return m;
  };
  const acc = {};
  for (const s of SKINS) if (s.acc) acc[s.acc] = painted(buildAccessory(s.acc), J.head);

  const dandelion = painted(buildDandelion(), pivot);
  const puff = new THREE.Mesh(new THREE.SphereGeometry(0.31, 12, 7), new THREE.MeshBasicMaterial({ color: '#ffffff', transparent: true, opacity: 0.5, depthWrite: false }));
  puff.position.copy(FLUFF); dandelion.add(puff);

  const pts = [];                                  // acorn profile, bottom tip to stalk
  for (const [r, y] of [[0, -0.17], [0.035, -0.13], [0.16, -0.075], [0.36, 0.03], [0.53, 0.2], [0.625, 0.42], [0.64, 0.65], [0.6, 0.86], [0.54, 1.0], [0.525, 1.04], [0.6, 1.045], [0.61, 1.09], [0.54, 1.19], [0.38, 1.29], [0.17, 1.35], [0.055, 1.365], [0.05, 1.46], [0, 1.47]]) pts.push(new THREE.Vector2(r, y));
  const shell = new THREE.Mesh(new THREE.LatheGeometry(pts, 20), shellMaterial());
  shell.visible = false; shell.renderOrder = 5; group.add(shell);

  const magnet = painted(magnetRing(), group, false);
  const wave = new THREE.Mesh(new THREE.TorusGeometry(1, 0.022, 3, 28).rotateX(Math.PI / 2), new THREE.MeshBasicMaterial({ color: '#ff5c86', transparent: true, depthWrite: false }));
  wave.visible = false; wave.renderOrder = 4; group.add(wave);

  const stars = new Builder();
  for (let i = 0; i < 4; i++) { const a = i / 4 * TAU; stars.add(place(star(0.1, 0.06), Math.sin(a) * 0.4, 0, Math.cos(a) * 0.4, 0, a, 0), i % 2 ? '#ffffff' : '#ffd93b'); }
  const dizzy = painted(stars.buildPainted(), J.head); dizzy.position.set(0, 0.55, 0);

  // ---- animation state (numbers only, nothing is allocated per frame) ----
  let face, side, squash, squashV, up, down, fear, fly, dead, deadT, idle, stillT, blinkT, shieldA, magA, joy, happyT, calmT, first, waveA;
  function reset() {
    face = 0; side = 1; squash = 0; squashV = 0; up = 0; down = 0; fear = 0; fly = 0; dead = false; deadT = 0; idle = 0; stillT = 0;
    blinkT = 1.5; shieldA = 0; magA = 0; joy = 0; happyT = 0; calmT = 0; waveA = 0; first = true;
    for (let i = 0; i < TAIL_N; i++) { const t = tail[i]; t.a = TAIL_REST[i]; t.v = t.s = t.sv = 0; }
    spin.position.set(0, 0, 0); spin.rotation.set(0, 0, 0); pivot.position.set(0, 0, 0);
    spin.visible = true; dizzy.visible = dandelion.visible = shell.visible = magnet.visible = wave.visible = false;
  }

  function onLand(kind) {
    const k = kind === 'mantar' ? 0.5 : kind === 'recine' ? 0.4 : kind === 'yaprak' ? 0.24 : 0.32;
    squash = -k; squashV = 0;
    if (kind === 'mantar') happyT = 0.9;
  }
  function onDeath() { dead = true; deadT = 0; }

  function setSkin(id) {
    const skin = SKINS.find((s) => s.id === id) || SKINS[0], pal = [], col = geo.attributes.color;
    for (const k of ALL) pal.push(new THREE.Color(FIXED[k] || skin.colors[k]));
    for (let i = 0; i < slotIds.length; i++) { const c = pal[slotIds[i]]; col.setXYZ(i, c.r, c.g, c.b); }
    col.needsUpdate = true;
    line.color.set(skin.colors.line);
    uni.uGlow.value = skin.glow || 0;
    for (const k in acc) acc[k].visible = k === skin.acc;
  }

  function update(p, time, dt) {
    dt = Math.min(dt, 1 / 30);
    uni.uTime.value = time;
    const vy = p.vy || 0, isDead = dead || p.alive === false, flying = p.flyT > 0 && !isDead;
    const turn = clamp(p.facing || 0, -1, 1), snap = first ? 1 : 0;
    first = false;

    // ---- blends ----
    stillT = Math.abs(vy) < 0.05 && !flying ? stillT + dt : 0;
    idle = damp(idle, stillT > 0.12 ? 1 : 0, 8, dt);
    up = damp(up, flying ? 0 : clamp(vy / 9, 0, 1), 14, dt);
    down = damp(down, flying ? 0 : clamp(-vy / 9, 0, 1), 12, dt);
    fear = damp(fear, !flying && !isDead ? clamp((-vy - 14.5) / 3, 0, 1) : 0, 12, dt);
    fly = damp(fly, flying ? 1 : 0, 10, dt);
    happyT -= dt;
    joy = damp(joy, (happyT > 0 || flying) && !isDead ? 1 : 0, 16, dt);
    calmT = Math.abs(turn) < 0.08 ? calmT + dt : 0;
    if (Math.abs(turn) > 0.15) side = Math.sign(turn);
    // At rest still a three-quarter view (~25 degrees); the head turns back to the camera.
    const want = side * Math.max(0.4, Math.min(1, Math.abs(turn)));
    face = snap ? want : damp(face, want, 11, dt);
    const yaw = face * 1.13;

    // ---- squash & stretch: a spring, plus stretch from speed ----
    squashV += (-squash * 520 - squashV * 21) * dt; squash += squashV * dt;
    const breath = idle * Math.sin(time * 3.2) * 0.022;
    const sy = clamp(1 + squash + breath + (fly > 0.5 || isDead ? 0.02 : clamp(Math.abs(vy) * 0.0085, 0, 0.17) * (1 - fear * 0.4)), 0.45, 1.3);
    pivot.scale.set(1 / Math.sqrt(sy), sy, 1 / Math.sqrt(sy));

    // ---- whole body ----
    pivot.rotation.set(-0.07 * up + 0.1 * down + fear * 0.1, yaw + fear * Math.sin(time * 17) * 0.12, 0);
    pivot.rotation.z = fly * Math.sin(time * 3.4) * 0.13 + fear * Math.sin(time * 13) * 0.12;
    group.rotation.z = isDead ? 0 : -clamp(turn, -1, 1) * 0.1 * (1 - fear);
    if (isDead) {
      deadT += dt;
      const a = deadT * 8.5 * side;                      // tumble around the belly
      spin.rotation.z = -a; spin.position.set(-Math.sin(a) * 0.45, 0.45 - Math.cos(a) * 0.45, 0);
    } else if (!dead && deadT) { deadT = 0; spin.rotation.z = 0; spin.position.set(0, 0, 0); }
    const D = isDead ? 1 : 0, wob = Math.sin(time * 22);

    J.body.rotation.x = 0.06 * down;
    // head: back toward the camera, looks up when rising, down when falling
    const look = calmT > 1.2 ? Math.sin(time * 0.9) * 0.16 : 0;
    J.head.rotation.set(-0.16 * up + 0.13 * down - fly * 0.1 - squash * 0.35, -yaw * 0.6 + look, side * (0.07 + 0.05 * idle * Math.sin(time * 1.6)) + fly * Math.sin(time * 3.4 + 1) * 0.08 + D * wob * 0.12);

    // ---- limbs ----
    waveA = damp(waveA, idle > 0.6 && Math.sin(time * 0.7) > 0.25 ? 1 : 0, 7, dt);
    const flail = Math.max(fear, D);
    for (let i = 0; i < 2; i++) {
      const L = SIDES[i], s = L.s, f = time * 24 + i * 2.2;
      let lift = 0.45 + up * 1.95 + down * 1.35 - squash * 0.9, fwd = -0.45 + (up + down) * 0.3;   // lift: 0 hangs, 3.1 straight up
      lift = lerp(lift, 0.38 + Math.sin(time * 3.2) * 0.04, idle);
      fwd = lerp(fwd, -0.75, idle);
      if (s === side) { lift = lerp(lift, 2.3 + Math.sin(time * 11) * 0.32, waveA); fwd = lerp(fwd, 0, waveA); }
      lift = lerp(lift, 2.35, fly); fwd = lerp(fwd, 0, fly);
      lift = lerp(lift, 1.9 + Math.sin(f) * 0.85, flail); fwd = lerp(fwd, Math.cos(f) * 0.6, flail);
      L.arm.rotation.set(fwd, 0, s * lift);
      L.arm.scale.y = 1 + 0.32 * clamp(lift - 1, 0, 1);
      // rising: legs trail; falling: feet reach for the landing
      let hip = up * 0.75 - down * 0.5 + (up * 0.3 * s) * (1 - fly), out = 0.1 + down * 0.3 - squash * 0.5;
      hip = lerp(hip, 0.35 + Math.sin(time * 3.4 + i * 1.4) * 0.4, fly);
      hip = lerp(hip, Math.sin(f * 0.9 + 1) * 1.0, flail);
      L.leg.rotation.set(hip, 0, s * lerp(out, 0, idle));
      L.leg.position.y = -0.03 * (up + fly) + 0.02 * down;
      // ears lag behind the speed
      L.ear.rotation.set(-0.15 * up + clamp(-vy * 0.012, -0.2, 0.25), 0, s * (-0.32 * up * 1.1 + 0.18 * down + fear * 0.1 + squash * 0.7 - 0.05) + (idle * Math.max(0, Math.sin(time * 2.3 + i * 2) - 0.93) * 3));
    }

    // ---- face ----
    blinkT -= dt;
    if (blinkT < 0) blinkT = 1.6 + 1.9 * Math.abs(Math.sin(time * 12.9898));
    const lid = blinkT < 0.13 ? Math.abs(blinkT - 0.065) / 0.065 : 1;
    const happy = joy > 0.5 && !isDead && fear < 0.4;
    const open = isDead ? 0.8 : Math.max(fear * 1.25, happy ? 0.85 : 0, up * 0.55 * (squash < -0.02 ? 0 : 1));
    for (let i = 0; i < 2; i++) {
      const L = SIDES[i], eye = isDead || happy ? 0.0001 : 1;
      const big = 1 + fear * 0.2 + up * 0.04;
      L.eye.scale.set(eye * big, eye * big * Math.max(0.1, fear > 0.3 ? 1 : lid * (1 + squash * 0.6)), eye);
      L.pupil.scale.setScalar(lerp(1, 0.42, fear)); L.pupil.scale.z = 1;
      L.pupil.position.set(fear * Math.sin(time * 31 + i) * 0.006, -fear * 0.02, 0.012);
      L.happy.scale.setScalar(happy ? 1 : 0.0001);
      L.dead.scale.setScalar(isDead ? 1 : 0.0001);
    }
    J.open.scale.set(open > 0.12 ? 0.75 + open * 0.3 : 0.0001, open > 0.12 ? 0.35 + open * 0.75 : 0.0001, open > 0.12 ? 1 : 0.0001);
    J.smile.scale.setScalar(open > 0.12 ? 0.0001 : 1);

    // ---- scarf flutters against the speed ----
    const flap = clamp(-vy * 0.11, -0.25, 2.1) * (1 - idle);
    J.scarfA.rotation.set(-0.12 - Math.max(0, flap) * 0.35, 0, -flap * 1.05 + Math.sin(time * 9) * 0.08 - 0.1);
    J.scarfB.rotation.set(0, 0, -flap * 0.3 + Math.sin(time * 9 - 1.2) * 0.22);

    // ---- tail: every joint is a spring, softer toward the tip, so the curl follows late ----
    const lean = clamp(p.vtheta || 0, -4, 4);
    const k1 = clamp(vy / 13, 0, 1) * (1 - fly), k2 = clamp(-vy / 13, 0, 1.15) * (1 - fly);
    let prev = 0;
    for (let i = 0; i < TAIL_N; i++) {
      const t = tail[i], u = i / (TAIL_N - 1);
      let goal = TAIL_REST[i] + (TAIL_UP[i] - TAIL_REST[i]) * k1 * 0.62 + (TAIL_DOWN[i] - TAIL_REST[i]) * Math.min(1, k2);
      goal += Math.sin(time * 2.6 - i * 0.7) * 0.09 * (0.4 + u) * (1 + idle) + fly * Math.sin(time * 4 - i * 0.6) * 0.2 * u + flail * Math.sin(time * 19 - i) * 0.22 * u + squash * 0.9 * (0.3 + u);
      const K = 300 - 190 * u, F = 19 - 7 * u;
      t.v += ((goal - t.a) * K - t.v * F) * dt; t.a += t.v * dt;
      const sway = Math.sin(time * 2 - i * 0.5) * 0.035;
      t.sv += ((sway - t.s) * K - t.sv * F - lean * 9 * u) * dt; t.s += t.sv * dt;
      if (snap) { t.a = goal; t.v = 0; }
      t.b.rotation.x = t.a - prev; prev = t.a;
      t.b.rotation.z = t.s * 0.6;
    }
    // Swing the tail out to the side the face looks away from, so the big head never hides it.
    J.tailYaw = damp(J.tailYaw ?? 0, side * (0.95 - 0.55 * Math.abs(face)) * (p.shield ? 0.35 : 1), snap ? 1e3 : 8, dt);
    tail[0].b.rotation.order = 'YXZ';
    tail[0].b.rotation.y = J.tailYaw;

    // ---- extras ----
    dandelion.visible = fly > 0.05;
    if (dandelion.visible) {
      dandelion.position.set(0.345, 0.545, 0.05);
      dandelion.scale.setScalar(fly); dandelion.rotation.z = Math.sin(time * 3.4 + 0.6) * 0.07;
    }
    dizzy.visible = isDead; dizzy.rotation.y = time * 6;

    shieldA = damp(shieldA, p.shield ? 1 : 0, 12, dt);
    shell.visible = shieldA > 0.03;
    if (shell.visible) {
      const s = 1.08 * (0.6 + 0.4 * shieldA) * (1 + Math.sin(time * 4) * 0.022);
      shell.scale.set(s, s * (1 + squash * 0.3), s); shell.position.y = 0.5 - 0.5 * s;
      shell.rotation.y = time * 0.5;
      shell.material.uniforms.uTime.value = time; shell.material.uniforms.uA.value = shieldA;
    }
    // the last 2 seconds of the magnet blink as a warning
    magA = damp(magA, p.magnetT > 0 && !(p.magnetT < 2 && Math.sin(time * 16) < -0.2) ? 1 : 0, 16, dt);
    magnet.visible = wave.visible = magA > 0.03 && !isDead;
    if (magnet.visible) {
      magnet.position.y = 0.36 + Math.sin(time * 3) * 0.04; magnet.rotation.set(0.24, time * 2.4, 0, 'XYZ'); magnet.scale.setScalar(magA);
      const w = 1 - (time * 0.9) % 1;                   // rings run INWARD: it pulls
      wave.position.y = 0.36; wave.rotation.x = 0.24; wave.scale.setScalar(0.45 + w * 0.8);
      wave.material.opacity = magA * Math.min(1, (1 - w) * 2.2) * 0.75;
    }
    spin.visible = !(p.invulnT > 0 && !isDead) || Math.sin(time * 42) > -0.35;
  }

  reset();
  setSkin(SKINS[0].id);
  return { group, update, onLand, onDeath, reset, setSkin };
}
