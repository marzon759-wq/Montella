// Menu, HUD, sheets and hints. DOM only; the 3D scene is live behind it.
import { SEASONS, SEASON_H, DUR } from './config.js';
import * as Squirrel from './squirrel.js';

// ---- drawn icons (48x48; outline comes from CSS .ic) ----
const ic = (body, cls = '') => `<svg class="ic ${cls}" viewBox="0 0 48 48" aria-hidden="true">${body}</svg>`;
const LEAF = 'M8 40C4 18 18 6 42 7 43 30 30 44 8 40Z';
const petals = (n, r, w, h, fill) => Array.from({ length: n }, (_, i) => `<ellipse cx="24" cy="${24 - r}" rx="${w}" ry="${h}" fill="${fill}" transform="rotate(${(360 / n) * i} 24 24)"/>`).join('');
const STAR = 'M24 5L30 17.5 43.5 19.3 33.7 28.8 36.2 42.3 24 35.7 11.8 42.3 14.3 28.8 4.5 19.3 18 17.500Z';
const nut = (dy = 0) => `<g transform="translate(0 ${dy})"><path d="M11 21C11 34 19 39 24 44 29 39 37 34 37 21Z" fill="#f2a03d"/><path d="M7 22C6 7 42 7 41 22Q24 28 7 22ZM22 11L24 4 30 5 28 11Z" fill="#8a4f28"/></g>`;
const I = {
  seed: ic('<path d="M11 21C11 34 19 39 24 45 29 39 37 34 37 21Z" fill="#ffd21f"/><path class="hl" d="M17 28Q18 32 20 34"/><path d="M7 22C6 8 42 8 41 22Q24 28 7 22ZM22 11L24 4 30 5 28 11Z" fill="#f08a0c"/>'),
  peak: ic('<path d="M12 44V6" class="ln"/><path d="M12 8C22 3 28 13 41 8L36 18 41 28C28 33 22 23 12 28Z" fill="#ff5a4a"/>'),
  play: ic('<path d="M14 8L40 24 14 40Z" fill="#fff"/>'),
  pause: ic('<rect x="11" y="9" width="10" height="30" rx="3" fill="#fff"/><rect x="27" y="9" width="10" height="30" rx="3" fill="#fff"/>'),
  again: ic('<path class="ln2" d="M37 15A16 16 0 1 0 40 26"/><path d="M41 5V20H26Z" fill="#fff"/>'),
  home: ic('<path d="M10 22V41H38V22" fill="#fff4dc"/><path d="M4 25L24 7 44 25Z" fill="#ff7a4a"/><path d="M19 41V29H29V41" fill="#b9743f"/>'),
  music: ic('<path class="ln" d="M18 36V11L39 7V32"/><path class="ln" d="M18 18L39 14"/><ellipse cx="13" cy="37" rx="7" ry="5.5" fill="#ffc83d"/><ellipse cx="34" cy="33" rx="7" ry="5.5" fill="#ffc83d"/>'),
  sfx: ic('<path d="M6 18H14L26 8V40L14 30H6Z" fill="#7fd44a"/><path class="ln" d="M32 18Q36 24 32 30M38 12Q46 24 38 36"/>'),
  help: ic('<circle cx="24" cy="24" r="19" fill="#6fcdf5"/><path class="ln3" d="M18 19C18 11 31 11 31 19 31 24 24 24 24 29"/><circle cx="24" cy="36" r="1.5" class="dot"/>'),
  close: ic('<path class="ln" d="M13 13L35 35M35 13L13 35"/>'),
  check: ic('<path class="ln" d="M10 25L20 35 38 13"/>'),
  hand: ic('<path d="M19 27V9C19 3 27 3 27 9V21L37 23C42 24 42 28 41 32L38 43H21L11 31C9 27 14 24 19 30" fill="#fff4dc"/>'),
  // seasons
  bahar: ic(petals(5, 11, 7.5, 9.5, '#ff8fbd') + '<circle cx="24" cy="24" r="5.5" fill="#ffd23f"/>'),
  yaz: ic('<path class="ln" d="M24 3V8M24 40V45M3 24H8M40 24H45M9 9L12.5 12.500M35.5 35.500L39 39M39 9L35.5 12.500M12.5 35.500L9 39"/><circle cx="24" cy="24" r="11" fill="#ffc21f"/>'),
  sonbahar: ic(`<path d="M24 4L28 13 36 9 35 18 45 20 37 28 39 34 27 33 24 45 21 33 9 34 11 28 3 20 13 18 12 9 20 13Z" fill="#ff7a1f"/><path class="thin" d="M24 33V19M24 27L31 21M24 27L17 21"/>`),
  kis: ic(`<circle cx="24" cy="24" r="20" fill="#4fbdf2"/><path class="snow" d="M24 10V38M12 17L36 31M36 17L12 31M20 12L24 16 28 12M20 36L24 32 28 36"/>`),
  yildiz: ic(`<path d="${STAR}" fill="#ffe14d"/>`),
  // power-ups
  ucus: ic('<path class="ln" d="M24 24L20 45"/><path class="ln" d="M24 22V5M24 22L10 9M24 22L38 9M24 22L5 22M24 22L43 22"/><g fill="#fff"><circle cx="24" cy="6" r="4.5"/><circle cx="10" cy="10" r="4.5"/><circle cx="38" cy="10" r="4.5"/><circle cx="6" cy="23" r="4.5"/><circle cx="42" cy="23" r="4.5"/></g><circle cx="24" cy="23" r="5" fill="#ffd23f"/>'),
  kalkan: ic(nut()),
  miknatis: ic('<path d="M7 7H18V24C18 32 30 32 30 24V7H41V25C41 48 7 48 7 25Z" fill="#ff4f63"/><path d="M7 7H18V16H7ZM30 7H41V16H30Z" fill="#fff"/>'),
  // platforms
  dal: ic('<path d="M3 21H37C45 21 45 33 37 33H3Z" fill="#a9683a"/><ellipse cx="38" cy="27" rx="4" ry="6" fill="#f0c98e"/><path d="M14 21C10 11 17 6 25 7 26 16 21 21 14 21Z" fill="#7ed23f"/>'),
  mantar: ic('<path d="M18 25H30L33 43H15Z" fill="#fff4dc"/><path d="M3 27C3 0 45 0 45 27Q24 33 3 27Z" fill="#ff4f4a"/><g class="spots"><circle cx="16" cy="16" r="3.5"/><circle cx="29" cy="12" r="3"/><circle cx="35" cy="21" r="3"/></g>'),
  yaprak: ic(`<path d="${LEAF}" fill="#ff9a2b"/><path class="thin" d="M8 40L32 17M19 29V20M19 29H28"/>`),
  buz: ic('<path d="M4 14H44L40 28 34 26 31 41 25 28 19 36 15 27 8 30Z" fill="#a8e4ff"/><path class="hl" d="M12 20H27"/>'),
  recine: ic('<path d="M3 12H45V21C45 26 40 25 39 30 38 36 31 36 31 29 30 25 26 26 25 34 24 44 15 43 16 33 16 26 11 25 9 28 5 30 3 26 3 21Z" fill="#ffab1f"/><path class="hl" d="M10 18H24"/>'),
  hareketli: ic('<rect x="9" y="17" width="30" height="13" rx="6" fill="#a9683a"/><path class="ln" d="M12 38H36M8 38L13 34M8 38L13 42M40 38L35 34M40 38L35 42"/>'),
  // enemies
  ari: ic('<g fill="#e6f7ff"><ellipse cx="19" cy="13" rx="6" ry="9" transform="rotate(-20 19 13)"/><ellipse cx="30" cy="13" rx="6" ry="9" transform="rotate(20 30 13)"/></g><ellipse cx="24" cy="29" rx="18" ry="13" fill="#ffcf2e"/><path class="stripe" d="M27 17V41M35 20V38"/><circle cx="14" cy="27" r="2" class="dot"/>'),
  baykus: ic('<path d="M7 6L17 11H31L41 6V28C41 48 7 48 7 28Z" fill="#a9764f"/><circle cx="16" cy="22" r="8" fill="#fff"/><circle cx="32" cy="22" r="8" fill="#fff"/><circle cx="17" cy="22" r="2.5" class="dot"/><circle cx="31" cy="22" r="2.5" class="dot"/><path d="M20 29H28L24 36Z" fill="#ffb52e"/>'),
  diken: ic('<path class="ln" d="M9 21L6 12M18 17L16 7M28 17L29 7M38 20L42 11"/><g fill="#9bd13b"><circle cx="38" cy="30" r="8"/><circle cx="28" cy="28" r="9"/><circle cx="17" cy="30" r="10"/></g><circle cx="13" cy="29" r="2" class="dot"/><circle cx="21" cy="29" r="2" class="dot"/><path class="thin" d="M13 36Q17 33 21 36"/>'),
};

