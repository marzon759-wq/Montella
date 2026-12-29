import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { rng } from '../core/util.js';

const add = { transparent: true, depthWrite: false, blending: THREE.AdditiveBlending };
const V = () => new THREE.Vector3();

// ---- Motor alevi: her lüle için küçük hacim, silindir içinde kısa ışın yürüyüşü (her açıdan doğru) ----
export function createPlumes(quality) {
  const N = [[2.16, .44, 5.06, .47], [-2.16, .44, 5.06, .47], [.52, .22, 4.94, .29], [-.52, .22, 4.94, .29]], pos = [], c = [], idx = [], b = new THREE.BoxGeometry(2, 2, 1).translate(0, 0, .5);
  N.forEach((n, i) => { const o = pos.length / 3; pos.push(...b.attributes.position.array); for (let k = 0; k < 24; k++) c.push(...n); for (const j of b.index.array) idx.push(j + o); });
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('aN', new THREE.Float32BufferAttribute(c, 4)); g.setIndex(idx); b.dispose();
  const u = { uCam: { value: V() }, uThr: { value: 0 }, uBoost: { value: 0 }, uT: { value: 0 }, uAir: { value: 0 }, uGain: { value: 1 } }, steps = [8, 11, 16][quality.detail];
  const m = new THREE.ShaderMaterial({ ...add, side: THREE.BackSide, uniforms: u,
    vertexShader: `attribute vec4 aN;uniform float uThr,uBoost;varying vec3 vP;varying vec4 vN;varying float vL;
void main(){vL=aN.w*(2.+uThr*10.+uBoost*13.);vN=aN;vP=vec3(position.xy*aN.w*2.6,position.z*vL);gl_Position=projectionMatrix*modelViewMatrix*vec4(aN.xyz+vP,1.);}`,
    fragmentShader: `uniform vec3 uCam;uniform float uThr,uBoost,uT,uAir,uGain;varying vec3 vP;varying vec4 vN;varying float vL;${NOISE}
void main(){float R=vN.w;vec3 ro=uCam-vN.xyz,rd=normalize(vP-ro);rd+=vec3(equal(rd,vec3(0.)))*1e-5;
 vec3 lo=vec3(-R*2.6,-R*2.6,0.),hi=vec3(R*2.6,R*2.6,vL),a=(lo-ro)/rd,b=(hi-ro)/rd,mn=min(a,b),mx=max(a,b);
 float t0=max(max(mn.x,mn.y),max(mn.z,0.)),t1=min(mx.x,min(mx.y,mx.z));if(t1<=t0)discard;
 float dt=(t1-t0)/float(${steps}),t=t0+dt*hash12(gl_FragCoord.xy+fract(uT)*61.);vec3 col=vec3(0.);
 float fl=.9+.1*sin(uT*61.+vN.x*9.)*sin(uT*37.+vN.y*5.);
 for(int i=0;i<${steps};i++){vec3 p=ro+rd*t;float z=p.z/vL,q=p.z/R,r=length(p.xy)/R;
  float w=.78+z*(1.-uAir*.4)*1.5+.05*sin(q*3.-uT*50.)*uBoost;float g=r*r/(w*w);
  float body=exp(-g*2.6)*exp(-z*3.4)*(1.-smoothstep(.72,1.,z));
  float core=exp(-g*17.)*exp(-z*5.)*smoothstep(1.,.5,z);
  float d=.5+.5*cos(q*2.05-.6);d*=d;d*=d;float dia=d*exp(-r*r*(9.+20.*d))*exp(-z*3.)*uBoost*smoothstep(.2,.9,q);
  col+=(vec3(.10,.30,1.15)*body*1.1+vec3(.42,.17,.62)*body*z*(1.+uBoost*.7)+vec3(1.6,2.6,4.6)*core*2.+vec3(4.,4.6,7.)*dia*1.7)*dt/R;t+=dt;}
 gl_FragColor=vec4(col*fl*uGain*(.12+uThr*1.25+uBoost*.9),1.);}` });
  const mesh = new THREE.Mesh(g, m), inv = new THREE.Matrix4(); mesh.frustumCulled = false; mesh.renderOrder = 20;
  mesh.onBeforeRender = (r, s, cam) => { u.uCam.value.setFromMatrixPosition(cam.matrixWorld).applyMatrix4(inv.copy(mesh.matrixWorld).invert()); };
  return { mesh, u };
}

