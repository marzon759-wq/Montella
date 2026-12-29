import * as THREE from 'three';
import { createKit, gearMaterial } from './explorer-kit.js';
import { clamp, damp, smooth, lerp } from '../core/util.js';

// Astronot: tek SkinnedMesh (tek çizim), 15 kemik, tamamen işlemsel canlandırma. İleri −Z, ayak tabanı y=0, boy ≈1,88 m
const B = { hips: 0, chest: 1, head: 2, armL: 3, foreL: 4, handL: 5, armR: 6, foreR: 7, handR: 8, thighL: 9, shinL: 10, footL: 11, thighR: 12, shinR: 13, footR: 14 };
const J = [[0, .95, 0, -1], [0, 1.1, 0, 0], [0, 1.6, 0, 1], [-.262, 1.46, .01, 1], [-.268, 1.19, .01, 3], [-.268, .95, .01, 4], [.262, 1.46, .01, 1], [.268, 1.19, .01, 6], [.268, .95, .01, 7], [-.108, .92, 0, 0], [-.108, .52, 0, 9], [-.108, .12, .01, 10], [.108, .92, 0, 0], [.108, .52, 0, 12], [.108, .12, .01, 13]];
const WH = [.56, .555, .535], GR = [.2, .205, .215], DK = [.035, .037, .042], RED = [.5, .035, .018], MET = [.5, .5, .52], BLUE = [.05, .12, .3];
const FAB = [.88, 0, 0, 1], HARD = [.42, 0, 0, -.19], RUB = [.75, 0, 0, 0], ALU = [.3, 1, 0, 0];
const T1 = .4, T2 = .4; // uyluk, baldır

