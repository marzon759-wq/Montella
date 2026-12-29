// Particles, rings, trail and screen shake. Everything is pooled: 7 meshes at most, 0 draw calls when idle.
import * as THREE from 'three';
import { ORBIT_R, SEASONS, TAU, WIND_V, clamp, damp, seasonNumber } from './config.js';
import { toyMaterial, paint } from './kit.js';
import { prefersCalm } from './camera.js';

const rnd = (a, b) => a + Math.random() * (b - a);
const palette = (...hex) => hex.map((h) => new THREE.Color(h));
const pick = (list) => list[(Math.random() * list.length) | 0];

const COL = {
  dal: palette('#d9a06b', '#f0cfa0', '#b97a4a'),
  hareketli: palette('#d9a06b', '#f0cfa0', '#8fd45f'),
  mantar: palette('#ff6b6b', '#fff1dc', '#ffb0a0'),
  yaprak: palette('#6fd04f', '#b5e550', '#ffc23d'),
  buz: palette('#ffffff', '#bfeaff', '#6fd0ff'),
  recine: palette('#ffb020', '#ff8a10', '#ffd766'),
  yildiz: palette('#7df9ff', '#ff7df0', '#ffe97d'),
  seed: palette('#ffd23f', '#fff0a0', '#ffab2e'),
  hot: palette('#ff7a3d', '#ffd23f', '#ff5f9e'),
  ucus: palette('#ffffff', '#fff3c4', '#d8f3ff'),
  kalkan: palette('#6ff0d0', '#d8fff4', '#ffd766'),
  miknatis: palette('#ff5f9e', '#ffc7dc', '#ffe97d'),
  poof: palette('#ffffff', '#ffe9d6', '#e6d3c4'),
  party: palette('#ff5f9e', '#ffd23f', '#38c6ff', '#6fd04f', '#ff8a3d', '#b98cff'),
};
COL.gold = palette('#ffc21a', '#fff2a0', '#ff9a10');
COL.smoke = palette('#fff4e4', '#e8d8cc', '#cdbcc0');
COL.ember = palette('#ff9a2a', '#ffd86a', '#ff5a3a');
COL.fever = palette('#ff5f9e', '#ffb300', '#ffe97d', '#6fe05f', '#4fc8ff', '#b98cff');
COL.wood = palette('#8a5a3a', '#c98f5a', '#e8c08a');
const LEAVES = SEASONS.map((s) => palette(...s.leaf, s.accent));

