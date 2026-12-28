// Atmosphere: sky dome, sun/moon, lights, fog, far scenery, clouds, sky travellers, weather.
// All movement runs in vertex shaders; update() only writes uniforms (no allocation).
// These shaders work in display (sRGB) space and melt far things into the very same sky colour.
import * as THREE from 'three';
import { SEASONS, seasonBlend, makeRng, clamp, lerp } from './config.js';

// ---- per-season mood (added to the shared palette) ----
// sun: [sideways angle, elevation, radius] in radians. key/hemi/rim = light intensities.
const MOOD = {
  bahar:    { sun: [0.175, 0.23, 0.050], sunCol: '#fffbe6', glow: '#ffe6b8', glowK: 0.55, top: '#ffffff', low: '#f7bfdc', far: '#ffeaf3', stars: 0,    aurora: 0,   birds: 1, balloon: 1, planet: 0, moon: 0, key: 2.55, hemi: 1.75, rim: 1.3, rimCol: '#ffb3d4', below: '#6fa06a', type: 0 },
  yaz:      { sun: [0.18, 0.25, 0.062], sunCol: '#fffbd0', glow: '#fff0a0', glowK: 0.75, top: '#ffffff', low: '#a5dcf7', far: '#fffbe0', stars: 0,    aurora: 0,   birds: 1, balloon: 1, planet: 0, moon: 0, key: 2.8,  hemi: 1.65, rim: 1.4, rimCol: '#fff0a0', below: '#4f9a5c', type: 1 },
  sonbahar: { sun: [0.17, 0.12, 0.080], sunCol: '#fff0b8', glow: '#ffd070', glowK: 0.85, top: '#fff0cf', low: '#ef8a63', far: '#ffdf9f', stars: 0,    aurora: 0,   birds: 1, balloon: 1, planet: 0, moon: 0, key: 2.75, hemi: 1.6,  rim: 1.7, rimCol: '#ff9a4a', below: '#a0563c', type: 2 },
  kis:      { sun: [0.18, 0.16, 0.044], sunCol: '#ffffff', glow: '#f2f8ff', glowK: 0.45, top: '#ffffff', low: '#9fbbe6', far: '#eaf6ff', stars: 0.35, aurora: 1,   birds: 0, balloon: 0, planet: 0, moon: 0, key: 2.4,  hemi: 1.75, rim: 1.4, rimCol: '#8fd0ff', below: '#7f96c4', type: 3 },
  yildiz:   { sun: [0.18, 0.23, 0.078], sunCol: '#fff6dc', glow: '#b48cff', glowK: 0.55, top: '#b98cf0', low: '#4b2a94', far: '#8a4fc0', stars: 1,    aurora: 0.3, birds: 0, balloon: 0, planet: 1, moon: 1, key: 2.7,  hemi: 2.5,  rim: 2.4, rimCol: '#ff8af0', below: '#4a3a9a', type: 4 },
};
const NUMS = ['glowK', 'stars', 'aurora', 'birds', 'balloon', 'planet', 'moon', 'key', 'hemi', 'rim'];
const raw = (hex) => new THREE.Color(hex).convertLinearToSRGB();   // display-space numbers for our shaders
const PAL = new Map(SEASONS.map((s) => { const m = MOOD[s.id]; return [s.id, {
  ...m,
  hor: raw(s.sky[0]), zen: raw(s.sky[1]), fogRaw: raw(s.fog),
  sunCol: raw(m.sunCol), glow: raw(m.glow), top: raw(m.top), low: raw(m.low), far: raw(m.far),
  fog: new THREE.Color(s.fog), light: new THREE.Color(s.light), ambient: new THREE.Color(s.ambient),
  below: new THREE.Color(m.below), rimCol: new THREE.Color(m.rimCol),
}]; }));

// ---- shared GLSL ----
const SKY_GLSL = /* glsl */`
uniform vec3 uHor, uZen, uFog, uGlow, uSunDir; uniform float uGlowK;
vec3 skyCol(vec3 d){
  float e = d.y;
  vec3 c = mix(uHor, uZen, smoothstep(-0.05, 0.38, e));
  c = mix(c, uFog, smoothstep(0.02, -0.30, e) * 0.75);
  float s = max(dot(d, uSunDir), 0.0);
  float g = pow(s, 9.0) * 0.42 + pow(s, 90.0) * 0.55;
  return mix(c, uGlow, clamp(g * uGlowK, 0.0, 1.0));
}`;
// Instances live at (angle, radius, height) and repeat around and along the tree, so a few of them
// fill an endless sky. They always sit on the far side of the trunk (within half a period of it),
// so nothing can come between the camera and the player; copies change place outside the view.
const PLACE_GLSL = /* glsl */`
uniform float uTime, uY, uCamA, uShow;
attribute vec4 aPos;   // angle, radius, height, scale
attribute vec4 aRnd;
vec3 gRad, gTan;
vec4 place(float drift, float period, float H){
  float opp = uCamA + 3.14159265;
  float da = aPos.x + drift - opp; da -= period * floor(da / period + 0.5);
  float dy = aPos.z - uY; dy -= H * floor(dy / H + 0.5);
  float a = opp + da;
  gRad = vec3(sin(a), 0.0, cos(a)); gTan = vec3(cos(a), 0.0, -sin(a));
  float edge = smoothstep(0.5, 0.42, abs(da / period)) * smoothstep(0.5, 0.44, abs(dy / H));
  float y = uY + dy;
  return vec4(gRad.x * aPos.y, y, gRad.z * aPos.y, aPos.w * edge * uShow * smoothstep(5.0, 13.0, y));
}`;

