// Small helpers shared by everything: maths, seeded random, brushes and tinted textures.
const TAU = Math.PI * 2, VH = 720;
let VW = 1280;                                   // view width follows the window's shape
const clamp = (v, a = 0, b = 1) => v < a ? a : v > b ? b : v;
const lerp = (a, b, t) => a + (b - a) * t;
const smooth = t => { t = clamp(t); return t * t * (3 - 2 * t); };
const ramp = (a, b, v) => smooth((v - a) / (b - a));
const hyp = Math.hypot, sin = Math.sin, cos = Math.cos;
const approach = (v, t, d) => v < t ? Math.min(v + d, t) : Math.max(v - d, t);
function rng(s) { s |= 0; return () => { s = s + 0x6D2B79F5 | 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }
const hash = n => { const v = sin(n * 127.1) * 43758.5453; return v - Math.floor(v); };
const noise = x => { const i = Math.floor(x); return lerp(hash(i), hash(i + 1), smooth(x - i)); };
const hex = c => [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16));
const rgba = (c, a) => { const [r, g, b] = hex(c); return `rgba(${r},${g},${b},${a})`; };
const mix = (a, b, t) => { a = hex(a); b = hex(b); return '#' + a.map((v, i) => Math.round(lerp(v, b[i], t)).toString(16).padStart(2, '0')).join(''); };
const canvas = (w, h) => { const c = document.createElement('canvas'); c.width = Math.max(1, w | 0); c.height = Math.max(1, h | 0); return c; };

const IMG = {};
const loadImages = tick => { const ks = Object.keys(TEX); let n = 0; return Promise.all(ks.map(k => new Promise((ok, no) => { const i = new Image(); i.onload = () => { IMG[k] = i; tick(++n / ks.length); ok(); }; i.onerror = no; i.src = TEX[k]; }))); };

const tintCache = new Map();
// a brush mark in one colour
function mark(name, col) {
  const k = name + col; let c = tintCache.get(k);
  if (!c) { const i = IMG[name]; c = canvas(i.width, i.height); const g = c.getContext('2d'); g.drawImage(i, 0, 0); g.globalCompositeOperation = 'source-in'; g.fillStyle = col; g.fillRect(0, 0, c.width, c.height); tintCache.set(k, c); }
  return c;
}
function stamp(g, name, col, x, y, w, h, rot = 0, a = 1) {
  g.save(); g.translate(x, y); if (rot) g.rotate(rot); g.globalAlpha *= a; g.drawImage(mark(name, col), -w / 2, -h / 2, w, h); g.restore();
}
// a grey texture mapped onto two colours
function cloth(name, dark, light) {
  const k = name + dark + light; let c = tintCache.get(k);
  if (!c) {
    c = canvas(512, 512); const g = c.getContext('2d'); g.drawImage(IMG[name], 0, 0, 512, 512);
    g.globalCompositeOperation = 'multiply'; g.fillStyle = light; g.fillRect(0, 0, 512, 512);
    g.globalCompositeOperation = 'lighten'; g.fillStyle = dark; g.fillRect(0, 0, 512, 512); tintCache.set(k, c);
  }
  return c;
}
const LONG = ['b039', 'b041', 'b011', 'b029'], TALL = ['b006', 'b008', 'b012', 'b021', 'b023', 'b025'], BLOB = ['b024', 'b037', 'b047', 'b072', 'b074', 'b076'], TORN = ['b051', 'b057', 'b065'], SOFT = ['b034', 'b077', 'b047'];
const pick = (r, a) => a[r() * a.length | 0];

function poly(g, pts, close = true) { g.beginPath(); pts.forEach((p, i) => i ? g.lineTo(p[0], p[1]) : g.moveTo(p[0], p[1])); if (close) g.closePath(); }
// a soft curve through points
function curve(g, p, move = true) { if (move) g.moveTo(p[0][0], p[0][1]); for (let i = 1; i < p.length - 1; i++) g.quadraticCurveTo(p[i][0], p[i][1], (p[i][0] + p[i + 1][0]) / 2, (p[i][1] + p[i + 1][1]) / 2); const l = p[p.length - 1]; g.lineTo(l[0], l[1]); }
// a ribbon of changing width along points: w(t) is half the width
function ribbon(g, p, w) {
  const L = [], R = [], n = p.length - 1;
  p.forEach((q, i) => { const a = p[Math.max(0, i - 1)], b = p[Math.min(n, i + 1)], d = hyp(b[0] - a[0], b[1] - a[1]) || 1, k = w(i / n); L.push([q[0] - (b[1] - a[1]) / d * k, q[1] + (b[0] - a[0]) / d * k]); R.unshift([q[0] + (b[1] - a[1]) / d * k, q[1] - (b[0] - a[0]) / d * k]); });
  g.beginPath(); curve(g, L); g.lineTo(R[0][0], R[0][1]); curve(g, R, false); g.closePath();
}
function glow(g, x, y, r, col, a = 1) { const d = g.createRadialGradient(x, y, 0, x, y, r); d.addColorStop(0, rgba(col, a)); d.addColorStop(.35, rgba(col, a * .35)); d.addColorStop(1, rgba(col, 0)); g.fillStyle = d; g.fillRect(x - r, y - r, r * 2, r * 2); }