// ---- geometry ----
function starGeometry() {
  const s = new THREE.Shape();
  for (let i = 0; i < 10; i++) {
    const r = i % 2 ? 0.5 : 1, a = (i / 10) * TAU;
    s[i ? 'lineTo' : 'moveTo'](Math.sin(a) * r, Math.cos(a) * r);
  }
  return paint(new THREE.ExtrudeGeometry(s, { depth: 0.06, bevelSize: 0.1, bevelThickness: 0.16, bevelSegments: 1, steps: 1 }).translate(0, 0, -0.03), '#d8d8d8', '#ffffff');
}
function leafGeometry() {          // rounded blade, cupped, with a pale midrib and darker foot
  const g = new THREE.PlaneGeometry(1, 2, 4, 6), p = g.attributes.position, c = new Float32Array(p.count * 3);
  for (let i = 0; i < p.count; i++) {
    const u = p.getX(i) * 2, v = p.getY(i), w = 0.62 * Math.sqrt(Math.max(0, 1 - Math.abs(v) ** 2.2)) * (1 - v * 0.22);
    p.setXYZ(i, u * w, v, 0.22 * u * u * w + 0.16 * v * v);
    c.fill((u === 0 ? 1.15 : 0.92) * (0.82 + 0.1 * (v + 1)), i * 3, i * 3 + 3);
  }
  g.setAttribute('color', new THREE.BufferAttribute(c, 3));
  g.computeVertexNormals();
  return g;
}
// Soft round sprites: shaded smoke puffs (kind 0) and glowing dots (kind 1). The pool stores progress and kind in unused matrix cells.
function softMaterial() {
  return new THREE.ShaderMaterial({
    transparent: true, depthWrite: false, premultipliedAlpha: true,
    vertexShader: `varying vec2 vP; varying vec2 vS; varying vec3 vC;
      void main() { vP = position.xy; vS = vec2(instanceMatrix[0][3], instanceMatrix[1][3]); vC = instanceColor;
        vec4 mv = viewMatrix * vec4(instanceMatrix[3].xyz, 1.0); mv.xy += position.xy * instanceMatrix[0][0]; mv.z += 0.35; gl_Position = projectionMatrix * mv; }`,
    fragmentShader: `varying vec2 vP; varying vec2 vS; varying vec3 vC;
      void main() { float r = length(vP); if (r > 1.0) discard;
        float t = vS.x, z = sqrt(1.0 - r * r), light = 0.72 + 0.34 * dot(vec3(vP, z), vec3(0.35, 0.75, 0.55));
        vec3 c = mix(vC * light, vC * (0.9 + 1.6 * pow(1.0 - r, 3.0)), vS.y);
        float a = mix(smoothstep(1.0, 0.55, r) * 0.85 * (1.0 - t * t), pow(1.0 - r, 1.6) * (1.0 - t), vS.y);
        gl_FragColor = vec4(c, 1.0);
        #include <tonemapping_fragment>
        #include <colorspace_fragment>
        gl_FragColor.rgb *= a; gl_FragColor.a = a * (1.0 - vS.y * 0.85); }`,
  });
}
// Cracks and a dust bloom on the floor after a slam
function crackMaterial() {
  return new THREE.ShaderMaterial({
    transparent: true, depthWrite: false,
    vertexShader: `varying vec2 vP; varying float vT; varying vec3 vC; void main() { vP = position.xz; vT = instanceMatrix[0][3]; vC = instanceColor;
        mat4 m = instanceMatrix; m[0][3] = 0.0; m[1][3] = 0.0; gl_Position = projectionMatrix * viewMatrix * m * vec4(position, 1.0); }`,
    fragmentShader: `varying vec2 vP; varying float vT; varying vec3 vC;
      void main() { float r = length(vP), a = atan(vP.y, vP.x) * 9.0 / 6.28318, id = floor(a), k = fract(sin(id * 91.7) * 437.5);
        float line = abs(fract(a) - 0.5 + 0.16 * sin(r * 17.0 + k * 20.0)) * r;
        float open = smoothstep(0.0, 0.12, vT), c = smoothstep(0.075, 0.02, line * 0.8 + r * 0.03) * step(r, (0.5 + 0.5 * k) * open);
        float hot = 1.0 - smoothstep(0.0, 0.45, vT), al = c * (1.0 - smoothstep(0.55, 1.0, vT));
        if (al < 0.02) discard;
        gl_FragColor = vec4(mix(vec3(0.10, 0.04, 0.06), vC * 2.2, hot), al);
        #include <tonemapping_fragment>
        #include <colorspace_fragment>
      }`,
  });
}
function createStreak(scene) {       // the dive: a comet-like sheath over the player
  const geo = new THREE.CylinderGeometry(0.02, 0.62, 1, 24, 10, true).translate(0, 0.5, 0), uTime = { value: 0 }, uA = { value: 0 };
  const m = new THREE.Mesh(geo, new THREE.ShaderMaterial({
    uniforms: { uTime, uA }, transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, side: THREE.DoubleSide,
    vertexShader: 'varying vec2 vUv; void main() { vUv = uv; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0); }',
    fragmentShader: `uniform float uTime, uA; varying vec2 vUv;
      void main() { float s = 0.55 + 0.45 * sin(vUv.x * 75.4 + sin(vUv.y * 9.0 - uTime * 30.0) * 1.5), f = pow(1.0 - vUv.y, 1.4);
        gl_FragColor = vec4(mix(vec3(1.0, 0.45, 0.2), vec3(1.0, 0.95, 0.7), f) * 1.3, f * s * uA * 0.8);
        #include <tonemapping_fragment>
        #include <colorspace_fragment>
      }`,
  }));
  m.visible = false; m.frustumCulled = false; scene.add(m);
  let len = 0;
  return {
    update(on, x, y, z, time, dt) {
      len = on ? Math.min(3.4, len + dt * 26) : 0; uA.value = damp(uA.value, on ? 1 : 0, on ? 30 : 14, dt);
      m.visible = uA.value > 0.03; if (!m.visible) return;
      uTime.value = time; if (on) { m.position.set(x, y - 0.05, z); m.scale.set(1, len, 1); }
    },
    clear() { uA.value = len = 0; m.visible = false; },
  };
}

