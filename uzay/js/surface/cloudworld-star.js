import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { clamp, damp, smooth, rng, seedOf } from '../core/util.js';
import { createVolume, screenQuad, RAY } from './cloudworld-vol.js';
import { createStreaks, createMarkers, updateScan, OCC } from './cloudworld-fx.js';

// Yıldız fotosferinin üstünde uçuş ("ısı kalkanı simülasyonu"): kaynayan granüller, leke uçurumu, spiküller, koronal ilmekler, fışkırmalar.
const V = (x, y, z) => new THREE.Vector3(x, y, z);
const S0 = -2500, RB = 130000; // fotosfer yüksekliği ve eğrilik yarıçapı (m)
const GLOBE = `const float S0=${S0}.,RB=${RB}.;`;
const ITEMS = {
  sun: [['sun-granul', 'Granül', 'Her granül, yaklaşık 1.000–1.500 km genişliğinde yükselen bir plazma kabarcığıdır. Ortası sıcak ve parlak, kenarları soğuyup batan koyu gazdır; ömrü 10–20 dakikadır.', 'granule', 420, -650, -2100, 340],
    ['sun-leke', 'Güneş lekesi', 'Güçlü manyetik alan alttan gelen ısıyı engeller. Leke yaklaşık 3.500 °C’dir: çevresinden soğuk olduğu için koyu görünür, ama tek başına dolunaydan çok daha parlak olurdu.', 'spot', -900, -900, -5200, 700],
    ['sun-ilmek', 'Koronal ilmek', 'Manyetik alan çizgileri boyunca akan, 1 milyon °C’yi aşan plazma. Yükseklikleri yüz binlerce kilometreyi bulabilir.', 'loop', 1700, 1500, -6400, 700],
    ['sun-fiskirma', 'Güneş fışkırması', 'Manyetik alanın tacküre içinde asılı tuttuğu, çevresinden yaklaşık yüz kat soğuk plazma kemeri. İçine birçok Dünya sığabilir.', 'prominence', -400, 1700, -9800, 900]],
  trappist1: [['tr1-granul', 'Granül', 'Bu soğuk cücenin tamamı konveksiyonla karışır; granüllerin Güneş’tekilerden çok daha küçük olması beklenir. Görünüm sanatçı yorumudur.', 'granule', 420, -650, -2100, 340],
    ['tr1-leke', 'Yıldız lekesi', 'TRAPPIST-1’in parlaklığı 3,3 günde bir düzenli değişir; bu, yüzeyindeki lekelerin dönüşüne bağlanır.', 'spot', -900, -900, -5200, 700],
    ['tr1-ilmek', 'Koronal ilmek', 'Küçük olmasına karşın manyetik olarak çok etkindir: X-ışını parlaklığı sakin Güneş’inkine yakındır.', 'loop', 1700, 1500, -6400, 700],
    ['tr1-parlama', 'Parlama bölgesi', 'Kepler teleskobu bu yıldızda 80 günde onlarca parlama saydı. Yakın gezegenlerin atmosferi bundan zarar görmüş olabilir.', 'prominence', -400, 1700, -9800, 900]],
  hd189733: [['hda-granul', 'Granül', 'Turuncu cücenin yüzeyi de Güneş gibi kaynar. Sıcaklığı yaklaşık 4.780 °C’dir.', 'granule', 420, -650, -2100, 340],
    ['hda-leke', 'Yıldız lekesi', 'Bu yıldızın yüzeyinin yaklaşık yüzde birini lekeler kaplar; parlaklığı 12 günlük dönüşüyle dalgalanır.', 'spot', -900, -900, -5200, 700],
    ['hda-ilmek', 'Koronal ilmek', 'Çok yakındaki dev gezegenin yıldızın manyetik alanını etkileyebileceği öne sürüldü; konu hâlâ tartışmalı.', 'loop', 1700, 1500, -6400, 700],
    ['hda-fiskirma', 'Fışkırma', '2011’de bu yıldızda görülen bir parlamanın ardından gezegeninden kaçan gazın arttığı gözlendi.', 'prominence', -400, 1700, -9800, 900]],
};
// R: granül kubbesi, G: ince türbülans, B: yumuşak fbm, A: iplik (y boyunca uzun)
const BAKE = `varying vec2 vUv;${NOISE}
vec2 hh(vec2 c,float P,float s){return hash22(mod(c,P)+s);}
float gn(vec2 p,vec2 P,float s){vec2 i=floor(p),f=fract(p),u=f*f*f*(f*(f*6.-15.)+10.);
 #define G(o) dot(hash22(mod(i+o,P)+s)*2.-1.,f-o)
 return mix(mix(G(vec2(0,0)),G(vec2(1,0)),u.x),mix(G(vec2(0,1)),G(vec2(1,1)),u.x),u.y);}
float fb(vec2 u,vec2 P,float s){float a=.5,r=0.;for(int i=0;i<6;i++){r+=a*gn(u*P,P,s);P*=2.;a*=.5;s+=7.3;}return r;}
void main(){vec2 u=vUv;vec2 w=vec2(fb(u,vec2(6.),1.),fb(u,vec2(6.),9.))*.045+vec2(fb(u,vec2(32.),21.),fb(u,vec2(32.),29.))*.030;
 float P=15.;vec2 p=(u+w)*P,i=floor(p),f=fract(p);float d1=9.,d2=9.;
 for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){vec2 o=vec2(x,y);vec2 q=o+.12+.76*hh(i+o,P,3.)-f;float d=dot(q,q);if(d<d1){d2=d1;d1=d;}else if(d<d2)d2=d;}
 float e=sqrt(d2)-sqrt(d1);float g=smoothstep(-.06,.52,e)*(1.-.75*d1);g=mix(g,g*(.55+.9*clamp(fb(u+w,vec2(48.),33.)*1.6+.5,0.,1.)),.55);
 gl_FragColor=vec4(g,clamp(fb(u+w,vec2(24.),40.)*1.3+.5,0.,1.),clamp(fb(u,vec2(5.),60.)*1.3+.5,0.,1.),clamp(fb(u+w*.25,vec2(56.,5.),80.)*1.5+.5,0.,1.));}`;

