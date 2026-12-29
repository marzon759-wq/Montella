import { h, s, icon, btn, txt, cls, sty, pos, nf, dist, lightTime, metres, buzz, loadFont } from './dom.js';
import { EVENTS } from '../data/bodies.js';
import { science, HAZARD } from './facts.js';
import { createScreens } from './screens.js';

const YON = ['K', 'KD', 'D', 'GD', 'G', 'GB', 'B', 'KB'], PXDEG = 2.7;
const tempText = (c) => `${nf(Math.round(c))} °C`;
const V3 = (p) => p && (p.isVector3 || typeof p.x === 'number' ? p : Array.isArray(p) ? { x: p[0], y: p[1], z: p[2] } : null);

export function createHud(ctx) {
  loadFont();
  const { state, bus, THREE, store } = ctx, ui = ctx.ui, v = new THREE.Vector3(), v2 = new THREE.Vector3(), dir = new THREE.Vector3();
  let mode = null, clock = 0, slow = 0, W = innerWidth, H = innerHeight, portrait = H > W, titleEnd = 0, bannerEnd = 0, cardEnd = 0, hintEnd = 0, lastWarp = '', evMark = null, photo = false;

  // ---- kalıcı kayıt: görev modülü tutmasa da defter dolsun
  const log = store.get('defter', { bodies: [], items: [], events: [] });
  const saveLog = () => store.set('defter', log);
  const note = (id) => { if (id && !log.bodies.includes(id)) { log.bodies.push(id); saveLog(); } };

  // ---- üst çubuk
  const ib = (ic, aria, fn, c = '') => btn(ctx, null, fn, { ic, aria, c: 'ib ' + c });
  const evBtn = ib('bolt', 'Olay çağır', () => screens.open('events')), mapBtn = ib('map', 'Yıldız haritası', () => screens.open('map')), bookBtn = ib('book', 'Kayıt defteri', () => screens.open('codex')), menuBtn = ib('menu', 'Duraklat', () => screens.open('pause'));
  const bar = h('div', { class: 'bar' }, menuBtn, h('div', { class: 'bar-r' }, evBtn, bookBtn, mapBtn));

  // ---- okumalar
  const nm = h('strong'), sub = h('p', { class: 'sub' }), rows = h('dl', { class: 'read' });
  const cells = Array.from({ length: 4 }, () => { const k = h('dt'), val = h('dd'), e = h('div', null, k, val); rows.append(e); return { e, k, val }; });
  const vit = (label) => { const i = h('i'), p = h('em'), e = h('div', { class: 'vit' }, h('span', { text: label }), h('b', null, i), p); return { e, i, p }; };
  const suit = vit('Giysi'), oxy = vit('Oksijen'), vitals = h('div', { class: 'vitals' }, suit.e, oxy.e);
  const mt = h('b'), mp = h('i'), misn = h('button', { type: 'button', class: 'misn', onclick: () => { bus.emit('ui:click'); screens.open('codex', 'missions'); } }, mt, h('u', null, mp));
  const info = h('section', { class: 'info' }, nm, sub, rows, vitals, misn);

  // ---- pusula
  const strip = h('div', { class: 'strip' });
  for (let d = -180; d <= 540; d += 15) { const n = ((d % 360) + 360) % 360, big = n % 45 === 0; strip.append(h('i', { class: big ? 'big' : '', style: `left:${(d + 180) * PXDEG}px` }, big && h('span', { text: YON[n / 45] }))); }
  const pips = Array.from({ length: 8 }, () => h('u')), compass = h('div', { class: 'compass' }, strip, pips);

  // ---- işaretler
  const layer = h('div', { class: 'marks' });
  const marks = Array.from({ length: 16 }, () => { const n = h('span'), d = h('em'), e = h('div', { class: 'mark' }, h('i'), h('p', null, n, d)); layer.append(e); return { e, n, d }; });
  const tn = h('span'), td = h('em'), box = h('div', { class: 'target' }, h('i'), h('i'), h('i'), h('i'), h('p', null, tn, td));
  const an = h('span'), ad = h('em'), ag = h('i', null, icon('arrow', 22)), arrow = h('div', { class: 'edge' }, ag, h('p', null, an, ad));
  layer.append(box, arrow);

  // ---- tarama halkası
  const sring = s('circle', { cx: 32, cy: 32, r: 29, pathLength: 1, 'stroke-dasharray': '1 1' }), sname = h('span');
  const ret = h('div', { class: 'ret' }, s('svg', { viewBox: '0 0 64 64' }, s('circle', { class: 'bg', cx: 32, cy: 32, r: 29 }), sring), h('b'), sname);

  // ---- olay bandı, bilgi kartı, uyarı, başlık
  const bt = h('strong'), bs = h('p'), banner = h('div', { class: 'banner', role: 'status' }, bt, bs);
  const ct = h('strong'), cs = h('p'), card = h('div', { class: 'card' }, ct, cs);
  const hz = h('div', { class: 'hazard' }), hzT = h('div', { class: 'hztext' });
  const kick = h('p', { class: 'kick' }), big = h('h2'), tstats = h('dl'), tnote = h('p', { class: 'note' });
  const title = h('div', { class: 'title' }, h('div', null, kick, big, horizon(), tstats, tnote));
  title.addEventListener('pointerdown', () => { if (titleEnd - clock < 4.4) titleEnd = clock; });
  const wn = h('strong'), wd = h('p'), warp = h('div', { class: 'warp' }, wn, wd);
  const hint = h('div', { class: 'hint' }), toasts = h('div', { class: 'toasts', role: 'status' });
  const veil = h('div', { class: 'veil' });
  const root = h('div', { class: 'hud' }, veil, banner, layer, hz, bar, info, compass, ret, hzT, card, hint, toasts, warp, title);
  ui.append(root);

  const hud = { show, update, toast, log, resetLog() { log.bodies = []; log.items = []; log.events = []; saveLog(); }, get photo() { return photo; }, setPhoto, dispose() { subs.forEach((f) => f()); root.remove(); screens.dispose(); } };
  const screens = hud.screens = createScreens(ctx, hud, horizon);

  // ---- bildirim
  const live = [];
  const held = [];
  // Başlık kartı ve ipucu okunurken bildirimler bekler; uyarı ipucunu keser
  const canToast = (kind) => mode === 'menu' || !titleEnd && state.mode !== 'entry' && !state.warping && (!hintEnd || kind === 'warn');
  function toast(text, kind) {
    if (!text) return; if (!canToast(kind)) { if (!held.some((x) => x[0] === text)) held.push([text, kind]); if (held.length > 3) held.shift(); return; }
    if (hintEnd) endHint(); if (live.length && live[live.length - 1].text === text) { live[live.length - 1].end = clock + 3.6; return; }
    const e = h('div', { class: 'toast' + (kind ? ' ' + String(kind).replace(/[^a-z]/gi, '') : ''), text }); toasts.append(e); live.push({ e, text, end: clock + 2.6 + Math.min(4, text.length * .035) });
    while (live.length > 3) live.shift().e.remove();
  }
  function say(name, text, sec) { txt(ct, name); txt(cs, text); cls(card, 'on', true); cardEnd = clock + sec; endHint(); }
  function showTitle({ k, name, stats = [], text = '', sec = 5.2, small }) {
    txt(kick, k); txt(big, name); txt(tnote, text); cls(title, 'small', small);
    sty(big, '--n', String(Math.max(6, name.length)));
    tstats.replaceChildren(...stats.filter((x) => x[1]).map(([a, b]) => h('div', null, h('dt', { text: a }), h('dd', { text: b }))));
    cls(title, 'on', true); cls(ui, 'cine', true); titleEnd = clock + sec;
  }
  function setPhoto(on) { photo = on; cls(ui, 'photo', on); }

  // ---- olay dinleyicileri
  const live2 = new Map(), subs = [
    bus.on('toast', (e) => toast(e?.text ?? e, e?.kind)),
    bus.on('surface:enter', ({ body }) => {
      note(body.id); const f = body.facts || {}, st = body.land === 'star';
      evMark = null; live2.clear(); bannerEnd = 0; waiting = null; cls(banner, 'on', false);
      showTitle({ k: f.type, name: body.name, stats: [['Sıcaklık', body.surface ? tempText(body.surface.tempC) : body.clouds ? tempText(body.clouds.tempC) : f.temp?.split(' (')[0]], ['Yer çekimi', f.gravity], [st ? 'Dönüş' : 'Bir gün', f.day]], text: f.note });
      if (!store.get('ipucu.' + body.land)) { store.set('ipucu.' + body.land, 1); hintNext = body.land === 'surface' ? 'Solda başparmağınla yürü, sağda sürükleyip etrafına bak. Çubuğu sonuna dek itersen koşarsın.' : 'Solda yönünü ver, sağdaki itki koluyla hızını ayarla.'; }
    }),
    bus.on('space:enter', ({ system, near }) => {
      note(near?.id); evMark = null; live2.clear(); bannerEnd = 0; if (state.mode === 'menu') return;
      if (system && lastSys !== system.id) { lastSys = system.id; queueMicrotask(() => { if (state.mode === 'space') showTitle({ k: system.id === 'sol' ? 'Yakında ' + (near?.def.name || '') : `Güneş’ten ${system.distance}`, name: system.name, sec: 3.4, small: true }); }); }
      if (!store.get('ipucu.space')) { store.set('ipucu.space', 1); hintNext = 'Solda yönünü ver, sağdaki kolu yukarı it. Bir gezegene dokunursan rotanı oraya çizersin.'; }
    }),
    bus.on('event:start', (e) => {
      const n = e?.name; if (!n) return; const id = state.body?.id; live2.set(n, clock);
      if (!log.events.some((x) => x.id === n && x.body === id)) { log.events.push({ id: n, body: id }); saveLog(); }
      waiting = { n, id, t: Math.max(clock, titleEnd) };
      const p = V3(e.position); evMark = p ? { p, n, end: clock + 45 } : null;
    }),
    bus.on('event:end', (e) => { live2.delete(e?.name); if (evMark?.n === e?.name) evMark = null; }),
    bus.on('scan', (e) => { const i = e?.item; if (!i) return; if (i.name && !log.items.some((x) => x.id === (i.id ?? i.name))) { log.items.push({ id: i.id ?? i.name, name: i.name, info: i.info, body: state.body?.id }); saveLog(); } say(i.name || 'Tarama tamam', i.info || '', 9); buzz([10, 40, 10]); }),
    bus.on('mission:done', (e) => { const m = e?.mission; toast(`Görev tamam: ${m?.title || ''}`, 'good'); buzz([12, 50, 20]); }),
    bus.on('mission:start', (e) => { const m = e?.mission; if (m?.title && state.mode !== 'menu') toast(`Yeni görev: ${m.title}`); }),
    bus.on('ui:tap', pick), bus.on('menu', () => { lastSys = null; }), bus.on('resize', measure),
  ];
  let lastSys = null, hintNext = '', waiting = null;
  bus.on('ending', () => { hintNext = ''; endHint(); });
  const endHint = () => { if (hintEnd) { hintEnd = 0; cls(hint, 'on', false); } };
  function measure() { W = innerWidth; H = innerHeight; portrait = H > W; }

  // Uzayda bir cisme dokun: hedef seç
  function pick({ x, y }) {
    if (photo) { setPhoto(false); return; }
    if (state.mode !== 'space' || state.warping) return;
    let best = null, bd = 46;
    for (const b of state.bodies) { const q = project(b.position); if (!q) continue; const r = radiusPx(b), d = Math.max(0, Math.hypot(q.x - x, q.y - y) - r); if (d < bd || (d === 0 && best && bd === 0 && camDist(b) < camDist(best))) { bd = d; best = b; } }
    if (best && best !== state.target) { state.target = best; buzz(10); bus.emit('ui:click'); }
    else if (best) state.target = null;
  }
  const pq = { x: 0, y: 0 };
  function project(p) { v.set(p.x, p.y, p.z).applyMatrix4(ctx.camera.matrixWorldInverse); if (v.z > -.01) return null; v.applyMatrix4(ctx.camera.projectionMatrix); pq.x = (v.x + 1) * .5 * W; pq.y = (1 - v.y) * .5 * H; return pq; }
  const camDist = (b) => ctx.camera.position.distanceTo(b.position);
  const radiusPx = (b) => b.radius / Math.max(b.radius, camDist(b)) / Math.tan(ctx.camera.fov * Math.PI / 360) * H / 2;
  function hidden(b, d) { // başka bir cismin arkasında mı
    v2.copy(b.position).sub(ctx.camera.position).multiplyScalar(1 / d);
    for (const o of state.bodies) { if (o === b) continue; dir.copy(o.position).sub(ctx.camera.position); const t = dir.dot(v2); if (t > 0 && t < d - b.radius && dir.lengthSq() - t * t < o.radius * o.radius) return true; }
    return false;
  }

  // ---- mod geçişi
  function show(m) {
    if (m === mode) return; mode = m; root.dataset.mode = m; ui.dataset.mode = m; measure(); slow = 0;
    if (m === 'menu') { cls(title, 'on', false); cls(ui, 'cine', false); titleEnd = 0; setPhoto(false); screens.open('menu'); }
    else screens.leaveMenu();
    cls(card, 'on', false); cardEnd = 0; if (m !== 'surface' && m !== 'atmo') { cls(banner, 'on', false); cls(ret, 'on', false); }
    for (const k of marks) cls(k.e, 'on', false); cls(box, 'on', false); cls(arrow, 'on', false);
  }

  function update(dt) {
    clock += dt;
    if (state.mode !== mode && (state.mode === 'entry' || mode === 'entry' || mode === null)) show(state.mode);
    const inp = ctx.input;
    if (inp.pressed?.('menu')) { if (photo) setPhoto(false); else screens.escape(); }
    if (inp.pressed?.('map')) screens.toggle('map'); if (inp.pressed?.('codex')) screens.toggle('codex'); if (inp.pressed?.('photo')) setPhoto(!photo);
    if (held.length && !live.length && canToast(held[0][1])) toast(...held.shift());
    for (let i = live.length; i--;) if (clock > live[i].end) { live[i].e.remove(); live.splice(i, 1); }
    if (mode === 'menu') return;

    if (titleEnd && clock >= titleEnd) { titleEnd = 0; cls(title, 'on', false); cls(ui, 'cine', false); if (hintNext) { txt(hint, hintNext); cls(hint, 'on', true); if (waiting) waiting.t = clock; hintEnd = clock + 7.5; hintNext = ''; } }
    // Aynı anda tek uzun metin okunur: olay bandı bilgi kartını bekler
    if (waiting && clock - waiting.t > 12) waiting = null;
    if (waiting && !titleEnd && !cardEnd && !bannerEnd && !(hintEnd && clock < hintEnd - 3)) { txt(bt, EVENTS[waiting.n] || waiting.n); txt(bs, science(waiting.n, waiting.id)); cls(banner, 'on', true); bannerEnd = clock + 8; waiting = null; endHint(); }
    if (bannerEnd && clock > bannerEnd) { bannerEnd = 0; cls(banner, 'on', false); }
    if (cardEnd && clock > cardEnd) { cardEnd = 0; cls(card, 'on', false); }
    if (hintEnd && (cardEnd || clock > hintEnd)) endHint();

    // sıçrama ve iniş yazıları
    const w = state.warping ? 'w' : mode === 'entry' ? 'e' : '';
    if (w !== lastWarp) {
      lastWarp = w; cls(warp, 'on', w); cls(ui, 'busy', w);
      if (w === 'e') { const d = state.near?.def; txt(wn, d?.name); txt(wd, d?.kind === 'star' ? 'Işık küresine alçalıyoruz' : d?.atmo ? 'Atmosfere giriyoruz' : 'Yüzeye alçalıyoruz'); }
      if (w === 'w') { const y = warpTo; txt(wn, y?.name || 'Işık ötesi sıçrama'); txt(wd, y?.distance === 'Buradasın' ? 'Eve dönüyoruz' : `Güneş’ten ${y?.distance || ''}`); }
    }
    const tick = clock >= slow || dt === 0; if (tick) slow = clock + .12;
    if (mode === 'space') space(tick, dt); else if (mode === 'surface' || mode === 'atmo') ground(tick, dt);
  }
  let warpTo = null; subs.push(bus.on('warp:start', (e) => { warpTo = e?.system; }));

  const cell = (i, k, val) => { const c = cells[i]; cls(c.e, 'off', !val); if (val) { txt(c.k, k); txt(c.val, val); } };
  const speedText = (u) => { const c = u * 20000 / 299792.458; return c < 1 ? `${nf(Math.round(u * 20))} bin km/sn` : `${nf(c, c < 10 ? 1 : 0)} × ışık hızı`; };

  function mission() {
    const m = ctx.missions?.current; cls(misn, 'on', !!m?.title); if (!m?.title) return;
    txt(mt, m.title); sty(mp, 'transform', `scaleX(${Math.min(1, Math.max(0, m.progress || 0)).toFixed(2)})`);
  }

  // ---- uzay
  const placed = [];
  function space(tick) {
    const ship = ctx.ship, near = state.near;
    if (tick) {
      cls(info, 'on', !!near);
      if (near) {
        const nd = state.nearDist, on = state.canLand; txt(nm, near.def.name);
        txt(sub, on ? 'İniş menzilindesin' : near.def.facts?.type); cls(sub, 'hot', on);
        cell(0, 'Uzaklık', dist(nd)); cell(1, 'Hız', speedText(ship?.speed || 0)); cell(2, 'Işık yolu', nd > 1500 ? lightTime(nd) : ''); cell(3, '', '');
      }
      mission();
    }
    // etiketler: hedef ve yakındakiler önce, çakışan gizlenir
    placed.length = 0; let k = 0; const t = state.target, cam = ctx.camera.position; let boxOn = false, arrowOn = false;
    if (t && !state.warping) {
      const d = cam.distanceTo(t.position), q = project(t.position), r = radiusPx(t), pad = 10;
      const mk = `${t === near && state.canLand ? 'İniş menzilinde' : dist(ship?.position ? ship.position.distanceTo(t.position) - t.radius : d)}`;
      if (q && q.x > pad && q.x < W - pad && q.y > 60 && q.y < H - pad) {
        if (r < H * .42) { boxOn = true; const z = Math.round(Math.max(34, r * 2 + 18) / 2) * 2; sty(box, 'width', z + 'px'); sty(box, 'height', z + 'px'); pos(box, q.x - z / 2, q.y - z / 2); cls(box, 'left', q.x + z / 2 > W - 150); cls(box, 'bare', t === near && r > 60); txt(tn, t.def.name); if (tick) txt(td, mk); placed.push(q.x + z / 2 + 50, q.y, z / 2 + 60); }
      } else if (r < H) {
        arrowOn = true; v.set(t.position.x, t.position.y, t.position.z).applyMatrix4(ctx.camera.matrixWorldInverse);
        const l = Math.hypot(v.x, v.y) || 1, x = v.x / l, y = -v.y / l, x0 = 34, x1 = W - 34, y0 = portrait ? 230 : 96, y1 = H - (portrait ? 385 : 100), cx = W / 2, cy = (y0 + y1) / 2;
        const f = Math.min(Math.abs(x) < 1e-4 ? 1e9 : ((x > 0 ? x1 : x0) - cx) / x, Math.abs(y) < 1e-4 ? 1e9 : ((y > 0 ? y1 : y0) - cy) / y), ax = cx + x * f, ay = cy + y * f;
        pos(arrow, ax, ay); pos(ag, 0, 0, ` rotate(${Math.round(Math.atan2(y, x) * 57.3)}deg)`); cls(arrow, 'left', ax > W / 2); txt(an, t.def.name); if (tick) txt(ad, mk);
      }
    }
    cls(box, 'on', boxOn); cls(arrow, 'on', arrowOn);
    if (!state.warping) for (let pass = 0; pass < 2; pass++) for (const b of state.bodies) {
      if (k >= marks.length) break; const prio = b === near || !b.def.parent; if (b === t || prio !== (pass === 0)) continue;
      const d = cam.distanceTo(b.position); if (b.def.parent && d > 2600) continue;
      const q = project(b.position); if (!q || q.x < 8 || q.x > W - 20 || q.y < 70 || q.y > H - 20) continue;
      const r = radiusPx(b); if (r > 70 || hidden(b, d)) continue;
      const left = q.x > W - 120, lx = q.x + (r * .72 + 6) * (left ? -1 : 1), ly = q.y - r * .72 - 6; let hit = false;
      for (let i = 0; i < placed.length; i += 3) if (Math.abs(placed[i] - (lx + (left ? -40 : 40))) < 40 + placed[i + 2] && Math.abs(placed[i + 1] - ly) < 26) { hit = true; break; }
      if (hit || lx < 170 && ly < 250 && portrait || lx < 260 && ly < 200 && !portrait) continue;
      placed.push(lx + (left ? -40 : 40), ly, 40);
      const m = marks[k++]; pos(m.e, lx, ly); txt(m.n, b.def.name); if (tick || m.b !== b) txt(m.d, dist(d - b.radius)); m.b = b; cls(m.e, 'on', true); cls(m.e, 'left', left); cls(m.e, 'pin', false); cls(m.e, 'hot', false); cls(m.e, 'done', false);
    }
    for (; k < marks.length; k++) cls(marks[k].e, 'on', false);
  }

  // ---- yüzey ve bulutlar
  const order = [];
  function ground(tick) {
    const S = state.surface, b = state.body, ex = S?.explorer, cl = S?.cloud; if (!S || !b) return;
    const env = S.env, at = b.surface || b.clouds || {}, p = ex?.position || ctx.ship?.position || ctx.camera.position, vi = ctx.missions?.vitals;
    if (tick) {
      cls(info, 'on', true); txt(nm, b.name);
      let act = ''; live2.forEach((_, n) => { act = act ? act : EVENTS[n] || n; }); txt(sub, act || b.facts?.type); cls(sub, 'hot', !!act);
      const wind = env?.wind ? Math.hypot(env.wind.x, env.wind.z) : at.wind || 0;
      const temp = b.kind === 'star' ? b.facts?.temp?.split(' (')[0] : tempText(at.tempC ?? 0);
      if (ex) { cell(0, 'Sıcaklık', temp); cell(1, 'Yer çekimi', b.facts?.gravity); cell(2, 'Basınç', pres(at.pressure)); cell(3, 'Rüzgâr', wind > .4 ? `${nf(wind)} m/sn` : ''); }
      else { cell(0, 'Hız', `${nf(Math.round((ctx.ship?.speed || 0) * 3.6 / 10) * 10)} km/sa`); cell(1, 'Yükseklik', metres(Math.max(0, p.y - (cl?.floorY || 0)))); cell(2, 'Sıcaklık', temp); cell(3, 'Rüzgâr', wind > .4 ? `${nf(wind * 3.6)} km/sa` : ''); }
      cls(vitals, 'on', !!vi); txt(suit.e.firstChild, ex ? 'Giysi' : 'Gövde');
      if (vi) for (const [g, a] of [[suit, vi.suit], [oxy, vi.oxygen]]) { const q = Math.min(1, Math.max(0, a ?? 1)); sty(g.i, 'transform', `scaleX(${q.toFixed(2)})`); txt(g.p, '%' + Math.round(q * 100)); cls(g.e, 'low', q < .3); }
      mission();
      const hd = cl?.hazard || S.events?.hazard, lv = Math.min(1, Math.max(0, hd?.level || 0)); sty(hz, 'opacity', (lv < .05 ? 0 : .25 + lv * .75).toFixed(2));
      cls(hzT, 'on', lv > .3); if (lv > .3) txt(hzT, hd.text || HAZARD[hd.type] || EVENTS[hd.type] || 'Tehlike');
    }
    // pusula: −Z kuzey, saat yönü artı
    ctx.camera.getWorldDirection(dir); const head = Math.atan2(dir.x, -dir.z) * 180 / Math.PI;
    pos(strip, -(head + 180) * PXDEG, 0);
    const items = ex ? S.landmarks?.items : cl?.items; order.length = 0;
    if (items) for (const i of items) if (i?.position) { i.__d = Math.hypot(i.position.x - p.x, i.position.z - p.z); order.push(i); }
    order.sort(byDist);
    let k = 0, pi = 0; placed.length = 0;
    const bearing = (q, hot) => { if (pi >= pips.length) return; let a = Math.atan2(q.x - p.x, -(q.z - p.z)) * 180 / Math.PI - head; a = ((a + 540) % 360) - 180; const e = pips[pi++]; cls(e, 'on', Math.abs(a) < 47); cls(e, 'hot', hot); pos(e, a * PXDEG, 0); };
    const pin = (q, name, d, hot, done, lift) => {
      if (k >= marks.length) return; const m = marks[k]; v2.set(q.x, q.y + lift, q.z); const c = project(v2); if (!c || c.x < 10 || c.x > W - 10 || c.y < 100 || c.y > H - 40 || c.x < 270 && c.y < (portrait ? 350 : 250)) return;
      for (let i = 0; i < placed.length; i += 2) if (Math.abs(placed[i] - c.x) < 120 && Math.abs(placed[i + 1] - c.y) < 40) return;
      placed.push(c.x, c.y); k++; pos(m.e, c.x, c.y); txt(m.n, name); if (tick || m.b !== q) txt(m.d, done ? 'Tarandı' : metres(d)); m.b = q; cls(m.e, 'on', true); cls(m.e, 'pin', true); cls(m.e, 'hot', hot); cls(m.e, 'done', done); cls(m.e, 'left', false);
    };
    if (evMark && clock > evMark.end) evMark = null;
    if (evMark) { const d = Math.hypot(evMark.p.x - p.x, evMark.p.z - p.z); bearing(evMark.p, true); if (d > 25 && d < 9000) pin(evMark.p, EVENTS[evMark.n] || '', d, true, false, Math.min(60, d * .05)); }
    const home = ex?.shipPosition || S.landmarks?.shipPosition || ex?.ship?.position; if (home) { const d = Math.hypot(home.x - p.x, home.z - p.z); if (d > 45) { bearing(home, false); pin(home, 'Gemi', d, false, false, 7); } }
    let n = 0; for (const i of order) { if (n >= 5 || i.__d > (ex ? 2500 : 9000)) break; n++; bearing(i.position, false); if (i.__d > (i.radius || 4) + 6 || i.scanned) pin(i.position, i.name, i.__d, false, !!i.scanned, Math.min(14, (i.radius || 3) + 1.5)); }
    for (; k < marks.length; k++) cls(marks[k].e, 'on', false); for (; pi < pips.length; pi++) cls(pips[pi], 'on', false);
    // tarama
    const near = ex?.nearItem || cl?.nearItem, pr = ex?.scanProgress || cl?.scanProgress || 0; cls(ret, 'on', !!near && !near.scanned);
    if (near) txt(sname, pr > 0 ? 'Taranıyor' : near.name); sty(sring, 'stroke-dashoffset', (1 - Math.min(1, pr)).toFixed(3));
  }
  const byDist = (a, b) => (!!a.scanned - !!b.scanned) || a.__d - b.__d;
  const pres = (x) => !x ? 'Boşluk' : x < .001 ? '≈ 0 atm' : `${nf(x, x < .1 ? 3 : x < 10 && x % 1 ? 2 : 0)} atm`;

  ctx.audio?.setVolume?.(store.get('volume', .8));
  return hud;
}

// İmza motifi: ufuk çizgisi — ince, kavisli, ortası ışıyan yay
function horizon() {
  const id = 'uf' + Math.random().toString(36).slice(2, 7), g = s('linearGradient', { id, x1: 0, x2: 1 }, ...[[0, 0], [.32, .55], [.5, 1], [.68, .55], [1, 0]].map(([o, a]) => s('stop', { offset: o, 'stop-color': o === .5 ? '#ffe3cf' : '#ff9a6b', 'stop-opacity': a })));
  const p = 'M0 26 Q300 -10 600 26';
  return s('svg', { class: 'horizon', viewBox: '0 0 600 30', preserveAspectRatio: 'none', 'aria-hidden': 'true' }, s('defs', {}, g), s('path', { d: p, fill: 'none', stroke: `url(#${id})`, 'stroke-width': 7, opacity: .14, 'vector-effect': 'non-scaling-stroke' }), s('path', { d: p, fill: 'none', stroke: `url(#${id})`, 'stroke-width': 1.4, 'vector-effect': 'non-scaling-stroke' }));
}