// ---- tiny geometry kit: merged, vertex-coloured ----
function kit() {
  const pos = [], nor = [], col = [], c = new THREE.Color(), n = new THREE.Matrix3(), v = new THREE.Vector3();
  return {
    add(geo, matrix, color, paint) {
      const g = geo.index ? geo.toNonIndexed() : geo, P = g.attributes.position, N = g.attributes.normal;
      n.getNormalMatrix(matrix);
      for (let i = 0; i < P.count; i++) {
        v.fromBufferAttribute(P, i);
        c.copy(paint ? paint(v) : color);
        v.applyMatrix4(matrix); pos.push(v.x, v.y, v.z);
        v.fromBufferAttribute(N, i).applyMatrix3(n).normalize(); nor.push(v.x, v.y, v.z);
        col.push(c.r, c.g, c.b);
      }
      return this;
    },
    build() {
      const g = new THREE.InstancedBufferGeometry();
      g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3));
      g.setAttribute('normal', new THREE.Float32BufferAttribute(nor, 3));
      g.setAttribute('color', new THREE.Float32BufferAttribute(col, 3));
      return g;
    },
  };
}
const UP = new THREE.Vector3(0, 1, 0);
const mat4 = (x, y, z, sx = 1, sy = sx, sz = sx, ry = 0) =>
  new THREE.Matrix4().compose(new THREE.Vector3(x, y, z), new THREE.Quaternion().setFromAxisAngle(UP, ry), new THREE.Vector3(sx, sy, sz));
// Icosphere whose normals point out from the centre (round, soft shading)
const puff = (detail) => { const g = new THREE.IcosahedronGeometry(1, detail); g.setAttribute('normal', g.attributes.position.clone()); return g; };