const ARCH = /* glsl */`uniform vec4 uA[4],uAb[4];uniform vec4 uCme;uniform float uTime;`;
const MARCH = /* glsl */`
layout(location=0) out vec4 oC;layout(location=1) out vec4 oD;
varying vec2 vUv;precision highp sampler3D;uniform sampler3D uNoise;uniform int uSteps;uniform float uFrame;uniform vec3 uHot,uMid,uLow;
${GLOBE}${RAY}${ARCH}
void main(){vec3 ro=uCamPos,rd=viewRay(vUv);float j=ign(gl_FragCoord.xy,uFrame);
 float h=ro.y-S0,b=rd.y*(RB+h),c=h*(2.*RB+h),D=b*b-c;float tmax=b<0.&&D>0.?c/(-b+sqrt(D)):42000.;
 float n=float(uSteps),t=j*60.,T=1.,dw=0.,ds=0.;vec3 col=vec3(0.);
 for(int i=0;i<80;i++){if(i>=uSteps||t>tmax||T<.03)break;
  vec3 p=ro+rd*t;vec2 dc=p.xz-ro.xz;float ys=S0-dot(dc,dc)/(2.*RB);float al=p.y-ys;if(al>13000.&&rd.y>0.)break;
  float d=1e5,wM=1.,st=0.,tw=0.,hh=0.;vec2 uvA=vec2(0.);
  for(int k=0;k<4;k++){if(uAb[k].z<.01)continue;vec2 q=p.xz-uA[k].xy;float cs=cos(uA[k].z),sn=sin(uA[k].z);vec2 l=vec2(q.x*cs+q.y*sn,-q.x*sn+q.y*cs);
   float a=uA[k].w,H=uAb[k].x;vec2 e=vec2(l.x/a,al/H);float r=length(e),g=length(vec2(l.x/(a*a),al/(H*H)));float d1=(r-1.)*r/max(g,1e-6);
   float th=atan(e.y,e.x);float sway=sin(th*2.+uAb[k].w)*a*.16;float hang=1.+1.1*smoothstep(.2,1.,sin(th));
   float dd=length(vec2(d1/hang,(l.y-sway)/1.5))-uAb[k].y;if(dd<d){d=dd;wM=uAb[k].y;st=uAb[k].z;uvA=vec2(th*(a+H)*.5,l.y-sway);tw=d1;hh=al/H;}}
  // CME kabuğu
  if(uCme.w>.01){vec3 q=vec3(p.xz-uCme.xy,al*.9).xzy;float r=length(q);float dd=abs(r-uCme.z)-uCme.z*.07;if(dd<d){d=dd;wM=uCme.z*.12;st=uCme.w;uvA=vec2(atan(q.z,q.x)*uCme.z,q.y*2.5);tw=(r-uCme.z);hh=.6;}}
  float ms=45.+t*(.022+.9/n);
  if(d>wM*.9){t+=max(d*.8-wM*.3,ms)*(.85+.3*fract(j+float(i)*.618));continue;}
  // iplik iplik plazma: gürültü kemer boyunca uzatılmış, zamanla akar
  vec3 np=vec3(uvA.x*.00016-uTime*.012,uvA.y*.0011,tw*.0011);
  float n1=texture(uNoise,np).a,n2=texture(uNoise,p*(1./1500.)+vec3(0.,-uTime*.02,0.)).r,n3=texture(uNoise,np*vec3(3.1,3.7,3.7)+.3).a;
  float s=-d/wM+ (n1-.66)*1.7+(n2-.36)*1.5+(n3-.65)*.9;
  float dn=clamp(s*1.5,0.,1.);dn*=dn;
  float dt=min(ms,wM*.45+30.);
  float em=dn*st;vec3 cc=mix(uLow*vec3(1.2,.8,1.5),uMid*vec3(1.,.62,1.1),smoothstep(.0,.6,dn));cc=mix(cc,uHot*vec3(1.05,.8,.9),smoothstep(.55,1.,dn)*n3*n3*(.25+hh*.0+.75*n1));
  float a=1.-exp(-em*dt*.0026);col+=cc*a*T;dw+=t*a*T;ds+=a*T;T*=1.-a*.8;t+=dt;}
 oC=vec4(col,T);oD=vec4((ds>.02?dw/ds:42000.)*.001,0.,0.,1.);}`;