// ---- particle pool (one instanced mesh) ----
// Fields per particle: position, velocity, gravity, drag, age, life, size, stretch, yaw, pitch, roll, spin, swirl, flutter
const F = 18;
function createPool(scene, geometry, material, cap, facing) {
  const mesh = new THREE.InstancedMesh(geometry, material, cap);
  mesh.instanceColor = new THREE.InstancedBufferAttribute(new Float32Array(cap * 3), 3);
  mesh.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
  mesh.instanceColor.setUsage(THREE.DynamicDrawUsage);
  mesh.frustumCulled = false;
  mesh.visible = false;
  scene.add(mesh);
  const a = new Float32Array(cap * F), M = mesh.instanceMatrix.array, C = mesh.instanceColor.array;
  let n = 0, cursor = 0, recolor = false;

  return {
    // A full pool overwrites older particles.
    add(x, y, z, vx, vy, vz, grav, drag, life, size, color, stretch = 1, swirl = 0, flutter = 0, delay = 0) {
      const i = n < cap ? n++ : (cursor = (cursor + 1) % cap), o = i * F;
      a[o] = x; a[o + 1] = y; a[o + 2] = z; a[o + 3] = vx; a[o + 4] = vy; a[o + 5] = vz;
      a[o + 6] = grav; a[o + 7] = drag; a[o + 8] = -delay; a[o + 9] = life; a[o + 10] = size; a[o + 11] = stretch;
      a[o + 12] = Math.random() * TAU; a[o + 13] = Math.random() * TAU; a[o + 14] = Math.random() * TAU;
      a[o + 15] = rnd(3, 8) * (Math.random() < 0.5 ? -1 : 1); a[o + 16] = swirl; a[o + 17] = flutter;
      C[i * 3] = color.r; C[i * 3 + 1] = color.g; C[i * 3 + 2] = color.b;
      recolor = true;
    },
    update(dt) {
      for (let i = 0; i < n; i++) {
        let o = i * F;
        a[o + 8] += dt;
        while (i < n && a[o + 8] >= a[o + 9]) {       // dead: the last one takes its place
          n--;
          if (i === n) break;
          a.copyWithin(o, n * F, n * F + F);
          C.copyWithin(i * 3, n * 3, n * 3 + 3);
          a[o + 8] += dt;
          recolor = true;
        }
        if (i >= n) break;
        const age = a[o + 8], m = i * 16;
        if (age < 0) { M.fill(0, m, m + 15); M[m + 15] = 1; continue; }
        const k = Math.exp(-a[o + 7] * dt);
        a[o + 3] *= k; a[o + 5] *= k; a[o + 4] = a[o + 4] * k - a[o + 6] * dt;
        const fl = a[o + 17] && Math.sin(age * 5 + a[o + 14]) * a[o + 17];
        let x = a[o] + (a[o + 3] + fl) * dt, z = a[o + 2] + (a[o + 5] - fl) * dt;
        if (a[o + 16]) {                              // swirl around the tree
          const w = a[o + 16] * dt, c = Math.cos(w), s = Math.sin(w), q = x;
          x = q * c + z * s; z = z * c - q * s;
        }
        a[o] = x; a[o + 1] += a[o + 4] * dt; a[o + 2] = z;
        const t = age / a[o + 9], spin = a[o + 15] * dt;
        // pop in, hold, shrink away (no transparency needed)
        const size = a[o + 10] * Math.min(1, 0.45 + age * 9) * (t < 0.45 ? 1 : 1 - ((t - 0.45) / 0.55) ** 2);
        if (facing === 'soft') {
          M[m] = a[o + 10] * (a[o + 11] ? Math.min(1, 0.3 + age * 10) * (1 - t * 0.5) : 0.4 + 0.6 * Math.sqrt(t) + t * 0.35); M[m + 3] = t; M[m + 7] = a[o + 11];
          M[m + 12] = x; M[m + 13] = a[o + 1]; M[m + 14] = z; M[m + 15] = 1; continue;
        }
        if (facing === 'floor') {
          const q = a[o + 10]; M[m] = q; M[m + 3] = t; M[m + 5] = 1; M[m + 10] = q; M[m + 12] = x; M[m + 13] = a[o + 1]; M[m + 14] = z; M[m + 15] = 1; continue;
        }
        let yaw, pitch, roll;
        if (facing) { yaw = Math.atan2(x, z); pitch = 0; roll = a[o + 14] += spin * 0.6; }
        else { yaw = a[o + 12] += spin * 0.7; pitch = a[o + 13] += spin; roll = a[o + 14]; }
        const cy = Math.cos(yaw), sy = Math.sin(yaw), cx = Math.cos(pitch), sx = Math.sin(pitch), cz = Math.cos(roll), sz = Math.sin(roll);
        const s2 = size * a[o + 11];
        M[m] = (cy * cz + sy * sx * sz) * size; M[m + 1] = cx * sz * size; M[m + 2] = (cy * sx * sz - sy * cz) * size; M[m + 3] = 0;
        M[m + 4] = (sy * sx * cz - cy * sz) * s2; M[m + 5] = cx * cz * s2; M[m + 6] = (sy * sz + cy * sx * cz) * s2; M[m + 7] = 0;
        M[m + 8] = sy * cx * size; M[m + 9] = -sx * size; M[m + 10] = cy * cx * size; M[m + 11] = 0;
        M[m + 12] = x; M[m + 13] = a[o + 1]; M[m + 14] = z; M[m + 15] = 1;
      }
      mesh.count = n;
      mesh.visible = n > 0;
      if (n) mesh.instanceMatrix.needsUpdate = true;
      if (recolor) { mesh.instanceColor.needsUpdate = true; recolor = false; }
    },
    clear() { n = cursor = 0; mesh.count = 0; mesh.visible = false; },
    get count() { return n; },
  };
}

