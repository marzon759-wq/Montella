// Boss fights, pure logic (no Three.js): states, attacks, hazards, hits. boss.js draws what is here.
// Heights b.y / hazard.y are relative to the ring floor (arena.y). Distances are arc length unless named theta.
import { ORBIT_R, ARENA_H, STOMP_V, RESIN_V, PLAYER_H, BOSSES, BOSS_NAMES, SEASON_H, TAU, wrapAngle, clamp, damp, makeRng } from './config.js';

export const INTRO = 1.6;
export const MIN_TELE = 0.7;
const R = ORBIT_R, STOMP_PAD = 0.5, BODY = 0.45;
const RECOVER = 0.7;                 // harmless moment after a weak spell, so nobody is hit while standing there

// hw = half width, top = height of the head, weakTop = the same while dazed, fly = hover height
export const SPECS = {
  salyangoz: { hw: 1.05, top: 2.4, weakTop: 1.9, fly: 0, keep: 0.75, walk: 1.3, cycle: ['sok', 'yuvarlan'] },
  kralice: { hw: 0.85, top: 2.5, weakTop: 2.1, fly: 4.9, keep: 0.35, walk: 4, cycle: ['bal', 'dalis', 'yavru', 'dalis'] },
  kont: { hw: 0.95, top: 2.5, weakTop: 2.1, fly: 4.7, keep: 0.5, walk: 4, cycle: ['tuy', 'karanlik', 'suzulme', 'karanlik'] },
  yeti: { hw: 1.1, top: 2.8, weakTop: 2.2, fly: 0, keep: 0.8, walk: 1.8, cycle: ['yumruk', 'sarkit', 'kartopu', 'sarkit'] },
  ejder: { hw: 0.9, top: 1.8, weakTop: 1.6, fly: 5, keep: 0.5, walk: 4.5, cycle: ['meteor', 'hamle', 'nefes', 'hamle'] },
};

const HAZARDS = 32;
const blank = () => ({ on: false, type: '', theta: 0, y: 0, vt: 0, vy: 0, age: 0, life: 0, warn: 0, w: 0, h: 0, y0: 0, theta0: 0, seed: 0, dead: 0 });

export function createFight() {
  const b = {
    type: 'boss', id: null, name: '', season: 0, loop: 0, hp: 0, maxHp: 0, arena: null,
    state: 'off', t: 0, clock: 0, theta: 0, y: 0, vt: 0, dir: 1, side: 1, kind: '', step: 0, dur: 0, flash: 0, dark: 0,
    markTheta: 0, markT: -1, markDur: 1, beam: false, beamTheta: 0, beamWarn: 0,
    prevY: 0, prevVy: 0, prevSlam: false, hazards: [], rng: makeRng(1), turn: 0, hits: 0,
    run: 0, q: 0, n: 0, last: 0, t0: 0, jumpFrom: 0, jumpTo: 0,
  };
  for (let i = 0; i < HAZARDS; i++) b.hazards.push(blank());
  return b;
}
export function resetFight(b) {
  b.state = 'off'; b.id = null; b.arena = null; b.dark = 0; b.beam = false; b.markT = -1; b.flash = 0;
  for (const h of b.hazards) h.on = false;
}
export const fighting = (b) => b.state !== 'off' && b.state !== 'down';
const harmless = (b) => b.state === 'intro' || b.state === 'weak' || b.state === 'hurt' || b.state === 'down' || b.state === 'recover' || b.state === 'off';
const pace = (b) => 1 + Math.min(3, b.loop) * 0.12;                 // later loops are faster
const tired = (b) => 1 + clamp((b.clock - 25) / 45, 0, 1) * 0.9;     // long fights leave longer openings

function set(b, state) { b.state = state; b.t = 0; b.step = 0; b.vt = 0; b.beam = false; b.markT = -1; }

