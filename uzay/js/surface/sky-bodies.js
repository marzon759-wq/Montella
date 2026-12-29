import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
// Gökteki diskler: doku bir kez GPU'da pişirilir, sonra ucuz bir küre-gölgelendirici ile evreli çizilir.
const BAKE = {
  jupiter: `
   float lat=asin(clamp(p.y,-1.,1.))*57.3;float lon=atan(p.z,p.x);
   vec2 g=vec2((lon-1.35)*57.3*.93/11.5,(lat+22.)/6.2);float r=length(g);float sw=exp(-r*r*.55);
   float an=sw*4.2+smoothstep(2.4,.9,r)*.5;vec2 gr=mat2(cos(an),-sin(an),sin(an),cos(an))*g;
   vec3 s=vec3(p.x*3.2,p.y*15.,p.z*3.2);s=mix(s,vec3(gr*vec2(.8,2.2),4.),smoothstep(2.1,1.1,r));
   float q=fbm(s*1.3+3.,5);float q2=fbm(s*vec3(3.4,2.6,3.4)+q*3.2,6);float fine=fbm(s*vec3(9.,5.,9.)+q2*4.,5);
   float act=.55+.75*exp(-pow((lat+14.)/9.,2.))+.5*exp(-pow((lat-12.)/7.,2.));
   float l=lat+(q-.5)*6.5*act+(q2-.5)*4.6*act;
   l+=smoothstep(3.2,1.2,r)*sign(g.y)*(1.-smoothstep(1.2,3.2,abs(g.y)))*3.;
   vec3 cream=vec3(.86,.76,.60),white=vec3(.93,.89,.80),brown=vec3(.44,.22,.105),rust=vec3(.56,.27,.12),tan1=vec3(.70,.52,.34),grey=vec3(.42,.40,.38);
   vec3 c=mix(white,cream,smoothstep(0.,7.,abs(l)));
   #define B(a,b,w) (smoothstep(a-w,a+w,l)*(1.-smoothstep(b-w,b+w,l)))
   c=mix(c,rust,B(7.5,17.5,1.1)*.95);c=mix(c,brown,B(9.,12.5,1.)*.55);
   c=mix(c,rust,B(-19.5,-7.,1.1)*.86);c=mix(c,brown,B(-11.,-8.,.9)*.6);c=mix(c,tan1,B(-16.,-13.,.9)*.55);
   c=mix(c,brown,B(24.,28.,1.)*.6);c=mix(c,tan1,B(32.,40.,2.)*.8);c=mix(c,brown,B(-35.,-30.,1.2)*.52);c=mix(c,tan1,B(-46.,-38.,2.)*.8);
   c=mix(c,grey,smoothstep(40.,68.,abs(l))*.82);
   float fest=B(4.5,8.5,1.)*smoothstep(.5,.72,fbm(vec3(p.xz*5.5,2.)+q,3));c=mix(c,vec3(.30,.34,.42),fest*.7);
   c*=.70+.62*q2;c=mix(c,c*c*1.25,smoothstep(.45,.75,fine)*.55);c=mix(c,white,smoothstep(.62,.80,fine)*.35*act);
   float ov=0.;for(int i=0;i<7;i++){float a=float(i)*.62-1.2;vec2 d=vec2((lon-a)*57.3*.8/2.6,(lat+33.5)/1.9);ov=max(ov,smoothstep(1.1,.6,length(d)));}c=mix(c,white,ov*.75);
   vec3 red=mix(vec3(.60,.17,.07),vec3(.80,.36,.18),smoothstep(.35,.7,fbm(vec3(gr*2.4,1.),5)));
   c=mix(c,white*.96,smoothstep(1.55,1.2,r)*smoothstep(.8,1.05,r)*.72);c=mix(c,red,smoothstep(1.08,.9,r));
   gl_FragColor=vec4(sqrt(max(c,0.)),1.);`,
  saturn: `
   float lat=asin(clamp(p.y,-1.,1.))*57.3;vec3 s=vec3(p.x*2.4,p.y*24.,p.z*2.4);float q=fbm(s,5),q2=fbm(s*vec3(3.,2.4,3.)+q*2.,5);
   float l=lat+(q-.5)*3.;float b=.5+.5*sin(l*.23+1.2*sin(l*.071)),b2=.5+.5*sin(l*.71+2.*sin(l*.13));
   vec3 c=mix(vec3(.80,.62,.36),vec3(.93,.82,.58),b);c=mix(c,vec3(.68,.50,.30),b2*.34);c=mix(c,vec3(.95,.88,.70),exp(-l*l/60.)*.7);
   c=mix(c,vec3(.48,.50,.46),smoothstep(52.,80.,abs(l))*.7);c*=.86+.28*q2;gl_FragColor=vec4(sqrt(max(c,0.)),1.);`,
  earth: `
   float lat=abs(p.y);float w=fbm(p*1.7+5.,4);float h=fbm(p*2.1+w*1.1+vec3(1.7,4.2,.6),7);float land=smoothstep(.515,.53,h);
   float dry=smoothstep(.36,.62,fbm(p*3.3+9.,4)+.24*(1.-smoothstep(.1,.3,abs(lat-.38))));
   vec3 g=mix(vec3(.045,.115,.030),vec3(.42,.28,.13),dry);g=mix(g,vec3(.17,.15,.10),smoothstep(.58,.68,h));g=mix(g,vec3(.12,.14,.09),smoothstep(.6,.8,lat));
   vec3 o=mix(vec3(.006,.030,.105),vec3(.02,.13,.20),smoothstep(.45,.52,h));vec3 c=mix(o,g,land);
   float ice=smoothstep(.86,.90,lat+(w-.5)*.13);c=mix(c,vec3(.86,.90,.95),ice);
   vec3 k=p;for(int i=0;i<3;i++){float f=2.2*pow(1.8,float(i));k+=.17/float(i+1)*(vec3(vnoise(k*f),vnoise(k*f+7.),vnoise(k*f+13.))-.5)*2.;}
   float cl=fbm(k*vec3(3.,5.,3.)+2.,7);float env1=.10*cos(p.y*11.)+.02;cl=smoothstep(.49-env1,.74-env1*.5,cl);
   gl_FragColor=vec4(sqrt(max(c,0.)),cl);`,
  moon: `
   float w=fbm(p*1.3+3.,4);float m=smoothstep(.50,.60,fbm(p*1.55+w+1.,5)+.12*p.x);vec3 c=mix(vec3(.42,.41,.39),vec3(.17,.17,.175),m);
   c*=.75+.5*fbm(p*14.,5);float cr=craters(p*5.,1.)+craters(p*11.,.7)*.7+craters(p*24.,.5)*.5;c*=1.+cr;
   vec3 t=normalize(vec3(.35,-.72,.6));float d=acos(clamp(dot(p,t),-1.,1.));vec3 e=normalize(cross(t,vec3(0,1,0)));vec3 f=cross(t,e);float a=atan(dot(p,e),dot(p,f));
   c+=.16*exp(-d*2.6)*smoothstep(.45,.8,vnoise(vec2(a*9.+20.,2.)))*(1.-m*.4)+.2*smoothstep(.06,.03,d);gl_FragColor=vec4(sqrt(max(c,0.)),1.);`,
  rock: `
   float w=fbm(p*1.6+uSeed,4);float h=fbm(p*2.6+w*1.4+uSeed,7);vec3 c=uColor*(.45+1.1*h);c=mix(c,uColor*vec3(.55,.42,.36),smoothstep(.5,.62,w)*.65);
   c=mix(c,vec3(.36,.17,.10),smoothstep(.72,.93,p.y+(w-.5)*.3)*.8*uIce);c*=1.-.55*uIce*smoothstep(.028,.0,abs(p.y-.05+(w-.5)*.34));
   float cr=craters(p*6.,1.)+craters(p*13.,.7)*.7;c*=1.+cr*uCr;float cl=smoothstep(.5,.72,fbm(p*vec3(2.6,5.5,2.6)+w*2.+uSeed*2.,6))*(1.-uCr);
   gl_FragColor=vec4(sqrt(max(c,0.)),cl);`,
};
const BVS = 'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,0.,1.);}';
export function bake(renderer, frag, w, h, uniforms = {}, opt = {}) {
  const rt = new THREE.WebGLRenderTarget(w, h, { depthBuffer: false, generateMipmaps: true, minFilter: THREE.LinearMipmapLinearFilter, magFilter: THREE.LinearFilter, wrapS: THREE.RepeatWrapping, anisotropy: 4, ...opt });
  const m = new THREE.ShaderMaterial({ vertexShader: BVS, fragmentShader: frag, uniforms, depthTest: false, depthWrite: false }), sc = new THREE.Scene(), q = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), m); q.frustumCulled = false; sc.add(q);
  renderTo(renderer, sc, rt); m.dispose(); q.geometry.dispose(); return rt;
}
const oc = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1);
export function renderTo(renderer, scene, rt) { const old = renderer.getRenderTarget(), ac = renderer.autoClear, sh = renderer.shadowMap.autoUpdate; renderer.shadowMap.autoUpdate = false; renderer.autoClear = true; renderer.setRenderTarget(rt); renderer.render(scene, oc); renderer.setRenderTarget(old); renderer.autoClear = ac; renderer.shadowMap.autoUpdate = sh; }
export const EQUIRECT = 'float lo=(vUv.x-.5)*6.2831853,la=(vUv.y-.5)*3.1415927;vec3 p=vec3(cos(la)*cos(lo),sin(la),cos(la)*sin(lo));';
const bakeFrag = (k) => `varying vec2 vUv;uniform vec3 uColor;uniform float uSeed,uIce,uCr;${NOISE}
 float craters(vec3 p,float a){vec3 i=floor(p),f=fract(p);float s=0.;for(int z=-1;z<2;z++)for(int y=-1;y<2;y++)for(int x=-1;x<2;x++){vec3 g=vec3(float(x),float(y),float(z));vec3 h=hash33(i+g);float d=length(g+h*.8+.1-f)/(.16+.30*h.x*h.y);s+=(smoothstep(1.25,1.,d)*smoothstep(.75,1.,d)*.30-smoothstep(.95,.5,d)*.22);}return s*a;}
 void main(){${EQUIRECT}${BAKE[k]}}`;

