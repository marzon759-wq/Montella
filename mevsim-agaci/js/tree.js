// The giant endless trunk: sculpted bark (smooth relief + tiled procedural bark texture), moss carpets, lianas and
// a small world of houses and creatures (tree-parts.js). The trunk repeats after five seasons = 35 unique segments.
// Segments are built ahead of time in small slices, so recycling one only swaps geometry pointers.
import * as THREE from 'three';
import { TAU, SEASONS, SEASON_H, ARENA_AT, clamp, lerp, makeRng, seasonBlend } from './config.js';
import { toyMaterial, noise } from './kit.js';
import { B, C, STYLE, SCENES, createShapes, createWorld, makePen, bakeDeco, sectorIndex, faceCamera, enc, mixHex } from './tree-parts.js';

const SEG_H = 10, PER_SEASON = SEASON_H / SEG_H, LOOP = PER_SEASON * SEASONS.length, SLOTS = 5;
const ARENA_SEG = Math.floor(ARENA_AT / SEG_H);      // the arena starts at the bottom of this segment
const COLS = 90, ROWS = 28, R0 = 2.9;
const TILE_V = 5, TILES = 3, SWIRL = 3 / 7;          // texture: 3 tiles round, 5 units high, twist per 10 units in tiles
const smooth = THREE.MathUtils.smoothstep;

// ---------- bark texture: elongated plates with deep flowing grooves. rgb = colour factor, a = height ----------
function barkTexture() {
  const N = 512, h = new Float32Array(N * N), CX = 7, CY = 2, rng = makeRng(77);
  const cells = Array.from({ length: CX * CY }, () => [rng() * 0.7 + 0.15, rng(), rng()]);
  const grid = Array.from({ length: 64 * 64 }, () => rng() * 2 - 1);
  const pn = (x, y, px, py) => {                      // periodic value noise
    const X = Math.floor(x), Y = Math.floor(y), u = x - X, v = y - Y, a = u * u * (3 - 2 * u), b = v * v * (3 - 2 * v);
    const g = (i, j) => grid[(((j % py) + py) % py) * 64 + ((i % px) + px) % px];
    return lerp(lerp(g(X, Y), g(X + 1, Y), a), lerp(g(X, Y + 1), g(X + 1, Y + 1), a), b);
  };
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) {
    const u = i / N, v = j / N;
    const x = u * CX + pn(u * 7, v * 5, 7, 5) * 0.38 + pn(u * 21, v * 13, 21, 13) * 0.1, y = v * CY + pn(u * 9, v * 6, 9, 6) * 0.2;
    const X = Math.floor(x), Y = Math.floor(y);
    let f1 = 9, f2 = 9, tone = 0;
    for (let a = -1; a <= 1; a++) for (let b = -1; b <= 1; b++) {
      const cx = X + a, cy = Y + b, c = cells[(((cy % CY) + CY) % CY) * CX + ((cx % CX) + CX) % CX];
      const dx = cx + c[0] - x, dy = (cy + c[1] - y) * 0.62, d = Math.sqrt(dx * dx + dy * dy);
      if (d < f1) { f2 = f1; f1 = d; tone = c[2]; } else if (d < f2) f2 = d;
    }
    const plate = 1 - (1 - Math.min(1, (f2 - f1) / 0.5)) ** 2.4, fibre = pn(u * 60, v * 9, 60, 9) * 0.6 + pn(u * 30, v * 4, 30, 4) * 0.4;
    h[j * N + i] = clamp(plate * (0.8 + tone * 0.12) + fibre * 0.075 * plate + pn(u * 40, v * 40, 40, 40) * 0.03, 0, 1);
  }
  const col = new Uint8Array(N * N * 4), nor = new Uint8Array(N * N * 4), at = (i, j) => h[((j + N) % N) * N + (i + N) % N];
  const kx = 0.3 * N / (TAU * 3.1 / TILES) / 2, ky = 0.3 * N / TILE_V / 2;
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) {
    const q = (j * N + i) * 4, v = h[j * N + i], nx = (at(i - 1, j) - at(i + 1, j)) * kx, ny = (at(i, j - 1) - at(i, j + 1)) * ky, l = 1 / Math.hypot(nx, ny, 1);
    const s = 0.34 + 0.66 * smooth(v, 0.02, 0.8);
    col[q] = 255 * Math.min(1, s * 1.02); col[q + 1] = 255 * s * (0.94 + 0.05 * v); col[q + 2] = 255 * s * (0.97 - 0.08 * v); col[q + 3] = v * 255;
    nor[q] = (nx * l * 0.5 + 0.5) * 255; nor[q + 1] = (ny * l * 0.5 + 0.5) * 255; nor[q + 2] = (l * 0.5 + 0.5) * 255; nor[q + 3] = 255;
  }
  const M = 64, low = new Float32Array(M * M), k = N / M;   // blurred heights for the mesh relief
  for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) low[Math.floor(j / k) * M + Math.floor(i / k)] += h[j * N + i] / (k * k);
  const tex = (data, srgb) => {
    const t = new THREE.DataTexture(data, N, N, THREE.RGBAFormat);
    t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter;
    t.generateMipmaps = true; t.anisotropy = 4; if (srgb) t.colorSpace = THREE.SRGBColorSpace; t.needsUpdate = true;
    return t;
  };
  const height = (u, v) => {
    const x = u * M - 0.5, y = v * M - 0.5, X = Math.floor(x), Y = Math.floor(y), g = (i, j) => low[(((j % M) + M) % M) * M + ((i % M) + M) % M];
    return lerp(lerp(g(X, Y), g(X + 1, Y), x - X), lerp(g(X, Y + 1), g(X + 1, Y + 1), x - X), y - Y);
  };
  return { map: tex(col, true), normalMap: tex(nor, false), height };
}

