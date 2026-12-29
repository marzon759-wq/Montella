// Uzaydan görünen gezegenler: pişirilmiş küp haritalar + uzaklığa bağlı ayrıntı + analitik saçılmalı atmosfer.
import * as THREE from 'three';
import { bakeMaterials } from './planets-bake.js';
import { makeMask } from './planets-masks.js';
import { ROCK, EARTH, GAS, SHELL, RING, PLUME, VS } from './planets-shaders.js';
import { rng, clamp } from '../core/util.js';

// Cisim başına görünüm. front: kameraya dönük başlangıç boylamı; det: [eğim, albedo, krater]; sh: gezegen parıltısı
const V3 = (x, y, z) => new THREE.Vector3(x, y, z), V4 = (x, y, z, w) => new THREE.Vector4(x, y, z, w);
const NOATM = null;
const LOOK = {
  mercury: { fam: 'rock', front: 20, bump: 2.1, det: [.22, .16, 1], rock: [.55, 0, 1.4, 0], sun: 1.45 },
  moon: { fam: 'rock', front: 0, bump: 2.3, det: [.2, .14, 1], rock: [.6, 0, 1.5, 0], sun: 1.2 },
  mars: { fam: 'rock', lean: 2, front: -72, bump: 1.7, det: [.2, .16, .35], rock: [.12, 0, 1.5, .4], sun: 1.55, atm: { H: .0085, top: .055, beta: [.30, .21, .16], ext: [.18, .26, .42], mie: [.32, .24, .2], g: .72, lay: [.03, .007, .05], layc: [.5, .6, .8] } },
  io: { fam: 'rock', front: -10, bump: 1.5, det: [.16, .14, 0], rock: [.3, .04, 1.3, .3], sun: 1.1, plume: 2 },
  europa: { fam: 'rock', front: 40, bump: 1.6, det: [.17, .1, .1], rock: [.3, .16, 1.3, 1], sun: 1.0, },
  enceladus: { fam: 'rock', lean: 3.3, tilt: 14, front: 0, bump: 1.6, det: [.18, .06, .4], rock: [.25, .2, 1.3, .7], sun: 0.9, plume: 1 },
  pluto: { fam: 'rock', lean: .62, tilt: 12, front: -6, bump: 1.7, det: [.18, .12, .3], rock: [.3, .05, 1.4, .3], sun: 1.15, atm: { H: .012, top: .08, beta: [.012, .018, .034], ext: [.012, .018, .03], mie: [.03, .05, .095], g: .8, lay: [.035, .004, .03], layc: [.25, .45, .9] } },
  trappist1b: { fam: 'rock', front: 0, bump: 1.5, det: [.26, .2, .1], rock: [.15, .1, 1.3, .8], sun: 1.8 },
  earth: { fam: 'earth', lean: 1.5, front: -28, bump: 1.5, det: [.2, .14, 0], ear: [1, 1.9, 1], sun: 1.9, atm: { H: .0095, top: .062, beta: [.16, .39, .98], ext: [.075, .175, .43], mie: [.07, .07, .07], g: .78, aur: [.93, .014, .8, .012], aurc: [.1, 1, .4] } },
  trappist1e: { fam: 'earth', front: 0, bump: 1.5, det: [.2, .14, 0], ear: [.0, 0, 1], sun: 2.0, atm: { H: .011, top: .07, beta: [.30, .27, .42], ext: [.10, .17, .34], mie: [.10, .08, .07], g: .74, aur: [.88, .02, .8, .014], aurc: [.2, .9, .7] } },
  venus: { fam: 'gas', front: 0, bump: 1.4, det: [.02, .5, 0], gas: [.05, 2, .9, .02], sun: 1.2, haze: 0xf4dcae, atm: { H: .011, top: .066, beta: [.34, .30, .22], ext: [.10, .15, .3], mie: [.4, .34, .22], g: .7, lay: [.036, .006, .10], layc: [.8, .72, .55] }, flash: .5 },
  titan: { fam: 'gas', front: 0, bump: .8, det: [.004, .3, 0], gas: [.02, 2, .4, .012], sun: 1.45, haze: 0xc98a34, atm: { H: .02, top: .15, beta: [.5, .27, .075], ext: [.2, .32, .62], mie: [.34, .2, .07], g: .6, lay: [.092, .007, .11], layc: [.32, .42, 1.1] } },
  jupiter: { fam: 'gas', front: 0, bump: 1.3, det: [.022, 1, 0], gas: [.045, 17, .9, .05], sun: 1.35, obl: .935, haze: 0xb79a78, flash: 2.4, transit: true, atm: { H: .0042, top: .026, beta: [.17, .17, .2], ext: [.09, .13, .22], mie: [.18, .15, .1], g: .65, aur: [.955, .009, 2.2, .006], aurc: [.35, .4, 1.1] } },
  saturn: { fam: 'gas', front: 0, bump: 1, det: [.012, .8, 0], gas: [.05, 14, .8, .03], sun: 1.35, obl: .902, haze: 0xc8aa74, atm: { H: .005, top: .03, beta: [.2, .18, .15], ext: [.08, .12, .2], mie: [.18, .15, .1], g: .65, aur: [.965, .008, 1.6, .007], aurc: [.5, .35, 1] } },
  uranus: { fam: 'gas', front: 0, bump: .8, det: [.008, .6, 0], gas: [.03, 9, .6, .015], sun: 1.15, obl: .977, haze: 0x8fd0d8, atm: { H: .006, top: .036, beta: [.13, .26, .32], ext: [.12, .08, .06], mie: [.08, .13, .15], g: .6 } },
  neptune: { fam: 'gas', lean: 2.9, front: 10, bump: 1.3, det: [.014, .9, 0], gas: [.06, 8, .9, .035], sun: 1.45, obl: .983, haze: 0x3f74d8, atm: { H: .006, top: .036, beta: [.09, .2, .5], ext: [.12, .1, .07], mie: [.06, .1, .2], g: .65 } },
  hd189733b: { fam: 'gas', front: 0, bump: 1.4, det: [.022, 1, 0], gas: [.09, 9, .9, .05], sun: 2.5, haze: 0x2c62d0, flash: 1.6, hot: [.16, .45], plume: 3, atm: { H: .009, top: .055, beta: [.05, .12, .40], ext: [.08, .11, .20], mie: [.07, .08, .14], g: .7 } },
};
const STAR = { sun: [1, .97, .92], trappist1: [1, .8, .66], hd189733: [1, .84, .66] };

