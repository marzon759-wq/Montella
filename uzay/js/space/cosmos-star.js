import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { rng, seedOf, smooth, clamp, lerp } from '../core/util.js';
import { kelvin } from './cosmos-sky.js';

// Yıldız: fotosfer küresi + ışın başına çözülen taç/fışkırma kabuğu + plazma kemerleri + örtülmeyi bilen parıltı.
const NS = 12;
const SURF = /* glsl */`
varying vec3 vP;uniform vec3 uCam,uHot,uMid,uDeep;uniform float uTime,uGain,uPix,uAct;uniform vec4 uSpot[NS];uniform vec2 uSpin[NS];
${NOISE}
// Kaynayan hücreler: 2x2x2 arama, noktalar yavaşça gezinir
vec2 cells(vec3 p,float t){vec3 i=floor(p-.5);float a=9.,b=9.;
 for(int x=0;x<2;x++)for(int y=0;y<2;y++)for(int z=0;z<2;z++){vec3 c=i+vec3(float(x),float(y),float(z));vec3 h=hash33(c);
  vec3 q=c+.5+.34*sin(h*6.283+t*(.6+h.yzx))-p;float d=dot(q,q);if(d<a){b=a;a=d;}else if(d<b)b=d;}
 return sqrt(vec2(a,b));}
float gran(vec3 p,float t){// kenarları kırıklı, ortası kabarık tanecik
 p+=(vec3(vnoise(p*1.9),vnoise(p*1.9+13.),vnoise(p*1.9+29.))-.5)*.75;vec2 c=cells(p,t);float e=c.y-c.x;
 return (.30+.70*smoothstep(0.,.42,e))*(1.18-c.x*.95)*(.72+.5*vnoise(p*3.7+t*.6));}
void main(){
 vec3 n=normalize(vP),V=normalize(uCam-vP);float dist=length(uCam-vP),mu=clamp(dot(n,V),0.,1.);
 float foot=dist*uPix/max(mu,.12);// pikselin yüzeydeki izi (R biriminde)
 float t=uTime;
 // Büyük ölçekli akış
 vec3 fl=vec3(vnoise(n*5.+t*.02),vnoise(n*5.+17.-t*.017),vnoise(n*5.+41.+t*.013))-.5;
 float big=fbm(n*3.1+fl*.8+t*.008,4),act=fbm(n*vec3(3.4,6.,3.4)+fl*1.5+9.,5);
 // Etkin bölgeler / lekeler
 float um=0.,pen=0.,fac=0.,ang=0.;
 for(int i=0;i<NS;i++){vec3 d=n-uSpot[i].xyz;float s=uSpot[i].w,r2=dot(d,d);if(r2>s*s*30.)continue;
  float r=sqrt(r2)/s;vec3 e=normalize(d+1e-5);float a=atan(dot(e,cross(uSpot[i].xyz,vec3(0.,1.,0.))),e.y);
  float wob=(vnoise(vec2(a*2.2+uSpin[i].x,uSpin[i].x))-.5)*.35+(vnoise(n*(3./s))-.5)*.5;
  float rr=r+wob*.6;um=max(um,1.-smoothstep(.36,.50,rr));
  float fb=vnoise(vec2(a*15.,r*2.2-t*.10+uSpin[i].x*3.));
  float p=1.-smoothstep(.86,1.12,rr+(fb-.5)*.34);if(p>pen){pen=p;ang=fb;}
  fac+=exp(-r*r*.16)*.8;}
 fac=min(fac,1.4);
 // Tanecikler: üç ölçek, uzaklıkla söner
 float k0=smoothstep(.055,.014,foot),k1=smoothstep(.016,.0045,foot),k2=smoothstep(.0052,.0014,foot);
 vec3 q=n+fl*.05;
 float g=.62,s0=.62;
 s0=fbm(q*19.+vec3(0.,t*.05,0.),4)*1.24;g=mix(.62,s0,.75);
 float g0=k0>0.?gran(q*21.,t*.10):.6;g=mix(g,g*.62+g0*.40,k0*.55);
 if(k1>0.){float a=gran(q*74.+fl*3.,t*.22);g=mix(g,g*.40+a*.62,k1*.75);}
#if DETAIL>0
 if(k2>0.){float a=gran(q*230.+fl*7.,t*.4);g=mix(g,g*.55+a*.50,k2*.7);}
#endif
 // Manyetik ağ ve parlak plajlar
 float net=1.-abs(vnoise(q*27.+fl*4.+t*.01)*2.-1.);net=pow(net,5.);
 float pl=smoothstep(.50,.74,act+fac*.16);
 float I=.42+.95*g*g+.35*(big-.45);
 I+=pl*(.30+.95*g)*(.5+.9*net)*uAct;
 // koyu ipliksi fışkırmalar (diskin önünde)
 float fi=abs(fbm(n*vec3(5.,8.,5.)+fl*2.+61.,5)-.47);float fil=(1.-smoothstep(.0,.020,fi))*smoothstep(.45,.62,vnoise(n*4.+33.));
 I*=1.-.50*fil*uAct;
 I=mix(I,I*.40+.30*ang,pen);I=mix(I,.055+.05*g,um);
 // Kenar kararması: kırmızı kanal daha az kararır
 vec3 ld=1.-vec3(.46,.62,.80)*(1.-mu)-vec3(.06,.10,.12)*(1.-mu)*(1.-mu);
 float x=clamp(I,0.,2.4);
 vec3 c=mix(uDeep,uMid,smoothstep(.05,.85,x));c=mix(c,uHot,smoothstep(.75,1.9,x));
 c*=(.09+x*x*1.05)*ld;
 // Kromosfer: kenarda ince akkor zar
 c+=uMid*vec3(1.1,.62,.5)*pow(1.-mu,5.)*.55*(.6+.8*vnoise(q*34.));
 gl_FragColor=vec4(c*uGain,1.);}`;

