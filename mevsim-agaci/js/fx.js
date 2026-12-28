// Particles, rings, trail and screen shake. Everything is pooled: 4 instanced meshes, 0 draw calls when idle.
import * as THREE from 'three';
import { ORBIT_R, SEASONS, TAU, clamp, seasonNumber } from './config.js';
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
const LEAVES = SEASONS.map((s) => palette(...s.leaf, s.accent));

// ---- geometry ----
function starGeometry() {
  const s = new THREE.Shape();
  for (let i = 0; i < 10; i++) {
    const r = i % 2 ? 0.5 : 1, a = (i / 10) * TAU;
    s[i ? 'lineTo' : 'moveTo'](Math.sin(a) * r, Math.cos(a) * r);
  }
  return new THREE.ShapeGeometry(s);
}
function leafGeometry() {          // six-point leaf, folded along the middle
  const g = new THREE.BufferGeometry();
  const top = [0, 1, 0], end = [0, -1, 0], mid = [0, 0, -0.18];
  const l1 = [-0.55, 0.35, 0.1], l2 = [-0.5, -0.4, 0.1], r1 = [0.55, 0.35, 0.1], r2 = [0.5, -0.4, 0.1];
  g.setAttribute('position', new THREE.Float32BufferAttribute([top, l1, mid, l1, l2, mid, l2, end, mid, end, r2, mid, r2, r1, mid, r1, top, mid].flat(), 3));
  g.computeVertexNormals();
  return g;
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
const RINGS = 8;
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
  const chunks = createPool(scene, new THREE.IcosahedronGeometry(1, 0), new THREE.MeshLambertMaterial({ flatShading: true }), 200, false);
  const leaves = createPool(scene, leafGeometry(), new THREE.MeshLambertMaterial({ side: THREE.DoubleSide }), 260, false);
  const stars = createPool(scene, starGeometry(), new THREE.MeshBasicMaterial({ side: THREE.DoubleSide }), 200, true);
  const rings = createRings(scene);
  let trauma = 0, trail = 0, px = 0, py = 0, pz = ORBIT_R;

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
  bus.on('break', ({ platform }) => {
    if (!platform) return;
    puff(leaves, wx(platform), platform.y, wz(platform), 14, COL.yaprak, 3, 2.4, 6, 0.22, 1.1);
  });
  bus.on('collect', ({ item, combo = 0 }) => {
    if (!item) return;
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
    shake(0.35);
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

      chunks.update(dt); leaves.update(dt); stars.update(dt); rings.update(dt);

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
    reset() { chunks.clear(); leaves.clear(); stars.clear(); rings.clear(); trauma = trail = 0; },
  };
}
