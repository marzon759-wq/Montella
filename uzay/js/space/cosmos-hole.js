import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { smooth } from '../core/util.js';
import { createBakedSky } from './cosmos-sky.js';

// Kara delik: tam ekran Schwarzschild ışın izleme. Uzunluk birimi Rs. Gölge yarıçapı 2,6 Rs.
// b>13 Rs ışınlar çözümlemeli sapma ile (ucuz), yakındakiler adım adım jeodezik ile izlenir.
const FS = /* glsl */`
varying vec3 vD;uniform samplerCube uSky;uniform mat3 uRot;uniform vec3 uCam;uniform float uTime,uPix,uGain;
${NOISE}
const float RB=14.,RIN=2.55,ROUT=11.5;
// Zayıf alan sapmasının x=s/r noktasından sonsuza kalan kesri
float F(float x){return 1.-1.5*x+.5*x*x*x;}
float bend(float b){return 1./b+1.4726/(b*b)+2.4/(b*b*b);}
vec3 turn(vec3 v,vec3 p,float a){vec3 q=p-v*dot(p,v);float l=length(q);if(l<1e-4)return v;return v*cos(a)-q/l*sin(a);}
vec3 bb(float x){// x: sıcaklık oranı; koyu kızıl -> altın -> beyaz -> mavi
 vec3 c=vec3(1.,.30+.0*x,.06);c=mix(vec3(1.,.20,.03),vec3(1.,.50,.17),smoothstep(.35,.75,x));c=mix(c,vec3(1.,.80,.55),smoothstep(.7,1.15,x));c=mix(c,vec3(.80,.90,1.15),smoothstep(1.1,1.8,x));return c;}
float swirl(float r,float a,float seed,float ft){float f2=1./(1.+ft*ft*2000.),f3=1./(1.+ft*ft*9000.);// iki evreli kayma: desen sarılıp kopmadan akar
 float w=5.2*pow(r,-1.5),T=16.,s=0.;
 for(int i=0;i<2;i++){float ph=fract(uTime/T+float(i)*.5+seed),k=1.-abs(ph*2.-1.);float an=a+w*(ph-.5)*T+floor(uTime/T+float(i)*.5+seed)*2.4;
  vec2 d=vec2(cos(an),sin(an));
  float warp=vnoise(vec3(d*2.2,r*.9+seed*9.));
  float n=vnoise(vec3(d*3.2,r*3.4+warp*2.2))*.50+vnoise(vec3(d*6.,r*9.+warp*3.))*.27;
  n+=mix(.5,vnoise(vec3(d*9.,r*23.+warp*5.)),f2)*.15;
#if DETAIL>0
  n+=mix(.5,vnoise(vec3(d*17.,r*51.+warp*9.)),f3)*.10;
#else
  n+=.05;
#endif
  s+=n*k;}
 return s;}
vec4 disk(vec3 h,vec3 v,float ord){
 float r=length(h.xz);if(r<RIN||r>ROUT)return vec4(0.);
 float n=swirl(r,atan(h.z,h.x),0.,uPix*length(h-uCam)*(1.5+ord*6.)/max(abs(normalize(v).y),.25));
 float edge=smoothstep(RIN,RIN+.5,r)*(1.-smoothstep(4.6,ROUT,r+(n-.5)*4.5));
 float den=smoothstep(.27,.72,n+.10*smoothstep(6.,3.,r));
 // Kepler akışı, Doppler + kütleçekimsel kızıla kayma
 float beta=sqrt(.5/(r-1.));vec3 u=vec3(-h.z,0.,h.x)/r*beta;
 float g=sqrt(1.-1./r)*sqrt(1.-beta*beta)/max(1.+dot(u,normalize(v)),.12);
 float T=1.24*pow(RIN/r,.62)*(.88+.3*n);
 float I=pow(RIN/r,2.05)*(.16+1.9*den*den)*edge;
 float sl=min(1./max(abs(normalize(v).y),.18),2.6);
 vec3 c=bb(T*g*1.12)*I*pow(g,2.3)*uGain*(.6+.4*sl);
 c/=1.+dot(c,vec3(.3,.5,.2))*.09;
 float al=clamp(edge*(.25+.85*den)*(.7+.3*sl),0.,.97);
 return vec4(c,al);}
void main(){
 vec3 v=uRot*normalize(vD),p=uCam,rd=v;float r0=length(p),s=dot(p,v),b=length(p-v*s);
 vec3 col=vec3(0.);float T=1.;bool hole=false;float ord=0.;
 if(b>RB-1.||(s>0.&&r0>RB)){v=turn(v,p,bend(max(b,1.))*F(s/r0));}
 else{
  float x0=s/r0;
  if(r0>RB){float se=-sqrt(RB*RB-b*b);vec3 q=p;p+=v*(se-s);v=turn(v,q,bend(max(b,3.))*(F(x0)-F(se/RB)));}
  vec3 L=cross(p,v);float h2=dot(L,L),jit=hash12(gl_FragCoord.xy+fract(uTime*7.)*61.);
  hole=true;float r=length(p);
  for(int i=0;i<STEPS;i++){
   float dt=max(KS*(r-.72),.035);if(i==0)dt*=.35+.65*jit;
   vec3 q=p;float r2=r*r;v-=1.5*h2*p/(r2*r2*r)*dt*.5;p+=v*dt;r2=dot(p,p);r=sqrt(r2);v-=1.5*h2*p/(r2*r2*r)*dt*.5;
   if(q.y*p.y<0.&&ord<1.5){vec4 d=disk(mix(q,p,q.y/(q.y-p.y)),v,ord);ord+=1.;col+=d.rgb*T;T*=1.-d.a;}
   // ince sıcak taç: diskin çevresindeki sis
   float hz=exp(-abs(p.y)*2.6/(.35+r*.12))*smoothstep(1.6,3.2,r)*exp(-r*.42);
   col+=vec3(1.,.50,.20)*hz*dt*T*.13;
   if(r<1.03){break;}
   if(r>RB&&dot(p,v)>0.){hole=false;break;}
   if(T<.02)break;
  }
  // Foton halkası (n>=2 görüntüler): kritik darbe parametresinde, piksel genişliğine göre yumuşatılmış
  if(r0>1.6&&(s<0.)){float hc=inversesqrt(.148148+1./(r0*r0*r0)),hw=max(uPix*r0*.75,.011),hb=sqrt(h2);float dd=(hb-hc)/hw,o=max(hb-hc,0.);
   vec3 e=(uCam-rd*s)/max(b,.01);float side=dot(vec3(-e.z,0.,e.x),-rd);
   float amp=min(.02/hw,1.6);col+=T*vec3(1.,.74,.46)*uGain*pow(1.+.5*side,2.)*(exp(-dd*dd)*amp*.62+exp(-o*9.)*step(hc,hb)*.035);}
  if(!hole){v=normalize(v);float s1=dot(p,v),b1=length(p-v*s1);v=turn(v,p,bend(max(b1,3.))*F(clamp(s1/r,-1.,1.)));}
  else if(r>3.2&&T>.02)hole=false;
 }
 if(!hole)col+=textureCube(uSky,v*uRot).rgb*T;
 // Göreli jet: ışın ile dönme ekseni arasındaki en yakın geçiş (çözümlemeli)
 float a=rd.y,den=max(1.-a*a,1e-3);vec3 o=uCam;float t=(a*o.y-dot(o,rd))/den;
 t=max(t,0.);vec3 c=o+rd*t;float y=abs(c.y),d=length(c.xz);
 float w=.09+y*.034,kn=.6+.8*vnoise(vec2(y*.55-uTime*1.7,c.y>0.?3.:9.));
 float j=exp(-d*d/(w*w))*smoothstep(1.2,5.,y)*exp(-y*.05)*kn*.10/sqrt(den);
 j+=exp(-d*d/(w*w*9.))*smoothstep(2.,9.,y)*exp(-y*.07)*.012;
 j*=c.y>0.?1.:.45;
 col+=vec3(.42,.62,1.)*min(j,1.)*smoothstep(.0,4.,t);
 gl_FragColor=vec4(min(col,vec3(24.)),1.);}`;

