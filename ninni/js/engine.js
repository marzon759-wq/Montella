// Motor: çizim, girdi, kamera, arayüz, ara sahne yönetmeni
import * as THREE from 'three';
import { EffectComposer } from 'three/addons/postprocessing/EffectComposer.js';
import { RenderPass } from 'three/addons/postprocessing/RenderPass.js';
import { UnrealBloomPass } from 'three/addons/postprocessing/UnrealBloomPass.js';
import { OutputPass } from 'three/addons/postprocessing/OutputPass.js';
import { ShaderPass } from 'three/addons/postprocessing/ShaderPass.js';
import { Sound } from './audio.js';

export const $ = id => document.getElementById(id);
export const V = (x = 0, y = 0, z = 0) => new THREE.Vector3(x, y, z);
export const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
export const lerp = (a, b, t) => a + (b - a) * t;
export const smooth = t => { t = clamp(t); return t * t * (3 - 2 * t); };
export const damp = (a, b, r, dt) => lerp(a, b, 1 - Math.exp(-r * dt));
export const dampAngle = (a, b, r, dt) => a + Math.atan2(Math.sin(b - a), Math.cos(b - a)) * (1 - Math.exp(-r * dt));
export const touch = matchMedia('(pointer:coarse)').matches;

const Grade = {
  uniforms: { tDiffuse: { value: null }, t: { value: 0 }, tint: { value: new THREE.Color(1, 1, 1) }, cold: { value: 0 }, fade: { value: 1 }, wet: { value: 0 } },
  vertexShader: 'varying vec2 v;void main(){v=uv;gl_Position=vec4(position.xy,0.,1.);}',
  fragmentShader: `varying vec2 v;uniform sampler2D tDiffuse;uniform float t,cold,fade,wet;uniform vec3 tint;
  float h(vec2 p){return fract(sin(dot(p,vec2(12.98,78.23)))*43758.5);}
  void main(){vec2 c=v-.5;float r=dot(c,c);vec2 u=v+wet*.006*vec2(sin(v.y*30.+t*3.),cos(v.x*26.+t*2.));
  vec2 ab=c*r*.012;vec3 k=vec3(texture2D(tDiffuse,u+ab).r,texture2D(tDiffuse,u).g,texture2D(tDiffuse,u-ab).b);
  k*=tint;k*=1.-r*1.05;
  float fr=smoothstep(.16,.5,r+.05*sin(atan(c.y,c.x)*17.)*r)*cold;k=mix(k,vec3(.62,.78,.95)*.55,fr*.75);
  k=mix(k,k*vec3(.45,.75,.8),wet);
  k+=(h(v*913.+fract(t))-.5)*.028;gl_FragColor=vec4(k*fade,1.);}` };

