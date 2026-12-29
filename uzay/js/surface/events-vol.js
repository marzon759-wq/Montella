import * as THREE from 'three';
import { COMMON } from './events-fx.js';
// Küçük kutu içinde ışın yürüyüşlü hacimler: toz hortumu, kül sütunu, Io'nun şemsiye püskürmesi.
const DENS = {
  devil: /* glsl */`
float dens(vec3 p){float y=(p.y-uBase.y)/uH;if(y>1.)return 0.;y=max(y,0.);
 vec2 c=uBase.xz+vec2(sin(y*4.2+uTime*.45),cos(y*3.3+uTime*.36))*uR*1.5*y+uLean*uH*y*y;vec2 q=p.xz-c;float r=length(q),R=uR*(.3+.55*sqrt(y)+1.1*y*y*y);
 float an=uTime*2.4*(1.-.45*y)-y*13.,s=sin(an),k=cos(an);q=vec2(k*q.x-s*q.y,s*q.x+k*q.y);
 vec3 n=vec3(q.x/(uR*3.4),(p.y-uBase.y)/(uR*7.)-uTime*.12,q.y/(uR*3.4));float a=texture(uN3,n).r,b=texture(uN3,n*2.7+.3).g,no=a*.72+b*.4;
 float sh=(r-R*.7)/(R*.38);float d=exp(-sh*sh)*smoothstep(.36,.78,no)*1.5+.1*(1.-smoothstep(R*.4,R,r));d*=(1.-smoothstep(.3,1.,y+(no-.5)*.5))*(1.-.75*y);
 float hy=(p.y-uBase.y)/uR,sk=(1.-smoothstep(uR*.5,uR*(2.6+no),r))*exp(-max(hy,0.)*(1.6+r/uR*.7));return d*1.25+sk*smoothstep(.2,.72,no)*2.1;}`,
  ash: /* glsl */`
float dens(vec3 p){float h=p.y-uBase.y,y=h/uH;if(y<-.03)return 0.;float yy=max(y,0.),top=uGrow;if(y>top+.06)return 0.;
 vec2 c=uBase.xz+uLean*uH*yy*yy;vec2 q=p.xz-c;float um=smoothstep(.62,.92,y)*smoothstep(.75,1.,uGrow);
 float R=uR*(.16+.95*pow(yy,.72)+um*1.25);float r=length(q);if(r>R*1.45)return 0.;
 float S=uR*2.6;vec3 n=vec3(q.x,h-uTime*uRise,q.y)/S;float a=texture(uN3,n).r,b=texture(uN3,n*2.9+vec3(0.,uTime*.012,0.)).g;float e=texture(uN3,n*.45+.5).r;
 float no=a*.62+b*.3+e*.25;float s=1.-r/R;float d=smoothstep(.02,.34,s+(no-.56)*1.25);
 d*=1.-smoothstep(top-.14,top+.03,y+(.55-no)*.12);return d*mix(1.7,.8,min(yy*1.6,1.));}`,
  umbrella: /* glsl */`
float dens(vec3 p){vec2 q=p.xz-uBase.xz;float y=(p.y-uBase.y)/uH;if(y<0.||y>1.08)return 0.;float r=length(q),x=r/uR;if(x>1.05)return 0.;
 vec2 u=q/max(r,1.);float env=1.-x*x,e=y-env;
 float f=texture(uN3,vec3(u*1.15+.5,x*.32-uTime*.012)).r,g=texture(uN3,vec3(u*3.1,x*.55+y*.2-uTime*.02)).g;float fi=smoothstep(.36,.78,f*.6+g*.5);fi*=fi;
 float can=exp(-e*e*(e>0.?900.:70.));float in_=step(e,0.)*(.05+.07*(1.-y));
 float j=exp(-pow(x/(.018+.1*y*y+.05*y),2.))*(1.-smoothstep(.75,1.,y));
 float fall=smoothstep(.55,1.,x)*exp(-e*e*30.)*.5;return ((can*(.55+.45*y)+in_+fall)*(.12+1.7*fi)+j*1.7*(.5+f))*uGrow;}`,
};
// Işını eğik eksenin çevresindeki silindire kısar: adımlar boşa gitmez
const axis = (c, rw) => /* glsl */`float hv=max(dot(rd.xz,rd.xz),1e-4),tc=dot(uBase.xz-ro.xz,rd.xz)/hv,yy=0.,rw=0.,dd=0.;
 for(int k=0;k<3;k++){yy=clamp((ro.y+rd.y*tc-uBase.y)/uH,0.,1.);vec2 cc=uBase.xz+${c};tc=dot(cc-ro.xz,rd.xz)/hv;vec2 m=ro.xz+rd.xz*tc-cc;dd=dot(m,m);rw=${rw};}
 rw=rw*rw-dd;if(rw<=0.)discard;rw=sqrt(rw/hv);t0=max(t0,tc-rw);t1=min(t1,tc+rw);if(t1<=t0)discard;`;