export function createBlackHole(ctx, def, sky) {
  const group = new THREE.Group(), det = ctx.quality.detail, Rs = def.radius / 2.95;
  const src = createBakedSky(ctx, sky, 77);
  // Disk düzlemi: başlangıç bakışında hafif yatık, ~8° yükseklikten
  const view = new THREE.Vector3(.8, .25, .7).normalize(), side = new THREE.Vector3().crossVectors(view, new THREE.Vector3(0, 1, 0)).normalize();
  const n = new THREE.Vector3(0, 1, 0).applyAxisAngle(side, .085).applyAxisAngle(view, def.tilt * Math.PI / 180);
  const q = new THREE.Quaternion().setFromUnitVectors(n, new THREE.Vector3(0, 1, 0));
  const rot = new THREE.Matrix3().setFromMatrix4(new THREE.Matrix4().makeRotationFromQuaternion(q));
  const u = { uSky: { value: src.texture }, uRot: { value: rot }, uCam: { value: new THREE.Vector3() }, uTime: { value: 0 }, uPix: { value: .001 }, uGain: { value: 5 } };
  const mat = new THREE.ShaderMaterial({ uniforms: u, fragmentShader: FS, defines: { STEPS: [44, 72, 110][det], KS: ['.20', '.135', '.095'][det], DETAIL: det },
    vertexShader: 'varying vec3 vD;void main(){vD=vec3(position.x/projectionMatrix[0][0],position.y/projectionMatrix[1][1],-1.)*mat3(viewMatrix);gl_Position=vec4(position.xy,.999,1.);}',
    depthTest: false, depthWrite: false });
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(new Float32Array([-1, -1, 0, 3, -1, 0, -1, 3, 0]), 3));
  const m = new THREE.Mesh(g, mat); m.frustumCulled = false; m.renderOrder = -100;
  m.onBeforeRender = (r, s, cam) => { u.uCam.value.setFromMatrixPosition(cam.matrixWorld).multiplyScalar(1 / Rs).applyMatrix3(rot); const l = u.uCam.value.length(); u.uPix.value = 2 / (cam.projectionMatrix.elements[5] * r.domElement.height); u.uGain.value = 2.1 + 2.0 * smooth(3, 22, l) + 4 * smooth(40, 200, l); mat.uniformsNeedUpdate = true; if (l < 1.3) u.uCam.value.multiplyScalar(1.3 / Math.max(l, 1e-3)); };
  // Arkada kalan nesneleri örten görünmez küre
  const occ = new THREE.Mesh(new THREE.SphereGeometry(Rs * 2.4, 32, 20), new THREE.MeshBasicMaterial({ colorWrite: false })); occ.renderOrder = -98;
  group.add(m, occ);
  return { group, update(dt, t) { u.uTime.value = t; }, dispose() { g.dispose(); mat.dispose(); occ.geometry.dispose(); occ.material.dispose(); src.release(); } };
}