// ---------- bark mesh ----------
const MOSS_AMOUNT = { bahar: 0.46, yaz: 0.55, sonbahar: 0.42, kis: 0.6, yildiz: 0.34 };
const wrapDist = (a) => a - TAU * Math.round(a / TAU);
const uvOf = (th, y) => [th / TAU * TILES - y / SEG_H * SWIRL, y / TILE_V];
// Broad swells that flow round with the texture; the same function everywhere, so segments join
const flute = (th, y) => { const a = th - y / SEG_H * SWIRL * TAU / TILES; return 0.055 * Math.sin(a * 5) + 0.035 * Math.sin(a * 8 + 1.3) + 0.03 * Math.sin(a * 3 + y * TAU / 35); };
function bump(list, th, y) {                          // burls, rings and scars, fading out at the segment borders
  let r = 0;
  for (const f of list) {
    const x = wrapDist(th - f.th) * 3, d = Math.hypot(x, (y - f.y) / f.tall) / f.r;
    if (d < 1.6) r += f.scar ? 0.09 * Math.exp(-((d - 0.8) ** 2) * 14) - 0.12 * Math.exp(-d * d * 5) : 0.17 * Math.exp(-d * d * 2.2) + 0.02 * Math.cos(d * 14) * Math.exp(-d * d * 2);
  }
  return r;
}
function barkGeometry(n, pos, nor, uv, col, moss, cols, rows, sphere) {
  const g = new THREE.BufferGeometry(), idx = new Uint16Array(cols * rows * 6);
  let q = 0;
  for (let j = 0; j < rows; j++) for (let i = 0; i < cols; i++) { const a = j * (cols + 1) + i, b = a + cols + 1; idx.set([a, a + 1, b + 1, a, b + 1, b], q); q += 6; }
  g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('normal', new THREE.BufferAttribute(nor, 3)); g.setAttribute('uv', new THREE.BufferAttribute(uv, 2));
  g.setAttribute('color', new THREE.BufferAttribute(col, 4, true)); g.setAttribute('moss', new THREE.BufferAttribute(moss, 4, true));
  sectorIndex(g, idx, idx.length, pos); g.boundingSphere = sphere;
  return g;
}
// Bark stays calmer than the platforms: less saturated, a bit brighter to make up for the dark grooves
const calm = (c) => { const l = c.r * 0.3 + c.g * 0.6 + c.b * 0.1; c.r = lerp(c.r, l, 0.3) * 1.4; c.g = lerp(c.g, l, 0.3) * 1.4; c.b = lerp(c.b, l, 0.3) * 1.4; return c; };
const ca = new THREE.Color(), cm = new THREE.Color();
function* buildBark(tex, index, feats, taken) {
  const n = (COLS + 1) * (ROWS + 1), pos = new Float32Array(n * 3), nor = new Float32Array(n * 3), uv = new Float32Array(n * 2), col = new Uint8Array(n * 4), moss = new Uint8Array(n * 4);
  const macro = (th, y) => flute(th, y + index * SEG_H) + bump(feats, th, y);
  for (let j = 0, v = 0; j <= ROWS; j++) {
    const y = j / ROWS * SEG_H, wy = y + index * SEG_H, { a, b, t } = seasonBlend(wy);
    ca.copy(C(a.bark)).lerp(C(b.bark), t); calm(ca);
    cm.copy(C(mixHex(...STYLE[a.id].moss, 0.6))).lerp(C(mixHex(...STYLE[b.id].moss, 0.6)), t);
    const amount = lerp(MOSS_AMOUNT[a.id], MOSS_AMOUNT[b.id], t), vein = (a.id === 'yildiz' ? 1 - t : 0) + (b.id === 'yildiz' ? t : 0);
    for (let i = 0; i <= COLS; i++, v++) {
      const th = (i % COLS) / COLS * TAU, [tu, tv] = uvOf(i / COLS * TAU, wy), m = macro(th, y), h = tex.height(tu, tv), r = Math.min(3.34, R0 + m + (h - 0.4) * 0.36);
      const dt = (macro(th + 0.03, y) - m) / 0.03 / 3, dy = (macro(th, y + 0.08) - m) / 0.08, s = Math.sin(th), c = Math.cos(th), l = 1 / Math.hypot(1, dt, dy);
      pos[v * 3] = s * r; pos[v * 3 + 1] = y; pos[v * 3 + 2] = c * r;
      nor[v * 3] = (s - c * dt) * l; nor[v * 3 + 1] = -dy * l; nor[v * 3 + 2] = (c + s * dt) * l;
      uv[v * 2] = tu; uv[v * 2 + 1] = tv;
      let ao = 1;                                     // contact shade round the houses
      for (const q of taken) { if (q.r < 0.4) continue; const x = wrapDist(th - q.th) * 3.2, z = y - q.y, d = (x * x + z * z) / (q.r * q.r); if (d < 3) ao -= 0.42 * Math.exp(-d * 1.4); }
      const patch = 0.92 + 0.16 * noise(s * 1.3 + 9, wy * 0.35, c * 1.3) + m * 0.7, k = Math.max(0.4, ao) * patch;
      col[v * 4] = enc(ca.r * k); col[v * 4 + 1] = enc(ca.g * k); col[v * 4 + 2] = enc(ca.b * k);
      col[v * 4 + 3] = 255 * vein * clamp(0.5 + noise(s * 2, wy * 0.4, c * 2) * 1.4, 0, 1);
      const mk = amount + 0.5 * noise(s * 2.2, wy * 0.45 + 40, c * 2.2) + 0.25 * noise(s * 6, wy * 1.6, c * 6) - dy * 0.5;
      moss[v * 4] = enc(cm.r); moss[v * 4 + 1] = enc(cm.g); moss[v * 4 + 2] = enc(cm.b); moss[v * 4 + 3] = 255 * clamp(mk, 0, 1);
    }
    if (j % 4 === 3) yield;
  }
  return barkGeometry(n, pos, nor, uv, col, moss, COLS, ROWS, new THREE.Sphere(new THREE.Vector3(0, SEG_H / 2, 0), 6));
}

