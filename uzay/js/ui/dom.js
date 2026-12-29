// Arayüzün ortak küçük araçları: DOM kurucu, ikon takımı, yalnız değişince yazan yardımcılar, sayı biçimleri.
const NS = 'http://www.w3.org/2000/svg';
export function h(tag, props, ...kids) {
  const e = document.createElement(tag);
  for (const k in props) {
    const v = props[k];
    if (v == null || v === false) continue;
    if (k === 'text') e.textContent = v;
    else if (k.startsWith('on')) e.addEventListener(k.slice(2), v);
    else if (k === 'class') e.className = v;
    else e.setAttribute(k, v === true ? '' : v);
  }
  for (const c of kids.flat()) if (c != null && c !== false) e.append(c);
  return e;
}
export function s(tag, props, ...kids) { const e = document.createElementNS(NS, tag); for (const k in props) e.setAttribute(k, props[k]); e.append(...kids); return e; }

// 24'lük ızgara, 1.5 çizgi, yuvarlak uç
const I = {
  boost: 'M6 17l6-5 6 5M6 11l6-5 6 5', brake: 'M6 7l6 5 6-5M6 17h12', jet: 'M8 3.500a2.500 2.500 0 012.500 2.500v7.500h-5V6A2.500 2.500 0 018 3.500zM16 3.500a2.500 2.500 0 012.500 2.500v7.500h-5V6A2.500 2.500 0 0116 3.500zM10.500 8h3M8 16.500V21M16 16.500V21',
  rover: 'M3 14v-3h11l3 3h4v1M8 11V7h4M5.5 18.5a2 2 0 100-4 2 2 0 000 4zM12 18.5a2 2 0 100-4 2 2 0 000 4zM18.5 18.5a2 2 0 100-4 2 2 0 000 4z',
  walk: 'M12.5 5.5a1.5 1.5 0 100-3 1.5 1.5 0 000 3zM12 8l-1 6 3 3 1 4M11 14l-1.5 3.5L7 21M12 8l-4 2v3M12 8l3 3 3 1',
  camera: 'M4 8h3l1.5-2.5h7L17 8h3v11H4zM12 16.5a3.2 3.2 0 100-6.4 3.2 3.2 0 000 6.4z',
  lamp: 'M11 6.5v11H9.500a5.500 5.500 0 010-11zM14.500 8.500l5.500-1.500M14.500 12H21M14.500 15.500l5.500 1.500',
  launch: 'M12 3c3 2.5 4 5.5 4 9l-1.5 3h-5L8 12c0-3.500 1-6.500 4-9zM8 11l-3 3v3l3.500-2M16 11l3 3v3l-3.500-2M12 18v3', land: 'M12 3v11M7.500 9.500L12 14l4.500-4.500M4 19c5-2 11-2 16 0',
  scan: 'M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4M8 12h8', auto: 'M4 18c0-7 5-3 8-7s2-5 8-6M16.500 3.500L20 5l-1.500 3.500M4 18a1 1 0 100 .1',
  menu: 'M5 8h14M5 16h14', map: 'M12 13.500a1.500 1.500 0 100-3 1.500 1.500 0 000 3zM12 18a6 6 0 100-12 6 6 0 000 12M18.500 5.500a1.200 1.200 0 100-.1M21 12a9 9 0 11-4-7.500',
  book: 'M5 5.500c3-1 5-.5 7 1 2-1.500 4-2 7-1V18c-3-1-5-.5-7 1-2-1.500-4-2-7-1zM12 6.500V19', bolt: 'M13 3L6 13.500h5L10 21l8-11h-5.500z',
  close: 'M6 6l12 12M18 6L6 18', back: 'M14.500 5.500L8 12l6.500 6.500', next: 'M9.500 5.500L16 12l-6.500 6.500', play: 'M8 5.500v13l10.500-6.500z', gear: 'M4 8h8M16 8h4M4 16h3M11 16h9M14 10a2 2 0 100-4 2 2 0 000 4zM9 18a2 2 0 100-4 2 2 0 000 4z',
  help: 'M9 9.500c0-4 6-4 6-.5 0 2.500-3 2.500-3 5M12 18v.1', home: 'M5 11l7-6 7 6v8h-5v-5h-4v5H5z', check: 'M5 12.500l4.500 4.500L19 7.500', full: 'M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5', arrow: 'M5 5l15 7-15 7 4-7z',
};
export function icon(name, size = 24) {
  const e = s('svg', { viewBox: '0 0 24 24', width: size, height: size, fill: 'none', stroke: 'currentColor', 'stroke-width': 1.5, 'stroke-linecap': 'round', 'stroke-linejoin': 'round', 'aria-hidden': 'true' });
  e.append(s('path', { d: I[name] || '' })); return e;
}
// Değer değişmediyse DOM'a dokunma
export function txt(e, v) { v = v == null ? '' : String(v); if (e.__t !== v) { e.__t = v; e.textContent = v; } }
export function cls(e, c, on) { on = !!on; const m = e.__c || (e.__c = {}); if (m[c] !== on) { m[c] = on; e.classList.toggle(c, on); } }
export function sty(e, p, v) { const m = e.__s || (e.__s = {}); if (m[p] !== v) { m[p] = v; e.style.setProperty(p, v); } }
export function pos(e, x, y, extra = '') { const v = `translate3d(${Math.round(x * 2) / 2}px,${Math.round(y * 2) / 2}px,0)${extra}`; if (e.__p !== v) { e.__p = v; e.style.transform = v; } }
export const buzz = (ms = 8) => { try { navigator.vibrate?.(ms); } catch { /* izin yok */ } };

// Dokunulabilir düğme: tık sesi + titreşim
export function btn(ctx, label, fn, { ic, c = 'btn', size, aria } = {}) {
  return h('button', { type: 'button', class: c, 'aria-label': aria, onclick: (e) => { e.stopPropagation(); ctx.bus.emit('ui:click'); buzz(6); fn(e); e.currentTarget?.blur?.(); } }, ic && icon(ic, size), label && h('span', { text: label }));
}

export const nf = (v, d = 0) => Number(v).toLocaleString('tr-TR', { minimumFractionDigits: d, maximumFractionDigits: d }).replace('-', '−');
// 1 oyun birimi = 20 bin km: bütün uzay modu uzaklıkları ve hızları bu tek ölçekle gösterilir
export const UNIT_MKM = .02;
export function dist(units) {
  const m = Math.max(0, units) * UNIT_MKM;
  if (m < .1) return nf(Math.round(m * 1000)) + ' bin km';
  if (m < 1) return nf(Math.round(m * 100) * 10) + ' bin km';
  return nf(m, m < 100 ? 1 : 0) + ' milyon km';
}
export function lightTime(units) { const sec = units * UNIT_MKM * 1e6 / 299792.458; return sec < 90 ? `${nf(sec)} ışık sn` : `${nf(sec / 60, sec < 6000 ? 1 : 0)} ışık dk`; }
export const metres = (m) => m < 1000 ? nf(m < 100 ? Math.round(m) : Math.round(m / 10) * 10) + ' m' : nf(m / 1000, 1) + ' km';

export function loadFont() {
  if (document.getElementById('ufuk-font')) return;
  const l = (rel, href, x) => { const e = h('link', { rel, href, ...x }); document.head.append(e); return e; };
  l('preconnect', 'https://fonts.gstatic.com', { crossorigin: 'anonymous' });
  l('stylesheet', 'https://fonts.googleapis.com/css2?family=Mona+Sans:wdth,wght@75..125,200..900&display=swap', { id: 'ufuk-font' });
}