const COMP = /* glsl */`
varying vec2 vUv;uniform sampler2D uVolC,uGran;uniform vec3 uHot,uMid,uLow;uniform vec4 uSpot[3];uniform vec4 uFl;uniform float uLane,uTime,uCell,uGlowK;
${GLOBE}${RAY}${NOISE}
float gran(vec2 q){vec2 w=(texture2D(uGran,q/21000.+uTime*.0011).gb-.5)*620.;float ph=uTime*.045;vec2 r=vec2(0.);float W=0.;
 for(int k=0;k<2;k++){float x=ph+float(k)*.5,f=fract(x),id=floor(x)*2.+float(k);float wt=1.-abs(2.*f-1.);
  r.x+=(texture2D(uGran,(q+w)/uCell+hash22(vec2(id,3.7))).r-.5)*wt;W+=wt*wt;}
 return clamp(r.x/sqrt(W)+.5,0.,1.);}
void main(){vec3 ro=uCamPos,rd=viewRay(vUv);
 float h=ro.y-S0,b=rd.y*(RB+h),c=h*(2.*RB+h),D=b*b-c;
 float dip=sqrt(2.*h/RB);float el=rd.y+dip*(1.-.5*dip*dip*.0);
 // taçküre: ufka yakın parlayan, yukarı doğru sönen ışınım
 float az=atan(rd.x,-rd.z);float str=.55+.9*vnoise(vec2(az*7.,uTime*.03+max(el,0.)*1.3))*vnoise(vec2(az*19.+3.,uTime*.02));
 float e=max(el,0.);vec3 sky=mix(uMid,uHot,.5)*(exp(-e*13.)*.42+exp(-e*3.6)*.11*str)*uGlowK+uMid*exp(-e*70.)*.6;
 vec3 col=sky;
 float dd=b<0.?D/(b*b):-1.,aa=max(fwidth(rd.y)*1.2,1e-5);
 if(dd>0.){float t=c/(-b+sqrt(D));vec3 p=ro+rd*t;vec2 dc=p.xz-ro.xz;float mu=clamp(-(rd.y*(1.)+dot(rd.xz,dc)/RB),0.02,1.);
  vec2 q=p.xz,vd=rd.xz/max(-rd.y+length(dc)/RB*.5,.12);
  // kabarcık kabartması (paralaks)
  float lod=(1.-smoothstep(6000.,26000.,t));float g=.5;
  float H=120.*lod;vec2 q0=q;for(int i=0;i<3;i++){g=gran(q);q=mix(q,q0-vd*(g-.75)*H,.75);}
  float tx=texture2D(uGran,q/2300.+uTime*.004).g,tx2=texture2D(uGran,q/760.-uTime*.006).g,net=texture2D(uGran,q/34000.+.2).b;
  float I=.26+.86*g*g*(1.6-.6*g)+(tx-.5)*.55*g+(tx2-.5)*.28*(1.-smoothstep(1500.,9000.,t));I*=.82+.5*smoothstep(.35,.75,net);
  float hotS=0.,um=0.;
  for(int k=0;k<3;k++){vec4 S=uSpot[k];vec2 d=p.xz-S.xy;float R=S.z;float r0=length(d);if(r0<R*2.6){
    // çöküntü: leke tabanı fotosferden aşağıdadır (Wilson etkisi)
    float dep=(1.-smoothstep(R*.35,R*1.02,r0))*R*.42;d-=vd*-dep;float a=atan(d.y,d.x);
    float wob=(texture2D(uGran,d/9000.+S.w).b-.5)*.55+(texture2D(uGran,d/2600.+S.w).b-.5)*.22;float r=length(d)/R*(1.+wob);
    float sw=a+.35*log(max(r,.05))*sin(S.w*9.);
    float f1=texture2D(uGran,vec2(sw/6.2831853*3.,r*.30+uTime*.006)).a,f2=texture2D(uGran,vec2(sw/6.2831853*7.,r*.55+uTime*.010+.3)).a;
    float fil=smoothstep(.30,.72,f1*.62+f2*.38);
    float pen=1.-smoothstep(.93,1.10,r+(f1-.5)*.22),umb=1.-smoothstep(.34,.52,r+(f1-.5)*.24);
    float dots=pow(texture2D(uGran,d/3100.+.6).r,3.)*.10;
    float bridge=(1.-smoothstep(.0,.05,abs(d.y/R+.18*sin(d.x/R*4.+S.w)+.05)))*.35*tx;
    float Ip=.10+.62*fil*(.55+.6*r);float Iu=.022+dots+bridge*step(1500.,R);
    I=mix(I,Ip,pen);I=mix(I,Iu,umb);um=max(um,umb);
    float pl=(1.-smoothstep(1.1,2.5,r))*(1.-pen);I+=pl*smoothstep(.45,.75,net*.4+tx*.6)*.55;}}
  // sıcaklık -> renk
  vec3 cc=mix(uLow*.55,uMid,smoothstep(.02,.62,I));cc=mix(cc,uHot,smoothstep(.62,1.45,I));cc*=.10+I*1.02;cc=mix(cc,uLow*I*2.2,um*.6);
  // kenar kararması: ufka doğru koyulaşır ve kızarır; fakülalar kenarda belirir
  float lm=.30+.70*pow(mu,.55);cc*=mix(uMid/max(uMid.r,1e-3),vec3(1.),pow(mu,.4))*lm*1.12;
  cc+=uHot*smoothstep(.6,.85,net+tx*.25)*(1.-smoothstep(.05,.4,mu))*.16;
  // parlama kurdeleleri
  if(uFl.w>.004){vec2 d=(p.xz-uFl.xy)/2600.;float cv=.22*sin(d.x*2.6+1.)+.10*sin(d.x*7.);float ln=1.-smoothstep(.7,1.25,abs(d.x));
   for(int s=0;s<2;s++){float o=d.y-cv+(s==0?1.:-1.)*uFl.z;float w=.045+.05*tx;cc+=(exp(-o*o/(w*w))*3.4+exp(-abs(o)*6.)*.22)*ln*uFl.w*mix(uHot,vec3(1.),.6)*(.5+tx);}}
  float fog=1.-exp(-t*1.6e-5);cc=mix(cc,mix(uMid,uHot,.35)*.62,fog*.75);
  col=mix(col,cc,smoothstep(0.,1.,dd*.5*abs(b)/(RB*aa*dip)));
 }
 vec4 v=texture2D(uVolC,vUv);col=col*v.a+v.rgb;
 gl_FragColor=vec4(max(col,vec3(0.)),1.);}`;

