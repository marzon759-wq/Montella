import { h, s, icon, btn, txt, nf } from './dom.js';
import { EVENTS } from '../data/bodies.js';
import { science, eventsOf, ORBIT, LANDWORD } from './facts.js';
import { discInto } from './discs.js';

// Tam ekran katmanlar: ana menü, harita, kayıt defteri, ayarlar, olay listesi, duraklat, nasıl oynanır
export function createScreens(ctx, hud, horizon) {
  const { state, bus, store, BODIES, SYSTEMS } = ctx, game = () => ctx.game, dpr = Math.min(2, devicePixelRatio || 1);
  const root = h('div', { class: 'screens' }); ctx.ui.append(root);
  let cur = null, back = null, after = null;
  const B = (label, fn, o) => btn(ctx, label, fn, o);
  const primary = (label, fn, ic) => B(label, fn, { ic, c: 'btn primary', size: 20 });
  const plain = (label, fn, ic) => B(label, fn, { ic, c: 'btn', size: 20 });

  const api = {
    get current() { return cur; }, open, close,
    toggle(n) { if (cur === n) close(); else if (cur !== 'menu' && ['space', 'surface', 'atmo'].includes(state.mode)) open(n); },
    escape() { if (cur && cur !== 'menu') close(); else if (!cur && ['space', 'surface', 'atmo'].includes(state.mode)) open('pause'); },
    leaveMenu() { if (cur) { back = null; shut(); } }, dispose() { root.remove(); offs.forEach((f) => f()); },
  };
  const offs = [bus.on('space:enter', () => { if (after) { const id = after; after = null; game().travel(id); } })];

  function open(name, arg) {
    const inMenu = state.mode === 'menu'; if (name !== 'menu' && !cur) back = null; else if (cur && cur !== name) back = cur;
    cur = name; const el = VIEWS[name](arg); el.classList.add('screen', 's-' + name); root.replaceChildren(el);
    ctx.ui.classList.add('open'); ctx.input.setBlocked?.(true); if (!inMenu) game()?.pause(true);
    requestAnimationFrame(() => el.classList.add('in'));
  }
  function shut() { cur = null; root.replaceChildren(); ctx.ui.classList.remove('open'); ctx.input.setBlocked?.(false); game()?.pause(false); }
  function close() { const b = back; back = null; if (state.mode === 'menu') { if (cur !== 'menu') open('menu'); return; } if (b && b !== 'menu') { open(b); back = null; } else shut(); }
  // Geçiş başlatan komutlar duraklatma kalkmadan işlemez
  const go = (fn) => { back = null; if (state.mode !== 'menu') shut(); fn(); };

  function frame(title, body, { tabs, extra } = {}) {
    const x = B(null, close, { ic: 'close', aria: 'Kapat', c: 'ib' });
    return h('div', null, h('header', null, h('h2', { text: title }), tabs, h('div', { class: 'grow' }), extra, x), body);
  }
  function tabbar(list, sel, on) {
    const e = h('nav', { class: 'tabs', role: 'tablist' }); const paint = (id) => { for (const b of e.children) { const y = b.dataset.id === id; b.setAttribute('aria-selected', y); } };
    for (const [id, label] of list) { const b = B(label, () => { paint(id); on(id); }, { c: 'tab' }); b.dataset.id = id; b.setAttribute('role', 'tab'); e.append(b); } paint(sel); return e;
  }
  const pic = (def, size) => { const c = h('canvas', { class: 'disc', style: `width:${size}px;height:${size}px`, 'aria-hidden': 'true' }); discInto(c, def, Math.round(size * dpr)); return c; };
  const dl = (rows) => h('dl', { class: 'facts' }, rows.filter((r) => r[1]).map(([a, b]) => h('div', null, h('dt', { text: a }), h('dd', { text: b }))));

  // ---- ana menü
  function canResume() { const m = ctx.missions || {}, q = m.canResume ?? m.hasSave ?? m.canContinue; if (typeof m.resume !== 'function') return false; return typeof q === 'function' ? !!q.call(m) : q != null ? !!q : !!store.get('save', null); }
  const VIEWS = {
    menu() {
      const res = canResume(), start = (r) => { ctx.audio?.unlock?.(); if (r) { ctx.missions.resume(); } else game().start('sol'); };
      return h('div', null, h('div', { class: 'poster' },
        h('h1', null, h('span', { text: 'Sonsuz' }), h('span', { text: 'Ufuk' })), horizon(),
        h('p', { class: 'lede', text: 'On yedi dünya, beş yıldız sistemi, tek bir gemi.' }),
        h('div', { class: 'go' }, primary(res ? 'Devam et' : 'Yolculuğa başla', () => start(res), 'play'), res && plain('Yeni yolculuk', (e) => { const b = e.currentTarget; if (!b.dataset.sure) { b.dataset.sure = 1; b.querySelector('span').textContent = 'Kayıt silinsin mi?'; return; } ctx.missions.reset?.(); hud.resetLog(); start(false); })),
        h('div', { class: 'more' }, B('Sistem seç', () => open('map', 'systems'), { c: 'link' }), B('Nasıl oynanır', () => open('help'), { c: 'link' }), B('Ayarlar', () => open('settings'), { c: 'link' }))));
    },
    pause() {
      return h('div', { class: 'sheet' }, h('div', { class: 'panel scroll' }, h('h2', { text: 'Duraklatıldı' }), h('p', { class: 'dim', text: state.body ? `${state.body.name}, ${state.system?.name || ''}` : state.system?.name || '' }), horizon(),
        h('div', { class: 'list' }, [['Sürdür', 'play', close], ['Fotoğraf modu', 'camera', () => { go(() => { hud.setPhoto(true); }); }], ['Ayarlar', 'gear', () => open('settings')], ['Nasıl oynanır', 'help', () => open('help')], ['Ana menüye dön', 'home', () => go(() => game().toMenu())]].map(([t, i, f]) => B(t, f, { ic: i, c: 'row', size: 22 })))));
    },
    help() {
      const kb = matchMedia('(pointer:fine)').matches;
      const L = kb ? [['Uç ya da yürü', 'W, A, S, D tuşları. Fareyle sürükleyerek etrafına bak.'], ['Hız', 'Uçarken fare tekeri ya da R ve V itkiyi ayarlar, Shift hızlandırır, boşluk frenler.'], ['Yüzeyde', 'Boşluk jet sırt çantasını ateşler, Shift koşturur, F aracı çağırır, H lambayı açar.'], ['Keşif', 'E tarar, L iner ya da kalkar, C kamerayı değiştirir, M haritayı, J kayıt defterini açar.']]
        : [['Sol başparmak', 'Ekranın solunda dokunduğun yerde bir çubuk belirir. Uzayda yön verir, yüzeyde yürütür; sonuna dek itersen koşarsın.'], ['Sağ başparmak', 'Boş alanda sürükleyerek etrafına bak. Sağ kenardaki kol geminin itkisini ayarlar.'], ['Gezegene git', 'Bir gezegene dokun ya da haritadan seç, gemi rotayı kendi izler. Yeterince yaklaşınca “İniş yap” belirir.'], ['Yüzeyde keşfet', 'İşaretlere yürü ve “Tara”ya bas. Jet ile sıçra, araçla uzaklara git, dönmek için “Kalkış”a dokun.']];
      return frame('Nasıl oynanır', h('div', { class: 'scroll col' }, h('div', { class: 'steps' }, [...L, ['Doğa olayları', 'Her dünyanın kendi olayları vardır ve kendiliğinden başlar. Beklemek istemezsen şimşek simgesinden olayı sen çağır.'], ['Dayanıklılık', 'Fırtına, ışınım ve sıcak giysini yıpratır. Ekranın kenarı kızarırsa oradan uzaklaş.']].map(([a, b]) => h('section', null, h('h3', { text: a }), h('p', { text: b }))))));
    },
    settings() {
      const inp = ctx.input.settings || { sens: 1, invert: false }, save = () => ctx.input.saveSettings?.();
      const range = (label, min, max, step, val, fmt, on) => { const o = h('output', { text: fmt(val) }), r = h('input', { type: 'range', min, max, step, value: val, 'aria-label': label }), p = () => r.style.setProperty('--p', (r.value - min) / (max - min)); p(); r.addEventListener('input', () => { p(); o.textContent = fmt(+r.value); on(+r.value); }); return h('div', { class: 'set' }, h('label', { text: label }), o, r); };
      const pct = (v) => `%${Math.round(v * 100)}`;
      const seg = (label, opts, sel, on) => { const e = h('div', { class: 'seg', role: 'radiogroup', 'aria-label': label }); const paint = (x) => { for (const b of e.children) b.setAttribute('aria-checked', b.dataset.v === x); }; for (const [v, t] of opts) { const b = B(t, () => { paint(v); on(v); }, { c: '' }); b.dataset.v = v; b.setAttribute('role', 'radio'); e.append(b); } paint(sel); return h('div', { class: 'set' }, h('label', { text: label }), e); };
      const full = document.fullscreenEnabled || document.webkitFullscreenEnabled;
      return frame('Ayarlar', h('div', { class: 'scroll col' }, h('div', { class: 'sets' },
        seg('Görüntü kalitesi', [['low', 'Düşük'], ['medium', 'Orta'], ['high', 'Yüksek']], ctx.quality?.name || store.get('quality', 'medium'), (v) => game().setQuality(v)), h('p', { class: 'dim', text: 'Oyun takılırsa düşük kaliteye geç. Bazı ayrıntılar yeni bir dünyaya geçince değişir.' }),
        range('Ses düzeyi', 0, 1, .05, store.get('volume', .8), pct, (v) => { store.set('volume', v); ctx.audio?.setVolume?.(v); }),
        range('Bakış hassasiyeti', .4, 2, .05, inp.sens, pct, (v) => { inp.sens = v; save(); }),
        seg('Dikey bakış', [['0', 'Normal'], ['1', 'Ters']], inp.invert ? '1' : '0', (v) => { inp.invert = v === '1'; save(); }),
        full && h('div', { class: 'set' }, h('label', { text: 'Tam ekran' }), plain(document.fullscreenElement ? 'Tam ekrandan çık' : 'Tam ekrana geç', async (e) => { const l = e.currentTarget.querySelector('span'); try { if (document.fullscreenElement) { await document.exitFullscreen(); l.textContent = 'Tam ekrana geç'; } else { const d = document.documentElement; await (d.requestFullscreen || d.webkitRequestFullscreen).call(d, { navigationUI: 'hide' }); l.textContent = 'Tam ekrandan çık'; } } catch { l.textContent = 'Bu pencerede açılamıyor'; } }, 'full')))));
    },
    events() {
      const b = state.body, list = eventsOf(b);
      return h('div', { class: 'sheet right' }, h('div', { class: 'panel scroll' }, h('header', null, h('h2', { text: 'Olay çağır' }), h('div', { class: 'grow' }), B(null, close, { ic: 'close', aria: 'Kapat', c: 'ib' })), h('p', { class: 'dim', text: b ? `${b.name} üzerinde görülebilen olaylar. Seçtiğin hemen başlar.` : '' }),
        h('div', { class: 'evs' }, list.map((n) => B(null, () => go(() => game().trigger(n)), { c: 'ev', aria: EVENTS[n] })).map((e, i) => { e.append(h('b', { text: EVENTS[list[i]] || list[i] }), h('span', { text: science(list[i], b.id) })); return e; }))));
    },
    map(tab) {
      const inMenu = state.mode === 'menu'; tab = tab || 'bodies'; const body = h('div', { class: 'map' });
      const draw = (t) => body.replaceChildren(...(t === 'systems' ? systems() : bodies()));
      const el = frame('Yıldız haritası', body, { tabs: !inMenu && tabbar([['bodies', state.system?.name || 'Bu sistem'], ['systems', 'Yıldızlar']], tab, draw) });
      draw(tab); return el;
    },
    codex: codex,
  };

  // ---- harita: yörünge şeridi. Boyutlar karekökle sıkıştırılır, sıra gerçektir
  const PX = (d) => d.kind === 'star' ? 108 + d.radius * .05 : d.kind === 'blackhole' ? 120 : d.kind === 'pulsar' ? 34 : 14 + Math.sqrt(d.radius) * 5.4;
  const FILL = (d) => d.kind === 'star' ? .5 : d.kind === 'blackhole' ? .3 : d.kind === 'pulsar' ? .13 : d.rings ? .42 : .93;
  function orbits(ids, onPick, sel) {
    const strip = h('div', { class: 'orbits scroll' }), inner = h('div', { class: 'inner' }), svg = s('svg', { class: 'arcs', 'aria-hidden': 'true' }), nodes = new Map(); strip.append(inner); inner.append(svg);
    const tops = ids.filter((i) => !BODIES[i].parent); let x = 0; const arcs = [];
    const node = (id, cx, dy, small) => {
      const d = BODIES[id], z = PX(d) * (small ? .8 : 1), cz = z / FILL(d), hit = Math.max(56, Math.min(z + 16, 150));
      const e = B(null, () => select(id), { c: 'node' + (small ? ' moon' : ''), aria: d.name }); e.style.cssText = `left:${cx}px;top:calc(var(--mid) + ${dy}px);width:${hit}px;height:${hit}px`;
      e.append(pic(d, Math.round(cz)), h('span', { text: d.name, style: `top:${hit / 2 + z / 2 + 5}px` }));
      if (id === (state.body?.id || state.near?.id)) e.append(h('em', { text: 'Buradasın', style: small ? `top:${hit / 2 + z / 2 + 24}px` : `bottom:${hit / 2 + z / 2 + (d.rings ? 14 : 7)}px` })); inner.append(e); nodes.set(id, e); return z;
    };
    for (const id of tops) {
      const d = BODIES[id], moons = ids.filter((i) => BODIES[i].parent === id), z = PX(d), half = Math.max(z / 2 * (d.rings ? 1.7 : 1), 38, moons.length * 41);
      x += x ? half + 24 : Math.max(half, 74); node(id, x, 0); if (x > 100) arcs.push(x);
      moons.forEach((m, k) => node(m, x + (k - (moons.length - 1) / 2) * 84, z / 2 + 66, true)); x += half;
    }
    const W = x + 40; inner.style.width = W + 'px'; const c0 = tops.length ? parseFloat(nodes.get(tops[0]).style.left) : 0;
    svg.setAttribute('width', W); for (const a of arcs) svg.append(s('circle', { cx: c0, cy: 0, r: a - c0 }));
    function select(id) { nodes.forEach((e, k) => e.setAttribute('aria-pressed', k === id)); onPick(id); const e = nodes.get(id); if (e) strip.scrollTo({ left: parseFloat(e.style.left) - strip.clientWidth / 2, behavior: 'smooth' }); }
    queueMicrotask(() => { if (nodes.has(sel)) { nodes.get(sel).setAttribute('aria-pressed', true); requestAnimationFrame(() => { strip.scrollLeft = parseFloat(nodes.get(sel).style.left) - strip.clientWidth / 2; }); } });
    // fareyle sürükleyerek kaydır
    let p = null; strip.addEventListener('wheel', (e) => { strip.scrollLeft += e.deltaY + e.deltaX; }, { passive: true }); strip.addEventListener('pointerdown', (e) => { if (e.pointerType === 'mouse') p = { x: e.clientX, l: strip.scrollLeft }; }); strip.addEventListener('pointermove', (e) => { if (p) strip.scrollLeft = p.l - (e.clientX - p.x); }); ['pointerup', 'pointerleave'].forEach((n) => strip.addEventListener(n, () => { p = null; }));
    return strip;
  }
  function bodies() {
    const sys = state.system || SYSTEMS.sol, card = h('div', { class: 'detail scroll' }), here = state.body?.id, sel = here || state.target?.id || state.near?.id || sys.start.near;
    const show = (id) => {
      const d = BODIES[id], f = d.facts, near = state.mode === 'space' && state.near?.id === id; let a;
      if (id === here) a = h('p', { class: 'dim', text: 'Şu an buradasın.' });
      else if (near && state.canLand) a = primary('İniş yap', () => go(() => game().land()), 'land');
      else if (state.mode === 'space') a = primary('Rotayı çiz', () => go(() => { game().travel(id); hud.toast(`Rota: ${d.name}. Gemi oraya kendi uçuyor.`); }), 'auto');
      else a = primary('Kalk ve rotayı çiz', () => go(() => { after = id; if (!game().launch()) after = null; }), 'launch');
      card.replaceChildren(h('div', { class: 'dtext' }, h('h3', { text: d.name }), h('p', { class: 'dim', text: f.type + (LANDWORD[d.land] ? `. ${LANDWORD[d.land]}.` : '. İnilecek yüzeyi yok, yakından izlenir.') }), h('p', { text: f.note })), dl([['Çap', f.diameter], ['Yer çekimi', f.gravity], ['Sıcaklık', f.temp], ['Bir gün', f.day], ['Yörünge uzaklığı', ORBIT[id]]]), h('div', { class: 'do' }, a));
    };
    show(sel); return [orbits(sys.bodies, show, sel), card];
  }
  function systems() {
    const inMenu = state.mode === 'menu', now = inMenu ? 'sol' : state.systemId, card = h('div', { class: 'detail scroll' }), list = h('div', { class: 'stars scroll' });
    const pick = (id) => {
      for (const e of list.children) e.setAttribute('aria-pressed', e.dataset.id === id);
      const y = SYSTEMS[id], d = BODIES[y.star], f = d.facts, others = y.bodies.filter((b) => b !== y.star), go2 = (n) => go(() => { ctx.audio?.unlock?.(); if (inMenu) game().start(id); else game().warp(id, n); });
      card.replaceChildren(h('div', { class: 'dtext' }, h('h3', { text: y.name }), h('p', { class: 'dim', text: `${id === 'sol' ? 'Evimiz' : `Güneş’ten ${y.distance}`}. ${f.type}.` }), h('p', { text: f.note })),
        others.length ? h('div', { class: 'worlds' }, others.map((b) => { const e = !inMenu && id !== now ? B(null, () => go2(b), { c: 'world', aria: BODIES[b].name }) : h('div', { class: 'world' }); e.append(h('i', null, pic(BODIES[b], Math.round(30 / FILL(BODIES[b])))), h('span', { text: BODIES[b].name })); return e; })) : dl([['Çap', f.diameter], ['Sıcaklık', f.temp], ['Dönüş', f.day === '—' ? '' : f.day]]),
        h('div', { class: 'do' }, id === now && !inMenu ? h('p', { class: 'dim', text: 'Bu sistemdesin.' }) : primary(inMenu ? 'Burada başla' : 'Sıçrama yap', () => go2(), inMenu ? 'play' : 'boost')));
    };
    for (const id in SYSTEMS) { const y = SYSTEMS[id], d = BODIES[y.star], e = B(null, () => pick(id), { c: 'sys', aria: y.name }); e.dataset.id = id; e.append(h('i', null, pic(d, d.kind === 'blackhole' ? 84 : d.kind === 'pulsar' ? 92 : Math.round(76 + d.radius * .03))), h('b', { text: y.name }), h('span', { text: id === now && !inMenu ? 'Buradasın' : id === 'sol' ? 'Evimiz' : y.distance })); list.append(e); }
    pick(now); return [list, card];
  }

  // ---- kayıt defteri
  const arr = (x) => { if (!x) return []; if (Array.isArray(x)) return x; if (x instanceof Map) return [...x].map(([k, v]) => typeof v === 'object' ? { id: k, ...v } : k); if (typeof x[Symbol.iterator] === 'function') return [...x]; if (typeof x === 'object') return Object.entries(x).filter(([, v]) => v).map(([k, v]) => typeof v === 'object' ? { id: k, ...v } : k); return []; };
  function codex(tab) {
    const cx = ctx.missions?.codex || {}, seen = new Set([...arr(cx.bodies).map((b) => b.id || b), ...hud.log.bodies]);
    const items = new Map(); for (const i of [...hud.log.items, ...arr(cx.items)]) { const o = typeof i === 'string' ? { id: i, name: i } : i; if (o?.name) items.set(o.name, { ...items.get(o.name), ...o }); }
    const evs = new Map(); for (const e of [...hud.log.events, ...arr(cx.events)]) { const id = e.id || e.name || e; if (!EVENTS[id]) continue; const s = evs.get(id) || evs.set(id, new Set()).get(id), at = e.body?.id || e.body || e.bodyId; if (BODIES[at]) s.add(at); }
    const pane = h('div', { class: 'scroll pane' }), none = (t) => h('p', { class: 'empty', text: t });
    const T = {
      missions() {
        const c = ctx.missions?.current, all = arr(ctx.missions?.list); if (!all.length && !c) return [none('Görevler yolculuk başlayınca burada görünür.')];
        const isDone = (m) => !!(m.done || m.completed || m.status === 'done' || (m !== c && m.progress >= 1)), order = [...all].sort((a, b) => (b === c || b.id === c?.id) - (a === c || a.id === c?.id) || isDone(a) - isDone(b));
        const x = ctx.missions?.stats, km = (v) => v >= 1e6 ? `${nf(v / 1e6, 1)} milyon km` : `${nf(v, v < 10 ? 1 : 0)} km`;
        return [x && h('div', { class: 'tally' }, dl([['Rütbe', x.rank], ['Uzayda yol', km(x.spaceKm || 0)], ['Yüzeyde yol', km(x.surfaceKm || 0)], ['İniş', nf(x.landings || 0)], ['Tarama', nf(x.scans || 0)]])), h('div', { class: 'miss' }, (order.length ? order : [c]).map((m) => { const on = m === c || (c?.id != null && m.id === c.id), dn = isDone(m), p = Math.min(1, dn ? 1 : m.progress || 0), bar = h('i'); bar.style.transform = `scaleX(${p})`; return h('section', { class: (on ? 'cur' : '') + (dn ? ' done' : '') }, h('div', null, h('h3', { text: m.title }), dn && icon('check', 20)), h('p', { text: m.desc }), on && m.hint && h('p', { class: 'tip', text: m.hint }), on && h('u', null, bar)); }))].filter(Boolean);
      },
      bodies() {
        const ids = Object.keys(BODIES); return [h('p', { class: 'dim count', text: `${seen.size} / ${ids.length} gök cismi ziyaret edildi` }), h('div', { class: 'grid' }, ids.map((id) => { const d = BODIES[id], y = seen.has(id), e = h('section', { class: 'bodyc' + (y ? '' : ' no') }, h('i', null, pic(d, Math.round(58 / Math.max(.42, FILL(d))))), h('div', null, h('h3', { text: d.name }), h('p', { text: y ? d.facts.note : 'Henüz gidilmedi' }))); return e; }))];
      },
      items() { return items.size ? [h('div', { class: 'ents' }, [...items.values()].map((i) => h('section', null, h('h3', { text: i.name }), h('p', { text: i.info || '' }), BODIES[i.body?.id || i.body] && h('span', { class: 'dim', text: BODIES[i.body?.id || i.body].name }))))] : [none('Bir dünyaya in, işaretlere yaklaş ve “Tara”ya bas. Bulduğun her şey burada saklanır.')]; },
      events() { return evs.size ? [h('p', { class: 'dim count', text: `${evs.size} / ${Object.keys(EVENTS).length} olaya tanık oldun` }), h('div', { class: 'ents' }, [...evs].map(([id, at]) => h('section', null, h('h3', { text: EVENTS[id] }), h('p', { text: science(id, at.size === 1 ? [...at][0] : '') }), at.size > 0 && h('span', { class: 'dim', text: [...at].map((b) => BODIES[b].name).join(', ') }))))] : [none('Henüz bir doğa olayına tanık olmadın. Yüzeydeyken şimşek simgesinden bir olay çağırabilirsin.')]; },
    };
    const draw = (t) => { pane.replaceChildren(...T[t]()); pane.scrollTop = 0; }; tab = T[tab] ? tab : 'missions'; draw(tab);
    return frame('Kayıt defteri', pane, { tabs: tabbar([['missions', 'Görevler'], ['bodies', 'Dünyalar'], ['items', 'Keşifler'], ['events', 'Olaylar']], tab, draw) });
  }
  return api;
}