// ---- Noktalar: seyir ışığı haleleri + RCS püskürmeleri (tek çizim) ----
export function createPoints() {
  const lamps = [[4.6, 1.12, 4.45, 0, .1, 1, .35, .9], [-4.6, 1.12, 4.45, 0, 1, .08, .05, .9], [4.12, -.22, 2.62, 0, .1, 1, .35, .7], [-4.12, -.22, 2.62, 0, 1, .08, .05, .7], [0, 2.05, 2.75, 1, 1, 1, 1, 1.7], [0, -.8, .6, 1, 1, 1, 1, 1.7]], P = 28, n = lamps.length + P;
  const pos = new Float32Array(n * 3), dir = new Float32Array(n * 3), inf = new Float32Array(n * 4), col = new Float32Array(n * 3);
  lamps.forEach((l, i) => { pos.set(l.slice(0, 3), i * 3); inf.set([-1, l[3], l[7], 0], i * 4); col.set(l.slice(4, 7), i * 3); }); for (let i = lamps.length; i < n; i++) inf.set([-99, .4, 1, 1], i * 4);
  const g = new THREE.BufferGeometry(), A = (k, a, s) => { const b = new THREE.BufferAttribute(a, s); b.setUsage(THREE.DynamicDrawUsage); g.setAttribute(k, b); return b; }, aP = A('position', pos, 3), aD = A('aDir', dir, 3), aI = A('aI', inf, 4); A('aC', col, 3);
  const u = { uT: { value: 0 }, uPx: { value: 1 } };
  const m = new THREE.ShaderMaterial({ ...add, uniforms: u, vertexShader: `attribute vec3 aDir,aC;attribute vec4 aI;uniform float uT,uPx;varying vec3 vC;varying float vA;
void main(){float S=length(modelMatrix[0].xyz);vec3 p=position;float sz=aI.z;if(aI.w<.5){vA=aI.y>.5?pow(max(0.,1.-fract(uT*.8)*7.),2.)*1.2:.55;vC=aC*2.4;}
 else{float k=(uT-aI.x)/aI.y;vA=k>=0.&&k<1.?(1.-k)*(1.-k)*.5:0.;p+=aDir*(1.-(1.-k)*(1.-k))*1.5;sz*=.25+k*1.1;vC=vec3(.8,.9,1.1);}
 vec4 mv=modelViewMatrix*vec4(p,1.);if(aI.w<.5)mv.z+=.25*S;gl_Position=projectionMatrix*mv;gl_PointSize=vA>.001?clamp(sz*S*uPx/max(-mv.z,.01),1.,90.):0.;if(vA<=.001)gl_Position=vec4(2.,2.,2.,1.);}`,
    fragmentShader: `varying vec3 vC;varying float vA;void main(){vec2 c=gl_PointCoord-.5;float d=dot(c,c)*4.;if(d>1.)discard;float f=1.-d;gl_FragColor=vec4(vC*vA*(f*f*f*.55+exp(-d*26.)*1.3),1.);}` });
  const mesh = new THREE.Points(g, m); mesh.frustumCulled = false; mesh.renderOrder = 21; let k = 0;
  return { mesh, u, puff(x, y, z, dx, dy, dz) { const i = lamps.length + k++ % P; aP.setXYZ(i, x, y, z); aD.setXYZ(i, dx, dy, dz); aI.setXYZW(i, u.uT.value, .3 + Math.random() * .2, .9, 1); aP.needsUpdate = aD.needsUpdate = aI.needsUpdate = true; } };
}