// ---------- one segment ----------
const VINES = [[0.4, 23, 0.075], [2.9, -12, 0.05]];   // start angle, turns per loop, thickness
const vineAt = ([th0, turns], y) => ({ th: th0 + turns * TAU / (LOOP * SEG_H) * y, dy: 0.3 * Math.sin(y * TAU / 5 + th0) });
function* buildSegment(S, tex, index) {
  const rng = makeRng(index * 7919 + 13), W = createWorld(rng), { R, pick } = W, base = index * SEG_H, part = index % PER_SEASON;
  const season = (y) => { const { a, b, t } = seasonBlend(base + y); return rng() < t ? b.id : a.id; };
  const pen = (th, y) => makePen(S, { th, y, r: 3.0 }), home = SEASONS[Math.floor(index / PER_SEASON)].id;
  const taken = [], arena = part === ARENA_SEG, top = part === ARENA_SEG + 1;
  const free = (th, y, r) => taken.every((t) => { const x = wrapDist(th - t.th) * 3.2, z = y - t.y, s = r + t.r; return x * x + z * z > s * s; });
  if (arena || top) {
    const A = W.arena, end = arena ? SEG_H : 2.95;
    A.ring(pen, home, arena ? 0.25 : 3.0); yield;
    for (let i = 0; i < 6; i++) {
      const th = i / 6 * TAU + TAU / 12, bay = i / 6 * TAU;
      A.column(pen, home, th, arena ? 0.75 : 0, end); yield;
      if (arena) { A.torch(pen, home, th, 4.3); A.torch(pen, home, th, 8.6); if (i % 2) { A.banner(pen, home, bay, 6.1, 2.9); W.lantern(pen(bay, 8), home, 0, 0.6, 0.35); W.garland(pen(bay, 9), home, -1.3, 0.3, 1.3, 0.3, 0.3, 'flag', 0.35); } else { A.throne(pen, home, bay, 1.9); yield; A.banner(pen, home, bay, 8.9, 1.9); } } else { A.torch(pen, home, th, 1.7); W.garland(pen(bay, 2), home, -1.3, 0.35, 1.3, 0.35, 0.3, 'bulb', 0.4); }
      yield;
    }
  }
  const low = top ? 3.7 : 0;
  if (!arena) {
    // lianas: periodic over the whole loop, so they join from segment to segment
    for (const v of VINES) {
      const start = vineAt(v, base + low), k = pen(start.th, 0), pts = [], thick = v[2];
      for (let i = 0; i <= 14; i++) { const y = lerp(low, SEG_H, i / 14), q = vineAt(v, base + y); pts.push([(q.th - start.th) * 3.25, y + q.dy, 0.34]); taken.push({ th: q.th, y, r: 0.13 }); }
      const st = STYLE[season(5)], stem = mixHex(st.leaf[2], '#5a3a20', 0.55);
      k.tube(pts, thick, mixHex(stem, '#000000', 0.25), mixHex(stem, '#ffffff', 0.1), { seg: 42, sides: 7 }); yield;
      const step = { bahar: 0.36, yaz: 0.2, sonbahar: 0.28, kis: 0.5, yildiz: 0.36 };
      for (let y = low; y < SEG_H;) {
        const s = season(y), q = vineAt(v, base + y), x = (q.th - start.th) * 3.25, side = rng() < 0.5 ? 1 : -1;
        W.leaf(k, x, y + q.dy + side * 0.04, 0.4, R(0.3, 0.46), side > 0 ? R(2, 4.2) : R(-1, 1), pick(STYLE[s].leaf), 0.12);
        if (rng() < 0.22) { if (s === 'kis') k('moss', x, y + q.dy + 0.08, 0.36, [0.16, 0.05, 0.08], '#c3d9f2', '#ffffff'); else W.bloom(k, x, y + q.dy, 0.46, R(0.09, 0.14), pick(STYLE[s].bloom), '#ffd46a', s === 'yildiz' ? 0.7 : 0); }
        y += step[s] * R(0.6, 1.1) * (thick < 0.06 ? 1.2 : 0.75);
      }
      yield;
    }
  }
  // scenes: consecutive segments walk through the season's lists, so everything shows up before it repeats
  const scatter = function* (count, r, group, scale) {
    for (let i = 0; i < count; i++) for (let t = 0; t < 40; t++) {
      const th = (i + rng() * 0.8 + 0.1) / count * TAU + t * 0.61, y = R(Math.max(r, low + r), SEG_H - r);
      if (!free(th, y, r)) continue;
      const s = season(y), list = SCENES[s][group], name = list[(i + part * count) % list.length];
      taken.push({ th, y, r });
      const q = scale * R(0.94, 1.06);
      W.P[name](makePen(S, { th, y, r: 3.0 }, new THREE.Matrix4().makeScale(q, q, Math.min(q, 1.03))), s);
      yield; break;
    }
  };
  if (!arena) {
    yield* scatter(top ? 3 : 5, 1.18, 0, 1.24);
    yield* scatter(top ? 3 : 5, 0.76, 1, 1.12);
    yield* scatter(top ? 3 : 5, 0.52, 2, 0.95);
  }
  const feats = [];
  for (let i = 0; i < (arena ? 5 : 9); i++) for (let t = 0; t < 12; t++) {
    const th = rng() * TAU, y = R(1.3, SEG_H - 1.3), r = R(0.45, 0.75);
    if (!free(th, y, r * 0.7)) continue;
    feats.push({ th, y, r, tall: R(0.8, 1.5), scar: rng() < 0.35 }); taken.push({ th, y, r: 0.35 });
    const s = season(y), k = pen(th, y);
    if (rng() < 0.7) for (let q = 0; q < 4; q++) k('moss', R(-0.4, 0.4), r * 0.55 + R(-0.12, 0.12), 0.1, [R(0.14, 0.28), R(0.07, 0.13), 0.1], ...STYLE[s].moss);
    break;
  }
  yield;
  const deco = bakeDeco(SEG_H / 2, 6.6);
  yield;
  return { ...deco, bark: yield* buildBark(tex, index, feats, taken) };
}