export function startFight(b, arena, p, bus) {
  resetFight(b);
  b.arena = arena; arena.state = 'fight';
  b.season = arena.n; b.loop = Math.floor(arena.n / BOSSES.length);
  b.id = arena.boss || BOSSES[arena.n % BOSSES.length]; b.name = BOSS_NAMES[b.id];
  b.hp = b.maxHp = 3 + b.loop;
  b.rng = makeRng(arena.n * 977 + Math.floor((p.theta + 4) * 1000));
  b.side = b.rng() < 0.5 ? -1 : 1; b.dir = -b.side;
  b.theta = p.theta + b.side * 0.7;
  b.y = SPECS[b.id].fly; b.clock = 0; b.turn = 0; b.hits = 0;
  b.prevY = p.y; b.prevVy = p.vy; b.prevSlam = false;
  set(b, 'intro');
  bus.emit('bossStart', { id: b.id, name: b.name, maxHp: b.maxHp });
}

// ---- hazards ----
function spawn(b, type, theta, y, o) {
  let h = null;
  for (let i = 0; i < HAZARDS; i++) if (!b.hazards[i].on) { h = b.hazards[i]; break; }
  if (!h) return null;
  h.on = true; h.type = type; h.theta = h.theta0 = theta; h.y = h.y0 = y; h.age = 0; h.dead = 0; h.seed = b.rng();
  h.vt = o.vt || 0; h.vy = o.vy || 0; h.life = o.life || 3; h.warn = o.warn || 0; h.w = o.w || 0.4; h.h = o.h || 0.4;
  return h;
}
const waves = (b, bus) => {
  const v = (5.4 * pace(b)) / R, life = Math.PI / v;
  spawn(b, 'dalga', b.theta + 0.2, 0, { vt: v, life, w: 0.32, h: 0.75 });
  spawn(b, 'dalga', b.theta - 0.2, 0, { vt: -v, life, w: 0.32, h: 0.75 });
  bus.emit('bossImpact', { kind: 'dalga', theta: b.theta, y: b.arena.y });
};
// Falls on a marked spot after `warn` seconds. type: bal | buz | gok | kar (kar flies in an arc from b)
const drop = (b, type, theta, warn, y = 10) => spawn(b, type, theta, y, { warn, life: warn + 0.05, w: 0.55, h: 0.5 });

export const count = (b, type) => { let n = 0; for (const h of b.hazards) if (h.on && h.type === type) n++; return n; };

function moveHazard(b, h, p, dt, bus) {
  h.age += dt;
  switch (h.type) {
    case 'dalga': h.theta += h.vt * dt; break;
    case 'bal': case 'buz': case 'gok': {     // hangs, trembles, then drops fast
      const fall = h.type === 'bal' ? h.warn : 0.42, u = clamp((h.age - (h.warn - fall)) / fall, 0, 1);
      h.y = h.y0 * (1 - u * u);
      if (h.age >= h.warn) {
        bus.emit('bossImpact', { kind: h.type, theta: h.theta, y: b.arena.y });
        if (h.type === 'bal') { h.type = 'leke'; h.age = 0; h.life = 6; h.y = 0; h.w = 0.85; h.warn = 0; } else h.on = false;
      }
      return;
    }
    case 'kar': {
      const u = clamp(h.age / h.warn, 0, 1);
      h.theta = h.theta0 + wrapAngle(h.vt - h.theta0) * u;          // vt holds the target here
      h.y = h.y0 * (1 - u) + 4 * 2.6 * u * (1 - u);
      if (u >= 1) { h.on = false; bus.emit('bossImpact', { kind: 'kar', theta: h.theta, y: b.arena.y }); }
      return;
    }
    case 'tuy':
      if (h.age < h.warn) return;
      h.theta += h.vt * dt; h.y += h.vy * dt;
      if (h.y <= 0.1) { h.y = 0.1; h.vt = h.vy = 0; if (!h.dead) { h.dead = 1; h.life = h.age + 0.6; } }
      break;
    case 'mini': {
      const d = wrapAngle(p.theta - h.theta), py = clamp(p.y - b.arena.y + 0.5, 0.7, 6);
      h.vt = damp(h.vt, Math.sign(d) * Math.min(1, Math.abs(d) * 3) * 2.1 / R, 2.5, dt);
      h.theta += h.vt * dt;
      h.y += clamp(py - h.y, -1.2, 1.2) * dt;
      break;
    }
  }
  if (h.age >= h.life) h.on = false;
}

