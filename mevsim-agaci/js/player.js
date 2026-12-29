// Player physics and moves (pure). Private fields: pend (drag not applied yet), drift (smoothed speed),
// slip (sideways momentum: ice, barrel shot, vine leap) + slipDecay, tapT (buffered tap), slamT, cloud/cloudT,
// pull (drag while on a vine), offT (no gadget re-entry), fromTheta/fromY (tunnel), lastVy, saidMode.
import {
  GRAVITY, JUMP_V, BOOST_V, RESIN_V, FLY_V, PLAYER_HALF_W, PLAYER_H, ORBIT_R, DUR, BASE_HP,
  AIRJUMP_V, SLAM_V, SLAM_BOUNCE_V, CLIMB_V, WIND_V, wrapAngle, clamp, damp, polar,
} from './config.js';

const FOLLOW = 38;          // how fast the player catches the thumb (1/s): about 26 ms behind
const MAX_V = 3.3;          // rad/s
const MAX_PEND = 0.8;       // longest queued move, so a wild flick doesn't keep running
const EDGE = 0.08;          // extra forgiveness at platform edges, units
const APEX_V = 2.5, APEX_G = 0.85; // a touch of hang time (adds ~0.02 to the height)
const MAX_FALL = -26;
const EXIT_HOP = 9, EXIT_SAFE = 0.8;
const SLIP_MAX = 0.6, SLIP_DECAY = 0.4;
const STAR_ON = 2.2, STAR_CYCLE = 3.2;
const MID = PLAYER_H / 2;

const TAP_KEEP = 0.12, LAND_SOON = 0.1;
const SLAM_HANG = 0.06, SLAM_STEER = 0.4, SMASH_V = -6, SPRING_V = 24;
const CLOUD_T = 0.3, CLOUD_V = 15, CLOUD_SINK = 0.35;
const BARREL_R = 0.8, BARREL_V = 24, BARREL_T = 3, BARREL_ARM = 0.15, BARREL_DECAY = 1.5;
const VINE_X = 0.45, VINE_PULL = 0.7, LEAP_V = 12, LEAP_SIDE = 1.5, LEAP_DECAY = 1.8, OFF_T = 0.5;
const TUNNEL_T = 1.1, TUNNEL_V = 15, TUNNEL_X = 0.6;
const WIND_ACC = 90;        // on top of cancelling gravity

export function createPlayer(mods = {}) {
  const m = { hp: BASE_HP, airV: AIRJUMP_V, magnetDur: DUR.miknatis, flyDur: DUR.ucus, feverDur: DUR.cilgin, shield: false, ...mods };
  return {
    theta: 0, y: 0, vy: JUMP_V, vtheta: 0, alive: true, falling: false, maxY: 0,
    flyT: 0, magnetT: 0, shield: !!m.shield, invulnT: 0, facing: 0, landT: 0, onIce: false,
    mods: m, mode: 'air', gadget: null, modeT: 0, airJumps: 1, slam: false, hp: m.hp, maxHp: m.hp,
    slowT: 0, fever: 0, feverT: 0, combo: 0, comboT: 0,
    pend: 0, drift: 0, slip: 0, slipDecay: SLIP_DECAY, tapT: 0, slamT: 0, cloud: null, cloudT: 0,
    pull: 0, offT: 0, fromTheta: 0, fromY: 0, lastVy: JUMP_V, saidMode: 'air',
  };
}

// ---- damage and rescue (called by other modules) ----
export function hurt(p, bus, enemy) {
  if (!p.alive || p.invulnT > 0 || p.feverT > 0 || p.flyT > 0 || p.mode === 'kovuk' || p.mode === 'fici') return false;
  p.slam = false; p.cloud = null;
  if (p.mode === 'sarmasik') setMode(p, 'air', null, bus);
  if (p.shield) {
    p.shield = false; p.invulnT = 1.2; p.vy = Math.max(p.vy, 11);
    bus.emit('hit', { enemy, shielded: true, hp: p.hp });
    bus.emit('shieldBreak', {});
  } else {
    p.hp -= 1; p.invulnT = 1.8; p.vy = Math.max(p.vy, 10);
    bus.emit('hit', { enemy, shielded: false, hp: p.hp });
  }
  return true;
}

