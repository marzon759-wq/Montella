// Ağır taban haritaları: her cisim için bir kez küp haritaya pişirilir.
// A (yarım float): rgb = doğrusal albedo (r>1: fazlası lav ısısı), a = yükseklik (yarıçap birimi). B (rgba8): xyz = nesne uzayı normali, w = yardımcı (Dünya: bulut, gaz: ışıma maskesi…)
import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
const L = (v) => { v /= 255; return (v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4).toFixed(4); };
export const hx = (h) => `vec3(${L(h >> 16)},${L(h >> 8 & 255)},${L(h & 255)})`;

const LIB = /* glsl */`
uniform float uFace,uTexel,uBump;uniform vec2 uSize;uniform sampler2D uMask;uniform samplerCube uA;
${NOISE}
const float PI=3.14159265;
vec3 g33(vec3 p){return hash33(p+61.7)*2.-1.;}
float gn(vec3 p){vec3 i=floor(p),f=p-i,u=f*f*f*(f*(f*6.-15.)+10.);
 return 1.35*mix(mix(mix(dot(g33(i),f),dot(g33(i+vec3(1,0,0)),f-vec3(1,0,0)),u.x),mix(dot(g33(i+vec3(0,1,0)),f-vec3(0,1,0)),dot(g33(i+vec3(1,1,0)),f-vec3(1,1,0)),u.x),u.y),
 mix(mix(dot(g33(i+vec3(0,0,1)),f-vec3(0,0,1)),dot(g33(i+vec3(1,0,1)),f-vec3(1,0,1)),u.x),mix(dot(g33(i+vec3(0,1,1)),f-vec3(0,1,1)),dot(g33(i+vec3(1,1,1)),f-vec3(1,1,1)),u.x),u.y),u.z);}
float fb(vec3 p,int o){float a=.55,s=0.;for(int i=0;i<8;i++){if(i>=o)break;s+=a*gn(p);p=ROT3*p*2.03+3.1;a*=.52;}return s;}
float ridge(vec3 p,int o){float a=.55,s=0.,w=1.;for(int i=0;i<8;i++){if(i>=o)break;float n=1.-abs(gn(p));n*=n;s+=a*n*w;w=clamp(n*1.4,0.,1.);p=ROT3*p*2.07+1.7;a*=.5;}return s;}
vec3 warp3(vec3 p,int o){return vec3(fb(p,o),fb(p+19.3,o),fb(p-31.7,o));}
vec3 ll(float la,float lo){la*=PI/180.;lo*=PI/180.;return vec3(cos(la)*sin(lo),sin(la),cos(la)*cos(lo));}
vec4 msk(vec3 p){p=normalize(p);return texture2D(uMask,vec2(atan(p.x,p.z)/(2.*PI)+.5,asin(clamp(p.y,-1.,1.))/PI+.5));}
vec3 rotA(vec3 p,vec3 k,float a){float c=cos(a),s=sin(a);return p*c+cross(k,p)*s+k*dot(k,p)*(1.-c);}
float sat(float x){return clamp(x,0.,1.);}
float ss(float a,float b,float x){return smoothstep(a,b,x);}
float ga(float x,float w){return exp(-x*x/(w*w));}
// akış boyunca sürükle: yönlü (enlemde sıkışık) curl gürültüsü
vec3 curl(vec3 q,float f,float a,vec3 o){vec3 st=vec3(1.,2.4,1.);vec3 x=q*f*st+o;float e=.12,n=gn(x);vec3 g=vec3(gn(x+vec3(e,0,0))-n,gn(x+vec3(0,e,0))-n,gn(x+vec3(0,0,e))-n)/e*st;return normalize(q+cross(q,g)*a/f);}
vec3 vort(vec3 q,vec3 c,float r,float a){float d=length((q-c)*vec3(1.,1.7,1.))/r;return d>3.?q:rotA(q,c,a*exp(-d*d));}
// krater alanı: yükseklik döner, k.x = taze malzeme, k.y = taban
float crat(vec3 p,float f,float dens,float seed,inout vec2 k){
 vec3 q=p*f+seed+50.,b=floor(q-.5);float h=0.;
 for(int i=0;i<8;i++){vec3 c=b+vec3(float(i&1),float((i>>1)&1),float((i>>2)&1));vec3 r=hash33(c);float e=hash13(c+17.3);if(e>dens)continue;
  float s=mix(.09,.36,pow(hash13(c+5.1),2.5));float d=length(q-c-.5-(r-.5)*.7)/s;if(d>1.9)continue;
  d+=(vnoise(q*5./s*.35)-.5)*.16;
  float bowl=max(d*d-1.,-.72),in_=1.-ss(.9,1.05,d);
  float peak=s*f<2.2*f&&s>.2?ga(d,.16)*.34:0.;
  float hh=(d<1.?bowl*.5+peak:0.)+ga(d-1.,d<1.?.16:.34)*.24;hh*=1.-ss(1.4,1.9,d);
  h+=hh*s/f*.42;
  float fr=ss(.72,1.,hash13(c+31.));k.x+=fr*(in_*.7+ga(d-1.,.4)*.6);k.y+=in_*ss(.95,.4,d);}
 return h;}
float rays(vec3 p,vec3 c,float r,float ext,float sd){vec3 d=p-c;float l=length(d);if(l>ext*3.5||l<1e-4)return 0.;vec3 u=d/l;
 float n=.5+.5*gn(u*6.5+sd),m=.5+.5*gn(u*17.+sd*2.);float a=pow(sat(n*.65+m*.45),4.)*3.2;
 a*=.55+.9*vnoise(p*46.+sd);return sat((a*exp(-l/ext)+ga(l,r*2.2)*.9))*ss(ext*3.5,ext*2.,l);}
float bigcr(vec3 p,vec3 c,float r,inout float fr){float d=length(p-c)/r;if(d>2.6)return 0.;d+=(vnoise(p*30./r*.2)-.5)*.14;fr+=(1.-ss(.9,1.1,d))*.5;return ((d<1.?max(d*d-1.,-.66)*.55+ga(d,.17)*.32:0.)+ga(d-1.,d<1.?.13:.36)*.24)*r*.4*(1.-ss(1.8,2.6,d));}
vec2 vor(vec3 p){vec3 i=floor(p),f=p-i;float a=9.,b=9.;for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){vec3 g=vec3(float(x),float(y),float(z)),r=g+hash33(i+g+31.)-f;float d=dot(r,r);if(d<a){b=a;a=d;}else if(d<b)b=d;}return sqrt(vec2(a,b));}
`;

