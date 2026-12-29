// Zemin, kaya, bitki ve sıvı shader'larının ortak GLSL parçaları.
// CLIP: yükseklik katmanlarından (toroidal dizi doku) zemin yüksekliği; CPU ağıyla birebir aynı üçgenleme.
export const CLIP = /* glsl */`
precision highp sampler2DArray;
uniform sampler2DArray tH;uniform vec2 uCtr;uniform int uMinL;
float lvS(int l){return S0*exp2(float(l));}
float hTex(int l,ivec2 i){return texelFetch(tH,ivec3((i+TEX*4096)%TEX,l),0).r;}
// düzey ve biçim geçişi (Chebyshev uzaklığı)
int lodAt(vec2 p,out float k){float d=max(abs(p.x-uCtr.x),abs(p.y-uCtr.y));int l=0;float s=S0;for(int i=0;i<LV-1;i++){if(l>=uMinL&&d<RAD*s)break;l++;s*=2.;}
 k=l==LV-1?0.:clamp((d/s-MOR0)/(RAD-MOR0),0.,1.);return l;}
float tri(int l,vec2 p){p/=lvS(l);vec2 b=floor(p),f=p-b;ivec2 i=ivec2(b);float a=hTex(l,i),d=hTex(l,i+1);
 return f.x>f.y?mix(a,hTex(l,i+ivec2(1,0)),f.x)+f.y*(d-hTex(l,i+ivec2(1,0))):mix(a,hTex(l,i+ivec2(0,1)),f.y)+f.x*(d-hTex(l,i+ivec2(0,1)));}
float ground(vec2 p){float k;int l=lodAt(p,k);float h=tri(l,p);if(k>0.)h=mix(h,tri(l+1,p),k);return h;}
// ufuk eğriliği + uzak kenarın batması
float bend(vec2 p){float d=length(p-uCtr),x=max(d-900.,0.);return -x*x*1.1e-6-1600.*smoothstep(9800.,11600.,d);}
`;
// SURF: yüzey dokuları. tS: (nx,nz,maskeA,maskeB)  tQ: (gölge,AO,kavis)
export const SURF = /* glsl */`
uniform sampler2DArray tS,tQ;
vec2 sUv(vec2 p,int l){return p/(lvS(l)*float(TEX))+.5/float(TEX);}
vec4 surfAt(vec2 p,int l,float k){vec4 a=textureLod(tS,vec3(sUv(p,l),float(l)),0.);if(k>0.)a=mix(a,textureLod(tS,vec3(sUv(p,l+1),float(l+1)),0.),k);return a;}
vec4 shadAt(vec2 p,int l,float k){vec4 a=textureLod(tQ,vec3(sUv(p,l),float(l)),0.);if(k>0.)a=mix(a,textureLod(tQ,vec3(sUv(p,l+1),float(l+1)),0.),k);return a;}
`;
// SHADE: ortak aydınlatma
export const SHADE = /* glsl */`
uniform vec4 uLmp,uLmd;uniform vec3 uLmc;
vec3 lampLight(vec3 p,vec3 N){if(uLmp.w<.004)return vec3(0.);vec3 d=uLmp.xyz-p;float r=length(d);d/=max(r,.01);float c=dot(-d,uLmd.xyz);return uLmc*uLmp.w*smoothstep(uLmd.w,mix(uLmd.w,1.,.6),c)*max(dot(N,d)*.85+.15,0.)*LAMPK/(1.+r*r*.018);}
uniform vec4 uCaster;uniform vec3 uBounce,uSky;
float casterShadow(vec3 p){vec3 d=uCaster.xyz-p;float t=dot(d,uSunDir);if(t<-uCaster.w)return 1.;float r=length(d-uSunDir*t),R=uCaster.w,w=.12+max(t,0.)*.05;return 1.-.85*(1.-smoothstep(R*(1.-w)-.05,R*(1.+w)+.02,r));}
vec3 shade(vec3 alb,vec3 N,vec3 V,float sh,float ao,float ro,float sp){
 float nl=max(dot(N,uSunDir),0.),nv=max(dot(N,V),0.),c=dot(V,uSunDir),dif=nl;
#ifdef AIRLESS
 float g=1.-c;dif=mix(nl,nl*1.5/(nl+nv+.12),.5)*(.36+.55*exp(-g*9.)+.62*exp(-g*1.1));
#endif
 vec3 H=normalize(uSunDir+V+1e-4);float a=max(ro*ro,.012),nh=max(dot(N,H),0.),q=nh*nh*(a*a-1.)+1.,D=a*a/(3.14159*q*q),F=sp+(1.-sp)*pow(1.-max(dot(H,V),0.),5.)*(1.-ro*.92);
 float vis=.25/mix(max(nl,.05)*max(nv,.05)+.02,1.,a);
 vec3 L=uSunColor*sh,amb=uAmbient*(.75+.45*N.y)*1.5+uSky*(.6+.4*N.y);
 vec3 bnc=uBounce*uSunColor*max(uSunDir.y,0.)*(1.-.6*N.y);
 vec3 r=reflect(-V,N);float fr=sp+(1.-sp)*pow(1.-nv,5.)*(1.-ro);
 return alb*(L*dif+(amb+bnc)*ao+uFlash*vec3(.8,.85,1.)*(.4+.6*N.y))+L*min(D*F*vis*nl,24.)+fr*ao*(uAmbient*2.2+uSky)*(.35+.65*smoothstep(-.2,.6,r.y));}
`;
// Döşenebilir ayrıntı dokusu üreticisi. R: yükseklik, GB: eğim, A: bağımsız düşük frekans / hücre tonu
export const DETAIL_FS = /* glsl */`
varying vec2 vUv;uniform float kind;
float h1(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
vec2 h2(vec2 p){vec3 q=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));q+=dot(q,q.yzx+33.33);return fract((q.xx+q.yz)*q.zy);}
float g1(vec2 i,vec2 f,float P){float a=h1(mod(i,P)+P*1.7)*6.2832;return dot(vec2(cos(a),sin(a)),f);}
float n(vec2 p,float P){vec2 i=floor(p),f=fract(p),u=f*f*f*(f*(f*6.-15.)+10.);return .5+.75*mix(mix(g1(i,f,P),g1(i+vec2(1,0),f-vec2(1,0),P),u.x),mix(g1(i+vec2(0,1),f-vec2(0,1),P),g1(i+vec2(1,1),f-vec2(1,1),P),u.x),u.y);}
float fb(vec2 u,float P,int o){float a=.5,s=0.;for(int i=0;i<7;i++){if(i>=o)break;s+=a*n(u*P+float(i)*vec2(0.),P);P*=2.;a*=.52;}return s;}
vec3 vo(vec2 u,float P,float seed){vec2 p=u*P,i=floor(p),f=fract(p),mr=vec2(0.),mc=vec2(0.);float md=9.;
 for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){vec2 g=vec2(x,y),c=mod(i+g,P),r=g+.08+.84*h2(c+seed)-f;float d=dot(r,r);if(d<md){md=d;mr=r;mc=c;}}
 float e=9.;for(int y=-2;y<=2;y++)for(int x=-2;x<=2;x++){vec2 g=vec2(x,y),r=g+.08+.84*h2(mod(i+g,P)+seed)-f;if(dot(r-mr,r-mr)>1e-5)e=min(e,dot(.5*(mr+r),normalize(r-mr)));}
 return vec3(sqrt(md),e,h1(mc+seed+3.));}
float pit(vec2 u,float P,float seed,float dens){vec2 p=u*P,i=floor(p),f=fract(p);float s=0.;for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){vec2 g=vec2(x,y),c=mod(i+g,P);float q=h1(c+seed+9.);if(q>dens)continue;vec2 o=g+.2+.6*h2(c+seed)-f;float R=.1+.3*fract(q*37.7)*fract(q*37.7),t=length(o)/R,w=.4+.6*fract(q*91.3);s+=R*w*(t<1.?-(1.-t*t)*.9+.3*t*t*t*t:.3*exp(-(t-1.)*3.));}return s/P;}
float peb(vec2 u,float P,float seed,float dens){vec2 p=u*P,i=floor(p),f=fract(p);float s=0.;for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){vec2 g=vec2(x,y),c=mod(i+g,P);float q=h1(c+seed+5.);if(q>dens)continue;vec2 o=g+.25+.5*h2(c+seed)-f;float a=q*40.;o=mat2(cos(a),sin(a),-sin(a),cos(a))*o;o.x*=1.+.7*fract(q*17.);float R=.12+.2*fract(q*53.);s=max(s,R*sqrt(max(0.,1.-dot(o,o)/(R*R))));}return s/P;}
vec2 H(vec2 u){float w=n(u*3.,3.);vec2 wu=u+.02*vec2(n(u*9.,9.)-.5,n(u*9.+4.,9.)-.5);
 if(kind<.5){float r=fb(u,5.,7);float rr=1.-abs(2.*fb(u+.31,4.,6)-1.);return vec2((r*.7+rr*.3)*.22,fb(u+.77,3.,4));}                                   // kaba kaya
 if(kind<1.5){float h=fb(u,8.,6)*.05+pit(u,5.,1.,.8)*.6+pit(u,13.,2.,.75)*.7+pit(u,34.,3.,.7)*.8+pit(u,80.,4.,.6)*.7+peb(u,22.,5.,.22)*.5+peb(u,60.,6.,.3)*.6;return vec2(h,fb(u+.4,5.,5));} // regolit
 if(kind<2.5){vec3 a=vo(wu+.018*(fb(u,20.,3)-.5),6.,1.),b=vo(wu,19.,7.);float c=smoothstep(0.,.07,a.y),d=smoothstep(0.,.12,b.y);float t=step(.55,a.z);return vec2(.035*c+.018*a.z*c+.007*mix(1.,d,t)+fb(u,14.,6)*.03,mix(a.z*.55+.45*b.z*t+.2*(1.-t),0.,1.-c*mix(1.,d,t*.7)));} // çatlak levhalar
 if(kind<3.5){float q=u.y*22.+2.2*(n(u*4.,4.)-.5)*2.+.5*(n(u*13.,13.)-.5),f=fract(q),r=f<.68?f/.68:(1.-f)/.32;r=r*r*(3.-2.*r);float am=.45+.8*n(u*5.+.5,5.);return vec2(r*.010*am+fb(u,24.,5)*.010+peb(u,38.,2.,.05)*.5,fb(u+.2,4.,5));}      // rüzgâr dalgacıkları
 float c=fb(u,7.,6),b=fb(vec2(u.x,u.y),40.,3);return vec2(c*.09+b*.03+peb(u,26.,2.,.08)*.6,fb(u+.6,4.,6));}                                             // çayır/toprak
void main(){float e=1./512.;vec2 a=H(vUv);float x=H(vUv+vec2(e,0)).x-H(vUv-vec2(e,0)).x,y=H(vUv+vec2(0,e)).x-H(vUv-vec2(0,e)).x;gl_FragColor=vec4(a.x,x/(2.*e),y/(2.*e),a.y);}
`;
// Gölge/AO geçişi: her düzey için yükseklik dokusunda güneşe doğru yürür
export const HORIZON_FS = /* glsl */`
precision highp float;uniform int uL;uniform ivec2 uO;uniform vec3 uSun;uniform float uPen;
int pick(vec2 p,int mn){float d=max(abs(p.x-uCtr.x),abs(p.y-uCtr.y));int l=0;float s=S0;for(int i=0;i<LV-1;i++){if(l>=mn&&l>=uMinL&&d<(float(TEX)*.5-7.)*s)break;l++;s*=2.;}return l;}
float bil(vec2 p,int mn){int l=pick(p,mn);p/=lvS(l);vec2 b=floor(p),f=p-b;ivec2 i=ivec2(b);return mix(mix(hTex(l,i),hTex(l,i+ivec2(1,0)),f.x),mix(hTex(l,i+ivec2(0,1)),hTex(l,i+1),f.x),f.y);}
void main(){ivec2 t=ivec2(gl_FragCoord.xy),i=uO+((t-uO)%TEX+TEX)%TEX;float s=lvS(uL),h=hTex(uL,i);vec2 p=vec2(i)*s;
 float sh=1.,c=length(uSun.xz),tn=uSun.y/max(c,.02);vec2 d=c>.001?uSun.xz/c:vec2(1,0);
 if(tn<9.){float r=s*1.2,o=h+s*.03;for(int j=0;j<SSTEP;j++){vec2 q=p+d*r;if(length(q-uCtr)>10500.)break;float g=bil(q,uL+int(clamp(log2(r/(s*7.)),0.,3.)));sh=min(sh,.5+(o+tn*r-g)/(r*uPen*2.+s*.08));if(sh<=0.)break;r=r*SGROW+s*.5;}}
 float ao=0.;for(int a=0;a<6;a++){float an=float(a)*1.0472+.4;vec2 e=vec2(cos(an),sin(an));float m=0.;float r=1.5;for(int j=0;j<5;j++){vec2 q=p+e*r*s;float g=hTex(pick(q,uL),ivec2(floor(q/lvS(pick(q,uL))+.5)));m=max(m,(g-h)/(r*s));r*=2.1;}ao+=m/sqrt(1.+m*m);}
 float cv=(hTex(uL,i+ivec2(3,0))+hTex(uL,i-ivec2(3,0))+hTex(uL,i+ivec2(0,3))+hTex(uL,i-ivec2(0,3))-4.*h)/(s*12.);
 gl_FragColor=vec4(smoothstep(0.,1.,clamp(sh,0.,1.)),1.-ao/6.,clamp(.5+cv,0.,1.),1.);}
`;
// Zemin malzemeleri. Girdiler: p (dünya, y eğriliksiz), Ng, slope, S (yüzey), Q; det() örnekleri. Çıktı: alb, gr (dünya eğimi), ro, sp, em
export const MATERIAL = {
  cratered: { kind: 1, pen: '.012', glsl: `
   vec4 a=D1(1.9),b=D1(13.),c=D1(97.),d=D0(730.),e=D0(210.);
   alb=mix(uP0,uP1,.42+.9*(d.a-.25)+.5*(e.a-.35));alb*=.86+.34*b.a+.15*(a.a-.4);
   alb=mix(alb,uP2*1.12,clamp(S.z*.55,0.,.7)*(.6+.8*e.a));alb=mix(alb,uP2*.95,smoothstep(.12,.45,slope)*.5);
   gr=G(a)*.55+G(b)*.62+G(c)*.7+G(d)*.16*(1.-S.w)+G(e)*.25;ro=1.;sp=0.;` },
  volcanic: { kind: 2, pen: '.06', glsl: `
   vec4 a=D1(4.6),b=D1(31.),r=D0(2.3),c=D0(210.),e=D0(17.);
   float ck=smoothstep(.02,.12,a.a);alb=mix(uP0*1.2,uP1,.25+.5*a.a+.35*(b.a-.3)+.5*(c.a-.35));alb*=.55+.6*ck;alb=mix(alb,uP2*.75,smoothstep(.45,.75,e.a)*.35*(1.-smoothstep(.2,.5,slope)));alb*=.8+1.4*(r.r-.05);
   alb=mix(alb,uP0*.9,S.w*.6);gr=G(a)*1.1+G(b)*.55*fadeN+G(r)*.4+G(c)*.3;ro=.62;sp=.05;` },
  terran: { kind: 4, pen: '.03', glsl: `
   vec4 a=D1(2.2),b=D1(17.),c=D0(160.),d=D0(1300.),r=D0(9.);
   float n=c.a+.5*b.a+.4*d.a,hh=p.y+90.*(d.a-.4)+60.*(c.a-.4);
   vec3 gs=mix(vec3(.034,.066,.012),vec3(.105,.115,.035),smoothstep(.45,.95,n+.25*a.a));vec4 q=D1(.55);float nr=1.-smoothstep(8.,40.,dist);gs*=(.62+.75*a.a+.3*(b.a-.4))*mix(1.,.45+q.a*.8+q.r*3.,nr);
   vec3 fl=mix(vec3(.018,.04,.014),vec3(.035,.062,.02),b.a);float far=smoothstep(250.,1100.,dist);
   gs=mix(gs,fl,S.z*mix(.35,.92,far)*(1.-smoothstep(330.,430.,hh)));
   vec3 al=mix(gs,vec3(.13,.115,.062),smoothstep(230.,460.,hh));
   vec3 rk=mix(vec3(.13,.125,.12),vec3(.3,.28,.25),clamp(c.a*.7+r.a*.6-.15,0.,1.))*(.75+.8*(r.r-.02));rk*=.86+.28*strata(p,.045,.8);
   float rs=smoothstep(.17,.3,slope+.16*(r.a-.42)+.1*(c.a-.4)+.05*S.w);alb=mix(al,rk,rs);
   float sn=smoothstep(420.,610.,hh+120.*Ng.z)*(1.-smoothstep(.34,.56,slope-.25*(c.a-.42)-smoothstep(600.,1100.,hh)*.16));sn=smoothstep(.25,.6,sn+.35*(r.a-.4)*step(.02,sn));
   float sh=p.y-uLiq;vec3 sd=vec3(.36,.29,.19)*(.8+.4*a.a);float be=(1.-smoothstep(1.,2.7,sh+1.6*(b.a-.45)))*(1.-rs);alb=mix(alb,sd,be);float wet=1.-smoothstep(.1,.7,sh);alb*=1.-.55*wet;
   gr=(G(a)*.75+G(b)*.5)*(1.-be*.8)+G(r)*.55*rs+G(c)*mix(.18,.55,max(rs,S.w))+G(d)*.35*S.w;gr*=1.-.72*sn;alb=mix(alb,vec3(.8,.86,.93),sn);ro=mix(.95,.6,max(sn,wet));sp=mix(.02,.04,wet);if(wet>.0)ro=mix(ro,.25,wet);spk=sn;tr=(1.-rs)*(1.-sn)*(1.-be);` },
  desert: { kind: 3, pen: '.04', glsl: `
   vec4 a=D1(2.6),b=D0(3.4),c=D0(23.),d=D0(300.),e=D0(1500.),f=D1(19.);
   float dn=S.z,cl=max(smoothstep(.2,.42,slope),S.w*.55*smoothstep(.05,.2,slope));
   vec3 dirt=mix(uP1*.78,uP2,.25+.75*d.a+.35*(c.a-.45));dirt*=.72+.5*b.a;dirt=mix(dirt,uP0*1.3,smoothstep(.52,.8,c.a+.3*(e.a-.4))*.55*(1.-dn));
   vec3 sand=mix(uP1*.95,uP2*.95,.35+.5*a.a+3.*a.r*.5);alb=mix(dirt,sand,dn);
   float st=strata(p,.05,1.),s2=strata(p,.21,.6);vec3 rk=mix(uP0*1.5,uP2*.95,.15+.75*st*(.6+.4*s2));rk*=.75+.5*c.a;alb=mix(alb,rk,cl);alb=mix(vec3(dot(alb,vec3(.3,.6,.1))),alb,.82)*.8;
   gr=(G(a)*(.25+1.1*dn)+G(f)*.35*dn+G(b)*.62*(1.-dn)+G(c)*.42*(1.-dn)+G(d)*.35*(1.-dn)+G(e)*.18)*(1.-.5*cl);ro=.95;sp=.02;` },
  sulfur: { kind: 1, pen: '.012', glsl: `
   vec4 a=D1(2.4),b=D0(11.),c=D0(120.),d=D0(1100.),e=D0(430.);
   float n=d.a*.9+.5*c.a+.25*(b.a-.4);
   vec3 y=mix(vec3(.62,.42,.045),vec3(.82,.76,.4),smoothstep(.42,.78,n));y=mix(y,vec3(.36,.12,.03),smoothstep(.55,.72,e.a+.25*(c.a-.4))*.8);y=mix(y,vec3(.34,.36,.1),smoothstep(.5,.3,d.a+.3*(e.a-.4))*.5);
   y=mix(y,vec3(.86,.85,.78),smoothstep(.62,.78,c.a+.35*(d.a-.4))*.5);y*=.72+.55*b.a;
   float dk=clamp(S.z,0.,1.);y=mix(y,vec3(.035,.022,.014)*(1.+2.*b.a),smoothstep(.45,.95,dk+.35*(c.a-.42)));y=mix(y,vec3(.42,.09,.02),smoothstep(.12,.42,dk+.3*(c.a-.4))*(1.-smoothstep(.45,.75,dk))*.75);
   vec3 rk=mix(vec3(.2,.13,.06),vec3(.6,.48,.24),c.a)*(.7+.7*b.a)*(.8+.3*strata(p,.03,1.));alb=mix(y,rk,max(smoothstep(.12,.35,slope),S.w*.45));
   gr=G(a)*.5+G(b)*.5+G(c)*.42+G(e)*.3*S.w;alb*=vec3(.6,.52,.36);ro=.85;sp=.03;lavaGlow(p.y-uLiq,b,em);` },
  ice: { kind: 2, pen: '.012', glsl: `
   vec4 a=D1(5.2),b=D1(47.),r=D0(1.7),c=D0(140.),d=D0(1200.),e=D0(15.);float ck=1.-smoothstep(.02,.16,a.a);
#if defined(EUROPA)
   vec3 w=mix(vec3(.62,.74,.82),vec3(.88,.9,.9),smoothstep(.3,.6,c.a+.3*(e.a-.4)));vec3 rst=vec3(.4,.19,.09);
   float st=clamp(S.z,0.,1.);alb=mix(w,rst*(.7+.8*e.a),smoothstep(.18,.85,st*(.5+c.a))*.85);alb=mix(alb,rst*1.2,S.w*.42*smoothstep(.3,.55,e.a));alb=mix(alb,rst,(1.-smoothstep(.01,.07,b.a))*.55*fadeN);
   alb=mix(alb,vec3(.3,.52,.66),ck*.45);alb*=.8+.4*e.a;alb=mix(alb,vec3(.42,.62,.76),smoothstep(.2,.5,slope)*.55);
   float gl=smoothstep(.48,.3,e.a+.25*(c.a-.4));gr=G(a)*.5+G(b)*.4*fadeN+G(r)*.22*(1.-gl)+G(c)*.28+G(e)*.2;ro=mix(.6,.16,gl);sp=.045;spk=.6*(1.-gl);alb*=.58;
#elif defined(PLUTO)
   vec3 n2=mix(vec3(.78,.66,.52),vec3(.94,.89,.8),smoothstep(.25,.6,c.a+.4*(d.a-.4)));n2=mix(n2,vec3(.4,.2,.11),S.z*.6);n2*=.86+.3*e.a;
   vec3 wi=mix(vec3(.42,.36,.33),vec3(.75,.72,.7),.4*c.a+.8*e.a);wi=mix(wi,vec3(.17,.055,.03),smoothstep(.42,.62,d.a+.4*(c.a-.4))*.8*smoothstep(.45,.1,slope));wi=mix(wi,vec3(.92,.88,.82),smoothstep(420.,640.,p.y+200.*(c.a-.4))*smoothstep(.5,.2,slope));alb=mix(n2,wi,S.w);
   gr=(G(e)*.32+G(c)*.2)*(1.-S.w*.2)+G(r)*.24+G(c)*.5*S.w+G(e)*.4*S.w;ro=mix(.5,.7,S.w);sp=.045;spk=.35*(1.-S.w);alb*=.72;
#else
   vec3 w=mix(vec3(.74,.84,.9),vec3(.94,.97,.98),.5+c.a*.6);float bl=clamp(S.z,0.,1.);alb=mix(w,vec3(.2,.5,.66),smoothstep(.25,.9,bl)*.75);alb=mix(alb,vec3(.25,.55,.7),smoothstep(.22,.5,slope)*.75);alb=mix(alb,vec3(.5,.74,.84),(1.-smoothstep(.01,.06,b.a))*.6*fadeN);alb*=.9+.2*e.a;
   gr=G(e)*.24+G(r)*.2+G(c)*.24+G(b)*.22*fadeN+G(a)*.45*smoothstep(.2,.45,slope);ro=mix(.55,.22,smoothstep(.2,.5,slope));sp=.045;spk=.8;alb*=.56;
#endif
   ` },
  dunes: { kind: 3, pen: '.08', glsl: `
   vec4 a=D1(2.9),b=D0(3.1),c=D0(26.),d=D0(260.),f=D1(21.);float dn=clamp(S.z*1.3,0.,1.),cl=smoothstep(.2,.42,slope)*S.w;
   vec3 flr=mix(uP1*.85,uP2,.2+.7*d.a+.4*(c.a-.45))*(.75+.45*b.a);vec3 sand=mix(uP0*.85,uP1*.7,.35+.5*a.a);alb=mix(flr,sand,dn);alb=mix(alb,mix(uP0,uP2*1.1,strata(p,.05,1.)),cl);alb=mix(vec3(dot(alb,vec3(.3,.6,.1))),alb,.72)*1.05;
   float sh=p.y-uLiq,wet=1.-smoothstep(.2,1.9,sh+1.2*(c.a-.45));alb*=1.-.62*wet;
   gr=G(a)*(.25+.95*dn)+G(f)*.4*dn+G(b)*.5*(1.-dn)*(1.-.7*wet)+G(c)*.35+G(d)*.3*S.w;ro=mix(.9,.22,wet);sp=mix(.02,.05,wet);` },
  lava: { kind: 2, pen: '.02', glsl: `
   vec4 a=D1(6.4),b=D1(52.),r=D0(1.6),c=D0(130.),e=D0(12.);float hl=p.y-uLiq;
   alb=mix(uP0,uP1,.2+.8*a.a+.4*(e.a-.4));alb=mix(alb,uP2,smoothstep(.5,.75,c.a+.4*(e.a-.4))*.45);alb*=.65+.7*e.a;alb=mix(alb,uP2*.8,S.w*.3);
   float ck=1.-smoothstep(.0,.13,a.a),cb=1.-smoothstep(.0,.05,b.a),hot=smoothstep(.44,.66,c.a+.3*(e.a-.45)+.34*exp(-max(hl,0.)*.12))*(1.-S.z)*(1.-smoothstep(.25,.5,slope));
   float pu=.75+.25*sin(uTime*.5+c.a*40.);em+=(vec3(9.,1.5,.12)*ck*ck*ck+vec3(1.1,.09,.0)*ck)*hot*pu*fadeN;em+=vec3(5.5,.75,.05)*cb*cb*hot*pu;
   gr=G(a)*.9+G(b)*.4*fadeN+G(r)*.4+G(c)*.45+G(e)*.5;ro=.5;sp=.05;lavaGlow(hl,e,em);` },
  alien: { kind: 4, pen: '.04', glsl: `
   vec4 a=D1(2.3),b=D1(19.),c=D0(170.),d=D0(1200.),r=D0(8.);
   float n=c.a+.4*b.a;vec3 gs=mix(vec3(.045,.016,.05),vec3(.16,.045,.09),smoothstep(.4,.85,n));gs=mix(gs,vec3(.02,.028,.05),smoothstep(.5,.62,d.a)*.7);vec4 q=D1(.6);gs*=(.6+.8*a.a)*mix(1.,.45+q.a*.8+q.r*3.,1.-smoothstep(8.,40.,dist));
   vec3 so=mix(vec3(.16,.1,.1),vec3(.33,.22,.2),b.a)*(.75+.4*a.a);alb=mix(so,gs,clamp(S.z*1.3*(.4+1.2*b.a),0.,1.));
   vec3 rk=mix(uP0*1.1,uP2*.62,.15+.65*strata(p,.055,1.)*(.5+c.a))*(.7+.7*r.a);float rs=smoothstep(.16,.32,slope+.14*(r.a-.42));alb=mix(alb,rk,rs);
   float sn=smoothstep(520.,700.,p.y+160.*(c.a-.4))*(1.-smoothstep(.3,.5,slope));alb=mix(alb,vec3(.7,.66,.72),sn);
   float sh=p.y-uLiq,be=(1.-smoothstep(1.,3.2,sh+1.6*(b.a-.45)))*(1.-rs);alb=mix(alb,vec3(.13,.085,.085)*(.8+.4*a.a),be);float wet=1.-smoothstep(.1,.9,sh);alb*=1.-.55*wet;
   gr=(G(a)*.75+G(b)*.45)*(1.-be*.7)+G(r)*.55*rs+G(c)*.4*S.w;ro=mix(.9,.2,wet);sp=mix(.02,.04,wet);` },
};
