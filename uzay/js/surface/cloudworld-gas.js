import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { clamp, damp, smooth, rng, seedOf } from '../core/util.js';
import { createVolume, screenQuad, RAY } from './cloudworld-vol.js';
import { createBolt, createStreaks, createGems, createAurora, createMarkers, updateScan } from './cloudworld-fx.js';

const V = (x, y, z) => new THREE.Vector3(x, y, z);
// Dünya başına görünüm. ref: güneşe doğru; stretch: rüzgâr yönünde (x) uzama; cover: örtü; tower: kule gücü; soft: yumuşaklık; haze: pus (1/m)
const LOOK = {
  jupiter: { sun: V(-.42, .36, -.83), sunI: 3.3, seed: [.13, .31], sunSize: .0045, stretch: .8, cover: 0, erode: 1, soft: 1, haze: 6.4e-5, layer: 1, anvil: 1, cirrus: .5, amb: .62, band: .75, glow: [.16, .035, .01], shaft: .85,
    storm: [3600, -9800, 1900, .85], moons: [[-.16, .30, -.94, .017, 0xe8d06a], [.2, .43, -.88, .011, 0xd8d0c4]], top: 1, horizon: 0xf0c998, wisp: 0xffe8cc, aurora: [0x5a7bff, 0xc060ff], bolt: 0xb8c8ff },
  saturn: { sun: V(.46, .27, -.85), sunI: 3.3, seed: [.62, .2], sunSize: .0035, stretch: .62, cover: -.03, erode: .8, soft: 1.5, haze: 6.5e-5, layer: 1.5, anvil: .5, cirrus: .8, amb: .66, band: .6, glow: [.12, .06, .015], shaft: .8,
    storm: [-5200, -13000, 1700, 0], moons: [[-.3, .22, -.92, .012, 0xe8b860]], top: 1, horizon: 0xf6d79a, wisp: 0xfff0cc, aurora: [0x60ffb0, 0xff5090], bolt: 0xd0d8ff, rings: 1 },
  uranus: { sun: V(-.86, .36, -.36), sunI: 4.2, seed: [.35, .74], sunSize: .003, stretch: .5, cover: .06, erode: .6, soft: 2.4, haze: 8.5e-5, layer: 1.9, anvil: .2, cirrus: .55, amb: 1.05, band: .5, glow: [.0, .05, .07], shaft: .5,
    storm: [4600, -12000, 1600, 0], moons: [], top: 1.1, horizon: 0xd2f6f4, wisp: 0xe4ffff, aurora: [0x60ffd0, 0x60a0ff], bolt: 0xc0f0ff },
  neptune: { sun: V(.4, .37, -.84), sunI: 3.4, seed: [.81, .55], sunSize: .0028, stretch: .42, cover: -.02, erode: .85, soft: 1.5, haze: 6e-5, layer: 1.2, anvil: .7, cirrus: 1.5, amb: .6, band: .9, glow: [.004, .014, .07], shaft: .8,
    storm: [-4200, -10500, 2100, .7], moons: [[-.12, .4, -.91, .012, 0xd8c8c4]], top: .8, horizon: 0x6f9df0, wisp: 0xd4e4ff, aurora: [0x60ffc0, 0x7060ff], bolt: 0xc0d0ff },
  hd189733b: { sun: V(-.3, .24, -.92), sunI: 4.4, seed: [.27, .9], sunSize: .036, stretch: .3, cover: -.01, erode: .95, soft: 1.2, haze: 6.5e-5, layer: 1.1, anvil: .4, cirrus: 1.1, amb: .5, band: .9, glow: [1.5, .3, .045], shaft: 1,
    storm: [5200, -12000, 1900, 0], moons: [], top: .7, horizon: 0x4f7fdc, wisp: 0xb8d0ff, aurora: [0x4080ff, 0xff6030], bolt: 0xc8d8ff },
};
const ITEMS = {
  jupiter: [['jup-amonyak', 'Amonyak bulutu', 'Jüpiter’in en üstteki beyaz bulutları donmuş amonyak kristallerinden oluşur; sıcaklık burada −145 °C dolayındadır.', 'cloud', 260, 760, -2300, 330],
    ['jup-subuhari', 'Su buharı kulesi', 'Derindeki su bulutlarından yükselen bu sıcak kuleler 50 km’yi aşabilir ve gezegenin en güçlü yıldırımlarını doğurur.', 'tower', -1350, 1250, -4700, 560],
    ['jup-firtina', 'Fırtına gözü', 'Büyük Kırmızı Leke en az 190 yıldır izleniyor ve Dünya’dan daha geniş. Kenarında rüzgâr saatte 430 km’yi aşar.', 'storm', 3600, 700, -9800, 1300],
    ['jup-kusak', 'Kuşak sınırı', 'Açık renkli bölgelerde gaz yükselir, koyu kuşaklarda alçalır. Sınırlarında jet rüzgârları ters yönlere eser.', 'band', -300, 150, -7600, 420]],
  saturn: [['sat-amonyak', 'Amonyak pusu', 'Satürn’ün altın rengi, bulutların üstünü örten kalın amonyak pusundan gelir.', 'cloud', -240, 780, -2300, 330],
    ['sat-halka', 'Halka gölgesi', 'Halkalar gezegene gölge bantları düşürür. Ana halkalar yüz binlerce kilometre genişliğinde, ama çoğu yerde yalnızca 10 m kadar kalındır.', 'shadow', 420, 420, -4600, 420],
    ['sat-elmas', 'Elmas yağmuru bölgesi', 'Yıldırımlar metanı parçalar; oluşan karbon, derinlere düşerken basınçla elmasa dönüşebilir. Bu bir kuramdır, henüz doğrudan gözlenmedi.', 'diamond', -600, -250, -6900, 480],
    ['sat-buyukfirtina', 'Büyük beyaz leke', 'Yaklaşık 30 yılda bir Satürn’de gezegeni çepeçevre saran dev fırtınalar kopar; sonuncusu 2010’da başladı.', 'tower', 1500, 1300, -9400, 600]],
  uranus: [['ura-metan', 'Metan bulutu', 'Metan kırmızı ışığı soğurur; Uranüs’ün camgöbeği rengi buradan gelir.', 'cloud', 260, 720, -2300, 330],
    ['ura-pus', 'Durgun pus tabakası', 'Uranüs’ün pusu Neptün’ünkinden kalındır; bu yüzden daha soluk ve pürüzsüz görünür.', 'haze', -520, 1050, -4700, 460],
    ['ura-elmas', 'Elmas yağmuru bölgesi', 'Laboratuvarda plastiğe lazerle benzer basınç uygulandığında küçücük elmaslar oluştu; buz devlerinin derinlerinde de olabilir.', 'diamond', 500, -250, -7000, 480],
    ['ura-h2s', 'Hidrojen sülfür bulutu', 'Uranüs’ün bulutlarında hidrojen sülfür saptandı. Yani koklayabilseydin çürük yumurta kokusu alırdın.', 'cloud', -900, 250, -9200, 480]],
  neptune: [['nep-sirrus', 'Metan sirrüsü', 'Bu beyaz teller donmuş metan kristalleridir. Voyager 2, alttaki bulutlara düşen gölgelerini 1989’da görüntüledi.', 'cloud', -260, 1000, -2300, 330],
    ['nep-koyu', 'Büyük Koyu Leke', 'Neptün’ün koyu girdapları birkaç yıl içinde belirip kaybolur. Çevrelerinde Güneş Sistemi’nin en hızlı rüzgârları eser.', 'storm', -4200, 700, -10500, 1400],
    ['nep-jet', 'Ses üstü jet akımı', 'Neptün’de rüzgâr saatte 2.000 km’yi aşabilir.', 'jet', 520, 560, -5000, 440],
    ['nep-elmas', 'Elmas yağmuru bölgesi', 'Basınç ve ısı, metandaki karbonu elmas kristallerine sıkıştırıyor olabilir.', 'diamond', -500, -250, -7300, 480]],
  hd189733b: [['hdb-silikat', 'Silikat bulutu', 'Mavi rengin kaynağı deniz değil: atmosferdeki silikat tanecikleri mavi ışığı saçar.', 'cloud', 260, 760, -2300, 330],
    ['hdb-cam', 'Erimiş cam akıntısı', 'Silikat tanecikleri burada cama dönüşüp rüzgârla yana doğru savrulabilir. Rüzgâr hızı saatte binlerce kilometredir.', 'glass', -480, 560, -4900, 460],
    ['hdb-kor', 'Kor derinlik', 'Gezegenin yıldızına bakan yüzü 900 °C’nin üstündedir. Alttan gelen kızıl parıltı sanatçı yorumudur.', 'ember', 420, -480, -7200, 500]],
};
const FIELD = /* glsl */`
uniform sampler2D uMacro;uniform vec4 uStorm,uTower;uniform vec3 uShape,uShape2;uniform vec2 uSeed;uniform float uStretch,uTime,uDrift;
// Bulut alanı: s>0 bulut. T(xz) kule alanı ile yüksekliğe bağlı eşik thr(y) farkı -> teraslar, kuleler, örsler, uçurumlar
float thr(float y){
 float a=.20*smoothstep(-2700.,-1100.,y)+.27*smoothstep(-700.,120.,y)+.34*clamp((y-120.)/2500.,0.,1.)+max(y-2700.,0.)*.0012;
 a-=uShape.x*.15*exp(-(y-2250.)*(y-2250.)/70000.);
 float l=y*.0036;a+=uShape.y*.022*(abs(fract(l)-.5)*4.-1.)*smoothstep(-900.,-200.,y);
 a-=.34*(1.-smoothstep(-2300.,-1300.,y));  // uçurumun dibindeki taban örtüsü
 return a+.02;}
float macro(vec2 q,out vec4 m){
 vec2 w=vec2((q.x-uDrift)*uStretch,q.y);
 m=textureLod(uMacro,w*(1./30000.)+uSeed,0.);
 vec4 m2=textureLod(uMacro,mat2(.86,.5,-.5,.86)*w*(1./71000.)+uSeed.yx*1.7,0.);
 float T=.50+(m.r*.6+m2.g*.52-.47)*2.7+uShape.z;
 float c=q.x+620.*sin(q.y*.00041+.4)+260.*sin(q.y*.00113);T-=.28*exp(-c*c/1.5e6);           // uçuş kanyonu
 float bd=sin(q.y*.00062+m2.b*2.2);T+=.07*bd;                                                  // kuşak/bölge
 vec2 tw=q-uTower.xy;T+=uTower.z*exp(-dot(tw,tw)/(uTower.w*uTower.w));
 vec2 d=q-uStorm.xy;float r=length(d);
 if(uStorm.w>.004&&r<uStorm.z*5.){
  float R=uStorm.z,k=(1.-smoothstep(2.2,5.,r/R))*uStorm.w,a=atan(d.y,d.x)/6.2831853,lr=log(max(r,60.)/R);
  float sp=textureLod(uMacro,vec2(a+lr*.42-uTime*.0045,lr*.16+.4),0.).r,sp2=textureLod(uMacro,vec2(a*2.+lr*.9-uTime*.011,lr*.35+.1),0.).r;
  float x=r/R;float S=.50+.38*exp(-(x-1.28)*(x-1.28)*7.)-.52*(1.-smoothstep(.55,1.02,x))-.10*smoothstep(1.7,3.6,x)+(sp-.5)*.34+(sp2-.5)*.17;
  T=mix(T,S,k);m.b=mix(m.b,.5+(sp-.5)*1.6,k*.9);}
 return T;}
`;
const SKY = /* glsl */`
uniform vec3 uHor,uZen,uDeep,uSunDir,uSunC,uGlow;uniform float uDepthK;
vec3 skyCol(vec3 rd){float y=rd.y,mu=max(dot(rd,uSunDir),0.);
 vec3 c=mix(uHor,uZen,1.-exp(-max(y,0.)*4.2));c=mix(c,uDeep+uGlow*mix(.05,.22,(1.-smoothstep(-.9,-.1,y))),1.-exp(min(y+.015,0.)*6.));
 float g=smoothstep(-.35,.1,y);return c+uSunC*uHor*((pow(mu,5.)*.10+pow(mu,40.)*.22)*g*uDepthK);}
`;
const MARCH = /* glsl */`
layout(location=0) out vec4 oC;layout(location=1) out vec4 oD;
varying vec2 vUv;precision highp sampler3D;
uniform sampler3D uNoise;uniform int uSteps;uniform float uFrame,uSoft,uErode,uHaze,uAmbK,uBandK,uRingSh,uHd;
uniform vec3 uB0,uB1,uB2,uB3;uniform vec4 uBoltP[3];uniform vec3 uBoltC;
${RAY}${FIELD}${SKY}
float ringSh(float z){float a=z*.00021+.3;float s=smoothstep(.15,.3,fract(a))*(1.-smoothstep(.8,.95,fract(a)));float f=.75+.25*sin(z*.0061)*sin(z*.0023);return 1.-s*f*.62;}
void main(){
 vec3 ro=uCamPos,rd=viewRay(vUv);float j=ign(gl_FragCoord.xy,uFrame);
 float n=float(uSteps),tmax=38000.,t=j*30.,T=1.,dw=0.,ds=0.,mu=dot(rd,uSunDir);
 vec3 col=vec3(0.),hz=skyCol(rd);
 float grow=.092*(40./n)+.012,ps=-1.,pt=0.;bool fine=false;float E=.30*uErode;
 float ph=.55+.42*pow(max(mu,0.),3.)+1.5*pow(max(mu,0.),24.);
 float hzA=exp(-max(ro.y+1500.,0.)/3200.);
 if(ro.y>3300.&&rd.y<-.01)t=max((3300.-ro.y)/rd.y,0.)*(1.+.10*j);
 for(int i=0;i<80;i++){
  if(i>=uSteps||t>tmax||T<.025)break;
  vec3 p=ro+rd*t;if(p.y>3350.&&rd.y>=0.)break;if(p.y<-3300.&&rd.y<0.){break;}
  float ms=(22.+t*grow)*(.8+.4*fract(j+float(i)*.618));vec4 m;float F=macro(p.xz,m);float th=thr(p.y);float s=F-th;
  if(s<-E-.02){ps=s;pt=t;fine=false;t+=max((-E-s)*1000.,ms);continue;}
  vec3 np=vec3((p.x-uDrift*1.4)*mix(1.,uStretch,.7),p.y*1.25,p.z);
  vec4 a=texture(uNoise,np*(1./2700.));vec4 b=texture(uNoise,np*(1./690.)+.37);
  float e=(a.r-.36)*.55+(b.r-.36)*.24;
  float nf=(1.-smoothstep(300.,5200.,t));if(nf>0.)e+=(texture(uNoise,np*(1./190.)+vec3(0.,uTime*.004,0.)).g-.44)*.075*nf;
  s+=e*uErode;
  if(s<=0.){ps=s;pt=t;fine=false;t+=max(-s*760.,ms*.8);continue;}
  // yüzeye ilk giriş: aradaki geçiş noktasına geri dön (uzakta da keskin kenar)
  if(!fine&&i>0&&t-pt>60.){fine=true;t=mix(pt,t,clamp(ps/(ps-s)+.06,0.,1.));continue;}fine=true;
  // aydınlatma: yakın dokunuş (ayrıntı) + uzak dokunuş (kule gölgesi)
  vec3 q=np+uSunDir*vec3(1.,1.25,1.)*115.;
  float b1=texture(uNoise,q*(1./690.)+.37).r,a1=texture(uNoise,q*(1./2700.)).r;
  float s1=F-thr(p.y+uSunDir.y*115.)+((a1-.36)*.55+(b1-.36)*.24)*uErode;
  vec4 mm;vec3 pf=p+uSunDir*720.;float s2=macro(pf.xz,mm)-thr(pf.y)+(a.r-.36)*.22*uErode;
  float od=clamp(s1*11./uSoft,0.,1.2)*2.1+clamp(s2*6.+.12,0.,1.)*2.4;
  float sun=.80*exp(-od)+.20*exp(-od*.28);
  float dens=clamp(s*13./uSoft,0.,1.);
  float dt=min(ms,60.+t*.03),al=1.-exp(-dens*dt*(.0085+t*2.5e-6));
  float h=clamp((p.y+(m.b-.5)*1500.+1500.)/3100.,0.,1.);
  vec3 alb=mix(uB2,uB1,smoothstep(.12,.46,h));alb=mix(alb,uB0,smoothstep(.48,.86,h));
  float zb=smoothstep(.1,.8,sin(p.z*.00062+m.b*5.+p.y*.0011));alb=mix(alb,uB3,zb*uBandK*.55*(1.-smoothstep(.55,1.,h)));
  alb*=mix(vec3(1.),alb,.12+.5*(1.-sun));                          // çoklu saçılma: derinlikte renk doygunlaşır
  float open=smoothstep(-2300.,1700.,p.y),ao=mix(.42,1.,exp(-max(s,0.)*9.))*mix(.45,1.3,smoothstep(.15,.6,b.r));
  vec3 amb=mix(uDeep*.8,mix(uHor,uZen,.45),open*open)*uAmbK*ao+uGlow*exp(-(p.y+2600.)/1000.)*(.5+1.6*(1.-smoothstep(.2,.45,b.r)))*(1.-uHd);
  vec3 li=uSunC*sun*ph*mix(1.,ringSh(p.z+p.y*2.),uRingSh)*smoothstep(-3000.,-700.,p.y);
  for(int k=0;k<3;k++){if(uBoltP[k].w>.001){vec3 v=p-uBoltP[k].xyz;v.y*=.45;float d2=dot(v,v);amb+=uBoltC*(uBoltP[k].w*(9./(1.+d2/2.2e5)+.55/(1.+d2/9e6))*(.25+.75*dens));}}
  vec3 c=alb*(li+amb);
  if(uHd>.5){float cr=clamp(1.-abs(b.b-.5+(a.b-.5)*.35)*5.5,0.,1.);cr*=cr*cr;c+=uGlow*exp(-max(p.y+2300.,0.)/750.)*(cr*4.5+.5*(1.-smoothstep(.15,.5,b.r))+.05);}
  float tr=exp(-t*uHaze*(hzA+exp(-max(p.y+1500.,0.)/3200.))*.8);
  c=mix(hz,c,tr);
  float w=T*al;col+=c*w;dw+=t*w;ds+=w;T*=1.-al;t+=dt;
 }
 // dibe inen ışınlar: uçurumun karanlığı/koru
 oC=vec4(col,T<.03?0.:T);oD=vec4((ds>.02?dw/ds:tmax)*.001,0.,0.,1.);
}`;
const COMP = /* glsl */`
varying vec2 vUv;uniform sampler2D uVolC,uShaft;uniform float uSunSize,uCirrus,uRing,uStarK;uniform vec4 uMoon[2];uniform vec3 uMoonC[2];uniform vec3 uCirC;
uniform sampler2D uMacro;uniform float uStretch,uDrift;
${RAY}${SKY}${NOISE}
// Satürn halkaları: gezegen merkezinden geçen düzlemle gerçek kesişim (39° enlemden), gezegen gölgesi dahil
vec4 rings(vec3 rd){vec3 N=vec3(.07,.63,.776);N=normalize(N);float dn=dot(rd,N);if(dn>-.002)return vec4(0.);
 float t=-N.y/dn;vec3 h=vec3(0.,1.,0.)+rd*t;float r=length(h);if(r<1.11||r>2.28)return vec4(0.);
 float w=max(fwidth(r),1e-4);
 float d=mix(.06,.16,smoothstep(1.11,1.2,r))*step(r,1.24)+smoothstep(1.235,1.26,r)*(1.-smoothstep(1.50,1.53,r))*.30+smoothstep(1.515,1.54,r)*(1.-smoothstep(1.94,1.955,r))*.92+smoothstep(1.945,1.96,r)*(1.-smoothstep(2.02,2.03,r))*.10+smoothstep(2.022,2.032,r)*(1.-smoothstep(2.262,2.272,r))*.62;
 float f=vnoise(vec2(r*70.,3.))*.5+vnoise(vec2(r*210.,7.))*.32*(1.-smoothstep(.004,.02,w))+vnoise(vec2(r*640.,9.))*.2*(1.-smoothstep(.001,.006,w))+.12;d*=.45+f*.85;
 d*=1.-.85*(1.-smoothstep(0.,w+.004,abs(r-2.214)));
 float a=dot(h,uSunDir);float sh=a<0.?smoothstep(.985,1.03,length(h-uSunDir*a)):1.;
 vec3 c=mix(vec3(.66,.55,.42),vec3(1.,.90,.74),clamp(f*1.1,0.,1.))*(.55+.5*pow(max(dot(rd,uSunDir),0.),3.));
 return vec4(c*uSunC*.33*mix(.03,1.,sh),clamp(d,0.,1.));}
// Catmull-Rom büyütme (5 dokunuş): düşük çözünürlüklü hacmi keskin tutar
vec4 cr(sampler2D t,vec2 uv){vec2 S=vec2(textureSize(t,0)),p=uv*S,c=floor(p-.5)+.5,f=p-c,f2=f*f,f3=f2*f;
 vec2 w0=-.5*f3+f2-.5*f,w3=.5*f3-.5*f2,w12=1.-w0-w3,w2=-1.5*f3+2.*f2+.5*f,t0=(c-1.)/S,t3=(c+2.)/S,t12=(c+w2/w12)/S;
 vec4 r=texture2D(t,vec2(t12.x,t0.y))*(w12.x*w0.y)+texture2D(t,vec2(t0.x,t12.y))*(w0.x*w12.y)+texture2D(t,t12)*(w12.x*w12.y)+texture2D(t,vec2(t3.x,t12.y))*(w3.x*w12.y)+texture2D(t,vec2(t12.x,t3.y))*(w12.x*w3.y);
 float W=w12.x*w0.y+w0.x*w12.y+w12.x*w12.y+w3.x*w12.y+w12.x*w3.y;r/=W;return vec4(max(r.rgb,vec3(0.)),clamp(r.a,0.,1.));}
void main(){
 vec3 rd=viewRay(vUv);vec4 v=cr(uVolC,vUv);vec3 c=vec3(0.);
 if(v.a>.004){
  c=skyCol(rd);float mu=dot(rd,uSunDir),up=smoothstep(-.02,.12,rd.y);
  if(uStarK>.01&&rd.y>0.){vec3 q=rd*180.,f=floor(q);float h=hash13(f);vec3 o=fract(q)-.5-(hash33(f)-.5)*.6;c+=step(.985,h)*(1.-smoothstep(.0,.16,length(o)))*uStarK*rd.y*(h-.985)*90.;}
  if(uRing>.5&&rd.y>-.01){vec4 g=rings(rd);float k=g.a*smoothstep(.0,.2,rd.y)*uRing;c=mix(c,g.rgb+c*.45,k);}
  for(int i=0;i<2;i++){vec4 M=uMoon[i];if(M.w>0.){float d=dot(rd,M.xyz);if(d>.98){vec3 x=normalize(cross(M.xyz,vec3(0,1,0))),y=cross(x,M.xyz);vec2 q=vec2(dot(rd,x),dot(rd,y))/M.w;float r=dot(q,q);if(r<1.1){
    vec3 n=x*q.x+y*q.y-M.xyz*sqrt(max(1.-r,0.));float l=smoothstep(-.05,.9,dot(n,uSunDir))+.02;float te=.7+.5*fbm(q*3.+float(i)*9.,4);c+=uMoonC[i]*l*te*.75*(1.-smoothstep(.94,1.06,r));}}}}
  float sd=acos(clamp(mu,-1.,1.));float disc=(1.-smoothstep(uSunSize*.86,uSunSize,sd));
  float cir=0.;
  if(rd.y>.012){vec3 p=uCamPos+rd*((5600.-uCamPos.y)/rd.y);vec2 w=mat2(.83,-.56,.56,.83)*vec2(p.x-uDrift*2.2,p.z);w.x*=uStretch;w+=(texture2D(uMacro,w/61000.).rg-.45)*3800.;
   float far=exp(-length(p.xz-uCamPos.xz)*3.2e-5);
   float a=texture2D(uMacro,w/vec2(26000.,15000.)+.2).a,b=texture2D(uMacro,mat2(.96,.28,-.28,.96)*w/vec2(9000.,4300.)).a,g=texture2D(uMacro,w/47000.+.7).g;
   float g2=texture2D(uMacro,w/vec2(33000.,12000.)+.4).b;cir=smoothstep(.42,1.05,g2*.75+a*.35+b*.22+(g-.5)*.8)*(.45+.55*a+.35*b)*far*uCirrus;cir=clamp(cir,0.,.92);
   c=mix(c,uCirC*(.42+1.1*pow(max(mu,0.),6.)+.2*a),cir*.8);}
  c+=uSunC*(disc*14.+.9*exp(-max(sd-uSunSize,0.)*26.)*.5+exp(-max(sd-uSunSize,0.)*110.)*1.2)*(1.-cir*.75)*uDepthK*uDepthK*up;
 }
 c=c*v.a+v.rgb;
 c+=texture2D(uShaft,vUv).r*uSunC*uHor*.55*uDepthK;
 gl_FragColor=vec4(max(c,vec3(0.)),1.);
}`;

