// Everyone who moves. People share one skeleton: it is posed from how they move, then drawn by hand on a small canvas and lit from the side.
const STYLE = {
  inci: { h: 1, hs: 1.1, coat: '#c23f38', coat2: '#6b1c2b', hi: '#ef7a5e', skin: '#f0c3a0', skin2: '#c07f68', hair: '#2b2031', hair2: '#7a5468', boot: '#5b3a2a', leg: '#35415c', scarf: '#efc873', scarf2: '#b8783c', len: 17, tail: 1, locks: 1, hood: 1, bag: 1 },
  cocuk: { h: .66, hs: 1.42, coat: '#c79a3a', coat2: '#6e4a20', hi: '#f0cd74', skin: '#f3c8a8', skin2: '#c98a72', hair: '#7a4a2c', hair2: '#b98452', boot: '#5b3a2a', leg: '#35415c', scarf: '#5f8f8a', scarf2: '#355c5c', len: 15, locks: .6, hood: 1 },
  halil: { h: 1.17, hs: .98, coat: '#41566b', coat2: '#1b2735', hi: '#7590a5', skin: '#d6a483', skin2: '#8f5b48', hair: '#d3cdc4', hair2: '#8f8a86', boot: '#23262c', leg: '#2d3038', scarf: '#b3563f', scarf2: '#6f2d25', len: 29, beard: 1, hat: 'kasket', hatC: '#27323f', wide: 1.16 },
  tuz: { h: 1.17, hs: .98, coat: '#c6c3c2', coat2: '#85858f', hi: '#ffffff', skin: '#dcd6d0', skin2: '#a5a0a2', hair: '#f4f1ec', hair2: '#b9b6b8', boot: '#8b8b95', leg: '#9b9ba5', scarf: '#d2bcb2', scarf2: '#a08c88', len: 29, beard: 1, hat: 'kasket', hatC: '#a9a9b3', wide: 1.16, salt: 1 },
  anne: { h: 1.06, hs: 1, coat: '#4f8f94', coat2: '#214a5c', hi: '#a6dbd0', skin: '#f0c3a0', skin2: '#bf806a', hair: '#33222c', hair2: '#8a5a5e', boot: '#4a3230', leg: '#3a4458', scarf: '#f2e3c4', scarf2: '#c7a583', len: 41, locks: 1.35, dress: 1, shawl: 1 },
  ruh: { h: 1.12, hs: 1, coat: '#7fe9e0', coat2: '#2f9fb4', hi: '#ffffff', skin: '#dafff8', skin2: '#8fdfe0', hair: '#4fc6d0', hair2: '#d8fff8', boot: '#5fd8d8', leg: '#5fd0d8', scarf: '#c8fff4', scarf2: '#6fd8d8', len: 46, locks: 1.7, dress: 1, ghost: 1 },
  // the Thirsty: who they were still shows
  susuz0: { h: 1.2, hs: .92, coat: '#6a4c3a', coat2: '#2b1a15', hi: '#a88566', skin: '#8a6a52', skin2: '#3d261d', hair: '#4a352b', hair2: '#8a6c56', boot: '#3a261f', leg: '#4a3329', scarf: '#7a5a46', scarf2: '#3d2a22', len: 27, thin: .68, dry: 1, rag: 1, hat: 'muson', hatC: '#5c4434' },
  susuz1: { h: 1.12, hs: .95, coat: '#7a5648', coat2: '#301c1a', hi: '#b8917a', skin: '#957560', skin2: '#43291f', hair: '#3a2824', hair2: '#7d5f50', boot: '#3a261f', leg: '#4a3329', scarf: '#8d6d58', scarf2: '#463027', len: 41, thin: .66, dry: 1, rag: 1, dress: 1, shawl: 1, locks: 1.2 },
  susuz2: { h: 1.27, hs: .88, coat: '#58443a', coat2: '#241713', hi: '#9a7c66', skin: '#80624c', skin2: '#37221a', hair: '#54402f', hair2: '#8a6c56', boot: '#33211b', leg: '#5a4234', scarf: '#6d5444', scarf2: '#33231d', len: 14, thin: .6, dry: 1, rag: 1, net: 1 },
};
const VOICE = { inci: 'inci', halil: 'halil', tuz: 'halil', anne: 'anne', ruh: 'deniz' };
const CAST = (() => {
  const R = 140, mk = Q => { const c = canvas(R * 2 * Q, R * 2 * Q), r = canvas(c.width, c.height); return { Q, buf: c, g: c.getContext('2d'), rb: r, rg: r.getContext('2d') }; }, SMALL = mk(2.6); let BIG = null, B = SMALL, g = B.g;
  const TH = 21, SN = 21, UA = 14.5, FA = 13.5, down = (p, l, a) => [p[0] + sin(a) * l, p[1] + cos(a) * l];          // a: 0 hangs, + swings forward
  // the joint between two bones; side 1 bends it forward (a knee), -1 backward (an elbow)
  const joint = (a, b, l0, l1, side) => { let dx = b[0] - a[0], dy = b[1] - a[1], d = hyp(dx, dy) || .01; const m = clamp(d, Math.abs(l0 - l1) + .1, l0 + l1 - .05), u = (l0 * l0 - l1 * l1 + m * m) / (2 * m), k = Math.sqrt(Math.max(0, l0 * l0 - u * u)); dx /= d; dy /= d; return [a[0] + dx * u + dy * k * side, a[1] + dy * u - dx * k * side]; };
  const blend = (a, b, w) => w <= 0 ? a : w >= 1 ? b : typeof a === 'number' ? lerp(a, b, w) : Array.isArray(a) ? a.map((v, i) => blend(v, b[i], w)) : Object.fromEntries(Object.keys(a).map(k => [k, blend(a[k], b[k], w)]));
  const actor = (style, x, y, o = {}) => ({ style, x, y, vx: 0, vy: 0, face: 1, ph: 0, run: 0, air: 0, swim: 0, arm: 0, kneel: 0, push: 0, look: 0, mood: 0, ang: 0, lamp: 0, hold: null, blink: 0, a: 1, tail: null, hair: null, sq: 0, sway: 0, lw: 0, lwv: 0, lx: x, ly: y - 60, ...o });

  // where a foot is in one stride, u 0..1: planted and carried back first, then lifted and swung forward
  function stride(u, sf, S, lift) {
    u -= Math.floor(u); if (u < sf) { const k = u / sf; return [lerp(S, -S, k), 0, k < .18 ? lerp(-.34, 0, k / .18) : k > .55 ? lerp(0, .72, (k - .55) / .45) : 0]; }
    const k = (u - sf) / (1 - sf); return [lerp(-S, S, smooth(k)), -lift * Math.pow(sin(Math.PI * clamp(k * .92 + .02)), .8) * (1.15 - k * .5), k < .35 ? lerp(.72, 1.05, k / .35) : lerp(1.05, -.34, smooth((k - .35) / .65))];
  }
  // toe point and tilt -> ankle
  const ankle = ([x, y, a], o = 7) => a >= 0 ? [x + o - 9 * cos(a) + 5 * sin(a), y - 9 * sin(a) - 5 * cos(a), a] : [x - 1, y - 5 + 3 * a, a];
  const gait = (s, h) => { const v = Math.abs(s.vx) / h, r = s.dry ? 0 : clamp((v - 105) / 105); return { v, r, sf: lerp(.6, .31, r), S: lerp(s.dry ? 12 : 14.5, 19.5, r), lift: lerp(s.dry ? 3 : 6, 21, r) }; };
  function pose(s) {
    const st = STYLE[s.style], t = s.t || 0, { r, sf, S, lift } = gait(s, st.h), f = s.ph / TAU, mv = s.run * (1 - s.swim), C = cos(s.ph), br = sin(t * 1.9 + (st.h * 9)) * .7, idle = 1 - mv, dry = st.dry ? 1 : 0;
    const mk = (hip, lean, near, far, an, af, head, nk, fk) => {
      const sh = [hip[0] + sin(lean) * 28, hip[1] - cos(lean) * 28 - br * .4 * idle], neck = [hip[0] + sin(lean) * 33, hip[1] - cos(lean) * 33 - br * .4 * idle], L = (o, kn) => { const h = [hip[0], hip[1]]; let a = [o[0], o[1]], d = hyp(a[0] - h[0], a[1] - h[1]); if (d > TH + SN - .1) { const k = (TH + SN - .1) / d; a = [h[0] + (a[0] - h[0]) * k, h[1] + (a[1] - h[1]) * k]; } return { k: kn || joint(h, a, TH, SN, 1), a, r: o[2] }; }, A = ([a, e], o) => { const p = [sh[0] + o, sh[1]], el = down(p, UA, a); return { s: p, e: el, h: down(el, FA, a + e) }; };
      return { hip, lean, sh, neck, head, n: L(near, nk), f: L(far, fk), an: A(an, 0), af: A(af, 1.5) };
    };
    // standing and going
    const bob = cos(2 * TAU * (f - sf / 2)) * lerp(-1.3, 3, r) * mv, hipY = -45.6 + 4 * r * mv + bob + br * .25 * idle + (s.sq || 0) * 10 + dry * 5, lean = lerp(.02, lerp(.07, .27, r), mv) + s.push * .34 + dry * (.34 + sin(t * 1.3 + st.h * 30) * .05) + (s.sq || 0) * .22;
    const idN = ankle([6.5, 0, 0], 5), idF = ankle([-7.5, 0, 0], 5), goN = ankle(stride(f, sf, S, lift)), goF = ankle(stride(f + .5, sf, S, lift));
    const wA = lerp(.42, .95, r) * mv, hold = s.hold === 'fener' ? .4 : 1, eb = lerp(.22, lerp(.32, 1.5, r), mv);
    let an = [-C * wA * hold + .06 + idle * sin(t * .9) * .03, s.hold === 'fener' ? .34 : eb], af = [C * wA - .1 * idle, eb]; if (dry) { const n = s.near || 0; an = [lerp(.35 + sin(t * 1.7) * .1, 1.75 + sin(t * 6) * .09, n), lerp(.5, .3, n)]; af = [lerp(.1 + sin(t * 1.4 + 1) * .12, 1.45 + sin(t * 7 + 2) * .1, n), lerp(.7, .4, n)]; }
    if (s.push) { an = blend(an, [1.16, .42], s.push); af = blend(af, [1.28, .3], s.push); } if (s.hold === 'bebek') { an = [.5, 1.35]; af = [.72, 1.1]; } if (s.wave) { af = blend(af, [2.5 + sin(t * 7) * .28, .5], s.wave); } if (s.reach) an = blend(an, [1.45, .1], s.reach);
    let J = mk([0, hipY], lean, blend(idN, goN, clamp(mv * 1.6)), blend(idF, goF, clamp(mv * 1.6)), an, af, s.look * .3 + lean * -.45 + (s.nod || 0) + dry * .55 + idle * sin(t * .7) * .025);
    if (s.kneel > 0) { const hy = -25, sit = mk([-3, hy + br * .3], .1 + s.kneel * .06, ankle([13, 0, 0], 5), [-26, -11.5, 1.32], s.hold === 'bebek' ? an : [.5, .5], [.35, .75], .22 + s.look * .3, null, [-7, -4.5]); J = blend(J, sit, smooth(s.kneel)); }
    if (s.air > 0 && s.swim < 1) { const up = clamp(.5 - s.vy / 620), k = J.lean * .5 + .1; const rise = mk([0, -46], k + .1, [11, -25, .35], [-15, -8, 1.1], [.55, .5], [-.95, .7], -.12), fall = mk([0, -47], k * .4, [8, -10, .15], [-8, -16, .65], [1.25, .4], [-1.45, .35], .16); J = blend(J, blend(fall, rise, up), s.air * (1 - s.swim)); }
    if (s.swim > 0) { const hor = clamp(s.ang / 1.2), q = s.ph, hip = [0, -47], leg = o => { const a = .1 + sin(q + o) * lerp(.24, .42, hor), e = lerp(.5, .3, hor) + .3 * Math.max(0, cos(q + o)), k = down(hip, TH, a + .12), n = down(k, SN, a + .12 - e); return [[n[0], n[1], lerp(.6, 1.35, hor) - (a - e)], k]; }, [n, nk] = leg(0), [m, mk2] = leg(Math.PI), str = q * .5;
      const far = hor > .3 ? [1.6 + cos(str) * 1.35, .25 + .5 * Math.max(0, sin(str))] : [-.7 + sin(t * 2.2) * .4, .5]; J = blend(J, mk(hip, .04 + hor * .06, n, m, [lerp(.9, 2.5, hor), .35], far, -1.0 * hor * clamp(s.ang / 1.2) + .05, nk, mk2), smooth(s.swim)); }
    if (s.arm > 0 && s.hold === 'fener') { const a = blend([.1, .4], [1.74 + sin(t * 2) * .02 + (s.swim > .5 ? .75 * clamp(s.ang / 1.2) : 0), .46], smooth(s.arm)), el = down(J.sh, UA, a[0]), w = smooth(s.arm); J.an = blend(J.an, { s: J.sh, e: el, h: down(el, FA, a[0] + a[1]) }, w); }
    return J;
  }

  // scarf and hair: chains of points that fall, drag and float
  function chain(c, n, len, ax, ay, dt, o) {
    if (!c || c.length !== n || hyp(c[0][0] - ax, c[0][1] - ay) > 160) c = Array.from({ length: n }, (_, i) => [ax - i * len * .5 * o.face, ay + i * len * .8, ax - i * len * .5 * o.face, ay + i * len * .8]);
    const f = o.wet ? .93 : .95, gr = o.wet ? 26 : 900, k = Math.min(dt, .033);
    for (let i = 1; i < n; i++) { const p = c[i], vx = (p[0] - p[2]) * f, vy = (p[1] - p[3]) * f; p[2] = p[0]; p[3] = p[1]; p[0] += vx + (o.wind * (o.wet ? .25 : 1) + sin(o.t * (o.wet ? 1.8 : 5.2) + i * .9 + (o.sd || 0)) * (o.wet ? 46 : 90) * i / n) * k * k * 9; p[1] += vy + (gr + (o.wet ? cos(o.t * 1.5 + i) * 60 - 50 : 0)) * k * k; }
    c[0][0] = ax; c[0][1] = ay;
    for (let q = 0; q < 5; q++) for (let i = 1; i < n; i++) { const a = c[i - 1], b = c[i], dx = b[0] - a[0], dy = b[1] - a[1], d = hyp(dx, dy) || 1, m = (d - len) / d; b[0] -= dx * m; b[1] -= dy * m; }
    return c;
  }
  function tick(s, dt, t, o = {}) {
    const st = STYLE[s.style], h = st.h, q = gait(s, h); s.t = t; s.blink = (t * .27 + h) % 1 > .965 ? 1 : 0;
    s.ph += s.swim > .5 ? dt * (3.4 + clamp(hyp(s.vx, s.vy) / 60, 0, 6)) : s.run > .04 ? dt * TAU * Math.max(q.v, 30) * q.sf / (2 * q.S) : 0;
    s.fx = approach(s.fx ?? s.face, s.face, dt * 13); s.sq = approach(s.sq || 0, 0, dt * 3.6); s.sway = lerp(s.sway || 0, clamp(s.vx * s.face / 236, -1, 1.2), 1 - Math.pow(.006, dt));
    const ax = (s.vx - (s.pvx ?? s.vx)) / Math.max(dt, .001); s.pvx = s.vx; s.lwv = (s.lwv || 0) + (-(s.lw || 0) * 46 - ax * .010 * s.face - (s.lwv || 0) * 3.2 + (s.run > .3 && s.swim < .5 ? sin(s.ph * 2) * 5 : 0)) * dt; s.lw = clamp((s.lw || 0) + s.lwv * dt, -1.1, 1.1);
    const ca = cos(s.ang * s.swim), sa = sin(s.ang * s.swim), P = (x, y) => { x *= s.face * h; y *= h; const F = s.face; const u = x * ca - (y + 50 * h) * sa * F, v = x * sa * F + (y + 50 * h) * ca; return [s.x + u, s.y - 50 * h + v]; }; s.P = P; const J = pose(s);
    const env = { wet: o.wet, wind: (o.wind ?? -40) - s.vx * .35, t, face: s.face }, hd = headAt(J, st);
    if (st.tail) { const [x, y] = P(J.neck[0] - 5, J.neck[1] + 1); s.tail = chain(s.tail, 8, 7.4, x, y, dt, env); }
    if (st.locks) { const c = hd(-6, -2), [x, y] = P(c[0], c[1]); s.hair = chain(s.hair, 7, 5.2 * st.locks, x, y, dt, { ...env, sd: 2 }); }
    const H = P(J.an.h[0], J.an.h[1]); s.lx = H[0] + sin(-s.lw) * 13 * s.face; s.ly = H[1] + 13;
  }
  const headAt = (J, st) => { const c = cos(J.head), n = sin(J.head), k = st.hs, o = [J.neck[0] + sin(J.lean) * 11 * k * .9 + 1.6, J.neck[1] - 11.6 * k]; return (x, y) => [o[0] + (x * c - y * n) * k, o[1] + (x * n + y * c) * k]; };

  // ---------- drawing a person ----------
  const INK = '#120a14';
  const fill = (c, w = .75, a = .5) => { g.fillStyle = c; g.fill(); if (w) { g.strokeStyle = rgba(INK, a); g.lineWidth = w; g.lineJoin = 'round'; g.stroke(); } };
  const grad = (a, b, ...c) => { const d = g.createLinearGradient(a[0], a[1], b[0], b[1]); c.forEach((v, i) => d.addColorStop(i / (c.length - 1), v)); return d; };
  const path = f => { g.beginPath(); f(g); };
  const mid = (a, b, k = .5) => [lerp(a[0], b[0], k), lerp(a[1], b[1], k)];
  const tubeW = ws => q => { const x = q * (ws.length - 1), i = Math.min(ws.length - 2, x | 0); return lerp(ws[i], ws[i + 1], smooth(x - i)); };
  function tube(a, k, b, ws, c0, c1, c2) { // a bent limb with form shadow and a lit edge
    ribbon(g, [a, mid(a, k, .55), mid(a, k, .93), mid(k, b, .1), mid(k, b, .5), b], tubeW(ws)); const m = mid(a, b), dx = b[0] - a[0], dy = b[1] - a[1], d = hyp(dx, dy) || 1, n = [dy / d * 7, -dx / d * 7]; fill(grad([m[0] - n[0], m[1] - n[1]], [m[0] + n[0], m[1] + n[1]], c2, c0, c0, c1)); }
  const dull = (c, k) => mix(c, '#140c16', k);
  function leg(L, hip, st, far) {
    const k = far ? .4 : 0, c = dull(st.leg, k), w = st.thin ? .62 : 1, bo = dull(st.boot, k); tube(hip, L.k, L.a, [7.6 * w, 6.9 * w, 5.3 * w, 5.1 * w, 5 * w, 3.6 * w], c, mix(c, '#ffffff', far ? .05 : .2), dull(c, .45));
    const up = mid(L.a, L.k, .52); ribbon(g, [up, mid(L.a, L.k, .25), L.a], tubeW(st.thin ? [4, 3.6, 3.8] : [5.9, 5.1, 4.9])); fill(grad([up[0] - 6, 0], [up[0] + 6, 0], dull(bo, .5), bo, mix(bo, '#ffffff', .18)));
    g.save(); g.translate(L.a[0], L.a[1]); g.rotate(L.r); path(g => { g.moveTo(-5, -4); g.bezierCurveTo(-6.4, 0, -6, 4, -5.4, 5); g.lineTo(11.6, 5); g.bezierCurveTo(13.4, 2, 10.6, -.6, 6.4, -1.4); g.bezierCurveTo(4.8, -2, 4.8, -4, 4.6, -5); g.closePath(); }); fill(grad([-6, 0], [12, 0], dull(bo, .35), bo, mix(bo, '#ffffff', .22))); g.fillStyle = dull(bo, .7); g.fillRect(-5.8, 3.9, 17.8, 1.7); g.restore();
    if (!st.thin) { const e = mid(L.a, L.k, .5), d = Math.atan2(L.k[1] - L.a[1], L.k[0] - L.a[0]); g.save(); g.translate(e[0], e[1]); g.rotate(d + Math.PI / 2); path(g => g.roundRect ? g.roundRect(-6.3, -1.7, 12.6, 3.8, 1.6) : g.rect(-6.3, -1.7, 12.6, 3.8)); fill(mix(bo, '#d8b08a', far ? .16 : .38), .6); g.restore(); }
  }
  function armDraw(A, st, far, dress) {
    const k = far ? .42 : 0, c = dull(st.coat, k), w = st.thin ? .62 : st.wide || 1; { const d = hyp(A.e[0] - A.s[0], A.e[1] - A.s[1]) || 1, u = [(A.e[0] - A.s[0]) / d, (A.e[1] - A.s[1]) / d]; path(g => g.arc(A.s[0] + u[0] * 1.4, A.s[1] + u[1] * 1.4, 6.3 * w, 0, TAU)); fill(c, .7); } tube(down(A.s, 2, Math.atan2(A.e[0] - A.s[0], A.e[1] - A.s[1])), A.e, mid(A.e, A.h, .9), [6.3 * w, 5.7 * w, 4.7 * w, 4.6 * w, 4.4 * w, 4.5 * w], c, far ? mix(c, '#ffffff', .05) : mix(c, st.hi, .55), dull(c, .42)); { g.save(); path(g => g.arc(A.s[0], A.s[1], 5.6 * w, 0, TAU)); g.fillStyle = far ? c : mix(c, st.hi, .12); g.fill(); g.restore(); }
    const cf = mid(A.e, A.h, .82), d = Math.atan2(A.h[1] - A.e[1], A.h[0] - A.e[0]); g.save(); g.translate(cf[0], cf[1]); g.rotate(d); if (!st.dry) { path(g => g.rect(-1.6, -4.9 * w, 3.6, 9.8 * w)); fill(far ? dull(st.coat2, .2) : mix(st.coat, st.coat2, .4), .6); } const sk = dull(st.skin, far ? .32 : 0); path(g => { g.moveTo(st.dry ? -3 : 1.6, -2.6); g.bezierCurveTo(5, -3.6, 7.8, -2.4, 7.6, 0); g.bezierCurveTo(7.6, 2.6, 4.4, 3.4, st.dry ? -3 : 1.6, 2.8); g.closePath(); }); fill(sk, .6);
    if (st.dry) { g.strokeStyle = sk; g.lineCap = 'round'; for (let i = -1; i < 3; i++) { g.lineWidth = 1.5; g.beginPath(); g.moveTo(5, i * 1.5 - .6); g.quadraticCurveTo(10, i * 2.6 - 1, 13 + (i & 1), i * 2.8 + 2.5); g.stroke(); } } else { path(g => { g.moveTo(3, -2.4); g.quadraticCurveTo(6.2, -4.4, 7, -2.6); g.quadraticCurveTo(5.4, -1.4, 4, -1.2); }); fill(sk, .5); } g.restore();
  }
  function human(s) {
    const st = STYLE[s.style], h = st.h, t = s.t || 0, J = pose(s), Q = B.Q, hip = J.hip, sh = J.sh, W = st.wide || (st.thin ? .82 : 1);
    g.setTransform(Q, 0, 0, Q, 0, 0); g.clearRect(0, 0, R * 2, R * 2); g.translate(R - s.x, R + 62 - s.y); g.lineCap = g.lineJoin = 'round';                 // world coords
    const hairBack = () => { if (!s.hair || !st.locks) return; for (const [o, w, c] of [[-2.4, 5.6, dull(st.hair, .25)], [1.6, 5.4, st.hair], [0, 3, mix(st.hair, st.hair2, .35)]]) { ribbon(g, s.hair.map((p, i) => [p[0] + o * (1 - i * .08) + sin(t * 2 + i + o) * i * .22, p[1] + Math.abs(o) * .4]), q => w * (1 - q * .82) + .3); fill(c, .5, .35); } };
    const tail = () => { if (!s.tail || !st.tail) return; const c = s.tail; ribbon(g, c, q => 3.4 + q * 2.4 + sin(q * 9 - t * 6) * .5); fill(grad(c[0], c[c.length - 1], st.scarf2, st.scarf, st.scarf), .7); g.strokeStyle = rgba(st.scarf2, .8); g.lineWidth = 1.5; for (const i of [5, 6]) { const a = c[i], b = c[i + 1] || c[i], d = Math.atan2(b[1] - a[1], b[0] - a[0]) + Math.PI / 2; g.beginPath(); g.moveTo(a[0] - cos(d) * 5, a[1] - sin(d) * 5); g.lineTo(a[0] + cos(d) * 5, a[1] + sin(d) * 5); g.stroke(); } const e = c[7], f = c[6], d = Math.atan2(e[1] - f[1], e[0] - f[0]); g.strokeStyle = st.scarf; g.lineWidth = 1; for (let i = -3; i <= 3; i++) { g.beginPath(); g.moveTo(e[0] - sin(d) * i * 1.7, e[1] + cos(d) * i * 1.7); g.lineTo(e[0] - sin(d) * i * 1.9 + cos(d) * 4.6, e[1] + cos(d) * i * 1.9 + sin(d) * 4.6); g.stroke(); } };
    if (!st.dress) hairBack(); tail();
    const fx = Math.sign(s.fx || s.face) * Math.max(.22, Math.abs(s.fx ?? s.face)); g.translate(s.x, s.y); g.scale(fx * h, h); if (s.swim) { g.translate(0, -50); g.rotate(s.ang * s.swim); g.translate(0, 50); }
    // the hem follows the thighs, and lags behind the body
    const len = st.len, hy = hip[1] + len * (1 - s.kneel * .3) , at = L => { const d = L.k[1] - hip[1]; return lerp(hip[0], L.k[0], clamp(len / Math.max(6, d), 0, st.dress ? 1.1 : 1)); }, xs = [lerp(at(J.n), J.n.k[0] + 1, s.kneel), at(J.f)], sway = (s.sway || 0) * (1 - s.swim) * len * .32, lift = s.air * clamp(s.vy / 500) * 7, fl = st.dress ? 5 : 2.4;
    const hf = Math.max(...xs, 1) + (6 + fl) * W - Math.max(0, sway) * .2, hb = Math.min(...xs, -1) - (6.4 + fl) * W - sway - lift * .6, hyF = hy - lift * .5 + Math.max(0, xs[0] - 6) * -.18, hyB = hy - lift - Math.abs(sway) * .35;
    armDraw(J.af, st, 1);
    // far side of the skirt, legs, near side
    path(g => { g.moveTo(hip[0] - 7 * W, hip[1] - 4); g.lineTo(hb + 3, hyB + 1.5); g.quadraticCurveTo((hf + hb) / 2, hy + 3.4, hf - 1, hyF + 2); g.lineTo(hip[0] + 7 * W, hip[1] - 4); g.closePath(); }); fill(dull(st.coat2, .35), .6);
    leg(J.f, [hip[0] + 1.2, hip[1]], st, 1); leg(J.n, [hip[0] - .6, hip[1]], st, 0);
    if (st.hood) { path(g => { g.moveTo(J.neck[0] - 9, J.neck[1] + 9); g.bezierCurveTo(J.neck[0] - 17, J.neck[1] + 5, J.neck[0] - 14, J.neck[1] - 7, J.neck[0] - 3, J.neck[1] - 6); g.lineTo(J.neck[0] + 2, J.neck[1] + 5); g.closePath(); }); fill(grad([J.neck[0] - 15, 0], [J.neck[0], 0], dull(st.coat2, .2), st.coat)); }
    // body: along the spine, widest at the chest, in at the waist, out to the hem
    const ax = sin(J.lean), ay = -cos(J.lean), sp = (u, o) => [hip[0] + ax * u - ay * o, hip[1] + ay * u + ax * o], bk = u => sp(u, -W), T = st.thin && !st.dress ? .78 : 1;
    path(g => { const a = sp(33, -3.4), b = sp(29.5, -9.4 * W * T), c = sp(16, -9.6 * W * T), d = sp(3, -7.4 * W * T), i = sp(3, 7.2 * W * T), j = sp(17, 9.6 * W * T), k = sp(29, 7.6 * W * T), l = sp(33, 3.2);
      g.moveTo(...a); g.quadraticCurveTo(...b, ...c); g.quadraticCurveTo(...sp(8, -8.4 * W * T), ...d); g.quadraticCurveTo(lerp(d[0], hb, .4), lerp(d[1], hyB, .55), hb, hyB);
      if (st.rag) { const n = 7; for (let q = 1; q <= n; q++) { const x = lerp(hb, hf, q / n), y = lerp(hyB, hyF, q / n); g.lineTo(x - (hf - hb) / n * .5, y + 2 + hash(q * 3 + h * 7) * 9); g.lineTo(x, y - 2 - hash(q) * 6); } } else { g.quadraticCurveTo(lerp(hb, hf, .3), lerp(hyB, hyF, .3) + 4, lerp(hb, hf, .55), lerp(hyB, hyF, .55) + 1.6); g.quadraticCurveTo(lerp(hb, hf, .8), lerp(hyB, hyF, .8) + 3.4, hf, hyF); }
      g.quadraticCurveTo(lerp(i[0], hf, .5), lerp(i[1], hyF, .45), ...i); g.quadraticCurveTo(...sp(9, 8.6 * W * T), ...j); g.quadraticCurveTo(...k, ...l); g.closePath(); });
    fill(grad(sp(14, -13 * W), sp(14, 13 * W), dull(st.coat2, .25), st.coat2, st.coat, st.coat, mix(st.coat, st.hi, .6)), .9, .6);
    g.save(); g.clip(); // folds, dirt, light: only inside the coat
    { const d = g.createLinearGradient(0, hip[1] - 6, 0, hy + 6); d.addColorStop(0, rgba(st.coat2, 0)); d.addColorStop(1, rgba(dull(st.coat2, .3), .6)); g.fillStyle = d; g.fillRect(-60, hip[1] - 6, 120, 70); }
    for (let i = 0; i < 5; i++) { const u = (i + .6) / 5, a = sp(2, lerp(-6, 6, u) * W), b = [lerp(hb, hf, u), lerp(hyB, hyF, u) + 4]; g.strokeStyle = i % 2 ? rgba(dull(st.coat2, .4), .55) : rgba(st.hi, .28); g.lineWidth = i % 2 ? 1.7 : 1.3; g.beginPath(); g.moveTo(...a); g.quadraticCurveTo(lerp(a[0], b[0], .3), lerp(a[1], b[1], .6), ...b); g.stroke(); }
    g.strokeStyle = rgba(dull(st.coat2, .4), .5); g.lineWidth = 1.4; for (const [u, o, v, e] of [[21, -8, 17, -1], [14, -8, 11, 1], [10, 8, 7, 1]]) { g.beginPath(); g.moveTo(...sp(u, o * W)); g.quadraticCurveTo(...sp((u + v) / 2 - 1.6, (o + e) / 2 * W), ...sp(v, e * W)); g.stroke(); }
    g.strokeStyle = rgba(st.hi, .5); g.lineWidth = 2; g.beginPath(); g.moveTo(...sp(30, 5.4 * W)); g.quadraticCurveTo(...sp(22, 9.4 * W), ...sp(12, 7.6 * W)); g.stroke();
    if (!st.dress && !st.dry) { const e = [lerp(hb, hf, .8), hyF + 4]; g.strokeStyle = rgba(dull(st.coat2, .4), .8); g.lineWidth = 1.2; g.beginPath(); g.moveTo(...sp(30, 2.6 * W)); g.quadraticCurveTo(...sp(12, 5 * W), ...sp(0, 4 * W)); g.lineTo(...e); g.stroke(); g.fillStyle = st.scarf; for (let i = 0; i < 4; i++) { const q = sp(24 - i * 7, 5.8 * W - (i === 3 ? .6 : 0)); g.beginPath(); g.arc(q[0], q[1], 1.35, 0, TAU); g.fill(); } }
    if (st.net) { g.strokeStyle = rgba('#c8a886', .55); g.lineWidth = .7; for (let i = -9; i < 9; i++) { g.beginPath(); g.moveTo(...sp(34, i * 4)); g.lineTo(...sp(-20, i * 4 + 26)); g.moveTo(...sp(34, i * 4)); g.lineTo(...sp(-20, i * 4 - 26)); g.stroke(); } }
    if (st.salt || st.dry) { g.strokeStyle = rgba(st.salt ? '#74747f' : '#160c0a', .6); g.lineWidth = .9; for (let i = 0; i < 9; i++) { let q = sp(30 - i * 6.5, (hash(i) - .5) * 15); g.beginPath(); g.moveTo(...q); for (let j = 0; j < 3; j++) { q = [q[0] + (hash(i * 5 + j) - .4) * 9, q[1] + hash(i + j * 7) * 6]; g.lineTo(...q); } g.stroke(); } } g.restore();
    // belt, bag
    if (st.dress) { path(g => { g.moveTo(...sp(5, -8 * W)); g.lineTo(...sp(5, 8 * W)); g.lineTo(...sp(2, 7.8 * W)); g.lineTo(...sp(2, -8 * W)); g.closePath(); }); fill(st.scarf2, .5); }
    if (st.bag) { const b = [sp(-2, -9)[0] - (s.sway || 0) * 3, sp(-2, -9)[1] + 2]; g.strokeStyle = '#4a2f24'; g.lineWidth = 2; g.beginPath(); g.moveTo(...sp(30, 3)); g.quadraticCurveTo(...sp(14, -2), b[0] + 2, b[1]); g.stroke(); g.save(); g.translate(b[0], b[1]); g.rotate(.12 + (s.sway || 0) * .3); path(g => { g.moveTo(-7, -2); g.lineTo(7, -2); g.quadraticCurveTo(8, 9, 5.6, 10.4); g.lineTo(-5.6, 10.4); g.quadraticCurveTo(-8, 9, -7, -2); g.closePath(); }); fill(grad([-8, 0], [8, 0], '#3f271f', '#8a5c3c'), .8); path(g => { g.moveTo(-7.4, -2.6); g.lineTo(7.4, -2.6); g.quadraticCurveTo(7, 4.4, 0, 5); g.quadraticCurveTo(-7, 4.4, -7.4, -2.6); }); fill('#74492f', .7); g.fillStyle = '#e0b060'; g.fillRect(-1.2, 3.2, 2.4, 3); g.restore(); }
    if (st.dress) { const m = g.getTransform(); g.setTransform(Q, 0, 0, Q, (R - s.x) * Q, (R + 62 - s.y) * Q); hairBack(); g.setTransform(m); }
    if (st.shawl) { path(g => { g.moveTo(...sp(35, -4)); g.bezierCurveTo(...sp(30, -15 * W), ...sp(14, -15 * W), ...sp(10, -12 * W)); g.quadraticCurveTo(...sp(13, 0), ...sp(9, 10 * W)); g.bezierCurveTo(...sp(20, 13 * W), ...sp(31, 9 * W), ...sp(35, 4)); g.closePath(); }); fill(grad(sp(20, -14), sp(20, 12), dull(st.scarf2, .3), st.scarf2, st.scarf), .8); g.strokeStyle = rgba(st.scarf2, .9); g.lineWidth = 1; for (let i = 0; i < 9; i++) { const q = sp(11 + (i % 2), lerp(-11, 9, i / 8) * W); g.beginPath(); g.moveTo(...q); g.lineTo(q[0] - .6, q[1] + 5); g.stroke(); } }
    face(s, st, J);
    // scarf round the neck
    if (!st.shawl && !st.net && !st.ghost) { const n = J.neck; g.save(); g.translate(n[0] + .8, n[1] - .6); g.rotate(J.lean * .8); path(g => { g.moveTo(-8.6 * W, .4); g.bezierCurveTo(-9 * W, -5, 8 * W, -6, 8.8 * W, -.4); g.bezierCurveTo(9.4 * W, 5.4, -8 * W, 6.4, -8.6 * W, .4); g.closePath(); }); fill(grad([-9, 0], [9, 0], st.scarf2, st.scarf, mix(st.scarf, '#ffffff', .25)), .8); g.strokeStyle = rgba(dull(st.scarf2, .3), .7); g.lineWidth = 1; for (const o of [-1.4, 1.4]) { g.beginPath(); g.moveTo(-7.6 * W, o); g.quadraticCurveTo(0, o + 3.4, 8 * W, o - 1.2); g.stroke(); } g.restore(); }
    if (s.hold === 'bebek') { const q = mid(J.an.h, J.af.h), x = q[0] + 1, y = q[1] - 5; path(g => { g.ellipse(x, y, 13, 7.6, -.32, 0, TAU); }); fill(grad([x - 12, y + 6], [x + 10, y - 8], '#b9a98e', '#f6ecd8'), .8); g.strokeStyle = rgba('#8a7a62', .7); g.lineWidth = 1; for (let i = -1; i < 2; i++) { g.beginPath(); g.moveTo(x - 10, y + 4 + i * 2); g.quadraticCurveTo(x, y + 3 + i * 3, x + 6, y - 5 + i * 2); g.stroke(); } path(g => g.arc(x + 8.6, y - 5.4, 5, 0, TAU)); fill('#eec0a2', .7); g.strokeStyle = INK; g.lineWidth = .7; g.beginPath(); g.arc(x + 10.4, y - 5, 1.2, .2, 2.8); g.stroke(); }
    if (s.hold === 'fener') { g.save(); g.translate(...J.an.h); g.rotate(-s.ang * s.swim + (s.lw || 0)); lantern(g, s.lamp); g.restore(); }
    if (s.hold === 'defter') { const q = mid(J.an.h, J.af.h); g.save(); g.translate(q[0] + 2, q[1] - 2); g.rotate(-.3); path(g => { g.moveTo(-9, 1); g.lineTo(0, 4); g.lineTo(9, 1); g.lineTo(9, -7); g.lineTo(0, -4); g.lineTo(-9, -7); g.closePath(); }); fill('#eadcbc', .8); g.restore(); }
    armDraw(J.an, st, 0);
    if (st.dress && st.ghost) { g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = 'destination-out'; const y0 = (R + 62 - 42 * h) * Q, d = g.createLinearGradient(0, y0, 0, (R + 62) * Q); d.addColorStop(0, 'rgba(0,0,0,0)'); d.addColorStop(1, '#000'); g.fillStyle = d; g.fillRect(0, y0, R * 2 * Q, R * 2 * Q); g.globalCompositeOperation = 'source-over'; }
  }
  function face(s, st, J) {
    const o = headAt(J, st)(0, 0), t = s.t || 0, m = s.mood || 0, shut = s.blink || s.shut, talk = s.talk || G.talker && G.mode !== 'tab' && G.talker === VOICE[s.style] ? .35 + .65 * Math.abs(sin(t * 13) * sin(t * 7.3)) : 0; 
    tube([J.neck[0] - .6, J.neck[1] + 3], [J.neck[0], J.neck[1] - 1], [o[0] - 1.6, o[1] + 5], [4.4, 4.2, 4, 4, 4, 4], mix(st.skin, st.skin2, .5), st.skin, st.skin2);
    g.save(); g.translate(...o); g.rotate(J.head); g.scale(st.hs, st.hs);
    if (st.locks) { path(g => { g.moveTo(-3, -13); g.bezierCurveTo(-15, -13, -15.4, 0, -12.4, 8); g.bezierCurveTo(-11, 13, -4, 12, -1, 8); g.closePath(); }); fill(grad([-14, 0], [0, 0], dull(st.hair, .3), st.hair), .7); }
    // profile, a little turned towards us
    path(g => { g.moveTo(-6.6, -6); g.bezierCurveTo(-6, -13.4, 6.6, -14, 9, -7.6); g.bezierCurveTo(9.7, -5.6, 9.4, -4.2, 9.5, -2.8); if (st.beard || st.dry) g.bezierCurveTo(11.4, -.8, 13.4, 1.4, 12.2, 2.4); else g.bezierCurveTo(9.8, -1.2, 11.5, .5, 10.9, 1.5); g.bezierCurveTo(10.3, 2.2, 9.7, 2.3, 9.8, 3.1); g.bezierCurveTo(10.3, 3.8, 10.1, 4.9, 9.6, 5.4); g.bezierCurveTo(10.4, 7.4, 9, 9.8, 6.4, 10.1); g.bezierCurveTo(2.6, 10.4, -2.4, 7.4, -4, 3); g.closePath(); });
    fill(grad([-6, 6], [10, -5], st.skin2, mix(st.skin2, st.skin, .75), st.skin, mix(st.skin, '#ffffff', .12)), .8, .55);
    if (!st.ghost && !st.dry && !st.salt) { g.fillStyle = rgba('#e2574a', .26); g.beginPath(); g.ellipse(5.4, 4, 2.8, 1.7, -.1, 0, TAU); g.fill(); g.fillStyle = rgba('#d8604e', .2); g.beginPath(); g.arc(11, 1, 1.3, 0, TAU); g.fill(); }
    // eye
    if (st.dry) { g.fillStyle = '#0c0605'; g.beginPath(); g.ellipse(6, -1.4, 3, 3.3, .2, 0, TAU); g.fill(); g.beginPath(); g.ellipse(8.2, 6.2, 2, s.awake ? 3.2 + talk : 1.4, .15, 0, TAU); g.fill(); g.strokeStyle = rgba('#160b08', .6); g.lineWidth = .8; for (const q of [[2, 1, 4, 4, 3.6, 7], [0, -8, 3, -6, 4, -10], [-3, 0, -1, 3, -2, 6]]) { g.beginPath(); g.moveTo(q[0], q[1]); g.lineTo(q[2], q[3]); g.lineTo(q[4], q[5]); g.stroke(); } if (s.awake) { g.fillStyle = mix('#ff9a3c', '#c8fff4', clamp(s.heal || 0)); g.beginPath(); g.arc(6.4, -1.2, 1.3, 0, TAU); g.fill(); } }
    else { if (shut) { g.strokeStyle = INK; g.lineWidth = 1; g.beginPath(); g.arc(6.3, -1.8, 2, .3, 2.6); g.stroke(); } else { g.fillStyle = '#fffaf2'; g.beginPath(); g.ellipse(6.3, -.7, 2.5, 2.9, .05, 0, TAU); g.fill(); g.fillStyle = st.ghost ? '#2f9fb4' : st.salt ? '#8a8a96' : '#4a2c22'; g.beginPath(); g.ellipse(6.95, -.5 + (s.look || 0) * -.6, 1.65, 2.45, .05, 0, TAU); g.fill(); g.fillStyle = '#140a10'; g.beginPath(); g.ellipse(7.1, -.5, .95, 1.55, 0, 0, TAU); g.fill(); g.fillStyle = '#ffffff'; g.beginPath(); g.arc(7.6, -1.6, .75, 0, TAU); g.fill(); g.strokeStyle = INK; g.lineWidth = 1.05; g.beginPath(); g.moveTo(3.6, -1.6); g.quadraticCurveTo(5.8, -4.9, 8.9, -2.9); g.stroke(); }
      g.strokeStyle = st.beard ? st.hair : st.hair; g.lineWidth = st.beard ? 1.9 : 1.15; g.beginPath(); g.moveTo(3, -5.6 + m * .4); g.quadraticCurveTo(5.8, -7.6 - m * .2, 8.9, -6.1 - m * 1.1); g.stroke();
      if (!st.beard) { if (talk) { g.fillStyle = '#6b2028'; g.beginPath(); g.ellipse(8.3, 5.2, 1.3, .5 + talk * 1.3, 0, 0, TAU); g.fill(); } else { g.strokeStyle = rgba('#7a2c30', .85); g.lineWidth = .95; g.beginPath(); g.moveTo(6.9, 4.9 + m * .5); g.quadraticCurveTo(8.2, 5.9 - m * .9, 9.6, 5 + m * .2); g.stroke(); } }
      else { g.strokeStyle = rgba(st.skin2, .9); g.lineWidth = .8; for (const q of [[2, -2.6, 3.4, -1.6], [2.2, .6, 3.6, -.2]]) { g.beginPath(); g.moveTo(q[0], q[1]); g.lineTo(q[2], q[3]); g.stroke(); } } }
    if (st.beard) { path(g => { g.moveTo(-5.4, -2); g.bezierCurveTo(-3, 2.6, 1, 2.6, 5, 2.8); g.bezierCurveTo(8, 1.8, 11, 2.6, 11.8, 4.4); g.bezierCurveTo(12, 8, 12.4, 12, 8.4, 18.6); g.bezierCurveTo(6, 21, 2, 18, -.6, 13.6); g.bezierCurveTo(-4, 9, -6, 4, -5.4, -2); g.closePath(); }); fill(grad([-5, 10], [11, 4], st.hair2, st.hair, mix(st.hair, '#ffffff', .4)), .8); g.strokeStyle = rgba(dull(st.hair2, .3), .55); g.lineWidth = .8; for (let i = 0; i < 7; i++) { g.beginPath(); g.moveTo(-3 + i * 2.1, 4 + (i % 2)); g.quadraticCurveTo(-1 + i * 1.7, 9, 1.2 + i * 1.15, 14 + sin(i * 2) * 2); g.stroke(); } path(g => { g.moveTo(4.4, 3.4); g.quadraticCurveTo(9, 1.6, 12.6, 4.2); g.quadraticCurveTo(10, 6.4, 4.4, 3.4); }); fill(mix(st.hair, '#ffffff', .35), .5); if (talk) { g.fillStyle = '#3a1518'; g.beginPath(); g.ellipse(9, 6.4, 1.6, .5 + talk * 1.4, 0, 0, TAU); g.fill(); } }
    // ear
    path(g => g.ellipse(-2.6, .4, 2, 3, -.15, 0, TAU)); fill(mix(st.skin, st.skin2, .35), .6);
    if (st.locks) { // cap of hair, a parting, a loose lock before the ear
      path(g => { g.moveTo(9.8, -5.6); g.bezierCurveTo(11.4, -12, 6, -16.6, -2, -16.2); g.bezierCurveTo(-11, -15.8, -15, -8.6, -13.4, 1); g.bezierCurveTo(-12.8, 6, -11, 9.4, -7.4, 10.4); g.bezierCurveTo(-7.8, 6, -5.8, 3, -4.6, -.6); g.bezierCurveTo(-3, 1.4, -2.6, 4.4, -3, 8.6); g.bezierCurveTo(-.4, 5, .2, .6, -.4, -3); g.bezierCurveTo(1.6, -5.4, 3, -7.4, 4.6, -8.6); g.bezierCurveTo(6.4, -8.4, 8.2, -7.2, 9.8, -5.6); g.closePath(); });
      fill(grad([-13, 4], [8, -14], dull(st.hair, .25), st.hair, mix(st.hair, st.hair2, .55)), .8); g.strokeStyle = rgba(st.hair2, .6); g.lineWidth = .9; for (let i = 0; i < 6; i++) { g.beginPath(); g.moveTo(5 - i * 1.7, -13.6 + i * .3); g.bezierCurveTo(-2 - i * 1.4, -13 + i, -8 - i * .5, -7 + i * 1.4, -9.6 + i * .5, 2 + i); g.stroke(); }
    } else if (!st.beard && !st.hat) { path(g => { g.moveTo(8.6, -8); g.bezierCurveTo(6, -15.4, -9, -15, -8.4, -2); g.bezierCurveTo(-6, -6, 2, -9, 8.6, -8); g.closePath(); }); fill(st.hair, .6); }
    if (st.hat === 'kasket') { path(g => { g.moveTo(-8.4, -4.4); g.bezierCurveTo(-11.4, -16.4, 3, -20, 10, -12.4); g.bezierCurveTo(11.4, -10.6, 11, -9, 10.6, -7.6); g.bezierCurveTo(4, -9.6, -3, -8, -8.4, -4.4); g.closePath(); }); fill(grad([-9, -6], [9, -16], dull(st.hatC, .35), st.hatC, mix(st.hatC, '#ffffff', .22)), .9); path(g => { g.moveTo(-8.6, -4); g.bezierCurveTo(-3, -8.4, 4, -10, 11, -8); g.lineTo(11, -5.8); g.bezierCurveTo(4, -7.6, -3, -5.6, -8, -1.8); g.closePath(); }); fill(dull(st.hatC, .3), .7); path(g => { g.moveTo(7, -7.6); g.quadraticCurveTo(14, -7.8, 17, -3.8); g.quadraticCurveTo(12, -5.4, 7.4, -5.2); g.closePath(); }); fill(dull(st.hatC, .5), .7); if (!st.salt) { g.fillStyle = '#d8a850'; g.beginPath(); g.arc(8, -7.4, 1.2, 0, TAU); g.fill(); } }
    if (st.hat === 'muson') { path(g => { g.moveTo(-16, 3); g.bezierCurveTo(-12, -6, -10, -16, 0, -16.6); g.bezierCurveTo(8, -16.6, 9, -9, 15, -6); g.bezierCurveTo(6, -8, -8, -5, -16, 3); g.closePath(); }); fill(grad([-14, 0], [10, -14], dull(st.hatC, .4), st.hatC, mix(st.hatC, '#ffffff', .15)), .9); }
    if (st.salt) { g.strokeStyle = rgba('#74747f', .6); g.lineWidth = .8; for (const q of [[2, -9, 4, -6, 3, -3], [-3, 2, 0, 4, -1, 7]]) { g.beginPath(); g.moveTo(q[0], q[1]); g.lineTo(q[2], q[3]); g.lineTo(q[4], q[5]); g.stroke(); } }
    g.restore();
  }
  function lantern(g, on) {
    g.strokeStyle = '#7a5326'; g.lineWidth = 2.4; g.beginPath(); g.arc(0, 4.6, 5.4, Math.PI, 0); g.stroke(); g.strokeStyle = '#e8bd6a'; g.lineWidth = 1.2; g.stroke();
    const m = g.createLinearGradient(-7, 0, 7, 0); m.addColorStop(0, '#5f3f1e'); m.addColorStop(.5, '#d6a24e'); m.addColorStop(.7, '#f6d68a'); m.addColorStop(1, '#7a5326');
    g.fillStyle = 'rgba(170,240,235,.32)'; g.beginPath(); g.moveTo(-6, 9); g.lineTo(6, 9); g.quadraticCurveTo(8.4, 15, 6.4, 22); g.lineTo(-6.4, 22); g.quadraticCurveTo(-8.4, 15, -6, 9); g.fill();
    g.fillStyle = mix('#45b3c0', '#eafff8', on); g.beginPath(); g.moveTo(0, 9.4); g.bezierCurveTo(5, 15, 4.6, 20.4, 0, 20.4); g.bezierCurveTo(-4.6, 20.4, -5, 15, 0, 9.4); g.fill(); g.fillStyle = 'rgba(255,255,255,.8)'; g.beginPath(); g.ellipse(-1.5, 16, .8, 1.8, .2, 0, TAU); g.fill();
    g.fillStyle = m; g.beginPath(); g.moveTo(-3, 3.4); g.lineTo(3, 3.4); g.lineTo(7.4, 9); g.lineTo(-7.4, 9); g.closePath(); g.fill(); g.fillRect(-7.6, 21.4, 15.2, 3.8); g.strokeStyle = m; g.lineWidth = 1.2; g.beginPath(); for (const x of [-6.2, 6.2]) { g.moveTo(x, 8.4); g.quadraticCurveTo(x * 1.36, 15, x, 22); } g.stroke(); g.lineWidth = .8; g.beginPath(); g.moveTo(-7.4, 15); g.lineTo(7.4, 15); g.stroke();
  }
  // light the small canvas from one side and put it into a world
  function lit(to, s, rim, rd, shade, sa, tint, ta, tx = .13) {
    const { buf, rb, rg, Q } = B, w = buf.width; rg.setTransform(1, 0, 0, 1, 0, 0); rg.globalCompositeOperation = 'copy'; rg.drawImage(buf, 0, 0);
    rg.globalCompositeOperation = 'source-in'; rg.fillStyle = rim; rg.fillRect(0, 0, w, w); rg.globalCompositeOperation = 'destination-out'; rg.drawImage(buf, -rd * 1.25 * Q, 1.3 * Q);
    g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = 'source-atop'; if (tx) { g.globalAlpha = tx; g.drawImage(cloth('fiber', '#5a3a40', '#ffe9cf'), 0, 0, 512, 512, 0, 0, w, w); g.globalAlpha = 1; }
    if (sa) { const d = g.createLinearGradient(rd < 0 ? w * .35 : w * .65, 0, rd < 0 ? w * .72 : w * .28, w * .2); d.addColorStop(0, rgba(shade, 0)); d.addColorStop(.5, rgba(shade, sa * .55)); d.addColorStop(1, rgba(shade, Math.min(1, sa * 1.7))); g.fillStyle = d; g.fillRect(0, 0, w, w); } if (ta) { g.fillStyle = rgba(tint, ta); g.fillRect(0, 0, w, w); }
    g.globalAlpha = .9; g.drawImage(rb, 0, 0); g.globalAlpha = 1; g.globalCompositeOperation = 'source-over';
    to.save(); to.globalAlpha *= s.a; to.drawImage(buf, s.x - R, s.y - R - 62, R * 2, R * 2); to.restore();
  }
  const use = big => { if (big && !BIG) BIG = mk(6); B = big ? BIG : SMALL; g = B.g; };
  // P: palette of the world it stands in
  function draw(to, s, P) { const st = STYLE[s.style]; use(s.big); human(s); if (st.ghost) { to.save(); to.globalAlpha *= .8; lit(to, s, '#ffffff', 1, '#49e0dd', .2, '#7fe9e0', .12, 0); to.restore(); } else if (P.wet) lit(to, s, P.rim, P.rd, '#0b4a62', .16, '#4fd0c8', .05); else lit(to, s, P.rim, P.rd, P.dark, .15); use(0); }

  function thirsty(to, z, P, t) {
    const heal = clamp(z.heal), k = (z.kind ?? Math.floor(z.seed)) % 3, s = z.act ||= actor('susuz' + k, z.x, z.y), j = Math.floor(t * 9 + z.seed), w = z.awake ? 1 : 0; use(0);
    Object.assign(s, { x: z.x, y: z.y, face: z.face, ph: z.ph, awake: z.awake, heal, near: z.near, a: z.a, dry: 1, run: approach(s.run, z.moving ? 1 : 0, .06), vx: 60, talk: z.awake && z.near > .4, nod: w ? (hash(j) - .5) * .14 : .28 + sin(t * .6 + z.seed) * .04, kneel: w ? approach(s.kneel, 0, .02) : z.sit ? 1 : 0 });
    const dt = clamp(t - (z.pt ?? t), 0, .05); z.pt = t; s.fx = s.face; const ph = s.ph; tick(s, dt, t, { wind: -50, wet: P.wet }); s.ph = ph; human(s);
    g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = 'source-atop'; g.globalAlpha = .62 * (1 - heal); g.drawImage(cloth('crack', '#1c0f0b', '#b8967a'), (z.seed * 50) % 90 - 90, -30, 860, 860); g.globalAlpha = 1; g.globalCompositeOperation = 'source-over';
    lit(to, s, heal > .3 ? '#e4fff6' : P.rim, P.rd, P.dark, .3 * (1 - heal), '#7ff0e4', heal * .72, 0); const J = pose(s), e = headAt(J, STYLE[s.style])(6.4, -1.2); return s.P(e[0], e[1]);
  }

  // the whale, painted once and bent as it swims
  let wh; function whaleArt() {
    if (wh) return wh; const c = canvas(1560, 560), g = c.getContext('2d'), r = rng(5); g.fillStyle = '#000';
    g.beginPath(); g.moveTo(1500, 250); g.bezierCurveTo(1470, 130, 1180, 70, 900, 96); g.bezierCurveTo(640, 118, 420, 190, 210, 238); g.bezierCurveTo(130, 220, 60, 160, 10, 150); g.bezierCurveTo(40, 210, 70, 250, 110, 268); g.bezierCurveTo(70, 290, 40, 340, 20, 400); g.bezierCurveTo(90, 380, 160, 330, 220, 300); g.bezierCurveTo(480, 370, 760, 440, 1040, 430); g.bezierCurveTo(1300, 420, 1500, 370, 1500, 250); g.fill();
    g.beginPath(); g.moveTo(520, 140); g.quadraticCurveTo(470, 90, 430, 92); g.quadraticCurveTo(460, 130, 455, 172); g.fill(); const body = canvas(1560, 560); body.getContext('2d').drawImage(c, 0, 0);
    g.globalCompositeOperation = 'source-atop'; const d = g.createLinearGradient(0, 80, 0, 440); d.addColorStop(0, '#12506a'); d.addColorStop(.5, '#1d7d92'); d.addColorStop(.62, '#8fd9d2'); d.addColorStop(1, '#d8f6ec'); g.fillStyle = d; g.fillRect(0, 0, 1560, 560);
    g.globalAlpha = .3; g.drawImage(cloth('stone', '#0b3a50', '#d0fff4'), 0, 0, 1560, 560); g.globalAlpha = 1; for (let i = 0; i < 90; i++) stamp(g, pick(r, LONG), r() < .5 ? '#0c3f58' : '#7fe0d8', r() * 1560, 80 + r() * 240, 160 + r() * 200, 10 + r() * 20, -.08, .2);
    g.strokeStyle = 'rgba(12,70,92,.55)'; g.lineWidth = 4; for (let i = 0; i < 9; i++) { g.beginPath(); g.moveTo(1470 - i * 14, 318 + i * 11); g.quadraticCurveTo(1100, 380 + i * 11, 780 + i * 16, 372 + i * 7); g.stroke(); }
    // a long jaw, a small old eye, knobs and barnacles, scars
    g.strokeStyle = '#0a3248'; g.lineWidth = 5; g.lineCap = 'round'; g.beginPath(); g.moveTo(1502, 246); g.bezierCurveTo(1430, 262, 1330, 250, 1262, 286); g.quadraticCurveTo(1226, 306, 1196, 338); g.stroke(); g.strokeStyle = 'rgba(216,246,236,.35)'; g.lineWidth = 3; g.beginPath(); g.moveTo(1498, 254); g.bezierCurveTo(1430, 270, 1332, 258, 1266, 294); g.stroke();
    g.fillStyle = 'rgba(8,46,66,.65)'; g.beginPath(); g.ellipse(1190, 300, 30, 20, .3, 0, TAU); g.fill(); g.fillStyle = '#04141f'; g.beginPath(); g.ellipse(1191, 302, 12, 9.5, .2, 0, TAU); g.fill(); g.fillStyle = '#c8f4ea'; g.beginPath(); g.arc(1195, 298, 2.8, 0, TAU); g.fill(); g.strokeStyle = '#0a3248'; g.lineWidth = 3; for (const [o, w] of [[-17, 25], [16, 21], [25, 15]]) { g.beginPath(); g.moveTo(1190 - w, 302 + o * .5); g.quadraticCurveTo(1190, 302 + o * 1.25, 1190 + w, 304 + o * .5); g.stroke(); }
    for (let i = 0; i < 26; i++) { const x = 1240 + r() * 235, y = lerp(150, 205, (x - 1240) / 235) + r() * 46, q = 3 + r() * 5; g.fillStyle = 'rgba(10,50,72,.6)'; g.beginPath(); g.arc(x + 1.5, y + 2, q, 0, TAU); g.fill(); g.fillStyle = '#5fb4bc'; g.beginPath(); g.arc(x, y, q * .8, 0, TAU); g.fill(); }
    for (const [cx, cy] of [[1440, 330], [1080, 372], [900, 130], [330, 250]]) for (let i = 0; i < 11; i++) { const a = r() * TAU, d = r() * 34, q = 3 + r() * 6; g.fillStyle = '#e8efe0'; g.beginPath(); g.arc(cx + cos(a) * d, cy + sin(a) * d * .6, q, 0, TAU); g.fill(); g.fillStyle = '#5a7a80'; g.beginPath(); g.arc(cx + cos(a) * d, cy + sin(a) * d * .6, q * .42, 0, TAU); g.fill(); }
    g.strokeStyle = 'rgba(216,246,236,.4)'; g.lineWidth = 2; for (let i = 0; i < 16; i++) { const x = 380 + r() * 760, y = 130 + r() * 150, a = -.5 + r(); g.beginPath(); g.moveTo(x, y); g.quadraticCurveTo(x + 30 * cos(a), y + 30 * sin(a) - 8, x + (50 + r() * 60) * cos(a), y + 60 * sin(a)); g.stroke(); }
    const star = []; for (let i = 0; i < 130; i++) { const x = 260 + r() * 1100, y = 130 + r() * 150; star.push([x, y, 1 + r() ** 3 * 5, r() * 9]); }
    const fin = canvas(420, 260), f = fin.getContext('2d'); f.beginPath(); f.moveTo(408, 34); f.bezierCurveTo(352, 118, 214, 222, 12, 250); for (let i = 0; i < 9; i++) { const u = i / 8; f.quadraticCurveTo(28 + u * 270 - 2, 214 - Math.pow(u, .8) * 190 - 14, 44 + u * 280, 196 - Math.pow(u, .75) * 184); } f.closePath(); f.fillStyle = '#15627a'; f.fill(); { const q = f.createLinearGradient(60, 40, 220, 240); q.addColorStop(.35, 'rgba(216,246,236,0)'); q.addColorStop(1, 'rgba(216,246,236,.85)'); f.globalCompositeOperation = 'source-atop'; f.fillStyle = q; f.fillRect(0, 0, 420, 260); } f.globalCompositeOperation = 'source-atop'; for (let i = 0; i < 12; i++) stamp(f, pick(r, LONG), '#7fe0d8', 60 + r() * 320, 40 + r() * 180, 200, 16, -.7, .25);
    return wh = { c, star, fin };
  }
  function whale(to, em, x, y, s, t, face = 1, a = 1, tilt = 0) {
    const w = whaleArt(), n = 78, dx = 20, bend = u => sin(t * 1.25 - u * 2.6) * 58 * (1 - u) ** 1.7 + sin(t * 1.25) * 8;
    for (const [q, e] of [[to, 0], [em, 1]]) { if (!q) continue; q.save(); q.translate(x, y); q.rotate(tilt * face); q.scale(face * s, s); q.translate(-900, -270); q.globalAlpha *= a;
      if (e) for (const [sx, sy, r, k] of w.star) { q.globalAlpha = a * (.35 + .65 * sin(t * 1.6 + k) ** 2); const v = sy + bend(sx / 1560); q.fillStyle = '#9ffff0'; q.beginPath(); q.arc(sx, v, r, 0, TAU); q.fill(); }
      else { for (let i = 0; i < n; i++) { const u = i / n; q.drawImage(w.c, i * dx, 0, dx + 1.5, 560, i * dx, bend(u), dx + 1.5, 560); } q.save(); q.translate(1010, 372 + bend(.65)); q.rotate(sin(t * 1.25 + 1) * .28 - .1); q.drawImage(w.fin, -390, -20); q.restore(); }
      q.restore(); }
  }

  // Susuzluk: the shape the sea left behind. A dry wave that crawls on its arms, with a hollow where its face should be
  function thirst(to, em, x, y, t, k = 1) {
    const hx = x - 78 + sin(t * 1.1) * 14, hy = y - 96 + sin(t * 1.7) * 16, open = .5 + .5 * sin(t * 1.9);
    if (to) {
      const r = rng(3); to.save(); to.lineCap = to.lineJoin = 'round';
      const arm = (i, back) => { // reach, plant, drag
        const u = (t * .62 + i * .37) % 1, rch = u < .4 ? smooth(u / .4) : 1 - smooth((u - .4) / .6), up = u < .4 ? sin(u / .4 * Math.PI) : 0, s0 = [x - 210 + (i % 3) * 34, y - 170 + i * 62], hd = [x + lerp(-20, 205 - i * 12, rch), y + [-150, 86, 100, -30, 96][i] - up * 130 + (i % 3 ? 0 : sin(t * 2 + i) * 30)], el = joint(s0, hd, 190, 190, -1), c = back ? '#23110d' : '#0b0505';
        ribbon(to, [s0, mid(s0, el), el, mid(el, hd), hd], tubeW([4, 30, 20, 14, 8])); to.fillStyle = c; to.fill(); to.strokeStyle = '#5a3020'; to.lineWidth = 2; to.beginPath(); to.moveTo(...mid(s0, el)); to.quadraticCurveTo(...el, ...mid(el, hd)); to.stroke();
        const a = Math.atan2(hd[1] - el[1], hd[0] - el[0]); for (let f = -2; f <= 2; f++) { const b = a + f * .34 + .25, l = 52 - Math.abs(f) * 7, m = [hd[0] + cos(b - .3) * l * .55, hd[1] + sin(b - .3) * l * .55], n = [m[0] + cos(b + .55) * l * .7, m[1] + sin(b + .55) * l * .7]; ribbon(to, [hd, m, n], q => 6.4 * (1 - q) + .6); to.fillStyle = c; to.fill(); } };
      arm(3, 1); arm(4, 1);
      // the body is a wave of dust
      const crest = []; for (let i = 0; i <= 12; i++) { const u = i / 12; crest.push([x - 560 + u * 600 + sin(t * 1.4 + u * 5) * 12, y - 250 - sin(u * Math.PI * .86) * 260 + u * u * u * 150 + cos(t * 1.8 + i) * 9]); }
      to.fillStyle = '#070304'; to.beginPath(); to.moveTo(x - 1800, y + 900); to.lineTo(x - 1800, y - 700); to.lineTo(x - 700, y - 360); curve(to, crest, false); to.quadraticCurveTo(x + 58, y - 170, x + 4, y - 176); to.quadraticCurveTo(x + 46, y - 40, x + 12, y + 60); to.quadraticCurveTo(x + 40, y + 240, x - 40, y + 900); to.closePath(); to.fill();
      for (let i = 0; i < 40; i++) { const a = r() * TAU, d = r() * 270, q = 200 + r() * 230; stamp(to, pick(r, i % 2 ? TORN : BLOB), i < 22 ? '#0a0405' : pick(r, ['#2c1510', '#45251a', '#170b09']), x - 270 + cos(a) * d + sin(t * 2 + i) * 9, y - 60 + sin(a) * d * 1.4 + cos(t * 1.7 + i * 2) * 9, q, q, a + sin(t * .8 + i) * .3, i < 22 ? 1 : .5); }
      to.globalAlpha = .5; for (let i = 0; i < 12; i++) { const p = []; for (let j = 0; j < 7; j++) { const u = j / 6; p.push([x - 620 + u * (560 + i * 9), y - 330 + i * 38 - sin(u * Math.PI) * (130 - i * 12) + sin(t * 2 + i + j) * 7]); } ribbon(to, p, q => 5 * sin(q * Math.PI) + .4); to.fillStyle = i % 3 ? '#4a281c' : '#8a5636'; to.fill(); } to.globalAlpha = 1;
      for (let i = 0; i < 16; i++) stamp(to, TORN[i % 3], '#070304', x - 10 + sin(t * 1.3 + i) * 14, y - 230 + i * 62, 130, 120, i * 1.7 + sin(t + i) * .2, 1);
      // falling lip of the wave
      for (let i = 0; i < 12; i++) { const X = x - 150 + i * 17, l = 40 + 70 * noise(t * 1.6 + i * 3.1); ribbon(to, [[X, y - 330 + i * 13], [X + 16, y - 290 + i * 12 + l * .4], [X + 8 + sin(t * 3 + i) * 7, y - 290 + i * 11 + l]], q => 13 * (1 - q) + .8); to.fillStyle = i % 2 ? '#0d0606' : '#1d0e0b'; to.fill(); }
      arm(0); arm(1); arm(2);
      // face: a dried mask, two pits, a mouth of stretched skin
      to.save(); to.translate(hx, hy); to.rotate(.12 + sin(t * .9) * .07); const mk = to.createRadialGradient(24, -30, 10, 0, 10, 170); mk.addColorStop(0, '#a5795a'); mk.addColorStop(.5, '#5d3b2c'); mk.addColorStop(1, '#170b09'); to.fillStyle = mk; const jaw = 118 + open * 46;
      to.beginPath(); to.moveTo(-74, -60); to.bezierCurveTo(-64, -150, 62, -158, 78, -62); to.bezierCurveTo(92, -20, 76, 26, 66, 58); to.bezierCurveTo(64, jaw * .8, 40, jaw + 20, 6, jaw + 22); to.bezierCurveTo(-34, jaw + 12, -54, 80, -62, 40); to.closePath(); to.fill();
      to.save(); to.clip(); to.globalAlpha = .55; to.drawImage(cloth('crack', '#170b09', '#c89a76'), -120, -160, 330, 360); to.globalAlpha = 1; to.restore();
      to.fillStyle = '#050202'; for (const o of [-1, 1]) { to.beginPath(); to.ellipse(12 + o * 34, -34, 21, 27 + sin(t * 2.3 + o) * 2, o * .22, 0, TAU); to.fill(); } to.beginPath(); to.moveTo(8, 2); to.lineTo(24, 26); to.lineTo(2, 24); to.fill();
      to.beginPath(); to.ellipse(12, 62 + open * 20, 37, 26 + open * 40, 0, 0, TAU); to.fill(); for (let i = -4; i <= 4; i++) { const w = i * 8; ribbon(to, [[12 + w, 40 - Math.abs(i) * -1], [12 + w * .8 + sin(t * 4 + i) * 2, 62 + open * 20], [12 + w, 86 + open * 58]], q => 1.2 + 3.4 * Math.abs(q - .5)); to.fillStyle = '#6b4632'; to.fill(); }
      to.restore(); to.restore();
    }
    if (em) { for (const o of [-1, 1]) { const ex = hx + 14 + o * 34, ey = hy - 34, b = .75 + .25 * sin(t * 5 + o); glow(em, ex, ey, 74, '#ff5a14', .6 * b); em.fillStyle = '#ffd79a'; em.beginPath(); em.ellipse(ex + 4, ey + 3, 6, 7.5, 0, 0, TAU); em.fill(); } glow(em, hx + 4, hy + 74, 60 + open * 30, '#ff4a10', .35 * open); for (let i = 0; i < 14; i++) { const u = (t * .3 + hash(i)) % 1; em.globalAlpha = (1 - u) * .8; em.fillStyle = '#ff9a4a'; em.beginPath(); em.arc(x - 300 + hash(i + 7) * 330 + u * 60, y + 160 - u * 420, 1.4 + hash(i + 3) * 2.4, 0, TAU); em.fill(); } em.globalAlpha = 1; }
  }

  function fish(g, x, y, s, ph, f, col) { g.save(); g.translate(x, y); g.scale(f * s, s); g.rotate(sin(ph) * .08); g.fillStyle = col; g.beginPath(); g.moveTo(11, 0); g.quadraticCurveTo(2, -7, -8, -1); g.lineTo(-15, -5.5 + sin(ph) * 3); g.lineTo(-13, 0); g.lineTo(-15, 5.5 + sin(ph) * 3); g.lineTo(-8, 1); g.quadraticCurveTo(2, 7, 11, 0); g.fill(); g.fillStyle = 'rgba(255,255,255,.55)'; g.beginPath(); g.ellipse(2, 1.6, 6, 1.4, 0, 0, TAU); g.fill(); g.fillStyle = '#06202c'; g.beginPath(); g.arc(7, -1.2, 1.1, 0, TAU); g.fill(); g.restore(); }
  function jelly(g, em, x, y, s, t, col) {
    const p = sin(t * 2.1), w = 46 * s * (1 + p * .07), h = 34 * s * (1 - p * .1); g.lineCap = 'round';
    for (let i = 0; i < 7; i++) { const u = (i - 3) / 3, q = []; for (let j = 0; j < 7; j++) q.push([x + u * w * .72 + sin(t * 1.7 + j * .8 + i) * j * 2.4 * s, y + 4 + j * 17 * s]); ribbon(g, q, k => (3.2 - k * 2.6) * s); g.fillStyle = rgba(col, .55); g.fill(); }
    const d = g.createRadialGradient(x, y - h * .4, 2, x, y, w * 1.1); d.addColorStop(0, '#ffffff'); d.addColorStop(.35, rgba(col, .95)); d.addColorStop(1, rgba(col, .5)); g.fillStyle = d; g.beginPath(); g.moveTo(x - w, y + 6); g.bezierCurveTo(x - w * 1.02, y - h * 1.5, x + w * 1.02, y - h * 1.5, x + w, y + 6); for (let i = 0; i < 8; i++) g.quadraticCurveTo(x + w - (i + .5) * w / 4, y + 13 * s, x + w - (i + 1) * w / 4, y + 6); g.fill();
    if (em) glow(em, x, y - 8, w * 1.7, col, .3 + p * .06);
  }
  function kelp(g, x, y, h, t, col, seed) { const p = []; for (let i = 0; i <= 9; i++) p.push([x + sin(t * .9 + i * .55 + seed) * i * 4.2, y - i / 9 * h]); g.fillStyle = col; for (let i = 1; i < 10; i++) for (const s of [-1, 1]) { const [a, b] = p[i], l = (54 - i * 2) * (.7 + hash(seed + i * s) * .5), w = sin(t * 1.3 + i + seed) * 9; ribbon(g, [[a, b], [a + s * l * .5, b - 15 + w * .3], [a + s * l, b - 24 + w]], q => 12 * sin(Math.PI * clamp(q * .92 + .08))); g.fill(); } ribbon(g, p, q => 8 * (1 - q * .7)); g.fillStyle = mix(col, '#000000', .25); g.fill(); }
  // a stone shell that remembers the sea once lit
  function lampShell(g, x, y, on, P, t) { g.save(); g.translate(x, y); g.fillStyle = mix(P.near, P.light, .5); g.beginPath(); g.moveTo(-26, 2); g.lineTo(-15, -46); g.lineTo(15, -46); g.lineTo(26, 2); g.fill(); g.fillStyle = rgba(P.dark, .4); g.fillRect(-19, -30, 38, 4); g.fillStyle = mix(P.light, P.rim, on ? .8 : .3); for (let i = -3; i <= 3; i++) { g.save(); g.translate(0, -44); g.rotate(i * .33); g.beginPath(); g.ellipse(0, -21, 6.4, 23, 0, 0, TAU); g.fill(); g.restore(); } g.strokeStyle = rgba(P.dark, .5); g.lineWidth = 1.5; for (let i = -3; i <= 3; i++) { g.beginPath(); g.moveTo(0, -44); g.lineTo(sin(i * .33) * 38, -44 - cos(i * .33) * 38); g.stroke(); } g.fillStyle = on ? '#eafff6' : rgba(P.dark, .7); g.beginPath(); g.arc(0, -56, 9 + (on ? sin(t * 3) : 0), 0, TAU); g.fill(); g.restore(); }
  return { actor, tick, draw, thirsty, whale, thirst, fish, jelly, kelp, lampShell, lantern };
})();
