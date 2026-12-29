// Atmosphere v2: light rig with one shadow map, sky dome, and a deep painted backdrop: a landscape per season
// (valley, sea, mountains, snow village, star ocean), giant neighbour trees, floating islands, clouds, weather.
// Movement runs in vertex shaders; update() only writes uniforms (no allocation).
// Colour space here: "root" colours = sqrt(scene-linear). They mix nicely, exceed 1 for glow, and END() squares them
// before tone mapping. fromDisplay() finds the scene colour that shows up as a given hex.
import * as THREE from 'three';
import { SEASONS, SEASON_H, TAU, seasonBlend, seasonNumber, makeRng, clamp, lerp } from './config.js';
import { paint, lump, ball, lathe, taperTube, noise } from './kit.js';
import { fromDisplay } from './render.js';

// ---- per-season mood ----
// sun: [sideways angle, elevation, radius] rad · key/hemi/rim = light intensities · ray = god rays · weather type
const MOOD = {
  bahar:    { sun: [0.175, 0.23, 0.050], sunCol: '#fff6d8', glow: '#ffe3b0', glowK: 0.6,  top: '#ffffff', low: '#eeb4d8', far: '#ffe6f2', bark: '#a87862', leafA: '#ff9cc6', leafB: '#ffd3e4', stars: 0,   aurora: 0,   birds: 1,   balloon: 0.5, moon: 0, ray: 0.75, key: 3.1, hemi: 1.75, rim: 2.0, rimCol: '#ffb3d4', below: '#7fae76', type: 0 },
  yaz:      { sun: [0.18, 0.25, 0.062],  sunCol: '#fff7c0', glow: '#fff0a0', glowK: 0.75, top: '#ffffff', low: '#96d2f4', far: '#fff8d8', bark: '#8f6a48', leafA: '#4fbf55', leafB: '#a5dd55', stars: 0,   aurora: 0,   birds: 1,   balloon: 0,   moon: 0, ray: 0.9,  key: 3.3, hemi: 1.7,  rim: 2.0, rimCol: '#fff0a0', below: '#5fae7c', type: 1 },
  sonbahar: { sun: [0.17, 0.12, 0.080],  sunCol: '#ffeeb0', glow: '#ffcf70', glowK: 0.85, top: '#ffeccb', low: '#e67c5c', far: '#ffd894', bark: '#85503a', leafA: '#ff8a2a', leafB: '#ffc63e', stars: 0,   aurora: 0,   birds: 1,   balloon: 1,   moon: 0, ray: 1.0,  key: 3.2, hemi: 1.7,  rim: 2.4, rimCol: '#ff9a4a', below: '#b0684a', type: 2 },
  kis:      { sun: [0.18, 0.16, 0.044],  sunCol: '#ffffff', glow: '#eef6ff', glowK: 0.45, top: '#ffffff', low: '#8db0e4', far: '#e2f2ff', bark: '#77769a', leafA: '#eef7ff', leafB: '#b4d8f4', stars: 0.35, aurora: 1,  birds: 0,   balloon: 0,   moon: 0, ray: 0.45, key: 2.9, hemi: 1.75, rim: 2.0, rimCol: '#8fd0ff', below: '#8fa4d0', type: 3 },
  yildiz:   { sun: [0.18, 0.23, 0.078],  sunCol: '#fff4d8', glow: '#a77cf4', glowK: 0.5,  top: '#a878ea', low: '#40228a', far: '#7c44b8', bark: '#5a48a8', leafA: '#6fe6f4', leafB: '#f07ae6', stars: 1,   aurora: 0.3, birds: 0,   balloon: 0,   moon: 1, ray: 0.4,  key: 3.3, hemi: 2.7,  rim: 3.4, rimCol: '#ff8af0', below: '#5444ac', type: 4 },
};
const NUMS = ['glowK', 'stars', 'aurora', 'birds', 'balloon', 'moon', 'ray', 'key', 'hemi', 'rim'];
const COLS = ['hor', 'zen', 'fog', 'glow', 'sunCol', 'top', 'low', 'far'];     // root colours shared by the shaders
const root2 = (hex, max) => { const c = fromDisplay(hex, max); return c.setRGB(Math.sqrt(c.r), Math.sqrt(c.g), Math.sqrt(c.b), THREE.LinearSRGBColorSpace); };
const PAL = new Map(SEASONS.map((s) => { const m = MOOD[s.id]; return [s.id, {
  ...m, hor: root2(s.sky[0]), zen: root2(s.sky[1]), fog: root2(s.fog), glow: root2(m.glow), sunCol: root2(m.sunCol).multiplyScalar(1.25),
  top: root2(m.top, 0.95), low: root2(m.low), far: root2(m.far, 0.95),
  barkL: new THREE.Color(m.bark), leafAL: new THREE.Color(m.leafA), leafBL: new THREE.Color(m.leafB),
  light: new THREE.Color(s.light), ambient: new THREE.Color(s.ambient), belowL: new THREE.Color(m.below), rimL: new THREE.Color(m.rimCol),
}]; }));
const DARK = new THREE.Color(0.66, 0.56, 0.80);      // boss mood multiplies the sky by this

// ---- shared GLSL ----
const SKY_GLSL = /* glsl */`
uniform vec3 uHor, uZen, uFog, uGlow, uSunDir; uniform float uGlowK;
vec3 skyCol(vec3 d){
  float e = d.y;
  vec3 c = mix(uHor, uZen, smoothstep(-0.05, 0.38, e));
  c = mix(c, uFog, smoothstep(0.02, -0.30, e) * 0.75);
  float s = max(dot(d, uSunDir), 0.0);
  return mix(c, uGlow, clamp((pow(s, 9.0) * 0.42 + pow(s, 90.0) * 0.55) * uGlowK, 0.0, 1.0));
}`;
// c = root colour, a = coverage, solid = 1 paints over, 0 adds light
const END = (c, a = null, solid = '1.0') => /* glsl */`
  gl_FragColor = vec4(${c} * ${c}, 1.0);
  #include <tonemapping_fragment>
  #include <colorspace_fragment>
  ${a ? `gl_FragColor = vec4(gl_FragColor.rgb * (${a}), (${a}) * (${solid}));` : ''}`;
// Things live at (angle, radius, height) and repeat around and along the tree, so a few of them fill an endless sky.
// They always sit on the far side of the trunk (within half a period of it): nothing can come between camera and player.
const PLACE_GLSL = /* glsl */`
uniform float uTime, uY, uCamA, uShow;
vec3 gRad, gTan;
float far2(float ang, float period){ float opp = uCamA + 3.14159265, d = ang - opp; d -= period * floor(d / period + 0.5); return d; }
void frame(float a){ gRad = vec3(sin(a), 0.0, cos(a)); gTan = vec3(cos(a), 0.0, -sin(a)); }
vec4 place(vec4 P, float drift, float period, float H){
  float da = far2(P.x + drift, period), dy = P.z - uY; dy -= H * floor(dy / H + 0.5);
  frame(uCamA + 3.14159265 + da);
  float edge = smoothstep(0.5, 0.42, abs(da / period)) * smoothstep(0.5, 0.44, abs(dy / H)), y = uY + dy;
  return vec4(gRad.x * P.y, y, gRad.z * P.y, P.w * edge * uShow * smoothstep(5.0, 13.0, y));
}`;
const P3 = '2.0943951';     // landscapes repeat three times around

// ---- generated textures ----
const smax = (a, b, k) => { const h = Math.max(0, k - Math.abs(a - b)) / k; return Math.max(a, b) + h * h * k * 0.25; };
// Sprites modelled as smooth unions of balls. RG = normal, B = occlusion (0 = trunk wood), A = coverage.
function makeAtlas(rng) {
  const S = 192, W = S * 4, H = S * 2, data = new Uint8Array(W * H * 4), z = new Float32Array(S * S), al = new Float32Array(S * S);
  const R = (a, b) => a + rng() * (b - a);
  const balls = [];
  for (let c = 0; c < 4; c++) {        // clouds: a row of big puffs, smaller ones on top and at the ends
    const b = [], n = 5 + c % 2;
    for (let i = 0; i < n; i++) { const t = i / (n - 1) * 2 - 1, r = (0.36 - 0.2 * t * t) * R(0.85, 1.12); b.push([t * 0.66, -0.26 + r * 0.55, r, R(-0.1, 0.1)]); }
    for (let i = 0; i < 7; i++) { const t = R(-0.55, 0.55), r = R(0.11, 0.2); b.push([t, 0.04 + (0.3 - t * t * 0.7) * R(0.4, 1), r, R(0.05, 0.25)]); }
    balls.push(b);
  }
  for (const tall of [0, 1]) {         // leafy crowns
    const b = []; for (let i = 0; i < 15; i++) { const a = i * 2.4, d = Math.sqrt(i / 15) * 0.5; b.push([Math.cos(a) * d * (tall ? 0.72 : 1.15), 0.28 + Math.sin(a) * d * (tall ? 1.05 : 0.72), R(0.2, 0.29), 0.3 - d * 0.5]); }
    balls.push(b);
  }
  balls.push(null, [[0, -0.55, 0.42, 0], [-0.42, -0.68, 0.3, 0], [0.45, -0.66, 0.32, 0.1], [0.1, -0.3, 0.26, 0.1]]);   // pine, bush
  for (let c = 0; c < 8; c++) {
    const ox = (c % 4) * S, oy = c < 4 ? 0 : S, seed = c * 7.3, list = balls[c], tree = c >= 4;
    for (let j = 0; j < S; j++) for (let i = 0; i < S; i++) {
      const x = (i + 0.5) / S * 2 - 1, y = (j + 0.5) / S * 2 - 1, k = j * S + i;
      const w = noise(x * 5 + seed, y * 5, seed) * 0.6 + noise(x * 11 + seed, y * 11, 3) * 0.4;
      let h = -1, e = -1;
      if (list) for (const [bx, by, br, bz] of list) {
        let dy = y - by; if (c < 4 && dy < 0) dy *= 1.7;       // flatter cloud bellies
        const d = Math.hypot(x - bx, dy) - w * (tree ? 0.05 : 0.035); if (d > br + 0.12) continue;
        e = e < -0.9 ? br - d : smax(e, br - d, 0.09);
        if (d < br) { const q = bz + Math.sqrt(br * br - d * d); h = h < -0.9 ? q : smax(h, q, 0.07); }
      } else {                                                 // pine: four drooping skirts
        for (let s = 0; s < 4; s++) { const y1 = 0.95 - s * 0.36, y0 = y1 - 0.62, t = (y1 - y) / (y1 - y0); if (t < 0) continue; const half = (0.12 + s * 0.13) * Math.pow(Math.min(1, t), 0.8) * (1 + w * 0.2), q = half - Math.abs(x), under = (y - y0 + Math.abs(x) * 0.25) * 1.2, ed = Math.min(q, under); if (ed > e) { e = ed; h = Math.sqrt(Math.max(0, half * half - x * x)) * 0.9 + t * 0.12 + (3 - s) * 0.02; } }
      }
      z[k] = h < -0.9 ? 0 : h + w * 0.035; al[k] = clamp(e / (tree ? 0.03 : 0.075) + (tree ? 0.4 : 0.2), 0, 1);
      if (tree && c < 7 && al[k] < 0.5) {                       // trunk under the crown
        const half = 0.05 + 0.05 * Math.pow(clamp(-y - 0.55, 0, 1), 1) + (y > -0.1 ? -0.02 : 0);
        if (y < (c === 6 ? -0.5 : 0.1) && Math.abs(x) < half + 0.02) { al[k] = clamp((half - Math.abs(x)) / 0.02 + 0.5, 0, 1); z[k] = -9; }
      }
    }
    for (let j = 0; j < S; j++) for (let i = 0; i < S; i++) {
      const k = j * S + i, o = ((oy + j) * W + ox + i) * 4, wood = z[k] < -8;
      const at = (a, b) => { const q = z[clamp(b, 0, S - 1) * S + clamp(a, 0, S - 1)]; return q < -8 ? 0 : q; };
      let nx = (at(i - 2, j) - at(i + 2, j)) * S / 8, ny = (at(i, j - 2) - at(i, j + 2)) * S / 8;
      if (wood) { nx = ((i / S * 2 - 1) / 0.08); ny = 0; }
      const l = Math.hypot(nx, ny, 1);
      // creases sit lower than the blurred surroundings
      const cr = wood ? 0 : clamp(1 - (0.25 * (at(i - 9, j) + at(i + 9, j) + at(i, j - 9) + at(i, j + 9)) - at(i, j)) * 5, 0, 1);
      data[o] = (nx / l * 0.5 + 0.5) * 255; data[o + 1] = (ny / l * 0.5 + 0.5) * 255; data[o + 2] = wood ? 0 : 70 + cr * 185; data[o + 3] = al[k] * al[k] * (3 - 2 * al[k]) * 255;
      if (al[k] <= 0) { data[o] = 128; data[o + 1] = 160; data[o + 2] = 200; }
    }
  }
  const t = new THREE.DataTexture(data, W, H, THREE.RGBAFormat);
  t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.needsUpdate = true;
  return t;
}
// Tiling helper texture: R soft noise, G finer noise, BA = cloud bank strip (height at x, bump) along the first rows
function makeNoise() {
  const S = 128, data = new Uint8Array(S * S * 4);
  const tile = (x, y, f, s) => { const X = x / S * TAU, Y = y / S * TAU, k = f / TAU; return noise(Math.cos(X) * k + s, Math.sin(X) * k + Math.cos(Y) * k, Math.sin(Y) * k + s); };
  for (let j = 0; j < S; j++) for (let i = 0; i < S; i++) {
    const o = (j * S + i) * 4;
    data[o] = 127 + 127 * clamp(tile(i, j, 9, 1) * 0.75 + tile(i, j, 20, 5) * 0.4, -1, 1);
    data[o + 1] = 127 + 127 * clamp(tile(i, j, 26, 9) * 0.7 + tile(i, j, 52, 13) * 0.45, -1, 1);
    data[o + 2] = 127 + 127 * clamp(tile(i, j, 14, 21) * 1.2, -1, 1); data[o + 3] = 255;
  }
  const t = new THREE.DataTexture(data, S, S, THREE.RGBAFormat);
  t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = t.minFilter = THREE.LinearFilter; t.needsUpdate = true;
  return t;
}

