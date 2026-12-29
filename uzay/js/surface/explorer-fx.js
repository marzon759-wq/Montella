import * as THREE from 'three';
import { NOISE, ENV } from '../core/glsl.js';
import { clamp } from '../core/util.js';

// Kâşifin etkileri: toz/sıçrama parçacıkları, ayak izi ve tekerlek izi kabartmaları, temas gölgesi, fener huzmesi + zemin ışığı, jet, tarama hologramı, vizör
const BIAS = 'vec4 biased(vec4 mv,float b){vec4 c=projectionMatrix*mv,q=projectionMatrix*vec4(mv.xy,mv.z+b+(-mv.z)*.006,1.);c.z=q.z/q.w*c.w;return c;}';
const PRE = { transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneMinusSrcAlphaFactor, blendSrcAlpha: THREE.ZeroFactor, blendDstAlpha: THREE.OneFactor };
const ADD = { transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor, blendSrcAlpha: THREE.ZeroFactor, blendDstAlpha: THREE.OneFactor };
const lin = (h, k = 1) => new THREE.Color(h).multiplyScalar(k);

export function createDust(ctx, env, body, g) {
  const s = body.surface, N = [280, 560, 900][ctx.quality.detail], vac = (s.pressure || 0) < .0005, drag = vac ? 0 : .8 + 2.4 * Math.min(1, s.pressure * 3);
  const geo = new THREE.BufferGeometry(), P = new Float32Array(N * 3), V = new Float32Array(N * 3), D = new Float32Array(N * 4).fill(-99);
  const ap = new THREE.BufferAttribute(P, 3), av = new THREE.BufferAttribute(V, 3), ad = new THREE.BufferAttribute(D, 4); for (const a of [ap, av, ad]) a.setUsage(THREE.DynamicDrawUsage);
  geo.setAttribute('position', ap); geo.setAttribute('aVel', av); geo.setAttribute('aData', ad);
  const u = { ...env.u, uNow: { value: 0 }, uG: { value: g }, uDrag: { value: drag }, uWind: { value: env.wind }, uPx: { value: 500 }, uDust1: { value: lin(s.palette[1]).lerp(lin(s.palette[2]), .45) }, uLiq: { value: lin(s.liquid?.kind === 'lava' ? 0xff5a10 : s.liquid?.kind === 'methane' ? 0x6a4a2a : 0xcfe4ee, s.liquid?.kind === 'lava' ? 9 : .8) }, uGlow: { value: s.liquid?.kind === 'lava' ? 1 : 0 }, uAmt: { value: { terran: .3, alien: .45, ice: .7 }[s.biome] || 1 } };
  const mat = new THREE.ShaderMaterial({ uniforms: u, ...PRE, vertexShader: `attribute vec3 aVel;attribute vec4 aData;uniform float uNow,uG,uDrag,uPx;uniform vec3 uWind;varying vec3 vW;varying float vA,vK,vS;
    void main(){float a=uNow-aData.x,l=max(aData.y,.01),q=a/l;vK=aData.w;vS=fract(aData.x*7.31+float(gl_VertexID)*.37);
      if(q<0.||q>=1.){gl_Position=vec4(2.,2.,2.,1.);gl_PointSize=0.;vA=0.;vW=vec3(0.);return;}
      vec3 p=position;float gas=step(1.5,vK)*step(vK,2.5),liq=step(.5,vK)*step(vK,1.5);
      if(uDrag<.01||liq>.5)p+=aVel*a-vec3(0.,.5*max(uG,liq*1.2)*a*a,0.);
      else{float e=(1.-exp(-uDrag*a))/uDrag;p+=aVel*e+uWind*.45*max(a-e,0.);p.y+=.12*a-uG*.012*a*a;}
      p.y=max(p.y,position.y-.05);
      float grow=uDrag<.01?1.+q*1.1:.55+2.6*sqrt(q);if(gas>.5)grow=.4+4.*sqrt(q);if(liq>.5)grow=.7+.5*q;
      vW=p;vec4 mv=viewMatrix*vec4(p,1.);gl_Position=projectionMatrix*mv;gl_PointSize=clamp(aData.z*grow*uPx/max(-mv.z,.2),1.,uPx*.32);
      vA=(1.-q)*smoothstep(0.,.06,q)*smoothstep(.35,1.6,-mv.z);if(uDrag>.01&&gas<.5&&liq<.5)vA*=(1.-q);}`,
    fragmentShader: `varying vec3 vW;varying float vA,vK,vS;uniform vec3 uDust1,uLiq;uniform float uDrag,uGlow,uAmt;${NOISE}${ENV}
    void main(){vec2 c=gl_PointCoord*2.-1.;float r=dot(c,c);if(r>1.||vA<=0.)discard;
      float n=vnoise(c*2.1+vS*40.)*.65+vnoise(c*5.3+vS*90.)*.35;float d=(1.-r);d*=d;float a=d*smoothstep(.12,.75,n+d*.45)*vA;
      bool liq=vK>.5&&vK<1.5,gas=vK>1.5;
      vec3 vd=normalize(vW-cameraPosition);float ph=.55+.9*pow(max(dot(vd,uSunDir),0.),4.);
      vec3 L=uSunColor*(uDrag<.01?.17+.32*ph:.10+.24*ph)*smoothstep(-.05,.12,uSunDir.y)*(1.-.35*c.y*-1.*uSunDir.y)+uAmbient*.55+vec3(.0015);
      vec3 alb=liq?uLiq:gas?vec3(.85,.9,1.):uDust1;vec3 col=alb*L;if(liq&&uGlow>.5)col=uLiq*(.3+vA);
      a*=liq?.8:gas?.16:(uDrag<.01?.62:.42)*uAmt;col=applyFog(col,vW,cameraPosition);gl_FragColor=vec4(col*a,a);}` });
  const points = new THREE.Points(geo, mat); points.frustumCulled = false; points.renderOrder = 6;
  let head = 0, lo = N, hi = -1, wrap = false;
  const flush = () => { if (hi < 0) return; for (const a of [ap, av, ad]) { if (wrap) { a.clearUpdateRanges(); a.addUpdateRange(0, N * a.itemSize); } else a.addUpdateRange(lo * a.itemSize, (hi - lo + 1) * a.itemSize); a.needsUpdate = true; } lo = N; hi = -1; wrap = false; };
  return { points, vac, drag,
    // kind: 0 toz, 1 sıçrama, 2 jet gazı
    spawn(x, y, z, vx, vy, vz, size, life, kind = 0) { const i = head; head = (head + 1) % N; if (head === 0) wrap = true; P[i * 3] = x; P[i * 3 + 1] = y; P[i * 3 + 2] = z; V[i * 3] = vx; V[i * 3 + 1] = vy; V[i * 3 + 2] = vz; D[i * 4] = u.uNow.value; D[i * 4 + 1] = vac && kind === 0 ? Math.min(5, Math.max(.35, 2 * vy / Math.max(g, .4))) : life; D[i * 4 + 2] = size * (vac && kind === 0 ? .62 : 1); D[i * 4 + 3] = kind; lo = Math.min(lo, i); hi = Math.max(hi, i); },
    // Yönlü öbek
    puff(x, y, z, n, dx, dz, up, spread, size, life = 1.6, kind = 0) { for (let i = 0; i < n; i++) { const a = Math.random() * 6.283, r = Math.random() * spread; this.spawn(x + Math.cos(a) * .08, y + .03, z + Math.sin(a) * .08, dx + Math.cos(a) * r, up * (.35 + Math.random() * .8), dz + Math.sin(a) * r, size * (.6 + Math.random() * .8), life * (.6 + Math.random() * .7), kind); } },
    update(dt) { u.uNow.value += dt; u.uPx.value = ctx.renderer.domElement.height * .77; flush(); },
    dispose() { geo.dispose(); mat.dispose(); } };
}

