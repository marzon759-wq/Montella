// Ortak GLSL parçaları. Her shader'da `${NOISE}` gibi gömülür (tekrar yazma).
export const NOISE = /* glsl */`
float hash11(float p){p=fract(p*.1031);p*=p+33.33;p*=p+p;return fract(p);}
float hash12(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
float hash13(vec3 p){p=fract(p*.1031);p+=dot(p,p.zyx+31.32);return fract((p.x+p.y)*p.z);}
vec2 hash22(vec2 p){vec3 q=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));q+=dot(q,q.yzx+33.33);return fract((q.xx+q.yz)*q.zy);}
vec3 hash33(vec3 p){p=fract(p*vec3(.1031,.1030,.0973));p+=dot(p,p.yxz+33.33);return fract((p.xxy+p.yxx)*p.zyx);}
float vnoise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash12(i),hash12(i+vec2(1,0)),f.x),mix(hash12(i+vec2(0,1)),hash12(i+vec2(1,1)),f.x),f.y);}
float vnoise(vec3 p){vec3 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
 return mix(mix(mix(hash13(i),hash13(i+vec3(1,0,0)),f.x),mix(hash13(i+vec3(0,1,0)),hash13(i+vec3(1,1,0)),f.x),f.y),
 mix(mix(hash13(i+vec3(0,0,1)),hash13(i+vec3(1,0,1)),f.x),mix(hash13(i+vec3(0,1,1)),hash13(i+vec3(1,1,1)),f.x),f.y),f.z);}
const mat2 ROT2=mat2(.8,.6,-.6,.8);
const mat3 ROT3=mat3(0.,.8,.6,-.8,.36,-.48,-.6,-.48,.64);
float fbm(vec2 p,int o){float a=.5,s=0.;for(int i=0;i<8;i++){if(i>=o)break;s+=a*vnoise(p);p=ROT2*p*2.03;a*=.5;}return s;}
float fbm(vec3 p,int o){float a=.5,s=0.;for(int i=0;i<8;i++){if(i>=o)break;s+=a*vnoise(p);p=ROT3*p*2.03;a*=.5;}return s;}
`;
// Yüzey modunda ortak ortam. Uniform nesneleri env.u içinden AYNI referansla paylaşılır.
export const ENV = /* glsl */`
uniform vec3 uSunDir,uSunColor,uAmbient,uFogColor;uniform float uFogDensity,uTime,uFlash,uDust,uNight;uniform vec3 uMist;
vec3 applyFog(vec3 col,vec3 wp,vec3 cam){
 vec3 v=wp-cam;float d=length(v);v/=max(d,1e-3);
 float dens=uFogDensity*(1.+uDust*14.);
 float h=clamp(exp(-max(cam.y+v.y*d*.5,0.)*.0016),.12,1.);
 float f=1.-exp(-d*dens*h);
 float s=pow(max(dot(v,uSunDir),0.),8.);
 vec3 fc=uFogColor*(1.-uNight*.94)*mix(vec3(1.),max(uSunColor*.35+.4,vec3(1.)),s*.8)+uFlash*uFogColor*1.5;
 col=mix(col,fc,f);
 if(uMist.x>.001){float n=.5+.5*sin(wp.x*.011+uTime*.05+2.*sin(wp.z*.017-uTime*.03))*sin(wp.z*.013+uTime*.04+1.6*sin(wp.x*.009));
  float m=uMist.x*exp(-max(wp.y-uMist.z,0.)/uMist.y)*smoothstep(12.,260.,d)*(.35+.65*n);
  vec3 mc=(uFogColor*(1.-uNight*.94)*.75+uAmbient*.35+uSunColor*(.05+.3*s))*1.05;col=mix(col,mc,clamp(m,0.,.92));}
 return col;}
`;