const TIPS = {
  bahar: 'Mantara bas, göğe fırla!',
  yaz: 'Reçine yapışır, arı dolaşır!',
  sonbahar: 'Yapraklar bir kez taşır!',
  kis: 'Buz kayar, erken yön ver!',
  yildiz: 'Yıldızlar yanıp söner!',
};
const TO_SEASON = { bahar: 'İlkbahara', yaz: 'Yaza', sonbahar: 'Sonbahara', kis: 'Kışa', yildiz: 'Yıldızlara' };
// [face, side] per season, for buttons and bars
const ACCENT = { bahar: ['#ff5f9e', '#b92a66'], yaz: ['#ffb300', '#c47400'], sonbahar: ['#ff7a1f', '#b8430f'], kis: ['#2fb4ee', '#16709f'], yildiz: ['#2cc9d4', '#107583'] };

// ---- costume swatch ----
const css = (c) => (typeof c === 'number' ? '#' + c.toString(16).padStart(6, '0') : typeof c === 'string' ? (/^[0-9a-f]{6}$/i.test(c) ? '#' + c : c.replace(/^0x/, '#')) : null);
function palette(colors) {
  const src = colors && typeof colors === 'object' ? colors : [];
  const list = Object.values(src).map(css).filter(Boolean);
  const pick = (names, i, fallback) => {
    if (!Array.isArray(src)) for (const k of Object.keys(src)) if (names.test(k) && css(src[k])) return css(src[k]);
    return list[i] || fallback;
  };
  return { fur: pick(/fur|body|main|base|kurk|govde/i, 0, '#d9783a'), belly: pick(/belly|light|cream|face|karin/i, 1, '#ffe3bd'), tail: pick(/tail|dark|kuyruk/i, 2, list[0] || '#b85c26'), extra: pick(/accent|scarf|extra|hat|ear/i, 3, list[2] || '#ff5f9e') };
}
function face(colors) {
  const c = palette(colors);
  return `<svg class="ic face" viewBox="0 0 64 60" aria-hidden="true">
    <path d="M41 55C62 57 68 38 57 27 52 21 55 15 60 17 62 5 46 1 40 11 35 20 47 27 45 37Z" fill="${c.tail}"/>
    <path d="M9 23C4 14 6 7 9 2 14 6 20 10 21 17ZM45 23C50 14 48 7 45 2 40 6 34 10 33 17Z" fill="${c.fur}"/>
    <path d="M27 12C41 12 47 21 48 31 53 40 44 54 27 54 10 54 1 40 6 31 7 21 13 12 27 12Z" fill="${c.fur}"/>
    <path class="no" d="M27 35C33 29 45 34 44 42 42 49 35 52 27 52 19 52 12 49 10 42 9 34 21 29 27 35Z" fill="${c.belly}"/>
    <circle cx="16.5" cy="29" r="4" class="dot"/><circle cx="37.5" cy="29" r="4" class="dot"/>
    <circle cx="18" cy="27.5" r="1.5" class="glint"/><circle cx="39" cy="27.5" r="1.5" class="glint"/>
    <path d="M24 43H30V48.500H24Z" fill="#fff" stroke-width="2"/><path class="thin" d="M19 41Q23 45 27 41.5 31 45 35 41"/><path d="M24 35.500H30L27 39Z" class="dot"/></svg>`;
}

