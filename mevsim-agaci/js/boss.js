// Boss fights: draws what boss-rules.js decides. Models are built when their arena comes near.
import * as THREE from 'three';
import { ORBIT_R, TRUNK_R, ARENA_H, SEASONS, TAU, clamp, damp, wrapAngle } from "./config.js";
import { hurt } from './player.js';
import { toyMaterial, paint, merge, lump, ball, lathe, taperTube } from './kit.js';
import { INTRO, SPECS, createFight, startFight, stepFight, stepBarrier, resetFight } from './boss-rules.js';
import { MODELS, bossMaterials, miniBee, tint, at, smooth, sat } from './boss-models.js';

const R = ORBIT_R, NEAR = 34;
const v3 = new THREE.Vector3(), m4 = new THREE.Matrix4(), quat = new THREE.Quaternion(), eul = new THREE.Euler(0, 0, 0, 'YXZ'), scl = new THREE.Vector3(), col = new THREE.Color();
const OUT = '\n#include <tonemapping_fragment>\n#include <colorspace_fragment>\n';   // includes need their own lines
const NOISE = `float h2(vec2 p){ return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
  float n2(vec2 p){ vec2 i = floor(p), f = fract(p); f = f*f*(3.0-2.0*f); return mix(mix(h2(i), h2(i+vec2(1,0)), f.x), mix(h2(i+vec2(0,1)), h2(i+vec2(1,1)), f.x), f.y); }`;

// Pool of instances written from scratch every frame
function instances(scene, geo, mat, cap, tinted = false, cast = true) {
  const m = new THREE.InstancedMesh(geo, mat, cap);
  m.instanceMatrix.setUsage(THREE.DynamicDrawUsage); m.frustumCulled = false; m.visible = false; m.castShadow = cast; m.count = 0;
  if (tinted) m.instanceColor = new THREE.InstancedBufferAttribute(new Float32Array(cap * 3).fill(1), 3);
  scene.add(m);
  return {
    mesh: m, n: 0,
    put(theta, r, y, sx, sy, sz, yaw = 0, pitch = 0, roll = 0) {
      if (this.n >= cap) return -1;
      eul.set(pitch, theta + yaw, roll);
      m4.compose(v3.set(Math.sin(theta) * r, y, Math.cos(theta) * r), quat.setFromEuler(eul), scl.set(sx, sy, sz));
      m.setMatrixAt(this.n, m4);
      return this.n++;
    },
    end() { m.count = this.n; m.visible = this.n > 0; if (this.n) { m.instanceMatrix.needsUpdate = true; } this.n = 0; },
  };
}