const dangerous = (h) => {
  switch (h.type) {
    case 'dalga': return h.age > 0.05;
    case 'tuy': return h.age > h.warn && !h.dead;
    case 'mini': return h.age > 0.9;
    case 'leke': return false;
    default: return h.y < 8;
  }
};
function hazardHits(b, h, p, py) {
  if (!dangerous(h)) return false;
  const dx = Math.abs(wrapAngle(p.theta - h.theta)) * R;
  if (h.type === 'dalga') return dx < h.w + 0.12 && py < h.h && py > -0.3;
  const r = h.type === 'mini' ? 0.62 : h.type === 'tuy' ? 0.38 : 0.72, dy = py + BODY - (h.y + 0.25);
  return dx * dx + dy * dy < r * r;
}

// ---- attacks: { tele, start?, tick(b,p,dt,bus) -> true when over, weak } ----
const chase = (b, target, speed, dt) => {
  const d = wrapAngle(target - b.theta), s = clamp(d * 4, -speed / R, speed / R);
  b.vt = damp(b.vt, s, 7, dt);
  b.theta += b.vt * dt;
  if (Math.abs(b.vt) > 0.05) b.dir = Math.sign(b.vt);
};
const faceTo = (b, p) => { const d = wrapAngle(p.theta - b.theta); if (Math.abs(d) > 0.05) b.dir = Math.sign(d); };
const mark = (b, theta, dur) => { b.markTheta = theta; b.markT = 0; b.markDur = dur; };

// Goes to one side of the player while winding up, then rushes along the floor past them.
function rushTele(b, p, dt) {
  const low = b.t / b.dur;
  if (b.t < b.dur * 0.55) chase(b, p.theta + b.side * 1.05, 9, dt); else b.vt = 0;
  b.y = damp(b.y, low > 0.3 ? 0.1 : SPECS[b.id].fly * 0.5, 7, dt);
  b.dir = -b.side;
}
function rush(b, dt, dist, speed) {
  const v = Math.min(speed, 2 + b.t * 16) * pace(b) / R;
  b.vt = b.dir * v; b.theta += b.vt * dt; b.y = damp(b.y, 0.05, 10, dt);
  b.run += v * dt;
  return b.run >= dist;
}