const VS = `uniform vec3 uDir,uRight,uUp;uniform float uExt;varying vec2 vP;
 void main(){vP=position.xy*uExt;vec3 d=uDir+(uRight*vP.x+uUp*vP.y)*uAng;vec4 v=vec4(mat3(viewMatrix)*d,1.);gl_Position=projectionMatrix*v;gl_Position.z=gl_Position.w*.9999995;}`.replace('uniform float uExt;', 'uniform float uExt,uAng;');
const FS = `varying vec2 vP;uniform vec3 uDir,uRight,uUp,uSun,uLight,uPole,uTrans,uHaze,uRim;uniform float uSpin,uOcc,uEcl,uAng,uGain;uniform sampler2D tMap;
 ${NOISE}
 vec3 smp(vec3 n,out float a){vec3 px=normalize(cross(vec3(.13,.02,1.),uPole)),pz=cross(px,uPole);vec3 q=vec3(dot(n,px),dot(n,uPole),dot(n,pz));
  float u=atan(q.z,q.x)/6.2831853+.5+uSpin;vec2 uv=vec2(u,asin(clamp(q.y,-1.,1.))/3.1415927+.5);vec2 dx=dFdx(uv),dy=dFdy(uv);dx.x-=floor(dx.x+.5);dy.x-=floor(dy.x+.5);
  vec4 t=textureGrad(tMap,uv,dx,dy);a=t.a;return t.rgb*t.rgb;}
 #ifdef RINGS
 vec4 ring(float r,float w){w=min(w,.2);if(r<1.05)return vec4(0.);
  float n=mix(.5,vnoise(vec2(r*46.,3.)),smoothstep(.022,.006,w))*.5+mix(.5,vnoise(vec2(r*130.,7.)),smoothstep(.008,.002,w))*.3+mix(.5,vnoise(vec2(r*330.,1.)),smoothstep(.003,.0008,w))*.2;
  
  #define SS(e,k) smoothstep(e-k-w,e+k+w,r)
  float C=SS(1.27,.03)*(1.-SS(1.515,.015)),B=SS(1.52,.02)*(1.-SS(1.95,.005)),A=SS(2.027,.008)*(1.-SS(2.262,.005))*(1.-.85*smoothstep(.012+w,.003,abs(r-2.214))*clamp(.01/max(w,.001),0.,1.));
  float a=C*(.10+.28*n)+B*(.72+.34*n)+A*(.48+.24*n)+.05*SS(1.95,.01)*(1.-SS(2.03,.01));
  vec3 c=mix(vec3(.46,.35,.24),vec3(1.05,.86,.60),B*.8+A*.55)*(.55+.75*n);return vec4(c,clamp(a,0.,1.));}
 #endif
 void main(){float r2=dot(vP,vP),r=sqrt(r2);float fw=max(fwidth(r),1e-4);float disc=1.-smoothstep(1.-fw,1.+fw*.4,r);
  vec3 V=-uDir;vec3 n=uRight*vP.x+uUp*vP.y+V*sqrt(max(1.-r2,0.));n=normalize(n);float z=max(dot(n,V),0.);
  vec3 col=vec3(0.);float al=disc;
  if(r<1.02){float a;vec3 t=smp(n,a);float nl=dot(n,uSun);
  #ifdef GAS
   float lit=smoothstep(-.12,.42,nl)*(.22+.78*max(nl,0.));col=t*lit*(.52+.48*pow(z,.55));col=mix(col,col*vec3(1.12,.92,.78),smoothstep(.3,-.02,nl)*.8);col+=uRim*pow(1.-z,4.)*lit*.7+t*uRim*.006;
  #elif defined(AIR)
   float lit=smoothstep(-.06,.22,nl)*(.22+.78*max(nl,0.));vec3 warm=mix(vec3(1.,.42,.18),vec3(1.),smoothstep(-.04,.34,nl));
   vec3 cl=vec3(.95)*(.72+.28*a);vec3 h=normalize(uSun+V);float sp=pow(max(dot(n,h),0.),60.)*step(t.r*1.5,t.b)*(1.-a);
   col=(mix(t,cl,a*.93)+sp*vec3(1.,.9,.7)*.75)*lit*warm;col=mix(col,uRim*1.15*lit*warm,.12+.75*pow(1.-z,2.6));col+=t*vec3(.35,.5,.9)*.012+uRim*pow(1.-z,3.)*.012;
  #else
   float lit=pow(max(nl,0.),.72)*smoothstep(0.,.05,nl);col=t*lit;col+=t*vec3(.7,.8,1.)*uEarthshine;
   #ifdef CLOUD
   col=mix(col,vec3(.8)*lit,a*.7);col+=uRim*pow(1.-z,3.)*lit*.8;
   #endif
  #endif
  #ifdef RINGS
   float dn=dot(uSun,uPole);float tt=-dot(n,uPole)/(abs(dn)<.02?.02:dn);if(tt>0.){vec3 hp=n+uSun*tt;col*=1.-.82*ring(length(hp),.01).a;}
  #endif
   col*=disc;}
  #ifdef AIR
  {float o=max(r-1.,0.);float nl=dot(normalize(uRight*vP.x+uUp*vP.y),uSun);float g=exp(-o*34.)*step(1.,r+fw)*(1.-disc);col+=uRim*g*smoothstep(-.35,.6,nl)*.55;
   vec3 e=vec3(1.,.16,.035)*(exp(-abs(r-1.)*46.)*3.4+exp(-o*13.)*.42*step(1.,r)+exp(-max(1.-r,0.)*5.)*.05*step(r,1.));col=mix(col,e*(.75+.5*vnoise(vP*5.))+vec3(.02,.007,.004)*disc,uEcl);}
  #endif
  #ifdef RINGS
  {float dv=dot(uDir,uPole);vec3 p0=uRight*vP.x+uUp*vP.y;float s=-dot(p0,uPole)/dv;vec3 hp=p0+uDir*s;float rr=length(hp);vec4 g=ring(rr,fwidth(rr)*.7);
   float front=step(s,0.);float vis=1.-disc*(1.-front);
   float b=dot(hp,uSun);float sh=(b<0.)?1.-smoothstep(.985,1.015,length(hp-uSun*b)):0.;sh=mix(1.,.035,sh);
   float same=dot(uSun,uPole)*dot(-uDir,uPole);vec3 rc=g.rgb*sh*mix(.30,.95,smoothstep(-.02,.06,same));
   float a=g.a*vis;col=col*(1.-a)+rc*a;al=al*(1.-a)+a;}
  #endif
  vec3 o=col*uLight*uGain*uTrans;gl_FragColor=vec4(o+uHaze*al,al*uOcc);}`;

