// Seeds, power-ups, chests and enemies: instanced visuals and animation on top of entity-rules.js (behaviour) and entity-models.js (shapes).
import * as THREE from 'three';
import { ORBIT_R, TAU, wrapAngle, clamp, makeRng } from './config.js';
import { createRules, resetRules, stepRules, noteSlam, KINDS } from './entity-rules.js';
import { toyMaterial } from './kit.js';
import * as G from './entity-models.js';

const VIEW = 14;                 // draw only this close to the player (height)
const SIDE = 2.4;                // ...and not hidden behind the trunk (radians from the camera)
const SIZE = { ari: 1.3, baykus: 1.25, diken: 1.1, salyangoz: 1.12, tukuren: 1.12, orumcek: 1.15, penguen: 1.2, hayalet: 1.35 };  // a little larger than the hit circle: forgiving

const C = (c, k = 1) => new THREE.Color(c).multiplyScalar(k);
const WHITE = C('#ffffff');
const TINT = {                   // glow and halo; above 1 so bloom picks them up
  tohum: C('#ffc93a', 1.1), altin: C('#ffb81f', 1.8), ucus: C('#46c8ff', 1.5), kalkan: C('#3df0a8', 1.4), miknatis: C('#ff5a80', 1.5), zaman: C('#b08aff', 1.6), kalp: C('#ff5a8c', 1.6), sandik: C('#ffcf4a', 1.6),
};
const SKIN = { ari: C('#ffc21a'), baykus: C('#7b5595'), diken: C('#d32a55'), salyangoz: C('#ffd89a'), tukuren: C('#59b83c'), orumcek: C('#6d3f89'), penguen: C('#2f4f8f'), hayalet: C('#b9c8ff') };
const BROW = { ari: C('#2e1a33'), baykus: C('#2f1c45'), diken: C('#4a0a2a'), salyangoz: C('#8a4a24'), tukuren: C('#1f5a2c'), orumcek: C('#ff8a1f'), penguen: C('#0f1a3a'), hayalet: C('#4a35b8') };
const LEG = C('#4b2463'), LEG_TIP = C('#ff8a1f', 0.9), STEM = C('#6cc04a'), STALK = C('#ffd89a'), THREAD = C('#ffffff', 1.1), ARROW = C('#fff3b0', 1.5), SHADE = C('#c9d4ff');

