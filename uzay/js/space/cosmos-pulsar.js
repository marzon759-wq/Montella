import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { rng, smooth } from '../core/util.js';

// Atarca: küçük akkor nötron yıldızı, iki tarama ışını, manyetik alan çizgileri, Chandra görüntüsündeki gibi
// ekvator rüzgârı halkaları ve kutup jetleri. Ölçekler "sanatçı yorumu"; dönme görünür olsun diye 30 yerine 1,2 Hz.
const HZ = 1.2, BR = 1500; // sınır küresi
const VOL = /* glsl */`
varying vec3 vP;uniform vec3 uCam,uMag;uniform mat3 uRot;uniform float uTime;
${NOISE}
// Işın demeti: bakış ışını ile yarı doğru arasındaki en yakın nokta
float ax;
float beam(vec3 o,vec3 d,vec3 a,float w0,float sp,out float y){
 float k=dot(d,a),den=max(1.-k*k,2e-3);float t=(k*dot(o,a)-dot(o,d))/den;t=max(t,0.);vec3 c=o+d*t;y=dot(c,a);
 if(y<0.){t=max(-dot(o,d),0.);c=o+d*t;y=max(dot(c,a),0.);}
 float r=length(c-a*y),w=w0+y*sp;ax=smoothstep(.02,.45,den);return exp(-r*r/(w*w))*min(1./sqrt(den),2.);}
void main(){
 vec3 rd=uRot*normalize(vP-uCam),ro=uRot*uCam;// y = dönme ekseni; birim: yarıçap
 vec3 col=vec3(0.);
 // Halkalı rüzgâr (torus) + dalgacıklar: adımlı hacim
 float b=dot(ro,rd),c=dot(ro,ro)-RB*RB,h=b*b-c;
 if(h>0.){float q=sqrt(h),t0=max(-b-q,0.),t1=-b+q;
  // yalnız ekvator dilimini izle
  float iy=1./(abs(rd.y)<1e-3?1e-3:rd.y),ta=(-HT-ro.y)*iy,tb=(HT-ro.y)*iy;t0=max(t0,min(ta,tb));t1=min(t1,max(ta,tb));
  if(t1>t0){float ds=(t1-t0)/float(STEPS),t=t0+ds*hash12(gl_FragCoord.xy+fract(uTime*3.)*47.);
   for(int i=0;i<STEPS;i++){vec3 p=ro+rd*t;float r=length(p.xz),y=p.y;
    float hh=.20+r*.105,v=exp(-y*y/(hh*hh));
    float a=vnoise(vec3(p.xz/max(r,.1)*2.4,r*.35-uTime*.16));
    float in1=exp(-pow((r-3.1-.25*a)*2.6,2.))*1.5;// iç halka
    float rp=.5+.5*sin(r*3.4-uTime*2.1+a*5.);// dışa akan dalgacıklar
    float to=exp(-pow((r-7.6)/2.7,2.))*(.35+.95*rp*rp*a+.5*a);
    float w=smoothstep(1.2,3.,r)*exp(-r*.20)*.26*rp;
    float n=.55+.9*vnoise(p*1.7+vec3(0.,0.,-uTime*.2));
    // Görecelik parlaması: bize yaklaşan taraf parlak
    float dop=1.+.75*dot(vec3(-p.z,0.,p.x)/max(r,.1),-rd);
    float e=(in1+to*n+w)*v*dop*smoothstep(RB,RB*.62,r)*smoothstep(.0,1.8,t);
    col+=mix(vec3(.30,.52,1.),vec3(.72,.55,1.),smoothstep(5.,11.,r))*e*min(ds,3.);t+=ds;}
   col*=.105;}}
 // Kutup jetleri: kıvrılan, düğümlü
 for(int i=0;i<2;i++){float s=i==0?1.:-1.,y;vec3 a=normalize(vec3(.05*sin(uTime*.13)*s,s,.07));float j=beam(ro,rd,a,.085,.030,y);
  float kn=mix(1.,.35+1.3*vnoise(vec2(y*.9-uTime*1.6,s*5.)),ax);float w=beam(ro,rd,a,.26,.085,y);
  col+=vec3(.46,.66,1.)*(j*kn*.42*exp(-y*.12)+w*.055*exp(-y*.16))*smoothstep(.3,1.5,y)*(i==0?1.:.6);}
 // Deniz feneri ışınları
 vec3 m=uRot*uMag;
 for(int i=0;i<2;i++){float y;vec3 a=i==0?m:-m;float al=dot(normalize(ro),a);
  float dim=1.-.72*smoothstep(.93,1.,al);// ışın kameraya döndüğünde yumuşat
  float f=beam(ro,rd,a,.040,.021,y),g=beam(ro,rd,a,.13,.075,y);
  float st=mix(1.,.75+.5*vnoise(vec2(y*1.3-uTime*9.,float(i)*7.)),ax);
  col+=(vec3(.75,.88,1.)*f*st*1.9*exp(-y*.12)+vec3(.28,.48,1.)*g*st*.26*exp(-y*.15))*smoothstep(.15,.9,y)*dim*smoothstep(26.,12.,y);}
 // Yıldızın kendi ışıltısı
 float tc=max(-dot(ro,rd),0.);float d=length(ro+rd*tc);
 col+=vec3(.62,.78,1.)*(exp(-max(d-.42,0.)*5.5)*.55+.012/(d*d*d+.02))*smoothstep(.2,1.4,length(ro));
 gl_FragColor=vec4(min(col,vec3(16.)),1.);}`;

