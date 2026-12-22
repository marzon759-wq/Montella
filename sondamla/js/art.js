// Everything that stands still is painted once, when a chapter opens: skies, parallax strips, ground and props.
// The dry world is dry brush: torn strokes, cracked texture. The sea is the same places, wet and alive.
const PAL = {
  kiyi: { sky: ['#4d4166', '#c9685a', '#ffcf8e'], sun: [.72, .60, 64, '#fff0c4'], far: '#c78a72', mid: '#875261', near: '#43293d', dark: '#1d131f', light: '#b07a62', rim: '#ffd9a0', rd: -1, cloud: '#ffb48a', tex: 'crack',
    amb: [.86, .82, .86], rays: .22, rayCol: [1, .72, .42], heat: 1, lift: [.02, .008, .03], gain: [1.06, 1, .96], sat: 1.06 },
  yosun: { sky: ['#122a2b', '#4a7063', '#d6cd8e'], sun: [.42, .50, 46, '#fdf6c8'], far: '#8a9c7c', mid: '#456355', near: '#18292a', dark: '#0b1412', light: '#6d7852', rim: '#e4e8a8', rd: 1, cloud: '#a9b88a', tex: 'fiber',
    amb: [.72, .8, .72], rays: .34, rayCol: [.8, .85, .45], heat: .35, lift: [.0, .02, .015], gain: [1, 1.04, .96], sat: 1.02 },
  balina: { sky: ['#0b0f2c', '#2d3670', '#a49fce'], sun: [.63, .27, 58, '#f4f2ff'], far: '#5a629e', mid: '#2e3568', near: '#121633', dark: '#090a1a', light: '#666d9e', rim: '#d5dcff', rd: -1, cloud: '#5e67a8', tex: 'stone', stars: 1,
    amb: [.62, .66, .84], rays: .16, rayCol: [.55, .62, 1], heat: 0, lift: [.01, .01, .05], gain: [.98, 1, 1.1], sat: 1.05 },
  dip: { sky: ['#010206', '#050d16', '#11303a'], sun: null, far: '#12303a', mid: '#0a1c25', near: '#04090e', dark: '#030508', light: '#33474f', rim: '#5f8f98', rd: 1, cloud: '#0b2029', tex: 'boulder',
    amb: [.36, .42, .5], rays: .05, rayCol: [.3, .7, .8], heat: 0, lift: [0, .008, .02], gain: [1, 1, 1.08], sat: .95 },
  fener: { sky: ['#2a3350', '#80708f', '#f5b9a0'], sun: [.24, .63, 50, '#ffe9d0'], far: '#a78595', mid: '#5f5674', near: '#28263d', dark: '#131220', light: '#857a94', rim: '#ffd0b8', rd: 1, cloud: '#e59a94', tex: 'stone',
    amb: [.74, .72, .84], rays: .24, rayCol: [1, .7, .6], heat: 0, lift: [.015, .01, .035], gain: [1.03, 1, 1.02], sat: 1.04 },
};
const SEA = { sky: ['#7fe6d6', '#1f8fa0', '#0b4460'], far: '#2a93a0', mid: '#136b80', near: '#083f55', dark: '#052635', light: '#3d9a92', rim: '#bffbe6', rd: -1, cloud: '#a8f4e4', tex: 'boulder', wet: 1 };
const SEADEEP = { ...SEA, sky: ['#2a9fb0', '#0f5574', '#062338'], far: '#1a6a86', mid: '#0c4763', near: '#052a40' };
const CORAL = ['#ff7d68', '#ffb45e', '#d06fcf', '#5fe6c2', '#ff5f8e', '#f6e27a'];

