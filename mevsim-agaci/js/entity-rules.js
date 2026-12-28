// Pure rules for items and enemies: movement, magnet, collisions, combo. Runs in node, no Three.js.
import { ORBIT_R, STOMP_V, DUR, wrapAngle } from './config.js';

export const REACH = 22;         // ignore things further than this from the player (height)
export const ITEM_R = 0.75;
export const ENEMY_R = 0.55;
export const STOMP_HALF_W = 0.75; // a stomp is wider than a hit: feels fair
export const COMBO_GAP = 1.6;
export const MAGNET_R = 4.5;
export const FLY_PULL_R = 2.8;
export const SHIELD_KICK = 11;
export const DIKEN_H = 0.32;     // a caterpillar's y is the platform surface it stands on; its centre is this much higher
const BODY = 0.45;               // player's body centre above the feet

export const createRules = () => ({ combo: 0, lastSeed: -99 });
export function resetRules(s) { s.combo = 0; s.lastSeed = -99; }

export function moveEnemy(e, time) {
  if (e.type === 'diken') return;
  if (e.baseY === undefined) e.baseY = e.y;
  const a = time * e.speed + e.t0;
  e.theta = e.theta0 + Math.sin(a) * e.range;
  if (e.type === 'baykus') e.y = e.baseY + Math.sin(time * 1.7 + e.t0 * 1.3) * 0.6;
}

// Draws a seed toward the player. item.pull = seconds it has been attracted (0/undefined = resting).
function attract(it, p, dt) {
  const dx = wrapAngle(p.theta - it.theta) * ORBIT_R, dy = p.y + BODY - it.y;
  const d = Math.hypot(dx, dy);
  const range = p.magnetT > 0 ? MAGNET_R : p.flyT > 0 ? FLY_PULL_R : 0;
  if (d > range && !(it.pull > 0 && d < 7)) { it.pull = 0; return; }
  it.pull = (it.pull || 0) + dt;
  const step = Math.min(1, ((5 + it.pull * 45) * dt) / (d || 1));
  it.theta += (dx * step) / ORBIT_R;
  it.y += dy * step;
}

function take(s, it, p, time, bus) {
  it.taken = true;
  if (it.type === 'tohum') {
    s.combo = time - s.lastSeed <= COMBO_GAP ? s.combo + 1 : 1;
    s.lastSeed = time;
    bus.emit('collect', { item: it, combo: s.combo });
    return;
  }
  if (it.type === 'ucus') p.flyT = DUR.ucus;
  else if (it.type === 'kalkan') p.shield = true;
  else if (it.type === 'miknatis') p.magnetT = DUR.miknatis;
  bus.emit('power', { type: it.type, item: it });
}

// What a contact means: null | 'stomp' | 'knock' (flown through) | 'shield' | 'hit'
export function contact(e, p, dt) {
  const dx = wrapAngle(p.theta - e.theta) * ORBIT_R, dy = p.y + BODY - e.y - (e.type === 'diken' ? DIKEN_H : 0);
  // Never through the floor: coming up from below its platform is safe until the feet are nearly through.
  const touching = dx * dx + dy * dy < ENEMY_R * ENEMY_R && (e.type !== 'diken' || p.y > e.y - 0.2);
  if (p.flyT > 0) return e.type !== 'diken' && dx * dx + dy * dy < ITEM_R * ITEM_R ? 'knock' : null;
  // Swept: the feet were above the centre at the start of this step, so a fast fall never turns into a hit.
  if (e.type !== 'diken' && p.vy < 0 && Math.abs(dx) < STOMP_HALF_W
    && p.y - p.vy * dt >= e.y && p.y <= e.y + 0.35) return 'stomp';
  if (!touching || p.invulnT > 0) return null;
  return p.shield ? 'shield' : 'hit';
}

// onKnock(enemy, dir) starts the tumble animation; dir = side it flies to (-1/1).
export function stepRules(s, level, p, time, dt, bus, onKnock) {
  const { items, enemies } = level;
  for (let i = 0; i < enemies.length; i++) {
    const e = enemies[i];
    if (e.dead || Math.abs(e.y - p.y) > REACH) continue;
    moveEnemy(e, time);
  }
  if (!p.alive) return;

  for (let i = 0; i < items.length; i++) {
    const it = items[i];
    if (it.taken || Math.abs(it.y - p.y) > REACH) continue;
    if (it.type === 'tohum') attract(it, p, dt);
    const dx = wrapAngle(p.theta - it.theta) * ORBIT_R, dy = p.y + BODY - it.y;
    if (dx * dx + dy * dy < ITEM_R * ITEM_R) take(s, it, p, time, bus);
  }

  for (let i = 0; i < enemies.length; i++) {
    const e = enemies[i];
    if (e.dead || e.struck || Math.abs(e.y - p.y) > REACH) continue;
    const c = contact(e, p, dt);
    if (!c) continue;
    if (c === 'stomp' || c === 'knock') {
      e.dead = true;
      if (c === 'stomp') p.vy = STOMP_V;
      if (onKnock) onKnock(e, wrapAngle(e.theta - p.theta) < 0 ? -1 : 1);
      bus.emit('stomp', { enemy: e });
    } else if (c === 'shield') {
      p.shield = false; p.invulnT = 1.2; p.vy = Math.max(p.vy, SHIELD_KICK);
      bus.emit('hit', { enemy: e, shielded: true });
      bus.emit('shieldBreak');
    } else {
      e.struck = true;           // only ever reported once
      bus.emit('hit', { enemy: e, shielded: false });
      return;
    }
  }
}
