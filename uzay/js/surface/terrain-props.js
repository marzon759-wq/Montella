import * as THREE from 'three';
import { mergeVertices, mergeGeometries } from '../../lib/BufferGeometryUtils.js';
import { rng, seedOf, clamp } from '../core/util.js';

// Kayalar, çakıllar, ot, ağaç ve kemerler. Yerleştirme tamamen GPU'da: örnekler oyuncunun çevresinde döşeme döşeme sarılır
// (konum = (ofset + tamsayı) * döşeme), zemin yüksekliği ve maskeler clipmap dokularından okunur. Akış maliyeti sıfır.

// dens: a + b*maskeA + c*maskeB; amt: adet çarpanı; round: yuvarlaklık; col: kaya rengi karışımı
const ROCK = {
  cratered: { d: [.42, .9, .15], amt: 1, cuts: 7, tone: [.75, 1.05], big: .8 }, volcanic: { d: [.4, 0, .6], amt: .8, cuts: 11, tone: [.35, .9], big: .4, flat: .5 },
  terran: { d: [.25, .1, .5], amt: .4, cuts: 8, tone: [.7, 1.1], big: .5 }, desert: { d: [.75, -1.1, .3], amt: 1.1, cuts: 10, tone: [.5, 1], big: .8, flat: .8 },
  sulfur: { d: [.3, .3, .6], amt: .7, cuts: 9, tone: [.5, 1], big: .5 }, ice: { d: [.3, .35, .55], amt: .8, cuts: 12, tone: [.8, 1.1], big: .9 },
  dunes: { d: [.95, -1.6, .2], amt: .85, cuts: 0, tone: [.6, 1.1], big: .1, flat: .75 }, lava: { d: [.55, .3, .3], amt: 1, cuts: 11, tone: [.5, 1.2], big: .9 },
  alien: { d: [.25, 0, .4], amt: .6, cuts: 6, tone: [.7, 1.2], big: .5 },
};

