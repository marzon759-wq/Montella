import { NOISE } from '../core/glsl.js';
import { ATMO_GLSL } from './sky-atmo.js';
import { EQUIRECT } from './sky-bodies.js';
const FOG = `uniform vec3 uFogColor,uSunDir,uSunColor;uniform float uFlash,uNight,uTime,uDust;
 vec3 fogAt(vec3 v){float s=pow(max(dot(v,uSunDir),0.),8.);return uFogColor*(1.-uNight*.94)*mix(vec3(1.),max(uSunColor*.35+.4,vec3(min(uDust*3.,1.)*1.15)),s*.8)+uFlash*uFogColor*1.5;}`;
// Tam ekran üçgen: yön, izdüşüm matrisinden; derinlik en uzakta (arazi arkasında kalan pikseller hiç çizilmez)
export const SKY_VS = `varying vec3 vD;void main(){gl_Position=vec4(position.xy,1.,1.);vD=vec3(position.xy/vec2(projectionMatrix[0][0],projectionMatrix[1][1]),-1.)*mat3(viewMatrix);}`;
export const LUT_FS = `varying vec2 vUv;uniform float uSunY;${ATMO_GLSL}
 void main(){float az=vUv.x*vUv.x*3.14159265,el=vUv.y*vUv.y*1.5707963;float c=cos(el);float sh=sqrt(max(1.-uSunY*uSunY,0.));
 gl_FragColor=vec4(max(scatter(vec3(c*cos(az),sin(el),c*sin(az)),vec3(sh,uSunY,0.)),0.),1.);}`;
const LUTS = `uniform sampler2D tLut;uniform vec2 uSunH;
 vec3 lut(vec3 d){float el=asin(clamp(d.y,0.,1.));vec2 h=d.xz/max(length(d.xz),1e-4);float az=acos(clamp(dot(h,uSunH),-1.,1.));
 return texture2D(tLut,clamp(vec2(sqrt(az/3.14159265),sqrt(el/1.5707963)),vec2(.006),vec2(.994))).rgb;}`;
