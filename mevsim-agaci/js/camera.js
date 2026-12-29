// Camera rig: orbits outside the tree, looking in. No Three.js import, so the math runs in node.
import { ORBIT_R, TAU, clamp, damp, lerp, wrapAngle } from './config.js';

const FOV = 55, HALF = (FOV / 2) * Math.PI / 180, TAN = Math.tan(HALF);
const HALF_H = 6.8;       // at least this much half height visible at the player's radius
const HALF_W = 3.05;      // same for the width (this one decides in portrait)
const BOTTOM = 6.2;       // bottom screen edge = y - BOTTOM; FALL_LIMIT is just beyond it
const PITCH = 0.1;        // looks down a little: platform tops stay visible
const MAX_SWING = 0.18;   // rad the player may drift off centre
const MAX_GAP = 3.9;      // the followed height is never further below the player

const ARENA_W = 4.3, ARENA_UP = 2.2, ARENA_LOW = 1.7;   // boss arena: wider, from just under the ring floor to the barrier

export const prefersCalm = () => typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;

export function createCameraRig(camera) {
  const calm = prefersCalm();
  let y = 0, ang = 0, target = 0, lastTheta = 0;      // angles are unwrapped
  let roll = 0, kick = 0, lead = 0, fall = 0;
  let arena = null, floor = 0, wide = 0;              // wide: 0 = climbing view, 1 = arena view
  let punch = 0, ease = 0, menuD = 0, menuBottom = 0, menuPitch = 0, inMenu = false;

  // d = distance to the player's radius, bottom = world height at the lower screen edge there
  function place(a, d, bottom, pitch, tilt, rollNow, fov) {
    const r = ORBIT_R + d;
    camera.position.set(Math.sin(a) * r, bottom + d * Math.tan(pitch + HALF), Math.cos(a) * r);
    camera.rotation.set(-(pitch + tilt), a, rollNow, 'YXZ');
    if (Math.abs(camera.fov - fov) > 0.01) { camera.fov = fov; camera.updateProjectionMatrix(); }
  }
  const smooth = (t) => t * t * (3 - 2 * t);
  const distance = (w) => Math.max(HALF_H, w / (camera.aspect || 1)) / TAN;

  function apply(time) {
    const breath = calm ? 0 : Math.sin(time * 0.9) * 0.05;
    const sway = calm ? 0 : Math.sin(time * 0.53) * 0.004;
    const k = smooth(wide), e = smooth(ease);
    const d = lerp(distance(lerp(HALF_W, ARENA_W, k)), menuD, e), bottom = lerp(lerp(y - BOTTOM + lead, floor - ARENA_LOW, k) + breath, menuBottom, e);
    place(ang + sway, d, bottom, lerp(PITCH, menuPitch, e), fall, roll, FOV + kick * (1 - k * 0.6) - punch);
  }

  return {
    get y() { return y; },

    // During a boss fight: frame the arena (null = follow the climb again)
    setArena(a) { arena = a || null; if (arena) floor = arena.y; },

    update(p, time, dt) {
      wide = clamp(wide + (arena ? dt : -dt) / 1.1, 0, 1);
      ease = Math.max(0, ease - dt / 0.7);
      // fx.js asks for a short zoom on impacts through camera.userData.punch
      const asked = camera.userData && camera.userData.punch;
      if (asked) { if (!calm) punch = Math.min(6, Math.max(punch, asked)); camera.userData.punch = 0; }
      punch = damp(punch, 0, 9, dt);
      const inside = p.mode === 'kovuk', loaded = p.mode === 'fici';
      target += wrapAngle(p.theta - lastTheta);
      lastTheta = p.theta;
      ang = damp(ang, target, 18, dt);
      ang = clamp(ang, target - MAX_SWING, target + MAX_SWING);

      const fast = p.alive ? clamp((p.vy - 10) / 9, 0, 1) : 0;
      const flying = p.alive && p.flyT > 0;
      if (p.alive) {
        // Gentle for small gaps, quick for large ones; never goes down.
        const gap = (arena ? arena.y + ARENA_UP : p.y) - y;
        if (arena && gap < 0) y += gap * (1 - Math.exp(-3 * dt));   // came in high (dandelion): settle back on the arena
        if (gap > 0) y += gap * (1 - Math.exp(-(2.6 + 1.5 * gap) * dt));
        if (!arena) y = Math.max(y, p.y - MAX_GAP - 6 * smooth(wide));
      }
      // Look further up while rising fast
      lead = damp(lead, flying ? 1.6 : loaded ? 2 : inside ? 1.8 : fast * 1.3, flying || fast > 0 ? 3 : 2.2, dt);
      fall = damp(fall, p.alive || calm ? 0 : 0.09, 4, dt);
      kick = damp(kick, calm ? 0 : flying ? 7 : fast * 6, flying || fast > 0 ? 5 : 2.5, dt);
      const side = calm || !p.alive ? 0 : clamp((p.vtheta || 0) / 3, -1, 1);
      roll = damp(roll, side * -0.035, 6, dt);
      apply(time);
    },

    snap(p) {
      y = Math.max(0, p.y);
      ang = target = lastTheta = p.theta;
      roll = kick = lead = fall = wide = punch = 0; arena = null;
      ease = inMenu && !calm ? 1 : 0; inMenu = false;
      apply(0);
    },

    // Close-up of the first branch; the bounce stays between the logo and the buttons.
    menu(time) {
      y = 0;
      const t = calm ? 0 : time;
      const half = Math.max(5.6, 2.5 / (camera.aspect || 1));
      const d = (half + Math.sin(t * 0.23) * 0.15) / TAN;
      inMenu = true; menuD = d; menuBottom = 1.35 - half + Math.sin(t * 0.6) * 0.04; menuPitch = 0.13;
      place(Math.sin(t * TAU / 17) * 0.3, d, menuBottom, menuPitch, 0, Math.sin(t * 0.37) * 0.012, FOV);
    },
  };
}
