import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
import { rng, clamp } from '../core/util.js';

// Gökyüzü: samanyolu/bulutsu bir kez küp dokuya pişirilir; yıldızlar Points olarak üstüne çizilir.
// Sahne ekseni: XZ = tutulum düzlemi, +Y = tutulumun kuzeyi. Samanyolu gerçek yönelimindedir.
const DEG = Math.PI / 180, YAW = 0.6;
export function eqToScene(raDeg, decDeg, out = new THREE.Vector3()) {
  const a = raDeg * DEG, d = decDeg * DEG, e = 23.44 * DEG;
  const x = Math.cos(d) * Math.cos(a), y = Math.cos(d) * Math.sin(a), z = Math.sin(d);
  const ye = y * Math.cos(e) + z * Math.sin(e), ze = -y * Math.sin(e) + z * Math.cos(e);
  return out.set(x, ze, -ye).applyAxisAngle(new THREE.Vector3(0, 1, 0), YAW);
}
const GX = eqToScene(266.405, -28.936), GZ = eqToScene(192.859, 27.128), GY = new THREE.Vector3().crossVectors(GZ, GX);
const GAL = new THREE.Matrix3().set(GX.x, GX.y, GX.z, GY.x, GY.y, GY.z, GZ.x, GZ.y, GZ.z);

// Kara cisim rengi (doğrusal, en parlak kanal 1)
export function kelvin(T, out = new THREE.Color()) {
  const t = clamp(T, 1500, 40000) / 100;
  const r = t <= 66 ? 255 : 329.7 * Math.pow(t - 60, -.1332), g = t <= 66 ? 99.47 * Math.log(t) - 161.12 : 288.12 * Math.pow(t - 60, -.0755), b = t >= 66 ? 255 : t <= 19 ? 0 : 138.52 * Math.log(t - 10) - 305.04;
  const f = (v) => Math.pow(clamp(v, 0, 255) / 255, 2.2), R = f(r), G = f(g), B = f(b), m = Math.max(R, G, B);
  return out.setRGB(R / m, G / m, B / m);
}

