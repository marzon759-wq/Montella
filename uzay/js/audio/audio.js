import { clamp, rng, seedOf } from '../core/util.js';
// Tümü WebAudio ile üretilen ses: ortam müziği, motor, rüzgâr, yağmur, gök gürültüsü, adımlar.
// Havasız dünyalarda dış sesler yalnız giysiden iletilen boğuk titreşim olarak duyulur.
const MOODS = { // kök nota (MIDI), akorlar (yarım ses), parlaklık Hz, tempo sn
  space: [38, [[0, 7, 12, 16, 19], [-3, 4, 12, 16, 21], [-7, 5, 9, 12, 21], [-5, 7, 11, 14, 19]], 900, 13],
  warm: [41, [[0, 7, 12, 16, 23], [-5, 7, 11, 14, 19], [-3, 9, 12, 16, 19], [-7, 5, 9, 16, 21]], 1300, 11],
  desert: [38, [[0, 7, 12, 15, 22], [-2, 5, 10, 14, 17], [-4, 3, 8, 15, 19], [0, 5, 7, 12, 17]], 800, 13],
  dread: [33, [[0, 7, 13, 15], [1, 8, 12, 17], [-2, 6, 13, 15], [0, 6, 12, 19]], 420, 15],
  ice: [45, [[0, 7, 14, 16, 23], [-4, 8, 12, 19, 22], [-7, 5, 12, 16, 19], [-2, 5, 14, 17, 21]], 1700, 14],
};
const moodOf = (b, sys) => !b ? (['sgra', 'crab'].includes(sys) ? 'dread' : 'space') : ({ earth: 'warm', trappist1e: 'warm', mars: 'desert', titan: 'desert', saturn: 'warm', venus: 'dread', io: 'dread', trappist1b: 'dread', jupiter: 'dread', hd189733b: 'dread' })[b.id] || (b.kind === 'star' ? 'dread' : ['europa', 'enceladus', 'pluto', 'uranus', 'neptune'].includes(b.id) ? 'ice' : 'space');
const hz = (m) => 440 * 2 ** ((m - 69) / 12);