export const ATTACKS = {
  // Snail king: hops in his shell, every landing sends a wave both ways round the ring
  sok: {
    tele: 0.95,
    tick(b, p, dt, bus) {
      const HOP = 0.8, GAP = 0.8, n = b.maxHp - b.hp + 2, k = Math.floor(b.t / (HOP + GAP)), u = b.t - k * (HOP + GAP);
      if (k >= n) return true;
      if (u < HOP) {
        if (b.step === k * 2) { b.step++; b.jumpTo = b.theta + clamp(wrapAngle(p.theta - b.theta), -0.55, 0.55); b.jumpFrom = b.theta; faceTo(b, p); mark(b, b.jumpTo, HOP); }
        const q = u / HOP;
        b.theta = b.jumpFrom + (b.jumpTo - b.jumpFrom) * q; b.y = 4 * 3.6 * q * (1 - q);
      } else { b.y = 0; if (b.step === k * 2 + 1) { b.step++; b.markT = -1; waves(b, bus); } }
      return false;
    },
  },
  // Rolls once around the trunk, then sits there dizzy
  yuvarlan: {
    tele: 1, weak: 3.8,
    start(b, p) { faceTo(b, p); b.run = 0; },
    tick(b, p, dt, bus) {
      const v = Math.min(7.4, 1.5 + b.t * 7) * pace(b) / R;
      b.vt = b.dir * v; b.theta += b.vt * dt; b.run += v * dt;
      b.y = Math.abs(Math.sin(b.run * 2.6)) * 0.22;
      if (b.run < TAU * 1.12) return false;
      b.y = 0; bus.emit('bossImpact', { kind: 'carpma', theta: b.theta, y: b.arena.y });
      return true;
    },
  },
  // Queen bee: flies to and fro above the player, honey falls and leaves sticky spots
  bal: {
    tele: 0.8,
    tick(b, p, dt) {
      chase(b, p.theta + Math.sin(b.t * 2.1) * 1.15 * b.side, 6, dt); b.y = damp(b.y, 5.6, 4, dt);
      const k = Math.floor(b.t / 0.55);
      if (k >= b.step && b.step < 6) { b.step++; drop(b, 'bal', b.theta, 1, b.y + 0.2); }
      return b.t > 3.9;
    },
  },
  // Dives on a marked spot; the last dive leaves her sting stuck in the floor
  dalis: {
    tele: 0.75, weak: 3.7,
    tick(b, p, dt, bus) {
      const AIM = 1, DIVE = 0.36, UP = 0.75, n = 2 + (b.loop > 0 ? 1 : 0);
      if (b.step === 0) { b.step = 1; b.q = 0; b.n = 0; mark(b, p.theta, AIM + DIVE); }
      b.q += dt;
      if (b.q < AIM) {
        b.y = damp(b.y, 5.8, 6, dt);
        if (b.q < AIM * 0.45) { chase(b, p.theta, 9, dt); b.markTheta = b.theta; } else { b.vt = 0; b.theta += wrapAngle(b.markTheta - b.theta) * Math.min(1, dt * 14); }
      } else if (b.q < AIM + DIVE) { const u = (b.q - AIM) / DIVE; b.y = 5.8 * (1 - u * u); } else {
        if (b.step === 1) { b.step = 2; b.n++; b.y = 0; b.markT = -1; bus.emit('bossImpact', { kind: 'dalis', theta: b.theta, y: b.arena.y }); if (b.n >= n) return true; }
        b.y = 5.4 * clamp((b.q - AIM - DIVE - 0.15) / UP, 0, 1);
        if (b.q > AIM + DIVE + UP + 0.15) { b.q = 0; b.step = 1; mark(b, p.theta, AIM + DIVE); }
      }
      return false;
    },
  },
  yavru: {
    tele: 0.85,
    tick(b, p, dt) {
      if (b.step === 0) { b.step = 1; if (count(b, 'mini') < 2) for (const s of [-1, 1]) spawn(b, 'mini', b.theta + s * 0.35, b.y + 0.8, { life: 10, vt: s * 0.8 }); }
      chase(b, p.theta + b.side * 0.8, 3, dt); b.y = damp(b.y, 5.4, 4, dt);
      return b.t > 1.6;
    },
  },
  // Owl count: fans of feathers with gaps between them
  tuy: {
    tele: 0.85,
    tick(b, p, dt) {
      const n = 2 + Math.min(1, b.loop);
      chase(b, p.theta + b.side * 0.55, 2, dt); b.y = damp(b.y, 4.7, 4, dt); faceTo(b, p);
      if (b.step < n && b.t >= b.step * 1.25) {
        b.step++;
        const y = b.y + 1, dx = wrapAngle(p.theta - b.theta) * R, a0 = Math.atan2(dx, -(p.y - b.arena.y + 0.4 - y)), sp = 6.2 * pace(b), odd = b.step % 2 ? 0 : 0.17;
        for (let i = -2; i <= 2; i++) { const a = clamp(a0, -1.1, 1.1) + i * 0.34 + odd; spawn(b, 'tuy', b.theta + Math.sin(a) * 0.12, y, { vt: Math.sin(a) * sp / R, vy: -Math.cos(a) * sp, life: 3, warn: 0.35 }); }
      }
      return b.t > n * 1.25;
    },
  },
  // Two long swoops, low in the middle
  suzulme: {
    tele: 0.95,
    teleTick(b, p, dt) { chase(b, p.theta + b.side * 1.25, 9, dt); b.y = damp(b.y, 4.6, 5, dt); b.dir = -b.side; },
    tick(b, p, dt) {
      const T = 1.55 / pace(b), WAIT = 0.85, k = Math.floor(b.t / (T + WAIT)), u = (b.t - k * (T + WAIT)) / T;
      if (k >= 2) { b.side = -b.side; return true; }
      if (b.step === k) { b.step++; b.dir = wrapAngle(p.theta - b.theta) < 0 ? -1 : 1; b.vt = b.dir * 2.7 / T; mark(b, b.theta + b.dir * 1.35, T / 2); }
      if (u < 1) { b.theta += b.vt * dt; b.y = 0.25 + 4.35 * (2 * u - 1) ** 2; if (u > 0.5) b.markT = -1; } else { b.y = damp(b.y, 4.6, 4, dt); faceTo(b, p); }
      return false;
    },
  },
  // Lights out: only his eyes glow at the side he will rush from
  karanlik: {
    tele: 0.8, weak: 3.6,
    teleTick(b, p, dt) { b.y = damp(b.y, 6, 4, dt); b.dark = Math.min(1, b.dark + dt * 1.6); },
    tick(b, p, dt, bus) {
      if (b.step === 0) {
        b.dark = 1;
        if (b.t < dt * 1.5) { b.side = b.rng() < 0.5 ? -1 : 1; b.theta = p.theta + b.side * 0.95; b.y = 0.1; b.dir = -b.side; b.run = 0; b.dark = 1; }
        if (b.t < 0.7) { b.theta = p.theta + b.side * 0.95; return false; }
        if (b.t < 1.25) return false;
        b.step = 1; b.t0 = b.t;
      }
      const v = Math.min(7.6, 2 + (b.t - b.t0) * 16) * pace(b) / R;
      b.vt = b.dir * v; b.theta += b.vt * dt; b.run += v * dt;
      b.dark = Math.max(0, 1 - b.run / 1.8);
      if (b.run < 2.3) return false;
      b.dark = 0; bus.emit('bossImpact', { kind: 'carpma', theta: b.theta, y: b.arena.y });
      return true;
    },
  },
  // Yeti: three ground pounds, a wave each
  yumruk: {
    tele: 0.9,
    tick(b, p, dt, bus) {
      const GAP = 1.15 / Math.min(1.2, pace(b)), n = 3;
      if (b.t >= b.step * GAP && b.step < n) { b.step++; waves(b, bus); faceTo(b, p); }
      return b.t > n * GAP;
    },
  },
  kartopu: {
    tele: 0.8,
    tick(b, p, dt) {
      const GAP = 0.72; faceTo(b, p);
      if (b.t >= b.step * GAP && b.step < 5) {
        const lead = clamp((p.vtheta || 0) * 0.35, -0.5, 0.5) * (b.step % 2), h = spawn(b, 'kar', b.theta + b.dir * 0.2, 2.4, { warn: 1.05, life: 2 });
        if (h) h.vt = p.theta + lead;
        b.step++;
      }
      return b.t > 5 * GAP + 0.6;
    },
  },
  // Roars until icicles come down; the last one lands on his own head
  sarkit: {
    tele: 0.9, weak: 3.8,
    tick(b, p, dt) {
      const n = 7 + Math.min(3, b.loop) + (b.maxHp - b.hp), GAP = 0.3;
      if (b.step < n && b.t >= b.step * GAP) { b.step++; drop(b, 'buz', p.theta + (b.step % 3 === 1 ? 0 : (b.rng() * 2 - 1) * 1.7), 1.15); }
      if (b.step === n && b.t >= n * GAP + 0.3) { b.step++; b.last = b.t; drop(b, 'buz', b.theta, 1.0); }
      return b.step > n && b.t > b.last + 0.78;
    },
  },
  // Moon dragon: meteor rain
  meteor: {
    tele: 0.9,
    tick(b, p, dt) {
      const n = 9 + Math.min(4, b.loop * 2), GAP = 0.36;
      chase(b, p.theta + b.side * 0.8, 2.5, dt); b.y = damp(b.y, 6, 3, dt);
      if (b.step < n && b.t >= b.step * GAP) { b.step++; drop(b, 'gok', p.theta + (b.step % 3 === 1 ? 0 : (b.rng() * 2 - 1) * 1.7), 1.2); }
      return b.t > n * GAP + 0.9;
    },
  },
  // A slanting beam of stars sweeps over the player and comes back
  nefes: {
    tele: 1.05,
    teleTick(b, p, dt) {
      if (b.t < b.dur * 0.45) { chase(b, p.theta - b.side * 0.5, 8, dt); b.beamTheta = p.theta + b.side * 1.05; } else b.vt = 0;
      b.y = damp(b.y, 4.2, 5, dt); b.beamWarn = b.t / b.dur; b.dir = b.side;
    },
    tick(b, p, dt) {
      const T = 2.6, v = 3.5 * pace(b) / R;
      const back = b.t > T && b.t < T + 0.5;                       // a short pause, then the way back
      b.beam = !back; b.beamWarn = back ? 1 : 0; b.dir = b.side;
      if (!back) { const s = b.t < T ? -b.side : b.side; b.beamTheta += s * v * dt; b.theta += s * v * 0.55 * dt; b.dir = Math.sign(wrapAngle(b.beamTheta - b.theta)) || b.dir; }
      return b.t > T * 2 + 0.5;
    },
  },
  hamle: {
    tele: 1.1, weak: 3.8,
    teleTick: rushTele,
    start(b) { b.run = 0; },
    tick(b, p, dt, bus) {
      if (!rush(b, dt, 2.7, 8)) return false;
      bus.emit('bossImpact', { kind: 'carpma', theta: b.theta, y: b.arena.y });
      return true;
    },
  },
};

