import * as THREE from 'three';
import { rng } from '../core/util.js';

// Yer işaretleri için küçük modelleme takımı: her parça tek "uber" malzemede birleşir.
// Köşe öznitelikleri: color (doğrusal), aM = (metallik, pürüz, kabartma gücü, ışıma)

// ---------- JS gürültüsü ----------
const h3 = (x, y, z) => { let n = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 1274126177); n = Math.imul(n ^ n >>> 13, 1103515245); return ((n ^ n >>> 16) >>> 0) / 4294967296; };
export function noise3(x, y, z) {
  const i = Math.floor(x), j = Math.floor(y), k = Math.floor(z); let u = x - i, v = y - j, w = z - k; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); w = w * w * (3 - 2 * w);
  const m = (a, b, t) => a + (b - a) * t;
  return m(m(m(h3(i, j, k), h3(i + 1, j, k), u), m(h3(i, j + 1, k), h3(i + 1, j + 1, k), u), v), m(m(h3(i, j, k + 1), h3(i + 1, j, k + 1), u), m(h3(i, j + 1, k + 1), h3(i + 1, j + 1, k + 1), u), v), w);
}
export function fbm3(x, y, z, o = 3) { let s = 0, a = .5; for (let i = 0; i < o; i++) { s += a * noise3(x, y, z); x = x * 2.03 + 7.1; y = y * 2.03 + 3.7; z = z * 2.03 + 5.3; a *= .5; } return s; }

// ---------- Dokular (bir kez üretilir, tuval olarak saklanır) ----------
const N = 256, cache = {};
const tileNoise = (seed) => (x, y, p) => { // p dönemli değer gürültüsü (x,y 0..1)
  x *= p; y *= p; const i = Math.floor(x), j = Math.floor(y); let u = x - i, v = y - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
  const a = (q, r) => h3((q % p + p) % p, (r % p + p) % p, seed + p * 31); return (a(i, j) * (1 - u) + a(i + 1, j) * u) * (1 - v) + (a(i, j + 1) * (1 - u) + a(i + 1, j + 1) * u) * v;
};
const worley = (seed) => (x, y, p) => { x *= p; y *= p; const i = Math.floor(x), j = Math.floor(y); let a = 9, b = 9, id = 0;
  for (let q = i - 1; q <= i + 1; q++) for (let r = j - 1; r <= j + 1; r++) { const m = (q % p + p) % p, n = (r % p + p) % p, dx = q + h3(m, n, seed) - x, dy = r + h3(m, n, seed + 9) - y, d = Math.hypot(dx, dy); if (d < a) { b = a; a = d; id = h3(m, n, seed + 4); } else if (d < b) b = d; }
  return [a, b, id]; };