// ---- barrier: woven thorn wreath + a rune membrane that lights up where it is touched ----
function createBarrier(scene) {
  const g = new THREE.Group(); g.visible = false; scene.add(g);
  const vines = [];
  for (let k = 0; k < 4; k++) {
    const pts = [], n = 44, ph = k * 1.6;
    for (let i = 0; i <= n; i++) { const a = (i / n) * TAU, r = 5.55 + Math.sin(a * 7 + ph) * 0.42 + k * 0.05, y = Math.cos(a * 7 + ph) * 0.38; pts.push([Math.sin(a) * r, y, Math.cos(a) * r]); }
    const t = taperTube(pts, () => 0.15 + 0.03 * k, 150, 8);
    vines.push(tint(t, (x, y, z, u, v, c) => { c.set('#4a2b45').lerp(col.set('#8a5a78'), smooth(-0.5, 0.6, y)); c.multiplyScalar(0.8 + 0.2 * Math.sin(u * 300)); }));
    for (let i = 0; i < 26; i++) {
      const a = ((i + k * 0.25) / 26) * TAU, r = 5.55 + Math.sin(a * 7 + ph) * 0.42 + k * 0.05, y = Math.cos(a * 7 + ph) * 0.38, up = (i + k) % 2 ? 1 : -1;
      const th = new THREE.ConeGeometry(0.1, 0.5, 7, 2).translate(0, 0.27, 0);
      th.rotateZ(((i % 3) - 1) * 0.6).rotateX(up > 0 ? 0.3 : Math.PI - 0.5).rotateY(a).translate(Math.sin(a) * r, y, Math.cos(a) * r);
      vines.push(paint(th, '#7a3a5c', '#ffd9b0'));
    }
  }
  const mat = toyMaterial({ rim: 0.6, roughness: 0.55, emissive: '#ff4f7a', emissiveIntensity: 0.12 });
  const wreath = new THREE.Mesh(merge(vines), mat); wreath.castShadow = true; g.add(wreath);
  const disc = new THREE.RingGeometry(TRUNK_R - 0.1, 5.7, 72, 6).rotateX(-Math.PI / 2);
  { const p = disc.attributes.position; for (let i = 0; i < p.count; i++) { const r = Math.hypot(p.getX(i), p.getZ(i)); p.setY(i, Math.cos((r - 2.9) / 2.8 * 1.5) * 0.55); } }
  const u = { uTime: { value: 0 }, uCol: { value: new THREE.Color() }, uHit: { value: new THREE.Vector4(0, 0, 0, 9) }, uGone: { value: 0 } };
  const sm = new THREE.ShaderMaterial({
    uniforms: u, transparent: true, depthWrite: false, side: THREE.DoubleSide,
    vertexShader: 'varying vec3 vP; void main(){ vP = position; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }',
    fragmentShader: `uniform float uTime, uGone; uniform vec3 uCol; uniform vec4 uHit; varying vec3 vP; ${NOISE}
      void main(){
        float r = length(vP.xz), a = atan(vP.x, vP.z);
        vec2 cell = vec2(a * 5.7296 + floor((r - 3.0) / 0.9) * 0.5, (r - 3.0) / 0.9), f = fract(cell) - 0.5, id = floor(cell);
        float k = h2(id);                                        // little runes: circles, crosses, bars
        float rune = k < 0.4 ? abs(length(f) - 0.24) : k < 0.7 ? min(abs(f.x) + step(0.3, abs(f.y)), abs(f.y) + step(0.3, abs(f.x))) : abs(abs(f.x) + abs(f.y) - 0.28);
        rune = smoothstep(0.075, 0.02, rune) * (0.5 + 0.5 * sin(uTime * 2.0 + k * 40.0));
        float line = smoothstep(0.93, 0.99, max(abs(f.x), abs(f.y)) * 2.0) * 0.35;
        float mist = n2(vP.xz * 1.4 + uTime * 0.25);
        float d = distance(vP.xz, uHit.xz), wave = smoothstep(0.5, 0.0, abs(d - uHit.w * 6.0)) * max(0.0, 1.0 - uHit.w * 1.3);
        float glow = 0.24 + mist * 0.3 + rune * 0.55 + line + wave * 1.3 + smoothstep(5.0, 5.7, r) * 0.35;
        float n = n2(vP.xz * 2.6 + 3.0) * 0.7 + (1.0 - (r - 2.9) / 2.8) * 0.3, edge = n - uGone * 1.15;
        if (edge < 0.0) discard;
        float burn = uGone > 0.0 ? smoothstep(0.12, 0.0, edge) : 0.0;
        gl_FragColor = vec4(mix(uCol, vec3(1.0, 0.95, 0.8), clamp(wave + burn, 0.0, 1.0)) * (0.8 + glow * 0.9 + burn * 2.0), clamp(glow + burn, 0.0, 0.92));
        ${OUT}
      }`,
  });
  const film = new THREE.Mesh(disc, sm); film.renderOrder = 5; g.add(film);
  let gone = 0, current = null, flash = 0;
  return {
    hit(x, z) { u.uHit.value.set(x, 0, z, 0); flash = 1; },
    clear() { current = null; gone = 0; g.visible = false; },
    dissolve() { if (gone === 0) gone = 1e-3; },
    update(arena, playerY, time, dt) {
      if (!(gone > 0) && arena !== current) { current = arena; if (arena) { g.position.y = arena.y + ARENA_H + 0.25; u.uCol.value.set(SEASONS[arena.n % 5].accent); mat.emissive.copy(u.uCol.value); } }
      if (gone > 0) { gone += dt / 1.5; if (gone >= 1) { gone = 0; current = null; } }
      g.visible = !!current && playerY > current.y - NEAR; if (!g.visible) return;
      u.uTime.value = time; u.uHit.value.w += dt; u.uGone.value = gone; flash = Math.max(0, flash - dt * 2);
      mat.emissiveIntensity = 0.12 + 0.05 * Math.sin(time * 3) + flash * 0.9 + gone * 1.5;
      const k = smooth(0.1, 0.95, gone);
      wreath.rotation.y = time * 0.05; wreath.scale.set(1 + k * 0.35, 1 - k * 0.98, 1 + k * 0.35); wreath.position.y = -k * 1.5; wreath.visible = gone < 0.93;
    },
  };
}