export function rescue(p, y) {
  p.y = y; p.vy = 20; p.invulnT = 2.5; p.airJumps = 1;
  p.mode = 'air'; p.gadget = null; p.modeT = 0;       // the 'mode' event follows in the next update
  p.slam = p.onIce = p.falling = false; p.cloud = null;
  p.pend = p.slip = p.tapT = p.pull = 0;
}

function setMode(p, mode, gadget, bus) {
  const from = p.mode, g = gadget || p.gadget;        // leaving: the event names the gadget that was left
  p.mode = p.saidMode = mode; p.gadget = gadget; p.modeT = 0;
  p.tapT = p.pend = p.pull = 0; p.slam = false; p.cloud = null;
  if (mode === 'air') { p.airJumps = 1; p.offT = OFF_T; }
  else { p.onIce = false; p.slip = 0; p.vtheta = p.drift = 0; }
  bus.emit('mode', { mode, gadget: g, from });
}
function push(p, v, decay) { p.slip = v; p.slipDecay = decay; }

function fall(p, dt) {      // trapezoid step: same jump height at any frame rate
  const g = Math.abs(p.vy) < APEX_V ? GRAVITY * APEX_G : GRAVITY;
  const v = Math.max(MAX_FALL, p.vy - g * dt);
  p.y += (p.vy + v) * 0.5 * dt;
  p.vy = v;
}

function steer(p, input, dt, scale) {
  p.pend = clamp(p.pend + input, -MAX_PEND, MAX_PEND);
  let move = clamp(p.pend * (1 - Math.exp(-FOLLOW * dt)), -MAX_V * dt, MAX_V * dt);
  p.pend -= move;
  move *= scale;
  if (p.slip !== 0) {
    const s = p.slip * dt;
    if (move * s >= 0) move = Math.abs(move) > Math.abs(s) ? move : s;  // same way: no double speed
    else {                                                             // against: the drag brakes the slide
      const left = Math.max(0, Math.abs(p.slip) - Math.abs(move) * 1.5);
      p.slip = Math.sign(p.slip) * left;
      move += s;
    }
    p.slip *= Math.exp(-p.slipDecay * dt);
    if (Math.abs(p.slip) < 0.01) p.slip = 0;
  }
  p.theta += move;
  p.vtheta = move / dt;
  p.drift = damp(p.drift, p.vtheta, 14, dt);
}

// Highest solid platform whose top the feet crossed during this step (both may have moved).
function findLanding(platforms, y0, y1, th0, th1) {
  let best = null;
  for (let i = 0; i < platforms.length; i++) {
    const pl = platforms[i];
    if (pl.broken || !pl.visible || (best && pl.y <= best.y)) continue;
    const top0 = pl.prevY === undefined ? pl.y : pl.prevY;
    const r0 = y0 - top0, r1 = y1 - pl.y;             // feet above the top, before and after
    if (r1 > 0 || r0 < (pl.type === 'cark' ? -0.12 : -1e-6)) continue;
    const f = r0 > r1 ? clamp(r0 / (r0 - r1), 0, 1) : 1;
    const from = pl.prevTheta === undefined ? pl.theta : pl.prevTheta;
    const at = Math.abs(wrapAngle(th0 + (th1 - th0) * f - from - wrapAngle(pl.theta - from) * f));
    const end = Math.abs(wrapAngle(th1 - pl.theta));
    if (Math.min(at, end) <= reach(pl)) best = pl;
  }
  return best;
}
const reach = (pl) => (pl.w / 2 + PLAYER_HALF_W + EDGE) / ORBIT_R;

function bounceV(type, slam) {
  if (type === 'mantar') return BOOST_V;
  if (type === 'recine') return slam ? JUMP_V : RESIN_V;
  if (type === 'yay' && slam) return SPRING_V;
  return slam ? SLAM_BOUNCE_V : JUMP_V;
}

