// Ses: müzik geçişleri, konumlu efektler, ortam döngüleri ve (Android'de) Türkçe seslendirme
const base = 'assets/audio/';
const GAIN = { step_gravel: 2.2, step_leaves01: 4, step_leaves02: 6, step_mud02: 6, step_stone01: 1.4, step_wood01: 2, step_wood02: 2.6, heal: 3, levelup: 2, quest: 2, bell: 1.6, choice: 1.5, bones1: 1.4, ui: .5, uiok: .35, potion: .6, hurt1: .8, skel1: 1.3, skel2: 1.3, skel3: 1.3, skel4: 1.3, eff1: .45, eff2: .45, eff3: .45, swing1: .5, swing2: .5, swing3: .55, swing4: .55, dodge: .5, arrow: .5 };
export const SND = 'amb_cave amb_fire amb_wind arrow bell bones1 bones2 bones3 book boom boomfar bossroar breathfire chest choice clash1 clash2 clash3 coin crumble darkcast dodge dragongrowl dragonroar eff1 eff2 eff3 equip feff1 feff2 feff3 flame flame2 flap freeze gate heal heart heavy1 heavy2 heavy3 herodie hit1 hit2 hit3 hit4 hurt1 hurt2 hurt3 levelup magic potion quest riser shield skel1 skel2 skel3 skel4 skeldie1 skeldie2 skelhurt1 skelhurt2 skelhurt3 spin step_gravel step_leaves01 step_leaves02 step_mud02 step_stone01 step_wood01 step_wood02 sting summon swing1 swing2 swing3 swing4 thunder ui uiok ult unsheathe whisper'.split(' ');
export const audio = {
  ctx: null, buf: {}, mus: null, musName: '', vol: { music: .7, sfx: .9, voice: 1 }, amb: null, ear: { x: 0, z: 0, yaw: 0 }, last: {}, duck: 1, voiceOn: true, mute: false,
  init() {
    if (this.ctx) { this.ctx.resume(); return } const X = window.AudioContext || window.webkitAudioContext; if (!X) return;
    const c = this.ctx = new X(); this.master = c.createGain(); const cp = c.createDynamicsCompressor(); cp.threshold.value = -12; cp.ratio.value = 5; cp.attack.value = .004; cp.release.value = .18; this.master.connect(cp).connect(c.destination);
    this.gs = c.createGain(); this.gm = c.createGain(); this.gs.connect(this.master); this.gm.connect(this.master); this.setVol(); if (this.pend) this.music(...this.pend);
  },
  setVol() { if (!this.ctx) return; this.gs.gain.value = this.vol.sfx; this.gm.gain.setTargetAtTime(this.vol.music * .62 * this.duck, this.ctx.currentTime, .35) },
  async load(onp) { // ham veriler önce indirilir, çözme ses bağlamı açılınca yapılır
    this.raw = {}; let n = 0; await Promise.all(SND.map(async s => { try { this.raw[s] = await (await fetch(base + s + '.ogg')).arrayBuffer() } catch (e) { } onp?.(++n / SND.length) }));
  },
  async get(n) { if (this.buf[n]) return this.buf[n]; if (!this.ctx || !this.raw?.[n]) return null; const r = this.raw[n]; this.raw[n] = null; return this.buf[n] = await this.ctx.decodeAudioData(r).catch(() => null) },
  warm() { if (this.ctx) SND.forEach(s => this.get(s)) },
  play(n, o = {}) {
    if (!this.ctx || this.mute) return; if (Array.isArray(n)) n = n[Math.random() * n.length | 0];
    const now = this.ctx.currentTime; if (now - (this.last[n] || 0) < (o.gap ?? .045)) return; this.last[n] = now;
    const b = this.buf[n]; if (!b) { this.get(n); return }
    let g = (GAIN[n] ?? 1) * (o.vol ?? 1), pan = 0;
    if (o.pos) { const dx = o.pos.x - this.ear.x, dz = o.pos.z - this.ear.z, d = Math.hypot(dx, dz); if (d > 34) return; g *= 1 / (1 + Math.max(0, d - 4) * .16); pan = d > .5 ? (dx * Math.cos(this.ear.yaw) - dz * Math.sin(this.ear.yaw)) / d * .6 : 0 }
    const s = this.ctx.createBufferSource(); s.buffer = b; s.playbackRate.value = (o.rate ?? 1) * (1 + (Math.random() - .5) * (o.var ?? .1)); const gn = this.ctx.createGain(); gn.gain.value = g; s.connect(gn);
    if (this.ctx.createStereoPanner && pan) { const p = this.ctx.createStereoPanner(); p.pan.value = pan; gn.connect(p).connect(this.gs) } else gn.connect(this.gs); s.start(); return s;
  },
  v(b, n) { return Array.from({ length: n }, (_, i) => b + (i + 1)) },
  async music(name, fade = 1.6, loop = true) {
    if (!this.ctx) { this.pend = [name, fade, loop]; return } if (this.musName === name) return; this.musName = name; const old = this.mus, t = this.ctx.currentTime;
    if (old) { old.g.gain.cancelScheduledValues(t); old.g.gain.setValueAtTime(old.g.gain.value, t); old.g.gain.linearRampToValueAtTime(0, t + fade); setTimeout(() => { old.el.pause(); URL.revokeObjectURL(old.url) }, fade * 1000 + 100) } this.mus = null; if (!name) return;
    try {
      const url = URL.createObjectURL(await (await fetch(base + 'm_' + name + '.ogg')).blob()); if (this.musName !== name) return URL.revokeObjectURL(url);
      const el = new Audio(url); el.loop = loop; const g = this.ctx.createGain(); g.gain.value = 0; this.ctx.createMediaElementSource(el).connect(g).connect(this.gm); this.mus = { el, g, url }; await el.play(); const q = this.ctx.currentTime; g.gain.setValueAtTime(0, q); g.gain.linearRampToValueAtTime(1, q + Math.max(.05, fade * .7));
    } catch (e) { }
  },
  async ambience(n, vol = .5) { if (this.ambN === n) return; this.ambN = n; if (this.amb) { const a = this.amb; a.g.gain.setTargetAtTime(0, this.ctx.currentTime, .5); setTimeout(() => a.s.stop(), 2500); this.amb = null } if (!n || !this.ctx) { this.ambN = this.ctx ? n : null; return } const b = await this.get(n); if (!b || this.ambN !== n) return; const s = this.ctx.createBufferSource(); s.buffer = b; s.loop = true; const g = this.ctx.createGain(); g.gain.value = 0; g.gain.setTargetAtTime(vol, this.ctx.currentTime, 1); s.connect(g).connect(this.gs); s.start(); this.amb = { s, g } },
  ttsBusy: false,
  speak(text, v = {}) {
    if (!this.voiceOn || !window.Droid?.speak) return false;
    const t = text.replace(/[*_"“”]/g, '').replace(/—/g, ', '); if (!/[a-zçğıöşü]/i.test(t)) return false;
    this.ttsBusy = !!window.Droid.speak(t, v.pitch ?? 1, v.rate ?? 1, this.vol.voice); if (this.ttsBusy) { this.duck = .45; this.setVol() } return this.ttsBusy;
  },
  hush() { if (window.Droid?.hush) window.Droid.hush(); this.ttsBusy = false; if (this.duck !== 1) { this.duck = 1; this.setVol() } },
  suspend() { this.ctx?.suspend(); this.mus?.el.pause(); this.hush() }, resume() { this.ctx?.resume(); this.mus?.el.play().catch(() => { }) }
};
window.__ttsDone = () => { audio.ttsBusy = false; audio.duck = 1; audio.setVol() };