export const DOME_FS = `varying vec3 vD;${FOG}${NOISE}
 uniform vec3 uSun,uDisc,uTop,uHor,uDustCol,uAur,uAir;uniform float uSunA,uStarVis,uDay,uHeat,uPx,uLay;uniform mat3 uStarM;uniform sampler2D tMilky;uniform highp sampler3D tNoise;
 #ifdef LUT
 ${LUTS}
 #endif
 float n3(vec3 p){return textureLod(tNoise,p,0.).r;}
 vec3 sunDisc(vec3 d,float a){float r=a/uSunA;float e=uPx/uSunA;float k=1.-smoothstep(1.-min(e,.9),1.+min(e,.9)*.5,r);if(k<=0.)return vec3(0.);
  float mu=sqrt(max(1.-r*r,0.));
  #ifdef BIGSUN
   vec3 R=normalize(cross(uSun,vec3(0.,1.,.01))),U=cross(R,uSun);vec3 p=vec3(dot(d,R),dot(d,U),0.)/uSunA;p.z=mu;
   float g=fbm(p*5.+vec3(uTime*.012,0.,uTime*.01),5),g2=fbm(p*17.+g*2.+uTime*.02,4);
   float w=fbm(p*2.1+vec3(4.3,1.7,uTime*.004),4);float sp=smoothstep(.575,.66,w),pen=smoothstep(.54,.60,w);
   vec3 c=uDisc*(.50+.55*g+.55*g2)*(.30+.70*pow(mu,.6))*vec3(1.,mix(.72,1.,mu),mix(.55,1.,mu));
   c*=1.-pen*.45-sp*.45;c+=uDisc*smoothstep(.62,.8,g2)*smoothstep(.5,.62,w)*.6*vec3(1.,1.1,1.2);return c*k;
  #else
   return uDisc*(.55+.45*mu)*k;
  #endif
 }
 void main(){vec3 d=normalize(vD);float y=max(d.y,0.);float a=2.*asin(clamp(length(d-uSun)*.5,0.,1.));vec3 col=vec3(0.);vec3 fc=fogAt(d);
  vec3 q=uStarM*d;vec2 muv=vec2(atan(q.z,q.x)/6.2831853+.5,asin(clamp(q.y,-1.,1.))/3.1415927+.5);vec3 mw=textureLod(tMilky,muv,0.).rgb;mw*=mw*uStarVis;
  float ext=1.;
 #ifdef LUT
  col=lut(d);col+=uAir*(1.+2.2*exp(-y*7.));ext=exp(-.16/(y+.06));
  col+=uAur*(.10*exp(-a*7.)+.55*exp(-a*26.));
  
  #ifdef BIGSUN
  float in1=1.-smoothstep(uSunA-uPx,uSunA+uPx,a);col=mix(col,col*.35,in1);
  #endif
  if(uSunA>0.)col+=sunDisc(d,a);col+=mw*ext;
  float hb=exp(-y*46.);col=mix(col,fc,hb*.80);
 #endif
 #ifdef THICK
  float t=uTime*.0028*uHeat;vec2 u=d.xz/(d.y+.30);float s=dot(d,uSun);
  float w=n3(vec3(u*.13+t*.5,t*.9)),w2=n3(vec3(u*.31+vec2(w*.35,-w*.28)+t*.7,t*1.7+.4));
  float b=n3(vec3(u*.72+vec2(w2*.32,w*.4)+t,t*2.6)),b2=n3(vec3(u*1.9+w2*.45+t*1.6,t*3.4));
  float n=w*.42+w2*.30+b*.19+b2*.09;float fade=smoothstep(.03,.42,y);n=mix(.5,n,fade);
  float k=clamp((n-.5)*2.4*uHeat+.5,0.,1.);k=k*k*(3.-2.*k);
  vec3 lo=uTop*vec3(.34,.27,.24),mi=uTop,hi=mix(uTop,uHor,.75)*1.25;
  vec3 deck=k<.5?mix(lo,mi,k*2.):mix(mi,hi,k*2.-1.);
  float glow=pow(max(s,0.),5.)*.75+pow(max(s,0.),40.)*.55;deck*=(.72+glow*uHor/max(uHor.r,.01)*1.25);
  col=mix(uHor*(.62+.5*pow(max(s*.5+.5,0.),3.)),deck,smoothstep(0.,.55,y));
  float str=n3(vec3(d.xz*.4+t,y*5.-t));col*=1.+(str-.5)*.35*(1.-fade)*smoothstep(0.,.05,y);
  col*=uDay;col+=uAir;
  col+=uFlash*uHor*(1.2+3.*smoothstep(.5,.85,w2))*(.35+n);
  if(uSunA>0.)col+=uDisc*(exp(-a*a/(uSunA*uSunA*3.))*.55+.22*exp(-a*9.));
  col=mix(col,fc,exp(-y*15.));
 #endif
 #ifdef THIN
  float sd=dot(d,uSun);float ph=.32+.55*pow(max(sd*.5+.5,0.),3.)+1.7*pow(max(sd,0.),9.);
  float g=exp(-y*7.5)*.8+exp(-y*22.)*.7;vec3 hz=uHor*g;
  float br=n3(vec3(d.xz*.35,y*.6))*.022;float yy=y+br-.011;
  for(int i=0;i<9;i++){float f=float(i);float h=.022+f*.030+.006*sin(f*2.7);float th=.0032+f*.0011;hz+=uHor*exp(-pow((yy-h)/th,2.))*uLay*(.62-.055*f)*(.35+1.1*n3(vec3(d.xz*.6+f*.37,f*.21)));}
  col=(uTop+hz*ph*2.1)*uDay+uAir;col+=uAur*(.05*exp(-a*3.2)+.22*exp(-a*13.));col+=mw*(1.-min(g*.6,.8));
  if(uSunA>0.)col+=sunDisc(d,a);
  col=mix(col,fc,exp(-y*60.)*.6);
 #endif
 #ifdef VACUUM
  col=mw+uAir;col+=uAur*(.012*exp(-a*3.5)+.09*exp(-a*18.)+.5*exp(-a*70.));if(uSunA>0.)col+=sunDisc(d,a);
  col+=fc*exp(-y*13.)*.8*uHeat;
 #endif
  float D=clamp(uDust,0.,1.);if(D>.001){float n=n3(vec3(d.xz/(d.y+.35)*.22+uTime*.004,uTime*.006));float up=mix(1.,.72,y);
   vec3 dc=fc*(.78+.44*n)*up+uDisc*.010*exp(-a*7.)*(1.-D*.7);col=mix(col,dc,1.-exp(-D*3.2*(1.+1.6*exp(-y*5.))));}
  gl_FragColor=vec4(min(col,vec3(90.)),1.);}`;