export function createAudio(ctx) {
  let ac = null, master, music, sfx, muffle, verb, noise, loops = {}, mood = 'space', chord = 0, next = 0, nextPing = 0, volume = ctx.store.get('volume', .8), r = rng(seedOf('ufuk')), breath = 0, alarmAt = 0;
  const off = [];
  function init() {
    const AC = window.AudioContext || window.webkitAudioContext; if (!AC) return false;
    ac = new AC({ latencyHint: 'interactive' });
    const comp = ac.createDynamicsCompressor(); comp.threshold.value = -16; comp.ratio.value = 5; comp.connect(ac.destination);
    master = gain(volume, comp); music = gain(.5, master); sfx = gain(.9, master);
    muffle = ac.createBiquadFilter(); muffle.type = 'lowpass'; muffle.frequency.value = 18000; muffle.connect(sfx); // dış dünya sesi buradan geçer
    const len = ac.sampleRate * 3.5 | 0, ir = ac.createBuffer(2, len, ac.sampleRate);
    for (let c = 0; c < 2; c++) { const d = ir.getChannelData(c); let lp = 0; for (let i = 0; i < len; i++) { const k = i / len; lp += ((Math.random() * 2 - 1) - lp) * (.7 - k * .55); d[i] = lp * (1 - k) ** 2.6; } }
    verb = ac.createConvolver(); verb.buffer = ir; const vg = gain(.8, master); verb.connect(vg);
    noise = ac.createBuffer(1, ac.sampleRate * 4, ac.sampleRate); const n = noise.getChannelData(0); for (let i = 0; i < n.length; i++) n[i] = Math.random() * 2 - 1;
    // Sürekli katmanlar: [filtre türü, frekans, Q, hedef]
    loops.wind = loop('bandpass', 420, .7, muffle); loops.gust = loop('bandpass', 1300, 2.2, muffle); loops.rain = loop('highpass', 2600, .3, muffle);
    loops.rumble = loop('lowpass', 70, .8, sfx); loops.engine = loop('lowpass', 180, 1.1, sfx); loops.jet = loop('bandpass', 700, .6, sfx); loops.sand = loop('highpass', 4200, .5, muffle);
    const o = ac.createOscillator(), o2 = ac.createOscillator(); o.type = 'sawtooth'; o2.type = 'triangle'; o.frequency.value = 46; o2.frequency.value = 69.5;
    const f = ac.createBiquadFilter(); f.type = 'lowpass'; f.frequency.value = 160; const g = gain(0, sfx); o.connect(f); o2.connect(f); f.connect(g); o.start(); o2.start(); loops.hum = { g, f, o, o2 };
    return true;
  }
  const gain = (v, to) => { const g = ac.createGain(); g.gain.value = v; g.connect(to); return g; };
  function loop(type, freq, Q, to) { const s = ac.createBufferSource(); s.buffer = noise; s.loop = true; s.playbackRate.value = .9 + r() * .2; const f = ac.createBiquadFilter(); f.type = type; f.frequency.value = freq; f.Q.value = Q; const g = gain(0, to); s.connect(f); f.connect(g); s.start(0, r() * 3); return { g, f }; }
  const set = (p, v, k = .25) => p.setTargetAtTime(v, ac.currentTime, k);
  function burst(o) { // gürültü darbesi
    const t = ac.currentTime + (o.at || 0), s = ac.createBufferSource(); s.buffer = noise; s.loop = true;
    const f = ac.createBiquadFilter(); f.type = o.type || 'lowpass'; f.Q.value = o.q || .7; f.frequency.setValueAtTime(o.f0, t); f.frequency.exponentialRampToValueAtTime(Math.max(20, o.f1 || o.f0), t + o.d);
    const g = gain(0, o.to || sfx); g.gain.setValueAtTime(.0001, t); g.gain.exponentialRampToValueAtTime(o.v, t + (o.a || .005)); g.gain.exponentialRampToValueAtTime(.0001, t + o.d);
    if (o.wet) { const w = gain(o.wet, verb); g.connect(w); } s.connect(f); f.connect(g); s.start(t, r() * 3); s.stop(t + o.d + .05);
  }
  function tone(o) {
    const t = ac.currentTime + (o.at || 0), s = ac.createOscillator(); s.type = o.type || 'sine'; s.frequency.setValueAtTime(o.f, t); if (o.f1) s.frequency.exponentialRampToValueAtTime(o.f1, t + o.d);
    const g = gain(0, o.to || sfx); g.gain.setValueAtTime(.0001, t); g.gain.exponentialRampToValueAtTime(o.v, t + (o.a || .01)); g.gain.exponentialRampToValueAtTime(.0001, t + o.d);
    if (o.wet) g.connect(gain(o.wet, verb)); s.connect(g); s.start(t); s.stop(t + o.d + .05);
  }
  const air = () => { const b = ctx.state.body; return !b ? 0 : b.surface ? clamp(b.surface.pressure * 6, 0, 1) || (b.surface.pressure > .001 ? .35 : 0) : 1; };
  function pad() { // dört akorluk yavaş döngü
    const [root, chords, bright, dur] = MOODS[mood], c = chords[chord++ % chords.length], t = ac.currentTime;
    c.forEach((n, i) => { for (const det of [-5, 6]) {
      const o = ac.createOscillator(); o.type = i ? 'triangle' : 'sawtooth'; o.frequency.value = hz(root + n + (i ? 12 : 0)); o.detune.value = det + r() * 4;
      const f = ac.createBiquadFilter(); f.type = 'lowpass'; f.frequency.setValueAtTime(bright * .35, t); f.frequency.linearRampToValueAtTime(bright * (i ? 1 : .4), t + dur * .5); f.frequency.linearRampToValueAtTime(bright * .3, t + dur * 1.4);
      const g = gain(0, music); g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime((i ? .032 : .04) / (1 + i * .15), t + dur * .4 + i * .3); g.gain.linearRampToValueAtTime(0, t + dur * 1.5);
      o.connect(f); f.connect(g); g.connect(verb); o.start(t); o.stop(t + dur * 1.5 + .1);
    } });
    next = t + dur;
  }
  function ping() { const [root, chords] = MOODS[mood], c = chords[(chord + 3) % chords.length], n = c[r() * c.length | 0]; const f = hz(root + n + 36 + (r() < .25 ? 12 : 0)); tone({ f, d: 3.2, v: .022, a: .02, to: music, wet: 1.1 }); tone({ f: f * 2.003, d: 1.6, v: .006, a: .01, to: music, wet: 1 }); if (r() < .4) tone({ f: f * 1.5, d: 2.6, v: .014, a: .02, at: .42, to: music, wet: 1 }); nextPing = ac.currentTime + 2.5 + r() * 7; }
  const vac = () => air() < .02;
  const FX = {
    click: () => { tone({ f: 620, f1: 880, d: .07, v: .06 }); },
    scan: () => { [0, 4, 7, 12, 16].forEach((n, i) => tone({ f: hz(69 + n), d: .7, v: .05, at: i * .075, wet: .5 })); },
    mission: () => { [0, 7, 12, 16, 19, 24].forEach((n, i) => tone({ type: 'triangle', f: hz(57 + n), d: 2.4, v: .06, a: .03, at: i * .12, wet: .8 })); },
    collect: () => { tone({ f: 740, d: .3, v: .06 }); tone({ f: 1108, d: .5, v: .05, at: .08, wet: .5 }); },
    alarm: () => { for (let i = 0; i < 3; i++) { tone({ type: 'triangle', f: 520, d: .22, v: .09, at: i * .32 }); tone({ type: 'triangle', f: 392, d: .22, v: .09, at: i * .32 + .14 }); } },
    thunder: ({ distance = 1000, power = .7 } = {}) => { if (vac()) return; const at = Math.min(distance / 343, 7), near = clamp(1 - distance / 2500); if (near > .3) burst({ at, type: 'highpass', f0: 1800, f1: 600, d: .35, v: .35 * near * power, to: muffle, wet: .6 }); for (let i = 0; i < 4; i++) burst({ at: at + i * (.12 + r() * .4), f0: 260 + near * 500, f1: 45, d: 1.6 + r() * 2.5, v: (.55 - i * .08) * power * (.35 + near * .65), a: .03, to: muffle, wet: .7 }); },
    impact: ({ distance = 300, power = .7 } = {}) => { const v = power * clamp(1.1 - distance / 2500, .15, 1), a = vac(); burst({ at: a ? distance / 1500 : distance / 400, f0: a ? 90 : 700, f1: 28, d: a ? 1.6 : 3, v: v * .9, to: sfx, wet: a ? .1 : .7 }); tone({ f: 62, f1: 24, d: 1.4, v: v * .6, at: a ? distance / 1500 : distance / 400 }); },
    quake: ({ power = .6 } = {}) => { burst({ f0: 75, f1: 32, d: 4.5, v: .7 * power, a: .6 }); },
    step: () => { const p = vac() ? 170 : { ice: 2600, desert: 900, dunes: 800, terran: 1100 }[ctx.state.body?.surface?.biome] || 1400; burst({ type: vac() ? 'lowpass' : 'bandpass', f0: p * (.85 + r() * .3), f1: p * .5, d: .11, v: vac() ? .22 : .12 }); burst({ f0: 130, f1: 60, d: .09, v: .25 }); },
    jump: () => burst({ f0: 320, f1: 110, d: .2, v: .2 }),
    land: ({ speed = 4 } = {}) => { burst({ f0: 240, f1: 45, d: .35, v: clamp(speed / 12, .1, .7) }); },
    vehicle: () => { tone({ type: 'sawtooth', f: 60, f1: 130, d: .7, v: .07 }); burst({ type: 'bandpass', f0: 2400, f1: 700, d: .5, v: .1 }); },
    warp: () => { tone({ type: 'sawtooth', f: 40, f1: 480, d: 3.6, v: .1, a: 2.4, wet: .8 }); tone({ f: 80, f1: 1700, d: 3.7, v: .07, a: 3, wet: .9 }); burst({ type: 'bandpass', f0: 200, f1: 5200, d: 3.7, v: .4, a: 3.1, q: 1.4, wet: .5 }); burst({ at: 3.6, f0: 900, f1: 30, d: 2.6, v: .8, wet: .9 }); },
    entry: () => { burst({ f0: 120, f1: 1500, d: 6, v: .8, a: 3.6, wet: .2 }); burst({ type: 'bandpass', f0: 500, f1: 2600, d: 5.8, v: .25, a: 4, q: .6 }); },
    launch: () => { burst({ f0: 900, f1: 90, d: 3.6, v: .9, a: .25, wet: .4 }); tone({ type: 'sawtooth', f: 38, f1: 110, d: 3, v: .12, a: .3 }); },
    event: () => { tone({ f: hz(50), d: 4, v: .1, a: .8, wet: 1 }); tone({ f: hz(57), d: 4, v: .06, a: 1.2, wet: 1 }); },
  };
  const play = (n, d) => { if (ac && ac.state === 'running' && FX[n]) FX[n](d || {}); };
  const on = (e, f) => off.push(ctx.bus.on(e, f));
  on('ui:click', () => play('click')); on('scan', () => play('scan')); on('mission:done', () => play('mission')); on('collect', () => play('collect'));
  on('alarm', () => { if (ac && ac.currentTime > alarmAt) { alarmAt = ac.currentTime + 6; play('alarm'); } });
  on('lightning', (d) => play('thunder', d)); on('impact', (d) => play('impact', d)); on('quake', (d) => play('quake', d)); on('footstep', () => play('step')); on('jump', () => play('jump')); on('land', (d) => play('land', d)); on('vehicle', () => play('vehicle'));
  on('warp:start', () => play('warp')); on('entry:start', () => play('entry')); on('launch', () => play('launch')); on('event:start', () => play('event'));
  const remood = () => { mood = moodOf(ctx.state.body, ctx.state.systemId); if (ac) next = Math.min(next, ac.currentTime + 1.5); };
  on('space:enter', remood); on('surface:enter', remood); on('menu', remood);
  let tick = 0;
  function update(dt, t) {
    if (!ac || ac.state !== 'running') return;
    if (ac.currentTime >= next) pad(); if (ac.currentTime >= nextPing) ping();
    if ((tick += dt) < .09 && !ctx.state.paused) return; tick = 0;
    const s = ctx.state, surf = s.surface, ship = ctx.ship, a = air(), ex = surf?.explorer, act = surf?.events?.active || [], has = (...n) => n.some((x) => act.includes(x));
    const flying = s.mode === 'space' || s.mode === 'entry' || s.mode === 'atmo', dust = surf?.env?.u.uDust.value || 0, w = surf ? Math.abs(surf.env.wind.x) + Math.abs(surf.env.wind.z) : 0;
    set(muffle.frequency, a < .02 ? 140 : s.body?.id === 'mars' ? 1500 : s.body?.id === 'venus' ? 900 : 15000, .5);
    const g = .55 + .45 * Math.sin(t * .37) * Math.sin(t * .83 + 1), wind = surf ? a * clamp(.05 + w * .02, 0, .5) + dust * .5 + (s.mode === 'atmo' ? .22 : 0) : 0;
    set(loops.wind.g.gain, wind * g, .4); set(loops.wind.f.frequency, 260 + w * 14 + g * 260 + dust * 300, .6); set(loops.gust.g.gain, wind * .22 * g * g, .4); set(loops.gust.f.frequency, 800 + g * 900, .5);
    set(loops.sand.g.gain, dust * .16, .4); set(loops.rain.g.gain, has('rain') ? .16 : has('acidrain', 'methanerain', 'ammoniahail', 'glassrain', 'diamondrain') ? .08 : 0, 1.2);
    set(loops.rumble.g.gain, (has('volcano', 'geyser', 'cryovolcano', 'plume', 'flare', 'cme', 'storm') ? .55 : 0) + (surf?.env?.shake || 0) * .8 + (s.body?.kind === 'star' ? .4 : 0), .4);
    const sp = flying && s.mode !== 'menu' ? .25 + (ctx.input.throttle || 0) * .75 : 0, bo = ship?.boostAmount || 0;
    set(loops.engine.g.gain, sp * .22 + bo * .3, .2); set(loops.engine.f.frequency, 120 + sp * 260 + bo * 900, .3); set(loops.hum.g.gain, sp * .05, .3); set(loops.hum.o.frequency, 42 + sp * 26 + bo * 22, .3); set(loops.hum.o2.frequency, 63.5 + sp * 38 + bo * 30, .3);
    const rover = ex?.mode === 'rover', v = ex?.velocity ? Math.hypot(ex.velocity.x, ex.velocity.z) : 0;
    set(loops.jet.g.gain, ex?.mode === 'jet' ? .22 : 0, .06); if (rover) { set(loops.hum.g.gain, .05 + clamp(v / 22) * .06, .1); set(loops.hum.o.frequency, 60 + v * 6, .1); set(loops.hum.o2.frequency, 91 + v * 9, .1); }
    // Kask içi nefes
    if (surf && ex && !rover) { breath -= .09; if (breath <= 0) { const fast = clamp(v / 6); burst({ type: 'bandpass', f0: 520, f1: 900, d: 1.1 - fast * .3, v: .022 + fast * .02, a: .4, q: 1.2 }); burst({ type: 'bandpass', f0: 800, f1: 340, d: 1.3 - fast * .3, v: .018 + fast * .02, a: .25, q: 1.1, at: 1.5 - fast * .5 }); breath = 4.2 - fast * 2; } }
    set(music.gain, s.paused ? .25 : .5, .5);
  }
  function unlock() { try { if (!ac && !init()) return; if (ac.state !== 'running') ac.resume().catch(() => {}); } catch (e) { console.error('ses', e); ac = null; } }
  const gest = () => unlock(); addEventListener('pointerup', gest); addEventListener('keydown', gest);
  document.addEventListener('visibilitychange', () => { if (ac) document.hidden ? ac.suspend() : ac.resume().catch(() => {}); });
  return { unlock, update, play, get volume() { return volume; }, setVolume(v) { volume = clamp(v); ctx.store.set('volume', volume); if (ac) set(master.gain, volume, .05); }, dispose() { off.forEach((f) => f()); ac?.close(); } };
}