// ---- floor marks: a filling ring with a soft light column (danger from above) or a round shadow ----
function createMarks(scene) {
  const disc = new THREE.PlaneGeometry(2, 2).rotateX(-Math.PI / 2), tube = new THREE.CylinderGeometry(0.92, 0.92, 1, 28, 1, true).translate(0, 0.5, 0);
  const n = disc.attributes.position.count + tube.attributes.position.count, geo = merge([disc, tube]);
  const part = new Float32Array(n).fill(1); part.fill(0, 0, 4); geo.setAttribute('aPart', new THREE.BufferAttribute(part, 1));
  const state = new THREE.InstancedBufferAttribute(new Float32Array(24 * 2), 2).setUsage(THREE.DynamicDrawUsage); geo.setAttribute('aState', state);
  const uTime = { value: 0 };
  const mat = new THREE.ShaderMaterial({
    uniforms: { uTime }, transparent: true, depthWrite: false, side: THREE.DoubleSide,
    vertexShader: `attribute float aPart; attribute vec2 aState; varying vec3 vP; varying float vPart; varying vec2 vS;
      void main(){ vP = position; vPart = aPart; vS = aState; vec3 p = position; if (aPart > 0.5) p.y *= aState.y > 0.5 ? 0.0 : 3.0; gl_Position = projectionMatrix * modelViewMatrix * instanceMatrix * vec4(p, 1.0); }`,
    fragmentShader: `uniform float uTime; varying vec3 vP; varying float vPart; varying vec2 vS;
      void main(){
        float r = length(vP.xz); vec3 c; float a;
        if (vS.y > 0.5) { if (vPart > 0.5) discard; c = vec3(0.05, 0.02, 0.10); a = smoothstep(1.0, 0.25, r) * vS.x; }
        else {
          float blink = 0.65 + 0.35 * sin(uTime * (10.0 + vS.x * 22.0));
          c = mix(vec3(1.0, 0.42, 0.02), vec3(1.0, 0.05, 0.06), vS.x) * 1.35;
          if (vPart > 0.5) a = pow(1.0 - vP.y, 1.7) * (0.4 + 0.45 * vS.x) * blink;
          else { if (r > 1.0) discard; a = max(smoothstep(0.80, 0.86, r) * smoothstep(1.0, 0.95, r) * (0.4 + 0.6 * blink), smoothstep(vS.x + 0.02, vS.x - 0.04, r) * 0.8); }
        }
        if (a < 0.01) discard;
        gl_FragColor = vec4(c, a);
        ${OUT}
      }`,
  });
  const pool = instances(scene, geo, mat, 24, false, false); pool.mesh.renderOrder = 3;
  return {
    add(theta, y, w, progress, shadow = 0) { const i = pool.put(theta, R, y + 0.06, w, 1, Math.min(1.25, w * 1.2)); if (i >= 0) { state.array[i * 2] = progress; state.array[i * 2 + 1] = shadow; } },
    end(time) { uTime.value = time; if (pool.n) state.needsUpdate = true; pool.end(); },
  };
}

