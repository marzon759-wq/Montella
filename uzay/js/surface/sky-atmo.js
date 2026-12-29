import * as THREE from 'three';
// Fiziksel atmosfer modeli: aynı saçılma hesabı GPU'da (gökyüzü tablosu) ve CPU'da (sis/ortam/güneş rengi) çalışır.
// Birimler km. bR/bM: saçılma, eM: sönüm, bO: ozon benzeri soğurma, g: kanal başına ileri saçılma (Mars'ta mavi en sivri).
export const ATMO = {
  rayleigh: { R: 6360, HR: 8, HM: 1.25, top: 62, bR: [.0058, .0135, .0331], bM: [.0042, .0042, .0042], eM: [.0047, .0047, .0047], bO: [.00065, .0019, .000085], g: [.76, .76, .76], ms: .66, gain: 6.4 },
  dusty: { R: 3390, HR: 10, HM: 9, top: 58, bR: [.0002, .0004, .0007], bM: [.0186, .0100, .0060], eM: [.0215, .0185, .0150], bO: [0, 0, 0], g: [.42, .62, .80], ms: .80, gain: 4.3 },
  reddwarf: { R: 5860, HR: 8.5, HM: 1.9, top: 66, bR: [.0068, .0135, .0290], bM: [.0100, .0085, .0080], eM: [.0110, .0100, .0098], bO: [.0002, .0022, .0004], g: [.72, .72, .74], ms: .70, gain: 4.8 },
};
export const ATMO_GLSL = /* glsl */`
uniform vec3 aBR,aBM,aEM,aBO,aG,aSun;uniform vec4 aGeo;uniform float aMS;
float chap(float X,float h,float c){float q=sqrt(X+h);
 if(c>=0.)return q/(q*c+1.)*exp(-h);
 float x0=sqrt(max(1.-c*c,0.))*(X+h);return max(2.*sqrt(x0)*exp(min(X-x0,3.))-q/(1.-q*c)*exp(-h),0.);}
vec3 tauTo(float h,float c){return (aBR+aBO)*aGeo.y*chap(aGeo.x/aGeo.y,h/aGeo.y,c)+aEM*aGeo.z*chap(aGeo.x/aGeo.z,h/aGeo.z,c);}
float unshadow(float h,float c){float hz=-sqrt(max(1.-pow(aGeo.x/(aGeo.x+h),2.),0.));return smoothstep(hz-.012,hz+.012,c);}
float tw(float c){float k=clamp((c+.23)/.36,0.,1.);return k*k*k*(1.6-.6*k);}
vec3 hg(vec3 g,float m){vec3 k=1.+g*g-2.*g*m;return (1.-g*g)/(12.566*k*sqrt(k));}
vec3 scatter(vec3 dir,vec3 sun){
 float mu=dir.y,R=aGeo.x+.05,m=dot(dir,sun);
 float tm=-R*mu+sqrt(max(R*R*mu*mu+aGeo.w*(2.*aGeo.x+aGeo.w),0.));
 vec3 L=vec3(0.),T0=vec3(0.);float pR=.0597*(1.+m*m);vec3 pM=hg(aG,m);float prev=0.;
 vec3 tau=vec3(0.);
 for(int i=0;i<STEPS;i++){float a=(float(i)+1.)/float(STEPS);float t1=tm*a*a,t=.5*(prev+t1),dt=t1-prev;prev=t1;
  vec3 p=vec3(0.,R,0.)+dir*t;float r=length(p),h=max(r-aGeo.x,0.),c=dot(p,sun)/r;
  float dR=exp(-h/aGeo.y),dM=exp(-h/aGeo.z);vec3 sR=aBR*dR,sM=aBM*dM,e=(aBR+aBO)*dR+aEM*dM;
  vec3 ts=tauTo(h,c);vec3 Ts=exp(-ts*1.3)*unshadow(h,c);vec3 Tm=exp(-tauTo(h,max(c,.05))*.40)*tw(c)*.0796*aMS;
  vec3 st=exp(-(tau+e*dt*.5));tau+=e*dt;
  L+=st*(Ts*(sR*pR+sM*pM)+Tm*(sR+sM)*1.6)*dt;}
 return L*aSun;}
`;
const chap = (X, h, c) => { const q = Math.sqrt(X + h); if (c >= 0) return q / (q * c + 1) * Math.exp(-h); const x0 = Math.sqrt(Math.max(1 - c * c, 0)) * (X + h); return Math.max(2 * Math.sqrt(x0) * Math.exp(Math.min(X - x0, 3)) - q / (1 - q * c) * Math.exp(-h), 0); };
const ss = (a, b, v) => { v = Math.min(1, Math.max(0, (v - a) / (b - a))); return v * v * (3 - 2 * v); };
export function createAtmo(p, sunCol) {
  const lerp = (a, b, t) => a + (b - a) * t, G = p.g.slice(); const v3 = (a) => new THREE.Vector3(...a), N = 14, tau = [0, 0, 0], ts = [0, 0, 0], tm3 = [0, 0, 0];
  const sun = [sunCol.r * p.gain, sunCol.g * p.gain, sunCol.b * p.gain];
  const sun0 = sun.slice();
  const uniforms = { aBR: { value: v3(p.bR) }, aBM: { value: v3(p.bM) }, aEM: { value: v3(p.eM) }, aBO: { value: v3(p.bO) }, aG: { value: v3(p.g) }, aSun: { value: v3(sun) }, aGeo: { value: new THREE.Vector4(p.R, p.HR, p.HM, p.top) }, aMS: { value: p.ms } };
  function tauTo(h, c) { const a = p.HR * chap(p.R / p.HR, h / p.HR, c), b = p.HM * chap(p.R / p.HM, h / p.HM, c); for (let k = 0; k < 3; k++) ts[k] = (p.bR[k] + p.bO[k]) * a + p.eM[k] * b; return ts; }
  return { uniforms,
    // güneş ışığının h km yükseklikteki geçirgenliği (tepe noktasına göre 1)
    trans(out, h, sy, soft = 1) { tauTo(h, 1); const z0 = ts[0], z1 = ts[1], z2 = ts[2]; tauTo(h, sy); return out.setRGB(Math.exp(-Math.max(ts[0] - z0, 0) * soft), Math.exp(-Math.max(ts[1] - z1, 0) * soft), Math.exp(-Math.max(ts[2] - z2, 0) * soft)); },
    // yön: yükseliş y, güneşle azimut farkının kosinüsü ca
    setG(b) { G[0] = p.g[0]; G[1] = lerp(p.g[0], p.g[1], b); G[2] = lerp(p.g[0] + .06, p.g[2], b); uniforms.aG.value.set(...G); },
    setGain(k, r, g, b) { sun[0] = sun0[0] * k * r; sun[1] = sun0[1] * k * g; sun[2] = sun0[2] * k * b; uniforms.aSun.value.set(sun[0], sun[1], sun[2]); },
    probe(out, y, ca, sy) {
      const cy = Math.sqrt(1 - y * y), sh = Math.sqrt(Math.max(1 - sy * sy, 0)), m = cy * sh * ca + y * sy, R = p.R + .05, tm = -R * y + Math.sqrt(R * R * y * y + p.top * (2 * p.R + p.top));
      const pR = .0597 * (1 + m * m); let prev = 0, r = 0, g = 0, b = 0; tau[0] = tau[1] = tau[2] = 0;
      for (let i = 0; i < N; i++) {
        const a = (i + 1) / N, t1 = tm * a * a, t = .5 * (prev + t1), dt = t1 - prev; prev = t1;
        const px = cy * t, py = R + y * t, rr = Math.hypot(px, py), h = Math.max(rr - p.R, 0), c = (px * sh * ca + py * sy) / rr, dR = Math.exp(-h / p.HR), dM = Math.exp(-h / p.HM);
        tauTo(h, Math.max(c, .05)); tm3[0] = ts[0]; tm3[1] = ts[1]; tm3[2] = ts[2]; tauTo(h, c); const hz = -Math.sqrt(Math.max(1 - (p.R / (p.R + h)) ** 2, 0)), un = ss(hz - .012, hz + .012, c), q0 = Math.min(1, Math.max(0, (c + .23) / .36)), tw = q0 * q0 * q0 * (1.6 - .6 * q0) * .0796 * p.ms * 1.6;
        for (let k = 0; k < 3; k++) { const sR = p.bR[k] * dR, sM = p.bM[k] * dM, e = (p.bR[k] + p.bO[k]) * dR + p.eM[k] * dM, gk = G[k], q = 1 + gk * gk - 2 * gk * m, v = Math.exp(-(tau[k] + e * dt * .5)) * (Math.exp(-ts[k] * 1.3) * un * (sR * pR + sM * (1 - gk * gk) / (12.566 * q * Math.sqrt(q))) + Math.exp(-tm3[k] * .40) * tw * (sR + sM)) * dt; tau[k] += e * dt; if (k === 0) r += v; else if (k === 1) g += v; else b += v; }
      }
      return out.setRGB(r * sun[0], g * sun[1], b * sun[2]);
    } };
}
// Döşenebilir 3B Perlin-Worley benzeri gürültü (bulut hacmi). Veri bir kez üretilir.
export const NS = 48; let data = null;
export function noiseData() {
  if (data) return data;
  let s = 1337; const rnd = () => { s = Math.imul(s ^ s >>> 15, 2246822519) + 0x9e3779b9 | 0; return ((s ^ s >>> 13) >>> 0) / 4294967296; };
  const worley = (n) => { const p = new Float32Array(n * n * n * 3).map(rnd); return (x, y, z) => { x *= n; y *= n; z *= n; const X = Math.floor(x), Y = Math.floor(y), Z = Math.floor(z); let m = 9; for (let k = -1; k < 2; k++) for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) { const a = X + i, b = Y + j, c = Z + k, q = (((c + n) % n) * n * n + ((b + n) % n) * n + (a + n) % n) * 3, dx = a + p[q] - x, dy = b + p[q + 1] - y, dz = c + p[q + 2] - z, d = dx * dx + dy * dy + dz * dz; if (d < m) m = d; } return 1 - Math.min(1, Math.sqrt(m)); }; };
  const value = (n) => { const p = new Float32Array(n * n * n).map(rnd), f = (v) => v * v * (3 - 2 * v), at = (x, y, z) => p[(z % n) * n * n + (y % n) * n + x % n]; return (x, y, z) => { x *= n; y *= n; z *= n; const X = Math.floor(x), Y = Math.floor(y), Z = Math.floor(z), a = f(x - X), b = f(y - Y), c = f(z - Z), l = (u, v, t) => u + (v - u) * t; return l(l(l(at(X, Y, Z), at(X + 1, Y, Z), a), l(at(X, Y + 1, Z), at(X + 1, Y + 1, Z), a), b), l(l(at(X, Y, Z + 1), at(X + 1, Y, Z + 1), a), l(at(X, Y + 1, Z + 1), at(X + 1, Y + 1, Z + 1), a), b), c); }; };
  const w1 = worley(4), w2 = worley(9), v1 = value(4), v2 = value(8), v3 = value(16), d = new Float32Array(NS ** 3); let lo = 9, hi = -9;
  for (let z = 0, i = 0; z < NS; z++) for (let y = 0; y < NS; y++) for (let x = 0; x < NS; x++, i++) { const a = x / NS, b = y / NS, c = z / NS, v = (v1(a, b, c) * .55 + v2(a, b, c) * .3 + v3(a, b, c) * .15) * .5 + (w1(a, b, c) * .66 + w2(a, b, c) * .34) * .5; d[i] = v; lo = Math.min(lo, v); hi = Math.max(hi, v); }
  data = new Uint8Array(NS ** 3); for (let i = 0; i < d.length; i++) data[i] = (d[i] - lo) / (hi - lo) * 255;
  return data;
}
export function noiseTexture() {
  const t = new THREE.Data3DTexture(noiseData(), NS, NS, NS); t.format = THREE.RedFormat; t.type = THREE.UnsignedByteType; t.wrapS = t.wrapT = t.wrapR = THREE.RepeatWrapping;
  t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.unpackAlignment = 1; t.needsUpdate = true; return t;
}
