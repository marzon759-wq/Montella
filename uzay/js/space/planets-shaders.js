// Çalışma anı gölgelendiricileri. Her şey NESNE uzayında ve yarıçap=1 biriminde; ışın hesapları kamera yerine yüzey noktasından başlar (uzakta hassasiyet kaybı olmaz).
import { NOISE } from '../core/glsl.js';

export const ATM = /* glsl */`
uniform vec3 uCam,uSun,uSunC;uniform float uTime,uPen;
#ifdef HAS_ATM
uniform vec3 uBeta,uExt,uMie,uLayC;uniform vec4 uAtm,uLay; // uAtm: H, tavan, mieG, -  uLay: yükseklik, genişlik, güç
uniform vec4 uAur;uniform vec3 uAurC,uMag;                // uAur: ortak enlem cos, genişlik, güç, yükseklik
float chap(float r,float mu){float X=1./uAtm.x,h=max((r-1.)*X,0.),c=1.2533*sqrt(X+h);
 if(mu>=0.)return c/((c-1.)*mu+1.)*exp(-h);
 float x0=sqrt(max(1.-mu*mu,1e-4))*(X+h);return 2.*1.2533*sqrt(x0)*exp(clamp(X-x0,-30.,9.))-c/(1.-(c-1.)*mu)*exp(-h);}
vec3 sunT(float r,float mu){return exp(-uExt*max(chap(r,mu+uPen*.5),0.));}
// ışın: pv yüzeyde/kabukta bir nokta, rd bakış; t0..t1 pv'ye göre
vec3 scatter(vec3 pv,vec3 rd,float t0,float t1,float jit,out vec3 T){
 T=vec3(1.);vec3 L=vec3(0.);float dt=(t1-t0)/float(ASTEPS);if(dt<=0.)return L;
 float c=dot(rd,uSun),g=uAtm.z,ph=.06*(1.+c*c),pm=.0796*(1.-g*g)/pow(max(1.+g*g-2.*g*c,1e-3),1.5);
 pm=min(pm,3.);float idt=dt/uAtm.x;
 for(int i=0;i<ASTEPS;i++){vec3 x=pv+rd*(t0+dt*(float(i)+jit));float r=length(x);if(r<.985)continue;float h=(r-1.)/uAtm.x,d=exp(-max(h,0.));
  vec3 e=exp(-(uExt*d)*idt);vec3 st=sunT(r,dot(x,uSun)/r);
  L+=T*st*(uBeta*(ph*d)+uMie*(pm*d))*idt*uSunC*1.5;
  #ifdef AURORA
  float ml=abs(dot(x,uMag))/r,q=(ml-uAur.x)/uAur.y;if(abs(q)<2.5){float hh=(r-1.)/uAur.w;vec3 k=x/r;float cu=vnoise(vec3(k*26.+uTime*.07))*vnoise(k*vec3(90.,9.,90.)+uTime*.21);
   float ng=1.-smoothstep(-.25,.2,dot(k,uSun));L+=mix(uAurC,vec3(.55,.06,.35)*length(uAurC),clamp(hh*.7-.3,0.,1.))*(uAur.z*exp(-q*q)*cu*3.*ng*smoothstep(.1,.5,hh)*exp(-hh*1.1))*dt/uAur.w;}
  #endif
  T*=e;}
 // ince ayrık pus katmanı: iki kabuk kesişimi analitik (adım izi bırakmaz)
 if(uLay.z>0.){float R=1.+uLay.x,tm=-dot(pv,rd),bi=sqrt(max(dot(pv,pv)-tm*tm,0.)),q=R*R-bi*bi,s=sqrt(max(q,0.)),k=uLay.y*1.77/sqrt(max(q,0.)+uLay.y*1.2);k*=bi>R?exp(-pow((bi-R)/uLay.y,2.)):1.;
  for(int i=0;i<2;i++){float t=i==0?tm-s:tm+s;if(t<t0||t>t1+1e-4)continue;vec3 x=pv+rd*t;L+=sunT(R,dot(x,uSun)/R)*uLayC*uSunC*(i==0?vec3(1.):T)*(uLay.z*k*(ph+pm*.5)/uAtm.x*1.5);}}
 return L;}
#endif
float ign(vec2 p){return fract(52.9829189*fract(dot(p,vec2(.06711056,.00583715))));}
// yıldız diski genişliğiyle yumuşayan aydınlık
float sunlit(float m){return m>uPen?m:m<-uPen?0.:(m+uPen)*(m+uPen)/(4.*uPen);}
`;
export const VS = 'varying vec3 vP;void main(){vP=position;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}';