const COR = /* glsl */`
varying vec3 vP;uniform vec3 uCam,uCol,uMid,uDeep;uniform float uTime,uGain,uCor,uAct;
${NOISE}
void main(){
 vec3 rd=normalize(vP-uCam);float tc=max(-dot(uCam,rd),0.);vec3 c=uCam+rd*tc;float b=length(c);vec3 n=c/b;float x=b-1.;
 if(x<-.004)discard;x=max(x,0.);
 float t=uTime,fade=1.-smoothstep(1.6,RC-1.,b);fade*=fade;
 // Taç: manyetik flamalar; ekvatorda uzun, kutupta ince tüyler
 float eq=1.-n.y*n.y;
 float s1=vnoise(n*2.3+vec3(0.,t*.012,0.)+x*.10),s2=vnoise(n*7.+vec3(t*.02)-x*.35),s3=vnoise(n*vec3(24.,9.,24.)+x*.5-t*.03);
 float st=smoothstep(.30,.80,s1)*(.45+.9*s2)*mix(.35,1.,eq)+.22*s3*s3;
 float ray=pow(max(s2,0.),3.)*exp(-x*.8);
 float I=exp(-x*13.)*.55+exp(-x*3.6)*(.10+.34*st)+st*.085/(b*b)+ray*.07/(b*b*b);
 I*=mix(.10,1.,smoothstep(0.,.5,tc));
 vec3 col=uCol*I*fade*uCor;
 // Kenardaki fışkırmalar: manyetik iplikler boyunca asılı plazma
 if(x<.40){
  {
   vec3 w=vec3(vnoise(n*8.+vec3(0.,0.,x*11.-t*.09)),vnoise(n*8.+21.+vec3(x*11.-t*.07,0.,0.)),vnoise(n*8.+47.-vec3(0.,x*9.+t*.05,0.)))-.5;
   float m=smoothstep(.55,.88,vnoise((n+w*(.05+x*.35))*vec3(3.3,4.6,3.3)+uAct*7.+t*.006));
   float top=.03+.27*m*(.45+.9*vnoise(n*17.+w*2.+t*.03));
   vec3 q=n*24.+w*(2.2+x*16.);
   float f=fbm(q+x*3.-t*.06,FO);f=1.-abs(f*2.-.95)*2.1;f=max(f,0.);f*=f;
   float hol=1.-.75*smoothstep(.05,.0,abs(x-top*.38)-.02)*smoothstep(.35,.7,vnoise(n*11.+5.));// kemer boşluğu
   float en=smoothstep(top,top*.15,x)*smoothstep(.0,.35,m);
   col+=mix(uDeep*1.5,uMid,.25+.6*f)*en*(f*f*2.1+.10)*hol*uGain*mix(.5,1.25,smoothstep(.05,1.2,tc));}
  // spiküller
  float sp=exp(-x*(170.-80.*vnoise(n*60.+t*.12)))*(.35+.8*vnoise(n*vec3(130.)+t*.2));
  col+=(uMid*.8+uDeep*.6)*sp*uGain;}
 gl_FragColor=vec4(col,1.);}`;

