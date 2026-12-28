// Player physics (pure). Extra private fields: pend (drag not applied yet), drift (smoothed speed), slip (ice momentum).
import {
  GRAVITY, JUMP_V, BOOST_V, RESIN_V, FLY_V, PLAYER_HALF_W, ORBIT_R,
  wrapAngle, clamp, damp, polar,
} from './config.js';

const FOLLOW = 30;          // how fast the player catches the thumb (1/s): about 35 ms behind
const MAX_V = 3;            // rad/s
const MAX_PEND = 0.8;       // longest queued move, so a wild flick doesn't keep running
const EDGE = 0.08;          // extra forgiveness at platform edges, units
const APEX_V = 2.5, APEX_G = 0.85; // a touch of hang time (adds ~0.02 to the height)
const MAX_FALL = -26;
const EXIT_HOP = 9, EXIT_SAFE = 0.8;
const SLIP_MAX = 0.6, SLIP_DECAY = 0.4;
const STAR_ON = 2.2, STAR_CYCLE = 3.2;

export function createPlayer() {
  return {
    theta: 0, y: 0, vy: JUMP_V, vtheta: 0, alive: true, falling: false, maxY: 0,
    flyT: 0, magnetT: 0, shield: false, invulnT: 0, facing: 0, landT: 0, onIce: false,
    pend: 0, drift: 0, slip: 0,
  };
}

function fall(p, dt) {      // trapezoid step: same jump height at any frame rate
  const g = Math.abs(p.vy) < APEX_V ? GRAVITY * APEX_G : GRAVITY;
  const v = Math.max(MAX_FALL, p.vy - g * dt);
  p.y += (p.vy + v) * 0.5 * dt;
  p.vy = v;
}

function steer(p, input, dt) {
  p.pend = clamp(p.pend + input, -MAX_PEND, MAX_PEND);
  let move = clamp(p.pend * (1 - Math.exp(-FOLLOW * dt)), -MAX_V * dt, MAX_V * dt);
  p.pend -= move;
  if (p.slip !== 0) {
    const s = p.slip * dt;
    if (move * s >= 0) move = Math.abs(move) > Math.abs(s) ? move : s;  // same way: no double speed
    else {                                                             // against: the drag brakes the slide
      const left = Math.max(0, Math.abs(p.slip) - Math.abs(move) * 1.5);
      p.slip = Math.sign(p.slip) * left;
      move += s;
    }
    p.slip *= Math.exp(-SLIP_DECAY * dt);
    if (Math.abs(p.slip) < 0.01) p.slip = 0;
  }
  p.theta += move;
  p.vtheta = move / dt;
  p.drift = damp(p.drift, p.vtheta, 14, dt);
}

// Highest solid platform whose top the feet crossed during this step.
function findLanding(platforms, y0, y1, th0, th1) {
  let best = null;
  for (let i = 0; i < platforms.length; i++) {
    const pl = platforms[i];
    if (pl.broken || !pl.visible || pl.y > y0 + 1e-6 || pl.y < y1 || (best && pl.y <= best.y)) continue;
    const f = y0 > y1 ? (y0 - pl.y) / (y0 - y1) : 1;
    const from = pl.prevTheta === undefined ? pl.theta : pl.prevTheta;
    const at = Math.abs(wrapAngle(th0 + (th1 - th0) * f - from - wrapAngle(pl.theta - from) * f));
    const end = Math.abs(wrapAngle(th1 - pl.theta));
    if (Math.min(at, end) <= (pl.w / 2 + PLAYER_HALF_W + EDGE) / ORBIT_R) best = pl;
  }
  return best;
}

function land(p, pl, time, bus) {
  p.y = pl.y;
  p.vy = pl.type === 'mantar' ? BOOST_V : pl.type === 'recine' ? RESIN_V : JUMP_V;
  p.landT = 0;
  p.onIce = pl.type === 'buz';
  p.slip = p.onIce ? clamp(p.drift, -SLIP_MAX, SLIP_MAX) : 0;
  pl.landedAt = time;
  const w = polar(p.theta);
  bus.emit('land', { platform: pl, x: w.x, y: pl.y, z: w.z, kind: pl.type });
  if (pl.type === 'yaprak') { pl.broken = true; bus.emit('break', { platform: pl }); }
}

export function updatePlayer(p, inputDTheta, platforms, time, dt, bus) {
  if (!(dt > 0)) return;
  p.landT += dt;
  p.invulnT = Math.max(0, p.invulnT - dt);

  if (!p.alive) {
    p.pend = p.slip = 0;
    p.vtheta = damp(p.vtheta, 0, 2, dt);
    p.theta += p.vtheta * dt;
    fall(p, dt);
    p.falling = p.vy < 0;
    return;
  }

  if (p.magnetT > 0 && (p.magnetT -= dt) <= 0) { p.magnetT = 0; bus.emit('powerEnd', { type: 'miknatis' }); }

  const th0 = p.theta, y0 = p.y;
  steer(p, inputDTheta || 0, dt);
  p.facing = damp(p.facing, clamp(p.vtheta / 1.5, -1, 1), 12, dt);

  if (p.flyT > 0) {
    p.onIce = false; p.slip = 0;
    p.vy = FLY_V;
    p.y += FLY_V * dt;
    if ((p.flyT -= dt) <= 0) {
      p.flyT = 0;
      p.vy = EXIT_HOP;
      p.invulnT = Math.max(p.invulnT, EXIT_SAFE);
      bus.emit('powerEnd', { type: 'ucus' });
    }
  } else {
    fall(p, dt);
    if (p.vy <= 0) {
      const pl = findLanding(platforms, y0, p.y, th0, p.theta);
      if (pl) land(p, pl, time, bus);
    }
  }
  p.falling = p.vy < 0;
  if (p.y > p.maxY) p.maxY = p.y;
}

export function updatePlatforms(platforms, time) {
  for (let i = 0; i < platforms.length; i++) {
    const pl = platforms[i];
    if (pl.type === 'hareketli') {
      pl.prevTheta = pl.theta;     // for the swept landing test
      pl.theta = pl.theta0 + Math.sin(time * pl.moveSpeed + (pl.t0 || 0)) * pl.moveAmp;
    } else if (pl.type === 'yildiz') {
      const t = (time + (pl.t0 || 0)) % STAR_CYCLE;
      pl.visible = (t < 0 ? t + STAR_CYCLE : t) < STAR_ON;
    }
  }
}