const HEAD = /* glsl */`varying vec3 vP;
${NOISE}
${ATM}
uniform samplerCube uA,uB;uniform vec4 uDet;uniform float uReady;uniform vec3 uBase,uShC,uShD; // uDet: başlangıç frekansı, eğim, albedo, krater
uniform sampler2D uRing;uniform vec3 uRingP;
// değer gürültüsü + türev (-1..1)
vec4 nd(vec3 x){vec3 i=floor(x),w=x-i,u=w*w*w*(w*(w*6.-15.)+10.),du=30.*w*w*(w*(w-2.)+1.);
 float a=hash13(i),b=hash13(i+vec3(1,0,0)),c=hash13(i+vec3(0,1,0)),d=hash13(i+vec3(1,1,0)),e=hash13(i+vec3(0,0,1)),f=hash13(i+vec3(1,0,1)),g=hash13(i+vec3(0,1,1)),h=hash13(i+vec3(1,1,1));
 float k1=b-a,k2=c-a,k3=e-a,k4=a-b-c+d,k5=a-c-e+g,k6=a-b-e+f,k7=-a+b+c-d+e-f-g+h;
 return vec4(-1.+2.*(a+k1*u.x+k2*u.y+k3*u.z+k4*u.x*u.y+k5*u.y*u.z+k6*u.z*u.x+k7*u.x*u.y*u.z),2.*du*vec3(k1+k4*u.y+k6*u.z+k7*u.y*u.z,k2+k5*u.z+k4*u.x+k7*u.z*u.x,k3+k6*u.x+k5*u.y+k7*u.x*u.y));}
vec3 rotY(vec3 p,float a){float c=cos(a),s=sin(a);return vec3(c*p.x+s*p.z,p.y,c*p.z-s*p.x);}
float sat(float x){return clamp(x,0.,1.);}
float edge(vec3 rd){float b=dot(vP,rd),i=sqrt(max(dot(vP,vP)-b*b,0.));return clamp((1.-i)/max(fwidth(i),1e-6)-.3,0.,1.);}
float foot(vec3 p){return sqrt(length(dFdx(p))*length(dFdy(p)))+1e-7;}
void hit(out vec3 rd,out vec3 p,out float t){rd=vP-uCam;t=length(rd);rd/=t;float b=dot(vP,rd),d=b*b-dot(vP,vP)+1.;float k=-b-sqrt(max(d,0.));p=normalize(vP+rd*k);t+=k;}
float ringSh(vec3 p){
 #ifdef RINGS
 if(p.y*uSun.y<0.&&abs(uSun.y)>.001){float k=-p.y/uSun.y;vec3 q=p+uSun*k;float r=(length(q.xz)-uRingP.x)/(uRingP.y-uRingP.x);if(r>0.&&r<1.){float tau=textureLod(uRing,vec2(r,.5),5.).r*3.*uRingP.z;return mix(.06,1.,exp(-tau/max(abs(uSun.y),.12)));}}
 #endif
 return 1.;}
vec3 finish(vec3 col,vec3 p,vec3 rd,float t){
 #ifdef HAS_ATM
 float b=dot(p,rd),top=1.+uAtm.y,d=b*b-1.+top*top;float t0=max(-b-sqrt(max(d,0.)),-t);vec3 T;vec3 s=scatter(p,rd,t0,0.,.4+.2*ign(gl_FragCoord.xy),T);col=col*T+s;
 #else
 col*=edge(rd);
 #endif
 return max(col,vec3(0.));}
`;