// ---- rings: a torus whose radius and thickness are set apart ----
const RINGS = 12;
function createRings(scene) {
  const geo = new THREE.TorusGeometry(1, 0.1, 6, 36).rotateX(Math.PI / 2);
  const shape = new THREE.InstancedBufferAttribute(new Float32Array(RINGS * 2), 2).setUsage(THREE.DynamicDrawUsage);
  const tint = new THREE.InstancedBufferAttribute(new Float32Array(RINGS * 3), 3).setUsage(THREE.DynamicDrawUsage);
  geo.setAttribute('aShape', shape);
  geo.setAttribute('aTint', tint);
  const mat = new THREE.ShaderMaterial({
    vertexShader: `attribute vec2 aShape; attribute vec3 aTint; varying vec3 vTint;
      void main() {
        vec3 p = vec3(normalize(position.xz) * aShape.x, 0.0).xzy + normal * aShape.y;
        vTint = aTint * (0.86 + 0.24 * normal.y);
        gl_Position = projectionMatrix * modelViewMatrix * instanceMatrix * vec4(p, 1.0);
      }`,
    fragmentShader: `varying vec3 vTint;
      void main() { gl_FragColor = vec4(vTint, 1.0);
        #include <tonemapping_fragment>
        #include <colorspace_fragment>
      }`,
  });
  const mesh = new THREE.InstancedMesh(geo, mat, RINGS);
  mesh.frustumCulled = false;
  mesh.visible = false;
  scene.add(mesh);
  const age = new Float32Array(RINGS).fill(9), life = new Float32Array(RINGS).fill(1), size = new Float32Array(RINGS), thick = new Float32Array(RINGS);
  const e = new THREE.Euler(0, 0, 0, 'YXZ'), q = new THREE.Quaternion(), v = new THREE.Vector3(), one = new THREE.Vector3(1, 1, 1), m4 = new THREE.Matrix4();
  let next = 0;
  return {
    // tilt 0 = lying flat, PI/2 = facing outward
    add(x, y, z, radius, thickness, seconds, color, tilt = 0, delay = 0) {
      const i = next; next = (next + 1) % RINGS;
      age[i] = -delay; life[i] = seconds; size[i] = radius; thick[i] = thickness;
      m4.compose(v.set(x, y, z), q.setFromEuler(e.set(tilt, Math.atan2(x, z), 0)), one);
      mesh.setMatrixAt(i, m4);
      mesh.instanceMatrix.needsUpdate = true;
      tint.setXYZ(i, color.r, color.g, color.b);
      tint.needsUpdate = true;
    },
    update(dt) {
      let any = false;
      for (let i = 0; i < RINGS; i++) {
        if (age[i] >= life[i]) { shape.array[i * 2] = shape.array[i * 2 + 1] = 0; continue; }
        any = true;
        age[i] += dt;
        const t = clamp(age[i] / life[i], 0, 1), out = 1 - (1 - t) ** 3;
        shape.array[i * 2] = size[i] * (0.15 + 0.85 * out);
        shape.array[i * 2 + 1] = age[i] < 0 ? 0 : thick[i] * (1 - t) ** 0.7;
        if (age[i] < 0) shape.array[i * 2] = 0;
      }
      mesh.visible = any;
      if (any) shape.needsUpdate = true;
    },
    clear() { age.fill(9); shape.array.fill(0); mesh.visible = false; },
  };
}