// ---- projectile shapes ----
const GEO = {
  bal: () => merge([tint(lathe([[0.001, 0.62], [0.07, 0.42], [0.2, 0.18], [0.33, -0.05], [0.3, -0.26], [0.13, -0.37], [0.001, -0.39]], 22, 26), (x, y, z, u, v, c) => c.set('#ff9a0a').lerp(col.set('#ffe27a'), smooth(-0.1, 0.5, y + z))), at(paint(ball(0.07, 1, 1.5, 0.5, 8), '#ffffff'), 0.13, 0.06, 0.24)]),
  leke: () => { const g = lump(ball(1, 1, 0.12, 1, 30), 0.1, 2.3), l = [tint(g, (x, y, z, u, v, c) => c.set('#ffb52a').lerp(col.set('#e07a08'), smooth(0.5, 1, Math.hypot(x, z))))]; for (let i = 0; i < 5; i++) l.push(at(paint(ball(0.1 + (i % 3) * 0.04, 1, 0.5, 1, 10), '#ffc84a', '#fff0b0'), Math.sin(i * 2.4) * 0.5, 0.1, Math.cos(i * 2.4) * 0.5)); return merge(l); },
  kar: () => tint(lump(ball(0.36, 1, 1, 1, 20), 0.05, 5), (x, y, z, u, v, c) => c.set('#a9cdf2').lerp(col.set('#ffffff'), smooth(-0.35, 0.1, y))),
  buz: () => { const l = [tint(lathe([[0.001, -0.75], [0.09, -0.4], [0.17, -0.05], [0.24, 0.3], [0.2, 0.45], [0.001, 0.5]], 9, 16), (x, y, z, u, v, c) => c.set('#f4feff').lerp(col.set('#58b4f0'), smooth(-0.7, 0.45, y)))]; for (let i = 0; i < 4; i++) l.push(at(paint(lathe([[0.001, -0.35], [0.05, -0.1], [0.08, 0.1], [0.001, 0.16]], 7, 8), '#eafaff', '#78c4f4'), Math.sin(i * 1.7) * 0.2, 0.3, Math.cos(i * 1.7) * 0.2)); return merge(l); },
  tuy: () => { const g = ball(1, 0.15, 0.5, 0.035, 14); return merge([tint(g, (x, y, z, u, v, c) => { c.set('#7a3f9c').lerp(col.set('#ffb45a'), smooth(0.0, -0.5, y)); c.lerp(col.set('#fff0d0'), 0.7 * (1 - smooth(0, 0.03, Math.abs(x)))); }), paint(taperTube([[0, 0.8, 0], [0, 0.45, 0], [0, -0.1, 0.03]], (t) => 0.035 * (1 - t * 0.6), 6, 6), '#fff0d0')]); },
  gok: () => { const l = [tint(lump(ball(0.34, 1, 1, 1, 18), 0.12, 4), (x, y, z, u, v, c) => c.set('#6a4ad8').lerp(col.set('#ffe98a').multiplyScalar(1.5), smooth(0.05, -0.3, y)))]; for (let i = 0; i < 5; i++) { const a = i * 1.257, g = taperTube([[Math.sin(a) * 0.22, 0, Math.cos(a) * 0.22], [Math.sin(a) * 0.24, 0.5, Math.cos(a) * 0.24], [Math.sin(a + 0.8) * 0.12, 1.15 + (i % 2) * 0.4, Math.cos(a + 0.8) * 0.12]], (t) => 0.16 * (1 - t * 0.9), 10, 7); l.push(tint(g, (x, y, z, u, v, c) => c.set('#ffc040').lerp(col.set('#e030c0'), smooth(0, 0.7, u)).multiplyScalar(1.15))); } return merge(l); },
  mini: miniBee,
  dalga: () => {                                    // crest across the ring; leans toward +x (its way)
    const l = [tint(taperTube([[-0.1, 0.02, -1.35], [0, 0.08, -0.6], [0.04, 0.1, 0.2], [-0.1, 0.02, 1.35]], () => 0.3, 26, 12), (x, y, z, u, v, c) => c.setScalar(0.62 + 0.38 * smooth(0, 0.35, y)))];
    for (let i = 0; i < 15; i++) { const z = -1.2 + i * 0.172, h = (0.5 + 0.35 * Math.abs(Math.sin(i * 2.1))) * (1 - 0.35 * Math.abs(z)); l.push(tint(taperTube([[-0.1 + (i % 2) * 0.12, 0.05, z], [0.03 + (i % 2) * 0.1, h * 0.6, z], [0.3 + (i % 2) * 0.1, h, z + 0.03]], (t) => 0.17 * (1 - t * 0.82), 9, 8), (x, y, zz, u, v, c) => c.setScalar(0.7 + 0.75 * u))); }
    return merge(l);
  },
};
const NEEDS = { salyangoz: ['dalga'], kralice: ['bal', 'leke', 'mini'], kont: ['tuy'], yeti: ['dalga', 'kar', 'buz'], ejder: ['gok'] };