// ---- one step ----
// events: reads p after updatePlayer moved it. hurt(p, bus, enemy) comes from player.js.
export function stepFight(b, level, p, dt, bus, hurt) {
  if (b.state === 'off' || !(dt > 0)) return;
  const spec = SPECS[b.id];
  b.t += dt; b.flash = Math.max(0, b.flash - dt * 4);
  if (b.state !== 'down') b.clock += dt;
  if (b.markT >= 0) b.markT += dt;
  if (b.state !== 'tele' && b.state !== 'act') b.dark = Math.max(0, b.dark - dt * 2.5);
  const a = ATTACKS[b.kind];

  switch (b.state) {
    case 'intro': faceTo(b, p); if (b.t >= INTRO) set(b, 'idle'); break;
    case 'idle': case 'recover': {
      if (b.state === 'idle') {
        chase(b, p.theta + b.side * spec.keep, spec.walk, dt);
        faceTo(b, p);
      } else b.vt = 0;
      b.y = damp(b.y, spec.fly + (spec.fly ? Math.sin(b.clock * 1.7) * 0.25 : 0), spec.fly ? 3 : 9, dt);
      if (b.t < (b.state === 'idle' ? 0.85 * tired(b) : RECOVER)) break;
      if (b.state === 'recover') { set(b, 'idle'); break; }
      set(b, 'tele');
      b.kind = spec.cycle[b.turn++ % spec.cycle.length];
      b.dur = Math.max(MIN_TELE, ATTACKS[b.kind].tele);
      faceTo(b, p);
      bus.emit('bossAttack', { kind: b.kind, boss: b.id });
      break;
    }
    case 'tele':
      if (a.teleTick) a.teleTick(b, p, dt, bus);
      else { b.vt = 0; b.y = damp(b.y, spec.fly, 5, dt); faceTo(b, p); }
      if (b.t >= b.dur) { const beam = b.beamTheta; set(b, 'act'); b.beamTheta = beam; if (a.start) a.start(b, p); }
      break;
    case 'act':
      if (a.tick(b, p, dt, bus)) {
        if (a.weak) { set(b, 'weak'); b.dur = a.weak * tired(b); b.y = 0; } else { set(b, 'idle'); b.side = b.rng() < 0.5 ? -1 : 1; }
        b.beamWarn = 0;
      }
      break;
    case 'weak': b.y = damp(b.y, 0, 14, dt); if (b.t >= b.dur) set(b, 'recover'); break;
    case 'hurt': b.y = damp(b.y, spec.fly * 0.7, 4, dt); if (b.t >= 1.15) set(b, 'recover'); break;
    case 'down': if (b.t >= 2) resetFight(b); break;
  }
  if (b.state === 'off') return;
  b.theta = wrapAngle(b.theta);

  const py = p.y - b.arena.y, dx = wrapAngle(p.theta - b.theta) * R, playerOk = p.alive && p.mode !== 'kovuk' && p.mode !== 'fici';
  const slam = p.slam || b.prevSlam;
  const enemy = b;

  // The feet crossed the head on the way down in this step (even if the same step already bounced off the floor)
  const top = b.y + (b.state === 'weak' ? spec.weakTop : spec.top), wasAbove = b.prevY >= top - 0.02;
  if (playerOk && b.state !== 'down' && b.prevVy <= 0.01 + 26 * dt && wasAbove && py < top && Math.abs(dx) < spec.hw + STOMP_PAD) {
    p.y = b.arena.y + top; p.slam = false; p.slip = 0;
    if (p.airJumps !== undefined) p.airJumps = Math.max(1, p.airJumps);
    if (b.state === 'weak') {
      p.vy = slam ? STOMP_V + 2 : STOMP_V;
      p.invulnT = Math.max(p.invulnT, 0.5);
      if (p.fever !== undefined && !(p.feverT > 0)) p.fever = Math.min(1, p.fever + 0.12);
      b.hp = Math.max(0, b.hp - (slam ? 2 : 1)); b.hits++; b.flash = 1;
      bus.emit('bossHit', { hp: b.hp, theta: b.theta, y: b.arena.y + top, slam });
      if (b.hp <= 0) win(b, level, p, bus); else set(b, 'hurt');
    } else {
      p.vy = STOMP_V - 2;                                    // armour: just a bounce, no harm either way
      bus.emit('bossImpact', { kind: 'zirh', theta: b.theta, y: b.arena.y + top });
    }
  } else if (playerOk && !harmless(b) && !(b.dark > 0.5 && b.step === 0)) {
    // Side contact: a slightly smaller, rounded box
    const cy = b.y + spec.top * 0.48, ex = dx / (spec.hw + 0.12), ey = (py + BODY - cy) / (spec.top * 0.48 + 0.3);
    if (ex * ex + ey * ey < 1) hurt(p, bus, enemy);
  }

  if (b.state !== 'down' && b.state !== 'off') {
    const landed = b.prevVy < 0 && p.vy > 0 && py < 0.4;
    for (let i = 0; i < HAZARDS; i++) {
      const h = b.hazards[i];
      if (!h.on) continue;
      moveHazard(b, h, p, dt, bus);
      if (!h.on || !playerOk) continue;
      if (h.type === 'leke') { if (landed && Math.abs(wrapAngle(p.theta - h.theta)) * R < h.w) { p.vy = Math.min(p.vy, RESIN_V); bus.emit('bossImpact', { kind: 'yapis', theta: h.theta, y: b.arena.y }); } continue; }
      if (h.type === 'mini' && h.age > 0.5) {                // small bees can be stomped
        const hx = Math.abs(wrapAngle(p.theta - h.theta)) * R, ht = h.y + 0.35;
        if (hx < 0.8 && (b.prevVy < 0 || slam) && b.prevY >= ht - 0.15 && py < ht + 0.1) {
          h.on = false; p.vy = STOMP_V; if (p.airJumps !== undefined) p.airJumps = Math.max(1, p.airJumps);
          bus.emit('stomp', { enemy: { type: 'ari', theta: h.theta, y: b.arena.y + h.y, dead: true } });
          continue;
        }
      }
      if (hazardHits(b, h, p, py)) { hurt(p, bus, enemy); if (h.type !== 'dalga') { h.on = false; bus.emit('bossImpact', { kind: h.type, theta: h.theta, y: b.arena.y + h.y }); } }
    }
    if (b.beam && playerOk && beamDistance(b, p.theta, py + BODY) < 0.5) hurt(p, bus, enemy);
  }
  b.prevY = p.y - b.arena.y; b.prevVy = p.vy; b.prevSlam = !!p.slam;
}