// ---- effects ----
export function createFx(scene, camera, bus) {
  const calm = prefersCalm();
  const chunks = createPool(scene, new THREE.IcosahedronGeometry(1, 1), toyMaterial({ vertexColors: false, rim: 0.6, roughness: 0.5 }), 220, false);
  const leaves = createPool(scene, leafGeometry(), toyMaterial({ side: THREE.DoubleSide, rim: 0.25 }), 260, false);
  const stars = createPool(scene, starGeometry(), new THREE.MeshBasicMaterial({ vertexColors: true }), 220, true);
  const soft = createPool(scene, new THREE.PlaneGeometry(2, 2), softMaterial(), 200, 'soft');
  const cracks = createPool(scene, new THREE.PlaneGeometry(2, 2).rotateX(-Math.PI / 2), crackMaterial(), 5, 'floor');
  const streak = createStreak(scene), pools = [chunks, leaves, stars, soft, cracks];
  const rings = createRings(scene);
  let trauma = 0, trail = 0, aura = 0, px = 0, py = 0, pz = ORBIT_R;

  const punch = (deg) => { if (camera.userData) camera.userData.punch = Math.max(camera.userData.punch || 0, deg); };   // camera.js eases it
  const smoke = (x, y, z, n, cols, speed, size, life, kind = 0, up = 0.6, grav = 0, delay = 0) => {
    for (let i = 0; i < n; i++) { const a = rnd(0, TAU), q = rnd(0.2, 1) * speed; soft.add(x + rnd(-0.15, 0.15), y + rnd(-0.1, 0.2), z + rnd(-0.15, 0.15), Math.sin(a) * q, rnd(0.2, 1) * up + rnd(-0.3, 0.3) * speed, Math.cos(a) * q, grav, 2, rnd(0.6, 1.2) * life, rnd(0.6, 1.3) * size, pick(cols), kind, 0, 0, delay ? rnd(0, delay) : 0); }
  };
  const shake = (amount) => { if (!calm) trauma = Math.min(1, trauma + amount); };

  // Puff at the feet: spreads sideways along the platform and a little outward.
  function puff(pool, x, y, z, count, cols, speed, up, grav, size, life, stretch = 1) {
    const r = Math.hypot(x, z) || 1, ox = x / r, oz = z / r;
    for (let i = 0; i < count; i++) {
      const side = (i % 2 ? 1 : -1) * rnd(0.35, 1) * speed, out = rnd(0, 0.8) * speed;
      pool.add(x + oz * side * 0.12 + ox * 0.4, y + 0.1, z - ox * side * 0.12 + oz * 0.4,
        oz * side + ox * out, rnd(0.3, 1) * up, -ox * side + oz * out, grav, 2.2, rnd(0.7, 1.1) * life, rnd(0.8, 1.6) * size, pick(cols), stretch);
    }
  }
  // Round burst in the plane facing the player, with some depth.
  function burst(pool, x, y, z, count, cols, speed, grav, size, life, stretch = 1, drag = 3) {
    const r = Math.hypot(x, z) || 1, ox = x / r, oz = z / r, a0 = Math.random() * TAU;
    for (let i = 0; i < count; i++) {
      const a = a0 + (i / count) * TAU + rnd(-0.2, 0.2), s = speed * rnd(0.65, 1.1), side = Math.cos(a) * s, out = rnd(0.1, 0.5) * speed;
      pool.add(x + ox * 0.35, y, z + oz * 0.35, oz * side + ox * out, Math.sin(a) * s, -ox * side + oz * out, grav, drag, rnd(0.75, 1.1) * life, rnd(0.7, 1.2) * size, pick(cols), stretch);
    }
  }
  const wx = (o) => Math.sin(o.theta) * ORBIT_R, wz = (o) => Math.cos(o.theta) * ORBIT_R;

  bus.on('land', ({ platform, x, y, z, kind }) => {
    const type = platform?.type || kind, cols = COL[type] || COL.dal;
    if (type === 'mantar') {
      puff(chunks, x, y, z, 14, cols, 3.4, 5, 5, 0.15, 0.8);
      rings.add(x, y + 0.15, z, 1.9, 0.17, 0.5, cols[1]);
      rings.add(x, y + 0.5, z, 1.35, 0.13, 0.5, cols[0], 0, 0.09);
      shake(0.22);
    } else if (type === 'buz') puff(chunks, x, y, z, 9, cols, 4, 5, 15, 0.11, 0.6, 2.1);
    else if (type === 'recine') puff(chunks, x, y, z, 8, cols, 2.7, 5.4, 17, 0.14, 0.65, 1.45);
    else if (type === 'yildiz') { puff(stars, x, y, z, 9, cols, 3.6, 3.8, 2, 0.19, 0.8); rings.add(x, y + 0.08, z, 1.1, 0.07, 0.4, cols[0]); }
    else if (type === 'yaprak') puff(leaves, x, y, z, 6, cols, 3.4, 4.2, 5, 0.2, 0.85);
    else { puff(chunks, x, y, z, 9, cols, 3.4, 2.4, 3, 0.15, 0.55); if (type === 'dal') puff(leaves, x, y, z, 2, LEAVES[seasonOf(y)], 1.8, 3, 5, 0.15, 0.8); }
  });
  bus.on('break', ({ platform, slam }) => {
    if (!platform) return;
    if (slam || platform.type === 'catlak') {
      const x = wx(platform), z = wz(platform);
      puff(chunks, x, platform.y, z, 22, COL.wood, 5, 6, 16, 0.2, 0.95, 1.7); smoke(x, platform.y, z, 8, COL.smoke, 2.2, 0.55, 0.7);
      shake(0.35); punch(2.5);
      return;
    }
    puff(leaves, wx(platform), platform.y, wz(platform), 14, COL.yaprak, 3, 2.4, 6, 0.22, 1.1);
  });
  bus.on('collect', ({ item, combo = 0 }) => {
    if (!item) return;
    if (item.type === 'altin') {                      // golden confetti
      const x = wx(item), z = wz(item);
      for (let i = 0; i < 26; i++) { const a = rnd(0, TAU), q = rnd(1, 4.5); leaves.add(x, item.y, z, Math.sin(a) * q, rnd(3, 9), Math.cos(a) * q, 9, 1.4, rnd(0.9, 1.7), rnd(0.1, 0.17), pick(COL.gold), 0.7, 0, 1.4); }
      burst(stars, x, item.y, z, 14, COL.gold, 6, 2, 0.24, 0.8); smoke(x, item.y, z, 3, COL.gold, 0.4, 1.3, 0.5, 1);
      rings.add(x, item.y, z, 1.9, 0.14, 0.5, COL.gold[1], Math.PI / 2);
      return;
    }
    const x = wx(item), z = wz(item), c = clamp(combo, 0, 15), cols = c >= 6 ? COL.hot : COL.seed;
    burst(stars, x, item.y, z, 6 + (c >> 1) * 2, cols, 3.2 + c * 0.22, 3, 0.15 + c * 0.006, 0.5 + c * 0.015);
    if (combo > 0 && combo % 5 === 0) rings.add(x, item.y, z, 1.3 + c * 0.05, 0.1, 0.45, cols[1], Math.PI / 2);
  });
  bus.on('power', ({ type, item }) => {
    const x = item ? wx(item) : px, y = item ? item.y : py + 0.5, z = item ? wz(item) : pz, cols = COL[type] || COL.seed;
    burst(stars, x, y, z, 16, cols, 6, 2, 0.24, 0.8);
    burst(type === 'ucus' ? leaves : chunks, x, y, z, 10, cols, 4, 3, 0.15, 0.8);
    rings.add(x, y, z, 2.1, 0.17, 0.55, cols[0], Math.PI / 2);
    rings.add(x, y, z, 1.4, 0.12, 0.5, cols[2], Math.PI / 2, 0.1);
    shake(0.2);
  });
  bus.on('powerEnd', ({ type }) => burst(stars, px, py + 0.5, pz, 8, COL[type] || COL.poof, 2.8, 2, 0.15, 0.5));
  bus.on('stomp', ({ enemy }) => {
    const x = enemy ? wx(enemy) : px, y = enemy ? enemy.y : py, z = enemy ? wz(enemy) : pz;
    burst(stars, x, y, z, 14, COL.seed, 6.5, 4, 0.27, 0.65);
    burst(chunks, x, y, z, 9, COL.poof, 3.2, 0, 0.2, 0.5);
    rings.add(x, y, z, 1.7, 0.14, 0.4, COL.poof[0], Math.PI / 2);
    smoke(x, y, z, 2, COL.gold, 0.2, 1.1, 0.3, 1);
    shake(0.35); punch(2.5);
  });
  bus.on('hit', ({ shielded }) => { if (!shielded) shake(0.6); });
  bus.on('shieldBreak', () => {
    burst(chunks, px, py + 0.5, pz, 20, COL.kalkan, 7, 13, 0.17, 0.8, 1.9, 1.5);
    rings.add(px, py + 0.5, pz, 2, 0.15, 0.45, COL.kalkan[0], Math.PI / 2);
    shake(0.55);
  });
  bus.on('death', ({ reason }) => {
    const fell = reason === 'fall', r = Math.hypot(px, pz) || 1, ox = px / r, oz = pz / r;
    burst(chunks, px, py + 0.5, pz, 16, COL.poof, 4.5, -1, 0.3, 0.75);
    burst(stars, px, py + 0.5, pz, 10, COL.seed, 6, 6, 0.22, 0.8);
    // A fall ends below the screen: throw some leaves back up into view.
    if (fell) for (let i = 0; i < 16; i++) {
      const s = rnd(-2.4, 2.4);
      leaves.add(px, py, pz, oz * s + ox * rnd(0.3, 1.5), rnd(9, 15), -ox * s + oz * rnd(0.3, 1.5), 15, 0.4, rnd(1, 1.5), rnd(0.17, 0.26), pick(LEAVES[seasonOf(py)]));
    }
    smoke(px, py + 0.5, pz, 7, COL.smoke, 2, 0.6, 0.8);
    shake(0.7);
  });
  bus.on('season', ({ number = 0 }) => {
    // Leaves spiral up around the whole tree, past the player.
    const cols = LEAVES[number % SEASONS.length], theta = Math.atan2(px, pz);
    for (let i = 0; i < 130; i++) {
      const u = i / 130, a = theta + u * TAU * 3, r = rnd(4.4, 6.6);
      leaves.add(Math.sin(a) * r, py - 9 + rnd(-0.8, 0.8), Math.cos(a) * r, 0, rnd(11, 14), 0, 1.2, 0.12, rnd(1.7, 2.3), rnd(0.2, 0.34), pick(cols), 1, rnd(1.1, 1.7), 0.8, u * 0.75);
    }
    for (let i = 0; i < 24; i++) {
      const a = theta + (i / 24) * TAU;
      stars.add(Math.sin(a) * 5, py - 5, Math.cos(a) * 5, 0, rnd(9, 13), 0, 2, 0.3, 1.4, 0.2, pick(cols), 1, 1.3, 0, (i % 8) * 0.05);
    }
    shake(0.12);
  });
  bus.on('record', () => {
    const r = Math.hypot(px, pz) || 1, ox = px / r, oz = pz / r;
    for (let i = 0; i < 70; i++) {                    // two cannons, left and right below
      const s = i % 2 ? 1 : -1, x = px + oz * s * 2.8 + ox * 0.8, z = pz - ox * s * 2.8 + oz * 0.8, inward = -s * rnd(-0.6, 4);
      leaves.add(x, py - 2.5, z, oz * inward + ox * rnd(0, 1.5), rnd(11, 20), -ox * inward + oz * rnd(0, 1.5), 7, 1.7, rnd(1.6, 2.5), rnd(0.14, 0.22), pick(COL.party), rnd(0.55, 0.8), 0, 1.6, rnd(0, 0.15));
    }
    burst(stars, px, py + 0.5, pz, 14, COL.party, 7, 3, 0.24, 0.9);
    rings.add(px, py + 0.5, pz, 2.4, 0.15, 0.6, COL.seed[0], Math.PI / 2);
  });

  // ---- v2 moves ----
  bus.on('airjump', () => {
    rings.add(px, py + 0.02, pz, 0.95, 0.09, 0.35, COL.ucus[2]);
    smoke(px, py, pz, 5, COL.ucus, 1.6, 0.26, 0.4, 0, -0.8);
    burst(stars, px, py, pz, 5, COL.ucus, 2.4, 3, 0.11, 0.4);
  });
  bus.on('slamStart', () => { rings.add(px, py + 0.5, pz, 0.9, 0.08, 0.25, COL.hot[1]); smoke(px, py + 0.6, pz, 2, COL.gold, 0.2, 0.9, 0.25, 1); });
  bus.on('slamLand', ({ x, y, z }) => {
    cracks.add(x, y + 0.04, z, 0, 0, 0, 0, 0, 0.9, 1.7, COL.ember[0]);
    rings.add(x, y + 0.12, z, 2.5, 0.2, 0.42, COL.gold[1]); rings.add(x, y + 0.1, z, 1.6, 0.13, 0.42, COL.hot[0], 0, 0.06);
    puff(chunks, x, y, z, 14, COL.wood, 5, 6.5, 17, 0.13, 0.75); smoke(x, y + 0.1, z, 9, COL.smoke, 4.2, 0.45, 0.55, 0, 0.8);
    shake(0.42); punch(3);
  });
  bus.on('chest', ({ item }) => {
    if (!item) return;
    const x = wx(item), y = item.y + 0.5, z = wz(item);
    burst(stars, x, y, z, 22, COL.gold, 7.5, 5, 0.27, 0.95); burst(chunks, x, y, z, 12, COL.wood, 5, 14, 0.13, 0.8, 1.6, 1);
    smoke(x, y, z, 4, COL.gold, 0.5, 1.7, 0.6, 1); rings.add(x, y, z, 2.3, 0.18, 0.5, COL.gold[0], Math.PI / 2);
    shake(0.3); punch(2.5);
  });
  bus.on('fever', ({ on }) => {
    burst(stars, px, py + 0.5, pz, on ? 26 : 10, COL.fever, on ? 8 : 3, 2, on ? 0.27 : 0.16, on ? 1 : 0.6);
    if (!on) return;
    for (let i = 0; i < 3; i++) rings.add(px, py + 0.5, pz, 1.4 + i * 0.7, 0.15, 0.55, COL.fever[i * 2], Math.PI / 2, i * 0.07);
    shake(0.3); punch(4);
  });
  bus.on('barrelFire', ({ gadget, angle = 0 }) => {
    const x = gadget ? wx(gadget) : px, y = gadget ? gadget.y : py, z = gadget ? wz(gadget) : pz, r = Math.hypot(x, z) || 1, ox = x / r, oz = z / r, s = Math.sin(angle), c = Math.cos(angle);
    for (let i = 0; i < 14; i++) { const q = rnd(1, 7), w = rnd(-1, 1), e = s * q + c * w; soft.add(x + oz * s * 0.7, y + c * 0.7, z - ox * s * 0.7, oz * e + ox * rnd(0, 1), c * q - s * w, -ox * e + oz * rnd(0, 1), -0.8, 3.2, rnd(0.5, 1.1), rnd(0.35, 0.75), pick(COL.smoke), 0); }
    smoke(x, y + c * 0.8, z, 3, COL.ember, 0.4, 1.2, 0.22, 1); burst(stars, x, y + 0.5, z, 8, COL.hot, 6, 4, 0.18, 0.5);
    shake(0.45); punch(3);
  });
  bus.on('rescue', () => { smoke(px, py, pz, 10, COL.ucus, 1.2, 0.7, 0.9, 0, 3); burst(stars, px, py + 0.5, pz, 12, COL.kalkan, 5, 2, 0.2, 0.8); rings.add(px, py + 0.1, pz, 2, 0.16, 0.5, COL.kalkan[0]); });

  // ---- bosses ----
  const HIT = { bal: COL.recine, yapis: COL.recine, buz: COL.buz, kar: COL.poof, gok: COL.yildiz, tuy: COL.party };
  bus.on('bossImpact', ({ kind, theta, y }) => {
    const x = Math.sin(theta) * ORBIT_R, z = Math.cos(theta) * ORBIT_R;
    if (kind === 'dalga' || kind === 'carpma' || kind === 'dalis') {
      smoke(x, y + 0.1, z, 8, COL.smoke, 4, 0.6, 0.6, 0, 0.8); puff(chunks, x, y, z, 10, COL.wood, 5, 5, 15, 0.15, 0.7);
      rings.add(x, y + 0.1, z, 2.6, 0.16, 0.4, COL.poof[1]); cracks.add(x, y + 0.04, z, 0, 0, 0, 0, 0, 1, 1.9, COL.ember[1]);
      shake(kind === 'dalga' ? 0.32 : 0.45);
    } else if (kind === 'zirh') { burst(stars, x, y, z, 7, COL.ucus, 4, 6, 0.13, 0.35); rings.add(x, y, z, 1, 0.08, 0.25, COL.ucus[0]); }
    else {
      const cols = HIT[kind] || COL.poof;
      puff(kind === 'gok' ? stars : chunks, x, y, z, kind === 'yapis' ? 5 : 9, cols, 3.4, 4.5, 13, 0.14, 0.6, kind === 'buz' ? 2 : 1.2);
      if (kind === 'gok') { smoke(x, y + 0.2, z, 3, COL.yildiz, 0.4, 0.9, 0.3, 1); shake(0.1); } else if (kind !== 'yapis') smoke(x, y + 0.1, z, 3, kind === 'bal' ? COL.recine : COL.poof, 1.5, 0.35, 0.45);
    }
  });
  bus.on('bossHit', ({ theta, y, slam }) => {
    const x = theta === undefined ? px : Math.sin(theta) * ORBIT_R, z = theta === undefined ? pz : Math.cos(theta) * ORBIT_R, h = y === undefined ? py : y;
    burst(stars, x, h, z, slam ? 26 : 18, COL.hot, slam ? 10 : 8, 4, 0.32, 0.8); burst(chunks, x, h, z, 12, COL.poof, 5, 6, 0.18, 0.6);
    smoke(x, h, z, 4, COL.ember, 0.6, 1.8, 0.35, 1);
    rings.add(x, h, z, 2.8, 0.22, 0.45, COL.poof[0], Math.PI / 2); rings.add(x, h, z, 1.9, 0.16, 0.45, COL.hot[0], Math.PI / 2, 0.07);
    shake(slam ? 0.7 : 0.55); punch(slam ? 6 : 4.5);
  });
  bus.on('bossDown', ({ x, y, z }) => {
    for (let k = 0; k < 4; k++) {                     // a chain of pops, then embers drifting up slowly
      const dx = rnd(-0.9, 0.9) * (k ? 1 : 0), h = y + rnd(0, 1.6) * (k ? 1 : 0);
      rings.add(x + dx, h, z, 3 + k * 0.5, 0.22, 0.6, COL.party[k], Math.PI / 2, k * 0.16);
    }
    burst(stars, x, y + 0.6, z, 36, COL.party, 11, 5, 0.34, 1.4, 1, 1.8); burst(chunks, x, y + 0.6, z, 28, COL.ember, 9, 12, 0.2, 1.2, 1.3, 1.4);
    smoke(x, y + 0.4, z, 16, COL.smoke, 3.5, 1.1, 1.3, 0, 1.6, 0, 0.5); smoke(x, y + 0.6, z, 5, COL.ember, 0.6, 3, 0.5, 1);
    for (let i = 0; i < 55; i++) { const a = rnd(0, TAU), q = rnd(0.5, 4); soft.add(x + rnd(-0.6, 0.6), y + rnd(-0.6, 1.6), z + rnd(-0.6, 0.6), Math.sin(a) * q, rnd(0.5, 4), Math.cos(a) * q, -0.4, 1.3, rnd(1.6, 3.4), rnd(0.1, 0.24), pick(COL.ember), 1, 0, 0.7, rnd(0, 0.35)); }
    shake(1); punch(6);
  });
  bus.on('barrierHit', ({ x, y, z }) => { rings.add(x, y - 0.1, z, 1.7, 0.12, 0.4, COL.miknatis[0]); burst(stars, x, y - 0.2, z, 10, COL.miknatis, 4, 7, 0.17, 0.55); shake(0.25); });

  function seasonOf(y) { return seasonNumber(y) % SEASONS.length; }

  return {
    shake,
    update(p, pos, time, dt) {
      px = pos.x; py = pos.y; pz = pos.z;
      // Trail dots while flying or rising fast
      const flying = p.alive && p.flyT > 0;
      if (flying || (p.alive && p.vy > 13.5)) {
        for (trail += dt * (flying ? 60 : 64); trail >= 1; trail--) {
          const r = Math.hypot(px, pz) || 1, ox = px / r, oz = pz / r, s = rnd(-0.26, 0.26), back = rnd(0, 1) * p.vy * dt;
          const x = px + oz * s + ox * 0.1, z = pz - ox * s + oz * 0.1, y = py + 0.1 - back;
          if (flying && Math.random() < 0.45) stars.add(x, y, z, oz * s * 4, rnd(-1, 1), -ox * s * 4, 1, 1, rnd(0.45, 0.8), rnd(0.12, 0.2), pick(COL.ucus));
          else chunks.add(x, y, z, oz * s * 3, rnd(-0.5, 1.5), -ox * s * 3, 0, 1, rnd(0.4, 0.7), rnd(0.14, 0.24), pick(flying ? COL.ucus : COL.mantar));
        }
      } else trail = 0;

      streak.update(p.alive && !!p.slam, px, py, pz, time, dt);
      const fever = p.alive && p.feverT > 0, tunnel = p.mode === 'kovuk', windy = p.alive && p.mode === 'air' && !(p.flyT > 0) && Math.abs(p.vy - WIND_V) < 0.02;
      if (fever || tunnel || windy) {
        for (aura += dt * (fever ? 50 : tunnel ? 60 : 22); aura >= 1; aura--) {
          const a = rnd(0, TAU), q = rnd(0.2, 0.6);
          if (tunnel) { const th = Math.atan2(px, pz) + rnd(-0.35, 0.35); if (Math.random() < 0.5) soft.add(Math.sin(th) * 3.45, py + rnd(-0.6, 1.2), Math.cos(th) * 3.45, 0, rnd(1, 4), 0, 0, 1, 0.6, rnd(0.12, 0.3), pick(COL.seed), 1, rnd(1, 3)); else leaves.add(Math.sin(th) * 3.6, py + rnd(-0.6, 1), Math.cos(th) * 3.6, 0, rnd(1, 4), 0, 0, 1, 0.8, rnd(0.1, 0.18), pick(LEAVES[seasonOf(py)]), 1, rnd(1.5, 3.5)); }
          else if (windy) leaves.add(px + rnd(-1.5, 1.5), py - rnd(1, 3), pz + rnd(-0.6, 0.8), 0, rnd(9, 14), 0, 0, 0.3, rnd(0.6, 1), rnd(0.1, 0.18), pick(LEAVES[seasonOf(py)]), 1, rnd(-0.5, 0.5), 1.5);
          else if (Math.random() < 0.6) soft.add(px + Math.sin(a) * q * 0.7, py + rnd(0, 0.9), pz + Math.cos(a) * q * 0.7, 0, rnd(0.6, 2.4), 0, 0, 1, rnd(0.35, 0.6), rnd(0.25, 0.45), COL.fever[(time * 9 | 0) % 6], 1);
          else stars.add(px + Math.sin(a) * q, py + rnd(0, 0.7), pz + Math.cos(a) * q, Math.sin(a), rnd(-1, 1), Math.cos(a), 1, 1, rnd(0.5, 0.9), rnd(0.1, 0.19), COL.fever[(time * 9 | 0) % 6]);
        }
      } else aura = 0;

      for (const q of pools) q.update(dt);
      rings.update(dt);

      // The rig sets the camera from scratch before this, so offsets never add up.
      if (trauma > 0) {
        const s = trauma * trauma, a = Math.atan2(camera.position.x, camera.position.z);
        const side = (Math.sin(time * 61) + Math.sin(time * 37 + 1)) * 0.24 * s;
        camera.position.x += Math.cos(a) * side;
        camera.position.z -= Math.sin(a) * side;
        camera.position.y += (Math.sin(time * 53 + 2) + Math.sin(time * 41)) * 0.24 * s;
        camera.rotation.z += Math.sin(time * 47 + 4) * 0.03 * s;
        trauma = Math.max(0, trauma - dt * 1.7);
      }
    },
    reset() { for (const q of pools) q.clear(); rings.clear(); streak.clear(); trauma = trail = aura = 0; if (camera.userData) camera.userData.punch = 0; },
  };
}
