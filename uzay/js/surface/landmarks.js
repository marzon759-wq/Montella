import * as THREE from 'three';
import { NOISE, ENV } from '../core/glsl.js';
import { seedOf, clamp } from '../core/util.js';
import { Kit, makeTextures, makeEnvMap, uber } from './landmarks-kit.js';
import { CRAFT } from './landmarks-craft.js';
import { NATURE, hologramGeometry } from './landmarks-nature.js';
import { LANDMARKS } from './landmarks-data.js';

// Taranabilir yer işaretleri: gerçek araçlar ve doğal oluşumlar. Kurulum karartma sırasında karelere yayılır.
export function createLandmarks(ctx, env, body, terrain) {
  const group = new THREE.Group(), defs = LANDMARKS[body.id] || [], u = env.u, pal = body.surface.palette;
  const scannedIds = new Set(ctx.store?.get('scanned', []) || []), tex = makeTextures(ctx.renderer), envRT = makeEnvMap(ctx.renderer, env, body), disposables = [];
  const dust = { color: new THREE.Color(pal[1]).lerp(new THREE.Color(pal[2]), .5).lerp(new THREE.Color(0x6a5a40), body.id === 'earth' ? .9 : 0), k: { moon: .22, mercury: .3, venus: .3, mars: .5, titan: .3, io: .3, earth: .12, trappist1e: .1 }[body.id] ?? .2 };
  { const g = dust.color.r * .3 + dust.color.g * .59 + dust.color.b * .11; if (body.surface.sky === 'thick') dust.color.lerp(new THREE.Color(g, g, g), .3); }
  const cache = {}, mats = (l) => cache[l] ??= uber(env, tex, l, envRT.texture, l === 'rock' ? { color: dust.color, k: Math.min(.8, dust.k * 2) } : dust);
  const gmat = new THREE.MeshStandardMaterial({ map: tex.ground, vertexColors: true, transparent: true, depthWrite: false, roughness: 1, metalness: 0, polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -8 });
  const up = new THREE.Vector3(0, 1, 0), n = new THREE.Vector3(), qa = new THREE.Quaternion(), qb = new THREE.Quaternion();
  const H = (x, z) => { const h = terrain.heightAt(x, z); return Number.isFinite(h) ? h : 0; };

  // --- Yerleştirme: ıslak ya da engebeli yere denk gelirse yakındaki en düz kuru yeri seç ---
  const placed = [];
  function site(def) {
    const a = def.a * Math.PI / 180, X = Math.sin(a) * def.d, Z = -Math.cos(a) * def.d; let best = null, bs = 1e9;
    for (let i = 0; i < 60; i++) {
      const t = i * 2.39996, r = i ? 2.2 * Math.sqrt(i) * (def.d > 80 ? 4 : 1.1) : 0, x = X + Math.cos(t) * r, z = Z + Math.sin(t) * r, h = H(x, z); let wet = false, lo = h, hi = h, vis = 0;
      if (Math.hypot(x, z) < 24 + def.r) continue;
      for (let k = 0; k < 8; k++) { const q = k * Math.PI / 4, px = x + Math.cos(q) * def.r, pz = z + Math.sin(q) * def.r, y = H(px, pz), l = terrain.liquidAt?.(px, pz); if (l != null && y < l + .5) wet = true; lo = Math.min(lo, y); hi = Math.max(hi, y); }
      const lq = terrain.liquidAt?.(x, z); if (wet || (lq != null && h < lq + .5)) continue;
      if (def === defs[0]) { const e = H(0, 0) + 1.7, ty = h + 1.4; for (let k = 1; k < 9; k++) vis = Math.max(vis, H(x * k / 9, z * k / 9) - (e + (ty - e) * k / 9)); } // ilk işaret başlangıçtan görünmeli
      let near = 0; for (const p of placed) { const d = Math.hypot(p.x - x, p.z - z) - p.r - def.r; if (d < 1.5) near += (1.5 - d) * 3; }
      const s = (hi - lo) / def.r * 3 + near + Math.max(0, vis) * 6 + r * (def.d > 80 ? .012 : .035); if (s < bs) { bs = s; best = { x, z, h, r: def.r }; if (s < .25) break; }
    }
    best ??= { x: X, z: Z, h: H(X, Z), r: def.r }; placed.push(best); return best;
  }
  const items = defs.map((def) => { const p = site(def); return { id: def.id, name: def.name, info: def.info, kind: def.kind, position: new THREE.Vector3(p.x, p.h, p.z), radius: def.r + (def.b === 'cave' ? 4 : 2.2), scanned: scannedIds.has(def.id), top: 2, def, node: null, marks: null }; });
  env.clear = placed.map((p) => ({ x: p.x, z: p.z, r: p.r })); // arazi, buralara kaya koymayabilir
  const pub = items.map((it) => ({ id: it.id, name: it.name, info: it.info, kind: it.kind, position: it.position, radius: it.radius, scanned: it.scanned, top: 2 }));

  // --- Kurulum ---
  const vents = []; let holo = null;
  function build(i) {
    const it = items[i], def = it.def, { x: X, z: Z } = it.position, craft = !!CRAFT[def.b], face = Math.atan2(-X, -Z), yaw = face + (def.yaw ?? 0), cy = Math.cos(yaw), sy = Math.sin(yaw);
    // yerel yükseklik ızgarası (arazi işlevini az çağır)
    const E = clamp(def.r * 2.6, 6, 32), M = 20, g = new Float32Array((M + 1) ** 2), wx = (lx, lz) => X + lx * cy + lz * sy, wz = (lx, lz) => Z - lx * sy + lz * cy;
    for (let a = 0; a <= M; a++) for (let b = 0; b <= M; b++) { const lx = (a / M * 2 - 1) * E, lz = (b / M * 2 - 1) * E; g[b * (M + 1) + a] = H(wx(lx, lz), wz(lx, lz)); }
    const gh = (lx, lz) => { const p = clamp((lx / E * .5 + .5) * M, 0, M - .001), q = clamp((lz / E * .5 + .5) * M, 0, M - .001), a = p | 0, b = q | 0, s = p - a, t = q - b, w = M + 1; return (g[b * w + a] * (1 - s) + g[b * w + a + 1] * s) * (1 - t) + (g[(b + 1) * w + a] * (1 - s) + g[(b + 1) * w + a + 1] * s) * t; };
    let y0 = H(X, Z), sx = 0, sz = 0; const f = def.r * .6; if (craft && def.b !== 'messenger') { sx = (gh(f, 0) - gh(-f, 0)) / (2 * f); sz = (gh(0, f) - gh(0, -f)) / (2 * f); y0 = (gh(f, 0) + gh(-f, 0) + gh(0, f) + gh(0, -f)) / 4; }
    const k = new Kit(seedOf(def.id), (lx, lz) => gh(lx, lz) - y0 - sx * lx - sz * lz); (CRAFT[def.b] || NATURE[def.b])(k, def.o || {});
    const node = new THREE.Group(); node.position.set(X, y0, Z); qa.setFromAxisAngle(up, yaw); n.set(-sx, 1, -sz).normalize(); node.quaternion.copy(qa).multiply(qb.setFromUnitVectors(up, n));
    k.build(mats).forEach((m) => { disposables.push(m.geometry); node.add(m); });
    // Zemin izleri araziye giydirilir
    if (k.marks.length) {
      const P = [], U = [], C = [], I = [], N = [], c = new THREE.Color();
      for (const m of k.marks) { const s = clamp(Math.ceil(Math.max(m.w, m.l) / .55), 1, 26), ca = Math.cos(m.yaw), sa = Math.sin(m.yaw), base = P.length / 3; c.set(m.color);
        for (let b = 0; b <= s; b++) for (let a = 0; a <= s; a++) { const px = (a / s - .5) * m.w, pz = (b / s - .5) * m.l, lx = m.x + px * ca + pz * sa, lz = m.z - px * sa + pz * ca; { const gx = wx(lx, lz), gz = wz(lx, lz); P.push(gx - X, H(gx, gz) - y0 + m.lift + .015, gz - Z); } N.push(0, 1, 0); const e = .008; U.push(((m.tile & 1) + e + a / s * (1 - 2 * e)) / 2, 1 - ((m.tile >> 1) + e + b / s * (1 - 2 * e)) / 2); C.push(c.r, c.g, c.b, m.a); }
        for (let b = 0; b < s; b++) for (let a = 0; a < s; a++) { const o = base + b * (s + 1) + a; I.push(o, o + s + 1, o + 1, o + 1, o + s + 1, o + s + 2); } }
      const mg = new THREE.BufferGeometry(); mg.setAttribute('position', new THREE.Float32BufferAttribute(P, 3)); mg.setAttribute('normal', new THREE.Float32BufferAttribute(N, 3)); mg.setAttribute('uv', new THREE.Float32BufferAttribute(U, 2)); mg.setAttribute('color', new THREE.Float32BufferAttribute(C, 4)); mg.setIndex(I); mg.computeBoundingSphere();
      it.marks = new THREE.Mesh(mg, gmat); it.marks.position.set(X, y0, Z); it.marks.renderOrder = 1; it.marks.receiveShadow = true; disposables.push(mg); group.add(it.marks);
    }
    for (const v of k.vents) vents.push({ ...v, wx: wx(v.x, v.z), wy: y0 + v.y, wz: wz(v.x, v.z) });
    if (k.holo) holo = makeHolo(node);
    it.node = node; it.top = pub[i].top = k.top; pub[i].position.y = y0; it.cull = clamp(Math.max(k.top * .8, def.r) * 130, 170, 900); group.add(node); beacons.instanceMatrix.needsUpdate = true; setBeacon(i);
  }
  function makeHolo(node) {
    const k = new Kit(3); hologramGeometry(k); const src = k.L.hard, g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(src.p, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(src.n, 3));
    const m = new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending, uniforms: { uTime: u.uTime },
      vertexShader: 'varying vec3 vN,vV;varying float vY;uniform float uTime;void main(){vec3 p=position;p.x+=step(.985,fract(sin(floor(uTime*9.))*43.7))*.05*sin(p.y*30.);vec4 w=modelMatrix*vec4(p,1.);vY=w.y;vN=normalize(mat3(modelMatrix)*normal);vV=cameraPosition-w.xyz;gl_Position=projectionMatrix*viewMatrix*w;}',
      fragmentShader: 'varying vec3 vN,vV;varying float vY;uniform float uTime;void main(){float f=1.-abs(dot(normalize(vN),normalize(vV)));float s=.62+.38*sin(vY*70.-uTime*3.);float b=smoothstep(.96,1.,sin(vY*1.6-uTime*1.1));vec3 c=mix(vec3(.05,.35,.75),vec3(.5,1.1,1.5),f*f);gl_FragColor=vec4(c*(.09+f*f*1.1+b*.5)*s,1.);}' });
    const o = new THREE.Mesh(g, m); o.position.y = 2.35; o.rotation.set(.35, 0, .12); node.add(o); disposables.push(g, m); return o;
  }

  // --- İşaret ışığı: ince ışık sütunu + küçük parıltı (tek çizim) ---
  const bg = new THREE.InstancedBufferGeometry(), q = [-1, 0, 1, 0, 1, 1, -1, 1]; bg.setAttribute('position', new THREE.Float32BufferAttribute([...Array(8)].flatMap((_, i) => [q[(i % 4) * 2], q[(i % 4) * 2 + 1], i > 3 ? 1 : 0]), 3)); bg.setIndex([0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7]);
  const bmat = new THREE.ShaderMaterial({ transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, uniforms: { uTime: u.uTime, uNight: u.uNight, uFogDensity: u.uFogDensity, uBright: { value: body.surface.sky === 'vacuum' || body.surface.sky === 'thin' ? .32 : .75 } },
    vertexShader: `attribute float aOn;varying vec2 vP;varying float vK,vA;uniform float uTime,uFogDensity;
      void main(){vec3 b=(modelMatrix*instanceMatrix*vec4(0.,0.,0.,1.)).xyz;vec3 to=cameraPosition-b;float d=max(length(to.xz),.01);vec3 r=normalize(vec3(to.z,0.,-to.x)+vec3(1e-5,0.,0.));vP=position.xy;vK=position.z;vec3 w=b;float pulse=.5+.5*sin(uTime*1.1+b.x);
      vA=aOn*smoothstep(5.,22.,d)*(1.-smoothstep(550.,900.,d))*exp(-d*uFogDensity*.7);
      if(position.z<.5){float wd=.16+d*.0022;w+=r*position.x*wd;w.y+=position.y*(9.+d*.075);}
      else{float s=(.12+d*.007)*(.55+.45*pow(pulse,3.));w.y+=.5+d*.006;w+=r*position.x*s;vec3 upv=normalize(cross(normalize(to+vec3(0.,1e-4,0.)),r));w+=upv*(position.y*2.-1.)*s;vA*=.35+.65*pow(pulse,4.);}
      gl_Position=projectionMatrix*viewMatrix*vec4(w,1.);if(aOn<.5)gl_Position=vec4(2.,2.,2.,1.);}`,
    fragmentShader: `varying vec2 vP;varying float vK,vA;uniform float uNight,uBright,uTime;
      void main(){float a;if(vK<.5){float x=1.-abs(vP.x);a=x*x*x*pow(1.-vP.y,1.7)*smoothstep(0.,.03,vP.y)*(.85+.15*sin(vP.y*26.-uTime*.8))*.5;}
      else{vec2 p=vec2(vP.x,vP.y*2.-1.);float r=length(p);a=max(0.,1.-r);a=a*a*a*1.6+max(0.,1.-abs(p.x)*9.)*max(0.,1.-abs(p.y))*.5+max(0.,1.-abs(p.y)*9.)*max(0.,1.-abs(p.x))*.5;a*=1.3;}
      gl_FragColor=vec4(vec3(1.,.86,.64)*a*vA*uBright*mix(1.,.45,uNight),1.);}` });
  const beacons = new THREE.InstancedMesh(bg, bmat, Math.max(1, items.length)); beacons.frustumCulled = false; beacons.renderOrder = 5; const on = new THREE.InstancedBufferAttribute(new Float32Array(Math.max(1, items.length)), 1); bg.setAttribute('aOn', on); group.add(beacons);
  const mt = new THREE.Matrix4();
  function setBeacon(i) { const it = items[i]; mt.makeTranslation(it.position.x, it.position.y + it.top + .25, it.position.z); beacons.setMatrixAt(i, mt); beacons.instanceMatrix.needsUpdate = true; on.setX(i, it.node && !it.scanned ? 1 : 0); on.needsUpdate = true; }

  // --- Baca buharı: tek nokta bulutu ---
  let steam = null;
  function makeSteam() {
    if (!vents.length) return; const per = [26, 48, 80][ctx.quality.detail ?? 1], P = [], S = [], C = [], c = new THREE.Color(); let j = 0;
    for (const v of vents) { c.set(v.color); const m = Math.round(per * v.rate); for (let i = 0; i < m; i++) { P.push(v.wx, v.wy, v.wz); S.push(i / m, (Math.sin(++j * 91.7) * 43758.5) % 1, v.size, v.speed); C.push(c.r, c.g, c.b); } }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(P, 3)); g.setAttribute('aS', new THREE.Float32BufferAttribute(S, 4)); g.setAttribute('color', new THREE.Float32BufferAttribute(C, 3));
    const m = new THREE.ShaderMaterial({ transparent: true, depthWrite: false, vertexColors: true, uniforms: { ...u, uWind: { value: env.wind }, uPx: { value: 400 } },
      vertexShader: `attribute vec4 aS;varying vec3 vC,vW;varying float vA,vR;uniform vec3 uWind;uniform float uPx;${ENV}
        void main(){float life=1.1+1.6*abs(aS.y);float k=fract(aS.x+aS.y*7.3+uTime/(life*3.));float an=aS.y*40.;vec3 p=position;float h=k*(2.2+3.4*abs(aS.y))*aS.w*(.6+aS.z);p.y+=h;float sp=aS.z*(.4+k*2.6);p.xz+=vec2(cos(an),sin(an))*sp*abs(aS.y)+uWind.xz*k*k*.9;
        vW=(modelMatrix*vec4(p,1.)).xyz;vec4 e=viewMatrix*vec4(vW,1.);float d=max(-e.z,.1);vA=smoothstep(0.,.08,k)*pow(1.-k,1.4)*.1*smoothstep(.6,2.5,d)*(1.-smoothstep(260.,340.,d));vR=an;vC=color;gl_PointSize=clamp(aS.z*(1.5+k*6.)*uPx/d,1.,260.);gl_Position=projectionMatrix*e;}`,
      fragmentShader: `varying vec3 vC,vW;varying float vA,vR;${ENV}${NOISE}
        void main(){vec2 q=gl_PointCoord*2.-1.;float r=length(q);float a=smoothstep(1.,.1,r)*(.45+.8*vnoise(q*1.8+vR));if(a*vA<.003)discard;vec3 V=normalize(cameraPosition-vW);float f=pow(max(dot(-V,uSunDir),0.),6.);vec3 col=vC*(uSunColor*(.2+.9*f)+uAmbient*.7+.004);gl_FragColor=vec4(applyFog(col,vW,cameraPosition),a*vA);}` });
    steam = new THREE.Points(g, m); steam.frustumCulled = false; steam.renderOrder = 4; disposables.push(g, m); group.add(steam);
  }

  const off = ctx.bus?.on('scan', (e) => { const id = e?.item?.id; const i = items.findIndex((x) => x.id === id); if (i < 0) return; if (!scannedIds.has(id)) { const all = new Set(ctx.store.get('scanned', []) || []); all.add(id); scannedIds.add(id); ctx.store.set('scanned', [...all]); } items[i].scanned = pub[i].scanned = true; setBeacon(i); });
  let next = 0; const cam = new THREE.Vector3();
  if (items.length) build(next++);
  function finish() { while (next < items.length) build(next++); if (!steam && vents.length) makeSteam(); }
  return {
    group, items: pub, finish,
    update(dt, t, p) {
      if (next < items.length) { build(next++); if (next === items.length) makeSteam(); }
      cam.copy(ctx.camera.position); const night = u.uNight.value;
      for (const l in cache) cache[l].envMapIntensity = 1 - night * .95;
      if (steam) { steam.material.uniforms.uPx.value = ctx.engine ? ctx.engine.size.h * .55 : 400; }
      for (let i = 0; i < items.length; i++) { const it = items[i]; if (pub[i].scanned !== it.scanned) { it.scanned = pub[i].scanned; setBeacon(i); } if (!it.node) continue; const d = cam.distanceTo(it.position), v = d < it.cull; it.node.visible = v; if (it.marks) it.marks.visible = d < 110; const cs = d < 45; if (it.cast !== cs) { it.cast = cs; for (const c of it.node.children) if (c !== holo) c.castShadow = cs; } }
      if (holo) { holo.rotation.y = t * .22; holo.position.y = 2.35 + Math.sin(t * .8) * .06; }
    },
    dispose() { off?.(); disposables.forEach((x) => x.dispose()); Object.values(cache).forEach((m) => m.dispose()); gmat.dispose(); bmat.dispose(); bg.dispose(); beacons.dispose(); tex.dispose(); envRT.dispose(); },
  };
}
