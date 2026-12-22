// The playable world: loading a chapter, moving through it, drawing it twice.
const IN = { l: 0, r: 0, u: 0, d: 0, jump: 0, lamp: 0, jumpHit: 0, use: 0, useHit: 0, dash: 0, dashHit: 0, skip: 0 };
const G = { t: 0, mode: 'menu', cam: { x: 0, y: 0, z: 1 }, parts: [], shake: 0, can: { drop: false, dash: false }, save: { ch: 0, pearls: [], ends: [], v: 2 } };
const FX = { bars: 0, fade: 1, flash: 0, fadeCol: [0, 0, 0], sat: 1, grain: .055, dry: 0 };
const REACH = 205;                                // how far the lantern's sea opens
const kindTex = { kemik: 'kaya', kirik: 'tahta', zincir: 'tahta' };

async function loadLevel(i, prog = () => { }) {
  const D = LEVELS[i], P = PAL[D.id], S = D.dark ? { ...SEADEEP } : D.id === 'balina' ? { ...SEADEEP, sky: ['#3fb4c4', '#14708c', '#08324c'] } : { ...SEA }, L = { ...D, i, P, S, ground: groundOf(D.g) };
  ART.clear(); const step = async v => { prog(v); await new Promise(r => setTimeout(r)); };
  await step(.05); L.sky = ART.sky(P, i * 7 + 3); L.skyB = ART.sky(S, 11); await step(.15);
  const v = D.id === 'balina' ? .35 : .5; // how much the far layers move up and down
  const mk = (Q, w) => [
    { par: .12, y: 560, amp: 120, freq: .0035, col: Q.far, haze: Q.sky[2], ha: .8, props: D.far, q: .5, vp: .12 * v },
    { par: .34, y: 620, amp: 100, freq: .004, col: Q.mid, haze: Q.sky[2], ha: .5, props: D.mid, q: .6, vp: .34 * v },
    { par: .62, y: 700, amp: 80, freq: .005, col: mix(Q.mid, Q.near, .6), haze: Q.far, ha: .42, props: D.close, q: .7, vp: .62 * v }];
  L.strips = []; L.stripsB = []; let n = 0;
  for (const s of mk(P)) { L.strips.push(ART.strip(P, s, D.W, 31 * i + n)); await step(.2 + n * .07); n++; } n = 0;
  for (const s of mk(S)) { L.stripsB.push(ART.strip(S, { ...s, q: s.q * .75 }, D.W, 31 * i + n)); await step(.41 + n * .07); n++; }
  L.front = ART.strip(P, { par: 1.3, y: 812, amp: 60, freq: .004, col: mix(P.near, '#000000', .72), props: [['kaya', 1700, .5, 60], ['mercan', 1300, .95, 40], ...(D.id === 'yosun' ? [['yosun', 2900, 1.2, 60]] : [])], q: .22, ra: .12, vp: 1.1, ha: 0 }, D.W * 1.3, 77 + i);
  L.chunks = []; L.chunksB = []; const nc = Math.ceil(D.W / 1024); for (let k = 0; k < nc; k++) { L.chunks.push(ART.chunk(P, L, k, false)); L.chunksB.push(ART.chunk(S, L, k, true)); await step(.62 + k / nc * .25); }
  L.platD = D.plat.map(([x, y, w, kind, move]) => ({ x, y, w, kind, move, a: kind === 'deniz' ? null : kind === 'kemik' ? null : ART.platform(P, w, kindTex[kind] || kind), b: kind === 'kemik' ? null : ART.platform(S, w, kindTex[kind] || kind) }));
  const scol = p => ({ ...(p[4] || {}), col: undefined });
  L.propD = [...D.props.map(p => [...p, 0]), ...(D.front || []).map(p => [p[0], p[1], p[2], p[3], p[4], 1])].map(([name, x, dy, s, o = {}, fr = 0]) => ({ name, x: name && x, y: L.ground(x) + dy, s, o, fr, A: ART.prop(name, P, { seed: o.seed, col: fr ? mix(P.near, '#000000', .55) : name === 'kaburga' || name === 'kafatasi' ? mix(P.light, P.rim, .6) : mix(P.near, P.light, .2), s: 1, lit: fr ? .1 : .36 }), B: ART.prop(name, S, { seed: o.seed, col: fr ? S.near : mix(S.near, S.light, .4), s: .8 }) }));
  await step(.94);
  L.lampD = D.lamps.map(([x, r, y]) => ({ x, y: y ?? L.ground(x), r, on: 0, k: 0 }));
  L.pearlD = D.pearls.map(([x, y, id]) => ({ x, y, id, got: G.save.pearls.includes(id) }));
  L.dropD = D.drops.map(([x, y]) => ({ x, y, cd: 0 }));
  L.jellyD = D.jelly.map(([x, y], k) => ({ x, y, k, hit: 0, col: CORAL[k % 4] }));
  L.thirstD = D.thirsty.map((x, k) => ({ x, x0: x, y: L.ground(x), seed: k * 3.7 + 1, kind: k, ph: 0, sit: k % 2, face: -1, awake: 0, heal: 0, a: 1, near: 0 }));
  const r = rng(i * 57 + 5); L.kelpD = []; for (let x = 60; x < D.W; x += (70 + r() * 190) / D.kelp) { const y = L.ground(x); if (y < 1000) L.kelpD.push({ x, y: y + 12, h: 170 + r() * 330, c: pick(r, ['#1d9a7c', '#2fb487', '#157a74', '#57b56a']), s: r() * 9, f: r() < .3 }); }
  L.schools = []; for (let k = 0; k < D.W / 380; k++) L.schools.push({ x: r() * D.W, y: -200 + r() * 640, n: 5 + r() * 9 | 0, s: .7 + r() * .9, v: (r() < .5 ? -1 : 1) * (26 + r() * 44), c: pick(r, CORAL), sd: r() * 99 });
  MECH.load(L, D, P, S); G.can = { drop: i > 1, dash: i > 2 };
  Object.assign(G, { L, energy: 1, flood: 0, thirst: 0, dead: 0, parts: [], chase: null, whale: null, beam: 0, lampLock: false, extra: [], respawn: { x: D.start, y: L.ground(D.start) } });
  G.inci = CAST.actor('inci', D.start, L.ground(D.start), { hold: 'fener' }); G.inci.ground = true; camSnap(); await step(1);
}
function camGoal() { const p = G.inci; return [clamp(p.x + p.face * 60 - VW * .46, 0, G.L.W - VW), clamp(p.y - 455, -900, 150)]; }
function camSnap() { const [x, y] = camGoal(); G.cam.x = x; G.cam.y = y; }