export const ROCK = HEAD + /* glsl */`
uniform vec4 uRock; // aylık (düz) ışık, bulut yok, gölge ölçeği, lav
vec4 crater(vec3 p,float f){vec3 q=p*f+50.,b=floor(q-.5);vec4 o=vec4(0.);
 for(int i=0;i<8;i++){vec3 c=b+vec3(float(i&1),float((i>>1)&1),float((i>>2)&1));vec3 r=hash33(c);float s=mix(.07,.33,r.x*r.x*r.x);vec3 v=q-c-.5-(r.yzx-.5)*.7;float l=length(v),d=l/s;if(d>1.8||r.z>.8)continue;
  float in_=step(d,1.);float sl=in_*d*.95*(1.-smoothstep(.0,.5,.62-d))-(d-1.)*exp(-(d-1.)*(d-1.)*mix(7.,26.,in_))*2.6;o.xyz+=v/max(l,1e-3)*sl;o.w+=in_*.5-.25*exp(-(d-1.)*(d-1.)*30.);}
 return o;}
void main(){vec3 rd,p;float t;hit(rd,p,t);
 vec4 A=textureCube(uA,p),B=textureCube(uB,p);A=mix(vec4(uBase,0.),A,uReady);
 vec3 n=normalize(mix(p,B.xyz*2.-1.,uReady));float heat=max(A.r-1.,0.);vec3 alb=min(A.rgb,vec3(1.));alb*=1.-sat(heat*3.);
 float fw=foot(p),sm=1.;
 #ifdef HAS_ATM

 #endif
 // yaklaştıkça açılan ayrıntı oktavları
 vec3 g=vec3(0.);float al=0.,f=uDet.x,am=1.;
 for(int i=0;i<DOCT;i++){float w=1.-smoothstep(.12,.55,f*fw);if(w<=0.)break;vec4 k=nd(p*f+float(i)*7.3);float rr=mix(1.,.55+abs(k.x)*1.1,uRock.w);g+=k.yzw*(w*am*rr);al+=k.x*w*am;f*=DLAC;am*=.88;}
 #ifdef CRATERS
 float cf=uDet.x*.55;for(int i=0;i<CLEV;i++){float w=(1.-smoothstep(.03,.16,cf*fw))*uDet.w;if(w<=0.)break;vec4 k=crater(p,cf);g+=k.xyz*w*4.2;al-=k.w*w*.5;cf*=3.7;}
 #endif
 g*=uDet.y*.42;g-=p*dot(g,p);n=normalize(n-g*(1.-sat(heat*2.)));alb*=clamp(1.+al*uDet.z,.35,1.8);
 float m0=dot(p,uSun),nl=dot(n,uSun),nv=max(dot(n,-rd),0.);
 float li=sunlit(mix(nl,m0,.12))*smoothstep(-uPen-.02,uPen+.05,m0);
 #ifdef HSHADOW
 // yükseklik haritasından ufuk gölgesi: terminatöre yakın uzun krater gölgeleri
 if(uReady>.5){vec3 st=uSun-p*m0;float sl=length(st);st/=max(sl,1e-3);float o=0.;for(int i=0;i<HSHADOW;i++){float e=.0045*pow(1.9,float(i));o=max(o,(textureLod(uA,normalize(p+st*e),0.).a-A.a)/e);}li*=1.-smoothstep(-.03,.05,o*uRock.z-max(m0,0.)/max(sl,.05));}
 #endif
 float ls=li/(li+nv+.12)*1.45;float dif=mix(li,ls*smoothstep(0.,.18,li)+li*.25,uRock.x);
 vec3 sun=uSunC*ringSh(p);
 #ifdef HAS_ATM
 sun*=sunT(1.,m0);
 #endif
 vec3 col=alb*(sun*dif+uShC*max(dot(n,uShD),0.)+.0025);
 if(uRock.y>0.){vec3 hv=normalize(uSun-rd);float sp=pow(max(dot(n,hv),0.),38.);col+=sun*uRock.y*sp*li*(.4+alb);}
 if(heat>0.){float fl=.8+.35*vnoise(p*60.+uTime*.25);heat*=fl;col+=vec3(3.2,.5,.045)*heat*heat*.55+vec3(1.5,.13,.01)*heat;}
 gl_FragColor=vec4(finish(col,p,rd,t),1.);}`;