// ---- actors: many painted models merged into one mesh; each vertex knows its model's anchor and motion ----
// at = [angle, radius, height, scale]; kind: 0 still, 1 turns about pivot z, 2 boat, 3 whale, 4 floats, 5 waterfall (floats), 6 planet, 7 sways
// tint: 0 own colour, 1 bark, 2 leafA, 3 leafB; glow > 0 = shines by itself; ry turns the model
function actors() {
  const pos = [], nor = [], col = [], aPos = [], aMot = [], aPiv = [], idx = [], M = new THREE.Matrix4();
  return {
    add(g, at, { kind = 0, phase = 0, glow = 0, tint = 0, piv = [0, 0, 0], ry = 0 } = {}) {
      if (ry) g.applyMatrix4(M.makeRotationY(ry));
      const n = g.attributes.position.count, base = pos.length / 3;
      for (let i = 0; i < n * 3; i++) { pos.push(g.attributes.position.array[i]); nor.push(g.attributes.normal.array[i]); col.push(g.attributes.color ? g.attributes.color.array[i] : 1); }
      for (let i = 0; i < n; i++) { aPos.push(at[0], at[1], at[2], at[3] ?? 1); aMot.push(kind, phase, glow, tint); aPiv.push(...piv); }
      if (g.index) for (let i = 0; i < g.index.count; i++) idx.push(g.index.getX(i) + base); else for (let i = 0; i < n; i++) idx.push(i + base);
      g.dispose();
      return this;
    },
    build() {
      const g = new THREE.BufferGeometry(), f = (name, a, k) => g.setAttribute(name, new THREE.Float32BufferAttribute(a, k));
      f('position', pos, 3); f('normal', nor, 3); f('color', col, 3); f('aPos', aPos, 4); f('aMot', aMot, 4); f('aPiv', aPiv, 3); g.setIndex(idx);
      return g;
    },
  };
}
// Rounded box
function rbox(w, h, d, r = 0.1, seg = 3) {
  const g = new THREE.BoxGeometry(w, h, d, seg, seg, seg), p = g.attributes.position, v = new THREE.Vector3(), q = new THREE.Vector3(), n = [], a = w / 2 - r, b = h / 2 - r, c = d / 2 - r;
  for (let i = 0; i < p.count; i++) {
    v.fromBufferAttribute(p, i); q.set(clamp(v.x, -a, a), clamp(v.y, -b, b), clamp(v.z, -c, c)); v.sub(q);
    if (v.lengthSq() > 1e-9) v.normalize(); q.addScaledVector(v, r); p.setXYZ(i, q.x, q.y, q.z); n.push(v.x, v.y, v.z);
  }
  g.setAttribute('normal', new THREE.Float32BufferAttribute(n, 3));
  return g;
}
const move = (g, x, y, z) => g.translate(x, y, z);
const disc = (r, x, y, z, seg = 10, sy = 1) => new THREE.CircleGeometry(r, seg).scale(1, sy, 1).rotateY(Math.PI).translate(x, y, z);     // faces the tree
const GLOW = '#ffc45a';

// ---- landscape shapes (angle is periodic, three times around) ----
const HILL = {
  bahar(a, r) { const c = Math.cos(a * 3), s = Math.sin(a * 3), k = clamp((r - 22) / 40, 0, 1); return -5.2 + k * k * 9 + k * (noise(c * 1.6 + 5, s * 1.6, r * 0.05) * 6 + noise(c * 3, s * 3 + 9, r * 0.12) * 2.4); },
  yaz() { return 0; },
  sonbahar(a, r) { const c = Math.cos(a * 3), s = Math.sin(a * 3), k = clamp((r - 34) / 34, 0, 1), n = 1 - Math.abs(noise(c * 1.9 + 2, s * 1.9, r * 0.045)), m = 1 - Math.abs(noise(c * 4.2, s * 4.2 + 4, r * 0.1)); return noise(c * 2, s * 2, r * 0.08) * 2 + k * (n * n * 20 + m * m * 7 - 6); },
  kis(a, r) { const c = Math.cos(a * 3), s = Math.sin(a * 3), k = clamp((r - 30) / 40, 0, 1); return Math.max(-0.6, noise(c * 1.8 + 8, s * 1.8, r * 0.06) * 3.2 + noise(c * 4, s * 4, r * 0.14) * 0.9) + k * k * (9 + noise(c * 2.4, s * 2.4 + 3, r * 0.05) * 8); },
};