export const CLOUD_FS = `varying vec3 vD;${FOG}${NOISE}${LUTS}
 uniform vec3 uL,uLCol,uZen,uHaz,uCirCol;uniform vec4 uCov;uniform vec2 uOff;uniform highp sampler3D tNoise;uniform float uG;
 float n3(vec3 p,float l){return textureLod(tNoise,p,l).r;}
 const float H0=1.35,H1=3.4;
 float dens(vec3 p,float l,float fine){float f=(p.y-H0)/(H1-H0);if(f<0.||f>1.)return 0.;vec2 x=p.xz+uOff;
  float c=n3(vec3(x*.022,.37),0.);c=mix(c,n3(vec3(x.yx*.060,.71),0.),.38);float cv=smoothstep(1.-uCov.x-.14,1.-uCov.x+.20,c);if(cv<.01)return 0.;
  float b=n3(vec3(x.x*.15,p.y*.18,x.y*.15),l);
  float sh=smoothstep(0.,.07,f)*(1.-smoothstep(.18+.62*cv,.40+.62*cv,f));
  float d=b*.75+.35*cv+sh*.35-.82;d=min(d,sh*.6);if(d<=0.)return 0.;
  if(fine>.5){float e=n3(vec3(x.x*.63+.3,p.y*.66,x.y*.63),l);float e2=n3(vec3(x.x*1.9,p.y*1.9-uTime*.0012,x.y*1.9),l);d-=((1.-e)*.27+(1.-e2)*.13)*(1.-min(d*1.4,.75));}
  return max(d,0.)*smoothstep(0.,.05,sh);}
 float shell(float y,float h){const float R=900.;return -R*y+sqrt(R*R*y*y+2.*R*h+h*h);}
 float hgf(float g,float m){float k=1.+g*g-2.*g*m;return (1.-g*g)/(k*sqrt(k));}
 void main(){vec3 d=normalize(vD);if(d.y<.004)discard;float m=dot(d,uL);vec3 acc=vec3(0.);float tr=1.;float clear=(1.-min(uDust*1.4,1.));if(clear<.01)discard;
  vec3 back=lut(d)+uHaz;
 #ifdef CUMULUS
  float ta=shell(d.y,H0),tb=min(shell(d.y,H1),ta+4.5);float far=exp(-ta/42.);
  if(far>.03){float j=fract(52.9829189*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))));float st=(tb-ta)/float(STEPS);float l=clamp(log2(max(ta*.055*uG,1.)),0.,4.);
   float ph=mix(hgf(.55,m)*.50+hgf(-.15,m)*.45,min(hgf(.87,m),16.)*.30,.38);vec3 S=vec3(0.);float tw=0.,ws=0.;
   // kaba adımla ara; buluta değince geri çekilip dörtte bir adımla ince yürü
   float t=ta+st*(.2+.12*j),fs=max(st*.36,.07);int fine=0;
   for(int i=0;i<STEPS+MORE;i++){if(tr<.02||t>tb)break;vec3 p=d*t;p.y=length(p+vec3(0.,900.,0.))-900.;
    if(fine<=0){if(dens(p,l,0.)>0.){fine=6;t=max(t-st+fs*(.1+.9*j),ta);}else t+=st;continue;}
    float de=dens(p,l,1.);if(de>.001){fine=6;float f=(p.y-H0)/(H1-H0);
     float o=dens(p+uL*.20,l,1.)*.30+dens(p+uL*.62,l+1.,0.)*.55;
     #if STEPS>12
     o+=dens(p+uL*1.4,l+2.,0.)*.8;
     #endif
     float od=o*uCov.y;float beer=max(exp(-od),exp(-od*.20)*.24);float pow1=1.-.66*exp(-de*9.);
     vec3 sc=uLCol*beer*ph*pow1*1.25+uZen*(.26+.80*f)+uHaz*.4;sc+=uFlash*vec3(.75,.85,1.2)*(.4+3.*smoothstep(.5,.8,n3(vec3(p.xz*.03,.13),0.)));
     float dt=exp(-de*fs*uCov.z);acc+=tr*(1.-dt)*sc;tw+=tr*(1.-dt)*t;ws+=tr*(1.-dt);tr*=dt;}else fine--;
    t+=fs;}
   if(ws>0.){float T=exp(-pow(tw/ws/30.,1.25));float al=(1.-tr);acc=mix(back*al,acc,T);float k=far*clear;k=smoothstep(.03,.12,k)*clear;acc*=k;tr=1.-al*k;}}
 #endif
  {float t=shell(d.y,8.5);vec2 x=(d.xz*t+uOff*1.6);vec2 w=vec2(n3(vec3(x*.012,.2),0.),n3(vec3(x*.012+.5,.8),0.))-.5;x+=w*13.;vec2 r=mat2(.86,.51,-.51,.86)*x;
   float a=n3(vec3(r.x*.012,r.y*.052,.5),0.)*.55+n3(vec3(r.x*.045,r.y*.21,.1),0.)*.29+n3(vec3(r.x*.17,r.y*.63,.9),0.)*.16;
   float c=n3(vec3(x*.0075,.6),0.);float al=smoothstep(.50,.86,a+(c-.5)*.75+uCov.w-.5)*.62*exp(-t/130.)*clear;
   float ph=.55+min(hgf(.78,m),9.)*.30;vec3 cc=uCirCol*ph+uZen*.7+uHaz;float A=al*tr;acc+=mix(back,cc,exp(-t/110.))*A;tr*=1.-al;}
  gl_FragColor=vec4(acc,1.-tr);}`;