function land(p, pl, time, dt, bus) {
  const slam = p.slam, w = polar(p.theta);
  p.y = pl.y;
  p.slam = false; p.tapT = 0; p.airJumps = 1;
  if (slam && pl.type === 'catlak') {                 // smashed: straight on through
    p.vy = SMASH_V; p.slip = 0;
    pl.broken = true;
    bus.emit('break', { platform: pl, slam: true });
    bus.emit('slamLand', { platform: pl, x: w.x, y: pl.y, z: w.z });
    return;
  }
  p.vy = bounceV(pl.type, slam);
  if (pl.type === 'cark' && pl.prevY !== undefined) p.vy += clamp((pl.y - pl.prevY) / dt, 0, 4);  // a rising seat helps
  p.landT = 0;
  p.onIce = pl.type === 'buz';
  push(p, p.onIce ? clamp(p.drift, -SLIP_MAX, SLIP_MAX) : 0, SLIP_DECAY);
  pl.landedAt = time;
  if (pl.type === 'bulut') { p.cloud = pl; p.cloudT = 0; p.vy = 0; }
  bus.emit('land', { platform: pl, x: w.x, y: pl.y, z: w.z, kind: pl.type });
  if (slam) bus.emit('slamLand', { platform: pl, x: w.x, y: pl.y, z: w.z });
  if (pl.type === 'yaprak') { pl.broken = true; bus.emit('break', { platform: pl, slam }); }
}

// ---- gadgets ----
export const barrelAngle = (g, time) => Math.sin(time * (g.speed ?? 2) + (g.t0 || 0)) * (g.amp ?? 0.6);

function enterGadget(p, gadgets, y0, bus) {           // true when a mode started
  const lo = Math.min(y0, p.y) + MID, hi = Math.max(y0, p.y) + MID;
  for (let i = 0; i < gadgets.length; i++) {
    const g = gadgets[i];
    if (g.used || g.type === 'ruzgar' || g.y > hi + 2 || g.y + (g.h || 0) < lo - 2) continue;
    const dx = Math.abs(wrapAngle(p.theta - g.theta)) * ORBIT_R;
    if (g.type === 'fici') {
      const dy = clamp(g.y, lo, hi) - g.y;
      if (dx * dx + dy * dy < BARREL_R * BARREL_R) { setMode(p, 'fici', g, bus); return true; }
    } else if (p.offT > 0) continue;
    else if (g.type === 'sarmasik') {
      if (dx < VINE_X && !p.slam && p.y + MID > g.y && p.y + MID < g.y + g.h - 0.3) { setMode(p, 'sarmasik', g, bus); return true; }
    } else if (g.type === 'kovuk' && dx < TUNNEL_X && hi > g.y - 0.6 && lo < g.y + 1.1) {
      setMode(p, 'kovuk', g, bus);
      p.fromTheta = p.theta; p.fromY = p.y;
      return true;
    }
  }
  return false;
}

function inWind(p, gadgets) {
  for (let i = 0; i < gadgets.length; i++) {
    const g = gadgets[i];
    if (g.type === 'ruzgar' && !g.used && p.y + MID > g.y && p.y < g.y + g.h
      && Math.abs(wrapAngle(p.theta - g.theta)) * ORBIT_R < g.w / 2) return true;
  }
  return false;
}

function inBarrel(p, time, dt, bus, action) {
  const g = p.gadget, k = 1 - Math.exp(-20 * dt);
  p.theta += wrapAngle(g.theta - p.theta) * k;
  p.y += (g.y - MID - p.y) * k;
  p.vy = 0;
  if (!(action === 'tap' && p.modeT > BARREL_ARM) && p.modeT < BARREL_T) return;
  const angle = barrelAngle(g, time);
  g.used = true;
  setMode(p, 'air', null, bus);
  p.vy = Math.cos(angle) * BARREL_V;
  push(p, Math.sin(angle) * BARREL_V / ORBIT_R, BARREL_DECAY);
  p.vtheta = p.drift = p.slip;
  p.invulnT = Math.max(p.invulnT, 0.5);
  bus.emit('barrelFire', { gadget: g, angle });
}

