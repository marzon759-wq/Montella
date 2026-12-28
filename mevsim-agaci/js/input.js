// One-thumb drag plus keyboard. Nothing touches the DOM until createInput() runs.
const KEYS = { ArrowLeft: -1, KeyA: -1, ArrowRight: 1, KeyD: 1 };
const KEY_V = 2.3, KEY_ACC = 16, KEY_STOP = 30;  // rad/s, rad/s²
const MAX_W = 600;                               // tablets and desktops: don't ask for huge swipes

export function createInput(element) {
  const fingers = new Map();   // pointerId -> last x
  const held = new Set();
  let active = null, pending = 0, keyV = 0, lastT = 0;
  const now = () => performance.now() / 1000;

  const api = {
    sensitivity: 2.6,          // radians for a full-width swipe
    // Movement wanted since the last call. Safe to call several times per frame.
    consume() {
      const t = now(), dt = Math.min(0.05, Math.max(0, t - lastT));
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
    reset() { pending = 0; keyV = 0; lastT = now(); },
  };

  const stop = (e) => { if (e.cancelable) e.preventDefault(); };
  function down(e) {
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    stop(e);
    fingers.set(e.pointerId, e.clientX);
    active = e.pointerId;      // the newest finger steers
    try { element.setPointerCapture(e.pointerId); } catch { /* pointer already gone */ }
  }
  function move(e) {
    const x = fingers.get(e.pointerId);
    if (x === undefined) return;
    stop(e);
    fingers.set(e.pointerId, e.clientX);
    if (e.pointerId !== active) return;
    const w = Math.min(MAX_W, element.clientWidth || window.innerWidth || MAX_W);
    pending += (e.clientX - x) / w * api.sensitivity;
  }
  function up(e) {
    if (!fingers.has(e.pointerId)) return;
    if (e.type === 'pointerup') move(e);   // the last bit of a quick swipe counts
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
    if (!(e.code in KEYS) || e.ctrlKey || e.metaKey || e.altKey) return;
    stop(e);
    held.add(e.code);
  });
  window.addEventListener('keyup', (e) => held.delete(e.code));
  window.addEventListener('blur', () => { held.clear(); fingers.clear(); active = null; });

  api.reset();
  return api;
}