const CFG = {
  jupiter: { map: 'jupiter', def: { GAS: 1 }, rim: 0xffd2a0, spin: .00055, gain: 1.0, w: 2, pole: [.16, 1, .1] },
  saturn: { map: 'saturn', def: { GAS: 1, RINGS: 1 }, rim: 0xffe6b0, spin: .0004, gain: .85, ext: 2.3, w: 1, pole: [.27, .85, .46] },
  earth: { map: 'earth', def: { AIR: 1 }, rim: 0x5aa8ff, spin: .0006, gain: 1.35, ext: 1.32, w: 1, pole: [.36, .93, 0] },
  moon: { map: 'moon', def: {}, rim: 0, spin: 0, gain: 2.2, w: 1, pole: [.1, 1, 0] },
  charon: { map: 'rock', def: {}, rim: 0, spin: 0, gain: 2.4, w: 1, ice: 1, cr: 1, pole: [-.25, 1, .2] },
  other: { map: 'rock', def: { CLOUD: 1 }, rim: 0xffb090, spin: .0003, gain: 1.7, w: 1, ice: 0, cr: 0, pole: [.2, 1, .1] },
};
// ışık yönü, evre ve küre yüzeyi doğru; disk açısal yarıçapı ang (radyan)
export function createSkyBody(ctx, spec, ang) {
  const c = CFG[spec.id] || CFG.other, hi = ctx.quality.detail > 0 ? 1 : 0, big = c.w * (hi ? 1024 : 512) * (ang > .1 ? 1 : .5) | 0;
  const rt = bake(ctx.renderer, bakeFrag(c.map), big, big / 2, { uColor: { value: new THREE.Color(spec.color ?? 0x909090) }, uSeed: { value: spec.id.length * 1.7 + spec.id.charCodeAt(spec.id.length - 1) * .31 }, uIce: { value: c.ice || 0 }, uCr: { value: c.cr || 0 } });
  const V = () => ({ value: new THREE.Vector3() }), u = { uDir: V(), uRight: V(), uUp: V(), uSun: V(), uPole: { value: new THREE.Vector3(...c.pole).normalize() }, uLight: { value: new THREE.Color(1, 1, 1) }, uTrans: { value: new THREE.Color(1, 1, 1) }, uHaze: { value: new THREE.Color(0, 0, 0) }, uRim: { value: new THREE.Color(c.rim) }, uExt: { value: c.ext || 1.03 }, uAng: { value: Math.tan(ang) }, uSpin: { value: spec.spin0 || 0 }, uOcc: { value: 1 }, uEcl: { value: 0 }, uGain: { value: c.gain }, tMap: { value: rt.texture } };
  const m = new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader: FS.replace(/uEarthshine/g, spec.id === 'moon' ? '.010' : '.022'), uniforms: u, defines: c.def, transparent: true, depthWrite: false, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneMinusSrcAlphaFactor });
  const mesh = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), m); mesh.frustumCulled = false; mesh.renderOrder = -98;
  const Y = new THREE.Vector3(0, 1, 0), X = new THREE.Vector3(1, 0, 0), dir = u.uDir.value;
  return { id: spec.id, mesh, u, dir, ang, spinRate: c.spin,
    aim(d) { dir.copy(d).normalize(); u.uRight.value.crossVectors(dir, Math.abs(dir.y) > .995 ? X : Y).normalize(); u.uUp.value.crossVectors(u.uRight.value, dir); },
    dispose() { rt.dispose(); m.dispose(); mesh.geometry.dispose(); } };
}