function quadStrip(n, seedN, seed) { // örneklenmiş dörtgen şeritler
  const g = new THREE.InstancedBufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute([0, -1, 0, 1, -1, 0, 1, 1, 0, 0, 1, 0], 3)); g.setIndex([0, 1, 2, 0, 2, 3]); const r = rng(seed), a = new Float32Array(n * seedN); for (let i = 0; i < a.length; i++) a[i] = r(); g.setAttribute('aS', new THREE.InstancedBufferAttribute(a, seedN)); g.instanceCount = n; return g;
}
// ---- Uzay tozu: kamera çevresinde sarmalanan, hıza göre uzayan çizgiler ----
export function createDust(quality) {
  const u = { uOff: { value: V() }, uVel: { value: V() }, uL: { value: 60 }, uPx: { value: new THREE.Vector2(1 / 400, 1 / 800) }, uA: { value: 0 }, uCol: { value: new THREE.Color(1, 1, 1) }, uW: { value: 1.2 } };
  const m = new THREE.ShaderMaterial({ ...add, side: THREE.DoubleSide, uniforms: u, vertexShader: `attribute vec4 aS;uniform vec3 uOff,uVel;uniform vec2 uPx;uniform float uL,uA,uW;varying float vA;varying vec2 vQ;
void main(){vec3 p=fract(aS.xyz-uOff)-.5;float d=length(p);mat3 R=mat3(viewMatrix);vec3 q=R*p*uL,s=R*uVel*(.5+aS.w)*uL;vec3 a=q-s*.5,b=q+s*.5;
 float nz=-.55;if(a.z>nz&&b.z>nz){gl_Position=vec4(2.,2.,2.,1.);vA=0.;vQ=vec2(0.);return;}
 if(a.z>nz)a=mix(b,a,(nz-b.z)/(a.z-b.z));if(b.z>nz)b=mix(a,b,(nz-a.z)/(b.z-a.z));
 vec4 A=projectionMatrix*vec4(a,1.),B=projectionMatrix*vec4(b,1.);vec2 sa=A.xy/A.w/uPx,sb=B.xy/B.w/uPx,e=sb-sa;float l=length(e);e=l>.01?e/l:vec2(1.,0.);
 float w=uW*(.6+aS.w*.8);vec4 c=position.x<.5?A:B;c.xy+=(vec2(-e.y,e.x)*position.y*w+e*(position.x*2.-1.)*w)*uPx*c.w;gl_Position=c;
 vA=uA*(.25+.75*aS.w)*smoothstep(.5,.34,d)*smoothstep(.03,.12,d)*min(1.,14./(l+6.)+.22);vQ=vec2(position.x,position.y);}`,
    fragmentShader: `uniform vec3 uCol;varying float vA;varying vec2 vQ;void main(){float f=max(0.,1.-vQ.y*vQ.y);gl_FragColor=vec4(uCol*vA*f*smoothstep(0.,.25,vQ.x)*smoothstep(1.,.7,vQ.x),1.);}` });
  const mesh = new THREE.Mesh(quadStrip([110, 200, 340][quality.detail], 4, 9), m); mesh.frustumCulled = false; mesh.renderOrder = 15; return { mesh, u };
}

// ---- Warp tüneli: kamerayı saran küre, gemi yönüne hizalı ----
export function createTunnel(quality) {
  const u = { uRot: { value: new THREE.Matrix3() }, uW: { value: 0 }, uT: { value: 0 }, uR: { value: 16 } };
  const m = new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, uniforms: u,
    vertexShader: `uniform mat3 uRot;uniform float uR;varying vec3 vD;void main(){vD=position;gl_Position=projectionMatrix*vec4(mat3(viewMatrix)*(uRot*position)*uR,1.);}`,
    fragmentShader: `uniform float uW,uT;varying vec3 vD;${NOISE}
float layer(float a,float z,float n,float sp,float sd,float w){float x=a*n,i=floor(x),f=fract(x)-.5;float h=hash12(vec2(i,sd)),h2=hash12(vec2(i,sd+7.));float ph=fract(z*(.35+h2*.4)+uT*sp*(.6+h)+h*9.);float s=exp(-f*f*w)*pow(ph,5.)*smoothstep(1.,.93,ph);return s*step(.35,h2);}
void main(){vec3 d=normalize(vD);float r=max(length(d.xy),1e-3),f=-d.z;float a=atan(d.y,d.x)/6.2831853+.5,z=log(r/max(1.0001+f,1e-3))*1.;
 vec2 e=d.xy/r;float sw=z*.35;mat2 rt=mat2(cos(sw),sin(sw),-sin(sw),cos(sw));vec2 q=rt*e;
 float n=fbm(vec3(q*2.2,z*1.7-uT*2.6),${[2, 3, 4][quality.detail]});float n2=vnoise(vec3(q*5.,z*3.-uT*5.));
 float s=layer(a,-z,70.,1.6,1.,9.)*1.2+layer(a,-z,150.,2.4,2.,8.)+layer(a,-z,34.,1.1,3.,30.)*2.2;
 float open=smoothstep(-1.,.9,f);vec3 blue=mix(vec3(.05,.12,.42),vec3(.32,.55,1.25),open),vio=vec3(.55,.16,.8);
 vec3 col=mix(blue,vio,smoothstep(.35,.75,n)*.55*(1.-open*.6))*(smoothstep(.32,.85,n)*1.1+n2*.12)*.6;col+=mix(vec3(.75,.85,1.6),vec3(1.6,1.25,1.),hash12(vec2(floor(a*70.),4.)))*s*1.5*(.3+uW);
 float c=acos(clamp(f,-1.,1.));col+=vec3(.9,1.2,2.)*exp(-c*6.5)*1.1*uW*uW+vec3(4.,4.5,6.)*exp(-c*c*160.)*uW*uW;
 float k=smoothstep(0.,.6,uW);float m=clamp(k*.96,0.,1.);gl_FragColor=vec4(col*k,m);}` });
  const mesh = new THREE.Mesh(new THREE.SphereGeometry(1, 32, 20), m); mesh.frustumCulled = false; mesh.renderOrder = 10; mesh.visible = false; return { mesh, u };
}

