// Karakterler: ortak iskelet, birleştirilmiş deri, ekipman, animasyon
import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import * as SK from 'three/addons/utils/SkeletonUtils.js';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { actorMat, ghostMat, Trail, G, C, gfx } from './gfx.js';
import { audio } from './audio.js';
const A = 'assets/'; export const lib = { chars: {}, clips: {}, hclips: {}, mon: {}, props: {}, tex: {}, weapons: {} };
const strip = n => n.replace(/\./g, '');

export async function loadAll(onp) {
  const L = new GLTFLoader(), T = new THREE.TextureLoader(); const chars = ['Skeleton_Warrior', 'Skeleton_Mage', 'Skeleton_Minion', 'Skeleton_Rogue', 'H_Warrior', 'H_Ranger', 'H_Wizard', 'H_Rogue', 'H_Monk', 'H_Cleric', 'M_Bat', 'M_Slime'], packs = ['dungeon', 'grave', 'village', 'weapons']; let n = 0; const N = chars.length + packs.length + 4, tick = x => (onp?.(++n / N), x);
  const tx = async (f, srgb) => { const t = await T.loadAsync(A + 'tex/' + f); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.anisotropy = gfx.q === 2 ? 4 : 1; if (srgb) t.colorSpace = THREE.SRGBColorSpace; return tick(t) };
  await Promise.all([
    (async () => G.det.value = await tx('detay.png'))(), (async () => G.zem.value = await tx('zemin.png'))(),
    (async () => { const g = await L.loadAsync(A + 'models/anims.glb'); for (const c of g.animations) lib.clips[c.name] = c; tick() })(),
    ...chars.map(async c => { const g = await L.loadAsync(A + 'models/' + c + '.glb'); lib.chars[c] = prep(g.scene); if (c[1] === '_' && g.animations.length) { const o = lib.mon[c] = {}; for (const a of g.animations) o[a.name] = a } tick() }),
    (async () => { const g = await L.loadAsync(A + 'models/H_anims.glb'); for (const c of g.animations) lib.hclips[c.name] = c; tick() })(),
    ...packs.map(async p => {
      const g = await L.loadAsync(A + 'models/' + p + '.glb'); g.scene.updateMatrixWorld(true);
      for (const o of g.scene.children) { // düz geometri olarak sakla
        const gs = []; let mat; o.traverse(m => { if (m.isMesh) { const k = m.geometry.clone(); for (const a of Object.keys(k.attributes)) if (!['position', 'normal', 'uv'].includes(a)) k.deleteAttribute(a); k.applyMatrix4(m.matrixWorld); gs.push(k); mat = m.material } });
        const geo = gs.length > 1 ? mergeGeometries(gs) : gs[0]; geo.computeBoundingBox(); (p === 'weapons' ? lib.weapons : lib.props)[o.name] = { geo, atlas: p, mat };
      } tick();
    })]);
}
function prep(scene) { // aynı iskelete bağlı parçaları malzemeye göre birleştir
  scene.updateMatrixWorld(true); const by = new Map(); const sk = []; scene.traverse(o => { if (o.isSkinnedMesh) sk.push(o) });
  const ref = sk[0].skeleton;
  for (const m of sk) { const g = m.geometry; if (m.skeleton !== ref) { const map = m.skeleton.bones.map(b => ref.bones.indexOf(b)), si = g.attributes.skinIndex; for (let i = 0; i < si.count * 4; i++) si.array[i] = Math.max(0, map[si.array[i]]) } for (const a of Object.keys(g.attributes)) if (!['position', 'normal', 'uv', 'skinIndex', 'skinWeight', 'color'].includes(a)) g.deleteAttribute(a); const k = m.material.name; if (!by.has(k)) by.set(k, { mat: m.material, gs: [], p: m.parent }); by.get(k).gs.push(g) }
  for (const m of sk) m.removeFromParent();
  for (const { mat, gs, p } of by.values()) { const s = new THREE.SkinnedMesh(gs.length > 1 ? mergeGeometries(gs) : gs[0], mat); s.name = 'BODY'; p.add(s); s.bind(ref, new THREE.Matrix4()); s.normalizeSkinWeights() }
  return scene;
}
// Quaternius iskeleti için doğal klip karşılıkları
const HA = { Idle: 'Q_Idle', Idle_B: 'Q_Idle', Idle_Combat: 'Q_Idle_Attacking', Running_A: 'Q_Run', Running_B: 'Q_Run_Weapon', Walking_A: 'Q_Walk', Hit_A: 'Q_RecieveHit' };
const monClip = (M, n) => { const k = Object.keys(M), f = q => M[k.find(x => q.test(x))]; return /Death/.test(n) ? f(/Death/) : /Attack|Punch|Kick|Shoot/.test(n) ? f(/Attack/) : /Hit/.test(n) ? f(/Hit|Idle|Flying/) : /Run|Walk/.test(n) ? f(/Walk|Flying/) : f(/Idle|Flying/) };
// yüz: gözler, kaşlar ve elf kulakları (kafa kemiğine bağlı)
const gEye = new THREE.SphereGeometry(1, 12, 10), gBrow = new THREE.BoxGeometry(1, 1, 1, 2, 1, 1), gEar = (() => { const g = new THREE.ConeGeometry(.5, 1, 7, 3); g.scale(1, 1, .35); g.translate(0, .5, 0); const p = g.attributes.position; for (let i = 0; i < p.count; i++) { const y = p.getY(i); p.setX(i, p.getX(i) + y * y * .22) } g.computeVertexNormals(); return g })();
const flat = c => new THREE.MeshStandardMaterial({ color: c, roughness: .55 }); const fm = {}; const fmat = c => fm[c] ||= flat(c);
const HW = new THREE.Matrix4(); function deco(a, d) {
  const F = d.face; if (!F) return; const H = a.bones.Head, root = a.model; root.updateMatrixWorld(true); const g = new THREE.Group(); HW.copy(H.matrixWorld).invert().multiply(root.matrixWorld); HW.decompose(g.position, g.quaternion, g.scale); H.add(g); // g: modelin dinlenme uzayı
  const put = (geo, c, x, y, z, sx, sy, sz, rx = 0, ry = 0, rz = 0) => { const m = new THREE.Mesh(geo, typeof c === 'string' ? fmat(c) : c); m.position.set(x, y, z); m.scale.set(sx, sy, sz); m.rotation.set(rx, ry, rz); g.add(m); m.castShadow = true; return m };
  const [ex, ey, ez, cx = 0] = F.eye; for (const s of [1, -1]) { const x = cx + ex * s; put(gEye, '#e9e2d6', x, ey, ez, .052, .036, .022, 0, .3 * s, .1 * s); put(gEye, F.iris, x, ey, ez + .014, .026, .034, .014, 0, .2 * s); put(gEye, '#0c0808', x, ey, ez + .023, .013, .018, .009); put(gBrow, '#1c1210', x, ey + .034, ez + .012, .115, .016, .022, 0, .3 * s, .12 * s); put(gBrow, F.brow, x, ey + .09, ez + .012, .14, .028, .03, 0, .3 * s, .2 * s); if (F.ear) { put(gEar, F.skin, F.ear[0] * s, F.ear[1], F.ear[2], .2 * s, .36, .26, -.35, s * .2, -.95 * s); put(gEar, '#b87460', F.ear[0] * s + .02 * s, F.ear[1] + .005, F.ear[2] + .03, .11 * s, .26, .18, -.35, s * .2, -.95 * s) } } if (F.mouth) put(gEye, '#8a4a3c', cx, F.mouth[0], F.mouth[1], .05, .01, .012);
}
const V = THREE.Vector3; const _a = new V(), _b = new V();
export const setHero = k => { CAST.aras = SINIF[k] };
export const SINIF = {
  savasci: { m: 'H_Warrior', rim: '#c8b8a8', rimK: .34, tint: '#fff6ec', face: { eye: [.125, 2.45, .232], iris: '#4a86c8', brow: '#3a281c', mouth: [2.245, .262] } },
  buyucu: { m: 'H_Wizard', rim: '#8fb8ff', rimK: .3 },
  elf: { m: 'H_Ranger', rim: '#a8d8b0', rimK: .3, face: { eye: [.125, 2.44, .235], iris: '#35c872', brow: '#6a2a1a', skin: '#e8b48a', ear: [.4, 2.4, .02], mouth: [2.235, .265] } },
  golge: { m: 'H_Rogue', rim: '#e08088', rimK: .28 }, dervis: { m: 'H_Monk', rim: '#e8d0a0', rimK: .3 }, saman: { m: 'H_Cleric', rim: '#a0e0c0', rimK: .3 },
};
export const CAST = {
  ...SINIF,
  yarasa: { m: 'M_Bat', rim: '#a070ff', tint: '#b8a0d8' }, balcik: { m: 'M_Slime', rim: '#8dffb0', tint: '#8ab89a' },
  sera: { m: 'H_Ranger', rim: '#9fd0ff', rimK: .4, tint: '#b8ccf0', sat: .55, r: 'crossbow', s: .96, face: { eye: [.125, 2.44, .235], iris: '#5a9ae0', brow: '#4a2a1a', mouth: [2.235, .265] } },
  boran: { m: 'H_Monk', rim: '#ffc890', rimK: .4, r: 'axe2', s: 1.14, tint: '#f0d0b0' },
  orhun: { m: 'H_Wizard', rim: '#c0a8ff', rimK: .35, tint: '#c8b0d8', sat: .45 },
  vesna: { m: 'H_Cleric', rim: '#8dff9a', rimK: .9, r: 'sk_staff', tint: '#8fd0a0', sat: .5, dis: '#59ff8a' },
  haldun: { m: 'H_Warrior', rim: '#ff7040', rimK: .9, r: 'sword2', tint: '#7a7074', sat: .35, s: 1.14, dis: '#ff5a1a', face: { eye: [.125, 2.45, .232], iris: '#ff6a20', brow: '#1a1010', mouth: [2.245, .262] } },
  demir: { m: 'H_Warrior', rim: '#ffd27a', rimK: .7, r: 'sword2c', tint: '#ffe2a0', s: 1.12, face: { eye: [.125, 2.45, .232], iris: '#c89030', brow: '#3a281c', mouth: [2.245, .262] } },
  yigit: { m: 'H_Rogue', rim: '#ffd0a0', rimK: .3, tint: '#c8b890', sat: .25, r: null, s: .74 },
  nene: { m: 'H_Cleric', rim: '#ffd0a0', rimK: .3, tint: '#f0d8c0', s: .84 },
  toprak: { m: 'H_Warrior', rim: '#ffd27a', rimK: .4, tint: '#d8b080', r: 'axe1', l: 'shield_round', face: { eye: [.125, 2.45, .232], iris: '#6a8a4a', brow: '#5a3a1c', mouth: [2.245, .262] } },
  guard: { m: 'H_Warrior', rim: '#ffd27a', tint: '#d8c088', r: 'sword1', l: 'shield_square', sat: .7, face: { eye: [.125, 2.45, .232], iris: '#604020', brow: '#3a281c', mouth: [2.245, .262] } },
  haydut: { m: 'H_Rogue', rim: '#ffd27a', tint: '#b0a080', sat: .3, l: 'dagger' }, okcu: { m: 'H_Ranger', rim: '#ffd27a', tint: '#d0b070', sat: .3, r: 'crossbow', face: { eye: [.125, 2.44, .235], iris: '#604020', brow: '#3a281c', mouth: [2.235, .265] } },
  koylu1: { m: 'H_Rogue', rim: '#ffc890', rimK: .3, tint: '#d0c0a0', sat: .2, r: null }, koylu2: { m: 'H_Monk', rim: '#ffc890', rimK: .3, tint: '#e8c8a8' }, koylu3: { m: 'H_Ranger', rim: '#ffc890', rimK: .3, tint: '#e0c8a0', sat: .35, r: null, s: .95, face: { eye: [.125, 2.44, .235], iris: '#6a5030', brow: '#4a2a1a', mouth: [2.235, .265] } }, cocuk: { m: 'H_Ranger', rim: '#ffc890', rimK: .3, tint: '#f0d8b0', sat: .5, r: null, s: .62, face: { eye: [.125, 2.44, .235], iris: '#6a5030', brow: '#4a2a1a', mouth: [2.235, .265] } }, cocuk2: { m: 'H_Ranger', rim: '#a0ffc0', tint: '#c0e8d0', sat: .4, r: null, s: .6, face: { eye: [.125, 2.44, .235], iris: '#50c080', brow: '#4a2a1a', mouth: [2.235, .265] } },
  bomba: { m: 'Skeleton_Minion', rim: '#ff5a18', tint: '#6a3a2c', heat: 1.6 }, cagiran: { m: 'Skeleton_Mage', rim: '#59ff8a', r: 'sk_staff', tint: '#90c8a0', s: 1.15 },
  minion: { m: 'Skeleton_Minion', rim: '#7aa0c0', r: 'sk_blade' }, minionU: { m: 'Skeleton_Minion', rim: '#7aa0c0' },
  warrior: { m: 'Skeleton_Warrior', rim: '#7aa0c0', r: 'sk_axe', l: 'sk_shieldL', s: 1.08 },
  rogue: { m: 'Skeleton_Rogue', rim: '#7aa0c0', r: 'sk_blade', l: 'dagger' }, archer: { m: 'Skeleton_Rogue', rim: '#9a90e0', r: 'sk_crossbow' },
  smage: { m: 'Skeleton_Mage', rim: '#b080ff', r: 'sk_staff' },
  brute: { m: 'Skeleton_Warrior', rim: '#ff8050', r: 'axe2', s: 1.55, tint: '#c8a890' },
  kemik: { m: 'Skeleton_Warrior', rim: '#ff6a30', r: 'axe2', s: 2.25, tint: '#b59a86' },
  ashguard: { m: 'H_Warrior', rim: '#ff6030', rimK: .7, r: 'sword1', l: 'shield_spikes', tint: '#6d6467', sat: .25, dis: '#ff5a1a', face: { eye: [.125, 2.45, .232], iris: '#ff7a30', brow: '#1a1010' } },
  ember: { m: 'Skeleton_Warrior', rim: '#ff5a18', r: 'sk_axe', tint: '#4a3a36', heat: 1, s: 1.15 }, emberm: { m: 'Skeleton_Mage', rim: '#ff5a18', r: 'sk_staff', tint: '#4a3a36', heat: 1 },
};
export class Actor {
  constructor(id, o = {}) {
    const d = { ...CAST[id], ...o }; this.isActor = true; this.id = id; this.def = d; this.scale = d.s ?? 1; this.root = new THREE.Group(); this.pos = this.root.position; this.yaw = 0; this.r = .5 * this.scale; this.mats = []; this.ghost = !!d.ghost;
    const m = this.model = SK.clone(lib.chars[d.m]); this.hero = d.m.startsWith('H_'); this.mon = lib.mon[d.m]; m.scale.setScalar(this.scale * (this.hero ? .86 : d.m === 'M_Bat' ? .42 : d.m === 'M_Slime' ? .62 : 1)); this.root.add(m); const gone = []; this.bones = {};
    m.traverse(x => { if (x.isBone || x.type === 'Object3D' || x.isGroup) this.bones[x.name] = x; if (!x.isMesh) return; if (!x.isSkinnedMesh && !/Helmet|Hat|Cape|Cloak|Jaw|Eyes|SILAH/.test(x.name)) return gone.push(x); if (d.hide?.includes(x.name)) return gone.push(x); if (x.name === 'SILAH') { if (d.r !== undefined) return gone.push(x); this.wr = x; const b = x.geometry.boundingBox || (x.geometry.computeBoundingBox(), x.geometry.boundingBox); this.tipV = new V(b.min.x + b.max.x < 0 ? b.min.x : b.max.x, (b.min.y + b.max.y) / 2, (b.min.z + b.max.z) / 2) } if (/Cape|Cloak/.test(x.name)) this.cape = x; this.setMat(x) }); gone.forEach(x => x.removeFromParent()); if (this.cape) this.capeQ = this.cape.quaternion.clone();
    this.bones.head ||= this.bones.Head; if (this.hero) { deco(this, d); this.bones.Head.scale.setScalar(.84) } else if (/^Skel/.test(d.m)) this.bones.head?.scale.setScalar(.82); if (d.heat) this.heat(d.heat);
    this.mx = new THREE.AnimationMixer(m); this.acts = {}; this.cur = null; this.lock = 0; this.spd = 1;
    if (d.r) this.equip('r', d.r); if (d.l) this.equip('l', d.l); this.base('Idle'); this.mx.update(Math.random() * 2);
  }
  setMat(x) {
    const src = x.material, k = src.uuid; this._mc ||= {}; if (!this._mc[k]) { this._mc[k] = this.ghost ? ghostMat(src, this.def.gc || '#7fd8ff', this.def.gk ?? 1) : actorMat(src, { ...this.def, metal: /^Knight/.test(this.def.m) ? .28 : .08, rough: /^Knight/.test(this.def.m) ? .5 : .7 }); this.mats.push(this._mc[k]) }
    if (x.geometry.attributes.color && !this.ghost) this._mc[k].vertexColors = true; x.material = this._mc[k]; x.castShadow = !this.ghost; x.receiveShadow = !this.ghost; x.frustumCulled = false;
  }
  each(f) { if (!this.ghost) for (const m of this.mats) f(m.userData.u, m) }
  heat(v) { this.each(u => u.uHeat.value = v) } flash(v, c) { this.each(u => { u.uFlash.value = v; if (c) u.uFlashC.value.set(c) }); this.fl = v } dissolve(v) { this.each(u => u.uDis.value = v) } tint(h) { this.each(u => u.uTint.value.set(h)) } rim(h, k) { this.each(u => { u.uRim.value.set(h); if (k != null) u.uRimK.value = k }) }
  equip(side, w) { const b = this.bones['handslot' + side]; this['w' + side]?.removeFromParent(); this['w' + side] = null; if (!w) return; const p = lib.weapons[w], m = new THREE.Mesh(p.geo, p.mat); this.setMat(m); b.add(m); this['w' + side] = m; if (this.hero) m.scale.setScalar(1.12); if (side === 'r') { this.weapon = w; this.tip = p.geo.boundingBox.max.y; this.tipV = null } }
  trailOn(c) { if (!this.trail) { this.trail = new Trail(c); this.root.parent?.add(this.trail.mesh) } if (c) this.trail.mesh.material.uniforms.c.value.copy(C(c)) }
  act(n) { if (this.acts[n]) return this.acts[n]; let c = this.mon ? monClip(this.mon, n) : this.hero ? lib.hclips[this.def.an?.[n] || HA[n] || n] || lib.hclips[n] : lib.clips[n]; if (!c) { console.warn('klip yok', n); return this.acts.Idle } return this.acts[n] = this.mx.clipAction(c) }
  base(n, fade = .18, speed = 1) { this.bn = n; this.bs = speed; if (this.lock > 0) return; const a = this.act(n); a.timeScale = speed; if (this.cur === a) return; a.reset().setLoop(THREE.LoopRepeat).setEffectiveWeight(1).play(); if (this.cur) a.crossFadeFrom(this.cur, fade, false); this.cur = a }
  play(n, o = {}) { const a = this.act(n), sp = o.speed ?? 1, len = (a.getClip().duration - (o.from || 0)) / sp; a.reset(); a.time = o.from || 0; a.timeScale = sp; a.setLoop(o.loop ? THREE.LoopRepeat : THREE.LoopOnce); a.clampWhenFinished = true; a.setEffectiveWeight(1).play(); if (this.cur && this.cur !== a) a.crossFadeFrom(this.cur, o.fade ?? .1, false); this.cur = a; this.lock = o.hold ? 1e9 : o.loop ? 1e9 : len * (o.cut ?? .92); return len }
  free(fade = .2) { this.lock = 0; const n = this.bn; this.bn = ''; this.base(n || 'Idle', fade, this.bs) }
  pose(n) { const a = this.act(n); this.mx.stopAllAction(); a.reset().play(); a.time = a.getClip().duration; a.paused = true; this.cur = a; this.lock = 1e9; this.mx.update(0) }
  face(x, z, k = 1) { const t = Math.atan2(x - this.pos.x, z - this.pos.z); let d = t - this.yaw; d = Math.atan2(Math.sin(d), Math.cos(d)); this.yaw += d * Math.min(1, k); return Math.abs(d) }
  fwd(o = new V()) { return o.set(Math.sin(this.yaw), 0, Math.cos(this.yaw)) }
  head(o = new V()) { const b = this.bones.head; return b ? b.getWorldPosition(o) : o.copy(this.pos).setY(this.pos.y + 2) }
  chest(o = new V()) { return o.copy(this.pos).setY(this.pos.y + 1.25 * this.scale) }
  tick(dt) {
    this.mx.update(dt * this.spd); this.root.rotation.y = this.yaw; if (this.lock > 0 && this.lock < 1e8) { this.lock -= dt * this.spd; if (this.lock <= 0) this.free(.18) }
    if (this.fl > 0) { this.fl = Math.max(0, this.fl - dt * 7); this.each(u => u.uFlash.value = this.fl) }
    if (this.cape) { const s = this.cs = (this.cs || 0) + ((this.mvs || 0) - (this.cs || 0)) * Math.min(1, dt * 5), t = G.time.value; this.cape.quaternion.copy(this.capeQ).multiply(_q.setFromAxisAngle(_x, -(s * .085 + .05 + Math.sin(t * 2.3 + this.yaw) * .035 + Math.sin(t * 9) * .012 * s))) }
    if (this.trail) { if (this.trail.on && this.wr && dt > 0) { this.wr.updateWorldMatrix(true, false); (this.tipV ? _a.copy(this.tipV).multiplyScalar(.25) : _a.set(0, this.tip * .22, 0)).applyMatrix4(this.wr.matrixWorld); (this.tipV ? _b.copy(this.tipV) : _b.set(0, this.tip * 1.02, 0)).applyMatrix4(this.wr.matrixWorld); this.trail.push(_a, _b) } this.trail.step(dt) }
    if (this.say) { this.say -= dt; const h = this.bones.head; if (h) h.rotation.x += Math.sin(G.time.value * 13) * .05; if (this.say <= 0) this.say = 0 }
  }
  add(scene) { scene.add(this.root); if (this.trail) scene.add(this.trail.mesh); return this }
  remove() { this.root.traverse(x => x.isSkinnedMesh && x.skeleton.dispose()); this.root.removeFromParent(); this.trail?.mesh.removeFromParent(); this.dead2 = true }
}
const _q = new THREE.Quaternion(), _x = new V(1, 0, 0);

setHero('savasci');
