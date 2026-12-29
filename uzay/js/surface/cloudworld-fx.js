import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { rng } from '../core/util.js';
// Bulut/yıldız dünyalarının ortak efektleri: dallanan şimşek, hız çizgileri, elmas/cam/dolu taneleri, kutup ışığı, tarama işaretleri.

// Hacim dokusuna göre yumuşak örtme: bulutun arkasında kalan efekt söner
export const OCC = /* glsl */`uniform sampler2D uVolC,uVolD;uniform vec2 uRes;
float volOcc(float dist){vec2 uv=gl_FragCoord.xy/uRes;float T=texture2D(uVolC,uv).a,d=texture2D(uVolD,uv).r*1000.;return mix(T,1.,(1.-smoothstep(.75,1.15,dist/max(d,1.))));}
`;
const occU = (vol) => ({ uVolC: vol.u.uVolC, uVolD: vol.u.uVolD, uRes: vol.u.uRes });
const add = { transparent: true, depthWrite: false, blending: THREE.AdditiveBlending };

// ---------- Şimşek ----------
export function createBolt(vol, colorHex, seed = 1) {
  const MAX = 420, R = rng(seed), g = new THREE.BufferGeometry();
  const a = new Float32Array(MAX * 12), b = new Float32Array(MAX * 12), s = new Float32Array(MAX * 12), idx = new Uint16Array(MAX * 6);
  for (let i = 0; i < MAX; i++) { idx.set([0, 1, 2, 2, 1, 3].map((k) => k + i * 4), i * 6); for (let k = 0; k < 4; k++) { s[(i * 4 + k) * 3] = k & 1 ? 1 : -1; } }
  const attr = (n, arr, k) => { const at = new THREE.BufferAttribute(arr, k); at.setUsage(THREE.DynamicDrawUsage); g.setAttribute(n, at); return at; };
  const pa = attr('position', a, 3), pb = attr('b', b, 3), ps = attr('s', s, 3); g.setIndex(new THREE.BufferAttribute(idx, 1));
  const u = { uCol: { value: new THREE.Color(colorHex) }, uI: { value: 0 }, uGrow: { value: 1 }, ...occU(vol) };
  const mesh = new THREE.Mesh(g, new THREE.ShaderMaterial({ uniforms: u, ...add, side: THREE.DoubleSide,
    vertexShader: `attribute vec3 b,s;varying vec3 vS;varying float vD;void main(){vec4 A=modelViewMatrix*vec4(position,1.),B=modelViewMatrix*vec4(b,1.);
      vec2 d=B.xy-A.xy;vec2 e=B.xy*(-A.z)-A.xy*(-B.z);float l=length(e);vec2 n=l>1e-4?vec2(-e.y,e.x)/l:vec2(1,0);
      float w=max(s.y*9.,-A.z*.0016);A.xy+=n*s.x*w*7.;vS=s;vD=-A.z;gl_Position=projectionMatrix*A;}`,
    fragmentShader: `uniform vec3 uCol;uniform float uI,uGrow;varying vec3 vS;varying float vD;${OCC}
      void main(){float x=abs(vS.x);float c=(1.-smoothstep(.05,.16,x))*22.+pow(1.-x,3.)*1.1;float o=volOcc(vD);
      gl_FragColor=vec4(mix(uCol,vec3(1.),(1.-smoothstep(.02,.16,x))*.7)*c*uI*vS.y*(.12+.88*o)*step(vS.z,uGrow),1.);}` }));
  mesh.frustumCulled = false; mesh.visible = false; mesh.renderOrder = 5;
  let n = 0;
  const put = (x0, y0, z0, x1, y1, z1, w, al) => { if (n >= MAX) return; for (let k = 0; k < 4; k++) { const j = (n * 4 + k) * 3, e = k < 2; a[j] = e ? x0 : x1; a[j + 1] = e ? y0 : y1; a[j + 2] = e ? z0 : z1;
    // b: her iki uçta da segment yönü aynı kalsın
    b[j] = a[j] + x1 - x0; b[j + 1] = a[j + 1] + y1 - y0; b[j + 2] = a[j + 2] + z1 - z0; s[j + 1] = w; s[j + 2] = al; } n++; };
  function walk(x, y, z, dx, dy, dz, len, segs, w, al, depth) {
    const st = len / segs, jit = .75; let jx = 0, jy = 0, jz = 0;
    for (let i = 0; i < segs; i++) {
      jx = jx * .45 + (R() - .5) * jit * 2; jy = jy * .45 + (R() - .5) * jit; jz = jz * .45 + (R() - .5) * jit * 2;
      const nx = x + (dx + jx) * st, ny = y + (dy + jy) * st, nz = z + (dz + jz) * st, k = depth ? 1 - i / segs * .8 : 1;
      put(x, y, z, nx, ny, nz, w * k, al + i / segs * (1 - al) * .9);
      if (depth < 3 && R() < (depth ? .13 : .3)) { const a2 = R() * 6.283, sp = .5 + R() * .9; walk(nx, ny, nz, dx + Math.cos(a2) * sp, dy * .7 + (R() - .5) * .5, dz + Math.sin(a2) * sp, len * (.2 + R() * .32), Math.max(4, segs * .45 | 0), w * k * .5, al + i / segs * (1 - al) * .9, depth + 1); }
      x = nx; y = ny; z = nz;
    }
  }
  const o = { mesh, uniforms: u, age: 9, dur: 1, pos: new THREE.Vector3(), power: 0, intensity: 0,
    strike(x, y, z, len, power, geo = true) {
      o.age = 0; o.dur = .55 + R() * .5; o.pos.set(x, y, z); o.power = power; o.seed = R() * 50; o.geo = geo;
      if (geo) { n = 0; const ta = R() * 6.283, tl = R() * .55; walk(x, y + len * .5, z, Math.cos(ta) * tl, -1, Math.sin(ta) * tl, len, 44, 1.3 * Math.min(2, len / 2600), 0, 0); g.setDrawRange(0, n * 6); pa.needsUpdate = pb.needsUpdate = ps.needsUpdate = true; }
    },
    update(dt) {
      o.age += dt; const k = o.age / o.dur;
      if (k >= 1) { o.intensity = 0; mesh.visible = false; return; }
      // çoklu geri vuruş titremesi
      const f = Math.max(0, Math.sin(o.age * 46 + o.seed)) * .75 + .35; o.intensity = o.power * (1 - k) * (k < .06 ? k / .06 : 1) * f;
      u.uI.value = o.intensity; u.uGrow.value = Math.min(1, o.age / .09); mesh.visible = o.geo && o.intensity > .003;
    },
    dispose() { g.dispose(); mesh.material.dispose(); } };
  return o;
}