export function createSky(scene, camera) {
  const rng = makeRng(20240611), rand = (a, b) => a + rng() * (b - a);
  const root = new THREE.Group(); root.name = 'sky';
  scene.add(root);
  const atlas = makeAtlas(rng), grain = makeNoise();

  // One set of uniforms shared by every material here.
  const col = () => ({ value: new THREE.Color() }), num = (value = 0) => ({ value });
  const U = {
    uTime: num(), uY: num(), uCamA: num(), uPx: num(844), uAtlas: { value: atlas }, uGrain: { value: grain },
    uHor: col(), uZen: col(), uFog: col(), uGlow: col(), uSunCol: col(), uTop: col(), uLow: col(), uFar: col(),
    uBark: col(), uLeafA: col(), uLeafB: col(), uKeyC: col(), uRimC: col(),
    uSunDir: { value: new THREE.Vector3(0, 0.3, -1) }, uGlowK: num(), uSunR: num(0.05), uMoon: num(), uRay: num(), uDim: num(1),
    uBank: num(), uFade: num(), uBase: num(), uStars: num(), uAurora: num(), uTypeA: num(), uTypeB: num(), uMix: num(),
  };
  const NAME = { hor: U.uHor, zen: U.uZen, fog: U.uFog, glow: U.uGlow, sunCol: U.uSunCol, top: U.uTop, low: U.uLow, far: U.uFar };
  const shader = (vertexShader, fragmentShader, extra = {}, own = {}) =>
    new THREE.ShaderMaterial({ uniforms: { ...U, ...own }, vertexShader, fragmentShader, ...extra });
  const both = { side: THREE.DoubleSide };
  const glow = { transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneMinusSrcAlphaFactor };
  // Our see-through layers use negative orders: they lie behind every other module's glows.
  const add = (obj, order = 0) => { obj.frustumCulled = false; obj.renderOrder = order; root.add(obj); return obj; };
  const instanced = (geo, list) => {     // list of [angle, radius, height, scale]
    const g = geo.isInstancedBufferGeometry ? geo : new THREE.InstancedBufferGeometry().copy(geo);
    g.setAttribute('aPos', new THREE.InstancedBufferAttribute(new Float32Array(list.flat()), 4));
    g.setAttribute('aRnd', new THREE.InstancedBufferAttribute(new Float32Array(list.length * 4).map(() => rng()), 4));
    g.instanceCount = list.length;
    return g;
  };

  // ---- lights, shadow, fog ----
  const hemi = new THREE.HemisphereLight(0xffffff, 0xffffff, 1.7);
  const key = new THREE.DirectionalLight(0xffffff, 3), rim = new THREE.DirectionalLight(0xffffff, 2);
  root.add(hemi, key, key.target, rim);
  scene.userData.keyLight = key;           // render.js switches its shadow on and off
  const KEY_EL = 0.72, KEY_AZ = 0.55, SH_W = 6.4, SH_H = 12.2;      // the box covers radius 5.5 and about 20 units of height
  {
    const c = key.shadow.camera; c.left = -SH_W; c.right = SH_W; c.top = SH_H; c.bottom = -SH_H; c.near = 4; c.far = 46; c.updateProjectionMatrix();
    key.shadow.mapSize.set(1024, 2048); key.shadow.bias = -0.0006; key.shadow.normalBias = 0.035; key.shadow.radius = 2.5; key.shadow.intensity = 0.82;
  }
  scene.fog = new THREE.Fog(0xffffff, 19, 45);

  // ---- dome: gradient, sun or moon, nebula, cloud banks at the horizon. Drawn after the opaque things to save fill. ----
  add(new THREE.Mesh(new THREE.SphereGeometry(1, 24, 16), shader(/* glsl */`
    varying vec3 vD;
    void main(){ vD = position; vec4 p = projectionMatrix * vec4(mat3(viewMatrix) * position, 1.0); gl_Position = p.xyww; gl_Position.z *= 0.99999; }`,
  /* glsl */`
    ${SKY_GLSL}
    uniform sampler2D uAtlas, uGrain; uniform vec3 uSunCol, uTop, uLow, uFar; uniform float uSunR, uMoon, uBank, uTime, uDim, uStars;
    varying vec3 vD;
    // one row of overlapping cloud sprites; returns root colour + coverage
    vec4 bank(float a, float e, float n, float w, float shift, float t){
      float x = a / 6.2831853 * n + shift + t; vec4 o = vec4(0.0);
      for (int k = 0; k < 2; k++) {
        float X = x + float(k) * 0.5, id = mod(floor(X), n) + float(k) * 17.0, h = fract(sin(id * 12.99 + shift * 7.0) * 4375.85);
        vec2 q = vec2(fract(X), (e / w) + 0.40 - h * 0.22); if (h > 0.5) q.x = 1.0 - q.x;
        if (q.y > 0.98) continue; q.y = max(q.y, 0.30);
        vec4 s = texture2D(uAtlas, vec2((mod(floor(h * 40.0), 4.0) + clamp(q.x, 0.01, 0.99)) * 0.25, q.y * 0.5));
        float lit = 0.5 + 0.5 * (s.g * 2.0 - 1.0); vec3 c = mix(uLow, uTop, lit * (0.35 + 0.65 * s.b));
        c = mix(c, uFog, smoothstep(0.0, -w * 1.1, e + 0.02) * 0.85);
        o = mix(o, vec4(c, 1.0), s.a);
      }
      return o;
    }
    void main(){
      vec3 d = normalize(vD); float a = atan(d.x, d.z);
      vec3 c = skyCol(d);
      if (uStars > 0.45) {                 // nebula
        vec2 p = vec2(a * 1.9098593, d.y * 1.6); float n = texture2D(uGrain, p * 0.5 + vec2(0.0, uTime * 0.0006)).r, m = texture2D(uGrain, p * 0.5 + vec2(0.37, 0.61) + n * 0.12).b;
        float k = smoothstep(0.45, 1.0, uStars) * uDim;
        c += (vec3(0.42, 0.10, 0.50) * smoothstep(0.45, 0.95, n) + vec3(0.02, 0.26, 0.42) * smoothstep(0.5, 0.95, m)) * k * 0.9;
        c += vec3(0.5, 0.3, 0.4) * pow(smoothstep(0.35, 0.9, n * m * 2.2), 2.0) * k * 0.35;
      }
      vec3 r = normalize(cross(uSunDir, vec3(0.0,1.0,0.0))), u = cross(r, uSunDir);
      vec2 q = vec2(dot(d, r), dot(d, u)) / uSunR;
      float l = dot(d, uSunDir) > 0.0 ? length(q) : 9.0;
      c = mix(c, uSunCol, smoothstep(2.6, 0.9, l) * 0.22 + smoothstep(5.0, 1.0, l) * 0.12);
      float cr = smoothstep(0.32, 0.22, length(q - vec2(-0.32, 0.28))) + smoothstep(0.22, 0.13, length(q - vec2(0.36, -0.12))) + smoothstep(0.17, 0.09, length(q - vec2(-0.12, -0.48))) + smoothstep(0.15, 0.08, length(q - vec2(0.25, 0.52)));
      vec3 sd = mix(uSunCol, uSunCol * vec3(0.74, 0.70, 0.88), uMoon * min(cr, 1.0) * 0.8);
      sd *= 1.0 - uMoon * (0.12 + 0.30 * smoothstep(0.2, 1.3, length(q - vec2(0.45, 0.4))));
      c = mix(c, sd, smoothstep(1.0, 0.92, l));
      if (uBank > 0.001 && d.y < 0.20) {
        float e = d.y;
        vec4 b = bank(a, e + 0.02, 13.0, 0.30, 0.3, uTime * 0.0008); c = mix(c, mix(b.rgb, skyCol(d), 0.55), b.a * uBank);
        b = bank(a, e + 0.13, 10.0, 0.40, 4.6, uTime * 0.0013); c = mix(c, mix(b.rgb, skyCol(d), 0.38), b.a * uBank);
        b = bank(a, e + 0.29, 8.0, 0.50, 8.1, uTime * 0.0020); c = mix(c, mix(b.rgb, skyCol(d), 0.22), b.a * uBank);
      }
      ${END('c')}
      gl_FragColor.rgb += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
    }`, { side: THREE.BackSide, depthWrite: false })), 1000);

  // ---- lighting of the painted backdrop, shared by landscape and actors ----
  const LIT = /* glsl */`
    ${SKY_GLSL}
    uniform vec3 uTop, uLow, uSunCol, uKeyC, uRimC; uniform float uCamA, uDim, uFade;
    vec3 lit(vec3 alb, vec3 n, vec3 v){          // linear albedo -> root colour
      vec3 k = normalize(vec3(sin(uCamA + 0.6), 0.95, cos(uCamA + 0.6)));
      vec3 amb = mix(uLow * uLow * 0.55 + 0.05, uTop * uTop * 0.62, n.y * 0.5 + 0.5);
      float w = max(0.0, (dot(n, k) + 0.25) / 1.25), f = pow(1.0 - max(dot(n, -v), 0.0), 3.0);
      return sqrt(max(alb * (amb + uKeyC * w * uDim) + uRimC * f * (0.25 + 0.75 * max(dot(n, uSunDir), 0.0)) * 0.5 * uDim, 0.0));
    }
    vec3 haze(vec3 c, vec3 v, float dist, float start, float k){ return mix(c, skyCol(v), clamp(max(1.0 - exp(-max(dist - start, 0.0) * k), uFade), 0.0, 1.0)); }`;

  // ---- landscapes ----
  const LAND_AT = [13, 17, 21, 25, 29, 34, 39, 45, 51, 58, 66, 75, 86, 100];
  const landUni = { uKind: num() };
  const landMat = shader(/* glsl */`
    uniform float uBase; varying vec3 vW, vN; varying float vH;
    void main(){ vH = position.y; vW = position + vec3(0.0, uBase, 0.0); vN = normal; gl_Position = projectionMatrix * viewMatrix * vec4(vW, 1.0); }`,
  /* glsl */`
    ${LIT} uniform sampler2D uGrain; uniform float uKind, uTime; varying vec3 vW, vN; varying float vH;
    void main(){
      vec3 v = vW - cameraPosition; float dist = length(v); v /= dist;
      vec3 n = normalize(vN), alb; vec2 p = vW.xz; float r = length(p), a = atan(p.x, p.y);
      vec4 g = texture2D(uGrain, p * 0.022), f = texture2D(uGrain, p * 0.09); float add = 0.0;
      if (uKind < 0.5) {                          // spring valley: meadows, flower fields, a river
        alb = mix(vec3(0.20, 0.50, 0.10), vec3(0.42, 0.68, 0.16), g.r); alb *= 0.82 + 0.36 * f.g;
        float fl = smoothstep(0.62, 0.70, g.b) * smoothstep(0.5, 0.62, f.r); alb = mix(alb, vec3(0.95, 0.36, 0.58), fl * 0.8);
        float c = abs(mod(a - 0.55 + sin(r * 0.11) * 0.13 + 1.0471976, 2.0943951) - 1.0471976) * r, w = 1.1 + r * 0.02;
        float riv = smoothstep(w + 0.3, w - 0.1, c) * smoothstep(21.0, 24.0, r);
        alb = mix(alb, vec3(0.70, 0.66, 0.42), smoothstep(w + 1.0, w + 0.2, c) * smoothstep(21.0, 24.0, r) * 0.8);
        float fw = texture2D(uGrain, p * 0.12 + vec2(uTime * 0.02, uTime * 0.035)).g; alb = mix(alb, mix(vec3(0.12, 0.48, 0.72), vec3(0.62, 0.90, 1.0), smoothstep(0.5, 0.8, fw)), riv);
      } else if (uKind < 1.5) {                   // summer sea
        float w1 = texture2D(uGrain, p * 0.05 + vec2(uTime * 0.010, uTime * 0.006)).g, w2 = texture2D(uGrain, p * 0.083 - vec2(uTime * 0.008, -uTime * 0.011)).g;
        float w = w1 + w2 - 1.0; alb = mix(vec3(0.03, 0.50, 0.58), vec3(0.01, 0.20, 0.46), smoothstep(24.0, 70.0, r + g.r * 14.0));
        alb = mix(alb, vec3(0.10, 0.68, 0.66), smoothstep(0.15, 0.55, w)); n = normalize(vec3(w * 0.7, 1.0, w * 0.5));
        float sp = smoothstep(0.42, 0.62, w); vec2 s2 = normalize(v.xz), sd = normalize(uSunDir.xz);
        add = sp * (0.12 + 1.1 * pow(max(dot(s2, sd), 0.0), 60.0)); alb = mix(alb, vec3(0.9), smoothstep(0.52, 0.66, w) * 0.5);
      } else if (uKind < 2.5) {                   // autumn mountains
        float h = vH + (f.g - 0.5) * 4.0; vec3 fo = mix(vec3(0.80, 0.24, 0.05), vec3(0.92, 0.55, 0.10), g.r); fo = mix(fo, vec3(0.55, 0.10, 0.06), smoothstep(0.55, 0.7, f.r) * 0.7);
        alb = mix(vec3(0.62, 0.48, 0.14), fo, smoothstep(0.35, 0.6, f.b)); alb *= 0.75 + 0.5 * f.g;
        alb = mix(alb, vec3(0.36, 0.23, 0.27) * (0.7 + 0.6 * f.g), smoothstep(7.0, 12.0, h) * smoothstep(1.0, 0.62, n.y * 0.9));
        alb = mix(alb, vec3(0.40, 0.27, 0.30), smoothstep(11.0, 15.0, h)); alb = mix(alb, vec3(1.0, 0.90, 0.80), smoothstep(16.5, 18.5, h));
      } else {                                    // winter: snow fields and a frozen lake
        alb = mix(vec3(0.72, 0.82, 0.96), vec3(0.95, 0.97, 1.0), g.r * 0.6 + n.y * 0.4); alb *= 0.93 + 0.1 * f.g;
        float ice = smoothstep(-0.35, -0.55, vH); float ck = smoothstep(0.04, 0.0, abs(f.r - 0.5)) + smoothstep(0.03, 0.0, abs(g.b - 0.5));
        alb = mix(alb, mix(vec3(0.34, 0.66, 0.86), vec3(0.85, 0.95, 1.0), clamp(ck, 0.0, 1.0) * 0.7), ice);
        add = step(0.985, fract(sin(dot(floor(p * 6.0), vec2(12.9, 78.2))) * 4375.5)) * 0.18 * (0.5 + 0.5 * sin(uTime * 2.0 + p.x * 9.0));
      }
      vec3 c = lit(alb, n, v) + add * uSunCol * uDim;
      c = haze(c, v, dist, 20.0, 0.021); c = mix(c, skyCol(v), smoothstep(72.0, 98.0, r));
      ${END('c')}
    }`, both, landUni);
  const landGeo = SEASONS.map(({ id }) => {
    const fn = HILL[id]; if (!fn) return null;
    const SEG = 96, p = [], n = [], idx = [], v = new THREE.Vector3(), e = 0.4;
    LAND_AT.forEach((r, j) => { for (let i = 0; i <= SEG; i++) {
      const a = i / SEG * TAU, s = Math.sin(a), c = Math.cos(a), y = fn(a, r), dr = (fn(a, r + e) - fn(a, r - e)) / (2 * e), da = (fn(a + 0.01, r) - fn(a - 0.01, r)) / (0.02 * r);
      p.push(s * r, y, c * r); v.set(-dr * s - da * c, 1, -dr * c + da * s).normalize(); n.push(v.x, v.y, v.z);
      if (j && i < SEG) { const A = (j - 1) * (SEG + 1) + i, C = A + SEG + 1; idx.push(A, C, A + 1, A + 1, C, C + 1); }
    } });
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(n, 3)); g.setIndex(idx);
    return g;
  });
  const land = add(new THREE.Mesh(landGeo[0], landMat));

  // ---- forests: camera-facing sprites with real normals, so they are lit like round models ----
  const spriteQuad = new THREE.PlaneGeometry(2, 2);
  const SPRITE_FRAG = (paintIt) => /* glsl */`
    ${LIT} uniform sampler2D uAtlas; uniform vec3 uBark, uLeafA, uLeafB, uFar; varying vec2 vT; varying vec4 vI; varying vec3 vW;
    void main(){
      vec4 s = texture2D(uAtlas, vT); if (s.a < 0.01) discard;
      vec3 v = vW - cameraPosition; float dist = length(v); v /= dist;
      vec3 m = vec3(s.rg * 2.0 - 1.0, 0.0); m.z = sqrt(max(0.05, 1.0 - dot(m.xy, m.xy))); m.x *= vI.w;
      vec3 n = normalize(vec3(cos(uCamA), 0.0, -sin(uCamA)) * m.x + vec3(0.0, m.y, 0.0) + vec3(sin(uCamA), 0.0, cos(uCamA)) * m.z), c;
      ${paintIt}
    }`;
  const forestGeo = SEASONS.map(({ id }) => {
    const cells = { bahar: [4, 4, 5, 4, 7], sonbahar: [4, 5, 4, 6, 5], kis: [6, 6, 6, 4, 6] }[id]; if (!cells) return null;
    const list = [], cell = [];
    for (let i = 0; i < 230; i++) {
      const a = rng() * TAU / 3, r = 23 + 48 * Math.pow(rng(), 0.85), h = HILL[id](a, r);
      if (noise(Math.cos(a * 3) * 3 + 2, Math.sin(a * 3) * 3, r * 0.12) < -0.12) continue;
      if (id === 'sonbahar' && h > 13) continue; if (id === 'kis' && h < -0.3) continue;
      if (id === 'bahar') { const m = TAU / 3, d = Math.abs(((a - 0.55 + Math.sin(r * 0.11) * 0.13 + m * 1.5) % m) - m / 2) * r; if (d < 3) continue; }
      list.push([a, r, h, rand(1.7, 2.7) * (1 + r * 0.008)]);
    }
    list.sort((p, q) => q[1] - p[1]);
    for (const l of list) { const k = cells[Math.floor(rng() * cells.length)]; cell.push(k); if (k === 7) l[3] *= 0.6; }
    const g = instanced(spriteQuad, list); g.setAttribute('aCell', new THREE.InstancedBufferAttribute(new Float32Array(cell), 1));
    return g;
  });
  const forest = add(new THREE.Mesh(forestGeo[0], shader(/* glsl */`
    attribute vec4 aPos, aRnd; attribute float aCell; uniform float uTime, uCamA, uBase; varying vec2 vT; varying vec4 vI; varying vec3 vW;
    void main(){
      float d = aPos.x - uCamA - 3.14159265; d -= ${P3} * floor(d / ${P3} + 0.5); float a = uCamA + 3.14159265 + d, flip = aRnd.x < 0.5 ? -1.0 : 1.0;
      vec2 p = position.xy * aPos.w; p.y += aPos.w * 0.93; p.x += sin(uTime * 1.1 + aRnd.y * 6.3) * 0.02 * p.y;
      vW = vec3(sin(a) * aPos.y, aPos.z + uBase, cos(a) * aPos.y) + vec3(cos(uCamA), 0.0, -sin(uCamA)) * p.x + vec3(0.0, p.y, 0.0);
      vT = vec2((aCell - 4.0 + (position.x * flip * 0.99 + 1.0) * 0.5) * 0.25, 0.5 + (position.y * 0.99 + 1.0) * 0.25); vI = vec4(aRnd.z, aRnd.w, aCell, flip);
      gl_Position = projectionMatrix * viewMatrix * vec4(vW, 1.0);
    }`, SPRITE_FRAG(/* glsl */`
      vec3 leaf = vI.x < 0.45 ? uLeafA : vI.x < 0.8 ? uLeafB : mix(uLeafA, vec3(0.30, 0.55, 0.14), 0.75 * (1.0 - uKind * 0.0));
      if (uKind > 1.5) leaf = vI.x < 0.8 ? leaf : vec3(0.62, 0.10, 0.06);
      if (uKind > 2.5) leaf = mix(vec3(0.10, 0.27, 0.34), vec3(0.92, 0.96, 1.0), smoothstep(0.0, 0.45, m.y + (s.b - 0.6) * 0.5));
      leaf *= 0.85 + 0.3 * vI.y; vec3 alb = s.b < 0.12 ? uBark * 0.7 : leaf * mix(0.42, 1.08, smoothstep(0.27, 1.0, s.b));
      c = haze(lit(alb, n, v), v, dist, 20.0, 0.021);
      ${END('c', 's.a')}`).replace('uniform sampler2D uAtlas;', 'uniform sampler2D uAtlas; uniform float uKind;'), glow, landUni)), -15);

  // ---- actor shader ----
  const actorMat = (ground, period, H, show) => shader(/* glsl */`
    attribute vec3 color, aPiv; attribute vec4 aPos, aMot; uniform float uBase; varying vec3 vC, vN, vW, vL; varying vec4 vM;
    ${PLACE_GLSL}
    void main(){
      vec3 p = position, n = normal; float k = aMot.x, t = uTime, f = aMot.y; vec4 o; vL = position;
      ${ground ? /* glsl */`{ float da = far2(aPos.x + (k > 1.5 && k < 2.5 ? t * 0.006 : 0.0), ${period}); frame(uCamA + 3.14159265 + da); o = vec4(gRad.x * aPos.y, aPos.z + uBase, gRad.z * aPos.y, aPos.w * uShow); }`
        : H ? `o = place(aPos, k > 2.5 && k < 3.5 ? t * 0.02 : k > 3.5 ? t * 0.004 : 0.0, ${period}, ${H});`
          : /* glsl */`{ float da = far2(aPos.x, ${period}), dy = aPos.z - uY; dy -= 80.0 * floor(dy / 80.0 + 0.5); frame(uCamA + 3.14159265 + da); o = vec4(gRad.x * aPos.y, uY + dy, gRad.z * aPos.y, aPos.w * uShow); }`}
      if (k > 0.5 && k < 1.5) { float a = t * 0.55 + f, c = cos(a), s = sin(a); p -= aPiv; p.xy = mat2(c, s, -s, c) * p.xy; n.xy = mat2(c, s, -s, c) * n.xy; p += aPiv; }
      else if (k > 1.5 && k < 2.5) { float a = sin(t * 1.1 + f) * 0.07, c = cos(a), s = sin(a); p.xy = mat2(c, s, -s, c) * p.xy; n.xy = mat2(c, s, -s, c) * n.xy; p.y += sin(t * 1.4 + f) * 0.06; }
      else if (k > 2.5 && k < 3.5) { float w = smoothstep(1.5, -5.0, p.x); p.y += sin(p.x * 0.55 + t * 1.3 + f) * (0.12 + w * 0.75); if (abs(p.z) > 0.9 && p.x > -3.0) p.y += sin(t * 1.3 + f) * (abs(p.z) - 0.9) * 0.5; o.y += sin(t * 0.35 + f) * 1.4; }
      else if (k > 3.5 && k < 5.5) o.y += sin(t * 0.45 + f) * 0.5;
      else if (k > 6.5) p.x += sin(t * 0.9 + f + p.y * 0.2) * 0.03 * p.y;
      p *= o.w; vW = o.xyz + gTan * p.x + gRad * p.z + vec3(0.0, p.y, 0.0);
      vN = gTan * n.x + gRad * n.z + vec3(0.0, n.y, 0.0); vC = color; vM = aMot;
      gl_Position = projectionMatrix * viewMatrix * vec4(vW, 1.0);
    }`, /* glsl */`
    ${LIT} uniform sampler2D uGrain; uniform vec3 uBark, uLeafA, uLeafB; uniform float uTime; varying vec3 vC, vN, vW, vL; varying vec4 vM;
    void main(){
      vec3 v = vW - cameraPosition; float dist = length(v); v /= dist;
      vec3 n = normalize(vN), c, alb = vC; if (dot(n, v) > 0.0 && vM.x < 5.5) n = -n;
      float g = texture2D(uGrain, vL.xy * 0.13 + vL.z * 0.07).g;
      if (vM.w > 2.5) alb *= uLeafB * (0.8 + 0.4 * g); else if (vM.w > 1.5) alb *= uLeafA * (0.8 + 0.4 * g);
      else if (vM.w > 0.5) { float b = texture2D(uGrain, vec2(atan(vL.x, vL.z) * 0.9549, vL.y * 0.05)).g; alb *= uBark * (0.62 + 0.75 * b); }
      if (vM.x > 4.5 && vM.x < 5.5) {                  // waterfall streaks
        float w = texture2D(uGrain, vec2(vL.x * 0.55 + vL.z * 0.3, vL.y * 0.05 + uTime * 0.16)).g; alb = mix(vec3(0.35, 0.72, 0.95), vec3(1.0), smoothstep(0.35, 0.65, w));
        c = sqrt(alb * 0.85) * uDim; c = mix(c, skyCol(v), smoothstep(-3.0, -9.0, vL.y)); c = haze(c, v, dist, 20.0, 0.020);
      } else if (vM.x > 5.5 && vM.x < 6.5) {           // planet bands
        float b = texture2D(uGrain, vec2(vL.x * 0.05 + vM.y, vL.y * 0.22 + vM.y)).r + 0.25 * sin(vL.y * 5.0 + vM.y * 9.0); alb = mix(alb, alb.brg * 0.55 + alb * 0.45, smoothstep(0.35, 0.75, b));
        c = haze(lit(alb, n, v), v, dist, 24.0, 0.010);
      } else if (vM.z > 0.0) { c = sqrt(vC) * vM.z; c = haze(c, v, dist, 24.0, 0.016); }
      else c = haze(lit(alb, n, v), v, dist, 20.0, ${ground ? '0.019' : H ? '0.016' : '0.026'});
      ${END('c')}
    }`, both, { uShow: show });

  // ---- model shop ----
  const house = (A, at, wall, roof, { snow = false, w = 1.6, h = 1.2, ry = 0, kind = 0, phase = 0 } = {}) => {
    const o = { ry, kind, phase }, body = paint(move(rbox(w, h, 1.3, 0.12), 0, h / 2, 0), '#8f6d58', wall);
    const cone = (k, y, th) => { const g = rbox(w * k, th, 1.3 * k, 0.1, 4), p = g.attributes.position; for (let i = 0; i < p.count; i++) { const t = (p.getY(i) + th / 2) / th; p.setZ(i, p.getZ(i) * (1 - 0.88 * t)); } g.computeVertexNormals(); return move(g, 0, y, 0); };
    A.add(body, at, o).add(paint(cone(1.28, h + 0.42, 0.95), roof, roof), at, o);
    if (snow) A.add(paint(cone(1.3, h + 0.62, 0.82), '#cfe2f8', '#ffffff'), at, o);
    A.add(paint(move(rbox(0.26, 0.8, 0.26, 0.05, 1), w * 0.28, h + 0.95, -0.1), '#7a5548', '#a87a66'), at, o);
    for (const x of [-w * 0.27, w * 0.27]) A.add(paint(disc(0.24, x, h * 0.58, -0.672, 8, 1.15), '#6b4532'), at, o).add(paint(disc(0.18, x, h * 0.58, -0.69, 8, 1.15), GLOW), at, { ...o, glow: 1.25 });
    A.add(paint(disc(0.23, 0, h * 0.3, -0.68, 8, 1.5), '#6b3f2c'), at, o);
  };
  const grove = (A, n, at, tint) => { for (let i = 0; i < n; i++) A.add(paint(lump(ball(1, 1, 0.82, 1, 10), 0.18, 2.1).translate(rand(-0.9, 0.9), rand(-0.3, 0.6), rand(-0.6, 0.6)), '#8a8a8a', '#ffffff'), at, { tint: i % 2 ? tint : 5 - tint, kind: at.kind || 0, phase: at.phase || 0 }); };
  const show = () => ({ value: 1 });

  // giant neighbour trees: endless trunks with lit windows, balconies, crowns and rope bridges
  {
    const A = actors(), T = [[0.12, 29, 2.3], [0.66, 38, 3.0], [1.2, 31, 2.5], [1.68, 42, 3.4]], SEG = 40;
    const at = (i, y) => [T[i][0], T[i][1], y, 1];
    for (const off of [0, SEG]) {
      T.forEach(([, , R], i) => {
        const g = new THREE.CylinderGeometry(R, R, SEG, 18, 12, true), p = g.attributes.position;
        for (let v = 0; v < p.count; v++) { const th = Math.atan2(p.getX(v), p.getZ(v)), y = p.getY(v), k = 1 + 0.07 * Math.sin(th * 5 + y * TAU / SEG * 2) + 0.05 * Math.sin(th * 3 - y * TAU / SEG * 3 + i) + 0.05 * Math.sin(y * TAU / SEG * 4 + i * 2); p.setX(v, p.getX(v) * k); p.setZ(v, p.getZ(v) * k); }
        g.computeVertexNormals(); A.add(paint(g, '#ffffff'), at(i, off), { tint: 1 });
        for (let w = 0; w < 5; w++) {
          const y = -17 + w * 7.4 + i * 1.3, x = (w % 2 ? 0.36 : -0.3) * R + rand(-0.2, 0.2), z = -Math.sqrt(R * R - x * x) * 1.12 - 0.08, s = rand(0.38, 0.5);
          A.add(paint(disc(s * 1.32, x, y, z, 12, 1.25), '#5a3826', '#8a5a3c'), at(i, off)).add(paint(disc(s, x, y, z - 0.05, 12, 1.25), GLOW), at(i, off), { glow: 1.3 })
            .add(paint(move(rbox(s * 3.4, 0.16, 0.7, 0.07, 2), x, y - s * 1.7, z), '#6e4a34', '#a87850'), at(i, off));
        }
        for (let b = 0; b < 3; b++) {     // branch with a crown
          const y = -14 + b * 13 + i * 2.7, s = (b + i) % 2 ? 1 : -1, L = R + rand(2.2, 3.4);
          A.add(paint(taperTube([[s * R * 0.6, y - 1.4, -0.4], [s * (R + 1), y - 0.4, -0.7], [s * L, y + 0.6, -0.8]], (t) => 0.55 * (1 - t * 0.55), 6, 7), '#ffffff'), at(i, off), { tint: 1 });
          for (let c = 0; c < 4; c++) A.add(paint(lump(ball(rand(1.2, 1.9), 1, 0.78, 1, 11), 0.22, 1.4).translate(s * L + rand(-1.3, 1.3), y + 1.2 + rand(-0.5, 0.9), -0.8 + rand(-0.8, 0.8)), '#7c7c7c', '#ffffff'), at(i, off), { tint: 2 + (c + b) % 2 });
        }
      });
      for (let i = 0; i < 4; i++) {       // bridges to the next tree
        const p = T[i], q = T[(i + 1) % 4], qa = q[0] + (i === 3 ? TAU / 3 : 0), W = ([a, r]) => [Math.sin(a) * r, Math.cos(a) * r], ma = (p[0] + qa) / 2, mr = (p[1] + q[1]) / 2, y = -11 + i * 8;
        const c = W([ma, mr]), loc = ([x, z]) => [(x - c[0]) * Math.cos(ma) - (z - c[1]) * Math.sin(ma), (x - c[0]) * Math.sin(ma) + (z - c[1]) * Math.cos(ma)], a = loc(W(p)), b = loc(W([qa, q[1]])), anchor = [ma, mr, off + y, 1];
        const line = (h, sag, dz) => Array.from({ length: 7 }, (_, k) => { const t = k / 6; return [lerp(a[0], b[0], t), h - sag * 4 * t * (1 - t), lerp(a[1], b[1], t) + dz]; });
        A.add(paint(taperTube(line(0, 1.8, 0), () => 0.42, 20, 6).scale(1, 1, 1), '#8a5f42', '#b98a60'), anchor);
        for (const dz of [-0.55, 0.55]) A.add(paint(taperTube(line(1.25, 1.7, dz), () => 0.07, 14, 4), '#7a5a40'), anchor);
        for (let k = 1; k < 6; k += 2) { const l = line(0.3, 1.75, -0.55)[k]; A.add(paint(ball(0.17, 1, 1.2, 1, 6).translate(l[0], l[1] + 0.35, l[2]), GLOW), anchor, { glow: 1.5 }); }
      }
    }
    add(new THREE.Mesh(A.build(), actorMat(false, P3, null, show())));
  }

  // floating islands with waterfalls
  {
    const A = actors(), list = [[0.35, 24, 30, 1.0], [1.45, 30, 62, 1.45], [0.95, 35, 92, 1.7]];
    list.forEach((at, i) => {
      const o = { kind: 4, phase: i * 2 }, rock = lathe([[0, -4.6], [0.7, -3.6], [1.3, -2.2], [2.5, -0.9], [3.1, -0.15], [2.9, 0.25], [0, 0.3]], 18, 12);
      A.add(paint(lump(rock, 0.5, 0.8), '#6e5a6c', '#b99a86'), at, o).add(paint(lump(ball(3.05, 1, 0.2, 1, 16), 0.2, 0.9).translate(0, 0.25, 0), '#4f9a3c', '#a5dd62'), at, o);
      for (let k = 0; k < 7; k++) A.add(paint(taperTube([[Math.sin(k * 2.4) * 1.9, -1.2, Math.cos(k * 2.4) * 1.9], [Math.sin(k * 2.4) * 2.0, -2.2, Math.cos(k * 2.4) * 2], [Math.sin(k * 2.4) * 1.8, -3 - k % 3 * 0.5, Math.cos(k * 2.4) * 1.8]], (t) => 0.09 * (1 - t * 0.6), 4, 4), '#5a8a44', '#7fae54'), at, o);
      for (const [x, z, s] of [[-1.3, 0.3, 1], [1.5, 0.9, 0.75]]) {
        A.add(paint(taperTube([[x, 0.3, z], [x + 0.1, 1.2, z], [x, 2, z]], (t) => 0.2 * (1 - t * 0.4), 4, 6), '#8a5f48', '#a8785c'), at, o);
        for (let k = 0; k < 4; k++) A.add(paint(lump(ball(0.85 * s, 1, 0.85, 1, 9), 0.12, 2).translate(x + Math.sin(k * 1.7) * 0.6 * s, 2.3 + k * 0.28, z + Math.cos(k * 1.7) * 0.5 * s), '#808080', '#ffffff'), at, { ...o, tint: 2 + k % 2 });
      }
      if (i !== 1) house({ add(g, a, p) { A.add(g.translate(0.4, 0.42, -0.5), a, p); return this; } }, at, '#fff0dc', i ? '#5a8ad0' : '#e0604a', { w: 1.3, h: 0.95, ...o });
      else A.add(paint(lathe([[0.62, 0.3], [0.5, 1.6], [0.42, 2.6]], 12, 4).translate(0.5, 0, -0.4), '#d8c8c0', '#fff4e6'), at, o).add(paint(lathe([[0.75, 2.5], [0.4, 3.1], [0, 3.9]], 12, 5).translate(0.5, 0, -0.4), '#8a5ad0', '#b78af0'), at, o).add(paint(disc(0.16, 0.5, 1.9, -0.9, 10, 1.4), GLOW), at, { ...o, glow: 1.3 });
      const fall = new THREE.PlaneGeometry(0.95, 9.4, 3, 12), p = fall.attributes.position;
      for (let v = 0; v < p.count; v++) { const y = p.getY(v) + 4.7, t = 1 - y / 9.4; p.setXYZ(v, p.getX(v) * (1 + t * 0.5) - 0.9, 0.42 - Math.max(0, t - 0.07) * 9.8, -2.55 - Math.sqrt(t) * 1.0); }
      fall.computeVertexNormals(); A.add(paint(fall, '#ffffff'), at, { kind: 5, phase: i * 2 });
    });
    add(new THREE.Mesh(A.build(), actorMat(false, P3, '92.0', show())));
  }

  // ---- season landmarks, one mesh each ----
  const markShow = show(), groundMark = actorMat(true, P3, null, markShow), starShow = { value: 0 };
  const marks = {
    bahar() {
      const A = actors(), H = HILL.bahar, m = [0.95, 33, H(0.95, 33) - 0.3, 1.7];
      A.add(paint(lathe([[1.5, 0], [1.25, 1.6], [1.0, 3.6], [0.9, 4.4]], 16, 8), '#e2cdb8', '#fffaf0'), m).add(paint(lathe([[1.35, 4.2], [1.15, 4.6], [0.7, 5.4], [0, 6.1]], 16, 8), '#c84a4a', '#ff8a78'), m)
        .add(paint(disc(0.36, 0, 0.9, -1.45, 10, 1.6), '#8a5236'), m).add(paint(disc(0.3, 0, 2.7, -1.18, 10), GLOW), m, { glow: 1.3 }).add(paint(ball(0.2, 1, 1, 1, 8).translate(0, 4.5, -1.35), '#7a4a34'), m);
      for (let k = 0; k < 4; k++) for (const [w, l, x, c] of [[0.1, 3.3, 0, '#8a5a3e'], [0.72, 2.4, 0.36, '#fff4dc']]) A.add(paint(rbox(w, l, 0.06, 0.03, 1).translate(x, l / 2 + (x ? 0.7 : 0), 0).rotateZ(k * Math.PI / 2).translate(0, 4.5, -1.5), c), m, { kind: 1, piv: [0, 4.5, -1.5] });
      [[0.75, 28, '#ff8a6a', 0.3], [1.15, 29, '#6a9ae8', -0.4], [1.3, 38, '#ff8a6a', 0.2], [0.2, 36, '#8ac86a', 0.1], [1.75, 31, '#f0a040', -0.2]].forEach(([a, r, c, ry]) => house(A, [a, r, H(a, r) - 0.15, 1.35], '#fff3e0', c, { ry }));
      const b = [0.55 - Math.sin(27 * 0.11) * 0.13, 27, H(0.55 - Math.sin(27 * 0.11) * 0.13, 27) - 0.1, 1.2];   // bridge over the river
      A.add(paint(taperTube([[-2.6, 0, 0], [-1.3, 0.75, 0], [0, 1, 0], [1.3, 0.75, 0], [2.6, 0, 0]], () => 0.42, 14, 8), '#a8685a', '#f0b09a'), b);
      for (const z of [-0.45, 0.45]) A.add(paint(taperTube([[-2.6, 0.7, z], [0, 1.75, z], [2.6, 0.7, z]], () => 0.08, 10, 5), '#d85a4a'), b);
      return A;
    },
    yaz() {
      const A = actors(), palm = (at, x, z, h, lean) => {
        A.add(paint(taperTube([[x, 0.4, z], [x + lean * 0.4, h * 0.5, z], [x + lean, h, z]], (t) => 0.17 * (1 - t * 0.4), 7, 6), '#8a6040', '#c09868'), at);
        for (let k = 0; k < 7; k++) { const g = new THREE.PlaneGeometry(1.7, 0.42, 5, 2).translate(0.85, 0, 0).rotateX(-Math.PI / 2), p = g.attributes.position; for (let i = 0; i < p.count; i++) { const t = p.getX(i) / 1.7; p.setY(i, Math.sin(t * 2.2) * 0.45 - t * t * 0.75 - Math.abs(p.getZ(i)) * 0.5); p.setZ(i, p.getZ(i) * (1.1 - t)); } g.computeVertexNormals(); g.rotateY(k * TAU / 7).translate(x + lean, h, z); A.add(paint(g, '#2f8f3c', '#7ed04c'), at, { kind: 7, phase: k }); }
      };
      [[0.25, 31, 1.5], [1.0, 42, 2.4], [1.6, 28, 1.1], [1.95, 52, 2.8]].forEach(([a, r, s], i) => {
        const at = [a, r, -0.35, s];
        A.add(paint(lathe([[3.7, 0.33], [3.3, 0.42], [2.6, 0.38]], 28, 4), '#e8fbff'), at, { glow: 0.92 }).add(paint(lump(ball(2.8, 1, 0.26, 0.85, 18), 0.25, 0.7), '#e0b878', '#ffe9b4'), at)
          .add(paint(lump(ball(1.7, 1, 0.55, 0.9, 14), 0.4, 0.9).translate(-0.4, 0.35, 0.3), '#3a8f3a', '#9ada58'), at);
        palm(at, 0.9, -0.5, 2.7, 0.6); palm(at, -1.3, -0.4, 2.1, -0.6); if (i % 2) palm(at, 0.1, 0.4, 3.3, -0.25);
        if (i === 1) for (let k = 0; k < 5; k++) A.add(paint(lathe([[0.62 - k * 0.06, k * 0.75], [0.56 - k * 0.06, k * 0.75 + 0.75]], 14, 1).translate(-0.3, 0.9, -0.2), k % 2 ? '#ffffff' : '#ff5a50'), at);
        if (i === 1) A.add(paint(ball(0.36, 1, 1, 1, 10).translate(-0.3, 4.9, -0.2), '#fff0a8'), at, { glow: 1.6 }).add(paint(lathe([[0.5, 5.1], [0.3, 5.5], [0, 5.8]], 12, 4).translate(-0.3, 0, -0.2), '#d83a3a', '#ff7a6a'), at);
        if (i === 0) house(A, [a, r, 0.35, s * 0.7], '#fff6e0', '#38b0c8', { w: 1.5 });
      });
      [[0.05, 25, 0.9, '#ff6a5a'], [0.6, 30, 1.25, '#ffffff'], [0.82, 36, 1.5, '#ffd04a'], [1.3, 33, 1.2, '#58c8f0'], [1.42, 46, 1.9, '#ff8ab0'], [1.85, 37, 1.4, '#ffffff']].forEach(([a, r, s, c], i) => {
        const at = [a, r, 0.05, s], o = { kind: 2, phase: i * 1.7 }, hull = ball(1, 1.5, 0.62, 0.5, 14), p = hull.attributes.position;
        for (let k = 0; k < p.count; k++) if (p.getY(k) > 0.05) p.setY(k, 0.05 + Math.abs(p.getX(k)) * 0.12);
        hull.computeVertexNormals(); A.add(paint(hull.translate(0, 0.42, 0), '#7a3f2a', '#f0a868'), at, o).add(paint(taperTube([[0, 0.4, 0], [0, 2, 0], [0, 3.6, 0]], () => 0.05, 2, 5), '#8a6248'), at, o);
        for (const [dir, w, h] of [[1, 1.35, 2.7], [-1, 0.95, 2.1]]) { const g = new THREE.PlaneGeometry(1, 1, 5, 6).translate(0.5, 0.5, 0), q = g.attributes.position; for (let k = 0; k < q.count; k++) { const x = q.getX(k), y = q.getY(k), X = x * (1 - y); q.setXYZ(k, dir * (0.07 + X * w), 0.75 + y * h, -Math.sin(Math.min(1, X * 1.4) * Math.PI * 0.8) * 0.32 * (1 - y * 0.6)); } g.computeVertexNormals(); A.add(paint(g, dir > 0 ? c : '#fff6e6', '#ffffff'), at, o); }
      });
      return A;
    },
    sonbahar() {
      const A = actors(), H = HILL.sonbahar;
      [[0.3, 27, '#c8503a', 0.3], [0.55, 32, '#e08a3a', -0.2], [1.1, 28, '#a84a3a', 0.1], [1.5, 34, '#e08a3a', -0.4], [1.9, 29, '#c8503a', 0.2]].forEach(([a, r, c, ry]) => house(A, [a, r, H(a, r) - 0.1, 1.4], '#f4d8b4', c, { ry }));
      const flag = [0.8, 30, H(0.8, 30) - 0.2, 1.5];       // festival tent with pennants
      A.add(paint(lathe([[1.7, 0], [1.6, 1.0], [1.75, 1.15], [0.7, 2.1], [0, 3.1]], 16, 12), '#fff0d8', '#ff6a4a'), flag).add(paint(disc(0.4, 0, 0.55, -1.72, 10, 1.4), GLOW), flag, { glow: 1.2 });
      for (let k = 0; k < 12; k++) { const t = k / 11 * 2 - 1; A.add(paint(ball(0.13, 1, 1.4, 0.4, 6).translate(t * 5, 1.5 + t * t * 1.3, -1.3), ['#ffd04a', '#ff6a5a', '#58c0e8'][k % 3]), flag, { kind: 7, phase: k }); }
      return A;
    },
    kis() {
      const A = actors(), H = HILL.kis;
      for (let i = 0; i < 10; i++) { const a = 0.35 + (i % 5) * 0.115 + (i > 4 ? 0.06 : 0), r = (i > 4 ? 33 : 27.5) + (i * 7 % 3), s = rand(1.15, 1.5); house(A, [a, r, Math.max(-0.4, H(a, r)) - 0.1, s], ['#ffe2c0', '#e8b8a0', '#f4e4d4'][i % 3], ['#a84a4a', '#4a6aa8', '#7a5a8a'][i % 3], { snow: true, ry: rand(-0.4, 0.4), h: 1.1 + (i % 2) * 0.4 }); }
      const c = [0.64, 38, Math.max(-0.4, H(0.64, 38)) - 0.1, 2.0]; house(A, c, '#f0dcd0', '#5a6ab0', { snow: true, w: 2 });
      A.add(paint(rbox(0.9, 3.2, 0.9, 0.1, 2).translate(-1.2, 1.6, 0), '#c8a898', '#f4e4da'), c).add(paint(lathe([[0.75, 3.1], [0.35, 4.0], [0, 5.2]], 12, 5).translate(-1.2, 0, 0), '#a8c4f0', '#ffffff'), c).add(paint(disc(0.24, -1.2, 2.5, -0.47, 10), GLOW), c, { glow: 1.4 });
      for (let i = 0; i < 9; i++) { const a = 0.3 + i * 0.075, r = 25.5 + (i % 2) * 1.2, at = [a, r, Math.max(-0.5, H(a, r)), 1.1]; A.add(paint(taperTube([[0, 0, 0], [0, 0.8, 0], [0, 1.5, 0]], () => 0.06, 2, 5), '#5a4a5a'), at).add(paint(ball(0.2, 1, 1.15, 1, 8).translate(0, 1.6, 0), GLOW), at, { glow: 1.7 }); }
      const s = [1.45, 26, Math.max(-0.4, H(1.45, 26)), 1.3];   // snowman
      for (const [y, r] of [[0.7, 0.85], [1.85, 0.6], [2.7, 0.42]]) A.add(paint(ball(r, 1, 0.95, 1, 14).translate(0, y, 0), '#c8dcf4', '#ffffff'), s);
      A.add(paint(lathe([[0.62, 3.0], [0.6, 3.08], [0.34, 3.1], [0.34, 3.65], [0, 3.66]], 12, 8), '#4a4a68'), s).add(paint(new THREE.ConeGeometry(0.09, 0.5, 6).rotateX(-Math.PI / 2).translate(0, 2.7, -0.6), '#ff8a3a'), s).add(paint(lathe([[0.45, 2.25], [0.56, 2.35], [0.45, 2.46]], 12, 4), '#e84a5a'), s);
      return A;
    },
    yildiz() {
      const A = actors();
      [[0.0, 32, 8, 3.2, '#ff9a6a', 1], [0.55, 40, 26, 4.4, '#58d0e0', 1], [0.95, 25, 44, 1.4, '#ff7ac0', 0], [0.3, 36, 58, 2.7, '#b07aff', 1], [0.75, 30, 72, 2.0, '#ffd070', 0]].forEach(([a, r, y, s, c, ringed], i) => {
        const at = [a, r, y, s], o = { kind: 6, phase: i * 0.37 }; A.add(paint(ball(1, 1, 1, 1, 26).rotateZ(0.3), c), at, o);
        if (ringed) for (const [r0, r1, k] of [[1.42, 1.72, '#ffe2b0'], [1.8, 2.15, '#c89aff']]) A.add(paint(new THREE.RingGeometry(r0, r1, 48, 1).rotateX(-Math.PI / 2 + 0.42).rotateZ(0.32 - i * 0.1), k), at, { kind: 4, phase: i * 0.37, glow: 0.62 });
      });
      for (const [a, r, y, s, ph] of [[0.15, 24, 18, 0.95, 0], [0.8, 29, 50, 1.25, 2], [0.5, 34, 80, 1.5, 4]]) {      // whales; x+ = head
        const at = [a, r, y, s], o = { kind: 3, phase: ph };
        const body = taperTube([[3.4, 0.05, 0], [2.2, 0.1, 0], [0.4, 0.1, 0], [-1.8, 0, 0], [-3.6, 0.1, 0], [-5, 0.35, 0]], (t) => 0.18 + 1.25 * Math.pow(Math.sin(Math.PI * Math.min(1, 0.16 + t * 0.86) ** 0.72), 1.1), 26, 16), p = body.attributes.position, cl = new Float32Array(p.count * 3), back = new THREE.Color('#5a6ae0'), belly = new THREE.Color('#d8f0ff'), q = new THREE.Color();
        for (let i = 0; i < p.count; i++) { const k = clamp((p.getY(i) + 0.35) * 1.8 + 0.5, 0, 1), groove = p.getX(i) > 0 && k < 0.45 ? 0.85 + 0.15 * Math.sin(p.getZ(i) * 14) : 1; q.copy(belly).multiplyScalar(groove).lerp(back, k * k * (3 - 2 * k)).toArray(cl, i * 3); }
        body.setAttribute('color', new THREE.BufferAttribute(cl, 3)); A.add(body, at, o);
        for (const z of [-1, 1]) {
          A.add(paint(ball(1, 0.5, 0.1, 1.05, 12).rotateY(-z * 0.55).translate(1.0, -0.5, z * 1.8), '#4a58c8', '#7a8af0'), at, o).add(paint(ball(1, 0.42, 0.09, 0.85, 10).rotateY(z * 0.6).translate(-5.2, 0.38, z * 0.62), '#4a58c8', '#7a8af0'), at, o)
            .add(paint(ball(0.13, 1, 1, 1, 8).translate(2.35, 0.02, z * 1.13), '#1a1840'), at, o);
        }
        A.add(paint(ball(0.5, 1.2, 0.7, 0.2, 8).translate(-1.7, 1.05, 0), '#4a58c8'), at, o);
        for (let k = 0; k < 14; k++) { const x = 2 - k * 0.42, th = -0.2 + (k * 0.77 % 1) * 0.8; A.add(paint(ball(0.05 + (k % 3) * 0.025, 1, 1, 1, 5).translate(x, 0.2 + Math.sin(th) * 1.02, -Math.cos(th) * (1.28 - Math.max(0, -x) * 0.2) ), k % 2 ? '#a8fff4' : '#ffe9a0'), at, { ...o, glow: 1.5 }); }
      }
      return A;
    },
  };
  const markGeo = SEASONS.map(({ id }) => marks[id]().build());
  const mark = add(new THREE.Mesh(markGeo[0], groundMark));
  const star = add(new THREE.Mesh(markGeo[4], actorMat(false, '1.5707963', '88.0', starShow)));

  // ---- hot-air balloons (white stripes keep, others take the balloon's own colour) ----
  const balloonShow = show(), BALLOONS = 11;
  let balloons;
  {
    const A = actors(), at = [0, 0, 0, 1], env = lathe([[0.16, -1.42], [0.42, -1.05], [0.86, -0.4], [1.0, 0.18], [0.82, 0.68], [0.42, 0.97], [0, 1.04]], 24, 12), p = env.attributes.position, c = new Float32Array(p.count * 3), n = env.attributes.normal;
    for (let i = 0; i < p.count; i++) {
      const th = Math.atan2(p.getX(i), p.getZ(i)), k = 1 + 0.035 * Math.abs(Math.sin(th * 6)), gore = Math.floor((th / TAU + 1) * 12 + 0.25) % 2, band = p.getY(i) > 0.8;
      p.setX(i, p.getX(i) * k); p.setZ(i, p.getZ(i) * k); c.set(band ? [1, 0.55, 0.1] : gore ? [1, 0.9, 0.72] : [0, 0, 0], i * 3);
    }
    void n; env.computeVertexNormals(); env.setAttribute('color', new THREE.BufferAttribute(c, 3)); A.add(env, at);
    A.add(paint(rbox(0.4, 0.3, 0.4, 0.07, 2).translate(0, -1.98, 0), '#8a5230', '#c88a50'), at).add(paint(ball(0.1, 1, 1.5, 1, 6).translate(0, -1.55, 0), '#ffb040'), at, { glow: 2.2 });
    for (const [x, z] of [[1, 1], [1, -1], [-1, 1], [-1, -1]]) A.add(paint(taperTube([[x * 0.17, -1.85, z * 0.17], [x * 0.2, -1.6, z * 0.2], [x * 0.24, -1.3, z * 0.24]], () => 0.014, 2, 3), '#6a4a38'), at);
    const g = new THREE.InstancedBufferGeometry().copy(A.build()); g.deleteAttribute('aPos'); g.deleteAttribute('aPiv');
    const list = []; for (let i = 0; i < BALLOONS; i++) list.push([i * 0.823, 21 + (i * 7 % 5) * 5, 10 + i * 6.7, 1.5 + (i * 5 % 4) * 0.42]);
    balloons = add(new THREE.Mesh(instanced(g, list), shader(/* glsl */`
      attribute vec3 color; attribute vec4 aPos, aRnd, aMot; varying vec3 vC, vN, vW; varying float vG; ${PLACE_GLSL}
      void main(){
        vec4 o = place(aPos, uTime * 0.010 * (0.6 + aRnd.x), ${P3}, 74.0); o.y += sin(uTime * 0.4 + aRnd.x * 6.3) * 0.7;
        float a = uTime * 0.12 + aRnd.w * 6.3, c = cos(a), s = sin(a); vec3 p = position, n = normal; p.xz = mat2(c, s, -s, c) * p.xz; n.xz = mat2(c, s, -s, c) * n.xz;
        p.x += p.y * sin(uTime * 0.7 + aRnd.z * 6.3) * 0.05; p *= o.w * smoothstep(aRnd.y * 0.5, aRnd.y * 0.5 + 0.4, uShow) ;
        vW = o.xyz + gTan * p.x + gRad * p.z + vec3(0.0, p.y, 0.0); vN = gTan * n.x + gRad * n.z + vec3(0.0, n.y, 0.0); vG = aMot.z * (0.7 + 0.5 * sin(uTime * 3.0 + aRnd.x * 9.0));
        float h = fract(aPos.w * 3.7 + aPos.x); vec3 own = h < 0.25 ? vec3(0.90, 0.08, 0.10) : h < 0.5 ? vec3(0.05, 0.42, 0.80) : h < 0.75 ? vec3(0.42, 0.13, 0.75) : vec3(0.06, 0.55, 0.38);
        vC = color.r + color.g < 0.05 ? own : color; gl_Position = projectionMatrix * viewMatrix * vec4(vW, 1.0);
      }`, /* glsl */`
      ${LIT} varying vec3 vC, vN, vW; varying float vG;
      void main(){ vec3 v = vW - cameraPosition; float dist = length(v); v /= dist; vec3 c = vG > 0.0 ? sqrt(vC) * vG : lit(vC, normalize(vN), v); c = haze(c, v, dist, 20.0, 0.012); ${END('c')} }`, both, { uShow: balloonShow, uFade: num(0) })));
  }

  // ---- birds: small flocks; the wings beat and fold in the shader ----
  const birdShow = show();
  let birds;
  {
    const A = actors(), at = [0, 0, 0, 1];
    A.add(paint(taperTube([[0, 0, 0.62], [0, 0.04, 0.3], [0, 0.02, -0.2], [0, 0.04, -0.72]], (t) => 0.02 + 0.12 * Math.sin(Math.PI * Math.min(1, 0.12 + t * 0.8)), 8, 7), '#ffffff', '#b8b8c8'), at);
    for (const s of [-1, 1]) { const w = new THREE.PlaneGeometry(1.25, 0.46, 7, 2).rotateX(-Math.PI / 2).translate(0.66, 0.05, 0), p = w.attributes.position; for (let i = 0; i < p.count; i++) { const t = p.getX(i) / 1.3; p.setZ(i, p.getZ(i) * (1 - t * t * 0.85) + 0.12 * Math.sin(t * 3) - t * t * 0.42); p.setX(i, p.getX(i) * s); } w.computeVertexNormals(); A.add(paint(w, '#e8ecf8'), at); }
    const g = new THREE.InstancedBufferGeometry().copy(A.build()); g.deleteAttribute('aPos'); g.deleteAttribute('aPiv'); g.deleteAttribute('aMot');
    const list = [];
    for (let f = 0; f < 4; f++) for (let i = 0; i < 5; i++) { const s = i % 2 ? 1 : -1, k = Math.ceil(i / 2); list.push([f * 0.83 - k * 0.055, 20 + f * 4 + s * k * 1.1, f * 15 + 9 + s * k * 0.55 + rand(-0.2, 0.2), rand(0.75, 0.95) + f * 0.08]); }
    birds = add(new THREE.Mesh(instanced(g, list), shader(/* glsl */`
      attribute vec3 color; attribute vec4 aPos, aRnd; varying vec3 vC, vN, vW; ${PLACE_GLSL}
      void main(){
        vec4 o = place(aPos, uTime * 0.05, 1.5707963, 60.0);
        float x = abs(position.x), f = sin(uTime * 6.5 + aRnd.x * 6.3 - x * 0.9) * (0.55 + 0.45 * sin(uTime * 0.7 + aRnd.y * 6.3));
        vec3 p = vec3(position.x * (1.0 - 0.18 * abs(f)), position.y + f * x * 0.6 - x * x * f * 0.1 + x * 0.12, position.z) * o.w;
        vW = o.xyz + gTan * (p.z - p.x * 0.45) + gRad * p.x * 0.75 + vec3(0.0, p.y + sin(uTime * 0.6 + aRnd.z) * 0.3, 0.0);
        vN = normalize(vec3(0.0, 1.0, 0.0) + gTan * normal.z - gRad * f * 0.6 * sign(position.x)); vC = color * mix(1.0, 0.45, smoothstep(0.75, 1.2, x)); gl_Position = projectionMatrix * viewMatrix * vec4(vW, 1.0);
      }`, /* glsl */`
      ${LIT} varying vec3 vC, vN, vW;
      void main(){ vec3 v = vW - cameraPosition; float dist = length(v); v /= dist; vec3 n = normalize(vN); if (dot(n, v) > 0.0) n = -n; vec3 c = haze(lit(vC, n, v), v, dist, 20.0, 0.010); ${END('c')} }`, both, { uShow: birdShow, uFade: num(0) })));
  }

  // ---- clouds: soft sprites with normals; far ones first ----
  {
    const list = [];
    for (let i = 0; i < 30; i++) { const r = 18 + 24 * Math.pow((i * 0.618) % 1, 0.8); list.push([i * 1.9416, r, (i + 0.5) * 80 / 30 + rand(-1, 1), rand(2.6, 4.2) * (0.55 + r * 0.032)]); }
    list.sort((p, q) => q[1] - p[1]);
    add(new THREE.Mesh(instanced(spriteQuad, list), shader(/* glsl */`
      attribute vec4 aPos, aRnd; varying vec2 vT; varying vec4 vI; varying vec3 vW; ${PLACE_GLSL}
      void main(){
        vec4 o = place(aPos, uTime * 0.006 * (0.5 + aRnd.x), 3.14159265, 80.0); float flip = aRnd.w > 0.5 ? 1.0 : -1.0;
        vec2 p = position.xy * o.w * vec2(1.0 + aRnd.y * 0.35, 0.8 + aRnd.z * 0.2);
        vW = o.xyz + vec3(cos(uCamA), 0.0, -sin(uCamA)) * p.x + vec3(0.0, p.y + sin(uTime * 0.5 + aRnd.x * 20.0) * 0.25, 0.0);
        vT = vec2((floor(aRnd.x * 3.999) + (position.x * flip * 0.98 + 1.0) * 0.5) * 0.25, (position.y * 0.98 + 1.0) * 0.25); vI = vec4(aRnd.y, position.y, 0.0, flip);
        gl_Position = projectionMatrix * viewMatrix * vec4(vW, 1.0);
      }`, SPRITE_FRAG(/* glsl */`
        float sd = max(dot(v, uSunDir), 0.0), l = clamp(0.52 + 0.42 * n.y + 0.16 * dot(n, uSunDir) + vI.y * 0.22, 0.0, 1.0) * (0.45 + 0.55 * s.b);
        c = mix(uLow, uTop, smoothstep(0.12, 0.85, l)); c = mix(c, uFar, 0.25 * (1.0 - l));
        c += uSunCol * (pow(sd, 24.0) * (1.0 - s.a * 0.7) * 0.55 + pow(sd, 6.0) * 0.08) * uDim;       // silver lining
        c = haze(c, v, dist, 20.0, 0.014);
        ${END('c', 's.a * 0.96')}`), glow, { uShow: show(), uFade: num(0) })), -10);
  }

  // ---- god rays: a fan of light behind the tree, in front of the scenery ----
  add(new THREE.Mesh(new THREE.PlaneGeometry(2, 2), shader(/* glsl */`
    uniform vec3 uSunDir; varying vec2 vQ;
    void main(){ vQ = position.xy; vec3 r = normalize(cross(uSunDir, vec3(0.0, 1.0, 0.0))), u = cross(r, uSunDir);
      gl_Position = projectionMatrix * viewMatrix * vec4(cameraPosition + uSunDir * 24.0 + (r * position.x + u * position.y) * 19.0, 1.0); }`, /* glsl */`
    uniform sampler2D uGrain; uniform vec3 uGlow, uSunCol; uniform float uRay, uTime; varying vec2 vQ;
    void main(){
      float r = length(vQ), a = atan(vQ.x, -vQ.y) / 6.2831853;
      float n = texture2D(uGrain, vec2(a * 2.0 + uTime * 0.0035, 0.31 + uTime * 0.002)).r * 0.65 + texture2D(uGrain, vec2(a * 5.0 - uTime * 0.005, 0.77)).g * 0.45;
      float k = smoothstep(0.50, 0.80, n) * smoothstep(1.0, 0.15, r) * smoothstep(0.03, 0.22, r) * (0.55 + 0.45 * smoothstep(0.35, -0.5, vQ.y)) * uRay;
      vec3 c = mix(uGlow, uSunCol, 0.4); k *= 0.34;
      ${END('c', 'k', '0.35')}
    }`, glow)), -12);

  // Things glued to the far sky: direction d -> clip space just before the dome
  const FAR = 'vec4 cp = projectionMatrix * vec4(mat3(viewMatrix) * d, 1.0); gl_Position = cp.xyww; gl_Position.z *= 0.9999;';
  const size = new THREE.Vector2();
  const readPx = (r) => { const t = r.getRenderTarget(); U.uPx.value = t ? t.height : r.getDrawingBufferSize(size).y; };
  const points = (p, r) => { const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(p, 3)); g.setAttribute('aRnd', new THREE.BufferAttribute(r, 4)); return g; };

  // ---- twinkling stars ----
  let stars;
  {
    const N = 900, p = new Float32Array(N * 3), r = new Float32Array(N * 4);
    for (let i = 0; i < N; i++) { const y = rand(-0.45, 0.8), a = rng() * TAU, s = Math.sqrt(1 - y * y); p.set([Math.sin(a) * s, y, Math.cos(a) * s], i * 3); r.set([rng(), Math.pow(rng(), 5), rng(), rng()], i * 4); }
    stars = add(new THREE.Points(points(p, r), shader(/* glsl */`
      attribute vec4 aRnd; uniform float uTime, uStars, uPx; varying vec4 vC; varying float vBig;
      void main(){
        vec3 d = position; ${FAR}
        float tw = 0.6 + 0.4 * sin(uTime * (1.2 + aRnd.x * 2.6) + aRnd.z * 40.0);
        gl_PointSize = uPx * (0.0042 + aRnd.y * 0.021) * (0.8 + 0.2 * tw);
        vec3 c = aRnd.w < 0.6 ? vec3(1.0, 0.98, 0.94) : aRnd.w < 0.8 ? vec3(0.55, 0.95, 1.05) : vec3(1.05, 0.70, 0.97);
        vBig = smoothstep(0.1, 0.4, aRnd.y);
        vC = vec4(c * (1.0 + vBig * 0.5), tw * uStars * mix(smoothstep(-0.1, 0.35, d.y), 1.0, smoothstep(0.35, 0.9, uStars)) * smoothstep(-0.45, -0.2, d.y));
      }`, /* glsl */`
      varying vec4 vC; varying float vBig;
      void main(){
        vec2 q = abs(gl_PointCoord * 2.0 - 1.0); float r = length(q);
        float a = min(smoothstep(mix(0.8, 0.30, vBig), 0.0, r) + vBig * max(0.0, 1.0 - r) * (0.05 / (q.x + 0.05) + 0.05 / (q.y + 0.05)), 1.0) * vC.a;
        ${END('vC.rgb', 'a', '0.3')}
      }`, glow)), -20);
    stars.onBeforeRender = readPx;
  }

  // ---- comets: streaks across the far sky, each on its own clock ----
  let comets;
  {
    const g = new THREE.InstancedBufferGeometry();
    g.setAttribute('position', new THREE.Float32BufferAttribute([0, -1, 0, 1, -1, 0, 1, 1, 0, 0, -1, 0, 1, 1, 0, 0, 1, 0], 3));
    g.setAttribute('aSeed', new THREE.InstancedBufferAttribute(new Float32Array([0.13, 0.31, 0.62, 0.77, 0.9, 0.05, 0.45, 0.55]), 2)); g.instanceCount = 4;
    comets = add(new THREE.Mesh(g, shader(/* glsl */`
      attribute vec2 aSeed; uniform float uTime, uStars, uCamA; varying vec4 vK;
      float h(float n){ return fract(sin(n * 91.345) * 4758.545); }
      void main(){
        float big = step(0.8, aSeed.x), T = mix(4.5 + aSeed.x * 3.0, 14.0, big), k = uTime / T + aSeed.y, n = floor(k), f = fract(k) * T / mix(1.1, 9.0, big);
        float side = h(n + aSeed.x) > 0.5 ? 1.0 : -1.0, L = mix(0.17, 0.30, big), wd = mix(0.0045, 0.016, big);
        float a0 = side * (0.02 + 0.18 * h(n * 1.7 + aSeed.y)), e0 = 0.24 + 0.2 * h(n * 2.3 + aSeed.x);
        vec2 dir = normalize(vec2(side * 0.75, -0.62)); a0 -= dir.x * 0.25 * big;
        vec2 q = vec2(a0, e0) + dir * (f * mix(0.34, 0.5, big) - (1.0 - position.x) * L * min(f * 3.0, 1.0)) + vec2(-dir.y, dir.x) * position.y * wd * mix(position.x, 0.35 + 0.65 * (1.0 - position.x), big);
        float A = uCamA + 3.14159265 - q.x; vec3 d = vec3(sin(A) * cos(q.y), sin(q.y), cos(A) * cos(q.y));
        ${FAR}
        vK = vec4(position.xy, (f < 1.0 ? sin(f * 3.14159) : 0.0) * smoothstep(0.5, 1.0, uStars), big);
        if (vK.z <= 0.0) gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
      }`, /* glsl */`
      varying vec4 vK;
      void main(){ float e = 1.0 - vK.y * vK.y, a = vK.x * vK.x * e * vK.z; a = mix(a, a * 0.55 + smoothstep(0.90, 0.985, vK.x) * e * vK.z, vK.w); vec3 c = mix(vec3(0.45, 0.8, 1.1), vec3(1.7), vK.x * vK.x * vK.x); a = min(a, 1.0); ${END('c', 'a', '0.4')} }`, { ...glow, ...both })), -19);
  }

  // ---- aurora: three waving curtains on the far side ----
  let aurora;
  {
    const n = 44, p = [], idx = [];
    for (let l = 0; l < 3; l++) for (let i = 0; i <= n; i++) { p.push(i / n, 0, l, i / n, 1, l); if (i < n) { const a = (l * (n + 1) + i) * 2; idx.push(a, a + 2, a + 1, a + 1, a + 2, a + 3); } }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); g.setIndex(idx);
    aurora = add(new THREE.Mesh(g, shader(/* glsl */`
      uniform float uTime, uCamA; varying vec4 vK; varying vec3 vD;
      void main(){
        float l = position.z, x = (position.x - 0.5) * 2.4, t = uTime * 0.22 + l * 2.0;
        float wx = x + 0.35 * sin(uCamA) + 0.09 * sin(x * 5.0 + t * 1.7);
        float base = 0.10 + l * 0.10 + 0.055 * sin(x * 4.0 + t) + 0.03 * sin(x * 9.0 - t * 1.6);
        float e = base + position.y * (0.24 + 0.06 * sin(x * 7.0 + t * 2.0)), A = uCamA + 3.14159265 - wx;
        vec3 d = vec3(sin(A) * cos(e), sin(e), cos(A) * cos(e)); ${FAR}
        vD = d; vK = vec4(x, position.y, l, smoothstep(1.2, 0.8, abs(x)));
      }`, /* glsl */`
      uniform float uTime, uAurora, uSunR; uniform vec3 uSunDir; varying vec4 vK; varying vec3 vD;
      void main(){
        float x = vK.x, t = uTime, ray = 0.62 + 0.24 * sin(x * 46.0 + t * 0.9 + vK.z * 3.0) + 0.14 * sin(x * 103.0 - t * 1.4);
        float a = smoothstep(0.0, 0.10, vK.y) * pow(max(1.0 - vK.y, 0.0), 1.6) * ray * vK.w * (0.65 + 0.35 * sin(x * 3.0 + t * 0.4 + vK.z * 2.0)) * uAurora * 0.95
          * smoothstep(uSunR * 0.95, uSunR * 2.0, distance(vD, uSunDir));      // behind the sun and moon
        vec3 c = mix(vec3(0.10, 0.98, 0.60), vec3(0.62, 0.30, 1.0), smoothstep(0.05, 0.75, vK.y + vK.z * 0.12));
        ${END('c', 'a', '0.75')}
      }`, { ...glow, ...both })), -18);
  }

  // ---- weather: one Points cloud in a box around the tree. Each grain turns from season a to b at its own moment. ----
  {
    const N = 620, fill = (k) => new Float32Array(N * k).map(() => rng());
    add(new THREE.Points(points(fill(3), fill(4)), shader(/* glsl */`
      attribute vec4 aRnd; uniform float uTime, uY, uPx, uTypeA, uTypeB, uMix;
      varying vec4 vC; varying vec4 vS;      // colour+alpha; shape, cos, sin, squash
      void main(){
        float m = uMix * 1.3 - 0.15 - aRnd.z;
        float k = m > 0.0 ? uTypeB : uTypeA, grow = smoothstep(0.0, 0.15, abs(m));
        float v = 0.7 + 0.6 * aRnd.x, t = uTime, ph = aRnd.y * 6.283, shape = k, sz, spin, squash = 1.0, alpha = 0.95;
        vec3 vel, sway = vec3(0.0), c;
        if (k < 0.5) {            // blossom petals
          vel = vec3(0.45, -0.85, 0.2); sway = vec3(sin(t * 1.1 + ph), 0.25 * sin(t * 2.2 + ph), cos(t * 0.9 + ph)) * 0.55;
          sz = 0.27; spin = t * 1.3 + ph; squash = 0.35 + 0.65 * abs(cos(t * 1.7 + ph)); c = aRnd.w < 0.4 ? vec3(1.0, 0.55, 0.74) : aRnd.w < 0.75 ? vec3(1.0, 0.75, 0.87) : vec3(1.0, 0.93, 0.96);
        } else if (k < 1.5) {     // pollen, now and then a butterfly
          vel = vec3(0.12, 0.22, 0.08); sway = vec3(sin(t * 0.7 + ph), 0.6 * sin(t * 0.9 + ph * 2.0), cos(t * 0.6 + ph)) * 0.6;
          sz = 0.15; spin = 0.0; c = vec3(1.25, 1.1, 0.50); alpha = 0.55 + 0.4 * sin(t * 1.8 + ph);
          if (aRnd.w > 0.88) { shape = 5.0; sz = 0.55; sway += vec3(sin(t * 1.3 + ph), 0.5 * sin(t * 2.9 + ph), cos(t * 1.1 + ph)); spin = 0.35 * sin(t * 1.3 + ph); squash = 0.25 + 0.75 * abs(sin(t * 9.0 + ph)); alpha = 1.0;
            c = aRnd.w < 0.92 ? vec3(1.0, 0.55, 0.15) : aRnd.w < 0.96 ? vec3(0.98, 0.40, 0.70) : vec3(1.0, 0.98, 0.92); }
        } else if (k < 2.5) {     // autumn leaves
          vel = vec3(0.7, -1.45, 0.25); sway = vec3(sin(t * 1.3 + ph), 0.35 * cos(t * 2.6 + ph), cos(t * 1.0 + ph)) * 0.95;
          sz = 0.42; spin = 1.4 * sin(t * 1.3 + ph) + ph; squash = 0.35 + 0.65 * abs(cos(t * 1.5 + ph)); c = aRnd.w < 0.4 ? vec3(0.98, 0.42, 0.08) : aRnd.w < 0.7 ? vec3(0.84, 0.18, 0.12) : vec3(1.0, 0.75, 0.18);
          grow *= step(0.4, aRnd.x);
        } else if (k < 3.5) {     // snow
          vel = vec3(0.3, -1.25, 0.15); sway = vec3(sin(t * 0.9 + ph), 0.0, cos(t * 0.8 + ph)) * 0.45;
          sz = 0.14 + 0.13 * aRnd.w * aRnd.w; spin = t * 0.6 + ph; c = vec3(1.0); shape = 3.0; if (aRnd.w > 0.8) { shape = 6.0; sz = 0.38; }
        } else {                  // stardust
          vel = vec3(0.06, 0.28, -0.05); sway = vec3(sin(t * 0.5 + ph), sin(t * 0.4 + ph), cos(t * 0.5 + ph)) * 0.35;
          sz = 0.17 + 0.30 * aRnd.w * aRnd.w; spin = 0.0; c = aRnd.x < 0.4 ? vec3(0.55, 1.2, 1.3) : aRnd.x < 0.7 ? vec3(1.3, 0.6, 1.2) : vec3(1.3, 1.15, 0.6); alpha = 0.15 + 0.85 * pow(0.5 + 0.5 * sin(t * (1.2 + aRnd.x * 2.0) + ph), 2.0);
        }
        const vec3 B = vec3(34.0, 36.0, 34.0);
        vec3 q = position * B + vel * v * t + sway - vec3(0.0, uY, 0.0); q -= B * floor(q / B + 0.5);
        vec3 e = abs(q) / B; alpha *= smoothstep(0.5, 0.45, max(e.x, max(e.y, e.z)));
        vec4 mv = viewMatrix * vec4(q + vec3(0.0, uY, 0.0), 1.0);
        float d = -mv.z, dc = length(cameraPosition.xz);        // dc = distance camera to tree axis
        // In front of the player (4.6 before the axis): few, small and faint
        float front = smoothstep(dc - 3.4, dc - 5.0, d);
        alpha *= mix(1.0, step(aRnd.y, 0.3) * 0.42, front) * smoothstep(3.0, 6.0, d);
        sz *= mix(1.0, 0.55, front);
        gl_Position = projectionMatrix * mv;
        gl_PointSize = sz * grow * uPx * 0.5 * projectionMatrix[1][1] / max(d, 0.5);
        if (alpha * grow < 0.01) gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        vC = vec4(c, alpha); vS = vec4(shape, cos(spin), sin(spin), squash);
      }`, /* glsl */`
      varying vec4 vC; varying vec4 vS;
      void main(){
        vec2 q = gl_PointCoord * 2.0 - 1.0; q.y = -q.y; q = mat2(vS.y, vS.z, -vS.z, vS.y) * q; q.x /= vS.w;
        float r = length(q), a = 0.0, add = 0.0, s = vS.x; vec3 c = vC.rgb;
        if (s < 0.5) {            // petal: round with a notch, darker root
          vec2 p = q; p.x *= 1.25 - 0.35 * p.y; a = smoothstep(0.92, 0.80, length(p)) * smoothstep(-0.02, 0.06, length(p - vec2(0.0, 1.0)) - 0.32);
          c = mix(c * vec3(1.0, 0.72, 0.84), c, smoothstep(-0.9, 0.1, q.y));
        } else if (s < 1.5) { a = smoothstep(1.0, 0.0, r); a = a * a + smoothstep(0.4, 0.25, r) * 0.6; add = 0.55; }
        else if (s < 2.5) {       // leaf: pointed oval with a rib
          float w = 0.52 * (1.0 - q.y * q.y) * (1.0 - 0.25 * q.y); a = smoothstep(0.0, 0.07, w - abs(q.x));
          c = mix(c, c * 0.68, smoothstep(0.09, 0.03, abs(q.x))); c *= q.x > 0.0 ? 1.06 : 0.90;
        } else if (s < 3.5) { a = smoothstep(1.0, 0.35, r); }
        else if (s < 4.5) { vec2 p = abs(q); a = smoothstep(0.34, 0.0, r) + max(0.0, 1.0 - r) * 0.09 * (1.0 / (p.x * 9.0 + 0.12) + 1.0 / (p.y * 9.0 + 0.12)) + 0.18 * max(0.0, 1.0 - r); add = 0.7; }
        else if (s < 5.5) {       // butterfly: two pairs of wings
          vec2 p = vec2(abs(q.x), q.y); float e = min(length((p - vec2(0.46, 0.30)) * vec2(1.0, 1.12)) - 0.42, length(p - vec2(0.33, -0.36)) - 0.29);
          a = smoothstep(0.05, -0.03, e); c = mix(c * 0.45, c, smoothstep(-0.03, -0.13, e));
          float b = smoothstep(0.05, 0.0, max(p.x - 0.05, abs(q.y) - 0.5)); a = max(a, b); c = mix(c, vec3(0.28, 0.16, 0.18), b);
        } else {                  // six-armed flake
          float g = mod(atan(q.y, q.x) + 0.5236, 1.0472) - 0.5236; vec2 p = r * vec2(cos(g), abs(sin(g)));
          a = smoothstep(0.10, 0.04, p.y) * step(p.x, 0.92); a = max(a, smoothstep(0.09, 0.03, abs(p.y - (p.x - 0.52) * 0.9)) * step(0.5, p.x) * step(p.x, 0.8)); a = max(a, smoothstep(0.26, 0.2, r));
        }
        a = min(a, 1.0) * vC.a; if (a < 0.01) discard;
        ${END('c', 'a', '1.0 - add')}
      }`, glow)), 10).onBeforeRender = readPx;
  }

  // ---- per-frame ----
  const mix = (to, a, b, t) => to.copy(a).lerp(b, t);
  const S = {}, tint = new THREE.Color();
  let mood = 0, moodTo = 0;
  function update(cameraY, playerTheta, time, dt = 0) {
    const { a, b, t } = seasonBlend(cameraY), A = PAL.get(a.id), B = PAL.get(b.id);
    for (let i = 0; i < NUMS.length; i++) S[NUMS[i]] = lerp(A[NUMS[i]], B[NUMS[i]], t);
    mood += (moodTo - mood) * (1 - Math.exp(-2.5 * dt));
    tint.setRGB(1, 1, 1, THREE.LinearSRGBColorSpace).lerp(DARK, mood);
    const cx = camera.position.x, cz = camera.position.z;
    const ang = cx * cx + cz * cz > 1 ? Math.atan2(cx, cz) : playerTheta;     // the real camera angle (also right in the menu)

    U.uTime.value = time; U.uY.value = cameraY; U.uCamA.value = ang; U.uDim.value = 1 - 0.32 * mood;
    for (let i = 0; i < COLS.length; i++) mix(NAME[COLS[i]].value, A[COLS[i]], B[COLS[i]], t).multiply(tint);
    mix(U.uBark.value, A.barkL, B.barkL, t); mix(U.uLeafA.value, A.leafAL, B.leafAL, t); mix(U.uLeafB.value, A.leafBL, B.leafBL, t);
    U.uGlowK.value = S.glowK; U.uMoon.value = S.moon; U.uStars.value = S.stars; U.uAurora.value = S.aurora; U.uRay.value = S.ray * (1 - 0.5 * mood);
    U.uTypeA.value = A.type; U.uTypeB.value = B.type; U.uMix.value = t;

    // The sun hangs at the right of the view and drifts a little while orbiting.
    const sa = ang + Math.PI - lerp(A.sun[0], B.sun[0], t) - 0.04 * Math.sin(ang * 2), se = lerp(A.sun[1], B.sun[1], t);
    U.uSunR.value = lerp(A.sun[2], B.sun[2], t);
    U.uSunDir.value.set(Math.sin(sa) * Math.cos(se), Math.sin(se), Math.cos(sa) * Math.cos(se));

    // The season's landscape sinks slower than we climb (a far backdrop). Halfway through a border it is
    // all haze; there it changes places with the next one.
    const n = seasonNumber(cameraY), into = Math.max(0, cameraY) - n * SEASON_H, next = t > 0.5;
    const k = (n + (next ? 1 : 0)) % SEASONS.length, h = next ? into - SEASON_H : into;
    let y;
    if (k === 0) y = h < 14 ? -h + 0 * h : -14 - (h - 14) * 0.38;             // spring starts on the tree's real ground
    if (k === 0 && h < 0) y = 0;
    if (k === 0 && n + (next ? 1 : 0) > 0) y = -4 - Math.max(0, h) * 0.3;
    if (k) y = -7.5 - Math.max(0, h) * 0.2;
    U.uBase.value = cameraY + y - (next ? (1 - t) * 14 : t * 14);
    if (k === 0 && n === 0 && h < 14) U.uBase.value = 0;
    U.uFade.value = clamp(next ? (1 - t) * 2 : t * 2, 0, 1);
    U.uBank.value = clamp((cameraY - 8) / 16, 0, 1) * (k === 4 ? 1 : 0.9);
    land.visible = forest.visible = mark.visible = k < 4;
    if (k < 4) { land.geometry = landGeo[k]; mark.geometry = markGeo[k]; landUni.uKind.value = k; if (forestGeo[k]) forest.geometry = forestGeo[k]; else forest.visible = false; }
    starShow.value = (a.id === 'yildiz' ? 1 - t : 0) + (b.id === 'yildiz' ? t : 0); star.visible = starShow.value > 0.01;
    birdShow.value = S.birds; balloonShow.value = S.balloon; birds.visible = S.birds > 0.01; balloons.visible = S.balloon > 0.01;
    stars.visible = S.stars > 0.01; comets.visible = S.stars > 0.5; aurora.visible = S.aurora > 0.01;

    const F = U.uFog.value; scene.fog.color.setRGB(F.r * F.r, F.g * F.g, F.b * F.b, THREE.LinearSRGBColorSpace);
    const low = scene.userData.tier === 'low', dim = U.uDim.value;            // low has no reflections: a bit more plain light
    mix(hemi.color, A.ambient, B.ambient, t); mix(hemi.groundColor, A.belowL, B.belowL, t); hemi.intensity = S.hemi * dim * (low ? 1.45 : 1);
    mix(key.color, A.light, B.light, t); key.intensity = S.key * dim * (low ? 0.92 : 1);
    mix(rim.color, A.rimL, B.rimL, t); rim.intensity = S.rim * (1 + 0.3 * mood);
    U.uKeyC.value.copy(key.color).multiplyScalar(S.key / Math.PI * 0.95); U.uRimC.value.copy(rim.color);

    // Shadow box: moves up in whole shadow texels so edges do not crawl.
    const step = 2 * SH_H / key.shadow.mapSize.y / Math.cos(KEY_EL), ty = Math.round((cameraY + 0.9) / step) * step, ka = ang + KEY_AZ;
    key.target.position.set(0, ty, 0);
    key.position.set(Math.sin(ka) * Math.cos(KEY_EL) * 24, ty + Math.sin(KEY_EL) * 24, Math.cos(ka) * Math.cos(KEY_EL) * 24);
    rim.position.set(Math.sin(ang + Math.PI + 0.55) * 10, 6, Math.cos(ang + Math.PI + 0.55) * 10);
  }
  const reset = () => { mood = moodTo = 0; update(0, 0, 0, 0); };
  reset();
  return { update, reset, setMood(v) { moodTo = clamp(v || 0, 0, 1); } };
}
