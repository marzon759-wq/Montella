// Tüm sesler burada, dosyasız üretilir: rüzgâr, ninni korosu, adımlar, canavarlar
const hz = m => 440 * 2 ** ((m - 69) / 12);
// Özgün ninni: üç parça, her tür birini taşır
export const LULL = { agir: [57, 64, 62, 60], koz: [64, 67, 69, 64], fener: [72, 71, 67, 69] };
export class Sound {
  constructor() { this.vol = .8; this.next = 0; this.mood = null; }
  start() {
    if (this.c) return this.c.resume(); const c = this.c = new (window.AudioContext || window.webkitAudioContext)();
    this.out = c.createGain(); this.out.gain.value = this.vol; const comp = c.createDynamicsCompressor(); this.out.connect(comp).connect(c.destination);
    const n = c.sampleRate * 4, b = c.createBuffer(2, n, c.sampleRate); for (let ch = 0; ch < 2; ch++) { const d = b.getChannelData(ch); for (let i = 0; i < n; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / n) ** 3; }
    this.rev = c.createConvolver(); this.rev.buffer = b; const rg = c.createGain(); rg.gain.value = .55; this.rev.connect(rg).connect(this.out);
    this.noiseBuf = c.createBuffer(1, c.sampleRate * 3, c.sampleRate); const d = this.noiseBuf.getChannelData(0); let l = 0; for (let i = 0; i < d.length; i++) { const w = Math.random() * 2 - 1; l = (l + .04 * w) / 1.04; d[i] = w * .35 + l * 4; }
    this.wind = this.loop(500, .7); this.wind2 = this.loop(1700, 4); this.low = this.loop(90, 1); this.setBed(0, 0, 0);
  }
  setVol(v) { this.vol = v; if (this.out) this.out.gain.setTargetAtTime(v, this.c.currentTime, .1); }
  loop(f, q) { const c = this.c, s = c.createBufferSource(), fl = c.createBiquadFilter(), g = c.createGain(); s.buffer = this.noiseBuf; s.loop = true; fl.type = 'bandpass'; fl.frequency.value = f; fl.Q.value = q; g.gain.value = 0; s.connect(fl).connect(g).connect(this.out); s.start(0, Math.random() * 2); return { fl, g }; }
  setBed(w, w2, low) { this.bed = [w, w2, low]; }
  setMood(m) { this.mood = m; this.next = 0; }
  env(g, t, a, peak, d) { g.gain.setValueAtTime(0.0001, t); g.gain.linearRampToValueAtTime(peak, t + a); g.gain.exponentialRampToValueAtTime(.0001, t + a + d); }
  osc(type, f, t, a, peak, d, wet = .6, detune = 0) { const c = this.c; if (!c) return; const o = c.createOscillator(), g = c.createGain(); o.type = type; o.frequency.value = f; o.detune.value = detune; this.env(g, t, a, peak, d); o.connect(g); g.connect(this.out); if (wet) { const w = c.createGain(); w.gain.value = wet; g.connect(w).connect(this.rev); } o.start(t); o.stop(t + a + d + .1); return o; }
  pluck(m, v = .16, dt = 0) { if (!this.c) return; const t = this.c.currentTime + dt, f = hz(m); this.osc('sine', f, t, .005, v, 1.8); this.osc('sine', f * 2.01, t, .004, v * .35, .9); this.osc('triangle', f * 3.98, t, .003, v * .1, .35); }
  // İnsan sesini andıran formantlı mırıltı
  voice(m, dur = 1.2, v = .12, dt = 0, vowel = 'u', n = 3) {
    if (!this.c) return; const c = this.c, t = c.currentTime + dt, F = { u: [330, 800, 2300], a: [720, 1180, 2600], o: [450, 850, 2500] }[vowel], mix = c.createGain();
    this.env(mix, t, Math.min(.25, dur * .3), v, dur); for (let i = 0; i < n; i++) { const o = c.createOscillator(), lf = c.createOscillator(), lg = c.createGain(); o.type = 'sawtooth'; o.frequency.setValueAtTime(hz(m) * .985, t); o.frequency.linearRampToValueAtTime(hz(m), t + .14); o.detune.value = (i - (n - 1) / 2) * 11; lf.frequency.value = 4.6 + i * .5; lg.gain.value = hz(m) * .007; lf.connect(lg).connect(o.frequency); for (const [j, ff] of F.entries()) { const b = c.createBiquadFilter(), g = c.createGain(); b.type = 'bandpass'; b.frequency.value = ff; b.Q.value = 7; g.gain.value = [1, .45, .12][j] * 1.6 / n; o.connect(b).connect(g).connect(mix); } o.start(t); lf.start(t); o.stop(t + dur + .6); lf.stop(t + dur + .6); }
    mix.connect(this.out); mix.connect(this.rev);
  }
  sing(notes, o = {}) { const { step = .85, v = .13, oct = 0, vowel = 'u', n = 3 } = o; notes.forEach((m, i) => { this.voice(m + oct, step * (i === notes.length - 1 ? 2.2 : 1.15), v, i * step, vowel, n); this.pluck(m + 12 + oct, v * .4, i * step); }); }
  full(o) { this.sing([...LULL.agir, ...LULL.koz, ...LULL.fener], o); }
  burst(f, q, peak, d, a = .005, type = 'bandpass', f2 = f) { const c = this.c; if (!c) return; const t = c.currentTime, s = c.createBufferSource(), b = c.createBiquadFilter(), g = c.createGain(); s.buffer = this.noiseBuf; s.loop = true; b.type = type; b.frequency.setValueAtTime(f, t); b.frequency.exponentialRampToValueAtTime(f2, t + a + d); b.Q.value = q; this.env(g, t, a, peak, d); s.connect(b).connect(g); g.connect(this.out); g.connect(this.rev); s.start(t, Math.random() * 2); s.stop(t + a + d + .1); }
  step(kind, v = 1) { if (!this.c) return; const t = this.c.currentTime; if (kind === 'snow') { this.burst(1900 + Math.random() * 700, 1.2, .16 * v, .13); this.burst(300, 1, .13 * v, .09); } else if (kind === 'huge') { const o = this.osc('sine', 62, t, .01, .5 * v, .7, .8); o?.frequency.exponentialRampToValueAtTime(26, t + .6); this.burst(240, .7, .3 * v, .5); } else { this.osc('triangle', 210, t, .003, .06 * v, .12); this.burst(1200, 3, .05 * v, .06); } }
  heart(v = .3) { if (!this.c) return; const t = this.c.currentTime; for (const [d, k] of [[0, 1], [.2, .7]]) this.osc('sine', 52, t + d, .01, v * k, .17, .1); }
  ignite() { this.burst(300, .6, .5, 1.6, .25, 'lowpass', 1800); [57, 64, 69].forEach((m, i) => this.voice(m, 2.4, .07, i * .12, 'a')); }
  roar(v = 1, base = 58) { if (!this.c) return; const t = this.c.currentTime; for (const d of [0, 14, -19]) { const o = this.osc('sawtooth', base, t, .35, .11 * v, 2.2, 1, d); o?.frequency.setValueAtTime(base * 1.5, t); o?.frequency.exponentialRampToValueAtTime(base * .7, t + 2.4); } this.burst(420, 2, .35 * v, 1.9, .3, 'bandpass', 150); }
  ice(v = 1) { for (let i = 0; i < 5; i++) this.pluck(92 + Math.random() * 14, .035 * v, i * .06 * Math.random() * 3); this.burst(5200, 6, .1 * v, .4); }
  bad() { if (!this.c) return; const t = this.c.currentTime; for (const m of [45, 46, 51]) this.osc('sawtooth', hz(m), t, .05, .05, 1.2); }
  thunder(v = 1) { this.burst(1300, .5, .5 * v, 2.6, .01, 'lowpass', 60); }
  update(dt) {
    if (!this.c || !this.bed) return; const t = this.c.currentTime, k = performance.now() / 1000, gust = .6 + .4 * Math.sin(k * .37) * Math.sin(k * .23 + 1);
    [this.wind, this.wind2, this.low].forEach((l, i) => l.g.gain.setTargetAtTime(this.bed[i] * (i < 2 ? gust : 1), t, .4)); this.wind.fl.frequency.setTargetAtTime(350 + 420 * gust, t, .5);
    if (!this.mood || t < this.next) return; const M = this.mood, ch = M.chords[this.ci = ((this.ci ?? -1) + 1) % M.chords.length]; this.next = t + M.len;
    for (const m of ch) for (const d of [-6, 6]) this.osc(M.wave || 'triangle', hz(m), t, M.len * .4, M.v || .022, M.len * .9, .9, d);
    this.osc('sine', hz(ch[0] - 12), t, 2, .07, M.len, .2);
    for (let i = 0; i < M.dens; i++) if (Math.random() < .55) this.pluck(ch[Math.random() * ch.length | 0] + 12 * (1 + (Math.random() * 2 | 0)), .035, Math.random() * M.len);
  }
}
export const MOODS = {
  uzay: { chords: [[45, 52, 59, 60], [41, 48, 57, 64], [43, 50, 59, 62], [40, 47, 55, 64]], len: 9, dens: 5 },
  koz: { chords: [[45, 52, 57, 60], [43, 50, 55, 62], [41, 48, 57, 60], [40, 52, 55, 59]], len: 8, dens: 4 },
  agir: { chords: [[45, 52, 57, 64], [48, 55, 60, 64], [41, 53, 57, 60], [43, 55, 59, 62]], len: 7, dens: 8 },
  fener: { chords: [[48, 55, 62, 64], [45, 52, 60, 67], [53, 57, 60, 64], [43, 50, 59, 62]], len: 7, dens: 11, wave: 'sine', v: .035 },
  gerilim: { chords: [[38, 44, 45], [37, 43, 50]], len: 4, dens: 1, wave: 'sawtooth', v: .012 },
};