// ---------- Kameraya sarılı kutuda akan parçacıklar ----------
// Kutu konumu JS'de sarılır (büyük koordinatta titreme olmaz).
class Wrapped {
  constructor(box) { this.box = box; this.off = new THREE.Vector3(); this.vel = new THREE.Vector3(); this.rel = new THREE.Vector3(); this.last = new THREE.Vector3(); this.fwd = new THREE.Vector3(); this.has = false; this.amount = 0; this.target = 0; this.rate = 1.2; }
  flow(dt, cam, camera) {
    camera.getWorldDirection(this.fwd).multiplyScalar(this.box * .33);
    if (!this.has) { this.last.copy(cam); this.has = true; }
    const b = this.box, o = this.off; let dx = cam.x - this.last.x, dy = cam.y - this.last.y, dz = cam.z - this.last.z; this.last.copy(cam);
    if (dt > 0) this.rel.set(this.vel.x - dx / dt, this.vel.y - dy / dt, this.vel.z - dz / dt);
    o.x = (((o.x + this.vel.x * dt - dx) % b) + b) % b; o.y = (((o.y + this.vel.y * dt - dy) % b) + b) % b; o.z = (((o.z + this.vel.z * dt - dz) % b) + b) % b;
    this.amount += (this.target - this.amount) * (1 - Math.exp(-this.rate * dt));
  }
}
const WRAP = 'uniform vec3 uOff,uRel,uFwd;uniform float uBox,uAmt;vec3 wrapP(vec3 s){return mod(s*uBox+uOff-uFwd,uBox)-uBox*.5+uFwd;}'; // uFwd: kutu bakış yönüne kaydırılır, böylece parçacıkların çoğu görünür
const seeds = (n, seed) => { const R = rng(seed), a = new Float32Array(n * 4); for (let i = 0; i < a.length; i++) a[i] = R(); return new THREE.InstancedBufferAttribute(a, 4); };

