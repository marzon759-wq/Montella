// Ses: kayıtlı müzik, replikler ve efektler; ninni korosu ile ortam sesleri burada üretilir
const hz = m => 440 * 2 ** ((m - 69) / 12);
// Özgün ninni: üç parça, her tür birini taşır
export const LULL = { agir: [57, 64, 62, 60], koz: [64, 67, 69, 64], fener: [72, 71, 67, 69] };
const url = f => new URL('../assets/' + f, import.meta.url).href, key = t => { let h = 5381; for (let i = 0; i < t.length; i++) h = (Math.imul(h, 33) ^ t.charCodeAt(i)) >>> 0; return h.toString(16); };
let DUR = {}; fetch(url('ses/liste.json')).then(r => r.json()).then(j => { DUR = j; }).catch(() => { });
export class Sound {
  constructor() { this.vol = .8; this.next = 0; this.mood = null; this.buf = {}; this.amp = 0; this.duck = 1; this.singT = 0; }
  start() {
    if (this.c) return this.c.resume(); const c = this.c = new (window.AudioContext || window.webkitAudioContext)();
    this.out = c.createGain(); this.out.gain.value = this.vol; const comp = c.createDynamicsCompressor(); this.out.connect(comp).connect(c.destination);
    const n = c.sampleRate * 4, b = c.createBuffer(2, n, c.sampleRate); for (let ch = 0; ch < 2; ch++) { const d = b.getChannelData(ch); for (let i = 0; i < n; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / n) ** 3; }
    this.rev = c.createConvolver(); this.rev.buffer = b; const rg = c.createGain(); rg.gain.value = .55; this.rev.connect(rg).connect(this.out);
    this.noiseBuf = c.createBuffer(1, c.sampleRate * 3, c.sampleRate); const d = this.noiseBuf.getChannelData(0); let l = 0; for (let i = 0; i < d.length; i++) { const w = Math.random() * 2 - 1; l = (l + .04 * w) / 1.04; d[i] = w * .35 + l * 4; }
    this.wind = this.loop(500, .7); this.wind2 = this.loop(1700, 4); this.low = this.loop(90, 1); this.setBed(0, 0, 0);
    this.mus = c.createGain(); this.mus.gain.value = .5; this.mus.connect(this.out); this.vox = c.createGain(); this.vox.gain.value = 1.15; this.vox.connect(this.out); const vr = c.createGain(); vr.gain.value = .16; this.vox.connect(vr).connect(this.rev); this.an = c.createAnalyser(); this.an.fftSize = 512; this.ad = new Float32Array(512); this.vox.connect(this.an);
    this.storm = c.createGain(); this.storm.gain.value = 0; this.storm.connect(this.out); this.get('efekt/firtina.mp3').then(b => { const s = c.createBufferSource(); s.buffer = b; s.loop = true; s.loopStart = .1; s.loopEnd = b.duration - .1; s.connect(this.storm); s.start(); }).catch(() => { }); for (const f of ['adim.wav', 'kukre.mp3', 'hirla.mp3']) this.get('efekt/' + f).catch(() => { }); if (this.mood) this.playTrack(this.mood.track);
  }
  get(f) { return this.buf[f] ||= fetch(url(f)).then(r => { if (!r.ok) throw new Error(f); return r.arrayBuffer(); }).then(b => this.c.decodeAudioData(b)).then(b => (this.buf[f].b = b)); }
  // Müzik: bölümler arasında çapraz geçiş
  async playTrack(n) { if (!this.c || !n || this.trk === n) return; this.trk = n; const old = this.cur, c = this.c; old?.g.gain.setTargetAtTime(0, c.currentTime, 1.4); if (old) setTimeout(() => { try { old.s.stop(); } catch { } }, 7000); this.cur = null; try { const b = await this.get('muzik/' + n + '.mp3'); if (this.trk !== n) return; for (const k in this.buf) if (k.startsWith('muzik/') && k !== 'muzik/' + n + '.mp3') delete this.buf[k]; const s = c.createBufferSource(), g = c.createGain(); s.buffer = b; s.loop = true; g.gain.value = 0; g.gain.setTargetAtTime(1, c.currentTime, 1.6); s.connect(g).connect(this.mus); s.start(); this.cur = { s, g }; } catch { this.trk = null; } }
  // Replik çalar, süresini döndürür; ses dosyası yoksa 0
  prep(text) { const k = key(text); if (DUR[k] && this.c) this.get('ses/' + k + '.mp3').catch(() => { }); }
  hush(on) { this.c?.[on ? 'suspend' : 'resume'](); }
  speak(text) { try { this.vs?.stop(); } catch { } this.vs = null; const id = this.vid = (this.vid || 0) + 1; if (!text) return 0; const k = key(text), d = DUR[k]; if (!d || !this.c) return 0; const f = 'ses/' + k + '.mp3'; this.get(f).then(b => { delete this.buf[f]; if (id !== this.vid) return; const s = this.vs = this.c.createBufferSource(); s.buffer = b; s.connect(this.vox); s.start(this.c.currentTime + .12); s.onended = () => { if (this.vs === s) this.vs = null; }; }).catch(() => { }); return d; }
  sample(f, off, len, v, rate = 1, wet = .3) { const b = this.buf['efekt/' + f]?.b; if (!b) return false; const c = this.c, s = c.createBufferSource(), g = c.createGain(), w = c.createGain(); s.buffer = b; s.playbackRate.value = rate; g.gain.value = v; w.gain.value = wet; s.connect(g).connect(this.out); g.connect(w).connect(this.rev); s.start(0, off, len); return true; }
  setVol(v) { this.vol = v; if (this.out) this.out.gain.setTargetAtTime(v, this.c.currentTime, .1); }
  loop(f, q) { const c = this.c, s = c.createBufferSource(), fl = c.createBiquadFilter(), g = c.createGain(); s.buffer = this.noiseBuf; s.loop = true; fl.type = 'bandpass'; fl.frequency.value = f; fl.Q.value = q; g.gain.value = 0; s.connect(fl).connect(g).connect(this.out); s.start(0, Math.random() * 2); return { fl, g }; }
  setBed(w, w2, low) { this.bed = [w, w2, low]; }
  setMood(m) { this.mood = m; this.next = 0; this.playTrack(m?.track); }
  env(g, t, a, peak, d) { g.gain.setValueAtTime(0.0001, t); g.gain.linearRampToValueAtTime(peak, t + a); g.gain.exponentialRampToValueAtTime(.0001, t + a + d); }
  osc(type, f, t, a, peak, d, wet = .6, detune = 0) { const c = this.c; if (!c) return; const o = c.createOscillator(), g = c.createGain(); o.type = type; o.frequency.value = f; o.detune.value = detune; this.env(g, t, a, peak, d); o.connect(g); g.connect(this.out); if (wet) { const w = c.createGain(); w.gain.value = wet; g.connect(w).connect(this.rev); } o.start(t); o.stop(t + a + d + .1); return o; }
  pluck(m, v = .16, dt = 0) { if (!this.c) return; const t = this.c.currentTime + dt, f = hz(m); this.osc('sine', f, t, .005, v, 1.8); this.osc('sine', f * 2.01, t, .004, v * .35, .9); this.osc('triangle', f * 3.98, t, .003, v * .1, .35); }
  // İnsan sesini andıran formantlı mırıltı
  voice(m, dur = 1.2, v = .12, dt = 0, vowel = 'u', n = 3) {
    if (!this.c) return; const c = this.c, t = c.currentTime + dt, F = { u: [330, 800, 2300], a: [720, 1180, 2600], o: [450, 850, 2500] }[vowel], mix = c.createGain();
    this.env(mix, t, Math.min(.25, dur * .3), v, dur); for (let i = 0; i < n; i++) { const o = c.createOscillator(), lf = c.createOscillator(), lg = c.createGain(); o.type = 'sawtooth'; o.frequency.setValueAtTime(hz(m) * .985, t); o.frequency.linearRampToValueAtTime(hz(m), t + .14); o.detune.value = (i - (n - 1) / 2) * 11; lf.frequency.value = 4.6 + i * .5; lg.gain.value = hz(m) * .007; lf.connect(lg).connect(o.frequency); for (const [j, ff] of F.entries()) { const b = c.createBiquadFilter(), g = c.createGain(); b.type = 'bandpass'; b.frequency.value = ff; b.Q.value = 7; g.gain.value = [1, .45, .12][j] * 1.6 / n; o.connect(b).connect(g).connect(mix); } o.start(t); lf.start(t); o.stop(t + dur + .6); lf.stop(t + dur + .6); }
    mix.connect(this.out); mix.connect(this.rev);
  }
  sing(notes, o = {}) { this.singT = Math.max(this.singT, notes.length * (o.step || .85) + 1.5); const { step = .85, v = .13, oct = 0, vowel = 'u', n = 3 } = o; notes.forEach((m, i) => { this.voice(m + oct, step * (i === notes.length - 1 ? 2.2 : 1.15), v, i * step, vowel, n); this.pluck(m + 12 + oct, v * .4, i * step); }); }
  full(o) { this.sing([...LULL.agir, ...LULL.koz, ...LULL.fener], o); }
  burst(f, q, peak, d, a = .005, type = 'bandpass', f2 = f) { const c = this.c; if (!c) return; const t = c.currentTime, s = c.createBufferSource(), b = c.createBiquadFilter(), g = c.createGain(); s.buffer = this.noiseBuf; s.loop = true; b.type = type; b.frequency.setValueAtTime(f, t); b.frequency.exponentialRampToValueAtTime(f2, t + a + d); b.Q.value = q; this.env(g, t, a, peak, d); s.connect(b).connect(g); g.connect(this.out); g.connect(this.rev); s.start(t, Math.random() * 2); s.stop(t + a + d + .1); }
  step(kind, v = 1) { if (!this.c) return; const t = this.c.currentTime; if (kind === 'snow') { if (this.sample('adim.wav', (Math.random() * 8 | 0) * .45, .44, .75 * v, .82 + Math.random() * .25, .08)) return this.osc('sine', 75, t, .005, .1 * v, .12, 0); this.burst(1900 + Math.random() * 700, 1.2, .16 * v, .13); this.burst(300, 1, .13 * v, .09); } else if (kind === 'huge') { const o = this.osc('sine', 62, t, .01, .5 * v, .7, .8); o?.frequency.exponentialRampToValueAtTime(26, t + .6); this.burst(240, .7, .3 * v, .5); } else { this.osc('triangle', 210, t, .003, .06 * v, .12); this.burst(1200, 3, .05 * v, .06); } }
  heart(v = .3) { if (!this.c) return; const t = this.c.currentTime; for (const [d, k] of [[0, 1], [.2, .7]]) this.osc('sine', 52, t + d, .01, v * k, .17, .1); }
  ignite() { this.burst(300, .6, .5, 1.6, .25, 'lowpass', 1800); [57, 64, 69].forEach((m, i) => this.voice(m, 2.4, .07, i * .12, 'a')); }
  roar(v = 1, base = 58) { if (!this.c) return; const big = base < 60; this.sample('kukre.mp3', [0, 1.86, 3.6, 5.35, 7.07][Math.random() * 5 | 0], 1.6, v * (big ? 1 : .55), big ? .42 : .8, 1.1); const t = this.c.currentTime; for (const d of [0, 14, -19]) { const o = this.osc('sawtooth', base, t, .35, .11 * v, 2.2, 1, d); o?.frequency.setValueAtTime(base * 1.5, t); o?.frequency.exponentialRampToValueAtTime(base * .7, t + 2.4); } this.burst(420, 2, .35 * v, 1.9, .3, 'bandpass', 150); }
  ice(v = 1) { for (let i = 0; i < 5; i++) this.pluck(92 + Math.random() * 14, .035 * v, i * .06 * Math.random() * 3); this.burst(5200, 6, .1 * v, .4); }
  bad() { if (!this.c) return; const t = this.c.currentTime; for (const m of [45, 46, 51]) this.osc('sawtooth', hz(m), t, .05, .05, 1.2); }
  thunder(v = 1) { this.burst(1300, .5, .5 * v, 2.6, .01, 'lowpass', 60); }
  update(dt) {
    if (!this.c || !this.bed) return; const t = this.c.currentTime, k = performance.now() / 1000, gust = .6 + .4 * Math.sin(k * .37) * Math.sin(k * .23 + 1);
    [this.wind, this.wind2, this.low].forEach((l, i) => l.g.gain.setTargetAtTime(this.bed[i] * (i < 2 ? gust : 1), t, .4)); this.wind.fl.frequency.setTargetAtTime(350 + 420 * gust, t, .5);
    this.storm.gain.setTargetAtTime(this.bed[0] * (.5 + .5 * gust) * .8, t, .5); this.singT = Math.max(0, this.singT - dt);
    if (this.vs) { this.an.getFloatTimeDomainData(this.ad); let s = 0; for (const x of this.ad) s += x * x; this.amp += (Math.min(1, Math.sqrt(s / 512) * 7) - this.amp) * .5; } else this.amp *= .7;
    this.mus.gain.setTargetAtTime((this.mood?.vol ?? .5) * (this.singT > 0 ? .28 : 1) * (this.vs ? .5 : 1), t, .35);
    if (!this.mood || t < this.next || this.cur) return; const M = this.mood, ch = M.chords[this.ci = ((this.ci ?? -1) + 1) % M.chords.length]; this.next = t + M.len;
    for (const m of ch) for (const d of [-6, 6]) this.osc(M.wave || 'triangle', hz(m), t, M.len * .4, M.v || .022, M.len * .9, .9, d);
    this.osc('sine', hz(ch[0] - 12), t, 2, .07, M.len, .2);
    for (let i = 0; i < M.dens; i++) if (Math.random() < .55) this.pluck(ch[Math.random() * ch.length | 0] + 12 * (1 + (Math.random() * 2 | 0)), .035, Math.random() * M.len);
  }
}
export const MOODS = {
  son: { track: 'son', chords: [[45, 52, 57, 60], [41, 48, 57, 60]], len: 8, dens: 3 },
  uzay: { track: 'uzay', chords: [[45, 52, 59, 60], [41, 48, 57, 64], [43, 50, 59, 62], [40, 47, 55, 64]], len: 9, dens: 5 },
  koz: { track: 'koz', chords: [[45, 52, 57, 60], [43, 50, 55, 62], [41, 48, 57, 60], [40, 52, 55, 59]], len: 8, dens: 4 },
  agir: { track: 'agir', chords: [[45, 52, 57, 64], [48, 55, 60, 64], [41, 53, 57, 60], [43, 55, 59, 62]], len: 7, dens: 8 },
  fener: { track: 'fener', chords: [[48, 55, 62, 64], [45, 52, 60, 67], [53, 57, 60, 64], [43, 50, 59, 62]], len: 7, dens: 11, wave: 'sine', v: .035 },
  gerilim: { track: 'gerilim', chords: [[38, 44, 45], [37, 43, 50]], len: 4, dens: 1, wave: 'sawtooth', v: .012 },
};
