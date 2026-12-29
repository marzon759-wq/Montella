import { rng, seedOf } from '../core/util.js';
// Belirlenimci yükseklik işlevleri. raw(x, z, s): s = örnek aralığı (m); s'ye göre ince oktavlar atlanır (0 = tam ayrıntı).
// Çağrıdan sonra F.a / F.b biyoma özel iki maskeyi tutar.
const P = new Uint16Array(514), GX = new Float64Array(256), GZ = new Float64Array(256), RV = new Float64Array(1024);
let dX = 0, dZ = 0;
export const F = { a: 0, b: 0 };
function reseed(seed) {
  const r = rng(seed), p = Array.from({ length: 256 }, (_, i) => i);
  for (let i = 255; i > 0; i--) { const j = r() * (i + 1) | 0; [p[i], p[j]] = [p[j], p[i]]; }
  for (let i = 0; i < 514; i++) P[i] = p[i & 255];
  for (let i = 0; i < 256; i++) { const a = r() * 6.283185; GX[i] = Math.cos(a); GZ[i] = Math.sin(a); }
  for (let i = 0; i < 1024; i++) RV[i] = r();
}
const { abs, min, max, sqrt, exp, floor, sin, cos, hypot } = Math;
const sm = (a, b, v) => { v = (v - a) / (b - a); v = v < 0 ? 0 : v > 1 ? 1 : v; return v * v * (3 - 2 * v); };
const mix = (a, b, t) => a + (b - a) * t;
// gradyan gürültüsü ≈ −1..1
function gn(x, z) {
  const fx = floor(x), fz = floor(z), X = fx & 255, Z = fz & 255; x -= fx; z -= fz;
  const u = x * x * x * (x * (x * 6 - 15) + 10), v = z * z * z * (z * (z * 6 - 15) + 10), A = P[X] + Z, B = P[X + 1] + Z;
  const a = P[A & 511], b = P[B & 511], c = P[(A + 1) & 511], d = P[(B + 1) & 511];
  const p = GX[a] * x + GZ[a] * z, q = GX[b] * (x - 1) + GZ[b] * z, r = GX[c] * x + GZ[c] * (z - 1), t = GX[d] * (x - 1) + GZ[d] * (z - 1);
  return 1.5 * (p + u * (q - p) + v * (r - p + u * (p - q - r + t)));
}
// türevli
function gd(x, z) {
  const fx = floor(x), fz = floor(z), X = fx & 255, Z = fz & 255; x -= fx; z -= fz;
  const u = x * x * x * (x * (x * 6 - 15) + 10), v = z * z * z * (z * (z * 6 - 15) + 10), du = 30 * x * x * (x * (x - 2) + 1), dv = 30 * z * z * (z * (z - 2) + 1);
  const A = P[X] + Z, B = P[X + 1] + Z, a = P[A & 511], b = P[B & 511], c = P[(A + 1) & 511], d = P[(B + 1) & 511];
  const p = GX[a] * x + GZ[a] * z, q = GX[b] * (x - 1) + GZ[b] * z, r = GX[c] * x + GZ[c] * (z - 1), t = GX[d] * (x - 1) + GZ[d] * (z - 1), k = p - q - r + t;
  dX = 1.5 * (GX[a] + u * (GX[b] - GX[a]) + v * (GX[c] - GX[a] + u * (GX[a] - GX[b] - GX[c] + GX[d])) + du * (q - p + v * k));
  dZ = 1.5 * (GZ[a] + u * (GZ[b] - GZ[a]) + v * (GZ[c] - GZ[a] + u * (GZ[a] - GZ[b] - GZ[c] + GZ[d])) + dv * (r - p + u * k));
  return 1.5 * (p + u * (q - p) + v * (r - p + u * k));
}
// fbm: L ilk dalga boyu (m)
function fb(x, z, L, o, s, g = .5) {
  let a = 1, h = 0; x = x / L + 17.3; z = z / L - 9.1;
  for (let i = 0; i < o; i++) { if (L < s * 2) break; h += (L < s * 4 ? a * (L / s / 2 - 1) : a) * gn(x, z); const t = x * .8 - z * .6; z = (x * .6 + z * .8) * 2.03 + 3.7; x = t * 2.03 - 1.9; a *= g; L /= 2.03; }
  return h;
}
// sırtlı çok-kesir 0..~1
function ridge(x, z, L, o, s, sharp = 2) {
  let a = .55, h = 0, w = 1; x = x / L - 5.2; z = z / L + 31.7;
  for (let i = 0; i < o; i++) { if (L < s * 2) break; let n = 1 - abs(gn(x, z)); n = n > 0 ? (sharp === 2 ? n * n : n * n * n) : 0; h += a * n * w; w = min(1, n * 1.6); const t = x * .8 - z * .6; z = (x * .6 + z * .8) * 2.07 + 1.3; x = t * 2.07 + 5.1; a *= .48; L /= 2.07; }
  return h;
}
// türev sönümlü "aşınmış" dağ 0..~1.2
function alp(x, z, L, o, s) {
  let a = .5, h = 0, sx = 0, sz = 0; x = x / L + 2.7; z = z / L + 8.4;
  for (let i = 0; i < o; i++) {
    if (L < s * 2) break; const n = gd(x, z), sg = n > 0 ? -1 : 1, v = 1 - abs(n);
    sx += a * sg * dX * 1.1; sz += a * sg * dZ * 1.1;
    h += a * v * (i ? 1.25 / (1 + .75 * (sx * sx + sz * sz)) : v);
    const t = x * .8 - z * .6, u = sx * .8 - sz * .6; sz = sx * .6 + sz * .8; sx = u; z = (x * .6 + z * .8) * 2.03 + 3.1; x = t * 2.03 + 7.7; a *= .5; L /= 2.03;
  }
  return h;
}
const H2 = (ix, iz, k) => P[(P[(ix + k * 37) & 255] + iz + k * 101) & 511] + ((P[(P[(iz + k * 59) & 255] + (ix >> 8) + k) & 511] & 3) << 8);
// çok ölçekli krater; F.a'ya taze ışınsal örtü ekler
function crater(x, z, C, k, dens, s, keep = 0) {
  if (C * .2 < s) return 0;
  const gx = x / C, gz = z / C, ix = floor(gx), iz = floor(gz); let h = 0;
  for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) {
    const c = H2(ix + i, iz + j, k); if (RV[c] > dens) continue;
    const r1 = RV[(c + 7) & 1023], R = .07 + .27 * r1 * r1, ex = gx - ix - i - .2 - .6 * RV[(c + 13) & 1023], ez = gz - iz - j - .2 - .6 * RV[(c + 29) & 1023], d2 = ex * ex + ez * ez;
    if (d2 > R * R * 7) continue;
    if (keep && hypot(x - ex * C, z - ez * C) < keep + R * C * 1.3) continue;
    const t = sqrt(d2) / R; h += cr(t, R * C, RV[(c + 41) & 1023], ex, ez);
  }
  return h;
}
function cr(t, R, age, ex = 0, ez = 0) {
  const D = R * (.42 - .3 * age), fl = R > 60 ? .7 : .97; let h;
  if (t < 1) { const q = 1 - t * t; h = -D * (q < fl ? q : fl) * (1 - .12 * q); const t2 = t * t; h += D * .24 * t2 * t2 * t; if (R > 150) h += D * .5 * exp(-t2 * 38); }
  else { h = D * .24 * exp(-(t - 1) * (2.6 + age)); }
  if (t > 2.1) h *= max(0, (2.64 - t) / .54);
  const fr = 1 - age * 1.5; if (fr > 0) { const e = t < 1 ? .55 + .45 * t : exp(-(t - 1) * 1.5); F.a += fr * fr * e * (R > 8 ? 1 : .6) * (t > 2 ? max(0, (2.64 - t) / .64) : 1); }
  return h;
}
const bump = (x, z, cx, cz, R) => { const d = ((x - cx) * (x - cx) + (z - cz) * (z - cz)) / (R * R); return d > 6 ? 0 : exp(-d * 1.6); };
// eğik fay bloğu 0..1
function block(x, z, cx, cz, a, L, W, sk) { x -= cx; z -= cz; const c = cos(a), n = sin(a), u = (x * c + z * n) / L, v = (z * c - x * n) / W; return max(0, min((u + 1) / (1 + sk), (1 - u) / (1 - sk) * 1.0, (1 - abs(v)) * 1.7)); }
// Voronoi: en yakın hücre; V.e kenar uzaklığı (hücre birimi), V.id
const V = { e: 0, id: 0, x: 0, z: 0 };
function voro(x, z, k) {
  const ix = floor(x), iz = floor(z); let a = 9, b = 9, id = 0, ax = 0, az = 0, bx = 0, bz = 0;
  for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) { const c = H2(ix + i, iz + j, k), px = ix + i + .12 + .76 * RV[c] - x, pz = iz + j + .12 + .76 * RV[(c + 77) & 1023] - z, d = px * px + pz * pz; if (d < a) { b = a; bx = ax; bz = az; a = d; id = c; ax = px; az = pz; } else if (d < b) { b = d; bx = px; bz = pz; } }
  const nx = bx - ax, nz = bz - az, l = sqrt(nx * nx + nz * nz) || 1; V.e = ((ax + bx) * nx + (az + bz) * nz) / (2 * l); V.id = id; V.x = ax; V.z = az; return a;
}
// basamaklı (tabaka) kesit
const terrace = (v, n, w) => { const q = v * n, i = floor(q), f = q - i; return (i + sm(.5 - w, .5 + w, f)) / n; };