// mode 0: yumuşak bulut tutamı, 1: ince hız çizgisi
export function createStreaks({ count, box, width, len, color, alpha, mode = 0, seed = 3, additive = false }) {
  const w = new Wrapped(box), q = new THREE.PlaneGeometry(2, 2), g = new THREE.InstancedBufferGeometry(); g.index = q.index; g.attributes.position = q.attributes.position; g.instanceCount = count; g.setAttribute('sd', seeds(count, seed));
  const u = { uOff: { value: w.off }, uRel: { value: w.rel }, uFwd: { value: w.fwd }, uBox: { value: box }, uAmt: { value: 0 }, uW: { value: width }, uL: { value: len }, uCol: { value: new THREE.Color(color) }, uA: { value: alpha } };
  const mesh = new THREE.Mesh(g, new THREE.ShaderMaterial({ uniforms: u, transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: additive ? THREE.AdditiveBlending : THREE.NormalBlending,
    vertexShader: `attribute vec4 sd;varying vec2 vP;varying float vA;varying vec2 vS;uniform float uW,uL;${WRAP}
      void main(){vec3 p=wrapP(sd.xyz);float v=length(uRel);vec3 dir=v>1.?uRel/v:vec3(1,0,0);float d=length(p);
      vec3 V=d>1e-3?p/d:vec3(0,0,-1);vec3 sx=cross(dir,V);float sl=length(sx);sx=sl>.02?sx/sl:vec3(0,1,0);
      float sz=.45+sd.w*1.1;float L=uL*sz*(.25+min(v/320.,2.2));float W=uW*sz;
      vec3 q=p+sx*position.y*W+dir*position.x*L;vP=position.xy;vS=sd.xw*vec2(37.,61.);
      vA=step(fract(sd.w*7.31+sd.x),uAmt)*(1.-smoothstep(uBox*.3,uBox*.5,length(p-uFwd)))*smoothstep(${mode ? '6.,24.' : 'uBox*.05,uBox*.2'},d)*smoothstep(20.,160.,v);
      gl_Position=vA>.002?projectionMatrix*mat4(mat3(viewMatrix))*vec4(q,1.):vec4(2.,2.,2.,1.);}`,
    fragmentShader: `varying vec2 vP;varying float vA;varying vec2 vS;uniform vec3 uCol;uniform float uA;${NOISE}
      void main(){${mode ? 'float a=pow(max(1.-abs(vP.y),0.),2.)*pow(max(1.-vP.x*vP.x,0.),1.5);' : 'float r=max(1.-dot(vP,vP),0.);float a=r*r*smoothstep(.25,.8,fbm(vP*vec2(1.3,2.2)+vS,3)*1.25);'}
      gl_FragColor=vec4(uCol,a*vA*uA);}` }));
  mesh.frustumCulled = false; mesh.renderOrder = 6; q.dispose();
  return { mesh, w, u, update(dt, camera) { w.flow(dt, camera.position, camera); u.uAmt.value = w.amount; mesh.position.copy(camera.position); mesh.visible = w.amount > .01; }, dispose() { g.dispose(); mesh.material.dispose(); } };
}

