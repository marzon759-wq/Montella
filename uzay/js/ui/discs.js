// Harita ve kayıt defteri için yordamsal gezegen diskleri (canvas 2B, bir kez çizilip saklanır).
const hash = (x, y, z) => { let h = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 2147483647 ^ 91813); h = Math.imul(h ^ h >>> 13, 1274126177); return ((h ^ h >>> 16) >>> 0) / 4294967296; };
function noise(x, y, z) {
  const X = Math.floor(x), Y = Math.floor(y), Z = Math.floor(z); let u = x - X, v = y - Y, w = z - Z; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); w = w * w * (3 - 2 * w);
  const m = (a, b, t) => a + (b - a) * t;
  return m(m(m(hash(X, Y, Z), hash(X + 1, Y, Z), u), m(hash(X, Y + 1, Z), hash(X + 1, Y + 1, Z), u), v), m(m(hash(X, Y, Z + 1), hash(X + 1, Y, Z + 1), u), m(hash(X, Y + 1, Z + 1), hash(X + 1, Y + 1, Z + 1), u), v), w);
}
const fbm = (x, y, z, o) => { let a = .5, s = 0, n = 0; for (let i = 0; i < o; i++) { s += a * noise(x, y, z); n += a; a *= .5; x = x * 2.03 + 7.1; y = y * 2.03 + 3.7; z = z * 2.03 + 1.9; } return s / n; };
const rgb = (h) => [h >> 16 & 255, h >> 8 & 255, h & 255];
const mix = (a, b, t) => { t = t < 0 ? 0 : t > 1 ? 1 : t; return [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t]; };
const st = (a, b, v) => { v = (v - a) / (b - a); v = v < 0 ? 0 : v > 1 ? 1 : v; return v * v * (3 - 2 * v); };

