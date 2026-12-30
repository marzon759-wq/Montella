// Motor: çizim, girdi, kamera, arayüz, ara sahne yönetmeni
import * as THREE from 'three';
import { EffectComposer } from 'three/addons/postprocessing/EffectComposer.js';
import { RenderPass } from 'three/addons/postprocessing/RenderPass.js';
import { UnrealBloomPass } from 'three/addons/postprocessing/UnrealBloomPass.js';
import { OutputPass } from 'three/addons/postprocessing/OutputPass.js';
import { ShaderPass } from 'three/addons/postprocessing/ShaderPass.js';
import { Sound } from './audio.js';
import { Film, Grade } from './film.js';

export const $ = id => document.getElementById(id);
export const V = (x = 0, y = 0, z = 0) => new THREE.Vector3(x, y, z);
export const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
export const lerp = (a, b, t) => a + (b - a) * t;
export const smooth = t => { t = clamp(t); return t * t * (3 - 2 * t); };
export const damp = (a, b, r, dt) => lerp(a, b, 1 - Math.exp(-r * dt));
export const dampAngle = (a, b, r, dt) => a + Math.atan2(Math.sin(b - a), Math.cos(b - a)) * (1 - Math.exp(-r * dt));
// Oyuncunun hedefe yürüyüşü; r içinde durur, yaklaşınca yavaşlar
export const toward = (b, go, r) => { if (!go) return new THREE.Vector3(); const d = go.clone().sub(b.group.position).setY(0), l = d.length(); return l < r ? d.set(0, 0, 0) : d.divideScalar(l).multiplyScalar(clamp((l - r) / 1.2, .25, 1)); };
export const touch = matchMedia('(pointer:coarse)').matches;