function createBeam(scene) {
  const geo = new THREE.CylinderGeometry(0.16, 0.55, 1, 20, 14, true).translate(0, -0.5, 0), uTime = { value: 0 }, uOn = { value: 0 };
  const mat = new THREE.ShaderMaterial({
    uniforms: { uTime, uOn }, transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending,
    vertexShader: `uniform float uTime; varying vec2 vUv; varying float vF; void main(){ vUv = uv; vec3 p = position; p.xz *= 1.0 + 0.12 * sin(p.y * 20.0 + uTime * 26.0); vec4 mv = modelViewMatrix * vec4(p, 1.0); vF = abs(normalize(normalMatrix * normal).z); gl_Position = projectionMatrix * mv; }`,
    fragmentShader: `uniform float uTime, uOn; varying vec2 vUv; varying float vF; ${NOISE}
      void main(){ vec2 q = vec2(vUv.x * 12.0, vUv.y * 9.0 + uTime * 13.0); float s = smoothstep(0.62, 0.85, n2(q)), core = pow(vF, 2.0);
        vec3 c = mix(vec3(0.45, 0.08, 0.9), vec3(0.08, 0.6, 0.9), core) + vec3(1.0, 0.8, 0.35) * s * 0.9; float a = (0.25 + 0.45 * core + s * 0.6) * uOn;
        gl_FragColor = vec4(c * 0.75, a); ${OUT} }`,
  });
  const m = new THREE.Mesh(geo, mat); m.visible = false; m.renderOrder = 6; m.frustumCulled = false; scene.add(m);
  const from = new THREE.Vector3(), to = new THREE.Vector3(), down = new THREE.Vector3(0, -1, 0);
  return (b, time) => {
    const on = b.state === 'act' && b.kind === 'nefes' ? (b.beam ? 1 : 0.14) : b.state === 'tele' && b.kind === 'nefes' ? 0.14 * b.beamWarn : 0;
    m.visible = on > 0.02; if (!m.visible) return;
    const a = b.theta + Math.sign(wrapAngle(b.beamTheta - b.theta)) * 0.12;
    from.set(Math.sin(a) * (R + 0.5), b.arena.y + b.y + 0.55, Math.cos(a) * (R + 0.5)); to.set(Math.sin(b.beamTheta) * R, b.arena.y, Math.cos(b.beamTheta) * R);
    uTime.value = time; uOn.value = on; m.position.copy(from); to.sub(from); m.scale.set(b.beam ? 1 : 0.35, to.length(), b.beam ? 1 : 0.35); m.quaternion.setFromUnitVectors(down, to.normalize());
  };
}

// Lights out: the screen goes dark but for a pool of light on the player; the count's eyes glow through.
function createDark(scene) {
  const uAt = { value: new THREE.Vector3() }, uDark = { value: 0 };
  const veil = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), new THREE.ShaderMaterial({
    uniforms: { uAt, uDark }, transparent: true, depthTest: false, depthWrite: false,
    vertexShader: 'uniform vec3 uAt; varying vec2 vD; void main(){ vec4 c = projectionMatrix * viewMatrix * vec4(uAt, 1.0); vec2 s = vec2(projectionMatrix[1][1] / projectionMatrix[0][0], 1.0); vD = (position.xy - c.xy / c.w) * s; gl_Position = vec4(position.xy, 0.0, 1.0); }',
    fragmentShader: `uniform float uDark; varying vec2 vD; void main(){ float a = smoothstep(0.12, 0.52, length(vD)); gl_FragColor = vec4(0.012, 0.006, 0.04, uDark * (0.25 + 0.71 * a)); ${OUT} }`,
  }));
  veil.frustumCulled = false; veil.renderOrder = 900; veil.visible = false; scene.add(veil);
  const parts = []; for (const s of [-1, 1]) { parts.push(tint(new THREE.CircleGeometry(0.3, 28), (x, y, z, u, v, c) => c.set('#ff8a10').lerp(col.set('#fff08a'), 1 - Math.hypot(x, y) / 0.3).multiplyScalar(1.9)).translate(s * 0.34, 0, 0), tint(ball(0.13, 0.55, 1.4, 0.05, 12), (x, y, z, u, v, c) => c.set('#1a0410')).translate(s * 0.34, 0, 0.02), tint(new THREE.PlaneGeometry(0.75, 0.24), (x, y, z, u, v, c) => c.set('#05030d')).rotateZ(s * 0.38).translate(s * 0.34, 0.27, 0.03)); }
  const eyes = new THREE.Mesh(merge(parts), new THREE.MeshBasicMaterial({ vertexColors: true, transparent: true, depthTest: false, fog: false })); eyes.renderOrder = 901; eyes.visible = false; scene.add(eyes);
  return (b, p, time) => {
    const d = b.dark; veil.visible = d > 0.01; eyes.visible = d > 0.25 && b.state === 'act'; if (!veil.visible) return;
    uDark.value = d; uAt.value.set(Math.sin(p.theta) * R, p.y + 0.6, Math.cos(p.theta) * R);
    const k = Math.min(1, b.t * 5) * (0.9 + 0.1 * Math.sin(time * 9)), a = b.theta + b.dir * 0.1;
    eyes.position.set(Math.sin(a) * (R + 0.75), b.arena.y + b.y + 2.0, Math.cos(a) * (R + 0.75)); eyes.rotation.y = a + b.dir * 0.2; eyes.scale.set(k, k * (Math.sin(time * 2.3) > 0.96 ? 0.1 : 1), k);
  };
}

