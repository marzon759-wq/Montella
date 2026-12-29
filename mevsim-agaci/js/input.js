// One-thumb drag, tap and flick, plus keyboard. Nothing touches the DOM until createInput() runs.
const KEYS = { ArrowLeft: -1, KeyA: -1, ArrowRight: 1, KeyD: 1 };
const ACTION_KEYS = { Space: 'tap', ArrowUp: 'tap', KeyW: 'tap', ArrowDown: 'slam', KeyS: 'slam' };
const KEY_V = 2.6, KEY_ACC = 22, KEY_STOP = 34;  // rad/s, rad/s²
const MAX_W = 600;                               // tablets and desktops: don't ask for huge swipes
const ACTION_MS = 300;                           // forgotten after this, but always offered to at least one frame

// ---- gestures of one finger: pure, no DOM. Pixels and milliseconds. ----
export const TAP_MS = 220, TAP_PX = 12, FLICK_MS = 200, FLICK_PX = 45, FLICK_RATIO = 1.6;
const DOUBT_PX = 8;                              // from here on a downward move might be a flick

export const startGesture = (x, y, t) => ({
  x0: x, y0: y, t0: t, x, y, t, travel: 0, trail: [{ x, y, t }],
  held: 0, doubtT: -1, firedT: -1, fired: false,
});

// Feeds one move. Returns { dx, action }: dx = sideways pixels to steer now, action = null | 'slam'.
// While a move looks like the start of a flick its sideways part is held back: dropped if the flick
// comes, handed over if it doesn't.
export function moveGesture(g, x, y, t) {
  const dx = x - g.x, dy = y - g.y, gap = t - g.t;
  g.x = x; g.y = y; g.t = t;
  g.travel = Math.max(g.travel, Math.hypot(x - g.x0, y - g.y0));

  if (g.firedT >= 0) {                           // rest of the flick: no steering, no second slam
    if (gap < 80 && dy > 0 && dy > Math.abs(dx)) return { dx: 0, action: null };
    g.firedT = -1;
    g.trail.length = 0;
  }
  while (g.trail.length && t - g.trail[0].t >= FLICK_MS) g.trail.shift();
  let doubt = false;
  for (const s of g.trail) {
    const sx = Math.abs(x - s.x), sy = y - s.y;
    if (sy <= FLICK_RATIO * sx) continue;
    if (sy > FLICK_PX) {
      g.firedT = t; g.fired = true; g.held = 0; g.doubtT = -1; g.trail.length = 0;
      return { dx: 0, action: 'slam' };
    }
    if (sy > DOUBT_PX) doubt = true;
  }
  g.trail.push({ x, y, t });
  g.held += dx;
  if (doubt) {
    if (g.doubtT < 0) g.doubtT = t;
    if (t - g.doubtT < FLICK_MS) return { dx: 0, action: null };
  } else g.doubtT = -1;
  const out = g.held;
  g.held = 0;
  return { dx: out, action: null };
}

// Finger up at the last known position. A drag or a flick can never be a tap.
export function endGesture(g, t) {
  const dx = g.held;
  g.held = 0;
  return { dx, action: !g.fired && t - g.t0 < TAP_MS && g.travel < TAP_PX ? 'tap' : null };
}

export function createInput(element) {
  const fingers = new Map();   // pointerId -> gesture
  const held = new Set();
  let active = null, pending = 0, keyV = 0, lastT = 0, action = null, actionT = 0, askedT = 0;
  const now = () => performance.now();
  const act = (a) => { if (a) { action = a; actionT = now(); } };

  const api = {
    sensitivity: 2.6,          // radians for a full-width swipe
    // Movement wanted since the last call. Safe to call several times per frame.
    consume() {
      const t = now(), dt = Math.min(0.05, Math.max(0, (t - lastT) / 1000));
      lastT = t;
      let dir = 0;
      for (const k of held) dir += KEYS[k];
      const goal = Math.sign(dir) * KEY_V;
      const step = (goal === 0 || goal * keyV < 0 ? KEY_STOP : KEY_ACC) * dt;
      keyV = Math.abs(goal - keyV) <= step ? goal : keyV + Math.sign(goal - keyV) * step;
      const d = pending + keyV * dt;
      pending = 0;
      return d;
    },
    // null | 'tap' | 'slam', each reported once.
    takeAction() {
      const t = now(), a = action !== null && (t - actionT <= ACTION_MS || actionT >= askedT) ? action : null;
      askedT = t;
      action = null;
      return a;
    },
    reset() {
      pending = 0; keyV = 0; action = null; lastT = now();
      window.document?.activeElement?.blur?.();   // so Space jumps instead of pressing the last button
    },
  };

  const stop = (e) => { if (e.cancelable) e.preventDefault(); };
  const stamp = (e) => e.timeStamp || now();
  const steer = (px) => { pending += px / Math.min(MAX_W, element.clientWidth || window.innerWidth || MAX_W) * api.sensitivity; };

  function down(e) {
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    stop(e);
    const g = startGesture(e.clientX, e.clientY, stamp(e));
    fingers.set(e.pointerId, g);
    if (active === null) active = e.pointerId;
    try { element.setPointerCapture(e.pointerId); } catch { /* pointer already gone */ }
  }
  function move(e) {
    const g = fingers.get(e.pointerId);
    if (!g) return;
    stop(e);
    const wasDrag = g.travel >= TAP_PX;
    const r = moveGesture(g, e.clientX, e.clientY, stamp(e));
    act(r.action);
    // The newest finger takes over the steering, but only once it really drags: until then it may be a tap.
    if (!wasDrag && g.travel >= TAP_PX && !g.fired) active = e.pointerId;
    if (e.pointerId === active) steer(r.dx);
  }
  function up(e) {
    const g = fingers.get(e.pointerId);
    if (!g) return;
    if (e.type === 'pointerup') {
      if (e.clientX !== g.x || e.clientY !== g.y) move(e);   // the last bit of a quick swipe counts
      const r = endGesture(g, stamp(e));
      act(r.action);
      if (e.pointerId === active) steer(r.dx);
    }
    fingers.delete(e.pointerId);
    if (e.pointerId === active) {          // hand over to a finger that is still down
      active = null;
      for (const id of fingers.keys()) active = id;
    }
  }
  const NOT_PASSIVE = { passive: false };
  element.style.touchAction = 'none';
  element.addEventListener('pointerdown', down, NOT_PASSIVE);
  element.addEventListener('pointermove', move, NOT_PASSIVE);
  for (const n of ['pointerup', 'pointercancel', 'lostpointercapture']) element.addEventListener(n, up);
  // Older iOS ignores touch-action in places, so block scrolling here too.
  for (const n of ['touchstart', 'touchmove', 'contextmenu']) element.addEventListener(n, stop, NOT_PASSIVE);

  window.addEventListener('keydown', (e) => {
    if (e.ctrlKey || e.metaKey || e.altKey || e.target?.closest?.('button,input,a')) return;
    if (e.code in KEYS) { stop(e); held.add(e.code); }
    else if (e.code in ACTION_KEYS) { stop(e); if (!e.repeat) act(ACTION_KEYS[e.code]); }
  });
  window.addEventListener('keyup', (e) => held.delete(e.code));
  window.addEventListener('blur', () => { held.clear(); fingers.clear(); active = null; });

  api.reset();
  return api;
}