const STYLES = {
  mercury: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec2 k=vec2(0);vec3 w=p+warp3(p*3.,3)*.05;
 float pl=ss(-.08,.22,fb(w*1.9+4.,5));float n=fb(p*7.,6);
 h=fb(p*4.,5)*.006*(1.-pl*.6)+n*.0012;float d=mix(.85,.3,pl);
 h+=crat(w,3.,.55*d,1.,k)+crat(p,7.,.8*d,3.,k)+crat(p,16.,.9*d,5.,k)+crat(p,36.,.95*d,7.,k)+crat(p,80.,.9,9.,k);
 float r=0.,fr=0.;for(int i=0;i<9;i++){float fi=float(i);vec3 o=normalize(hash33(vec3(fi*3.1,7.7,fi))-.5);float s=.018+.03*hash11(fi+2.);h+=bigcr(p,o,s,fr);r=max(r,rays(p,o,s,.16+s*6.,fi*7.3));}
 vec3 cal=ll(18.,35.);float cd=length(p-cal)/.3;h+=ga(cd-1.,.12)*.006*(.6+n);
 c=mix(${hx(0x8b7d72)},${hx(0xb3a08c)},pl*.8)*(.72+n*.42+fb(p*2.3+9.,3)*.35);c=mix(c,c*vec3(1.16,1.03,.84),(1.-ss(.8,1.1,cd))*.6);
 c=mix(c,${hx(0xcfd2d6)},sat(r*.75+min(k.x,1.)*.3+fr*.3));c*=1.-min(k.y,1.)*.1;}`,
  moon: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec2 k=vec2(0);vec3 w=p+warp3(p*5.,4)*.05;float n=fb(p*8.,6);w+=warp3(p*2.3+5.,3)*.06;
 float m=ss(.26,.7,msk(w).r+n*.42+fb(p*3.6+9.,3)*.3+fb(p*19.,4)*.2);
 h=(fb(p*4.,5)*.007+.004)*(1.-m)-.004*m+n*.0009*(1.-m*.7);float d=1.-m*.86;
 h+=crat(w,4.,.4*d,1.,k)*(1.-m)+crat(p,9.,.75*d,3.,k)+crat(p,20.,.9*d,5.,k)+crat(p,44.,.95*(1.-m*.6),7.,k)+crat(p,95.,.85*(1.-m*.4),9.,k);
 h+=ga(fb(p*6.+3.,4),.02)*.0009*m;
 float r=0.,fr=0.;vec3 T=ll(-43.3,-11.4),C=ll(9.6,-20.1),K=ll(8.1,-38.),A=ll(23.7,-47.5),L=ll(-8.9,61.);
 h+=bigcr(p,T,.026,fr)+bigcr(p,C,.028,fr)+bigcr(p,K,.012,fr)+bigcr(p,A,.014,fr)+bigcr(p,L,.034,fr)+bigcr(p,ll(-58.4,-14.4),.055,fr)*.8+bigcr(p,ll(51.6,-9.3),.028,fr);
 r=max(rays(p,T,.026,.42,3.),max(rays(p,C,.028,.15,8.),max(rays(p,K,.012,.1,5.),max(rays(p,A,.014,.09,1.),rays(p,ll(16.,46.8),.01,.1,12.)))));
 for(int i=0;i<6;i++){float fi=float(i);vec3 o=normalize(hash33(vec3(fi*5.1,1.7,fi+3.))-vec3(.5,.5,.9));r=max(r,rays(p,o,.014,.14,fi*3.3));h+=bigcr(p,o,.018+.012*hash11(fi),fr);}
 float t=fb(p*2.6+2.,4);
 vec3 hi=${hx(0xb2ada5)}*(.86+n*.6+t*.25),lo=mix(${hx(0x625f62)},${hx(0x6d665d)},ss(-.2,.25,t))*(.86+n*.3+t*.35);
 c=mix(hi,lo,m);c*=1.-min(k.y,1.)*.13*(1.-m);c=mix(c,${hx(0xeeebe6)},sat(r*.75+min(k.x,1.)*.34+fr*.22));}`,
  mars: /* glsl */`
float cany(vec3 p,out float fl){vec3 w=p+warp3(p*7.,4)*.055+warp3(p*30.,3)*.009;float d=9.,wd=.02;fl=0.;
 vec3 a=ll(-5.,-97.),b=ll(-7.,-86.),c=ll(-10.,-74.),e=ll(-13.,-60.),f=ll(-10.,-45.),g=ll(4.,-37.);
 #define SG(A,B,R) {vec3 ab=B-A;float t=sat(dot(w-A,ab)/dot(ab,ab));float q=length(w-A-ab*t)/(R);d=min(d,q);}
 SG(a,b,.026) SG(b,c,.045) SG(c,e,.066) SG(e,f,.05) SG(f,g,.036) SG(ll(-5.5,-76.),ll(-6.,-69.),.045) SG(ll(0.,-78.),ll(-.5,-73.),.022)
 fl=1.-ss(.35,.75,d);return 1.-ss(.62,1.12,d);}
void surf(vec3 p,out vec3 c,out float h){vec2 k=vec2(0);vec3 w=p+warp3(p*3.,5)*.1+warp3(p*15.,4)*.022;vec4 m=msk(w);float n=fb(p*8.,6),n2=fb(p*3.+7.,5);
 float north=ss(-.15,.35,p.y+n2*.5);h=n2*.007+n*.002-north*.004;float d=mix(.75,.16,north);
 h+=crat(p,4.,.3*d,1.,k)+crat(p,10.,.6*d,3.,k)+crat(p,24.,.7*d,5.,k)+crat(p,56.,.6*d,7.,k);
 vec3 V[4];V[0]=ll(18.6,-134.);V[1]=ll(11.,-104.);V[2]=ll(1.,-113.);V[3]=ll(-9.,-120.);float vo=0.;
 for(int i=0;i<4;i++){float R=i==0?.1:.07;float l=length(p-V[i])/R;float s=sat(1.-l);h+=R*.13*(ss(0.,1.,s))+(i==0?ss(1.06,.94,l)*.004:0.)-ss(.17,.12,l)*.004;vo=max(vo,ss(1.,.5,l));}
 h+=ga(length(p-ll(2.,-108.)),.4)*.012;h-=ga(length(p-ll(-42.,70.)),.2)*.014;
 float fl;float cy=cany(p,fl);h-=cy*.016-cy*(1.-fl)*ridge(p*34.,4)*.007-fl*fb(p*40.,4)*.003;
 float dk=ss(.14,.8,m.r+n*.5+n2*.25+fb(p*22.,4)*.22);
 vec3 base=mix(${hx(0x9c5834)},${hx(0xd2a67c)},sat(.45+n2*.9+m.g*.6));
 c=mix(base,${hx(0x3e2c26)},dk*.85)*(.92+n*.38);
 float st=fb(vec3(p.x,p.y*3.,p.z)*14.,4);c*=1.+st*.18;
 c=mix(c,${hx(0xc98e63)},vo*.35);c=mix(c,mix(${hx(0x6d3520)},${hx(0x8f5a3a)},fl)*.72,cy*.8);c=mix(c,${hx(0xd8a57c)},min(k.x,1.)*.14);
 float cap=p.y+n*.035+fb(p*20.,4)*.02,cs=-p.y+n*.05+fb(p*18.+4.,4)*.025;float sp=sin(atan(p.z,p.x)*2.+(1.-abs(p.y))*150.+n*5.);
 float ic=max(ss(.966,.976,cap)*(.72+.28*ss(-.75,.1,sp)),ss(.972,.985,cs));c=mix(c,${hx(0xf2ece6)},ic);h+=ic*.003;}`,
  io: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec3 w=p+warp3(p*3.,4)*.12;float n=fb(w*2.6,6),n2=fb(w*6.+5.,5),n3=fb(p*24.,4);
 h=n*.004+n2*.002+n3*.0006;float pol=ss(.55,.95,abs(p.y)+n*.25);
 c=mix(${hx(0xe2cc62)},${hx(0xf3ecbc)},ss(-.12,.3,n+.12));c=mix(c,${hx(0xf6f4e6)},ss(.12,.42,n2+ (1.-abs(p.y))*.12)*.75);
 c=mix(c,${hx(0xcf9a3c)},ss(.05,.5,-n2-n*.4)*.8);c=mix(c,${hx(0x8b5a34)},pol*.72);c=mix(c,${hx(0x9fae5a)},ss(.25,.5,fb(w*4.+30.,4))*.35);c*=.9+n3*.35;
 // dağlar
 h+=ss(.5,.95,ridge(w*4.+8.,5))*.007*ss(.1,.4,fb(p*3.+40.,3));
 // pateralar
 for(int s=0;s<2;s++){float f=s==0?5.:10.;vec3 q=p*f+warp3(p*f*2.,3)*.17+70.,b=floor(q-.5);
 for(int i=0;i<8;i++){vec3 e=b+vec3(float(i&1),float((i>>1)&1),float((i>>2)&1));float r0=hash13(e+3.);if(r0>.62)continue;vec3 o=e+.5+(hash33(e)-.5)*.6;float sz=mix(.05,.17,pow(hash13(e+9.),2.));float dd=length(q-o)/sz;
  float hot=hash13(e+21.);if(dd<5.){vec3 hal=hot>.72?${hx(0xb8441c)}:hot>.4?${hx(0x6d5a30)}:${hx(0xf8f6ea)};c=mix(c,hal,ga(dd-1.2,1.7)*.5*(.6+n3));}
  float in_=1.-ss(.85,1.05,dd);c=mix(c,mix(${hx(0x1c1510)},${hx(0x3a2412)},n3+.5),in_*.93);h-=in_*.004;h+=ga(dd-1.1,.2)*.0012;
  if(hot>.45){float lv=in_*ss(.05,.25,gn(q*26./f*2.)+ (hot-.6)*.6)*ss(.5,.9,dd+gn(q*9.)*.5);c=mix(c,vec3(1.+2.6*hot,.05,.02),lv);}
 }}
 // Pele: kırmızı halka
 float pd=length(p-ll(-18.,-24.))/.23+n2*.12;c=mix(c,${hx(0xb0401e)},ga(pd-1.,.24)*.72);c=mix(c,${hx(0x2a1c14)},ga(pd,.17));c=mix(c,vec3(3.5,.05,.02),ga(pd,.045));
 float lk=length(p-ll(13.,-48.+0.))/.055+n3*.35;c=mix(c,${hx(0x120e0c)},ga(lk-.8,.36)*.95);}`,
  europa: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec2 k=vec2(0);float n=fb(p*3.,6),n2=fb(p*14.,5);vec3 w=p+warp3(p*2.6,4)*.05+warp3(p*17.,3)*.006;
 c=mix(${hx(0xd9d3c6)},${hx(0xf2f1ec)},ss(-.2,.25,n))*(.95+n2*.2);h=n2*.0006;
 float ch=ss(.14,.34,fb(w*2.3+11.,5))*(1.-ss(.45,.9,abs(p.y)));float mot=ss(-.1,.3,fb(p*30.,4)+ch*.25);
 c=mix(c,${hx(0xa97a56)},ch*(.3+.5*mot));h+=ch*fb(p*60.,3)*.0022;
 float red=0.;for(int i=0;i<34;i++){float fi=float(i);vec3 a=normalize(hash33(vec3(fi*1.3+2.,fi*.7,5.))-.5);float off=(hash11(fi*3.7)-.5)*.9;float wd=mix(.0022,.011,pow(hash11(fi+.5),3.));
  float arc=ss(.1,.35,.5+.9*gn(p*1.3+fi*4.));float d=abs(dot(w+warp3(vec3(fi)+p*1.6,1)*.07,a)-off)/wd;if(d>5.)continue;
  float core=ga(d,.4),sh=ga(d,1.5);red=max(red,(sh*.75-core*.12)*arc*mix(.5,1.,hash11(fi+8.)));h+=(ga(d-1.,.45)*.0016-core*.0012)*arc*wd/.006;}
 float fine=1.-ss(0.,.06,abs(gn(w*9.+warp3(p*5.,2)*.7)));float f2=1.-ss(0.,.07,abs(gn(w*21.+3.)));red=max(red,max(fine*.42,f2*.3)*ss(-.25,.2,fb(p*4.+50.,3)));h+=(fine*.6+f2*.35)*.0008;
 c=mix(c,mix(${hx(0x8a4a2c)},${hx(0xb98560)},sat(n2+.4)),sat(red)*.82);
 h+=crat(p,9.,.06,3.,k)*.5;float fr=0.;vec3 P=ll(-25.,89.);h+=bigcr(p,P,.02,fr)*.6;float r=max(rays(p,P,.02,.25,3.),rays(p,ll(8.,-32.),.01,.08,6.));c=mix(c,vec3(.95),sat(r*.6+k.x*.3));}`,
  titan: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){float n=fb(p*vec3(1.6,5.,1.6),4);float s=ss(-.1,.25,fb(p*2.6+warp3(p*4.,3)*.2+3.,5));
 c=mix(${hx(0xd08a2c)},${hx(0xe2a344)},ss(-.6,.5,p.y+n*.2));c*=.95+n*.09;c=mix(c,c*vec3(.8,.74,.66),(1.-s)*.32*(1.-ss(.3,.75,abs(p.y))));
 c=mix(c,${hx(0x9c6426)},ss(.74,.9,p.y+n*.03)*.55);h=n*.0008;}`,
  enceladus: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec2 k=vec2(0);vec3 w=p+warp3(p*3.4,4)*.06;float n=fb(p*4.,6),n2=fb(p*18.,4);float sm=ss(-.1,.35,-p.y+n*.7-abs(p.x)*.1);
 h=n*.003+n2*.0005;h+=(crat(w,5.,.6*(1.-sm),1.,k)+crat(p,11.,.85*(1.-sm),3.,k)+crat(p,26.,.9*(1.-sm),5.,k)+crat(p,60.,.7*(1.-sm*.8),7.,k))*.8;
 c=mix(${hx(0xdbe6ec)},${hx(0xf7fafb)},ss(-.25,.2,n+n2*.4));
 float g1=ridge(w*5.+2.,5),g2=ridge(w*vec3(13.,5.,13.)+7.,4);h+=(ss(.62,.95,g1)*.006+g2*.0045)*sm;h*=.6;
 float cr=ss(.88,1.02,g1)*sm+ss(.045,0.,abs(gn(w*7.+20.)))*.5+ss(.05,0.,abs(gn(w*15.+3.)))*.35*sm;c=mix(c,${hx(0x8fbcce)},sat(cr)*.6);h-=sat(cr)*.0012;
 if(p.y<0.){vec2 q=w.xz;q+=vec2(fb(p*9.,3),fb(p*9.+8.,3))*.03;for(int i=0;i<4;i++){float x=(float(i)-1.5)*.115;float bend=q.y*q.y*(.5-float(i)*.33);float l=ss(.36,.26,abs(q.y+.03*float(i)-.04));float d=abs(q.x-x-bend);
  float cc=ga(d,.011)*l,sd=ga(d,.034)*l;c=mix(c,${hx(0x5f9fb2)},sat(cc*.8+sd*.3));h+=(ga(d-.022,.012)*.0022-cc*.003)*l;}
  float mr=length(q);h+=ga(mr-.45,.03)*.004*(.5+n);}}`,
  pluto: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec2 k=vec2(0);vec3 w=p+warp3(p*7.,6)*.055;vec4 m=msk(w);float n=fb(p*5.,6),n2=fb(p*17.,4);
 float ht=ss(.34,.66,m.r+fb(p*18.,4)*.2),sp=ss(.4,.56,m.b),ct=ss(.22,.62,m.g+n*.35)*(1.-ht);
 h=(n*.008+ridge(p*9.,5)*.004+n2*.0012)*(1.-sp);float d=(1.-ht)*.8;h+=crat(p,5.,.35*d,1.,k)+crat(p,12.,.6*d,3.,k)+crat(p,28.,.7*d,5.,k)+crat(p,60.,.6*d,7.,k);
 float edge=ga(m.b-.36,.12)*ss(.1,-.15,p.x);h+=edge*ss(.75,1.1,ridge(p*22.,4))*.012*(1.-sp);
 c=mix(${hx(0xb89a7e)},${hx(0xdcc6a8)},ss(-.25,.3,n+p.y*.3));c=mix(c,${hx(0xd8b27a)},ss(.6,.9,p.y+n*.2)*.55);
 c=mix(c,mix(${hx(0x3a1c12)},${hx(0x6b3a24)},sat(n2+.4)),ct*.9);c=mix(c,${hx(0xf3e9da)},ht*.88);
 if(sp>.01){vec2 v=vor(p*21.+warp3(p*10.,2)*.6);float l=ss(.13,.0,v.y-v.x);c=mix(c,${hx(0xf6eee2)}*(1.-l*.16),sp);h+=sp*(-.004-l*.0009+(.5-v.x)*.0008);}
 c*=.94+n2*.22;c=mix(c,vec3(.86,.8,.72),min(k.x,1.)*.2);}`,
  trappist1b: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec2 k=vec2(0);vec3 w=p+warp3(p*4.,4)*.09;float n=fb(p*5.,6),n2=fb(p*20.,4);float hot=ss(-.35,.95,p.z);
 vec2 v=vor(w*6.),v2=vor(w*17.+n);float e1=v.y-v.x,e2=v2.y-v2.x;
 h=n*.008+n2*.002+(ss(0.,.2,e1)*.006+ss(0.,.16,e2)*.0022);h+=crat(p,7.,.25,3.,k)*.8;
 float pl=ss(.02,.28,-n+hot*.12);
 c=mix(${hx(0x2a2220)},${hx(0x57463e)},ss(-.2,.4,n+n2*.4));c=mix(c,${hx(0x6a3a26)},ss(.1,.4,fb(p*3.+20.,4))*.5);
 float act=ss(.08,.62,fb(p*2.4+13.,5)+hot*.38);
 float g=(ss(.05,.0,e1+n2*.03)*.85+ss(.035,.0,e2)*.4*act)*act;
 float sea=ss(.86,.98,p.z+n*.3);float crust=ss(.02,.22,e2+n2*.2);
 g=max(g,sea*mix(.85,.06,crust));g+=ss(.72,1.,-n*2.2+hot*.25)*.35*act*(1.-crust*.8);
 c*=1.-.5*sea;h-=sea*.006;float s=sat(g);c=min(c,vec3(.9));if(s>.004)c=mix(c,vec3(1.+s*(.4+.6*s)*3.,.03,.015),ss(.0,.12,s));}`,
  earth: /* glsl */`
float field(vec3 p,float n,out vec4 m){vec3 w=p+warp3(p*9.,4)*.02+warp3(p*42.,3)*.0045;m=msk(w);return m.r-.5+n*.09;}
void surf(vec3 p,out vec3 c,out float h){float n=fb(p*10.,6),n2=fb(p*3.3+4.,5),n3=fb(p*46.,4);vec4 m;float f=field(p,n3,m);
 float la=asin(clamp(p.y,-1.,1.)),al=abs(la);float mt=m.b*(.35+ridge(p*17.,6)*1.05);
 h=f>0.?.0006+min(f,.5)*.004+max(n,0.)*.0022+mt*.0115:f*.012-(1.-m.a)*.004;
 float dry=sat(m.g*1.25+n*.35+n2*.25-.12),cold=al+mt*.5+n*.14;
 float trop=ga(la-.0,.22),mid=ga(al-.85,.26);
 vec3 fo=mix(${hx(0x37512a)},${hx(0x1f4220)},trop);fo=mix(fo,${hx(0x3c4a2c)},ss(.75,1.05,al));
 vec3 sav=mix(${hx(0x7a7440)},${hx(0x96834f)},sat(n+.5));vec3 g=mix(fo,sav,sat(ss(.0,.34,n2*.8+n*.5+ga(al-.26,.15)*.35-trop*.25-mid*.1)));
 vec3 ds=mix(${hx(0xb8986a)},${hx(0xd6bf94)},sat(n*1.6+.5));ds=mix(ds,${hx(0xa47a50)},ss(-.1,.35,fb(p*15.+8.,4))*.55);if(p.x*p.x>0.&&p.y<-.2)ds=mix(ds,${hx(0xb8683a)},.6);
 c=mix(g,ds,ss(.2,.68,dry));c=mix(c,${hx(0x6f6a50)},ss(1.0,1.18,cold)*.8);c=mix(c,${hx(0x7d6d58)},ss(.3,.75,mt)*.62);c*=.9+n3*.42+n*.22;
 float sn=ss(1.18,1.3,cold+n3*.1);sn=max(sn,ss(.62,.95,mt*(.75+al*.55)+n3*.15));c=mix(c,vec3(.84,.88,.92),sn);
 if(f<0.){float sh=ss(-.5,-.05,f)*ss(.05,.6,m.a+n*.25);c=mix(${hx(0x04122c)},${hx(0x0a2c50)},ss(-.3,.35,n2+n*.4)*.6);c=mix(c,${hx(0x1c7c86)},sh*sh*.55*(1.-ss(.9,1.2,al)));
  float si=max(ss(1.25,1.31,la+n*.09+n3*.05),ss(1.14,1.2,-la+n*.1+n3*.05));if(si>0.){c=mix(c,vec3(.78,.84,.9)*(.85+.3*ss(.05,.0,abs(gn(p*60.)))*-1.+.1),si);h=mix(h,.0004,si);}}}
float aux(vec3 p,vec4 a){vec3 q=p;float la=asin(clamp(p.y,-1.,1.)),al=abs(la),sp=0.;
 for(int i=0;i<15;i++){float fi=float(i),s=mod(fi,2.)<.5?1.:-1.;vec3 C=ll(s*(i<4?16.+8.*hash11(fi):36.+24.*hash11(fi+3.)),360.*fract(fi*.38197+.11));float r=i<4?.05:.08+.08*hash11(fi*7.);
  vec3 d=p-C;float l=length(d)/r;if(l>3.)continue;q=rotA(q,C,-s*3.8*exp(-l*1.25));
  vec3 e=normalize(cross(vec3(0,1,0),C)),nn=cross(C,e);float an=atan(dot(d,nn),dot(d,e))*s;float arm=.5+.5*cos(an*(i<4?2.:1.)+log(l+.06)*4.2+fi);sp+=(pow(arm,3.)*1.05*ss(.05,.25,l)*exp(-l*l*.55)+ga(l-.3,.22)*.3-ga(l,.07)*.7-(1.-arm)*.3*exp(-l*l*.5))*(i<4?1.2:1.);}
 q=curl(q,2.2,.16,vec3(3.));q=curl(q,5.,.2,vec3(11.));q=curl(q,11.,.16,vec3(23.));
 float b=fb(q*vec3(2.6,4.4,2.6)+9.,7),hi=fb(q*vec3(9.,15.,9.)+31.,5),cel=1.-abs(gn(p*44.+hi*.8));
 float cv=-.1+.3*ga(la-.1,.12)-.24*ga(al-.4,.17)+.2*ga(al-.92,.26)-.12*ss(1.15,1.4,al);
 float x=b*1.15+cv+sp*.42+hi*.3;float cl=ss(.02,.62,x)*(.82+hi*.5);cl=max(cl,ss(.12,.5,b*.6+hi+cv*.5)*.38);
 float cu=ss(.62,.95,cel+hi*.4)*ss(-.35,.1,x)*.34*(1.-ss(.8,1.1,al));return sat(max(cl,cu));}`,
  trappist1e: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){float n=fb(p*6.,6),n2=fb(p*2.4+14.,5),n3=fb(p*30.,4);vec3 w=p+warp3(p*3.,4)*.12;
 float a=acos(clamp(p.z,-1.,1.));float ld=fb(w*2.7+21.,6)+.17*ga(a-1.12,.28)-.3*ga(a,.62)-.05;float rg=ridge(p*12.,5);
 h=ld>0.?.0006+ld*.012+rg*.009*ss(.02,.25,ld):ld*.012;
 float ice=ss(1.3,1.48,a+n*.3+max(ld,0.)*.5+n3*.08);
 vec3 rock=mix(${hx(0x4a3440)},${hx(0x8a6a60)},sat(n+.5)),veg=mix(${hx(0x2a2028)},${hx(0x46323c)},sat(n3+.5));
 c=mix(veg,rock,ss(-.05,.4,n2+rg*.2-ga(a-1.,.25)*.3));c*=.9+n3*.4;c=mix(c,vec3(.8,.84,.88),ss(.55,.95,rg*ss(.05,.3,ld)+a*.16));
 if(ld<0.){c=mix(${hx(0x061c2c)},${hx(0x0c3a4c)},ss(-.3,.3,n2));c=mix(c,${hx(0x1a5f70)},ss(-.05,0.,ld)*.45);float fl=ss(1.05,1.36,a+n*.25);vec2 v=fl>0.?vor(p*24.+n):vec2(0.,1.);c=mix(c,vec3(.62,.72,.78),fl*ss(.06,.16,v.y-v.x)*ss(.75-fl*.75,.95-fl*.6,hash13(floor(p*24.))+.35));}
 vec3 ic=mix(vec3(.6,.74,.84),vec3(.88,.92,.95),sat(n+.6));float ck=ss(.05,0.,abs(gn(w*6.+3.)))+ss(.06,0.,abs(gn(w*15.+8.)))*.6;ic=mix(ic,vec3(.16,.4,.52),sat(ck)*.6);
 c=mix(c,ic,ice);if(ld<0.)h=mix(h,.0012+n*.002-sat(ck)*.0012,ice);}