const ART = (() => {
  // silhouette -> texture -> brushwork -> rim light -> haze
  function finish(c, P, o = {}) {
    const g = c.getContext('2d'), w = c.width, h = c.height, r = rng(o.seed || 7), k = o.k || 1;
    g.setTransform(1, 0, 0, 1, 0, 0); const sil = o.flat ? null : canvas(w, h); if (sil) sil.getContext('2d').drawImage(c, 0, 0);
    g.globalCompositeOperation = 'source-atop';
    const base = o.col || P.near;
    g.globalAlpha = o.ta ?? .8; const pt = g.createPattern(cloth(o.tex || P.tex, mix(base, '#000000', .35), mix(base, P.rim, o.lit ?? .34)), 'repeat');
    pt.setTransform(new DOMMatrix().scale((o.ts || .55) * k)); g.fillStyle = pt; g.fillRect(0, 0, w, h); g.globalAlpha = 1;
    if (o.detail) o.detail(g, P);
    const n = o.strokes ?? w * h / 9000 / k; for (let i = 0; i < n; i++) stamp(g, pick(r, TALL), r() < .5 ? P.rim : mix(base, '#000000', .6), r() * w, r() * h, (20 + r() * 50) * k, (60 + r() * 150) * k, (r() - .5) * .5 + (o.lean || 0), .05 + r() * .1);
    if (sil) { const m = canvas(w, h), q = m.getContext('2d'); q.drawImage(sil, 0, 0); q.globalCompositeOperation = 'source-in'; q.fillStyle = P.rim; q.fillRect(0, 0, w, h); q.globalCompositeOperation = 'destination-out'; q.drawImage(sil, -P.rd * 2.6 * k, 3.4 * k); g.globalAlpha = o.ra ?? .75; g.drawImage(m, 0, 0); g.globalAlpha = 1; }
    if (o.haze) { const d = g.createLinearGradient(0, 0, 0, h); d.addColorStop(0, rgba(o.haze, 0)); d.addColorStop(.35, rgba(o.haze, (o.ha ?? .6) * .25)); d.addColorStop(1, rgba(o.haze, o.ha ?? .6)); g.fillStyle = d; g.fillRect(0, 0, w, h); }
    g.globalCompositeOperation = 'source-over'; return c;
  }
  const line = (g, w, ...p) => { g.lineWidth = w; g.lineCap = g.lineJoin = 'round'; g.beginPath(); p.forEach((q, i) => i ? g.lineTo(...q) : g.moveTo(...q)); g.stroke(); };
  const arc = (g, w, x0, y0, cx, cy, x1, y1) => { g.lineWidth = w; g.lineCap = 'round'; g.beginPath(); g.moveTo(x0, y0); g.quadraticCurveTo(cx, cy, x1, y1); g.stroke(); };
  // each draws with its foot at 0,0 ; [width, height, foot offset, painter, detail]
  const S = {
    tekne: [340, 210, 24, (g, r) => { g.rotate(-.09); g.beginPath(); g.moveTo(-150, -78); g.quadraticCurveTo(-120, 6, -60, 12); g.lineTo(80, 12); g.quadraticCurveTo(130, 0, 156, -92); g.quadraticCurveTo(80, -58, 0, -56); g.quadraticCurveTo(-90, -56, -150, -78); g.fill(); g.fillRect(-62, -112, 78, 60); poly(g, [[-74, -112], [28, -112], [20, -124], [-64, -124]]); g.fill(); line(g, 6, [46, -50], [52, -186]); line(g, 2, [52, -182], [148, -88]); line(g, 2, [52, -182], [-140, -78]); },
      (g, P) => { g.fillStyle = rgba(P.rim, .55); g.fillRect(118, 86, 22, 22); g.fillRect(148, 84, 18, 22); }],
    batik: [980, 620, 40, (g, r) => {
      g.rotate(.10); g.beginPath(); g.moveTo(-430, -210); g.bezierCurveTo(-400, -60, -330, 20, -200, 30); g.lineTo(260, 30); g.bezierCurveTo(360, 0, 400, -90, 440, -250); g.lineTo(360, -226); g.lineTo(330, -170); g.lineTo(270, -186); g.lineTo(240, -120); g.lineTo(150, -150); g.lineTo(110, -90); g.lineTo(40, -132); g.lineTo(-20, -112); g.lineTo(-60, -150); g.bezierCurveTo(-200, -160, -330, -180, -430, -210); g.fill();
      for (let i = 0; i < 8; i++) { const x = 20 + i * 48; arc(g, 11, x, -20, x + 34, -120, x + 20 + i * 4, -196 - hash(i) * 50); }
      line(g, 17, [-190, -120], [-170, -540]); line(g, 13, [40, -100], [90, -400]); line(g, 9, [-290, -440], [-50, -470]); line(g, 7, [-250, -330], [-90, -345]);
      g.beginPath(); g.moveTo(-280, -434); g.quadraticCurveTo(-180, -390, -66, -462); g.lineTo(-84, -390); g.lineTo(-120, -420); g.lineTo(-150, -340); g.lineTo(-190, -396); g.lineTo(-236, -330); g.lineTo(-244, -400); g.fill();
      for (const x of [-400, -260, 60, 260]) line(g, 2, [-170, -530], [x, -170]); line(g, 8, [-430, -210], [-560, -290]);
    }, (g, P) => { g.strokeStyle = rgba(P.dark, .5); g.lineWidth = 3; for (let i = 0; i < 7; i++) { g.beginPath(); g.moveTo(60, 400 + i * 24); g.quadraticCurveTo(480, 470 + i * 24, 920, 400 + i * 26); g.stroke(); } g.fillStyle = rgba(P.dark, .8); for (let i = 0; i < 6; i++) { g.beginPath(); g.arc(210 + i * 62, 505 + i * 7, 10, 0, TAU); g.fill(); } }],
    ev: [330, 470, 14, (g, r) => { for (const x of [-96, -40, 30, 92]) line(g, 9, [x, 0], [x * .9, -190]); line(g, 5, [-96, -40], [30, -150]); line(g, 5, [92, -30], [-40, -150]); g.fillRect(-128, -196, 256, 14); g.fillRect(-100, -330, 196, 140); poly(g, [[-126, -326], [0, -436], [122, -326]]); g.fill(); g.fillRect(44, -430, 22, 60); line(g, 4, [-124, -196], [-124, -240], [-100, -240]); line(g, 6, [128, -190], [148, 0]); for (let i = 0; i < 8; i++) line(g, 4, [130 + i * 2, -170 + i * 22], [118 + i * 2, -168 + i * 22]); },
      (g, P) => { g.fillStyle = P.wet ? 'rgba(4,30,44,.8)' : '#ffcf7a'; g.fillRect(100, 160, 30, 38); g.fillRect(186, 160, 30, 38); g.fillStyle = rgba(P.dark, .7); g.fillRect(113, 160, 3, 38); g.fillRect(100, 177, 30, 3); g.fillRect(199, 160, 3, 38); g.fillRect(186, 177, 30, 3); }],
    fener: [300, 960, 20, (g, r) => { poly(g, [[-84, 0], [-52, -720], [52, -720], [84, 0]]); g.fill(); g.fillRect(-78, -742, 156, 24); g.fillRect(-40, -830, 80, 92); poly(g, [[-52, -826], [0, -890], [52, -826]]); g.fill(); line(g, 4, [0, -880], [0, -926]); for (let i = -3; i <= 3; i++) line(g, 3, [i * 24, -742], [i * 24, -772]); line(g, 3, [-76, -772], [76, -772]); poly(g, [[-130, 8], [-96, -46], [96, -46], [130, 8]]); g.fill(); },
      (g, P) => { g.fillStyle = rgba(P.dark, .45); for (const [y, h] of [[270, 90], [470, 100], [690, 110]]) poly(g, [[60, y], [240, y], [244, y + h], [56, y + h]]), g.fill(); g.fillStyle = rgba(P.rim, .5); g.fillRect(124, 122, 52, 66); g.fillStyle = rgba(P.dark, .8); for (const y of [390, 600, 820]) { g.beginPath(); g.arc(150, y, 11, Math.PI, 0); g.fillRect(139, y, 22, 18); g.fill(); } }],
    yosun: [260, 860, 10, (g, r) => { const p = []; let x = 0; for (let i = 0; i <= 9; i++) { p.push([x, -i * 88]); x += (r() - .5) * 46; } ribbon(g, p, t => 13 * (1 - t * .72)); g.fill(); for (let i = 2; i < 10; i++) for (let s = -1; s < 2; s += 2) { if (r() < .2) continue; const [a, b] = p[i], l = 50 + r() * 60; ribbon(g, [[a, b], [a + s * l * .6, b - 16], [a + s * l * .95, b + 34], [a + s * l * .85, b + 60 + r() * 70]], t => 19 * sin(Math.PI * clamp(t * .9 + .1))); g.fill(); g.beginPath(); g.arc(a + s * 10, b - 4, 7, 0, TAU); g.fill(); } g.beginPath(); g.ellipse(0, 0, 40, 14, 0, 0, TAU); g.fill(); }],
    kaburga: [420, 760, 14, (g, r) => { const p = [[-120, 0], [-190, -240], [-120, -520], [60, -690], [190, -712]]; ribbon(g, p, t => 27 * (1 - t * .45) + 5 * sin(t * 9)); g.fill(); for (let i = 0; i < 4; i++) { g.beginPath(); g.ellipse(-120 - 40 * sin(i), -i * 130, 26, 12, 1.2, 0, TAU); g.fill(); } }],
    kafatasi: [860, 480, 30, (g, r) => { g.beginPath(); g.moveTo(-400, 0); g.bezierCurveTo(-300, -110, -120, -140, 40, -230); g.bezierCurveTo(140, -400, 340, -390, 380, -230); g.bezierCurveTo(410, -90, 350, -20, 280, 0); g.bezierCurveTo(200, -80, 60, -90, -60, -60); g.bezierCurveTo(-200, -30, -300, 0, -400, 0); g.fill(); arc(g, 30, 330, -20, 0, 40, -340, 14); g.globalCompositeOperation = 'destination-out'; g.beginPath(); g.ellipse(235, -190, 52, 36, -.4, 0, TAU); g.fill(); g.globalCompositeOperation = 'source-over'; }],
    kaya: [260, 620, 16, (g, r) => { const p = [[-90, 6]]; for (let i = 1; i < 8; i++) p.push([-86 + i * 9 + (r() - .5) * 34, -i * 74 - r() * 20]); for (let i = 7; i > 0; i--) p.push([88 - i * 9 + (r() - .5) * 34, -i * 74 - r() * 20]); p.push([96, 6]); poly(g, p); g.fill(); }],
    kemer: [620, 560, 16, (g, r) => { g.beginPath(); g.moveTo(-290, 6); g.bezierCurveTo(-260, -200, -230, -480, -20, -520); g.bezierCurveTo(200, -540, 250, -260, 290, 6); g.lineTo(170, 6); g.bezierCurveTo(150, -180, 120, -360, -10, -350); g.bezierCurveTo(-130, -340, -140, -140, -150, 6); g.fill(); for (let i = 0; i < 9; i++) stamp(g, pick(r, TORN), '#000000', -270 + i * 66, i % 2 ? -440 : -250 + (i - 4) ** 2 * 6, 120, 110, r() * 6); }],
    capa: [190, 250, 20, (g) => { g.rotate(.32); line(g, 15, [0, 10], [0, -196]); line(g, 11, [-44, -164], [44, -164]); g.lineWidth = 9; g.beginPath(); g.arc(0, -212, 15, 0, TAU); g.stroke(); g.lineWidth = 15; g.beginPath(); g.arc(0, -52, 66, .15, Math.PI - .15); g.stroke(); poly(g, [[78, -62], [50, -50], [72, -20]]); g.fill(); poly(g, [[-78, -62], [-50, -50], [-72, -20]]); g.fill(); }],
    mercan: [240, 230, 12, (g, r) => { const br = (x, y, a, l, w) => { if (l < 9) return; const u = x + cos(a) * l, v = y + sin(a) * l; line(g, w, [x, y], [u, v]); const n = r() < .35 ? 3 : 2; for (let i = 0; i < n; i++) br(u, v, a + (i - (n - 1) / 2) * .62 + (r() - .5) * .35, l * (.7 + r() * .14), w * .72); }; br(0, 4, -Math.PI / 2, 52, 11); br(-24, 4, -2.1, 34, 8); br(26, 4, -1.05, 36, 8); }],
    samandira: [120, 170, 14, (g) => { g.rotate(-.35); poly(g, [[-34, 0], [34, 0], [20, -66], [-20, -66]]); g.fill(); line(g, 5, [-16, -66], [-7, -118]); line(g, 5, [16, -66], [7, -118]); g.beginPath(); g.arc(0, -126, 11, 0, TAU); g.fill(); g.beginPath(); g.ellipse(0, 0, 40, 13, 0, 0, TAU); g.fill(); }],
    aglar: [340, 240, 10, (g, r) => { line(g, 8, [-140, 4], [-132, -196]); line(g, 8, [10, 4], [4, -206]); line(g, 8, [140, 4], [146, -180]); g.lineWidth = 1.6; for (let j = 0; j < 9; j++) { g.beginPath(); for (let i = 0; i <= 28; i++) { const x = -134 + i * 10, u = (i % 14) / 14, y = -190 + sin(u * Math.PI) * 44 + j * 14 * (1 + .1 * sin(i)); i ? g.lineTo(x, y) : g.moveTo(x, y); } g.stroke(); } for (let i = 0; i < 28; i++) { const x = -134 + i * 10, y = -190 + sin((i % 14) / 14 * Math.PI) * 44; line(g, 1.6, [x, y], [x + 4, y + 112]); } }],
    iskele: [520, 210, 12, (g) => { for (let i = 0; i < 6; i++) line(g, 12, [-220 + i * 88, 0], [-224 + i * 88, -150]); g.fillRect(-256, -158, 512, 16); for (let i = 0; i < 5; i++) line(g, 5, [-220 + i * 88, -20], [-134 + i * 88, -140]); }],
  };
  const cache = new Map();
  // one prop, painted for a palette. col: how near it is. Returns {c, ox, oy}: draw at foot minus ox,oy
  function prop(name, P, o = {}) {
    const key = name + (o.seed || 1) + (o.col || P.near) + P.rim + (o.s || 1); let v = cache.get(key); if (v) return v;
    const [w, h, foot, fn, detail] = S[name], s = o.s || 1, c = canvas(w * s, h * s), g = c.getContext('2d'), r = rng((o.seed || 1) * 977);
    g.setTransform(s, 0, 0, s, w * s / 2, (h - foot) * s); g.fillStyle = g.strokeStyle = '#000'; fn(g, r);
    const tex = { tekne: 'wood', batik: 'wood', ev: 'wood', iskele: 'wood', capa: 'rust', samandira: 'rust', yosun: 'fiber', kaburga: 'stone', kafatasi: 'stone' }[name] || P.tex;
    finish(c, P, { seed: o.seed, col: o.col, tex, k: s, lit: o.lit, haze: o.haze, ha: o.ha, detail: (g, P) => { if (detail) { g.save(); g.scale(s, s); detail(g, P); g.restore(); } } });
    if (P.wet && !o.plain) { // life grows on it
      g.setTransform(s, 0, 0, s, 0, 0); g.globalCompositeOperation = 'source-atop'; for (let i = 0; i < w * h / 7000; i++) stamp(g, pick(r, BLOB), r() < .4 ? pick(r, CORAL) : '#2f9a84', r() * w, r() * h, 26 + r() * 50, 22 + r() * 40, r() * 6, .25 + r() * .35); g.globalCompositeOperation = 'source-over';
    }
    v = { c, w, h, ox: w / 2, oy: h - foot }; cache.set(key, v); return v;
  }
  function put(g, name, P, x, y, s = 1, o = {}) { const v = prop(name, P, o); g.save(); g.translate(x, y); if (o.rot) g.rotate(o.rot); g.scale(o.flip ? -s : s, s); g.drawImage(v.c, -v.ox, -v.oy, v.w, v.h); g.restore(); }

  function sky(P, seed = 3) {
    const W = 1720, c = canvas(W, VH), g = c.getContext('2d'), r = rng(seed), d = g.createLinearGradient(0, 0, 0, VH);
    d.addColorStop(0, P.sky[0]); d.addColorStop(.48, P.sky[1]); d.addColorStop(.86, P.sky[2]); g.fillStyle = d; g.fillRect(0, 0, W, VH);
    if (P.stars) for (let i = 0; i < 420; i++) { g.fillStyle = `rgba(235,238,255,${r() ** 3 * .95})`; const q = .5 + r() ** 5 * 2.2; g.beginPath(); g.arc(r() * W, r() ** 1.4 * 480, q, 0, TAU); g.fill(); }
    if (P.sun) { const [x, y, q, col] = P.sun; g.globalCompositeOperation = 'lighter'; const sg = P.sg ?? .8; glow(g, x * W, y * VH, q * 9, P.rim, .34 * sg); glow(g, x * W, y * VH, q * 3.4, col, .5 * sg); g.globalCompositeOperation = 'source-over'; stamp(g, 'b024', col, x * W, y * VH, q * 2.3, q * 2.3, 1, 1); g.fillStyle = col; g.beginPath(); g.arc(x * W, y * VH, q * .93, 0, TAU); g.fill(); }
    for (let i = 0; i < (P.wet ? 26 : 74); i++) { const y = 30 + r() ** 1.3 * 470, k = y / 500, w = 180 + r() * 560; stamp(g, pick(r, LONG), r() < .62 ? mix(P.cloud, P.sky[1], r() * .5) : mix(P.sky[0], P.sky[1], k), r() * W, y, w, 12 + r() * 62 * (1 - k * .5), (r() - .5) * .07, .07 + r() * .24); }
    if (P.wet) for (let i = 0; i < 40; i++) stamp(g, pick(r, SOFT), pick(r, P.sky), r() * W, r() * VH, 300 + r() * 400, 200 + r() * 300, r() * 6, .1);
    return c;
  }
  // a parallax strip. spec: {par, y, amp, freq, col, haze, props:[[name, every px, scale, sink]]}
  function strip(P, spec, levelW, seed) {
    const w = Math.ceil((levelW - 1000) * spec.par + 1900), q = spec.q || .6, H = VH + 120, c = canvas(w * q, H * q), g = c.getContext('2d'), r = rng(seed);
    const top = x => spec.y - noise(x * spec.freq + seed) * spec.amp - noise(x * spec.freq * 3.7 + seed * 2) * spec.amp * .28;
    g.scale(q, q); g.fillStyle = g.strokeStyle = '#000';
    for (const [name, every, s, sink = 0] of spec.props || []) { const [, , , fn] = S[name]; for (let x = r() * every; x < w; x += every * (.6 + r() * .8)) { g.save(); const k = s * (.8 + r() * .45); g.translate(x, top(x) + 12 + sink); g.scale(r() < .5 ? -k : k, k); g.rotate((r() - .5) * .14); fn(g, r); g.restore(); } }
    g.beginPath(); g.moveTo(0, H); for (let x = 0; x <= w; x += 12) g.lineTo(x, top(x)); g.lineTo(w, H); g.fill();
    for (let x = 0; x < w; x += 70 + r() * 90) stamp(g, pick(r, LONG), '#000000', x, top(x) + 2, 120 + r() * 160, 12 + r() * 14, Math.atan((top(x + 40) - top(x - 40)) / 80));
    finish(c, P, { seed, col: spec.col, k: q, haze: spec.haze, ha: spec.ha ?? .75, lit: .28, ra: spec.ra ?? .5, strokes: w / 26 });
    return { c, w, H, par: spec.par, vp: spec.vp ?? spec.par };
  }
  // ground pieces of 1024 px, painted under the walking line
  function chunk(P, L, i, wet) {
    const X = i * 1024, r = rng(i * 131 + 17), pad = 40; let top = 1e4; for (let x = -pad; x <= 1024 + pad; x += 16) top = Math.min(top, L.ground(X + x)); if (top > 1100) return null;
    top = Math.floor(top - 90); const H = Math.min(1000, 1060 - top), c = canvas(1024, H), g = c.getContext('2d'); g.translate(-X, -top);
    const surf = []; for (let x = -pad; x <= 1024 + pad; x += 6) surf.push([X + x, Math.min(L.ground(X + x) + (noise((X + x) * .05) - .5) * 5, 1400)]);
    poly(g, [[X - pad, top + H + 9], ...surf, [X + 1024 + pad, top + H + 9]]); g.fillStyle = '#000'; g.fill();
    const sl = x => Math.atan((L.ground(x + 14) - L.ground(x - 14)) / 28), dark = P.dark, lit = P.light;
    g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = 'source-atop';
    const pt = g.createPattern(cloth(P.tex, mix(dark, lit, .1), lit), 'repeat'); pt.setTransform(new DOMMatrix().translate(-X % 512, -top % 512).scale(.9)); g.fillStyle = pt; g.fillRect(0, 0, 1024, H);
    g.translate(-X, -top);
    // it gets dark quickly below the skin
    for (let x = X - pad; x <= X + 1024 + pad; x += 9) { const y = L.ground(x); if (y > 1100) continue; const d = g.createLinearGradient(0, y, 0, y + 250); d.addColorStop(0, rgba(dark, .0)); d.addColorStop(.35, rgba(dark, .62)); d.addColorStop(1, dark); g.fillStyle = d; g.fillRect(x, y - 30, 9.5, 1200); }
    for (let k = 0; k < 60; k++) { const x = X + r() * 1024, y = L.ground(x) + 20 + r() * 150; if (y < 1050) stamp(g, pick(r, LONG), r() < .5 ? lit : dark, x, y, 80 + r() * 190, 8 + r() * 26, sl(x) + (r() - .5) * .3, .12 + r() * .25); }
    for (let x = X - 30; x < X + 1054; x += 26 + r() * 20) { const y = L.ground(x); if (y > 1050) continue; const a = sl(x); if (Math.abs(a) > 1.25) { stamp(g, pick(r, TALL), P.rim, x, y + 30, 14, 90, 0, .3); continue; } stamp(g, pick(r, LONG), P.rim, x, y + 5 + r() * 4, 70 + r() * 90, 9 + r() * 9, a, .4 + r() * .4); }
    if (P.wet) for (let k = 0; k < 46; k++) { const x = X + r() * 1024, y = L.ground(x) + r() * 34; if (y < 1050) stamp(g, pick(r, BLOB), pick(r, CORAL), x, y, 18 + r() * 54, 14 + r() * 26, r() * 6, .55); }
    g.globalCompositeOperation = 'source-over';
    // small things growing along the line
    for (let k = 0; k < (P.wet ? 64 : 34); k++) {
      const x = X + r() * 1024, y = L.ground(x); if (y > 1050 || Math.abs(sl(x)) > .7) continue; const n = 3 + r() * 4 | 0, col = P.wet ? pick(r, [...CORAL, '#3fd0a0', '#2aa890', '#3fd0a0']) : mix(P.near, P.light, r() * .7);
      g.strokeStyle = col; g.lineCap = 'round'; for (let j = 0; j < n; j++) { const l = (P.wet ? 16 : 9) + r() * (P.wet ? 34 : 22), a = (r() - .5) * 1.3; g.lineWidth = 1 + r() * (P.wet ? 4 : 1.8); g.beginPath(); g.moveTo(x + j * 2, y + 5); g.quadraticCurveTo(x + j * 2 + a * 6, y - l * .6, x + a * l, y - l); g.stroke(); if (P.wet && r() < .4) { g.fillStyle = col; g.beginPath(); g.arc(x + a * l, y - l, 2 + r() * 3, 0, TAU); g.fill(); } }
      if (!P.wet && r() < .3) { g.fillStyle = mix(P.rim, P.light, r()); g.beginPath(); g.ellipse(x, y + 1, 4 + r() * 7, 3 + r() * 3, 0, Math.PI, 0); g.fill(); }
    }
    return { c, x: X, y: top };
  }
  function platform(P, w, kind) {
    const c = canvas(w + 40, 74), g = c.getContext('2d'), r = rng(w); g.translate(20, 20); g.fillStyle = g.strokeStyle = '#000';
    if (kind === 'tahta') { g.fillRect(0, 0, w, 13); for (let x = 14; x < w; x += 46) g.fillRect(x, -2 + r() * 3, 40, 16); for (let x = 20; x < w; x += 90) line(g, 7, [x, 10], [x + 6, 40 + r() * 12]); }
    else { g.beginPath(); g.moveTo(0, 2); for (let x = 0; x <= w; x += 14) g.lineTo(x, r() * 3); g.quadraticCurveTo(w + 14, 14, w - 26, 30); for (let x = w - 40; x > 20; x -= 22) g.lineTo(x, 30 + r() * 18); g.quadraticCurveTo(-14, 16, 0, 2); g.fill(); }
    finish(c, P, { seed: w, col: mix(P.near, P.light, .45), tex: kind === 'tahta' ? 'wood' : P.tex, ra: 1 });
    if (P.wet) for (let i = 0; i < w / 18; i++) stamp(g, pick(r, BLOB), pick(r, CORAL), r() * (w + 30), 20 + r() * 12, 18 + r() * 30, 12 + r() * 16, r() * 6, .7);
    return c;
  }
  return { prop, put, sky, strip, chunk, platform, finish, S, clear: () => cache.clear() };
})();