// ---- Giriş plazması: akış yönüne hizalı şok kabuğu + kıvılcımlar (metre; -Z = hareket yönü) ----
export function createPlasma(quality) {
  const group = new THREE.Group(), u = { uE: { value: 0 }, uT: { value: 0 }, uTint: { value: new THREE.Color(1, 1, 1) } }, pos = [], at = [], idx = [], S = 26, R = 40;
  for (let l = 0; l < 2; l++) for (let i = 0; i <= S; i++) for (let j = 0; j <= R; j++) {
    const s = i / S, a = j / R * Math.PI * 2, rr = (l ? 6.6 : 5.1) * Math.sqrt(1 - Math.exp(-s * (l ? 8 : 10))) * (1 + s * .25), z = -(l ? 7.4 : 6.4) + (l ? 40 : 26) * Math.pow(s, 1.55);
    pos.push(Math.cos(a) * rr, Math.sin(a) * rr * .8, z); at.push(s, a, l); if (i < S && j < R) { const o = l * (S + 1) * (R + 1) + i * (R + 1) + j; idx.push(o, o + 1, o + R + 1, o + 1, o + R + 2, o + R + 1); }
  }
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('aS', new THREE.Float32BufferAttribute(at, 3)); g.setIndex(idx); g.computeVertexNormals();
  const m = new THREE.ShaderMaterial({ ...add, side: THREE.DoubleSide, uniforms: u,
    vertexShader: `attribute vec3 aS;uniform float uE,uT;varying vec3 vN,vV,vS;void main(){vS=aS;vec3 p=position;p.xy*=1.+.04*sin(p.z*.9-uT*31.+aS.y*3.)*aS.x;p.z=mix(p.z,p.z*(.35+.65*uE),step(0.,p.z));vec4 mv=modelViewMatrix*vec4(p,1.);vN=normalMatrix*normal;vV=-mv.xyz;gl_Position=projectionMatrix*mv;}`,
    fragmentShader: `uniform float uE,uT;uniform vec3 uTint;varying vec3 vN,vV,vS;${NOISE}
void main(){float s=vS.x,l=vS.z;vec3 N=normalize(vN),W=normalize(vV);float nv=abs(dot(N,W)),rim=1.-nv;vec2 e=vec2(cos(vS.y),sin(vS.y));
 float f=fbm(vec3(e*3.2,s*5.-uT*7.),${[2, 3, 4][quality.detail]}),st=vnoise(vec3(e*11.,s*2.6-uT*9.));
 float front=exp(-s*7.),tail=smoothstep(1.,.25,s);
 vec3 hot=mix(vec3(1.,.20,.10),vec3(1.,.62,.30),front);vec3 col=mix(hot,vec3(1.,.17,.26),l*.7*(1.-front*.6));
 float str=smoothstep(.35,.9,f*.7+st*.5);
 float I=(pow(rim,2.4)*(.9+front*2.2)+front*front*.35)*(.35+str*1.5)+str*str*.42*tail;
 I*=smoothstep(0.,mix(.3,.5,l),nv)*tail*mix(1.05,.55,l)*smoothstep(0.,.35,uE)*(.35+uE*1.0);
 col=mix(col,vec3(1.3,1.05,.85),clamp(front*rim*1.1*(1.-l*.5),0.,1.));gl_FragColor=vec4(col*uTint*I*1.35,1.);}` });
  const shell = new THREE.Mesh(g, m); shell.frustumCulled = false; shell.renderOrder = 22;
  const sm = new THREE.ShaderMaterial({ ...add, side: THREE.DoubleSide, uniforms: u, vertexShader: `attribute vec4 aS;uniform float uE,uT;varying vec2 vQ;varying float vA;varying float vH;
void main(){float k=fract(aS.x+uT*(.9+aS.y*1.5));float a=aS.z*6.2832,r=mix(1.2,5.6,sqrt(aS.w));vec3 p=vec3(cos(a)*r,sin(a)*r*.75,-5.+k*48.);p.xy*=1.+k*.45;p.xy+=vec2(sin(uT*9.+aS.x*40.),cos(uT*8.+aS.y*40.))*.35*k;
 vec4 A=modelViewMatrix*vec4(p,1.),B=modelViewMatrix*vec4(p+vec3(cos(a)*.12,sin(a)*.12,1.)*(1.2+aS.y*3.2),1.);vec4 c=position.x<.5?A:B;vec2 e=(B.xy-A.xy);e=length(e)>1e-5?normalize(e):vec2(1.,0.);
 c.xy+=vec2(-e.y,e.x)*position.y*length(modelMatrix[0].xyz)*(.022+.03*aS.w);gl_Position=projectionMatrix*c;vQ=position.xy;vH=aS.y;vA=smoothstep(0.,.08,k)*pow(1.-k,1.6)*smoothstep(aS.x*.6,aS.x*.6+.3,uE);}`,
    fragmentShader: `varying vec2 vQ;varying float vA,vH;void main(){gl_FragColor=vec4(mix(vec3(6.,1.9,.4),vec3(8.,4.6,2.),vH)*vA*max(0.,1.-vQ.y*vQ.y)*max(0.,1.-vQ.x)*smoothstep(0.,.1,vQ.x),1.);}` });
  const sparks = new THREE.Mesh(quadStrip([50, 90, 150][quality.detail], 4, 31), sm); sparks.frustumCulled = false; sparks.renderOrder = 23;
  group.add(shell, sparks); group.visible = false; return { group, u };
}