// Gezegen yüzeyinin rengi: birim küre noktası -> [r,g,b] (sRGB 0..255), 4. değer: kendi ışığı
function shader(def) {
  const seed = def.id.length * 3.7 + def.radius * .13, S = def.surface, C = def.clouds, id = def.id;
  if (C) {
    const b = C.bands.map(rgb), n = id === 'jupiter' || id === 'saturn' ? 13 : 6, turb = id === 'saturn' ? .05 : id === 'uranus' ? .03 : .16, soft = id === 'uranus' ? .35 : 1;
    const spot = id === 'jupiter' ? [.42, -.36, .3, .13] : id === 'neptune' ? [.1, -.3, .26, .11] : null;
    return (x, y, z) => {
      const w = fbm(x * 3 + seed, y * 7, z * 3, 4) - .5, v = (y + w * turb) * n * .5 + seed, i = Math.floor(v), f = v - i, L = b.length;
      const p = (k) => b[Math.floor(hash(k, 3, 9) * L)]; let c = mix(p(i), p(i + 1), st(.35, .65, f)); c = mix(b[0], c, soft);
      const d = fbm(x * 9 + seed, y * 34, z * 9, 3) - .5; c = c.map((q) => q * (1 + d * .34 * soft));
      if (spot) { const e = Math.hypot((x - spot[0]) / spot[2], (y - spot[1]) / spot[3]); if (z > 0) c = mix(c, id === 'jupiter' ? [178, 78, 46] : [20, 34, 96], (1 - st(.6, 1.05, e)) * .85), c = mix(c, [246, 232, 208], (st(.85, 1.05, e) - st(1.05, 1.4, e)) * .5); }
      return c;
    };
  }
  const [a, m, l] = S.palette.map(rgb), base = rgb(def.color);
  if (id === 'earth') return (x, y, z) => {
    const e = fbm(x * 1.7 + 4.2, y * 1.7 + 1, z * 1.7 + 2, 6), dr = fbm(x * 3 + 9, y * 3, z * 3, 3), land = st(.5, .53, e); let c = mix([10, 34, 82], [26, 88, 132], st(.36, .5, e));
    c = mix(c, mix([52, 82, 38], [172, 142, 92], st(.42, .62, dr) * (1 - st(.45, .7, Math.abs(y)))), land); c = mix(c, [240, 246, 250], st(.8, .9, Math.abs(y) + (e - .5) * .4));
    const cl = fbm(x * 2.6 + fbm(x * 2, y * 5, z * 2, 3) * 1.6, y * 4.4 + 20, z * 2.6, 5); return mix(c, [250, 252, 255], st(.5, .72, cl) * .92);
  };
  if (id === 'venus' || id === 'titan') return (x, y, z) => { const w = fbm(x * 1.6 + y * y * 1.8, y * 4.5 + seed, z * 1.6, 5) - .5; return mix(base.map((q) => q * .72), id === 'venus' ? [250, 232, 190] : [232, 172, 84], .5 + w * 1.7); };
  if (id === 'io') return (x, y, z) => { const e = fbm(x * 2.6, y * 2.6 + 3, z * 2.6, 5), v = fbm(x * 7 + 5, y * 7, z * 7, 3); let c = mix([214, 178, 62], [246, 238, 176], st(.38, .64, e)); c = mix(c, [168, 84, 34], st(.58, .7, v) * .8); return mix(c, [34, 22, 16], st(.7, .76, v)); };
  if (S.biome === 'ice' && id !== 'pluto') return (x, y, z) => { const e = fbm(x * 2 + seed, y * 2, z * 2, 5), k = Math.abs(fbm(x * 3.2 + 8, y * 3.2 + seed, z * 3.2, 5) - .5), t = 1 - st(0, .035, k); return mix(mix(m, l, st(.3, .6, e)), a, t * (id === 'europa' ? .75 : .5)); };
  if (id === 'pluto') return (x, y, z) => { const e = fbm(x * 2 + 3, y * 2, z * 2, 5), q = Math.hypot((x + .22) / .42, (y + .12 + Math.abs(x + .1) * -.35) / .42), r = Math.hypot((x - .24) / .36, (y + .08) / .36); let c = mix(a, m, st(.34, .56, e + Math.abs(y + .3) * .25)); return z > 0 ? mix(c, l, Math.max(1 - st(.8, 1.05, q), 1 - st(.8, 1.05, r))) : c; };
  if (S.biome === 'lava') return (x, y, z) => { const e = fbm(x * 2.4, y * 2.4 + 4, z * 2.4, 5), k = Math.abs(fbm(x * 3 + 2, y * 3, z * 3, 5) - .5), t = (1 - st(0, .05, k)) * st(.35, .6, e), c = mix(a, l, e * .8); c[3] = t; return c; };
  if (S.biome === 'alien') return (x, y, z) => { const e = fbm(x * 1.8 + 3, y * 1.8, z * 1.8, 6); let c = mix([14, 38, 56], mix(m, l, st(.55, .75, e)), st(.5, .54, e)); const cl = fbm(x * 2.4 + 9, y * 4, z * 2.4, 5); return mix(c, [236, 208, 200], st(.5, .74, cl) * .8); };
  return (x, y, z) => { // kraterli / çöl
    const e = fbm(x * 2 + seed, y * 2 + seed, z * 2, 6), g = fbm(x * 9 + seed, y * 9, z * 9, 3); let c = mix(a, m, st(.3, .52, e)); c = mix(c, l, st(.5, .72, e * .7 + g * .3));
    if (id === 'mars') { c = mix(c, [96, 48, 32], st(.52, .66, fbm(x * 1.5 + 11, y * 2.4, z * 1.5, 5)) * .7); return mix(c, [246, 238, 232], st(.89, .93, Math.abs(y) + (g - .5) * .08)); }
    let k = 0; for (let i = 0, f = 3.2; i < 2; i++, f *= 2.3) { const X = Math.floor(x * f + 20), Y = Math.floor(y * f + 20), Z = Math.floor(z * f + 20); const dx = x * f + 20 - X - .25 - .5 * hash(X, Y, Z), dy = y * f + 20 - Y - .25 - .5 * hash(Y, Z, X), dz = z * f + 20 - Z - .25 - .5 * hash(Z, X, Y), d = Math.hypot(dx, dy, dz) / (.16 + .2 * hash(X, Z, Y)); k += (st(.8, 1, d) - st(1, 1.25, d)) * .22 - (1 - st(.7, .95, d)) * .2; }
    return c.map((q) => q * (1 + k) * (.86 + g * .28));
  };
}