// ---------- ground ----------
const POND = { th: -0.72, r: 7.3, y: -2.02 };
function groundY(th, r) {
  const y = -1.5 - 0.022 * (r - 3) ** 2 + (r > 4 ? 0.1 * noise(Math.sin(th) * r * 0.5, 0, Math.cos(th) * r * 0.5) : 0);
  const d = Math.hypot(Math.sin(th) * r - Math.sin(POND.th) * POND.r, Math.cos(th) * r - Math.cos(POND.th) * POND.r);
  return lerp(POND.y - 0.12, y, smooth(d, 1.35, 2.3));
}
const PATH_TH = 0.5, pathAt = (r) => PATH_TH - 0.1 * Math.sin((r - 3.4) * 0.45);
function buildGround(S, tex) {
  const rng = makeRng(4242), W = createWorld(rng), { R, pick } = W, s = 'bahar', bark = SEASONS[0].bark;
  const on = (th, r, dy = 0) => makePen(S, { th, y: groundY(th, r) + dy, r, max: 99, bend: r });
  // hill, painted per vertex
  const world = makePen(S, { th: 0, y: 0, r: 0, max: 99, bend: 1 }), v0 = B.v, NU = 96, NV = 26, rad = (v) => 2.7 + 24 * (1 - v) ** 1.9;
  world.sheet(NU, NV, (u, v) => { const r = rad(v), th = u * TAU; return [th, groundY(th, r), r]; }, '#ffffff');
  const g1 = C('#5f9a3c'), g2 = C('#9ccc5c'), dirt = C('#b98e62'), c = new THREE.Color();
  for (let i = v0; i < B.v; i++) {
    const x = B.pos[i * 3], z = B.pos[i * 3 + 2], r = Math.hypot(x, z), th = Math.atan2(x, z);
    c.copy(g1).lerp(g2, clamp(0.5 + 0.6 * noise(x * 0.45, 3, z * 0.45) + 0.25 * noise(x * 1.7, 5, z * 1.7), 0, 1)).multiplyScalar(lerp(0.5, 1, smooth(r, 3, 5.5)));
    c.lerp(dirt, 0.85 * (1 - smooth(Math.abs(wrapDist(th - pathAt(r))) * r, 0.35, 0.8)) * smooth(r, 3, 3.6));
    B.col[i * 4] = enc(c.r); B.col[i * 4 + 1] = enc(c.g); B.col[i * 4 + 2] = enc(c.b);
    const e = 0.15, ny = 1, nx = -(groundY(th, r + e) - groundY(th, r)) / e, l = 127 / Math.hypot(nx, ny);
    B.nor[i * 4] = nx * Math.sin(th) * l; B.nor[i * 4 + 1] = ny * l; B.nor[i * 4 + 2] = nx * Math.cos(th) * l;
  }
  const hill = bakeDeco(-3, 27).deco;                // always drawn whole; the rest only on the camera's side
  // front door in the trunk and neighbours
  const wall = (th, y, r = 3.05) => makePen(S, { th, y, r });
  const d = wall(PATH_TH, -1.45, 3.22); W.doorAt(d.at(0, 0, 0, 1.55), s, 0.27, 0.8, '#b84c68', true); W.lantern(d, s, 0.95, 1.05, 0.3, 0.2);
  W.windowAt(wall(-0.25, -0.35, 3.2), s, 0.24, { kind: 'arch', who: 'bunny', shutters: '#3f8a7c' });
  W.windowAt(wall(2.4, -0.3, 3.2), s, 0.24, { kind: 'round', who: 'mouse' }); W.windowAt(wall(-2.1, -0.3, 3.2), s, 0.24, { kind: 'round' });
  // stepping stones, fence, sign, lamps
  for (let i = 0; i < 12; i++) { const r = 4.1 + i * 0.72; on(pathAt(r) + (i % 2 ? 0.03 : -0.03), r, 0.02)('rock', 0, 0, 0, [R(0.3, 0.4), 0.08, R(0.22, 0.3)], '#8f857c', '#d8cdc0', { r: [0, rng() * 3, 0] }); }
  for (let a = -1.45; a < 2.6; a += 0.066) {
    const r = 8.9, off = wrapDist(a - pathAt(r)); if (Math.abs(off) < 0.13 || a < -0.25) continue;
    const k = on(a, r), post = Math.round(a / 0.066) % 6 === 0;
    k('rbox', 0, 0.36, 0, [post ? 0.16 : 0.11, post ? 0.95 : 0.78, 0.06], '#d8c4b0', '#fffaf2'); k('spike', 0, post ? 0.9 : 0.8, 0, [post ? 0.11 : 0.075, 0.13, 0.04], '#fffaf2');
    for (const y of [0.22, 0.52]) k('box', 0.28, y, -0.05, [0.6, 0.07, 0.04], '#e8d8c6', '#fff6ea');
  }
  const sign = on(PATH_TH + 0.2, 9.4); sign('stick', 0, 0.5, 0, [0.09, 1.1, 0.09], '#6a4a30', '#a87c50'); sign('rbox', 0, 0.95, 0.08, [1.15, 0.5, 0.1], '#a8763c', '#e0b070'); W.leaf(sign, 0.42, 1.12, 0.16, 0.35, 0.9, '#6fae48'); sign('orb', -0.3, 0.92, 0.15, [0.1, 0.13, 0.05], '#a8642a'); sign('dome', -0.3, 0.97, 0.15, [0.13, 0.09, 0.06], '#5a3a20'); for (let i = 0; i < 2; i++) sign('box', 0.08, 1.02 - i * 0.14, 0.14, [0.4, 0.05, 0.01], '#5a3a24');
  W.snail(on(PATH_TH - 0.22, 7.2));
  for (const t of [-0.98, 0.98, 3]) { const k = on(t, 7.2); W.mushroom(k, 0, 0, 0, 3, '#c86a78', '#ffd0b0', 0.2); W.mushroom(k, 0.85, 0, 0.2, 1.5, '#d8906a', '#ffe0b8', 0.2); k.halo(0, 1.1, 0.5, 1.5, '#ffb070', 0.18); W.foliage(k.at(0, 0.05, 0.2), s, 8, 0.7, 0.08, 0.1, 0.35); }
  // pond with stones, lily pads, reeds
  const P = (dx, dz, y) => { const x = Math.sin(POND.th) * POND.r + dx, z = Math.cos(POND.th) * POND.r + dz, r = Math.hypot(x, z); return makePen(S, { th: Math.atan2(x, z), y, r, max: 99, bend: r }); };
  const w = P(0, 0, POND.y); w('dome', 0, 0, 0, [1.75, 0.03, 1.6], '#2f8fb0', '#7fd6e8', { glow: 0.12 });
  for (let i = 0; i < 20; i++) { const a = i / 20 * TAU; P(Math.sin(a) * 1.72, Math.cos(a) * 1.6, POND.y)('rock', 0, 0.02, 0, [R(0.18, 0.32), R(0.12, 0.2), R(0.18, 0.26)], '#837c76', '#cfc6bc', { r: [0, rng() * 3, 0] }); }
  for (const [x, z, q] of [[-0.6, 0.3, 0.32], [0.4, 0.6, 0.26], [0.5, -0.4, 0.3]]) { const k = P(x, z, POND.y + 0.05).anim(8, 0.12, x); k('drum', 0, 0, 0, [q, 0.03, q], '#3f7a34', '#7cb84c'); if (q > 0.27) for (let i = 0; i < 7; i++) k('leaf', 0, 0.05, 0, [0.16, 0.26, 0.2], '#f29dbd', '#fff0f4', { r: [-1.9, i / 7 * TAU, 0, 0] }); }
  const duck = P(-0.1, -0.05, POND.y + 0.12).anim(8, 0.25, 0.2); duck('ball', 0, 0.05, 0, [0.28, 0.17, 0.2], '#f0b030', '#ffe070'); duck('ball', 0.2, 0.3, 0.02, 0.14, '#f8c040', '#ffe88a'); duck('spike', 0.36, 0.28, 0.04, [0.05, 0.12, 0.06], '#f07830', undefined, { r: [0, 0, -Math.PI / 2] }); duck('bead', 0.25, 0.34, 0.13, 0.024, '#22181c'); duck('orb', -0.05, 0.08, 0.16, [0.16, 0.1, 0.06], '#e8a020', '#ffd860');
  for (let i = 0; i < 9; i++) { const a = R(2.2, 4.4), k = P(Math.sin(a) * 1.9, Math.cos(a) * 1.75, POND.y); const h = R(0.7, 1.2); k('rod', 0, h / 2, 0, [0.022, h, 0.022], '#4f7a34', '#86b257', { sway: 0.1 }); k('orb', 0, h, 0, [0.055, 0.16, 0.055], '#6a4020', '#9a6a3c', { sway: 0.1 }); }
  // free roots curling over the ground
  for (let i = 0; i < 8; i++) {
    const th = i / 8 * TAU + 0.12; if (Math.abs(wrapDist(th - PATH_TH)) < 0.3) continue;
    const L = R(3, 4.6), curl = R(-0.5, 0.5), arch = R(0.25, 0.6), pts = [];
    for (let j = 0; j <= 9; j++) { const t = j / 9, r = 3.4 + L * t, a = th + curl * t * t; pts.push([a, groundY(a, r) + 0.12 + arch * Math.sin(t * Math.PI * 2.2) * (t > 0.45 ? 1 : 0.5) * (1 - t * 0.6) + (1 - t) ** 3 * 0.6, r]); }
    // in a bend=1 frame x is an angle, so shape the tube by hand
    const n = 26, m = 9, cv = new THREE.CatmullRomCurve3(pts.map(([a, y, r]) => new THREE.Vector3(Math.sin(a) * r, y, Math.cos(a) * r))), q = new THREE.Vector3(), dir = new THREE.Vector3(), X = new THREE.Vector3(), Y = new THREE.Vector3();
    const g = makePen(S, { th: 0, y: 0, r: 0, max: 99, bend: 1 }), start = B.v;
    g.sheet(m, n, () => [0, 0, 0], mixHex(bark, '#000000', 0.25), mixHex(bark, '#ffffff', 0.12));
    for (let j = 0, v = start; j <= n; j++) {
      const t = j / n, w0 = 0.42 * (1 - t) ** 0.8 + 0.03; cv.getPoint(t, q); cv.getTangent(t, dir); X.set(dir.z, 0, -dir.x).normalize(); Y.crossVectors(dir, X).normalize(); if (Y.y < 0) { Y.negate(); }
      for (let e = 0; e <= m; e++, v++) {
        const a = e / m * TAU, bumpy = 1 + 0.13 * Math.sin(a * 4 + t * 9), u = Math.cos(a), h = Math.sin(a);
        B.pos[v * 3] = q.x + (X.x * u + Y.x * h) * w0 * bumpy; B.pos[v * 3 + 1] = q.y + (X.y * u + Y.y * h) * w0 * bumpy; B.pos[v * 3 + 2] = q.z + (X.z * u + Y.z * h) * w0 * bumpy;
        B.nor[v * 4] = (X.x * u + Y.x * h) * 127; B.nor[v * 4 + 1] = (X.y * u + Y.y * h) * 127; B.nor[v * 4 + 2] = (X.z * u + Y.z * h) * 127;
        c.copy(C(bark)).multiplyScalar((0.75 + 0.45 * h) * (0.85 + 0.3 * Math.sin(a * 4 + t * 9))); if (h > 0.6 && noise(t * 6, i, 0) > -0.1) c.lerp(C('#7fb050'), 0.75);
        B.col[v * 4] = enc(c.r); B.col[v * 4 + 1] = enc(c.g); B.col[v * 4 + 2] = enc(c.b);
      }
    }
  }
  // meadow
  const spot = (r0, r1) => { for (;;) { const th = rng() * TAU, r = Math.sqrt(R(r0 * r0, r1 * r1)), dx = Math.sin(th) * r - Math.sin(POND.th) * POND.r, dz = Math.cos(th) * r - Math.cos(POND.th) * POND.r; if (Math.hypot(dx, dz) > 2.1 && Math.abs(wrapDist(th - pathAt(r))) * r > 0.65) return on(th, r); } };
  for (let i = 0; i < 430; i++) { const k = spot(4, 13.5), q = R(0.7, 1.5), col = pick(['#7fb552', '#94c860', '#aad672']); for (let j = -1; j <= 1; j++) k('leaf', j * 0.07, 0, 0, [0.15 * q, 0.42 * q, 0.3], col, '#4f8a34', { r: [R(-0.3, 0.3), R(-0.6, 0.6), Math.PI - j * 0.35], sway: 0.12, ph: rng() }); }
  for (let i = 0; i < 90; i++) { const k = spot(4.2, 12.5), h = R(0.25, 0.5), q = R(0.12, 0.2), col = pick(['#f29dbd', '#ffffff', '#f6c64e', '#c79af0', '#f77f8f', '#8fc4ff']), r = [-0.7, R(-0.6, 0.6), 0]; k('rod', 0, h / 2, 0, [0.016, h, 0.016], '#4f8a34', '#86bf52'); k('flower', 0, h, 0, q, col, undefined, { r }); k('bead', 0, h + q * 0.1, q * 0.12, q * 0.3, col === '#f6c64e' ? '#a8642a' : '#ffd76a'); }
  for (let i = 0; i < 16; i++) { const k = spot(4, 10), q = R(0.6, 1.2); W.mushroom(k, 0, 0, 0, q, pick(['#c86a78', '#c88a50']), '#ffe4cc'); spot(4, 12)('rock', 0, 0.04, 0, [R(0.15, 0.4), R(0.1, 0.26), R(0.15, 0.3)], '#837c76', '#c8c0b8'); }
  const deco = bakeDeco(-3, 27);

  // flared foot of the trunk: buttress roots grow out of the same bark
  const cols = 150, rows = 18, n = (cols + 1) * (rows + 1), pos = new Float32Array(n * 3), uv = new Float32Array(n * 2), col = new Uint8Array(n * 4), moss = new Uint8Array(n * 4);
  for (let j = 0, v = 0; j <= rows; j++) for (let i = 0; i <= cols; i++, v++) {
    const t = 1 - j / rows, th = (i % cols) / cols * TAU, gate = smooth(Math.abs(wrapDist(th - PATH_TH)), 0.25, 0.5) * smooth(Math.abs(wrapDist(th + 0.25)), 0.1, 0.25);
    const lobe = (0.5 + 0.5 * Math.cos(th * 9 + 1.9 + noise(Math.sin(th) * 2, 7, Math.cos(th) * 2))) ** 2.5 * gate, y0 = j === rows ? 0.12 : -1.95 * t, [tu, tv] = uvOf(i / cols * TAU, y0 - lobe * t * t * 2);
    const r = R0 + flute(th, y0) + (tex.height(tu, tv) - 0.4) * 0.36 + 0.22 * t * t + lobe * 2.7 * t ** 2.4 - (j === rows ? 0.05 : 0);   // the top row tucks under the first segment
    pos[v * 3] = Math.sin(th) * r; pos[v * 3 + 1] = y0 + lobe * 0.35 * t * (1 - t) * 2; pos[v * 3 + 2] = Math.cos(th) * r; uv[v * 2] = tu; uv[v * 2 + 1] = tv;
    const k = lerp(1, 0.7, t * (1 - lobe)); calm(c.copy(C(bark))); col[v * 4] = enc(c.r * k); col[v * 4 + 1] = enc(c.g * k); col[v * 4 + 2] = enc(c.b * k);
    c.copy(C(mixHex(...STYLE.bahar.moss, 0.6))); moss[v * 4] = enc(c.r); moss[v * 4 + 1] = enc(c.g); moss[v * 4 + 2] = enc(c.b); moss[v * 4 + 3] = 255 * clamp(0.5 + 0.25 * t + 0.6 * noise(Math.sin(th) * 2.2, y0 * 0.45 + 40, Math.cos(th) * 2.2), 0, 1);
  }
  const g = barkGeometry(n, pos, new Float32Array(n * 3), uv, col, moss, cols, rows, new THREE.Sphere(new THREE.Vector3(0, -1, 0), 8));
  g.computeVertexNormals();
  const N = g.attributes.normal;
  for (let j = 0; j <= rows; j++) { const a = j * (cols + 1), b = a + cols, x = N.getX(a) + N.getX(b), y = N.getY(a) + N.getY(b), z = N.getZ(a) + N.getZ(b), l = 1 / Math.hypot(x, y, z); N.setXYZ(a, x * l, y * l, z * l); N.setXYZ(b, x * l, y * l, z * l); }
  for (let i = 0; i <= cols; i++) { const a = rows * (cols + 1) + i, th = i / cols * TAU, m = flute(th, 0), dt = (flute(th + 0.03, 0) - m) / 0.09, l = 1 / Math.hypot(1, dt); N.setXYZ(a, (Math.sin(th) - Math.cos(th) * dt) * l, 0, (Math.cos(th) + Math.sin(th) * dt) * l); }
  return { ...deco, bark: g, hill };
}