float aux(vec3 p,vec4 a){vec3 q=p;float an=acos(clamp(p.z,-1.,1.)),sp=0.;
 // yıldız altı noktasında kalıcı dev bulut örtüsü
 q=rotA(q,vec3(0,0,1),1.5*exp(-an*1.7));
 for(int i=0;i<9;i++){float fi=float(i),ph=fi*.698+hash11(fi)*.4,A=1.38+.3*hash11(fi+4.);vec3 C=vec3(sin(A)*cos(ph),sin(A)*sin(ph),cos(A));float s=C.y>0.?1.:-1.,r=.12+.12*hash11(fi*3.);vec3 d=p-C;float l=length(d)/r;if(l>3.)continue;q=rotA(q,C,-s*4.8*exp(-l*1.2));
  vec3 e=normalize(cross(vec3(0,1,0),C)),nn=cross(C,e);float g=atan(dot(d,nn),dot(d,e))*s;float arm=.5+.5*cos(g*2.+log(l+.06)*4.6+fi);sp+=pow(arm,2.5)*ss(.05,.3,l)*exp(-l*l*.5)*1.1-ga(l,.08)*.6;}
 q=curl(q,2.,.08,vec3(5.));q=curl(q,5.,.16,vec3(15.));q=curl(q,12.,.15,vec3(2.));float b=fb(q*3.+2.,7),hi=fb(q*12.+3.,5);
 float x=b*1.1-.12+.5*ga(an,.42)*(1.+.7*sin(atan(p.y,p.x)*3.+an*10.)*ss(.06,.3,an))-.12*ga(an-.8,.2)+.18*ga(an-1.5,.2)+sp*.45+hi*.32;return sat(ss(.02,.6,x)*(.85+hi*.5)+ss(.75,1.,1.-abs(gn(q*30.)))*.18*ss(-.3,.1,x));}`,
  venus: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){float la=asin(clamp(p.y,-1.,1.)),al=abs(la);vec3 q=rotA(p,vec3(0,1,0),al*1.9+ss(.7,1.5,al)*2.4);
 float lo=atan(q.x,q.z);q=curl(q,1.6,.16,vec3(2.));q=curl(q,3.6,.16,vec3(9.));q=curl(q,8.,.12,vec3(19.));q=curl(q,19.,.1,vec3(29.));
 float s=fb(q*vec3(1.5,6.,1.5)+3.,6),f=fb(q*vec3(5.,26.,5.)+7.,5),t=fb(q*9.+30.,5);
 float Y=.5+.5*cos(lo+1.2+s*1.6);Y=mix(Y*Y,.35,ss(.5,1.1,al));float eq=ga(la+s*.12,.2);
 float d=sat(.5+s*.95+f*.5+t*.3*ss(.6,.0,al)-Y*.42+.1-eq*Y*.25);d=mix(d,.9,ss(1.0,1.3,al)*.6);
 c=mix(${hx(0xb0793e)},${hx(0xe0b674)},ss(.05,.5,d));c=mix(c,${hx(0xf8e6bf)},ss(.4,.95,d));h=(d-.5)*.006+f*.0012;}`,
  jupiter: /* glsl */`
vec3 band(float d,out float tb){ // d: planetografik enlem (derece)
 vec3 cr=${hx(0xf0e4cd)},wh=${hx(0xfaf4e6)},br=${hx(0x9a5a34)},dk=${hx(0x6e3d24)},tn=${hx(0xd6b38a)},gr=${hx(0x9a9490)},pl=${hx(0x74767c)};
 vec3 c=cr;tb=.35;
 #define BN(a,b,s,C,A,T) {float w=ss(a-s,a+s,d)*(1.-ss(b-s,b+s,d));c=mix(c,C,w*A);tb=mix(tb,T,w);}
 BN(7.,18.,1.3,br,.95,1.) BN(8.,11.5,1.2,dk,.55,1.) BN(18.,23.,1.,wh,.7,.4) BN(23.5,29.,1.1,mix(br,tn,.4),.75,.8) BN(29.,35.,1.2,cr,.8,.6) BN(35.,41.,1.3,mix(tn,gr,.35),.75,.8) BN(41.,46.,1.4,tn,.55,.7)
 BN(-20.,-7.,1.3,br,.92,1.) BN(-13.5,-10.,1.,tn,.55,1.) BN(-19.5,-15.5,1.2,dk,.5,1.) BN(-28.,-21.,1.,wh,.65,.4) BN(-33.5,-28.5,1.,mix(br,tn,.45),.7,.8) BN(-39.,-34.,1.,cr,.6,.6) BN(-46.,-39.5,1.2,mix(tn,gr,.4),.7,.8)
 c=mix(c,pl,ss(43.,68.,abs(d))*.78);tb=mix(tb,.85,ss(46.,56.,abs(d)));
 c*=mix(vec3(1.),vec3(.9,.86,.8),ga(d-.5,2.2)*.55);return c;}
void surf(vec3 p,out vec3 c,out float h){vec3 G=ll(-22.,0.);vec3 q=p;
 q=vort(q,G,.17,4.2);float dl=0.;
 for(int i=0;i<9;i++){float fi=float(i);vec3 o=ll(-33.6+.8*sin(fi*5.),32.+fi*24.+9.*hash11(fi));q=vort(q,o,.045,3.6);dl+=ga(length((p-o)*vec3(1.,1.5,1.)),.021);}
 float dk=0.;for(int i=0;i<7;i++){float fi=float(i);vec3 o=ll(15.+1.4*sin(fi*3.),fi*51.+20.*hash11(fi+5.));dk+=ga(length((p-o)*vec3(1.,3.2,1.)),.05);q=vort(q,o,.05,-2.4);}
 for(int i=0;i<22;i++){float fi=float(i);float la=(48.+30.*hash11(fi*3.3))*(mod(fi,2.)<.5?1.:-1.);vec3 o=ll(la,fi*137.5);q=vort(q,o,.035+.05*hash11(fi),3.4*sign(la));}
 float la0=degrees(asin(clamp(q.y,-1.,1.))),tb;band(la0,tb);tb*=.65+.35*ss(.0,.3,abs(fb(p*2.+3.,2))+.1);
 // GRS'nin batısında çalkantılı iz
 vec3 e=p-G;float wk=ga((p.y-G.y)-.075,.05)*ss(.05,-.12,e.x)*ss(-.75,-.2,e.x)*step(0.,p.z);tb+=wk*.9;
 q=curl(q,3.,.05*tb,vec3(1.));q=curl(q,6.5,.13*tb,vec3(7.));q=curl(q,12.,.17*tb,vec3(17.));q=curl(q,23.,.18*tb,vec3(27.));q=curl(q,44.,.15*tb,vec3(37.));
 float la=degrees(asin(clamp(q.y,-1.,1.)));la+=fb(q*vec3(2.,9.,2.)+4.,3)*3.2;c=band(la,tb);
 float s1=fb(q*vec3(2.2,26.,2.2)+5.,5),s2=fb(q*vec3(7.,60.,7.)+15.,4),t=fb(q*vec3(11.,20.,11.)+25.,5);
 c*=1.+s1*.42+s2*.24;c=mix(c,c*vec3(1.1,.88,.68),sat(t*1.5)*.55*tb);c=mix(c,${hx(0xfbf5ea)},ss(.16,.5,t+s1*.4)*.45*tb);
 float hz=ss(-.6,-.2,-abs(la-7.))*0.;c=mix(c,${hx(0x6f7f92)},ga(la-6.8,1.4)*ss(.12,.42,fb(p*vec3(5.,3.,5.)+2.,3)+.12)*.7);
 c=mix(c,${hx(0xf8f2e6)},sat(dl)*.8);c=mix(c,${hx(0x55301e)},sat(dk)*.6);
 vec3 E=normalize(cross(vec3(0,1,0),G)),N=cross(G,E);vec2 g=vec2(dot(e,E),dot(e,N)*1.62);float r=length(g)/.148;if(p.z<0.)r=9.;r+=fb(p*14.,3)*.07;
 c=mix(c,${hx(0xf6ead8)},ga(r-1.24,.2)*.8);float in_=1.-ss(.86,1.06,r);float sw=.5+.5*sin(r*17.+atan(g.y,g.x)*2.+fb(p*20.,4)*5.);
 c=mix(c,mix(${hx(0xb4512e)},${hx(0xd98a62)},sw*.5+r*.3),in_*.92);c=mix(c,${hx(0x8e3a22)},ga(r,.32)*.5);
 h=(dot(c,vec3(.4))-.25)*.007+s1*.001+in_*.0015;}
float aux(vec3 p,vec4 a){return ss(.0,.35,fb(p*8.,4));}`,
  saturn: /* glsl */`
vec3 sb(float d){vec3 a=${hx(0xf2dfb0)},b=${hx(0xdcb878)},e=${hx(0xc49a5e)},f=${hx(0xf8ecca)};vec3 c=mix(b,a,.5+.34*sin(d*.36+.6)+.16*sin(d*.83+2.));c=mix(c,f,ga(d,7.5)*.85);c=mix(c,e,(ga(d-13.,3.5)+ga(d+15.,4.))*.55);c=mix(c,e,(ga(d-33.,2.5)+ga(d+36.,3.)+ga(d-47.,2.)*.8)*.45);c=mix(c,${hx(0xb9a883)},ss(48.,70.,abs(d))*.6);return c;}
void surf(vec3 p,out vec3 c,out float h){float la0=degrees(asin(clamp(p.y,-1.,1.)));vec3 q=p;float dl=0.;
 for(int i=0;i<10;i++){float fi=float(i);float la=(34.+24.*hash11(fi))*(mod(fi,2.)<.5?1.:-1.);vec3 o=ll(la,fi*137.5);q=vort(q,o,.04+.03*hash11(fi*2.),3.);dl+=ga(length(p-o),.012+.01*hash11(fi*5.));}
 float tb=.32+.4*ss(28.,44.,abs(la0));q=curl(q,4.,.05*tb,vec3(1.));q=curl(q,9.,.14*tb,vec3(7.));q=curl(q,20.,.18*tb,vec3(17.));q=curl(q,42.,.15*tb,vec3(3.));
 float la=degrees(asin(clamp(q.y,-1.,1.)));la+=fb(q*vec3(1.5,5.,1.5),3)*1.2;
 float a=atan(p.x,p.z),m=mod(a,PI/3.)-PI/6.;float R=degrees(acos(clamp(p.y,-1.,1.)));float hx_=R*cos(m)/cos(PI/6.)*.93;float hw=ss(24.,16.,R)*step(0.,p.y);la=mix(la,90.-mix(R,hx_,.92),hw);
 c=sb(la);float s=fb(vec3(q.x*1.5,la*.32,q.z*1.5),5),s2=fb(vec3(q.x*3.,la*1.3,q.z*3.)+9.,4);c*=1.+s*.24+s2*.13;
 float hr=mix(R,hx_,.92);if(p.y>0.){c=mix(c,${hx(0xa88a50)},ss(13.4,12.6,hr)*.62);c=mix(c,${hx(0x5f6a70)},ss(12.6,5.,hr)*.35);c=mix(c,${hx(0xf0dca0)},ga(hr-13.4,.45)*.55);c*=1.-.35*ga(hr-11.6,.5)-.25*ga(hr-9.,.4)-.3*ga(hr-6.,.6);c=mix(c,${hx(0x6a3a1c)},ga(hr,1.6)*.8);c=mix(c,${hx(0xf6e0ac)},ga(hr-2.6,.7)*.5);}
 else c=mix(c,${hx(0x8a7a58)},ss(9.,2.,R>90.?180.-R:R)*.6);
 c=mix(c,${hx(0xfff6e0)},sat(dl)*.55);h=s*.0016+s2*.0008;}`,
  uranus: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec3 q=curl(p,4.,.05,vec3(1.));q=curl(q,10.,.07,vec3(5.));float la=q.y,s=fb(vec3(q.x,la*11.,q.z),4),f=fb(q*vec3(4.,34.,4.),4);
 c=mix(${hx(0x86cbd6)},${hx(0xa4dee4)},.5+.5*sin(la*9.+1.));c=mix(c,${hx(0xd4f2f2)},ss(.45,.95,la)*.72);c=mix(c,${hx(0x6fb6c8)},ss(.2,.9,-la)*.35);c=mix(c,${hx(0xeefafa)},ga(la-.68,.035)*.35);
 c*=1.+s*.1+f*.05;float w=ss(.42,.7,fb(q*vec3(5.,22.,5.)+8.,5)+ga(la-.5,.12)*.3+ga(la+.45,.1)*.25);c=mix(c,vec3(.95),w*.5);h=s*.0008+w*.001;}`,
  neptune: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec3 D=ll(-20.,0.),D2=ll(-54.,62.),q=p;q=vort(q,D,.15,3.);q=vort(q,D2,.07,-2.6);
 q=curl(q,3.,.08,vec3(1.));q=curl(q,7.,.13,vec3(7.));q=curl(q,16.,.13,vec3(17.));q=curl(q,34.,.1,vec3(3.));float la=degrees(asin(clamp(q.y,-1.,1.)));
 float s=fb(q*vec3(1.6,11.,1.6),5),f=fb(q*vec3(5.,44.,5.)+4.,5);
 c=mix(${hx(0x2a55c4)},${hx(0x4f86ea)},.5+.5*sin(la*.105+.8));c=mix(c,${hx(0x1d3fa0)},(ga(la+38.,9.)+ga(la-28.,7.)*.6)*.6);c=mix(c,${hx(0x16307c)},ss(58.,80.,abs(la))*.6);c*=1.+s*.42+f*.2;
 vec3 e=p-D;float r=length(e*vec3(1.,1.75,1.))/.155+fb(p*11.,3)*.12;if(p.z<0.)r=9.;c=mix(c,${hx(0x0c1f5c)},(1.-ss(.6,1.1,r))*.85);c=mix(c,${hx(0x6da0f4)},ga(r-1.25,.2)*.25);
 float r2=length(p-D2)/.05;c=mix(c,${hx(0x0e2468)},ga(r2,.9)*.7);
 vec3 z=q;z=curl(z,20.,.12,vec3(40.));float st=ridge(z*vec3(2.2,46.,2.2)+6.,4)*.8+fb(z*vec3(7.,40.,7.),5)*.8;
 float where=ga(la+33.,3.6)*ss(.0,.45,fb(p*2.2+3.,3)+.22)+ga(la-24.,3.)*ss(.0,.4,fb(p*2.4+30.,3)+.1)*.9+ga(la+68.,3.)*.6*ss(0.,.4,fb(p*2.+60.,2)+.1)+ga(la-4.,2.)*.35*ss(.1,.4,fb(p*3.+20.,3));
 vec3 E=vec3(1,0,0);where=max(where,ga(e.y+.105+e.x*e.x*1.6-.0,.022)*ss(.2,.08,abs(e.x))*step(0.,p.z)*1.35);where=max(where,ga(r2,.35));
 float w=sat(ss(.5,1.15,st)*where*1.5);c=mix(c,vec3(.95,.97,1.),w);h=s*.0012+w*.003;}`,
  hd189733b: /* glsl */`
void surf(vec3 p,out vec3 c,out float h){vec3 q=p;float dl=0.;for(int i=0;i<12;i++){float fi=float(i);float la=(24.+46.*hash11(fi*2.))*(mod(fi,2.)<.5?1.:-1.);vec3 o=ll(la,fi*137.5+20.);q=vort(q,o,.09+.1*hash11(fi*4.),3.6*sign(la));}
 q=curl(q,2.,.12,vec3(1.));q=curl(q,4.5,.2,vec3(7.));q=curl(q,9.,.22,vec3(17.));q=curl(q,19.,.2,vec3(3.));q=curl(q,40.,.15,vec3(13.));float la=degrees(asin(clamp(q.y,-1.,1.)));
 float s=fb(q*vec3(1.3,9.,1.3),6),f=fb(q*vec3(4.,38.,4.)+4.,5),t=fb(q*vec3(8.,14.,8.)+9.,5);
 c=mix(${hx(0x0c2478)},${hx(0x2a66dc)},.5+.5*sin(la*.13+s*3.));c=mix(c,${hx(0x081650)},ss(38.,70.,abs(la))*.7);c*=1.+s*.6+f*.35;c=mix(c,${hx(0x8ab8ff)},ss(.2,.62,t+f*.5+s*.3)*.62);
 c=mix(c,${hx(0x4c8cf4)},ga(la,11.)*.35*(1.+f));h=s*.002+t*.0014;}
float aux(vec3 p,vec4 a){return sat(.5+a.a*140.);}`,
};
const NOAUX = 'float aux(vec3 p,vec4 a){return .5;}';
const HEAD = /* glsl */`varying vec2 vUv;
vec3 dirOf(){vec2 u=(gl_FragCoord.xy/uSize)*2.-1.;int f=int(uFace+.5);return normalize(f==0?vec3(1.,-u.y,-u.x):f==1?vec3(-1.,-u.y,u.x):f==2?vec3(u.x,1.,u.y):f==3?vec3(u.x,-1.,-u.y):f==4?vec3(u.x,-u.y,1.):vec3(-u.x,-u.y,-1.));}
`;
const VS = 'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,0.,1.);}';

