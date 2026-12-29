import * as THREE from 'three';
import { createKit, gearMaterial } from './explorer-kit.js';
import { clamp, damp, lerp } from '../core/util.js';

// Basınçlı kabinli altı tekerlekli gezici. İleri −Z, tekerlekler y=R'de yere değer. Kutup: gövde yerel y=0 zemin (duruş yüksekliğinde).
const R = .52, WX = 1.16, WZ = [-1.78, 0, 1.78], HUB = .5;
const WH = [.52, .515, .5], GR = [.16, .165, .175], DK = [.028, .03, .034], ORG = [.52, .12, .015], MET = [.48, .48, .5], GLASS = [.02, .03, .042], GOLD = [.75, .46, .15];
const HULL = [.38, .05, 0, -.62], RUB = [.85, 0, 0, 0], ALU = [.32, 1, 0, 0], GL = [.05, .55, 0, 0], PL = [.55, .3, 0, 0];

function bodyGeometry(pal) {
  const k = createKit(false);
  // Kabin: Z boyunca süper elips kesitler (z, cy, rx, ry)
  const S = [[2.12, 1.66, .02, .02], [2.115, 1.66, .5, .4], [2.09, 1.66, .74, .58], [2.0, 1.665, .9, .7], [1.8, 1.68, .985, .775], [1.2, 1.7, 1.01, .8], [0, 1.7, 1.02, .81], [-.9, 1.69, 1.01, .8], [-1.4, 1.63, .97, .735], [-1.8, 1.54, .89, .63], [-2.1, 1.45, .77, .51], [-2.28, 1.39, .6, .38], [-2.36, 1.36, .36, .22], [-2.385, 1.35, .02, .02]];
  const cr = (a, b, c, d, t) => .5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t), E = 3.1;
  const hull = (z, th, off, o) => { let i = 0; while (i < S.length - 2 && S[i + 1][0] > z) i++; const a = S[Math.max(0, i - 1)], b = S[i], c = S[i + 1], d = S[Math.min(S.length - 1, i + 2)], t = clamp((b[0] - z) / (b[0] - c[0])), f = (q) => cr(a[q], b[q], c[q], d[q], t), x = Math.sin(th), y = Math.cos(th), n = Math.pow(Math.pow(Math.abs(x), E) + Math.pow(Math.abs(y), E), -1 / E); return o.set(x * n * Math.max(.02, f(2) + off), f(1) + y * n * Math.max(.02, f(3) + off), z - (z < -1.6 ? off * .7 : 0)); };
  const zs = [...S.map((r) => r[0]).slice(0, 5), 1.4, 1, .5, 0, -.5, -.9, -1.15, -1.4, -1.6, -1.8, -1.95, -2.1, -2.2, -2.28, -2.33, -2.365, -2.385];
  k.grid((u, v, o) => { const q = v * (zs.length - 1), i = Math.min(zs.length - 2, q | 0); return hull(lerp(zs[i], zs[i + 1], q - i), u * Math.PI * 2, 0, o); }, 40, zs.length - 1, { c: WH, m: HULL, ref: [0, 1.6, 0] });
  const LOW = [.085, .09, .1];
  // Gövdeye oturan yama (cam, çerçeve, şerit)
  const patch = (z0, z1, a0, a1, off, c, m, nu = 10, nv = 8, rnd = 5) => k.grid((u, v, o) => { const a = u * 2 - 1, b = v * 2 - 1, q = Math.max(Math.abs(a), Math.abs(b)) / Math.pow(Math.pow(Math.abs(a), rnd) + Math.pow(Math.abs(b), rnd) + 1e-9, 1 / rnd); return hull(lerp(z0, z1, .5 + b * q * .5), lerp(a0, a1, .5 + a * q * .5), off, o); }, nu, nv, { c, m, ref: [0, 1.55, -.3] });
  const win = (z0, z1, a0, a1, g = .035, nu, nv) => { patch(z0 + g, z1 - g, a0 - g * .8, a1 + g * .8, .012, DK, RUB, nu, nv); patch(z0, z1, a0, a1, .024, GLASS, GL, nu, nv); };
  patch(2.02, -2.16, 2.02, 4.26, .008, LOW, [.6, .2, 0, -.5], 20, 14, 14);
  for (const s of [-1, 1]) {
    win(-1.36, -2.13, s > 0 ? .05 : -.74, s > 0 ? .74 : -.05, .03, 10, 12);       // ön cam (iki kanat)
    win(-1.32, -1.95, s > 0 ? .98 : -1.62, s > 0 ? 1.62 : -.98, .03, 8, 8);         // yan ön
    win(.0, -.75, s > 0 ? 1.0 : -1.42, s > 0 ? 1.42 : -1.0, .03);                    // yan pencere
    patch(1.55, .28, s > 0 ? .92 : -2.15, s > 0 ? 2.15 : -.92, .014, GR, PL, 12, 8, 9); patch(1.5, .33, s > 0 ? .95 : -2.12, s > 0 ? 2.12 : -.95, .026, WH, HULL, 12, 8, 9); // kapı
    win(1.15, .68, s > 0 ? 1.1 : -1.4, s > 0 ? 1.4 : -1.1, .02, 8, 6);
    patch(.24, -2.02, s > 0 ? 1.735 : -1.79, s > 0 ? 1.79 : -1.735, .016, ORG, [.4, 0, 0, 0], 2, 14, 40); patch(1.98, 1.58, s > 0 ? 1.735 : -1.79, s > 0 ? 1.79 : -1.735, .016, ORG, [.4, 0, 0, 0], 2, 4, 40);
    k.rbox(.03, .03, .22, .01, { at: [s * 1.075, 1.6, .55], c: MET, m: ALU });
    k.flag(.36, new THREE.Matrix4().makeRotationY(s * Math.PI / 2).setPosition(s * 1.052, 1.45, -.78));
    k.label(.17, new THREE.Matrix4().makeRotationY(s * Math.PI / 2).setPosition(s * 1.053, 1.45, -.12), [.06, .065, .08]);
    // Çamurluklar
    for (const z0 of WZ) {
      const pl = (r, x0, x1, c, ref) => k.grid((u, v, o) => { const a = lerp(.28, Math.PI - .28, u); return o.set(s * lerp(x0, x1, v), HUB + .1 + Math.sin(a) * r, z0 - Math.cos(a) * r); }, 14, 1, { c, m: [.5, .1, 0, 0], ref });
      pl(.71, .93, 1.43, [.2, .205, .215], [s * 1.2, HUB, z0]); pl(.685, .93, 1.43, DK, [s * 1.2, 3, z0]);
      k.grid((u, v, o) => { const a = lerp(.28, Math.PI - .28, u), r = lerp(.685, .71, v); return o.set(s * 1.43, HUB + .1 + Math.sin(a) * r, z0 - Math.cos(a) * r); }, 14, 1, { c: GR, m: RUB, ref: [0, HUB, z0] });
      k.rbox(.4, .05, .08, .015, { at: [s * .95, 1.13, z0], c: GR, m: PL });
    }
    // Basamak, yan sandıklar
    k.rbox(.34, .04, .56, .012, { at: [s * 1.12, .62, .9], c: GR, m: PL }); for (const z of [.68, 1.12]) k.rbox(.03, .42, .03, .008, { at: [s * .98, .8, z], c: MET, m: ALU });
    k.rbox(.24, .3, .62, .04, { at: [s * .98, .87, -.88], c: WH, m: [.45, 0, 0, -.31] }); k.rbox(.02, .04, .18, .008, { at: [s * 1.11, .92, -.88], c: DK, m: RUB });
    // Farlar
    k.rbox(.3, .17, .1, .03, { at: [s * .62, 1.02, -2.3], c: DK, m: PL });
    for (const x of [-.07, .07]) { k.add(new THREE.CylinderGeometry(.058, .066, .05, 16), { at: [s * .62 + x, 1.02, -2.36], rot: [-Math.PI / 2, 0, 0], c: MET, m: ALU }); k.add(new THREE.CircleGeometry(.05, 16), { at: [s * .62 + x, 1.02, -2.388], rot: [0, Math.PI, 0], c: [.95, .93, .85], m: [.1, 0, 2, 0] }); }
    k.rbox(.18, .06, .03, .01, { at: [s * .66, 1.02, 2.3], c: [.8, .02, .01], m: [.2, 0, 1, 0] });
    k.tube([[s * .84, 2.44, 1.7], [s * .86, 2.6, 1.6], [s * .86, 2.6, -.5], [s * .84, 2.42, -.62]], .018, { n: 18, s: 6, c: MET, m: ALU });
  }
  // Tavan: ışık çubuğu, radyatör, güneş paneli, anten
  k.rbox(1.24, .07, .1, .02, { at: [0, 2.5, -1.06], c: DK, m: PL }); for (const x of [-.5, 0, .5]) k.rbox(.05, .1, .06, .01, { at: [x, 2.45, -1.03], c: GR, m: PL });
  for (let i = 0; i < 6; i++) { const x = -.5 + i * .2; k.rbox(.16, .11, .1, .02, { at: [x, 2.53, -1.09], c: DK, m: PL }); k.rbox(.125, .075, .012, .005, { at: [x, 2.53, -1.143], c: [.95, .93, .85], m: [.1, 0, 2, 0] }); }
  k.rbox(1.3, .05, 1.45, .02, { at: [0, 2.56, .55], c: GR, m: PL });
  for (let i = 0; i < 4; i++) for (let j = 0; j < 5; j++) k.rbox(.295, .012, .26, .004, { at: [-.4725 + i * .315, 2.59, -.02 + j * .285], c: [.012, .024, .085], m: [.16, .5, 0, 0] });
  k.rbox(.95, .13, .26, .03, { at: [0, 2.5, 1.62], c: WH, m: [.45, 0, 0, -.13] });
  k.tube([[.62, 2.42, 1.75], [.62, 2.7, 1.75], [.62, 2.95, 1.75]], .022, { n: 4, s: 8, c: MET, m: ALU });
  { const X = new THREE.Matrix4().compose(new THREE.Vector3(.62, 3.02, 1.72), new THREE.Quaternion().setFromEuler(new THREE.Euler(-.75, -.4, 0)), new THREE.Vector3(1, 1, 1)), dish = (b) => (u, v, o) => o.set(Math.cos(u * 6.2832) * v * .36, v * v * .13 + b, Math.sin(u * 6.2832) * v * .36).applyMatrix4(X), up = new THREE.Vector3(0, 2, 0).applyMatrix4(X), dn = new THREE.Vector3(0, -2, 0).applyMatrix4(X);
    k.grid(dish(.012), 22, 5, { c: WH, m: [.5, 0, 0, 0], ref: dn.toArray() }); k.grid(dish(0), 22, 5, { c: GR, m: PL, ref: up.toArray() }); k.add(new THREE.CylinderGeometry(.008, .008, .24, 6), { mat: X.clone().multiply(new THREE.Matrix4().makeTranslation(0, .12, 0)), c: MET, m: ALU }); k.add(new THREE.SphereGeometry(.026, 8, 6), { mat: X.clone().multiply(new THREE.Matrix4().makeTranslation(0, .25, 0)), c: GOLD, m: ALU }); }
  k.tube([[-.7, 2.45, 1.7], [-.71, 3.1, 1.72], [-.74, 3.9, 1.82]], .007, { n: 8, s: 5, c: DK, m: RUB }); k.add(new THREE.SphereGeometry(.02, 8, 6), { at: [-.74, 3.91, 1.82], c: [.9, .06, .02], m: [.3, 0, 1, 0] });
  k.tube([[-.36, 2.46, -.62], [-.36, 2.78, -.62]], .025, { n: 2, s: 8, c: MET, m: ALU }); k.rbox(.24, .15, .2, .03, { at: [-.36, 2.86, -.64], c: WH, m: [.4, 0, 0, 0] }); for (const x of [-.42, -.3]) k.add(new THREE.CylinderGeometry(.035, .04, .05, 12), { at: [x, 2.86, -.76], rot: [Math.PI / 2, 0, 0], c: GLASS, m: GL });
  // Şasi, tamponlar, alt takım
  k.rbox(1.5, .24, 4.1, .07, { at: [0, .82, 0], c: GR, m: [.55, .5, 0, -.45] }); k.rbox(1.0, .16, 3.4, .05, { at: [0, .65, 0], c: DK, m: PL });
  k.tube([[-.98, .86, -2.12], [-.86, .84, -2.44], [0, .84, -2.56], [.86, .84, -2.44], [.98, .86, -2.12]], .045, { n: 22, s: 8, c: GR, m: PL }); k.tube([[-.8, .66, -2.1], [-.7, .62, -2.42], [0, .62, -2.52], [.7, .62, -2.42], [.8, .66, -2.1]], .035, { n: 20, s: 8, c: GR, m: PL });
  for (const x of [-.45, .45]) k.rbox(.05, .26, .05, .012, { at: [x, .73, -2.5], c: GR, m: PL }); k.rbox(.42, .16, .16, .03, { at: [0, .75, -2.42], c: ORG, m: [.5, .1, 0, 0] });
  // Arka: kenetlenme halkası, giysi kapağı, merdiven, yük rafı
  for (const x of [-.4, .4]) { k.add(new THREE.TorusGeometry(.27, .035, 8, 24), { at: [x, 1.72, 2.11], scale: [1, 1.35, 1], c: MET, m: ALU }); k.rbox(.4, .62, .12, .06, { at: [x, 1.72, 2.14], c: WH, m: [.45, 0, 0, -.16] }); k.rbox(.2, .05, .02, .008, { at: [x, 1.86, 2.21], c: ORG, m: RUB }); }
  k.rbox(1.35, .05, .5, .015, { at: [0, .82, 2.3], c: GR, m: PL }); for (const x of [-.62, .62]) k.tube([[x, .82, 2.5], [x, 1.12, 2.5], [x, 1.12, 2.12]], .016, { n: 8, s: 6, c: MET, m: ALU }); k.tube([[-.62, 1.12, 2.5], [.62, 1.12, 2.5]], .016, { n: 2, s: 6, c: MET, m: ALU });
  k.rbox(.4, .2, .3, .03, { at: [-.36, .95, 2.3], c: ORG, m: [.6, .1, 0, 0] }); k.rbox(.46, .15, .32, .03, { at: [.3, .925, 2.3], c: WH, m: [.5, 0, 0, -.1] }); for (const x of [-.14, .14]) k.rbox(.03, .5, .03, .01, { at: [x, .5, 2.52], c: MET, m: ALU }); for (const y of [.32, .5, .68]) k.rbox(.3, .025, .03, .008, { at: [0, y, 2.52], c: MET, m: ALU });
  return k.build();
}
function wheelGeometry() {
  const k = createKit(false), Rz = new THREE.Matrix4().makeRotationZ(Math.PI / 2), W = .2, seg = 26;
  k.loft([[-W * .8, 0, 0, .33, .33], [-W, 0, 0, .36, .36], [-W * 1.02, 0, 0, .43, .43], [-W * .9, 0, 0, .475, .475], [-W * .55, 0, 0, .495, .495], [0, 0, 0, .5, .5], [W * .55, 0, 0, .495, .495], [W * .9, 0, 0, .475, .475], [W * 1.02, 0, 0, .43, .43], [W, 0, 0, .36, .36], [W * .8, 0, 0, .33, .33]], { seg, c: [.075, .078, .085], m: [.55, .55, 0, 0], mat: Rz });
  // balık sırtı tırnaklar
  for (let i = 0; i < 18; i++) for (const s of [-1, 1]) { const a = (i + (s > 0 ? .5 : 0)) / 18 * Math.PI * 2; k.add(new THREE.BoxGeometry(.21, .035, .045), { mat: new THREE.Matrix4().makeRotationX(a).multiply(new THREE.Matrix4().makeRotationY(s * .42).setPosition(s * .1, .503, 0)), c: [.2, .2, .21], m: [.7, .6, 0, 0] }); }
  for (const s of [-1, 1]) {
    k.loft([[0, 0, 0, .33, .33, MET, ALU], [s * .03, 0, 0, .325, .325], [s * .035, 0, 0, .29, .29], [-s * .01, 0, 0, .27, .27, GR, PL], [-s * .02, 0, 0, .12, .12], [s * .05, 0, 0, .11, .11, MET, ALU], [s * .075, 0, 0, .09, .09], [s * .08, 0, 0, .05, .05, ORG, PL], [s * .08, 0, 0, .001, .001]], { seg: 14, mat: new THREE.Matrix4().makeRotationZ(Math.PI / 2).premultiply(new THREE.Matrix4().makeTranslation(-s * .15, 0, 0)) });
    for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2; k.add(roundSpoke(), { mat: new THREE.Matrix4().makeRotationX(a).multiply(new THREE.Matrix4().makeTranslation(s * .155, .2, 0)), c: MET, m: ALU }); }
  }
  return k.build();
}
const roundSpoke = () => new THREE.BoxGeometry(.035, .2, .055);