// mode 'diamond' | 'glass' | 'hail'
export function createGems({ mode, count, box, size, seed = 9, sunDir, sunColor, sky, ground }) {
  const w = new Wrapped(box), base = mode === 'hail' ? new THREE.IcosahedronGeometry(1, 1) : new THREE.OctahedronGeometry(1, 0), g = new THREE.InstancedBufferGeometry();
  if (mode === 'diamond') { // pırlanta kesimi: üst tabla kesik, alt sivri
    const p = base.attributes.position; for (let i = 0; i < p.count; i++) if (p.getY(i) > .5) p.setY(i, .55); base.computeVertexNormals();
  }
  g.attributes.position = base.attributes.position; g.attributes.normal = base.attributes.normal; g.instanceCount = count; g.setAttribute('sd', seeds(count, seed));
  const u = { uOff: { value: w.off }, uRel: { value: w.rel }, uFwd: { value: w.fwd }, uBox: { value: box }, uAmt: { value: 0 }, uS: { value: size }, uT: { value: 0 }, uSun: { value: sunDir }, uSunC: { value: sunColor }, uSky: { value: sky }, uGr: { value: ground } };
  const F = {
    diamond: `vec3 R=reflect(V,N);float fr=.17+.83*pow(1.-max(dot(-V,N),0.),5.);
      vec3 c=vec3(0.);for(int k=0;k<3;k++){vec3 q=refract(V,N,1./(2.38+float(k)*.05));if(dot(q,q)<.01)q=R;vec3 b=floor(q*3.2+vI*9.);float h=hash13(b+.5);vec3 q2=reflect(q,normalize(vec3(h,hash13(b+3.),hash13(b+7.))-.5+1e-3));
       float e=mix(uGr[k],uSky[k],smoothstep(-.4,.6,q2.y))*(.35+1.3*h*h)+uSunC[k]*pow(max(dot(q2,uSun),0.),24.)*5.;if(k==0)c.r=e;else if(k==1)c.g=e;else c.b=e;}
      c=mix(c,mix(uGr,uSky,smoothstep(-.3,.6,R.y))*1.2,fr)+uSunC*pow(max(dot(R,uSun),0.),220.)*26.;
      c=c*vec3(1.1,1.35,1.7)+vec3(.03,.05,.08);float tw=pow(max(sin(uT*(5.+vI.x*9.)+vI.y*40.),0.),14.);c+=mix(vec3(1.,.8,.6),vec3(.6,.85,1.3),vI.z)*tw*9.;`,
    glass: `float fr=pow(1.-abs(dot(V,N)),2.);vec3 hot=mix(vec3(2.6,.55,.08),vec3(5.5,2.1,.5),vI.z*vI.z);vec3 c=hot*(.35+fr*1.5)+uSky*.25;
      vec3 R=reflect(V,N);c+=uSunC*pow(max(dot(R,uSun),0.),60.)*9.;`,
    hail: `float d=max(dot(N,uSun),0.);vec3 al=mix(vec3(.93,.9,.84),vec3(.6,.66,.74),vI.x*.7);vec3 c=al*(uSunC*(d*.42+pow(max(dot(reflect(V,N),uSun),0.),30.)*.6)+mix(uGr,uSky,N.y*.5+.5)*1.7+.06);`,
  }[mode];
  const st = { diamond: 'vec3(1.)', glass: 'vec3(.16,.16,2.6)', hail: 'vec3(1.,.86,1.)' }[mode];
  const mesh = new THREE.Mesh(g, new THREE.ShaderMaterial({ uniforms: u, transparent: true, side: mode === 'hail' ? THREE.FrontSide : THREE.DoubleSide,
    vertexShader: `attribute vec4 sd;varying vec3 vN,vP,vI;varying float vA;uniform float uS,uT;${WRAP}
      mat3 rot(vec3 a,float t){float c=cos(t),s=sin(t);vec3 q=(1.-c)*a;return mat3(q.x*a.x+c,q.x*a.y+s*a.z,q.x*a.z-s*a.y,q.y*a.x-s*a.z,q.y*a.y+c,q.y*a.z+s*a.x,q.z*a.x+s*a.y,q.z*a.y-s*a.x,q.z*a.z+c);}
      void main(){vec3 p=wrapP(sd.xyz);float d=length(p);vec3 ax=normalize(fract(sd.yzw*vec3(7.1,13.7,5.3))-.5+1e-3);float sz=max(uS*(.3+1.4*sd.w*sd.w),d*.0016);
      vec3 l=position*${st},n=normalize(normal/(${st}));
      ${mode === 'glass' ? `float v=length(uRel);vec3 f=v>1.?uRel/v:vec3(1,0,0);vec3 sx=normalize(cross(f,vec3(.05,1.,.03)));vec3 sy=cross(sx,f);float tw=uT*(3.+sd.x*9.)+sd.y*6.;mat3 M=mat3(sx*cos(tw)+sy*sin(tw),sy*cos(tw)-sx*sin(tw),f);l.z*=1.+min(v/300.,2.);` : 'mat3 M=rot(ax,uT*(1.+sd.y*3.5)+sd.x*6.28);'}
      vec3 q=p+M*l*sz;vN=M*n;vP=q;vI=fract(sd.wxy*vec3(17.3,9.1,23.7));
      vA=(1.-smoothstep(uBox*.34,uBox*.5,length(p-uFwd)))*smoothstep(3.,12.,d);bool on=fract(sd.w*7.31+sd.x)<uAmt&&vA>.003;
      gl_Position=on?projectionMatrix*mat4(mat3(viewMatrix))*vec4(q,1.):vec4(2.,2.,2.,1.);}`,
    fragmentShader: `varying vec3 vN,vP,vI;varying float vA;uniform vec3 uSun,uSunC,uSky,uGr;uniform float uT;${NOISE}
      void main(){vec3 V=normalize(vP),N=normalize(vN);if(dot(N,V)>0.)N=-N;${F}gl_FragColor=vec4(max(c,vec3(0.)),vA);}` }));
  mesh.frustumCulled = false; mesh.renderOrder = 7;
  return { mesh, w, u, update(dt, camera, t) { w.flow(dt, camera.position, camera); u.uAmt.value = w.amount; u.uT.value = t % 1000; mesh.position.copy(camera.position); mesh.visible = w.amount > .01; }, dispose() { base.dispose(); g.dispose(); mesh.material.dispose(); } };
}