export function createEntities(scene, bus) {
  const root = new THREE.Group();
  scene.add(root);
  const solid = toyMaterial({ roughness: 0.66 });
  const shiny = G.glossy({}, 0.45, 0.55);
  const gold = G.glossy({ roughness: 0.25, emissive: '#ff9a00', emissiveIntensity: 0.22, rim: 0.8, rimColor: '#ffe9a0' }, 0.7, 0.85);
  const power = G.glossy({ emissive: '#ffffff', emissiveIntensity: 0.03, rim: 0.4 }, 0.4, 0.6);
  const goo = G.glossy({ emissive: '#a020ff', emissiveIntensity: 0.6, rim: 0.9, rimColor: '#ff9aff' }, 0.9, 0.2);
  const gauze = toyMaterial({ transparent: true, opacity: 0.72, depthWrite: false, side: THREE.DoubleSide, emissive: '#7fb8d8', emissiveIntensity: 0.35 });
  const spirit = G.ghostMaterial();

  const pools = [];
  function pool(geo, mat, max, { shadow = true, order = 0 } = {}) {
    const m = new THREE.InstancedMesh(geo, mat, max);
    m.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
    m.setColorAt(0, WHITE);
    m.frustumCulled = false; m.count = 0; m.renderOrder = order; m.userData.max = max;
    m.castShadow = shadow; m.receiveShadow = shadow;
    root.add(m); pools.push(m);
    return m;
  }
  const flat = { shadow: false, order: 1 };
  const sprite = (map) => new THREE.MeshBasicMaterial({ map, transparent: true, depthWrite: false, fog: false });
  const quad = () => new THREE.PlaneGeometry(1, 1);
  const glow = pool(quad(), sprite(G.glowTexture()), 160, flat);
  const rays = pool(quad(), sprite(G.raysTexture()), 12, flat);
  const star = pool(quad(), sprite(G.starTexture()), 60, { shadow: false, order: 3 });
  const beam = pool(quad(), sprite(G.beamTexture()), 8, { shadow: false, order: 2 });
  const bubble = pool(quad(), sprite(G.bubbleTexture()), 10, { shadow: false, order: 2 });
  const halo = pool(G.halo(), new THREE.MeshBasicMaterial({ vertexColors: true, fog: false }), 20, { shadow: false });
  const seed = pool(G.seed(), gold, 120);
  const item = {
    altin: pool(G.goldAcorn(), gold, 8), ucus: pool(G.dandelion(), power, 8), kalkan: pool(G.shieldAcorn(), power, 8),
    miknatis: pool(G.magnetFlower(), power, 8), zaman: pool(G.hourglass(), power, 8), kalp: pool(G.heart(), power, 8),
  };
  const chest = pool(G.chestBase(), solid, 6), chestLid = pool(G.chestLid(), solid, 6);
  const eye = pool(G.eye(), shiny, 48), lid = pool(G.lid(), solid, 48), brow = pool(G.brow(), solid, 48), limb = pool(G.limb(), solid, 160);
  const bee = pool(G.beeBody(), solid, 16), beeWing = pool(G.beeWing(), gauze, 64, { shadow: false, order: 2 });
  const owl = pool(G.owlBody(), solid, 12), owlWing = pool(G.owlWing(), solid, 48);
  const wormSeg = pool(G.wormSeg(), solid, 48), wormHead = pool(G.wormHead(), solid, 12);
  const snail = pool(G.snailBody(), solid, 12), shell = pool(G.snailShell(), shiny, 12);
  const plantBase = pool(G.plantBase(), solid, 12), plantHead = pool(G.plantHead(), shiny, 12), blob = pool(G.blob(), goo, 80);
  const spider = pool(G.spiderBody(), solid, 12);
  const peng = pool(G.penguinBody(), solid, 12), pengHead = pool(G.penguinHead(), solid, 12), flipper = pool(G.flipper(), solid, 24);
  const wraith = pool(G.ghostBody(), spirit, 12, { shadow: false, order: 1 });
  const fade = new THREE.InstancedBufferAttribute(new Float32Array(12), 1); fade.setUsage(THREE.DynamicDrawUsage);
  wraith.geometry.setAttribute('aFade', fade);

  // The real camera, one frame late (sprites face it; the menu camera is not at player.theta).
  let camX = 0, camZ = 17.5, camSeen = false;
  glow.onBeforeRender = (r, s, cam) => { if (cam.isPerspectiveCamera) { camX = cam.position.x; camZ = cam.position.z; camSeen = true; } };

  // ---- matrix helpers (no allocation) ----
  const M = new THREE.Matrix4(), W = new THREE.Matrix4(), Q = new THREE.Quaternion(), E = new THREE.Euler(), P = new THREE.Vector3(), S = new THREE.Vector3(), UP = new THREE.Vector3(0, 1, 0), D = new THREE.Vector3();
  const BODY = new THREE.Matrix4(), HEAD = new THREE.Matrix4(), ARM = new THREE.Matrix4();
  const put = (mesh, m, tint = WHITE) => {
    if (mesh.count >= mesh.userData.max) return;
    mesh.setColorAt(mesh.count, tint);
    mesh.setMatrixAt(mesh.count++, m);
  };
  const mat = (x, y, z, rx, ry, rz, sx, sy = sx, sz = sx) => M.compose(P.set(x, y, z), Q.setFromEuler(E.set(rx, ry, rz, 'YXZ')), S.set(sx, sy, sz));
  const part = (mesh, base, x, y, z, rx, ry, rz, sx, sy, sz, tint) => { put(mesh, W.multiplyMatrices(base, mat(x, y, z, rx, ry, rz, sx, sy, sz)), tint); return W; };
  function bone(base, ax, ay, az, bx, by, bz, r, tint) {      // limb from a to b
    D.set(bx - ax, by - ay, bz - az); const len = D.length() || 1e-4; D.multiplyScalar(1 / len);
    put(limb, W.multiplyMatrices(base, M.compose(P.set(ax, ay, az), Q.setFromUnitVectors(UP, D), S.set(r, len, r))), tint);
  }

  // ---- faces: shared eyes, lids and brows. mood: 0 calm .. 1 furious; shock 0..1 = knocked out of its senses ----
  const face = { mood: 0, shock: 0, lx: 0, ly: 0, blink: 0, type: 'ari' };
  function oneEye(base, s, x, y, z, r, turn, size = 1, brows = true) {
    const f = face, k = size * (1 + f.shock * 0.18 + f.mood * 0.05);
    part(eye, base, x, y, z, clamp(-f.ly, -0.4, 0.4), turn * s + clamp(f.lx, -0.45, 0.45), f.shock ? s * 0.5 : 0, r * k, r * k, r * 0.8 * k);
    const shut = Math.max(f.blink, f.shock ? 0 : 0.18 + f.mood * 0.16);
    part(lid, base, x, y, z, -0.75 + shut * 2.1, turn * s, s * (0.12 + f.mood * 0.42) * (1 - f.shock), r * k * 1.03, r * k * 1.03, r * 0.84 * k, SKIN[f.type]);
    if (brows) part(brow, base, x + s * r * 0.1, y + r * (1.12 + f.shock * 0.35 - f.mood * 0.16), z + r * 0.62, 0.2, turn * s, f.shock ? -s * 0.45 : s * (0.22 + f.mood * 0.4), r * 2.15, r * 1.7, r * 1.7, BROW[f.type]);
  }
  const eyes = (base, x, y, z, r, turn = 0.15, brows = true) => { oneEye(base, -1, -x, y, z, r, turn, 1, brows); oneEye(base, 1, x, y, z, r, turn, 1, brows); };

  // ---- enemies. o = { type, id, dir, charge, pose, alpha, shell, shellT, recoil }, hurt = tumbling ----
  function drawEnemy(o, x, y, z, yaw, pitch, roll, scale, time, hurt) {
    const ph = o.id * 1.7, mood = hurt ? 0 : o.mood || 0, charge = hurt ? 0 : o.charge || 0;
    face.type = o.type; face.shock = hurt ? 1 : 0; face.mood = Math.max(mood, charge);
    const bl = (time * 0.32 + ph * 0.61) % 1;
    face.blink = !hurt && bl > 0.955 ? Math.sin((bl - 0.955) / 0.045 * Math.PI) : 0;
    face.lx = hurt ? 0 : (o.lookX || 0); face.ly = hurt ? 0 : (o.lookY || 0);
    switch (o.type) {
      case 'ari': {
        const beat = Math.sin(time * 58 + ph), w = 0.35 + beat * 0.6;
        BODY.copy(mat(x, y + Math.sin(time * 7 + ph) * 0.05, z, pitch + 0.1 + mood * 0.12, yaw, roll + Math.sin(time * 3.4 + ph) * 0.07, scale));
        put(bee, BODY);
        for (let s = -1; s < 2; s += 2) for (let k = 0; k < 2; k++) part(beeWing, BODY, s * 0.1, 0.3 - k * 0.03, -0.02 - k * 0.12, 0, (s > 0 ? 0 : Math.PI) + s * (0.3 + k * 0.35), w - k * 0.25, 1.12 - k * 0.28);
        eyes(BODY, 0.125, 0.09, 0.49, 0.105, 0.2);
        break;
      }
      case 'baykus': {
        const f = Math.sin(time * 7 + ph), late = Math.sin(time * 7 + ph - 0.9);
        BODY.copy(mat(x, y - f * 0.06, z, pitch, yaw, roll, scale, scale * (1 + f * 0.025)));
        put(owl, BODY);
        for (let s = -1; s < 2; s += 2) {
          ARM.multiplyMatrices(BODY, mat(s * 0.38, 0.12, 0, 0, s > 0 ? 0.15 : Math.PI - 0.15, 0.1 + f * 0.6, 1));
          put(owlWing, ARM);
          part(owlWing, ARM, 0.4, -0.01, 0, 0, 0, late * 0.5 - 0.1, 0.85);
        }
        eyes(BODY, 0.165, 0.15, 0.415, 0.13, 0.22);
        break;
      }
      case 'diken':
        BODY.copy(mat(x, y, z, pitch, yaw, roll, scale));
        for (let i = 0; i < 5; i++) {     // a hump travels along the body
          const w = Math.sin(time * 4.4 + ph - i * 1.1), lift = Math.max(0, w) * 0.13, sq = 1 + w * 0.05;
          if (i < 4) part(wormSeg, BODY, -0.56 + i * 0.235 + w * 0.025, -0.1 + lift, 0, 0, w * 0.1, w * 0.12, 0.72 + i * 0.08, (0.72 + i * 0.08) * sq);
          else HEAD.copy(part(wormHead, BODY, 0.42 + w * 0.04, 0.02 + lift * 0.6 + mood * 0.05, 0.05, -mood * 0.12, 0.25 + Math.sin(time * 1.3 + ph) * 0.2 * (1 - mood), w * 0.06, 1));
        }
        eyes(HEAD, 0.11, 0.04, 0.225, 0.095, 0.2);
        break;
      case 'salyangoz': {
        const crawl = Math.sin(time * 5 + ph);
        BODY.copy(mat(x, y, z, pitch, yaw, roll, scale, scale, scale * (1 + crawl * 0.045)));
        if (o.shell) { put(shell, W.multiplyMatrices(BODY, mat(0, 0.42, 0, o.shellT * 14, 0, 0, 1.12))); break; }
        put(snail, BODY);
        part(shell, BODY, 0, 0.52 + crawl * 0.012, -0.14, crawl * 0.05, 0, crawl * 0.04, 1.02);
        for (let s = -1; s < 2; s += 2) {
          const sway = Math.sin(time * 2.3 + ph + s) * 0.03, h = 0.86 - mood * 0.06 + (hurt ? -0.1 : 0);
          bone(BODY, s * 0.09, 0.58, 0.55, s * 0.15 + sway, h, 0.62, 0.05, STALK);
          oneEye(BODY, s, s * 0.155 + sway, h + 0.06, 0.64, 0.115, 0.1);
        }
        break;
      }
      case 'tukuren': {
        const rec = o.recoil || 0, sway = Math.sin(time * 1.7 + ph) * 0.05, puff = 1 + charge * 0.24 - rec * 0.14, tremble = charge * Math.sin(time * 45) * 0.018;
        BODY.copy(mat(x, y, z, pitch, yaw, roll, scale));
        put(plantBase, BODY);
        const lean = -charge * 0.14 + rec * 0.12, hy = 0.62 - charge * 0.06 + Math.sin(time * 3.4 + ph) * 0.015;
        bone(BODY, 0, 0.05, 0, -sway, 0.34, lean * 0.4 - 0.06, 0.1, STEM);
        bone(BODY, -sway, 0.32, lean * 0.4 - 0.06, sway + tremble, hy, lean, 0.088, STEM);
        HEAD.copy(part(plantHead, BODY, sway + tremble, hy, lean, -charge * 0.42 + rec * 0.3 - 0.05, 0, -sway, puff, puff * (1 - rec * 0.1), puff * (1 - charge * 0.12 + rec * 0.35)));
        eyes(HEAD, 0.16, 0.33, 0.29, 0.115, 0.25);
        if (charge > 0.1) part(blob, HEAD, 0, 0.07, 0.4, time * 4, 0, 0, charge * 0.75);     // the next shot swells in its mouth
        break;
      }
      case 'orumcek': {
        const climb = o.dir || 0;
        BODY.copy(mat(x, y, z, pitch, yaw, roll + Math.sin(time * 1.6 + ph) * 0.08, scale));
        if (!hurt) bone(BODY, 0, 0.7, -0.1, 0, (o.top - y) / scale, -0.1, 0.014, THREAD);
        put(spider, BODY);
        for (let s = -1; s < 2; s += 2) for (let i = 0; i < 4; i++) {
          const w = Math.sin(time * (hurt ? 26 : 4 + mood * 7) + ph + i * 1.5 + s) * (0.05 + mood * 0.05), up = 0.36 - i * 0.2 + w, out = 0.55 + (i === 1 || i === 2 ? 0.08 : 0);
          bone(BODY, s * 0.2, -0.02 - i * 0.05, 0.02 + i * 0.02, s * out, up + 0.12, 0.1 + i * 0.03, 0.05, LEG);
          bone(BODY, s * out, up + 0.1, 0.1 + i * 0.03, s * (out + 0.14 + mood * 0.06), up - 0.3 - climb * 0.06, 0.2 + i * 0.04, 0.036, LEG_TIP);
        }
        eyes(BODY, 0.12, -0.08, 0.325, 0.115, 0.2);
        break;
      }
      case 'penguen': {
        const up = hurt ? 1 : o.pose ?? 1, down = 1 - up, hop = up * Math.abs(Math.sin(time * 6 + ph)) * 0.04, wind = charge * 0.35;
        BODY.copy(mat(x, y + 0.42 + 0.1 * up + hop, z, pitch + down * 1.35 - wind, yaw, roll + up * Math.sin(time * 6 + ph) * 0.06, scale));
        put(peng, BODY);
        HEAD.copy(part(pengHead, BODY, 0, 0.26, 0.02 * down, -down * 1.2 + wind * 0.8, 0, 0, 1));
        for (let s = -1; s < 2; s += 2) part(flipper, BODY, s * 0.33, 0.17, 0, down * 0.9 - charge * 0.6, 0, s * (0.3 + down * 0.85 + charge * (0.9 + Math.sin(time * 30) * 0.35) + (hurt ? 1.6 + Math.sin(time * 40) * 0.5 : 0)), s, 1, 1);
        eyes(HEAD, 0.115, 0.27, 0.235, 0.09, 0.22);
        break;
      }
      default: {                          // hayalet
        const a = hurt ? 0.8 : o.alpha ?? 1, breathe = Math.sin(time * 2.2 + ph) * 0.04, i = wraith.count;
        BODY.copy(mat(x, y + 0.1 + breathe, z, pitch + 0.1 * a, yaw, roll + Math.sin(time * 1.5 + ph) * 0.06, scale * (1 - breathe * 0.5), scale * (1 + breathe)));
        put(wraith, BODY); if (i < 12) fade.array[i] = a;
        for (let s = -1; s < 2; s += 2) if (a > 0.15) {
          const reach = mood * a, wv = Math.sin(time * 3 + ph + s) * 0.05;
          bone(BODY, s * 0.36, -0.08, 0.1, s * (0.6 - reach * 0.15), -0.12 + reach * 0.26 + wv, 0.2 + reach * 0.3, 0.085 * Math.min(1, a * 1.6), SHADE);
        }
        face.blink = Math.max(face.blink, 1 - a);
        if (a > 0.08) { const k = 0.4 + 0.6 * Math.min(1, a * 1.5); oneEye(BODY, -1, -0.145, 0.13, 0.36, 0.115, 0.2, k); oneEye(BODY, 1, 0.145, 0.13, 0.36, 0.115, 0.2, k); }
      }
    }
  }

  // ---- knocked-out enemies tumble away; blobs pop. Small fixed pools. ----
  const rnd = makeRng(7);
  const ghosts = Array.from({ length: 10 }, () => ({ t: 9, type: 'ari', id: 0, theta: 0, y: 0, r: 0, vx: 0, vy: 0, spin: 0, flat: 0, dir: 1 }));
  const pops = Array.from({ length: 6 }, () => ({ t: 9, theta: 0, y: 0 }));
  let nextGhost = 0, nextPop = 0;
  const anim = {
    knock(e, dir, by) {
      const g = ghosts[nextGhost++ % ghosts.length], k = KINDS[e.type];
      g.t = 0; g.type = e.type; g.id = e.id; g.theta = e.theta; g.y = e.y; g.r = ORBIT_R; g.dir = e.dir || 1;
      g.flat = by === 'stomp' ? 1 : 0;          // squashed first, then falls
      g.vx = dir * (by === 'stomp' ? 0.35 : 0.9 + rnd() * 0.5); g.vy = by === 'stomp' ? 3 : 9; g.spin = -dir * (7 + rnd() * 4);
      g.h = k ? k.h : 0;
    },
    splat(b) { const q = pops[nextPop++ % pops.length]; q.t = 0; q.theta = b.theta; q.y = b.y; },
  };

  const rules = createRules();
  bus.on('slamLand', (d) => noteSlam(rules, d));

  function drawItem(it, time, player) {
    const sx = Math.sin(it.theta), sz = Math.cos(it.theta), ph = it.id * 0.9 % 100;
    const x0 = sx * ORBIT_R, z0 = sz * ORBIT_R, tint = TINT[it.type] || WHITE;
    if (it.type === 'sandik') {
      const t = it.taken ? it.openT ?? 9 : -1;
      if (t > 3.2) return;
      const near = Math.abs(wrapAngle(it.theta - player.theta)) * ORBIT_R < 3 && Math.abs(player.y - it.y) < 5;
      const jig = t < 0 && (time * 0.7 + ph) % 1 > 0.72 ? Math.sin(time * 38) * 0.035 : 0;     // something wants out
      const open = t < 0 ? Math.abs(jig) * 1.6 : 1 - Math.exp(-t * 9) * Math.cos(t * 16);
      const s = 1.12 * (t > 2.6 ? Math.max(0.01, (3.2 - t) / 0.6) : 1), sq = t >= 0 ? 1 - 0.3 * Math.exp(-t * 8) * Math.cos(t * 20) : 1;
      const look = Math.atan2(camX - x0, camZ - z0), bx = Math.sin(look), bz = Math.cos(look);
      BODY.copy(mat(x0, it.y, z0, 0, it.theta, jig, s, s * sq));
      put(chest, BODY);
      part(chestLid, BODY, G.LID_AT[0], G.LID_AT[1], G.LID_AT[2], -open * 1.9, 0, 0, 1);
      put(glow, mat(x0 - bx * 0.5, it.y + 0.5, z0 - bz * 0.5, 0, look, 0, 2.4), tint);
      if (t >= 0) { const k = Math.min(1, t * 6) * Math.min(1, (3.2 - t) / 0.8); put(beam, mat(x0, it.y + 0.55 + 1.5 * k, z0, 0, look, 0, 1.8, 3 * k + 0.01), tint); }
      else if (near) {                           // chevrons: slam here!
        const d = (time * 1.6) % 1;
        BODY.copy(mat(x0, it.y + 1.75 - d * 0.35, z0, 0, look, 0, 1));
        bone(BODY, -0.2, 0.2, 0, 0, 0, 0, 0.05, ARROW); bone(BODY, 0.2, 0.2, 0, 0, 0, 0, 0.05, ARROW);
        bone(BODY, -0.2, 0.42, 0, 0, 0.22, 0, 0.05, ARROW); bone(BODY, 0.2, 0.42, 0, 0, 0.22, 0, 0.05, ARROW);
      }
      return;
    }
    if (it.taken) return;
    const pull = Math.min(1, (it.pull || 0) * 4), flying = it.vx !== undefined;
    const y = it.y + (flying ? 0 : Math.sin(time * 2.6 + ph) * 0.09 * (1 - pull)), out = ORBIT_R + pull * 0.35 + (flying && !it.homing ? 0.4 : 0);
    const x = sx * out, z = sz * out, look = Math.atan2(camX - x, camZ - z), bx = Math.sin(look), bz = Math.cos(look);
    if (it.type === 'tohum') {
      const g = (time * 0.55 + ph * 0.37) % 1, s = 1.3 - pull * 0.25;
      put(glow, mat(x - bx * 0.25, y, z - bz * 0.25, 0, look, 0, 1.35 + pull * 0.4 + Math.sin(time * 4 + ph) * 0.1), tint);
      put(seed, mat(x, y, z, pull * 0.6, time * (2.4 + pull * 6) + ph, 0.22, s));
      if (g < 0.16) { const k = Math.sin((g / 0.16) * Math.PI); put(star, mat(x + bx * 0.4 - bz * 0.12, y + 0.18, z + bz * 0.4 + bx * 0.12, 0, look, g * 6, 0.6 * k), TINT.altin); }
      return;
    }
    const sway = Math.sin(time * 1.9 + ph), s = 1.3 + Math.sin(time * 3.2 + ph) * 0.04;
    if (it.type === 'altin') {
      put(rays, mat(x - bx * 0.5, y, z - bz * 0.5, 0, look, time * 0.5, 3.1 + sway * 0.2), tint);
      put(rays, mat(x - bx * 0.55, y, z - bz * 0.55, 0, look, -time * 0.35 + 1, 2.4 - sway * 0.2), tint);
      put(item.altin, mat(x, y, z, 0, look + sway * 0.6, sway * 0.1, 1.45));
      const g = (time * 0.9 + ph) % 1; put(star, mat(x + bx * 0.6 - bz * 0.2, y + 0.22, z + bz * 0.6 + bx * 0.2, 0, look, g * 3, Math.sin(g * Math.PI) * 0.95), tint);
      return;
    }
    put(glow, mat(x - bx * 0.45, y, z - bz * 0.45, 0, look, 0, 2.4 * s), tint);
    put(halo, mat(x - bx * 0.3, y, z - bz * 0.3, 0, look, time * 0.7 + ph, s), tint);
    const mesh = item[it.type]; if (!mesh) return;
    if (it.type === 'zaman') { const f = (time * 0.4 + ph) % 1; put(mesh, mat(x, y, z, 0, look + sway * 0.4, 0.15 + (f > 0.8 ? THREE.MathUtils.smoothstep(f, 0.8, 1) * Math.PI : 0), s)); }
    else if (it.type === 'kalp') { const b = (time * 1.25 + ph) % 1, k = s * 1.08 * (1 + 0.16 * Math.exp(-b * 9) + 0.1 * Math.exp(-Math.abs(b - 0.22) * 14)); put(mesh, mat(x, y, z, 0, look + sway * 0.45, 0, k)); }
    else put(mesh, mat(x, y + (it.type === 'ucus' || it.type === 'miknatis' ? 0.12 : 0), z, 0, it.type === 'ucus' ? look + time * 0.6 : look + sway * 0.4, sway * 0.1, s * (it.type === 'kalkan' ? 0.92 : 0.95)));
    if (it.type === 'kalkan') put(bubble, mat(x + bx * 0.35, y, z + bz * 0.35, 0, look, 0, 1.24 * s * (1 + sway * 0.03), 1.24 * s * (1 - sway * 0.03)));
  }

  function update(level, player, time, dt) {
    stepRules(rules, level, player, time, dt, bus, anim);
    for (const m of pools) m.count = 0;
    if (!camSeen) { camX = Math.sin(player.theta) * 17.5; camZ = Math.cos(player.theta) * 17.5; }
    const camA = Math.atan2(camX, camZ);
    spirit.userData.uT.value = time;

    for (let i = 0; i < level.items.length; i++) {
      const it = level.items[i];
      if ((it.taken && it.type !== 'sandik') || Math.abs(it.y - player.y) > VIEW || Math.abs(wrapAngle(it.theta - camA)) > SIDE) continue;
      drawItem(it, time, player);
    }

    for (let i = 0; i < level.enemies.length; i++) {
      const e = level.enemies[i];
      if (e.dead || Math.abs(e.y - player.y) > VIEW) continue;
      e.mood = (e.mood || 0) + ((e.alert ? 1 : 0) - (e.mood || 0)) * Math.min(1, dt * 5);
      if (Math.abs(wrapAngle(e.theta - camA)) > SIDE) continue;
      const dir = e.dir || 0, dx = wrapAngle(player.theta - e.theta) * ORBIT_R;
      let turn = 0, roll = 0, y = e.y;
      if (e.type === 'ari') turn = dir * 0.95;
      else if (e.type === 'baykus') { turn = dir * 0.42; roll = -dir * 0.14; }
      else if (e.type === 'salyangoz') turn = dir * 1.0;
      else if (e.type === 'penguen') { e.face = (e.face ?? dir) + (dir - (e.face ?? dir)) * Math.min(1, dt * 9); turn = e.face * (1.35 - (e.pose ?? 1) * 0.75); }
      else if (e.type === 'tukuren') { e.face = (e.face || 0) + (clamp(dx / 3, -1, 1) - (e.face || 0)) * Math.min(1, dt * 4); turn = e.face * 0.95; }
      else if (e.type === 'hayalet') turn = dir * 0.2;
      else if (e.type === 'orumcek') { turn = clamp(dx * 0.12, -0.35, 0.35); e.top = (e.baseY ?? e.y) + Math.abs(e.range) + 4.5; }
      else if (e.type === 'diken') y += 0.33 * SIZE.diken;
      e.lookX = clamp(dx * 0.16, -0.45, 0.45) - turn * 0.25; e.lookY = clamp((player.y + 0.45 - e.y) * 0.12, -0.4, 0.4);
      drawEnemy(e, Math.sin(e.theta) * ORBIT_R, y, Math.cos(e.theta) * ORBIT_R, e.theta + turn, 0, roll, SIZE[e.type] || 1.2, time, false);
    }

    for (const b of rules.shots) {
      if (!b.on) continue;
      const r = ORBIT_R + 0.25, stretch = 1 + Math.min(0.25, Math.abs(b.vy) * 0.02);
      put(blob, mat(Math.sin(b.theta) * r, b.y, Math.cos(b.theta) * r, 0, b.theta, time * 3, 1.35 / stretch, 1.35 * stretch, 1.35));
      put(glow, mat(Math.sin(b.theta) * (r - 0.3), b.y, Math.cos(b.theta) * (r - 0.3), 0, b.theta, 0, 1.6), TINT.zaman);
      for (let k = 1; k < 4; k++) {     // droplets on the path behind it
        const t = k * 0.075; if (b.t < t) break;
        const th = b.theta - (b.vx * t) / ORBIT_R, yy = b.y - b.vy * t - 5.5 * t * t;
        put(blob, mat(Math.sin(th) * r, yy, Math.cos(th) * r, time * 5, k, 0, 0.75 - k * 0.17));
      }
    }
    for (const q of pops) {
      if (q.t > 0.45) continue;
      q.t += dt; const u = q.t / 0.45;
      for (let k = 0; k < 8; k++) { const a = (k / 8) * TAU + 0.3, d = 0.15 + u * 0.95, th = q.theta + (Math.cos(a) * d) / ORBIT_R; put(blob, mat(Math.sin(th) * 4.9, q.y + Math.sin(a) * d - u * u * 0.6, Math.cos(th) * 4.9, a, 0, 0, (1 - u) * 0.65 + 0.01)); }
    }

    for (const g of ghosts) {
      if (g.t > 1.3) continue;
      g.t += dt;
      const hold = g.flat ? Math.min(1, g.t / 0.12) : 1;
      if (hold >= 1) { g.vy -= 24 * dt; g.y += g.vy * dt; g.r += 3 * dt; g.theta += g.vx * dt; }
      const s = SIZE[g.type] * (g.t > 1 ? Math.max(0.01, (1.3 - g.t) / 0.3) : 1), t = Math.max(0, g.t - (g.flat ? 0.12 : 0));
      const squash = g.flat ? 1 - 0.55 * Math.exp(-t * 9) : 1, lift = g.type === 'diken' ? 0.33 : 0;
      drawEnemy(g, Math.sin(g.theta) * g.r, g.y + lift, Math.cos(g.theta) * g.r, g.theta, 0, g.spin * t, s * squash, time, true);
      if (g.t < 0.35) for (let k = 0; k < 4; k++) { const a = k * 1.57 + g.t * 9, d = 0.5 + g.t * 1.6, th = g.theta + Math.cos(a) * d / ORBIT_R; put(star, mat(Math.sin(th) * 5.3, g.y + 0.5 + Math.sin(a) * d, Math.cos(th) * 5.3, 0, th, a, 0.55 * (1 - g.t / 0.35) + 0.01), TINT.altin); }
    }

    for (const m of pools) {
      m.visible = m.count > 0 || m === glow;   // glow stays on: it reads the camera
      if (!m.count) continue;
      m.instanceMatrix.needsUpdate = true; m.instanceColor.needsUpdate = true;
    }
    if (wraith.count) fade.needsUpdate = true;
  }

  function reset() {
    resetRules(rules);
    for (const g of ghosts) g.t = 9;
    for (const q of pops) q.t = 9;
    for (const m of pools) m.count = 0;
    camSeen = false;
  }
  return { update, reset };
}