export function createGasWorld(ctx, env, body) {
  const K = body.clouds, L = LOOK[body.id] || LOOK.jupiter, group = new THREE.Group(), bus = ctx.bus, R = rng(seedOf(body.id)), eu = env.u;
  const floorY = -1500, ceilY = 2600, hot = K.tempC > 400;
  const col = (h, m = 1) => new THREE.Color(h).multiplyScalar(m);
  // --- ortam ---
  eu.uSunDir.value.copy(L.sun).normalize(); eu.uSunColor.value.set(K.sun).multiplyScalar(L.sunI);
  const horB = col(L.horizon, .62), zenB = col(K.skyTop, L.top), deepB = col(K.deep, 1.1), glowB = new THREE.Color(...L.glow);
  eu.uAmbient.value.copy(horB).multiplyScalar(.5); eu.uFogColor.value.copy(horB); eu.uFogDensity.value = env.baseFog = L.haze; env.wind.set(K.wind * .25, 0, 0);
  const pal = K.bands.map((h) => col(h)); // açık üst, orta, koyu alt, almaşık
  if (body.id === 'jupiter') { pal[0].setHex(0xf8ead4); pal[1].setHex(0xcc9468); pal[2].setHex(0x7c3517); }
  if (body.id === 'saturn') { zenB.setHex(0x4c6c9c); }
  if (body.id === 'jupiter') zenB.setHex(0x34609c);
  if (body.id === 'neptune') { pal[0].setHex(0xc4d8ff); pal[1].setHex(0x5a86e8); pal[2].setHex(0x1c3a9c); pal[3].setHex(0x2f58c4); }
  if (body.id === 'hd189733b') { pal[0].setHex(0xb4d0ff); pal[1].setHex(0x3f78ea); pal[2].setHex(0x24304c); pal[3].setHex(0x1c48b8); }
  if (body.id === 'uranus') { deepB.setHex(0x1f5f70); zenB.setHex(0x62a8bc); pal[0].setHex(0xe6fbfb); pal[1].setHex(0xa6e0e6); pal[2].setHex(0x70bccb); }
  const uni = {
    uTime: eu.uTime, uSeed: { value: new THREE.Vector2(...(L.seed || [.13, .31])) }, uSunDir: eu.uSunDir, uSunC: eu.uSunColor, uHor: { value: horB.clone() }, uZen: { value: zenB.clone() }, uDeep: { value: deepB.clone() }, uGlow: { value: glowB.clone() }, uDepthK: { value: 1 },
    uStorm: { value: new THREE.Vector4(...L.storm) }, uTower: { value: new THREE.Vector4(0, 0, 0, 900) }, uShape: { value: V(L.anvil, L.layer, L.cover) }, uStretch: { value: L.stretch }, uDrift: { value: 0 },
    uSoft: { value: L.soft }, uErode: { value: L.erode }, uHaze: { value: L.haze }, uAmbK: { value: L.amb }, uBandK: { value: L.band }, uRingSh: { value: L.rings ? 1 : 0 }, uHd: { value: hot ? 1 : 0 },
    uB0: { value: pal[0] }, uB1: { value: pal[1] }, uB2: { value: pal[2] }, uB3: { value: pal[3] }, uBoltP: { value: [0, 1, 2].map(() => new THREE.Vector4()) }, uBoltC: { value: col(L.bolt) },
  };
  const vol = createVolume(ctx, { march: MARCH, uniforms: uni }); vol.sunDir = eu.uSunDir.value;
  const moons = [0, 1].map((i) => { const m = L.moons[i]; return m ? new THREE.Vector4(...V(m[0], m[1], m[2]).normalize().toArray(), m[3]) : new THREE.Vector4(0, 1, 0, 0); });
  const back = screenQuad(COMP, { ...uni, ...vol.u, uSunSize: { value: L.sunSize }, uCirrus: { value: L.cirrus }, uRing: { value: L.rings || 0 }, uStarK: { value: 0 }, uMoon: { value: moons }, uMoonC: { value: [0, 1].map((i) => col(L.moons[i]?.[4] ?? 0)) }, uCirC: { value: col(pal[0]).lerp(col(0xffffff), .4) } });
  group.add(back);
  // Geminin standart malzemeleri için ışık
  const sun = new THREE.DirectionalLight(eu.uSunColor.value, 1), hemi = new THREE.HemisphereLight(col(L.horizon), col(K.bands[2]).lerp(glowB, .4), 1.1); sun.position.copy(eu.uSunDir.value).multiplyScalar(100); group.add(sun, sun.target, hemi);

  // --- taranabilirler ---
  const items = (ITEMS[body.id] || ITEMS.jupiter).map(([id, name, info, kind, x, y, z, radius]) => ({ id, name, info, kind, position: V(x, y, z), radius, scanned: false }));
  const tw = items.find((i) => i.kind === 'tower'); uni.uTower.value.set(tw?.position.x ?? 1500, tw?.position.z ?? -6200, .42, 950);
  const stormItem = items.find((i) => i.kind === 'storm'), zone = items.find((i) => i.kind === 'diamond' || i.kind === 'glass');

  // --- efektler ---
  const det = ctx.quality.detail, fx = [], C = [1, 1.5, 2.2][det];
  const reg = (o) => { group.add(o.mesh || o.group); fx.push(o); return o; };
  const wisps = reg(createStreaks({ count: 20 + det * 8 | 0, box: 620, width: 26, len: 70, color: col(L.wisp, .42), alpha: .2, seed: 5 })); wisps.w.target = 1; wisps.w.amount = 1;
  const motes = reg(createStreaks({ count: 90 * C | 0, box: 260, width: .07, len: 5, color: col(L.wisp, .9), alpha: .3, mode: 1, seed: 6 })); motes.w.target = 1; motes.w.amount = 1;
  const has = (n) => K.events.includes(n), gem = { sunDir: eu.uSunDir.value, sunColor: eu.uSunColor.value, sky: uni.uHor.value, ground: uni.uDeep.value };
  const jets = has('supersonic') ? reg(createStreaks({ count: 320 * C | 0, box: 700, width: 1.0, len: 60, color: col(hot ? 0x9cc4ff : 0xcfe2ff, 1.5), alpha: .6, mode: 1, seed: 8, additive: true })) : null;
  const dia = has('diamondrain') ? reg(createGems({ mode: 'diamond', count: 420 * C | 0, box: 130, size: .62, ...gem })) : null;
  const glitter = dia ? reg(createGems({ mode: 'diamond', count: 420 * C | 0, box: 620, size: 1.1, seed: 21, ...gem })) : null;
  const hail = has('ammoniahail') ? reg(createGems({ mode: 'hail', count: 340 * C | 0, box: 120, size: .36, ...gem })) : null;
  const hailS = hail ? reg(createStreaks({ count: 260 * C | 0, box: 200, width: .07, len: 7, color: col(0xfff4e0, 1.1), alpha: .6, mode: 1, seed: 31 })) : null;
  const glass = has('glassrain') ? reg(createGems({ mode: 'glass', count: 420 * C | 0, box: 230, size: .7, ...gem })) : null;
  const sparks = glass ? reg(createStreaks({ count: 150 * C | 0, box: 420, width: .3, len: 15, color: col(0xff8030, 5), alpha: .7, mode: 1, seed: 12, additive: true })) : null;
  if (glass) { glass.w.target = .12; }
  const aur = has('aurora') ? reg(createAurora(vol, L.aurora)) : null;
  const markers = reg(createMarkers(vol, items, L.wisp));
  const bolts = [0, 1, 2].map((i) => { const b = createBolt(vol, L.bolt, i + 7); group.add(b.mesh); return b; });

  // --- olaylar ---
  const DUR = { superbolt: 16, storm: 42, ammoniahail: 20, diamondrain: 24, supersonic: 18, glassrain: 22, aurora: 34 };
  const active = [], timers = {}, hazardObj = { type: 'pressure', level: 0 }, evPos = V(0, 0, 0), dir = V(0, 0, -1), tmp = V(0, 0, 0);
  let hazard = null, next = 12, order = 0, boltIn = 0, amb = 4, stormBase = L.storm[3], stormMove = 0, buff = 0, dusk = 0;
  const thunder = [];
  const evPosOf = (name, p) => { if (name === 'storm') return evPos.set(uni.uStorm.value.x, 600, uni.uStorm.value.y); return evPos.copy(p).addScaledVector(dir, 1600); };
  let shipP = V(0, 600, 0);
  function trigger(name) {
    if (!DUR[name]) return false;
    if (active.includes(name)) { timers[name] = DUR[name]; return true; }
    active.push(name); timers[name] = DUR[name];
    if (name === 'storm') { // göz çok uzaktaysa ileriye taşı
      const s = uni.uStorm.value; if (Math.hypot(s.x - shipP.x, s.y - shipP.z) > 11000 || s.w < .1) stormMove = s.w > .02 ? 1 : 2;
      if (stormMove === 2) moveStorm();
    }
    if (name === 'superbolt') boltIn = .25;
    bus.emit('event:start', { name, position: evPosOf(name, shipP) }); return true;
  }
  function moveStorm() { const s = uni.uStorm.value, l = Math.hypot(dir.x, dir.z) || 1; s.x = shipP.x + dir.x / l * 7400 - dir.z / l * 900; s.y = shipP.z + dir.z / l * 7400 + dir.x / l * 900; stormMove = 0; if (stormItem) stormItem.position.set(s.x, 700, s.y); }
  function end(name) { active.splice(active.indexOf(name), 1); bus.emit('event:end', { name }); }
  const on = (n) => active.includes(n);
  function strike(big, near) {
    const b = bolts.reduce((a, x) => (x.age / x.dur > a.age / a.dur ? x : a)); if (b.age < b.dur * .5) return;
    const st = uni.uStorm.value, inStorm = on('storm') && R() < .5, a = Math.atan2(dir.x, dir.z) + (R() - .5) * (big ? .75 : 1.5), d = big ? 1700 + R() * 2600 : 5000 + R() * 8000;
    let x = shipP.x + Math.sin(a) * d, z = shipP.z + Math.cos(a) * d; if (inStorm) { const q = R() * 6.28, r = st.z * (1.1 + R() * .5); x = st.x + Math.cos(q) * r; z = st.y + Math.sin(q) * r; }
    const y = big ? 300 + R() * 700 : -200 + R() * 900; b.strike(x, y, z, big ? 2500 + R() * 1500 : 1500, big ? 1 : .45, big || R() < .35);
    const dist = Math.hypot(x - shipP.x, y - shipP.y, z - shipP.z);
    if (big || near) bus.emit('lightning', { distance: dist, power: big ? clamp(1.25 - dist / 6000, .45, 1) : .25 });
    if (big && thunder.length < 4) thunder.push(dist / 1100 + .15, clamp(1.1 - dist / 5000)); // sıkışmış zaman: sarsıntı ışıktan sonra gelir
  }

  const o = {
    _dev: { uni, vol, L },
    group, active, get hazard() { return hazard; }, items, nearItem: null, scanProgress: 0, floorY, ceilY, trigger,
    update(dt, t, p) {
      shipP.copy(p); updateScan(ctx, o, dt, p); const cam = ctx.camera.position; ctx.camera.getWorldDirection(dir);
      uni.uDrift.value += K.wind * .12 * dt * (on('supersonic') ? 4 : 1);
      // derinlik: aşağı indikçe kararan ve kızaran hava
      const dep = smooth(500, floorY - 100, cam.y), alt = smooth(900, ceilY + 300, cam.y), dk = 1 - dep * .93; dusk = damp(dusk, on('aurora') ? 1 : 0, .6, dt); const day = 1 - dusk * .78; // kutup ışığında akşam karanlığı
      eu.uSunColor.value.set(K.sun).multiplyScalar(L.sunI * (1 - dusk * .7));
      uni.uDepthK.value = dk; uni.uHor.value.copy(horB).lerp(deepB, dep * .86).multiplyScalar((1 - dep * .25) * day); uni.uZen.value.copy(zenB).multiplyScalar((1 - alt * .45) * day).lerp(uni.uHor.value, dep * .8);
      uni.uGlow.value.copy(glowB).multiplyScalar(1 + dep * (hot ? .8 : 2.2)); uni.uDeep.value.copy(deepB).multiplyScalar((1 + dep * .6) * (1 - dusk * .5));
      uni.uHaze.value = L.haze * (1 + dep * 1.3 + eu.uDust.value); back.material.uniforms.uStarK.value = Math.max(alt, dusk) * (1 - dep);
      eu.uFogColor.value.copy(uni.uHor.value); eu.uAmbient.value.copy(uni.uHor.value).multiplyScalar(.5);
      sun.intensity = dk; hemi.intensity = 1.1 * (1 - dep * .7); vol.shaftAmount = L.shaft;
      if (dt > 0) {
        next -= dt; if (next <= 0) { const list = K.events; trigger(list[order++ % list.length]); next = 30 + R() * 22; }
        for (let i = active.length - 1; i >= 0; i--) { const n = active[i]; if ((timers[n] -= dt) <= 0) end(n); }
        // fırtına şiddeti
        const s = uni.uStorm.value, want = stormMove === 1 ? 0 : on('storm') ? 1 : stormBase; s.w = damp(s.w, want, .55, dt); if (stormMove === 1 && s.w < .03) moveStorm();
        if (on('superbolt')) { boltIn -= dt; if (boltIn <= 0) { strike(true); boltIn = .5 + R() * 2.1; } }
        amb -= dt; if (amb <= 0) { amb = on('storm') ? 1 + R() * 2 : 5 + R() * 9; if (has('superbolt') || on('storm')) strike(on('storm') && R() < .45, on('storm')); }
        for (let i = 0; i < thunder.length; i += 2) { thunder[i] -= dt; if (thunder[i] <= 0) { env.shake = Math.max(env.shake, thunder[i + 1] * .8); thunder.splice(i, 2); i -= 2; } }
      }
      let fl = 0; for (let i = 0; i < 3; i++) { const b = bolts[i]; b.update(dt); uni.uBoltP.value[i].set(b.pos.x, b.pos.y, b.pos.z, b.intensity * 2.2); fl += b.intensity * clamp(1.2 - b.pos.distanceTo(cam) / 7000); }
      eu.uFlash.value = damp(eu.uFlash.value, Math.min(fl * .5, 1), 30, dt || .016);
      // yakın fırtına gözü: sarsıntı
      const s = uni.uStorm.value, rs = Math.hypot(s.x - p.x, s.y - p.z) / s.z, wall = Math.exp(-(rs - 1.3) * (rs - 1.3) * 5) * s.w;
      if (wall > .05) env.shake = Math.max(env.shake, wall * .4);
      // parçacıklar
      const wx = K.wind * .25;
      wisps.w.vel.set(wx, 6, 0); motes.w.vel.set(wx, -2, 0); wisps.u.uA.value = (.2 + buff * .22) * (1 - dep * .6);
      if (jets) { const a = on('supersonic'); jets.w.target = a ? 1 : 0; jets.w.vel.set(720, -14, 260); if (buff > .02) wisps.w.vel.lerp(jets.w.vel, buff); buff = damp(buff, a ? 1 : 0, 1.4, dt); if (buff > .02) env.shake = Math.max(env.shake, buff * (.28 + .3 * Math.max(0, Math.sin(t * 1.7) * Math.sin(t * 4.3)))); }
      env.wind.set(wx + buff * 420, buff * 24 * Math.sin(t * 3.1), buff * 60 * Math.sin(t * 1.3));
      if (dia) { const z = zone && zone.kind === 'diamond' ? smooth(1500, 300, zone.position.distanceTo(p)) * .7 : 0; dia.w.target = glitter.w.target = on('diamondrain') ? 1 : z; dia.w.vel.set(wx * .35, -46, 8); glitter.w.vel.copy(dia.w.vel); }
      if (hail) { hail.w.target = on('ammoniahail') ? 1 : 0; hail.w.vel.set(26, -84, 12); hailS.w.target = hail.w.target; hailS.w.vel.copy(hail.w.vel); }
      if (glass) { const a = on('glassrain'), z = zone ? smooth(1900, 350, zone.position.distanceTo(p)) * .6 : 0; glass.w.target = Math.max(a ? 1 : .06, z); sparks.w.target = Math.max(a ? 1 : .1, z); glass.w.vel.set(560, -16, 90); sparks.w.vel.copy(glass.w.vel); if (a) env.shake = Math.max(env.shake, .22); }
      if (aur) aur.target = on('aurora') ? 1 : 0;
      for (let i = 0; i < fx.length; i++) fx[i] === aur || fx[i] === markers ? fx[i].update(dt, t) : fx[i].update(dt, ctx.camera, t);
      // tehlikeler: en yükseği bildir
      const pr = smooth(-350, floorY, p.y), ht = hot ? clamp(smooth(300, floorY, p.y) * 1.05 + .06) : 0; let ty = 'pressure', lv = pr;
      if (ht > lv) { ty = 'heat'; lv = ht; }
      if (on('glassrain') && .55 > lv) { ty = 'glass'; lv = .55; }
      if (on('ammoniahail') && .3 > lv) { ty = 'hail'; lv = .3; } if (wall * .6 > lv) { ty = 'storm'; lv = wall * .6; } if (buff * .45 > lv) { ty = 'wind'; lv = buff * .45; }
      hazardObj.type = ty; hazardObj.level = clamp(lv); hazard = lv > .04 ? hazardObj : null;
      env.heat = hot ? .1 + ht * .7 : pr * .15;
    },
    dispose() { vol.dispose(); back.geometry.dispose(); back.material.dispose(); fx.forEach((f) => f.dispose()); bolts.forEach((b) => b.dispose()); sun.dispose(); hemi.dispose(); env.heat = 0; },
  };
  return o;
}