export function bakeMaterials(id, bump) {
  const src = STYLES[id] || STYLES.mercury, u = { uFace: { value: 0 }, uTexel: { value: 1 }, uBump: { value: bump }, uSize: { value: new THREE.Vector2(1, 1) }, uMask: { value: null }, uA: { value: null } };
  const mk = (main) => new THREE.ShaderMaterial({ vertexShader: VS, uniforms: u, depthTest: false, depthWrite: false, blending: THREE.NoBlending, fragmentShader: LIB + HEAD + src + (/float aux\(/.test(src) ? '' : NOAUX) + main });
  return { u,
    a: mk('void main(){vec3 c;float h;surf(dirOf(),c,h);gl_FragColor=vec4(max(c,vec3(.0015)),h);}'),
    b: mk(/* glsl */`float H(vec3 p){return textureLod(uA,p,0.).a;}
void main(){vec3 p=dirOf(),t=normalize(cross(abs(p.y)<.9?vec3(0,1,0):vec3(1,0,0),p)),b=cross(p,t);vec4 a=textureLod(uA,p,0.);
float e=uTexel;vec3 g=(t*(H(p+t*e)-H(p-t*e))+b*(H(p+b*e)-H(p-b*e)))/(2.*e)*uBump;gl_FragColor=vec4(normalize(p-g)*.5+.5,aux(p,a));}`) };
}