export class Engine {
  constructor(canvas) {
    const r = this.renderer = new THREE.WebGLRenderer({ canvas, antialias: false, powerPreference: 'high-performance' });
    r.shadowMap.enabled = true; r.shadowMap.type = THREE.PCFSoftShadowMap;
    r.toneMapping = THREE.ACESFilmicToneMapping; r.toneMappingExposure = 1.1;
    this.camera = new THREE.PerspectiveCamera(55, 1, .1, 2200);
    this.scene = new THREE.Scene();
    this.composer = new EffectComposer(r, new THREE.WebGLRenderTarget(4, 4, { type: THREE.HalfFloatType, samples: touch ? 0 : 4, depthTexture: new THREE.DepthTexture(4, 4, THREE.UnsignedIntType) }));
    this.film = new Film(touch); this.film.cam = this.camera;
    this.rp = new RenderPass(this.scene, this.camera);
    this.bloom = new UnrealBloomPass(new THREE.Vector2(4, 4), .42, .85, .9);
    this.grade = new ShaderPass(Grade);
    [this.rp, this.film, this.bloom, new OutputPass(), this.grade].forEach(p => this.composer.addPass(p));
    this.time = 0; this.scale = touch ? .75 : 1; this.slow = 0; this.good = 0;
    this.audio = new Sound(); this.waits = []; this.level = null; this.paused = false; this.epoch = 0;
    this.fadeTo = 1; this.fadeRate = 1.6; this.key = new THREE.PointLight(0xffffff, 0, 60, 2);
    this.cam = { yaw: 0, pitch: .25, dist: 6, target: V(), lift: 1.5, free: false, shake: 0, min: -.35, max: 1.1, pos: V() };
    this.bindInput(canvas); addEventListener('resize', () => this.resize()); this.resize();
    this.last = performance.now();
    r.setAnimationLoop(() => this.frame());
  }
  resize() {
    const w = innerWidth, h = innerHeight, pr = Math.min(devicePixelRatio, 1.75) * this.scale;
    this.renderer.setPixelRatio(pr); this.renderer.setSize(w, h, false);
    this.composer.setPixelRatio(pr); this.composer.setSize(w, h);
    this.camera.aspect = w / h; this.camera.updateProjectionMatrix();
  }
  setLevel(l) {
    const old = this.level; this.epoch++; this.waits.length = 0; this.level = l; this.scene = l.scene; this.rp.scene = l.scene;
    this.grade.uniforms.cold.value = this.grade.uniforms.wet.value = 0; this.look(l.film); this.key.color.set(l.film?.keyC ?? 0xffe2c4); this.key.intensity = 0; l.scene.add(this.key);
    this.cam.free = false; this.cam.shake = 0; this.camera.clearViewOffset(); this.camera.fov = 55; this.camera.updateProjectionMatrix();
    if (old) old.scene.traverse(o => { o.geometry?.dispose(); [].concat(o.material || []).forEach(m => m.dispose()); });
  }
  // Bölümün renk ve hava ayarı
  look(o = {}) { this.film.o = o; const u = this.grade.uniforms; u.tint.value.set(o.tint ?? 0xffffff); u.shC.value.setRGB(...(o.sh || [.5, .5, .5])); u.hiC.value.setRGB(...(o.hi || [.5, .5, .5])); u.con.value = o.con ?? 1.25; u.sat.value = o.sat ?? 1; this.bloom.strength = o.bloom ?? .42; this.renderer.toneMappingExposure = o.exp ?? 1.1; }
  // Bölüm değişince eski bekleyişler hiç çözülmez; eski hikâye akışı sessizce biter.
  until(f) { return new Promise(res => this.waits.push({ f, res })); }
  wait(s) { let t = 0; return this.until(dt => (t += dt) >= s); }
  fade(to, rate = 1.6) { this.fadeTo = to; this.fadeRate = rate; return this.until(() => Math.abs(this.grade.uniforms.fade.value - to) < .02); }
  // Filmde yalnızca duraklatma var; sürükleme soy ağacında modeli döndürür
  bindInput(c) {
    addEventListener('keydown', e => { if (e.repeat) return; if (e.code === 'Escape' || e.code === 'Space' && !(e.target instanceof HTMLButtonElement)) { e.preventDefault(); this.onPause?.(); } });
    let drag = null; const up = e => { if (drag?.id === e.pointerId) drag = null; };
    c.addEventListener('pointerdown', e => { if (this.cineOn) return; drag = { id: e.pointerId, x: e.clientX, y: e.clientY }; try { c.setPointerCapture(e.pointerId); } catch { } });
    c.addEventListener('pointermove', e => { if (drag?.id !== e.pointerId) return; const k = this.cam; k.yaw -= (e.clientX - drag.x) * .006; k.pitch = clamp(k.pitch + (e.clientY - drag.y) * .006, k.min, k.max); drag.x = e.clientX; drag.y = e.clientY; });
    c.addEventListener('pointerup', up); c.addEventListener('pointercancel', up);
  }
  updateCam(dt) {
    const c = this.cam, cm = this.camera; if (this.cineOn || c.free) return this.shake(dt);
    const cp = Math.cos(c.pitch), h = c.target;
    const p = V(h.x + Math.sin(c.yaw) * cp * c.dist, h.y + c.lift + Math.sin(c.pitch) * c.dist, h.z + Math.cos(c.yaw) * cp * c.dist);
    if (this.level?.ground) p.y = Math.max(p.y, this.level.ground(p.x, p.z) + .5 * (this.level.unit || 1));
    if (c.snap) { c.pos.copy(p); c.snap = false; } else c.pos.lerp(p, 1 - Math.exp(-6 * dt));
    c.look ||= V(); const L = V(h.x, h.y + c.lift, h.z); if (c.look.distanceTo(L) > 8) c.look.copy(L); c.look.lerp(L, 1 - Math.exp(-11 * dt)); cm.position.copy(c.pos); cm.lookAt(c.look); this.hand(.35); this.shake(dt);
  }
  // Omuz kamerası: elin küçük, düzensiz salınımı
  hand(k) { const t = this.time, n = (a, b) => Math.sin(t * a + b) * .5 + Math.sin(t * a * 2.17 + b * 3) * .3 + Math.sin(t * a * 4.3 + b * 7) * .12; this.camera.rotateX(n(.7, 1) * .0052 * k); this.camera.rotateY(n(.6, 4) * .0062 * k); this.camera.rotateZ(n(.43, 9) * .005 * k); }
  shake(dt) { const c = this.cam; if (c.shake > .001) { const s = c.shake, t = this.time * 31; this.camera.position.x += Math.sin(t) * s * .12; this.camera.position.y += Math.sin(t * 1.3 + 2) * s * .12; c.shake *= Math.exp(-2.4 * dt); } }
  frame() {
    const now = performance.now(), raw = (now - this.last) / 1000; this.last = now;
    if (document.hidden) return; this.adapt(raw); this.step(Math.min(raw, .05)); this.render();
  }
  render() { this.film.time = this.time % 1000; this.composer.render(); }
  step(dt) {
    if (this.paused) return;
    this.time += dt;
    const u = this.grade.uniforms; u.t.value = this.time % 100;
    u.cine.value = damp(u.cine.value, this.cineOn ? 1 : 0, 4, dt); this.film.apt = damp(this.film.apt || 0, this.cineOn ? this.apt ?? .9 : .28, 5, dt); if (!this.cineOn) this.film.f = damp(this.film.f, this.cam.free ? this.camera.position.length() : this.cam.dist, 6, dt); const f = u.fade, d = this.fadeTo - f.value; f.value += Math.sign(d) * Math.min(Math.abs(d), dt * this.fadeRate);
    for (let i = 0, w = [...this.waits]; i < w.length; i++) if (w[i].f(dt)) { const j = this.waits.indexOf(w[i]); if (j >= 0) this.waits.splice(j, 1); w[i].res(); }
    this.level?.update(dt, this.time); this.updateCam(dt); this.audio.update(dt);
  }
  // Yavaş cihazda çözünürlüğü kendiliğinden düşürür
  adapt(dt) {
    if (dt > .3) return; if (dt > .03) this.slow += dt; else this.slow = Math.max(0, this.slow - dt * .7);
    if (this.slow > 2.5 && this.scale > .45) { this.scale *= .8; this.slow = 0; this.lite = true; this.resize(); }
    if (this.lite && this.level && !this.level.lited) { this.level.lited = true; this.level.scene.traverse(o => { if (o.userData.shell % 2 === 1 && o.userData.shell > 2) o.visible = false; }); }
  }
  // ---- Çekim listesi {a,b: kamera, la,lb: bakış, rel: nesne ya da nokta, dur, text, on, tick}
  // ya da yüz çekimi {f: canlı, yaw:[..], d:[..], h:[..], aim:[x,y]} — kamera canlının başını izler
  // fade: karartıp açılma süresi, out: sonda kararma süresi, card: sahne başlığı, hold: replik sonraki yazısız çekimlere taşar
  async cine(shots) {
    const c = this.camera, LENS = this.level.lens ?? 1.42; let held = false;
    for (const s of shots) {
      if (s.fade && this.grade.uniforms.fade.value > .03) await this.fade(0, 1.2);
      s.on?.(); if (s.fade) { this.fadeTo = 1; this.fadeRate = 1 / s.fade; } for (const n of shots.slice(shots.indexOf(s) + 1, shots.indexOf(s) + 4)) if (n.text) this.audio.prep(n.text);
      const vo = s.text || !held ? this.ui.say(s.text) : 0; held = s.text ? !!s.hold : held; if (s.card) this.ui.card(...s.card); const F = s.fov || (s.f ? 24 : LENS > 1 ? 38 : 50);
      const dur = Math.max(s.dur, vo && !s.hold ? vo + 1.3 + (s.out || 0) : 0); let t = 0, fc = 0; const p = V(), l = V(), hp = V(), sm = V(), mid = (x, k) => Array.isArray(x) ? lerp(x[0], x[1] ?? x[0], k) : x;
      await this.until(dt => {
        t += dt; const k = smooth(t / dur), kk = clamp(lerp(t / dur, k, .5));
        if (s.f) {
          const b = s.f, g = b.f || b, e = g.b.eyeL && g.b.eyeR ? g.b.eyeL.getWorldPosition(V()).add(g.b.eyeR.getWorldPosition(V())).multiplyScalar(.5) : b.group.getWorldPosition(V()); if (!t || !fc) sm.copy(e); if (b.vel && !b.f) sm.addScaledVector(b.vel, dt); sm.lerp(e, 1 - Math.exp(-5 * dt)); hp.copy(sm);
          const y = (b.head && b.dir.x !== undefined ? Math.atan2(b.dir.x, b.dir.z) : b.group.rotation.y) + mid(s.yaw ?? .5, kk), d = mid(s.d ?? 1.6, kk), h = mid(s.h ?? 0, kk), A = s.aim || [0, 0, 0], right = V(Math.cos(y), 0, -Math.sin(y));
          p.set(hp.x + Math.sin(y) * d, hp.y + h, hp.z + Math.cos(y) * d); l.copy(hp).addScaledVector(right, A[0]).add(V(0, A[1] ?? 0, 0)); if (!s.under && this.level?.ground) p.y = Math.max(p.y, this.level.ground(p.x, p.z) + .15); fc = p.distanceTo(hp) - (s.near || 0);
        } else {
          const o = s.rel ? (s.rel.isObject3D ? s.rel.getWorldPosition(V()) : s.rel) : null; p.fromArray(s.a).lerp(V(...(s.b || s.a)), kk); l.fromArray(s.la).lerp(V(...(s.lb || s.la)), kk); if (!s.fov) p.sub(l).multiplyScalar(LENS).add(l); if (o) { p.add(o); l.add(o); }
          if (this.level?.ground && !s.under) p.y = Math.max(p.y, this.level.ground(p.x, p.z) + .3); fc = s.focus ? mid(s.focus, k) : p.distanceTo(l);
        }
        this.film.f = t < dt * 2 ? fc * (s.rack || 1) : damp(this.film.f, fc, s.rack ? 2 : 7, dt); this.apt = (s.apt ?? (s.f ? 1 : .8)) * (s.f ? 1 : clamp(9 / fc, .06, 1));
        const kl = this.key, kd = s.f ? p.distanceTo(hp) : 0; kl.intensity = damp(kl.intensity, s.f ? (s.key ?? this.level.film?.key ?? 1) * 1.5 * kd * kd : 0, 20, dt); if (s.f) { const sd = (s.keySide || 1) * kd * .75; kl.position.set(p.x + (p.z - hp.z) / kd * sd, hp.y + kd * .55, p.z - (p.x - hp.x) / kd * sd); }
        c.position.copy(p); c.lookAt(l); c.fov = lerp(F, s.fov2 || F * .95, kk); c.updateProjectionMatrix(); this.hand(s.f ? .7 : 1);
        s.tick?.(clamp(t / dur), dt); if (s.out && t > dur - s.out) { this.fadeTo = 0; this.fadeRate = 1.1 / s.out; }
        return t >= dur;
      });
      s.tick?.(1, 0);
    }
    this.key.intensity = 0; this.ui.say();
  }
}

export class UI {
  constructor(G) { this.G = G; G.ui = this; }
  say(text = '') { $('line').textContent = text; $('sub').classList.toggle('show', !!text); return this.G.audio.speak(text); }
  async card(kicker, title) { $('ck').textContent = kicker; $('ct').textContent = title; $('ct').classList.toggle('long', title.length > 9); $('card').classList.add('show'); await this.G.wait(4.8); $('card').classList.remove('show'); }
  clear() { this.say(); $('card').classList.remove('show'); }
}