function buildGeometry() {
  const k = createKit(true), blend = (lo, hi, y, r) => (p) => [hi, lo, smooth(y - r, y + r, p.y)];
  // Gövde
  const tw = blend(B.hips, B.chest, 1.09, .07);
  k.loft([[.835, 0, 0, .02, .02], [.845, 0, 0, .09, .08], [.875, 0, 0, .15, .118], [.93, 0, 0, .178, .142], [1, 0, 0, .185, .15], [1.045, 0, 0, .182, .15], [1.05, 0, 0, .19, .158, GR, [.35, .8, 0, 0]], [1.082, 0, 0, .19, .158], [1.087, 0, 0, .182, .15, WH, FAB], [1.15, 0, 0, .19, .152], [1.25, 0, 0, .212, .165], [1.36, 0, .004, .228, .175], [1.45, 0, .008, .222, .172], [1.52, 0, .01, .185, .16], [1.565, 0, .008, .15, .15], [1.58, 0, .005, .14, .145]], { seg: 24, e: 2.35, c: WH, m: FAB, w: tw });
  for (const s of [-1, 1]) {
    const x = s * .262, L = s < 0, sh = L ? B.armL : B.armR, el = L ? B.foreL : B.foreR, ha = L ? B.handL : B.handR;
    const aw = (p) => (p.y > 1.08 ? [sh, el, smooth(1.13, 1.25, p.y)] : [el, ha, smooth(.935, .965, p.y)]);
    const rib = (y0, n, r, d, h) => { const o = []; for (let i = 0; i < n; i++) o.push([y0 - i * h, x, .01, r + (i % 2 ? -d : d), r + (i % 2 ? -d : d)]); return o; };
    k.loft([[1.585, x * .86, .01, .012, .012], [1.575, x * .87, .01, .062, .066], [1.545, x * .91, .01, .096, .1], [1.49, x * .97, .01, .112, .114], [1.43, x, .01, .108, .11], [1.395, x, .01, .102, .104], [1.392, x, .01, .107, .109, GR, [.4, .7, 0, 0]], [1.368, x, .01, .106, .108], [1.365, x, .01, .096, .099, WH, FAB], [1.335, x, .01, .092, .095], [1.33, x, .01, .094, .097, RED, FAB], [1.29, x, .01, .092, .095], [1.285, x, .01, .09, .092, WH, FAB],
      ...rib(1.245, 7, .084, .005, .017), [1.12, x, .01, .083, .086], [1.05, x, .006, .077, .08], [1.0, x, .004, .07, .073], [.985, x, .004, .069, .071], [.982, x, .004, .075, .076, BLUE, [.3, .85, 0, 0]], [.955, x, .004, .075, .076], [.952, x, .004, .064, .066, GR, RUB], [.925, x, .002, .058, .062], [.918, x, 0, .046, .054]], { seg: 16, c: WH, m: FAB, w: aw });
    // Eldiven
    k.rbox(.052, .098, .092, .024, { at: [x, .885, -.002], c: GR, m: [.8, 0, 0, .7], w: ha });
    for (let i = 0; i < 4; i++) { const z = -.034 + i * .0225, l = [.058, .066, .062, .048][i]; k.loft([[0, 0, 0, .0125, .0125], [-l * .5, 0, 0, .0125, .0125, GR], [-l * .52, 0, 0, .0125, .0125, DK], [-l, 0, 0, .0115, .0115], [-l - .009, 0, 0, .006, .006], [-l - .011, 0, 0, .001, .001]], { seg: 6, c: GR, m: RUB, w: ha, mat: new THREE.Matrix4().compose(new THREE.Vector3(x - s * .004, .848, z), new THREE.Quaternion().setFromEuler(new THREE.Euler(.12 - i * .06, 0, -s * .42)), new THREE.Vector3(1, 1, 1)) }); }
    k.loft([[0, 0, 0, .015, .015], [-.04, 0, 0, .014, .014], [-.055, 0, 0, .007, .007], [-.057, 0, 0, .001, .001]], { seg: 6, c: GR, m: RUB, w: ha, mat: new THREE.Matrix4().compose(new THREE.Vector3(x - s * .012, .905, -.04), new THREE.Quaternion().setFromEuler(new THREE.Euler(.75, 0, -s * .3)), new THREE.Vector3(1, 1, 1)) });
    // Bacak
    const X = s * .108, th = L ? B.thighL : B.thighR, sn = L ? B.shinL : B.shinR, ft = L ? B.footL : B.footR;
    const lw = (p) => (p.y > .84 ? [th, B.hips, 1 - .55 * smooth(.88, .97, p.y)] : p.y > .3 ? [th, sn, smooth(.455, .585, p.y)] : [sn, ft, smooth(.1, .175, p.y)]);
    const rb = []; for (let i = 0; i < 9; i++) { const q = .1 + (i % 2 ? -.0055 : .0055) - Math.abs(i - 3) * .0008; rb.push([.592 - i * .018, X, i < 6 ? -.004 : 0, q, q * 1.04]); }
    k.loft([[.985, X * .8, 0, .02, .02], [.975, X * .82, 0, .08, .09], [.93, X * .92, 0, .112, .126], [.87, X, 0, .119, .13], [.79, X, 0, .115, .124], [.735, X, 0, .111, .119], [.73, X, 0, .114, .122, RED, FAB], [.675, X, 0, .11, .117], [.67, X, 0, .107, .114, WH, FAB], [.63, X, 0, .104, .11], ...rb, [.42, X, .004, .098, .103], [.36, X, .008, .097, .102], [.3, X, .008, .092, .097], [.275, X, .008, .09, .095], [.27, X, .008, .097, .102, GR, [.7, 0, 0, .5]], [.225, X, .008, .094, .1], [.22, X, .008, .088, .094, WH, FAB], [.16, X, .006, .082, .09], [.1, X, 0, .076, .09], [.06, X, 0, .06, .08]], { seg: 16, c: WH, m: FAB, w: lw });
    // Bot: +z topuk, −z burun
    const Rz = new THREE.Matrix4().makeRotationX(Math.PI / 2).setPosition(X, 0, 0); // yerel y -> z, yerel z -> −y
    k.loft([[.112, 0, -.05, .012, .012], [.108, 0, -.056, .04, .035], [.085, 0, -.068, .06, .052], [.04, 0, -.082, .066, .068], [-.02, 0, -.082, .067, .066], [-.075, 0, -.066, .07, .05], [-.13, 0, -.056, .073, .04], [-.175, 0, -.052, .066, .034], [-.205, 0, -.047, .046, .025], [-.216, 0, -.042, .014, .01]], { seg: 14, e: 2.5, c: GR, m: [.8, 0, 0, .8], w: ft, mat: Rz });
    k.loft([[0, X, -.05, .02, .05], [.001, X, -.05, .07, .164], [.012, X, -.05, .076, .171], [.03, X, -.05, .076, .171], [.036, X, -.05, .066, .16]], { seg: 20, e: 2.7, c: DK, m: RUB, w: ft });
    k.rbox(.158, .026, .05, .008, { at: [X, .1, -.055], c: DK, m: RUB, w: ft });
    for (const z of [.012, -.012]) k.rbox(.026, .012, .012, .004, { at: [X + s * .1, .248, z], c: MET, m: ALU, w: sn });
  }
  // Kask: kabuk, altın vizör, çerçeve, güneşlik, fenerler
  const hc = [0, 1.722, -.012], hr = [.166, .176, .18];
  const sph = (r) => (az, el, o) => o.set(hc[0] + Math.sin(az) * Math.cos(el) * hr[0] * r, hc[1] + Math.sin(el) * hr[1] * r, hc[2] - Math.cos(az) * Math.cos(el) * hr[2] * r);
  const S1 = sph(1), S2 = sph(1.045), S3 = sph(1.1), H = B.head;
  k.grid((u, v, o) => S1(u * Math.PI * 2, (v - .5) * 3.1, o), 24, 14, { c: WH, m: [.3, 0, 0, 0], w: H, ref: hc });
  // yuvarlatılmış dikdörtgen vizör: [-1,1]² -> disk benzeri açıklık
  const vis = (a, b, o, S) => { const k2 = 1 / Math.pow(Math.pow(Math.abs(a), 5) + Math.pow(Math.abs(b), 5) + 1e-9, .2), m = Math.max(Math.abs(a), Math.abs(b)), q = Math.min(1.02, k2 * m); return S(a * q * 1.28, -.06 + b * q * .66, o); };
  k.grid((u, v, o) => vis(u * 2 - 1, v * 2 - 1, o, S2), 22, 14, { c: [.95, .55, .16], m: [.06, 1, 0, 0], w: H, ref: hc });
  { const pts = [], o = new THREE.Vector3(); for (let i = 0; i < 40; i++) { const t = i / 40 * Math.PI * 2, c = Math.cos(t), s = Math.sin(t), m = 1 / Math.max(Math.abs(c), Math.abs(s)); vis(c * m, s * m, o, sph(1.035)); pts.push([o.x, o.y, o.z]); } k.tube(pts, .0085, { closed: true, n: 44, s: 5, c: GR, m: [.4, .6, 0, 0], w: H }); }
  k.grid((u, v, o) => S3((u - .5) * 2.75, .5 + v * .52 - Math.pow(Math.abs(u - .5) * 2, 3) * .25, o), 20, 5, { c: WH, m: [.35, 0, 0, 0], w: H, ref: hc });
  k.grid((u, v, o) => sph(1.1 - v * .06)((u - .5) * 2.75, .5 - Math.pow(Math.abs(u - .5) * 2, 3) * .25, o), 20, 1, { c: GR, m: RUB, w: H, ref: [0, 2.4, -.2] });
  k.loft([[1.555, 0, 0, .15, .15], [1.56, 0, 0, .165, .168], [1.59, 0, 0, .166, .17], [1.602, 0, 0, .155, .16], [1.606, 0, 0, .13, .14]], { seg: 24, c: BLUE, m: [.3, .85, 0, 0], w: B.chest });
  for (const s of [-1, 1]) {
    k.rbox(.044, .058, .1, .014, { at: [s * .186, 1.775, -.05], c: GR, m: [.45, .3, 0, 0], w: H });
    for (const y of [1.788, 1.762]) { k.add(new THREE.CylinderGeometry(.0125, .0125, .012, 12), { at: [s * .186, y, -.103], rot: [Math.PI / 2, 0, 0], c: DK, m: ALU, w: H }); k.add(new THREE.CircleGeometry(.0105, 12), { at: [s * .186, y, -.1098], rot: [0, Math.PI, 0], c: [.95, .95, .88], m: [.1, 0, 2, 0], w: H }); }
  }
  // Yaşam destek çantası
  const C = B.chest, pk = (w, h, d, r, x, y, z, c = WH, m = HARD) => k.rbox(w, h, d, r, { at: [x, y, z], c, m, w: C });
  pk(.5, .6, .185, .045, 0, 1.33, .268); pk(.46, .15, .17, .04, 0, 1.715, .268); pk(.36, .06, .13, .02, 0, 1.64, .262, GR, RUB);
  pk(.4, .11, .15, .03, 0, 1.0, .262, GR, [.5, .3, 0, -.1]);
  k.rbox(.505, .045, .19, .012, { at: [0, 1.525, .268], c: RED, m: [.45, 0, 0, 0], w: C });
  k.flag(.135, new THREE.Matrix4().makeTranslation(.125, 1.43, .3625), C);
  k.label(.05, new THREE.Matrix4().makeTranslation(-.105, 1.43, .3625), [.03, .035, .05], C);
  pk(.3, .16, .016, .006, 0, 1.215, .362, GR, [.5, .2, 0, -.08]);
  for (let i = 0; i < 3; i++) k.rbox(.26, .012, .012, .004, { at: [0, 1.17 + i * .045, .372], c: DK, m: RUB, w: C });
  for (let i = 0; i < 4; i++) k.rbox(.02, .008, .006, .002, { at: [-.17 + i * .032, 1.36, .362], c: i ? [.05, .75, .9] : [.1, .9, .25], m: [.3, 0, 1, 0], w: C });
  for (const s of [-1, 1]) {
    k.tube([[s * .262, 1.58, .3], [s * .285, 1.55, .3], [s * .285, 1.12, .3], [s * .262, 1.09, .3]], .009, { n: 16, s: 6, c: MET, m: ALU, w: C });
    k.loft([[0, 0, 0, .02, .02], [-.02, 0, 0, .026, .026], [-.075, 0, 0, .045, .045], [-.08, 0, 0, .042, .042], [-.03, 0, 0, .016, .016, DK]], { seg: 14, c: MET, m: [.35, 1, 0, 0], w: C, mat: new THREE.Matrix4().makeTranslation(s * .13, .955, .268) });
    k.tube([[s * .22, 1.3, .2], [s * .235, 1.2, .1], [s * .2, 1.17, -.08], [s * .12, 1.21, -.2], [s * .07, 1.27, -.225]], .017, { n: 14, s: 7, c: s > 0 ? BLUE : [.3, .05, .03], m: [.6, 0, 0, 0], w: C });
    k.loft([[1.1, s * .135, -.158, .02, .008], [1.3, s * .15, -.186, .022, .008], [1.44, s * .14, -.175, .022, .009], [1.54, s * .115, -.13, .022, .02], [1.575, s * .12, -.02, .022, .02], [1.57, s * .12, .12, .022, .02]], { seg: 8, c: GR, m: RUB, w: C });
  }
  k.tube([[-.18, 1.79, .3], [-.18, 1.86, .3], [-.18, 1.98, .31]], .0035, { n: 6, s: 5, c: DK, m: RUB, w: C }); k.add(new THREE.SphereGeometry(.009, 8, 6), { at: [-.18, 1.985, .31], c: [.9, .1, .05], m: [.4, 0, 1, 0], w: C });
  // Göğüs kumanda kutusu
  k.rbox(.25, .16, .085, .018, { at: [0, 1.3, -.215], c: WH, m: [.4, 0, 0, -.11], w: C }); k.rbox(.1, .045, .01, .003, { at: [-.05, 1.34, -.258], c: [.05, .32, .42], m: [.15, 0, 1, 0], w: C });
  for (let i = 0; i < 3; i++) k.add(new THREE.CylinderGeometry(.013, .015, .02, 10), { at: [.045 + i * .03, 1.285, -.264], rot: [Math.PI / 2, 0, 0], c: i === 1 ? RED : DK, m: [.4, .3, 0, 0], w: C });
  k.rbox(.13, .03, .012, .004, { at: [-.04, 1.265, -.258], c: DK, m: RUB, w: C }); k.rbox(.022, .022, .014, .004, { at: [.085, 1.335, -.26], c: [.9, .45, .05], m: [.3, 0, 1, 0], w: C });
  // Bilek bilgisayarı, uyluk çantası, omuz arması
  k.rbox(.018, .085, .07, .008, { at: [-.352, 1.06, .004], c: DK, m: [.4, .3, 0, 0], w: B.foreL }); k.rbox(.004, .06, .048, .001, { at: [-.362, 1.062, .004], c: [.04, .3, .38], m: [.15, 0, 1, 0], w: B.foreL });
  k.rbox(.05, .15, .13, .016, { at: [.236, .79, .005], c: WH, m: FAB, w: B.thighR }); k.rbox(.056, .035, .136, .01, { at: [.237, .85, .005], c: GR, m: [.8, 0, 0, .6], w: B.thighR });
  k.rbox(.04, .13, .11, .014, { at: [-.236, .8, .005], c: WH, m: FAB, w: B.thighL }); k.tube([[.255, .86, -.05], [.262, .72, -.055], [.26, .62, -.05]], .011, { n: 6, s: 7, c: MET, m: ALU, w: B.thighR });
  k.flag(.085, new THREE.Matrix4().makeRotationY(-Math.PI / 2).setPosition(-.378, 1.44, .01), B.armL);
  return k.build();
}

