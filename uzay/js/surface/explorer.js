import * as THREE from 'three';
import { clamp, damp, lerp, smooth, disposeTree } from '../core/util.js';
import { createAstronaut } from './explorer-astro.js';
import { createRover } from './explorer-rover.js';
import { createDust, createTracks, createBlobs, createLamp, createPlume, createScanFx, createVisor } from './explorer-fx.js';

// Kâşif: yürüyüş + jet + gezici fiziği, kamera, tarama, izler, fener. Yön: yaw 0 = −Z, pozitif yaw sola döner.
const wrap = (a) => Math.atan2(Math.sin(a), Math.cos(a)), dampA = (a, b, k, dt) => a + wrap(b - a) * (1 - Math.exp(-k * dt));
const SHIP = { x: 13, z: -16, yaw: 2.2 };

export function createExplorer(ctx, env, body, terrain, landmarks) {
  const S = body.surface, G = Math.max(body.gravity || 9.8, .5), vac = (S.pressure || 0) < .0005, low = 1 - smooth(1.8, 4.2, G); // low: 1 = Ay benzeri sekme
  const group = new THREE.Group(), { camera, input, bus } = ctx, pal = S.palette.map((h) => new THREE.Color(h));
  const gear = { uBounce: { value: new THREE.Color() }, uDirtCol: { value: pal[1].clone().lerp(pal[2], .3) }, uLampOn: { value: 0 }, uDirt: { value: .25 } };
  const astro = createAstronaut(ctx, env, gear), rover = createRover(ctx, env, gear, terrain, body.gravity || 9.8);
  const dust = createDust(ctx, env, body, Math.max(body.gravity || 9.8, .6)), tracks = createTracks(ctx, env, body), blobs = createBlobs(env), lamp = createLamp(ctx, env, body, terrain), plume = createPlume(env), scanFx = createScanFx(env), visor = createVisor(env);
  astro.bones[astro.B.chest].add(plume.group); astro.mesh.boundingSphere = new THREE.Sphere(new THREE.Vector3(0, 1, 0), 3);
  group.add(astro.object, rover.object, dust.points, tracks.mesh, blobs.mesh, lamp.group, scanFx.mesh, visor.mesh);

  // ---- durum
  const pos = new THREE.Vector3(0, terrain.heightAt(0, 0), 0), vel = new THREE.Vector3(), nrm = new THREE.Vector3(0, 1, 0), safe = pos.clone(), n2 = new THREE.Vector3(), v1 = new THREE.Vector3(), v2 = new THREE.Vector3(), v3 = new THREE.Vector3(), hand = new THREE.Vector3(), q1 = new THREE.Quaternion(), q2 = new THREE.Quaternion(), e1 = new THREE.Euler(0, 0, 0, 'YXZ');
  let heading = 0, grounded = true, fuel = 1, jumpHeld = 0, wasJump = false, jetOn = false, airT = 0, apex = pos.y, hopT = 0, hopAir = .7, contact = 0, lastPhase = 0, liquidDepth = 0, lavaHeat = 0, alarmT = 0, turnRate = 0, accF = 0, accS = 0, pvF = 0, pvS = 0, dead = false;
  let lampOn = false, lampUser = false, scanning = false, summon = 0, settle = 3, lookIdle = 0, breath = 0, dustAcc = 0, ringAcc = 0, jetI = 0;
  const stamp = [new THREE.Vector3(), new THREE.Vector3()], camS = { pos: new THREE.Vector3(), piv: new THREE.Vector3(), dist: 6.6, fov: 66, roll: 0, mix: 1, from: new THREE.Vector3(), fromQ: new THREE.Quaternion(), orbit: 0, dip: 0, dipV: 0, init: false, py: pos.y };
  const MODES = ['third', 'first', 'cine'], arrival = { t: 0, len: 5.2, on: true, k: 0 };
  const shipPosition = new THREE.Vector3(SHIP.x, terrain.heightAt(SHIP.x, SHIP.z), SHIP.z); let shipObj = null;
  const limit = terrain.limit || terrain.bounds || 3600;

  rover.place(-4.4, -13, .55); terrain.normalAt(0, 0, nrm);
  // Gemi eşzamanlı yazılıyor: varsa ekle
  const only = new URLSearchParams(location.search).get('only')?.split(',');
  if (!only || only.includes('ship')) import('../ship/ship.js').then(({ buildShipModel }) => {
    if (dead || !buildShipModel) return; const m = buildShipModel(ctx.quality); if (!m || !m.children.length) return;
    const b = new THREE.Box3().setFromObject(m); let h = -1e9; for (const [a, c] of [[0, 0], [2.4, 2], [-2.4, 2], [2.4, -2], [-2.4, -2], [0, -4]]) h = Math.max(h, terrain.heightAt(SHIP.x + a, SHIP.z + c)); terrain.normalAt(SHIP.x, SHIP.z, n2);
    m.rotation.y = SHIP.yaw; m.position.set(SHIP.x, lerp(shipPosition.y, h, .6) - (isFinite(b.min.y) ? b.min.y : 0) - .04, SHIP.z); m.traverse((o) => { if (o.isMesh && !o.material.transparent) o.castShadow = o.receiveShadow = true; }); group.add(m); shipObj = m; shipPosition.y = m.position.y;
    blobs.set(2, SHIP.x, shipPosition.y + b.min.y + .06, SHIP.z, n2, SHIP.yaw, 4.6, 7.2, .72);
  }).catch(() => { /* gemi modülü yok */ });

  const api = {
    group, position: pos, velocity: vel, yaw: 0, pitch: .05, mode: 'walk', nearItem: null, scanProgress: 0, fuel: 1, shipPosition, roverPosition: rover.state.position, speed: 0, altitude: 0, grounded: true, cameraMode: 'third', lamp: false, scanning: false, liquid: 0, slope: 0, summoning: false, astronaut: astro, rover, arrival, update, dispose,
    get heading() { return api.mode === 'rover' ? rover.state.yaw : heading; }, get shipDistance() { return Math.hypot(pos.x - SHIP.x, pos.z - SHIP.z); },
    setLamp(v) { lampOn = !!v; lampUser = true; },
    skipArrival() { arrival.on = false; camS.mix = 1; },
    // Işınlama (görev/geliştirme)
    teleport(x, z, yaw = api.yaw) { pos.set(x, terrain.heightAt(x, z), z); vel.set(0, 0, 0); api.yaw = yaw; heading = yaw; camS.init = false; arrival.on = false; camS.mix = 1; safe.copy(pos); },
  };
  const liq = (x, z) => terrain.liquidAt(x, z), kind = S.liquid?.kind, isLava = kind === 'lava';
  const floorAt = (x, z) => { const h = terrain.heightAt(x, z), l = S.liquid ? liq(x, z) : null; liquidDepth = l != null && l > h ? l - h : 0; return liquidDepth ? Math.max(h, l - (isLava ? .02 : 1.15)) : h; };
  const blockLiquid = (x, z) => { if (!S.liquid) return false; const l = liq(x, z); return l != null && l - terrain.heightAt(x, z) > (isLava ? -.05 : .75); };

  // Ayak basımı: iz, toz, ses
  function footfall(left, reach, power) {
    const s = Math.sin(heading), c = Math.cos(heading), side = left ? -.115 : .115, x = pos.x - s * reach + c * side, z = pos.z - c * reach - s * side, y = terrain.heightAt(x, z);
    terrain.normalAt(x, z, n2); const wet = liquidDepth > .04;
    if (!wet) tracks.print(x, y, z, n2, heading + (left ? .09 : -.09), left);
    const d = [.6, .8, 1][ctx.quality.detail];
    if (wet) dust.puff(x, y + liquidDepth, z, 7 * d | 0, vel.x * .4, vel.z * .4, 1.1 + power, .7, .07, .7, 1);
    else { dust.puff(x, y, z, (3 + power * 5) * d | 0, vel.x * .28 - s * -.2, vel.z * .28, vac ? .55 + power * .6 : .22 + power * .25, .35 + power * .4, vac ? .16 : .3, 1.5); }
    gear.uDirt.value = Math.min(.95, gear.uDirt.value + .0022); bus.emit('footstep', { surface: wet ? kind : S.biome });
  }
  function landing(v) {
    astro.impact(v * (low ? 1.25 : .9)); camS.dipV -= v * .35; bus.emit('land', { speed: v });
    const wet = liquidDepth > .1; dust.puff(pos.x, pos.y + (wet ? liquidDepth : 0), pos.z, clamp(v * 5, 3, 26) | 0, vel.x * .3, vel.z * .3, .4 + v * .22, .7 + v * .35, wet ? .08 : vac ? .2 : .42, 1.8, wet ? 1 : 0);
    if (v > 2 && !wet) { tracks.print(pos.x - .13 * Math.cos(heading), pos.y, pos.z + .13 * Math.sin(heading), nrm, heading, true); tracks.print(pos.x + .13 * Math.cos(heading), pos.y, pos.z - .13 * Math.sin(heading), nrm, heading, false); }
    if (v > 9) env.shake = Math.max(env.shake, .35);
  }
  function setMode(m) { if (api.mode !== m) { api.mode = m; } }

  // ---- yaya
  function walk(dt) {
    const mx = clamp(input.move.x, -1, 1), my = clamp(input.move.y, -1, 1), mag = Math.min(1, Math.hypot(mx, my)), sy = Math.sin(api.yaw), cy = Math.cos(api.yaw), sprint = input.held.has('sprint') || input.held.has('boost');
    let dx = -sy * my + cy * mx, dz = -cy * my - sy * mx; const dl = Math.hypot(dx, dz); if (dl > .001) { dx /= dl; dz /= dl; }
    let want = mag < .04 ? 0 : (mag < .55 ? lerp(.5, 1.7, mag / .55) : lerp(1.7, 4.3, (mag - .55) / .45)); if (sprint && mag > .3) want = 6.6;
    const wade = kind && !isLava ? clamp(liquidDepth / 1.1) : 0; want *= 1 - wade * .72;
    const slopeAlong = -(nrm.x * dx + nrm.z * dz) / Math.max(nrm.y, .3); if (grounded) want *= clamp(1 - Math.max(0, slopeAlong) * .75, .25, 1);
    // adım
    const jump = input.held.has('jump') || input.held.has('up'), jdown = (jump && !wasJump) || input.pressed('jump'); wasJump = jump; jumpHeld = jump ? jumpHeld + dt : 0;
    const steep = nrm.y < .74 && grounded, tr = grounded ? lerp(12, 4.6, low) : jetOn ? 4.2 : 1.6, k = steep ? 1.2 : tr;
    vel.x = damp(vel.x, dx * want, k, dt); vel.z = damp(vel.z, dz * want, k, dt);
    if (steep) { const f = Math.max(G, 2.5) * (.74 - nrm.y + .12) * 3.2; vel.x += nrm.x * f * dt; vel.z += nrm.z * f * dt; if (slopeAlong > 0 && want > 0) { const up = -(vel.x * nrm.x + vel.z * nrm.z); if (up > 0) { const l2 = nrm.x * nrm.x + nrm.z * nrm.z + 1e-6; vel.x += nrm.x * up / l2 * .8; vel.z += nrm.z * up / l2 * .8; } } }
    let sp = Math.hypot(vel.x, vel.z);
    // zıplama ve jet
    const near = pos.y - floorAt(pos.x, pos.z) < .3 && vel.y < 1.2;
    if (jdown && (grounded || (near && hopT > 0))) { const h = .46 * Math.pow(9.81 / G, .55); vel.y = Math.sqrt(2 * G * h); grounded = false; hopT = 0; apex = pos.y; astro.impact(-1.2); dust.puff(pos.x, pos.y, pos.z, 6, 0, 0, .5, .8, vac ? .16 : .32, 1.4); bus.emit('jump'); }
    const jet = jump && jumpHeld > .2 && fuel > .01; if (jet !== jetOn) { jetOn = jet; bus.emit('jet', { on: jet }); }
    if (jet) { fuel = Math.max(0, fuel - dt * .24); const top = 4.6; vel.y += (vel.y < top ? G + 3.4 * smooth(top, top - 2.5, vel.y) * (vel.y < 0 ? 2.2 : 1) : G * .9) * dt; grounded = false; hopT = 0; const f = 3.2 * mag; vel.x += dx * f * dt; vel.z += dz * f * dt; if (sp > 8.5) { vel.x *= 8.5 / sp; vel.z *= 8.5 / sp; } }
    else fuel = Math.min(1, fuel + dt * (grounded || hopT > 0 ? .3 : .05));
    // hareket + engeller
    let nx = pos.x + vel.x * dt, nz = pos.z + vel.z * dt; const cr = Math.hypot(nx, nz); if (cr > limit) { nx *= limit / cr; nz *= limit / cr; }
    if (blockLiquid(nx, nz) && pos.y < (liq(nx, nz) ?? -1e9) + (isLava ? .6 : .2)) {
      if (isLava) { const ax = safe.x - pos.x, az = safe.z - pos.z, al = Math.hypot(ax, az) || 1; vel.x = ax / al * 4.5; vel.z = az / al * 4.5; vel.y = Math.max(vel.y, Math.min(3, Math.sqrt(2 * G * .5))); grounded = false; lavaHeat = 1.4; dust.puff(pos.x, pos.y, pos.z, 10, 0, 0, 2.4, 1.4, .06, 1.2, 1); if (alarmT <= 0) { bus.emit('alarm', { type: 'lava' }); alarmT = 4; } nx = pos.x + vel.x * dt; nz = pos.z + vel.z * dt; }
      else { if (!blockLiquid(nx, pos.z)) nz = pos.z; else if (!blockLiquid(pos.x, nz)) nx = pos.x; else if (!blockLiquid(pos.x, pos.z)) { nx = pos.x; nz = pos.z; } else { nx += (safe.x - pos.x) * dt * .35; nz += (safe.z - pos.z) * dt * .35; } vel.x = (nx - pos.x) / Math.max(dt, 1e-3); vel.z = (nz - pos.z) / Math.max(dt, 1e-3); }
    } else if (grounded && !blockLiquid(nx + dx * 1.2, nz + dz * 1.2)) safe.copy(pos);
    if (shipObj) { const a = push(nx, nz, SHIP.x, SHIP.z, SHIP.yaw, 3.4, 1.9); nx = a[0]; nz = a[1]; }
    if (pos.y < rover.state.position.y + 2.2) { const a = push(nx, nz, rover.state.position.x, rover.state.position.z, rover.state.yaw, 1.3, 1.75); nx = a[0]; nz = a[1]; }
    pos.x = nx; pos.z = nz; terrain.collide?.(pos, .35);
    const fy = floorAt(pos.x, pos.z), wasG = grounded; vel.y -= G * dt; pos.y += vel.y * dt;
    if (wasG) { // zemine yapış (düşük kütleçekimde tepe aşınca kısa süre havalanır)
      const stick = (low ? .10 : .26) + sp * dt * 1.25; if (pos.y - fy < stick || pos.y <= fy) { pos.y = fy; vel.y = 0; } else { grounded = false; apex = pos.y; airT = 0; vel.y = Math.max(vel.y, -.2); } }
    else if (pos.y <= fy && vel.y <= .01 + 0) { const v = Math.max(0, -vel.y); pos.y = fy; vel.y = 0; grounded = true; if (hopT <= 0 || v > 2.4) { if (airT > .16) landing(v); hopT = 0; } contact = 0; airT = 0; if (hopT > 0) lopeLand(); }
    else if (pos.y < fy) { pos.y = fy; vel.y = Math.max(0, vel.y); }
    airT = grounded ? 0 : airT + dt; terrain.normalAt(pos.x, pos.z, nrm); sp = Math.hypot(vel.x, vel.z);
    // Ay sekmesi: her temas kısa itişle yeni bir balistik adım
    const lope = low > .3 && want > 1.9 && sp > 1.5 && !jetOn && !steep && wade < .2;
    if (hopT > 0 && !lope && grounded) hopT = 0;
    if (lope && grounded) { contact += dt; if (contact > .1) { hopAir = lerp(.42, .78, clamp((sp - 1.5) / 3.5)); vel.y = G * hopAir / 2 + Math.max(0, slopeAlong) * sp * .85; pos.y += .001; grounded = false; hopT = 1; airT = .001; contact = 0; } }
    const lopeW = hopT > 0 ? 1 : 0, showG = grounded || lopeW;
    // yön
    if (mag > .05) { const th = Math.atan2(-dx, -dz), o = heading; heading = dampA(heading, th, grounded || lopeW ? 8 : 3.5, dt); turnRate = damp(turnRate, dt ? wrap(heading - o) / dt : 0, 8, dt); } else { turnRate = damp(turnRate, 0, 8, dt); if (api.cameraMode === 'first' || scanning) heading = dampA(heading, scanning && api.nearItem ? Math.atan2(-(api.nearItem.position.x - pos.x), -(api.nearItem.position.z - pos.z)) : api.yaw, 5, dt); }
    const hs = Math.sin(heading), hc = Math.cos(heading), vF = -vel.x * hs - vel.z * hc, vS = vel.x * hc - vel.z * hs;
    if (dt > 0) { accF = damp(accF, clamp((vF - pvF) / dt, -14, 14), 8, dt); accS = damp(accS, clamp((vS - pvS) / dt + turnRate * sp * .8, -14, 14), 8, dt); } pvF = vF; pvS = vS;
    // yürüyüş evresi
    const run = lopeW ? 1 : smooth(1.9, 3.1, sp), A = astro.state; let duty, stride;
    if (lopeW) { duty = .16; stride = sp * (hopAir + .12) * 2; A.phase = (A.phase + dt / ((hopAir + .12) * 2)) % 1; }
    else { duty = lerp(.6, .33, run); stride = lerp(.85 + sp * .46, 1.3 + sp * .42, run); if (showG) A.phase = (A.phase + sp * dt / stride) % 1; }
    const reach = Math.min(stride * duty / 2, .46);
    if (!lopeW && grounded && sp > .25) { const p = A.phase, half = p < .5 ? 0 : 1; if (half !== lastPhase) { lastPhase = half; footfall(half === 0, reach, clamp(sp / 8)); } } else if (lopeW) lastPhase = A.phase < .5 ? 0 : 1;
    // jet gazı ve zemin tozu
    jetI = damp(jetI, jetOn ? 1 : 0, 14, dt); plume.set(jetI);
    if (jetOn) { ringAcc += dt * 34; const alt = pos.y - fy; while (ringAcc > 1) { ringAcc--; const a = Math.random() * 6.283, k2 = 1 - clamp(alt / 6); if (Math.random() < .5) dust.spawn(pos.x + hs * .3 + (Math.random() - .5) * .3, pos.y + .75, pos.z + hc * .3 + (Math.random() - .5) * .3, vel.x * .5 + (Math.random() - .5) * .7, vel.y * .3 - 3.2, vel.z * .5 + (Math.random() - .5) * .7, .16, .55, 2); if (k2 > .02 && Math.random() < k2) dust.spawn(pos.x + Math.cos(a) * .4, fy + .04 + liquidDepth, pos.z + Math.sin(a) * .4, Math.cos(a) * (2.2 + Math.random() * 2.4) * k2, .3 + Math.random() * .7, Math.sin(a) * (2.2 + Math.random() * 2.4) * k2, liquidDepth > .1 ? .07 : vac ? .3 : .55, 1.5, liquidDepth > .1 ? 1 : 0); } }
    setMode(jetOn || (!grounded && !lopeW && api.mode === 'jet') ? 'jet' : 'walk');
    // ayakların zemin farkı
    const fl = terrain.heightAt(pos.x - hc * .11, pos.z + hs * .11), fr = terrain.heightAt(pos.x + hc * .11, pos.z - hs * .11), gsl = -(nrm.x * -hs + nrm.z * -hc) / Math.max(.3, nrm.y), pf = (p) => { p %= 1; return p < duty ? reach * (1 - 2 * p / duty) : reach * (-1 + 2 * (p - duty) / (1 - duty)); }, gt = A.gait;
    astro.object.position.copy(pos); astro.object.rotation.set(0, heading, 0);
    astro.update(dt, ctx.state.time, { speed: sp, duty, reach, run, lope: lopeW, grounded, jetting: jetOn, vy: vel.y, accF, accS: accS * .7, footL: grounded ? fl - terrain.heightAt(pos.x, pos.z) + gsl * pf(A.phase) * gt : 0, footR: grounded ? fr - terrain.heightAt(pos.x, pos.z) + gsl * pf(A.phase + .5) * gt : 0, look: wrap(api.yaw - heading), lookP: api.pitch, scan: scanning ? 1 : 0 });
    api.speed = sp; api.altitude = Math.max(0, pos.y - fy); api.slope = Math.acos(clamp(nrm.y));
    breath = damp(breath, clamp(sp / 6 + (jetOn ? .3 : 0)) * (.5 + .5 * Math.sin(ctx.state.time * 2.6)), 2, dt);
  }
  function lopeLand() { const A = astro.state, L = A.phase > .25 && A.phase < .75 ? .5 : 0; A.phase = lerp(A.phase > .75 ? A.phase - 1 : A.phase, L, .7); if (A.phase < 0) A.phase += 1; footfall(L === 0, .2, .55); astro.state.crouchV += .55; camS.dipV -= .12; }
  const po = [0, 0]; // kapsül itme
  function push(x, z, cx, cz, yaw, half, r) { const fx = -Math.sin(yaw), fz = -Math.cos(yaw), rx = x - cx, rz = z - cz, t = clamp(rx * fx + rz * fz, -half, half), px = rx - fx * t, pz = rz - fz * t, d = Math.hypot(px, pz); po[0] = x; po[1] = z; if (d < r && d > 1e-4) { po[0] = cx + fx * t + px / d * r; po[1] = cz + fz * t + pz / d * r; } return po; }

  // ---- gezici
  const roverBlock = (x, z) => { if (Math.hypot(x, z) > limit) return true; if (S.liquid && blockLiquid(x, z)) { if (isLava && alarmT <= 0) { alarmT = 4; bus.emit('alarm', { type: 'lava' }); } if (isLava) lavaHeat = 1; return true; } if (shipObj) { const a = push(x, z, SHIP.x, SHIP.z, SHIP.yaw, 3.6, 2.6); if (a[0] !== x || a[1] !== z) { rover.state.velocity.multiplyScalar(.5); return true; } } return false; };
  function roverFx(dt) {
    const st = rover.state, sp = Math.abs(st.speed), D = [.5, .8, 1][ctx.quality.detail], s = Math.sin(st.yaw), c = Math.cos(st.yaw);
    for (let i = 0; i < 2; i++) { const w = rover.W[4 + i]; if (!w.hit) { stamp[i].y = -1e9; continue; } const d = Math.hypot(w.gx - stamp[i].x, w.gz - stamp[i].z); if (d > .55) { const wet = S.liquid && (liq(w.gx, w.gz) ?? -1e9) > w.h; if (d < 1.6 && stamp[i].y > -1e8 && !wet) { terrain.normalAt(w.gx, w.gz, n2); tracks.track((w.gx + stamp[i].x) / 2, terrain.heightAt((w.gx + stamp[i].x) / 2, (w.gz + stamp[i].z) / 2), (w.gz + stamp[i].z) / 2, n2, Math.atan2(stamp[i].x - w.gx, stamp[i].z - w.gz), d * 1.04); } stamp[i].set(w.gx, w.h, w.gz); } }
    if (sp > 1.2 && st.grounded > .2 && dt > 0) {
      dustAcc += dt * clamp((sp - 1) * 7 + st.slip * 10, 0, 120) * D;
      while (dustAcc > 1) { dustAcc--; const w = rover.W[Math.random() < .7 ? 4 + (Math.random() * 2 | 0) : Math.random() * 4 | 0], wet = S.liquid && (liq(w.gx, w.gz) ?? -1e9) > w.h, k = clamp(sp / 20), dir = Math.sign(st.speed), r = () => Math.random() - .5;
        dust.spawn(w.gx + s * dir * .45 + r() * .3, w.h + .12, w.gz + c * dir * .45 + r() * .3, st.velocity.x * (vac ? .35 : .5) + s * dir * sp * .16 + r() * (1 + k * 2), vac ? .8 + Math.random() * (1 + k * 3.4) : .3 + Math.random() * (.6 + k * 1.6), st.velocity.z * (vac ? .35 : .5) + c * dir * sp * .16 + r() * (1 + k * 2), wet ? .12 : vac ? .42 + k * .5 : .8 + k * 1.1, 1.6 + k * 1.2, wet ? 1 : 0); }
    }
    if (st.landed > 1.2) { const v = st.landed; for (const w of rover.W) dust.puff(w.gx, w.h, w.gz, clamp(v * 2, 2, 7) | 0, st.velocity.x * .4, st.velocity.z * .4, .7 + v * .2, 1 + v * .25, vac ? .5 : 1, 1.8); camS.dipV -= v * .35; bus.emit('land', { speed: v }); env.shake = Math.max(env.shake, clamp(v * .05, 0, .5)); }
  }
  function drive(dt) {
    const b = input.held.has('brake') || input.held.has('jump') ? 1 : 0; rover.update(dt, clamp(input.move.y, -1, 1), clamp(input.move.x, -1, 1), b, roverBlock); settle = 3; roverFx(dt);
    const st = rover.state; if (Math.abs(st.speed) > .5 && terrain.collide?.(st.position, .7)) { st.velocity.x *= .9; st.velocity.z *= .9; } pos.copy(st.position); vel.copy(st.velocity); api.speed = Math.abs(st.speed); fuel = Math.min(1, fuel + dt * .3); heading = st.yaw; api.altitude = st.airTime > .1 ? Math.max(0, pos.y - terrain.heightAt(pos.x, pos.z)) : 0; grounded = st.grounded > .2; gear.uDirt.value = Math.min(.95, gear.uDirt.value + api.speed * dt * .0004); breath = damp(breath, .1, 1, dt);
    // kamera yönü aracı izler; bakış girişi varsa bekler
    if (lookIdle > 1.1 && api.cameraMode !== 'cine') { api.yaw = dampA(api.yaw, st.yaw, 1.1 + api.speed * .09, dt); api.pitch = damp(api.pitch, .02, .8, dt); } else api.yaw += st.yawRate * dt * .85;
  }
  function mount() { summon = 0; api.mode = 'rover'; if (jetOn) { jetOn = false; bus.emit('jet', { on: false }); } plume.set(0); astro.object.visible = false; blobs.set(0, 0, -1e4, 0, nrm, 0, .1, .1, 0); input.setMode?.('rover'); bus.emit('vehicle', { mode: 'rover' }); blend(); scanning = false; stamp[0].y = stamp[1].y = -1e9; }
  function dismount() {
    const st = rover.state; let ok = false; for (const [sx, sz] of [[-2.35, -.6], [2.35, -.6], [0, 4]]) { rover.local(sx, 0, sz, v1); if (!blockLiquid(v1.x, v1.z)) { ok = true; break; } } if (!ok) return; // çevrede güvenli zemin yok
    pos.set(v1.x, floorAt(v1.x, v1.z), v1.z); vel.set(0, 0, 0); st.velocity.x = st.velocity.z = 0; st.speed = 0; safe.copy(pos); grounded = true; hopT = 0; heading = st.yaw; api.mode = 'walk'; astro.object.visible = true; astro.snap(); pvF = pvS = 0; input.setMode?.('walk'); bus.emit('vehicle', { mode: 'walk' }); blend(); settle = 3;
  }
  function blend() { camS.from.copy(camera.position); camS.fromQ.copy(camera.quaternion); camS.mix = 0; }
  function autoRover(dt) { // çağrılınca kendi gelir
    const st = rover.state, dx = pos.x - st.position.x, dz = pos.z - st.position.z, d = Math.hypot(dx, dz); summon -= dt;
    if (d < 5.2) { rover.update(dt, 0, 0, 1, roverBlock); if (Math.abs(st.speed) < 2.5) mount(); return; }
    if (summon <= 0) { const a = api.yaw + 1.57; rover.place(pos.x - Math.sin(a) * 4, pos.z - Math.cos(a) * 4, api.yaw); mount(); return; }
    const e = wrap(Math.atan2(-dx, -dz) - st.yaw); rover.update(dt, Math.abs(e) > 1.7 ? .3 : clamp((d - 3.5) / 14, .2, .85), clamp(-e * 1.8, -1, 1), d < 9 && st.speed > 6 ? 1 : 0, roverBlock); roverFx(dt);
  }
  function vehicle() {
    if (api.mode === 'rover') return dismount();
    if (summon > 0) { summon = .001; return; } const st = rover.state, d = Math.hypot(pos.x - st.position.x, pos.z - st.position.z); if (d < 6.2) return mount();
    bus.emit('toast', { text: 'Gezici yanına geliyor' }); summon = 7;
    if (d > 34) for (let i = 0; i < 8; i++) { const a = api.yaw + Math.PI + (i % 2 ? 1 : -1) * (i >> 1) * .5 + .25, x = pos.x - Math.sin(a) * 26, z = pos.z - Math.cos(a) * 26; terrain.normalAt(x, z, n2); if ((n2.y > .85 && !blockLiquid(x, z)) || i === 7) { rover.place(x, z, wrap(a + Math.PI)); break; } }
  }

  // ---- tarama
  function scan(dt) {
    let best = null, bd = 1e9; for (const it of landmarks?.items || []) { const d = Math.hypot(it.position.x - pos.x, it.position.z - pos.z) - (it.radius || 1); if (d > 12 || Math.abs(it.position.y - pos.y) > 40 + (it.radius || 1)) continue; const ix = it.position.x - pos.x, iz = it.position.z - pos.z, f = (-ix * Math.sin(api.yaw) - iz * Math.cos(api.yaw)) / (Math.hypot(ix, iz) + .01), q = Math.max(d, 0) + 3 - f * 7 + (it.scanned ? 6 : 0); if (q < bd) { bd = q; best = it; } }
    if (best !== api.nearItem && !(scanning && api.nearItem && landmarks.items.includes(api.nearItem) && Math.hypot(api.nearItem.position.x - pos.x, api.nearItem.position.z - pos.z) < api.nearItem.radius + 14)) { api.nearItem = best; api.scanProgress = 0; scanning = false; }
    const it = api.nearItem; let fin = false; if (it && !it.scanned && (input.pressed('scan') || input.held.has('scan'))) scanning = true; if (!it || it.scanned) scanning = false;
    if (scanning) { api.scanProgress = Math.min(1, api.scanProgress + dt / 2.1); if (api.scanProgress >= 1) { it.scanned = true; fin = true; scanning = false; bus.emit('scan', { item: it }); } } else if (!it?.scanned) api.scanProgress = Math.max(0, api.scanProgress - dt); else api.scanProgress = 1;
    api.scanning = scanning; if (api.mode === 'rover') hand.copy(rover.local(-.36, 2.86, -.8, v1)); else { astro.bones[astro.B.handR].getWorldPosition(hand); }
    scanFx.update(dt, scanning || fin ? it : null, scanning ? api.scanProgress : fin ? 1 : 0, hand, fin);
  }

  // ---- kamera
  function cam(dt) {
    const rv = api.mode === 'rover', cm = api.cameraMode, lx = input.look.x, ly = input.look.y; lookIdle = lx || ly ? 0 : lookIdle + dt; api.yaw = wrap(api.yaw - lx); api.pitch = clamp(api.pitch + ly, -1.15, 1.3);
    const asp = camera.aspect || .5, wide = smooth(.75, 1.6, asp), sp = api.speed; if (!camS.init) { camS.init = true; camS.py = pos.y; camS.piv.copy(pos); camS.dist = lerp(7.1, 5.4, wide); }
    // yumuşak takip (dikeyde daha yavaş: sekmeler ekrana yansımasın)
    camS.piv.x = damp(camS.piv.x, pos.x, rv ? 14 : 16, dt); camS.piv.z = damp(camS.piv.z, pos.z, rv ? 14 : 16, dt); const hop = hopT > 0; camS.py = damp(camS.py, pos.y, rv ? 6 : hop ? 3.2 : grounded ? 9 : 7, dt); camS.py = clamp(camS.py, pos.y - 2.2, pos.y + 2.2); camS.piv.y = camS.py;
    camS.dipV += (-90 * camS.dip - 13 * camS.dipV) * Math.min(dt, .04); camS.dip = clamp(camS.dip + camS.dipV * Math.min(dt, .04), -.5, .3);
    let fov = lerp(66, 58, wide), yaw = api.yaw, pit = api.pitch, D, H, side = lerp(.3, .85, wide), tilt = 0;
    if (cm === 'cine') { camS.orbit += dt * .07; yaw += .7 + camS.orbit; pit = clamp(pit * .6 + .03, -.5, .5); D = rv ? 17 : 11; H = rv ? 2.6 : .5; side = 0; fov = lerp(50, 40, wide); }
    else { D = rv ? lerp(11.2, 9.2, wide) + sp * .13 : lerp(7.1, 5.4, wide) + (jetOn ? 1.2 : 0) + clamp(sp / 6.6) * .9; H = rv ? 2.35 : 1.3; if (rv) side = 0; fov += rv ? clamp(sp / 22) * 9 : clamp((sp - 3) / 4) * 3 + (jetOn ? 3 : 0); }
    camS.dist = damp(camS.dist, D, 2.6, dt); D = camS.dist; e1.set(pit, yaw, 0); q1.setFromEuler(e1); v2.set(0, 0, -1).applyQuaternion(q1); v3.set(1, 0, 0).applyQuaternion(q1);
    const eye = rv ? 1.7 : 1.5;
    if (cm === 'first') {
      if (rv) { rover.local(0, 2.02, -2.35, v1); tilt = -rover.state.roll * -.6; e1.set(pit + rover.state.pitch * .7, yaw, tilt); } else { const A = astro.state, b = A.gait * (hop ? 0 : 1); v1.set(pos.x - Math.sin(heading) * .1, pos.y + 1.73 + astro.bones[0].position.y - .962 + camS.dip * .3, pos.z - Math.cos(heading) * .1); e1.set(pit, yaw, Math.cos(A.phase * 6.283 - 1.7) * .006 * b); fov = lerp(72, 62, wide); }
      q1.setFromEuler(e1); fov = Math.min(fov, 76);
    } else {
      // omuz üstü yörünge: eksen baş hizasının üstünde
      v1.set(camS.piv.x, camS.piv.y + eye + H * Math.max(.25, Math.cos(pit)) + camS.dip * .5, camS.piv.z).addScaledVector(v3, side); let d = D, m = 1;
      for (let i = 1; i <= 5; i++) { const f = i / 5 * D, x = v1.x - v2.x * f, z = v1.z - v2.z * f, y = v1.y - v2.y * f, over = terrain.heightAt(x, z) + .45 - y; if (over > .9 && f > 1.6) { d = Math.min(d, f - D / 5 * .6); break; } }
      camS.cd = camS.cd == null ? d : d < camS.cd ? damp(camS.cd, d, 14, dt) : damp(camS.cd, d, 2.5, dt); m = Math.min(camS.cd, D); v1.addScaledVector(v2, -m);
      const gy = Math.max(terrain.heightAt(v1.x, v1.z), S.liquid ? liq(v1.x, v1.z) ?? -1e9 : -1e9) + .38; if (v1.y < gy) v1.y = gy;
      camS.roll = damp(camS.roll, rv ? clamp(rover.state.yawRate * sp * -.004, -.05, .05) - rover.state.roll * -.12 : clamp(-turnRate * sp * .0035, -.03, .03), 4, dt); e1.set(pit, yaw, camS.roll); q1.setFromEuler(e1);
    }
    // varış çekimi: gemi ile astronot aynı karede başlar, omuz arkasına süzülür
    if (arrival.on) {
      arrival.t += dt; if ((Math.abs(input.move.x) + Math.abs(input.move.y) > .1 || lx || ly || input.held.size) && arrival.t > .25) { arrival.on = false; blend(); }
      const k = smooth(.28, 1, arrival.t / arrival.len), s = arrival.t; const ax = lerp(-6.6, -5.2, s / 5), az = lerp(4.9, 6.0, s / 5), ay = Math.max(terrain.heightAt(ax, az) + .55, pos.y + lerp(.75, 1.2, s / 5));
      v2.set(ax, ay, az); v3.set(lerp(2.0, 1.2, s / 5), lerp(shipPosition.y, pos.y, .55) + 2.35, -3.2); camera.up.set(0, 1, 0); camS.m ||= new THREE.Matrix4(); camS.m.lookAt(v2, v3, camera.up); camS.q2 ||= new THREE.Quaternion(); camS.q2.setFromRotationMatrix(camS.m);
      v1.lerpVectors(v2, v1, k); v1.y += Math.sin(k * Math.PI) * .5; q1.copy(q2.copy(camS.q2).slerp(q1, k)); fov = lerp(lerp(52, 40, wide), fov, k); camS.fov = fov; if (arrival.t >= arrival.len) arrival.on = false;
    }
    if (camS.mix < 1) { camS.mix = Math.min(1, camS.mix + dt / .75); const k = smooth(0, 1, camS.mix); v1.lerpVectors(camS.from, v1, k); q1.copy(q2.copy(camS.fromQ).slerp(q1, k)); }
    camera.position.copy(v1); camera.quaternion.copy(q1); camS.fov = damp(camS.fov, fov, 5, dt); if (Math.abs(camera.fov - camS.fov) > .02) { camera.fov = camS.fov; camera.updateProjectionMatrix(); }
    camera.updateMatrixWorld(); const fp = cm === 'first' && camS.mix > .8; if (!rv) { astro.object.visible = !fp; } visor.update(fp ? smooth(.8, 1, camS.mix) * (rv ? .7 : 1) : 0, breath, camera, asp);
  }

  const castP = new THREE.Vector3();
  function shadows() {
    if (terrain.setShadowCaster && ctx.quality.detail === 0) { const rv = api.mode === 'rover'; castP.set(pos.x, pos.y + (rv ? 1.5 : 1), pos.z); terrain.setShadowCaster(castP, rv ? 1.5 : .42); }
    const sun = env.u.uSunDir.value, up = clamp(sun.y * 2 + .2), a = lerp(.4, .62, up);
    if (api.mode !== 'rover') { const alt = pos.y - terrain.heightAt(pos.x, pos.z), k = 1 + alt * .5; blobs.set(0, pos.x, terrain.heightAt(pos.x, pos.z), pos.z, nrm, heading, .46 * k, .5 * k, a / (k * k)); }
    const st = rover.state, h = terrain.heightAt(st.position.x, st.position.z), alt = Math.max(0, st.position.y - h), k = 1 + alt * .12; blobs.set(1, st.position.x, h, st.position.z, rover.normal, st.yaw, 1.9 * k, 3.1 * k, .78 / (k * k));
  }

  function update(dt) {
    if (!isFinite(pos.x + pos.y + pos.z)) { pos.set(0, terrain.heightAt(0, 0), 0); vel.set(0, 0, 0); }
    dt = Math.min(dt, .066); alarmT -= dt; const u = env.u, sun = u.uSunColor.value;
    gear.uBounce.value.copy(pal[1]).lerp(pal[2], .35).multiply(sun).multiplyScalar(.14 * smooth(-.02, .5, u.uSunDir.value.y)); if (env.lamp) { const k = env.lamp.intensity * .035; gear.uBounce.value.r += pal[1].r * k; gear.uBounce.value.g += pal[1].g * k; gear.uBounce.value.b += pal[1].b * k; }
    if (dt > 0) {
      if (input.pressed('vehicle')) vehicle(); if (input.pressed('camera')) { blend(); api.cameraMode = MODES[(MODES.indexOf(api.cameraMode) + 1) % 3]; camS.orbit = 0; }
      if (input.pressed('lamp')) { lampOn = !lampOn; lampUser = true; } if (!lampUser) lampOn = u.uNight.value > .55; else if (u.uNight.value < .3 && !lampOn) lampUser = false;
      if (api.mode === 'rover') drive(dt); else { walk(dt); if (summon > 0) autoRover(dt); else if (settle > 0) { settle -= dt; rover.update(dt, 0, 0, 1, roverBlock); } }
      // lav yakınlığı ısısı
      if (isLava) { const hs = Math.sin(api.heading), hc = Math.cos(api.heading), l = liq(pos.x - hs * 3, pos.z - hc * 3), nearL = l != null && l > terrain.heightAt(pos.x - hs * 3, pos.z - hc * 3) ? .65 : 0; lavaHeat = damp(lavaHeat, nearL, 1.4, dt); if (lavaHeat > .02) env.heat = Math.max(env.heat, Math.min(1, lavaHeat)); }
    }
    api.fuel = fuel; api.grounded = grounded; api.lamp = lampOn; api.liquid = liquidDepth; api.summoning = summon > 0; api.scanProgress = clamp(api.scanProgress);
    cam(dt); if (dt > 0) scan(dt); shadows(); dust.update(dt);
    // fener
    const L = env.lamp; if (L) { const rv = api.mode === 'rover'; if (rv) { rover.local(0, 1.35, -2.45, L.pos); e1.set(rover.state.pitch - .1, rover.state.yaw, 0); } else { L.pos.set(pos.x - Math.sin(heading) * .15, pos.y + 1.78, pos.z - Math.cos(heading) * .15); const dy = clamp(wrap(api.yaw - heading), -.9, .9); e1.set(clamp(api.pitch - .13, -1, .5), heading + dy, 0); } v2.set(0, 0, -1).applyEuler(e1); L.dir.lerp(v2, 1 - Math.exp(-10 * dt)).normalize(); lamp.update(dt, lampOn, rv); gear.uLampOn.value = L.intensity; }
  }
  function dispose() {
    dead = true; [astro, rover, dust, tracks, blobs, lamp, plume, scanFx, visor].forEach((o) => o.dispose()); if (shipObj) disposeTree(shipObj); if (jetOn) bus.emit('jet', { on: false });
  }
  update(0); cam(0);
  return api;
}