const AXIS = { devil: axis('vec2(sin(yy*4.2+uTime*.45),cos(yy*3.3+uTime*.36))*uR*1.5*yy+uLean*uH*yy*yy', 'uR*max(mix(3.7,0.,smoothstep(0.,.1,yy)),1.35*(.3+.55*sqrt(yy)+1.1*yy*yy*yy)+.1)'), ash: axis('uLean*uH*yy*yy', 'uR*1.45*(.2+.95*pow(yy,.72)+smoothstep(.55,.9,yy)*1.3)') };
export function createVolume(fx, kind) {
  fx.need3(); const N = { devil: [16, 24, 34], ash: [16, 24, 34], umbrella: [14, 20, 28] }[kind][fx.detail], F = (v) => ({ value: v });
  const u = { ...fx.env.u, uN3: fx.sN3, uMin: F(new THREE.Vector3()), uMax: F(new THREE.Vector3()), uBase: F(new THREE.Vector3()), uLean: F(new THREE.Vector2()), uCol: F(new THREE.Color()), uHotP: F(new THREE.Vector4(0, 0, 0, 1)), uH: F(100), uR: F(10), uGrow: F(1), uRise: F(20), uK: F(0), uSig: F(.05), uLit: F(0), uShL: F(10) };
  const m = new THREE.ShaderMaterial({
    uniforms: u, transparent: true, depthWrite: false, premultipliedAlpha: true, side: THREE.FrontSide,
    vertexShader: 'uniform vec3 uMin,uMax;varying vec3 vW;void main(){vW=mix(uMin,uMax,position+.5);gl_Position=projectionMatrix*viewMatrix*vec4(vW,1.);}',
    fragmentShader: COMMON + /* glsl */`
uniform sampler3D uN3;uniform vec3 uMin,uMax,uBase,uCol;uniform vec2 uLean;uniform vec4 uHotP;uniform float uH,uR,uGrow,uRise,uK,uSig,uLit,uShL;varying vec3 vW;
${DENS[kind]}
void main(){vec3 ro=cameraPosition,rd=normalize(vW-ro);rd+=(1.-step(vec3(1e-5),abs(rd)))*1e-5;
 vec3 a=(uMin-ro)/rd,b=(uMax-ro)/rd,lo=min(a,b),hi=max(a,b);float t0=max(max(lo.x,lo.y),max(lo.z,0.)),t1=min(hi.x,min(hi.y,hi.z));if(t1<=t0)discard;
 ${kind === 'umbrella' ? '' : AXIS[kind]}
 float dt=(t1-t0)/${N}.,t=t0+dt*hash12(gl_FragCoord.xy+fract(uTime)*61.),T=1.,tw=0.,ws=0.;vec3 L=vec3(0.);
 float ph=.55+1.5*pow(max(dot(rd,uSunDir),0.),7.);
 for(int i=0;i<${N};i++){vec3 p=ro+rd*t;float d=dens(p);
  if(d>.012){float al=1.-exp(-d*dt*uSig*uK);
   ${kind === 'umbrella' ? 'vec3 c=uCol*(uSunColor*(.42+.8*(ph-.55))+uAmbient);' : `float sh=dens(p+uSunDir*uShL)+.5*dens(p+uSunDir*uShL*2.6);float hh=clamp((p.y-uBase.y)/uH,0.,1.);
   vec3 c=uCol*(uSunColor*ph*(exp(-sh*${kind === 'ash' ? '1.9' : '1.1'})*.8+.06)+uAmbient*(.4+.6*hh)+uFlash*.4);
   float hd=length(p-uBase)/uHotP.w;c+=uHotP.rgb*exp(-hd*hd)*(.4+d);c+=vec3(.6,.55,1.)*uLit*exp(-d*1.2);`}
   L+=T*al*c;tw+=T*al*t;ws+=T*al;T*=1.-al;if(T<.02)break;}
  t+=dt;}
 if(ws<.003)discard;float A=1.-T;vec3 wp=ro+rd*(tw/ws);vec3 c=applyFog(L/A,wp,ro);gl_FragColor=vec4(c*A,A);}` });
  const g = new THREE.BoxGeometry(1, 1, 1), ixF = g.index, ixB = new THREE.BufferAttribute(ixF.array.slice().reverse(), 1);
  const o = fx.mesh(g, m, kind === 'umbrella' ? -10 : 5);
  o.box = (x, y, z, r, h, extra = 0) => { u.uMin.value.set(x - r, y - 2, z - r); u.uMax.value.set(x + r, y + h, z + r); if (extra) { u.uMin.value.x -= extra; u.uMin.value.z -= extra; u.uMax.value.x += extra; u.uMax.value.z += extra; } };
  o.inside = (c) => { const i = c.x > u.uMin.value.x - 1 && c.x < u.uMax.value.x + 1 && c.z > u.uMin.value.z - 1 && c.z < u.uMax.value.z + 1 && c.y < u.uMax.value.y + 1; g.index = i ? ixB : ixF; m.depthTest = !i; };
  return o;
}