function onVine(p, input, dt, bus, action) {
  const g = p.gadget;
  p.pull = p.pull * Math.exp(-1.5 * dt) + input * ORBIT_R;
  const lean = clamp(p.pull / VINE_PULL, -1, 1);
  p.theta += wrapAngle(g.theta + lean * 0.25 / ORBIT_R - p.theta) * (1 - Math.exp(-20 * dt));
  p.y += CLIMB_V * dt;
  p.vy = CLIMB_V;
  p.facing = damp(p.facing, lean, 12, dt);
  const pulled = Math.abs(p.pull) >= VINE_PULL, dir = Math.abs(p.pull) > 0.12 ? Math.sign(p.pull) : 0;
  if (action === 'slam') { setMode(p, 'air', null, bus); startSlam(p, bus); return; }
  if (!pulled && action !== 'tap' && p.y + MID < g.y + g.h) return;
  setMode(p, 'air', null, bus);
  p.vy = LEAP_V;
  push(p, dir * LEAP_SIDE, LEAP_DECAY);
}

function inTunnel(p, bus) {
  const g = p.gadget, t = Math.min(1, p.modeT / TUNNEL_T), e = t * t * (3 - 2 * t);
  p.theta = p.fromTheta + wrapAngle(g.exitTheta - p.fromTheta) * e;
  p.y = p.fromY + (g.exitY - p.fromY) * e;
  p.vy = 0;
  if (t < 1) return;
  setMode(p, 'air', null, bus);
  p.vy = TUNNEL_V;
  p.invulnT = Math.max(p.invulnT, 0.5);
}

// ---- air moves ----
function startSlam(p, bus) {
  p.slam = true; p.slamT = 0; p.tapT = 0; p.vy = 0; p.slip = 0; p.onIce = false;
  bus.emit('slamStart', {});
}

function airJump(p, platforms, bus) {
  if (p.airJumps <= 0 && p.feverT <= 0) { p.tapT = 0; return; }
  if (p.vy <= 0 && findLanding(platforms, p.y, p.y + p.vy * LAND_SOON - 0.13, p.theta, p.theta)) { p.tapT = 0; return; }  // the bounce wins
  if (p.vy > p.mods.airV - 1.5) return;               // still shooting up: wait, the tap stays buffered
  if (p.feverT <= 0) p.airJumps--;
  p.tapT = 0; p.slam = false;
  p.vy = p.mods.airV;
  bus.emit('airjump', {});
}

function timers(p, dt, bus) {
  p.landT += dt; p.modeT += dt;
  p.invulnT = Math.max(0, p.invulnT - dt);
  p.offT = Math.max(0, p.offT - dt);
  p.tapT = Math.max(0, p.tapT - dt);
  if (!p.alive) return;
  if (p.magnetT > 0 && (p.magnetT -= dt) <= 0) { p.magnetT = 0; bus.emit('powerEnd', { type: 'miknatis' }); }
  if (p.slowT > 0 && (p.slowT -= dt) <= 0) { p.slowT = 0; bus.emit('powerEnd', { type: 'zaman' }); }
  if (p.feverT > 0) {
    if ((p.feverT -= dt) <= 0) { p.feverT = 0; p.invulnT = Math.max(p.invulnT, EXIT_SAFE); bus.emit('fever', { on: false }); }
  } else if (p.fever >= 1) { p.fever = 0; p.feverT = p.mods.feverDur; bus.emit('fever', { on: true }); }
}

export function updatePlayer(p, inputDTheta, platforms, time, dt, bus, level, action) {
  if (!(dt > 0)) return;
  timers(p, dt, bus);
  if (p.mode !== p.saidMode) { const from = p.saidMode; p.saidMode = p.mode; bus.emit('mode', { mode: p.mode, gadget: p.gadget, from }); }

  if (!p.alive) {
    if (p.mode !== 'air') setMode(p, 'air', null, bus);
    p.pend = p.slip = 0; p.slam = false; p.cloud = null;
    p.vtheta = damp(p.vtheta, 0, 2, dt);
    p.theta += p.vtheta * dt;
    fall(p, dt);
    p.falling = p.vy < 0;
    return;
  }

  // Someone else threw the player up (stomp, hit): that ends a slam and refills the air jump.
  if (p.vy > p.lastVy + 0.5) { p.slam = false; p.cloud = null; p.airJumps = 1; }

  const input = inputDTheta || 0;
  if (p.mode === 'sarmasik' && p.flyT > 0) setMode(p, 'air', null, bus);
  if (p.mode !== 'air') {
    if (p.mode === 'fici') inBarrel(p, time, dt, bus, action);
    else if (p.mode === 'sarmasik') onVine(p, input, dt, bus, action);
    else inTunnel(p, bus);
  } else airborne(p, input, platforms, time, dt, bus, (level && level.gadgets) || NONE, action);

  p.falling = p.vy < 0;
  p.lastVy = p.vy;
  if (p.y > p.maxY) p.maxY = p.y;
}
const NONE = [];