export function createAstronaut(ctx, env, u) {
  const geo = buildGeometry(), mat = gearMaterial(env, u, { dust: 1 });
  const bones = J.map(() => new THREE.Bone()); J.forEach(([x, y, z, p], i) => { if (p >= 0) { bones[p].add(bones[i]); bones[i].position.set(x - J[p][0], y - J[p][1], z - J[p][2]); } else bones[i].position.set(x, y, z); });
  const mesh = new THREE.SkinnedMesh(geo, mat), object = new THREE.Group(); mesh.add(bones[0]); object.add(mesh); mesh.updateMatrixWorld(true); mesh.bind(new THREE.Skeleton(bones));
  mesh.castShadow = mesh.receiveShadow = true; mesh.frustumCulled = false;
  // Yumuşatılan duruş durumu
  const s = { phase: 0, gait: 0, air: 0, jet: 0, crouch: 0, crouchV: 0, lean: 0, side: 0, idle: 0, scan: 0, hipY: 0, lookY: 0, lookX: 0, lookT: 0, wrist: 0, still: 0, footYL: 0, footYR: 0, fast: 0 };
  const E = bones.map(() => new THREE.Vector3()); let first = true;
  const leg = (th, sh, ft, f, d, foot, hipsX, dst) => { const L = clamp(Math.hypot(f, d), .3, (T1 + T2) * .9985), a = Math.atan2(f, d) + Math.acos(clamp((T1 * T1 + L * L - T2 * T2) / (2 * T1 * L), -1, 1)), kn = -(Math.PI - Math.acos(clamp((T1 * T1 + T2 * T2 - L * L) / (2 * T1 * T2), -1, 1))); dst[0] = a - hipsX; dst[1] = kn; dst[2] = foot - a - kn; };
  const LA = [0, 0, 0], LB = [0, 0, 0], step = { l: false, r: false, reach: 0 };
  // Bir ayağın evresi (0..1) -> ileri konum, kalkış, taban açısı
  const F = { f: 0, up: 0, a: 0 };
  function foot(p, duty, reach, lift, run) {
    if (p < duty) { const q = p / duty; F.f = reach * (1 - 2 * q); F.up = smooth(.72, 1, q) * .045 * (1 - run * .3); F.a = .28 * (1 - smooth(0, .22, q)) * (1 - run * .7) - smooth(.62, 1, q) * (.55 + run * .2); }
    else { const q = (p - duty) / (1 - duty), e = q * q * (3 - 2 * q); F.f = reach * (-1 + 2 * (q * .35 + e * .65)); F.up = .045 * (1 - q) * (1 - q) + Math.sin(Math.PI * Math.pow(q, .8)) * lift; F.a = lerp(-.6 - run * .25, .3 * (1 - run * .6), smooth(0, .85, q)); }
  }
  // p: {speed, stride, duty, run, lope, grounded, jetting, vy, accF, accS, turn, footL, footR (gövdeye göre zemin farkı), look, scan, g}
  function update(dt, t, p) {
    const k = first ? 1e3 : 1; first = false; const D = (a, b, r) => damp(a, b, r * k, dt);
    const mv = smooth(.12, .7, p.speed); s.gait = D(s.gait, p.grounded || p.lope ? mv : 0, 9); s.air = D(s.air, !p.grounded && !p.lope && !p.jetting ? 1 : 0, 9); s.jet = D(s.jet, p.jetting ? 1 : 0, 7);
    s.fast = D(s.fast, p.run, 5); s.lean = D(s.lean, clamp(p.accF * .035, -.22, .26), 5); s.side = D(s.side, clamp(p.accS * .04, -.2, .2), 5); s.scan = D(s.scan, p.scan, 7);
    s.footYL = D(s.footYL, clamp(p.footL, -.28, .28), 16); s.footYR = D(s.footYR, clamp(p.footR, -.28, .28), 16);
    // Çömelme yayı (iniş darbesi crouchV'ye eklenir)
    if (dt > 0) { const h = Math.min(dt, .04); s.crouchV += (-120 * s.crouch - 15 * s.crouchV) * h; s.crouch = clamp(s.crouch + s.crouchV * h, -.06, .34); }
    s.still = p.speed < .15 && p.grounded ? s.still + dt : 0; const cyc = s.still % 19, chk = smooth(9, 9.7, cyc) * (1 - smooth(12.6, 13.4, cyc)) * (1 - s.scan); s.wrist = D(s.wrist, s.still > 6 ? chk : 0, 6);
    const run = s.fast, lo = p.lope, g = s.gait, br = Math.sin(t * 1.45), ph = s.phase, w = ph * Math.PI * 2, air = clamp(s.air), jet = clamp(s.jet), idle = clamp(1 - g - air - jet);
    // Kalça
    const bob = g * (1 - lo) * (-Math.cos(w * 2 - lerp(.3, 1.9, run)) * lerp(.016, .034, run)) - g * run * (1 - lo) * .035, crouch = s.crouch + jet * .02 + air * .02, minF = Math.min(s.footYL, s.footYR, 0);
    s.hipY = D(s.hipY, minF * .9 * (1 - air) * (1 - jet), 12); const hipY = .932 + bob + s.hipY - crouch - idle * .004 * (1 + br) - g * .012, hx = -(g * lerp(.03, .13 + p.speed * .012, run) + g * lo * .1 + s.lean + crouch * .7 + jet * .16 * clamp(p.speed / 4 + .3) - air * .02);
    const h = E[B.hips]; h.set(hx, -g * Math.cos(w) * lerp(.07, .13, run) * (1 - lo * .5), s.side - g * Math.cos(w - 1.7) * .03 * (1 - lo * .6) + idle * .014 * Math.sin(t * .37));
    bones[0].position.set(-g * Math.cos(w - 1.7) * .018 + idle * .012 * Math.sin(t * .37), hipY + .03, crouch * .22);
    // Bacaklar: iki kemikli ters kinematik
    for (let i = 0; i < 2; i++) {
      const L = i === 0, pp = (ph + (L ? 0 : .5)) % 1, fy = L ? s.footYL : s.footYR, th = L ? B.thighL : B.thighR;
      foot(pp, p.duty, p.reach, lerp(.1, .2 + p.speed * .012, run) * (1 - lo * .35), run); const drop = hipY - .12 + 0;
      let f = F.f * g + idle * (L ? .035 : -.045), up = F.up * g, a = F.a * g;
      const bz = crouch * .22; leg(0, 0, 0, f + bz, drop - up - fy * (1 - air) * (1 - jet), a, hx, LA);
      // havada: bir diz önde; jette: bacaklar geride sarkar
      const tuck = clamp(p.vy * .12, -.25, .45), swing = Math.sin(t * 2.1 + i * 2.4) * .06;
      LB[0] = air * (L ? .55 + tuck * .5 : .12 + tuck * .5) + jet * (L ? .1 : -.02) + swing * (air + jet) - hx * .6; LB[1] = -(air * (L ? .95 : .55 + tuck * .4) + jet * (L ? .52 : .34)) + swing; LB[2] = -.22 * air - .5 * jet;
      const q = clamp(air + jet); E[th].set(lerp(LA[0], LB[0], q), 0, (L ? -1 : 1) * (.035 + idle * .035 + q * .05) - h.z); E[th + 1].set(lerp(LA[1], LB[1], q), 0, 0); E[th + 2].set(lerp(LA[2], LB[2], q), 0, (L ? 1 : -1) * (.03 + idle * .03));
    }
    // Gövde ve baş: basınçlı giysi sert, küçük açılar
    E[B.chest].set(-hx * .25 - g * lerp(.015, .07, run) + idle * .012 * br - s.scan * .02 - s.wrist * .05, -h.y * 1.9 + s.scan * -.12, -h.z * 1.3);
    if (s.still > 2.5 && t > s.lookT) { s.lookT = t + 2.2 + Math.random() * 3; s.lookX = (Math.random() - .5) * 1.1; } else if (s.still < 2.5) s.lookX = clamp(p.look, -.75, .75);
    s.lookY = D(s.lookY, s.wrist > .3 ? .45 : s.lookX, 3); E[B.head].set(-hx * .6 + clamp(p.lookP, -.3, .35) * .5 - s.wrist * .42, s.lookY, 0);
    // Kollar
    for (let i = 0; i < 2; i++) {
      const L = i === 0, sg = L ? -1 : 1, a = L ? B.armL : B.armR, sw = Math.sin(w + (L ? Math.PI : 0) + 1.5708 - .25) * g; // karşı bacakla
      const amp = lerp(.36, .62, run) * (1 - lo * .55), e0 = lerp(.38, 1.12, run) * g * (1 - lo * .25) + idle * .3 + lo * g * .2;
      let ax = -sw * -amp + g * .06 + idle * .06 + idle * .015 * br + g * lo * .12, az = .2 + idle * .015 * br + run * .05 + lo * g * .24, el = e0 + Math.max(0, sw) * g * .3, ay = 0;
      const wav = Math.sin(t * 2.6 + i * 1.7);
      ax = lerp(ax, .35 + wav * .1 - p.vy * .05, air); az = lerp(az, .78 + clamp(-p.vy * .05, 0, .35) + wav * .08, air); el = lerp(el, .55, air);
      ax = lerp(ax, .12 + wav * .05, jet); az = lerp(az, .46 + wav * .05, jet); el = lerp(el, .72, jet);
      ax += crouch * 1.3; el += crouch * 1.6;
      if (L) { const q = s.wrist; ax = lerp(ax, .75, q); az = lerp(az, .1, q); el = lerp(el, 1.45, q); ay = -.85 * q; } else { const q = clamp(s.scan); ax = lerp(ax, 1.32 + p.lookP * .5, q); az = lerp(az, .02, q); el = lerp(el, .2, q); }
      E[a].set(ax, ay, sg * az); E[a + 1].set(el, 0, sg * -.06); E[a + 2].set(.06 + (L ? s.wrist * .1 : 0), 0, 0);
    }
    for (let i = 0; i < bones.length; i++) { const e = E[i]; bones[i].rotation.set(e.x, e.y, e.z); }
    const bs = 1 + .006 * br * (1 + run); bones[B.chest].scale.set(bs, 1, bs); bones[B.head].scale.set(1 / bs, 1, 1 / bs);
  }
  return { object, mesh, bones, B, state: s, update, impact(v) { s.crouchV += clamp(v * .75, 0, 5.5); }, snap() { first = true; }, tris: geo.index.count / 3,
    dispose() { geo.dispose(); mat.dispose(); mesh.skeleton.dispose(); } };
}