// Distance from a point to the beam (head -> spot on the floor) in the unrolled plane
export function beamDistance(b, theta, y) {
  const x1 = wrapAngle(b.beamTheta - b.theta) * R, y0 = b.y + 0.7, x = wrapAngle(theta - b.theta) * R;
  const t = clamp((x * x1 + (y - y0) * -y0) / (x1 * x1 + y0 * y0), 0.12, 1);
  return Math.hypot(x - x1 * t, y - y0 + y0 * t);
}

let nextId = 9e6;
// Sorted insert: level.prune may rely on ascending heights.
function insert(list, o) { let i = list.length; while (i > 0 && list[i - 1].y > o.y) i--; list.splice(i, 0, o); }

function win(b, level, p, bus) {
  const y = b.arena.y, wind = b.arena.exitTheta ?? p.theta, exitY = b.arena.exitY ?? (b.season + 1) * SEASON_H;
  // A trail of seeds along the ring, the short way from the player to the wind
  const way = wrapAngle(wind - p.theta), n = Math.max(4, Math.round(Math.abs(way) * R / 0.85));
  for (let i = 1; i <= n; i++) insert(level.items, { id: nextId++, type: 'tohum', theta: wrapAngle(p.theta + way * i / n), y: y + 1.1 + 0.9 * Math.abs(Math.sin(i * 0.7)), taken: false });
  set(b, 'down'); b.arena.state = 'done';
  for (const h of b.hazards) h.on = false;
  for (let i = 0; i < 12; i++) insert(level.items, { id: nextId++, type: 'tohum', theta: wrapAngle(b.theta + (i - 5.5) * 0.15), y: y + 2.4 + 1.8 * Math.sin(((i + 0.5) / 12) * Math.PI) + (i % 2) * 0.7, taken: false });
  insert(level.items, { id: nextId++, type: 'kalp', theta: b.theta, y: y + 2.2, taken: false });
  if (level.gadgets) insert(level.gadgets, { id: nextId++, type: 'ruzgar', theta: wind, y, h: exitY - y + 1, w: 8, used: false });
  bus.emit('bossDown', { id: b.id, theta: b.theta, x: Math.sin(b.theta) * R, y: y + 1.2, z: Math.cos(b.theta) * R });
}

// The thorn dome over the arena: nothing passes until the boss is beaten. Returns the arena that needs drawing or null.
export function stepBarrier(level, p, prevY, bus) {
  let near = null;
  const list = level.arenas || [];
  for (let i = 0; i < list.length; i++) {
    const a = list[i], top = a.y + ARENA_H;
    if (a.state === 'done' || p.y > top + 1) continue;
    if (!near || a.y < near.y) near = a;
    const head = top - PLAYER_H;
    if (p.alive && p.mode !== 'kovuk' && p.y > head && prevY <= top) {
      p.y = head;
      if (p.vy > 0) { p.vy = -Math.min(9, 3 + p.vy * 0.25); bus.emit('barrierHit', { x: Math.sin(p.theta) * R, y: top, z: Math.cos(p.theta) * R }); }
      if (p.flyT > 0) p.flyT = 1e-4;                         // the dandelion lets go
    }
  }
  return near;
}