export const EARTH = HEAD + /* glsl */`
uniform vec4 uEar; // bulut dönüşü, şehir, okyanus parlaklığı, -
void main(){vec3 rd,p;float t;hit(rd,p,t);
 vec4 A=mix(vec4(uBase,.001),textureCube(uA,p),uReady),B=textureCube(uB,p);vec3 n=normalize(mix(p,B.xyz*2.-1.,uReady)),alb=A.rgb;float h=A.a;
 float fw=foot(p);vec3 g=vec3(0.);float al=0.,f=uDet.x,am=1.,hd=0.;
 for(int i=0;i<DOCT;i++){float w=1.-smoothstep(.12,.55,f*fw);if(w<=0.)break;vec4 k=nd(p*f+float(i)*7.3);g+=k.yzw*(w*am);al+=k.x*w*am;hd+=k.x*w*am*.0011*(uDet.x/f);f*=DLAC;am*=.85;}
 float land=smoothstep(-.00012,.00022,h+hd);float bright=dot(alb,vec3(.33));float ice=smoothstep(.45,.62,alb.b);float wat=(1.-land)*(1.-ice);
 alb*=mix(1.,clamp(1.+al*uDet.z,.4,1.7),1.-wat*.92);g*=uDet.y*(1.-wat)*(1.-ice*.6);g-=p*dot(g,p);n=normalize(mix(n,p,wat*.96)-g);
 float m0=dot(p,uSun),nl=dot(n,uSun);vec3 ts=uSun-p*m0;
 // bulutlar: taban haritadan döndürülmüş örnek + ayrıntı
 float ca=uEar.x;vec3 cp=rotY(p,ca),csun=rotY(uSun,ca),ct=csun-cp*m0;
 vec4 w1=nd(cp*42.+uTime*.01);vec3 cq=normalize(cp+cross(cp,w1.yzw)*.0011);
 float cv=textureCube(uB,cq).a,cs=textureCube(uB,normalize(cp+ct*.011)).a,cl2=textureCube(uB,normalize(cp+ct*.006)).a;
 float cd=0.;f=uDet.x*.75;am=.5;vec3 cdg=vec3(0.);for(int i=0;i<COCT;i++){float w=1.-smoothstep(.12,.55,f*fw);if(w<=0.)break;vec4 k=nd(cp*f+vec3(uTime*.02,float(i)*3.1,0.));cd+=k.x*w*am;cdg+=k.yzw*w*am;f*=2.6;am*=.62;}
 cv=uReady*sat(cv+cd*.8*smoothstep(.0,.25,cv)*(1.15-cv));cs*=uReady;
 float day=sunlit(m0),lit=sunlit(mix(nl,m0,.25))*smoothstep(-.05,.1,m0);
 vec3 T0=sunT(1.,m0),sun=uSunC*T0;
 vec3 sky=uBeta*uSunC*(.10*smoothstep(-.18,.5,m0));
 vec3 col=alb*(sun*lit*(1.-sat(cs*1.15)*.72)+sky+.0012);
 // güneş yansıması (rüzgârlı deniz)
 if(wat>.01){vec3 hv=normalize(uSun-rd);float wn=nd(p*170.).x*.5+.5;float nh=max(dot(p,hv),0.),fr=.02+.98*pow(1.-max(dot(hv,-rd),0.),5.);float a1=pow(nh,180.)*7.,a2=pow(nh,26.)*.55;col+=sun*(a1*(.7+.6*wn)+a2)*fr*wat*(1.-sat(cs*1.1)*.9)*smoothstep(-.02,.12,m0)*uEar.z;col+=sky*wat*.5*pow(1.-max(dot(p,-rd),0.),4.);}
 // gece şehirleri
 if(uEar.y>0.){float nt=smoothstep(.06,-.14,m0);if(nt>0.){float hab=smoothstep(.0,.0006,h)*smoothstep(.011,.0035,h)*(1.-ice)*smoothstep(1.2,.9,abs(p.y)*1.25);float dry=smoothstep(.18,.34,alb.r);
  float r1=nd(p*7.+3.).x,r2=nd(p*23.+9.).x,r3=vnoise(p*130.),r4=vnoise(p*330.);float d=smoothstep(.0,.75,r1*.7+r2*.6+smoothstep(.003,.0008,h)*.3)*(1.-dry*.85);
  float s=pow(r3,6.)*3.5+pow(r4,8.)*9.*smoothstep(.2,.65,r3);float web=smoothstep(.93,1.,1.-abs(nd(p*75.).x))*.12*r3;col+=vec3(1.,.56,.2)*(s+web)*d*hab*nt*uEar.y*(1.-cv*.8);}}
 float mu=max(dot(p,-rd),0.);
 vec3 cn=normalize(cp-(cdg-cp*dot(cdg,cp))*.05);float cl=sat(.5+(cv-cl2)*1.25+.5)*(.6+.4*sat(dot(cn,csun)*1.2+.2));
 float cday=sunlit(m0+.035);vec3 cc=vec3(.92,.94,.97)*(uSunC*sunT(1.012,m0+.02)*cday*cl*.92+sky*1.6+.0015);
 col=mix(col,cc,sat(cv*(1.+.25*(1.-mu))));
 #ifdef LIGHTNING
 {vec3 q=cp*13.;vec3 c=floor(q);float tt=uTime*1.3+hash13(c)*50.;float e=floor(tt);float r=hash13(c+e*1.7);if(r>.93&&m0<.0){float fl=exp(-fract(tt)*7.)*(.5+.5*sin(uTime*70.+r*99.));vec3 o=q-c-.5;col+=vec3(.7,.8,1.)*fl*exp(-dot(o,o)*22.)*smoothstep(.35,.9,cv)*3.*smoothstep(0.,-.15,m0);}}
 #endif
 gl_FragColor=vec4(finish(col,p,rd,t),1.);}`;

