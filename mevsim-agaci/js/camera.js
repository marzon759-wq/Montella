// Camera rig: orbits outside the tree, looking in. No Three.js import, so the math runs in node.
import { ORBIT_R, TAU, clamp, damp, wrapAngle } from './config.js';

const FOV = 55, HALF = (FOV / 2) * Math.PI / 180, TAN = Math.tan(HALF);
const HALF_H = 6.8;       // at least this much half height visible at the player's radius
const HALF_W = 3.05;      // same for the width (this one decides in portrait)
const BOTTOM = 6.2;       // bottom screen edge = y - BOTTOM; FALL_LIMIT is just beyond it
const PITCH = 0.1;        // looks down a little: platform tops stay visible
const MAX_SWING = 0.18;   // rad the player may drift off centre
const MAX_GAP = 3.9;      // the followed height is never further below the player

export const prefersCalm = () => typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;

export function createCameraRig(camera) {
  const calm = prefersCalm();
  let y = 0, ang = 0, target = 0, lastTheta = 0;      // angles are unwrapped
  let roll = 0, kick = 0, lead = 0, fall = 0;

  // d = distance to the player's radius, bottom = world height at the lower screen edge there
  function place(a, d, bottom, pitch, tilt, rollNow, fov) {
    const r = ORBIT_R + d;
    camera.position.set(Math.sin(a) * r, bottom + d * Math.tan(pitch + HALF), Math.cos(a) * r);
    camera.rotation.set(-(pitch + tilt), a, rollNow, 'YXZ');
    if (Math.abs(camera.fov - fov) > 0.01) { camera.fov = fov; camera.updateProjectionMatrix(); }
  }
  const distance = () => Math.max(HALF_H, HALF_W / (camera.aspect || 1)) / TAN;

  function apply(time) {
    const breath = calm ? 0 : Math.sin(time * 0.9) * 0.05;
    const sway = calm ? 0 : Math.sin(time * 0.53) * 0.004;
    place(ang + sway, distance(), y - BOTTOM + lead + breath, PITCH, fall, roll, FOV + kick);
  }

  return {
    get y() { return y; },

    update(p, time, dt) {
      target += wrapAngle(p.theta - lastTheta);
      lastTheta = p.theta;
      ang = damp(ang, target, 18, dt);
      ang = clamp(ang, target - MAX_SWING, target + MAX_SWING);

      const fast = p.alive ? clamp((p.vy - 10) / 9, 0, 1) : 0;
      const flying = p.alive && p.flyT > 0;
      if (p.alive) {
        // Gentle for small gaps, quick for large ones; never goes down.
        const gap = p.y - y;
        if (gap > 0) y += gap * (1 - Math.exp(-(2.6 + 1.5 * gap) * dt));
        y = Math.max(y, p.y - MAX_GAP);
      }
      // Look further up while rising fast
      lead = damp(lead, flying ? 1.6 : fast * 1.3, flying || fast > 0 ? 3 : 2.2, dt);
      fall = damp(fall, p.alive || calm ? 0 : 0.09, 4, dt);
      kick = damp(kick, calm ? 0 : flying ? 7 : fast * 6, flying || fast > 0 ? 5 : 2.5, dt);
      const side = calm || !p.alive ? 0 : clamp((p.vtheta || 0) / 3, -1, 1);
      roll = damp(roll, side * -0.035, 6, dt);
      apply(time);
    },

    snap(p) {
      y = Math.max(0, p.y);
      ang = target = lastTheta = p.theta;
      roll = kick = lead = fall = 0;
      apply(0);
    },

    // Close-up of the first branch; the bounce stays between the logo and the buttons.
    menu(time) {
      y = 0;
      const t = calm ? 0 : time;
      const half = Math.max(5.6, 2.5 / (camera.aspect || 1));
      const d = (half + Math.sin(t * 0.23) * 0.15) / TAN;
      place(Math.sin(t * TAU / 17) * 0.3, d, 1.35 - half + Math.sin(t * 0.6) * 0.04, 0.13, 0, Math.sin(t * 0.37) * 0.012, FOV);
    },
  };
}