// Parlak yıldızlar: [sağ açıklık (saat), dik açıklık (°), kadir, sıcaklık K]
const BRIGHT = [6.752, -16.72, -1.46, 9900, 6.399, -52.7, -.72, 7400, 14.66, -60.83, -.27, 5800, 14.261, 19.18, -.05, 4300, 18.616, 38.78, .03, 9600, 5.278, 46, .08, 5000, 5.242, -8.2, .13, 12000, 7.655, 5.22, .34, 6500, 1.629, -57.24, .46, 15000, 5.919, 7.41, .5, 3500, 14.064, -60.37, .61, 25000, 19.846, 8.87, .77, 7700,
  12.443, -63.1, .8, 25000, 4.599, 16.51, .85, 3900, 16.49, -26.43, .96, 3500, 13.42, -11.16, .98, 23000, 7.755, 28.03, 1.14, 4700, 22.961, -29.62, 1.16, 8600, 12.795, -59.69, 1.25, 27000, 20.69, 45.28, 1.25, 8500, 10.139, 11.97, 1.39, 11700, 6.977, -28.97, 1.5, 21000, 12.519, -57.11, 1.63, 3600, 7.577, 31.89, 1.58, 9000, 17.56, -37.1, 1.62, 24000,
  5.418, 6.35, 1.64, 21000, 5.438, 28.61, 1.65, 13000, 9.22, -69.72, 1.67, 9000, 5.604, -1.2, 1.69, 25000, 5.679, -1.94, 1.77, 29000, 5.533, -.3, 2.23, 29000, 5.796, -9.67, 2.09, 26000, 5.586, 9.93, 3.4, 33000, 5.59, -5.4, 3.6, 30000, 12.9, 55.96, 1.77, 9400, 11.062, 61.75, 1.79, 4700, 11.031, 56.38, 2.37, 9400, 11.897, 53.69, 2.44, 9400, 12.257, 57.03, 3.31, 8600, 13.399, 54.93, 2.27, 9000, 13.792, 49.31, 1.86, 15500,
  3.405, 49.86, 1.79, 6300, 7.14, -26.39, 1.84, 6300, 18.403, -34.38, 1.85, 9900, 8.375, -59.51, 1.86, 4500, 17.622, -43, 1.87, 7200, 6.629, 16.4, 1.93, 9200, 20.427, -56.74, 1.94, 18000, 2.53, 89.26, 1.98, 6000, 6.378, -17.96, 1.98, 25000, 9.46, -8.66, 1.98, 4100, 2.12, 23.46, 2, 4500, 0.726, -17.99, 2.02, 4800, 0.14, 29.09, 2.06, 13000, 1.162, 35.62, 2.05, 3800, 2.065, 42.33, 2.17, 4500, 3.136, 40.96, 2.12, 12000,
  0.675, 56.54, 2.24, 4500, 0.153, 59.15, 2.27, 7000, 0.945, 60.72, 2.47, 27000, 1.43, 60.24, 2.68, 8000, 1.907, 63.67, 3.38, 15000, 14.845, 74.16, 2.08, 4000, 17.582, 12.56, 2.07, 8000, 15.578, 26.71, 2.23, 9700, 11.818, 14.57, 2.14, 8500, 16.005, -22.62, 2.32, 27000, 16.091, -19.8, 2.62, 26000, 15.98, -26.11, 2.89, 24000, 16.836, -34.29, 2.29, 4600, 16.864, -38.05, 3, 20000, 16.91, -42.36, 3.62, 6000, 17.202, -43.24, 3.33, 6700, 17.708, -39.03, 2.41, 25000, 17.513, -37.3, 2.69, 22000, 16.35, -25.59, 2.89, 26000, 16.598, -28.22, 2.82, 30000,
  20.37, 40.26, 2.2, 6000, 20.77, 33.97, 2.46, 4700, 19.749, 45.13, 2.87, 10000, 19.512, 27.96, 3.08, 5000, 23.079, 15.21, 2.49, 9800, 23.063, 28.08, 2.42, 3700, 0.22, 15.18, 2.83, 21000, 21.736, 9.87, 2.39, 4400, 18.921, -26.3, 2.02, 19000, 19.044, -29.88, 2.59, 9000, 18.35, -29.83, 2.7, 4200, 18.466, -25.42, 2.81, 4700, 18.096, -30.42, 2.99, 4800, 18.76, -26.99, 3.17, 12000, 12.252, -58.75, 2.8, 22000, 8.158, -47.34, 1.78, 40000, 8.745, -54.71, 1.96, 9000, 9.133, -43.43, 2.21, 4000, 8.06, -40, 2.25, 40000,
  3.791, 24.1, 2.87, 13000, 3.819, 24.05, 3.63, 13000, 3.772, 24.37, 3.88, 13000, 3.748, 24.11, 3.7, 13000, 3.755, 24.47, 4.3, 13000, 3.805, 23.95, 4.18, 13000, 10.333, 19.84, 2.08, 4500, 11.235, 20.52, 2.56, 8200, 22.137, -46.96, 1.74, 13500, 22.711, -46.88, 2.1, 3500, 12.694, -1.45, 2.74, 7000, 15.738, 6.43, 2.65, 4500, 14.75, 27.07, 2.37, 4700, 17.943, 51.49, 2.23, 3900, 17.507, 52.3, 2.79, 5200];