function sculpt(detail, seed, cuts, flat = 1, octa = false) {
  const r = rng(seed); let g = octa ? new THREE.OctahedronGeometry(1, 1) : new THREE.IcosahedronGeometry(1, detail); g.deleteAttribute('uv'); g.deleteAttribute('normal'); g = mergeVertices(g, 1e-3);
  const p = g.attributes.position, v = new THREE.Vector3(), pl = Array.from({ length: cuts }, () => ({ n: new THREE.Vector3(r() - .5, r() - .5, r() - .5).normalize(), d: .52 + r() * .34 })), w = Array.from({ length: 5 }, () => new THREE.Vector4(r() * 3 - 1.5, r() * 3 - 1.5, r() * 3 - 1.5, r() * 6));
  const sx = .8 + r() * .5, sz = .75 + r() * .5, sy = (.6 + r() * .35) * flat;
  for (let i = 0; i < p.count; i++) {
    v.fromBufferAttribute(p, i); for (const c of pl) { const o = v.dot(c.n) - c.d; if (o > 0) v.addScaledVector(c.n, -o * .92); }
    let n = 0; for (const c of w) n += Math.sin(v.x * c.x * 2 + v.y * c.y * 2 + v.z * c.z * 2 + c.w); v.multiplyScalar(1 + n * .035 + (r() - .5) * (cuts ? .07 : .015));
    p.setXYZ(i, v.x * sx, v.y * sy, v.z * sz);
  }
  g.computeVertexNormals(); return g;
}
function arch(seed) {
  let g = new THREE.TorusGeometry(1, .24, 9, 30, Math.PI); g.deleteAttribute('uv'); g.deleteAttribute('normal'); g = mergeVertices(g, 1e-3); const p = g.attributes.position, r = rng(seed), a = r() * 9;
  for (let i = 0; i < p.count; i++) { let x = p.getX(i), y = p.getY(i), z = p.getZ(i); const an = Math.atan2(y, x), foot = 1 + 1.1 * Math.pow(Math.abs(Math.cos(an)), 3), l = Math.hypot(x, y) || 1, k = 1 + (l - 1) * foot + .1 * Math.sin(an * 5 + a) * Math.abs(Math.sin(an)); const n = 1 + .06 * Math.sin(x * 9 + a) * Math.sin(y * 11) + .04 * Math.sin(z * 23 + y * 17); x = x / l * k * n; y = y / l * k * .92 * n; z *= foot * n; p.setXYZ(i, x * 1.15 + .12 * y * y, y, z); }
  g.computeVertexNormals(); return g;
}
// köşe başına aC: (gövde 0/1, iç-dış aydınlık, sallanma)
function part(pos, nor, c, idx) { const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(nor, 3)); g.setAttribute('aC', new THREE.Float32BufferAttribute(c, 3)); g.setIndex(idx); return g; }
function coneRing(r, y0, y1, R, seg, jag, wood = 0, ox = 0, oz = 0, top = 0) {
  const P = [], N = [], C = [], I = [], a0 = r() * 6;
  for (let i = 0; i < seg; i++) { const a = a0 + i / seg * 6.283, rr = R * (1 + (i % 2 ? -jag : jag * .5) + (r() - .5) * jag), x = Math.cos(a), z = Math.sin(a); P.push(ox + x * rr, y0 + (i % 2 ? jag * R * .5 : 0), oz + z * rr); N.push(x * .8, .6, z * .8); C.push(wood, 1, y0); P.push(ox + x * top, y1, oz + z * top); N.push(x * .8, .6, z * .8); C.push(wood, wood ? .8 : .38, y1); }
  for (let i = 0; i < seg; i++) { const a = i * 2, b = (i + 1) % seg * 2; I.push(a, a + 1, b); if (top) I.push(b, a + 1, b + 1); }
  return part(P, N, C, I);
}
// tek tek sarkan dallardan örülmüş ladin: her dal ortası kabarık, ucu aşağı bakan bir yaprak
const conifer = (seed) => {
  const r = rng(seed), P = [], N = [], C = [], I = [], L = 12;
  for (let l = 0; l < L; l++) {
    const t = l / (L - 1), y = .1 + t * .8, R = .25 * Math.pow(1 - t, .8) + .022, n = l < 4 ? 8 : l < 8 ? 7 : 5, a0 = r() * 6;
    for (let k = 0; k < n; k++) {
      const a = a0 + (k + (r() - .5) * .5) / n * 6.283, q = R * (.75 + r() * .45), x = Math.cos(a), z = Math.sin(a), w = q * .36, dr = q * (.42 + r() * .25), yy = y + (r() - .5) * .03, i = P.length / 3;
      P.push(0, yy + q * .34, 0, x * q * .55 - z * w, yy - dr * .45, z * q * .55 + x * w, x * q, yy - dr, z * q, x * q * .55 + z * w, yy - dr * .45, z * q * .55 - x * w, x * q * .55, yy + q * .06, z * q * .55);
      N.push(x * .3, .9, z * .3, x * .5 - z * .7, .5, z * .5 + x * .7, x * .9, .35, z * .9, x * .5 + z * .7, .5, z * .5 - x * .7, x * .45, .85, z * .45);
      const g = .3 + t * .35; C.push(0, g * .45, yy, 0, g + .3, yy, 0, 1, yy, 0, g + .3, yy, 0, g + .15, yy); I.push(i, i + 1, i + 4, i + 1, i + 2, i + 4, i + 2, i + 3, i + 4, i + 3, i, i + 4);
    }
  }
  return mergeGeometries([coneRing(r, -.04, .7, .02, 5, .05, 1), part(P, N, C, I), coneRing(r, .86, 1.02, .022, 4, .1)]);
};
const coniferSet = (seed) => { const r = rng(seed), g = []; for (let i = 0; i < 5; i++) { const a = i * 1.26 + r(), d = i ? .9 + r() * .9 : 0, x = Math.cos(a) * d, z = Math.sin(a) * d, h = .7 + r() * .45; g.push(coneRing(r, .05, h * .62, .22, 4, .1, 0, x, z), coneRing(r, h * .38, h, .14, 4, .1, 0, x, z)); } return mergeGeometries(g); };
const fan = (seed) => { // kırmızı güneş altında geniş, koyu ışık toplayıcı diskler
  const r = rng(seed), g = [coneRing(r, -.05, .95, .035, 5, .05, 1, 0, 0, .012)];
  for (let i = 0; i < 5; i++) { const t = i / 4, R = .36 * (1 - t * .55) * (.85 + r() * .3), y = .34 + t * .6, seg = 8, P = [0, y - .05, 0], N = [0, 1, 0], C = [0, .25, y], I = [], a0 = r() * 6, ox = (r() - .5) * .12, oz = (r() - .5) * .12; for (let k = 0; k < seg; k++) { const a = a0 + k / seg * 6.283, q = R * (1 + (k % 2 ? -.14 : .08)); P.push(ox + Math.cos(a) * q * .55, y - .012, oz + Math.sin(a) * q * .55, ox + Math.cos(a) * q, y + (k % 2 ? .035 : .0), oz + Math.sin(a) * q); N.push(-Math.cos(a) * .25, .95, -Math.sin(a) * .25, Math.cos(a) * .2, .95, Math.sin(a) * .2); C.push(0, .55, y, 0, 1, y); } for (let k = 0; k < seg; k++) { const a = 1 + k * 2, b = 1 + (k + 1) % seg * 2; I.push(0, b, a, a, b, a + 1, b, b + 1, a + 1); } g.push(part(P, N, C, I)); }
  return mergeGeometries(g);
};
const fanSet = (seed) => { const r = rng(seed), g = []; for (let i = 0; i < 5; i++) { const a = i * 1.26 + r(), d = i ? .8 + r() * .9 : 0, x = Math.cos(a) * d, z = Math.sin(a) * d, h = .6 + r() * .5; g.push(coneRing(r, h * .66, h * .5, .34, 6, .1, 0, x, z), coneRing(r, h, h * .86, .2, 5, .1, 0, x, z)); } return mergeGeometries(g); };
function tuft(blades, wide, seed) {
  const r = rng(seed), P = [], N = [], C = [], I = [];
  for (let b = 0; b < blades; b++) { const a = r() * 6.283, d = r() * .32, x = Math.cos(a * 3.7) * d, z = Math.sin(a * 3.7) * d, dx = Math.cos(a), dz = Math.sin(a), h = .6 + r() * .55, w = wide * (.7 + r() * .6), ln = .12 + r() * .35, i = P.length / 3;
    for (const [t, ww] of [[0, 1], [.5, .8]]) for (const s of [-1, 1]) { P.push(x - dz * w * ww * s + dx * ln * t * t * h, t * h, z + dx * w * ww * s + dz * ln * t * t * h); N.push(dx * .3 - dz * s * .25, 1, dz * .3 + dx * s * .25); C.push(0, t, t * h); }
    P.push(x + dx * ln * h, h * (1 - ln * .25), z + dz * ln * h); N.push(dx * .3, 1, dz * .3); C.push(0, 1, h); I.push(i, i + 1, i + 2, i + 1, i + 3, i + 2, i + 2, i + 3, i + 4); }
  return part(P, N, C, I);
}