function heights(kind) {
  const n = tileNoise(kind.length * 7), w = worley(kind.length * 13), H = new Float32Array(N * N);
  const f = (x, y, p, o) => { let s = 0, a = .5; for (let k = 0; k < o; k++, p *= 2, a *= .5) s += a * n(x, y, p); return s; };
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) {
    const x = i / N, y = j / N; let h;
    if (kind === 'foil') { // buruşuk folyo: keskin katlar
      const a = w(x + (n(x, y, 8) - .5) * .06, y, 7), b = w(x, y + (n(x, y, 9) - .5) * .04, 17); h = a[0] * .6 * (.5 + a[2]) + b[0] * .22 * (.4 + b[2]) + f(x, y, 24, 2) * .06;
    } else if (kind === 'rock') { const a = w(x + (n(x, y, 6) - .5) * .12, y + (n(y, x, 6) - .5) * .12, 5), e = Math.min(1, (a[1] - a[0]) * 7); h = f(x, y, 5, 6) * .95 + e * .1 + a[2] * .1 - Math.max(0, .62 - f(y, x, 20, 2) * 1.25) * .18; }
    else { const a = w(x + (n(x, y, 5) - .5) * .25, y + (n(y, x, 5) - .5) * .25, 4), e = Math.min(1, (a[1] - a[0]) * 14); h = f(x, y, 4, 4) * .45 + e * .16 + a[2] * .14; }
    H[j * N + i] = h;
  }
  return H;
}
function canvasOf(w, h = w) { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; }
function normalCanvas(kind, k) {
  const H = cache['h' + kind] ??= heights(kind), c = canvasOf(N), g = c.getContext('2d'), im = g.createImageData(N, N), d = im.data;
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) { const a = (q, r) => H[((r + N) % N) * N + (q + N) % N]; let x = (a(i - 1, j) - a(i + 1, j)) * k, y = (a(i, j + 1) - a(i, j - 1)) * k; const l = 1 / Math.hypot(x, y, 1), o = (j * N + i) * 4; d[o] = (x * l * .5 + .5) * 255; d[o + 1] = (-y * l * .5 + .5) * 255; d[o + 2] = (l * .5 + .5) * 255; d[o + 3] = 255; }
  g.putImageData(im, 0, 0); return c;
}
function detailCanvas(kind) {
  const c = canvasOf(N), g = c.getContext('2d'), im = g.createImageData(N, N), d = im.data, n = tileNoise(77), H = kind === 'hard' ? null : (cache['h' + kind] ??= heights(kind));
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) { const x = i / N, y = j / N, o = (j * N + i) * 4; let v;
    if (kind === 'hard') { v = .86 + (n(x, y, 5) - .5) * .16 + (n(x, y, 40) - .5) * .08; const s = n(x, y, 60) * n(y, x, 13); if (s > .62) v -= (s - .62) * 1.1; v -= Math.max(0, n(x * 1, y * .25, 48) - .74) * .5; }
    else if (kind === 'rock') v = .42 + H[j * N + i] * .72 + (n(x, y, 96) - .5) * .2; else v = .72 + H[j * N + i] * .42;
    d[o] = d[o + 1] = d[o + 2] = Math.max(0, Math.min(1, v)) * 255; d[o + 3] = 255; }
  g.putImageData(im, 0, 0); return c;
}
// Çıkartma atlası: 4x4 karo, 1024 px
export const TILE = { flag: 0, solar: 1, ussr: 2, usa: 3, cubes: 4, deck: 5, cccp: 6, venera: 7, web: 8, louver: 9, names: 10, target: 11, solarT: 12, plaque: 13, tread: 14, ingen: 15 };
function decalCanvas() {
  const c = canvasOf(1024), g = c.getContext('2d'), S = 256; let r = rng(5);
  const T = (i, bg, f) => { g.save(); g.translate((i % 4) * S, (i >> 2) * S); g.beginPath(); g.rect(0, 0, S, S); g.clip(); g.fillStyle = bg; g.fillRect(0, 0, S, S); f(); g.restore(); };
  const txt = (s, x, y, px, col, font = 'Arial,sans-serif', w = 'bold') => { g.fillStyle = col; g.font = `${w} ${px}px ${font}`; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText(s, x, y, S * .94); };
  T(0, '#e9e6de', () => { g.fillStyle = '#a3202c'; for (let i = 0; i < 13; i += 2) g.fillRect(0, i * S / 13, S, S / 13 + .5); g.fillStyle = '#23305e'; g.fillRect(0, 0, S * .4, S * 7 / 13); g.fillStyle = '#eee'; for (let y = 0; y < 9; y++) for (let x = 0; x < (y % 2 ? 5 : 6); x++) { g.beginPath(); g.arc((x + (y % 2 ? 1 : .5)) * S * .4 / 6, (y + .7) * S * 7 / 13 / 9.4, 3.1, 0, 7); g.fill(); } });
  const cells = (nx, ny, a, b, line) => () => { const w = S / nx, h = S / ny; for (let y = 0; y < ny; y++) for (let x = 0; x < nx; x++) { g.fillStyle = r() > .5 ? a : b; g.fillRect(x * w + 1.5, y * h + 1.5, w - 3, h - 3); g.strokeStyle = line; g.lineWidth = .8; g.beginPath(); for (let k = 1; k < 5; k++) { g.moveTo(x * w + 2, (y + k / 5) * h); g.lineTo((x + 1) * w - 2, (y + k / 5) * h); } g.stroke(); } };
  T(1, '#8a8f98', cells(8, 6, '#16213f', '#1b2a50', 'rgba(150,170,210,.35)'));
  T(12, '#7f7360', cells(10, 10, '#141a2c', '#1a2238', 'rgba(150,160,190,.3)'));
  T(2, '#a81c1c', () => { g.fillStyle = '#e8b93c'; g.save(); g.translate(62, 60); g.beginPath(); for (let i = 0; i < 10; i++) { const a = -Math.PI / 2 + i * Math.PI / 5, q = i % 2 ? 6 : 15; g.lineTo(Math.cos(a) * q, Math.sin(a) * q - 26); } g.fill(); g.lineWidth = 7; g.strokeStyle = '#e8b93c'; g.beginPath(); g.arc(0, 22, 24, -1.4, 2.4); g.stroke(); g.beginPath(); g.moveTo(-16, 8); g.lineTo(20, 46); g.stroke(); g.fillRect(-26, 0, 24, 11); g.restore(); });
  T(3, '#d8d6d0', () => { txt('UNITED', S / 2, 90, 58, '#15171c'); txt('STATES', S / 2, 160, 58, '#15171c'); });
  T(4, '#8d9096', () => { for (let y = 0; y < 10; y++) for (let x = 0; x < 10; x++) { const X = (x + .5) * S / 10, Y = (y + .5) * S / 10; g.fillStyle = '#33373f'; g.beginPath(); g.arc(X, Y, 11, 0, 7); g.fill(); const q = g.createRadialGradient(X - 3, Y - 3, 1, X, Y, 9.5); q.addColorStop(0, '#e8f2ff'); q.addColorStop(.45, '#7f93ad'); q.addColorStop(1, '#2a3444'); g.fillStyle = q; g.beginPath(); g.arc(X, Y, 9.2, 0, 7); g.fill(); g.strokeStyle = 'rgba(20,26,36,.7)'; g.lineWidth = 1; for (let k = 0; k < 3; k++) { g.beginPath(); g.moveTo(X, Y); g.lineTo(X + Math.cos(k * 2.094 - 1.57) * 9, Y + Math.sin(k * 2.094 - 1.57) * 9); g.stroke(); } } });
  T(5, '#d9d7d1', () => { g.strokeStyle = 'rgba(70,70,75,.55)'; g.lineWidth = 2; const R = [[8, 8, 110, 90], [126, 8, 122, 60], [126, 76, 56, 70], [190, 76, 58, 70], [8, 106, 110, 60], [8, 174, 74, 74], [90, 174, 92, 74], [190, 154, 58, 94], [126, 154, 56, 14]]; for (const [x, y, w, h] of R) { g.fillStyle = `rgba(${r() > .75 ? '90,92,98' : '255,255,255'},${.1 + r() * .22})`; g.fillRect(x, y, w, h); g.strokeRect(x, y, w, h); g.fillStyle = 'rgba(50,50,55,.8)'; for (const [a, b] of [[4, 4], [w - 4, 4], [4, h - 4], [w - 4, h - 4]]) { g.beginPath(); g.arc(x + a, y + b, 1.8, 0, 7); g.fill(); } } });
  T(6, '#b9bbb8', () => { txt('СССР', S / 2, 128, 92, '#8c1a1a'); });
  T(7, '#8f8a80', () => { txt('ВЕНЕРА-13', S / 2, 96, 44, '#4a1a12'); txt('СССР', S / 2, 164, 58, '#4a1a12'); });
  T(8, '#a58d5c', () => { for (let i = 0; i < 9; i++) { g.fillStyle = i % 2 ? '#8d764a' : '#b79d68'; g.fillRect(i * S / 9, 0, S / 9, S); } g.globalAlpha = .55; for (let i = 0; i < 9; i++) { g.fillStyle = i % 2 ? '#7c6740' : '#c4ab76'; g.fillRect(0, i * S / 9, S, S / 9); } g.fillStyle = '#3a3222'; g.globalAlpha = .5; for (let i = 0; i < 9; i++) for (let j = 0; j < 9; j++) g.fillRect(i * S / 9 - 2, j * S / 9 - 2, 4, 4); });
  T(9, '#5b5d60', () => { for (let i = 0; i < 14; i++) { const q = g.createLinearGradient(0, i * S / 14, 0, (i + 1) * S / 14); q.addColorStop(0, '#c4c6c8'); q.addColorStop(.7, '#8a8c90'); q.addColorStop(1, '#1b1c1e'); g.fillStyle = q; g.fillRect(8, i * S / 14, S - 16, S / 14); } });
  T(10, '#2a2c30', () => { g.fillStyle = '#c9ccd2'; for (let i = 0; i < 3; i++) g.fillRect(14 + i * 80, 20, 66, 66); g.fillStyle = 'rgba(40,44,52,.5)'; for (let i = 0; i < 3; i++) for (let k = 0; k < 14; k++) g.fillRect(17 + i * 80, 24 + k * 4.4, 40 + r() * 20, 1.3); txt('EXPLORE AS ONE', S / 2, 130, 25, '#cfd2d8', 'monospace'); g.strokeStyle = '#cfd2d8'; g.lineWidth = 2; g.beginPath(); g.arc(70, 195, 24, 0, 7); g.moveTo(94, 195); for (let i = 0; i < 12; i++) g.lineTo(94 + i * 9, 195 + Math.sin(i) * 10); g.stroke(); g.beginPath(); g.arc(218, 195, 12, 0, 7); g.stroke(); });
  T(11, '#6d6d6d', () => { ['#b03028', '#2f7a3a', '#2c4aa0', '#d0b030'].forEach((q, i) => { g.fillStyle = q; g.fillRect((i % 2) * 176 + 10, (i >> 1) * 176 + 10, 60, 60); }); ['#1b1b1b', '#6b6b6b', '#e8e8e8'].forEach((q, i) => { g.fillStyle = q; g.beginPath(); g.arc(128, 128, 78 - i * 24, 0, 7); g.fill(); }); g.fillStyle = '#c0a030'; g.fillRect(122, 122, 12, 12); });
  T(13, '#a9adb3', () => { g.strokeStyle = '#33363c'; g.lineWidth = 3; g.strokeRect(8, 8, 240, 240); g.fillStyle = '#4a4f57'; g.beginPath(); g.arc(76, 62, 34, 0, 7); g.arc(180, 62, 34, 0, 7); g.fill(); ['HERE MEN FROM THE PLANET EARTH', 'FIRST SET FOOT UPON THE MOON', 'JULY 1969, A.D.', 'WE CAME IN PEACE', 'FOR ALL MANKIND'].forEach((q, i) => txt(q, 128, 122 + i * 20, 13.5, '#22252a')); g.strokeStyle = '#22252a'; g.lineWidth = 1.4; for (let i = 0; i < 4; i++) { g.beginPath(); g.moveTo(22 + i * 56, 232); for (let k = 0; k < 7; k++) g.lineTo(22 + i * 56 + k * 7, 230 + (r() - .5) * 12); g.stroke(); } });
  T(14, '#3a3b3d', () => { g.fillStyle = '#8d8f92'; for (let i = 0; i < 16; i++) g.fillRect(0, i * 16, S, 5); });
  T(15, '#10131c', cells(6, 8, '#1c1f38', '#23264a', 'rgba(190,170,110,.4)'));
  return c;
}
// Zemin atlası (yalnız alfa önemli) 2x2 : leke, bot izi, tekerlek izi, ışınsal saçılma
export const GT = { blob: 0, boot: 1, track: 2, rays: 3 };
function groundCanvas() {
  const c = canvasOf(512), g = c.getContext('2d'), S = 256, r = rng(11), im = g.createImageData(512, 512), d = im.data;
  const put = (x, y, a) => { const o = (y * 512 + x) * 4; d[o] = d[o + 1] = d[o + 2] = 255; d[o + 3] = Math.max(0, Math.min(1, a)) * 255; };
  const sm = (a, b, v) => { v = Math.max(0, Math.min(1, (v - a) / (b - a))); return v * v * (3 - 2 * v); };
  for (let y = 0; y < S; y++) for (let x = 0; x < S; x++) {
    const u = x / S * 2 - 1, v = y / S * 2 - 1, q = Math.hypot(u, v);
    put(x, y, Math.pow(1 - sm(0, .97, q), 1.35));
    { // bot: taban + topuk, enine dişler
      const w = v < .1 ? .36 - Math.abs(v + .42) * .1 : .27, inS = 1 - sm(w - .05, w, Math.abs(u + (v < 0 ? .03 : 0))), ends = sm(-.93, -.8, v + u * u * .9) * (1 - sm(.8, .93, v + u * u * .5)); const lug = .68 + .32 * sm(-.1, .25, Math.sin(v * 38)); const rim = 1 - sm(0, .1, Math.abs(Math.abs(u) - w)); put(x + S, y, Math.max(inS * ends * lug * .9, rim * ends * .35)); }
    { const e = 1 - sm(.62, .9, Math.abs(u)); put(x, y + S, e * (.35 + .6 * sm(-.2, .5, Math.sin(y / S * Math.PI * 2 * 9 + Math.abs(u) * 2)))); }
    { const a = Math.atan2(v, u), k = noise3(Math.cos(a) * 5 + 9, Math.sin(a) * 5 + 9, 1) * .6 + noise3(Math.cos(a) * 14 + 30, Math.sin(a) * 14 + 30, 2) * .4; put(x + S, y + S, (1 - sm(.05, .35 + k * .75, q)) * (.55 + .45 * noise3(u * 14 + 30, v * 14 + 30, 4)) * (1 - sm(.85, .98, q))); }
  }
  g.putImageData(im, 0, 0); return c;
}
export function makeTextures(renderer) {
  const an = Math.min(4, renderer.capabilities.getMaxAnisotropy()), list = [];
  const t = (key, f, srgb, rep = true) => { const x = new THREE.CanvasTexture(cache[key] ??= f()); if (rep) x.wrapS = x.wrapT = THREE.RepeatWrapping; x.anisotropy = an; if (srgb) x.colorSpace = THREE.SRGBColorSpace; list.push(x); return x; };
  return { foilN: t('foilN', () => normalCanvas('foil', 5.5)), rockN: t('rockN', () => normalCanvas('rock', 6)), iceN: t('iceN', () => normalCanvas('ice', 4)), hardD: t('hardD', () => detailCanvas('hard')), rockD: t('rockD', () => detailCanvas('rock')), iceD: t('iceD', () => detailCanvas('ice')), decal: t('decal', decalCanvas, true, false), ground: t('ground', groundCanvas, false, false), dispose() { list.forEach((x) => x.dispose()); } };
}
// Küçük ortam haritası: gök rengi + aydınlık zemin + parlak güneş halesi; metaller ve folyo bununla canlanır
export function makeEnvMap(renderer, env, body) {
  const s = body.surface, C = (h) => new THREE.Color(h), vac = s.sky === 'vacuum' || s.sky === 'thin';
  const sun = env.u.uSunColor.value, k = Math.max(sun.r, sun.g, sun.b, s.sunIntensity * .6);
  const m = new THREE.ShaderMaterial({ side: THREE.BackSide, depthWrite: false, uniforms: { top: { value: vac ? C(0x05060a) : C(s.skyTop ?? 0) }, hor: { value: vac ? C(s.skyHorizon ?? 0x0a0b0d).multiplyScalar(.5) : C(s.skyHorizon ?? 0x222222) }, gr: { value: C(s.palette[1]).multiplyScalar(k * .32) }, sd: { value: new THREE.Vector3(.5, .5, -.6).normalize() }, sc: { value: C(s.sunColor).multiplyScalar(k * (s.sky === 'thick' ? .25 : 2.2)) } },
    vertexShader: 'varying vec3 d;void main(){d=position;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}',
    fragmentShader: 'varying vec3 d;uniform vec3 top,hor,gr,sd,sc;void main(){vec3 n=normalize(d);vec3 c=mix(hor,top,smoothstep(0.,.6,n.y));c=mix(c,gr,smoothstep(.02,-.12,n.y));float a=max(dot(n,sd),0.);c+=sc*(pow(a,60.)*1.6+pow(a,6.)*.12);gl_FragColor=vec4(c,1.);}' });
  const sc = new THREE.Scene(), g = new THREE.SphereGeometry(10, 24, 16); sc.add(new THREE.Mesh(g, m));
  const p = new THREE.PMREMGenerator(renderer), rt = p.fromScene(sc, 0, .1, 50); p.dispose(); g.dispose(); m.dispose(); return rt;
}

