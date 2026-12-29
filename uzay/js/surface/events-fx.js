import * as THREE from 'three';
import { NOISE, ENV } from '../core/glsl.js';
import { rng } from '../core/util.js';
// Olayların GPU parçacık havuzu: zaman tepe gölgelendiricisindedir, işlemcide parçacık başına iş yoktur.

export const COMMON = NOISE + ENV + /* glsl */`
float fogT(vec3 wp,vec3 cam){vec3 v=wp-cam;float h=clamp(exp(-max(cam.y+v.y*.5,0.)*.0016),.12,1.);return exp(-length(v)*uFogDensity*(1.+uDust*14.)*h);}
vec3 lavaCol(float k){k=clamp(k,0.,1.);return mix(vec3(.5,.02,.002),vec3(1.,.2,.02),smoothstep(0.,.45,k))*(.25+k*5.)+vec3(.6,.62,.3)*smoothstep(.6,1.,k)*1.6;}
`;
const GROUND = /* glsl */`
uniform sampler2D uGH;uniform vec4 uGM;
float gh(vec2 p){vec2 g=clamp((p-uGM.xy)/uGM.z+.5*(uGM.w-1.),vec2(0.),vec2(uGM.w-1.001));ivec2 i=ivec2(floor(g));vec2 f=g-floor(g);
 return mix(mix(texelFetch(uGH,i,0).r,texelFetch(uGH,i+ivec2(1,0),0).r,f.x),mix(texelFetch(uGH,i+ivec2(0,1),0).r,texelFetch(uGH,i+ivec2(1,1),0).r,f.x),f.y);}
`;
const V3 = (x = 0, y = 0, z = 0) => ({ value: new THREE.Vector3(x, y, z) });
const V4 = (x = 0, y = 0, z = 0, w = 0) => ({ value: new THREE.Vector4(x, y, z, w) });
const C = (r = 1, g = 1, b = 1) => ({ value: new THREE.Color(r, g, b) });
const F = (v = 0) => ({ value: v });

// ---- Döşenebilir 2B gürültü: R fbm, G kabarcık (ters worley), B ince fbm, A ince kabarcık ----
let tex2D = null;
function noise2D() {
  if (tex2D) return tex2D;
  const N = 128, d = new Uint8Array(N * N * 4), r = rng(77);
  const lat = (n) => { const a = new Float32Array(n * n); for (let i = 0; i < a.length; i++) a[i] = r(); return (x, y) => { x *= n; y *= n; const i = Math.floor(x), j = Math.floor(y); let f = x - i, g = y - j; f = f * f * (3 - 2 * f); g = g * g * (3 - 2 * g); const q = (u, v) => a[(v % n) * n + u % n]; return (q(i, j) * (1 - f) + q(i + 1, j) * f) * (1 - g) + (q(i, j + 1) * (1 - f) + q(i + 1, j + 1) * f) * g; }; };
  const wor = (n) => { const a = new Float32Array(n * n * 2); for (let i = 0; i < a.length; i++) a[i] = r(); return (x, y) => { x *= n; y *= n; const i = Math.floor(x), j = Math.floor(y); let m = 9; for (let v = -1; v < 2; v++) for (let u = -1; u < 2; u++) { const k = (((j + v + n) % n) * n + (i + u + n) % n) * 2, X = i + u + a[k] - x, Y = j + v + a[k + 1] - y; m = Math.min(m, X * X + Y * Y); } return Math.max(0, 1 - Math.sqrt(m)); }; };
  const A = [4, 8, 16, 32].map(lat), B = [16, 32, 64].map(lat), W = [5, 11, 23].map(wor), Z = [18, 36].map(wor);
  for (let y = 0, o = 0; y < N; y++) for (let x = 0; x < N; x++, o += 4) {
    const u = x / N, v = y / N;
    d[o] = 255 * Math.min(1, (A[0](u, v) * .5 + A[1](u, v) * .27 + A[2](u, v) * .15 + A[3](u, v) * .08));
    d[o + 1] = 255 * Math.min(1, W[0](u, v) * .6 + W[1](u, v) * .3 + W[2](u, v) * .15);
    d[o + 2] = 255 * (B[0](u, v) * .5 + B[1](u, v) * .3 + B[2](u, v) * .2);
    d[o + 3] = 255 * Math.min(1, Z[0](u, v) * .65 + Z[1](u, v) * .4);
  }
  tex2D = new THREE.DataTexture(d, N, N); tex2D.wrapS = tex2D.wrapT = THREE.RepeatWrapping; tex2D.magFilter = THREE.LinearFilter; tex2D.minFilter = THREE.LinearMipmapLinearFilter; tex2D.generateMipmaps = true; tex2D.needsUpdate = true;
  return tex2D;
}
// ---- Döşenebilir 3B gürültü (hacimler): R kabarık fbm, G yüksek frekans ----
let tex3D = null;
function noise3D() {
  if (tex3D) return tex3D;
  const N = 32, d = new Uint8Array(N * N * N * 2), r = rng(191);
  const lat = (n) => { const a = new Float32Array(n * n * n); for (let i = 0; i < a.length; i++) a[i] = r(); return (x, y, z) => { x *= n; y *= n; z *= n; const i = x | 0, j = y | 0, k = z | 0, s = (t) => t * t * (3 - 2 * t), f = s(x - i), g = s(y - j), h = s(z - k), q = (u, v, w) => a[((w % n) * n + v % n) * n + u % n], l = (p, o, t) => p + (o - p) * t; return l(l(l(q(i, j, k), q(i + 1, j, k), f), l(q(i, j + 1, k), q(i + 1, j + 1, k), f), g), l(l(q(i, j, k + 1), q(i + 1, j, k + 1), f), l(q(i, j + 1, k + 1), q(i + 1, j + 1, k + 1), f), g), h); }; };
  const wor = (n) => { const a = new Float32Array(n * n * n * 3); for (let i = 0; i < a.length; i++) a[i] = r(); return (x, y, z) => { x *= n; y *= n; z *= n; const i = x | 0, j = y | 0, k = z | 0; let m = 9; for (let w = -1; w < 2; w++) for (let v = -1; v < 2; v++) for (let u = -1; u < 2; u++) { const c = ((((k + w + n) % n) * n + (j + v + n) % n) * n + (i + u + n) % n) * 3, X = i + u + a[c] - x, Y = j + v + a[c + 1] - y, Z = k + w + a[c + 2] - z; m = Math.min(m, X * X + Y * Y + Z * Z); } return Math.max(0, 1 - Math.sqrt(m)); }; };
  const a = lat(4), b = lat(8), w = wor(4), w2 = wor(9), c = lat(12);
  for (let z = 0, o = 0; z < N; z++) for (let y = 0; y < N; y++) for (let x = 0; x < N; x++, o += 2) {
    const u = x / N, v = y / N, s = z / N;
    d[o] = 255 * Math.min(1, Math.max(0, (a(u, v, s) * .32 + b(u, v, s) * .16 + w(u, v, s) * .42 + w2(u, v, s) * .2 - .14) * 1.45));
    d[o + 1] = 255 * Math.min(1, w2(u, v, s) * .7 + c(u, v, s) * .4);
  }
  tex3D = new THREE.Data3DTexture(d, N, N, N); tex3D.format = THREE.RGFormat; tex3D.wrapS = tex3D.wrapT = tex3D.wrapR = THREE.RepeatWrapping; tex3D.minFilter = tex3D.magFilter = THREE.LinearFilter; tex3D.unpackAlignment = 1; tex3D.needsUpdate = true;
  return tex3D;
}