const _m = new THREE.Matrix4(), _q = new THREE.Quaternion(), _q2 = new THREE.Quaternion(), _e = new THREE.Euler(0, 0, 0, 'YXZ'), _v = new THREE.Vector3(), _v2 = new THREE.Vector3(), _s = new THREE.Vector3(1, 1, 1), X = new THREE.Vector3(1, 0, 0), Y = new THREE.Vector3(0, 1, 0), O = new THREE.Vector3();
export function createRover(ctx, env, u, terrain, gravity) {
  const object = new THREE.Group(), bodyMat = gearMaterial(env, u, { dust: 1.7 }), wheelMat = gearMaterial(env, u, { dustBase: .7 });
  const bg = bodyGeometry(), wg = wheelGeometry(), ak = createKit(false); ak.add(new THREE.CylinderGeometry(.5, .5, 1, 8), { c: MET, m: ALU }); const ag = ak.build();
  const body = new THREE.Mesh(bg, bodyMat), wheels = new THREE.InstancedMesh(wg, wheelMat, 6), arms = new THREE.InstancedMesh(ag, bodyMat, 18);
  for (const m of [body, wheels, arms]) { m.castShadow = m.receiveShadow = true; m.frustumCulled = false; object.add(m); }
  const g = Math.max(gravity, 1.5) * 1.25, REST = .42, K = Math.max(g, 4) * 1.9, C = 5.2, bodyOff = R - HUB;
  const W = []; for (const z of WZ) for (const s of [-1, 1]) W.push({ x: s * WX, z, steer: z < 0 ? 1 : z > 0 ? -.55 : 0, spin: 0, len: REST, vis: 0, hit: false, gx: 0, gy: 0, gz: 0, h: 0 });
  const st = { position: new THREE.Vector3(), velocity: new THREE.Vector3(), yaw: 0, pitch: 0, roll: 0, vp: 0, vr: 0, speed: 0, steer: 0, grounded: 0, airTime: 0, slip: 0, landed: 0, wheels: W, yawRate: 0 };
  const nrm = new THREE.Vector3(0, 1, 0), local = (x, y, z, o) => o.set(x, y, z).applyQuaternion(object.quaternion).add(st.position);
  function place(x, z, yaw) { st.position.set(x, terrain.heightAt(x, z) + .1, z); st.velocity.set(0, 0, 0); st.yaw = yaw; terrain.normalAt(x, z, nrm); const f = -Math.sin(yaw), c = -Math.cos(yaw); st.pitch = -Math.atan2(nrm.x * f + nrm.z * c, nrm.y); st.roll = Math.atan2(nrm.x * c * -1 + nrm.z * f, nrm.y) * -1; st.pitch = clamp(st.pitch, -.7, .7); st.roll = clamp(st.roll, -.6, .6); st.vp = st.vr = st.speed = st.steer = 0; W.forEach((w) => { w.vis = 0; }); }
  // drive −1..1, steer −1..1 (sağ +), brake 0..1, block(x,z): girilemez mi
  function update(dt, drive, steer, brake, block) {
    st.landed = 0;
    if (dt > 0) {
      const n = Math.max(1, Math.ceil(dt / .0085)), h = dt / n, sinY = Math.sin(st.yaw), cosY = Math.cos(st.yaw);
      let fx = -sinY, fz = -cosY; const rx = cosY, rz = -sinY;
      let vf = st.velocity.x * fx + st.velocity.z * fz, vs = st.velocity.x * rx + st.velocity.z * rz;
      st.steer = damp(st.steer, steer, 5, dt); const grip = st.grounded;
      // çekiş ve fren
      const want = drive * (drive > 0 ? 22 : 7), acc = (want - vf) * (Math.sign(want) === Math.sign(vf) || Math.abs(vf) < .5 ? .85 : 2.4);
      if (Math.abs(drive) > .05) vf += clamp(acc, -9, 7.5) * dt * grip; else vf = damp(vf, 0, .75, dt * grip); vf = damp(vf, 0, brake * 3.2, dt * grip);
      const steerA = st.steer * lerp(.62, .12, clamp(Math.abs(vf) / 20)), wy = -vf * Math.tan(steerA) / 2.6; st.yawRate = damp(st.yawRate, wy, 7 * grip + .05, dt); st.yaw += st.yawRate * dt;
      vs = damp(vs, 0, lerp(7, 2.6, clamp(Math.abs(vf) / 18)), dt * grip); st.slip = Math.abs(vs);
      if (grip > .3) { const hold = Math.abs(drive) < .05 && Math.abs(vf) < .6 ? .06 : 1; const s1 = -g * nrm.y * hold * .8; const ax = -nrm.x * s1, az = -nrm.z * s1; vf += (ax * fx + az * fz) * dt * grip; vs += (ax * rx + az * rz) * dt * grip * .25; if (hold < 1) vf = damp(vf, 0, 6, dt); }
      const s2 = Math.sin(st.yaw), c2 = Math.cos(st.yaw); st.velocity.x = -s2 * vf + c2 * vs; st.velocity.z = -c2 * vf - s2 * vs; st.speed = vf;
      const nx = st.position.x + st.velocity.x * dt, nz = st.position.z + st.velocity.z * dt, bl = block?.(nx + Math.sign(vf) * -s2 * 2, nz + Math.sign(vf) * -c2 * 2);
      if (bl) { st.velocity.x *= -.25; st.velocity.z *= -.25; st.speed *= -.25; } else { st.position.x = nx; st.position.z = nz; }
      // tekerlek zeminleri
      _e.set(st.pitch, st.yaw, st.roll); object.quaternion.setFromEuler(_e); const wasAir = st.airTime, vy0 = st.velocity.y;
      for (const w of W) { local(w.x, 0, w.z, _v); w.gx = _v.x; w.gz = _v.z; w.h = terrain.heightAt(_v.x, _v.z); w.ry = _v.y - st.position.y; }
      const mh = (W[0].h + W[1].h + W[2].h + W[3].h + W[4].h + W[5].h) / 6; if (st.position.y < mh - .3) { st.position.y = mh; st.velocity.y = Math.max(0, st.velocity.y); }
      const p0 = st.pitch, r0 = st.roll; let hits = 0;
      const tp = Math.atan2((W[0].h + W[1].h - W[4].h - W[5].h) / 2, WZ[2] - WZ[0]), tr = Math.atan2((W[1].h + W[3].h + W[5].h - W[0].h - W[2].h - W[4].h) / 3, WX * 2);
      const gv = st.groundV = dt > 0 && st.lastH != null ? clamp((mh - st.lastH) / dt, -14, 14) : 0; st.lastH = mh;
      for (let q = 0; q < n; q++) {
        let F = 0, tP = 0, tR = 0; hits = 0;
        for (const w of W) {
          const y = st.position.y + w.ry + (st.pitch - p0) * -w.z + (st.roll - r0) * w.x, comp = w.h - y; // >0 sıkışma (duruş çizgisine göre)
          const c = comp + g / K; w.comp = c; w.hit = c > 0; if (!w.hit) continue; hits++;
          const vy = st.velocity.y - gv + st.vp * -w.z + st.vr * w.x, f = Math.max(0, K * c + (c > .3 ? (c - .3) * 60 : 0) - C * vy);
          F += f / 6; tP += f / 6 * -w.z * .42; tR += f / 6 * w.x * .7;
        }
        st.velocity.y += (F - g) * h; st.vp += tP * h; st.vr += tR * h; const gk = hits / 6;
        if (hits < 2) { st.vp += (tp * .7 - st.pitch) * 1.2 * h; st.vr += (tr * .7 - st.roll) * 2 * h; st.vp *= 1 - .8 * h; st.vr *= 1 - 1.2 * h; } else { st.vp += (tp - st.pitch) * 14 * gk * h; st.vr += (tr - st.roll) * 16 * gk * h; st.vp *= 1 - 5 * h; st.vr *= 1 - 5 * h; }
        st.position.y += st.velocity.y * h; st.pitch = clamp(st.pitch + st.vp * h, -.85, .85); st.roll = clamp(st.roll + st.vr * h, -.7, .7);
      }
      st.grounded = damp(st.grounded, hits / 6, 20, dt); if (hits) { if (wasAir > .35) st.landed = Math.abs(vy0 - gv); st.airTime = 0; } else st.airTime += dt;
      terrain.normalAt(st.position.x, st.position.z, nrm);
      // hızlanma/dönüş yatması
      st.vp += clamp((drive * 7 - vf * .3) * .02, -.1, .1) * grip * dt * 6; st.vr += clamp(st.yawRate * vf * .05, -.6, .6) * grip * dt * 3;
    }
    _e.set(st.pitch, st.yaw, st.roll); object.quaternion.setFromEuler(_e); object.position.copy(st.position); object.updateMatrixWorld();
    // Görsel tekerlekler ve kollar (gövde yerelinde)
    let i = 0;
    for (const w of W) {
      const off = clamp(w.comp != null ? (w.hit ? w.comp - g / K : -.2) : 0, -.2, .3); w.vis = damp(w.vis, off, 22, dt); const cy = HUB + bodyOff + w.vis; w.spin -= st.speed * dt / R; const sA = -st.steer * w.steer * lerp(.5, .16, clamp(Math.abs(st.speed) / 20));
      _q.setFromAxisAngle(Y, sA).multiply(_q2.setFromAxisAngle(X, w.spin)); wheels.setMatrixAt(i, _m.compose(_v.set(w.x, cy, w.z), _q, _s));
      const s = Math.sign(w.x); bar(i * 3, s * .6, .86, w.z + .3, s * 1.0, cy, w.z + .02, .09, .07); bar(i * 3 + 1, s * .6, .72, w.z - .28, s * 1.0, cy - .06, w.z - .02, .07, .06); bar(i * 3 + 2, s * .78, 1.12, w.z, s * .93, cy + .02, w.z, .085, .085); i++;
    }
    wheels.instanceMatrix.needsUpdate = arms.instanceMatrix.needsUpdate = true;
  }
  function bar(i, x0, y0, z0, x1, y1, z1, w, d) { _v.set(x0, y0, z0); _v2.set(x1 - x0, y1 - y0, z1 - z0); const L = _v2.length(); _q.setFromUnitVectors(Y, _v2.divideScalar(L)); _v.addScaledVector(_v2, L / 2); arms.setMatrixAt(i, _m.compose(_v, _q, O.set(w, L, d))); O.set(0, 0, 0); }
  return { object, body, state: st, W, R, place, update, normal: nrm, local, tris: (bg.index.count + wg.index.count * 6 + ag.index.count * 18) / 3, dispose() { bg.dispose(); wg.dispose(); ag.dispose(); wheels.dispose(); arms.dispose(); bodyMat.dispose(); wheelMat.dispose(); } };
}