// ---------- materials ----------
const ANIM_GLSL = /* glsl */`
attribute vec4 fx, piv;      // fx: amplitude, glow, phase, kind of movement (ANIM in tree-parts.js); piv: pivot in 1/1000
uniform float uTime;
vec3 rotAx(vec3 v, vec3 n, float a){ float c = cos(a); return v * c + cross(n, v) * sin(a) + n * dot(n, v) * (1.0 - c); }
vec3 animate(vec3 p, inout vec3 n){
  float amp = fx.x / 255.0, ph = fx.z / 255.0 * 6.2832; int k = int(fx.w + 0.5);
  if (k == 0) return p + vec3(p.z, 0.0, -p.x) / max(1.0, length(p.xz)) * (0.14 * amp * sin(uTime * 1.6 + ph + p.y * 0.6));
  vec3 c = piv.xyz * 0.001, ax = normalize(vec3(c.x, 0.0, c.z) + 1e-5), tg = vec3(ax.z, 0.0, -ax.x), q = p - c;
  if (k == 1 || k == 2 || k == 6) {
    float a = k == 1 ? -uTime * amp * 6.0 : k == 2 ? sin(uTime * (amp > 0.5 ? 5.0 : 1.8) + ph) * amp * 0.6 : uTime * 0.8 + ph;
    if (k == 6) q += tg * amp * 0.6;
    n = rotAx(n, ax, a); return c + rotAx(q, ax, a);
  }
  if (k == 3) { float s = 1.0 + 0.14 * amp * sin(uTime * (amp > 0.9 ? 9.0 : 1.7) + ph); return c + q * vec3(2.0 - s, s, 2.0 - s); }
  if (k == 4) { float t = fract(uTime * 0.22 + ph / 6.2832); return c + q * smoothstep(0.0, 0.2, t) * (0.45 + t) * smoothstep(1.0, 0.7, t) + vec3(0.0, t * amp * 2.4, 0.0) + tg * sin(t * 5.0 + ph) * 0.12; }
  if (k == 5) { float a = sin(uTime * 0.25 + ph) * amp * 0.3, s = sin(a), d = cos(a); mat3 m = mat3(d, 0.0, -s, 0.0, 1.0, 0.0, s, 0.0, d); n = m * n; return m * p; }
  if (k == 7) { float t = fract(uTime * 0.55 + ph / 6.2832); return c + q * smoothstep(0.0, 0.15, t) * smoothstep(1.0, 0.85, t) - vec3(0.0, t * t * amp * 4.0, 0.0); }
  return p + vec3(0.0, sin(uTime * 1.8 + ph) * amp * 0.16, 0.0);
}`;
function makeMaterials(uTime, tex) {
  const deco = toyMaterial({ roughness: 0.68, rim: 0.3 }), rimPatch = deco.onBeforeCompile;
  deco.onBeforeCompile = (sh) => {
    rimPatch(sh); sh.uniforms.uTime = uTime;
    sh.vertexShader = sh.vertexShader
      .replace('#include <common>', `#include <common>\n${ANIM_GLSL}\nvarying float vGlow; varying vec3 vObj;`)
      .replace('#include <color_vertex>', '#include <color_vertex>\nvColor = vec4(color.rgb * color.rgb, 1.0); vGlow = fx.y / 255.0; vObj = position;\nif (vGlow > 0.5) vColor.rgb *= 0.94 + 0.06 * sin(uTime * 3.0 + position.y * 4.0 + position.x * 3.0);')
      .replace('#include <beginnormal_vertex>', '#include <beginnormal_vertex>\nvec3 moved = animate(position, objectNormal);')
      .replace('#include <begin_vertex>', 'vec3 transformed = moved;');
    sh.fragmentShader = sh.fragmentShader
      .replace('#include <common>', `#include <common>
        varying float vGlow; varying vec3 vObj;
        float h3(vec3 p){ return fract(sin(dot(p, vec3(12.9898, 78.233, 37.719))) * 43758.5453); }
        float grain(vec3 p){ vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
          return mix(mix(mix(h3(i), h3(i + vec3(1,0,0)), f.x), mix(h3(i + vec3(0,1,0)), h3(i + vec3(1,1,0)), f.x), f.y), mix(mix(h3(i + vec3(0,0,1)), h3(i + vec3(1,0,1)), f.x), mix(h3(i + vec3(0,1,1)), h3(i + vec3(1,1,1)), f.x), f.y), f.z); }`)
      .replace('#include <color_fragment>', '#include <color_fragment>\ndiffuseColor.rgb *= 0.86 + 0.28 * grain(vObj * vec3(11.0, 5.0, 11.0));')   // hand-painted mottling
      .replace('#include <opaque_fragment>', 'outgoingLight = mix(outgoingLight, vColor.rgb * 1.4, vGlow);\n#include <opaque_fragment>');
  };
  deco.customProgramCacheKey = () => 'tree-deco';
  const depth = new THREE.MeshDepthMaterial({ depthPacking: THREE.RGBADepthPacking });
  depth.onBeforeCompile = (sh) => {
    sh.uniforms.uTime = uTime;
    sh.vertexShader = sh.vertexShader.replace('#include <common>', `#include <common>\n${ANIM_GLSL}`).replace('#include <begin_vertex>', 'vec3 nn = vec3(0.0); vec3 transformed = animate(position, nn);');
  };
  const bark = toyMaterial({ roughness: 0.9, rim: 0.22, map: tex.map, normalMap: tex.normalMap, normalScale: new THREE.Vector2(0.95, 0.95) }), barkRim = bark.onBeforeCompile;
  bark.onBeforeCompile = (sh) => {
    barkRim(sh); sh.uniforms.uTime = uTime;
    sh.vertexShader = sh.vertexShader
      .replace('#include <common>', '#include <common>\nattribute vec4 moss; varying vec4 vMoss; varying float vVein;')
      .replace('#include <color_vertex>', '#include <color_vertex>\nvVein = color.a; vColor = vec4(color.rgb * color.rgb, 1.0); vMoss = vec4(moss.rgb * moss.rgb, moss.a);');
    sh.fragmentShader = sh.fragmentShader
      .replace('#include <common>', '#include <common>\nvarying vec4 vMoss; varying float vVein; uniform float uTime;')
      .replace('#include <color_fragment>', `#include <color_fragment>
        float bh = sampledDiffuseColor.a, fine = texture2D(map, vMapUv * vec2(5.0, 4.0)).a;
        float carpet = smoothstep(0.62, 0.74, vMoss.a + (bh - 0.5) * 0.22 + (fine - 0.6) * 0.22);
        diffuseColor.rgb = mix(diffuseColor.rgb, vMoss.rgb * (0.4 + 0.35 * bh + 0.45 * fine), carpet);
        float crack = pow(1.0 - bh, 5.0) * vVein * (1.0 - carpet);
        totalEmissiveRadiance += mix(vec3(0.15, 0.9, 1.6), vec3(1.3, 0.3, 1.6), fine) * crack * (0.42 + 0.22 * sin(uTime * 1.4 + vMapUv.y * 6.0));`);
  };
  bark.customProgramCacheKey = () => 'tree-bark';
  const glow = new THREE.MeshBasicMaterial({ vertexColors: true, blending: THREE.AdditiveBlending, transparent: true, depthWrite: false, fog: false });
  // glows fade where the bark turns away, so they never hang in the sky beside the trunk
  glow.onBeforeCompile = (sh) => {
    sh.vertexShader = sh.vertexShader.replace('#include <color_vertex>', 'vColor = color * color;').replace('#include <project_vertex>', `#include <project_vertex>
      vec3 gn = normalize((modelViewMatrix * vec4(position.x, 0.0, position.z, 0.0)).xyz);
      vColor *= smoothstep(0.2, 0.75, dot(gn, normalize(-mvPosition.xyz)));`);
  };
  return { deco, depth, bark, glow };
}