// Satürn'ün gerçek halka bölgeleri / Uranüs'ün ince halkaları (gezegen yarıçapı biriminde): r=optik kalınlık/3, g=parlaklık, b=toz
function ringTexture(id, r0, r1) {
  const N = 4096, d = new Uint8Array(N * 4), R = rng(id === 'saturn' ? 77 : 5);
  const wav = [...Array(60)].map((_, i) => [18 * Math.pow(1.105, i) * (0.9 + R() * .2), R() * 6.28, .5 + R()]), nz = (r, a, b) => { let s = 0, n = 0; for (let i = a; i < b; i++) { s += Math.sin(r * wav[i][0] + wav[i][1]) * wav[i][2]; n += .6; } return s / Math.sqrt(n); };
  const st = (a, b, x) => { x = clamp((x - a) / (b - a)); return x * x * (3 - 2 * x); }, line = (r, c, w) => Math.exp(-(((r - c) / w) ** 2));
  const ur = [[1.637, .0009, .5], [1.652, .0009, .45], [1.666, .0009, .5], [1.75, .0016, .7], [1.786, .0016, .75], [1.834, .0008, .5], [1.863, .001, .6], [1.89, .0013, .8], [1.957, .0007, .35], [1.993, .0042, 2.4]];
  for (let i = 0; i < N; i++) {
    const r = r0 + (r1 - r0) * (i + .5) / N; let t = 0, g = .5, b = 0;
    if (id === 'saturn') {
      const c = st(1.24, 1.26, r) * (1 - st(1.52, 1.53, r)), B = st(1.522, 1.532, r) * (1 - st(1.949, 1.951, r)), cd = st(1.951, 1.953, r) * (1 - st(2.022, 2.027, r)), A = st(2.023, 2.029, r) * (1 - st(2.267, 2.2695, r));
      const lo = nz(r, 0, 26), mid = nz(r, 14, 44), hi = nz(r, 34, 60);
      t = c * (.07 + .07 * st(1.26, 1.52, r) + .05 * Math.max(0, mid) + .28 * (line(r, 1.29, .0022) + line(r, 1.45, .003) + line(r, 1.494, .0025) + line(r, 1.4, .0018)));
      const bi = st(1.53, 1.66, r); t += B * Math.max(.25, .75 + 1.15 * bi + .5 * mid * (1.15 - bi * .5) + .35 * hi + .3 * lo - .35 * line(r, 1.6, .02));
      t += cd * Math.max(.015, .07 + .045 * mid + .16 * (line(r, 1.9855, .004) + line(r, 1.964, .002) + line(r, 2.008, .003)) - .06 * line(r, 1.957, .003));
      t += A * Math.max(.1, .55 + .22 * line(r, 2.035, .02) + .1 * hi + .09 * mid - .06 * st(2.1, 2.2, r)) * (1 - .98 * line(r, 2.2145, .0024)) * (1 - .95 * line(r, 2.2645, .0007));
      g = c * (.12 + .12 * mid) + B * (.5 + .4 * bi + .2 * mid + .16 * lo + .12 * hi) + cd * (.25 + .1 * mid) + A * (.5 + .1 * mid + .1 * lo); b = c * .5 + cd * .8 + A * .15 + .6 * line(r, 2.2145, .003);
    } else { for (const [c, w, a] of ur) t += a * line(r, c, w * 1.5); g = .4; b = .35 * st(1.6, 1.66, r) * (1 - st(1.97, 2, r)) * (.6 + .4 * nz(r, 10, 40)); }
    d[i * 4] = clamp(t / 3) * 255; d[i * 4 + 1] = clamp(g) * 255; d[i * 4 + 2] = clamp(b) * 255; d[i * 4 + 3] = 255;
  }
  const t = new THREE.DataTexture(d, N, 1, THREE.RGBAFormat); t.generateMipmaps = true; t.minFilter = THREE.LinearMipmapLinearFilter; t.magFilter = THREE.LinearFilter; t.needsUpdate = true; return t;
}