const row = (icon, name, text) => `<li>${I[icon]}<div><b>${name}</b><span>${text}</span></div></li>`;
const badge = (id, label) => `<div class="badge" data-b="${id}" role="img" aria-label="${label}"><svg class="ring" viewBox="0 0 56 56" aria-hidden="true"><circle cx="28" cy="28" r="23"/>${id === 'kalkan' ? '' : '<circle class="left" cx="28" cy="28" r="23" pathLength="100"/>'}</svg>${I[id]}</div>`;
const tile = (act, icon, label) => `<button class="tile" data-act="${act}">${icon}<span>${label}</span></button>`;
const toggles = `<button class="tile" data-tog="music">${I.music}<span>Müzik</span></button><button class="tile" data-tog="sfx">${I.sfx}<span>Ses</span></button>`;
const sign = (t, x = '') => `<h2 class="sign" ${x}><span>${t}</span></h2>`;
// Year ring on the tree slice: one arc per season
const R = 82, ARC = 72;
const arcPath = (() => { const p = (d) => { const a = (d - 90) * Math.PI / 180; return `${(100 + R * Math.cos(a)).toFixed(2)} ${(100 + R * Math.sin(a)).toFixed(2)}`; }; return (i) => `M${p(i * ARC + 5)}A${R} ${R} 0 0 1 ${p((i + 1) * ARC - 5)}`; })();