function airborne(p, input, platforms, time, dt, bus, gadgets, action) {
  const th0 = p.theta, y0 = p.y;
  if (p.flyT > 0) { p.slam = false; p.cloud = null; p.tapT = 0; }
  else if (action === 'tap') p.tapT = TAP_KEEP;
  else if (action === 'slam' && !p.slam && !p.cloud) startSlam(p, bus);

  steer(p, input, dt, p.slam ? SLAM_STEER : 1);
  p.facing = damp(p.facing, clamp(p.vtheta / 1.4, -1, 1), 14, dt);

  if (p.flyT > 0) {
    p.onIce = false; p.slip = 0; p.airJumps = 1;
    p.vy = FLY_V;
    p.y += FLY_V * dt;
    if ((p.flyT -= dt) <= 0) {
      p.flyT = 0;
      p.vy = EXIT_HOP;
      p.invulnT = Math.max(p.invulnT, EXIT_SAFE);
      bus.emit('powerEnd', { type: 'ucus' });
    }
    return;
  }

  if (p.cloud) {                                      // sinking into a cloud, then up
    const c = p.cloud;
    p.cloudT += dt;
    const t = Math.min(1, p.cloudT / CLOUD_T);
    p.y = c.y - CLOUD_SINK * t * (2 - t);
    p.vy = 0;
    if (t >= 1 || p.tapT > 0 || Math.abs(wrapAngle(p.theta - c.theta)) > reach(c)) { p.cloud = null; p.tapT = 0; p.vy = CLOUD_V; }
    return;
  }

  if (p.tapT > 0) airJump(p, platforms, bus);

  if (p.slam) {
    p.slamT += dt;
    p.vy = p.slamT <= SLAM_HANG ? 0 : -SLAM_V;
    p.y += p.vy * dt;
  } else if (p.vy <= WIND_V && inWind(p, gadgets)) {
    const v = Math.min(WIND_V, p.vy + WIND_ACC * dt);
    p.y += (p.vy + v) * 0.5 * dt;
    p.vy = v;
    p.airJumps = 1;
  } else fall(p, dt);

  // A platform that was reached first keeps the player out of a gadget below it.
  const pl = p.vy < 0 || (p.vy === 0 && !p.slam) ? findLanding(platforms, y0, p.y, th0, p.theta) : null;
  if (pl) land(p, pl, time, dt, bus);
  enterGadget(p, gadgets, y0, bus);
}

export function updatePlatforms(platforms, time) {
  for (let i = 0; i < platforms.length; i++) {
    const pl = platforms[i];
    if (pl.type === 'hareketli') {
      pl.prevTheta = pl.theta;     // for the swept landing test
      pl.theta = pl.theta0 + Math.sin(time * pl.moveSpeed + (pl.t0 || 0)) * pl.moveAmp;
    } else if (pl.type === 'cark') {
      const a = (pl.t0 || 0) + time * pl.moveSpeed;
      pl.prevTheta = pl.theta; pl.prevY = pl.y;
      pl.theta = pl.theta0 + Math.cos(a) * pl.radius / ORBIT_R;
      pl.y = pl.y0 + Math.sin(a) * pl.radius;
    } else if (pl.type === 'yildiz') {
      const t = (time + (pl.t0 || 0)) % STAR_CYCLE;
      pl.visible = (t < 0 ? t + STAR_CYCLE : t) < STAR_ON;
    }
  }
}