export function createSky(scene, camera) {
  const rng = makeRng(20240611), rand = (a, b) => a + rng() * (b - a);
  const root = new THREE.Group(); root.name = 'sky';
  scene.add(root);

  // One set of uniforms shared by every material here.
  const col = () => ({ value: new THREE.Color() }), num = (value = 0) => ({ value });
  const U = {
    uTime: num(), uY: num(), uCamA: num(), uPx: num(844),
    uHor: col(), uZen: col(), uFog: col(), uGlow: col(), uSunCol: col(), uTop: col(), uLow: col(), uFar: col(),
    uSunDir: { value: new THREE.Vector3(0, 0.3, -1) }, uGlowK: num(), uSunR: num(0.05), uMoon: num(),
    uSea: num(), uFade: num(), uStars: num(), uAurora: num(), uTypeA: num(), uTypeB: num(), uMix: num(),
  };
  const shader = (vertexShader, fragmentShader, extra = {}, own = {}) =>
    new THREE.ShaderMaterial({ uniforms: { ...U, ...own }, vertexShader, fragmentShader, ...extra });
  const both = { side: THREE.DoubleSide };
  // premultiplied alpha: one blend mode does both "paint over" and "glow"
  const glow = { transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneMinusSrcAlphaFactor };
  const add = (obj, order = 0, parent = root) => { obj.frustumCulled = false; obj.renderOrder = order; parent.add(obj); return obj; };
  const instanced = (geo, list) => {     // list of [angle, radius, height, scale]
    geo.setAttribute('aPos', new THREE.InstancedBufferAttribute(new Float32Array(list.flat()), 4));
    geo.setAttribute('aRnd', new THREE.InstancedBufferAttribute(new Float32Array(list.length * 4).map(() => rng()), 4));
    geo.instanceCount = list.length;
    return geo;
  };

  // ---- lights and fog ----
  const hemi = new THREE.HemisphereLight(0xffffff, 0xffffff, 1.7);
  const key = new THREE.DirectionalLight(0xffffff, 2.5), rim = new THREE.DirectionalLight(0xffffff, 1.3);
  root.add(hemi, key, rim);
  scene.fog = new THREE.Fog(0xffffff, 19.5, 45);

  // ---- dome: gradient, sun/moon, sea of clouds far below. Drawn after the opaque things to save fill. ----
  add(new THREE.Mesh(new THREE.SphereGeometry(1, 24, 16), shader(/* glsl */`
    varying vec3 vD;
    void main(){ vD = position; vec4 p = projectionMatrix * vec4(mat3(viewMatrix) * position, 1.0); gl_Position = p.xyww; gl_Position.z *= 0.99999; }`,
  /* glsl */`
    ${SKY_GLSL}
    uniform vec3 uSunCol, uTop, uLow, uFar; uniform float uSunR, uMoon, uSea, uTime;
    varying vec3 vD;
    float puffs(float a, float k, float s){ return abs(sin(a*k + s)) * 0.6 + abs(sin(a*k*2.0 + s*2.7)) * 0.28 + abs(sin(a*k*4.0 - s)) * 0.12; }
    void main(){
      vec3 d = normalize(vD);
      vec3 c = skyCol(d);
      // sun or moon
      vec3 r = normalize(cross(uSunDir, vec3(0.0,1.0,0.0))), u = cross(r, uSunDir);
      vec2 q = vec2(dot(d, r), dot(d, u)) / uSunR;
      float l = dot(d, uSunDir) > 0.0 ? length(q) : 9.0;
      c = mix(c, uSunCol, smoothstep(2.1, 1.0, l) * 0.22 + smoothstep(3.4, 1.0, l) * 0.13);
      float cr = smoothstep(0.30, 0.24, length(q - vec2(-0.32, 0.28))) + smoothstep(0.20, 0.15, length(q - vec2(0.36, -0.12))) + smoothstep(0.15, 0.10, length(q - vec2(-0.12, -0.48))) + smoothstep(0.13, 0.09, length(q - vec2(0.25, 0.52)));
      vec3 disc = mix(uSunCol, uSunCol * vec3(0.80, 0.76, 0.90), uMoon * min(cr, 1.0) * 0.8);
      disc *= 1.0 - uMoon * 0.28 * smoothstep(0.2, 1.3, length(q - vec2(0.45, 0.4)));
      c = mix(c, disc, smoothstep(1.0, 0.93, l));
      if (d.y < 0.12 && uSea > 0.001) {
        float a = atan(d.x, d.z);
        for (int i = 0; i < 3; i++) {
          float f = float(i);
          float top = 0.015 - f * 0.115 + puffs(a + uTime * 0.0012 * (f + 1.0), 7.0 - f, f * 2.1) * (0.055 + f * 0.018);
          float m = smoothstep(0.0, 0.006, top - d.y);
          vec3 k = mix(mix(uTop, uFar, 0.35), mix(uLow, uFog, 0.45), smoothstep(0.0, 0.13 + f * 0.03, top - d.y));
          c = mix(c, k, (0.42 + f * 0.2) * m * uSea);
        }
      }
      c += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;   // no banding
      gl_FragColor = vec4(c, 1.0);
    }`, { side: THREE.BackSide, depthWrite: false })), 1000);

  // ---- scenery near the ground: meadow with hills, forest, giant neighbour trees ----
  const FLAT_FRAG = 'varying vec3 vC; void main(){ gl_FragColor = vec4(vC, 1.0); }';
  const LAND_LIGHT = /* glsl */`
    ${SKY_GLSL}
    uniform float uFade, uTime, uCamA; varying vec3 vC;
    vec3 land(vec3 col, vec3 w, vec3 n){
      vec3 v = w - cameraPosition; float dist = length(v);
      vec3 kd = normalize(vec3(sin(uCamA + 0.6), 0.9, cos(uCamA + 0.6)));
      col *= mix(vec3(0.76, 0.80, 0.92), vec3(1.10, 1.07, 0.98), 0.5 + 0.5 * dot(n, kd));
      float h = 1.0 - exp(-max(dist - 19.0, 0.0) * 0.019);
      return mix(col, skyCol(v / dist), clamp(max(h, uFade), 0.0, 1.0));
    }`;
  const land = new THREE.Group(); root.add(land);
  const groundY = (a, r) => {
    const k = clamp((r - 20) / 40, 0, 1);
    return -5.2 + k * k * 11 + k * (2.6 * Math.sin(a * 3 + 1) + 2.2 * Math.sin(a * 5 + r * 0.12) + 1.4 * Math.sin(a * 8 - r * 0.2)) + 0.25 * Math.sin(a * 4 + r * 0.6) * clamp((r - 5) / 6, 0, 1);
  };
  {
    const SEG = 60, R = [1.5, 5, 8, 11, 14, 18, 23, 29, 36, 44, 53, 63, 76], p = [], n = [], c = [], idx = [];
    const g1 = raw('#a5dc6a'), g2 = raw('#6fc26a'), g3 = raw('#f5b6d2'), t = new THREE.Color(), nv = new THREE.Vector3();
    R.forEach((r, j) => { for (let i = 0; i < SEG; i++) {
      const a = (i + (j % 2) * 0.5) / SEG * Math.PI * 2, y = groundY(a, r);
      p.push(Math.sin(a) * r, y, Math.cos(a) * r);
      const dr = (groundY(a, r + 0.5) - y) * 2, da = (groundY(a + 0.02, r) - y) / (0.02 * r);
      nv.set(-dr * Math.sin(a) - da * Math.cos(a), 1, -dr * Math.cos(a) + da * Math.sin(a)).normalize(); n.push(nv.x, nv.y, nv.z);
      t.copy(g1).lerp(g2, 0.5 + 0.5 * Math.sin(a * 5 + r * 0.35)).lerp(g3, r > 24 ? 0.4 * Math.pow(0.5 + 0.5 * Math.sin(a * 11 - r * 0.8), 4) : 0); c.push(t.r, t.g, t.b);
      if (j < R.length - 1) {
        const A = j * SEG + i, B = j * SEG + (i + 1) % SEG, C = A + SEG, D = B + SEG;
        if (j % 2) idx.push(A, D, B, A, C, D); else idx.push(A, C, B, B, C, D);
      }
    } });
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(n, 3)); g.setAttribute('color', new THREE.Float32BufferAttribute(c, 3)); g.setIndex(idx);
    add(new THREE.Mesh(g, shader(`attribute vec3 color; ${LAND_LIGHT}
      void main(){ vC = land(color, position, normal); gl_Position = projectionMatrix * viewMatrix * vec4(position, 1.0); }`, FLAT_FRAG, both)), 0, land);
  }
  const TREE_VERT = /* glsl */`
    attribute vec3 color; attribute vec4 aPos, aRnd; ${LAND_LIGHT}
    uniform vec3 uTintA, uTintB, uTintC;
    void main(){
      float s = sin(aPos.x), c = cos(aPos.x), t = aRnd.x * 6.283, a = sin(t), b = cos(t);
      // trees on the camera's side vanish: they could only block the view
      vec3 p = position * aPos.w * step(cos(aPos.x - uCamA), 0.3); p.y *= 0.85 + aRnd.y * 0.4; vec3 n = normal;
      p.xz = mat2(b, a, -a, b) * p.xz; n.xz = mat2(b, a, -a, b) * n.xz;
      p.x += sin(uTime * 0.9 + aRnd.z * 9.0) * 0.012 * p.y;
      vec3 w = vec3(s * aPos.y, aPos.z, c * aPos.y) + p;
      vec3 tint = aRnd.w < 0.4 ? uTintA : aRnd.w < 0.72 ? uTintB : uTintC;
      vC = land(mix(color, color * tint, step(0.7, color.b)), w, n);      // near-white = leaves, tinted per tree
      gl_Position = projectionMatrix * viewMatrix * vec4(w, 1.0);
    }`;
  const tints = (a, b, c) => ({ uTintA: { value: raw(a) }, uTintB: { value: raw(b) }, uTintC: { value: raw(c) } });
  {
    const wood = raw('#9a6a55'), leaf = raw('#ffffff'), leaf2 = raw('#ececec'), P0 = puff(0), P1 = puff(1);
    const small = kit().add(new THREE.CylinderGeometry(0.12, 0.2, 1.4, 5, 1, true), mat4(0, 0.6, 0), wood)
      .add(P0, mat4(0, 1.9, 0, 1, 0.95, 1), leaf).add(P0, mat4(0.5, 1.45, 0.3, 0.7), leaf2).add(P0, mat4(-0.55, 1.5, -0.2, 0.68), leaf2);
    const list = [];
    for (let i = 0; i < 72; i++) { const a = i * 2.39996, r = 22 + 38 * Math.pow(i / 72, 0.9) + rand(-0.7, 1); list.push([a, r, groundY(a, r) - 0.15, rand(1.1, 1.9) * (1 + r * 0.014)]); }
    add(new THREE.Mesh(instanced(small.build(), list), shader(TREE_VERT, FLAT_FRAG, {}, tints('#ff9ec6', '#8bd56a', '#ffc9de'))), 0, land);

    const big = kit(), H = 22;
    big.add(new THREE.CylinderGeometry(0.62, 1.15, H, 8, 3, true), mat4(0, H / 2, 0), wood).add(new THREE.CylinderGeometry(1.05, 2.3, 2.4, 8, 1, true), mat4(0, 1.2, 0), wood);
    [[0, 23, 0, 4.0], [2.9, 20.5, 1, 2.7], [-2.8, 21, -0.8, 2.9], [0.4, 20.4, -2.8, 2.5], [-0.8, 20, 2.8, 2.5], [2.1, 13.5, 0.6, 1.5], [-1.9, 10.4, 0.4, 1.25], [-1.7, 16.0, 1.4, 1.35]]
      .forEach(([x, y, z, s], i) => big.add(P1, mat4(x, y, z, s, s * 0.74, s, i), i % 2 ? leaf2 : leaf));
    const giants = [];
    for (let i = 0; i < 8; i++) { const a = i / 8 * Math.PI * 2 + rand(-0.16, 0.16), r = 27 + (i % 3) * 11 + rand(-1, 2); giants.push([a, r, groundY(a, r) - 0.6, rand(0.9, 1.35) * (1 + (i % 3) * 0.22)]); }
    add(new THREE.Mesh(instanced(big.build(), giants), shader(TREE_VERT, FLAT_FRAG, {}, tints('#ffa3c8', '#ffd0e2', '#a8e87c'))), 0, land);
  }

  // ---- floating things that share one lighting recipe ----
  const FLOAT_VERT = (body, varyings = '') => /* glsl */`
    ${varyings}
    attribute vec3 color; uniform vec3 uTop, uLow, uSunCol; varying vec3 vC;
    ${SKY_GLSL} ${PLACE_GLSL}
    vec3 finish(vec3 col, vec3 w, float k){ vec3 v = w - cameraPosition; float d = length(v); return mix(col, skyCol(v / d), 1.0 - exp(-max(d - 20.0, 0.0) * k)); }
    void main(){ ${body} gl_Position = projectionMatrix * viewMatrix * vec4(w, 1.0); }`;

  // clouds
  {
    const P = puff(1), w = raw('#ffffff'), k = kit();
    [[0, 0, 0, 1.25, 0.95, 1.0], [1.35, -0.18, 0.1, 0.92, 0.7, 0.8], [-1.4, -0.2, 0, 0.98, 0.72, 0.8], [0.62, 0.42, -0.25, 0.8, 0.72, 0.7]].forEach(([x, y, z, a, b, c]) => k.add(P, mat4(x, y, z, a, b, c), w));
    const list = [];
    for (let i = 0; i < 28; i++) { const r = 17 + 25 * Math.pow((i * 0.618) % 1, 0.8); list.push([i * 1.9416, r, (i + 0.5) * 80 / 28 + rand(-1, 1), rand(0.95, 1.6) * (0.6 + r * 0.032)]); }
    add(new THREE.Mesh(instanced(k.build(), list), shader(FLOAT_VERT(/* glsl */`
      vec4 o = place(uTime * 0.006 * (0.5 + aRnd.x), 3.14159265, 80.0);
      float side = aRnd.w > 0.5 ? 1.0 : -1.0;
      vec3 p = position; p.y = p.y < -0.32 ? -0.32 + (p.y + 0.32) * 0.3 : p.y;      // flat bellies
      p *= vec3((0.85 + aRnd.y * 0.5) * side, 0.8 + aRnd.z * 0.35, 1.0) * o.w;
      vec3 w = o.xyz + gTan * p.x + gRad * p.z + vec3(0.0, p.y + sin(uTime * 0.5 + aRnd.x * 20.0) * 0.25, 0.0);
      vec3 n = normalize(gTan * normal.x * side + gRad * normal.z + vec3(0.0, normal.y, 0.0));
      vec3 col = mix(uLow, uTop, smoothstep(-0.55, 0.75, n.y * 0.75 + position.y * 0.3));
      col = mix(col, uSunCol, 0.35 * pow(max(dot(n, uSunDir), 0.0), 2.0));
      vC = finish(col, w, 0.016);`), FLAT_FRAG, both, { uShow: { value: 1 } })));
  }

  // birds: small gliding flocks, wings flap in the shader
  const birdShow = { value: 1 };
  let birds;
  {
    const g = new THREE.InstancedBufferGeometry();
    // x = wing span, z = length; two bent wings, body, tail
    const v = [0, 0, 0.22, 0, 0, -0.16, 0.55, 0, 0.02, 0.55, 0, 0.02, 0, 0, -0.16, 1.1, 0, -0.2, 0, 0, 0.22, -0.55, 0, 0.02, 0, 0, -0.16, -0.55, 0, 0.02, -1.1, 0, -0.2, 0, 0, -0.16, 0, 0.06, 0.42, 0.09, 0, -0.1, -0.09, 0, -0.1, 0, 0, -0.1, 0.12, 0, -0.42, -0.12, 0, -0.42];
    g.setAttribute('position', new THREE.Float32BufferAttribute(v, 3));
    g.setAttribute('color', new THREE.Float32BufferAttribute(new Float32Array(v.length).fill(1), 3));
    const list = [];
    for (let f = 0; f < 4; f++) for (let i = 0; i < 5; i++) { const s = i % 2 ? 1 : -1, k = Math.ceil(i / 2); list.push([f * 0.83 - k * 0.055, 20 + f * 4 + s * k * 1.1, f * 15 + 9 + s * k * 0.55 + rand(-0.2, 0.2), rand(0.75, 0.95) + f * 0.08]); }
    birds = add(new THREE.Mesh(instanced(g, list), shader(FLOAT_VERT(/* glsl */`
      vec4 o = place(uTime * 0.05, 1.5707963, 60.0);
      float x = abs(position.x), f = sin(uTime * 7.0 + aRnd.x * 6.3) * (0.55 + 0.45 * sin(uTime * 0.7 + aRnd.y * 6.3));
      vec3 p = vec3(position.x * (1.0 - 0.15 * abs(f)), position.y + 0.12 + f * x * 0.55 - x * x * f * 0.12 + x * 0.16, position.z) * o.w;
      vec3 w = o.xyz + gTan * (p.z - p.x * 0.45) + gRad * p.x * 0.75 + vec3(0.0, p.y + sin(uTime * 0.6 + aRnd.z) * 0.3, 0.0);
      vC = finish(mix(uLow * 0.55 + vec3(0.04, 0.05, 0.14), uTop, x * 0.35), w, 0.010);`), FLAT_FRAG, both, { uShow: birdShow })));
  }

  // hot-air balloons (pure red marks the stripes that take the balloon's own colour)
  const balloonShow = { value: 1 };
  let balloons;
  {
    const mark = raw('#ff0000'), cream = raw('#fff3d6'), gold = raw('#ffc83d'), basket = raw('#a9683c'), rope = raw('#7a4f3a');
    const env = new THREE.SphereGeometry(1, 16, 9), P = env.attributes.position;
    for (let i = 0; i < P.count; i++) { const y = P.getY(i); if (y < 0) P.setXYZ(i, P.getX(i) * (1 + y * 0.21), y * 1.32, P.getZ(i) * (1 + y * 0.21)); }
    const flat = env.toNonIndexed(), Q = flat.attributes.position, cols = [];
    const mid = (f, t) => (f.call(Q, t) + f.call(Q, t + 1) + f.call(Q, t + 2)) / 3;
    for (let t = 0; t < Q.count; t += 3) {
      const s = Math.floor((Math.atan2(mid(Q.getX, t), mid(Q.getZ, t)) / (Math.PI * 2) + 1) * 8 + 1e-3);
      const c = mid(Q.getY, t) > 0.86 ? gold : s % 2 ? cream : mark; cols.push(c, c, c);
    }
    let q = 0;
    const k = kit().add(flat, mat4(0, 0, 0), null, () => cols[q++])
      .add(new THREE.CylinderGeometry(0.2, 0.15, 0.24, 8, 1), mat4(0, -1.85, 0), basket).add(new THREE.CylinderGeometry(0.22, 0.22, 0.06, 8, 1), mat4(0, -1.71, 0), gold);
    for (const [x, z] of [[1, 1], [1, -1], [-1, 1], [-1, -1]]) k.add(new THREE.BoxGeometry(0.02, 0.5, 0.02), mat4(x * 0.14, -1.48, z * 0.14), rope);
    const list = [[0.3, 26, 14, 2.2], [1.15, 19, 34, 1.6], [0.62, 33, 47, 2.8], [1.75, 24, 63, 2.0]];
    balloons = add(new THREE.Mesh(instanced(k.build(), list), shader(FLOAT_VERT(/* glsl */`
      vec4 o = place(uTime * 0.012, 2.0943951, 72.0); o.y += sin(uTime * 0.4 + aRnd.x * 6.3) * 0.7;
      float ro = uTime * 0.15 + aRnd.w * 6.3, cs = cos(ro), sn = sin(ro);
      vec3 p = position, n = normal; p.xz = mat2(cs, sn, -sn, cs) * p.xz; n.xz = mat2(cs, sn, -sn, cs) * n.xz;
      p.x += p.y * sin(uTime * 0.7 + aRnd.z * 6.3) * 0.05; p *= o.w;
      vec3 w = o.xyz + gTan * p.x + gRad * p.z + vec3(0.0, p.y, 0.0);
      vec3 nn = normalize(gTan * n.x + gRad * n.z + vec3(0.0, n.y, 0.0));
      float l = 0.5 + 0.5 * dot(nn, normalize(vec3(sin(uCamA + 0.6), 0.9, cos(uCamA + 0.6)))), h = aPos.w;
      vec3 base = color;
      if (base.r > 0.99 && base.g < 0.01) base = h < 1.8 ? vec3(1.0, 0.42, 0.45) : h < 2.1 ? vec3(0.62, 0.45, 0.92) : h < 2.5 ? vec3(0.20, 0.70, 0.90) : vec3(1.0, 0.55, 0.25);
      vC = finish(base * mix(uLow * 0.55 + 0.12, vec3(1.08), smoothstep(0.1, 0.85, l)), w, 0.010);`), FLAT_FRAG, {}, { uShow: balloonShow })));
  }

  // planets, some with rings
  const planetShow = { value: 0 };
  let planets;
  {
    const ringA = raw('#ffe9b0'), ringB = raw('#c8a0ff'), ring = new THREE.RingGeometry(1.38, 2.05, 36, 2); ring.rotateX(-Math.PI / 2);
    const g = kit().add(new THREE.SphereGeometry(1, 18, 12), mat4(0, 0, 0), ringA)
      .add(ring, mat4(0, 0, 0), null, (v) => (Math.hypot(v.x, v.z) > 1.75 ? ringB : ringA)).build();
    const N = g.attributes.position.count, flag = new Float32Array(N).fill(1, N - 36 * 2 * 6);
    g.setAttribute('aRing', new THREE.BufferAttribute(flag, 1));
    const list = [[0.1, 28, 5, 2.4], [0.75, 38, 17, 3.6], [1.2, 21, 29, 1.3], [0.4, 34, 38, 2.1], [1.0, 27, 50, 2.9], [0.0, 40, 61, 3.4]];
    planets = add(new THREE.Mesh(instanced(g, list), shader(FLOAT_VERT(/* glsl */`
      vec4 o = place(uTime * 0.004, 1.5707963, 66.0);
      vec3 p = position * mix(1.0, step(2.2, aPos.w), aRing), n = normal;     // the big ones have rings
      float t = 0.38 + aRnd.y * 0.25, c = cos(t), s = sin(t);
      p.yz = mat2(c, s, -s, c) * p.yz; n.yz = mat2(c, s, -s, c) * n.yz;
      t = (aRnd.z - 0.5) * 0.9; c = cos(t); s = sin(t);
      p.xy = mat2(c, s, -s, c) * p.xy; n.xy = mat2(c, s, -s, c) * n.xy;
      p *= o.w;
      vec3 w = o.xyz + gTan * p.x + gRad * p.z + vec3(0.0, p.y + sin(uTime * 0.3 + aRnd.x * 6.0) * 0.3, 0.0);
      vN = normalize(gTan * n.x + gRad * n.z + vec3(0.0, n.y, 0.0)); vP = position; vRing = aRing; vR = vec2(aRnd.x, fract(aPos.x * 2.7)); vC = color;
      vHaze = skyCol(normalize(w - cameraPosition));`, 'attribute float aRing; varying vec3 vP, vN, vHaze; varying float vRing; varying vec2 vR;'),
    /* glsl */`
      varying vec3 vC, vP, vN, vHaze; varying float vRing; varying vec2 vR; uniform float uCamA;
      void main(){
        float h = vR.y; vec3 A = h < 0.34 ? vec3(1.0, 0.62, 0.50) : h < 0.67 ? vec3(0.42, 0.88, 0.92) : vec3(1.0, 0.52, 0.82);
        vec3 B = h < 0.34 ? vec3(1.0, 0.86, 0.60) : h < 0.67 ? vec3(0.45, 0.58, 1.0) : vec3(0.72, 0.42, 1.0);
        vec3 c = mix(A, B, smoothstep(-0.25, 0.25, sin(vP.y * 7.0 + vR.x * 9.0 + sin(vP.x * 3.0) * 0.25)));
        float l = dot(normalize(vN), normalize(vec3(sin(uCamA + 0.9), 0.9, cos(uCamA + 0.9))));
        c *= mix(vec3(0.42, 0.34, 0.72), vec3(1.08), smoothstep(-0.45, 0.65, l));
        if (vRing > 0.5) { if (abs(length(vP.xz) - 1.76) < 0.035) discard; c = vC; }
        gl_FragColor = vec4(mix(c, vHaze, 0.22), 1.0);
      }`, both, { uShow: planetShow })));
  }

  // Things glued to the far sky: direction d -> clip space just before the dome
  const FAR = 'vec4 cp = projectionMatrix * vec4(mat3(viewMatrix) * d, 1.0); gl_Position = cp.xyww; gl_Position.z *= 0.9999;';
  const size = new THREE.Vector2(), readPx = (r) => { U.uPx.value = r.getDrawingBufferSize(size).y; };
  const points = (p, r) => { const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(p, 3)); g.setAttribute('aRnd', new THREE.BufferAttribute(r, 4)); return g; };

  // ---- twinkling stars ----
  let stars;
  {
    const N = 900, p = new Float32Array(N * 3), r = new Float32Array(N * 4);
    for (let i = 0; i < N; i++) { const y = rand(-0.45, 0.8), a = rng() * Math.PI * 2, s = Math.sqrt(1 - y * y); p.set([Math.sin(a) * s, y, Math.cos(a) * s], i * 3); r.set([rng(), Math.pow(rng(), 5), rng(), rng()], i * 4); }
    stars = add(new THREE.Points(points(p, r), shader(/* glsl */`
      attribute vec4 aRnd; uniform float uTime, uStars, uPx; varying vec4 vC; varying float vBig;
      void main(){
        vec3 d = position; ${FAR}
        float tw = 0.6 + 0.4 * sin(uTime * (1.2 + aRnd.x * 2.6) + aRnd.z * 40.0);
        gl_PointSize = uPx * (0.0042 + aRnd.y * 0.019) * (0.8 + 0.2 * tw);
        vec3 c = aRnd.w < 0.6 ? vec3(1.0, 0.98, 0.94) : aRnd.w < 0.8 ? vec3(0.62, 0.95, 1.0) : vec3(1.0, 0.75, 0.97);
        vBig = smoothstep(0.1, 0.4, aRnd.y);
        // faint stars (winter) only high up
        vC = vec4(c, tw * uStars * mix(smoothstep(-0.1, 0.35, d.y), 1.0, smoothstep(0.35, 0.9, uStars)) * smoothstep(-0.45, -0.2, d.y));
      }`, /* glsl */`
      varying vec4 vC; varying float vBig;
      void main(){
        vec2 q = abs(gl_PointCoord * 2.0 - 1.0); float r = length(q);
        float core = smoothstep(mix(0.8, 0.30, vBig), 0.0, r);
        float ray = vBig * max(0.0, 1.0 - r) * (0.05 / (q.x + 0.05) + 0.05 / (q.y + 0.05));
        float a = min(core + ray, 1.0) * vC.a; gl_FragColor = vec4(vC.rgb * a, a * 0.3);
      }`, glow)), 1001);
    stars.onBeforeRender = readPx;
  }

  // ---- shooting stars: three streaks across the far sky, each on its own clock ----
  let meteors;
  {
    const g = new THREE.InstancedBufferGeometry();
    g.setAttribute('position', new THREE.Float32BufferAttribute([0, -1, 0, 1, -1, 0, 1, 1, 0, 0, -1, 0, 1, 1, 0, 0, 1, 0], 3));
    g.setAttribute('aSeed', new THREE.InstancedBufferAttribute(new Float32Array([0.13, 0.31, 0.62, 0.77, 0.9, 0.05]), 2)); g.instanceCount = 3;
    meteors = add(new THREE.Mesh(g, shader(/* glsl */`
      attribute vec2 aSeed; uniform float uTime, uStars, uCamA; varying vec3 vK;
      float h(float n){ return fract(sin(n * 91.345) * 4758.545); }
      void main(){
        float T = 4.5 + aSeed.x * 3.0, k = uTime / T + aSeed.y, n = floor(k), f = fract(k) * T / 1.1;     // 1.1 s flight
        float side = h(n + aSeed.x) > 0.5 ? 1.0 : -1.0;
        float a0 = side * (0.02 + 0.18 * h(n * 1.7 + aSeed.y)), e0 = 0.24 + 0.2 * h(n * 2.3 + aSeed.x);
        vec2 dir = normalize(vec2(side * 0.75, -0.62));
        vec2 q = vec2(a0, e0) + dir * (f * 0.34 - (1.0 - position.x) * 0.17 * min(f * 3.0, 1.0)) + vec2(-dir.y, dir.x) * position.y * 0.0045 * position.x;
        float A = uCamA + 3.14159265 - q.x; vec3 d = vec3(sin(A) * cos(q.y), sin(q.y), cos(A) * cos(q.y));
        ${FAR}
        vK = vec3(position.xy, (f < 1.0 ? sin(f * 3.14159) : 0.0) * smoothstep(0.5, 1.0, uStars));
        if (vK.z <= 0.0) gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
      }`, /* glsl */`
      varying vec3 vK;
      void main(){ float a = vK.x * vK.x * (1.0 - vK.y * vK.y) * vK.z; gl_FragColor = vec4(mix(vec3(0.6, 0.85, 1.0), vec3(1.0), vK.x) * a, a * 0.4); }`, { ...glow, ...both })), 1002);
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
        float x = vK.x, t = uTime;
        float ray = 0.62 + 0.24 * sin(x * 46.0 + t * 0.9 + vK.z * 3.0) + 0.14 * sin(x * 103.0 - t * 1.4);
        float a = smoothstep(0.0, 0.10, vK.y) * pow(max(1.0 - vK.y, 0.0), 1.6) * ray * vK.w * (0.65 + 0.35 * sin(x * 3.0 + t * 0.4 + vK.z * 2.0)) * uAurora * 0.95
          * smoothstep(uSunR * 0.95, uSunR * 2.0, distance(vD, uSunDir));      // behind the sun and moon
        vec3 c = mix(vec3(0.25, 1.0, 0.68), vec3(0.72, 0.42, 1.0), smoothstep(0.05, 0.75, vK.y + vK.z * 0.12));
        gl_FragColor = vec4(c * a, a * 0.75);
      }`, { ...glow, ...both })), 1003);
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
          sz = 0.27; spin = t * 1.3 + ph; squash = 0.35 + 0.65 * abs(cos(t * 1.7 + ph)); c = aRnd.w < 0.4 ? vec3(1.0, 0.62, 0.78) : aRnd.w < 0.75 ? vec3(1.0, 0.80, 0.89) : vec3(1.0, 0.95, 0.97);
        } else if (k < 1.5) {     // pollen, now and then a butterfly
          vel = vec3(0.12, 0.22, 0.08); sway = vec3(sin(t * 0.7 + ph), 0.6 * sin(t * 0.9 + ph * 2.0), cos(t * 0.6 + ph)) * 0.6;
          sz = 0.15; spin = 0.0; c = vec3(1.0, 0.93, 0.50); alpha = 0.55 + 0.4 * sin(t * 1.8 + ph);
          if (aRnd.w > 0.88) { shape = 5.0; sz = 0.55; sway += vec3(sin(t * 1.3 + ph), 0.5 * sin(t * 2.9 + ph), cos(t * 1.1 + ph)); spin = 0.35 * sin(t * 1.3 + ph); squash = 0.25 + 0.75 * abs(sin(t * 9.0 + ph)); alpha = 1.0;
            c = aRnd.w < 0.92 ? vec3(1.0, 0.58, 0.20) : aRnd.w < 0.96 ? vec3(0.98, 0.45, 0.72) : vec3(1.0, 0.98, 0.92); }
        } else if (k < 2.5) {     // autumn leaves
          vel = vec3(0.7, -1.45, 0.25); sway = vec3(sin(t * 1.3 + ph), 0.35 * cos(t * 2.6 + ph), cos(t * 1.0 + ph)) * 0.95;
          sz = 0.42; spin = 1.4 * sin(t * 1.3 + ph) + ph; squash = 0.35 + 0.65 * abs(cos(t * 1.5 + ph)); c = aRnd.w < 0.4 ? vec3(0.98, 0.45, 0.10) : aRnd.w < 0.7 ? vec3(0.86, 0.22, 0.16) : vec3(1.0, 0.78, 0.22);
          grow *= step(0.4, aRnd.x);
        } else if (k < 3.5) {     // snow
          vel = vec3(0.3, -1.25, 0.15); sway = vec3(sin(t * 0.9 + ph), 0.0, cos(t * 0.8 + ph)) * 0.45;
          sz = 0.14 + 0.13 * aRnd.w * aRnd.w; spin = t * 0.6 + ph; c = vec3(1.0); shape = 3.0; if (aRnd.w > 0.8) { shape = 6.0; sz = 0.38; }
        } else {                  // stardust
          vel = vec3(0.06, 0.28, -0.05); sway = vec3(sin(t * 0.5 + ph), sin(t * 0.4 + ph), cos(t * 0.5 + ph)) * 0.35;
          sz = 0.17 + 0.30 * aRnd.w * aRnd.w; spin = 0.0; c = aRnd.x < 0.4 ? vec3(0.50, 0.98, 1.0) : aRnd.x < 0.7 ? vec3(1.0, 0.55, 0.95) : vec3(1.0, 0.93, 0.55); alpha = 0.15 + 0.85 * pow(0.5 + 0.5 * sin(t * (1.2 + aRnd.x * 2.0) + ph), 2.0);
        }
        const vec3 B = vec3(34.0, 36.0, 34.0);
        vec3 q = position * B + vel * v * t + sway - vec3(0.0, uY, 0.0); q -= B * floor(q / B + 0.5);
        vec3 e = abs(q) / B; alpha *= smoothstep(0.5, 0.45, max(e.x, max(e.y, e.z)));
        vec4 mv = viewMatrix * vec4(q + vec3(0.0, uY, 0.0), 1.0);
        float d = -mv.z, dc = length(cameraPosition.xz);        // dc = distance camera to tree axis
        // In front of the player (and it stands 4.6 before the axis): few, small and faint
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
        gl_FragColor = vec4(c * a, a * (1.0 - add));
      }`, glow)), 1010).onBeforeRender = readPx;
  }

  // ---- per-frame ----
  const mix = (to, a, b, t) => to.copy(a).lerp(b, t);
  const S = {};
  function update(cameraY, playerTheta, time) {
    const { a, b, t } = seasonBlend(cameraY), A = PAL.get(a.id), B = PAL.get(b.id);
    for (let i = 0; i < NUMS.length; i++) S[NUMS[i]] = lerp(A[NUMS[i]], B[NUMS[i]], t);
    const cx = camera.position.x, cz = camera.position.z;
    const ang = cx * cx + cz * cz > 1 ? Math.atan2(cx, cz) : playerTheta;     // the real camera angle (also right in the menu)

    U.uTime.value = time; U.uY.value = cameraY; U.uCamA.value = ang;
    mix(U.uHor.value, A.hor, B.hor, t); mix(U.uZen.value, A.zen, B.zen, t); mix(U.uFog.value, A.fogRaw, B.fogRaw, t);
    mix(U.uGlow.value, A.glow, B.glow, t); mix(U.uSunCol.value, A.sunCol, B.sunCol, t);
    mix(U.uTop.value, A.top, B.top, t); mix(U.uLow.value, A.low, B.low, t); mix(U.uFar.value, A.far, B.far, t);
    U.uGlowK.value = S.glowK; U.uMoon.value = S.moon; U.uStars.value = S.stars; U.uAurora.value = S.aurora;
    U.uTypeA.value = A.type; U.uTypeB.value = B.type; U.uMix.value = t;

    // The sun hangs at the right of the view and drifts a little while orbiting.
    const sa = ang + Math.PI - lerp(A.sun[0], B.sun[0], t) - 0.04 * Math.sin(ang * 2), se = lerp(A.sun[1], B.sun[1], t);
    U.uSunR.value = lerp(A.sun[2], B.sun[2], t);
    U.uSunDir.value.set(Math.sin(sa) * Math.cos(se), Math.sin(se), Math.cos(sa) * Math.cos(se));

    // Near the ground the land shows; higher up it melts and a sea of clouds takes over.
    const h = clamp((cameraY - 12) / 24, 0, 1);
    U.uFade.value = h * h * (3 - 2 * h); land.visible = h < 1;
    U.uSea.value = clamp((cameraY - 16) / 22, 0, 1);
    birdShow.value = S.birds; balloonShow.value = S.balloon; planetShow.value = S.planet;
    birds.visible = S.birds > 0.01; balloons.visible = S.balloon > 0.01; planets.visible = S.planet > 0.01;
    stars.visible = S.stars > 0.01; meteors.visible = S.stars > 0.5; aurora.visible = S.aurora > 0.01;

    mix(scene.fog.color, A.fog, B.fog, t);
    mix(hemi.color, A.ambient, B.ambient, t); mix(hemi.groundColor, A.below, B.below, t); hemi.intensity = S.hemi;
    mix(key.color, A.light, B.light, t); key.intensity = S.key;
    mix(rim.color, A.rimCol, B.rimCol, t); rim.intensity = S.rim;
    key.position.set(Math.sin(ang + 0.6) * 10, 9, Math.cos(ang + 0.6) * 10);
    rim.position.set(Math.sin(ang + Math.PI + 0.5) * 10, 6, Math.cos(ang + Math.PI + 0.5) * 10);
  }
  const reset = () => update(0, 0, 0);
  reset();
  return { update, reset };
}