const B = {
  cratered(id, rel) {
    const merc = id === 'mercury', k = rel / 100;
    return (x, z, s) => {
      F.a = F.b = 0; const r = hypot(x, z);
      let h = fb(x, z, 1500, 3, s) * 42 * k + fb(x, z, 210, 4, s, .42) * 6.5;
      // yuvarlak hatlı dev masifler
      const w = r + 900 * gn(x / 2600 + 3, z / 2600), m = sm(2100, 6200, w) * (.25 + .75 * sm(-.25, .5, gn(x / 5200 + 1.7, z / 5200 - .6) + .35 * bump(x, z, -1800, -6200, 4200)));
      if (m > 0) { const q = 1 - abs(gn(x / 3400 + 9.2, z / 3400)); h += m * (q * q * 760 + (1 + gn(x / 1300, z / 1300 + 4)) * 170 + fb(x, z, 420, 4, s, .45) * 46) * (merc ? .62 : 1); }
      if (merc) { const e = z * .8 + x * .6 + 640 + 150 * gn(x / 700, z / 700 + 2); h += 70 * sm(70, -70, e) * sm(4200, 900, abs(e)); }
      // öne çıkan kompozisyon krateri
      let d = hypot(x - 190, z + 330); if (d < 290) h += cr(d / 110, 110, .12);
      h += crater(x, z, 3400, 1, .55, s, 260) * .8 + crater(x, z, 900, 2, merc ? .75 : .6, s, 50) + crater(x, z, 250, 3, .7, s, 16) + crater(x, z, 74, 4, .75, s, 6) + crater(x, z, 22, 5, .8, s) + crater(x, z, 6.5, 6, .7, s) * .9;
      F.b = m; return h + fb(x, z, 9, 2, s) * .1;
    };
  },
  volcanic(id, rel) {
    return (x, z, s) => {
      F.a = F.b = 0; let h = fb(x, z, 800, 3, s) * rel * .16 + 4;
      let d = hypot(x + 330, z + 880); const wd = d * (1 + .1 * gn(x / 160, z / 160)); // sönmüş koni
      if (d < 1500) { const c = exp(-wd / 330) * 420; h += c > 240 ? 240 - (c - 240) * .7 : c; h += ridge(x, z, 90, 3, s) * 26 * sm(1100, 300, d); F.b = sm(700, 150, d); }
      d = hypot(x, z + 5200); h += 700 * exp(-d * d / 9e6);
      // yassı kubbeler
      const g = 1150, ix = floor(x / g), iz = floor(z / g);
      for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) { const c = H2(ix + i, iz + j, 9); if (RV[c] > .55) continue; const cx = (ix + i + .25 + .5 * RV[(c + 5) & 1023]) * g, cz = (iz + j + .25 + .5 * RV[(c + 9) & 1023]) * g; if (cx * cx + cz * cz < 2e5) continue; const R = 130 + 150 * RV[(c + 3) & 1023]; h += dome(x, z, cx, cz, R); }
      h += dome(x, z, 330, -470, 170);
      // levha basamakları
      const v = fb(x, z, 34, 3, s, .45), t = terrace(v, 3, .1); h += s < 6 ? mix(v, t, .85) * 1.9 : v * 1.9;
      F.a = t - v; return h + fb(x, z, 5, 2, s) * .07;
    };
    function dome(x, z, cx, cz, R) { const d = hypot(x - cx, z - cz) / R * (1 + .06 * gn(x / 60, z / 60)); if (d > 1.25) return 0; const q = max(0, 1 - d * d * d * d * .9); return (R * .26) * sqrt(sm(0, .75, q)) * (d > 1 ? 1 : 1) + (d < .1 ? -3 * (1 - d * 10) : 0); }
  },
  terran(id, rel) {
    return (x, z, s) => {
      const r = hypot(x, z), wx = x + 260 * gn(x / 900 + 5, z / 900), wz = z + 260 * gn(x / 900, z / 900 + 11);
      let h = 9 + fb(x, z, 620, 4, s, .45) * 13 + fb(x, z, 48, 3, s) * .7;
      const side = .55 + .45 * sm(1200, -1400, z);
      const m = sm(900, 3300, r + 700 * gn(x / 1900 + 2, z / 1900)) * side * (.4 + .6 * sm(-.5, .35, gn(x / 5200 + 7, z / 5200 + 3)));
      if (m > .001) { const a = alp(wx, wz, 2700, 10, s); h += m * max(0, a - .22) * rel * 5.4; h += m * 40; }
      const foot = sm(260, 900, r) * (1 - m); h += foot * max(0, fb(x, z, 820, 5, s, .42) + .15) * 60;
      // göl/deniz
      const l = 1.1 * bump(x, z, -230, -470, 420) + .9 * bump(x, z, -900, -900, 620) + sm(.2, .55, gn(x / 3600 + 12.3, z / 3600 - 4)) * sm(700, 1500, r); h -= min(1.3, l) * 34 * (1 - m * .8);
      F.a = sm(-.05, .3, fb(x, z, 330, 3, s) + .28 * sm(120, 500, r) - .1 + m * .3 + .7 * bump(x, z, 125, -150, 85) + .7 * bump(x, z, -150, -95, 75)); F.b = m; return h;
    };
  },
  desert(id, rel) {
    return (x, z, s) => {
      F.a = F.b = 0; const r = hypot(x, z);
      let h = fb(x, z, 900, 4, s, .45) * 12 + fb(x, z, 80, 4, s, .45) * 1.7;
      // tabakalı mesalar
      let n = fb(x, z, 2100, 3, s, .5) * .62 - .02 + .62 * bump(x, z, 900, -1900, 780) + .6 * bump(x, z, -1150, -1500, 560) + .5 * bump(x, z, -520, -2900, 700) - .9 * sm(900, 200, r);
      n += (ridge(x, z, 260, 4, s) - .5) * .13; const e = sm(.16, .3, n), top = sm(.3, .62, n);
      if (e > 0) { const c = s < 24 ? mix(e, terrace(e, 7, .22), .75) : e; h = mix(h, h * .4, e) + c * rel * .95 + top * rel * .3; F.b = e * (1 - e) * 4; const e2 = sm(.45, .56, n); h += e2 * rel * .55; F.b = max(F.b, e2 * (1 - e2) * 4); h += sm(.02, .16, n) * 26 * (1 - e); }
      // kanyon
      const cn = gn(x / 4200 + 6.4, z / 4200 + 1.2) + .1 * gn(x / 500, z / 500), cw = sm(.075, .03, abs(cn)) * sm(900, 1700, r); if (cw > 0) { h -= (s < 24 ? mix(cw, terrace(cw, 6, .25), .7) : cw) * 240 * (1 - e * .4); F.b = max(F.b, cw * (1 - cw) * 4); }
      let d = hypot(x - 250, z + 420); if (d < 400) h += cr(d / 150 * (1 + .05 * gn(x / 40, z / 40)), 150, .45);
      h += (crater(x, z, 1300, 2, .4, s, 160) + crater(x, z, 260, 3, .3, s, 30) + crater(x, z, 60, 4, .25, s, 10)) * .8; 
      // kumullar
      const df = sm(.0, .35, gn(x / 1000 + 3.1, z / 1000 + 8.2) + .9 * bump(x, z, -190, -240, 190) - .5 * sm(120, 40, r)) * (1 - min(1, F.b + e * .6)) * (1 - cw);
      if (df > 0 && s < 40) { const q = (z * .82 + x * .45) / 46 + 1.5 * gn(x / 120, z / 120) + .3 * gn(x / 30, z / 30), f = q - floor(q), w = f < .72 ? f / .72 : (1 - f) / .28; h += df * (w * w * (3 - 2 * w)) * 4.6 * (.7 + .5 * gn(x / 190, z / 190)) * (s > 10 ? (40 - s) / 30 : 1); }
      F.a = df; return h + fb(x, z, 7, 2, s) * .09 * (1 - df);
    };
  },
  sulfur(id, rel) {
    return (x, z, s) => {
      F.a = F.b = 0; const r = hypot(x, z); let h = fb(x, z, 1100, 3, s) * 9 + 3 + fb(x, z, 70, 4, s) * 1.1;
      const t = fb(x, z, 260, 3, s); if (s < 20) h += (terrace(t, 2.5, .1) - t) * 5 + t * 2;
      const g = 1900, ix = floor(x / g), iz = floor(z / g), wob = 1 + .16 * gn(x / 110, z / 110) + .06 * gn(x / 31, z / 31);
      const cal = (cx, cz, R, lava) => { const d = hypot(x - cx, z - cz) / R * wob; if (d > 2.6) return; const w = sm(1.04, .86, d), w2 = sm(.62, .55, d + .12 * gn(x / 60 + 5, z / 60)); h += 7 * exp(-(d - 1) * (d - 1) * 9) * (1 - w); h = mix(h, -11, w); h = mix(h, lava ? -19 : -13.2, w2); F.a = max(F.a, exp(-max(0, d - .8) * 2)); };
      cal(150, -330, 165, 1);
      for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) { const c = H2(ix + i, iz + j, 5); if (RV[c] > .6) continue; const cx = (ix + i + .3 + .4 * RV[(c + 5) & 1023]) * g, cz = (iz + j + .3 + .4 * RV[(c + 9) & 1023]) * g; if (cx * cx + cz * cz < 5e5) continue; cal(cx, cz, 140 + 240 * RV[(c + 3) & 1023], RV[(c + 21) & 1023] < .7); }
      // yalıtılmış fay bloğu dağları
      const G = 5200, jx = floor(x / G), jz = floor(z / G), wx = x + 160 * gn(x / 480, z / 480), wz = z + 160 * gn(x / 480 + 9, z / 480); let m = block(wx, wz, -1500, -3300, .5, 1500, 1000, .35) * 1.15; m = max(m, block(wx, wz, 2100, -4300, 2.6, 1500, 900, .4));
      for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) { const c = H2(jx + i, jz + j, 6); if (RV[c] > .7) continue; const cx = (jx + i + .3 + .4 * RV[(c + 5) & 1023]) * G, cz = (jz + j + .3 + .4 * RV[(c + 9) & 1023]) * G; if (cx * cx + cz * cz < 1.6e7) continue; m = max(m, block(wx, wz, cx, cz, RV[(c + 11) & 1023] * 6.3, 1300 + 900 * RV[(c + 3) & 1023], 800, .35)); }
      if (m > 0) { h += m * rel * 4.2 + sm(0, .25, m) * (ridge(x, z, 700, 6, s) - .4) * 270; F.b = sm(.02, .2, m); }
      return h;
    };
  },
  ice(id, rel) {
    if (id === 'pluto') return (x, z, s) => {
      F.a = F.b = 0; const r = hypot(x, z), wx = x + 120 * gn(x / 700, z / 700), wz = z + 120 * gn(x / 700 + 4, z / 700);
      const mm = gn(x / 5200 + 2.2, z / 5200) + .9 * bump(x, z, -1700, -4000, 1900) + .8 * bump(x, z, 2700, -4300, 1500) + .32 * bump(x, z, 700, -1500, 420), m = sm(.3, .56, mm - 1.2 * sm(1100, 500, r));
      // azot buzulu: kabarık çokgen hücreler
      voro(wx / 420 + .37, wz / 420 + .2, 3); const e = V.e; let h = (1 - exp(-e * 7)) * 9 - 3.2 * exp(-e * e * 1400) + fb(x, z, 160, 3, s) * .7; F.a = exp(-e * e * 500) * (1 - m);
      h += fb(x, z, 11, 2, s) * .16;
      if (m > 0) { let v = 0; voro(wx / 760 + 3, wz / 760, 4); let t = V.id; v = (.35 + .8 * RV[t]) * min(1, V.e * 4.2) + (V.x * (RV[(t + 3) & 1023] - .5) + V.z * (RV[(t + 5) & 1023] - .5)) * .9; voro(wx / 240, wz / 240, 7); v += .3 * RV[V.id] * min(1, V.e * 4) ; h += m * (v * rel * 2.3 + ridge(x, z, 420, 6, s) * 130); F.b = m; }
      return h;
    };
    if (id === 'enceladus') return (x, z, s) => {
      F.a = F.b = 0; let h = fb(x, z, 1300, 3, s) * 26 + fb(x, z, 130, 3, s, .4) * 2.4;
      const u = x * .32 + z * .95 + 130 * gn(x / 900, z / 900) + 24 * gn(x / 170, z / 170);
      // kaplan çizgileri: paralel derin yarıklar + kabarık omuzlar
      const L = 1050, q = (u + 420) / L, c = floor(q + .5), d = abs(q - c) * L, w = .7 + .5 * gn(x / 700 + c * 7, c * 3.3);
      h += 58 * exp(-(d / 150) * (d / 150)) * w; const cut = sm(46, 9, d * (1 + .25 * gn(x / 40, z / 40))); h -= cut * 105 * w; F.a = exp(-d / 34) * w;
      // ince ikincil yarıklar
      const f2 = abs(gn(x / 380 + 4, z / 210 + c)) * 210; h -= 5 * exp(-f2 * f2 / 40) * (s < 8 ? 1 : 0); const f3 = abs(gn(x / 90, z / 140 + 7)) * 70; if (s < 3) h -= 1.1 * exp(-f3 * f3 / 5);
      const m = sm(2600, 5200, hypot(x, z) + 900 * gn(x / 2400, z / 2400)); h += m * (ridge(x, z, 1900, 6, s) * 460 - 60); F.b = m; h += (crater(x, z, 1500, 2, .35, s, 200) + crater(x, z, 330, 3, .25, s, 40)) * .7; return h;
    };
    return (x, z, s) => { // Europa
      F.a = F.b = 0; let h = fb(x, z, 1500, 3, s) * 14 + fb(x, z, 90, 4, s) * 1.1, i = 0; const r = hypot(x, z);
      const chm = sm(.18, .34, gn(x / 1900 + 4.4, z / 1900 + 2) + .85 * bump(x, z, 620, -900, 430) - sm(420, 200, r));
      // çift sırtlar: gürültü düzey eğrileri boyunca
      const line = (dist, w, H) => { const d = dist / w; if (d > 5) return; const p = exp(-(d - 1) * (d - 1) * 3.2) - .75 * exp(-d * d * 7) * .5; h += H * p * (1 - chm * .8); F.a = max(F.a, exp(-d * d * .35)); };
      line(abs(z + 210 + x * .28 + 70 * gn(x / 620, 1.5)), 34, 27); line(abs(x * .8 - z * .55 + 560 + 60 * gn(z / 700, 4.5)), 26, 19);
      for (const [L, k, w, H] of LN) { const n = gd(x / L + k, z / L * .7 - k * 2.3), g = hypot(dX, dZ * .7) / L; if (g > 1e-7 && abs(n) < w * 6 * g) line(abs(n) / max(g, .25 / L), w, H * sm(150, 420, r + (L > 900 ? 0 : 200))); }
      if (chm > 0) { voro(x / 120 + .3 * gn(x / 90, z / 90), z / 120 + .4, 5); const t = V.id, up = RV[t]; let b = (up * 1.4 - .25) * 20 + (V.x * (RV[(t + 3) & 1023] - .5) + V.z * (RV[(t + 9) & 1023] - .5)) * 44; b = up > .22 ? b * sm(.015, .06, V.e) : -5 + fb(x, z, 18, 3, s) * 3; h += chm * (b - 6); F.b = chm * (up > .22 ? sm(.05, .02, V.e) + .15 : 1); }
      const m = sm(3000, 6000, r + 900 * gn(x / 2600, z / 2600)); h += m * ridge(x, z, 2600, 5, s) * 230; return h + (crater(x, z, 1500, 2, .2, s, 200) + fb(x, z, 8, 2, s) * .08);
    };
  },
  dunes(id, rel) {
    return (x, z, s) => {
      F.a = F.b = 0; const r = hypot(x, z); let h = 5 + fb(x, z, 1200, 3, s) * 9 + fb(x, z, 60, 3, s) * .5;
      const lk = min(1.25, 1.2 * bump(x, z, -150, -420, 270) + 1.0 * bump(x, z, -760, -520, 420) + sm(.32, .6, gn(x / 2700 + 8.2, z / 2700 + 3)) * sm(500, 1100, r)), shore = sm(.5, .12, lk + .12 * gn(x / 70, z / 70));
      // uzun doğrusal kumullar
      const q = (z + x * .22 + 60 * gn(x / 900, z / 420) + 14 * gn(x / 150, z / 90)) / 330 + .47, f = q - floor(q), w = f < .62 ? f / .62 : (1 - f) / .38, amp = (.65 + .5 * gn(x / 1400, q * .7)) * shore; const d = w * w * (3 - 2 * w); h += d * rel * .5 * amp * sm(40, 160, r + d * 100); F.a = amp * sm(.1, .5, w);
      if (s < 12) { const q2 = (x * .5 + z * .9) / 13 + gn(x / 45, z / 45); h += (1 - abs(sin(q2 * 3.14))) * .45 * d * amp; }
      const m = sm(.18, .5, gn(x / 3600 + 5.1, z / 3600 - 2) + .9 * bump(x, z, 900, -1500, 620) + .7 * bump(x, z, -500, -1900, 600) - sm(800, 300, r)); if (m > 0) h += m * (ridge(x, z, 900, 6, s) * rel * 3.1); F.b = m;
      return h - lk * 24;
    };
  },
  lava(id, rel) {
    return (x, z, s) => {
      F.a = F.b = 0; const r = hypot(x, z); let h = 2 + fb(x, z, 420, 4, s) * 11 + (ridge(x, z, 46, 4, s) - .45) * 3.4;
      const wz = z + 90 * gn(x / 260, z / 260) + 34 * gn(x / 70, z / 70), sea = sm(-190, -330, wz) * sm(-3400, -2300, wz) * (1 - .8 * bump(x, z, 420, -760, 200)) * (1 - .9 * bump(x, z, -520, -1250, 230)); h -= sea * 26;
      const riv = abs(gn(x / 760 + 2.2, z / 760 + 9.4)) * 760 * .5; h = mix(h, -13, sm(24, 9, riv) * sm(90, 190, r));
      voro(x / 13, z / 13, 2); if (s < 4) h += (RV[V.id] - .4) * .9 * sm(0, .12, V.e);
      const m = sm(1500, 4300, r + 600 * gn(x / 1700, z / 1700)) * (1 - sea * .9); if (m > 0) h += m * (alp(x, z, 1900, 9, s) - .2) * rel * 5.2;
      // koniler
      const cone = (cx, cz, R, H) => { const d = hypot(x - cx, z - cz) / R * (1 + .08 * gn(x / 120, z / 120)); if (d < 3.2) { const c = exp(-d * 1.5) * 1.3; h = max(h, h + H * (c > .85 ? .85 - (c - .85) * 1.6 : c - .01)); F.b = max(F.b, sm(1.2, .1, d)); } };
      cone(420, -900, 250, 260); cone(-1500, -2600, 700, 900); F.a = m; return h;
    };
  },
  alien(id, rel) {
    return (x, z, s) => {
      F.a = F.b = 0; const r = hypot(x, z); let h = 9 + fb(x, z, 560, 4, s, .45) * 14 + fb(x, z, 40, 3, s) * .7;
      const sea = sm(-60, 420, -z * .8 - x * .75 - 120 + 150 * gn(x / 420, z / 420)) * sm(7000, 4600, r) ; h -= sea * 30;
      // kule kayalıklar (denizden yükselen)
      const g = 620, wx = x + 34 * gn(x / 90, z / 90), wz = z + 34 * gn(x / 90 + 7, z / 90), ix = floor(x / g), iz = floor(z / g); let k = 0;
      const tow = (cx, cz, R, H) => { const d = hypot(wx - cx, wz - cz) / R; if (d < 2) k = max(k, H * (sm(1, .52, d) * .82 + .18 * sm(.6, 0, d) + .14 * sm(2, .8, d))); };
      tow(-260, -640, 95, 210); tow(-470, -900, 120, 290); tow(-120, -1050, 80, 170); tow(330, -720, 130, 180);
      for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) { const c = H2(ix + i, iz + j, 5); if (RV[c] > .42) continue; const cx = (ix + i + .25 + .5 * RV[(c + 5) & 1023]) * g, cz = (iz + j + .25 + .5 * RV[(c + 9) & 1023]) * g; if (cx * cx + cz * cz < 4e5) continue; tow(cx, cz, 60 + 110 * RV[(c + 3) & 1023], rel * (.45 + .8 * RV[(c + 17) & 1023])); }
      if (k > 0) { F.b = sm(8, 40, k); h += k * (.86 + .3 * ridge(x, z, 110, 4, s)); if (s < 16) h += (terrace(k / 40, 1, .28) * 40 - k) * .35 * F.b; }
      const m = sm(1500, 4200, r + 600 * gn(x / 1700, z / 1700)) * (1 - sea * .85); if (m > 0) { h += m * max(0, alp(x, z, 2400, 9, s) - .2) * rel * 4.2; }
      F.a = sm(-.15, .25, fb(x, z, 260, 3, s) + .12) * (1 - F.b); F.b = max(F.b, m); return h;
    };
  },
};
const LN = [[1700, 3.3, 30, 24], [820, 7.7, 13, 8], [430, 1.9, 5, 2.6]];

export function createHeight(body) {
  reseed(seedOf(body.id)); const S = body.surface, raw = (B[S.biome] || B.cratered)(body.id, S.relief), lv = S.liquid ? S.liquid.level : -1e9;
  let h0 = raw(0, 0, 0); h0 = max(h0, lv + 4);
  const calm = S.liquid ? 50 : 26, out = calm + 70;
  // Doğuş alanı yumuşak, kuru ve güvenli
  return (x, z, s) => { const h = raw(x, z, s), r2 = x * x + z * z; if (r2 > out * out) return h; const f = sm(calm * .6, out, sqrt(r2)); if (S.biome === 'dunes') F.a *= f; return h0 + (h - h0) * (.16 + .84 * f); };
}