// ---------- Kutup ışığı perdeleri ----------
export function createAurora(vol, colors) {
  const group = new THREE.Group(), g = new THREE.PlaneGeometry(1, 1, 90, 1), u = { uT: { value: 0 }, uI: { value: 0 }, c1: { value: new THREE.Color(colors[0]) }, c2: { value: new THREE.Color(colors[1]) }, ...occU(vol) };
  const mats = [];
  for (let i = 0; i < 4; i++) {
    const m = new THREE.ShaderMaterial({ uniforms: { ...u, k: { value: i } }, ...add, side: THREE.DoubleSide,
      vertexShader: `uniform float uT,k;varying vec2 vUv;varying float vD;${NOISE}
        void main(){vUv=uv;float x=(uv.x-.5);float s=x*7.+k*13.7;float w=(vnoise(vec2(s,uT*.05+k))-.5)*2.+(vnoise(vec2(s*2.7,uT*.09+k*3.))-.5)*.8;
        vec3 p=vec3(x*34000.,3300.+k*500.+uv.y*(5200.+k*700.)+w*500.,-9500.-k*3600.+w*4200.);p.x+=w*900.;
        vec4 mv=viewMatrix*vec4(p+vec3(cameraPosition.x,0.,cameraPosition.z),1.);vD=length(mv.xyz);gl_Position=projectionMatrix*mv;}`,
      fragmentShader: `uniform float uT,uI,k;uniform vec3 c1,c2;varying vec2 vUv;varying float vD;${NOISE}${OCC}
        void main(){float s=vUv.x*7.+k*13.7;float ray=vnoise(vec2(s*26.+vnoise(vec2(s*3.,uT*.2))*9.,uT*.7+k))*.55+vnoise(vec2(s*71.,uT*1.3))*.45;ray=pow(ray,3.)*4.2;
        float sw=smoothstep(.3,.75,vnoise(vec2(s*.8-uT*.12,k*5.)));float y=vUv.y;float v=smoothstep(0.,.05,y)*exp(-y*(3.4-ray))*(1.-smoothstep(.6,1.,y));
        float e=smoothstep(0.,.12,vUv.x)*(1.-smoothstep(.88,1.,vUv.x));vec3 c=mix(c1,c2,smoothstep(.12,.6,y));
        gl_FragColor=vec4(c*(v*(.35+ray)*sw*e*uI*volOcc(vD)*(1.-k*.14)),1.);}` });
    const mesh = new THREE.Mesh(g, m); mesh.frustumCulled = false; mesh.renderOrder = 3; group.add(mesh); mats.push(m);
  }
  group.visible = false; let amt = 0;
  return { group, target: 0, update(dt, t) { amt += (this.target - amt) * (1 - Math.exp(-.7 * dt)); u.uI.value = amt * .85; u.uT.value = t % 5000; group.visible = amt > .01; }, dispose() { g.dispose(); mats.forEach((m) => m.dispose()); } };
}