// Eğri şerit demeti: koronal ilmekler (mode 0) ve spiküller (mode 1) tek geometriyle
function ribbons(mode, count, segs, uniforms) {
  const g = new THREE.InstancedBufferGeometry(), p = [], ix = [];
  for (let i = 0; i <= segs; i++) { p.push(i / segs, -1, 0, i / segs, 1, 0); if (i < segs) { const a = i * 2; ix.push(a, a + 1, a + 2, a + 2, a + 1, a + 3); } }
  g.setAttribute('position', new THREE.Float32BufferAttribute(p, 3)); g.setIndex(ix); g.instanceCount = count;
  const common = `${GLOBE}varying vec2 vP;varying vec3 vI;varying float vD,vF;uniform float uTime;
    vec3 bend(vec3 q){vec2 d=q.xz-cameraPosition.xz;q.y+=S0-dot(d,d)/(2.*RB);return q;}
    void emit(vec3 a,vec3 b,float s,float w){vec4 A=viewMatrix*vec4(bend(a),1.),B=viewMatrix*vec4(bend(b),1.);vec2 e=B.xy*(-A.z)-A.xy*(-B.z);float l=length(e);vec2 n=l>1e-3?vec2(-e.y,e.x)/l:vec2(1,0);
     vD=length(A.xyz);float mw=vD*.0017;vF=min(1.,w/mw);A.xy+=n*s*max(w,mw);gl_Position=projectionMatrix*A;}`;
  const m = new THREE.ShaderMaterial({ uniforms, transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, side: THREE.DoubleSide,
    vertexShader: mode === 0 ? `attribute vec4 a,b,c;${common}uniform vec4 uSpot[3];
      vec3 arc(float s){float th=3.14159*s;int k=int(c.w+.5);vec2 o=k==0?uSpot[0].xy:k==1?uSpot[1].xy:uSpot[2].xy;vec2 A=o+a.xy,B=o+a.zw;vec2 mid=(A+B)*.5,hf=(B-A)*.5;vec2 pr=vec2(-hf.y,hf.x)/max(length(hf),1.);
       float y=sin(th);float br=1.+.02*sin(uTime*(.5+c.y)+c.x*20.);return vec3(0.,b.x*y*br-40.,0.)+vec3(mid.x-hf.x*cos(th)*(1.+.25*y),0.,mid.y-hf.y*cos(th)*(1.+.25*y))+vec3(pr.x,0.,pr.y)*b.y*y*(1.+.03*sin(uTime*.7+c.x*9.));}
      void main(){float s=position.x;vP=vec2(s,position.y);vI=c.xyz;emit(arc(s),arc(s+.012),position.y,b.z*(.55+.75*sin(3.14159*s)));}`
      : `attribute vec4 sd;${common}uniform vec2 uCell2;
      void main(){float s=position.x;vec2 bx=vec2(15000.);vec2 q=mod(sd.xy*bx-cameraPosition.xz-uCell2,bx)-bx*.5+uCell2+cameraPosition.xz;
       float lf=fract(uTime*(.05+.05*sd.z)+sd.w);float hgt=(260.+720.*sd.z*sd.z)*sin(3.14159*lf);vec2 ln=(fract(sd.zw*vec2(13.7,31.1))-.5)*1.1;
       vec3 o=vec3(q.x,-20.,q.y);vec3 A=o+vec3(ln.x*s*s,s,ln.y*s*s)*hgt,B=o+vec3(ln.x*(s+.1)*(s+.1),s+.1,ln.y*(s+.1)*(s+.1))*hgt;
       vP=vec2(s,position.y);vI=vec3(sd.zw,sin(3.14159*lf));emit(A,B,position.y,(30.+30.*sd.w)*(1.-s*.75));
       vF*=(1.-smoothstep(5200.,7400.,length(q-uCell2-cameraPosition.xz)));}`,
    fragmentShader: mode === 0 ? `varying vec2 vP;varying vec3 vI;varying float vD,vF;uniform float uTime,uFlareK;uniform vec3 uHot,uMid,uLoop;${NOISE}${OCC}
      void main(){float x=1.-vP.y*vP.y;float n=vnoise(vec2(vP.x*9.-uTime*(.25+vI.y*.5)*sign(vI.z-.5),vI.x*90.));float bl=pow(vnoise(vec2(vP.x*26.+uTime*(.7+vI.y)*sign(vP.x-.5),vI.x*50.)),5.)*2.6;
       float ft=.55+1.1*pow(abs(vP.x*2.-1.),4.);float I=x*x*(.18+.95*n*n+bl)*ft*(.35+vI.y);
       vec3 c=mix(uMid,uLoop,.35+.65*vI.x);c=mix(c,vec3(.75,.9,1.25)*1.4,uFlareK*.7);
       gl_FragColor=vec4(c*I*vF*(.62+uFlareK*.75)*volOcc(vD)*exp(-vD*3.5e-5),1.);}`
      : `varying vec2 vP;varying vec3 vI;varying float vD,vF;uniform float uTime;uniform vec3 uHot,uMid;${NOISE}${OCC}
      void main(){float x=1.-vP.y*vP.y;float n=.35+.9*vnoise(vec2(vP.y*2.2+vI.x*40.,vP.x*3.-uTime*.8));float I=x*pow(max(1.-vP.x,0.),1.4)*smoothstep(0.,.12,vP.x)*n*vI.z;
       gl_FragColor=vec4(mix(uMid,uHot,I)*I*vF*.62*volOcc(vD)*exp(-vD*8e-5),1.);}` });
  const mesh = new THREE.Mesh(g, m); mesh.frustumCulled = false; mesh.renderOrder = mode ? 1 : 2; return mesh;
}