const cache = new Map();
// Diskin çizildiği kare tuval; gezegen kenarın 'fill' oranını kaplar (halka/hale payı kalsın diye)
export function disc(def, px) {
  const key = def.id + px; let cv = cache.get(key); if (cv) return cv;
  cv = document.createElement('canvas'); cv.width = cv.height = px; cache.set(key, cv);
  const g = cv.getContext('2d'), c = px / 2, col = rgb(def.color), css = (q, a) => `rgba(${q.map(Math.round).join()},${a})`;
  if (def.kind === 'star' || def.kind === 'pulsar') {
    const r = c * (def.kind === 'star' ? .5 : .13), hot = mix(col, [255, 255, 255], .78);
    let q = g.createRadialGradient(c, c, r * .7, c, c, c); q.addColorStop(0, css(col, .85)); q.addColorStop(.25, css(col, .3)); q.addColorStop(1, css(col, 0)); g.fillStyle = q; g.fillRect(0, 0, px, px);
    if (def.kind === 'pulsar') { g.save(); g.translate(c, c); g.rotate(.5); for (const k of [1, -1]) { q = g.createLinearGradient(0, 0, 0, k * c); q.addColorStop(0, css(hot, .95)); q.addColorStop(1, css(col, 0)); g.fillStyle = q; g.beginPath(); g.moveTo(-1.5, 0); g.lineTo(-c * .13, k * c); g.lineTo(c * .13, k * c); g.lineTo(1.5, 0); g.fill(); } g.restore(); }
    q = g.createRadialGradient(c, c, 0, c, c, r); q.addColorStop(0, css(mix(hot, [255, 255, 255], .6), 1)); q.addColorStop(.6, css(hot, 1)); q.addColorStop(1, css(mix(col, hot, .3), 1)); g.fillStyle = q; g.beginPath(); g.arc(c, c, r, 0, 7); g.fill(); return cv;
  }
  if (def.kind === 'blackhole') {
    const r = c * .3, disk = (from, to) => { g.save(); g.translate(c, c); g.rotate(-.28); g.scale(1, .2); for (let i = 0; i < 46; i++) { const t = i / 45, q = r * (1.35 + t * 1.85), k = Math.pow(1 - t, 1.5) * (.55 + .45 * hash(i, 4, 1)); g.strokeStyle = css(mix([255, 236, 205], [255, 118, 42], t * 1.3), k); g.lineWidth = r * .06; g.beginPath(); g.arc(0, 0, q, from, to); g.stroke(); } g.restore(); };
    let q = g.createRadialGradient(c, c, r, c, c, c); q.addColorStop(0, css(col, .34)); q.addColorStop(1, css(col, 0)); g.fillStyle = q; g.fillRect(0, 0, px, px);
    disk(Math.PI, Math.PI * 2); for (let i = 0; i < 12; i++) { g.strokeStyle = `rgba(255,${214 - i * 9},${170 - i * 11},${.55 * (1 - i / 12)})`; g.lineWidth = r * .05; g.beginPath(); g.arc(c, c, r * (1.06 + i * .035), 0, 7); g.stroke(); }
    g.fillStyle = '#000'; g.beginPath(); g.arc(c, c, r, 0, 7); g.fill(); disk(0, Math.PI); return cv;
  }
  const rings = def.rings, R = c * (rings ? .42 : .93), f = shader(def), im = g.createImageData(px, px), D = im.data, at = def.atmo ? rgb(def.atmo.color) : null, ad = def.atmo?.density || 0;
  const L = [-.62, .34, .7], tl = Math.min(def.tilt, 32) * Math.PI / 180, ct = Math.cos(tl), sn = Math.sin(tl);
  for (let j = 0; j < px; j++) for (let i = 0; i < px; i++) {
    const x = (i + .5 - c) / R, y = -(j + .5 - c) / R, r2 = x * x + y * y; if (r2 > 1.03) continue;
    const z = Math.sqrt(Math.max(0, 1 - r2)), rx = x * ct + y * sn, ry = -x * sn + y * ct, q = f(rx, ry, z), o = (j * px + i) * 4;
    let li = Math.max(0, x * L[0] + y * L[1] + z * L[2]); li = Math.pow(li, .8) * 1.12 + .018; const rim = Math.pow(1 - z, 3) * Math.min(1, ad) * (.15 + li);
    for (let k = 0; k < 3; k++) { let v = q[k] * li; if (at) v += at[k] * rim * .8; if (q[3]) v += [255, 96, 22][k] * q[3] * 1.1; D[o + k] = v; }
    D[o + 3] = 255 * (1 - st(1 - 2 / R, 1, Math.sqrt(r2)));
  }
  const t = document.createElement('canvas'); t.width = t.height = px; t.getContext('2d').putImageData(im, 0, 0);
  if (rings) {
    const rc = rgb(rings.color), half = (a, b) => { g.save(); g.translate(c, c); g.rotate(-tl * .8 || -.4); g.scale(1, .3); const n = 60; g.lineWidth = R * (rings.outer - rings.inner) / n * 1.2; for (let i = 0; i < n; i++) { const u = i / n, k = (u > .58 && u < .66 ? .06 : .35 + .65 * hash(i, 7, 2)) * rings.opacity; g.strokeStyle = css(rc, k); g.beginPath(); g.arc(0, 0, R * (rings.inner + (rings.outer - rings.inner) * u), a, b); g.stroke(); } g.restore(); };
    half(Math.PI, Math.PI * 2); g.drawImage(t, 0, 0); half(0, Math.PI);
  } else g.drawImage(t, 0, 0);
  return cv;
}
// Aynı anda tek kare içinde çizilip takılmasın: sıraya koy, boşta çiz
const queue = []; let busy = false;
export function discInto(canvas, def, px) {
  canvas.width = canvas.height = px;
  const paint = () => canvas.getContext('2d').drawImage(disc(def, px), 0, 0);
  if (cache.has(def.id + px)) return paint();
  queue.push(paint); if (!busy) { busy = true; const run = () => { queue.shift()?.(); if (queue.length) setTimeout(run, 0); else busy = false; }; setTimeout(run, 0); }
}