export function createPulsar(ctx, def) {
  const group = new THREE.Group(), det = ctx.quality.detail, U = def.radius, RB = 14, rand = rng(9), r0 = .42;
  const tilt = new THREE.Euler(def.tilt * Math.PI / 180, 0, -.42), q = new THREE.Quaternion().setFromEuler(tilt);
  const rot = new THREE.Matrix3().setFromMatrix4(new THREE.Matrix4().makeRotationFromQuaternion(q.clone().invert()));
  const uCam = { value: new THREE.Vector3(0, 0, 9) }, uTime = { value: 0 }, uMag = { value: new THREE.Vector3(0, 1, 0) }, uB = { value: 1 };
  const add = { transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor };
  const spinG = new THREE.Group(), magG = new THREE.Group(); group.quaternion.identity(); const axis = new THREE.Group(); axis.quaternion.copy(q); axis.add(spinG); spinG.add(magG); magG.rotation.z = .72; group.add(axis);

  // Nötron yıldızı: mavi-beyaz kabuk, manyetik kutuplarda sıcak lekeler
  const star = new THREE.Mesh(new THREE.SphereGeometry(r0 * U, 64, 40), new THREE.ShaderMaterial({ uniforms: { uTime, uB },
    vertexShader: 'varying vec3 vN,vV,vO;void main(){vO=normalize(position);vN=normalize(normalMatrix*normal);vec4 p=modelViewMatrix*vec4(position,1.);vV=-p.xyz;gl_Position=projectionMatrix*p;}',
    fragmentShader: `varying vec3 vN,vV,vO;uniform float uTime,uB;${NOISE}void main(){float mu=clamp(dot(normalize(vN),normalize(vV)),0.,1.);vec3 o=normalize(vO);
     float cr=fbm(o*7.,5),c=1.-abs(vnoise(o*11.+cr*2.)*2.-1.);c=pow(c,7.);float cap=smoothstep(.80,.97,abs(o.y));
     vec3 k=mix(vec3(.16,.34,.95),vec3(.55,.78,1.25),smoothstep(.3,.7,cr))*(1.1+.9*mu)+vec3(.8,.92,1.15)*(c*1.5+cap*7.)+vec3(.35,.6,1.2)*pow(1.-mu,2.5)*2.6;gl_FragColor=vec4(k*uB,1.);}` }));
  magG.add(star);

  // Dipol alan çizgileri: r = L sin²θ, örneklenmiş ince borular
  const seg = [26, 38, 52][det], sides = 3, shells = [1.6, 2.6, 4.2], per = [7, 9, 12][det], N = shells.length * per, pos = [], idx = [];
  for (let i = 0; i <= seg; i++) for (let j = 0; j <= sides; j++) pos.push(i / seg, j / sides, 0);
  for (let i = 0; i < seg; i++) for (let j = 0; j < sides; j++) { const a = i * (sides + 1) + j, b = a + sides + 1; idx.push(a, b, a + 1, b, b + 1, a + 1); }
  const lg = new THREE.InstancedBufferGeometry(), aL = new Float32Array(N * 3); lg.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); lg.setIndex(idx); lg.instanceCount = N;
  for (let i = 0; i < N; i++) aL.set([shells[i % 3] * (.94 + rand() * .12), (Math.floor(i / 3) + (i % 3) * .33) / per * 6.2832, rand() * 50], i * 3);
  lg.setAttribute('aL', new THREE.InstancedBufferAttribute(aL, 3));
  const uLc = { value: new THREE.Vector3() };
  const lines = new THREE.Mesh(lg, new THREE.ShaderMaterial({ ...add, uniforms: { uTime, uCam: uLc },
    vertexShader: `attribute vec3 aL;varying vec3 vU;varying float vF;uniform vec3 uCam;
     vec3 fl(float u){float a=asin(sqrt(${r0.toFixed(2)}/aL.x)),th=mix(a,3.14159-a,u),s=sin(th),r=aL.x*s*s;return r*vec3(s*cos(aL.y),cos(th),s*sin(aL.y));}
     void main(){float u=position.x;vec3 c=fl(u),T=normalize(fl(u+.004)-fl(u-.004)),S=normalize(vec3(-sin(aL.y),0.,cos(aL.y))),B=cross(T,S);float a=position.y*6.28318;vec3 n=S*cos(a)+B*sin(a);
     float w=max(.006,length(uCam-c)*.0013);vec3 P=c+n*w;vU=vec3(u,aL.z,aL.x);vF=abs(dot(n,normalize(uCam-P)));gl_Position=projectionMatrix*modelViewMatrix*vec4(P*${U.toFixed(1)},1.);}`,
    fragmentShader: `varying vec3 vU;varying float vF;uniform float uTime;${NOISE}void main(){float s=min(vU.x,1.-vU.x);float p=vnoise(vec2(s*16.-uTime*2.4,vU.y));p=p*p*p;
     float e=exp(-s*7.);gl_FragColor=vec4(mix(vec3(.16,.34,1.),vec3(.62,.80,1.),e)*(.10+1.5*p+.9*e)*vF*(1.7/(1.+vU.z*.5)),1.);}` }));
  lines.frustumCulled = false; lines.renderOrder = 12; magG.add(lines);

  const vol = new THREE.Mesh(new THREE.SphereGeometry(BR / U, 32, 20), new THREE.ShaderMaterial({ ...add, transparent: false, defines: { STEPS: [16, 26, 38][det], RB: RB.toFixed(1), HT: '3.0' }, side: THREE.BackSide, depthTest: false,
    uniforms: { uCam, uTime, uMag, uRot: { value: rot } }, vertexShader: 'varying vec3 vP;void main(){vP=position;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}', fragmentShader: VOL }));
  vol.scale.setScalar(U); vol.renderOrder = -50; /* opak sırada, yıldızdan ve gemiden önce */ group.add(vol);
  const cw = new THREE.Vector3(), inv = new THREE.Matrix4();
  star.onBeforeRender = (r, s, c) => { uB.value = .24 + 2.6 * smooth(1.5, 14, cw.setFromMatrixPosition(c.matrixWorld).length() / U); star.material.uniformsNeedUpdate = true; };
  vol.onBeforeRender = (r, s, c) => { uCam.value.setFromMatrixPosition(c.matrixWorld).multiplyScalar(1 / U); uMag.value.set(0, 1, 0).transformDirection(magG.matrixWorld); vol.material.uniformsNeedUpdate = true; };
  lines.onBeforeRender = (r, s, c) => { inv.copy(magG.matrixWorld).invert(); uLc.value.copy(cw.setFromMatrixPosition(c.matrixWorld)).applyMatrix4(inv).multiplyScalar(1 / U); lines.material.uniformsNeedUpdate = true; };
  return {
    group,
    update(dt, t) { uTime.value = t % 2000; spinG.rotation.y = (spinG.rotation.y + dt * HZ * 6.28318) % 6.28318; },
    dispose() { [star, lines, vol].forEach((m) => { m.geometry.dispose(); m.material.dispose(); }); },
  };
}