export function createTree(scene) {
  const S = createShapes(), tex = barkTexture(), uTime = { value: 0 }, mat = makeMaterials(uTime, tex);
  const root = new THREE.Group();
  root.name = 'tree';
  scene.add(root);

  // ---- geometry cache, built in the background, nearest segment above first ----
  const cache = new Array(LOOP).fill(null);
  let job = null, built = 0, at = 0;                  // the scratch arrays allow one job at a time
  const start = (key) => { job = { key, gen: buildSegment(S, tex, key) }; };
  const advance = () => { const r = job.gen.next(); if (r.done) { cache[job.key] = r.value; built++; job = null; } };
  function geometry(key) {
    if (!cache[key]) while (job) advance();
    if (!cache[key]) { start(key); while (job) advance(); }
    return cache[key];
  }
  function background(ms) {
    if (built === LOOP) return;
    const t = performance.now();
    if (!job) for (let i = 0; i < LOOP; i++) if (!cache[(at + i) % LOOP]) { start((at + i) % LOOP); break; }
    do advance(); while (job && performance.now() - t < ms);
  }

  const make = (g) => {
    const bark = new THREE.Mesh(g.bark, mat.bark), deco = new THREE.Mesh(g.deco, mat.deco), glow = new THREE.Mesh(g.glow, mat.glow);
    bark.receiveShadow = deco.receiveShadow = deco.castShadow = true;
    deco.customDepthMaterial = mat.depth;
    glow.renderOrder = 2;
    for (const m of [bark, deco, glow]) m.matrixAutoUpdate = false;
    // the far side of the trunk is never sent to the GPU
    const cull = (half) => function (r, sc, cam) { faceCamera(this.geometry, Math.atan2(cam.matrixWorld.elements[12], cam.matrixWorld.elements[14]), half); };
    bark.onBeforeRender = cull(g.hill ? 5 : 4); deco.onBeforeRender = cull(g.hill ? 4 : 5);
    if (g.hill) { const h = new THREE.Mesh(g.hill, mat.deco); h.receiveShadow = true; h.matrixAutoUpdate = false; bark.add(h); }
    bark.add(deco, glow); root.add(bark);
    return { bark, deco, glow, index: -1 };
  };
  const ground = make(buildGround(S, tex)), slots = Array(SLOTS).fill(null);

  function layout(cameraY) {
    const first = Math.max(0, Math.floor((cameraY - 14) / SEG_H)), last = Math.max(first, Math.floor((cameraY + 26) / SEG_H));
    at = last;
    for (const s of slots) if (s) s.bark.visible = false;
    for (let i = first; i <= last; i++) {
      const n = i % SLOTS, g = geometry(i % LOOP), s = slots[n] || (slots[n] = make(g));
      if (s.index !== i) {
        s.index = i; s.bark.geometry = g.bark; s.deco.geometry = g.deco; s.glow.geometry = g.glow;
        s.bark.position.y = i * SEG_H; s.bark.updateMatrix(); s.bark.matrixWorldNeedsUpdate = true;
      }
      s.bark.visible = true;
    }
    ground.bark.visible = cameraY < 12;
  }
  layout(0);

  return {
    root,
    update(cameraY, time, dt) {
      uTime.value = time % 3600;
      layout(cameraY);
      background(1.6);
      mat.glow.color.setScalar(0.88 + 0.08 * Math.sin(time * 2.3));
    },
    reset() { layout(0); },
  };
}