export function createProps(kit, heightAt) {
  const { body, det, level, raw, F, own, group, NOISE, ENV, CLIP, SURF, SHADE, DET, LG, SUNP, SUNV, mat } = kit, bio = body.surface.biome, rk = ROCK[bio] || ROCK.cratered, seed = seedOf(body.id), solid = [], q = [0, 1, 2][det];
  const pick = (a) => a[q];
  const inst = (src, n, sd, fixed) => { const g = own(new THREE.InstancedBufferGeometry()); g.index = src.index; for (const k in src.attributes) g.setAttribute(k, src.attributes[k]); const r = rng(sd), a = new Float32Array(n * 4); for (let i = 0; i < n * 4; i++) a[i] = r(); fixed?.(a); g.setAttribute('aR', new THREE.InstancedBufferAttribute(a, 4)); g.instanceCount = n; return { g, a }; };
  const PLACE = /* glsl */`attribute vec4 aR;uniform vec4 uL;uniform vec3 uDn;uniform vec4 uClr[24];
    bool cleared(vec2 w,float m){for(int i=0;i<24;i++){vec2 d=w-uClr[i].xy;float r=uClr[i].z+m;if(uClr[i].z>0.&&dot(d,d)<r*r)return true;}return false;}
    vec2 spot(){return (aR.xy+floor(uCtr/uL.x-aR.xy+.5))*uL.x;}`;
  const add = (geo, m, o = {}) => { const x = new THREE.Mesh(geo, m); x.frustumCulled = false; x.receiveShadow = true; Object.assign(x, o); group.add(x); return x; };
  const depth = (vs, un) => { const d = own(new THREE.ShaderMaterial({ vertexShader: kit.defs + '#define DEPTHP\n' + vs, fragmentShader: '#include <common>\n#include <packing>\nvarying vec2 vZ;void main(){gl_FragColor=packDepthToRGBA(vZ.x/vZ.y*.5+.5);}', uniforms: Object.assign({}, kit.u, kit.env.u, un), side: THREE.DoubleSide })); return d; };
  const END = /* glsl */`
    #ifdef DEPTHP
     gl_Position=projectionMatrix*viewMatrix*vec4(W,1.);vZ=gl_Position.zw;
    #else
     ${SUNV}gl_Position=projectionMatrix*viewMatrix*vec4(W,1.);
    #endif
    `;
  const HEAD = `${LG}${NOISE}${CLIP}${SURF}${PLACE}
    #ifdef DEPTHP
     varying vec2 vZ;
    #else
     #include <shadowmap_pars_vertex>
    #endif
    `;

  // ---- kayalar ----
  const RV = `${HEAD}varying vec3 vW,vN;varying vec4 vI;varying vec2 vQ;
    void main(){vec2 w=spot();float k;int l=lodAt(w,k);vec4 S=surfAt(w,l,k),Q=shadAt(w,l,k);float slope=1.-sqrt(max(1.-dot(S.xy,S.xy),.0)),dn=uDn.x+uDn.y*S.z+uDn.z*S.w,d=length(w-uCtr);
     float y=ground(w),sz=mix(uL.y,uL.z,aR.z*aR.z*aR.z*aR.z);if(dn<aR.w||slope>.34||y<${(level - .3).toFixed(2)}||(sz>.35&&dot(w,w)<484.)||cleared(w,sz))sz=0.;
     sz*=1.-smoothstep(uL.x*.36,uL.x*.485,d);
     float a=aR.w*251.,t=(fract(aR.w*37.)-.5)*.9;mat3 M=mat3(cos(a),0,sin(a),0,1,0,-sin(a),0,cos(a))*mat3(1,0,0,0,cos(t),sin(t),0,-sin(t),cos(t));
     #ifdef ARCH
      M=mat3(cos(a),0,sin(a),0,1,0,-sin(a),0,cos(a));
     #endif
     vec3 o=M*position*sz;vec3 W=vec3(w.x,y+uL.w*sz+bend(w),w.y)+o,WN=normalize(M*normal);vW=W;vN=WN;vI=vec4(fract(aR.w*91.7),(o.y+uL.w*sz)/max(sz,.01),sz,aR.w);vQ=Q.xy;${END}}`;
  const RF = `${LG}${NOISE}${ENV}${CLIP}${SURF}${SHADE}${DET}${SUNP}varying vec3 vW,vN;varying vec4 vI;varying vec2 vQ;uniform vec2 uTone;
    void main(){vec3 V=cameraPosition-vW;float dist=length(V);V/=max(dist,1e-3);vec3 N=normalize(vN),fN=normalize(cross(dFdx(vW),dFdy(vW)));if(dot(fN,N)<0.)fN=-fN;N=normalize(mix(N,fN,FACET));
     vec3 p=vW+vI.w*97.,an=abs(N);float z=max(vI.z,.08);vec2 a=an.y>an.x&&an.y>an.z?p.xz:an.x>an.z?p.zy:p.xy;vec4 d0=texture2D(tD0,a/(z*1.7)),d1=texture2D(tD0,a.yx/(z*.45)+.4);
     vec2 g=d0.yz*.7+d1.zy*.35;N=normalize(N-(an.y>an.x&&an.y>an.z?vec3(g.x,0,g.y):an.x>an.z?vec3(0,g.y,g.x):vec3(g.x,g.y,0))*.8);
     vec3 alb=mix(uP0,mix(uP1,uP2,.5),.25+.75*vI.x)*mix(uTone.x,uTone.y,d0.a*1.2)*(.75+.5*d1.a);float ro=.9,sp=.03;vec3 em=vec3(0.);
     #ifdef BIO_ICE
      alb=mix(vec3(.38,.55,.66),vec3(.66,.72,.75),d0.a*1.3)*.8;ro=.35;sp=.045;
      #ifdef PLUTO
       alb=mix(vec3(.3,.2,.16),vec3(.6,.55,.5),d0.a*1.4);
      #endif
     #endif
     #ifdef BIO_TERRAN
      alb=mix(vec3(.12,.115,.11),vec3(.3,.29,.26),d0.a)*(.8+.4*d1.a);alb=mix(alb,vec3(.07,.09,.03),smoothstep(.5,.9,N.y)*smoothstep(.35,.6,d0.a)*.8);
     #endif
     #ifdef BIO_SULFUR
      alb=mix(vec3(.09,.06,.03),vec3(.4,.31,.1),smoothstep(.2,.9,N.y)*.7+.3*d0.a);
     #endif
     #ifdef BIO_DUNES
      alb*=.8;ro=.55;
     #endif
     #ifdef BIO_DESERT
      alb=mix(alb*.72,uP2*.62,smoothstep(.45,.95,N.y)*.55);
     #endif
     float b=smoothstep(-.05,.5,vI.y),ao=vQ.y*vQ.y*mix(.3,1.,b)*(.72+.28*N.y);alb*=mix(.8,1.12,b);
     float sd=vQ.x*casterShadow(vW);if(sd>.01)sd*=sunMap(dist);
     vec3 col=shade(clamp(alb,0.,.9),N,V,sd,ao,ro,sp)+em;col+=alb*lampLight(vW,N)*ao;gl_FragColor=vec4(applyFog(col,vW,cameraPosition),1.);}`;
  const rocks = (geos, n, tile, s0, s1, sink, o = {}) => geos.forEach((g0, i) => {
    const c = Math.max(1, Math.round(n / geos.length)), { g, a } = inst(g0, c, seed + i * 77 + tile, o.fixed), un = { uL: { value: new THREE.Vector4(tile, s0, s1, sink) }, uDn: { value: new THREE.Vector3(...(o.d || rk.d)) }, uTone: { value: new THREE.Vector2(...rk.tone) } }, defines = `${o.arch ? '#define ARCH\n' : ''}#define FACET ${(o.facet ?? (rk.cuts ? .45 : .0)).toFixed(2)}\n`;
    const x = add(g, mat(RV, RF, { uniforms: un, defines })); if (o.cast) { x.castShadow = true; x.customDepthMaterial = depth((o.arch ? '#define ARCH\n' : '') + RV, un); } if (o.solid) solid.push({ a, tile, s0, s1, sink, g0, d: o.d || rk.d });
  });
  const sh = (d, c, octa) => Array.from({ length: c }, (_, i) => own(sculpt(d, seed + d * 100 + i * 13, rk.cuts, rk.flat || 1, octa)));
  rocks(sh(0, 2, true), pick([360, 560, 1100]) * rk.amt, 46, .035, bio === 'dunes' ? .2 : .3, .12);
  rocks(sh(1, 3), pick([140, 190, 380]) * rk.amt, 210, .3, bio === 'dunes' ? 1 : 2.3, .18, { cast: det > 0, solid: true });
  rocks(sh(3, 2), pick([30, 50, 84]) * rk.big, 1500, 2.4, bio === 'ice' ? 17 : 13, .2, { cast: det > 0, solid: true });
  if (bio === 'alien') rocks([own(arch(seed))], 5, 4200, 34, 70, -.12, { arch: true, d: [2, 0, 0], facet: .25, cast: false, fixed(a) { a.set([.955, .925, .75, .2, .05, .81, .95, .43]); } });

  // ---- bitki örtüsü ----
  const veg = bio === 'terran' || bio === 'alien';
  if (veg) {
    const al = bio === 'alien', wind = /* glsl */`uniform float uTime;uniform vec2 uWind;vec2 sway(vec2 w,float h){float s=length(uWind)+.4;vec2 d=uWind/s;float g=vnoise(w*.06-d*uTime*(.5+s*.11));float f=vnoise(w*.9+uTime*1.9);return d*(g*g*1.3+.12*(f-.5))*min(s*.13,1.2)*h;}`;
    const GC = al ? /* glsl */`vec3 leaf(float n,float t,float r){return mix(mix(vec3(.06,.016,.055),vec3(.2,.05,.1),t),vec3(.03,.035,.09),step(.72,r)*.8)*(.7+.6*n);}` : /* glsl */`vec3 leaf(float n,float t,float r){vec3 c=mix(vec3(.04,.082,.012),vec3(.135,.15,.04),smoothstep(.35,.85,n+.3*(r-.5)));c=mix(c,c*vec3(1.5,1.3,.9),t*t);c*=mix(.42,1.15,t);float f=fract(r*57.);vec3 fl=f<.35?vec3(.75,.7,.55):f<.65?vec3(.7,.5,.06):f<.85?vec3(.32,.16,.6):vec3(.62,.07,.05);return mix(c,fl,step(.93,r)*smoothstep(.8,.95,t));}`;
    const VF = `${LG}${NOISE}${ENV}${CLIP}${SURF}${SHADE}${SUNP}varying vec3 vW,vN,vC;varying vec3 vQ;
      void main(){vec3 V=cameraPosition-vW;float dist=length(V);V/=max(dist,1e-3);vec3 N=normalize(vN);float sd=vQ.x*casterShadow(vW);if(sd>.01)sd*=sunMap(dist);
       vec3 col=shade(vC,N,V,sd,vQ.y,.75,.02);col+=vC*lampLight(vW,N);float th=pow(max(dot(-V,uSunDir),0.),4.);col+=vC*uSunColor*sd*vQ.z*(.18+1.5*th);gl_FragColor=vec4(applyFog(col,vW,cameraPosition),1.);}`;
    const GV = `${HEAD}${DET.replace(/float strata[\s\S]*$/, '')}${wind}${GC}attribute vec3 aC;varying vec3 vW,vN,vC;varying vec3 vQ;
      void main(){vec2 w=spot();float k;int l=lodAt(w,k);vec4 S=surfAt(w,l,k),Q=shadAt(w,l,k);float slope=1.-sqrt(max(1.-dot(S.xy,S.xy),0.)),d=length(w-uCtr),y=ground(w);vec3 p=vec3(w.x,y,w.y);
       float n=dtl(tD0,w,160.).a+.5*dtl(tD1,w,17.).a,pt=vnoise(w*.22);float sz=mix(uL.y,uL.z,aR.z*.6+.4*pt)*step(aR.w,${al ? '.25+S.z*1.1+pt*.4' : '.5+pt*.9'});
       if(slope>.2||y<${(level + 1.6).toFixed(2)}||y>380.||cleared(w,0.))sz=0.;sz*=1.-smoothstep(uL.x*.33,uL.x*.49,d);float wd=1.+d*.05,a=aR.w*97.;
       vec3 o=vec3(position.x*cos(a)-position.z*sin(a),position.y,position.x*sin(a)+position.z*cos(a));o.xz*=wd;o*=sz;o.xz+=sway(w,aC.z*sz*1.1)*aC.z;
       vec3 W=vec3(w.x,y,w.y)+o,WN=normalize(vec3(S.x*1.2,1.,S.y*1.2)+vec3(normal.x*cos(a)-normal.z*sin(a),0,normal.x*sin(a)+normal.z*cos(a))*.55);vW=W;vN=WN;vC=leaf(n,aC.y,aR.z);vQ=vec3(Q.x,Q.y*mix(.45,1.,aC.y),aC.y);${END}}`;
    const grass = (T, n, h0, h1, blades, w) => add(inst(own(tuft(blades, w, seed + T)), n, seed + 5 + T).g, mat(GV, VF, { uniforms: { uL: { value: new THREE.Vector4(T, h0, h1, 0) }, uDn: { value: new THREE.Vector3() } }, side: THREE.DoubleSide }));
    grass(pick([17, 24, 34]), pick([1300, 2000, 5200]), al ? .14 : .12, al ? .5 : .42, 5, al ? .05 : .036);
    if (det) grass(pick([0, 74, 120]), pick([0, 1500, 4200]), .3, .85, 5, .05);
    const TV = `${HEAD}${wind}attribute vec3 aC;varying vec3 vW,vN,vC;varying vec3 vQ;
      void main(){vec2 w=spot();float k;int l=lodAt(w,k);vec4 S=surfAt(w,l,k),Q=shadAt(w,l,k);float slope=1.-sqrt(max(1.-dot(S.xy,S.xy),0.)),d=length(w-uCtr),y=ground(w),sz=mix(uL.y,uL.z,aR.z);
       if(S.z*uDn.x+uDn.y<aR.w||slope>.3||y<${(level + 2.2).toFixed(2)}||y>390.+60.*aR.z||dot(w,w)<1600.||cleared(w,sz*.25))sz=0.;
       sz*=(1.-smoothstep(uL.x*.4,uL.x*.49,d))*smoothstep(uL.w*.8,uL.w,d+.01);float a=aR.w*97.,b=1.+.35*(fract(aR.w*13.)-.5);
       vec3 o=vec3(position.x*cos(a)-position.z*sin(a),0,position.x*sin(a)+position.z*cos(a))*sz*b;o.y=position.y*sz;o.xz+=sway(w,aC.z*aC.z)*sz*.045;
       vec3 W=vec3(w.x,y+bend(w)-.02*sz,w.y)+o,WN=normalize(vec3(normal.x*cos(a)-normal.z*sin(a),normal.y,normal.x*sin(a)+normal.z*cos(a)));vW=W;vN=WN;
       vec3 lf=${al ? 'mix(vec3(.035,.012,.045),vec3(.13,.03,.075),fract(aR.w*31.))' : 'mix(vec3(.014,.034,.012),vec3(.045,.068,.02),fract(aR.w*31.))'};vC=mix(lf*(.35+.9*aC.y),${al ? 'vec3(.05,.03,.04)' : 'vec3(.07,.05,.035)'},aC.x);${al ? 'vC+=vec3(.16,.03,.07)*step(.95,aC.y)*(1.-aC.x)*.5;' : ''}vQ=vec3(Q.x,Q.y*mix(.35,1.,aC.y),(1.-aC.x)*aC.y*${al ? '1.3' : '.8'});${END}}`;
    const near = 250, tree = (g0, n, tile, a, b, hide, dn, cast) => { const un = { uL: { value: new THREE.Vector4(tile, a, b, hide) }, uDn: { value: new THREE.Vector3(...dn, 0) } }, x = add(inst(own(g0), n, seed + n, null).g, mat(TV, VF, { uniforms: un, side: THREE.DoubleSide })); if (cast) { x.castShadow = true; x.customDepthMaterial = depth(TV, un); } };
    if (al) { tree(fan(seed), pick([50, 80, 170]), near * 2.04, 3, 11, 0, [.9, .02], det > 0); tree(fanSet(seed), pick([200, 280, 800]), 2600, 7, 13, near, [1, .03], false); }
    else { tree(conifer(seed), pick([110, 150, 420]), near * 2.04, 7, 21, 0, [1.05, .05], det > 0); tree(coniferSet(seed), pick([240, 270, 1000]), 3200, 13, 24, near, [1.1, .02], false); }
  }

  const slopeAt = (x, z) => { const e = 1, a = (heightAt(x + e, z) - heightAt(x - e, z)) / 2, b = (heightAt(x, z + e) - heightAt(x, z - e)) / 2; return 1 - 1 / Math.sqrt(1 + a * a + b * b); };
  return {
    update() {},
    // yaklaşık küre çarpışması: pos'u kayanın dışına iter
    collide(pos, r = .4) {
      let hit = false;
      for (const L of solid) for (let i = 0; i < L.a.length; i += 4) {
        const a = L.a, wx = (a[i] + Math.floor(pos.x / L.tile - a[i] + .5)) * L.tile, wz = (a[i + 1] + Math.floor(pos.z / L.tile - a[i + 1] + .5)) * L.tile, s = L.s0 + (L.s1 - L.s0) * a[i + 2] ** 4, dx = pos.x - wx, dz = pos.z - wz, R = s * .82 + r, d2 = dx * dx + dz * dz;
        if (d2 > R * R || (s > .35 && wx * wx + wz * wz < 484)) continue;
        if (kit.env.clear?.some((c) => Math.hypot(wx - c.x, wz - c.z) < c.r + s)) continue; raw(wx, wz, 0); const dn = L.d[0] + L.d[1] * F.a + L.d[2] * F.b; if (dn < a[i + 3]) continue;
        const y = heightAt(wx, wz); if (y < level - .3 || pos.y > y + s * .85 || slopeAt(wx, wz) > .34) continue;
        const d = Math.sqrt(d2) || 1e-3, m = (R - d) / d; pos.x += dx * m; pos.z += dz * m; hit = true;
      }
      return hit;
    },
  };
}