const part = o => { if (G.parts.length < 420) G.parts.push({ vx: 0, vy: 0, g: 0, r: 2, life: 1, age: 0, col: '#ffffff', w: 'e', drag: .98, ...o }); };
const burst = (n, x, y, f) => { for (let i = 0; i < n; i++) part({ x, y, ...f(Math.random(), Math.random() * TAU, i) }); };
function bubblesNow() {
  const out = [], p = G.inci; if (p.lamp > .02) out.push([p.lx + p.face * 10, p.ly + 6, REACH * smooth(p.lamp) * (1 + .02 * sin(G.t * 3))]);
  for (const l of G.L.lampD) if (l.k > .02) out.push([l.x, l.y - 78, l.r * l.k]); if (G.drop && G.drop.k > .02) out.push([G.drop.x, G.drop.y, 158 * smooth(G.drop.k) * (1 + .02 * sin(G.t * 2.4))]); for (const z of G.extra) if (z[2] > 2) out.push(z); return out;
}
const inWater = (x, y) => G.flood > .95 || (G.flood > 0 && y - G.cam.y > VH * (1 - G.flood * 1.15)) || G.bub.some(b => hyp(x - b[0], y - b[1]) < b[2] * .97);

function stepWorld(dt) {
  const { L, inci: p } = G, play = G.mode === 'play' && !G.dead; G.bub = bubblesNow();
  const c = play ? IN : { l: 0, r: 0, u: 0, d: 0, jump: 0, lamp: 0, jumpHit: 0 };
  MECH.step(dt, play);
  // the lantern
  const free = G.flood > .9 || L.lampD.some(l => l.k > .5 && hyp(p.x - l.x, p.y - 50 - l.y + 78) < l.r), want = play ? (c.lamp && !G.lampLock && (G.energy > .02 || free) && !p.spent) : p.wantLamp;
  if (G.energy <= .02 && !free) { if (c.lamp && !p.spent) SND.play('fener', .4, .6); p.spent = true; } if (!c.lamp) p.spent = false;
  if (want && !p.was) { SND.play('fener', .55, 1.15); SND.any('sicra', 3, .4); burst(14, p.lx, p.ly, (q, a) => ({ vx: cos(a) * 160 * q, vy: sin(a) * 160 * q, col: '#a8fff0', life: .7, r: 1.5 + q * 2 })); } if (!want && p.was && p.lamp > .5) { SND.any('sicra', 3, .3); }
  p.was = want; p.lamp = approach(p.lamp, want ? 1 : 0, dt * (want ? 3.4 : 4.5)); p.arm = approach(p.arm, p.lamp > .1 || p.armUp ? 1 : 0, dt * 6); p.reachT = Math.max(0, (p.reachT || 0) - dt); p.reach = approach(p.reach || 0, p.reachT > 0 && p.arm < .5 ? 1 : 0, dt * 9); p.push = approach(p.push || 0, p.shove > 0 && p.swim < .4 ? 1 : 0, dt * 7); p.shove = Math.max(0, (p.shove || 0) - dt);
  if (play) { if (want && !free) G.energy -= dt / 4.9; else if (!want && (p.ground || free)) G.energy += dt / 1.5; else if (free) G.energy += dt / 1.2; G.energy = clamp(G.energy); }
  const wet = inWater(p.x, p.y - 46), was = p.wet; p.wet = wet;
  if (wet !== was) { SND.any('sicra', 3, .6); burst(16, p.x, p.y - 50, (q, a) => ({ vx: cos(a) * 190 * q + p.vx * .3, vy: sin(a) * 160 * q - 60 + p.vy * .3, g: 520, col: '#8ff3ea', life: .6 + q * .3, r: 1 + q * 2.4 })); if (!wet && p.vy < -60) p.vy = Math.min(p.vy * 1.12, -430); }
  if (play || p.phys) {
    const ax = (c.r - c.l) + (p.auto || 0);
    if (G.dash > 0) { p.face = Math.sign(p.vx) || p.face; p.ang = lerp(p.ang, clamp(Math.atan2(p.vy, Math.abs(p.vx)) + Math.PI / 2, .1, 2.6), .3); } else if (wet && !p.ground || (wet && (c.u || c.jump))) { // swim
      const ay = (c.d - (c.u || c.jump ? 1 : 0)), m = hyp(ax, ay) || 1; p.vx += ax / m * 1150 * dt; p.vy += ay / m * 1150 * dt + 46 * dt; const f = Math.pow(.075, dt); p.vx *= f; p.vy *= f; p.swim = approach(p.swim, 1, dt * 5); const sp = hyp(p.vx, p.vy);
      if (ax) p.face = Math.sign(ax); const ta = sp > 50 ? clamp(Math.atan2(p.vy, Math.abs(p.vx)) + Math.PI / 2, .1, 2.6) : .25; p.ang = lerp(p.ang, ta * clamp(sp / 260 + .25), 1 - Math.pow(.004, dt)); p.run = .1; if (ay || ax) p.ground = p.ground && ay >= 0; p.stroke = (p.stroke || 0) + dt * sp; if (p.stroke > 190) { p.stroke = 0; SND.play('yuzme', .35, .9 + Math.random() * .3); burst(3, p.x, p.y - 40, q => ({ vx: (q - .5) * 40, vy: -50 - q * 40, col: '#d8fff8', w: 's', life: 1.4, r: 1.5 + q * 3 })); }
    } else {
      p.swim = approach(p.swim, 0, dt * 6); p.ang = lerp(p.ang, 0, 1 - Math.pow(.002, dt)); const ms = p.auto ? p.pace || 95 : 236, a = p.ground ? 1500 : 1150; if (ax) { p.vx = approach(p.vx, ax * ms, a * dt); p.face = Math.sign(ax); } else p.vx = approach(p.vx, 0, (p.ground ? 1700 : 420) * dt); p.vy += (p.vy < 0 && c.jump ? 1180 : 1750) * dt; p.vy = Math.min(p.vy, 900);
      p.run = approach(p.run, p.ground && Math.abs(p.vx) > 14 ? clamp(Math.abs(p.vx) / 90, .4, 1) : 0, dt * 8);
    }
    p.coyote = p.ground ? .11 : Math.max(0, (p.coyote || 0) - dt); p.buf = c.jumpHit ? .12 : Math.max(0, (p.buf || 0) - dt); if (play) IN.jumpHit = 0;
    if (p.buf && p.coyote && (!wet || p.ground)) { p.vy = wet ? -330 : -590; p.ground = false; p.sq = .35; p.coyote = p.buf = 0; SND.any('savrul', 2, .16); }
    move(p, dt, wet);
  }
  p.air = approach(p.air, p.ground || p.swim > .5 ? 0 : 1, dt * 8); CAST.tick(p, dt, G.t, { wet, wind: L.dark || L.id === 'balina' ? -14 : -60 });
  if (p.ground && p.run > .3) { const s = Math.floor(p.ph / Math.PI); if (s !== p.st) { p.st = s; SND.any(L.step, 5, wet ? .12 : .34); if (!wet) burst(4, p.x, p.y, q => ({ vx: -p.vx * .15 + (q - .5) * 40, vy: -18 - q * 26, col: L.P.light, w: 'a', life: .7, r: 2 + q * 4, a: .35 })); } }
  if (!play) return;
  // lamps, pearls, drops
  for (const l of L.lampD) { if (!l.on && hyp(p.lx - l.x, p.ly - (l.y - 60)) < (p.lamp > .5 ? 150 : 62)) { l.on = 1; G.respawn = { x: l.x, y: l.y }; SND.play('lamba', .9); SND.play('gong', .25, 1.4); burst(34, l.x, l.y - 56, (q, a) => ({ vx: cos(a) * 240 * q, vy: sin(a) * 240 * q, col: '#c8fff2', life: 1.3, r: 1.5 + q * 3 })); G.onLamp && G.onLamp(l); } }
  for (const q of L.pearlD) if (!q.got && inWater(q.x, q.y) && hyp(p.x - q.x, p.y - 50 - q.y) < 58) { q.got = true; G.save.pearls.push(q.id); saveGame(); SND.play('inci', 1); burst(40, q.x, q.y, (k, a) => ({ vx: cos(a) * 200 * k, vy: sin(a) * 200 * k, col: '#fff3d8', life: 1.6, r: 1 + k * 3 })); UI.pearl(q.id); }
  for (const q of L.dropD) { q.cd = Math.max(0, q.cd - dt); if (!q.cd && hyp(p.x - q.x, p.y - 50 - q.y) < 54) { q.cd = 7; G.energy = 1; p.spent = false; SND.any('kabarcik', 3, .9); SND.play('inci', .35, 1.7); burst(16, q.x, q.y, (k, a) => ({ vx: cos(a) * 150 * k, vy: sin(a) * 150 * k, col: '#7ff0ff', life: .8, r: 1 + k * 3 })); } }
  for (const j of L.jellyD) { j.hit = Math.max(0, j.hit - dt * 2); if (inWater(j.x, j.y) && p.vy > -40 && Math.abs(p.x - j.x) < 62 && Math.abs(p.y - j.y + 18) < 30) { p.vy = -640; p.ground = false; j.hit = 1; G.energy = Math.min(1, G.energy + .5); SND.any('kabarcik', 3, .8); SND.play('lamba', .3, 2); } }
  // the thirsty
  let dry = 0;
  for (const z of L.thirstD) {
    if (z.a <= 0) continue; const dx = p.x - z.x, d = hyp(dx, p.y - z.y), w = inWater(z.x, z.y - 60); if (!z.awake && !z.hold && (d < (p.lamp > .4 ? 430 : 210))) { z.awake = 1; SND.any('susuz', 3, .8, clamp(dx / -600, -1, 1)); }
    if (z.heal >= 1) { z.a -= dt * .5; z.y -= dt * 46; if (Math.random() < dt * 22) part({ x: z.x + (Math.random() - .5) * 40, y: z.y - Math.random() * 110, vy: -50, col: '#a8fff0', life: 1.4, r: 2 + Math.random() * 2 }); continue; }
    if (z.awake) {
      if (!z.hold && Math.abs(dx) > 8 && d < 900) { const sp = (w ? 34 : 74) * (.6 + .4 * hash(Math.floor(G.t * 3 + z.seed))), nx = z.x + Math.sign(dx) * sp * dt, gy = L.ground(nx + Math.sign(dx) * 14); if (Math.abs(gy - z.y) < 40 && !MECH.block(nx, z.y, z.x, 150)) { z.moving = 1; z.x = nx; z.y = L.ground(nx); z.ph += sp * dt * .155; } else z.moving = 0; z.face = Math.sign(dx); } else z.moving = 0;
      z.near = approach(z.near, d < 150 ? 1 : 0, dt * 3); z.snd = (z.snd || 2) - dt; if (z.snd < 0 && d < 600) { z.snd = 2.4 + Math.random() * 3; SND.any('susuz', 3, .5, clamp(-dx / 600, -1, 1)); }
      if (w) { z.heal += dt / 1.55; if (z.heal >= 1) { SND.play('inci', .7, .7); SND.play('susuz2', .5, 1.5); G.energy = 1; burst(46, z.x, z.y - 60, (q, a) => ({ vx: cos(a) * 170 * q, vy: sin(a) * 170 * q - 40, col: '#9ff6ea', life: 1.8, r: 1 + q * 3.4 })); G.onHeal && G.onHeal(z); } } else z.heal = Math.max(0, z.heal - dt * .15);
      if (d < 62 && z.heal < .75 && Math.abs(p.y - z.y) < 100) dry = 1;
      if (!w && Math.random() < dt * 9) part({ x: z.x + (Math.random() - .5) * 26, y: z.y - 40 - Math.random() * 60, vy: 40, vx: -10, g: 160, col: L.P.light, w: 'a', life: .9, r: 1.6, a: .7 });
    }
  }
  G.thirst = clamp(G.thirst + (dry ? dt * 1.05 : -dt * .4)); if (dry) G.energy = Math.max(0, G.energy - dt * .12); SND.loop('kalp', G.thirst > .15 ? G.thirst : 0);
  if (G.chase) stepChase(dt);
  if (G.thirst >= 1 || p.y > 1150) die(); G.trig && G.trig(p);
}
function move(p, dt, wet) {
  const L = G.L, n = Math.max(1, Math.ceil(hyp(p.vx, p.vy) * dt / 9));
  for (let i = 0; i < n; i++) {
    const ox0 = p.x, nx = clamp(p.x + p.vx * dt / n, 24, L.W - 24), d = Math.sign(p.vx), gy = L.ground(nx + d * 12), step = p.ground ? 24 : 9;
    if (d && gy < p.y - step && gy < p.y - 9) { if (wet && gy > p.y - 60) p.y = gy - 1; else p.vx = 0; } else if (d && MECH.block(nx, p.y, p.x)) p.vx = 0; else p.x = nx;
    for (const b of L.boxD) if (!b.set && p.y > b.y - b.h + 7 && p.y - 88 < b.y && Math.abs(p.x - b.x) < b.w / 2 + 13) { const q = Math.sign(p.x - b.x) || 1, ov = b.w / 2 + 13 - Math.abs(p.x - b.x); if (d === -q) { let w = ov * (wet ? .9 : .52), ok = 0; while (w > .2 && MECH.shove(b, -q * Math.min(w, 4))) { w -= 4; ok = 1; } if (ok) { p.shove = .12; b.sn = (b.sn || 0) - dt / n; if (b.sn < 0 && !wet) { b.sn = .42; SND.play('gicirti', .25, 1.5); } } } p.x = b.x + q * (b.w / 2 + 13); if (MECH.block(p.x, p.y, ox0)) p.x = ox0; }
    const oy = p.y; p.y += p.vy * dt / n; { const rf = MECH.roof(p.x, p.y); if (rf !== null && p.vy < 0) { p.y = Math.max(p.y, rf); p.vy = Math.max(p.vy, 0); } } const g = Math.min(L.ground(p.x)), fall = p.vy >= 0, wasG = p.ground; let land = null;
    if (p.y >= g - (wasG && fall ? 15 : 0)) land = g;
    if (fall && !(wet && IN.d && G.mode === 'play')) for (const f of L.platD) if (p.x > f.x - 8 && p.x < f.x + f.w + 8 && oy <= f.y + 3 && p.y >= f.y - (wasG ? 6 : 0) && (f.kind !== 'deniz' || inWater(clamp(p.x, f.x, f.x + f.w), f.y)) && !(f.gone > 0)) land = Math.min(land ?? 1e9, f.y);
    if (fall) for (const b of L.boxD) if (Math.abs(p.x - b.x) < b.w / 2 + 9 && oy <= b.y - b.h + 6 && p.y >= b.y - b.h - (wasG ? 7 : 0)) land = Math.min(land ?? 1e9, b.y - b.h);
    if (land !== null && (fall || p.y > land + 2)) { if (!p.ground && p.vy > 330) { SND.play('dusus', .3, 1.2); SND.any(L.step, 5, .5); burst(10, p.x, land, (q, a) => ({ vx: (q - .5) * 200, vy: -30 * q, col: L.P.light, w: 'a', life: .8, r: 3 + q * 5, a: .35 })); } if (!p.ground) p.sq = Math.max(p.sq || 0, clamp(p.vy / 620)); p.y = land; p.vy = 0; p.ground = true; }
    else if (p.y < g - 3) { const on = L.platD.some(f => Math.abs(p.y - f.y) < 1 && p.x > f.x - 8 && p.x < f.x + f.w + 8 && (f.kind !== 'deniz' || inWater(clamp(p.x, f.x, f.x + f.w), f.y)) && !(f.gone > 0)); const ob = L.boxD.some(b => Math.abs(p.x - b.x) < b.w / 2 + 9 && Math.abs(p.y - (b.y - b.h)) < 8); if (!on && !ob || p.vy < 0) p.ground = false; }
  }
  if (p.y < -760 && p.vy < 0) p.vy = 0;
}
function die() { if (G.dead) return; G.dead = 1; SND.play('dusus', .7, .8); SND.play('susuz_aci', .4); G.inci.vx = 0;
  const tok = STORY.token; (async () => { await STORY.tween(.55, v => FX.fade = v); if (tok !== STORY.token) return; const p = G.inci, r = G.respawn; Object.assign(p, { x: r.x, y: r.y, vx: 0, vy: 0, ground: true, swim: 0, ang: 0, cape: null, hair: null, lamp: 0 }); G.thirst = 0; G.energy = 1; if (G.chase) { G.chase.x = r.x - 760; G.chase.wait = .8; } for (const z of G.L.thirstD) if (z.heal < 1 && !z.hold) { z.x = z.x0; z.y = G.L.ground(z.x); z.awake = 0; z.heal = 0; } MECH.reset(); camSnap(); G.dead = 0; await STORY.tween(.7, v => FX.fade = 1 - v); })(); }
