import { h, s, icon, btn, buzz, cls, sty, txt, loadFont } from './dom.js';

// Dokunma öncelikli girdi: solda beliren çubuk, sağda bakış, itki kolu, basılı/tek dokunuş düğmeleri; klavye+fare ve oyun kolu.
const KEYS = {
  ShiftLeft: ['boost', 'sprint'], ShiftRight: ['boost', 'sprint'], KeyX: ['brake'], ControlLeft: ['brake', 'down'], KeyR: ['up'], KeyV: ['down'],
};
const TAPS = { KeyE: 'scan', KeyF: 'vehicle', KeyC: 'camera', KeyM: 'map', KeyH: 'lamp', Enter: 'interact', Escape: 'menu', KeyP: 'photo', KeyJ: 'codex' };
const MOVES = { KeyW: [0, 1], KeyS: [0, -1], KeyA: [-1, 0], KeyD: [1, 0] };
const ARROWS = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, 1], ArrowDown: [0, -1] };
const LOOK_KEY = 1.5, R = 56, LEVER = 168;
const cl = (v) => Math.min(1, Math.max(-1, v));

export function createInput(ctx) {
  loadFont();
  const { bus, store, state } = ctx;
  const set = Object.assign({ sens: 1, invert: false }, store.get('input', {}));
  const pressed = new Set(), sources = new Set(), keys = new Set(), offs = [];
  const stickV = { x: 0, y: 0 };
  let mode = 'menu', blocked = false, throttle = 0, stick = null, lookP = null, padPrev = 0;
  const input = {
    move: { x: 0, y: 0 }, look: { x: 0, y: 0 }, held: new Set(), settings: set,
    get mode() { return mode; },
    get throttle() { return throttle; },
    set throttle(v) { throttle = Math.min(1, Math.max(0, +v || 0)); },
    pressed: (a) => pressed.has(a), press: (a) => { pressed.add(a); },
    setMode, update, endFrame() { pressed.clear(); input.look.x = input.look.y = 0; },
    // Ekran açıkken oyun girdisi kesilir (yalnız harita/geri tuşları geçer)
    setBlocked(v) { if (blocked === !!v) return; blocked = !!v; release(); cls(root, 'off', blocked); },
    saveSettings() { store.set('input', { sens: set.sens, invert: set.invert }); },
    dispose() { offs.forEach((f) => f()); root.remove(); },
  };
  const on = (t, e, f, o) => { t.addEventListener(e, f, o); offs.push(() => t.removeEventListener(e, f, o)); };

  // ---- basılı eylemler: birden çok kaynak aynı eylemi tutabilir
  function hold(src, actions, v) {
    for (const a of actions) {
      if (v) { sources.add(src + ':' + a); input.held.add(a); }
      else { sources.delete(src + ':' + a); let any = false; for (const k of sources) if (k.endsWith(':' + a)) any = true; if (!any) input.held.delete(a); }
    }
  }
  function release() {
    sources.clear(); keys.clear(); input.held.clear(); input.move.x = input.move.y = 0; stickV.x = stickV.y = 0;
    stick = lookP = null; drag = null; cls(stickEl, 'on', false); cls(stickEl, 'run', false); cls(lever, 'on', false);
    root.querySelectorAll('.down').forEach((e) => e.classList.remove('down'));
  }

  // ---- DOM
  const pad = h('div', { class: 'ctl-pad' });
  const knob = h('i'), stickEl = h('div', { class: 'stick' }, h('b'), knob);
  const fill = h('i'), grip = h('b'), leverTxt = h('em'), lever = h('div', { class: 'lever', role: 'slider', 'aria-label': 'İtki', 'aria-valuemin': 0, 'aria-valuemax': 100 }, h('div', { class: 'track' }, fill, grip), h('span', { text: 'İtki' }), leverTxt);
  const holdBtn = (id, label, ic, actions, big) => {
    const e = h('button', { type: 'button', class: 'cb hold' + (big ? ' big' : ''), 'data-id': id }, h('i', null, icon(ic, big ? 30 : 24)), h('span', { text: label }));
    let pid = null;
    const up = (ev) => { if (ev.pointerId !== pid) return; pid = null; hold('b' + id, actions, false); e.classList.remove('down'); };
    e.addEventListener('pointerdown', (ev) => { ev.preventDefault(); pid = ev.pointerId; try { e.setPointerCapture(pid); } catch { /* sentetik */ } hold('b' + id, actions, true); e.classList.add('down'); buzz(8); bus.emit('ui:click'); });
    ['pointerup', 'pointercancel', 'lostpointercapture'].forEach((n) => e.addEventListener(n, up));
    return e;
  };
  // Tek dokunuş: parmak indiği anda çalışır, gecikme yok
  const tapBtn = (id, label, ic, fn, c = 'cb') => {
    const e = h('button', { type: 'button', class: c, 'data-id': id }, h('i', null, icon(ic, 24)), h('span', { text: label }));
    e.addEventListener('pointerdown', (ev) => { ev.preventDefault(); ev.stopPropagation(); e.classList.add('down'); buzz(8); bus.emit('ui:click'); fn ? fn() : pressed.add(id); });
    ['pointerup', 'pointercancel', 'pointerleave'].forEach((n) => e.addEventListener(n, () => e.classList.remove('down')));
    return e;
  };
  const jet = holdBtn('jet', 'Jet', 'jet', ['jump', 'up'], true);
  const ring = s('circle', { cx: 40, cy: 40, r: 38, pathLength: 1, 'stroke-dasharray': '1 1' });
  jet.firstChild.append(s('svg', { class: 'fuel', viewBox: '0 0 80 80' }, ring));
  const B = {
    boost: holdBtn('boost', 'Hızlan', 'boost', ['boost', 'sprint'], true), jet, brake: holdBtn('brake', 'Fren', 'brake', ['brake']),
    vehicle: tapBtn('vehicle', 'Araç', 'rover'), camera: tapBtn('camera', 'Kamera', 'camera'), lamp: tapBtn('lamp', 'Lamba', 'lamp'), launch: tapBtn('launch', 'Kalkış', 'launch'),
  };
  const act = { // bağlama göre beliren eylemler
    land: tapBtn('land', 'İniş yap', 'land', null, 'act'), scan: tapBtn('scan', 'Tara', 'scan', null, 'act'),
    go: tapBtn('go', 'Oraya git', 'auto', () => { const b = state.target; if (b) ctx.game?.travel(b.id); }, 'act'),
    stop: tapBtn('stop', 'Otomatik pilotu bırak', 'auto', () => ctx.ship?.autopilot?.(null), 'act quiet'),
  };
  const cluster = h('div', { class: 'cluster' }, Object.values(B)), acts = h('div', { class: 'acts' }, Object.values(act));
  const root = h('div', { class: 'ctl', 'data-mode': 'menu' }, pad, stickEl, lever, cluster, acts);
  ctx.ui.append(root);

  // ---- çubuk + bakış
  const place = (x, y) => { stickEl.style.setProperty('--x', x + 'px'); stickEl.style.setProperty('--y', y + 'px'); };
  on(pad, 'pointerdown', (e) => {
    e.preventDefault(); try { window.focus(); pad.setPointerCapture(e.pointerId); } catch { /* sorun değil */ }
    const p = { id: e.pointerId, x: e.clientX, y: e.clientY, x0: e.clientX, y0: e.clientY, t: performance.now(), moved: 0 };
    if (e.pointerType !== 'mouse' && e.clientX < innerWidth * .45 && e.clientY > innerHeight * .28 && !stick) {
      stick = p; const m = 74; p.x0 = Math.max(m, e.clientX); p.y0 = Math.min(innerHeight - m, e.clientY); place(p.x0, p.y0); cls(stickEl, 'on', true); moveStick(e);
    } else if (!lookP) lookP = p;
  });
  function moveStick(e) {
    let dx = e.clientX - stick.x0, dy = e.clientY - stick.y0; const d = Math.hypot(dx, dy) || 1, run = d > R * 1.22;
    // Parmak uzaklaşınca taban peşinden gelir: yön değiştirmek hep kısa kalır
    if (d > R * 1.6) { const k = (d - R * 1.6) / d; stick.x0 += dx * k; stick.y0 += dy * k; dx -= dx * k; dy -= dy * k; place(stick.x0, stick.y0); }
    const m = Math.min(R, d) / d, nx = dx * m / R, ny = dy * m / R, l = Math.hypot(nx, ny), q = l < .1 ? 0 : (l - .1) / .9 / l;
    stickV.x = nx * q; stickV.y = -ny * q; knob.style.transform = `translate3d(${dx * m}px,${dy * m}px,0)`;
    if (!!stickEl.__c?.run !== run) { cls(stickEl, 'run', run); hold('stick', ['sprint'], run); if (run) buzz(5); }
  }
  on(pad, 'pointermove', (e) => {
    for (const p of [stick, lookP]) if (p?.id === e.pointerId) p.moved = Math.max(p.moved, Math.hypot(e.clientX - p.x, e.clientY - p.y));
    if (stick?.id === e.pointerId) moveStick(e);
    else if (lookP?.id === e.pointerId) {
      const k = .0042 * set.sens, lx = lookP.lx ?? lookP.x, ly = lookP.ly ?? lookP.y;
      input.look.x += (e.clientX - lx) * k; input.look.y -= (e.clientY - ly) * k * (set.invert ? -1 : 1); lookP.lx = e.clientX; lookP.ly = e.clientY;
    }
  });
  const end = (e) => {
    const p = stick?.id === e.pointerId ? stick : lookP?.id === e.pointerId ? lookP : null; if (!p) return;
    if (p === stick) { stick = null; stickV.x = stickV.y = 0; knob.style.transform = ''; cls(stickEl, 'on', false); cls(stickEl, 'run', false); hold('stick', ['sprint'], false); } else lookP = null;
    if (e.type === 'pointerup' && p.moved < 9 && performance.now() - p.t < 280) bus.emit('ui:tap', { x: e.clientX, y: e.clientY });
  };
  ['pointerup', 'pointercancel', 'lostpointercapture'].forEach((n) => on(pad, n, end));

  // ---- itki kolu: göreli sürükleme, dokunuşta o düzeye atlama, uçlarda yapışma
  let drag = null;
  const setT = (v) => { v = v < .04 ? 0 : v > .97 ? 1 : v; if ((v === 0 || v === 1) && v !== throttle) buzz(10); throttle = v; };
  on(lever, 'pointerdown', (e) => {
    e.preventDefault(); try { lever.setPointerCapture(e.pointerId); } catch { /* sentetik */ }
    const r = lever.firstChild.getBoundingClientRect(), v = 1 - (e.clientY - r.top) / r.height;
    if (Math.abs(v - throttle) > .16) setT(Math.min(1, Math.max(0, v)));
    drag = { id: e.pointerId, y: e.clientY, v: throttle, h: r.height || LEVER }; cls(lever, 'on', true); buzz(6);
  });
  on(lever, 'pointermove', (e) => { if (drag?.id === e.pointerId) setT(Math.min(1, Math.max(0, drag.v - (e.clientY - drag.y) / drag.h))); });
  ['pointerup', 'pointercancel', 'lostpointercapture'].forEach((n) => on(lever, n, (e) => { if (drag?.id === e.pointerId) { drag = null; cls(lever, 'on', false); } }));
  on(pad, 'wheel', (e) => { e.preventDefault(); if (mode === 'space' || mode === 'atmo') setT(Math.min(1, Math.max(0, throttle - Math.sign(e.deltaY) * .06))); }, { passive: false });

  // ---- klavye
  on(window, 'keydown', (e) => {
    if (e.ctrlKey && e.code !== 'ControlLeft' || e.metaKey || e.altKey || /INPUT|TEXTAREA/.test(e.target?.tagName) && e.code !== 'Escape') return;
    if (e.code === 'Space' || e.code.startsWith('Arrow')) if (!blocked && mode !== 'menu') e.preventDefault();
    if (e.repeat) return;
    if (blocked || mode === 'menu') { if (e.code === 'Escape' || e.code === 'KeyM') pressed.add(TAPS[e.code]); return; }
    keys.add(e.code);
    if (e.code === 'Space') hold('kSpace', flying() ? ['brake'] : ['jump', 'up'], true);
    if (KEYS[e.code]) hold('k' + e.code, KEYS[e.code], true);
    if (TAPS[e.code]) pressed.add(TAPS[e.code]);
    if (e.code === 'KeyL') pressed.add(mode === 'space' ? 'land' : 'launch');
  });
  on(window, 'keyup', (e) => { keys.delete(e.code); if (e.code === 'Space') hold('kSpace', ['brake', 'jump', 'up'], false); if (KEYS[e.code]) hold('k' + e.code, KEYS[e.code], false); });
  on(window, 'blur', release); on(document, 'visibilitychange', () => { if (document.hidden) release(); });
  // Tarayıcının kendi hareketleri oyuna karışmasın
  ['contextmenu', 'gesturestart', 'dblclick', 'selectstart', 'dragstart'].forEach((n) => on(document, n, (e) => e.preventDefault()));
  on(document, 'touchmove', (e) => { if (!e.target?.closest?.('.scroll') && e.cancelable) e.preventDefault(); }, { passive: false });
  const flying = () => mode === 'space' || mode === 'atmo';

  function setMode(m) {
    if (m === mode) return; mode = m; release(); root.dataset.mode = m;
    if (m === 'none' || m === 'menu') pressed.clear();
  }

  function gamepad(dt) {
    let g = null; try { for (const p of navigator.getGamepads?.() || []) if (p?.connected) { g = p; break; } } catch { return; }
    if (!g) return;
    const dz = (v) => Math.abs(v) < .14 ? 0 : v, b = (i) => g.buttons[i]?.pressed;
    input.move.x = cl(input.move.x + dz(g.axes[0] || 0)); input.move.y = cl(input.move.y - dz(g.axes[1] || 0));
    input.look.x += dz(g.axes[2] || 0) * 2.1 * dt * set.sens; input.look.y -= dz(g.axes[3] || 0) * 1.6 * dt * set.sens * (set.invert ? -1 : 1);
    let bits = 0; const e = (i, f) => { if (b(i)) { bits |= 1 << i; if (!(padPrev & 1 << i)) f(); } };
    if (b(12)) setT(Math.min(1, throttle + dt * .7)); if (b(13)) setT(Math.max(0, throttle - dt * .7));
    const H = (i, a) => { const k = 'g' + i + ':' + a[0]; if (b(i) !== sources.has(k) && b(i) !== undefined) hold('g' + i, a, b(i)); };
    H(0, flying() ? ['boost'] : ['jump', 'up']); H(1, ['brake']); H(7, ['boost', 'sprint']);
    e(2, () => pressed.add('scan')); e(3, () => pressed.add('vehicle')); e(4, () => pressed.add('camera')); e(5, () => pressed.add('lamp')); e(8, () => pressed.add('map')); e(9, () => pressed.add('menu'));
    if (b(11)) e(11, () => pressed.add(mode === 'space' ? 'land' : 'launch')); padPrev = bits;
  }

  function update(dt) {
    // gezici/yürüyüş düğmelerini oyuncunun gerçek hâli belirler
    const ex = state.surface?.explorer;
    if (ex && (mode === 'walk' || mode === 'rover')) { const m = ex.mode === 'rover' ? 'rover' : 'walk'; if (m !== mode) setMode(m); }
    let x = stickV.x, y = stickV.y;
    for (const k in MOVES) if (keys.has(k)) { x += MOVES[k][0]; y += MOVES[k][1]; }
    const l = Math.hypot(x, y); if (l > 1) { x /= l; y /= l; }
    input.move.x = x; input.move.y = y;
    if (!blocked) {
      for (const k in ARROWS) if (keys.has(k)) { input.look.x += ARROWS[k][0] * LOOK_KEY * set.sens * dt; input.look.y += ARROWS[k][1] * LOOK_KEY * set.sens * dt * (set.invert ? -1 : 1); }
      if (flying() && (keys.has('KeyR') || keys.has('KeyV'))) setT(Math.min(1, Math.max(0, throttle + (keys.has('KeyR') ? .7 : -.7) * dt)));
      gamepad(dt);
    }
    sync(ex);
  }
  let lastT = -1;
  function sync(ex) {
    if (throttle !== lastT) { lastT = throttle; fill.style.transform = `scaleY(${throttle})`; grip.style.transform = `translate3d(0,${(1 - throttle) * LEVER}px,0)`; txt(leverTxt, '%' + Math.round(throttle * 100)); lever.setAttribute('aria-valuenow', Math.round(throttle * 100)); }
    if (mode === 'menu' || mode === 'none') return;
    const sp = mode === 'space', auto = sp && !!ctx.ship?.autopilotActive, near = ex?.nearItem || state.surface?.cloud?.nearItem;
    cls(act.land, 'show', sp && state.canLand && !state.warping && !auto);
    cls(act.go, 'show', sp && state.target && !auto && !state.warping && state.target !== state.near); cls(act.stop, 'show', auto && !state.warping);
    cls(act.scan, 'show', !sp && near && !near.scanned); cls(act.scan, 'busy', (ex?.scanProgress || state.surface?.cloud?.scanProgress || 0) > 0);
    if (ex) {
      const f = ex.fuel ?? 1; sty(ring, 'stroke-dashoffset', (1 - Math.min(1, Math.max(0, f))).toFixed(2)); cls(jet, 'low', f < .2);
      txt(B.vehicle.lastChild, ex.mode === 'rover' ? 'Araçtan in' : 'Araç'); cls(B.lamp, 'lit', ex.lamp ?? ex.lampOn);
    }
  }
  return input;
}