// ---- Kanat ucu buhar izleri: dünya uzayında şerit, konumlar gemiye göre yazılır ----
export function createTrails() {
  const N = 48, n = N * 4, pos = new Float32Array(n * 3), dir = new Float32Array(n * 3), inf = new Float32Array(n * 3), idx = [], H = [new Float32Array(N * 3), new Float32Array(N * 3)], A = new Float32Array(N);
  for (let t = 0; t < 2; t++) for (let i = 0; i < N; i++) { const o = (t * N + i) * 2; inf.set([-1, i / (N - 1), 0], o * 3); inf.set([1, i / (N - 1), 0], o * 3 + 3); if (i < N - 1) idx.push(o, o + 1, o + 2, o + 1, o + 3, o + 2); }
  const g = new THREE.BufferGeometry(), B = (k, a, s) => { const b = new THREE.BufferAttribute(a, s); b.setUsage(THREE.DynamicDrawUsage); g.setAttribute(k, b); return b; }, aP = B('position', pos, 3), aD = B('aDir', dir, 3), aI = B('aI', inf, 3); g.setIndex(idx);
  const u = { uRel: { value: V() }, uCol: { value: new THREE.Color(1, 1, 1) } };
  const m = new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, uniforms: u, vertexShader: `attribute vec3 aDir,aI;uniform vec3 uRel;varying vec3 vI;void main(){vec3 p=position+uRel;vec3 s=cross(aDir,p);float l=length(s);s=l>1e-4?s/l:vec3(0.);p+=s*aI.x*(.10+aI.y*1.5);vI=aI;gl_Position=projectionMatrix*vec4(mat3(viewMatrix)*p,1.);}`,
    fragmentShader: `uniform vec3 uCol;varying vec3 vI;void main(){float e=max(0.,1.-vI.x*vI.x);gl_FragColor=vec4(uCol,e*e*vI.z*max(0.,1.-vI.y)*smoothstep(0.,.03,vI.y));}` });
  const mesh = new THREE.Mesh(g, m); mesh.frustumCulled = false; mesh.renderOrder = 18; mesh.visible = false; let acc = 0, live = false;
  return { mesh, u, reset() { live = false; A.fill(0); },
    // tips: iki dünya konumu; strength 0..1
    update(dt, tips, ship, strength, spd) {
      if (!live) { for (let t = 0; t < 2; t++) for (let i = 0; i < N; i++) tips[t].toArray(H[t], i * 3); live = true; }
      acc += spd * dt; const push = acc > 5; if (push) { acc = 0; A.copyWithin(1, 0, N - 1); } A[0] = strength;
      for (let t = 0; t < 2; t++) { const h = H[t]; if (push) h.copyWithin(3, 0, (N - 1) * 3); tips[t].toArray(h, 0);
        for (let i = 0; i < N; i++) { const o = (t * N + i) * 2, j = Math.min(i, N - 2), x = h[i * 3] - ship.x, y = h[i * 3 + 1] - ship.y, z = h[i * 3 + 2] - ship.z, a = h[j * 3] - h[j * 3 + 3], b = h[j * 3 + 1] - h[j * 3 + 4], c = h[j * 3 + 2] - h[j * 3 + 5], l = 1 / (Math.hypot(a, b, c) || 1); for (let k = 0; k < 2; k++) { aP.setXYZ(o + k, x, y, z); aD.setXYZ(o + k, a * l, b * l, c * l); aI.setZ(o + k, A[i]); } } }
      aP.needsUpdate = aD.needsUpdate = aI.needsUpdate = true;
    } };
}