const FACE = `vec3 faceDir(int f,vec2 s){return normalize(f==0?vec3(1.,-s.y,-s.x):f==1?vec3(-1.,-s.y,s.x):f==2?vec3(s.x,1.,s.y):f==3?vec3(s.x,-1.,-s.y):f==4?vec3(s.x,-s.y,1.):vec3(-s.x,-s.y,-1.));}`;
const KIND = { milkyway: 0, rednebula: 1, bluenebula: 2, galcenter: 3, crab: 4 };
const BAKE_FS = /* glsl */`
varying vec2 vUv;uniform int uFace;uniform mat3 uGal;uniform vec3 uA,uB,uC;
${NOISE}${FACE}
float ridge(vec3 p,int o){float a=.5,s=0.,w=1.;for(int i=0;i<8;i++){if(i>=o)break;float n=1.-abs(vnoise(p)*2.-1.);n*=n;s+=a*n*w;w=clamp(n*1.7,0.,1.);p=ROT3*p*2.07;a*=.5;}return s;}
float sq(float x){return x*x;}
// Yerel gökada: g.x merkez yönü, g.z kuzey kutbu
vec3 galaxy(vec3 g,float amt){
 float R=max(length(g.xy),1e-3),cl=g.x/R,l=atan(g.y,g.x),c=cl*.5+.5;
 vec3 wq=vec3(fbm(g*3.1+7.,4),fbm(g*3.1+31.,4),fbm(g*3.1+57.,4))-.5;
 float b=g.z+wq.x*.05;
 float w=mix(.07,.135,c*c);
 float clouds=fbm(g*7.+wq*2.5+11.,6);
 float big=fbm(g*2.6+3.,3);
 float disc=exp(-sq(b/w))*.75+exp(-abs(b)/(w*1.9))*.32;
 disc*=mix(.26,1.,c*c)*(.35+1.5*smoothstep(.3,.72,clouds))*(.55+.9*big);
 float bul=exp(-sq(l/.42)-sq(b/.17))*1.05+exp(-sq(l/.17)-sq(b/.09))*.7;
 float grain=vnoise(g*210.)*vnoise(g*330.);
 vec3 stars=mix(vec3(.62,.74,1.),vec3(1.,.87,.68),clamp(c*c*1.05+bul*.35,0.,1.));
 vec3 col=stars*(disc*.62+bul*.95*(.6+.8*clouds))*(.86+grain*.55);
 // Toz: düzlem boyunca yarık + dik uzanan lifler
 float rift=exp(-sq((b-.012-wq.y*.10)/(w*.42)));
 float fil=ridge(g*vec3(4.5,4.5,8.)+wq*2.2+19.,6);
 float dn=fbm(g*5.2+wq*3.+41.,6);
 float tau=rift*smoothstep(.36,.66,dn+c*.13)*3.4+exp(-sq(b/(w*1.25)))*smoothstep(.40,.95,fil)*4.2*(.35+c);
 tau+=smoothstep(.62,.8,fbm(g*3.4+wq*1.5+77.,5))*exp(-sq(b/.3))*1.6;
 col*=exp(-tau*vec3(.62,.92,1.38));
 // Ha bölgeleri: seyrek, küçük
 float h2=smoothstep(.70,.86,vnoise(g*13.+5.))*exp(-sq(b/.055))*smoothstep(.35,.7,clouds);
 col+=vec3(.75,.12,.16)*h2*.16*exp(-tau*.5);
 return col*.33*amt;}
vec3 smudge(vec3 d,vec3 c,vec3 u,float maj,float mnr,vec3 col){vec3 v=normalize(cross(c,u));u=cross(v,c);vec2 q=vec2(dot(d,u)/maj,dot(d,v)/mnr);if(dot(d,c)<0.)return vec3(0.);float r=length(q);return col*(exp(-r*r*6.)*.5+exp(-r*3.2));}
vec3 magellan(vec3 d,vec3 c,float s,float sd){float k=dot(d,c);if(k<.8)return vec3(0.);vec3 q=(d-c)/s;float r=length(q+(.5-vec3(vnoise(d*22.+sd),vnoise(d*22.+sd+9.),vnoise(d*22.+sd+17.)))*.9);float n=fbm(d*40.+sd,5);
 return vec3(.72,.82,1.)*exp(-r*r*2.4)*(.2+1.6*n*n*1.6)*(.8+.6*vnoise(d*330.))+vec3(1.,.3,.35)*smoothstep(.74,.9,vnoise(d*55.+sd))*exp(-r*r*3.)*.5;}
// Yıldızlararası bulut: aydınlanan kenarlar + koyu toz
vec3 cloud(vec3 d,vec3 c,float wid,vec3 hot,vec3 cold,vec3 lamp){
 float k=dot(d,c);vec3 w=vec3(fbm(d*2.4+3.,5),fbm(d*2.4+23.,5),fbm(d*2.4+43.,5))-.5;
 float m=smoothstep(cos(wid),1.,k+w.x*.34);if(m<=0.)return vec3(0.);
 float n=fbm(d*3.2+w*2.6,7),f=ridge(d*4.+w*2.4+9.,7);
 float gas=smoothstep(.42,.80,n)*m;
 float lamps=exp(-(1.-dot(d,lamp))*26.);
 vec3 col=mix(cold,hot,clamp(lamps*1.4+smoothstep(.55,.85,n)*.35,0.,1.))*gas*(.22+1.2*f*f+lamps*1.9);
 float dk=smoothstep(.50,.74,fbm(d*4.6+w*3.4+71.,6))*m;
 return col*exp(-dk*vec3(2.2,2.8,3.3));}
void main(){vec3 d=faceDir(uFace,vUv*2.-1.),g=uGal*d;vec3 col=vec3(0.);
#if KIND<3
 col=galaxy(g,1.);
 col+=smudge(d,normalize(uA),vec3(.3,.8,.2),.030,.0085,vec3(1.,.9,.78)*.42);
 col+=magellan(d,normalize(uB),.075,3.)*.20;
 col+=magellan(d,normalize(uC),.036,13.)*.15;
#endif
#if KIND==1
 vec3 c1=normalize(vec3(-.45,.28,-.85));
 col=col*.8+cloud(d,c1,1.0,vec3(1.,.42,.26),vec3(.62,.075,.06),normalize(vec3(-.28,.22,-.93)))*.30;
#endif
#if KIND==2
 vec3 c1=normalize(vec3(-.55,.22,-.80));
 col=col*.8+cloud(d,c1,.95,vec3(.62,.82,1.),vec3(.07,.17,.46),normalize(vec3(-.62,.30,-.72)))*.30;
#endif
#if KIND==3
 vec3 w=vec3(fbm(d*2.2+3.,5),fbm(d*2.2+23.,5),fbm(d*2.2+43.,5))-.5;
 float pl=d.y*.94+d.x*.34+w.x*.30;
 float glow=exp(-sq(pl/.34))*.85+exp(-abs(pl)/.8)*.18;
 float st=fbm(d*6.+w*2.+9.,6);
 col=vec3(1.,.66,.36)*glow*(.18+1.25*smoothstep(.3,.8,st))*(.7+vnoise(d*190.)*vnoise(d*310.)*1.5);
 float fil=ridge(d*3.1+w*2.6+19.,7),dn=fbm(d*3.6+w*3.2+41.,7);
 float tau=smoothstep(.42,.72,dn)*3.6*(.35+glow)+smoothstep(.45,.95,fil)*2.4;
 col*=exp(-tau*vec3(.55,.9,1.4));
 // iyonlaşmış gaz akıntıları (küçük sarmal kolları)
 float arm=pow(ridge(d*1.9+w*1.7+5.,6),3.);
 col+=vec3(1.,.30,.16)*arm*exp(-sq(pl/.42))*.55*exp(-tau*.35);
 col+=vec3(.25,.45,.9)*smoothstep(.55,.85,fbm(d*2.6+w*2.+91.,5))*.05;
 col*=.26;
#endif
#if KIND==4
 col=galaxy(g,.10);
 vec3 w=vec3(fbm(d*2.1+3.,5),fbm(d*2.1+23.,5),fbm(d*2.1+43.,5))-.5;
 // Eşzamanlı ışıma: yumuşak mavi, eksen boyunca parlak
 float ax=abs(dot(d,normalize(vec3(.5,.84,.2))));
 float syn=smoothstep(.22,.78,fbm(d*1.7+w*1.3+15.,5))*(.55+.6*(1.-ax));
 float wisp=ridge(d*3.3+w*1.6+55.,6);
 col+=vec3(.10,.26,.62)*syn*.17+vec3(.25,.48,.9)*syn*wisp*wisp*.13;
 // İç içe üç kabukta lifler
 for(int i=0;i<3;i++){float fi=float(i);vec3 e=vec3(vnoise(d*(6.+fi*2.)+fi*9.),vnoise(d*(6.+fi*2.)+19.+fi*9.),vnoise(d*(6.+fi*2.)+37.+fi*9.))-.5;
  vec3 q=d*(4.8+fi*3.)+w*(4.2-fi*.5)+e*.75+fi*37.;
  // uzun ince iplikler: iki gürültü sıfır yüzeyinin kesişimi + yumuşak zar
  float a=abs(fbm(q,5)-.47),b=abs(fbm(q*1.07+91.,5)-.47);
  float thr=exp(-(a*a+b*b)*(520.+fi*260.)),sheet=exp(-a*a*3600.)*.34,mem=exp(-a*a*190.)*.07;
  float gate=smoothstep(.36,.66,fbm(d*(1.7+fi*.8)+fi*13.+70.,4));
  float kn=.35+1.4*fbm(q*7.+e*3.,4);
  float T=fbm(d*3.1+fi*21.+w,3);
  vec3 c=mix(vec3(1.,.17,.055),vec3(1.,.47,.15),smoothstep(.36,.6,T));c=mix(c,vec3(.24,.74,.50),smoothstep(.58,.76,T)*.7);
  float f=(thr*.85+(sheet+mem)*(.4+thr))*kn*gate*(1.-.22*fi);f/=1.+f*.9;
  col*=1.-.45*clamp(f*1.3,0.,1.);col+=c*f*.62;}
#endif
 col=max(col-.0025,0.);
 gl_FragColor=vec4(min(col,vec3(8.)),1.);}`;