const _x = new THREE.Vector3(), _z = new THREE.Vector3(), _m = new THREE.Matrix4();
const lay = (m, x, y, z, n, yaw, w, l) => { _z.set(Math.sin(yaw), 0, Math.cos(yaw)); _x.crossVectors(n, _z).normalize(); _z.crossVectors(_x, n).normalize(); m.set(_x.x * w, n.x, _z.x * l, x, _x.y * w, n.y, _z.y * l, y, _x.z * w, n.z, _z.z * l, z, 0, 0, 0, 1); };
// Kalıcı izler: tek InstancedMesh; ilk NP bölmesi ayak izi, kalanı tekerlek izi
export function createTracks(ctx, env, body) {
  const NP = 256, NT = [260, 520, 700][ctx.quality.detail], pal = body.surface.palette, plane = new THREE.PlaneGeometry(1, 1).rotateX(-Math.PI / 2), info = new THREE.InstancedBufferAttribute(new Float32Array((NP + NT) * 4), 4);
  plane.setAttribute('aInfo', info);
  const soft = { ice: .55, terran: .3, alien: .4, volcanic: .6, lava: .5 }[body.surface.biome] || 1.1, u = { ...env.u, uHead: { value: new THREE.Vector2() }, uSize: { value: new THREE.Vector2(NP, NT) }, uAlb: { value: lin(pal[1]) }, uDeep: { value: soft } };
  const mat = new THREE.ShaderMaterial({ uniforms: u, ...PRE, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -4,
    vertexShader: `attribute vec4 aInfo;uniform vec2 uHead,uSize;varying vec2 vU;varying vec3 vW,vX,vY,vZ;varying float vK,vF,vS;${BIAS}
    void main(){vU=uv*2.-1.;vK=aInfo.x;vS=aInfo.z;float age=vK<.5?(uHead.x-aInfo.y)/uSize.x:(uHead.y-aInfo.y)/uSize.y;vF=aInfo.w*(1.-smoothstep(.8,1.,age));
      mat3 m=mat3(instanceMatrix);vX=normalize(m[0]+vec3(1e-9));vY=normalize(m[1]+vec3(0.,1e-9,0.));vZ=normalize(m[2]+vec3(0.,0.,1e-9));vec4 w=modelMatrix*instanceMatrix*vec4(position,1.);vW=w.xyz;vec4 mv=viewMatrix*w;
      gl_Position=vF<=0.?vec4(2.,2.,2.,1.):biased(mv,.035);vF*=1.-smoothstep(45.,100.,-mv.z);}`,
    fragmentShader: `varying vec2 vU;varying vec3 vW,vX,vY,vZ;varying float vK,vF,vS;uniform vec3 uAlb;uniform float uDeep;${NOISE}${ENV}
    float boot(vec2 p){ // p: x −1..1 (genişlik), y −1..1 (burun −1)
      p*=vec2(1.32,1.16);float w=mix(.78,.98,smoothstep(.55,-.55,p.y))-.16*exp(-pow((p.y-.22)*3.2,2.));
      float e=max(abs(p.x)/w,0.),r=pow(pow(e,2.6)+pow(abs(p.y),3.4),.32);float inS=1.-smoothstep(.86,.98,r);
      float rib=smoothstep(.25,.75,abs(fract(p.y*5.2+.25)-.5)*2.);float rim=smoothstep(.95,1.03,r)*(1.-smoothstep(1.05,1.24,r));
      return -inS*(.72+.28*rib)+rim*.45;}
    float tyre(vec2 p){float e=abs(p.x*1.22),inS=1.-smoothstep(.9,1.,e);float ch=smoothstep(.2,.6,abs(fract(p.y*2.+e*.55+vS)-.5)*2.);float rim=smoothstep(.95,1.02,e)*(1.-smoothstep(1.03,1.2,e));return -inS*(.45+.55*ch)+rim*.5;}
    float H(vec2 p){return vK<.5?boot(p):tyre(p);}
    void main(){float n=vnoise(vW.xz*46.)*.5+vnoise(vW.xz*17.)*.5;vec2 p=vU+(n-.5)*.09;float e=.035,h=H(p),hx=H(p+vec2(e,0.))-h,hz=H(p+vec2(0.,e))-h;
      if(vF<=.001)discard;float k=vK<.5?.62:.4;vec3 N=normalize(vY-(vX*hx+vZ*hz)*(k/(e*14.)));
      float l0=max(dot(vY,uSunDir),0.),l1=max(dot(N,uSunDir),0.),d=l1-l0;float sun=max(uSunColor.r,max(uSunColor.g,uSunColor.b));
      float inside=clamp(-h,0.,1.),amb=.16*inside+.1*n*inside;float dk=clamp(-d*.95/(l0+.2),0.,.72)*step(.02,sun)+amb;
      float edge=vK<.5?1.:1.-smoothstep(.9,1.,abs(vU.y))*0.;float a=clamp(dk,0.,.88)*vF*uDeep*edge;vec3 lt=uAlb*uSunColor*max(d,0.)*.34*vF*uDeep;
      gl_FragColor=vec4(lt*(1.-uDust*.8),a);}` });
  const mesh = new THREE.InstancedMesh(plane, mat, NP + NT); mesh.frustumCulled = false; mesh.renderOrder = 1; let hp = 0, ht = 0; const zero = new THREE.Matrix4().makeScale(0, 0, 0); for (let i = 0; i < NP + NT; i++) mesh.setMatrixAt(i, zero);
  const put = (i, kind, idx, x, y, z, n, yaw, w, l, f) => { lay(_m, x, y + .012, z, n, yaw, w, l); mesh.setMatrixAt(i, _m); info.setXYZW(i, kind, idx, Math.random(), f); mesh.instanceMatrix.addUpdateRange(i * 16, 16); info.addUpdateRange(i * 4, 4); mesh.instanceMatrix.needsUpdate = info.needsUpdate = true; };
  return { mesh, print(x, y, z, n, yaw, left, f = 1) { put(hp % NP, 0, hp, x, y, z, n, yaw, left ? .235 : -.235, .42, f); u.uHead.value.x = ++hp; }, track(x, y, z, n, yaw, l, f = 1) { put(NP + ht % NT, 1, ht, x, y, z, n, yaw, .56, l, f); u.uHead.value.y = ++ht; }, dispose() { plane.dispose(); mat.dispose(); mesh.dispose(); } };
}
// Temas gölgeleri (0 astronot, 1 gezici, 2 gemi); ışık yönünün tersine uzar
export function createBlobs(env) {
  const geo = new THREE.PlaneGeometry(2, 2).rotateX(-Math.PI / 2), a = new THREE.InstancedBufferAttribute(new Float32Array(3), 1); geo.setAttribute('aA', a);
  const mat = new THREE.ShaderMaterial({ transparent: true, depthWrite: false, vertexShader: `attribute float aA;varying float vA;varying vec2 vU;${BIAS}void main(){vA=aA;vU=uv*2.-1.;gl_Position=biased(viewMatrix*modelMatrix*instanceMatrix*vec4(position,1.),.06);}`, fragmentShader: 'varying float vA;varying vec2 vU;void main(){float r=dot(vU,vU);float a=1.-smoothstep(0.,1.,r);gl_FragColor=vec4(0.,0.,0.,a*a*vA);}' });
  const mesh = new THREE.InstancedMesh(geo, mat, 3); mesh.frustumCulled = false; mesh.renderOrder = 2;
  return { mesh, set(i, x, y, z, n, yaw, w, l, alpha) { lay(_m, x, y + .02, z, n, yaw, w, l); mesh.setMatrixAt(i, _m); a.setX(i, alpha); mesh.instanceMatrix.needsUpdate = a.needsUpdate = true; }, dispose() { geo.dispose(); mat.dispose(); mesh.dispose(); } };
}
// Fener: gerçek SpotLight + yumuşak huzme konisi + araziye oturan ışık havuzu
export function createLamp(ctx, env, body, terrain) {
  const group = new THREE.Group(), col = new THREE.Color(1, .95, .84), vac = (body.surface.pressure || 0) < .0005, L = env.lamp = { pos: new THREE.Vector3(), dir: new THREE.Vector3(0, 0, -1), intensity: 0, color: col, cos: Math.cos(.42) };
  const spot = new THREE.SpotLight(col, 0, 70, .46, .7, 1.4); group.add(spot, spot.target);
  const ug = { ...env.u, uLP: { value: L.pos }, uLD: { value: L.dir }, uI: { value: 0 }, uAlb: { value: lin(body.surface.palette[1]).lerp(lin(body.surface.palette[2]), .2) }, uAir: { value: vac ? .1 : .22 + Math.min(.6, body.surface.fogDensity * 300) } };
  const nx = 10, nz = 16, pg = new THREE.PlaneGeometry(1, 1, nx, nz), pa = pg.attributes.position; pa.setUsage(THREE.DynamicDrawUsage);
  const pool = new THREE.Mesh(pg, new THREE.ShaderMaterial({ uniforms: ug, ...ADD, side: THREE.DoubleSide, vertexShader: `varying vec3 vW;${BIAS}void main(){vW=position;gl_Position=biased(viewMatrix*vec4(position,1.),.12);}`,
    fragmentShader: `varying vec3 vW;uniform vec3 uLP,uLD,uAlb;uniform float uI;${NOISE}${ENV}void main(){vec3 v=vW-uLP;float d=length(v);v/=max(d,.01);float c=dot(v,uLD);float s=smoothstep(.86,.985,c)*.75+smoothstep(.975,.999,c)*.8;
      vec3 N=normalize(cross(dFdx(vW),dFdy(vW))+vec3(0.,1e-9,0.));float nl=abs(dot(N,v));float n=.72+.5*vnoise(vW.xz*2.7)*vnoise(vW.xz*9.);
      float e=s*(.05+nl)*46./(6.+d*d*.55)*uI;gl_FragColor=vec4(uAlb*vec3(1.,.95,.84)*e*n*(1.-smoothstep(28.,42.,d)),1.);}` }));
  const cg = new THREE.CylinderGeometry(.05, 1, 1, 28, 8, true).translate(0, -.5, 0), cone = new THREE.Mesh(cg, new THREE.ShaderMaterial({ uniforms: ug, ...ADD, side: THREE.DoubleSide, vertexShader: 'varying vec3 vN,vV;varying float vT;void main(){vT=-position.y;vec4 w=modelMatrix*vec4(position,1.);vN=normalize(mat3(modelMatrix)*vec3(normal.x,0.,normal.z));vV=cameraPosition-w.xyz;gl_Position=projectionMatrix*viewMatrix*w;}',
    fragmentShader: `varying vec3 vN,vV;varying float vT;uniform float uI,uAir;${ENV}void main(){float f=abs(dot(normalize(vN+vec3(1e-6)),normalize(vV)));f=f*f*f;float a=f*(1.-vT)*(1.-vT)/(.12+vT*2.2)*uI*uAir*(1.+uDust*3.);gl_FragColor=vec4(vec3(1.,.95,.84)*a*.11,1.);}` }));
  for (const m of [pool, cone]) { m.frustumCulled = false; m.renderOrder = 5; group.add(m); }
  const up = new THREE.Vector3(0, 1, 0), t = new THREE.Vector3();
  return { group, spot, update(dt, on, rover) {
    L.intensity += ((on ? 1 : 0) - L.intensity) * (1 - Math.exp(-9 * dt)); if (L.intensity < .004) L.intensity = 0; const I = L.intensity; ug.uI.value = I * (rover ? 1.2 : .4); spot.intensity = I * (rover ? 150 : 70); pool.visible = cone.visible = I > 0; if (!I) return;
    spot.position.copy(L.pos); spot.target.position.copy(L.pos).addScaledVector(L.dir, 10); spot.updateMatrixWorld(); spot.target.updateMatrixWorld();
    const len = rover ? 20 : 11, r = len * .4; cone.position.copy(L.pos); cone.quaternion.setFromUnitVectors(up, t.copy(L.dir).negate()); cone.scale.set(r, len, r);
    const h = Math.hypot(L.dir.x, L.dir.z) || 1, fx = L.dir.x / h, fz = L.dir.z / h; let i = 0;
    for (let a = 0; a <= nz; a++) { const q = a / nz, d = .4 + q * q * 40, w = .9 + d * .56; for (let b = 0; b <= nx; b++, i++) { const s = (b / nx - .5) * 2 * w, x = L.pos.x + fx * d - fz * s, z = L.pos.z + fz * d + fx * s; pa.setXYZ(i, x, Math.max(terrain.heightAt(x, z), terrain.liquidAt(x, z) ?? -1e9) + .03, z); } } pa.needsUpdate = true;
  }, dispose() { delete env.lamp; pg.dispose(); cg.dispose(); pool.material.dispose(); cone.material.dispose(); spot.dispose(); } };
}
// Jet alevi: çantanın iki memesinden soğuk gaz
export function createPlume(env) {
  const g = new THREE.CylinderGeometry(.03, .15, 1, 14, 6, true).translate(0, -.5, 0), u = { uTime: env.u.uTime, uI: { value: 0 } };
  const mat = new THREE.ShaderMaterial({ uniforms: u, ...ADD, side: THREE.DoubleSide, vertexShader: 'varying float vT;varying vec3 vN,vV;varying vec2 vP;void main(){vT=-position.y;vP=vec2(atan(position.x,position.z+1e-5),position.y);vec4 w=modelMatrix*vec4(position,1.);vN=normalize(mat3(modelMatrix)*vec3(normal.x,0.,normal.z));vV=cameraPosition-w.xyz;gl_Position=projectionMatrix*viewMatrix*w;}',
    fragmentShader: `varying float vT;varying vec3 vN,vV;varying vec2 vP;uniform float uTime,uI;${NOISE}void main(){float f=abs(dot(normalize(vN+vec3(1e-6)),normalize(vV)));float n=vnoise(vec2(vP.x*2.,vP.y*5.+uTime*26.));float core=exp(-vT*9.)*3.2;float a=f*f*(1.-vT)*(1.-vT)*(.35+.9*n)*uI;gl_FragColor=vec4((vec3(.32,.55,1.)*.55+vec3(.9,.95,1.)*core)*a,1.);}` });
  const group = new THREE.Group(); for (const s of [-1, 1]) { const m = new THREE.Mesh(g, mat); m.position.set(s * .13, -.225, .268); m.rotation.z = s * .1; m.renderOrder = 7; m.frustumCulled = false; group.add(m); }
  return { group, set(i) { u.uI.value = i; group.visible = i > .01; group.scale.set(1, .5 + i * .5, 1); }, dispose() { g.dispose(); mat.dispose(); } };
}
// Tarama hologramı: küre ızgarası + yükselen kesit düzlemi + elden çıkan koni (tek çizim)
export function createScanFx(env) {
  const sph = new THREE.SphereGeometry(1, 40, 24), cone = new THREE.CylinderGeometry(1, .004, 1, 36, 6, true).translate(0, .5, 0), disc = new THREE.CircleGeometry(1, 48).rotateX(-Math.PI / 2), P = [], K = [], I = [];
  [sph, disc, cone].forEach((g, k) => { const b = P.length / 3, p = g.attributes.position; for (let i = 0; i < p.count; i++) { P.push(p.getX(i), p.getY(i), p.getZ(i)); K.push(k); } for (const i of g.index.array) I.push(b + i); g.dispose(); });
  const geo = new THREE.BufferGeometry(); geo.setAttribute('position', new THREE.Float32BufferAttribute(P, 3)); geo.setAttribute('aK', new THREE.Float32BufferAttribute(K, 1)); geo.setIndex(I);
  const u = { uTime: env.u.uTime, uA: { value: new THREE.Vector3() }, uC: { value: new THREE.Vector3() }, uR: { value: 1 }, uP: { value: 0 }, uI: { value: 0 }, uDone: { value: 0 } };
  const mesh = new THREE.Mesh(geo, new THREE.ShaderMaterial({ uniforms: u, ...ADD, side: THREE.DoubleSide, vertexShader: `attribute float aK;uniform vec3 uA,uC;uniform float uR,uP;varying float vK,vL;varying vec3 vO,vW;
      void main(){vK=aK;vO=position;vec3 w;float sy=mix(-.85,.95,uP);vL=0.;if(aK<.5)w=uC+position*uR;else if(aK<1.5)w=uC+vec3(position.x,0.,position.z)*uR*sqrt(max(1.-sy*sy,.02))+vec3(0.,sy*uR,0.);
      else{vec3 d=uC+vec3(0.,sy*uR,0.)-uA,f=normalize(d),s=normalize(cross(f,vec3(0.,1.,.001))),t=cross(s,f);w=uA+d*position.y+(s*position.x+t*position.z*.35)*uR*sqrt(max(1.-sy*sy,.02));vL=position.y;}
      vW=w;gl_Position=projectionMatrix*viewMatrix*vec4(w,1.);}`,
    fragmentShader: `varying float vK,vL;varying vec3 vO,vW;uniform float uTime,uR,uP,uI,uDone;uniform vec3 uC;${NOISE}
      float ln(float x,float w){float f=max(fwidth(x),1e-4);return 1.-smoothstep(w,w+f*1.4,abs(fract(x+.5)-.5));}
      void main(){vec3 c=mix(vec3(.10,.62,1.),vec3(.25,1.,.55),uDone);float a=0.;float sy=mix(-.85,.95,uP);
        if(vK<.5){vec3 n=normalize(vO);float fr=pow(1.-abs(dot(n,normalize(cameraPosition-vW))),2.);float lon=atan(n.x,n.z+1e-5)/6.2832*24.,lat=n.y*9.;float g=max(ln(lon,.012)*smoothstep(.99,.9,abs(n.y)),ln(lat,.014));
          float dy=n.y-sy,tr=exp(-max(-dy,0.)*4.5)*step(dy,.0)+exp(-abs(dy)*46.)*2.2;a=g*(.10+tr*.85)+fr*(.05+tr*.35)+uDone*(g*.35+fr*.4);}
        else if(vK<1.5){vec2 q=vO.xz*uR;float r=length(vO.xz),g=max(ln(q.x*1.6,.02),ln(q.y*1.6,.02));a=(g*.34+.05+smoothstep(.93,1.,r)*1.1)*(1.-uDone);}
        else{float s=.5+.5*vnoise(vec2(atan(vO.x,vO.z+1e-5)*9.,uTime*7.));a=(.035+.09*s)*(1.-vL*.75)*(1.-uDone);}
        a*=.88+.12*sin(uTime*47.+vW.y*18.);gl_FragColor=vec4(c*a*uI*1.25,1.);}` }));
  mesh.frustumCulled = false; mesh.renderOrder = 8; mesh.visible = false; let item = null, fade = 0, done = 0;
  return { mesh, update(dt, it, prog, from, fin) { if (fin) done = 1; if (it) item = it; const act = it ? 1 : 0; done = Math.max(0, done - dt * 1.1); fade += ((act || done > 0 ? 1 : 0) - fade) * (1 - Math.exp(-8 * dt)); mesh.visible = fade > .01 && !!item; if (!mesh.visible) return; const r = Math.max(1, item.radius || 1) * 1.12; u.uC.value.copy(item.position); u.uR.value = r * (1 + (done > 0 ? (1 - done) * .35 : 0)); u.uA.value.copy(from); if (prog > 0) u.uP.value = prog; u.uDone.value = done > 0 ? done : 0; u.uI.value = fade * (done > 0 ? .3 + done : 1); }, dispose() { geo.dispose(); mesh.material.dispose(); } };
}
// Birinci şahıs vizörü: kenar kararması, altın çerçeve parıltısı, hafif yansıma ve nefes buğusu
export function createVisor(env) {
  const g = new THREE.PlaneGeometry(2, 2), u = { ...env.u, uOn: { value: 0 }, uBreath: { value: 0 }, uSun2: { value: new THREE.Vector3() }, uAsp: { value: .5 } };
  const mesh = new THREE.Mesh(g, new THREE.ShaderMaterial({ uniforms: u, ...PRE, depthTest: false, vertexShader: 'varying vec2 vU;void main(){vU=position.xy;gl_Position=vec4(position.xy,0.,1.);}',
    fragmentShader: `varying vec2 vU;uniform float uOn,uBreath,uAsp;uniform vec3 uSun2;${NOISE}${ENV}void main(){vec2 p=vU*vec2(.93,.95);float r=pow(pow(abs(p.x),4.)+pow(abs(p.y+.0),4.),.25);r+=.05*(1.-p.y)*p.x*p.x;
      float rim=smoothstep(.965,1.05,r),sh=smoothstep(.62,1.02,r);vec3 col=vec3(0.);float a=sh*sh*.34+rim*.5;
      float ln=smoothstep(.966,.978,r)*(1.-smoothstep(.982,.996,r));float lit=(uAmbient.r+uAmbient.g+uAmbient.b)*.12+dot(uSunColor,vec3(.03))*max(uSunDir.y,0.);col+=vec3(1.,.62,.22)*ln*(.025+lit*.6)*(.6+.4*p.y);
      vec2 s=uSun2.xy;float on=uSun2.z;vec2 q=(vU-s)*vec2(uAsp,1.);float st=pow(vnoise(vec2(atan(q.x,q.y+1e-4)*14.,2.)),3.);col+=uSunColor*on*(.05*exp(-dot(q,q)*5.)+.025*st*exp(-length(q)*2.));
      vec2 m=(vU+s*.55)*vec2(uAsp,1.);float gh=smoothstep(.17,.15,length(m))*(.4+.6*smoothstep(.05,.16,length(m)));col+=vec3(.9,.55,.2)*dot(uSunColor,vec3(.01))*gh*on;
      float dirt=smoothstep(.62,.95,vnoise(vU*vec2(uAsp,1.)*7.)*.6+vnoise(vU*vec2(uAsp,1.)*31.)*.4);col+=uSunColor*dirt*on*.02;
      float fog=uBreath*smoothstep(-.35,-1.,p.y)*exp(-p.x*p.x*2.)*.32;col+=(uAmbient+.02)*fog*.5;a+=fog*.35;gl_FragColor=vec4(col*uOn,clamp(a,0.,.98)*uOn);}` }));
  mesh.frustumCulled = false; mesh.renderOrder = 100; mesh.visible = false; const v = new THREE.Vector3();
  return { mesh, update(on, breath, cam, asp) { u.uOn.value = on; mesh.visible = on > .01; if (!mesh.visible) return; u.uBreath.value = breath; u.uAsp.value = asp; v.copy(env.u.uSunDir.value).multiplyScalar(1000).add(cam.position).project(cam); const f = v.z < 1 ? clamp(1.6 - Math.max(Math.abs(v.x), Math.abs(v.y))) : 0; u.uSun2.value.set(clamp(v.x, -3, 3), clamp(v.y, -3, 3), f); }, dispose() { g.dispose(); mesh.material.dispose(); } };
}