const D = Math.PI / 180, UP = V3(0, 1, 0);

export function createPlanets(ctx, system) {
  const group = new THREE.Group(), bodies = [], items = [], r = ctx.renderer, q = ctx.quality.detail, trash = [];
  const keep = (o) => (trash.push(o), o);
  const geo = [[20, 14], [96, 64], q ? [224, 140] : [160, 100]].map(([a, b]) => keep(new THREE.SphereGeometry(1, a, b)));
  const shellGeo = keep(new THREE.SphereGeometry(1, 64, 40));
  const white = keep(new THREE.WebGLCubeRenderTarget(1)).texture; // pişmeden önceki boş küp
  const HI = [384, 512, 768][q], LO = [64, 96, 128][q], TILE = [128, 192, 256][q];
  const starC = STAR[system.star] || [1, 1, 1], starR = ctx.BODIES[system.star].radius;
  const defs = (o) => ({ ASTEPS: [6, 8, 12][q], DOCT: [3, 5, 7][q], DLAC: ['2.9', '2.4', '2.1'][q], COCT: [2, 3, 4][q], CLEV: [1, 2, 3][q], ...o });

  for (const id of system.bodies) {
    const def = ctx.BODIES[id]; if (def.kind !== 'rocky' && def.kind !== 'gas') continue;
    const k = LOOK[id] || LOOK.mercury, node = new THREE.Group(), spin = new THREE.Group(); node.position.set(...def.pos); node.name = id; node.add(spin);
    const obl = k.obl || 1; spin.scale.set(def.radius, def.radius * obl, def.radius);
    // Yönelim: eksen, yıldıza göre ışığın iyi düştüğü tarafa eğik; başlangıç boylamı varış kamerasına bakar
    const toSun = V3(-def.pos[0], -def.pos[1], -def.pos[2]).normalize(), az = Math.atan2(toSun.x, toSun.z), base = new THREE.Quaternion();
    if (def.spin) {
      const ta = az + (k.lean ?? (id === 'saturn' ? .75 : id === 'uranus' ? .5 : .9)); base.setFromAxisAngle(V3(Math.cos(ta), 0, -Math.sin(ta)), (k.tilt ?? (id === 'venus' ? def.tilt - 180 : def.tilt)) * D);
    }
    const it = { id, def, k, node, spin, base, toSun, ang: 0, lon0: 0, sunO: V3(0, 0, 1), camO: V3(0, 0, 5), lod: -1, level: 0, maps: null, mats: [], inv: new THREE.Matrix4(), size: 0, wait: 0 };
    if (def.spin) { const inv = base.clone().invert(), view = toSun.clone().applyAxisAngle(UP, .62).applyQuaternion(inv); it.lon0 = Math.atan2(view.x, view.z) - (k.front || 0) * D; }
    else it.lon0 = az;
    const pen = clamp(starR / Math.hypot(...def.pos), .012, .4), sunC = new THREE.Color(...starC).multiplyScalar(k.sun);
    const u = it.u = {
      uCam: { value: it.camO }, uSun: { value: it.sunO }, uSunC: { value: sunC }, uTime: { value: 0 }, uPen: { value: pen },
      uA: { value: white }, uB: { value: white }, uReady: { value: 0 }, uBase: { value: new THREE.Color(def.color).multiplyScalar(.8) },
      uDet: { value: V4(100, ...k.det) }, uShC: { value: new THREE.Color(0, 0, 0) }, uShD: { value: V3(0, 1, 0) },
    };
    const dd = {}; const a = k.atm;
    if (a) {
      dd.HAS_ATM = 1; if (a.aur) dd.AURORA = 1;
      const lay = a.lay || [0, 1, 0], mag = V3(.16, 1, .05).normalize();
      Object.assign(u, { uBeta: { value: V3(...a.beta) }, uExt: { value: V3(...a.ext) }, uMie: { value: V3(...a.mie) }, uAtm: { value: V4(a.H, a.top, a.g, 0) }, uLay: { value: V4(...lay, 0) }, uLayC: { value: V3(...(a.layc || [0, 0, 0])) },
        uAur: { value: V4(...(a.aur || [0, 1, 0, 1])) }, uAurC: { value: V3(...(a.aurc || [0, 0, 0])) }, uMag: { value: mag } });
    }
    if (def.rings) {
      dd.RINGS = 1; const R = def.rings, out = id === 'saturn' ? 2.275 : 2.01; u.uRing = { value: keep(ringTexture(id, R.inner, out)) }; u.uRingP = { value: V3(R.inner, out, id === 'saturn' ? 1 : .55) };
    }
    if (k.fam === 'rock') { u.uRock = { value: V4(...k.rock) }; if (k.det[2] > 0) dd.CRATERS = 1; if (q) dd.HSHADOW = q === 2 ? 5 : 3; }
    if (k.fam === 'earth') { u.uEar = { value: V4(0, k.ear[1], k.ear[2], 0) }; dd.LIGHTNING = 1; }
    if (k.fam === 'gas') {
      u.uGas = { value: V4(...k.gas) }; u.uGlow = { value: V4(...(k.hot || [0, 0]), k.flash || 0, 0) }; u.uMoonS = { value: V4(0, 0, 0, 0) }; u.uHaze = { value: new THREE.Color(k.haze) };
      if (k.flash) dd.LIGHTNING = 1; if (k.hot) dd.HOT = 1;
    }
    const mk = (fs, o, d) => { const m = keep(new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader: fs, uniforms: u, defines: defs({ ...dd, ...d }), ...o })); it.mats.push(m); return m; };
    const add = (m, g, s, order) => { const x = new THREE.Mesh(g, m); x.scale.setScalar(s); x.renderOrder = order; x.onBeforeRender = (_r, _s, cam) => sync(it, cam, m); spin.add(x); return x; };
    it.mesh = add(mk({ rock: ROCK, earth: EARTH, gas: GAS }[k.fam]), geo[1], 1, 0);
    const glow = { side: THREE.BackSide, transparent: true, depthWrite: false, blending: THREE.AdditiveBlending };
    if (a) it.shell = add(mk(SHELL, glow, { ASTEPS: [8, 12, 18][q] }), shellGeo, 1, 1);
    // kabuk köşeleri birim kürede; gölgelendirici gerçek konumu istediğinden ölçek geometriye işlenir
    if (a) { it.shell.geometry = keep(shellGeo.clone().scale(...Array(3).fill((1 + a.top) * 1.004))); it.shell.scale.setScalar(1); }
    if (def.rings) { const g = keep(new THREE.RingGeometry(u.uRingP.value.x, u.uRingP.value.y * 1.002, q ? 256 : 160, 2).rotateX(-Math.PI / 2)); u.uTint = { value: new THREE.Color(...(id === 'saturn' ? [1, 1, 1] : [.42, .46, .5])) }; it.ring = add(mk(RING, { side: THREE.DoubleSide, transparent: true, depthWrite: false, premultipliedAlpha: true }), g, 1, 2); }
    if (k.plume) {
      const R = [0, 1.75, 1.3, 0][k.plume]; u.uR = { value: R };
      const g = keep(k.plume === 3 ? new THREE.SphereGeometry(1, 40, 28).scale(2.1, 2.1, 2.75).translate(0, 0, -1.15) : new THREE.SphereGeometry(R * 1.01, 32, 24));
      it.plume = add(mk(PLUME, glow, { PL: k.plume, PSTEPS: k.plume === 3 ? [10, 14, 22][q] : [14, 22, 34][q] }), g, 1, 3);
    }
    group.add(node); items.push(it); bodies.push({ id, def, position: node.position, radius: def.radius, object: node });
  }
  // Uyduların gece yüzüne ana gezegenden, Dünya'ya Ay'dan yansıyan ışık
  for (const it of items) { const p = items.find((x) => x.id === it.def.parent); if (!p) continue; const s = p.def.radius / it.node.position.distanceTo(p.node.position); it.parent = p; it.u.uShC.value.set(p.def.color).multiplyScalar(clamp(s * s * .5, .004, .12)); }

  const qt = new THREE.Quaternion(), v = V3(), m4 = new THREE.Matrix4();
  // Işın hesabı nesne uzayında: kamera ve güneş her çizimden hemen önce dönüştürülür
  function sync(it, cam, m) { it.camO.setFromMatrixPosition(cam.matrixWorld).applyMatrix4(it.inv.copy(it.spin.matrixWorld).invert()); m.uniformsNeedUpdate = true; }
  function orient(it, dt) {
    it.ang += it.def.spin * dt; qt.setFromAxisAngle(UP, it.lon0 + it.ang); it.spin.quaternion.copy(it.base).multiply(qt);
    qt.copy(it.spin.quaternion).invert(); it.sunO.copy(it.toSun).applyQuaternion(qt); it.sunO.y /= it.spin.scale.y / it.spin.scale.x; it.sunO.normalize();
    if (it.parent) { it.u.uShD.value.copy(it.parent.node.position).sub(it.node.position).normalize(); v.copy(it.u.uShD.value).multiplyScalar(-1); const ph = .5 - .5 * v.dot(it.toSun); it.u.uShD.value.applyQuaternion(qt); it.shine = ph; }
    if (it.k.transit) { const a = it.u.uTime.value * .012 - .35; v.set(Math.sin(a) * 2.6, .12 / 1, Math.cos(a) * 2.6); qt.setFromUnitVectors(UP.set(0, 0, 1), it.sunO); v.applyQuaternion(qt); UP.set(0, 1, 0); it.u.uMoonS.value.set(v.x, v.y, v.z, .038); }
  }

  // ---- Pişirme kuyruğu ----
  const bscene = new THREE.Scene(), bcam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1), quad = new THREE.Mesh(keep(new THREE.PlaneGeometry(2, 2))); quad.frustumCulled = false; bscene.add(quad);
  let job = null, bakeMats = null;
  const cubeRT = (size, type) => { const t = new THREE.WebGLCubeRenderTarget(size, { type, depthBuffer: false, generateMipmaps: false, minFilter: THREE.LinearMipmapLinearFilter, magFilter: THREE.LinearFilter, anisotropy: 1 }); return t; };
  function getMats(it) {
    if (bakeMats?.id !== it.id) { freeMats(); const b = bakeMaterials(it.id, it.k.bump); b.id = it.id; b.u.uMask.value = makeMask(it.id); bakeMats = b; }
    return bakeMats;
  }
  function freeMats() { if (bakeMats) { bakeMats.a.dispose(); bakeMats.b.dispose(); bakeMats.u.uMask.value?.dispose(); bakeMats = null; } }
  function begin(it, level) {
    const size = level === 2 ? HI : LO, b = getMats(it);
    job = { it, level, size, tile: Math.min(TILE, size), n: Math.ceil(size / Math.min(TILE, size)), i: 0, pass: 0, A: cubeRT(size, THREE.HalfFloatType), B: cubeRT(size, THREE.UnsignedByteType), wait: 0, ok: false };
    // Derleme takılmasın: tarayıcı destekliyorsa arka planda
    if (r.extensions?.has?.('KHR_parallel_shader_compile') && !b.compiled) { const s = new THREE.Scene(), g = quad.geometry; s.add(new THREE.Mesh(g, b.a), new THREE.Mesh(g, b.b)); const j = job; r.compileAsync(s, bcam).then(() => { j.ok = true; }, () => { j.ok = true; }); } else job.ok = true;
    b.compiled = true;
  }
  function tick() { // bir karo çiz
    const j = job, b = getMats(j.it), rt = j.pass ? j.B : j.A, total = j.n * j.n * 6, face = Math.floor(j.i / (j.n * j.n)), c = j.i % (j.n * j.n), x = c % j.n, y = Math.floor(c / j.n), last = j.i === total - 1;
    b.u.uFace.value = face; b.u.uSize.value.set(j.size, j.size); b.u.uTexel.value = 1.6 / j.size; b.u.uA.value = j.pass ? j.A.texture : null;
    quad.material = j.pass ? b.b : b.a; quad.material.uniformsNeedUpdate = true;
    rt.scissorTest = true; rt.scissor.set(x * j.tile, y * j.tile, j.tile, j.tile); rt.viewport.set(0, 0, j.size, j.size); rt.texture.generateMipmaps = last;
    const old = r.getRenderTarget(), ac = r.autoClear; r.autoClear = false; r.setRenderTarget(rt, face); r.render(bscene, bcam); r.setRenderTarget(old); r.autoClear = ac;
    if (last) { j.i = 0; j.pass++; if (j.pass === 2) finish(j); } else j.i++;
  }
  function finish(j) {
    const it = j.it; j.A.scissorTest = j.B.scissorTest = false; it.maps?.forEach((m) => m.dispose()); it.maps = [j.A, j.B]; it.level = j.level;
    it.u.uA.value = j.A.texture; it.u.uB.value = j.B.texture; it.u.uReady.value = 1; it.u.uDet.value.x = j.size * .3; job = null;
  }
  function pick() {
    let best = null, s = 0; for (const it of items) if (!it.level && (!best || it.size > s)) { best = it; s = it.size; }
    const near = items.reduce((a, b) => (b.size > a.size ? b : a), items[0]);
    if (near && near.level === 1 && near.size > .16) return begin(near, 2); // önce kaba harita, hemen ardından ayrıntılısı
    if (best) return begin(best, 1);
    freeMats();
    // uzaklaşılan cisimlerin büyük haritalarını bırak (aynı anda en çok 2)
    const hi = items.filter((x) => x.level === 2); if (hi.length > 2) { const far = hi.reduce((a, b) => (b.size < a.size ? b : a)); if (far.size < .08) begin(far, 1); }
  }
  let idle = 0;
  function pump(budget) {
    while (budget > 0) {
      if (!job) { if (idle-- > 0) return; pick(); if (!job) { idle = 15; return; } }
      if (!job.ok && job.wait++ < 25) return;
      budget -= job.tile * job.tile * (job.pass ? .5 : 1) * (job.it.k.fam === 'gas' ? 1.5 : 1); tick();
    }
  }
  function measure() { v.setFromMatrixPosition(ctx.camera.matrixWorld); for (const it of items) { const d = Math.max(v.distanceTo(it.node.position), it.def.radius * 1.01); it.size = it.def.radius / d; } }

  function update(dt, t) {
    measure();
    for (const it of items) {
      it.u.uTime.value += dt; orient(it, dt); if (it.shine !== undefined && it.sh0 === undefined) it.sh0 = it.u.uShC.value.clone(); if (it.sh0) it.u.uShC.value.copy(it.sh0).multiplyScalar(it.shine);
      if (it.k.fam === 'earth') it.u.uEar.value.x = it.k.ear[0] * it.u.uTime.value * -.0016;
      const l = it.size > .45 ? 2 : it.size > .02 ? 1 : 0; if (l !== it.lod) { it.lod = l; it.mesh.geometry = geo[l]; }
      if (it.shell) it.shell.visible = it.size > .004; if (it.ring) it.ring.visible = it.size > .0015; if (it.plume) it.plume.visible = it.size > .01;
    }
    pump([26000, 52000, 131072][q]);
  }
  measure(); items.forEach((it) => orient(it, 0));
  return {
    group, bodies, update,
    /** Tüm bekleyen haritaları hemen pişirir (yükleme ekranı / ekran görüntüsü için). */
    bakeNow(id) { const it = items.find((x) => x.id === id); if (job) { job.ok = true; while (job) tick(); } if (it && it.level < 2) { begin(it, 2); job.ok = true; while (job) tick(); } },
    dispose() { if (job) { job.A.dispose(); job.B.dispose(); job = null; } freeMats(); items.forEach((it) => it.maps?.forEach((m) => m.dispose())); trash.forEach((o) => o.dispose()); },
  };
}