const WAVE_COL = { salyangoz: new THREE.Color('#c98a4a'), yeti: new THREE.Color('#a8e4ff') };

export function createBoss(scene, bus) {
  const b = createFight(), M = bossMaterials(), marks = createMarks(scene), barrier = createBarrier(scene), models = {}, shots = {};
  b.lift = 0;
  let model = null, beam = null, dark = null, dazed = null, arrow = null, warn = null, prevY = 0, landedOn = null, inside = 0;
  const shotMat = toyMaterial({ rim: 0.5, roughness: 0.35 }), glowMat = new THREE.MeshBasicMaterial({ vertexColors: true }), waveMat = toyMaterial({ rim: 0.8, roughness: 0.4, emissive: '#ffffff', emissiveIntensity: 0.05 });
  const active = { id: null, name: '', hp: 0, maxHp: 0, y: 0, theta: 0, arena: null, state: '' };

  bus.on('land', (e) => { if (e.platform && e.platform.type === 'halka') landedOn = e.platform; });
  bus.on('barrierHit', (e) => barrier.hit(e.x, e.z));
  bus.on('bossDown', () => barrier.dissolve());

  function prepare(id) {
    if (!models[id]) {
      const m = models[id] = MODELS[id](M); m.group.visible = false; scene.add(m.group); if (m.world) { m.world.visible = false; scene.add(m.world); }
      for (const t of NEEDS[id]) if (!shots[t]) shots[t] = instances(scene, GEO[t](), t === 'gok' ? glowMat : t === 'dalga' ? waveMat : shotMat, t === 'leke' ? 12 : 16, t === 'dalga', t !== 'leke');
      if (id === 'ejder' && !beam) beam = createBeam(scene);
      if (id === 'kont' && !dark) dark = createDark(scene);
    }
    if (!dazed) {
      const star = new THREE.Shape(); for (let i = 0; i < 10; i++) { const r = i % 2 ? 0.075 : 0.17, a = (i / 10) * TAU; star[i ? 'lineTo' : 'moveTo'](Math.sin(a) * r, Math.cos(a) * r); }
      dazed = instances(scene, paint(new THREE.ExtrudeGeometry(star, { depth: 0.05, bevelSize: 0.02, bevelThickness: 0.02, bevelSegments: 2 }), '#ffb81a', '#fff0a0'), glowMat, 6, false, false);
      const ch = new THREE.Shape(); ch.moveTo(0, -0.42); ch.lineTo(0.46, 0.08); ch.lineTo(0.2, 0.08); ch.lineTo(0.2, 0.5); ch.lineTo(-0.2, 0.5); ch.lineTo(-0.2, 0.08); ch.lineTo(-0.46, 0.08); ch.closePath();
      arrow = instances(scene, paint(new THREE.ExtrudeGeometry(ch, { depth: 0.1, bevelSize: 0.06, bevelThickness: 0.06, bevelSegments: 4 }).translate(0, 0, -0.05), '#ff9a10', '#fff39a'), glowMat, 1, false, false);
      warn = instances(scene, paint(new THREE.ShapeGeometry(tri(), 8), '#ff3a2a', '#ff9a3a'), glowMat, 1, false, false);
    }
  }
  function tri() { const s = new THREE.Shape(); s.moveTo(0.34, 0); s.quadraticCurveTo(-0.05, 0.1, -0.2, 0.36); s.quadraticCurveTo(-0.08, 0, -0.2, -0.36); s.quadraticCurveTo(-0.05, -0.1, 0.34, 0); return s; }

  function hideModels() { for (const id in models) { models[id].group.visible = false; if (models[id].world) models[id].world.visible = false; } }

  function draw(p, time, dt) {
    const on = b.state !== 'off';
    if (!on) { if (model) { hideModels(); model = null; } }
    else {
      if (!model) { prepare(b.id); hideModels(); model = models[b.id]; model.group.visible = true; model.yaw = 0; if (model.resetBody) model.resetBody(); }
      const base = b.arena.y, g = model.group, th = b.theta;
      // Entrance: drops in, lands, then shows off. Exit: shakes, then flies off spinning.
      const it = b.state === 'intro' ? b.t / INTRO : 1, fall = it < 0.5 ? 1 - (it / 0.5) ** 2 : 0;
      b.lift = fall * 11;
      let grow = 1, spin = 0, jx = 0;
      if (b.state === 'intro') grow = 1 + 0.16 * Math.sin(sat((it - 0.5) / 0.5) * Math.PI) - 0.2 * Math.max(0, 1 - Math.abs(it - 0.53) * 18);
      if (b.state === 'down') { const u = b.t / 2; jx = Math.sin(time * 70) * 0.1 * (1 - smooth(0.3, 0.5, u)); b.lift = smooth(0.3, 1, u) * 7; grow = 1 - smooth(0.55, 0.95, u); spin = smooth(0.25, 1, u) ** 2 * 22; }
      if (b.state === 'hurt') jx = Math.sin(time * 60) * 0.09 * (1 - sat(b.t * 2));
      const look = clamp(wrapAngle(p.theta - th) * 1.6, -1, 1), yawAmount = model.update(b, time, dt, look) || 0;
      const face = b.state === 'weak' || b.state === 'down' ? 0.25 : yawAmount;
      model.yaw = damp(model.yaw, b.dir * face + clamp(wrapAngle(p.theta - th) * 0.7, -1, 1), 9, dt);   // also turns toward the viewer
      const a = th + jx / R; g.position.set(Math.sin(a) * R, base + b.y + b.lift, Math.cos(a) * R); g.rotation.y = a + model.yaw + spin;
      if (b.state === 'intro' || b.state === 'down') g.scale.multiplyScalar(Math.max(0.001, grow));
      else if (b.id === 'ejder') g.scale.setScalar(1);
      if (b.id === 'ejder' && (b.state === 'intro' || b.state === 'down')) g.scale.setScalar(Math.max(0.001, grow));
      const hidden = b.dark > 0.5 && b.state === 'act' && b.step === 0; g.visible = !hidden;
      if (model.world) model.world.visible = b.state !== 'down' || b.t < 1.5;
      for (const m of [M.skin, M.gloss, M.eye]) { m.emissive.setRGB(1, 0.6, 0.35); m.emissiveIntensity = b.flash * 0.75 + (b.state === 'tele' ? Math.max(0, Math.sin(b.t * 18)) * 0.09 * (b.t / b.dur) : 0); }
      if (b.state !== 'down' && !hidden) marks.add(th, base, SPECS[b.id].hw * 1.25, 0.5 * (1 - sat((b.y + b.lift) / 12)), 1);
      if (b.markT >= 0) marks.add(b.markTheta, base, SPECS[b.id].hw, sat(b.markT / b.markDur));
      if (b.beamWarn > 0 && !b.beam) marks.add(b.beamTheta, base, 0.6, sat(b.beamWarn));
      if (b.state === 'weak') {
        const y = base + SPECS[b.id].weakTop + (b.id === 'ejder' ? 0.35 : b.id === 'salyangoz' ? 1.0 : 1.05);
        for (let i = 0; i < 5; i++) { const q = time * 3 + (i / 5) * TAU, dx = Math.cos(q) * 0.85; dazed.put(th + dx / R, R + 0.2 + Math.sin(q) * 0.7, y - 0.1 + Math.sin(q * 2) * 0.08, 1, 1, 1, wrapAngle(p.theta - th), 0, time * 2 + i); }
        const left = 1 - b.t / b.dur, k = left < 0.25 && Math.sin(time * 26) < 0 ? 0.75 : 1; arrow.put(th, R + 0.6, y + 0.85 + Math.abs(Math.sin(time * 5)) * 0.35, k, k, k, wrapAngle(p.theta - th) + Math.sin(time * 2) * 0.4);
      }
      const off = wrapAngle(th - p.theta);
      if (Math.abs(off) > 1.05 && (b.state === 'act' || b.state === 'tele') && (b.kind === 'yuvarlan' || b.kind === 'hamle')) { const s = Math.sign(b.vt) * -1 || Math.sign(off), k = 1 + 0.25 * Math.sin(time * 16); warn.put(p.theta + s * 0.62, R + 1.4, base + 1.1, s * -k, k, k, 0); }
      for (const h of b.hazards) {
        if (!h.on) continue;
        const y = base + h.y, s = shots[h.type], pop = sat(h.age * 5) * sat((h.life - h.age) * 5);
        switch (h.type) {
          case 'dalga': { const d = Math.sign(h.vt), i = s.put(h.theta, R + 0.05, base - 0.02, pop * d, pop * (0.95 + 0.12 * Math.sin(time * 24 + h.seed * 9)), pop * d, 0); if (i >= 0) s.mesh.setColorAt(i, WAVE_COL[b.id] || col.set('#ffffff')); s.mesh.instanceColor.needsUpdate = true; break; }
          case 'bal': case 'buz': case 'gok': {
            const u = h.age / h.warn, shake = h.type === 'buz' && h.y >= h.y0 - 0.01 ? Math.sin(time * 60) * 0.05 : 0; marks.add(h.theta, base, h.w + 0.12, sat(u));
            s.put(h.theta + shake / R, R, y + (h.type === 'buz' ? 0.7 : 0.35), pop0(h), pop0(h) * (h.type === 'bal' ? 1.15 : 1), pop0(h), h.type === 'gok' ? time * 6 : h.seed * 6); break;
          }
          case 'kar': marks.add(h.vt, base, h.w + 0.1, sat(h.age / h.warn)); s.put(h.theta, R + 0.1, y + 0.3, 1.1, 1.1, 1.1, time * 5, time * 8); break;
          case 'tuy': { const k = Math.min(1, h.age / 0.2) * sat((h.life - h.age) * 3), r = Math.atan2(h.vt * R, -h.vy); if (!h.dead) h.roll = r; s.put(h.theta, R + 0.15, y + 0.25, k * 1.15, k * 1.15, k * 1.15, 0, 0, h.roll || 0); break; }
          case 'mini': s.put(h.theta, R + 0.1, y + 0.1 + Math.sin(time * 6 + h.seed * 9) * 0.08, pop, pop, pop, Math.sign(h.vt) * 0.8, 0, Math.sin(time * 40) * 0.06); break;
          case 'leke': { const k = Math.min(1, h.age * 6) * sat((h.life - h.age) * 2); s.put(h.theta, R, base + 0.03, h.w * 1.1 * k, k, 1.05 * k, h.seed * 6); break; }
        }
      }
      if (b.id === 'ejder') beam(b, time);
      if (b.id === 'kont') dark(b, p, time);
    }
    if (!on && beam) { b.arena = null; beam(b, time); }
    if (!on && dark) dark(b, p, time);
    for (const t in shots) shots[t].end();
    if (dazed) { dazed.end(); arrow.end(); warn.end(); }
    marks.end(time);
  }
  const pop0 = (h) => Math.min(1, h.age * 6);

  return {
    fight: b,
    update(level, player, time, dt) {
      const arenas = level.arenas || [];
      for (let i = 0; i < arenas.length; i++) {
        const a = arenas[i]; if (a.state !== 'wait' || Math.abs(player.y - a.y) > NEAR) continue;
        if (!models[a.boss]) prepare(a.boss);
        inside = player.y > a.y + 0.5 && player.y < a.y + ARENA_H ? inside + dt : 0;
        if ((landedOn && Math.abs(landedOn.y - a.y) < 0.6) || inside > 5) { startFight(b, a, player, bus); inside = 0; }
      }
      landedOn = null;
      const near = stepBarrier(level, player, prevY, bus);
      stepFight(b, level, player, dt, bus, hurt);
      prevY = player.y;
      draw(player, time, dt);
      barrier.update(near, player.y, time, dt);
    },
    reset() { resetFight(b); landedOn = null; inside = 0; prevY = 0; barrier.clear(); draw({ theta: 0, y: 0 }, 0, 0); },
    get active() {
      if (b.state === 'off') return null;
      active.id = b.id; active.name = b.name; active.hp = b.hp; active.maxHp = b.maxHp; active.theta = b.theta; active.arena = b.arena; active.y = b.arena.y + b.y; active.state = b.state;
      return active;
    },
  };
}