const FSQ = 'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,0.,1.);}';
const cache = new Map(); // anahtar -> {rt, refs}; en son kullanılan bırakılsa da saklanır
function acquireSky(renderer, sky, size, stars) {
  const key = `${sky}:${size}:${stars ? 1 : 0}`;
  let e = cache.get(key);
  if (!e) { e = { rt: bake(renderer, sky, size, stars), refs: 0, key }; }
  cache.delete(key); cache.set(key, e); e.refs++;
  for (const [k, v] of cache) if (!v.refs && k !== key) { v.rt.dispose(); cache.delete(k); }
  return { texture: e.rt.texture, release() { if (e && --e.refs <= 0 && [...cache.keys()].pop() !== key) { e.rt.dispose(); cache.delete(key); } e = null; } };
}
function bake(renderer, sky, size, stars) {
  const rt = new THREE.WebGLCubeRenderTarget(size, { type: THREE.HalfFloatType, depthBuffer: false, generateMipmaps: false, minFilter: THREE.LinearFilter, magFilter: THREE.LinearFilter });
  const m = new THREE.ShaderMaterial({ vertexShader: FSQ, fragmentShader: BAKE_FS, defines: { KIND: KIND[sky] ?? 0 }, depthTest: false, depthWrite: false,
    uniforms: { uFace: { value: 0 }, uGal: { value: GAL }, uA: { value: eqToScene(10.68, 41.27) }, uB: { value: eqToScene(80.9, -69.8) }, uC: { value: eqToScene(13.2, -72.8) } } });
  const scene = new THREE.Scene(), cam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1), quad = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), m);
  quad.frustumCulled = false; scene.add(quad);
  let pts = null;
  if (stars) { // mercekleme için yıldızlar da dokuya
    pts = new THREE.Points(stars, starMaterial(true)); pts.frustumCulled = false; pts.renderOrder = 1; scene.add(pts); pts.material.uniforms.uPx.value = size / 760;
  }
  const old = renderer.getRenderTarget(), ac = renderer.autoClear; renderer.autoClear = true;
  for (let f = 0; f < 6; f++) { m.uniforms.uFace.value = f; if (pts) pts.material.uniforms.uFace.value = f; renderer.setRenderTarget(rt, f); renderer.render(scene, cam); }
  renderer.setRenderTarget(old); renderer.autoClear = ac;
  quad.geometry.dispose(); m.dispose(); pts?.material.dispose();
  return rt;
}