const GLARE = /* glsl */`
varying vec2 vQ;uniform vec3 uCol;uniform float uVis,uHalf,uAmp,uCover,uFull;
void main(){float r=length(vQ);if(r>1.)discard;float e=1.-r;e*=e;
 float d=max(r-uHalf,0.);// disk kenarından uzaklık
 float core=.010/(d*d*9.+.010)*.55+.0022/(d*d+.0035)*.16;
 // altı kollu ince kırınım, hafif dönük
 float a=atan(vQ.y,vQ.x)+.21;float sp=0.;
 for(int i=0;i<3;i++){float k=a+float(i)*1.0472;float off=abs(sin(k))*r;sp+=exp(-off*off*mix(90000.,9000.,r))*exp(-d*7.);}
 float st=exp(-vQ.y*vQ.y*52000.)*exp(-abs(vQ.x)*3.6)*.10;
 float ring=exp(-pow((r-.46)*34.,2.))*.0035;
 vec3 c=uCol*(core+sp*.10*uCover+st*uCover)+vec3(.45,.6,1.)*ring;
 c*=mix(smoothstep(uHalf*.55,uHalf*1.35+.01,r),1.,uFull);
 gl_FragColor=vec4(c*e*uVis*uAmp,1.);}`;

export function createStar(ctx, def, id) {
  const R = def.radius, det = ctx.quality.detail, group = new THREE.Group(), body = new THREE.Group(); group.add(body);
  const rand = rng(seedOf(id)), T = def.tempK, base = kelvin(T), red = clamp((4200 - T) / 1800), tint = new THREE.Color(def.color);
  body.rotation.z = def.tilt * Math.PI / 180;
  // Renk rampası: gerçek kara cisim + def.color ile sinematik ton
  const sat = 1.45 - red * .45, mid = new THREE.Color(1, Math.pow(tint.g, sat), Math.pow(tint.b, sat)), deep = new THREE.Color(.62, mid.g * .20, mid.b * .10), hot = new THREE.Color(1, Math.sqrt(mid.g) * 1.04, Math.sqrt(mid.b) * 1.12);
  const spots = [], spin = [], S = new THREE.Vector3();
  for (let i = 0; i < NS; i++) { // çiftler hâlinde ±8–32° enlemlerde
    if (i % 2 === 0) { const lat = (i % 4 ? -1 : 1) * (8 + rand() * 24) * Math.PI / 180, lon = i / NS * 6.283 + rand() * .8; S.set(Math.cos(lat) * Math.cos(lon), Math.sin(lat), Math.cos(lat) * Math.sin(lon)); }
    const s = (.022 + rand() * rand() * .042) * (1 + red * .9) * (i % 2 ? .62 : 1), v = S.clone(); if (i % 2) v.add(new THREE.Vector3(-S.z, .12, S.x).multiplyScalar(.13)).normalize();
    spots.push(new THREE.Vector4(v.x, v.y, v.z, s)); spin.push(new THREE.Vector2(rand() * 40, 0));
  }
  const cam = new THREE.Vector3(1e4, 0, 0), time = { value: 0 }, gain = { value: 1 }, uCam = { value: cam }, uMid = { value: mid }, uDeep = { value: deep }, act = { value: 1 + red * .35 };
  const surf = new THREE.ShaderMaterial({ defines: { NS, DETAIL: det }, uniforms: { uCam, uTime: time, uGain: gain, uHot: { value: hot }, uMid, uDeep, uAct: act, uPix: { value: .001 }, uSpot: { value: spots }, uSpin: { value: spin } },
    vertexShader: 'varying vec3 vP;void main(){vP=position;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}', fragmentShader: SURF });
  const ball = new THREE.Mesh(new THREE.SphereGeometry(1, det ? 160 : 112, det ? 96 : 64), surf); ball.scale.setScalar(R); body.add(ball);

  // Taç kabuğu: derinliği yıldız merkezine sabitlenir ki öndeki gezegenler örtsün, arkadakiler örtmesin
  const RC = 6.5, cor = { value: 1 };
  const corona = new THREE.Mesh(new THREE.SphereGeometry(RC, 48, 32), new THREE.ShaderMaterial({ defines: { RC: RC.toFixed(1), FO: 3 + det },
    uniforms: { uCam, uTime: time, uGain: gain, uCor: cor, uAct: act, uCol: { value: base.clone().lerp(mid, .30 + red * .4) }, uMid, uDeep },
    vertexShader: 'varying vec3 vP;void main(){vP=position;vec4 p=projectionMatrix*modelViewMatrix*vec4(position,1.);vec4 c=projectionMatrix*modelViewMatrix*vec4(0.,0.,0.,1.);if(c.w>1.35*length(modelViewMatrix[0].xyz))p.z=c.z/c.w*p.w;gl_Position=p;}',
    fragmentShader: COR, side: THREE.BackSide, transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor }));
  corona.scale.setScalar(R); corona.renderOrder = -20; body.add(corona);

  // Plazma kemerleri: leke çiftlerinin üstünde örneklenmiş borular
  const seg = [22, 32, 44][det], sides = 3, per = [12, 24, 30][det], N = NS / 2 * per, pos = [], idx = [];
  for (let i = 0; i <= seg; i++) for (let j = 0; j <= sides; j++) pos.push(i / seg, j / sides, 0);
  for (let i = 0; i < seg; i++) for (let j = 0; j < sides; j++) { const a = i * (sides + 1) + j, b = a + sides + 1; idx.push(a, b, a + 1, b, b + 1, a + 1); }
  const lg = new THREE.InstancedBufferGeometry(); lg.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); lg.setIndex(idx); lg.instanceCount = N;
  const aC = new Float32Array(N * 3), aA = new Float32Array(N * 3), aP = new Float32Array(N * 4), v = new THREE.Vector3(), w = new THREE.Vector3(), up = new THREE.Vector3();
  for (let i = 0; i < N; i++) {
    const p = Math.floor(i / per) * 2, a = spots[p], b = spots[p + 1], f = (i % per) / per;
    v.set(a.x + b.x, a.y + b.y, a.z + b.z).normalize(); w.set(b.x - a.x, b.y - a.y, b.z - a.z).normalize(); up.crossVectors(v, w);
    v.addScaledVector(up, (f - .5) * .15 + (rand() - .5) * .012).normalize(); w.addScaledVector(up, (rand() - .5) * .16).normalize();
    v.toArray(aC, i * 3); w.toArray(aA, i * 3); const wd = .04 + rand() * .06; aP.set([wd, wd * (1 + rand() * .55), .0006 + rand() * rand() * .0017, rand() * 50], i * 4);
  }
  lg.setAttribute('aC', new THREE.InstancedBufferAttribute(aC, 3)); lg.setAttribute('aA', new THREE.InstancedBufferAttribute(aA, 3)); lg.setAttribute('aP', new THREE.InstancedBufferAttribute(aP, 4));
  const loops = new THREE.Mesh(lg, new THREE.ShaderMaterial({ uniforms: { uCam, uTime: time, uGain: gain, uMid, uHot: { value: hot } },
    vertexShader: /* glsl */`attribute vec3 aC,aA;attribute vec4 aP;varying vec4 vU;varying float vF;uniform vec3 uCam;uniform float uTime;
     vec3 arc(float u,vec3 s){float a=u*3.14159;float br=1.+.05*sin(uTime*.35+aP.w);return normalize(aC+aA*aP.x*cos(a)*(1.+.30*sin(a)))*.997+(aC+s*.35*sin(aP.w))*aP.y*br*sin(a);}
     void main(){vec3 s=cross(aC,aA);float u=position.x;vec3 c=arc(u,s),T=normalize(arc(u+.02,s)-arc(u-.02,s)),B=normalize(cross(T,s)+1e-5),M=cross(T,B);
      float an=position.y*6.28318;vec3 n=B*cos(an)+M*sin(an);float r=max(aP.z*(1.+.8*sin(u*3.14159)),length(uCam-c)*.0011);vec3 P=c+n*r;
      vU=vec4(u,aP.w,sin(u*3.14159),aP.z/r);vF=abs(dot(n,normalize(uCam-P)));gl_Position=projectionMatrix*modelViewMatrix*vec4(P,1.);}`,
    fragmentShader: /* glsl */`varying vec4 vU;varying float vF;uniform vec3 uMid,uHot;uniform float uTime,uGain;${NOISE}
     void main(){float s=vU.x<.5?vU.x:1.-vU.x;float n=vnoise(vec2(s*22.-uTime*.9,vU.y))*vnoise(vec2(s*60.-uTime*1.8,vU.y+9.));
      float life=.55+.45*sin(uTime*.12+vU.y*3.);float a=vF*vF*(.16+2.0*n)*(1.-.55*vU.z)*life*min(vU.w*1.6,1.);gl_FragColor=vec4(mix(uMid,uHot,.35+.5*(1.-vU.z))*a*3.6*smoothstep(0.,.05,s)*uGain,1.);}`,
    transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor }));
  loops.scale.setScalar(R); loops.frustumCulled = false; loops.renderOrder = -19; body.add(loops);

  // Mercek parıltısı
  const gu = { uCol: { value: base.clone().lerp(mid, .3 + red * .4) }, uVis: { value: 0 }, uHalf: { value: 0 }, uAmp: { value: 1 }, uCover: { value: 1 }, uFull: { value: 1 }, uSize: { value: 1 } };
  const glare = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), new THREE.ShaderMaterial({ uniforms: gu,
    vertexShader: 'varying vec2 vQ;uniform float uSize;void main(){vQ=position.xy;vec4 c=projectionMatrix*modelViewMatrix*vec4(0.,0.,0.,1.);if(c.w<=0.){gl_Position=vec4(2.,2.,2.,1.);return;}c/=c.w;gl_Position=vec4(c.xy+position.xy*uSize*vec2(projectionMatrix[0][0],projectionMatrix[1][1]),.5,1.);}',
    fragmentShader: GLARE, transparent: true, depthTest: false, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor }));
  glare.frustumCulled = false; glare.renderOrder = 900; group.add(glare);

  // Kamera bağımlı değerler, tam çizim anında (gemi kamerayı cosmos'tan sonra sürer)
  const cw = new THREE.Vector3(), inv = new THREE.Matrix4(), dS = new THREE.Vector3(), dB = new THREE.Vector3(); let vis = 1;
  function sync(renderer, camera) {
    cw.setFromMatrixPosition(camera.matrixWorld); inv.copy(ball.matrixWorld).invert(); cam.copy(cw).applyMatrix4(inv);
    const d = Math.max(cam.length(), 1.001), k = smooth(1.5, 14, d), far = smooth(12, 50, d);
    gain.value = lerp(.95, 2.2, k) + far * 7; cor.value = lerp(.22, 1.05, smooth(1.02, 3.2, d)) + far * 1.2;
    surf.uniforms.uPix.value = 2 / (camera.projectionMatrix.elements[5] * renderer.domElement.height);
  }
  function occlusion() { // yıldız diskinin gezegenlerce örtülmeyen kesri (açısal daire-daire)
    const L = cw.length(), as = Math.asin(Math.min(R / Math.max(L, R * 1.0001), 1)); dS.copy(cw).multiplyScalar(-1 / Math.max(L, 1)); let f = 1;
    for (const b of ctx.state.bodies) {
      if (b.def === def) continue; dB.copy(b.position).sub(cw); const l = dB.length(); if (l > L + b.radius) continue;
      const ab = Math.asin(Math.min(b.radius / Math.max(l, b.radius * 1.0001), 1)), an = Math.acos(clamp(dB.dot(dS) / l, -1, 1));
      const lo = Math.abs(ab - as), hi = ab + as; if (an >= hi) continue;
      const mx = ab >= as ? 1 : (ab * ab) / (as * as); f *= 1 - mx * (1 - smooth(lo, hi, an));
    }
    return f;
  }
  ball.onBeforeRender = (r, s, c) => { sync(r, c); surf.uniformsNeedUpdate = true; };
  corona.onBeforeRender = (r, s, c) => { sync(r, c); corona.material.uniformsNeedUpdate = true; };
  loops.onBeforeRender = () => { loops.material.uniformsNeedUpdate = true; };
  glare.onBeforeRender = (r, s, c) => {
    sync(r, c); const d = cw.length() / R, ta = 1 / Math.sqrt(Math.max(d * d - 1, .01)); vis = occlusion();
    const size = clamp(.34 + ta * 1.9, .34, 1.7), near = 1 - smooth(2.2, 1.15, d);
    gu.uSize.value = size; gu.uHalf.value = Math.min(ta / size, .95); gu.uCover.value = smooth(.18, .05, ta) * vis;
    gu.uVis.value = Math.pow(vis, 1.3) * near; gu.uFull.value = vis * vis; gu.uAmp.value = lerp(1.0, .15, smooth(.05, .3, ta)) * (1 - red * .25); glare.material.uniformsNeedUpdate = true;
  };
  return {
    group,
    update(dt, t) { time.value = t % 3000; body.rotation.y += def.spin * dt * .5; loops.visible = cam.length() < 14; },
    dispose() { [ball, corona, loops, glare].forEach((m) => { m.geometry.dispose(); m.material.dispose(); }); },
  };
}
