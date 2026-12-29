import * as THREE from 'three';
import { NOISE, ENV } from '../core/glsl.js';
import { clamp } from '../core/util.js';
import { createHeight, F } from './terrain-height.js';
import { CLIP, SURF, SHADE, DETAIL_FS, HORIZON_FS, MATERIAL } from './terrain-glsl.js';
import { createProps } from './terrain-props.js';
import { createLiquid } from './terrain-liquid.js';

// Yürünebilir sonsuz zemin: iç içe geçmiş toroidal yükseklik katmanları (clipmap) + CDLOD düğümleri.
// Yükseklikler CPU'da hesaplanır, dokuya yüklenir; tek örneklenmiş çizim çağrısıyla 11 km'ye kadar çatlaksız ağ.
const LV = 10, S0 = .5;
const CFG = [{ T: 128, B: 8, march: 14, grow: 1.62 }, { T: 144, B: 9, march: 20, grow: 1.45 }, { T: 192, B: 12, march: 26, grow: 1.35 }];

export function createTerrain(ctx, env, body) {
  const R = ctx.renderer, det = clamp(ctx.quality.detail | 0, 0, 2), { T, B, march, grow } = CFG[det], RAD = T / 2 - 2 * B - 6, H = T / 2, sf = body.surface;
  const raw = createHeight(body), group = new THREE.Group(), trash = [], own = (o) => (trash.push(o), o);
  const airless = !(body.atmo && body.atmo.density > .2) && !(sf.fogDensity > .00025), level = sf.liquid ? sf.liquid.level : -1e4, bio = MATERIAL[sf.biome] || MATERIAL.cratered;
  // ---- veri ----
  const N = T * T, hD = new Float32Array(N * LV), sD = new Uint16Array(N * LV * 4), mA = new Float32Array(N * LV), mB = new Float32Array(N * LV);
  const cx = new Int32Array(LV).fill(1e9), cz = new Int32Array(LV).fill(1e9), lo = new Float32Array(LV), hi = new Float32Array(LV), ok = new Uint8Array(LV);
  const arr = (d, f, t, fl) => { const x = own(new THREE.DataArrayTexture(d, T, T, LV)); x.format = f; x.type = t; x.minFilter = x.magFilter = fl; x.wrapS = x.wrapT = THREE.RepeatWrapping; x.generateMipmaps = false; x.needsUpdate = true; return x; };
  const tH = arr(hD, THREE.RedFormat, THREE.FloatType, THREE.NearestFilter), tS = arr(sD, THREE.RGBAFormat, THREE.HalfFloatType, THREE.LinearFilter);
  const rtQ = own(new THREE.WebGLArrayRenderTarget(T, T, LV, { depthBuffer: false, type: THREE.UnsignedByteType, minFilter: THREE.LinearFilter, magFilter: THREE.LinearFilter, generateMipmaps: false }));
  rtQ.texture.wrapS = rtQ.texture.wrapT = THREE.RepeatWrapping;
  // ---- ayrıntı dokuları (bir kez GPU'da üretilir) ----
  const oS = new THREE.Scene(), oC = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1), oQ = new THREE.Mesh(own(new THREE.PlaneGeometry(2, 2))); oQ.frustumCulled = false; oS.add(oQ);
  const VS = 'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,0.,1.);}';
  const pass = (m, rt, layer = 0) => { const old = R.getRenderTarget(), ac = R.autoClear, sh = R.shadowMap.autoUpdate; R.shadowMap.autoUpdate = false; R.autoClear = false; oQ.material = m; R.setRenderTarget(rt, layer); R.render(oS, oC); R.setRenderTarget(old); R.autoClear = ac; R.shadowMap.autoUpdate = sh; };
  const dm = new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader: DETAIL_FS, uniforms: { kind: { value: 0 } }, depthTest: false, depthWrite: false });
  const detTex = (k) => { const t = own(new THREE.WebGLRenderTarget(512, 512, { type: THREE.HalfFloatType, depthBuffer: false, generateMipmaps: true, minFilter: THREE.LinearMipmapLinearFilter, magFilter: THREE.LinearFilter, wrapS: THREE.RepeatWrapping, wrapT: THREE.RepeatWrapping, anisotropy: det ? 4 : 2 })); dm.uniforms.kind.value = k; pass(dm, t); return t.texture; };
  const tD0 = detTex(0), tD1 = detTex(bio.kind);
  // ---- ortak uniform'lar ----
  const pal = sf.palette.map((c) => new THREE.Color(c)), mid = pal[1], cSky = new THREE.Color(sf.skyTop ?? 0x0a0c12);
  const u = { tH: { value: tH }, tS: { value: tS }, tQ: { value: rtQ.texture }, tD0: { value: tD0 }, tD1: { value: tD1 }, uCtr: { value: new THREE.Vector2() }, uMinL: { value: 0 }, uCaster: { value: new THREE.Vector4(0, -1e4, 0, .5) },
    uBounce: { value: mid.clone().multiplyScalar(airless ? .035 : .07) }, uSky: { value: new THREE.Color(airless ? 0x0b0d12 : 0x000000).multiplyScalar(airless ? .8 : 0) },
    uP0: { value: pal[0] }, uP1: { value: pal[1] }, uP2: { value: pal[2] }, uLiq: { value: level }, uSkyTop: { value: cSky }, uWind: { value: new THREE.Vector2(env.wind.x, env.wind.z) } };
  const clr = Array.from({ length: 24 }, () => new THREE.Vector4(0, 0, -1, 0)); let clrRef = null;
  Object.assign(u, { uClr: { value: clr }, uLmp: { value: new THREE.Vector4(0, 0, 0, 0) }, uLmd: { value: new THREE.Vector4(0, 0, -1, .9) }, uLmc: { value: new THREE.Color(1, 1, 1) } });
  const defs = `#define LAMPK 1.1\n#define TEX ${T}\n#define LV ${LV}\n#define S0 ${S0.toFixed(3)}\n#define RAD ${RAD.toFixed(1)}\n#define MOR0 ${(RAD / 2 + B + 1).toFixed(1)}\n#define DET ${det}\n#define DAMP ${airless ? '.5' : bio.kind === 4 ? '.36' : '.6'}\n${airless ? '#define AIRLESS\n' : ''}#define ${body.id.toUpperCase()}\n#define BIO_${sf.biome.toUpperCase()}\n${sf.liquid ? `#define LIQ_${sf.liquid.kind.toUpperCase()}\n` : ''}`;
  const DET = /* glsl */`uniform sampler2D tD0,tD1;uniform vec3 uP0,uP1,uP2;uniform float uLiq;
    vec4 dtl(sampler2D t,vec2 p,float w){float c=cos(w*2.3),s=sin(w*2.3);vec4 v=texture2D(t,vec2(c*p.x-s*p.y,s*p.x+c*p.y)/w+w*.37);v.yz=vec2(c*v.y+s*v.z,-s*v.y+c*v.z);return v;}
    #define D0(w) dtl(tD0,p.xz,w)
    #define D1(w) dtl(tD1,p.xz,w)
    vec3 G(vec4 v){return vec3(v.y,0.,v.z);}
    float strata(vec3 p,float f,float w){float q=p.y*f+w*.8*(vnoise(p.xz*.006)-.5)*2.+(p.x*.0007+p.z*.0004)*f*20.,a=clamp(1.-fwidth(p.y*f)*1.3,0.,1.),i=floor(q),x=fract(q);x=smoothstep(.32,.68,x);q=q*2.7+3.;float j=floor(q),y=smoothstep(.3,.7,fract(q));return mix(.5,mix(hash11(i),hash11(i+1.),x)*.65+mix(hash11(j+40.),hash11(j+41.),y)*.35,a);}`;
  const LG = '\n#include <common>\n#include <packing>\n', SUNP = /* glsl */`
    #include <shadowmap_pars_fragment>
    float sunMap(float d){
    #if defined(USE_SHADOWMAP) && NUM_DIR_LIGHT_SHADOWS > 0
     if(d<130.){DirectionalLightShadow s=directionalLightShadows[0];return mix(getShadow(directionalShadowMap[0],s.shadowMapSize,s.shadowIntensity,s.shadowBias,s.shadowRadius,vDirectionalShadowCoord[0]),1.,smoothstep(60.,130.,d));}
    #endif
    return 1.;}`;
  const SUNV = 'vec4 worldPosition=vec4(W,1.);vec3 transformedNormal=normalize((viewMatrix*vec4(WN,0.)).xyz);\n#include <shadowmap_vertex>\n';
  const kit = { crack: () => (bio.kind === 2 ? tD1 : detTex(2)), ctx, env, body, det, airless, level, raw, F, u, own, group, NOISE, ENV, CLIP, SURF, SHADE, DET, LG, SUNP, SUNV, defs,
    uni: (x) => Object.assign(THREE.UniformsUtils.clone(THREE.UniformsLib.lights), env.u, u, x),
    mat(vs, fs, o = {}) { const { uniforms, defines = '', ...r } = o; return own(new THREE.ShaderMaterial({ vertexShader: defs + defines + vs, fragmentShader: defs + defines + fs, uniforms: kit.uni(uniforms), lights: true, ...r })); } };

  // ---- CDLOD ağı ----
  const MAXN = 1400, geo = own(new THREE.InstancedBufferGeometry()), pv = [], ix = [];
  for (let j = 0; j <= B; j++) for (let i = 0; i <= B; i++) pv.push(i, 0, j);
  for (let j = 0; j < B; j++) for (let i = 0; i < B; i++) { const a = j * (B + 1) + i, b = a + 1, c = a + B + 1, d = c + 1; ix.push(a, c, d, a, d, b); }
  geo.setAttribute('position', new THREE.Float32BufferAttribute(pv, 3)); geo.setIndex(ix);
  const nA = new Float32Array(MAXN * 3), nAt = new THREE.InstancedBufferAttribute(nA, 3); nAt.setUsage(THREE.DynamicDrawUsage); geo.setAttribute('aN', nAt); geo.instanceCount = 0;
  const m = kit.mat(/* glsl */`${LG}${CLIP}
    attribute vec3 aN;varying vec3 vW;varying float vH,vK;flat varying int vL;
    #include <shadowmap_pars_vertex>
    void main(){int l=int(aN.z);float s=lvS(l);ivec2 i=ivec2(aN.xy)+ivec2(position.xz);vec2 w=vec2(i)*s;float d=max(abs(w.x-uCtr.x),abs(w.y-uCtr.y));
     float k=l==LV-1?0.:clamp((d/s-MOR0)/(RAD-MOR0),0.,1.),h=hTex(l,i);
     if(k>0.){ivec2 c=ivec2(floor(vec2(i)*.5)),f=i-2*c;h=mix(h,.5*(hTex(l+1,c)+hTex(l+1,c+f)),k);}
     vH=h;vK=k;vL=l;float y=h+bend(w);
     #if defined(LIQ_WATER)||defined(LIQ_METHANE)||defined(LIQ_LAVA)
      if(h<LIQY)y-=length(w-uCtr)*.012*clamp(LIQY-h,0.,1.);
     #endif
     vec3 W=vec3(w.x,y,w.y),WN=vec3(0,1,0);vW=W;${SUNV}gl_Position=projectionMatrix*viewMatrix*vec4(W,1.);}`, /* glsl */`${LG}${NOISE}${ENV}${CLIP}${SURF}${SHADE}${DET}${SUNP}
    varying vec3 vW;varying float vH,vK;flat varying int vL;
    void lavaGlow(float h,vec4 b,inout vec3 em){float g=exp(-max(h,0.)*.5);em+=vec3(2.6,.34,.02)*g*(.35+b.a)*(.8+.2*sin(uTime*.7+b.r*30.));}
    void main(){
     vec3 p=vec3(vW.x,vH,vW.z),V=cameraPosition-vW;float dist=length(V);V/=max(dist,1e-3);
     vec4 S=surfAt(p.xz,vL,vK),Q=shadAt(p.xz,vL,vK);
     float ny=sqrt(max(1.-dot(S.xy,S.xy),.02)),slope=1.-ny;vec3 Ng=vec3(S.x,ny,S.y);
     float fadeN=1.-smoothstep(150.,900.,dist);
     vec3 alb=vec3(.3),gr=vec3(0.),em=vec3(0.);float ro=1.,sp=.02,spk=0.,tr=0.;
     {${bio.glsl}}
     // dik yamaçlarda yandan izdüşüm: yatay gerilmeyi gizler
     float cw=smoothstep(.16,.42,slope);if(cw>0.){vec2 t=normalize(vec2(-Ng.z,Ng.x)+1e-4);bool xf=abs(Ng.x)>abs(Ng.z);vec2 q=xf?p.zy:p.xy,dx=dFdx(q),dy=dFdy(q);
      vec4 a1=textureGrad(tD0,q/31.,dx/31.,dy/31.),a2=textureGrad(tD0,q.yx/7.+.3,dx.yx/7.,dy.yx/7.),a3=textureGrad(tD0,q/170.+.6,dx/170.,dy/170.);
      vec2 g=a1.yz*.8+a2.zy*.5+a3.yz*.55;gr=mix(gr,gr*.45+(xf?vec3(0,g.y,g.x):vec3(g.x,g.y,0)),cw);alb*=mix(1.,.62+.45*a1.a+.35*a2.a+.25*a3.a,cw*.9);}
     vec3 N=normalize(Ng-gr*DAMP);
     float cav=clamp(1.+(.5-Q.z)*1.1,.55,1.25),ao=Q.y*Q.y*cav;alb*=mix(1.,cav,.35);
     float sh=Q.x*casterShadow(vW);if(sh>.01)sh*=sunMap(dist);
     alb=clamp(alb,0.,.95);
     vec3 col=shade(alb,N,V,sh,ao,ro,sp);
     if(tr>0.)col+=alb*uSunColor*sh*tr*.35*pow(max(dot(-V,uSunDir),0.),3.);
     if(spk>0.&&dist<34.){vec2 c=floor(p.xz*75.);vec3 r=hash33(vec3(c,3.))-.5;vec3 hv=normalize(uSunDir+V+1e-4);float g=smoothstep(.988,.9995,dot(normalize(N+r*1.3),hv));col+=uSunColor*g*sh*spk*3.*(1.-smoothstep(8.,34.,dist));}
     col+=alb*lampLight(vW,N)*ao+em;
     gl_FragColor=vec4(applyFog(col,vW,cameraPosition),1.);
    }`, { defines: `#define LIQY ${level.toFixed(2)}\n` });
  const mesh = new THREE.Mesh(geo, m); mesh.frustumCulled = false; mesh.receiveShadow = true; group.add(mesh);
  // ---- gölge/AO geçişi ----
  const hz = own(new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader: `${defs}#define SSTEP ${march}\n#define SGROW ${grow.toFixed(2)}\n${CLIP}${HORIZON_FS}`, depthTest: false, depthWrite: false, uniforms: { tH: u.tH, uCtr: u.uCtr, uMinL: u.uMinL, uL: { value: 0 }, uO: { value: new THREE.Vector2() }, uSun: env.u.uSunDir, uPen: { value: +bio.pen } } }));
  const horizon = (l) => { hz.uniforms.uL.value = l; hz.uniforms.uO.value.set(cx[l] - H, cz[l] - H); pass(hz, rtQ, l); };

  // ---- katman güncelleme ----
  const mod = (a) => { a %= T; return a < 0 ? a + T : a; }, half = THREE.DataUtils.toHalfFloat;
  function fill(l, x0, x1, z0, z1) {
    const s = S0 * (1 << l), o = l * N;
    for (let z = z0; z < z1; z++) { const row = o + mod(z) * T; for (let x = x0; x < x1; x++) { const i = row + mod(x); hD[i] = raw(x * s, z * s, l ? s : 0); mA[i] = F.a; mB[i] = F.b; } }
  }
  function derive(l, x0, x1, z0, z1) {
    const s2 = S0 * (1 << l) * 2, o = l * N;
    for (let z = z0; z < z1; z++) { const r = o + mod(z) * T, ru = o + mod(z - 1) * T, rd = o + mod(z + 1) * T;
      for (let x = x0; x < x1; x++) { const mx = mod(x), i = r + mx, gx = (hD[r + mod(x + 1)] - hD[r + mod(x - 1)]) / s2, gz = (hD[rd + mx] - hD[ru + mx]) / s2, q = 1 / Math.sqrt(1 + gx * gx + gz * gz), j = i * 4; sD[j] = half(-gx * q); sD[j + 1] = half(-gz * q); sD[j + 2] = half(mA[i]); sD[j + 3] = half(mB[i]); } }
  }
  function recenter(l, X, Z) {
    const dx = X - cx[l], dz = Z - cz[l], x0 = X - H, z0 = Z - H, x1 = X + H, z1 = Z + H;
    if (!ok[l] || Math.abs(dx) >= T || Math.abs(dz) >= T) { fill(l, x0, x1, z0, z1); derive(l, x0, x1, z0, z1); }
    else {
      if (dx) { const a = dx > 0 ? x1 - dx : x0, b = dx > 0 ? x1 : x0 - dx; fill(l, a, b, z0, z1); }
      if (dz) { const a = dz > 0 ? z1 - dz : z0, b = dz > 0 ? z1 : z0 - dz; fill(l, x0, x1, a, b); }
      if (dx) derive(l, Math.max(x0, (dx > 0 ? x1 - dx : x0) - 2), Math.min(x1, (dx > 0 ? x1 : x0 - dx) + 2), z0, z1);
      if (dz) derive(l, x0, x1, Math.max(z0, (dz > 0 ? z1 - dz : z0) - 2), Math.min(z1, (dz > 0 ? z1 : z0 - dz) + 2));
    }
    cx[l] = X; cz[l] = Z; ok[l] = 1;
    let a = 1e9, b = -1e9; for (let i = l * N, e = i + N; i < e; i += 3) { const h = hD[i]; if (h < a) a = h; if (h > b) b = h; } lo[l] = a - 4 - (1 << l) * .5; hi[l] = b + 4 + (1 << l) * .5;
    tH.addLayerUpdate(l); tS.addLayerUpdate(l); tH.needsUpdate = tS.needsUpdate = true;
  }
  let rr = 0, lastSun = new THREE.Vector3(9, 9, 9), first = true, minL = 0, todo = 0;
  const dirty = new Uint8Array(LV);
  function refresh(px, pz, budget) {
    u.uCtr.value.set(px, pz); const t0 = performance.now(); let done = 0;
    for (let l = LV - 1; l >= 0; l--) {
      const s = S0 * (1 << l), gx = Math.round(px / s / 2) * 2, gz = Math.round(pz / s / 2) * 2;
      if (ok[l] && Math.abs(gx - cx[l]) < 4 && Math.abs(gz - cz[l]) < 4) continue;
      if (done && performance.now() - t0 > budget) continue;
      recenter(l, gx, gz); dirty[l] = 1; done++;
    }
    minL = 0; for (let l = 0; l < LV; l++) { const s = S0 * (1 << l); if (!ok[l] || Math.abs(px / s - cx[l]) > 5.5 || Math.abs(pz / s - cz[l]) > 5.5) minL = l + 1; }
    if (minL >= LV) minL = LV - 1; u.uMinL.value = minL;
    if (first) { for (let l = 0; l < LV; l++) horizon(l); dirty.fill(0); todo = 0; first = false; lastSun.copy(env.u.uSunDir.value); return; }
    if (lastSun.distanceToSquared(env.u.uSunDir.value) > 1e-6) { lastSun.copy(env.u.uSunDir.value); todo = LV; }
    let n = 0; for (let l = 0; l < LV && n < 2; l++) if (dirty[l]) { horizon(l); dirty[l] = 0; n++; }
    if (!n && todo > 0) { horizon(rr); rr = (rr + 1) % LV; todo--; }
  }

  // ---- düğüm seçimi (çizimden hemen önce, gerçek kamerayla) ----
  const fr = new THREE.Frustum(), pm = new THREE.Matrix4(), box = new THREE.Box3(); let cnt = 0;
  const drop = (d) => { const x = d - 900; return x > 0 ? x * x * 1.1e-6 : 0; };
  function node(l, x, z) { // x,z: düğüm köşesi (düzey birimi)
    const s = S0 * (1 << l), w = B * s, ax = x * s, az = z * s, X = u.uCtr.value.x, Z = u.uCtr.value.y;
    const dx = Math.max(ax - X, X - ax - w, 0), dz = Math.max(az - Z, Z - az - w, 0), d = Math.max(dx, dz); if (d > 11700) return;
    const dr = drop(d * 1.42 + w * 1.5); box.min.set(ax, lo[l] - dr - (d > 7000 ? 1700 : 0) - (level > -9e3 ? (d + w) * .02 : 0), az); box.max.set(ax + w, hi[l], az + w); if (!fr.intersectsBox(box)) return;
    if (l > minL && d < RAD * s * .5) { const a = x * 2, b = z * 2; node(l - 1, a, b); node(l - 1, a + B, b); node(l - 1, a, b + B); node(l - 1, a + B, b + B); return; }
    if (cnt < MAXN) { const i = cnt++ * 3; nA[i] = x; nA[i + 1] = z; nA[i + 2] = l; }
  }
  function select(cam) {
    cam.updateMatrixWorld(); pm.multiplyMatrices(cam.projectionMatrix, cam.matrixWorldInverse); fr.setFromProjectionMatrix(pm); cnt = 0;
    const s = S0 * (1 << (LV - 1)), w = B * s, X = Math.floor(u.uCtr.value.x / w), Z = Math.floor(u.uCtr.value.y / w), K = Math.ceil(11700 / w);
    // yakından uzağa: erken derinlik elemesi
    for (let r = 0; r <= K; r++) for (let j = -r; j <= r; j++) for (let i = -r; i <= r; i++) if (Math.max(Math.abs(i), Math.abs(j)) === r) node(LV - 1, (X + i) * B, (Z + j) * B);
    geo.instanceCount = cnt; nAt.clearUpdateRanges(); nAt.addUpdateRange(0, cnt * 3); nAt.needsUpdate = true;
  }
  const umw = group.updateMatrixWorld; group.updateMatrixWorld = function (f) { umw.call(this, f); select(ctx.camera); };

  // ---- fizik ----
  const c0 = (RAD / 2 + B) * S0;
  function heightAt(x, z) {
    if (minL === 0 && Math.abs(x - u.uCtr.value.x) < c0 && Math.abs(z - u.uCtr.value.y) < c0) {
      const X = x / S0, Z = z / S0, i = Math.floor(X), j = Math.floor(Z), f = X - i, g = Z - j, i0 = mod(i), i1 = mod(i + 1), j0 = mod(j) * T, j1 = mod(j + 1) * T, a = hD[j0 + i0], d = hD[j1 + i1];
      if (f > g) { const b = hD[j0 + i1]; return a + (b - a) * f + (d - b) * g; } const c = hD[j1 + i0]; return a + (c - a) * g + (d - c) * f;
    }
    return raw(x, z, 0);
  }
  const normalAt = (x, z, o) => { const e = .45, gx = heightAt(x + e, z) - heightAt(x - e, z), gz = heightAt(x, z + e) - heightAt(x, z - e); return o.set(-gx, 2 * e, -gz).normalize(); };
  const liquidAt = (x, z) => (sf.liquid && heightAt(x, z) < level ? level : null);

  refresh(0, 0, 1e9);
  const props = createProps(kit, heightAt), liquid = sf.liquid ? createLiquid(kit, sf.liquid) : null; dm.dispose();
  return {
    group, heightAt, normalAt, liquidAt,
    setShadowCaster(p, r = .55) { u.uCaster.value.set(p.x, p.y, p.z, r); },
    // büyük kayalardan dışarı iter (isteğe bağlı fizik); dokunuldu mu döndürür
    collide: props.collide, uniforms: u,
    update(dt, t, p) { if (p) refresh(p.x, p.z, minL > 1 ? 9 : 3); u.uWind.value.set(env.wind.x, env.wind.z);
      // yer imlerinin açıklıkları (sonradan gelir) ve kask/araç feneri
      if (env.clear && env.clear !== clrRef) { clrRef = env.clear; clr.forEach((v, i) => { const c = clrRef[i]; c ? v.set(c.x, c.z, c.r, 0) : v.set(0, 0, -1, 0); }); }
      const L = env.lamp; if (L && L.pos) { u.uLmp.value.set(L.pos.x, L.pos.y, L.pos.z, L.intensity || 0); u.uLmd.value.set(L.dir.x, L.dir.y, L.dir.z, Math.min(L.cos ?? .9, .995)); if (L.color) u.uLmc.value.copy(L.color); } else u.uLmp.value.w = 0;
      props.update(dt, t); liquid?.update(dt, t); },
    dispose() { trash.forEach((o) => o.dispose()); },
  };
}