export function createFx(ctx, env, body, terrain) {
  const group = new THREE.Group(), detail = ctx.quality.detail, rnd = rng(9241), own = [], px = F(.002);
  const COUNT = [1500, 4000, 9000][detail];
  const sN2 = { value: null }, sN3 = { value: null };
  // Yer yükseklik haritası: oyuncunun çevresi, tepe gölgelendiricisi okur
  const GN = 33, CELL = 3, gd = new Float32Array(GN * GN), gb = new Float32Array(GN * GN);
  const gt = new THREE.DataTexture(gd, GN, GN, THREE.RedFormat, THREE.FloatType); gt.needsUpdate = true;
  const gm = V4(0, 0, CELL, GN); let gi = -1, gx = 0, gz = 0;
  const hAt = (x, z) => { const h = terrain.heightAt(x, z), l = terrain.liquidAt?.(x, z); return l != null && l > h ? l : h; };
  function fillGround(n) { while (n-- > 0 && gi < GN * GN) { gb[gi] = hAt(gx + (gi % GN - (GN - 1) / 2) * CELL, gz + (Math.floor(gi / GN) - (GN - 1) / 2) * CELL); gi++; } if (gi >= GN * GN) { gd.set(gb); gm.value.x = gx; gm.value.y = gz; gt.needsUpdate = true; gi = -1; } }
  function ground(p) { if (gi < 0 && Math.hypot(p.x - gm.value.x, p.z - gm.value.y) > 7) { gx = p.x; gz = p.z; gi = 0; } if (gi >= 0) fillGround(110); }
  gi = 0; fillGround(9999);
  const G = { uGH: { value: gt }, uGM: gm };

  function mat(vs, fs, uniforms, o = {}) {
    return new THREE.ShaderMaterial({ vertexShader: COMMON + vs, fragmentShader: COMMON + fs, uniforms: { ...env.u, uPx: px, ...uniforms }, transparent: true, depthWrite: false, premultipliedAlpha: true, side: THREE.DoubleSide, ...o });
  }
  function mesh(geo, m, order = 5) { const o = new THREE.Mesh(geo, m); o.frustumCulled = false; o.visible = false; o.renderOrder = order; o.matrixAutoUpdate = false; group.add(o); own.push(geo, m); o.u = m.uniforms; return o; }
  // Örneklenmiş şerit: x -1..1, y 0..1 ; örnek başına aS (4 rastgele)
  function inst(n, seg = 1) {
    const g = new THREE.InstancedBufferGeometry(), p = [], ix = [];
    for (let i = 0; i <= seg; i++) p.push(-1, i / seg, 0, 1, i / seg, 0);
    for (let i = 0; i < seg; i++) { const a = i * 2; ix.push(a, a + 1, a + 2, a + 2, a + 1, a + 3); }
    g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); g.setIndex(ix);
    const s = new Float32Array(n * 4); for (let i = 0; i < s.length; i++) s[i] = rnd();
    g.setAttribute('aS', new THREE.InstancedBufferAttribute(s, 4)); g.instanceCount = n; g.maxN = n; return g;
  }
  const need2 = () => { sN2.value ||= noise2D(); }, need3 = () => { sN3.value ||= noise3D(); };

  const fx = {
    group, detail, COUNT, hAt, ground, px, G, env, need3, sN3, sN2, need2, mat, mesh, inst, own,
    // Kamerayı saran kutuda hava: yağmur, kar, kum, köz, kül, polen
    weather(n = COUNT) {
      return mesh(inst(n), mat(/* glsl */`
attribute vec4 aS;uniform vec3 uBox,uOff,uVel,uCol,uEmi;uniform vec4 uP,uQ;uniform float uPx,uK;varying vec2 vQ;varying vec4 vC;
// uP: genişlik, çizgi boyu, dalgalanma, parıltı   uQ: ışık saçma, örtücülük, yükseklik solması, titreşim
void main(){vec3 cam=cameraPosition;float sp=.72+.56*aS.w;
 vec3 p=aS.xyz*uBox+uOff*sp+uP.z*vec3(sin(uTime*(.5+aS.x)+aS.w*40.),.6*sin(uTime*(.4+aS.y)+aS.x*50.),cos(uTime*(.45+aS.z)+aS.y*45.));
 vec3 r=mod(p-cam,uBox)-.5*uBox;float d=max(length(r),.05);vec3 vd=r/d,e=abs(r)/uBox;
 float a=uK*(1.-smoothstep(.34,.5,max(e.x,max(e.y,e.z))))*smoothstep(.35,2.4,d)*mix(1.,smoothstep(1.,15.,r.y),uQ.z);
 float sz=uP.x*(.55+.9*fract(aS.w*7.3)),w=max(sz,d*uPx*.75);a*=min(1.,sz/w*1.2);
 vec3 wp=cam+r,o;
 if(uP.y>0.){vec3 ax=normalize(uVel+vec3(0.,-1e-4,0.));vec3 s=cross(ax,vd);s/=max(length(s),.05);o=s*position.x*w+ax*(position.y-.5)*max(uP.y*sp,w*2.);}
 else o=vec3(viewMatrix[0][0],viewMatrix[1][0],viewMatrix[2][0])*position.x*w+vec3(viewMatrix[0][1],viewMatrix[1][1],viewMatrix[2][1])*(position.y*2.-1.)*w;
 float f=pow(max(dot(vd,uSunDir),0.),6.);
 vec3 c=uCol*(uAmbient*1.6+uSunColor*(.22+f*uQ.x)+uFlash*1.5);
 float g=pow(.5+.5*sin(uTime*(2.+aS.y*5.)+aS.x*80.),24.);c+=uCol*(uSunColor*.6+uAmbient)*g*uP.w;
 float fl=mix(1.,.35+.65*sin(uTime*(3.+aS.z*9.)+aS.y*60.)*sin(uTime*2.3+aS.x*33.),uQ.w);
 float ft=fogT(wp,cam);
 vC=vec4(applyFog(c,wp,cam)+uEmi*max(fl,0.)*ft*(.4+1.2*aS.y),a);vQ=vec2(position.x,position.y*2.-1.);
 gl_Position=a<.004?vec4(2.,2.,2.,1.):projectionMatrix*viewMatrix*vec4(wp+o,1.);}`, /* glsl */`
uniform vec4 uP,uQ;varying vec2 vQ;varying vec4 vC;
void main(){float s=uP.y>0.?(1.-vQ.x*vQ.x)*(1.-vQ.y*vQ.y):max(1.-dot(vQ,vQ),0.);if(uP.y<=0.)s*=s*1.4;float a=vC.a*s;gl_FragColor=vec4(vC.rgb*a,a*uQ.y);}`,
      { uBox: V3(30, 20, 30), uOff: V3(), uVel: V3(0, -9, 0), uCol: C(), uEmi: C(0, 0, 0), uP: V4(.01, 0, 0, 0), uQ: V4(1, 1, 0, 0), uK: F(0) }), 8);
    },
    // Zemine bağlı parçacıklar. uM 0: damla sıçraması, 1: sekerek düşen toz, 2: süzülen ışıltı (yüklü toz, ateş böceği)
    hopper(n = COUNT >> 1) {
      return mesh(inst(n), mat(GROUND + /* glsl */`
attribute vec4 aS;uniform float uM,uK,uG,uPx,uLife,uR,uHi,uCover;uniform vec2 uW;uniform vec3 uCol,uEmi;varying vec2 vQ;varying vec4 vC;varying float vA;
void main(){vec3 cam=cameraPosition;float P=uLife*(.7+.6*aS.w),ph=uTime/P+aS.z,c=floor(ph),k=ph-c,age=k*P;
 vec2 h=hash22(aS.xy*213.+mod(c,97.)*1.37),q=uM<1.5?h:aS.xy;
 vec2 b=q*uR*2.;if(uM>1.5)b+=vec2(sin(uTime*.31*(.5+aS.z)+aS.w*30.),cos(uTime*.27*(.5+aS.w)+aS.z*30.))*2.2;else b+=(h.yx-.5)*uW*age;
 vec2 r=mod(b-cam.xz,vec2(uR*2.))-uR;vec3 wp=vec3(cam.x+r.x,0.,cam.z+r.y);float g=gh(wp.xz),y=0.,a=uK*(1.-smoothstep(uR*.6,uR,length(r)));
 float sz=.02;vA=k;
 if(uM<.5){sz=uHi*(.5+.8*aS.w)*(.35+k);a*=1.-k;}
 else if(uM<1.5){float v=.5*uG*P;y=v*age*uHi*(.25+aS.w*aS.x*1.6)-.5*uG*age*age*uHi*(.25+aS.w*aS.x*1.6);sz=.012+.03*aS.y*aS.y;a*=1.-k*k;}
 else{y=uHi*(.08+aS.w*(.7+.3*sin(uTime*.6*aS.x+aS.y*20.)));sz=.014+.02*aS.x;a*=smoothstep(0.,.25,k)*(1.-smoothstep(.6,1.,k));}
 wp.y=g+y+.01;vec3 dv=wp-cam;float d=max(length(dv),.1);dv/=d;float w=max(sz,d*uPx*.8);a*=min(1.,sz/w*1.3)*smoothstep(.4,1.5,d);
 vec3 rt=vec3(viewMatrix[0][0],viewMatrix[1][0],viewMatrix[2][0]);
 vec3 o=uM<.5?rt*position.x*w+vec3(0.,position.y*w,0.):rt*position.x*w+vec3(viewMatrix[0][1],viewMatrix[1][1],viewMatrix[2][1])*(position.y*2.-1.)*w;
 float f=pow(max(dot(dv,uSunDir),0.),6.);
 vC=vec4(applyFog(uCol*(uAmbient*1.5+uSunColor*(.35+f)+uFlash),wp,cam)+uEmi*fogT(wp,cam)*(.5+aS.x),a);vQ=vec2(position.x,position.y*2.-1.);
 gl_Position=a<.004?vec4(2.,2.,2.,1.):projectionMatrix*viewMatrix*vec4(wp+o,1.);}`, /* glsl */`
uniform float uM,uCover;varying vec2 vQ;varying vec4 vC;varying float vA;
void main(){float s;if(uM<.5){float y=vQ.y*.5+.5,x=abs(vQ.x)/max(vA,.12);float arc=4.*x*(1.-x)*(1.-vA*.5)+.06;s=x>1.?0.:exp(-pow((y-arc)*9.,2.))*(.6+.4*sin(vQ.x*31.));}
 else{s=max(1.-dot(vQ,vQ),0.);s*=s*1.4;}float a=vC.a*max(s,0.);gl_FragColor=vec4(vC.rgb*a,a*uCover);}`,
      { ...G, uM: F(0), uK: F(0), uG: F(body.gravity), uLife: F(.3), uR: F(22), uHi: F(.1), uCover: F(1), uW: { value: new THREE.Vector2() }, uCol: C(), uEmi: C(0, 0, 0) }), 7);
    },
    // Yere yapışık savrulan kum şeritleri
    ribbons(n = [50, 110, 180][detail]) {
      need2();
      return mesh(inst(n, 10), mat(GROUND + /* glsl */`
attribute vec4 aS;uniform vec2 uW;uniform float uK,uSp;uniform vec3 uCol;varying vec2 vQ;varying vec4 vC;varying float vS;
void main(){vec3 cam=cameraPosition;float P=2.6+3.*aS.w,ph=uTime/P+aS.z,c=floor(ph),k=ph-c,R=40.;
 vec2 w=normalize(uW+vec2(1e-4,0.)),n=vec2(-w.y,w.x),h=hash22(aS.xy*311.+mod(c,89.)*1.71);
 vec2 b=h*R*2.+w*k*P*uSp;vec2 r=mod(b-cam.xz,vec2(R*2.))-R;
 float L=5.+13.*aS.x,W=.25+.75*aS.y;vec2 q=cam.xz+r+w*(position.y-.5)*L;
 q+=n*(sin(dot(q,w)*.35+uTime*1.3+aS.w*20.)*.5+position.x*W);
 vec3 wp=vec3(q.x,gh(q)+.05+.12*position.y,q.y);
 float a=uK*sin(3.1416*k)*(1.-smoothstep(R*.55,R*.95,length(r)))*smoothstep(1.,4.,length(wp-cam));
 vec3 vd=normalize(wp-cam);float f=pow(max(dot(vd,uSunDir),0.),4.);
 vC=vec4(applyFog(uCol*(uAmbient*1.2+uSunColor*(.3+.5*f)),wp,cam),a);vQ=vec2(position.x,position.y);vS=aS.w*9.+position.y*L*.09-uTime*uSp*.07;
 gl_Position=projectionMatrix*viewMatrix*vec4(wp,1.);}`, /* glsl */`
uniform sampler2D uN2;varying vec2 vQ;varying vec4 vC;varying float vS;
void main(){float n=texture2D(uN2,vec2(vS*.6,vQ.x*.35+vS*.05)).b*.6+texture2D(uN2,vec2(vS*.25,vQ.x*.9)).r*.5;
 float a=vC.a*(1.-vQ.x*vQ.x)*sin(3.1416*vQ.y)*smoothstep(.42,.8,n);gl_FragColor=vec4(vC.rgb*a,a);}`,
      { ...G, uN2: sN2, uW: { value: new THREE.Vector2(1, 0) }, uK: F(0), uSp: F(9), uCol: C() }), 6);
    },
    // Balistik çeşme / patlama saçılması
    fountain(n = COUNT, puff = false) {
      if (puff) need2();
      return mesh(inst(n), mat(/* glsl */`
attribute vec4 aS;uniform vec3 uOrg,uLean,uCol,uWind;uniform vec4 uV,uL,uS,uFl;uniform float uT,uK,uHot,uDrag,uPx,uSh,uPu,uCov;varying vec2 vQ;varying vec4 vC;varying vec3 vR;
// uV vmin,vmax,açı,g   uL ömür min,max, durma anı, tek atım süresi   uS en, büyüme, uzama, soğuma sn   uFl iç yarıçap, eğim, yere değince kal?, zemin y
void main(){vec3 cam=cameraPosition;float P=mix(uL.x,uL.y,aS.w),age,birth,c=0.;
 if(uL.w>0.){birth=aS.z*uL.w;age=uT-birth;}else{float ph=uT/P+aS.z;c=floor(ph);age=(ph-c)*P;birth=uT-age;}
 float vis=step(0.,birth)*step(birth,uL.z)*step(0.,age)*step(age,P);
 vec3 h=hash33(vec3(aS.xy*97.,mod(c,61.)+aS.z*13.));
 float pul=1.-uPu*(.5+.5*sin(birth*2.1)*sin(birth*3.7+1.)*sin(birth*.83+2.));
 float th=uV.z*mix(sqrt(h.x),.8+.2*h.x,uSh),az=6.28318*h.y;
 vec3 dir=normalize(vec3(sin(th)*cos(az),cos(th),sin(th)*sin(az))+uLean);
 float v=mix(uV.x,uV.y,h.z*h.z*.6+h.z*.4)*pul,k=max(uDrag,1e-3),e=(1.-exp(-k*age))/k;
 vec3 vel=dir*v*exp(-k*age)-vec3(0.,uV.w*e,0.);
 vec3 wp=uOrg+dir*v*e-vec3(0.,uV.w*(age-e)/k,0.)+uWind*(age-e);
 float rr=length(wp.xz-uOrg.xz),fl=uFl.w-max(rr-uFl.x,0.)*uFl.y,land=0.;
 if(wp.y<fl){land=1.;wp.y=fl+.3;vis*=uFl.z;}
 float kk=age/P,a=uK*vis*(1.-smoothstep(.6,1.,kk))*smoothstep(0.,.04,kk);
 vec3 dv=wp-cam;float d=max(length(dv),.1);dv/=d;
 float sz=uS.x*(.4+1.2*aS.x*aS.x)*(1.+uS.y*kk),w=max(sz,d*uPx*.7);a*=min(1.,sz/w*1.4)*smoothstep(.5,3.,d);
 vec3 o;float vl=length(vel);
 if(uS.z>0.&&land<.5){vec3 ax=vel/max(vl,.01),s=cross(ax,dv);s/=max(length(s),.08);o=s*position.x*w+ax*(position.y*2.-1.)*max(w,vl*uS.z);}
 else o=vec3(viewMatrix[0][0],viewMatrix[1][0],viewMatrix[2][0])*position.x*w+vec3(viewMatrix[0][1],viewMatrix[1][1],viewMatrix[2][1])*(position.y*2.-1.)*w;
 float heat=exp(-age/uS.w)*(.65+.7*h.x),f=pow(max(dot(dv,uSunDir),0.),5.);
 vec3 lit=uCol*(uAmbient*1.3+uSunColor*(.4+f*.9)+uFlash);
 float gl=pow(.5+.5*sin(uTime*(3.+aS.y*7.)+aS.x*90.),30.);lit+=uCol*uSunColor*gl*.9*(1.-uHot)*min(uS.z*30.,1.);
 vC=vec4(applyFog(lit*(1.-uHot*.7),wp,cam)+uHot*lavaCol(heat)*fogT(wp,cam),a);vQ=vec2(position.x,position.y*2.-1.);vR=vec3(aS.xy,kk);
 gl_Position=a<.004?vec4(2.,2.,2.,1.):projectionMatrix*viewMatrix*vec4(wp+o,1.);}`, puff ? /* glsl */`
uniform sampler2D uN2;uniform float uCov;varying vec2 vQ;varying vec4 vC;varying vec3 vR;
void main(){float r2=dot(vQ,vQ);if(r2>1.)discard;vec4 n=texture2D(uN2,vQ*.22+vR.xy);float m=1.-r2,b=smoothstep(.25+.3*vR.z,1.1,m*(.55+n.g*.9+n.r*.35));
 vec3 N=normalize(vec3(vQ+(n.rb-.5)*1.3,sqrt(m)+.15));vec3 S=(viewMatrix*vec4(uSunDir,0.)).xyz;float l=.55+.6*dot(N,S);
 float a=vC.a*b;gl_FragColor=vec4(vC.rgb*max(l,.2)*a,a*uCov);}` : /* glsl */`
uniform float uCov;varying vec2 vQ;varying vec4 vC;varying vec3 vR;
void main(){float s=max(1.-dot(vQ,vQ),0.);float a=vC.a*min(s*1.6,1.);gl_FragColor=vec4(vC.rgb*a,a*uCov);}`,
      { ...(puff ? { uN2: sN2 } : {}), uOrg: V3(), uLean: V3(), uCol: C(), uWind: V3(), uV: V4(10, 20, .3, body.gravity), uL: V4(3, 6, 1e6, 0), uS: V4(.2, 0, .03, 2), uFl: V4(0, 0, 0, -1e6), uT: F(0), uK: F(0), uHot: F(0), uDrag: F(0), uSh: F(0), uPu: F(0), uCov: F(1) }), puff ? 6 : 7);
    },
    // Yumuşak ışıma lekeleri: 8 yuva, tek çizim
    glows() {
      const N = 8, P = [...Array(N)].map(() => new THREE.Vector4()), K = [...Array(N)].map(() => new THREE.Vector4());
      const g = inst(N); for (let i = 0; i < N; i++) g.attributes.aS.setX(i, i);
      const m = mesh(g, mat(/* glsl */`
attribute vec4 aS;uniform vec4 uGP[8],uGC[8];varying vec2 vQ;varying vec3 vC;varying float vF;
void main(){int i=int(aS.x+.5);vec4 p=uGP[i],c=uGC[i];float on=step(1e-4,c.r+c.g+c.b);
 vQ=vec2(position.x,position.y*2.-1.);vF=c.w;vC=c.rgb*mix(1.,fogT(p.xyz,cameraPosition),.85);
 vec4 v=viewMatrix*vec4(p.xyz,1.);v.xy+=vQ*p.w;gl_Position=on<.5?vec4(2.,2.,2.,1.):projectionMatrix*v;}`, /* glsl */`
varying vec2 vQ;varying vec3 vC;varying float vF;
void main(){float r=length(vQ);if(r>1.)discard;float g=(1.-r)*(1.-r);float s=mix(g*g,g*g*.35+.02*g/(r*r*12.+.02),vF);
 gl_FragColor=vec4(vC*(s+(hash12(gl_FragCoord.xy)-.5)*.0012),0.);}`, { uGP: { value: P }, uGC: { value: K } }), 9);
      m.set = (i, x, y, z, size, r, g, b, f = 0) => { P[i].set(x, y, z, size); K[i].set(r, g, b, f); m.visible = K.some((k) => k.x + k.y + k.z > 1e-4); };
      m.off = (i) => m.set(i, 0, 0, 0, 1, 0, 0, 0);
      return m;
    },
    // Dallı yıldırım; geometri çakış başına bir kez kurulur
    bolt() {
      const MAX = 460, g = new THREE.BufferGeometry(), pos = new Float32Array(MAX * 12), dir = new Float32Array(MAX * 12), a = new Float32Array(MAX * 16), ix = [];
      for (let i = 0; i < MAX; i++) { const v = i * 4; ix.push(v, v + 1, v + 2, v + 2, v + 1, v + 3); for (let k = 0; k < 4; k++) { a[(v + k) * 4] = k & 1 ? 1 : -1; } }
      g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('aD', new THREE.BufferAttribute(dir, 3)); g.setAttribute('aI', new THREE.BufferAttribute(a, 4)); g.setIndex(ix);
      const m = mesh(g, mat(/* glsl */`
attribute vec3 aD;attribute vec4 aI;uniform float uPx,uRev;varying vec3 vI;varying float vB;
void main(){vec3 v=position-cameraPosition;float d=length(v);vec3 s=cross(aD,v/d);s/=max(length(s),.1);float w=max(aI.y*7.,d*uPx*(2.+3.5*aI.z));
 vI=vec3(aI.x,aI.z,d*uPx/w);vB=aI.z*step(aI.w,uRev)*mix(1.,fogT(position,cameraPosition),.75);gl_Position=projectionMatrix*viewMatrix*vec4(position+s*aI.x*w,1.);}`, /* glsl */`
uniform float uK;uniform vec3 uCol;varying vec3 vI;varying float vB;
void main(){float x=abs(vI.x);float core=1.-smoothstep(0.,max(.13,vI.z*1.2)+.05,x),gl=(1.-x)*(1.-x);
 gl_FragColor=vec4((vec3(1.,1.,1.1)*core*22.*vI.y+uCol*gl*2.2)*vB*uK,0.);}`, { uK: F(0), uRev: F(2), uCol: C(.55, .65, 1) }), 9);
      let n; const A = new THREE.Vector3(), B = new THREE.Vector3(), D1 = new THREE.Vector3();
      const D2 = new THREE.Vector3(), tan = (p, i, o) => { const a = p[Math.max(0, i - 1)], b = p[Math.min(p.length - 1, i + 1)]; return o.set(b[0] - a[0], b[1] - a[1], b[2] - a[2]).normalize(); };
      const seg = (w, b, o) => { if (n >= MAX) return; for (let k = 0; k < 4; k++) { const v = n * 4 + k, q = k < 2 ? A : B, D = k < 2 ? D1 : D2; pos[v * 3] = q.x; pos[v * 3 + 1] = q.y; pos[v * 3 + 2] = q.z; dir[v * 3] = D.x; dir[v * 3 + 1] = D.y; dir[v * 3 + 2] = D.z; a[v * 4 + 1] = w; a[v * 4 + 2] = b; a[v * 4 + 3] = o; } n++; };
      const path = (x0, y0, z0, x1, y1, z1, lev, rough) => { let p = [[x0, y0, z0], [x1, y1, z1]], r = rough; for (let l = 0; l < lev; l++) { const q = [p[0]]; for (let i = 1; i < p.length; i++) { const u = p[i - 1], v = p[i]; q.push([(u[0] + v[0]) / 2 + (rnd() - .5) * r, (u[1] + v[1]) / 2 + (rnd() - .5) * r * .55, (u[2] + v[2]) / 2 + (rnd() - .5) * r], v); } p = q; r *= .54; } return p; };
      m.build = (x0, y0, z0, x1, y1, z1, w = 1.2, nb = 9, wild = .28) => {
        n = 0; const L = Math.hypot(x1 - x0, y1 - y0, z1 - z0);
        const draw = (p, W, br, o0, o1) => { for (let i = 1; i < p.length; i++) { const k = i / p.length; A.set(...p[i - 1]); B.set(...p[i]); tan(p, i - 1, D1); tan(p, i, D2); seg(W * (br < 1 ? 1 - k * .75 : 1), br * (br < 1 ? 1 - k * .8 : 1), o0 + (o1 - o0) * k); } };
        const main = path(x0, y0, z0, x1, y1, z1, 6, L * wild); draw(main, w, 1, 0, 1);
        for (let i = 0; i < nb; i++) {
          const k = .08 + .8 * rnd(), s = main[Math.floor(k * 64)], an = rnd() * 6.28, l = L * (.12 + .3 * rnd()) * (1.1 - k * .5), dn = (y1 - y0) / L;
          const e = [s[0] + Math.cos(an) * l * .8, s[1] + dn * l * (.35 + .6 * rnd()), s[2] + Math.sin(an) * l * .8], b = path(...s, ...e, 4, l * .34); draw(b, w * .45, .42, k, 1.);
          if (rnd() < .7) { const q = b[5 + Math.floor(rnd() * 6)], l2 = l * .45, a2 = an + (rnd() - .5) * 2.4; draw(path(...q, q[0] + Math.cos(a2) * l2, q[1] + dn * l2 * .6, q[2] + Math.sin(a2) * l2, 3, l2 * .3), w * .28, .22, k, 1.); }
        }
        g.setDrawRange(0, n * 6); ['position', 'aD', 'aI'].forEach((k) => g.attributes[k].needsUpdate = true);
      };
      return m;
    },
    // Göktaşı izleri
    meteors(N = 22) {
      const g = inst(N, 1), mk = (n) => { const b = new THREE.InstancedBufferAttribute(new Float32Array(N * n), n); return b; };
      g.setAttribute('aP', mk(3)); g.setAttribute('aV', mk(3)); g.setAttribute('aT', mk(4)); g.instanceCount = 0;
      const m = mesh(g, mat(/* glsl */`
attribute vec4 aS,aT;attribute vec3 aP,aV;uniform float uT,uPx;varying vec2 vQ;varying vec3 vK;
void main(){float t=uT-aT.x,on=step(0.,t)*step(t,aT.y+2.8),k=clamp(t/aT.y,0.,1.),sp=length(aV);vec3 ax=aV/sp;
 vec3 hd=aP+aV*aT.y*k;float L=min(sp*k*aT.y,sp*mix(.5,.9,aS.x))+aT.z*4.;
 vec3 wp=hd-ax*L*(1.-position.y)+ax*aT.z*2.*position.y,v=wp-cameraPosition;float d=length(v);vec3 s=cross(ax,v/d);s/=max(length(s),.1);
 float w=max(aT.z*(.5+position.y),d*uPx*2.2);wp+=s*position.x*w;
 float f=1.+.35*sin(t*47.+aS.x*20.)*sin(t*31.);vK=vec3(aT.w*f*smoothstep(0.,.12,k),t>aT.y?exp(-(t-aT.y)*2.2):1.,t>aT.y?0.:1.);vQ=vec2(position.x,position.y);
 gl_Position=on<.5?vec4(2.,2.,2.,1.):projectionMatrix*viewMatrix*vec4(wp,1.);}`, /* glsl */`
varying vec2 vQ;varying vec3 vK;
void main(){float x=abs(vQ.x),y=vQ.y;float w=mix(.15,1.,y*y);float tr=pow(max(y,0.),2.2)*max(1.-x/w,0.);tr*=tr*.9+.1;
 vec2 h=vec2(vQ.x,(y-.965)*22.);float hd=exp(-dot(h,h)*4.)*vK.z;
 vec3 c=mix(vec3(1.,.42,.12),vec3(.55,1.,.8),smoothstep(.55,.95,y))*tr*5.+vec3(1.,.95,.85)*hd*26.+vec3(1.,.9,.7)*tr*tr*8.*vK.z;
 gl_FragColor=vec4(c*vK.x*vK.y*step(y,.9995),0.);}`, { uT: F(0) }), 9);
      m.put = (i, px, py, pz, vx, vy, vz, t0, dur, w, b) => { g.attributes.aP.setXYZ(i, px, py, pz); g.attributes.aV.setXYZ(i, vx, vy, vz); g.attributes.aT.setXYZW(i, t0, dur, w, b); };
      m.commit = (n) => { g.instanceCount = n; ['aP', 'aV', 'aT'].forEach((k) => g.attributes[k].needsUpdate = true); };
      return m;
    },
    // Araziye oturan çıkartma. uM 0: krater, 1: lav ışığı, 2: kırağı
    decal() {
      need2(); const S = 30, g = new THREE.PlaneGeometry(2, 2, S, S); g.rotateX(-Math.PI / 2); const p = g.attributes.position, b = p.array.slice();
      const m = mesh(g, mat(/* glsl */`
varying vec3 vW;varying vec2 vQ;void main(){vW=position;vQ=uv*2.-1.;gl_Position=projectionMatrix*viewMatrix*vec4(position,1.);}`, /* glsl */`
uniform sampler2D uN2;uniform float uM,uK,uCr,uHeat,uFl;uniform vec3 uCol,uGlow;varying vec3 vW;varying vec2 vQ;
void main(){float r=length(vQ);if(r>1.)discard;vec4 n=texture2D(uN2,vQ*.9),n2=texture2D(uN2,vQ*3.1);vec3 c=vec3(0.),e=vec3(0.);float a=0.;
 if(uM<.5){float x=r/uCr;vec2 q=vQ/max(r,1e-3);float an=texture2D(uN2,q*.23+.5).r,ray=smoothstep(.46,.75,an+n2.b*.25)*(1.-smoothstep(.25,1.,r+an*.3));
  float h=x<1.25?(x<1.?(x-.55)*1.7:(1.25-x)*-2.4):0.;vec3 N=normalize(vec3(-q.x*h+(n2.b-.5)*.5,1.,-q.y*h+(n2.a-.5)*.5));
  float bl=1.-smoothstep(1.1,3.4,x+n.r*1.6);a=max((1.-smoothstep(1.15,1.4,x+n2.r*.2)),max(bl*.75,ray*.6));
  vec3 al=uCol*mix(.55,1.25,smoothstep(.2,1.6,x))*(.7+.6*n2.b);al=mix(al,uCol*1.5,ray*step(1.3,x));
  c=al*(uAmbient+uSunColor*max(dot(N,uSunDir),0.)*.5);e=lavaCol(uHeat*(1.15-x*.75)*(.5+n2.a*.9))*uHeat*(1.-smoothstep(.75,1.15,x));e+=uGlow*uFl*exp(-r*5.)*3.;}
 else if(uM<1.5){e=uGlow*uFl*pow(1.-r,2.5)*(.6+.8*n.r);}
 else{a=smoothstep(.35,.75,n.r*.7+n2.b*.4+.55-r)*.8;float sp=pow(n2.a*texture2D(uN2,vQ*17.).a*1.35,6.);c=uCol*(uAmbient*1.3+uSunColor*.32*max(uSunDir.y+.15,0.))+uSunColor*sp*.8;}
 a*=uK*(1.-smoothstep(.85,1.,r));gl_FragColor=vec4(applyFog(c,vW,cameraPosition)*a+e*uK*fogT(vW,cameraPosition),a);}`,
      { uN2: sN2, uM: F(0), uK: F(0), uCr: F(.16), uHeat: F(0), uFl: F(0), uCol: C(.4, .4, .4), uGlow: C(1, .8, .5) }, { polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -8 }), 4);
      m.place = (x, z, R, lift = .12) => { for (let i = 0; i < p.count; i++) { const X = x + b[i * 3] * R, Z = z + b[i * 3 + 2] * R; p.setXYZ(i, X, hAt(X, Z) + lift, Z); } p.needsUpdate = true; };
      return m;
    },
    // Kutup ışığı perdeleri
    aurora() {
      need2(); const nC = [4, 6, 8][detail], X = [120, 180, 240][detail], g = new THREE.InstancedBufferGeometry(), pl = new THREE.PlaneGeometry(1, 1, X, 5);
      g.index = pl.index; g.setAttribute('position', pl.attributes.position); g.setAttribute('uv', pl.attributes.uv);
      const s = new Float32Array(nC * 4); for (let i = 0; i < nC; i++) { s[i * 4] = i >> 1; s[i * 4 + 1] = i & 1; s[i * 4 + 2] = rnd(); s[i * 4 + 3] = rnd(); }
      g.setAttribute('aS', new THREE.InstancedBufferAttribute(s, 4)); g.instanceCount = nC;
      return mesh(g, mat(/* glsl */`
attribute vec4 aS;uniform float uYaw;varying vec2 vU;varying float vL,vD,vG;
void main(){float u=uv.x*2.-1.,i=aS.x,t=uTime*.055,s=i*3.7+1.3;
 float x=u*(6200.+i*500.);
 float z=-1500.-i*1050.+sin(u*3.1+t*1.3+s)*620.+sin(u*7.3-t*2.1+s*2.)*260.+sin(u*17.+t*3.7+s)*90.+(vnoise(vec2(u*9.+s,t*2.))-.5)*420.;
 z+=aS.y*(46.+30.*sin(u*11.+t));x+=sin(u*13.+t*2.+s)*190.+aS.y*25.;
 float H=1500.+500.*vnoise(vec2(u*5.+s,t*1.5+9.));float y=430.+i*300.+170.*sin(u*4.+t+s)+uv.y*H;
 vec3 p=vec3(x,y,z);p.x+=uv.y*260.;float c=cos(uYaw),n=sin(uYaw);p.xz=vec2(c*p.x+n*p.z,-n*p.x+c*p.z);p.xz+=cameraPosition.xz;
 vU=vec2(u*(6.+i),uv.y);vL=s+aS.y*.37;vD=(1.-smoothstep(.7,1.,abs(u)))*(1.-aS.y*.45);vG=u;
 gl_Position=projectionMatrix*viewMatrix*vec4(p,1.);}`, /* glsl */`
uniform sampler2D uN2;uniform float uK;uniform vec3 uCA,uCB,uCC;varying vec2 vU;varying float vL,vD,vG;
void main(){float t=uTime,x=vU.x,y=vU.y;
 float big=texture2D(uN2,vec2(x*.045+vL,t*.006+vL)).r,ray=texture2D(uN2,vec2(x*.62-t*.004,vL+t*.006)).r,fin=texture2D(uN2,vec2(x*2.7+t*.01,vL*2.+t*.012)).b;
 float en=smoothstep(.34,.72,big+.12*sin(vG*5.-t*.35+vL));float r=mix(.5,1.,smoothstep(.25,.8,ray*.65+fin*.4));
 float hi=.25+.75*r*ray*1.3;float lo=smoothstep(0.,.08+.1*fin,y-.05*(1.-ray));
 float pr=lo*(exp(-y*4.2/hi)*1.5+.28*exp(-y*2.1))*(1.-smoothstep(.7,1.,y));
 vec3 c=mix(uCA,uCB,smoothstep(.14,.62,y+(1.-r)*.12));c=mix(uCC,c,smoothstep(.0,.075,y));
 gl_FragColor=vec4(c*pr*r*en*vD*uK,0.);}`, { uN2: sN2, uK: F(0), uYaw: F(0), uCA: C(.12, 1, .42), uCB: C(.5, .16, .95), uCC: C(.95, .25, .5) }), -20);
    },
    // Ufuktan gelen dev toz duvarı
    wall() {
      need2(); const g = new THREE.PlaneGeometry(1, 1, [70, 110, 150][detail], [18, 28, 36][detail]);
      return mesh(g, mat(/* glsl */`
uniform sampler2D uN2;uniform vec3 uCtr;uniform vec2 uDir;uniform float uH,uT;varying vec3 vW;varying vec2 vU;varying float vB;
void main(){float u=(uv.x-.5)*2.,y=uv.y;vec2 n=vec2(-uDir.y,uDir.x);float X=u*5200.;
 vec2 q=vec2(X/2600.,y*.42-uT*.006);vec4 a=texture2D(uN2,q),b=texture2D(uN2,q*2.7+vec2(.3,-uT*.012));
 float bl=a.g*.75+b.g*.35;vB=bl;float H=uH*(.72+.5*texture2D(uN2,vec2(X/5200.,.37+uT*.002)).r)*(1.-.35*u*u);
 float back=(y*y*.45-y*.12)*uH;vec2 p=uCtr.xz+n*X-uDir*(back+u*u*2300.)+uDir*(bl-.45)*330.*(1.-y*.4);
 vW=vec3(p.x,uCtr.y-60.+y*(H+60.),p.y);vU=vec2(X/900.,y*uH/900.);gl_Position=projectionMatrix*viewMatrix*vec4(vW,1.);}`, /* glsl */`
uniform sampler2D uN2;uniform float uK,uT;uniform vec3 uCol;varying vec3 vW;varying vec2 vU;varying float vB;
float bil(vec2 p){float r=-uT*.01;vec4 a=texture2D(uN2,p*.21+vec2(0.,r*.5)),w=texture2D(uN2,p*.09+.3),b=texture2D(uN2,p*.62+vec2(.4,r)+(w.rb-.5)*.12),c=texture2D(uN2,p*1.7+vec2(.1,r*2.)+(a.rb-.5)*.1),d=texture2D(uN2,p*5.3+vec2(.6,r*4.));
 return sqrt(a.g)*.52+sqrt(b.g)*.27+sqrt(c.g)*.13+d.g*.06+(w.r-.5)*.35;}
void main(){float y=vU.y/(1100./900.),e=.05;float h=bil(vU),hx=bil(vU+vec2(e,0.)),hy=bil(vU+vec2(0.,e));
 vec3 vd=normalize(vW-cameraPosition),T=normalize(vec3(-vd.z,0.,vd.x)),B=vec3(0.,1.,0.),N=normalize(-vd*.5-T*(hx-h)*9.-B*(hy-h)*9.+B*.22);
 float l=max(dot(N,uSunDir)*.6+.4,0.),ao=smoothstep(.45,.8,h)*.85+.15;
 vec3 c=uCol*(uSunColor*l*.55*ao+uAmbient*(.55+.5*ao)+uFlash*.8)*mix(.5,1.08,smoothstep(0.,.55,y));
 vec3 f=applyFog(c,vW,cameraPosition);c=mix(c,f,.52);
 float a=uK*(1.-smoothstep(.7,.86,y+(.66-h)*1.15))*(smoothstep(20.,220.,length(vW-cameraPosition)));gl_FragColor=vec4(c*a,a);}`,
      { uN2: sN2, uCtr: V3(), uDir: { value: new THREE.Vector2(1, 0) }, uH: F(1100), uT: F(0), uK: F(0), uCol: C() }), 2);
    },
    // Tam ekran savrulan toz perdesi
    veil() {
      need2(); return mesh(new THREE.PlaneGeometry(2, 2), mat(/* glsl */`
varying vec3 vR;void main(){vec4 v=inverse(projectionMatrix)*vec4(position.xy,1.,1.);vR=(vec4(v.xyz/v.w,0.)*viewMatrix).xyz;gl_Position=vec4(position.xy,0.,1.);}`, /* glsl */`
uniform sampler2D uN2;uniform float uK,uOff,uLt;uniform vec2 uDir;uniform vec3 uCol;varying vec3 vR;
void main(){vec3 r=normalize(vR);float a=dot(r.xz,uDir),b=dot(r.xz,vec2(-uDir.y,uDir.x));vec2 p=vec2(atan(b,abs(a)+.15)*.5+uOff*(a>0.?-.05:.05),r.y*.9);
 float n=texture2D(uN2,p*vec2(.6,1.3)+uOff*vec2(.11,.01)).r*.55+texture2D(uN2,vec2(b*.35+uOff*.31,r.y*1.6+a*.2)).b*.3+texture2D(uN2,vec2(b*.14+uOff*.21,r.y*2.9)).r*.25;
 float d=smoothstep(.36,.78,n);float s=pow(max(dot(r,uSunDir),0.),4.);
 vec3 c=uFogColor*(1.-uNight*.94)*mix(vec3(1.),uCol*2.1,.6)*(.95+.9*d+.6*s)+uCol*uLt*(.4+d);
 float k=min(uK*(.18+.5*d+.42*exp(-abs(r.y)*7.)),.95);gl_FragColor=vec4(c*k,k);}`, { uN2: sN2, uK: F(0), uOff: F(0), uLt: F(0), uDir: { value: new THREE.Vector2(1, 0) }, uCol: C() }, { depthTest: false }), 12);
    },
    // Uzak buz fıskiyeleri: eksen çevresinde dönen levhalar
    jets(N = 8) {
      need2(); const g = inst(N, 14); g.setAttribute('aP', new THREE.InstancedBufferAttribute(new Float32Array(N * 4), 4)); g.setAttribute('aL', new THREE.InstancedBufferAttribute(new Float32Array(N * 4), 4));
      const m = mesh(g, mat(/* glsl */`
attribute vec4 aS,aP,aL;uniform float uK;varying vec2 vQ;varying vec3 vL,vW;varying float vS,vN,vWd;
void main(){float y=position.y,k=clamp(uK*(1.+aL.w)-aL.w*(1.-uK),0.,1.);float H=aP.w*(.25+.75*k);vec3 ax=vec3(aL.x,1.,aL.y);vec3 c=aP.xyz+ax*y*H,v=c-cameraPosition;
 vec3 s=normalize(cross(normalize(ax),normalize(v)));float w=aL.z*(.05+.35*y+1.1*y*y);vW=c+s*position.x*w;vQ=vec2(position.x*w,y);vWd=w;vS=aS.x*7.;vN=k*smoothstep(3.,40.,length(v));
 float f=pow(max(dot(normalize(v),uSunDir),0.),4.);vL=uSunColor*(.3+1.6*f)+uAmbient*.6;gl_Position=projectionMatrix*viewMatrix*vec4(vW,1.);}`, /* glsl */`
uniform sampler2D uN2;uniform vec3 uCol;varying vec2 vQ;varying vec3 vL,vW;varying float vS,vN,vWd;
void main(){float x=vQ.x/vWd,y=vQ.y,t=uTime;float n=texture2D(uN2,vec2(x*.28*(1.+y)+vS,y*.9-t*.05)).r,m=texture2D(uN2,vec2(x*.8+vS*2.,y*2.6-t*.13)).b,fi=texture2D(uN2,vec2(x*.55+vS,y*.22-t*.03)).b;
 float p=exp(-x*x*(3.2+5.*(1.-y)))*(1.-x*x);float d=p*(.35+1.2*smoothstep(.35,.75,n*.6+m*.45))*(.6+.8*fi);
 d*=smoothstep(0.,.02,y)*(1.-smoothstep(.35,1.,y))*(1./(1.+y*3.5));float a=clamp(d*vN*1.1,0.,.92);
 gl_FragColor=vec4(applyFog(uCol*vL,vW,cameraPosition)*a,a*.55);}`, { uN2: sN2, uK: F(0), uCol: C() }), 5);
      m.put = (i, x, y, z, H, lx, lz, w, late) => { g.attributes.aP.setXYZW(i, x, y, z, H); g.attributes.aL.setXYZW(i, lx, lz, w, late); g.attributes.aP.needsUpdate = g.attributes.aL.needsUpdate = true; };
      return m;
    },
    // Hortumun yere düşen gölgesi (araziye oturan şerit)
    shadow(S = 14) {
      const g = new THREE.PlaneGeometry(1, 1, 1, S), p = g.attributes.position; p.setUsage(THREE.DynamicDrawUsage);
      const m = mesh(g, mat('varying vec3 vW;varying vec2 vU;void main(){vU=uv;vW=position;gl_Position=projectionMatrix*viewMatrix*vec4(position,1.);}',
        'uniform float uK;varying vec3 vW;varying vec2 vU;void main(){float x=abs(vU.x*2.-1.);float a=(1.-x*x)*(1.-x*x)*smoothstep(0.,.1,vU.y)*(1.-smoothstep(.3,1.,vU.y))*uK*fogT(vW,cameraPosition);gl_FragColor=vec4(0.,0.,0.,a);}', { uK: F(0) }, { polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -8 }), 4);
      m.lay = (x, z, dx, dz, L, w0, w1) => { for (let i = 0; i <= S; i++) { const k = 1 - i / S, w = w0 + (w1 - w0) * k, X = x + dx * L * k, Z = z + dz * L * k; for (let j = 0; j < 2; j++) { const q = j ? w : -w, a = X - dz * q, b = Z + dx * q; p.setXYZ(i * 2 + j, a, hAt(a, b) + .25, b); } } p.needsUpdate = true; };
      return m;
    },
    // Sarsıntıda yamaçtan yuvarlanan taşlar
    rocks(N = [14, 24, 36][detail]) {
      const nr = [], g = new THREE.InstancedBufferGeometry(), b = new THREE.IcosahedronGeometry(1, detail ? 3 : 2), p = b.attributes.position;
      for (let i = 0; i < p.count; i++) { const x = p.getX(i), y = p.getY(i), z = p.getZ(i), q = (a, b, c) => { const L = Math.hypot(a, b, c), X = a / L, Y = b / L, Z = c / L; return .8 + .26 * Math.abs(Math.sin(X * 3.1 + Y * 2.7) * Math.cos(Z * 2.9 + X * 1.7)) + .07 * Math.sin(X * 9 + Z * 7) * Math.sin(Y * 11 + X * 4); }, k = q(x, y, z), e = .05; const gx = (q(x + e, y, z) - k) / e, gy = (q(x, y + e, z) - k) / e, gz = (q(x, y, z + e) - k) / e, a = x - gx * 1.3, c = y - gy * 1.3, f = z - gz * 1.3, L = Math.hypot(a, c, f); nr.push(a / L, c / L, f / L); p.setXYZ(i, x * k, y * k * .82, z * k); }
      g.setAttribute('position', p); g.setAttribute('normal', new THREE.Float32BufferAttribute(nr, 3));
      const s = new Float32Array(N * 4); for (let i = 0; i < s.length; i++) s[i] = rnd(); g.setAttribute('aS', new THREE.InstancedBufferAttribute(s, 4)); g.instanceCount = N;
      return mesh(g, mat(GROUND + /* glsl */`
attribute vec4 aS;uniform vec3 uOrg;uniform vec2 uDn;uniform float uT,uG;varying vec3 vN,vW;varying float vS;
void main(){float t=max(uT-aS.x*2.2,0.),T=4.5+3.*aS.y,k=min(t/T,1.),e=1.-(1.-k)*(1.-k);vec2 n=vec2(-uDn.y,uDn.x);
 vec2 q=uOrg.xz+n*(aS.z-.5)*22.+uDn*(aS.w*5.+e*(14.+16.*aS.y))+n*sin(e*9.+aS.x*20.)*.7;
 float sz=.07+.38*aS.w*aS.w*aS.y+.05,b=abs(sin(t*2.6*sqrt(uG/2.)+aS.z*9.))*(1.-k)*(1.-k)*1.3;float an=e*(26.+20.*aS.x)+aS.z*6.;
 vec3 p=position;float c=cos(an),s=sin(an);vec3 a=vec3(n.x,0.,n.y);p=p*c+cross(a,p)*s+a*dot(a,p)*(1.-c);vec3 m=normal*c+cross(a,normal)*s+a*dot(a,normal)*(1.-c);
 vN=m;vS=aS.y;vW=vec3(q.x,gh(q)+sz*.45+b,q.y)+p*sz*step(.001,uT);gl_Position=projectionMatrix*viewMatrix*vec4(vW,1.);}`, /* glsl */`
uniform vec3 uCol;varying vec3 vN,vW;varying float vS;void main(){vec3 c=uCol*(.6+.7*vS)*(uSunColor*max(dot(normalize(vN),uSunDir),0.)*.45+uAmbient);gl_FragColor=vec4(applyFog(c,vW,cameraPosition),1.);}`,
      { ...G, uOrg: V3(), uDn: { value: new THREE.Vector2(1, 0) }, uT: F(0), uG: F(body.gravity), uCol: C() }, { transparent: false, depthWrite: true, side: THREE.FrontSide }), 0);
    },
    // Kuş sürüsü (yalnız Dünya, gündüz)
    birds(N = [10, 18, 30][detail]) {
      const g = new THREE.InstancedBufferGeometry();
      g.setAttribute('position', new THREE.Float32BufferAttribute([0, 0, .42, 0, 0, -.38, 1, 0, -.12, 0, 0, .42, -1, 0, -.12, 0, 0, -.38, 0, 0, -.3, .13, 0, -.7, -.13, 0, -.7], 3));
      const s = new Float32Array(N * 4); for (let i = 0; i < s.length; i++) s[i] = rnd(); g.setAttribute('aS', new THREE.InstancedBufferAttribute(s, 4)); g.instanceCount = N;
      return mesh(g, mat(/* glsl */`
attribute vec4 aS;uniform float uK;varying vec3 vW;varying float vL;
void main(){float g=floor(aS.w*2.),t=uTime*(.05+.012*g)+g*2.6+aS.x*.22;float R=95.+g*70.;vec3 c=vec3(cos(t)*R,42.+g*24.+9.*sin(t*2.3+aS.y*3.)+aS.y*9.,sin(t)*R*.75);
 c+=vec3(sin(t*7.+aS.z*9.),0.,cos(t*6.+aS.y*9.))*(4.+9.*aS.z);vec3 f=normalize(vec3(-sin(t)*R,3.*cos(t*2.3),cos(t)*R*.75)),r=normalize(cross(f,vec3(0.,1.,0.))),u=cross(r,f);
 float gl=smoothstep(-.2,.5,sin(uTime*.6+aS.x*9.)),fl=sin(uTime*(8.+3.*aS.y)+aS.x*30.)*.75*gl+.18;vec3 p=position*.62;p.y+=abs(position.x)*fl*.62;
 vW=c+r*p.x+u*p.y+f*p.z;vL=.5+.5*fl;gl_Position=uK<.01?vec4(2.,2.,2.,1.):projectionMatrix*viewMatrix*vec4(vW,1.);}`, /* glsl */`
varying vec3 vW;varying float vL;void main(){gl_FragColor=vec4(applyFog(vec3(.035,.032,.03)*(uAmbient*2.+uSunColor*.5*vL),vW,cameraPosition),1.);}`, { uK: F(0) }, { transparent: false, depthWrite: true }), 0);
    },
    // Yanardağ / buz yanardağı konisi: arazinin üstüne CPU'da bir kez oturtulur
    cone(cx, cz, R, H, ice) {
      need2(); const A = [56, 80, 110][detail], K = [16, 24, 32][detail], pos = [], uvs = [], ix = [], vr = .1, r0 = rng(R | 0);
      const ph = [r0() * 6, r0() * 6, r0() * 6]; let vent = -1e9;
      const prof = (k) => k < vr ? H * (.8 + .06 * (k / vr) ** 2) * (ice ? 1.02 : 1) : H * (ice ? Math.pow(1 - (k - vr) / (1 - vr), 1.35) : Math.pow(1 - (k - vr) / (1 - vr), 1.9)) * .97;
      const top = Math.max(hAt(cx, cz), hAt(cx + R * .1, cz), hAt(cx - R * .1, cz));
      for (let i = 0; i <= K; i++) for (let j = 0; j <= A; j++) {
        const k = Math.pow(i / K, 1.25), a = j / A * Math.PI * 2, wob = 1 + .1 * Math.sin(a * 3 + ph[0]) + .06 * Math.sin(a * 7 + ph[1]) * k, x = cx + Math.cos(a) * R * k * wob, z = cz + Math.sin(a) * R * k * wob;
        const gul = k > vr ? Math.abs(Math.sin(a * 13 + ph[2] + Math.sin(k * 9) * .7)) * Math.sin(Math.PI * Math.min(1, (k - vr) / (1 - vr))) * H * (ice ? .03 : .075) : 0;
        const rim = k >= vr * .8 && k < vr * 1.7 ? (Math.sin(a * 5 + ph[1]) * .5 + Math.sin(a * 11) * .3) * H * .03 : 0;
        const y = THREE.MathUtils.lerp(top, hAt(x, z), Math.min(1, k * 1.3)) + prof(k) - gul + rim - (i === K ? 8 : 0);
        if (i === 0) vent = y; pos.push(x, y, z); uvs.push(j / A, k);
      }
      for (let i = 0; i < K; i++) for (let j = 0; j < A; j++) { const a = i * (A + 1) + j, b = a + A + 1; ix.push(a, a + 1, b, b, a + 1, b + 1); }
      const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('uv', new THREE.Float32BufferAttribute(uvs, 2)); g.setIndex(ix); g.computeVertexNormals();
      const pal = (body.id === 'io' ? [0x2a1a10, 0xa07a34, 0xf0dca0] : body.surface.palette).map((c) => new THREE.Color(c));
      const m = mesh(g, mat(/* glsl */`
varying vec3 vW,vN;varying vec2 vU;void main(){vW=position;vN=normal;vU=uv;gl_Position=projectionMatrix*viewMatrix*vec4(position,1.);}`, /* glsl */`
uniform sampler2D uN2;uniform vec3 uA,uB,uC2;uniform float uE,uIce,uR,uFl;varying vec3 vW,vN;varying vec2 vU;
void main(){float k=vU.y,a=vU.x*6.28318;vec2 q=vW.xz/uR;vec4 n=texture2D(uN2,q*2.3),m=texture2D(uN2,q*9.),s=texture2D(uN2,vec2(vU.x*9.,k*1.1));
 vec3 N=normalize(vN+vec3(n.r-.5,0.,n.b-.5)*.7+vec3(m.r-.5,0.,m.b-.5)*.55);
 vec3 c=mix(uA,uB,smoothstep(.3,.7,n.r*.6+s.b*.5));c=mix(c,uC2,smoothstep(.55,.8,s.r*.5+m.b*.35+(uIce>.5?.18:0.))*(uIce>.5?.9:.6));c*=.65+.5*m.r;
 c*=uSunColor*max(dot(N,uSunDir),0.)*.34+uAmbient*(.7+.3*N.y)+uFlash*.2;vec3 e=vec3(0.);
 if(uIce<.5){float id=floor(vU.x*11.+.5),w=vU.x*11.+(texture2D(uN2,vec2(k*.9,id*.37)).r-.5)*1.5*smoothstep(.08,.6,k)-id;float on=step(.3,hash11(id+3.)),len=.22+.6*hash11(id+9.);
  float st=(1.-smoothstep(0.,.05+.06*k,abs(w)))*on*(1.-smoothstep(len*.4*(.4+uE),len*(.3+uE*.9),k))*smoothstep(.05,.1,k);
  float fl=texture2D(uN2,vec2(w*3.+id,k*7.-uTime*.03)).r,cr=texture2D(uN2,q*14.).g;
  e+=lavaCol(st*(.35+fl*.75)*(.55+.6*uE)*(1.-.5*cr))*st*(.3+uE)*.8;
  e+=lavaCol(1.05-k*7.+.3*(n.r-.5))*(1.-smoothstep(.07,.105,k))*(.25+uE)*.9;
  e+=vec3(1.,.28,.05)*uE*.55*exp(-k*6.)*(.5+m.r)*uFl;}
 else{float w=smoothstep(.55,.8,s.r+(.35-k)*.5);c=mix(c,uC2*(uSunColor*.3+uAmbient),w*uE*.6);}
 float al=1.-smoothstep(.8,.985,k+(n.r-.5)*.25);gl_FragColor=vec4(applyFog(c,vW,cameraPosition)*al+e*fogT(vW,cameraPosition)*al,al);}`,
      { uN2: sN2, uA: { value: pal[0] }, uB: { value: pal[1] }, uC2: { value: pal[2] }, uE: F(0), uIce: F(ice ? 1 : 0), uR: F(R), uFl: F(1) }, { side: THREE.FrontSide, depthWrite: true }), 1);
      m.vent = new THREE.Vector3(cx, vent, cz); m.R = R; m.H = H; m.ventR = R * vr; m.visible = true; m.frustumCulled = true; g.computeBoundingSphere(); return m;
    },
    dispose() { own.forEach((o) => o.dispose()); gt.dispose(); tex2D?.dispose(); tex3D?.dispose(); },
  };
  return fx;
}
