import * as THREE from 'three';
import { clamp, damp, lerp, rng, seedOf, smooth } from '../core/util.js';
import { ATMO, createAtmo, noiseTexture, noiseData, NS } from './sky-atmo.js';
import { bake, renderTo, createSkyBody } from './sky-bodies.js';
import * as S from './sky-shaders.js';

const D2R = Math.PI / 180, DAY = 14 * 60;
// az: gün doğumu yönü (−Z'den sağa derece), inc: gün yayının eğikliği, start: ilk güneş yüksekliği (° ; negatif/90+ = öğleden sonra)
// bodies: {id: [azimut, yükseklik]} gökte sabit duran (kütleçekim kilitli) cisimler
const WORLD = {
  mercury: { az: 12, inc: 8, el: 13, pace: .25 },
  venus: { az: 20, inc: 20, el: 48, pace: .4 },
  earth: { az: -11, inc: 24, el: 15, cover: .50, cirrus: .45, lunar: true },
  moon: { az: 96, inc: 6, el: 24, pace: .22, bodies: { earth: [-3, 21] }, mult: 3.4 },
  mars: { az: 186, inc: -18, el: 156, cirrus: .34 },
  io: { az: 104, inc: 10, el: 27, pace: .5, bodies: { jupiter: [3, 17.5] } },
  europa: { az: -98, inc: 10, el: 22, pace: .4, bodies: { jupiter: [-2, 18] } },
  titan: { az: 62, inc: 12, el: 27, pace: .5, extra: [{ id: 'saturn', size: 9 }], bodies: { saturn: [-6, 24] } },
  enceladus: { az: 112, inc: 10, el: 26, pace: .5, bodies: { saturn: [1, 17] } },
  pluto: { az: -34, inc: 8, el: 9, pace: .4, bodies: { charon: [5, 21] } },
  trappist1b: { az: -7, inc: 4, el: 15, locked: true, extra: [{ id: 'trappist1c', size: 2.6, color: 0xc08868 }], bodies: { trappist1c: [9, 27] } },
  trappist1e: { az: 6, inc: 8, el: 10.5, locked: true, cover: .40, cirrus: .60, bodies: { trappist1d: [-9, 22], trappist1f: [11.5, 28] } },
};
const dirOf = (az, el, o = new THREE.Vector3()) => o.set(Math.sin(az * D2R) * Math.cos(el * D2R), Math.sin(el * D2R), -Math.cos(az * D2R) * Math.cos(el * D2R));
// THREE.Color'a eksik olan ölçekli toplama
class Col extends THREE.Color { addScaledColor(c, k) { this.r += c.r * k; this.g += c.g * k; this.b += c.b * k; return this; } }
const lum = (c) => c.r * .2126 + c.g * .7152 + c.b * .0722;