function starGeometry(sky, seed, count) {
  const R = rng(seed), real = sky === 'milkyway' ? BRIGHT.length / 4 : 0, gc = sky === 'galcenter', n = count + real;
  const pos = new Float32Array(n * 3), col = new Float32Array(n * 3), size = new Float32Array(n), v = new THREE.Vector3(), c = new THREE.Color();
  const put = (i, m, T) => {
    v.normalize().toArray(pos, i * 3); kelvin(T, c);
    const l = .2126 * c.r + .7152 * c.g + .0722 * c.b, k = Math.pow(10, -.30 * (m - 2.1)) * 1.15 / Math.sqrt(l);
    col[i * 3] = c.r * k; col[i * 3 + 1] = c.g * k; col[i * 3 + 2] = c.b * k;
    size[i] = 2.1 + Math.max(0, 3.6 - m) * .62;
  };
  for (let i = 0; i < real; i++) { eqToScene(BRIGHT[i * 4] * 15, BRIGHT[i * 4 + 1], v); put(i, BRIGHT[i * 4 + 2], BRIGHT[i * 4 + 3]); }
  const m0 = real ? 3 : gc ? 1 : .6, m1 = 7.6, a0 = 10 ** (.47 * m0), a1 = 10 ** (.47 * m1);
  for (let i = real; i < n; i++) {
    for (let k = 0; k < 40; k++) {
      const z = R() * 2 - 1, p = R() * 6.2832, s = Math.sqrt(1 - z * z); v.set(s * Math.cos(p), z, s * Math.sin(p));
      const b = gc ? v.y * .94 + v.x * .34 : v.dot(GZ), w = gc ? .35 + .65 * Math.exp(-Math.abs(b) / .4) : .17 + .83 * Math.exp(-Math.abs(b) / .16) * (.6 + .4 * v.dot(GX));
      if (R() < w) break;
    }
    const m = Math.log10(a0 + R() * (a1 - a0)) / .47, u = R();
    // Görünür yıldızların tayf dağılımı: B/A ağırlıklı, K-M devleri turuncu
    const T = gc ? (u < .2 ? 12000 + R() * 18000 : 3200 + R() * 2200) : u < .14 ? 13000 + R() * 14000 : u < .42 ? 7800 + R() * 3500 : u < .60 ? 5800 + R() * 1700 : u < .90 ? 4000 + R() * 1300 : 3100 + R() * 700;
    put(i, m, T);
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('aCol', new THREE.BufferAttribute(col, 3)); g.setAttribute('aSize', new THREE.BufferAttribute(size, 1));
  return g;
}
function starMaterial(baking) {
  return new THREE.ShaderMaterial({
    defines: baking ? { BAKING: 1 } : {}, uniforms: { uPx: { value: 1 }, uOpacity: { value: 1 }, uTwinkle: { value: 0 }, uTime: { value: 0 }, uFace: { value: 0 } },
    vertexShader: /* glsl */`attribute vec3 aCol;attribute float aSize;varying vec3 vC;varying float vS;uniform float uPx,uOpacity,uTwinkle,uTime;
    #ifdef BAKING
    uniform int uFace;
    #endif
    void main(){vec3 d=position;float s=max(aSize*uPx,2.);vS=s;
     float dim=min(1.,aSize*uPx/2.);vC=aCol*uOpacity*dim*dim;
    #ifdef BAKING
     float m=uFace==0?d.x:uFace==1?-d.x:uFace==2?d.y:uFace==3?-d.y:uFace==4?d.z:-d.z;
     vec2 q=uFace==0?vec2(-d.z,-d.y):uFace==1?vec2(d.z,-d.y):uFace==2?vec2(d.x,d.z):uFace==3?vec2(d.x,-d.z):uFace==4?vec2(d.x,-d.y):vec2(-d.x,-d.y);
     gl_Position=m>.01?vec4(q/m,0.,1.):vec4(2.,2.,2.,1.);
    #else
     vec3 w=mat3(modelMatrix)*d;
     float tw=sin(uTime*(5.+fract(d.x*913.)*9.)+d.y*700.)*sin(uTime*(3.+fract(d.z*517.)*5.)+d.x*300.);
     vC*=1.+uTwinkle*tw*mix(1.,.35,clamp(w.y*1.6,0.,1.));
     vec4 p=projectionMatrix*vec4(mat3(viewMatrix)*w,1.);gl_Position=vec4(p.xy,p.w*.999,p.w);
    #endif
     gl_PointSize=s;}`,
    fragmentShader: /* glsl */`varying vec3 vC;varying float vS;void main(){vec2 q=gl_PointCoord*2.-1.;float r=dot(q,q);if(r>1.)discard;
     float k=max(vS*.5,1.);float a=exp(-r*k*k*1.35)+.05*max(0.,1.-r)*(1.-r)*step(2.6,vS);gl_FragColor=vec4(vC*a,1.);}`,
    blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor, transparent: false, depthTest: false, depthWrite: false,
  });
}
export const skySize = (detail) => [512, 704, 1024][detail] ?? 704;
const starCount = (detail) => [5000, 8500, 13000][detail] ?? 8500;

/** Kamerayı izleyen yıldız arka planı. Saydam sıraya girmez (renderOrder −100/−99): opak nesnelerden önce çizilir.
 *  Yüzey göğünde: kendi kubbenizden sonra çizilmesi için group.renderOrder verin; group.rotation ile gök döner; twinkle 0..1 havada kırpışma. */
export function createStarfield(ctx, { sky = 'milkyway', seed = 7, twinkle = 0, nebula = true } = {}) {
  const group = new THREE.Group(), detail = ctx.quality.detail;
  const geo = starGeometry(sky, seed, starCount(detail)), mat = starMaterial(false); mat.uniforms.uTwinkle.value = twinkle;
  const stars = new THREE.Points(geo, mat); stars.frustumCulled = false; stars.renderOrder = -99;
  const src = nebula ? acquireSky(ctx.renderer, sky, skySize(detail), null) : null;
  let mesh = null;
  if (src) {
    mesh = new THREE.Mesh(new THREE.BoxGeometry(2, 2, 2), new THREE.ShaderMaterial({
      uniforms: { uSky: { value: src.texture }, uOpacity: { value: 1 } },
      vertexShader: 'varying vec3 vD;void main(){vD=position;vec4 p=projectionMatrix*vec4(mat3(viewMatrix)*(mat3(modelMatrix)*position),1.);gl_Position=vec4(p.xy,p.w*.999,p.w);}',
      fragmentShader: 'varying vec3 vD;uniform samplerCube uSky;uniform float uOpacity;void main(){gl_FragColor=vec4(textureCube(uSky,vD).rgb*uOpacity,1.);}',
      side: THREE.BackSide, blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor, transparent: false, depthTest: false, depthWrite: false }));
    mesh.frustumCulled = false; mesh.renderOrder = -100; group.add(mesh);
  }
  group.add(stars);
  // Piksel ölçeği: çizim hedefinin yüksekliğine göre
  stars.onBeforeRender = (r) => { mat.uniforms.uPx.value = clamp(Math.max(r.domElement.height, r.domElement.width * .8) / 780, .8, 2.4); mat.uniformsNeedUpdate = true; };
  return {
    group, texture: src?.texture,
    setOpacity(v) { mat.uniforms.uOpacity.value = v; if (mesh) mesh.material.uniforms.uOpacity.value = v; group.visible = v > .002; },
    update(dt, t) { mat.uniforms.uTime.value = t % 1000; },
    dispose() { geo.dispose(); mat.dispose(); if (mesh) { mesh.geometry.dispose(); mesh.material.dispose(); } src?.release(); },
  };
}
/** Kara delik için: yıldızları da içeren pişmiş küp gök */
export function createBakedSky(ctx, sky, seed) {
  const g = starGeometry(sky, seed, starCount(ctx.quality.detail) * 1.3 | 0), s = acquireSky(ctx.renderer, sky, [640, 1024, 1280][ctx.quality.detail] ?? 1024, g); g.dispose(); return s;
}
