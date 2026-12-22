// Everyone who moves. People are drawn by hand every frame on a small canvas, then lit from the side.
const STYLE = {
  inci: { coat: '#c8483f', coat2: '#7d2230', skin: '#f1c7a4', hair: '#1f2836', boot: '#3a2a2e', legs: '#4b3b46', cape: '#d9584a', cape2: '#8a2736', hairLen: 1, h: 1, scarf: '#f0dfc0' },
  halil: { coat: '#4e5a68', coat2: '#2c3440', skin: '#d9b08e', hair: '#c9c6c0', boot: '#22242a', legs: '#2f3138', beard: 1, hat: '#39434f', h: 1.24, scarf: '#a65a45', hairLen: 0 },
  tuz: { coat: '#b9b6b4', coat2: '#8a8a90', skin: '#d8d2ca', hair: '#eeeae4', boot: '#777780', legs: '#9a9aa0', beard: 1, hat: '#a4a4aa', h: 1.24, scarf: '#c9b3a8', hairLen: 0 },
  ruh: { coat: '#7fe9e0', coat2: '#3fb4c4', skin: '#d8fff6', hair: '#4fc6d0', boot: '#5fd8d8', legs: '#5fd0d8', h: 1.15, hairLen: 0, ghost: 1 },
};
const CAST = (() => {
  const Q = 2.1, R = 130, buf = canvas(R * 2 * Q, R * 2 * Q), g = buf.getContext('2d'), rb = canvas(buf.width, buf.height), rg = rb.getContext('2d');
  const knee = (x0, y0, x1, y1, l, s) => { const dx = x1 - x0, dy = y1 - y0, d = Math.min(hyp(dx, dy), l * 2 - .01), k = Math.sqrt(l * l - d * d / 4), q = hyp(dx, dy) || 1; return [x0 + dx / 2 + dy / q * k * s, y0 + dy / 2 - dx / q * k * s]; };
  const limb = (c, w0, w1, a, b, d) => { ribbon(g, [a, b, [(b[0] + d[0]) / 2, (b[1] + d[1]) / 2], d], t => lerp(w0, w1, t)); g.fillStyle = c; g.fill(); };
  const actor = (style, x, y, o = {}) => ({ style, x, y, vx: 0, vy: 0, face: 1, ph: 0, run: 0, air: 0, swim: 0, arm: 0, kneel: 0, look: 0, ang: 0, lamp: 0, hold: null, blink: 0, a: 1, cape: null, hair: null, lx: x, ly: y - 60, ...o });
  // cloth and hair: chains of points that fall, drag and float
  function chain(c, n, len, ax, ay, dt, o) {
    if (!c || hyp(c[0][0] - ax, c[0][1] - ay) > 160) c = Array.from({ length: n }, (_, i) => [ax - i * len * .5 * o.face, ay + i * len * .8, ax - i * len * .5 * o.face, ay + i * len * .8]);
    const f = o.wet ? .93 : .965, gr = o.wet ? 34 : 900, k = Math.min(dt, .033);
    for (let i = 1; i < n; i++) { const p = c[i], vx = (p[0] - p[2]) * f, vy = (p[1] - p[3]) * f; p[2] = p[0]; p[3] = p[1]; p[0] += vx + (o.wind * (o.wet ? .25 : 1) + sin(o.t * (o.wet ? 1.8 : 5.2) + i * .9) * (o.wet ? 46 : 90) * i / n) * k * k * 9; p[1] += vy + (gr + (o.wet ? cos(o.t * 1.5 + i) * 60 - 50 : 0)) * k * k; }
    c[0][0] = ax; c[0][1] = ay;
    for (let q = 0; q < 4; q++) for (let i = 1; i < n; i++) { const a = c[i - 1], b = c[i], dx = b[0] - a[0], dy = b[1] - a[1], d = hyp(dx, dy) || 1, m = (d - len) / d; b[0] -= dx * m; b[1] -= dy * m; }
    return c;
  }
  function tick(s, dt, t, o = {}) {
    const h = STYLE[s.style].h; s.ph += dt * (s.swim > .5 ? 7.5 : 4 + Math.abs(s.vx) * .047) * (s.run > .04 || s.swim > .1 ? 1 : 0);
    s.blink = (t * .31 + (s.style === 'inci' ? 0 : .4)) % 1 > .965 ? 1 : 0; s.t = t;
    const ca = cos(s.ang * s.swim), sa = sin(s.ang * s.swim), P = (x, y) => { x *= s.face * h; y = y * h; const u = x * ca - (y + 50 * h) * sa, v = x * sa + (y + 50 * h) * ca; return [s.x + u, s.y - 50 * h + v]; }; s.P = P;
    const env = { wet: o.wet, wind: (o.wind ?? -40) - s.vx * .35, t, face: s.face }, st = STYLE[s.style], ky = s.kneel * 20;
    if (st.cape) { const [ax, ay] = P(-3, -70 + ky); s.cape = chain(s.cape, 7, 9.4, ax, ay, dt, env); }
    if (st.hairLen) { const [ax, ay] = P(-6, -91 + ky); s.hair = chain(s.hair, 6, 5.6, ax, ay, dt, env); }
    const hd = hand(s); [s.lx, s.ly] = P(hd[0], hd[1] + 13);
  }
  function hand(s) { const sw = sin(s.ph) * 9 * s.run, ky = s.kneel * 20; return [lerp(10 + sw, 25 + sin((s.t || 0) * 2) * .8, s.arm), lerp(-41 + ky, -86 + ky, s.arm)]; }
  function human(s) {
    const st = STYLE[s.style], h = st.h, t = s.t || 0, br = sin(t * 1.9) * .8;
    g.setTransform(Q, 0, 0, Q, 0, 0); g.clearRect(0, 0, R * 2, R * 2); g.translate(R - s.x, R + 62 - s.y);     // world coords
    const world = (p, w, c1, c2) => { ribbon(g, p, w); const q = g.createLinearGradient(p[0][0], p[0][1], p[p.length - 1][0], p[p.length - 1][1] + 1); q.addColorStop(0, c1); q.addColorStop(1, c2); g.fillStyle = q; g.fill(); };
    if (s.hair && st.hairLen) world(s.hair, q => 7.4 * (1 - q * .72), st.hair, mix(st.hair, '#3d7f8c', .35));
    if (s.cape) { world(s.cape, q => (4.5 + q * 13.5) * (1 + sin(q * 7 + t * 3) * .06), st.cape, st.cape2); g.strokeStyle = rgba('#000000', .16); g.lineWidth = 1.3; for (const o of [-.4, .3]) { g.beginPath(); s.cape.forEach((p, i) => i ? g.lineTo(p[0] + o * i * 3, p[1] + i * .5) : g.moveTo(p[0], p[1])); g.stroke(); } }
    g.translate(s.x, s.y); g.scale(s.face * h, h); if (s.swim) { g.translate(0, -50); g.rotate(s.ang * s.swim); g.translate(0, 50); }
    const ky = s.kneel * 20, ru = s.run * (1 - s.air), bob = -Math.abs(sin(s.ph)) * 2.6 * ru + ky, lean = clamp(s.vx * s.face / 260, -.6, 1) * 6 * (1 - s.swim), hip = [0, -41 + bob], sh = [lean, -68 + bob + br * .4];
    const foot = o => { const c = cos(s.ph + o), q = sin(s.ph + o); let x = c * 17 * ru + (o ? -5 : 5) * (1 - ru), y = -Math.max(0, q) * 13 * ru; x = lerp(x, o ? -13 : 9, s.air); y = lerp(y, o ? -8 : -15, s.air); if (s.swim) { x = lerp(x, (o ? -4 : 4) + sin(s.ph * 1.25 + o) * 9, s.swim); y = lerp(y, 2, s.swim); } if (s.kneel) { x = lerp(x, o ? -20 : 11, s.kneel); y = lerp(y, 0, s.kneel); } return [x, y]; };
    const leg = (o, c) => { const f = foot(o), k = s.kneel > .5 && o ? [-2, -3] : knee(hip[0], hip[1], f[0], f[1] - 4, 21, -1); limb(c, 5.4, 3.6, hip, k, [f[0], f[1] - 4]); g.fillStyle = st.boot; g.beginPath(); g.ellipse(f[0] + 2.6, f[1] - 3.2, 7.2, 4, 0, 0, TAU); g.fill(); g.fillRect(f[0] - 4, f[1] - 13, 8, 10); };
    const hd = hand(s), hands = [hd[0], hd[1] + (s.kneel ? 0 : bob * .4)];
    // far arm
    { const x = lerp(-9 - sin(s.ph) * 11 * ru, -14, s.air), H = s.hold === 'bebek' ? [17, -52 + bob] : s.swim > .5 ? [-6 + sin(s.ph * .7) * 16, -52] : [x, -43 + bob]; limb(st.coat2, 4.4, 3.2, sh, knee(sh[0], sh[1], H[0], H[1], 15, 1), H); g.fillStyle = mix(st.skin, '#000000', .25); g.beginPath(); g.arc(H[0], H[1], 3, 0, TAU); g.fill(); }
    leg(Math.PI, mix(st.legs, '#000000', .35)); leg(0, st.legs);
    // coat
    const fl = 3 * ru * sin(s.ph * 2) + (s.air ? 4 : 0); g.beginPath(); g.moveTo(sh[0] - 7, sh[1] - 3); g.quadraticCurveTo(-11, -52 + bob, -14 - fl, -28 + bob); g.quadraticCurveTo(0, -23 + bob, 15 + fl * .5, -28 + bob); g.quadraticCurveTo(11, -52 + bob, sh[0] + 8, sh[1] - 2); g.quadraticCurveTo(sh[0], sh[1] - 9, sh[0] - 7, sh[1] - 3); g.closePath();
    const cg = g.createLinearGradient(-14, 0, 16, 0); cg.addColorStop(0, st.coat2); cg.addColorStop(.55, st.coat); cg.addColorStop(1, mix(st.coat, '#ffffff', .14)); g.fillStyle = cg; g.fill();
    g.strokeStyle = rgba('#000000', .22); g.lineWidth = 1.2; g.beginPath(); g.moveTo(sh[0] + 3, sh[1]); g.quadraticCurveTo(6, -48 + bob, 5, -26 + bob); g.stroke(); g.fillStyle = st.scarf; for (let i = 0; i < 3; i++) { g.beginPath(); g.arc(lerp(sh[0] + 6, 8, i / 2), -60 + i * 10 + bob, 1.3, 0, TAU); g.fill(); }
    // head
    g.save(); g.translate(sh[0] + 2, sh[1] - 15); g.rotate(s.look * .3 + lean * .012);
    if (st.hairLen) { g.fillStyle = st.hair; g.beginPath(); g.ellipse(-2.5, -1.5, 14, 13.6, 0, 0, TAU); g.fill(); }
    g.fillStyle = mix(st.skin, '#7a3a30', .22); g.fillRect(-4, 8, 7, 8);
    const f = g.createRadialGradient(5, 0, 1, 1, 0, 13); f.addColorStop(0, st.skin); f.addColorStop(1, mix(st.skin, '#a05a4a', .4)); g.fillStyle = f; g.beginPath(); g.moveTo(-8, -5); g.bezierCurveTo(-8, -14, 11, -14, 11.4, -3); g.quadraticCurveTo(13.6, 1, 11.6, 2.4); g.bezierCurveTo(11.4, 9, 4, 12.4, 0, 11); g.bezierCurveTo(-7, 9, -8, 2, -8, -5); g.fill();
    if (!st.ghost) { g.fillStyle = rgba('#e0604a', .22); g.beginPath(); g.ellipse(6.4, 4.6, 3, 1.9, 0, 0, TAU); g.fill(); g.fillStyle = '#1b1a22'; g.beginPath(); g.ellipse(7.6, .2, 1.7, s.blink || s.shut ? .4 : 2.6, 0, 0, TAU); g.fill(); if (!s.blink && !s.shut) { g.fillStyle = '#ffffff'; g.beginPath(); g.arc(8.2, -.9, .75, 0, TAU); g.fill(); } g.strokeStyle = st.beard ? st.hair : st.hair; g.lineWidth = 1.3; g.beginPath(); g.moveTo(5.2, -4.6); g.lineTo(9.8, -4.2 - s.look); g.stroke(); }
    if (st.beard) { g.fillStyle = st.hair; g.beginPath(); g.moveTo(-6, 2); g.quadraticCurveTo(3, 6.4, 12, 3.4); g.quadraticCurveTo(13, 14, 5, 22); g.quadraticCurveTo(-5, 16, -6, 2); g.fill(); }
    if (st.hat) { g.fillStyle = st.hat; g.beginPath(); g.moveTo(-10, -5); g.bezierCurveTo(-11, -19, 9, -21, 11.6, -8); g.lineTo(18, -5.4); g.quadraticCurveTo(12, -3.4, -10, -5); g.fill(); g.fillStyle = rgba('#000000', .25); g.fillRect(-10, -8.6, 21, 2.6); }
    if (st.hairLen) { g.fillStyle = st.hair; g.beginPath(); g.moveTo(-14, 7); g.bezierCurveTo(-19, -14, 0, -19, 9, -12.6); g.bezierCurveTo(13, -10, 12.4, -5, 12, -3.4); g.bezierCurveTo(8, -9, 3, -8, -1, -5.6); g.bezierCurveTo(-5, -2, -4, 6, -7, 10); g.quadraticCurveTo(-12, 12, -14, 7); g.fill(); g.strokeStyle = rgba('#6fb0c0', .3); g.lineWidth = 1; g.beginPath(); g.moveTo(-8, -10); g.quadraticCurveTo(0, -15.4, 8, -11); g.stroke(); }
    g.restore();
    // scarf
    g.fillStyle = st.scarf; g.beginPath(); g.ellipse(sh[0] + 1, sh[1] - 3.4, 9.4, 4.4, .1, 0, TAU); g.fill();
    if (s.hold === 'bebek') { g.fillStyle = '#efe6d4'; g.beginPath(); g.ellipse(13, -55 + bob, 11, 7, -.3, 0, TAU); g.fill(); g.fillStyle = '#e9bfa0'; g.beginPath(); g.arc(20, -60 + bob, 4.6, 0, TAU); g.fill(); }
    if (s.hold === 'fener') { g.save(); g.translate(hands[0], hands[1]); g.rotate(-sin(s.ph) * .2 * ru - s.ang * s.swim * .8); lantern(g, s.lamp); g.restore(); }
    // near arm
    { const H = s.hold === 'bebek' ? [21, -50 + bob] : hands; limb(st.coat, 5, 3.6, sh, knee(sh[0], sh[1], H[0], H[1], 15.5, s.arm > .5 ? -1 : 1), H); g.fillStyle = st.skin; g.beginPath(); g.arc(H[0], H[1], 3.4, 0, TAU); g.fill(); }
  }
  function lantern(g, on) {
    g.strokeStyle = '#c79a4c'; g.lineWidth = 1.5; g.beginPath(); g.arc(0, 4, 5, Math.PI, 0); g.stroke();
    g.fillStyle = '#8a6430'; g.fillRect(-6, 5, 12, 3); g.fillRect(-6.5, 21, 13, 3.4); g.fillStyle = 'rgba(180,240,235,.28)'; g.beginPath(); g.ellipse(0, 14.6, 7, 7.6, 0, 0, TAU); g.fill();
    g.fillStyle = mix('#58c6cf', '#eafff8', on); g.beginPath(); g.moveTo(0, 8.4); g.bezierCurveTo(5, 14, 4.4, 19, 0, 19); g.bezierCurveTo(-4.4, 19, -5, 14, 0, 8.4); g.fill(); g.strokeStyle = '#8a6430'; g.lineWidth = 1; g.beginPath(); g.moveTo(-5.6, 8); g.lineTo(-5.6, 21); g.moveTo(5.6, 8); g.lineTo(5.6, 21); g.stroke();
  }
  // light the small canvas from one side and put it into a world
  function lit(to, s, rim, rd, shade, sa, tint, ta) {
    rg.setTransform(1, 0, 0, 1, 0, 0); rg.globalCompositeOperation = 'copy'; rg.drawImage(buf, 0, 0);
    rg.globalCompositeOperation = 'source-in'; rg.fillStyle = rim; rg.fillRect(0, 0, rb.width, rb.height); rg.globalCompositeOperation = 'destination-out'; rg.drawImage(buf, -rd * 3.2, 3.6);
    g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = 'source-atop'; if (sa) { g.fillStyle = rgba(shade, sa); g.fillRect(0, 0, buf.width, buf.height); } if (ta) { g.fillStyle = rgba(tint, ta); g.fillRect(0, 0, buf.width, buf.height); }
    g.drawImage(rb, 0, 0); g.globalCompositeOperation = 'source-over';
    to.save(); to.globalAlpha *= s.a; to.drawImage(buf, s.x - R, s.y - R - 62, R * 2, R * 2); to.restore();
  }
  // P: palette of the world it stands in
  function draw(to, s, P) { human(s); if (STYLE[s.style].ghost) { to.save(); to.globalAlpha *= .75; lit(to, s, '#ffffff', 1, '#49e0dd', .25); to.restore(); } else if (P.wet) lit(to, s, P.rim, P.rd, '#0b4a62', .12, '#4fd0c8', .03); else lit(to, s, P.rim, P.rd, P.dark, .2); }

  // the Thirsty: dried people, more crack than skin
  function thirsty(to, z, P, t) {
    const heal = clamp(z.heal), w = z.awake ? 1 : .15, j = z.awake ? Math.floor(t * 9 + z.seed) : 0, jx = (hash(j) - .5) * 5 * w, ph = z.ph;
    g.setTransform(Q, 0, 0, Q, 0, 0); g.clearRect(0, 0, R * 2, R * 2); g.translate(R, R + 62); g.scale(z.face, 1);
    const c0 = mix('#2a1a16', '#2f8f98', heal), c1 = mix('#5d4234', '#8ff0e4', heal), lean = 16 * w + sin(t * 1.4 + z.seed) * 3, hip = [0, -58], sh = [lean, -104 + sin(t * 2 + z.seed) * 2], hd = [lean + 17 + jx, -112 + 8 * w + (hash(j + 9) - .5) * 5 * w];
    const step = o => [cos(ph + o) * 21 * w + (o ? -7 : 7) * (1 - w), -Math.max(0, sin(ph + o)) * 12 * w];
    for (const o of [Math.PI, 0]) { const f = step(o); limb(o ? c0 : c1, 5, 3, hip, knee(hip[0], hip[1], f[0], f[1], 31, -1), f); g.beginPath(); g.ellipse(f[0] + 4, f[1] - 1, 8, 3, 0, 0, TAU); g.fill(); }
    ribbon(g, [hip, [-7 + lean * .2, -84], sh, [sh[0] + 6, sh[1] - 6]], q => 7 + sin(q * Math.PI) * 6); g.fillStyle = c0; g.fill();
    for (let i = 0; i < 4; i++) { g.strokeStyle = rgba(c1, .8); g.lineWidth = 1.6; g.beginPath(); g.moveTo(-9 + lean * i * .22, -74 - i * 8); g.quadraticCurveTo(4 + lean * i * .25, -71 - i * 8, 11 + lean * i * .25, -77 - i * 8); g.stroke(); }
    for (const o of [0, 1]) { const rch = w * (z.near || 0), H = [lerp(9 + o * 10 + sin(ph + o * 3) * 8, 62 + o * 10, rch), lerp(-40 + o * 5, -92 + o * 14, rch) + sin(t * 7 + o) * 2]; const e = knee(sh[0], sh[1], H[0], H[1], 38, 1); limb(o ? c1 : c0, 4, 2, sh, e, H); g.strokeStyle = o ? c1 : c0; g.lineWidth = 1.7; for (let k = -1; k < 2; k++) { g.beginPath(); g.moveTo(H[0], H[1]); g.lineTo(H[0] + 9 + 3 * rch, H[1] + k * 5 + 4); g.stroke(); } }
    // rags
    ribbon(g, [[-4, -92], [-13, -66], [-15 + sin(t * 2) * 3, -34]], q => 8 - q * 4); g.fillStyle = mix('#3d2a25', '#4fc4c8', heal); g.fill();
    g.fillStyle = c1; g.beginPath(); g.ellipse(hd[0], hd[1], 11, 15, .5, 0, TAU); g.fill(); g.fillStyle = mix('#120a09', '#e8fff8', heal); g.beginPath(); g.ellipse(hd[0] + 6, hd[1] + 9, 3.4, z.awake ? 6 + sin(t * 5) * 1.5 : 2.4, .5, 0, TAU); g.fill();
    g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = 'source-atop'; g.globalAlpha = .75 * (1 - heal); g.globalCompositeOperation = 'source-atop'; g.drawImage(cloth('crack', '#20110d', '#a08068'), (z.seed * 50) % 90 - 90, -30, 700, 700); g.globalAlpha = 1; g.globalCompositeOperation = 'source-over';
    lit(to, { x: z.x, y: z.y, a: z.a }, heal > .3 ? '#e4fff6' : P.rim, P.rd, P.dark, .22 * (1 - heal));
    return [z.x + (hd[0] + 5) * z.face, z.y + hd[1] - 3];
  }

  // the whale, painted once and bent as it swims
  let wh; function whaleArt() {
    if (wh) return wh; const c = canvas(1560, 560), g = c.getContext('2d'), r = rng(5); g.fillStyle = '#000';
    g.beginPath(); g.moveTo(1500, 250); g.bezierCurveTo(1470, 130, 1180, 70, 900, 96); g.bezierCurveTo(640, 118, 420, 190, 210, 238); g.bezierCurveTo(130, 220, 60, 160, 10, 150); g.bezierCurveTo(40, 210, 70, 250, 110, 268); g.bezierCurveTo(70, 290, 40, 340, 20, 400); g.bezierCurveTo(90, 380, 160, 330, 220, 300); g.bezierCurveTo(480, 370, 760, 440, 1040, 430); g.bezierCurveTo(1300, 420, 1500, 370, 1500, 250); g.fill();
    g.beginPath(); g.moveTo(520, 140); g.quadraticCurveTo(470, 90, 430, 92); g.quadraticCurveTo(460, 130, 455, 172); g.fill(); const body = canvas(1560, 560); body.getContext('2d').drawImage(c, 0, 0);
    g.globalCompositeOperation = 'source-atop'; const d = g.createLinearGradient(0, 80, 0, 440); d.addColorStop(0, '#12506a'); d.addColorStop(.5, '#1d7d92'); d.addColorStop(.62, '#8fd9d2'); d.addColorStop(1, '#d8f6ec'); g.fillStyle = d; g.fillRect(0, 0, 1560, 560);
    g.globalAlpha = .3; g.drawImage(cloth('stone', '#0b3a50', '#d0fff4'), 0, 0, 1560, 560); g.globalAlpha = 1; for (let i = 0; i < 90; i++) stamp(g, pick(r, LONG), r() < .5 ? '#0c3f58' : '#7fe0d8', r() * 1560, 80 + r() * 240, 160 + r() * 200, 10 + r() * 20, -.08, .2);
    g.strokeStyle = 'rgba(12,70,92,.55)'; g.lineWidth = 4; for (let i = 0; i < 9; i++) { g.beginPath(); g.moveTo(1470 - i * 14, 318 + i * 11); g.quadraticCurveTo(1100, 380 + i * 11, 780 + i * 16, 372 + i * 7); g.stroke(); }
    g.strokeStyle = '#0a3248'; g.lineWidth = 6; g.beginPath(); g.moveTo(1500, 262); g.quadraticCurveTo(1330, 330, 1210, 288); g.stroke(); g.fillStyle = '#04141f'; g.beginPath(); g.ellipse(1212, 262, 17, 13, .1, 0, TAU); g.fill(); g.fillStyle = '#fff'; g.beginPath(); g.arc(1217, 258, 4, 0, TAU); g.fill();
    const star = []; for (let i = 0; i < 130; i++) { const x = 260 + r() * 1100, y = 130 + r() * 150; star.push([x, y, 1 + r() ** 3 * 5, r() * 9]); }
    const fin = canvas(420, 260), f = fin.getContext('2d'); f.beginPath(); f.moveTo(400, 20); f.bezierCurveTo(330, 90, 200, 200, 20, 246); f.bezierCurveTo(60, 150, 200, 40, 320, 10); f.fillStyle = '#15627a'; f.fill(); f.globalCompositeOperation = 'source-atop'; for (let i = 0; i < 12; i++) stamp(f, pick(r, LONG), '#7fe0d8', 60 + r() * 320, 40 + r() * 180, 200, 16, -.7, .25);
    return wh = { c, star, fin };
  }
  function whale(to, em, x, y, s, t, face = 1, a = 1, tilt = 0) {
    const w = whaleArt(), n = 78, dx = 20, bend = u => sin(t * 1.25 - u * 2.6) * 58 * (1 - u) ** 1.7 + sin(t * 1.25) * 8;
    for (const [q, e] of [[to, 0], [em, 1]]) { if (!q) continue; q.save(); q.translate(x, y); q.rotate(tilt * face); q.scale(face * s, s); q.translate(-900, -270); q.globalAlpha *= a;
      if (e) for (const [sx, sy, r, k] of w.star) { q.globalAlpha = a * (.35 + .65 * sin(t * 1.6 + k) ** 2); const v = sy + bend(sx / 1560); q.fillStyle = '#9ffff0'; q.beginPath(); q.arc(sx, v, r, 0, TAU); q.fill(); }
      else { for (let i = 0; i < n; i++) { const u = i / n; q.drawImage(w.c, i * dx, 0, dx + 1.5, 560, i * dx, bend(u), dx + 1.5, 560); } q.save(); q.translate(1010, 372 + bend(.65)); q.rotate(sin(t * 1.25 + 1) * .28 - .1); q.drawImage(w.fin, -390, -20); q.restore(); }
      q.restore(); }
  }

  // Susuzluk, the thirst itself: a dry storm with a mouth
  function thirst(to, em, x, y, t, k = 1) {
    if (to) { const r = rng(3); to.save(); to.translate(x, y);
    for (let i = 0; i < 9; i++) { const b = -330 + i * 80, l = 150 + 120 * noise(t * 1.3 + i * 4), p = []; for (let j = 0; j < 7; j++) p.push([-120 + j * (l + 160) / 6, b + sin(t * 3 + i + j * .8) * 9 * j + (j * j) * (b > 0 ? 1.4 : -.7) * .8]); ribbon(to, p, q => 21 * (1 - q) + 1.5); to.fillStyle = i % 2 ? '#1a0d0a' : '#0c0605'; to.fill(); }
    for (let i = 0; i < 46; i++) { const a = r() * TAU, d = r() * 300, q = 240 + r() * 240; stamp(to, pick(r, i % 2 ? TORN : BLOB), i < 30 ? '#070304' : pick(r, ['#2c1510', '#3d1f14', '#150a08']), -260 + cos(a) * d * .9 + sin(t * 2 + i) * 10, sin(a) * d * 1.35 + cos(t * 1.7 + i * 2) * 10, q, q, a + t * (i % 2 ? .25 : -.2), i < 30 ? 1 : .6); }
    to.fillStyle = '#070304'; to.fillRect(-1700, -900, 1420, 1900);
    const op = .55 + .45 * sin(t * 2.1) * k; to.fillStyle = '#000'; to.beginPath(); to.ellipse(-50, 40, 118, 150 * op + 34, -.1, 0, TAU); to.fill(); to.fillStyle = '#e8d2b0';
    for (let i = 0; i < 15; i++) for (const s of [-1, 1]) { const a = -1.35 + i * .19, X = -50 + cos(a) * 116, Y = 40 + s * Math.abs(sin(a)) * (150 * op + 30), l = 24 + hash(i * 3 + s) * 30; if (Math.abs(sin(a)) < .12) continue; to.beginPath(); to.moveTo(X - 8, Y); to.lineTo(X + 7, Y); to.lineTo(X - 6, Y - s * l); to.fill(); }
    to.restore(); }
    if (em) for (let i = 0; i < 9; i++) { const ex = x - 190 + (hash(i) - .3) * 190, ey = y - 300 + hash(i + 20) * 170 - (i < 4 ? 40 : 0), sz = 5 + hash(i + 40) * 11, o = sin(t * 1.1 + i * 2.2) > -.9 ? 1 : .1; em.save(); glow(em, ex, ey, sz * 5, '#ff6a1e', .55 * o); em.fillStyle = '#ffd08a'; em.beginPath(); em.ellipse(ex, ey, sz, sz * .55 * o, .2, 0, TAU); em.fill(); em.restore(); }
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
