import * as THREE from 'three';
import { clamp, lerp, damp, smooth } from '../core/util.js';
import { buildShipModel } from './model.js';
import { createPlumes, createPoints, createDust, createTunnel, createPlasma, createTrails } from './effects.js';
import { createCockpit } from './cockpit.js';
export { buildShipModel };

const SCALE = .1;                       // uzayda 12 m'lik model 1,2 birim
const CAMS = ['chase', 'close', 'cockpit'], CAM_TR = { chase: 'Takip kamerası', close: 'Yakın kamera', cockpit: 'Kokpit' };
const v3 = () => new THREE.Vector3(), UP = new THREE.Vector3(0, 1, 0);
const keepOut = (def, R) => def.kind === 'blackhole' ? R * 1.6 : def.kind === 'star' ? R * 1.06 : R * 1.02 + .55;

export function createShip(ctx) {
  const { camera, input, fx, bus, quality } = ctx;
  const object = new THREE.Group(), root = new THREE.Group(), model = buildShipModel(quality, { flight: true, shadow: true }), hu = model.userData.uniforms;
  const plumes = createPlumes(quality), points = createPoints(), dust = createDust(quality), tunnel = createTunnel(quality), plasma = createPlasma(quality), trails = createTrails(), cockpit = createCockpit();
  const sun = new THREE.DirectionalLight(0xffffff, 4), sunTarget = new THREE.Object3D(); sun.target = sunTarget;
  if (quality.detail >= 1) { ctx.renderer.shadowMap.enabled = true; sun.castShadow = true; sun.shadow.mapSize.setScalar(quality.detail > 1 ? 1024 : 512); sun.shadow.bias = -.0012; sun.shadow.radius = 1.5; sun.shadow.intensity = .85; }
  root.add(model, plumes.mesh, points.mesh); object.add(root, plasma.group, dust.mesh, tunnel.mesh, trails.mesh, cockpit.mesh, sun, sunTarget); object.name = 'player';

  // Durum
  const position = object.position, velocity = v3(), q = object.quaternion;
  let mode = 'space', cam = ctx.store?.get('shipcam', 0) | 0, spd = 0, thr = 0, wx = 0, wy = 0, bank = 0, lead = 0, yaw = 0, pitch = 0, S = SCALE, time = 0, ap = null, apPhase = 0, apSpd = 0, warpT = -1, cineT = -1, danger = 0, oy = 0, op = 0, idle = 9, push = 0, rcsT = 0, fov = 62, camKick = 0, snap = true, ox = 0, stretch = 0, shade = 1, wdx = 0, dip = 0;
  const camQ = new THREE.Quaternion(), tilt = new THREE.Quaternion();
  const a = v3(), b = v3(), c = v3(), d = v3(), fwd = v3(), up = v3(), right = v3(), rad = v3(), flow = v3(0, 0, -1), sunDir = v3(0, 1, 0), goal = v3(), warpDir = v3(), tan = v3(), tips = [v3(), v3()], off = v3(), dq = new THREE.Quaternion(), q2 = new THREE.Quaternion(), qi = new THREE.Quaternion(), m4 = new THREE.Matrix4(), e = new THREE.Euler(), col = new THREE.Color(), nearInfo = { b: null, d: 1e9, r: 1 };
  const look = (out, dir, u) => { m4.lookAt(a.set(0, 0, 0), dir, Math.abs(dir.dot(u)) > .995 ? b.set(.3, .1, 1).normalize() : u); return out.setFromRotationMatrix(m4); };
  const axes = () => { fwd.set(0, 0, -1).applyQuaternion(q); up.set(0, 1, 0).applyQuaternion(q); right.set(1, 0, 0).applyQuaternion(q); };
  const rotW = (axis, ang) => { q.premultiply(dq.setFromAxisAngle(axis, ang)); };

  const ship = {
    object, position, velocity, speed: 0, entry: 0, boostAmount: 0, autopilotActive: false, get cameraMode() { return CAMS[cam]; },
    setMode(m) {
      mode = m; S = m === 'space' ? SCALE : 1; root.scale.setScalar(S); plasma.group.scale.setScalar(S); ap = null; ship.autopilotActive = false; warpT = cineT = -1; ship.entry = 0; stretch = 0;
      if (danger) { danger = 0; fx.danger = 0; } trails.reset(); trails.mesh.visible = m === 'atmo'; tunnel.mesh.visible = false; tunnel.u.uW.value = 0; plasma.group.visible = false; hu.uHeat.value = 0;
      const s = sun.shadow.camera; s.left = s.bottom = -6.6 * S; s.right = s.top = 6.6 * S; s.near = 2 * S; s.far = 26 * S; s.updateProjectionMatrix(); sun.shadow.normalBias = .035 * S;
      fov = m === 'space' ? 62 : 64;
    },
    place(p, l) {
      position.copy(p); fwd.copy(l).sub(p).normalize(); look(q, fwd, UP); velocity.set(0, 0, 0); spd = 0; wx = wy = bank = lead = oy = op = push = camKick = 0; ap = null; ship.autopilotActive = false; warpT = cineT = -1; stretch = 0; ship.boostAmount = 0; ship.entry = 0; snap = true; trails.reset();
      yaw = Math.atan2(-fwd.x, -fwd.z); pitch = Math.asin(clamp(fwd.y, -1, 1));
      if (mode === 'atmo') { spd = 170; velocity.copy(fwd).multiplyScalar(spd); input.throttle = .45; } else input.throttle = .1;
    },
    autopilot(entry) {
      if (!entry) { if (ap) stopAP(false); return; }
      if (mode !== 'space') return; ap = entry; apPhase = 0; apSpd = 0; ship.autopilotActive = true; apGoal();
    },
    update(dt, w) {
      if (dt > 0) { time = (time + dt) % 3600; w.cinematic ? cine(dt, w) : mode === 'atmo' ? atmo(dt, w) : w.warping ? warp(dt, w) : flySpace(dt, w); }
      if (!w.cinematic) cineT = -1;
      light(w); visuals(dt, w); rig(dt, w);
    },
    dispose() { model.userData.dispose(); for (const o of [plumes, points, dust, tunnel, trails, cockpit]) { o.mesh.geometry.dispose(); o.mesh.material.dispose(); } plasma.group.children.forEach((o) => { o.geometry.dispose(); o.material.dispose(); }); sun.dispose(); },
  };

  function stopAP(user) { ap = null; ship.autopilotActive = false; if (user) bus.emit('toast', { text: 'Otomatik pilot kapandı' }); else input.throttle = 0; }
  function apGoal() { // hedefin güneş alan üç çeyrek yüzü
    const star = ctx.state.bodies[0], R = ap.radius, k = ap.def.kind; if (!star || ap === star || ap.id === star.id) { goal.copy(position).sub(ap.position); goal.y = goal.length() * .22; goal.normalize(); }
    else { goal.copy(star.position).sub(ap.position).normalize(); c.copy(position).sub(ap.position); c.addScaledVector(goal, -c.dot(goal)); c.y *= .3; if (c.lengthSq() < 1e-4) c.set(goal.z, 0, -goal.x); c.normalize(); goal.multiplyScalar(.66).addScaledVector(c, .75); goal.y += .16; goal.normalize(); }
    goal.multiplyScalar(R * (k === 'blackhole' ? 5.5 : k === 'pulsar' ? 7 : 2.6) + 1.5).add(ap.position);
  }
  function scan(bodies) { nearInfo.b = null; nearInfo.d = 1e9; nearInfo.r = 1; for (const o of bodies) { const r = position.distanceTo(o.position), g = r - o.radius; if (g < nearInfo.d) { nearInfo.d = g; nearInfo.b = o; nearInfo.r = r; } } }

  // ---- Uzay uçuşu ----
  function flySpace(dt, w) {
    scan(w.bodies); warpT = -1; const n = nearInfo, R = n.b ? n.b.radius : 100, lim = n.b ? keepOut(n.b.def, R) : 0, alt = Math.max(0, n.r - lim), mx = clamp(input.move.x, -1, 1), my = clamp(input.move.y, -1, 1), brake = input.held.has('brake');
    const close = clamp(1 - alt / (R * .3)), far = n.b ? clamp(R * .1, 3.5, 26) + alt * .42 : 900, cap = Math.min(far, 900); axes();
    if (ap && (Math.hypot(mx, my) > .55 || brake)) stopAP(true);
    let boost = input.held.has('boost') && !brake ? 1 : 0, target, rate = 1.6;
    if (ap) { target = pilot(dt, w, cap); boost = clamp(target / 900) * .55; if (target < spd) rate = 6; }
    else {
      const agile = 1 - .3 * clamp(spd / 1500);
      wx = damp(wx, my * Math.abs(my) ** .4 * .95 * agile, 4.2, dt); wy = damp(wy, -mx * Math.abs(mx) ** .4 * 1.1 * agile, 4.2, dt);
      q.multiply(dq.setFromAxisAngle(c.set(1, 0, 0), wx * dt)).multiply(dq.setFromAxisAngle(c.set(0, 1, 0), wy * dt)); axes();
      thr = clamp(input.throttle); if (boost) thr = Math.max(thr, .85); target = brake ? 0 : thr * lerp(cap, Math.min(far * 2.9, 2900), ship.boostAmount);
      if (brake) rate = 3.2; else if (target < spd) rate = 2.4; else if (boost) rate = 2.2;
      if (n.b) { // yüzeye yakın: eğriliği izle, burnu nazikçe kaldır, ufku hizala
        rad.copy(position).sub(n.b.position).normalize(); const dn = -fwd.dot(rad), k = smooth(0, 1, close);
        c.crossVectors(up, fwd).normalize(); if (k > 0) rotW(c, spd * dt / n.r * k * Math.sqrt(Math.max(0, 1 - dn * dn)));
        const near = smooth(.55, .05, alt / R) * smooth(.02, .5, dn); if (near > 0) { d.copy(rad).addScaledVector(fwd, dn); if (d.lengthSq() < 1e-3) d.copy(up); d.normalize(); c.crossVectors(fwd, d).normalize(); rotW(c, near * (.5 + 1.9 * clamp(spd / (far + 1) * 2)) * dt); }
        axes();
      }
    }
    level(n.b ? close : 0, dt, ap ? 1.2 : .55);
    ship.boostAmount = damp(ship.boostAmount, boost, boost ? 2 : 3, dt);
    const old = spd; spd = damp(spd, target, rate, dt); push = damp(push, clamp((spd - old) / Math.max(dt, 1e-3) / (cap + 40), -1, 1), 3, dt);
    velocity.lerp(c.copy(fwd).multiplyScalar(spd), 1 - Math.exp(-(ap ? 6 : 3) * dt)); position.addScaledVector(velocity, dt); collide(w.bodies, dt); ship.speed = velocity.length();
    thr = ap ? clamp(.35 + apSpd / 900) : clamp(input.throttle * (brake ? .1 : 1)); if (boost && !ap) thr = 1;
  }
  function level(k, dt, rate) { c.copy(UP); if (nearInfo.b) c.lerp(rad.copy(position).sub(nearInfo.b.position).normalize(), k).normalize(); c.applyQuaternion(qi.copy(q).invert()); const h = Math.hypot(c.x, c.y); if (h > .08) q.multiply(dq.setFromAxisAngle(d.set(0, 0, 1), clamp(Math.atan2(-c.x, c.y), -1.2, 1.2) * smooth(.08, .6, h) * rate * dt)); q.normalize(); axes(); }
  function collide(bodies, dt) {
    let hot = 0; for (const o of bodies) {
      const L = keepOut(o.def, o.radius); c.copy(position).sub(o.position); const r = c.length() || 1; c.multiplyScalar(1 / r); const vin = velocity.dot(c), soft = L + o.radius * .06 + .5;
      if (r < soft && vin < 0) velocity.addScaledVector(c, -vin * (1 - Math.exp(-dt * 9 * clamp((soft - r) / (soft - L)))));
      if (r < L) { position.copy(o.position).addScaledVector(c, L); if (vin < 0) velocity.addScaledVector(c, -vin); }
      const k = o.def.kind; if (k === 'star') hot = Math.max(hot, smooth(1.55, 1.05, r / o.radius) * .55); else if (k === 'blackhole') hot = Math.max(hot, smooth(2.5, 1.6, r / o.radius) * .5); else if (k === 'pulsar') hot = Math.max(hot, smooth(3.2, 1.1, r / o.radius) * .6);
    }
    danger = damp(danger, hot, 2.5, dt); if (danger < .002) danger = 0; fx.danger = danger;
  }
  // Otomatik pilot: hedef yönü, yoldaki cisimlerin teğetinden dolaş, yaklaşınca yavaşla, cisme dön
  function pilot(dt, w, cap) {
    c.copy(goal).sub(position); const rem = c.length(), R = ap.radius; let ang;
    if (apPhase === 0) {
      d.copy(c).multiplyScalar(1 / (rem || 1)); let best = rem, hit = null, hc = 0;
      for (const o of w.bodies) { const k = o.def.kind, C = o.radius * (k === 'blackhole' ? 2.8 : k === 'star' ? 1.7 : 1.5) + 2, clr = o === ap || o.id === ap.id ? Math.min(C, goal.distanceTo(o.position) * .82) : C; b.copy(o.position).sub(position); const t = b.dot(d), l2 = b.lengthSq(); if (t <= 0 || t - clr > best) continue; if (l2 - t * t < clr * clr && t < best + clr) { best = t; hit = o; hc = clr; } }
      if (hit) { b.copy(hit.position).sub(position); const t = b.dot(d); off.copy(d).multiplyScalar(t).sub(b); if (off.lengthSq() < hc * hc * 1e-4) off.copy(UP).addScaledVector(d, -d.y); off.normalize(); const L = b.length(); if (L > hc * 1.02) { const s = hc / L * 1.04, cs = Math.sqrt(Math.max(0, 1 - Math.min(1, s * s))); b.multiplyScalar(1 / L); off.addScaledVector(b, -off.dot(b)).normalize(); d.copy(b).multiplyScalar(cs).addScaledVector(off, Math.min(s, 1)).normalize(); } else d.copy(off).multiplyScalar(.6).addScaledVector(b, -.4 / (L || 1)).normalize().addScaledVector(off, .8).normalize(); }
      if (rem < R * .06 + .5) apPhase = 1;
    } else d.copy(ap.position).sub(position).normalize();
    tan.copy(d).applyQuaternion(qi.copy(q).invert()); ang = fwd.angleTo(d);
    look(q2, d, UP); apSpd = damp(apSpd, Math.min(1.15, ang * 1.5 + .02), 3, dt); q.rotateTowards(q2, apSpd * dt); axes();
    wy = damp(wy, clamp(-tan.x * 1.2, -.9, .9), 3, dt); wx = damp(wx, clamp(tan.y * 1.2, -.9, .9), 3, dt);
    if (apPhase === 1 && (ang < .06 || rem > R * 2)) { const name = ap.def.name; stopAP(false); bus.emit('toast', { text: `${name} yörüngesine varıldı` }); return 0; }
    const v = apPhase ? 0 : Math.min(cap * 3, 2900, rem * .95 + .6) * lerp(.06, 1, smooth(.8, .985, Math.cos(ang))); return v;
  }

  // ---- Warp: açık bir yöne hizalan, geril, atla ----
  function warp(dt, w) {
    scan(w.bodies); axes();
    if (warpT < 0) { warpT = 0; if (ap) stopAP(false); warpDir.copy(fwd); for (const o of w.bodies) { c.copy(o.position).sub(position); const t = c.dot(warpDir), C = o.radius * 1.8 + 4; if (t > 0 && c.lengthSq() - t * t < C * C) { off.copy(warpDir).multiplyScalar(t).sub(c); if (off.lengthSq() < 1e-3) off.copy(up); off.normalize(); const L = c.length(); warpDir.copy(c).multiplyScalar(1 / L).multiplyScalar(-.1).addScaledVector(off, 1).normalize(); break; } } }
    warpT += dt; look(q2, warpDir, UP); q.rotateTowards(q2, 1.9 * dt); axes(); tan.copy(warpDir).applyQuaternion(qi.copy(q).invert()); wy = damp(wy, clamp(-tan.x, -.8, .8), 4, dt); wx = damp(wx, 0, 4, dt);
    const go = smooth(.9, 2.2, warpT); ship.boostAmount = damp(ship.boostAmount, warpT > .5 ? 1 : .3, 3, dt); thr = 1; stretch = go; spd = damp(spd, lerp(20, 5200, go * go), 3, dt); push = damp(push, go * .9, 3, dt);
    velocity.copy(fwd).multiplyScalar(spd); position.addScaledVector(velocity, dt); collide(w.bodies, dt); ship.speed = spd;
  }

  // ---- Atmosfer girişi: main konumu taşır, biz duruşu ve kamerayı ----
  function cine(dt, w) {
    scan(w.bodies || []);    rad.copy(position).sub(w.look).normalize(); axes();
    if (cineT < 0) { cineT = 0; ap = null; ship.autopilotActive = false; tan.copy(right).addScaledVector(fwd, .35); const st = w.bodies?.[0]; if (st) tan.addScaledVector(c.copy(st.position).sub(position).normalize(), .8); tan.addScaledVector(rad, -tan.dot(rad)).normalize(); warpDir.copy(tan); oy = op = 0; }
    cineT += dt; tan.copy(warpDir).addScaledVector(rad, -warpDir.dot(rad)).normalize(); const k = smooth(.7, 3.4, cineT);
    // ufkun alçalma açısı: kamera ve burun ufka göre hizalanır
    dip = Math.acos(clamp((w.bodies ? nearInfo.b?.radius ?? 1 : 1) / Math.max(nearInfo.r, .001))); const nose = lerp(Math.PI / 2, dip * .72 - .16, k); c.copy(rad).multiplyScalar(-Math.sin(nose)).addScaledVector(tan, Math.cos(nose) + .02).normalize(); look(q2, c, rad); q.slerp(q2, 1 - Math.exp(-2.6 * dt)); axes();
    { const f = lerp(Math.PI / 2, dip * .72 + .28, k); flow.copy(rad).multiplyScalar(-Math.sin(f)).addScaledVector(tan, Math.cos(f)).normalize(); } wx = Math.sin(time * 7.3) * .05 * ship.entry; wy = Math.sin(time * 5.1) * .06 * ship.entry + .22 * (1 - k) * smooth(0, 1, cineT);
    thr = lerp(.5, .06, ship.entry); ship.boostAmount = damp(ship.boostAmount, 0, 2, dt); spd = damp(spd, 60, 1, dt); velocity.copy(flow).multiplyScalar(spd); ship.speed = spd; push = damp(push, .25 * ship.entry, 2, dt);
  }

  // ---- Atmosferde uçak gibi ----
  function atmo(dt, w) {
    const mx = clamp(input.move.x, -1, 1), my = clamp(input.move.y, -1, 1), brake = input.held.has('brake'), boost = input.held.has('boost') && !brake, F = w.floorY ?? 0, H = w.ceilY ?? 2000, wind = w.env?.wind, wl = wind ? wind.length() : 0, g = .18 + .82 * clamp(wl / 700), y = position.y;
    thr = clamp(input.throttle); const target = boost ? 600 : brake ? 80 : lerp(95, 430, thr), old = spd; spd = damp(spd, target - Math.sin(pitch) * 45, boost ? .9 : .7, dt); ship.boostAmount = damp(ship.boostAmount, boost ? 1 : 0, 2.2, dt); push = damp(push, clamp((spd - old) / dt / 200, -1, 1), 2.5, dt); if (boost) thr = 1; if (brake) thr *= .15;
    const s1 = Math.sin(time * 1.7) * Math.sin(time * .53 + 1), s2 = Math.sin(time * 2.9 + 2) * Math.sin(time * .71), s3 = Math.sin(time * 8.3) * Math.sin(time * 1.1 + 4), T = clamp((H - y) / 260), B = clamp((y - F) / 260);
    wy = damp(wy, -mx * .72, 2.6, dt); const hi = lerp(-.12, 1.05, T), lo = lerp(.12, -1.05, B); wx = damp(wx, my * .8 - (Math.abs(my) < .08 ? pitch * .45 : 0), 3, dt);
    yaw += (wy + s1 * .05 * g) * dt; pitch = clamp(pitch + (wx + s2 * .06 * g) * dt, -1.2, 1.2); if (pitch > hi) pitch = damp(pitch, hi, 2.4, dt); if (pitch < lo) pitch = damp(pitch, lo, 2.4, dt);
    e.set(pitch, yaw, 0, 'YXZ'); q.setFromEuler(e); axes(); bank = bank; wdx = (s1 * .14 + s3 * .035) * g;
    c.copy(fwd).multiplyScalar(spd); if (wind) c.addScaledVector(wind, Math.min(.12, 26 / (wl + 1))); c.y += (s2 * 7 + s3 * 4) * g; velocity.lerp(c, 1 - Math.exp(-3.2 * dt)); position.addScaledVector(velocity, dt); if (position.y > H) position.y = H; if (position.y < F + 6) position.y = F + 6; ship.speed = velocity.length();
  }

  // ---- Işık ve yansıma ortamı ----
  function light(w) {
    if (mode === 'atmo') {
      const u = w.env?.u, cl = w.env?.body?.clouds, st = w.env?.body?.kind === 'star'; if (!u) return; sunDir.copy(u.uSunDir.value); sun.color.copy(u.uSunColor.value); const L = Math.max(sun.color.r, sun.color.g, sun.color.b, .001); sun.color.multiplyScalar(1 / L); sun.intensity = clamp(L, .05, 4) * 1.25;
      hu.uPDir.value.set(0, -1, 0); hu.uPCos.value = 0; col.set(st ? w.env.body.color : cl?.bands[1] ?? w.env.body.color); hu.uPCol.value.copy(col).multiplyScalar(st ? 3 : .34); col.set(st ? 0x200804 : cl?.skyTop ?? 0x406080); hu.uSky.value.copy(col).lerp(u.uFogColor.value, .3).multiplyScalar(.85).addScalar(.02); shade = 1; hu.uIn.value = .8;
    } else {
      const star = ctx.state.bodies[0] || w.bodies?.[0]; if (!star) return; if (w.cinematic) scan(w.bodies); const k = star.def.kind, n = nearInfo;
      sunDir.copy(star.position).sub(position); const Ds = sunDir.length() || 1; sunDir.multiplyScalar(1 / Ds); col.set(star.def.color); const lum = Math.max(col.r, col.g, col.b); col.multiplyScalar(1 / lum); sun.color.setRGB(1, 1, 1).lerp(col, k === 'star' ? clamp(1.25 - (star.def.tempK || 5800) / 6400, .18, .75) : .5); let I = k === 'blackhole' ? 3.4 : k === 'pulsar' ? 3.4 : 5.6, vis = 1;
      const pc = hu.uPCol.value, pd = hu.uPDir.value; pc.setRGB(0, 0, 0); hu.uSky.value.setRGB(.036, .045, .064);
      if (n.b) {
        const R = n.b.radius, r = Math.max(n.r, R * 1.001); pd.copy(n.b.position).sub(position).normalize(); hu.uPCos.value = Math.sqrt(1 - (R / r) * (R / r));
        if (n.b === star) pc.copy(sun.color).multiplyScalar(k === 'blackhole' ? .12 : 3.2);
        else { const ph = -pd.dot(sunDir) * .5 + .5; pc.set(n.b.def.color).multiplyScalar(.95 * smooth(.12, .95, ph)); const t = pd.dot(sunDir) * r; if (t > 0) { const miss = Math.sqrt(Math.max(0, r * r - t * t)); vis = smooth(R * .985, R * 1.03, miss); } } // gezegen gölgesi
      }
      shade = vis; sun.intensity = I * lerp(.015, 1, vis); hu.uIn.value = lerp(1.7, .9, vis);
    }
    c.copy(sunDir).applyQuaternion(qi.copy(q).invert()); c.y += .42 * (1 - Math.abs(c.y)); c.normalize(); /* sırtı aydınlatan küçük sinema hilesi */ sun.position.copy(c).multiplyScalar(13 * S); sunTarget.position.set(0, 0, 0);
  }

  // ---- Görsel efektler ----
  function visuals(dt, w) {
    const bT = mode === 'atmo' ? clamp(wy * 1.35, -1.05, 1.05) + wdx : clamp(wy * .62, -.75, .75); bank = damp(bank, bT, 3.4, dt || 0); lead = damp(lead, wx, 4, dt || 0);
    const jit = (ship.boostAmount * .0035 + ship.entry * .012) * (dt > 0 ? 1 : 0); e.set(lead * .16 + (Math.random() - .5) * jit, wy * .13, bank + (Math.random() - .5) * jit, 'YXZ'); root.quaternion.setFromEuler(e); root.scale.set(S, S, S * (1 + stretch * stretch * .9));
    const ck = CAMS[cam] === 'cockpit' && !w.cinematic; root.visible = !ck; cockpit.mesh.visible = ck; tilt.copy(q).multiply(root.quaternion);
    plumes.u.uT.value = points.u.uT.value = tunnel.u.uT.value = plasma.u.uT.value = cockpit.u.uT.value = hu.uT.value = time;
    const T = plumes.u.uThr; T.value = damp(T.value, thr, 4, dt); plumes.u.uBoost.value = Math.min(1, ship.boostAmount); plumes.u.uAir.value = mode === 'atmo' ? 1 : 0; plumes.u.uGain.value = lerp(1.15, .85, shade); hu.uThr.value = clamp(T.value * .75 + ship.boostAmount * .5, 0, 1.3);
    // RCS: ani dönüşlerde
    rcsT -= dt; if (dt > 0 && rcsT <= 0 && !ck && mode === 'space') { const ax = wx - (w.cinematic ? 0 : input.move.y * .9), ay = wy + (w.cinematic ? 0 : input.move.x * 1.05); if (Math.abs(ax) > .28 || Math.abs(ay) > .28) { rcsT = .055; if (Math.abs(ay) > .28) { const s = Math.sign(ay); points.puff(1.15 * s, -.13, -5, 3 * s, 0, 0); points.puff(-2.9 * s, .44, 3.48, -3 * s, 0, 0); } if (Math.abs(ax) > .28) { const s = Math.sign(ax); points.puff(1.05, .05 * s, -5, 0, 3 * s, 0); points.puff(-1.05, .05 * s, -5, 0, 3 * s, 0); points.puff(2.8, .44 - .2 * s, 3.48, 0, -3 * s, 0); points.puff(-2.8, .44 - .2 * s, 3.48, 0, -3 * s, 0); } } }
    points.u.uPx.value = ctx.renderer.domElement.height * .5 / Math.tan(camera.fov * Math.PI / 360);
    // Toz çizgileri: kutu boyu hızla büyür
    const du = dust.u, v = velocity.length(), at = mode === 'atmo', Lt = at ? 150 : clamp(v * .75, 34, 1500); du.uL.value = snap ? Lt : damp(du.uL.value, Lt, 1.6, dt); const L = du.uL.value, o = du.uOff.value; o.addScaledVector(velocity, dt / L); o.x -= Math.floor(o.x); o.y -= Math.floor(o.y); o.z -= Math.floor(o.z);
    du.uVel.value.copy(velocity).multiplyScalar((at ? .035 : .042) / L).clampLength(0, .16); const vr = clamp(v / (at ? 600 : L * 1.1)); du.uA.value = (w.cinematic || w.warping && warpT > 1.5 ? 0 : 1) * (at ? .05 + vr * .16 : .07 + vr * .9 + ship.boostAmount * .7); if (at) du.uCol.value.copy(hu.uSky.value).multiplyScalar(1.2).addScalar(.25); else du.uCol.value.copy(sun.color).lerp(col.setRGB(.7, .85, 1.2), .45).multiplyScalar(lerp(.35, 1, shade));
    du.uPx.value.set(2 / ctx.renderer.domElement.width, 2 / ctx.renderer.domElement.height); du.uW.value = Math.max(1.1, ctx.renderer.domElement.height / 700);
    // Warp tüneli
    const W = tunnel.u.uW; W.value = w.warping ? smooth(1.0, 2.6, warpT) : 0; tunnel.mesh.visible = W.value > .002; if (tunnel.mesh.visible) tunnel.u.uRot.value.setFromMatrix4(m4.makeRotationFromQuaternion(q));
    // Plazma
    const E = ship.entry; plasma.group.visible = E > .003 && !ck; plasma.u.uE.value = E; hu.uHeat.value = E * 1.15; if (E > 0) { look(q2, flow, up); plasma.group.quaternion.copy(qi.copy(q).invert()).multiply(q2); hu.uFlow.value.copy(flow).applyQuaternion(qi.copy(tilt).invert()); fx.heat = Math.max(fx.heat, E * .75); }
    // Buhar izleri
    if (at && dt > 0) { for (let i = 0; i < 2; i++) tips[i].set(i ? -4.62 : 4.62, 1.1, 4.7).applyQuaternion(tilt).add(position); trails.update(dt, tips, position, clamp(.10 + Math.abs(wy) * .55 + Math.max(0, wx) * .35 + ship.boostAmount * .35) * .6, ship.speed); trails.u.uCol.value.copy(hu.uSky.value).multiplyScalar(.6).add(col.copy(sun.color).multiplyScalar(sun.intensity * .16)); }
    if (ck) { const u = cockpit.u; u.uRot.value.setFromMatrix4(m4.makeRotationFromQuaternion(tilt)); u.uSun.value.copy(sunDir).applyQuaternion(qi.copy(tilt).invert()); u.uSunC.value.copy(sun.color).multiplyScalar(sun.intensity * .5); u.uAmb.value.copy(hu.uPCol.value).multiplyScalar(.25).add(hu.uSky.value); axes(); u.uAtt.value.set(Math.asin(clamp(fwd.y, -1, 1)), Math.atan2(right.y, up.y) + bank); u.uSpd.value = clamp(T.value * .75 + ship.boostAmount * .3); u.uX.value = clamp(ctx.engine.size.w / Math.max(1, ctx.engine.size.h) * 2.05, 1, 2.6); }
  }

  // ---- Kamera ----
  function rig(dt, w) {
    if (!w.cinematic && input.pressed?.('camera')) { cam = (cam + 1) % 3; ctx.store?.set('shipcam', cam); snap = true; oy = op = 0; bus.emit('toast', { text: CAM_TR[CAMS[cam]] }); }
    const cineOn = !!w.cinematic, kind = cineOn ? 'chase' : CAMS[cam], lx = cineOn ? 0 : input.look.x, ly = cineOn ? 0 : input.look.y, held = Math.abs(lx) + Math.abs(ly) > 1e-4; idle = held ? 0 : idle + dt; oy -= lx * 1.1; op += ly * 1.1;
    const ck = kind === 'cockpit'; oy = ck ? clamp(oy, -1.9, 1.9) : oy > Math.PI ? oy - 2 * Math.PI : oy < -Math.PI ? oy + 2 * Math.PI : oy; op = clamp(op, ck ? -.7 : -1.2, ck ? .9 : 1.2); if (idle > 1.4) { const r = smooth(1.4, 2.6, idle) * 2.4; oy = damp(oy, 0, r, dt); op = damp(op, 0, r, dt); }
    const sz = ctx.engine.size, asp = sz.w / Math.max(1, sz.h), portrait = clamp((1 - asp) / .5), base = mode === 'space' ? 62 : 64, vf = clamp(mode === 'space' ? Math.log10(1 + ship.speed) / 3.45 : (ship.speed - 80) / 520), kick = cineOn ? -6 * ship.entry : vf * 7 + ship.boostAmount * 9 + stretch * 26; camKick = damp(camKick, kick, 2.6, dt || 0); if (snap) camKick = kick; const f = Math.min(base + camKick, 108); if (Math.abs(f - camera.fov) > .02) { camera.fov = f; camera.updateProjectionMatrix(); }
    if (cineOn) { // yandan-arkadan, ufuk ve alev görünsün
      const k = smooth(.5, 3.6, cineT); const f = lerp(Math.PI / 2 - .05, dip * .9 + .06, k); c.copy(rad).multiplyScalar(-Math.sin(f)).addScaledVector(tan, Math.cos(f)).normalize(); look(q2, c, rad); oy = lerp(0, -.45, k) + Math.sin(cineT * .5) * .06; op = -.03 * k;
      camQ.slerp(q2, 1 - Math.exp(-2.4 * dt));
    } else if (snap) camQ.copy(q); else camQ.slerp(q, 1 - Math.exp(-(w.warping ? 7 : 4.6) * dt));
    ox = damp(ox, ck ? 0 : wy * .9, 2.5, dt || 0);
    if (ck) { camera.position.copy(position); e.set(op, oy, 0, 'YXZ'); q2.setFromEuler(e); camera.quaternion.copy(q).multiply(dq.identity().slerp(root.quaternion, .75)).multiply(q2); }
    else {
      const D = (kind === 'close' ? lerp(12.5, 17, portrait) : lerp(23, 32, portrait)) * (1 + clamp(push, -.25, 1) * .22 + ship.boostAmount * .10 - stretch * .12) * S * (cineOn ? .92 : 1), H = (kind === 'close' ? .145 : .165 + .015 * portrait) * D;
      e.set(op, oy, 0, 'YXZ'); q2.setFromEuler(e); camera.quaternion.copy(camQ).multiply(q2).multiply(dq.setFromAxisAngle(c.set(0, 0, 1), cineOn ? 0 : bank * .16));
      camera.position.set(ox * S, H, D).applyQuaternion(dq.copy(camQ).multiply(q2)).add(position);
      if (w.bodies) for (const o of w.bodies) { const m = o.radius * (o.def.kind === 'blackhole' ? 1.5 : 1.012) + .62; c.copy(camera.position).sub(o.position); const r = c.length(); if (r < m && r > 0) camera.position.addScaledVector(c, (m - r) / r); }
      else if (w.floorY !== undefined && camera.position.y < w.floorY + 3) camera.position.y = w.floorY + 3;
    }
    const sh = ship.boostAmount * .0016 + (mode === 'atmo' ? .0008 + Math.abs(wdx) * .006 : 0) + danger * .002; if (dt > 0) { camera.rotateX((Math.sin(time * 47) + Math.sin(time * 31.7)) * sh * .5); camera.rotateY((Math.sin(time * 41.3) + Math.sin(time * 28.1)) * sh * .5); }
    snap = false;
  }

  ship.setMode('space'); object.visible = true;
  return ship;
}