// ---------- Tarama işareti: ince halka + işaret çizgisi ----------
export function createMarkers(vol, items, colorHex) {
  const g = new THREE.PlaneGeometry(2, 2), group = new THREE.Group(), list = [];
  for (const it of items) {
    const u = { uT: { value: 0 }, uDone: { value: 0 }, uR: { value: it.radius }, uCol: { value: new THREE.Color(colorHex) }, ...occU(vol) };
    const m = new THREE.Mesh(g, new THREE.ShaderMaterial({ uniforms: u, ...add,
      vertexShader: `uniform float uR;varying vec2 vP;varying float vD;void main(){vP=position.xy*1.25;vec4 p=modelViewMatrix*vec4(0,0,0,1);vD=length(p.xyz);p.xy+=vP*clamp(uR*.25,vD*.016,vD*.032);gl_Position=projectionMatrix*p;}`,
      fragmentShader: `uniform float uT,uDone;uniform vec3 uCol;varying vec2 vP;varying float vD;${OCC}
        void main(){float r=length(vP),a=atan(vP.y,vP.x),px=max(fwidth(r),1e-4);
        float ring=(1.-smoothstep(0.,px*1.6,abs(r-.94)))*step(.32,fract(a*3./6.2832+uT*.03))*.9;
        float dots=(1.-smoothstep(0.,px*2.4,abs(r-.82)))*step(.86,fract(a*48./6.2832-uT*.12))*.8;
        float tick=(1.-smoothstep(0.,px*2.,min(abs(vP.x),abs(vP.y))))*step(.98,r)*step(r,1.1);
        float pr=fract(uT*.22);float pulse=(1.-smoothstep(0.,px*3.,abs(r-pr*.9)))*(1.-pr)*.35;
        float o=.4+.6*volOcc(vD);float f=(1.-smoothstep(uFar*.72,uFar,vD))*smoothstep(.35,1.1,vD/uR0);
        gl_FragColor=vec4(mix(uCol,vec3(.25,.9,.5),uDone)*(ring*.55+dots*.3+tick*.8+pulse)*o*.8*f*mix(1.1,.3,uDone),1.);}`.replace(/uFar/g, '14000.').replace('uR0', 'uRr').replace('uniform float uT', 'uniform float uR,uT').replace('uRr', 'uR') }));
    m.position.copy(it.position); m.renderOrder = 8; m.frustumCulled = false; group.add(m); list.push([it, m, u]);
  }
  return { group, update(dt, t) { for (const [it, m, u] of list) { m.position.copy(it.position); u.uT.value = t % 1000; u.uDone.value += ((it.scanned ? 1 : 0) - u.uDone.value) * Math.min(1, dt * 3); } }, dispose() { g.dispose(); list.forEach(([, m]) => m.material.dispose()); } };
}

// ---------- Uçarken tarama ----------
// HUD ve denetimler dünya nesnesinin nearItem / scanProgress alanlarını okur. Bir kez basmak yeter; menzilden çıkınca iptal olur.
export function updateScan(ctx, world, dt, p) {
  let best = null, bd = 1e9;
  for (const i of world.items) { const d = i.position.distanceTo(p) - i.radius; if (d < 1500 && !i.scanned && d < bd) { bd = d; best = i; } }
  const cur = world.nearItem; if (!(world.scanProgress > 0 && cur && !cur.scanned && cur.position.distanceTo(p) - cur.radius < 2400)) { if (cur !== best) world.scanProgress = 0; world.nearItem = best; }
  const it = world.nearItem, inp = ctx.input; if (!it) { world.scanProgress = 0; return; }
  if (world.scanProgress > 0 || inp.pressed?.('scan') || inp.held?.has('scan')) {
    world.scanProgress = Math.min(1, world.scanProgress + dt / 2.1);
    if (world.scanProgress >= 1) { it.scanned = true; world.scanProgress = 0; world.nearItem = null; ctx.bus.emit('scan', { item: it }); }
  }
}
