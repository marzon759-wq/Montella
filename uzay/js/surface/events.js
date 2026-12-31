import * as THREE from 'three';
import { clamp, damp, lerp, smooth, rng, seedOf } from '../core/util.js';
import { createFx } from './events-fx.js';
import { createVolume } from './events-vol.js';

// Yüzey dünyalarının doğal olayları: yönetmen (zamanlama) + olay tanımları. Görseller events-fx / events-vol içinde, GPU'da canlanır.
const TAU = Math.PI * 2;
const CONES = { // uzaklık, taban yarıçapı, yükseklik, fıskiye yüksekliği
  venus: { d: 700, R: 400, H: 190, jet: 170 }, io: { d: 1900, R: 950, H: 330, jet: 420 }, trappist1b: { d: 1250, R: 640, H: 290, jet: 330 },
  titan: { d: 560, R: 330, H: 120, jet: 90, ice: 1 }, pluto: { d: 1100, R: 700, H: 250, jet: 260, ice: 1 },
};

export function createEvents(ctx, env, body, terrain) {
  const S = body.surface, list = S.events || [], id = body.id, has = (n) => list.includes(n), g = body.gravity, U = env.u, bus = ctx.bus;
  const fx = createFx(ctx, env, body, terrain), group = fx.group, detail = fx.detail, R = rng(seedOf(id) ^ (Math.random() * 1e9 | 0));
  const rr = (a, b) => a + (b - a) * R(), pal = S.palette.map((c) => new THREE.Color(c)), air = S.pressure > .001;
  const player = new THREE.Vector3(), fwd = new THREE.Vector3(0, 0, -1), base = env.wind.clone(), active = [], run = [], v0 = new THREE.Vector3();
  const windDir = new THREE.Vector2(base.x || 1, base.z || .3).normalize();
  let T = 0, flash = 0, gust = 0, wake = 0, dustT = 0, heatT = 0, shakeT = 0, next = rr(10, 20), last = '', compiled = false, hazard = null;
  const timers = [], later = (s, f) => timers.push({ t: T + s, f });
  const hz = { type: '', level: 0 }, addHz = (type, level) => { if (level > hz.level) { hz.type = type; hz.level = Math.min(1, level); } };
  const env01 = (s, a, b) => smooth(0, a, s.age) * (1 - smooth(s.dur - b, s.dur, s.age));
  const doFlash = (k) => { flash = Math.max(flash, k); };
  const sunUp = () => clamp(U.uSunDir.value.y * 4 + .4);

  // Olayın görülebileceği yer: kameranın önünde, arada tepe yok
  function site(d0, d1, top = 60, spread = 1.1, dir = fwd, n = 14) {
    let best = null, bs = -1e9; const yaw = Math.atan2(dir.x, dir.z), ey = fx.hAt(player.x, player.z) + 2;
    for (let i = 0; i < n; i++) {
      const o = (R() + R() - 1) * spread, a = yaw + o, d = rr(d0, d1), x = player.x + Math.sin(a) * d, z = player.z + Math.cos(a) * d, y = terrain.heightAt(x, z); let el = -9;
      for (let k = 1; k < 8; k++) { const q = d * k / 8; el = Math.max(el, (terrain.heightAt(player.x + Math.sin(a) * q, player.z + Math.cos(a) * q) - ey) / q); }
      const wet = terrain.liquidAt?.(x, z) > y ? .15 : 0, s = Math.min((y + top - ey) / d - el, .5) - Math.abs(o) * .12 - wet - Math.max(0, el - (y - ey) / d) * .8;
      if (s > bs) { bs = s; best = { x, y: Math.max(y, terrain.liquidAt?.(x, z) ?? -1e9), z, d }; }
    }
    return best;
  }

  // ---- Havuz: yalnızca bu dünyanın kullandıkları kurulur ----
  const glows = fx.glows(), P = {};
  const wx = ['rain', 'acidrain', 'methanerain', 'nitrogensnow', 'duststorm'].some(has) ? P.wx = fx.weather() : null;
  const amb = P.amb = ['mercury', 'moon'].includes(id) ? null : fx.weather([260, 600, 1200][detail]);
  const hop = ['rain', 'methanerain', 'moonquake', 'solarflare', 'meteor'].some(has) ? P.hop = fx.hopper([450, 1100, 2200][detail]) : null;
  const motes = ['earth', 'trappist1e'].includes(id) ? P.motes = fx.hopper([120, 260, 420][detail]) : null;
  const sand = id === 'mars' ? P.sand = fx.ribbons() : null;
  const bolts = has('lightning') || has('volcano') && air || has('duststorm') ? [fx.bolt(), fx.bolt()] : null;
  const rocks = has('moonquake') ? P.rocks = fx.rocks() : null;
  const met = has('meteor') && (air || id === 'mars') ? P.met = fx.meteors() : null;
  const impacts = has('meteor') && id !== 'earth', ej = impacts ? P.ej = fx.fountain([1500, 3600, 7500][detail]) : null, puff = impacts ? P.puff = fx.fountain([36, 70, 120][detail], true) : null;
  const crater = impacts ? P.crater = fx.decal() : null;
  const aur = has('aurora') ? P.aur = fx.aurora() : null;
  const wall = has('duststorm') ? P.wall = fx.wall() : null, veil = has('duststorm') || has('rain') || has('methanerain') || has('acidrain') ? P.veil = fx.veil() : null;
  const devil = has('dustdevil') ? P.devil = createVolume(fx, 'devil') : null, shade = devil ? P.shade = fx.shadow() : null;
  const birds = id === 'earth' ? P.birds = fx.birds() : null;
  const jets = has('geyser') ? P.jets = fx.jets(8) : null, spray = jets ? P.spray = fx.fountain([900, 2400, 5000][detail]) : null, mist = jets ? P.mist = fx.fountain([44, 70, 120][detail], true) : null, frost = jets ? P.frost = fx.decal() : null;
  const cc = CONES[id], K = {}; // koni ve ona bağlı parçalar
  if (cc && (has('volcano') || has('cryovolcano'))) {
    const s = site(cc.d * .92, cc.d * 1.12, cc.H, .5); K.cone = P.cone = fx.cone(s.x, s.z, cc.R, cc.H, cc.ice); K.v = K.cone.vent; K.lava = P.lava = fx.fountain([800, 2000, 4200][detail]);
    if (!cc.ice && id !== 'io') K.ash = P.ash = createVolume(fx, 'ash'); else if (cc.ice) K.puff = P.kpuff = fx.fountain([30, 60, 100][detail], true);
    K.pos = K.v.clone();
  }
  const umb = has('plume') ? P.umb = createVolume(fx, 'umbrella') : null;

  const tint = (m, c, k = 1, key = 'uCol') => (m.u || m)[key].value.copy(c).multiplyScalar(k);
  // ---- Sabit ayarlar ----
  if (sand) { tint(sand, pal[2], .9); sand.u.uW.value.copy(windDir); }
  if (amb) {
    const a = amb.u, set = (box, v, p, q, col, emi) => { a.uBox.value.set(...box); a.uVel.value.set(...v); a.uP.value.set(...p); a.uQ.value.set(...q); a.uCol.value.setHex(col); a.uEmi.value.setRGB(...(emi || [0, 0, 0])); };
    const A = { // genişlik, çizgi, dalgalanma, parıltı | saçma, örtme, -, titreşim
      mars: () => set([36, 14, 36], [base.x, -.15, base.z], [.006, 0, .5, 0], [2.4, 1, 0, 0], S.palette[2]),
      venus: () => set([34, 20, 34], [1, -.35, .4], [.014, 0, .7, 0], [.6, .8, 0, 1], 0x40281a, [1.5, .28, .03]),
      trappist1b: () => set([44, 26, 44], [1.2, 1.1, .5], [.016, 0, 1.3, 0], [.5, .4, 0, 1], 0x30201c, [5, 1.1, .12]),
      enceladus: () => set([34, 18, 34], [.05, -.07, .03], [.007, 0, .3, 2.5], [2.2, .6, 0, 0], 0xf4faff),
      europa: () => set([34, 18, 34], [.02, -.05, .03], [.006, 0, .2, 1.8], [1.6, .6, 0, 0], 0xf0f4fa),
      earth: () => set([30, 12, 30], [.7, -.03, .25], [.008, 0, .7, .06], [2.4, .7, .85, 0], 0xc8b070),
      titan: () => set([34, 18, 34], [.35, -.12, .15], [.012, 0, .4, 0], [1.2, 1, 0, 0], 0x9a6a38),
      io: () => set([40, 20, 40], [.05, -.3, .03], [.009, 0, .2, .8], [1.6, .8, 0, 0], 0xf4eeb0),
      pluto: () => set([34, 18, 34], [.15, -.06, .06], [.007, 0, .3, 2], [2, .6, 0, 0], 0xf0f4ff),
      trappist1e: () => set([32, 14, 32], [.8, .05, .3], [.012, 0, .9, .4], [2.4, .8, 0, 0], 0xffc8b0),
    }; A[id]?.(); a.uK.value = 0;
  }
  if (motes) { const m = motes.u; m.uM.value = 2; m.uLife.value = 7; m.uR.value = 24; m.uHi.value = 2.4; m.uCover.value = .3; if (id === 'earth') { m.uCol.value.setRGB(0, 0, 0); m.uEmi.value.setRGB(5, 7, .9); } else { m.uCol.value.setRGB(0, 0, 0); m.uEmi.value.setRGB(.5, 2.8, 4.2); } }
  if (umb) { const d = 7200, s = site(d, d + 300, 2500, .9), u = umb.u; K.up = s; u.uCol.value.setRGB(.86, .84, .72); u.uSig.value = .00075; umb.placeAt = (h) => { const r = h * .92, y = Math.min(s.y, player.y) - h * .06; u.uBase.value.set(s.x, y, s.z); u.uH.value = h; u.uR.value = r; umb.box(s.x, y, s.z, r * 1.02, h * 1.08); }; umb.placeAt(1100); u.uGrow.value = .5; }
  if (jets) { // "kaplan çizgisi": uzaktaki çatlak boyunca dizili fıskiyeler
    const c = site(700, 1100, 400, .7), a = Math.atan2(c.x - player.x, c.z - player.z) + 1.15 * (R() < .5 ? 1 : -1), k = g < .5 ? 1 : .55;
    for (let i = 1; i < 8; i++) { const q = (i - 4) * 330 + rr(-90, 90), x = c.x + Math.sin(a) * q, z = c.z + Math.cos(a) * q; jets.put(i, x, terrain.heightAt(x, z) - 4, z, rr(800, 2100) * k, rr(-.16, .16), rr(-.16, .16), rr(170, 330) * k, R() * .8); }
    jets.put(0, 0, -999, 0, 0, 0, 0, 1, 0); tint(jets, pal[2], 1); tint(spray, pal[2], 1.1); tint(mist, pal[2], .8); frost.u.uM.value = 2; tint(frost, pal[2], 2.4);
  }
  if (K.cone) {
    const L = K.lava.u; L.uOrg.value.copy(K.v); L.uFl.value.set(K.cone.ventR, cc.H / cc.R * 1.35, 1, K.v.y + 2);
    if (cc.ice) { L.uHot.value = 0; L.uCol.value.setHex(id === 'titan' ? 0xcaa882 : 0xe8eef6); L.uFl.value.z = 0; tint(K.puff, L.uCol.value, id === 'titan' ? 2.2 : .9); } else { L.uHot.value = 1; L.uCov.value = .15; L.uCol.value.setRGB(.05, .04, .035); }
    const v = Math.sqrt(2 * g * cc.jet), t = 2 * v / g; L.uV.value.set(v * .45, v, .17, g); L.uL.value.set(t * .8, t * 1.25, 1e6, 0); L.uPu.value = .45; L.uS.value.set(cc.d * .0022, 0, cc.ice ? .03 : .11, t * .55);
    if (K.ash) { const a = K.ash.u; a.uBase.value.copy(K.v); a.uH.value = id === 'venus' ? 620 : 1150; a.uR.value = id === 'venus' ? 150 : 250; a.uLean.value.copy(windDir).multiplyScalar(.28); a.uCol.value.setRGB(.17, .135, .115); a.uSig.value = .024; a.uShL.value = a.uR.value * .3; a.uHotP.value.set(5, 1.1, .12, a.uR.value * .4); a.uRise.value = 26; const H = a.uH.value, r = a.uR.value * 2.6; K.ash.box(K.v.x + windDir.x * H * .14, K.v.y, K.v.z + windDir.y * H * .14, r, H * 1.05, H * .1); }
  }

  // ---- Yıldırım ----
  let bi = 0; const strokes = [null, null], cloudH = id === 'venus' ? 620 : id === 'titan' ? 800 : 1150;
  function strike(x0, y0, z0, x1, y1, z1, o = {}) {
    const i = bi++ % 2, b = bolts[i], n = 2 + (R() * 4 | 0), st = []; let t = T;
    b.build(x0, y0, z0, x1, y1, z1, o.w || 1.3, o.branches ?? [6, 9, 12][detail], o.wild || .26); b.u.uCol.value.setRGB(...(o.col || [.5, .6, 1.1]));
    for (let k = 0; k < n; k++) { st.push([t, k ? rr(.4, .95) : 1]); t += rr(.045, .13); }
    const d = Math.hypot(x1 - player.x, z1 - player.z); strokes[i] = { st, end: t + .5, t0: T, x: x0, y: lerp(y0, y1, .12), z: z0, gx: x1, gy: y1, gz: z1, d, power: o.power ?? 1, col: b.u.uCol.value, size: o.glow || Math.hypot(x1 - x0, y1 - y0) * .9 };
    bus.emit('lightning', { distance: d, power: clamp((o.power ?? 1) * (1.1 - d / 6000), .15, 1) });
  }
  function skyBolt(d0 = 500, d1 = 3600) { const s = site(d0, d1, cloudH, 1.0, fwd, 5), c = id === 'venus' ? [1.2, .75, .5] : id === 'titan' ? [1.1, .7, .75] : id === 'trappist1e' ? [1, .55, .9] : [.5, .62, 1.15]; const y = s.y + cloudH * rr(.9, 1.15); strike(s.x + rr(-.3, .3) * cloudH, y, s.z + rr(-.3, .3) * cloudH, s.x, s.y - 2, s.z, { col: c, w: .9 + s.d * .0007 }); }
  function updateBolts() {
    for (let i = 0; i < 2; i++) {
      const s = strokes[i], b = bolts[i]; if (!s) continue; if (T > s.end) { strokes[i] = null; b.visible = false; glows.off(i * 2); glows.off(i * 2 + 1); continue; }
      let k = 0; for (const [t, p] of s.st) if (T >= t) k = Math.max(k, p * Math.exp(-(T - t) * 13)); b.visible = k > .012; b.u.uK.value = k; b.u.uRev.value = (T - s.t0) * 26 + .15;
      const c = s.col, q = k * 2.6; glows.set(i * 2, s.x, s.y, s.z, s.size, c.r * q, c.g * q, c.b * q, 0); glows.set(i * 2 + 1, s.gx, s.gy + 4, s.gz, s.size * .3, c.r * q, c.g * q, c.b * q, .3);
      if (s.power) doFlash(k * s.power * clamp(1.25 - s.d / 4200, .12, 1));
    }
  }

  // ---- Çarpma: ışık, saçılma konisi, toz perdesi, krater, geciken sarsıntı ----
  let hit = null;
  function impact(x, z, size) {
    const y = fx.hAt(x, z), d = Math.hypot(x - player.x, z - player.z), v = Math.sqrt(g * size * 5.5), e = ej.u, p = puff.u, n = Math.min(26, 2 * v / g * 1.3);
    crater.place(x, z, size * 6, .1 + d * .0012); crater.u.uM.value = 0; crater.u.uCr.value = 1 / 6; tint(crater, pal[1], .62); crater.u.uK.value = 1; crater.visible = true; crater.u.uGlow.value.setRGB(2, 1.7, 1.3);
    e.uOrg.value.set(x, y + .5, z); e.uV.value.set(v * .35, v * 1.45, .85, g); e.uL.value.set(n * .5, n, 1e6, .22); e.uSh.value = .75; e.uS.value.set(.07 + size * .009, .5, .07, .9); e.uFl.value.set(0, 0, 0, y - 6); tint(e, pal[2], .85); e.uDrag.value = air || id === 'mars' ? .12 : 0; e.uHot.value = .25;
    p.uOrg.value.set(x, y + 1, z); p.uV.value.set(v * .08, v * .62, 1.15, g * (air ? .25 : 1)); p.uL.value.set(n * .4, n * .8, 1e6, .15); p.uSh.value = .5; p.uS.value.set(size * .55, 2.4, 0, 1); p.uFl.value.set(0, 0, 1, y - 3); p.uDrag.value = id === 'mars' ? .5 : .02; tint(p, pal[2], .85); p.uCov.value = 1;
    hit = { t: T, x, y, z, size, d }; const power = clamp(size / 26 * (1.25 - d / 900), .15, 1);
    bus.emit('impact', { distance: d, power }); addShake(d < 200 ? .25 : .1, .25);
    later(d / 420 + .15, () => { addShake(.35 + power * .5, 2.6); bus.emit('quake', { power }); });
  }
  function updateHit() {
    if (!hit) return; const a = T - hit.t, s = hit.size, f = Math.exp(-a * 5) * (a < .04 ? .6 : 1), w = Math.exp(-a * .8);
    glows.set(6, hit.x, hit.y + s * .3, hit.z, s * (7 + 9 * f), 22 * f + .5 * w, 19 * f + .22 * w, 15 * f + .05 * w, .35);
    crater.u.uHeat.value = 1.05 * Math.exp(-a * .09); crater.u.uFl.value = f * 5 + w * .25; ej.u.uT.value = puff.u.uT.value = a; ej.u.uHot.value = .55 * Math.exp(-a * 1.4); ej.visible = puff.visible = a < 27; ej.u.uK.value = .8; puff.u.uK.value = .8;
    if (a > 27) { glows.off(6); if (a > 90) hit = null; }
  }
  let shakeAmt = 0, shakeDec = 1; const addShake = (k, dur) => { shakeAmt = Math.max(shakeAmt, k); shakeDec = 1 / dur; };

  // Yağış ortak kurulumu
  function precip(o) { const w = wx.u; w.uBox.value.set(...o.box); w.uP.value.set(...o.p); w.uQ.value.set(...(o.q || [1, 1, 0, 0])); w.uCol.value.setHex(o.col); w.uEmi.value.setRGB(0, 0, 0); w.uOff.value.set(0, 0, 0); wx.geometry.instanceCount = Math.min(wx.geometry.maxN, fx.COUNT * (o.n ?? 1) | 0); if (hop && o.splash) { const h = hop.u; h.uM.value = 0; h.uLife.value = o.splash[0]; h.uHi.value = o.splash[1]; h.uR.value = 17; h.uCol.value.setHex(o.col); h.uEmi.value.setRGB(0, 0, 0); h.uCover.value = .8; h.uW.value.set(0, 0); } }
  function fall(k, vy, vx, dt, sp = .5) { const w = wx.u; w.uVel.value.set(windDir.x * vx, -vy, windDir.y * vx); w.uOff.value.addScaledVector(w.uVel.value, dt); w.uK.value = k; wx.visible = k > .003; if (hop && sp) { hop.u.uK.value = k * sp; hop.visible = k > .01; } }
  const dry = () => { if (wx) wx.visible = false; if (hop) hop.visible = false; if (veil) veil.visible = false; };
  function mistVeil(k, sp, dt, col) { const u = veil.u; u.uK.value = k; veil.visible = k > .01; u.uOff.value += dt * sp; u.uDir.value.copy(windDir); if (col !== undefined) u.uCol.value.setHex(col); u.uLt.value = flash * .5; }

  // Güneş patlaması / ışınım sırasında yüklü toz
  const dustHop = (mode, k, o) => { if (!hop) return; const h = hop.u; h.uM.value = mode; h.uK.value = k; hop.visible = k > .01; if (o) { h.uLife.value = o.life; h.uHi.value = o.hi; h.uR.value = o.r; h.uCol.value.copy(pal[2]).multiplyScalar(o.lit ?? 1); h.uEmi.value.setRGB(...(o.emi || [0, 0, 0])); h.uCover.value = o.cover ?? 1; } };

  // ---- Olaylar ---- uses: paylaşılan havuzlar (çakışan olay erken biter)
  const E = {
    dustdevil: { dur: 52, uses: ['devil'], light: 1,
      start(s) { const p = site(150, 230, 150, .5), a = Math.atan2(p.x - player.x, p.z - player.z), sg = R() < .5 ? 1 : -1; s.vx = Math.sin(a + sg * 1.75) * 6.5; s.vz = Math.cos(a + sg * 1.75) * 6.5; s.pos = new THREE.Vector3(p.x - s.vx * 9, 0, p.z - s.vz * 9); s.pos.y = fx.hAt(s.pos.x, s.pos.z); s.H = rr(190, 300); s.R = rr(7, 11);
        const u = devil.u; tint(devil, pal[2], .95); u.uSig.value = .16; u.uH.value = s.H; u.uR.value = s.R; u.uShL.value = s.R * .8; },
      update(s, dt) {
        const k = env01(s, 7, 8), u = devil.u, sw = Math.sin(s.age * .35) * .6; s.pos.x += (s.vx - s.vz * sw) * dt; s.pos.z += (s.vz + s.vx * sw) * dt; s.pos.y = damp(s.pos.y, fx.hAt(s.pos.x, s.pos.z), 4, dt);
        let dx = s.pos.x - player.x, dz = s.pos.z - player.z, d = Math.hypot(dx, dz) || 1; if (d < 42) { s.pos.x += dx / d * dt * 9; s.pos.z += dz / d * dt * 9; }
        u.uBase.value.copy(s.pos); u.uLean.value.set(windDir.x * .13, windDir.y * .13); u.uK.value = k; const q = s.R * 5 + s.H * .1; devil.box(s.pos.x + windDir.x * s.H * .06, s.pos.y, s.pos.z + windDir.y * s.H * .06, q, s.H); devil.inside(ctx.camera.position); devil.visible = k > .01;
        const L = U.uSunDir.value, h = Math.hypot(L.x, L.z) || 1; shade.visible = L.y > .06 && k > .05; if (shade.visible) { shade.u.uK.value = k * .5 * smooth(.06, .2, L.y); shade.lay(s.pos.x, s.pos.z, -L.x / h, -L.z / h, Math.min(260, s.H * h / L.y), s.R * 1.3, s.R * 2.6); }
        const n = clamp(1.3 - d / 110) * k; gust = Math.max(gust, n * 1.4); dustT = Math.max(dustT, n * .12); addHz('dust', n * .7); if (n > .35) shakeT = Math.max(shakeT, n * .06); },
      end() { devil.visible = shade.visible = false; } },

    duststorm: { dur: 78, uses: ['wx', 'veil'],
      start(s) { const a = Math.atan2(fwd.x, fwd.z) + rr(-.45, .45), bl = base.length(); windDir.set(-Math.sin(a), -Math.cos(a)); base.set(windDir.x * bl, 0, windDir.y * bl); sand?.u.uW.value.copy(windDir); amb.u.uVel.value.set(base.x, -.15, base.z); s.D = 2700; precip({ box: [24, 10, 24], p: [.006, .55, .5, 0], q: [1.6, .9, 0, 0], col: S.palette[2], n: 1 }); wx.u.uCol.value.multiplyScalar(1.9); const u = wall.u; tint(wall, pal[1], 1.1).lerp(pal[2], .62); u.uDir.value.copy(windDir); tint(veil, pal[2], .85).lerp(pal[1], .4); veil.u.uDir.value.copy(windDir); s.z = 3; s.pos = new THREE.Vector3(player.x - windDir.x * 2700, player.y, player.z - windDir.y * 2700); bus.emit('toast', { text: 'Ufukta toz duvarı! Görüş birazdan sıfıra inecek.', kind: 'warn' }); },
      update(s, dt) {
        const t = s.age, u = wall.u; s.D = 2700 - t * 112 - Math.max(0, t - 8) * 12; const D = Math.max(s.D, -900); u.uCtr.value.set(player.x - windDir.x * D, player.y - 10, player.z - windDir.y * D); u.uT.value = t * 3; u.uK.value = smooth(0, 3, t) * smooth(-150, 260, s.D); wall.visible = u.uK.value > .01;
        const k = smooth(0, 1, (420 - s.D) / 500), out = 1 - smooth(s.dur - 19, s.dur - 1, t), e = k * out, pulse = .8 + .2 * Math.sin(t * .7) * Math.sin(t * .31 + 1);
        dustT = Math.max(dustT, e, .08 * smooth(0, 1, (2400 - s.D) / 1800) * out); gust = Math.max(gust, smooth(0, 1, (1100 - s.D) / 900) * out * 2.4 * pulse);
        fall(e * .85, .6, 34 * pulse, dt, 0); mistVeil(e * (.75 + .25 * pulse), 1.1 + pulse, dt); if (e > .4) { shakeT = Math.max(shakeT, .1 * e * pulse); addHz('dust', e); } else addHz('dust', smooth(0, 1, (1500 - s.D) / 1500) * .35);
        if (e > .7 && (s.z -= dt) < 0) { s.z = rr(3, 8); const a = Math.atan2(fwd.x, fwd.z) + rr(-.5, .5), d = rr(45, 110), x = player.x + Math.sin(a) * d, z = player.z + Math.cos(a) * d, y = fx.hAt(x, z); strike(x, y + rr(28, 60), z, x + rr(-40, 40), y + rr(2, 30), z + rr(-30, 30), { w: .07, power: .5, col: [.9, .7, 1.2], wild: .5, glow: 90, branches: 7 }); } },
      end() { dry(); wall.visible = false; } },

    lightning: { dur: 34, uses: [], light: 1, start(s) { s.n = 1; }, update(s, dt) { if ((s.n -= dt) < 0 && s.age < s.dur - 2) { s.n = R() < .3 ? rr(.3, .9) : rr(2, 5.5); id === 'venus' ? skyBolt(260, 1300) : skyBolt(); } addHz('impact', .15); } },

    rain: { dur: 58, uses: ['wx', 'hop', 'veil'],
      start(s) { precip({ box: [19, 12, 19], p: [.0035, .42, 0, 0], q: [2.2, .55, 0, 0], col: 0xc4d2e0, splash: [.24, .09] }); s.b = rr(12, 20); veil.u.uCol.value.copy(U.uFogColor.value).multiplyScalar(.8); },
      update(s, dt) { const k = env01(s, 8, 10), p = .8 + .2 * Math.sin(s.age * .5); fall(k * .62 * p, 9.5, 4.5 * p, dt, .9); mistVeil(k * .13, .35, dt); dustT = Math.max(dustT, k * .3); gust = Math.max(gust, k * .7); env.overcast = k; if (bolts && (s.b -= dt) < 0 && k > .8) { s.b = rr(9, 18); skyBolt(900, 3800); } }, end() { dry(); env.overcast = 0; } },
    acidrain: { dur: 48, uses: ['wx', 'veil'], // virga: yere varmadan buharlaşır; oyuncu yalnızca yukarıdaki çizgileri görür
      start() { precip({ box: [90, 46, 90], p: [.03, 2.6, .4, 0], q: [1.2, .5, 1, 0], col: 0xffe0a0, n: 1 }); veil.u.uCol.value.setRGB(.5, .5, .4); }, update(s, dt) { const k = env01(s, 9, 9); fall(k * .6, 7, 5, dt, 0); mistVeil(k * .22, .12, dt); dustT = Math.max(dustT, k * .035); env.overcast = k * .5; addHz('acid', k * .55); }, end() { dry(); env.overcast = 0; } },
    methanerain: { dur: 58, uses: ['wx', 'hop', 'veil'], // iri damla, 1,6 m/s
      start() { precip({ box: [22, 12, 22], p: [.014, .09, .06, 1.6], q: [3, .75, 0, 0], col: 0xffdca0, splash: [.95, .3], n: .55 }); veil.u.uCol.value.copy(U.uFogColor.value).multiplyScalar(.7); }, update(s, dt) { const k = env01(s, 9, 10); fall(k, 1.6, .5, dt, 1); mistVeil(k * .22, .06, dt); dustT = Math.max(dustT, k * .05); env.overcast = k; addHz('cold', k * .4); }, end() { dry(); env.overcast = 0; } },
    nitrogensnow: { dur: 58, uses: ['wx'], start() { precip({ box: [28, 16, 28], p: [.011, 0, .8, 3.2], q: [2.4, .9, 0, 0], col: 0xf4f8ff, n: 1 }); }, update(s, dt) { const k = env01(s, 10, 10); fall(k, .42, .5, dt, 0); dustT = Math.max(dustT, k * .25); addHz('cold', k * .5); }, end: dry },

    volcano: { dur: 66, uses: ['cone'], start(s) { s.pos = K.v; s.b = 14; s.q = 0; bus.emit('quake', { power: .5 }); addShake(.45, 3); },
      update(s, dt) {
        const k = smooth(0, 5, s.age), o = 1 - smooth(s.dur - 16, s.dur, s.age), p = .75 + .25 * Math.sin(T * 2.1) * Math.sin(T * .83 + 2), e = k * o; K.e = e; const L = K.lava.u; L.uT.value = s.age; L.uL.value.z = s.dur - 14; L.uK.value = 1; K.lava.visible = true;
        const q = e * p; glows.set(4, K.v.x, K.v.y + cc.H * .12, K.v.z, cc.R * .7, 1.5 * q, .3 * q, .035 * q, 0); K.cone.u.uFl.value = p; shakeT = Math.max(shakeT, .05 * e * p); if ((s.q -= dt) < 0 && e > .5) { s.q = rr(6, 12); addShake(rr(.12, .28), 1.4); }
        if (K.ash) { const a = K.ash.u; a.uGrow.value = smooth(-6, 30, s.age) * 1.02; a.uK.value = Math.min(1, e * 1.6) * (1 - smooth(s.dur - 12, s.dur, s.age)); K.ash.visible = a.uK.value > .01; K.ash.inside(ctx.camera.position); a.uHotP.value.set(3.2 * q, .6 * q, .06 * q, a.uR.value * .5); a.uLit.value = damp(a.uLit.value, 0, 9, dt);
          if (bolts && s.age > 10 && (s.b -= dt) < 0 && o > .6) { s.b = rr(2.5, 7); const h = a.uH.value * rr(.25, .6), r = a.uR.value * .45, w = rr(0, TAU); strike(K.v.x + Math.cos(w) * r, K.v.y + h, K.v.z + Math.sin(w) * r, K.v.x - Math.cos(w) * r * rr(-.4, .9), K.v.y + h * rr(.1, .45), K.v.z - Math.sin(w) * r * .8, { w: .9, power: .4, col: [1, .65, 1.1], wild: .5, glow: 260 }); a.uLit.value = 3.5; } }
        if (id === 'io') K.boost = e; addHz('lava', clamp(1.3 - Math.hypot(K.v.x - player.x, K.v.z - player.z) / (cc.R * 1.1)) * e + .12 * e); },
      end() { K.e = 0; K.boost = 0; K.lava.visible = false; glows.off(4); if (K.ash) K.ash.visible = false; } },
    cryovolcano: { dur: 54, uses: ['cone'], start(s) { s.pos = K.v; bus.emit('quake', { power: .35 }); addShake(.3, 2.5); const p = K.puff.u, v = Math.sqrt(2 * g * cc.jet); p.uOrg.value.copy(K.v); p.uV.value.set(v * .25, v * .8, .2, g * .55); const t = 2 * v / g; p.uL.value.set(t * .7, t * 1.1, s.dur - 14, 0); p.uS.value.set(cc.R * .05, 3, 0, 1); p.uFl.value.set(K.cone.ventR, cc.H / cc.R, 1, K.v.y); p.uPu.value = .4; },
      update(s) { const e = env01(s, 5, 14); K.e = e; const L = K.lava.u; L.uT.value = K.puff.u.uT.value = s.age; L.uL.value.z = s.dur - 14; L.uK.value = 1; K.puff.u.uK.value = .55; if (air) K.puff.u.uWind.value.set(windDir.x * 2, 0, windDir.y * 2); K.lava.visible = K.puff.visible = true; shakeT = Math.max(shakeT, .03 * e); addHz('cold', .25 * e); }, end() { K.e = 0; K.lava.visible = K.puff.visible = false; } },
    plume: { dur: 70, uses: ['umb'], light: 1, start(s) { s.pos = umb.u.uBase.value; }, update(s) { K.boost = Math.max(K.boost || 0, env01(s, 16, 16)); addHz('dust', .1); }, end() { K.boost = 0; } },

    geyser: { dur: 56, uses: ['jets'],
      start(s) { const p = site(38, 70, 60, .55); s.pos = new THREE.Vector3(p.x, p.y, p.z); const v = g < .5 ? 15 : 24, u = spray.u, t = g < .5 ? 26 : 2 * v / g * 1.05; u.uOrg.value.copy(s.pos); u.uV.value.set(v * .35, v, .085, g); u.uL.value.set(t * .55, t, s.dur - 12, 0); u.uS.value.set(.035, .5, .035, 1); u.uPu.value = .5; u.uFl.value.set(0, 0, 0, p.y - 3); u.uCov.value = .5;
        const m = mist.u; m.uOrg.value.copy(s.pos); m.uV.value.set(v * .2, v * .75, .1, g); m.uL.value.set(5, 9, s.dur - 12, 0); m.uS.value.set(1.1, 4.5, 0, 1); m.uFl.value.set(0, 0, 0, p.y - 4); m.uCov.value = .7; m.uPu.value = .4; frost.place(p.x, p.z, 17, .06); frost.visible = true; jets.put(0, p.x, p.y - 1, p.z, g < .5 ? 420 : 190, .04, .03, g < .5 ? 46 : 26, 0); bus.emit('quake', { power: .25 }); addShake(.3, 1.8); },
      update(s) { const e = env01(s, 4, 12); K.j = e; spray.u.uT.value = mist.u.uT.value = s.age; spray.u.uK.value = .55; mist.u.uK.value = .2; spray.visible = mist.visible = true; frost.u.uK.value = Math.max(frost.u.uK.value, smooth(3, 20, s.age)); const d = Math.hypot(s.pos.x - player.x, s.pos.z - player.z); shakeT = Math.max(shakeT, .09 * e * clamp(1.4 - d / 90)); addHz('cold', e * clamp(1.15 - d / 75, .1, 1)); },
      end() { K.j = 0; spray.visible = mist.visible = false; jets.put(0, 0, -999, 0, 0, 0, 0, 1, 0); } },

    meteor: { dur: 22, uses: ['met', 'hop'], light: 1,
      start(s) {
        const yaw = Math.atan2(fwd.x, fwd.z);
        if (id === 'earth') { // aynı ışıma noktasından gelen yağmur + parçalanan ateş topu
          const a = yaw + rr(-.6, .6) + 1.57, dx = Math.sin(a), dz = Math.cos(a), N = 22; let i = 0;
          for (; i < N - 5; i++) { const b = yaw + rr(-.9, .9), d = rr(1800, 5200), sp = rr(1600, 2900), h = rr(1500, 3900); met.put(i, player.x + Math.sin(b) * d - dx * 500, player.y + h, player.z + Math.cos(b) * d - dz * 500, dx * sp, -sp * rr(.28, .42), dz * sp, .3 + s.dur * .72 * R() * R() ** .3, rr(.35, .9), rr(1.6, 4), rr(.35, 1.3)); }
          const bx = player.x + fwd.x * 2600 - dx * 1500, bz = player.z + fwd.z * 2600 - dz * 1500, by = player.y + 2100; for (let k = 0; k < 5; k++, i++) { const q = k ? rr(-.09, .09) : 0; met.put(i, bx + (k ? dx * 1300 : 0), by - (k ? 420 : 0), bz + (k ? dz * 1300 : 0), (dx + q) * 1050, -340 + (k ? rr(-190, 30) : 0), (dz + q) * 1050, 6 + (k ? 1.24 : 0), k ? rr(.7, 1.3) : 1.25, k ? rr(5, 9) : 20, k ? 1.4 : 2.6); }
          met.commit(N); s.bx = bx + dx * 1300; s.by = by - 420; s.bz = bz + dz * 1300; s.pos = new THREE.Vector3(s.bx, s.by, s.bz); s.imp = []; return;
        }
        const n = 1 + (R() < .45); s.imp = []; for (let i = 0; i < n; i++) { const p = site(i ? 180 : 110, i ? 500 : 260, 6, .6); p.t = 2.2 + i * 7 + rr(0, 1); p.s = p.d < 150 ? rr(7, 10) : rr(11, 17); s.imp.push(p); if (met) { const a = yaw + rr(-1, 1) + 2.4, sp = 1500; met.put(i, p.x + Math.sin(a) * sp * 1.4, p.y + 1500, p.z + Math.cos(a) * sp * 1.4, -Math.sin(a) * sp, -1500 / 1.4, -Math.cos(a) * sp, p.t - 1.4, 1.4, 5, 2.4); } }
        if (met) met.commit(n); s.pos = new THREE.Vector3(s.imp[0].x, s.imp[0].y, s.imp[0].z);
      },
      update(s) { if (met) { met.visible = true; met.u.uT.value = s.age; } for (const p of s.imp) { if (!p.done && s.age >= p.t) { p.done = 1; impact(p.x, p.z, p.s); } addHz('impact', (p.done ? .3 : .6) * clamp(1.4 - p.d / 300, .2, 1) * (1 - smooth(s.dur - 8, s.dur, s.age))); }
        if (s.bx) { const a = s.age - 7.25; if (a > 0 && a < 1.2) { const f = Math.exp(-a * 5); glows.set(6, s.bx, s.by, s.bz, 1500, 7 * f, 7.5 * f, 6 * f, .1); doFlash(f * .9); if (!s.boom) { s.boom = 1; bus.emit('impact', { distance: 3300, power: .35 }); later(5.5, () => { addShake(.2, 1.2); }); } } else if (a > 1.2) glows.off(6); }
        if (hit && hop && T - hit.t > hit.d / 420 && !air) dustHop(1, .8 * Math.exp(-(T - hit.t) * .35), { life: Math.min(3.2, 1.7 / Math.sqrt(g)), hi: .16, r: 20 }); },
      end(s) { if (met) met.visible = false; if (hop) hop.visible = false; if (s.bx) glows.off(6); } },

    moonquake: { dur: 13, uses: ['hop', 'rocks'], light: 1,
      start(s) { s.w = rr(.65, 1); const a = Math.atan2(fwd.x, fwd.z); let b = -1, q = null; for (let i = 0; i < 16; i++) { const o = a + rr(-.8, .8), d = rr(12, 30), x = player.x + Math.sin(o) * d, z = player.z + Math.cos(o) * d; terrain.normalAt(x, z, v0); const m = Math.hypot(v0.x, v0.z); if (m > b) { b = m; q = [x, z, v0.x / (m || 1), v0.z / (m || 1)]; } } const u = rocks.u; u.uOrg.value.set(q[0], 0, q[1]); u.uDn.value.set(b > .02 ? q[2] : fwd.z, b > .02 ? q[3] : -fwd.x); tint(rocks, pal[1], .8); bus.emit('quake', { power: s.w }); dustHop(1, 0, { life: Math.min(4, 2 / Math.sqrt(g)), hi: .3, r: 22 }); },
      update(s) { const t = s.age, e = smooth(0, 1.2, t) * Math.exp(-Math.max(0, t - 3) * .42), p = .55 + .45 * Math.sin(t * 5.3) * Math.sin(t * 2.7 + 1); shakeT = Math.max(shakeT, s.w * e * p * .8); hop.u.uK.value = clamp(e * 1.5); hop.visible = e > .02; rocks.visible = true; rocks.u.uT.value = t; addHz('impact', e * .4); }, end() { hop.visible = false; } },

    solarflare: { dur: 46, uses: ['hop'],
      start() { bus.emit('toast', { text: 'Güneş patlaması: siper al!', kind: 'warn' }); bus.emit('alarm', { type: 'radiation' }); const c = id === 'trappist1b' || id === 'trappist1e' ? [4, .9, .8] : [.9, 1.6, 4.4]; dustHop(2, 0, { life: 3.4, hi: 1.1, r: 24, lit: .8, emi: c, cover: .4 }); },
      update(s) { const k = smooth(4, 7, s.age) * (1 - smooth(s.dur - 14, s.dur, s.age)), p = .8 + .2 * Math.sin(T * 1.7) * Math.sin(T * 4.1), d = U.uSunDir.value, vis = smooth(-.12, .05, d.y), red = id.startsWith('trappist'), q = k * p * vis, pre = smooth(0, 4, s.age) * (1 - smooth(4, 5, s.age)) * .4 * vis;
        glows.set(5, ctx.camera.position.x + d.x * 9000, ctx.camera.position.y + d.y * 9000, ctx.camera.position.z + d.z * 9000, 7600, (red ? 3.4 : 1.6) * (q + pre), (red ? .9 : 1.45) * (q + pre), (red ? .4 : 1.5) * (q + pre), .55); doFlash(k * .28 * p); dustHop(2, k * .9); addHz('radiation', k * (.55 + .45 * vis)); if (s.age > 5 && !s.x) { s.x = 1; ctx.fx.flash = Math.max(ctx.fx.flash, .5 * vis); if (has('aurora')) later(8, () => trigger('aurora')); } },
      end() { hop.visible = false; glows.off(5); } },

    aurora: { dur: 85, uses: [], light: 1, start(s) { if (id === 'earth' && U.uNight.value < .5) ctx.state.surface?.sky?.seekTo?.(.87, 7); /* gündüzse gece bekletilmeden getirilir */ const u = aur.u; u.uYaw.value = Math.atan2(-fwd.x, -fwd.z); if (id === 'trappist1e') { u.uCA.value.setRGB(1, .07, .13); u.uCB.value.setRGB(.7, .05, .6); u.uCC.value.setRGB(1, .5, .25); } }, update(s) { const n = id === 'earth' ? smooth(.25, .85, U.uNight.value) : 1.8 - .7 * U.uNight.value; aur.u.uK.value = env01(s, 9, 14) * n * 1.15; aur.visible = true; }, end() { aur.visible = false; } },
    heathaze: { dur: 40, uses: [], light: 1, update(s) { const k = env01(s, 6, 8); heatT = Math.max(heatT, k * .95); addHz('heat', k * .7); } },
    eclipse: { dur: 40, uses: [], light: 1 }, bluesunset: { dur: 40, uses: [], light: 1 },
  };

  function stop(s, i = run.indexOf(s)) { if (i < 0) return; run.splice(i, 1); active.splice(active.indexOf(s.name), 1); s.def.end?.(s); bus.emit('event:end', { name: s.name }); }
  function trigger(name) {
    const def = E[name]; if (!def || !has(name)) return false;
    for (let i = run.length - 1; i >= 0; i--) if (run[i].name === name || run[i].def.uses.some((u) => def.uses.includes(u))) stop(run[i], i);
    const s = { name, def, age: 0, dur: def.dur, pos: null }; run.push(s); active.push(name); last = name; def.start?.(s);
    bus.emit('event:start', { name, position: s.pos || undefined }); return true;
  }
  function direct(dt) {
    if ((next -= dt) > 0) return; next = rr(25, 60); const heavy = run.some((s) => !s.def.light);
    const opt = list.filter((n) => E[n] && !active.includes(n) && (n !== last || list.length < 2) && (!heavy || E[n].light) && !E[n].uses.some((u) => run.some((s) => s.def.uses.includes(u))) && !(n === 'aurora' && id === 'earth' && U.uNight.value < .4) && !(n === 'bluesunset' && Math.abs(env.dayTime - .75) > .12));
    if (opt.length) trigger(opt[R() * opt.length | 0]); else next = 8;
  }

  function compile() { // ilk olayda takılma olmasın: programlar baştan derlenir (HDR hedefin renk ayarıyla)
    compiled = true; const r = ctx.renderer, rt = new THREE.WebGLRenderTarget(4, 4, { type: THREE.HalfFloatType }), old = r.getRenderTarget();
    try { r.setRenderTarget(rt); r.compile(group, ctx.camera, ctx.scene); } catch (e) { /* ilk çizimde derlenir */ } r.setRenderTarget(old); rt.dispose();
  }

  function ambient(dt) {
    const day = 1 - U.uNight.value;
    if (amb) { const a = amb.u, wet = wx?.visible ? .25 : 1; a.uOff.value.addScaledVector(a.uVel.value, dt * (1 + gust)); const k = { mars: .35 + gust * .4, venus: .7, trappist1b: 1, enceladus: .8, europa: .35, earth: .5 * day, titan: .5, io: .4, pluto: .5, trappist1e: .5 }[id] * wet; a.uK.value = damp(a.uK.value, k, 2, dt); amb.visible = a.uK.value > .01; }
    if (sand) { const u = sand.u; u.uK.value = clamp(.28 + .3 * Math.sin(T * .23) * Math.sin(T * .11 + 1) + gust * .4, .06, .85); u.uSp.value = 9; sand.visible = true; }
    if (motes) { const k = id === 'earth' ? smooth(.45, .9, U.uNight.value) : .35 + .5 * U.uNight.value; motes.u.uK.value = k * (wx.visible ? .15 : 1); motes.visible = k > .02; }
    if (birds) { birds.u.uK.value = day > .5 && !wx.visible ? 1 : 0; birds.visible = birds.u.uK.value > 0; }
    if (K.cone) { const e = K.cone.u.uE; e.value = damp(e.value, Math.max(K.e || 0, cc.ice ? 0 : .16), 1, dt); }
    if (umb) { const b = K.bv = damp(K.bv || 0, K.boost || 0, .5, dt); umb.u.uGrow.value = .5 + .75 * b; umb.placeAt(lerp(1150, 3300, b)); umb.u.uK.value = 1; umb.u.uSig.value = lerp(.0011, .00042, b); umb.visible = true; }
    if (jets) { const b = id === 'enceladus' ? .42 : 0; jets.u.uK.value = damp(jets.u.uK.value, b + (1 - b) * (K.j || 0), .8, dt); jets.visible = jets.u.uK.value > .01; }
  }

  return {
    group, active, get hazard() { return hazard; }, trigger, defs: E,
    update(dt, t, p) {
      if (!compiled) compile(); T += dt; player.copy(p); ctx.camera.getWorldDirection(fwd); fwd.y = 0; if (fwd.lengthSq() < .01) fwd.set(0, 0, -1); fwd.normalize();
      const s = ctx.engine.size, h = Math.max(200, s.h * (ctx.quality.scale || 1) * Math.min(window.devicePixelRatio || 1, 2)); fx.px.value = 2 * Math.tan(ctx.camera.fov * Math.PI / 360) / h;
      if (dt > 0) {
        flash = 0; hz.level = 0; gust = 0; dustT = 0; heatT = id === 'venus' ? .22 : id === 'trappist1b' ? .2 : id === 'mercury' ? .06 : 0; shakeT = 0; fx.ground(player); direct(dt);
        for (let i = timers.length - 1; i >= 0; i--) if (T >= timers[i].t) { const f = timers[i].f; timers.splice(i, 1); f(); }
        for (let i = run.length - 1; i >= 0; i--) { const e = run[i]; if (!e) continue; e.age += dt; if (e.age >= e.dur) stop(e, i); else e.def.update?.(e, dt); }
        if (bolts) updateBolts(); updateHit(); wake = damp(wake, gust, 1.5, dt); gust = wake;
        shakeAmt = Math.max(0, shakeAmt - dt * shakeDec * .6); env.shake = Math.max(env.shake, shakeT, shakeAmt); env.heat = heatT;
        U.uFlash.value = flash; U.uDust.value = damp(U.uDust.value, dustT, 2.2, dt);
        env.wind.copy(base).multiplyScalar(1 + gust * 1.3 + (air || id === 'mars' ? .22 * Math.sin(T * .7) * Math.sin(T * .31 + 2) : 0));
        hazard = hz.level > .02 ? hz : null; ambient(dt);
      }
    },
    dispose() { while (run.length) { const s = run.pop(); s.def.end?.(s); } active.length = 0; timers.length = 0; U.uFlash.value = 0; U.uDust.value = 0; env.shake = env.heat = 0; fx.dispose(); },
  };
}