// ---------- Uber malzeme ----------
export function uber(env, tex, layer, envMap, dust) {
  const t = { hard: [tex.hardD, tex.foilN], rock: [tex.rockD, tex.rockN], ice: [tex.iceD, tex.iceN], decal: [tex.decal, tex.foilN] }[layer];
  const m = new THREE.MeshStandardMaterial({ vertexColors: true, map: t[0], normalMap: layer === 'decal' ? null : t[1], roughness: 1, metalness: 1, envMap, envMapIntensity: 1, side: THREE.DoubleSide });
  const u = { uDustC: { value: dust.color }, uDustK: { value: dust.k }, uSunDir: env.u.uSunDir, uSunColor: env.u.uSunColor, uTime: env.u.uTime, uNight: env.u.uNight, uAmbient: env.u.uAmbient };
  m.onBeforeCompile = (s) => {
    Object.assign(s.uniforms, u);
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute vec4 aM;varying vec4 vM;varying vec3 vLp,vLn;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvM=aM;vLp=position;vLn=mat3(modelMatrix)*normal;');
    let f = s.fragmentShader.replace('#include <common>', `#include <common>
      varying vec4 vM;varying vec3 vLp,vLn;uniform vec3 uDustC,uSunDir,uSunColor,uAmbient;uniform float uDustK,uTime,uNight;float gDust;`)
      .replace('#include <color_fragment>', `#include <color_fragment>
      {float up=normalize(vLn+vec3(0.,1e-4,0.)).y*(gl_FrontFacing?1.:-1.),g=1.;
      #ifdef USE_MAP
       g=texture2D(map,vLp.xz*.37+vLp.y*.21).g;
      #endif
      gDust=(1.+min(vM.w,0.))*clamp(uDustK*(smoothstep(.25,.95,up)*(.35+1.3*(g-.4))+.75*exp(-max(vLp.y,0.)*3.2)*(.4+g*.6)),0.,.94);
      diffuseColor.rgb=mix(diffuseColor.rgb,uDustC*(.75+.35*g),gDust);}`)
      .replace('#include <roughnessmap_fragment>', '#include <roughnessmap_fragment>\nroughnessFactor=mix(clamp(vM.y*(1.25-.35*diffuseColor.a*sampledDiffuseColor.g),.05,1.),.95,gDust);')
      .replace('#include <metalnessmap_fragment>', '#include <metalnessmap_fragment>\nmetalnessFactor=vM.x*(1.-gDust);')
      .replace('#include <emissivemap_fragment>', `#include <emissivemap_fragment>
      totalEmissiveRadiance+=vColor.rgb*max(vM.w,0.)*(1.-gDust*.6)*(.82+.18*sin(uTime*1.3+vLp.x*1.7+vLp.y*2.3));${layer === 'ice' ? `
      {vec3 V=normalize(vViewPosition),L=normalize((viewMatrix*vec4(uSunDir,0.)).xyz);float nv=clamp(abs(dot(normal,V)),0.,1.);
      float back=pow(clamp(dot(V,-L)*.5+.5,0.,1.),3.);
      totalEmissiveRadiance+=diffuseColor.rgb*(uSunColor*(.05+.3*back*(1.-nv*.5))+uAmbient*.25)*(1.-uNight)*(.55+.45*nv);}` : ''}`);
    if (layer !== 'decal') f = f.replace('#include <normal_fragment_maps>', THREE.ShaderChunk.normal_fragment_maps.replace('mapN.xy *= normalScale', 'mapN.xy *= normalScale*vM.z*(1.-gDust*.6)'));
    s.fragmentShader = f;
  };
  m.customProgramCacheKey = () => 'lm-' + layer;
  return m;
}