export class Engine {
  constructor(canvas) {
    const r = this.renderer = new THREE.WebGLRenderer({ canvas, antialias: false, powerPreference: 'high-performance' });
    r.shadowMap.enabled = true; r.shadowMap.type = THREE.PCFSoftShadowMap;
    r.toneMapping = THREE.ACESFilmicToneMapping; r.toneMappingExposure = 1.1;
    this.camera = new THREE.PerspectiveCamera(55, 1, .1, 2200);
    this.scene = new THREE.Scene();
    this.composer = new EffectComposer(r, new THREE.WebGLRenderTarget(4, 4, { type: THREE.HalfFloatType, samples: touch ? 0 : 4 }));
    this.rp = new RenderPass(this.scene, this.camera);
    this.bloom = new UnrealBloomPass(new THREE.Vector2(4, 4), .5, .7, .82);
    this.grade = new ShaderPass(Grade);
    [this.rp, this.bloom, new OutputPass(), this.grade].forEach(p => this.composer.addPass(p));
    this.time = 0; this.scale = touch ? .75 : 1; this.slow = 0; this.good = 0;
    this.audio = new Sound(); this.waits = []; this.level = null; this.paused = false; this.epoch = 0;
    this.fadeTo = 1; this.fadeRate = 1.6;
    this.cam = { yaw: 0, pitch: .25, dist: 6, target: V(), lift: 1.5, free: false, shake: 0, min: -.35, max: 1.1, pos: V() };
    this.input = { x: 0, y: 0, up: 0, act: false, power: false, hit: {}, keys: new Set() };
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
    this.grade.uniforms.cold.value = this.grade.uniforms.wet.value = 0; this.grade.uniforms.tint.value.set(1, 1, 1);
    this.cam.free = false; this.cam.shake = 0; this.camera.clearViewOffset(); this.camera.fov = 55; this.camera.updateProjectionMatrix();
    if (old) old.scene.traverse(o => { o.geometry?.dispose(); [].concat(o.material || []).forEach(m => m.dispose()); });
  }
  // Bölüm değişince eski bekleyişler hiç çözülmez; eski hikâye akışı sessizce biter.
  until(f) { return new Promise(res => this.waits.push({ f, res })); }
  wait(s) { let t = 0; return this.until(dt => (t += dt) >= s); }
  fade(to, rate = 1.6) { this.fadeTo = to; this.fadeRate = rate; return this.until(() => Math.abs(this.grade.uniforms.fade.value - to) < .02); }
  bindInput(c) {
    const I = this.input, K = I.keys;
    const map = { KeyE: 'act', Enter: 'act', KeyF: 'power', Space: 'jump', Digit1: 'n0', Digit2: 'n1', Digit3: 'n2', Digit4: 'n3' };
    addEventListener('keydown', e => {
      if (['Space', 'ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight'].includes(e.code) && !(e.target instanceof HTMLButtonElement)) e.preventDefault();
      if (e.repeat) return; K.add(e.code); if (map[e.code]) I.hit[map[e.code]] = true; if (e.code === 'Escape') this.onEscape?.();
    });
    addEventListener('keyup', e => K.delete(e.code)); addEventListener('blur', () => K.clear());
    const look = (dx, dy, s) => { if (this.cineOn) return; this.cam.yaw -= dx * s; this.cam.pitch = clamp(this.cam.pitch + dy * s, this.cam.min, this.cam.max); };
    let drag = null, stick = null;
    c.addEventListener('pointerdown', e => {
      I.hit.tap = true;
      if (this.cineOn) return;
      if (e.pointerType === 'touch' && e.clientX < innerWidth * .45 && !stick) { stick = { id: e.pointerId, x: e.clientX, y: e.clientY }; $('stick').style.cssText = `display:block;left:${e.clientX}px;top:${e.clientY}px`; }
      else { drag = { id: e.pointerId, x: e.clientX, y: e.clientY }; if (e.pointerType === 'mouse') try { c.requestPointerLock()?.catch?.(() => {}); } catch { } }
      try { c.setPointerCapture(e.pointerId); } catch { }
    });
    c.addEventListener('pointermove', e => {
      if (document.pointerLockElement === c) return look(e.movementX, e.movementY, .0024);
      if (stick?.id === e.pointerId) {
        let x = (e.clientX - stick.x) / 55, y = (e.clientY - stick.y) / 55; const l = Math.hypot(x, y); if (l > 1) { x /= l; y /= l; }
        I.sx = x; I.sy = -y; $('knob').style.transform = `translate(${x * 40}px,${y * 40}px)`;
      } else if (drag?.id === e.pointerId) { look(e.clientX - drag.x, e.clientY - drag.y, .006); drag.x = e.clientX; drag.y = e.clientY; }
    });
    const up = e => { if (stick?.id === e.pointerId) { stick = null; I.sx = I.sy = 0; $('stick').style.display = 'none'; $('knob').style.transform = ''; } if (drag?.id === e.pointerId) drag = null; };
    c.addEventListener('pointerup', up); c.addEventListener('pointercancel', up);
    document.querySelectorAll('[data-k]').forEach(b => {
      const k = b.dataset.k;
      b.addEventListener('pointerdown', e => { e.preventDefault(); K.add(k); if (map[k]) I.hit[map[k]] = true; b.classList.add('on'); });
      for (const ev of ['pointerup', 'pointerleave', 'pointercancel']) b.addEventListener(ev, () => { K.delete(k); b.classList.remove('on'); });
    });
  }
  readInput() {
    const I = this.input, k = c => I.keys.has(c) ? 1 : 0;
    let x = k('KeyD') + k('ArrowRight') - k('KeyA') - k('ArrowLeft') + (I.sx || 0), y = k('KeyW') + k('ArrowUp') - k('KeyS') - k('ArrowDown') + (I.sy || 0);
    const l = Math.hypot(x, y); if (l > 1) { x /= l; y /= l; }
    I.x = x; I.y = y; I.up = k('Space') - k('ShiftLeft') - k('KeyC'); I.act = !!(k('KeyE') || k('Enter')); I.power = !!k('KeyF'); I.run = !!k('ShiftLeft');
  }
  // Kameraya göre yürüme yönü
  moveDir(out = V()) { const { x, y } = this.input, a = this.cam.yaw; return out.set(-Math.sin(a) * y + Math.cos(a) * x, 0, -Math.cos(a) * y - Math.sin(a) * x); }
  updateCam(dt) {
    const c = this.cam, cm = this.camera; if (this.cineOn || c.free) return this.shake(dt);
    const cp = Math.cos(c.pitch), h = c.target;
    const p = V(h.x + Math.sin(c.yaw) * cp * c.dist, h.y + c.lift + Math.sin(c.pitch) * c.dist, h.z + Math.cos(c.yaw) * cp * c.dist);
    if (this.level?.ground) p.y = Math.max(p.y, this.level.ground(p.x, p.z) + .5 * (this.level.unit || 1));
    if (c.snap) { c.pos.copy(p); c.snap = false; } else c.pos.lerp(p, 1 - Math.exp(-9 * dt));
    cm.position.copy(c.pos); cm.lookAt(h.x, h.y + c.lift, h.z); this.shake(dt);
  }
  shake(dt) { const c = this.cam; if (c.shake > .001) { const s = c.shake, t = this.time * 31; this.camera.position.x += Math.sin(t) * s * .12; this.camera.position.y += Math.sin(t * 1.3 + 2) * s * .12; c.shake *= Math.exp(-2.4 * dt); } }
  frame() {
    const now = performance.now(), raw = (now - this.last) / 1000; this.last = now;
    if (document.hidden) return; this.adapt(raw); this.step(Math.min(raw, .05)); this.render();
  }
  render() { this.composer.render(); }
  step(dt) {
    if (this.paused) { this.input.hit = {}; return; }
    this.time += dt; this.readInput();
    const u = this.grade.uniforms; u.t.value = this.time % 100;
    const f = u.fade, d = this.fadeTo - f.value; f.value += Math.sign(d) * Math.min(Math.abs(d), dt * this.fadeRate);
    for (let i = 0, w = [...this.waits]; i < w.length; i++) if (w[i].f(dt)) { const j = this.waits.indexOf(w[i]); if (j >= 0) this.waits.splice(j, 1); w[i].res(); }
    this.level?.update(dt, this.time); this.updateCam(dt); this.audio.update(dt); this.input.hit = {};
  }
  // Yavaş cihazda çözünürlüğü kendiliğinden düşürür
  adapt(dt) {
    if (dt > .3) return; if (dt > .03) this.slow += dt; else this.slow = Math.max(0, this.slow - dt * .7);
    if (this.slow > 2.5 && this.scale > .45) { this.scale *= .8; this.slow = 0; if (this.scale < .6) this.renderer.shadowMap.autoUpdate = true; this.resize(); }
  }
  // ---- Ara sahne: her çekim {a,b: kamera, la,lb: bakış, rel: nesne, dur, who, text, on, tick}
  async cine(shots) {
    this.cineOn = true; document.exitPointerLock?.(); document.body.classList.add('cine'); this.ui.prompt(''); let skip = false;
    $('skip').onclick = () => { skip = true; }; const c = this.camera, fov0 = c.fov;
    for (const s of shots) {
      if (skip && !s.must) continue; s.on?.(); this.ui.say(s.who, s.text);
      const dur = s.dur || Math.max(3.2, 1.6 + (s.text || '').length * .062); let t = 0; const p = V(), l = V();
      await this.until(dt => {
        t += dt; const k = smooth(t / dur), kk = lerp(t / dur, k, .6), o = s.rel ? (s.rel.isObject3D ? s.rel.getWorldPosition(V()) : s.rel) : null;
        p.fromArray(s.a).lerp(V(...(s.b || s.a)), clamp(kk)); l.fromArray(s.la).lerp(V(...(s.lb || s.la)), clamp(kk)); if (o) { p.add(o); l.add(o); }
        if (this.level?.ground && !s.under) p.y = Math.max(p.y, this.level.ground(p.x, p.z) + .3);
        c.position.copy(p); c.lookAt(l); if (s.fov) { c.fov = lerp(s.fov, s.fov2 || s.fov, clamp(kk)); c.updateProjectionMatrix(); }
        s.tick?.(clamp(t / dur), dt); const h = this.input.hit;
        return t >= dur || skip || (t > .5 && !s.must && (h.jump || h.act || h.tap));
      });
      s.tick?.(1, 0);
    }
    this.ui.say(); c.fov = fov0; c.updateProjectionMatrix(); this.cam.snap = true; this.cineOn = false; document.body.classList.remove('cine');
  }
}