export const GAS = HEAD + /* glsl */`
uniform vec4 uGas; // rüzgâr genliği, jet frekansı, kabartma, ayrıntı
uniform vec4 uGlow; // sıcak yüz gücü, kayma, şimşek, çevrim ayrıntısı
uniform vec4 uMoonS;uniform vec3 uHaze;
void main(){vec3 rd,p;float t;hit(rd,p,t);float fw=foot(p);
 float jet=(sin(p.y*uGas.y+.7)*.6+exp(-p.y*p.y*28.))*uGas.x;
 float a=fract(uTime/50.),b=fract(uTime/50.+.5),w=abs(a*2.-1.);
 // yaklaştıkça bulut dokusunu büküp keskinleştiren küçük girdaplar
 vec3 g=vec3(0.),st=vec3(1.,2.6,1.);float al=0.,f=uDet.x*.35,am=1.;vec3 pd=rotY(p,jet*uTime*.05);
 for(int i=0;i<DOCT;i++){float k=1.-smoothstep(.1,.5,f*2.6*fw);if(k<=0.)break;vec4 q=nd((pd+cross(pd,g)*.0016)*st*f+vec3(float(i)*5.1,uTime*.015,0.));g+=q.yzw*st*(am*k);al+=q.x*am*k;f*=2.15;am*=.8;}
 vec3 wv=cross(p,g)*(uDet.z*.0022);vec3 q=normalize(p+wv);
 vec3 p1=rotY(q,jet*(a-.5)),p2=rotY(q,jet*(b-.5));
 vec4 A=mix(vec4(uBase,0.),mix(textureCube(uA,p1),textureCube(uA,p2),w),uReady),B=mix(textureCube(uB,p1),textureCube(uB,p2),w);
 vec3 n=normalize(mix(p,B.xyz*2.-1.,uReady*uGas.z));g-=p*dot(g,p);n=normalize(n-g*uDet.y);
 vec3 alb=A.rgb*clamp(1.+al*uGas.w,.6,1.5);
 float m0=dot(p,uSun),mu=max(dot(p,-rd),0.);float li=sunlit(mix(m0,dot(n,uSun),.85))*smoothstep(-uPen-.06,uPen+.06,m0);
 float sh=ringSh(p);
 if(uMoonS.w>0.){float k=dot(uMoonS.xyz-p,uSun);if(k>0.){float d=length(p+uSun*k-uMoonS.xyz);sh*=smoothstep(uMoonS.w*.72,uMoonS.w*1.25,d);}}
 vec3 sun=uSunC*sh;
 #ifdef HAS_ATM
 sun*=sunT(1.,m0);
 #endif
 alb=mix(uHaze,alb,.35+.65*pow(mu,.45)); // kenarda pus
 float ld=pow(mu+.02,.16);
 vec3 col=alb*(sun*li*ld*1.08+uShC*(.5+.5*dot(p,uShD))+.0012);
 #ifdef HOT
 {float an=dot(p,normalize(vec3(uGlow.y,0.,1.)));float ht=smoothstep(-.35,1.,an);float th=exp(-dot(A.rgb,vec3(1.3)));vec3 e=mix(vec3(.10,.012,.006),vec3(1.5,.42,.13),ht*ht)*uGlow.x*th*(.35+1.3*B.a*B.a)*(1.-.88*smoothstep(-.05,.35,m0))*3.;col+=e*(.4+.6*ht)*mu;}
 #endif
 #ifdef LIGHTNING
 for(int i=0;i<2;i++){vec3 lq=p*(i==0?7.:12.)+float(i)*9.;vec3 c=floor(lq);float tt=uTime*(1.1+float(i)*.5)+hash13(c)*60.;float e=floor(tt);float r=hash13(c+e*1.7);if(r>.94&&m0<.02){float fl=exp(-fract(tt)*6.)*(.45+.55*sin(uTime*60.+r*99.));vec3 o=lq-c-.5-(hash33(c+e)-.5)*.4;col+=vec3(.62,.75,1.)*max(fl,0.)*exp(-dot(o,o)*20.)*(.3+3.*dot(A.rgb,vec3(.33)))*uGlow.z*smoothstep(.02,-.12,m0);}}
 #endif
 gl_FragColor=vec4(finish(col,p,rd,t),1.);}`;