function stepChase(dt) {
  const c = G.chase, p = G.inci; if (c.wait > 0) { c.wait -= dt; return; } const gap = p.x - c.x; c.x += (gap > 900 ? 330 : gap > 560 ? 232 : gap > 330 ? 206 : 176) * dt; c.y = lerp(c.y, p.y - 90, 1 - Math.pow(.4, dt)); G.shake = Math.max(G.shake, clamp(1 - gap / 900) * 5); c.snd = (c.snd || 0) - dt; if (c.snd < 0) { c.snd = 3.5 + Math.random() * 3; SND.any('homurtu', 2, .7); if (Math.random() < .4) SND.play('kukreme', .5, .9 + Math.random() * .2); }
  if (Math.random() < dt * 50) part({ x: c.x + 60 + Math.random() * 90, y: G.cam.y + Math.random() * VH, vx: 160 + Math.random() * 160, col: '#6a4030', w: 'a', life: 1, r: 1.5 + Math.random() * 3, a: .8 }); if (gap < 40) { G.thirst = 1; }
}

// ---------- drawing ----------
function drawStrip(g, s, cx, cy, yo = 0) { const q = s.c.width / s.w, x = clamp(cx * s.par, 0, s.w - VW), y = -60 - cy * s.vp + yo; g.drawImage(s.c, x * q, 0, VW * q, s.c.height, 0, y, VW, s.H); if (y + s.H < VH) { g.fillStyle = g._pit; g.fillRect(0, y + s.H - 2, VW, VH); } }
function drawPut(g, v, x, y, s, flip) { g.save(); g.translate(x, y); g.scale(flip ? -s : s, s); g.drawImage(v.c, -v.ox, -v.oy, v.w, v.h); g.restore(); }
function world(g, B) {
  const { L, cam, t, inci } = G, P = B ? L.S : L.P, cx = cam.x, cy = cam.y, vis = (x, m = 500) => x > cx - m && x < cx + VW + m; g._pit = mix(P.near, P.dark, .4);
  const sx = clamp(cx * .03, 0, 1720 - VW); g.drawImage(B ? L.skyB : L.sky, sx, 0, VW, VH, 0, 0, VW, VH);
  const st = B ? L.stripsB : L.strips; drawStrip(g, st[0], cx, cy);
  drawStrip(g, st[1], cx, cy); drawStrip(g, st[2], cx, cy);
  if (G.whale) CAST.whale(g, null, G.whale.x - cx, G.whale.y - cy, G.whale.s, t, G.whale.f, G.whale.a ?? 1, G.whale.tilt || 0);
  { const d = g.createLinearGradient(0, 0, 0, VH); d.addColorStop(0, rgba(P.far, 0)); d.addColorStop(1, rgba(P.far, B ? .3 : L.dark ? .12 : .34)); g.fillStyle = d; g.fillRect(0, 0, VW, VH); }
  g.save(); g.translate(-cx, -cy);
  for (const o of L.propD) if (!o.fr && vis(o.x, 600)) drawPut(g, B ? o.B : o.A, o.x, o.y, o.s, o.o.flip);
  if (B) { for (const k of L.kelpD) if (!k.f && vis(k.x, 120)) CAST.kelp(g, k.x, k.y, k.h, t, k.c, k.s); for (const s of L.schools) { const X = ((s.x + s.v * t) % L.W + L.W) % L.W; if (vis(X, 200)) for (let i = 0; i < s.n; i++) CAST.fish(g, X + (hash(i + s.sd) - .5) * 190 + sin(t + i) * 9, s.y + (hash(i * 3 + s.sd) - .5) * 90 + sin(t * 1.4 + i * 2) * 8, s.s * (.7 + hash(i) * .5), t * 9 + i, Math.sign(s.v), i % 4 ? s.c : '#fff1c8'); } }
  for (const c of B ? L.chunksB : L.chunks) if (c && c.x < cx + VW && c.x + 1024 > cx) g.drawImage(c.c, c.x, c.y);
  for (const f of L.platD) if (vis(f.x, 600) && !(f.gone > 0)) { const c = B ? f.b : f.a, sh = f.t > 0 ? (Math.random() - .5) * 5 : 0; if (f.move) { g.strokeStyle = rgba(P.dark, .7); g.lineWidth = 3; g.setLineDash([8, 6]); g.beginPath(); for (const q of [16, f.w - 16]) { g.moveTo(f.x + q, f.y + 6); g.lineTo(f.x0 + q, f.y - 900); } g.stroke(); g.setLineDash([]); } if (c) g.drawImage(c, f.x - 20 + sh, f.y - 20 + Math.abs(sh) * .4); }
  MECH.draw(g, B, P, vis);
  for (const l of L.lampD) if (vis(l.x, 100)) CAST.lampShell(g, l.x, l.y, l.on, P, t);
  if (B) for (const j of L.jellyD) if (vis(j.x, 200)) CAST.jelly(g, null, j.x, j.y + sin(t * 1.2 + j.k) * 5 + j.hit * 14, 1.25, t + j.k, j.col);
  if (B) for (const q of L.pearlD) if (!q.got && vis(q.x, 60)) { g.fillStyle = '#d8a8b4'; g.beginPath(); g.ellipse(q.x, q.y + 15, 27, 12, 0, 0, Math.PI); g.fill(); g.fillStyle = '#fff6e6'; g.beginPath(); g.arc(q.x, q.y + sin(t * 2) * 2, 10, 0, TAU); g.fill(); g.fillStyle = '#f0b8c4'; g.beginPath(); g.ellipse(q.x, q.y - 12, 27, 13, -.12, Math.PI, 0); g.fill(); }
  for (const z of L.thirstD) if (z.a > 0 && vis(z.x, 160)) z.eye = CAST.thirsty(g, z, P, t);
  G.scene && G.scene(g, B, P);
  for (const a of G.actors || []) CAST.draw(g, a, P); if (!inci.hide) CAST.draw(g, inci, P);
  if (B) for (const k of L.kelpD) if (k.f && vis(k.x, 120)) CAST.kelp(g, k.x, k.y + 20, k.h * .7, t, mix(k.c, '#032030', .35), k.s);
  for (const o of L.propD) if (o.fr && vis(o.x, 600)) drawPut(g, B ? o.B : o.A, o.x, o.y, o.s, o.o.flip);
  if (G.chase) CAST.thirst(g, null, G.chase.x, G.chase.y, t);
  if (!B) for (const q of G.parts) if (q.w === 'a') { g.globalAlpha = (q.a || 1) * (1 - q.age / q.life); g.fillStyle = q.col; g.beginPath(); g.arc(q.x, q.y, q.r * (1 + q.age), 0, TAU); g.fill(); } g.globalAlpha = 1;
  g.restore(); drawStrip(g, L.front, cx, cy, 40);
}
function shine(e, lights) { // glowing things, and the lamps' list for the shader
  const { L, cam, t, inci: p } = G; e.save(); e.translate(-cam.x, -cam.y); const li = (x, y, r, c, a) => { if (x > cam.x - r && x < cam.x + VW + r) lights.push([x - cam.x, y - cam.y, r, c, a]); };
  if (!p.hide && p.hold === 'fener') { const k = .3 + p.lamp * .7, f = 1 + sin(t * 9) * .03 + sin(t * 23) * .02; glow(e, p.lx, p.ly, (34 + 40 * k) * (p.wet ? .5 : 1), '#9ff5e6', .38 * k * f); li(p.lx, p.ly, 190 + 270 * k, [.62, .95, .88], (L.dark ? 1.1 : .6) * k * f); }
  for (const l of L.lampD) { l.k = approach(l.k, l.on, .012); if (l.k > 0) { glow(e, l.x, l.y - 56, 90, '#b8fff0', .5 * l.k); li(l.x, l.y - 60, 430, [.6, 1, .9], .75 * l.k); } else glow(e, l.x, l.y - 56, 22, '#ffd9a0', .10 + .05 * sin(t * 2)); }
  for (const j of L.jellyD) { const s = inWater(j.x, j.y) ? 1 : .12; glow(e, j.x, j.y - 6, 84, j.col, .3 * s); if (s === 1 || L.dark) li(j.x, j.y, 260, hex(j.col).map(v => v / 255), L.dark ? .8 : .3); }
  for (const q of L.pearlD) if (!q.got) { const s = inWater(q.x, q.y) ? 1 : .16; glow(e, q.x, q.y, 60, '#ffe9c0', (.35 + .12 * sin(t * 3)) * s); if (s < 1 && Math.random() < .03) part({ x: q.x + (Math.random() - .5) * 40, y: q.y + 14, vy: -26, col: '#ffe9c0', life: 1.4, r: 1.2 }); }
  for (const q of L.dropD) if (!q.cd) { const y = q.y + sin(t * 2 + q.x) * 6; glow(e, q.x, y, 44, '#59dcff', .5); e.fillStyle = '#c8f8ff'; e.beginPath(); e.moveTo(q.x, y - 12); e.bezierCurveTo(q.x + 9, y + 2, q.x + 7, y + 10, q.x, y + 10); e.bezierCurveTo(q.x - 7, y + 10, q.x - 9, y + 2, q.x, y - 12); e.fill(); if (L.dark) li(q.x, y, 170, [.3, .8, 1], .6); }
  for (const z of L.thirstD) if (z.a > 0 && z.awake && z.eye) { const c = z.heal > .5 ? '#a8fff0' : '#ff8a2e'; glow(e, z.eye[0], z.eye[1], 20 + z.heal * 70, c, .5 * Math.min(1, z.a * 2)); if (L.dark) li(z.eye[0], z.eye[1], 170, hex(c).map(v => v / 255), .7); }
  if (G.whale) { e.save(); e.translate(cam.x, cam.y); CAST.whale(null, e, G.whale.x - cam.x, G.whale.y - cam.y, G.whale.s, t, G.whale.f, G.whale.a ?? 1, G.whale.tilt || 0); e.restore(); }
  if (G.chase) { CAST.thirst(null, e, G.chase.x, G.chase.y, t); li(G.chase.x - 60, G.chase.y - 60, 420, [1, .42, .14], .8); }
  MECH.shine(e, li); G.sceneE && G.sceneE(e, li);
  for (const q of G.parts) if (q.w !== 'a') { e.globalAlpha = 1 - q.age / q.life; e.fillStyle = q.col; e.beginPath(); e.arc(q.x, q.y, q.r, 0, TAU); if (q.w === 's') { e.strokeStyle = q.col; e.lineWidth = 1; e.stroke(); } else e.fill(); } e.globalAlpha = 1;
  e.restore();
}
function stepParts(dt) {
  const { L, cam } = G; for (let i = G.parts.length; i--;) { const q = G.parts[i]; q.age += dt; if (q.age > q.life) { G.parts.splice(i, 1); continue; } q.vy += q.g * dt; q.vx *= q.drag; q.x += q.vx * dt; q.y += q.vy * dt; }
  if (Math.random() < dt * (L.dark ? 16 : 26)) part({ x: cam.x + Math.random() * (VW + 200), y: cam.y + Math.random() * VH, vx: -(20 + Math.random() * 70), vy: (Math.random() - .5) * 14, col: L.dark ? '#3f8f9a' : mix(L.P.rim, L.P.sky[2], Math.random()), w: L.dark ? 'e' : 'a', a: .5, life: 4, r: .7 + Math.random() * 1.7, drag: 1 });
  for (const b of G.bub) if (Math.random() < dt * 7) { const a = Math.random() * TAU, d = Math.random() * b[2] * .8; part({ x: b[0] + cos(a) * d, y: b[1] + sin(a) * d, vy: -36 - Math.random() * 40, w: 's', col: '#c8fff4', life: 1.1, r: 1 + Math.random() * 3.4 }); }
  if (G.flood > .5 && Math.random() < dt * 24) part({ x: cam.x + Math.random() * VW, y: cam.y + VH * (.3 + Math.random() * .8), vy: -50 - Math.random() * 50, w: 's', col: '#c8fff4', life: 3, r: 1 + Math.random() * 4 });
}
function drawWorld(dt) {
  const { L, cam, inci: p } = G; if (!G.camHold) { const [x, y] = camGoal(), k = 1 - Math.pow(.035, dt); cam.x = lerp(cam.x, G.chase ? clamp(p.x - VW * .52, 0, L.W - VW) : x, k); cam.y = lerp(cam.y, y, 1 - Math.pow(p.ground ? .08 : .2, dt)); }
  G.shake = Math.max(0, G.shake - dt * 9); const ox = cam.x, oy = cam.y; cam.x += (Math.random() - .5) * G.shake * 2; cam.y += (Math.random() - .5) * G.shake * 2; G.bub = bubblesNow(); stepParts(dt);
  const bs = G.bub.map(b => [b[0] - cam.x, b[1] - cam.y, b[2]]).filter(b => b[0] > -b[2] - 60 && b[0] < VW + b[2] + 60 && b[1] > -b[2] - 60 && b[1] < VH + b[2] + 60), wet = bs.length > 0 || G.flood > 0;
  GFX.begin(); if (G.flood < 1.0) world(GFX.a, false);
  if (wet) { const g = GFX.b; g.save(); if (!G.flood) { g.beginPath(); for (const b of bs) g.rect(b[0] - b[2] - 34, b[1] - b[2] - 34, b[2] * 2 + 68, b[2] * 2 + 68); g.clip(); } world(g, true); g.restore(); }
  const lights = []; shine(GFX.e, lights); const P = L.P, inWet = p.wet || G.flood > .8; SND.tick(inWet && G.mode === 'play'); SND.loop('su_dongu', wet && inWet ? .5 : wet ? .16 : 0); SND.loop('kabarcik_dongu', inWet ? .3 : 0);
  if (G.mode === 'play') FX.dry = lerp(FX.dry, G.thirst, .2);
  GFX.present({ ...FX, t: G.t, cx: cam.x, cy: cam.y, wet, flood: G.flood, bubbles: bs, lights, amb: P.amb, seaAmb: L.dark ? [.62, .72, .78] : [.96, .98, .98], rim: [.55, 1, .92], rayCol: P.rayCol, rays: P.rays, seaRays: L.dark ? .14 : .36, heat: P.heat, lift: P.lift, gain: P.gain, sat: P.sat * FX.sat }); cam.x = ox; cam.y = oy;
}
function saveGame() { try { localStorage.setItem('sondamla', JSON.stringify(G.save)); } catch { } }