export function createStarWorld(ctx, env, body) {
  const group = new THREE.Group(), bus = ctx.bus, eu = env.u, R = rng(seedOf(body.id)), r = ctx.renderer, det = ctx.quality.detail, floorY = -1500, ceilY = 2600, K = body.tempK || 5772;
  // Sıcaklığa göre renk rampası; parlaklık kontrollü: ortalama ~.5, yalnız en sıcak yerler ışır
  const cool = Math.pow(clamp((5800 - K) / 3300), .6), base = new THREE.Color(body.color);
  const uMid = new THREE.Color(1, .34, .045).lerp(new THREE.Color(.95, .13, .025), cool), uLow = new THREE.Color(.42, .065, .008).lerp(new THREE.Color(.26, .018, .008), cool), uHot = new THREE.Color(1.35, .74, .22).lerp(new THREE.Color(1.3, .36, .10), cool);
  const uLoop = new THREE.Color(1.4, .74, .24).lerp(new THREE.Color(1.4, .34, .16), cool);
  eu.uSunDir.value.set(.1, -1, -.25).normalize(); eu.uSunColor.value.copy(base).multiplyScalar(2.2); eu.uAmbient.value.copy(base).multiplyScalar(.4); eu.uFogColor.value.copy(uMid).multiplyScalar(.5); eu.uFogDensity.value = env.baseFog = 1e-5;
  // granül dokusu
  const gt = new THREE.WebGLRenderTarget(1024, 1024, { depthBuffer: false, wrapS: THREE.RepeatWrapping, wrapT: THREE.RepeatWrapping, generateMipmaps: true, minFilter: THREE.LinearMipmapLinearFilter, anisotropy: Math.min(8, r.capabilities.getMaxAnisotropy()) });
  { const q = screenQuad(BAKE, {}), s = new THREE.Scene(), c = new THREE.Camera(), p = r.getRenderTarget(); s.add(q); r.setRenderTarget(gt); r.render(s, c); r.setRenderTarget(p); q.geometry.dispose(); q.material.dispose(); }

  const arch = [0, 1, 2, 3].map(() => new THREE.Vector4()), archB = [0, 1, 2, 3].map(() => new THREE.Vector4());
  const spots = [new THREE.Vector4(-900, -5200, 2300, .37), new THREE.Vector4(2900, -8200, 1300, .71), new THREE.Vector4(-6800, -11500, 1900, .13)];
  const uni = { uTime: eu.uTime, uHot: { value: uHot }, uMid: { value: uMid }, uLow: { value: uLow }, uLoop: { value: uLoop }, uSpot: { value: spots }, uA: { value: arch }, uAb: { value: archB }, uCme: { value: new THREE.Vector4() }, uFl: { value: new THREE.Vector4(-900, -5200, .2, 0) }, uFlareK: { value: 0 }, uGran: { value: gt.texture }, uCell: { value: 9000 * (1 - cool * .25) }, uGlowK: { value: 1 }, uCell2: { value: new THREE.Vector2() } };
  const setArch = (i, x, z, ang, span, H, th, st, seed) => { arch[i].set(x, z, ang, span); archB[i].set(H, th, st, seed); };
  setArch(0, -400, -9800, .35, 3600, 4300, 420, 1, 1.2); setArch(1, 5200, -6200, -.9, 2400, 2700, 300, .9, 3.1); setArch(2, -6500, -4200, 1.2, 3000, 3300, 330, .9, 5.3);
  const vol = createVolume(ctx, { march: MARCH, uniforms: uni, sunShafts: false }); vol.scaleMul = 1;
  const back = screenQuad(COMP, { ...uni, ...vol.u }); group.add(back);
  const occ = { ...uni, uVolC: vol.u.uVolC, uVolD: vol.u.uVolD, uRes: vol.u.uRes };

  // koronal ilmekler: lekelerin iki kutbu arasında alan çizgisi demetleri
  const nL = [130, 190, 280][det], loops = ribbons(0, nL, [40, 52, 64][det], occ), a = new Float32Array(nL * 4), b = new Float32Array(nL * 4), c = new Float32Array(nL * 4);
  for (let i = 0; i < nL; i++) {
    const k = i % 5 < 3 ? 0 : i % 5 - 2, sc = [1, .62, .85][k], fam = R(), base2 = [.6, -.5, 1.1][k] + (R() - .5) * .5, span = sc * (1400 + 4200 * fam), dx = Math.cos(base2), dz = Math.sin(base2), j1 = 330 * sc * (.5 + fam), px = (R() - .5) * 2 * j1, pz = (R() - .5) * 2 * j1;
    const ox = [900, 200, 300][k] * (R() * .4 + .8), oz = [300, 100, 500][k];
    a.set([ox - dx * span * .32 + px * .5, oz - dz * span * .32 + pz * .5, ox + dx * span * .68 + (R() - .5) * 2.4 * j1, oz + dz * span * .68 + (R() - .5) * 2.4 * j1], i * 4);
    b.set([span * (.52 + R() * .35), (R() - .5) * span * .5, 9 + R() * 17 * sc, 0], i * 4); c.set([R(), R() * R(), R(), k], i * 4);
  }
  loops.geometry.setAttribute('a', new THREE.InstancedBufferAttribute(a, 4)); loops.geometry.setAttribute('b', new THREE.InstancedBufferAttribute(b, 4)); loops.geometry.setAttribute('c', new THREE.InstancedBufferAttribute(c, 4)); group.add(loops);
  const nS = [650, 1100, 1900][det], spic = ribbons(1, nS, 6, occ), sd = new Float32Array(nS * 4); for (let i = 0; i < sd.length; i++) sd[i] = R(); spic.geometry.setAttribute('sd', new THREE.InstancedBufferAttribute(sd, 4)); group.add(spic);
  const embers = createStreaks({ count: [90, 150, 240][det], box: 420, width: .28, len: 7, color: uHot.clone().multiplyScalar(2.6), alpha: .75, mode: 1, seed: 4, additive: true }); embers.w.target = embers.w.amount = .7; group.add(embers.mesh);
  const veil = createStreaks({ count: 16 + det * 6, box: 640, width: 34, len: 90, color: uMid.clone().multiplyScalar(.5), alpha: .16, seed: 15, additive: true }); veil.w.target = veil.w.amount = 1; group.add(veil.mesh);

  const hemi = new THREE.HemisphereLight(uLow, uMid.clone().lerp(new THREE.Color(1, .8, .6), .4), 2.6), key = new THREE.DirectionalLight(base, 2.2); key.position.set(10, -100, -35); group.add(hemi, key, key.target);
  const items = (ITEMS[body.id] || ITEMS.sun).map(([id, name, info, kind, x, y, z, radius]) => ({ id, name, info, kind, position: V(x, y, z), radius, scanned: false }));
  const markers = createMarkers(vol, items, 0x9fdcff); group.add(markers.group);

  const LIST = ['prominence', 'flare', 'cme'], DUR = { prominence: 30, flare: 16, cme: 22 }, active = [], timers = {}, evPos = V(0, 0, 0), dir = V(0, 0, -1), shipP = V(0, 600, 0), hz = { type: 'heat', level: 0 }, cmeP = V(0, 0, 0);
  let hazard = null, next = 12, order = 0, label = 1.6, flare = 0, erupt = 0, passed = false;
  const on = (n) => active.includes(n);
  const ahead = (d, s, o) => { const l = Math.hypot(dir.x, dir.z) || 1; return o.set(shipP.x + dir.x / l * d - dir.z / l * s, 0, shipP.z + dir.z / l * d + dir.x / l * s); };
  function trigger(name) {
    if (!DUR[name]) return false; if (on(name)) return true;
    active.push(name); timers[name] = DUR[name];
    if (name === 'prominence') { ahead(5200, (R() - .5) * 1800, evPos); setArch(3, evPos.x, evPos.z, Math.atan2(dir.x, -dir.z) + .3 * (R() - .5), 1500, 500, 260, 0, R() * 6); erupt = 0; evPos.y = 800; }
    if (name === 'flare') { ahead(6200, 0, evPos); uni.uFl.value.set(evPos.x, evPos.z, .12, 0); evPos.y = S0 + 300; bus.emit('lightning', { distance: 6500, power: .8 }); ctx.fx.flash = Math.max(ctx.fx.flash, .35); }
    if (name === 'cme') { ahead(8800, 0, evPos); cmeP.copy(evPos); uni.uCme.value.set(evPos.x, evPos.z, 600, 0); passed = false; evPos.y = 0; }
    bus.emit('event:start', { name, position: evPos.clone() }); return true;
  }
  function end(n) { active.splice(active.indexOf(n), 1); bus.emit('event:end', { name: n }); }
  const world = {
    _dev: { uni, vol }, group, active, get hazard() { return hazard; }, items, nearItem: null, scanProgress: 0, floorY, ceilY, trigger, label: 'ısı kalkanı simülasyonu',
    update(dt, t, p) {
      shipP.copy(p); updateScan(ctx, world, dt, p); const cam = ctx.camera.position; ctx.camera.getWorldDirection(dir);
      if (dt > 0) {
        if (label > 0 && (label -= dt) <= 0) bus.emit('toast', { text: 'Isı kalkanı simülasyonu: gerçekte hiçbir gemi buraya dayanamaz', kind: 'info' });
        next -= dt; if (next <= 0) { trigger(LIST[order++ % 3]); next = 28 + R() * 20; }
        for (let i = active.length - 1; i >= 0; i--) if ((timers[active[i]] -= dt) <= 0) end(active[i]);
        // geride kalan lekeler ve kemerler ufkun ötesinde yeniden doğar: dünya bitmez
        const l = Math.hypot(dir.x, dir.z) || 1, fx = dir.x / l, fz = dir.z / l;
        for (let i = 0; i < 3; i++) for (const o of [spots, arch]) { const s = o[i], dx = s.x - p.x, dz = s.y - p.z; if (dx * dx + dz * dz > 34000 * 34000) { const side = (R() - .5) * 15000; s.x = p.x + fx * 31000 - fz * side; s.y = p.z + fz * 31000 + fx * side; } }
      }
      const life = on('prominence') ? 1 - timers.prominence / DUR.prominence : 1; erupt = life;
      if (life < 1) { const g = smooth(0, .55, life); archB[3].x = 500 + 5200 * g; arch[3].w = 1500 + 1500 * g; archB[3].y = 260 + 240 * g; archB[3].z = 1.35 * smooth(0, .08, life) * smooth(1, .75, life); env.shake = Math.max(env.shake, .22 * archB[3].z * smooth(5000, 1500, Math.hypot(arch[3].x - p.x, arch[3].y - p.z))); } else archB[3].z = 0;
      if (on('flare')) { const k = 1 - timers.flare / DUR.flare; flare = smooth(0, .05, k) * Math.exp(-k * 3.2) * (1 - k) * 1.5; uni.uFl.value.z = .1 + .32 * k; if (k < .2) env.shake = Math.max(env.shake, .3); } else flare = damp(flare, 0, 3, dt);
      uni.uFl.value.w = flare; uni.uFlareK.value = Math.min(flare, 1.2); uni.uGlowK.value = 1 + flare * .5;
      const C = uni.uCme.value; let hit = 0;
      if (on('cme')) { const k = 1 - timers.cme / DUR.cme; C.z = 600 + 17000 * k * (.35 + .65 * k); C.w = 1.15 * smooth(0, .06, k) * smooth(1, .6, k); const gap = Math.abs(Math.hypot(C.x - p.x, C.y - p.z, (p.y - S0) * .9) - C.z); hit = smooth(2200, 0, gap) * C.w; env.shake = Math.max(env.shake, hit * .8); if (!passed && gap < 500) { passed = true; ctx.fx.flash = Math.max(ctx.fx.flash, .3); bus.emit('impact', { distance: 0, power: .7 }); } } else C.w = 0;
      eu.uFlash.value = damp(eu.uFlash.value, flare * .6, 12, dt);
      const low = smooth(550, floorY, p.y);
      embers.w.vel.set(18, 60, 12); embers.w.target = .55 + .45 * Math.max(low, hit); veil.w.vel.set(10, 34, 0);
      embers.update(dt, ctx.camera); veil.update(dt, ctx.camera); markers.update(dt, t);
      ctx.camera.getWorldDirection(dir); uni.uCell2.value.set(dir.x * 5200, dir.z * 5200);
      hz.level = clamp(.03 + low * .85 + flare * .2 + hit * .5); hazard = hz; env.heat = .12 + low * .55 + hit * .3; env.wind.set(0, 12 * low, 0);
      key.intensity = 2.2 + flare * 2;
    },
    dispose() { vol.dispose(); gt.dispose(); back.geometry.dispose(); back.material.dispose(); [loops, spic].forEach((m) => { m.geometry.dispose(); m.material.dispose(); }); embers.dispose(); veil.dispose(); markers.dispose(); hemi.dispose(); key.dispose(); env.heat = 0; },
  };
  return world;
}