export const MILKY_FS = `varying vec2 vUv;uniform vec3 uTint;uniform float uSeed;${NOISE}
 void main(){${EQUIRECT}
  float lat=p.y;float bulge=exp(-pow(length(vec2(lo-.4,la))/.42,2.));float w=fbm(p*2.6+uSeed,5);float b=exp(-pow((lat+(w-.5)*.14)/(.13+.10*bulge),2.));
  float st=fbm(p*9.+w,6),fi=fbm(p*30.,4);float dust=smoothstep(.40,.66,fbm(p*vec3(5.,8.,5.)+w*1.4+uSeed*2.,6))*exp(-pow((lat+.012+(w-.5)*.10)/.085,2.));
  vec3 c=mix(vec3(.42,.52,.80),vec3(.90,.74,.60),clamp(bulge*1.2+.25*st,0.,1.));float I=b*(.22+.34*bulge)*(.35+1.35*st*st+.35*fi)*(1.-.88*dust);
  c=c*I*.62;c+=uTint*(.10*smoothstep(.45,.85,fbm(p*2.2+uSeed*3.,5))+.018);c+=vec3(.75,.22,.30)*smoothstep(.72,.85,fbm(p*11.+3.,4))*b*.22;
  c+=vec3(.8,.85,1.)*step(.9935,hash12(floor(vUv*vec2(1024.,512.))))*.10*(.25+b);gl_FragColor=vec4(sqrt(max(c,0.)),1.);}`;
export const STAR_VS = `attribute vec4 aS;uniform mat3 uM;uniform float uPxs,uTw,uTime,uVis,uAirK;varying vec3 vC;varying float vS;
 void main(){vec3 d=position*uM;vec4 v=vec4(mat3(viewMatrix)*d,1.);gl_Position=projectionMatrix*v;gl_Position.z=gl_Position.w*.9999999;
 float t=aS.y;vec3 c=t<.5?mix(vec3(1.,.62,.36),vec3(1.,.95,.88),t*2.):mix(vec3(1.,.95,.88),vec3(.62,.75,1.),t*2.-1.);
 float y=max(d.y,0.);float tw=1.-uTw*(.5+.5*sin(uTime*(3.+aS.z*5.)+aS.w*40.))*exp(-y*2.);float I=aS.x*tw*uVis*mix(1.,exp(-.13/(y+.05)),uAirK);
 float s=clamp(1.15+sqrt(aS.x)*1.15,1.3,5.5);gl_PointSize=s*uPxs;vS=s;vC=c*I;if(d.y<-.35||I<.002)gl_Position=vec4(2.,2.,2.,1.);}`;
export const STAR_FS = `varying vec3 vC;varying float vS;void main(){vec2 p=gl_PointCoord*2.-1.;float r=dot(p,p);if(r>1.)discard;gl_FragColor=vec4(vC*(exp(-r*4.5)*1.25+(1.-r)*.10),0.);}`;
export const GLARE_VS = `uniform vec3 uSun;uniform float uSize;varying vec2 vP;void main(){vP=position.xy;vec4 v=vec4(mat3(viewMatrix)*uSun,1.);vec4 c=projectionMatrix*v;
 if(v.z>-.05)gl_Position=vec4(2.,2.,2.,1.);else gl_Position=vec4(c.xy/c.w+position.xy*uSize*vec2(projectionMatrix[0][0],projectionMatrix[1][1]),0.,1.);}`;
export const GLARE_FS = `varying vec2 vP;uniform vec3 uCol;uniform float uRay,uIn;void main(){float r=length(vP);if(r>=1.)discard;float e=(1.-r);e*=e;float a=atan(vP.y,vP.x);
 float rays=pow(abs(cos(a*3.+.35)),90.)*.9+pow(abs(cos(a*7.+1.1)),26.)*.22+pow(abs(cos(a*13.+.2)),12.)*.12;
 float g=.045/(r*r*26.+.05)*.42+.05*e;float ry=rays*exp(-r*6.5)*.55*uRay;float halo=smoothstep(.055,0.,abs(r-.62))*.010*uRay;
 vec3 c=uCol*(g*e+ry*e)+halo*vec3(1.,.55,.35)*uCol;gl_FragColor=vec4(c*uIn,0.);}`;