// ---------- Malzeme önayarları [renk, metal, pürüz, kabartma, ışıma] ----------
export const P = {
  gold: [0xe8a838, .92, .3, 1.1], goldDk: [0xa8681c, .92, .36, 1.1], silver: [0xcfd2d6, .95, .32, .9], black: [0x141416, .2, .62, .5], blackFoil: [0x26262a, .7, .38, 1.1], alu: [0xb4b8bd, .85, .42, .12], aluDk: [0x6d7176, .8, .5, .12], dark: [0x2a2b2e, .5, .55, .08],
  white: [0xdcdad4, .02, .55, .05], blanket: [0xd6d3ca, 0, .82, .55], grey: [0x8b8d8f, .15, .6, .06], tan: [0xb08a55, .05, .75, .1], orange: [0xb5561e, .05, .6, .08], red: [0x8a2418, .05, .6, .05], copper: [0xb06a38, .85, .4, .2], niob: [0x3a3634, .6, .55, .15], lens: [0x05070c, .1, .06, 0], glassB: [0x101c38, .3, .08, 0], ti: [0x8f887c, .8, .45, .1], burnt: [0x5e4630, .7, .62, .5], cable: [0x1c1c1e, 0, .7, 0], olive: [0x70705a, .1, .7, .1],
};
const V = (x, y, z) => new THREE.Vector3(x, y, z), UP = V(0, 1, 0), c0 = new THREE.Color(), v0 = V(), v1 = V(), v2 = V(), n0 = new THREE.Matrix3();