// Diskin dışındaki atmosfer: kabuğun arka yüzü + derinlik testi => yalnız ufkun üstü çizilir, yüzey gölgelendiricisiyle süreklidir
export const SHELL = `varying vec3 vP;\n${NOISE}\n${ATM}` + /* glsl */`
void main(){vec3 rd=vP-uCam;float L=length(rd);rd/=L;float top=1.+uAtm.y,b=dot(vP,rd),d=b*b-dot(vP,vP)+top*top;if(d<=0.)discard;d=sqrt(d);vec3 T;
 float t0=max(-b-d,-L),t1=-b+d;vec3 c=scatter(vP,rd,t0,t1,.4+.2*ign(gl_FragCoord.xy),T);float imp=length(vP-rd*b);c*=1.-smoothstep(1.+uAtm.y*.72,top,imp);gl_FragColor=vec4(max(c,vec3(0.)),1.);}`;

export const RING = /* glsl */`varying vec3 vP;
${NOISE}
uniform vec3 uCam,uSun,uSunC,uRingP,uTint;uniform sampler2D uRing;uniform float uTime;
void main(){float r=length(vP.xz),x=(r-uRingP.x)/(uRingP.y-uRingP.x);if(x<=0.||x>=1.)discard;vec3 v=normalize(uCam-vP);
 vec4 k=texture2D(uRing,vec2(x,.5));float tau=k.r*3.*uRingP.z,fw=fwidth(r)*1.2,f=900.,am=.34;
 float nn=0.;for(int i=0;i<4;i++){float w=1.-smoothstep(.15,.6,f*fw);if(w<=0.)break;nn+=(vnoise(vec2(r*f,float(i)*7.))-.5)*am*w;f*=3.1;am*=.85;}
 // yakında tanecik öbekleri
 float g=1.-smoothstep(.1,.5,2600.*length(fwidth(vP.xz)));if(g>0.)nn+=(vnoise(vP.xz*vec2(2600.))*vnoise(vP.xz*5300.)-.25)*g;
 tau*=max(1.+nn*2.,0.);
 float mu=max(abs(v.y),.02),m0=max(abs(uSun.y),.03);bool same=v.y*uSun.y>0.;float c=-dot(v,uSun); // c=1: arkadan aydınlık
 float lit;if(same)lit=(1.-exp(-tau*(1./mu+1./m0)))*m0/(m0+mu)*1.15*(1.+.5*pow(max(-c,0.),24.));
 else{float m1=abs(mu-m0)<.015?mu+.03:mu;lit=m0/(m1-m0)*(exp(-tau/m1)-exp(-tau/m0))*.42+.012*(1.-exp(-tau));}
 float dust=k.b*exp(-tau*2.);lit=max(lit,0.)*(1.+1.2*pow(max(c,0.),9.)*exp(-tau*.8))+dust*(.015+.4*pow(max(c,0.),14.));
 float b=dot(vP,uSun),s=1.;if(b<0.){float d=sqrt(max(r*r-b*b,0.));s=smoothstep(.985,1.012,d);}
 vec3 al=mix(vec3(.40,.31,.23),vec3(1.05,.92,.74),k.g)*uTint;
 vec3 col=al*uSunC*lit*mix(.006,1.,s)*(1.+nn*.5);
 gl_FragColor=vec4(max(col,vec3(0.)),1.-exp(-tau/mu));}`;