export function createSky(ctx, env, body) {
  const s = body.surface, u = env.u, det = ctx.quality.detail, R = ctx.renderer, W = WORLD[body.id] || { az: 10, inc: 10, el: 22 }, scene = ctx.scene;
  const group = new THREE.Group(), trash = [], offs = [], col = (h) => new Col(h ?? 0), base = col(s.sunColor).multiplyScalar(s.sunIntensity);
  const keep = (o) => { trash.push(o); return o; }, mode = s.sky, isLut = !!ATMO[mode], atm = isLut ? createAtmo(ATMO[mode], mode === 'reddwarf' ? col(s.sunColor).lerp(col(0xf4e8ff), .5) : col(s.sunColor)) : null;
  const vac = mode === 'vacuum', thin = mode === 'thin', thick = mode === 'thick', airless = vac || thin;
  const tri = keep(new THREE.BufferGeometry()); tri.setAttribute('position', new THREE.BufferAttribute(new Float32Array([-1, -1, 0, 3, -1, 0, -1, 3, 0]), 3));

  // ---- Gün yayı ----
  const rise = dirOf(W.az, 0), side = new THREE.Vector3().crossVectors(rise, new THREE.Vector3(0, 1, 0)), upA = new THREE.Vector3(0, Math.cos(W.inc * D2R), 0).addScaledVector(side, Math.sin(W.inc * D2R)), axis = new THREE.Vector3().crossVectors(rise, upA).normalize();
  const sunAt = (day, o) => { const a = (day - .25) * Math.PI * 2; return o.copy(rise).multiplyScalar(Math.cos(a)).addScaledVector(upA, Math.sin(a)); };
  const start = .25 + W.el / 360; env.dayTime = start; let lastDay = start, seek = null, lockT = 0, lockBase = start;
  const sun = sunAt(start, new THREE.Vector3()), sunA = s.sunSize ? Math.max(s.sunSize * .53 * D2R, .13 * D2R) : 0; // ×2: yarıçap = tam çap/2 × 2

  // ---- Paylaşılan uniform'lar ----
  const V3 = (x = 0, y = 0, z = 0) => ({ value: new THREE.Vector3(x, y, z) }), C3 = () => ({ value: new THREE.Color(0, 0, 0) });
  const U = { uSun: { value: sun }, uDisc: C3(), uTop: { value: col(s.skyTop) }, uHor: { value: col(s.skyHorizon ?? s.fogColor) }, uDustCol: { value: col(s.skyHorizon ?? s.fogColor) }, uAur: C3(), uAir: C3(), uSunA: { value: sunA }, uStarVis: { value: 0 }, uDay: { value: 1 }, uHeat: { value: body.id === 'venus' ? 1.5 : vac ? (s.fogDensity > .0001 ? 1 : 0) : .55 }, uPx: { value: .001 }, uLay: { value: body.id === 'pluto' ? 1.0 : .22 }, uStarM: { value: new THREE.Matrix3() }, uSunH: { value: new THREE.Vector2(0, -1) },
    uL: { value: new THREE.Vector3(0, 1, 0) }, uLCol: C3(), uZen: C3(), uHaz: C3(), uCirCol: C3(), uCov: { value: new THREE.Vector4(W.cover ?? 0, 5.5, 9, W.cirrus ?? 0) }, uOff: { value: new THREE.Vector2(seedOf(body.id) % 97, 13) }, uG: { value: 1 } };
  const add = (geo, fs, uniforms, order, opt = {}, vs = S.SKY_VS) => { const { pts, ...mo } = opt, m = keep(new THREE.ShaderMaterial({ vertexShader: vs, fragmentShader: fs, uniforms, depthWrite: false, ...mo })); const o = pts ? new THREE.Points(geo, m) : new THREE.Mesh(geo, m); o.frustumCulled = false; o.renderOrder = order; group.add(o); return o; };
  const premul = { transparent: true, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneMinusSrcAlphaFactor };
  U.tNoise = { value: keep(noiseTexture()) };
  const sysSky = ctx.state.systemId === 'trappist' || /^trappist/.test(body.id) ? { tint: 0x8a2a30, seed: 7.3 } : { tint: 0x1c2a50, seed: 2.1 };
  U.tMilky = { value: keep(bake(R, S.MILKY_FS, det ? 2048 : 1024, det ? 1024 : 512, { uTint: { value: col(sysSky.tint) }, uSeed: { value: sysSky.seed } }, { generateMipmaps: false, minFilter: THREE.LinearFilter })).texture };
  // Gökyüzü tablosu (güneşe göre azimut × yükseklik); güneş kımıldadıkça yenilenir
  let lut = null, lutScene, lutMat, lutY = 9;
  if (isLut) {
    lut = keep(new THREE.WebGLRenderTarget(det ? 128 : 96, det ? 96 : 64, { type: THREE.HalfFloatType, depthBuffer: false }));
    lutMat = keep(new THREE.ShaderMaterial({ vertexShader: 'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,0.,1.);}', fragmentShader: S.LUT_FS, uniforms: { ...atm.uniforms, uSunY: { value: 0 } }, defines: { STEPS: det ? 32 : 22 }, depthTest: false, depthWrite: false }));
    lutScene = new THREE.Scene(); const q = new THREE.Mesh(keep(new THREE.PlaneGeometry(2, 2)), lutMat); q.frustumCulled = false; lutScene.add(q); U.tLut = { value: lut.texture };
  }
  const defs = isLut ? { LUT: 1 } : { [mode === 'thick' ? 'THICK' : thin ? 'THIN' : 'VACUUM']: 1 }; if (s.sunSize > 3) defs.BIGSUN = 1;
  // Kubbe opak listenin EN SONUNDA, en uzak derinlikte çizilir: arazi örttüğü pikseller bedava
  add(tri, S.DOME_FS, { ...u, ...U }, 1000, { defines: defs });
  // Yıldızlar
  const hazeTint = body.id === 'earth' ? new THREE.Color(.8, .93, 1.22) : new THREE.Color(1, 1, 1); // uzak dağlar yeşile değil maviye çalsın
  let starU = null;
  if (!thick) {
    const n = [1500, 2600, 4200][det], r = rng(seedOf(ctx.state.systemId || 'sol')), p = new Float32Array(n * 3), a = new Float32Array(n * 4);
    for (let i = 0; i < n; i++) { let z = r() * 2 - 1; if (r() < .35) z = (r() + r() + r() - 1.5) * .32; const f = r() * 6.2832, c = Math.sqrt(1 - z * z); p.set([c * Math.cos(f), z, c * Math.sin(f)], i * 3); const mag = Math.min(9, .16 * Math.pow(r() + .0004, -.62)); a.set([mag, clamp(.62 + (r() - .5) * 1.1), r(), r()], i * 4); }
    const g = keep(new THREE.BufferGeometry()); g.setAttribute('position', new THREE.BufferAttribute(p, 3)); g.setAttribute('aS', new THREE.BufferAttribute(a, 4));
    starU = { uM: U.uStarM, uPxs: { value: 1 }, uTw: { value: airless ? 0 : .5 }, uTime: u.uTime, uVis: { value: 0 }, uAirK: { value: airless ? 0 : 1 } };
    add(g, S.STAR_FS, starU, -99, { ...premul, pts: true }, S.STAR_VS);
  }
  // Gök cisimleri
  const list = [...(s.skyBodies || []), ...(W.extra || [])]; if (W.lunar) list.push({ id: 'moon', size: 1.25 });
  const bodies = list.map((b) => { const o = createSkyBody(ctx, b, b.size * .53 * D2R * .5 * (W.mult || 2)); o.home = dirOf(...(W.bodies?.[b.id] || [25, 35])); o.aim(o.home); o.light = o.u.uLight.value.copy(col(s.sunColor)); group.add(o.mesh); trash.push(o); return o; });
  const main = bodies[0];
  if (isLut && (W.cover || W.cirrus)) { const d = { STEPS: [13, 18, 26][det], MORE: [10, 18, 30][det] }; if (W.cover) d.CUMULUS = 1; add(tri, S.CLOUD_FS, { ...u, ...U }, -97, { ...premul, defines: d }); }
  // Mercek parlaması
  let glare = null, glU = null;
  if (sunA) { glU = { uSun: U.uSun, uCol: C3(), uSize: { value: vac ? .62 : .55 }, uRay: { value: vac ? 1 : .35 }, uIn: { value: 0 } }; glare = add(keep(new THREE.PlaneGeometry(2, 2)), S.GLARE_FS, glU, 900, { ...premul, depthTest: false }, S.GLARE_VS); }

  // ---- Standart malzemeler için ışıklar ----
  const light = new THREE.DirectionalLight(0xffffff, 1), hemi = new THREE.HemisphereLight(0xffffff, 0x444444, 1), oldShadow = R.shadowMap.enabled, oldType = R.shadowMap.type;
  group.add(light, light.target, hemi); const EXT = 40, map = det > 1 ? 2048 : 1024;
  if (det >= 1) { R.shadowMap.enabled = true; R.shadowMap.type = THREE.PCFSoftShadowMap; light.castShadow = true; light.shadow.mapSize.set(map, map); Object.assign(light.shadow.camera, { left: -EXT, right: EXT, top: EXT, bottom: -EXT, near: 1, far: 420 }); light.shadow.bias = -.0004; light.shadow.normalBias = .06; light.shadow.camera.updateProjectionMatrix(); }
  const oldFog = scene.fog, oldBg = scene.background; scene.background = null; const fog = scene.fog = s.fogDensity > 0 ? new THREE.FogExp2(0x000000, s.fogDensity) : null;

  // ---- Işık hesabı ----
  const T = { sun: col(), amb: col(), fog: col(), zen: col(), haz: col(), lcol: col(), cir: col() }, c1 = col(), c2 = col(), c3 = col(), v1 = new THREE.Vector3(), v2 = new THREE.Vector3(), X = new THREE.Vector3(), Y = new THREE.Vector3(), moonDir = new THREE.Vector3(0, -1, 0), night2 = new THREE.Vector3();
  const fogBase = col(s.fogColor), hor = col(s.skyHorizon ?? s.fogColor), ground = col(s.palette[1]), shine = { moon: [0x6f98d8, .20], io: [0xffd2a0, .34], europa: [0xffdcb4, .30], enceladus: [0xffe6bc, .36], pluto: [0xb8c4e0, .13], earth: [0xa8c4ff, .24] }[body.id];
  let night = 0, dayK = 1, ecl = 0, storm = 0, stormGoal = 0, glareVis = 0, cloudHide = 0, probeT = 0, first = true, expo = 1, eclipse = null, paceBoost = 1;
  function solve() {
    const y = sun.y, el = Math.asin(clamp(y, -1, 1)) / D2R, sr = sunA / D2R;
    night = airless ? 1 - smooth(-3.5, 1.5, el + sr * .5) : 1 - smooth(-11, 2, el); if (W.locked) night = airless ? night : 1 - smooth(-12, 0, el);
    const up = smooth(-.35 - sr, .5 + sr * .8, el);
    T.sun.copy(base).multiplyScalar(up);
    if (isLut) {
      const lo = 1 - smooth(1, mode === 'dusty' ? 9 : 17, el), tw = 1 - smooth(-7, .5, el), M = mode === 'dusty';
      TG[0] = lerp(1, .92, tw); TG[1] = lerp(lerp(1, M ? .98 : .88, lo), M ? .85 : .72, tw); TG[2] = lerp(lerp(1, M ? 1.1 : 1.0, lo), M ? 1.25 : 1.4, tw);
      atm.setGain(1 + (M ? .15 : mode === 'reddwarf' ? .15 : .55) * lo + 5.2 * (1 - smooth(-8, 1, el)), ...TG); if (M) atm.setG(1 - smooth(5, 26, el)); // göz karanlığa alışır: uzun, renkli alacakaranlık
      atm.trans(c1, .05, Math.max(y, -.01), .82); T.sun.multiply(c1); atm.trans(c2, 2.2, y + .012, .80);
      T.lcol.copy(base).multiply(c2).multiplyScalar(smooth(-2.6, .3, el) * .42);
      T.lcol.g *= lerp(1, .84, lo); atm.trans(c2, 9, y + .012, .9); T.cir.copy(base).multiply(c2).multiplyScalar(smooth(-5.5, -1.5, el) * .34); T.cir.g *= lerp(1, .74, lo); T.cir.b *= lerp(1, .62, lo);
      atm.probe(T.zen, .82, 0, y); atm.probe(c1, .045, 0, y); atm.probe(c2, .06, -.85, y); atm.probe(c3, .10, .8, y);
      T.fog.copy(c1).multiplyScalar(.55).addScaledColor(c2, .45);
      const L = lum(T.fog), k = mode === 'dusty' ? .25 : .30; c3.multiplyScalar(.5).add(T.fog); T.fog.lerp(c1.copy(fogBase).multiplyScalar(L / Math.max(lum(fogBase), .01)), k * smooth(2, 25, el));
      T.amb.copy(T.zen).multiplyScalar(.52).addScaledColor(c3, .19); T.amb.addScaledColor(c1.copy(ground).multiply(T.sun), .035 * Math.max(y, 0));
      dayK = clamp(lum(T.fog) * 2.2);
    } else {
      dayK = thick ? lerp(.022, 1, smooth(-14, 34, el)) : up;
      if (thick) { T.sun.multiplyScalar(smooth(-2, 28, el) * .85 + .15); T.fog.copy(fogBase).multiplyScalar(dayK * (body.id === 'titan' ? .80 : .62)); T.amb.copy(hor).multiplyScalar(dayK * .42); c1.setRGB(1, .42, .16); T.sun.lerp(c1.multiply(T.sun), 1 - smooth(4, 34, el)); }
      else if (thin) { const k = smooth(-9, 8, el); dayK = lerp(.03, 1, k); T.fog.copy(fogBase).multiplyScalar(dayK); T.amb.copy(hor).multiplyScalar(.16 + .55 * k).addScaledColor(c1.copy(ground).multiply(T.sun), .05 * Math.max(y, 0) + .012); }
      else { T.fog.copy(fogBase).multiplyScalar(lerp(.35, 1, up)); T.amb.copy(ground).multiply(T.sun).multiplyScalar(.018 + .05 * Math.max(y, 0)).addScaledColor(c1.setRGB(.55, .7, 1), .012); }
      T.zen.copy(T.amb);
    }
    // gece tabanı: yıldız + gök ışıması; asla kapkara değil
    const f = airless ? .034 : .042; T.amb.r += f * night * .55; T.amb.g += f * night * .75; T.amb.b += f * night * 1.25;
    if (thick) { T.amb.r += .05 * night; T.amb.g += .018 * night; }
    if (isLut) { const w = mode === 'reddwarf' ? 1.3 : .7; T.fog.r += .0030 * night * w; T.fog.g += .0038 * night; T.fog.b += .0068 * night; T.zen.r += .003 * night; T.zen.g += .0045 * night; T.zen.b += .009 * night; }
    if (storm > .01) { const g = storm * .72; for (const k of ['fog', 'amb', 'zen']) { const L = lum(T[k]) * (k === 'fog' ? .52 : .55); T[k].lerp(c1.setRGB(L * .9, L, L * 1.12), g); } T.sun.multiplyScalar(1 - .82 * storm); T.lcol.multiplyScalar(1 - .5 * storm); }
    if (ecl > 0) { c1.setRGB(.17, .045, .014).multiplyScalar(s.sunIntensity * .75); T.sun.lerp(c1, ecl); c2.setRGB(.060, .018, .008); T.amb.lerp(c2, ecl); }
  }
  const TG = [1, 1, 1], D = { sun: col(), amb: col(), fog: col() };
  function hideByCloud() { // güneşin önündeki kümülüs yoğunluğu (parlama için, GPU örtü eşiğiyle aynı)
    if (!W.cover) return 0; const d = noiseData(), at = (x, y, z) => { const f = (v) => { v = (v - Math.floor(v)) * NS | 0; return v; }; return d[(f(z) * NS + f(y)) * NS + f(x)] / 255; };
    const y = Math.max(sun.y, .02), t = -900 * y + Math.sqrt(810000 * y * y + 1800 * 1.9), x = sun.x * t + U.uOff.value.x, z = sun.z * t + U.uOff.value.y, c = lerp(at(x * .022, z * .022, .37), at(z * .060, x * .060, .71), .38), cv = smooth(.86 - U.uCov.value.x, 1.2 - U.uCov.value.x, c);
    return smooth(.62, .92, at(x * .15, 1.9 * .18, z * .15) * .75 + .35 * cv);
  }
  // Arazi örtmesi: kare başına birkaç ışın örneği
  let occI = 0, occBad = 0, occ = 1; const DIST = Array.from({ length: 30 }, (_, i) => 12 * Math.pow(1.235, i));
  function occlude(cam) { const t = ctx.state.surface?.terrain; if (!t?.heightAt) return; for (let k = 0; k < 5; k++) { const d = DIST[occI], h = cam.y + sun.y * d; if (h < 900 && t.heightAt(cam.x + sun.x * d, cam.z + sun.z * d) > h + sunA * d * .3) occBad++; if (++occI >= DIST.length) { occI = 0; occ = occBad ? 0 : 1; occBad = 0; } } }

  offs.push(ctx.bus.on('event:start', (e) => {
    if (e?.name === 'eclipse' && main && body.id === 'moon' && !eclipse) { eclipse = { t: 0 }; if (sun.y < .2 || env.dayTime > .7) seekTo(.25 + 26 / 360, 5); }
    if (e?.name === 'bluesunset' && mode === 'dusty') seekTo(.75 - 3.2 / 360, 11);
    if (e?.name === 'rain' || (e?.name === 'lightning' && isLut)) stormGoal = Math.max(stormGoal, e.name === 'rain' ? .8 : 1);
  }), ctx.bus.on('event:end', (e) => { if (e?.name === 'rain' || e?.name === 'lightning') stormGoal = 0; }));
  function seekTo(day, sec) { let a = env.dayTime, d = day - a; d -= Math.floor(d); if (d > .985) return; seek = { from: a, d, t: 0, sec: sec + d * 8 }; }

  const cov0 = U.uCov.value.clone(), m4 = new THREE.Matrix4(), qd = new THREE.Quaternion();
  function update(dt, t, camera) {
    // zaman
    if (Math.abs(env.dayTime - lastDay) > 1e-6) { first = true; lockBase = env.dayTime; seek = null; } // dışarıdan ayarlandı
    if (seek) { seek.t += dt; const k = smooth(0, 1, seek.t / seek.sec); env.dayTime = (seek.from + seek.d * k) % 1; paceBoost = .45; if (seek.t >= seek.sec) seek = null; }
    else if (W.locked) { lockT += dt; env.dayTime = lockBase + .0035 * Math.sin(lockT * .012); }
    else if (!eclipse) { const e = Math.asin(clamp(sun.y, -1, 1)) / D2R, p = e < -12 ? 2 : lerp(1, .55, 1 - smooth(14, 34, Math.abs(e))); if (e < -8 || e > 20) paceBoost = 1; env.dayTime = (env.dayTime + dt / DAY * p * (W.pace || 1) * paceBoost) % 1; }
    lastDay = env.dayTime; sunAt(env.dayTime, sun).normalize();
    const cam = camera.position, H = R.pxSize.height || 800;
    U.uPx.value = 2 / (camera.projectionMatrix.elements[5] * H); U.uG.value = clamp(700 / H, .5, 2); v1.set(sun.x, 0, sun.z); if (v1.lengthSq() > 1e-6) { v1.normalize(); U.uSunH.value.set(v1.x, v1.z); }
    // gök küresi gün açısıyla döner
    qd.setFromAxisAngle(axis, (env.dayTime - .25) * Math.PI * 2); m4.makeRotationFromQuaternion(qd.invert()); U.uStarM.value.setFromMatrix4(m4);
    U.uOff.value.x += (env.wind.x * .0011 + .004) * dt; U.uOff.value.y += (env.wind.z * .0011 + .0015) * dt;
    storm = damp(storm, stormGoal, .25, dt); U.uCov.value.set(lerp(cov0.x, .92, storm), lerp(cov0.y, 5, storm), lerp(cov0.z, 7, storm), cov0.w);
    // tutulma: Dünya güneşin önüne kayar (~8 sn giriş, 26 sn tam, 8 sn çıkış)
    if (eclipse) { eclipse.t += dt; const k = smooth(0, 9, eclipse.t) * (1 - smooth(39, 49, eclipse.t)); v2.copy(main.home).lerp(sun, k).normalize(); main.aim(v2); if (eclipse.t > 49) { eclipse = null; main.aim(main.home); } const sep = Math.acos(clamp(main.dir.dot(sun), -1, 1)); ecl = 1 - smooth(main.ang - sunA * 1.1, main.ang + sunA, sep); main.u.uEcl.value = smooth(.55, 1, ecl); }
    else ecl = 0;
    // ışık (seyrek hesap + yumuşatma)
    probeT -= dt; if (first || probeT <= 0 || ecl > 0 || seek) { probeT = .2; solve(); }
    const k = first ? 1 : 1 - Math.exp(-5 * dt), dust = clamp(u.uDust.value);
    D.sun.lerp(T.sun, k); D.amb.lerp(T.amb, k); D.fog.lerp(T.fog, k); U.uZen.value.lerp(T.zen, k); U.uLCol.value.lerp(T.lcol, k); U.uCirCol.value.lerp(T.cir, k);
    const dim = Math.exp(-dust * 2.6), dk = lerp(lum(D.fog), lum(D.amb), .3);
    u.uNight.value = night; u.uAmbient.value.copy(D.amb).lerp(c1.copy(U.uDustCol.value).multiplyScalar(dk * .75), dust * .8);
    u.uFogColor.value.copy(D.fog).multiply(hazeTint).lerp(c1.copy(U.uDustCol.value).multiplyScalar(dk * .82), dust * .85); c2.copy(u.uFogColor.value); u.uFogColor.value.multiplyScalar(1 / (1 - night * .94));
    // gece: yönlü ışık aya / ev sahibi gezegene geçer
    if (W.lunar) { const a = (env.dayTime - .25) * Math.PI * 2 - 200 * D2R; moonDir.copy(rise).multiplyScalar(Math.cos(a)).addScaledVector(upA, Math.sin(a)).addScaledVector(side, .12).normalize(); bodies[0].aim(moonDir); }
    const ny = W.lunar ? moonDir : main ? main.dir : null, elev = Math.asin(clamp(sun.y, -1, 1)) / D2R, nk = shine && ny && !eclipse ? (1 - smooth(-9, -3, elev)) * smooth(.0, .16, ny.y) : 0;
    if (nk > 0) { u.uSunDir.value.copy(ny); u.uSunColor.value.setHex(shine[0]).multiplyScalar(shine[1] * nk * dim); if (isLut) { U.uL.value.copy(ny); U.uLCol.value.copy(u.uSunColor.value).multiplyScalar(.55); } }
    else { u.uSunDir.value.copy(sun); u.uSunColor.value.copy(D.sun).multiplyScalar(dim); U.uL.value.copy(sun); if (U.uL.value.y < .03) { U.uL.value.y = .03; U.uL.value.normalize(); } }
    // kubbe
    const L = Math.max(D.sun.r, D.sun.g, D.sun.b), dayl = clamp(dayK * 1.5);
    if (isLut) {
      if (Math.abs(sun.y - lutY) > .0007 || first) { lutY = sun.y; lutMat.uniforms.uSunY.value = sun.y; renderTo(R, lutScene, lut); }
      atm.trans(c1, .05, Math.max(sun.y, -.02), mode === 'dusty' ? .55 : .8); c3.copy(col0.copy(base).multiplyScalar(1 / s.sunIntensity)).multiply(c1);
      const dk2 = mode === 'reddwarf' ? 5.2 : mode === 'dusty' ? 34 : 46; U.uDisc.value.copy(c3).multiplyScalar(dk2 * dim * (1 - storm * .97)); U.uAur.value.copy(c3).multiplyScalar((mode === 'reddwarf' ? .55 : lerp(2.2, .9, smooth(4, 20, elev))) * smooth(-3, 3, elev) * dim * (1 - storm)); if (mode === 'dusty') U.uAur.value.multiply(col0.setRGB(.32, .82, 1.45).lerp(col1, smooth(5, 25, elev))).multiplyScalar(lerp(1.5, .5, smooth(4, 25, elev)));
      U.uAir.value.setRGB(.0016, .0024, .0052).multiplyScalar(night * (mode === 'reddwarf' ? 1.5 : 1)); if (mode === 'reddwarf') U.uAir.value.r *= 2; U.uHaz.value.copy(U.uAir.value);
    } else {
      U.uDay.value = thick ? dayK * .95 : dayK; c3.copy(base).multiplyScalar(1 / s.sunIntensity);
      if (thick) { U.uDisc.value.copy(c3).multiplyScalar(1.6 * smooth(-4, 16, elev) * dim); U.uAir.value.setRGB(.006, .0024, .0007).multiplyScalar(night); if (body.id === 'venus') U.uAir.value.multiplyScalar(3); }
      else { U.uDisc.value.copy(c3).multiplyScalar((defs.BIGSUN ? 7 : 80) * dim); U.uAur.value.copy(c3).multiplyScalar(dim * (1 - ecl) * (thin ? (defs.BIGSUN ? 1.6 : 1) : defs.BIGSUN ? 1 : 1.2)); U.uAir.value.setRGB(.0007, .0009, .0016); }
    }
    const sv = airless ? lerp(vac ? .55 : .7, 1.15, Math.max(night, ecl)) : Math.pow(clamp(night * 1.25 - .25), 2) * (1 - storm * .9); U.uStarVis.value = sv * (1 - dust) * (airless ? .8 : 1);
    if (starU) { starU.uVis.value = sv * (1 - dust); starU.uPxs.value = clamp(H / 780, .8, 2.4); }
    // cisimler
    for (const b of bodies) {
      b.u.uSun.value.copy(sun); b.u.uSpin.value += b.spinRate * dt; const y = b.dir.y; b.mesh.visible = y > -b.ang * 3 - .02 && dust < .98;
      if (isLut) { atm.trans(b.u.uTrans.value, .05, Math.max(y, 0), .7).multiplyScalar(1 - dust); b.u.uOcc.value = clamp(night * 1.6 - .3) * .96; b.u.uGain.value = b.id === 'moon' ? lerp(.6, .85, night) : lerp(.62, 1.5, night); }
      else if (thick) { b.u.uTrans.value.setRGB(.13, .075, .03).multiplyScalar(lerp(1, .22, Math.max(night, 1 - dayK))); b.u.uHaze.value.copy(U.uHor.value).multiplyScalar(0); b.u.uOcc.value = .06; }
      else b.u.uTrans.value.setRGB(1, 1, 1).multiplyScalar(1 - dust);
    }
    // parlama
    occlude(cam); if (first) { for (let i = 0; i < 12; i++) occlude(cam); cloudHide = hideByCloud(); glareVis = occ; }
    cloudHide = damp(cloudHide, hideByCloud(), 2, dt); glareVis = damp(glareVis, occ, 7, dt);
    if (glare) { const g = glareVis * (1 - cloudHide * .9) * (1 - ecl) * dim * (1 - storm) * smooth(-sunA * 1.2, sunA * 1.5, sun.y); camera.getWorldDirection(v1); glU.uIn.value = g * smooth(.1, .75, v1.dot(sun)); glU.uCol.value.copy(c3).multiplyScalar(vac ? 1.25 * Math.min(1, .45 + s.sunSize * .5) : thick ? .22 : thin ? .8 : mode === 'reddwarf' ? .55 : .9); glare.visible = glU.uIn.value > .003; }
    // sahne ışıkları
    const sc = u.uSunColor.value, mx = Math.max(sc.r, sc.g, sc.b, 1e-4); light.color.copy(sc).multiplyScalar(1 / mx); light.intensity = mx; light.visible = mx > .002;
    const am = u.uAmbient.value, ax = Math.max(am.r, am.g, am.b, 1e-4); hemi.color.copy(am).multiplyScalar(1 / ax); hemi.intensity = ax * 2.8; hemi.groundColor.copy(c1.copy(ground).multiply(sc).multiplyScalar(.10 * Math.max(u.uSunDir.value.y, 0) / ax).addScaledColor(hemi.color, .3));
    const dl = u.uSunDir.value; Y.set(0, 1, 0); X.crossVectors(Y, dl); if (X.lengthSq() < 1e-4) X.set(1, 0, 0); X.normalize(); Y.crossVectors(dl, X);
    const px = 2 * EXT / map, a = Math.round(cam.dot(X) / px) * px, b2 = Math.round(cam.dot(Y) / px) * px, z = cam.dot(dl); // doku karesine oturt
    light.target.position.set(0, 0, 0).addScaledVector(X, a).addScaledVector(Y, b2).addScaledVector(dl, z); light.position.copy(light.target.position).addScaledVector(dl, 200);
    if (fog) { fog.color.copy(c2.addScaledColor(u.uFogColor.value, Math.min(u.uFlash.value, 2))); fog.density = u.uFogDensity.value * (1 + dust * 14) * .8; }
    // pozlama
    const goal = airless ? lerp(1, 1.5, night) * lerp(1, 1.25, ecl) : thick ? lerp(1, 1.5, night) : lerp(1, 1.7, night) * lerp(1, 1.12, storm); expo = first ? goal : damp(expo, goal, 1.2, dt); ctx.fx.exposure = expo; first = false;
  }
  const col0 = col(), col1 = col(0xffffff);
  update(0, 0, ctx.camera); first = true;
  return { group, sun: light, hemi, bodies, uniforms: U, get night() { return night; }, seekTo, update,
    dispose() { offs.forEach((f) => f()); trash.forEach((o) => o.dispose()); light.dispose(); hemi.dispose(); R.shadowMap.enabled = oldShadow; R.shadowMap.type = oldType; ctx.fx.exposure = 1; if (scene.fog === fog) scene.fog = oldFog; scene.background = oldBg; } };
}