export class UI {
  constructor(G) { this.G = G; G.ui = this; this.pt = null; }
  say(who = '', text = '') { $('who').textContent = who || ''; $('line').textContent = text || ''; $('sub').classList.toggle('show', !!text); }
  async tell(who, text, d) { this.say(who, text); const my = this.sayId = (this.sayId || 0) + 1; await this.G.wait(d || Math.max(2.6, 1.4 + text.length * .058)); if (my === this.sayId) this.say(); }
  goal(t = '', n = '') { $('goal').textContent = t; $('count').textContent = n; $('goalbox').classList.toggle('show', !!t); }
  prompt(t) { if (t === this.pt) return; this.pt = t; if (touch && t) t = t.replace(/^[EF] — /, ''); $('prompt').textContent = t || ''; $('prompt').classList.toggle('show', !!t); }
  meter(name, v) { const m = $('meter'); if (name == null) return m.classList.remove('show'); m.classList.add('show'); $('mname').textContent = name; $('mfill').style.transform = `scaleX(${clamp(v)})`; m.classList.toggle('low', v < .28); }
  hold(v) { $('ring').style.opacity = v > 0 ? 1 : 0; $('ring').style.setProperty('--p', v * 360 + 'deg'); }
  controls(html, btns = {}) {
    if (touch) html = html.replace('<b>WASD</b>', '<b>Sol parmak</b>').replace('<b>Fare</b>', '<b>sağ parmak</b>').replace('<b>1-4</b>', 'renkli düğmeler:').replace(/<b>(E|F|C|Boşluk)<\/b>/g, (m, k) => `<b>${btns[{ E: 'KeyE', F: 'KeyF', C: 'KeyC', Boşluk: 'Space' }[k]] || k}</b>`);
    $('help').innerHTML = html; clearTimeout(this.ht); clearTimeout(this.hs); this.hs = setTimeout(() => $('help').classList.add('show'), $('card').classList.contains('show') ? 5200 : 0); this.ht = setTimeout(() => $('help').classList.remove('show'), 19000);
    document.querySelectorAll('#pad [data-k]').forEach(b => { const t = btns[b.dataset.k]; b.hidden = !t; if (t) b.textContent = t; });
  }
  async card(kicker, title, sub) { $('ck').textContent = kicker; $('ct').textContent = title; $('cs').textContent = sub; $('card').classList.add('show'); await this.G.wait(4.6); $('card').classList.remove('show'); await this.G.wait(1); }
  choose(opts) {
    document.exitPointerLock?.();
    return new Promise(res => { $('choice').replaceChildren(...opts.map(([t, d], i) => { const b = document.createElement('button'), s = document.createElement('small'); b.textContent = t; s.textContent = d; b.append(s); b.onclick = () => { $('choice').classList.remove('show'); res(i); }; return b; })); $('choice').classList.add('show'); });
  }
  clear() { clearTimeout(this.hs); this.say(); this.goal(); this.prompt(''); this.meter(null); this.hold(0); $('help').classList.remove('show'); $('card').classList.remove('show'); $('choice').classList.remove('show'); $('notes').classList.remove('show'); document.body.classList.remove('cine', 'dizi'); $('keys').classList.remove('show'); this.G.cineOn = false; }
}