// Püskürmeler ve kaçan atmosfer (küçük hacim yürüyüşü)
export const PLUME = /* glsl */`varying vec3 vP;
${NOISE}
uniform vec3 uCam,uSun,uSunC;uniform float uTime,uR;
float dens(vec3 x){float r=length(x);if(r<1.)return 0.;
 #if PL==1
 // Enceladus: güney kutbu perdeleri
 float h=r-1.;if(x.y>-.6)return 0.;vec2 q=x.xz;float s=0.;for(int i=0;i<4;i++){float o=(float(i)-1.5)*.115;float ti=(float(i)-1.5)*.34;float d=(q.x-o-ti*h)/(.022+h*.2);float l=q.y/(.24+h*.45);s+=exp(-d*d-l*l*l*l)/(1.+h*9.)*(.35+1.1*vnoise(vec2(q.y*24./(1.+h*2.)+float(i)*9.,h*5.-uTime*.12+float(i))));}
 return s*exp(-h*3.2)*smoothstep(1.7,1.15,r);
 #elif PL==2
 // Io: şemsiye biçimli püskürmeler
 float s=0.;for(int i=0;i<3;i++){vec3 c=i==0?vec3(-.387,-.309,.869):i==1?vec3(.9,.36,.25):vec3(-.42,.62,-.66);c=normalize(c);float h=dot(x,c)-1.;float d=length(x-c*dot(x,c));float H=i==0?.2:.13,D=i==0?.24:.15;if(h<-.03||h>H*1.4||d>D*1.6)continue;float u=d/D,cap=H*(1.-u*u);float e=(h-cap)/(H*.13);s+=exp(-e*e)*(.6+.5*u)*(1.-smoothstep(1.,1.5,u))+exp(-d*d/(D*D*.012))*step(h,H)*.9*(1.-h/H)+step(h,cap)*step(0.,h)*.16;}
 return s*(.7+.6*vnoise(x*38.-uTime*.05));
 #else
 // HD 189733 b: yıldız rüzgârıyla sürüklenen hidrojen
 vec3 y=x;float k=max(-x.z,0.);y.x+=k*k*.16;float w=1.05+k*.34;float d=length(y.xy)/w;float hal=exp(-(r-1.)*4.5)*.8;float tl=k>0.?exp(-d*d*2.2)*exp(-k*.62)*smoothstep(0.,.8,k):0.;
 float n=vnoise(vec3(y.xy*3.4/w,y.z*1.1+uTime*.22))*.65+vnoise(vec3(y.xy*8./w,y.z*2.6+uTime*.5))*.35;return hal*(.6+.6*n)+tl*n*n*1.7;
 #endif
}
void main(){vec3 rd=vP-uCam;float L=length(rd);rd/=L;
 #if PL==3
 vec3 pv=vP;float b=dot(vP,rd);
 float t1=0.,t0;{vec3 c=vec3(0.,0.,-1.15),e=vec3(2.1,2.1,2.75);vec3 o=(vP-c)/e,dd=rd/e;float A=dot(dd,dd),B=dot(o,dd),C=dot(o,o)-1.;float D=B*B-A*C;if(D<=0.)discard;D=sqrt(D);t0=(-B-D)/A;t1=(-B+D)/A;}
 #else
 float b=dot(vP,rd),d=b*b-dot(vP,vP)+uR*uR;if(d<=0.)discard;d=sqrt(d);float t0=-b-d,t1=-b+d;
 #endif
 t0=max(t0,-L);float dt=(t1-t0)/float(PSTEPS);float j=fract(52.9829189*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))))*.5+.25,s=0.;
 for(int i=0;i<PSTEPS;i++){vec3 x=vP+rd*(t0+dt*(float(i)+j));float m=dot(x,uSun);float q=m<0.?smoothstep(.95,1.03,sqrt(max(dot(x,x)-m*m,0.))):1.;s+=dens(x)*(.04+.96*q);}
 s*=dt;float c=max(dot(rd,uSun),0.);
 #if PL==1
 vec3 col=vec3(.75,.9,1.)*s*(.55+5.*pow(c,6.));
 #elif PL==2
 vec3 col=vec3(.55,.62,.95)*s*(.8+3.*pow(c,5.));
 #else
 vec3 col=mix(vec3(.10,.22,.62),vec3(.5,.3,.45),clamp(s*.45,0.,1.))*s*(.16+.7*pow(c,4.));
 #endif
 gl_FragColor=vec4(max(col*uSunC,vec3(0.)),1.);}`;