export class Kit {
  constructor(seed, ground) { this.r = rng(seed); this.L = {}; this.m = new THREE.Matrix4(); this.stack = []; this.ground = ground || (() => 0); this.marks = []; this.vents = []; this.top = 0; this.uvK = { hard: 1, rock: .42, ice: .35 }; }
  rand(a = 0, b = 1) { return a + (b - a) * this.r(); }
  at(x, y, z, rx, ry, rz, fn, s = 1) { this.stack.push(this.m.clone()); this.m.multiply(new THREE.Matrix4().compose(V(x, y, z), new THREE.Quaternion().setFromEuler(new THREE.Euler(rx, ry, rz, 'YXZ')), typeof s === 'number' ? V(s, s, s) : V(...s))); fn(); this.m = this.stack.pop(); }
  // Geometriyi katmana ekle. o: {layer, col(p,n,c) , uv:'keep', flat}
  add(g, mat, o = {}) {
    const layer = o.layer || 'hard', L = this.L[layer] ??= { p: [], n: [], u: [], c: [], a: [] };
    if (g.index) { const q = g.toNonIndexed(); g.dispose(); g = q; }
    if (o.flat) g.computeVertexNormals();
    const p = g.attributes.position, n = g.attributes.normal, uv = g.attributes.uv, [hex, me, ro, bu, gl = 0] = mat; c0.set(hex); const br = c0.r, bg = c0.g, bb = c0.b, K = this.uvK[layer] * (o.uvS || 1); n0.getNormalMatrix(this.m); const flip = this.m.determinant() < 0;
    const P3 = [V(), V(), V()], N3 = [V(), V(), V()];
    for (let i = 0; i < p.count; i += 3) {
      for (let k = 0; k < 3; k++) { P3[k].fromBufferAttribute(p, i + k).applyMatrix4(this.m); N3[k].fromBufferAttribute(n, i + k).applyMatrix3(n0).normalize(); }
      v0.subVectors(P3[1], P3[0]); v1.subVectors(P3[2], P3[0]); v2.crossVectors(v0, v1); const ax = Math.abs(v2.x), ay = Math.abs(v2.y), az = Math.abs(v2.z);
      for (let q = 0; q < 3; q++) { const k = flip ? 2 - q : q, a = P3[k], b = N3[k]; L.p.push(a.x, a.y, a.z); L.n.push(b.x, b.y, b.z); if (a.y > this.top) this.top = a.y;
        if (o.uv === 'keep') L.u.push(uv.getX(i + k), uv.getY(i + k)); else if (ay >= ax && ay >= az) L.u.push(a.x * K, a.z * K); else if (ax >= az) L.u.push(a.z * K, a.y * K); else L.u.push(a.x * K, a.y * K);
        c0.setRGB(br, bg, bb); let G = gl; if (o.col) { const e = o.col(a, b, c0); if (typeof e === 'number') G = e; } L.c.push(c0.r, c0.g, c0.b); L.a.push(me, ro, bu, G); }
    }
    g.dispose(); return this;
  }
  _place(g, mat, x, y, z, rx, ry, rz, o) { this.at(x, y, z, rx || 0, ry || 0, rz || 0, () => this.add(g, mat, o)); }
  // Pahlı kutu: kenar parıltısı gerçekçiliğin yarısıdır
  box(w, h, d, mat, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0, b = Math.min(w, h, d) * .12, o) {
    const X = w / 2, Y = h / 2, Z = d / 2, i = [X - b, Y - b, Z - b], pos = [];
    const pt = (sx, sy, sz, a) => [sx * (a === 0 ? X : i[0]), sy * (a === 1 ? Y : i[1]), sz * (a === 2 ? Z : i[2])];
    const tri = (A, B, C, o0) => { const ux = B[0] - A[0], uy = B[1] - A[1], uz = B[2] - A[2], vx = C[0] - A[0], vy = C[1] - A[1], vz = C[2] - A[2], s = (uy * vz - uz * vy) * o0[0] + (uz * vx - ux * vz) * o0[1] + (ux * vy - uy * vx) * o0[2]; pos.push(...A, ...(s > 0 ? [...B, ...C] : [...C, ...B])); };
    const S = [-1, 1], quad = (A, B, C, D, n) => { tri(A, B, C, n); tri(A, C, D, n); };
    for (const s of S) { quad(pt(s, -1, -1, 0), pt(s, 1, -1, 0), pt(s, 1, 1, 0), pt(s, -1, 1, 0), [s, 0, 0]); quad(pt(-1, s, -1, 1), pt(1, s, -1, 1), pt(1, s, 1, 1), pt(-1, s, 1, 1), [0, s, 0]); quad(pt(-1, -1, s, 2), pt(1, -1, s, 2), pt(1, 1, s, 2), pt(-1, 1, s, 2), [0, 0, s]); }
    if (b > .002) { for (const s of S) for (const t of S) { quad(pt(s, t, -1, 0), pt(s, t, 1, 0), pt(s, t, 1, 1), pt(s, t, -1, 1), [s, t, 0]); quad(pt(s, -1, t, 0), pt(s, 1, t, 0), pt(s, 1, t, 2), pt(s, -1, t, 2), [s, 0, t]); quad(pt(-1, s, t, 1), pt(1, s, t, 1), pt(1, s, t, 2), pt(-1, s, t, 2), [0, s, t]); for (const q of S) tri(pt(s, t, q, 0), pt(s, t, q, 1), pt(s, t, q, 2), [s, t, q]); } }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.computeVertexNormals(); this._place(g, mat, x, y, z, rx, ry, rz, o);
  }
  cyl(r1, r2, h, mat, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0, seg = 14, open = false, o) { this._place(new THREE.CylinderGeometry(r1, r2, h, seg, 1, open), mat, x, y, z, rx, ry, rz, o); }
  sph(r, mat, x = 0, y = 0, z = 0, sy = 1, seg = 16, th0 = 0, thL = Math.PI, o) { const g = new THREE.SphereGeometry(r, seg, Math.max(4, Math.round(seg * .6)), 0, Math.PI * 2, th0, thL); if (sy !== 1) { g.scale(1, sy, 1); g.computeVertexNormals(); } this._place(g, mat, x, y, z, 0, 0, 0, o); }
  tor(R, r, mat, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0, a = 6, b = 24, arc = Math.PI * 2, o) { this._place(new THREE.TorusGeometry(R, r, a, b, arc), mat, x, y, z, rx, ry, rz, o); }
  lathe(pts, mat, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0, seg = 20, o) { this._place(new THREE.LatheGeometry(pts.map(([a, b]) => new THREE.Vector2(a, b)), seg), mat, x, y, z, rx, ry, rz, o); }
  strut(a, b, r, mat, r2 = r, seg = 7, o) { const A = V(...a), B = V(...b), d = B.clone().sub(A), l = d.length(); if (l < 1e-4) return; const g = new THREE.CylinderGeometry(r2, r, l, seg, 1, seg < 5); g.applyQuaternion(new THREE.Quaternion().setFromUnitVectors(UP, d.multiplyScalar(1 / l))); g.translate((A.x + B.x) / 2, (A.y + B.y) / 2, (A.z + B.z) / 2); this.add(g, mat, o); }
  tube(pts, r, mat, seg = 16, rad = 6, o) { this.add(new THREE.TubeGeometry(new THREE.CatmullRomCurve3(pts.map((p) => V(...p))), seg, r, rad), mat, o); }
  // Çokgen prizma: noktalar [x,z], y0..y1
  prism(pts, y0, y1, mat, o, top = 1) { const s = new THREE.Shape(pts.map(([x, z]) => new THREE.Vector2(x, -z))), g = new THREE.ExtrudeGeometry(s, { depth: y1 - y0, bevelEnabled: false }); g.rotateX(-Math.PI / 2); g.translate(0, y0, 0); this.add(g, mat, o); }
  // Çıkartma dörtgeni (atlas karosu), XY düzleminde +Z'ye bakar
  decal(tile, w, h, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0, { m = .05, r = .6, sub = 1, fn, tint = 0xffffff, crop = [0, 0, 1, 1], g: gl = 0 } = {}) {
    const g = new THREE.PlaneGeometry(w, h, sub, sub), u = g.attributes.uv, p = g.attributes.position, e = .012;
    for (let i = 0; i < u.count; i++) { if (fn) p.setZ(i, fn(u.getX(i), u.getY(i))); const a = crop[0] + u.getX(i) * (crop[2] - crop[0]), b = crop[1] + u.getY(i) * (crop[3] - crop[1]); u.setXY(i, (tile % 4 + e + a * (1 - 2 * e)) / 4, 1 - ((tile >> 2) + 1 - e - b * (1 - 2 * e)) / 4); }
    if (fn) g.computeVertexNormals(); this._place(g, [tint, m, r, 0, gl], x, y, z, rx, ry, rz, { layer: 'decal', uv: 'keep' });
  }
  // Kaya: rastgele düzlemlerle yontulmuş küre + gürültü
  rock(R, mat, x = 0, y = 0, z = 0, { sx = 1, sy = .8, sz = 1, det = 3, cuts = 9, rough = .16, layer = 'rock', col, seed = this.rand(0, 99), ry = this.rand(0, 6.28), rx = 0, rz = 0, pits = 0, freq = 1.6, soft = 0, flat = false } = {}) {
    const g = new THREE.IcosahedronGeometry(1, det + 1), p = g.attributes.position, pl = []; for (let i = 0; i < cuts; i++) pl.push([V(this.rand(-1, 1), this.rand(-1, 1), this.rand(-1, 1)).normalize(), this.rand(.62, .92)]);
    const key = new Map();
    for (let i = 0; i < p.count; i++) { v0.fromBufferAttribute(p, i).normalize(); let d = 1; for (const [q, k] of pl) { const t = v0.dot(q); if (t > .01) d = Math.min(d, k / t); } if (soft) d = d * (1 - soft) + .85 * soft;
      let e = (fbm3(v0.x * freq + seed, v0.y * freq, v0.z * freq, 4) - .47) * 2 * rough + (noise3(v0.x * 9 + seed, v0.y * 9, v0.z * 9) - .5) * rough * .22; if (pits) { const w = noise3(v0.x * 5 + seed, v0.y * 5 + 40, v0.z * 5); e -= pits * Math.max(0, .55 - Math.abs(w - .5) * 3) ; }
      d = Math.max(.2, d + e); p.setXYZ(i, v0.x * d * sx * R, v0.y * d * sy * R, v0.z * d * sz * R); }
    // eklemli düzgün normaller
    const acc = new Map(), k3 = (i) => `${p.getX(i).toFixed(4)},${p.getY(i).toFixed(4)},${p.getZ(i).toFixed(4)}`; g.computeVertexNormals(); const n = g.attributes.normal;
    for (let i = 0; i < p.count; i++) { const k = k3(i); key.set(i, k); const a = acc.get(k) || acc.set(k, V()).get(k); a.x += n.getX(i); a.y += n.getY(i); a.z += n.getZ(i); }
    for (let i = 0; i < p.count; i++) { const a = v1.copy(acc.get(key.get(i))).normalize(), f = flat ? 1 : .35; n.setXYZ(i, n.getX(i) * f + a.x * (1 - f), n.getY(i) * f + a.y * (1 - f), n.getZ(i) * f + a.z * (1 - f)); }
    const sd = seed; this._place(g, mat, x, y, z, rx, ry, rz, { layer, col: col || ((a, b, c) => { const t = .72 + .55 * fbm3(a.x * 1.3 + sd, a.y * 1.3, a.z * 1.3, 3); c.multiplyScalar(t * (.7 + .3 * Math.min(1, Math.max(0, a.y / (R * .5) + .4)))); }) });
  }
  // Uçlu altıgen kristal
  crystal(h, r, mat, x, y, z, tx = 0, tz = 0, { seg = 6, layer = 'ice', tip = .28, glowBase = 0, taper = .8, twist = this.rand(0, 6) } = {}) {
    const pts = [], ring = (rad, yy, j) => Array.from({ length: seg }, (_, i) => { const a = twist + i / seg * Math.PI * 2, q = rad * (1 + .22 * Math.sin(i * 2.4 + twist * 3)); return [Math.cos(a) * q, yy + (j ? (Math.sin(i * 1.9 + twist) * .06) * h : 0), Math.sin(a) * q]; });
    const a = ring(r, 0), b = ring(r * taper, h * (1 - tip), 1), t = [r * .25 * Math.sin(twist), h, r * .25 * Math.cos(twist)];
    for (let i = 0; i < seg; i++) { const j = (i + 1) % seg; pts.push(...a[i], ...b[i], ...b[j], ...a[i], ...b[j], ...a[j], ...b[i], ...t, ...b[j]); }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pts, 3)); g.computeVertexNormals();
    this.at(x, y, z, tx, 0, tz, () => this.add(g, mat, { layer, col: (p, n, c) => { const k = Math.max(0, Math.min(1, (p.y - y) / h)); c.multiplyScalar(.6 + .55 * k); return (mat[4] || 0) + glowBase * (1 - k); } }));
  }
  // Izgara yüzey: f(u,v,out Vector3), renk col
  sheet(nu, nv, f, mat, o = {}) { const g = new THREE.PlaneGeometry(1, 1, nu, nv), p = g.attributes.position, u = g.attributes.uv; for (let i = 0; i < p.count; i++) { f(u.getX(i), u.getY(i), v0); p.setXYZ(i, v0.x, v0.y, v0.z); } if (o.rev) { const ix = g.index.array; for (let i = 0; i < ix.length; i += 3) { const t = ix[i]; ix[i] = ix[i + 2]; ix[i + 2] = t; } } g.computeVertexNormals();
    if (o.wrap) { const n = g.attributes.normal, w = nu + 1; for (let j = 0; j <= nv; j++) { const a = j * w, b = a + nu, x = n.getX(a) + n.getX(b), y = n.getY(a) + n.getY(b), z = n.getZ(a) + n.getZ(b), l = 1 / (Math.hypot(x, y, z) || 1); n.setXYZ(a, x * l, y * l, z * l); n.setXYZ(b, x * l, y * l, z * l); } }
    this.add(g, mat, { layer: 'rock', ...o }); }
  // Zemin izi: karo, konum, boy, yön, renk/alfa
  mark(tile, x, z, w, l, yaw = 0, a = .6, color = 0x000000, lift = .02) { this.marks.push({ tile, x, z, w, l, yaw, a, color, lift }); }
  vent(x, y, z, size, color, rate = 1, speed = 1) { this.vents.push({ x, y, z, size, color, rate, speed }); }
  tris() { let n = 0; for (const k in this.L) n += this.L[k].p.length / 9; return n; }
  build(mats) { const out = []; for (const k in this.L) { const l = this.L[k], g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(l.p, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(l.n, 3)); g.setAttribute('uv', new THREE.Float32BufferAttribute(l.u, 2)); g.setAttribute('color', new THREE.Float32BufferAttribute(l.c, 3)); g.setAttribute('aM', new THREE.Float32BufferAttribute(l.a, 4)); g.computeBoundingSphere(); const m = new THREE.Mesh(g, mats(k)); m.castShadow = m.receiveShadow = true; out.push(m); } return out; }
}