const HTML = `
<section class="screen menu" data-s="menu" aria-label="Ana menü">
  <h1 class="title"><svg class="logo" role="img" aria-label="Mevsim Ağacı"><use href="#logo"/></svg></h1>
  <div class="dock">
    <div class="stats">
      <div class="pill" data-r="bestPill">${I.peak}<span><small>En iyi</small> <b data-r="best">0 m</b></span></div>
      <div class="pill">${I.seed}<span><small>Tohum</small> <b data-r="total">0</b></span></div>
    </div>
    <button class="btn primary huge" data-act="play">OYNA</button>
    <div class="tiles"><button class="tile" data-act="skins"><i data-r="tileFace"></i><span>Kostümler</span></button>${tile('help', I.help, 'Nasıl oynanır?')}${toggles}</div>
  </div>
</section>

<section class="screen hud" data-s="hud" aria-label="Oyun göstergeleri">
  <div class="hud-top">
    <div class="pill seeds" aria-label="Toplanan tohum">${I.seed}<b data-r="seeds">0</b></div>
    <div class="height"><span data-r="h">0</span><small>m</small></div>
    <button class="round" data-act="pause" aria-label="Duraklat">${I.pause}</button>
  </div>
  <div class="year" aria-hidden="true"><i class="now" data-r="now"></i><div class="track"><div class="fill" data-r="fill"></div></div><i class="next" data-r="next"></i></div>
  <div class="badges">${badge('ucus', 'Uçuş açık')}${badge('miknatis', 'Mıknatıs açık')}${badge('kalkan', 'Kalkan açık')}</div>
  <div class="combo" data-r="combo" aria-hidden="true"><b data-r="comboN">2</b><span>kombo</span></div>
  <div class="hint" data-r="hint"><div class="swipe"><svg viewBox="0 0 200 40" aria-hidden="true"><path d="M20 20H180M20 20L34 8M20 20L34 32M180 20L166 8M180 20L166 32"/></svg><div class="thumb">${I.hand}</div></div><p>Parmağını sağa sola kaydır</p></div>
</section>

<div class="banner" data-r="banner" role="status"><div class="banner-in"><i data-r="bIcon"></i><div><b data-r="bName"></b><span data-r="bTip"></span></div></div></div>
<div class="count" data-r="count" aria-hidden="true"></div>

<section class="screen modal" data-s="pause" role="dialog" aria-modal="true" aria-label="Duraklatıldı">
  <div class="sheet">${sign('Mola')}
    <button class="btn primary big" data-act="resume">${I.play}DEVAM</button>
    <div class="pair"><button class="btn" data-act="restart">${I.again}Baştan</button><button class="btn" data-act="home">${I.home}Ana menü</button></div>
    <div class="tiles two">${toggles}</div>
  </div>
</section>

<section class="screen modal" data-s="over" role="dialog" aria-modal="true" aria-label="Oyun bitti">
  <div class="sheet over">${sign('Düştün!', 'data-r="oTitle"')}
    <div class="slice">
      <svg viewBox="0 0 200 200" aria-hidden="true">
        <path d="M100 4C128 2 152 12 170 32 190 52 199 76 196 102 194 130 184 154 164 174 144 193 122 199 96 196 70 196 46 186 28 166 9 146 2 124 4 98 4 70 14 48 34 28 52 10 74 4 100 4Z" fill="#8a4f28" stroke="#3d2217" stroke-width="5"/>
        <circle cx="100" cy="100" r="82" fill="none" stroke="#5f3419" stroke-width="15"/>
        ${SEASONS.map((s, i) => `<path class="arc" data-arc="${i}" d="${arcPath(i)}" pathLength="100" style="stroke:${ACCENT[s.id][0]}"/>`).join('')}
        <circle cx="100" cy="100" r="70" fill="#f6d7a0" stroke="#3d2217" stroke-width="4"/>
        <g fill="none" stroke="#e3b973" stroke-width="3"><path d="M100 40C136 38 161 66 160 101 160 136 134 160 99 160 64 160 39 134 40 99 40 66 66 41 100 40Z"/><path d="M99 53C128 52 147 73 147 100 147 128 126 147 100 147 73 147 53 127 53 100 53 74 72 54 99 53Z"/></g>
        <g data-r="mark"><path d="M100 1V20" stroke="#3d2217" stroke-width="9" stroke-linecap="round"/><path d="M100 2V19" stroke="#fff" stroke-width="4" stroke-linecap="round"/></g>
      </svg>
      <div class="slice-n"><b data-r="oH">0</b><span>metre</span></div>
      <div class="ribbon" data-r="ribbon">Yeni rekor!</div>
      <div class="burst" data-r="burst" aria-hidden="true">${Array.from({ length: 12 }, (_, i) => `<svg viewBox="0 0 48 48" style="--a:${i * 30 + (i % 3) * 7}deg;--d:${120 + (i % 4) * 16}px;color:${ACCENT[SEASONS[i % 5].id][0]}"><path d="${LEAF}" fill="currentColor"/></svg>`).join('')}</div>
    </div>
    <p class="near" data-r="near"></p>
    <div class="gains"><div>${I.seed}<b data-r="oSeeds">+0</b><small data-r="oTotal"></small></div><div data-r="oBestBox">${I.peak}<b data-r="oBest">0 m</b><small>en iyi</small></div></div>
    <div class="goal" data-r="goal"><i data-r="gFace"></i><div><span data-r="gText"></span><div class="track"><div class="fill" data-r="gFill"></div></div></div></div>
    <button class="btn primary big" data-act="restart">${I.again}TEKRAR</button>
    <button class="btn" data-act="home">${I.home}Ana menü</button>
  </div>
</section>

<section class="screen skins" data-s="skins" role="dialog" aria-label="Kostümler">
  <div class="sheet bottom">${sign('Kostümler')}
    <div class="pill purse">${I.seed}<b data-r="purse">0</b></div><button class="round x" data-act="close" aria-label="Kapat">${I.close}</button>
    <div class="grid" data-r="grid"></div>
  </div>
</section>

<section class="screen modal" data-s="help" role="dialog" aria-modal="true" aria-label="Nasıl oynanır?">
  <div class="sheet help">${sign('Nasıl oynanır?')}<button class="round x" data-act="close" aria-label="Kapat">${I.close}</button>
    <div class="scroll" tabindex="0" role="region" aria-label="Kurallar">
      <div class="lead"><div class="swipe"><svg viewBox="0 0 200 40" aria-hidden="true"><path d="M20 20H180M20 20L34 8M20 20L34 32M180 20L166 8M180 20L166 32"/></svg><div class="thumb">${I.hand}</div></div>
      <p>Fındık kendi kendine zıplar. Sen parmağını sağa sola sürükle, ağacın çevresinde dön ve yüksel. Klavyede ok tuşları da olur.</p></div>
      <h3>Bastığın yerler</h3><ul>${row('dal', 'Dal', 'Sağlamdır, güven.')}${row('mantar', 'Mantar', 'Çok yükseğe fırlatır.')}${row('yaprak', 'Yaprak', 'Bir kez taşır, sonra kopar.')}${row('buz', 'Buz', 'Kaydırır, erken yön ver.')}${row('recine', 'Reçine', 'Yapışır, az zıplatır.')}${row('yildiz', 'Yıldız', 'Yanıp söner, anını kolla.')}${row('hareketli', 'Hareketli', 'Sağa sola gider.')}</ul>
      <h3>Topladıkların</h3><ul>${row('seed', 'Altın tohum', 'Biriktir, yeni kostüm al.')}${row('ucus', 'Karahindiba', 'Seni bir süre uçurur.')}${row('kalkan', 'Kalkan palamutu', 'Bir çarpmadan korur.')}${row('miknatis', 'Mıknatıs', 'Tohumları sana çeker.')}</ul>
      <h3>Dikkat</h3><ul>${row('ari', 'Arı', 'Yandan çarpma, üstüne zıpla.')}${row('baykus', 'Baykuş', 'Bunun da üstüne zıpla.')}${row('diken', 'Dikenli tırtıl', 'Üstüne basma, uzak dur!')}</ul>
      <p class="foot">Her ${SEASON_H} metrede mevsim ve kurallar değişir.</p>
    </div>
  </div>
</section>
<div class="toast" data-r="toast" role="status"></div>`;

export function createUI(bus) {
  const root = document.createElement('div');
  root.id = 'ui';
  root.innerHTML = HTML;
  document.body.appendChild(root);
  document.getElementById('boot')?.classList.add('done');

  const r = {}, screens = {}, badges = {}, handlers = {};
  for (const e of root.querySelectorAll('[data-r]')) r[e.dataset.r] = e;
  for (const e of root.querySelectorAll('[data-s]')) { screens[e.dataset.s] = e; e.inert = true; }
  for (const e of root.querySelectorAll('[data-b]')) badges[e.dataset.b] = { el: e, left: e.querySelector('.left'), on: false, q: -1 };
  const arcs = [...root.querySelectorAll('[data-arc]')];
  const calm = matchMedia('(prefers-reduced-motion: reduce)');
  const skins = Array.isArray(Squirrel.SKINS) ? Squirrel.SKINS : [];
  const fmt = (n) => Math.round(n || 0).toLocaleString('tr-TR');

  let save = { best: 0, seeds: 0, skins: [], skin: '', music: true, sfx: true, played: 0 };
  let screen = '', sub = '', season = SEASONS[0], raf = 0, counting = 0;
  let bannerT = 0, toastT = 0, comboT = 0, hintOn = false, steered = false, hintFrom = 0;
  const last = { h: -1, seeds: -1, combo: 0, season: '', fill: -1, theta: 0 };

  const emit = (name, v) => { for (const f of handlers[name] || []) f(v); };
  const click = () => bus.emit('ui', { name: 'click' });
  const pop = (el, frames, ms) => { if (!calm.matches && el.animate) el.animate(frames, { duration: ms, easing: 'cubic-bezier(.3,1.5,.5,1)' }); };

  function setSeason(s) {
    season = s;
    const c = ACCENT[s.id] || ACCENT.bahar;
    root.style.setProperty('--c', c[0]);
    root.style.setProperty('--cd', c[1]);
    root.dataset.season = s.id;
    r.now.innerHTML = I[s.id];
    r.next.innerHTML = I[SEASONS[(SEASONS.indexOf(s) + 1) % SEASONS.length].id];
  }
  const vis = (name, on) => { const e = screens[name]; e.classList.toggle('on', on); e.inert = !on; };
  // One main screen (menu/hud/pause/over) plus at most one sheet above the menu.
  function show(name, sheet = '') {
    if (name !== screen) { cancelAnimationFrame(raf); stopCount(); }
    screen = name; sub = sheet;
    for (const k in screens) vis(k, k === name || k === sheet || (k === 'hud' && name === 'pause'));
    if (name === 'pause') screens.hud.inert = true;
    root.dataset.screen = name; root.dataset.sheet = sheet;
    hide(r.toast);
    if (name !== 'hud') { hide(r.banner); clearTimeout(comboT); hide(r.combo); }
    if (sheet) screens.menu.inert = true;
  }
  const hide = (el) => el.classList.remove('on');
  const focus = (el) => el && el.focus({ preventScroll: true });

  // ---- buttons ----
  function stopCount() { clearTimeout(counting); counting = 0; hide(r.count); }
  function resume() {          // a short 3-2-1 so the thumb is back in place
    show('hud'); screens.hud.inert = true;
    let n = 3;
    const tick = () => {
      if (document.hidden) { stopCount(); api.showPause(); return; }
      if (n === 0) { stopCount(); emit('resume'); return; }
      r.count.textContent = n--; r.count.classList.add('on');
      pop(r.count, [{ transform: 'scale(1.7)', opacity: 0 }, { transform: 'scale(1)', opacity: 1 }], 260);
      counting = setTimeout(tick, 380);
    };
    tick();
  }
  function closeSheet() { const from = sub; show('menu'); focus(root.querySelector(`[data-act="${from}"]`)); }
  const acts = {
    play: () => emit('play'), pause: () => emit('pause'), resume, restart: () => emit('restart'), home: () => emit('home'),
    skins: () => { renderSkins(); show('menu', 'skins'); r.grid.scrollTop = 0; focus(r.grid.querySelector('[aria-pressed="true"]')); },
    help: () => { show('menu', 'help'); screens.help.querySelector('.scroll').scrollTop = 0; focus(screens.help.querySelector('.x')); },
    close: closeSheet,
  };
  root.addEventListener('click', (e) => {
    const b = e.target.closest('button');
    if (!b) { if (sub === 'help' && e.target === screens.help) closeSheet(); return; }
    click();
    if (b.dataset.act) { if (b.dataset.act !== 'skins' && b.dataset.act !== 'help') b.blur(); acts[b.dataset.act](); }
    else if (b.dataset.tog) { const k = b.dataset.tog; save[k] = !save[k]; syncToggles(); emit(k, save[k]); }
    else if (b.dataset.skin) pickSkin(b.dataset.skin, b);
  });
  // Registered before main.js adds its own Escape = pause, so a handled key must stop there.
  addEventListener('keydown', (e) => {
    if (e.key !== 'Escape' && e.key !== 'p') return;
    if (sub && e.key === 'Escape') closeSheet();
    else if (screen === 'pause') { click(); resume(); } else return;
    e.stopImmediatePropagation();
  });
  function syncToggles() {
    for (const b of root.querySelectorAll('[data-tog]')) {
      const on = !!save[b.dataset.tog], label = b.dataset.tog === 'music' ? 'Müzik' : 'Ses';
      b.setAttribute('aria-pressed', on); b.setAttribute('aria-label', `${label} ${on ? 'açık' : 'kapalı'}`);
    }
  }

  // ---- costumes ----
  const owns = (id) => (save.skins || []).includes(id);
  function pickSkin(id, el) {
    const s = skins.find((k) => String(k.id) === id);
    if (!s) return;
    if (owns(s.id)) { if (s.id !== save.skin) emit('skin', s.id); }
    else if (save.seeds >= s.cost) { emit('buy', s.id); if (owns(s.id)) api.showToast(`${s.name} artık senin!`); }
    else { api.showToast(`${fmt(s.cost - save.seeds)} tohum daha topla`); pop(el, [{ transform: 'translateX(-6px)' }, { transform: 'translateX(6px)' }, { transform: 'none' }], 220); }
  }
  function renderSkins() {
    r.purse.textContent = fmt(save.seeds);
    const active = document.activeElement?.dataset?.skin, scroll = r.grid.scrollTop;
    r.grid.innerHTML = skins.map((s) => {
      const have = owns(s.id), sel = have && s.id === save.skin, can = !have && save.seeds >= s.cost;
      const state = sel ? 'sel' : have ? 'own' : can ? 'can' : 'far';
      const p = Math.min(1, save.seeds / (s.cost || 1));
      const foot = sel ? `<em>${I.check}Seçili</em>` : have ? '<em>Giy</em>' : can ? `<em>${I.seed}${fmt(s.cost)}</em>` : `<em><i style="transform:scaleX(${p.toFixed(3)})"></i><span>${I.seed}${fmt(save.seeds)}/${fmt(s.cost)}</span></em>`;
      const say = sel ? 'seçili' : have ? 'senin, giymek için dokun' : can ? `${s.cost} tohuma al` : `${s.cost} tohum gerekli, ${save.seeds} tohumun var`;
      return `<button class="card ${state}" data-skin="${s.id}" aria-pressed="${sel}" aria-label="${s.name}: ${say}">${face(s.colors)}<b>${s.name}</b>${foot}</button>`;
    }).join('');
    r.grid.scrollTop = scroll;
    if (active) focus([...r.grid.children].find((c) => c.dataset.skin === active));
  }

  // ---- hint ----
  function endHint() { hintOn = false; hide(r.hint); }
  bus.on('start', () => {
    last.h = last.seeds = last.fill = -1; last.combo = 0; last.season = '';
    for (const k in badges) { badges[k].on = false; badges[k].el.classList.remove('on'); }
    hide(r.toast);
    if (!save.played && !steered) { hintOn = true; hintFrom = performance.now(); r.hint.classList.add('on'); } else endHint();
  });
  bus.on('death', endHint);

  function setBadge(b, part) {   // part: 0..1 left
    const on = part > 0;
    if (on !== b.on) { b.on = on; b.el.classList.toggle('on', on); }
    if (!on || !b.left) return;
    const q = Math.ceil(part * 40);
    if (q !== b.q) { b.q = q; b.left.style.strokeDashoffset = 100 - q * 2.5; b.el.classList.toggle('low', q <= 10); }
  }

  const api = {
    on(name, fn) { (handlers[name] ||= []).push(fn); },

    showMenu(s) {
      window.__uiReady = true;
      save = { ...save, ...s, skins: [...(s?.skins || save.skins)] };
      if (screen !== 'menu') setSeason(SEASONS[0]);
      r.best.textContent = `${fmt(save.best)} m`;
      r.bestPill.classList.toggle('gone', !save.best);
      r.total.textContent = fmt(save.seeds);
      const cur = skins.find((k) => k.id === save.skin) || skins[0];
      r.tileFace.innerHTML = face(cur?.colors);
      syncToggles();
      if (sub === 'skins') renderSkins();
      show('menu', screen === 'menu' ? sub : '');
    },

    showHud() { show('hud'); if (document.activeElement !== document.body) document.activeElement?.blur?.(); },

    update({ height, seeds, combo, player, season: s }) {
      if (s && s.id !== last.season) { last.season = s.id; setSeason(s); }
      if (height !== last.h) {
        last.h = height; r.h.textContent = height;
        const f = Math.max(0, height % SEASON_H) / SEASON_H;
        if (f !== last.fill) { last.fill = f; r.fill.style.transform = `scaleX(${f.toFixed(3)})`; }
      }
      if (seeds !== last.seeds) {
        if (seeds > last.seeds && last.seeds >= 0) pop(r.seeds, [{ transform: 'scale(1.35)' }, { transform: 'scale(1)' }], 200);
        const got = seeds > last.seeds && seeds > 0;
        last.seeds = seeds; r.seeds.textContent = seeds;
        if (got && combo >= 3) {
          last.combo = combo; r.comboN.textContent = `${combo}×`; r.combo.classList.add('on');
          pop(r.combo, [{ transform: 'rotate(-7deg) scale(.6)' }, { transform: 'rotate(-7deg) scale(1)' }], 240);
          clearTimeout(comboT); comboT = setTimeout(() => hide(r.combo), 1100);
        }
      }
      if (!player) return;
      setBadge(badges.ucus, (player.flyT || 0) / DUR.ucus);
      setBadge(badges.miknatis, (player.magnetT || 0) / DUR.miknatis);
      setBadge(badges.kalkan, player.shield ? 1 : 0);
      if (hintOn) {
        if (Math.abs(player.theta || 0) > 0.35) { steered = true; endHint(); } else if (performance.now() - hintFrom > 9000) endHint();
      }
    },

    showSeason(s) {
      setSeason(s); last.season = s.id;
      r.bIcon.innerHTML = I[s.id]; r.bName.textContent = s.name; r.bTip.textContent = TIPS[s.id] || '';
      hide(r.toast);
      r.banner.classList.add('on');
      clearTimeout(bannerT); bannerT = setTimeout(() => hide(r.banner), 2600);
    },

    showPause() { show('pause'); syncToggles(); focus(screens.pause.querySelector('.primary')); },

    showGameOver({ height = 0, best = 0, seeds = 0, isRecord = false, totalSeeds = 0, reason } = {}) {
      show('over'); endHint();
      save.best = best; save.seeds = totalSeeds; save.played = (save.played || 0) + 1;
      isRecord = isRecord && height > 0;
      r.oTitle.firstElementChild.textContent = reason === 'enemy' ? 'Çarptın!' : 'Düştün!';
      r.oSeeds.textContent = `+${fmt(seeds)}`; r.oTotal.textContent = `toplam ${fmt(totalSeeds)}`;
      r.oBest.textContent = `${fmt(best)} m`;
      // The closest thing the player just missed
      const n = Math.floor(height / SEASON_H), toNext = (n + 1) * SEASON_H - height, toBest = best - height;
      const nextLine = `${TO_SEASON[SEASONS[(n + 1) % SEASONS.length].id]} ${toNext} m kaldı`;
      r.near.textContent = !isRecord && toBest === 0 && height > 0 ? 'Rekorunla aynı yerdesin!' : !isRecord && toBest <= 30 && (toBest <= toNext || toNext > 20) ? `Rekora ${toBest} m kaldı` : nextLine;
      const goal = skins.filter((s) => !owns(s.id)).sort((a, b) => a.cost - b.cost)[0];
      r.goal.classList.toggle('gone', !goal);
      if (goal) {
        const p = Math.min(1, totalSeeds / (goal.cost || 1));
        r.gFace.innerHTML = face(goal.colors);
        r.gText.textContent = p >= 1 ? `${goal.name} seni bekliyor!` : `${goal.name}: ${fmt(totalSeeds)}/${fmt(goal.cost)} tohum`;
        r.gFill.style.transform = `scaleX(${p.toFixed(3)})`;
      }
      // Best height as a white notch on the year ring
      const angle = (h) => ((h % (SEASON_H * SEASONS.length)) / SEASON_H) * ARC;
      const year = SEASON_H * SEASONS.length, lap = Math.floor(height / year);
      r.mark.style.display = !isRecord && best > height && Math.floor(best / year) === lap ? '' : 'none';
      r.mark.setAttribute('transform', `rotate(${angle(best).toFixed(1)} 100 100)`);
      r.oH.style.fontSize = height > 999 ? '.74em' : '';
      hide(r.ribbon); hide(r.burst);
      const draw = (h) => {
        r.oH.textContent = Math.round(h);
        const into = lap > 0 && h >= year ? SEASONS.length : (h % year) / SEASON_H;
        arcs.forEach((a, i) => { const f = Math.min(1, Math.max(0, into - i)); a.style.strokeDashoffset = 100 - f * 100; a.style.opacity = f > 0.01 ? 1 : 0; });
      };
      const done = () => { draw(height); if (isRecord) { r.ribbon.classList.add('on'); r.burst.classList.add('on'); } };
      if (calm.matches || !height) done();
      else {
        const ms = Math.min(1100, 450 + height * 5); let t0 = 0;
        const tick = (t) => { t0 ||= t; const k = Math.min(1, (t - t0) / ms); if (k >= 1) return done(); draw(height * (1 - (1 - k) ** 3)); raf = requestAnimationFrame(tick); };
        draw(0); raf = requestAnimationFrame(tick);
      }
      focus(screens.over.querySelector('.primary'));
    },

    showToast(text) {
      r.toast.textContent = text; r.toast.classList.add('on');
      pop(r.toast, [{ transform: 'translateX(-50%) scale(.7)' }, { transform: 'translateX(-50%) scale(1)' }], 260);
      clearTimeout(toastT); toastT = setTimeout(() => hide(r.toast), 1900);
    },
  };
  setSeason(SEASONS[0]);
  return api;
}
