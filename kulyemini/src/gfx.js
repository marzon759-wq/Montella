// Grafik katmanı: HDR işleme, bloom, ışık huzmesi, alan derinliği, renk tonu, gökyüzü, ateş, parçacık, iz ve halkalar
import * as THREE from 'three';

export const QUALITY = {
  0: { px: .6, msaa: 0, shadow: 1024, lights: 2, bump: false, grass: .35, bloomDiv: 4, far: 62 },
  1: { px: .85, msaa: 0, shadow: 1024, lights: 3, bump: true, grass: .7, bloomDiv: 4, far: 80 },
  2: { px: 1.15, msaa: 4, shadow: 2048, lights: 4, bump: true, grass: 1, bloomDiv: 4, far: 105 },
};
export const C = h => new THREE.Color(h);
const V3 = THREE.Vector3;
export const G = { time: { value: 0 }, det: { value: null }, zem: { value: null }, wind: { value: 1 } };

const NOISE = `
float h21(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
float vn(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h21(i),h21(i+vec2(1,0)),f.x),mix(h21(i+vec2(0,1)),h21(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p){float a=.5,s=0.;for(int i=0;i<4;i++){s+=a*vn(p);p=p*2.03+17.;a*=.5;}return s;}`;
const BUMP = `
vec3 bumpN(vec3 N,float h,float k){vec3 sp=-vViewPosition;vec3 dx=dFdx(sp),dy=dFdy(sp);float hx=dFdx(h),hy=dFdy(h);
 vec3 R1=cross(dy,N),R2=cross(N,dx);float det=dot(dx,R1);vec3 g=sign(det)*(hx*R1+hy*R2);return normalize(abs(det)*N-k*g);}`;

// ---------------------------------------------------------------- malzeme yamaları
export function propMat(map, o = {}) {
  const Q = QUALITY[gfx.q];
  const m = gfx.q ? new THREE.MeshStandardMaterial({ map, roughness: o.rough ?? .88, metalness: 0 }) : new THREE.MeshLambertMaterial({ map });
  const u = { uTop: { value: C(o.top || '#ffffff') }, uTopA: { value: o.topA ?? 0 }, uTint: { value: C(o.tint || '#ffffff') }, uAO: { value: o.ao ?? .45 }, uGlow: { value: C(o.glow || '#000') } };
  m.onBeforeCompile = s => {
    Object.assign(s.uniforms, u, { uDet: G.det });
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying vec3 vWP;varying vec3 vWN;')
      .replace('#include <project_vertex>', '#include <project_vertex>\nvWP=(modelMatrix*vec4(transformed,1.)).xyz;vWN=normalize(mat3(modelMatrix)*objectNormal);');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying vec3 vWP;varying vec3 vWN;uniform sampler2D uDet;uniform vec3 uTop,uTint,uGlow;uniform float uTopA,uAO;' + (gfx.q ? BUMP : '')).replace('#include <lights_lambert_pars_fragment>', '#include <lights_lambert_pars_fragment>\n' + BUMP)
      .replace('#include <map_fragment>', `#include <map_fragment>
       vec3 bw=pow(abs(vWN),vec3(4.));bw/=(bw.x+bw.y+bw.z);
       vec3 dt=texture2D(uDet,vWP.zy*.21).rgb*bw.x+texture2D(uDet,vWP.xz*.21).rgb*bw.y+texture2D(uDet,vWP.xy*.21).rgb*bw.z;
       float dh=dt.g*.55+dt.b*.45;
       diffuseColor.rgb*=uTint*mix(.5,1.32,dh)*mix(.82,1.12,dt.r);
       float tt=smoothstep(.45,.8,vWN.y+(dt.r-.5)*.5)*uTopA;
       diffuseColor.rgb=mix(diffuseColor.rgb,uTop*(.75+.4*dt.b),tt);
       diffuseColor.rgb*=mix(1.-uAO,1.,smoothstep(-.1,2.2,vWP.y));`)
      .replace('#include <normal_fragment_maps>', '#include <normal_fragment_maps>\n' + (Q.bump ? 'normal=bumpN(normal,dh,.07);' : ''))
      .replace('#include <opaque_fragment>', 'outgoingLight+=uGlow*pow(1.-dt.g,6.)*1.5;\n#include <opaque_fragment>');
  };
  m.customProgramCacheKey = () => 'prop' + gfx.q;
  m.userData.u = u; return m;
}
export function terrainMat(o) {
  const Q = QUALITY[gfx.q];
  const m = gfx.q ? new THREE.MeshStandardMaterial({ roughness: o.rough ?? .95, metalness: 0 }) : new THREE.MeshLambertMaterial();
  const u = { a: { value: C(o.a) }, b: { value: C(o.b) }, p: { value: C(o.path) }, r: { value: C(o.rock) }, cob: { value: o.cobble ?? 0 }, lava: { value: C(o.lava || '#000') } };
  m.onBeforeCompile = s => {
    Object.assign(s.uniforms, { uA: u.a, uB: u.b, uP: u.p, uR: u.r, uCob: u.cob, uLava: u.lava, uZ: G.zem, uDet: G.det, uT: G.time });
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute float aPath;varying float vPath;varying vec3 vWP;varying vec3 vWN;')
      .replace('#include <project_vertex>', '#include <project_vertex>\nvWP=transformed;vWN=objectNormal;vPath=aPath;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying float vPath;varying vec3 vWP;varying vec3 vWN;uniform sampler2D uZ,uDet;uniform vec3 uA,uB,uP,uR,uLava;uniform float uCob,uT;' + (gfx.q ? BUMP : '')).replace('#include <lights_lambert_pars_fragment>', '#include <lights_lambert_pars_fragment>\n' + BUMP)
      .replace('#include <map_fragment>', `
       vec3 z1=texture2D(uZ,vWP.xz*.13).rgb,z2=texture2D(uZ,vWP.zx*.031+.37).rgb,d3=texture2D(uDet,vWP.xz*.05).rgb;
       float pm=smoothstep(.25,.75,vPath+(z1.r-.5)*.55+(z2.r-.5)*.4);
       vec3 base=mix(uA,uB,smoothstep(.3,.7,z2.r*.6+d3.r*.4))*(.55+.75*z1.r);
       float hg=mix(z1.b*.6+z1.r*.4,z1.g,uCob);
       vec3 pc=uP*mix(.6+.6*z1.r,.35+.85*z1.g,uCob)*(.8+.4*d3.r);
       vec3 col=mix(base,pc,pm);
       float sl=smoothstep(.9,.62,vWN.y);col=mix(col,uR*(.45+.8*d3.g),sl);
       float hh=mix(mix(z1.r,z1.b,.5),hg,pm);hh=mix(hh,d3.g*1.6,sl);
       diffuseColor.rgb=col;`)
      .replace('#include <normal_fragment_maps>', Q.bump ? 'normal=bumpN(normal,hh,.11);' : '')
      .replace('#include <opaque_fragment>', `float ck=pow(1.-texture2D(uDet,vWP.xz*.07+.2).g,5.);outgoingLight+=uLava*ck*(1.2+.8*sin(uT*1.3+vWP.x*.4+vWP.z*.3))*2.2;\n#include <opaque_fragment>`);
  };
  m.customProgramCacheKey = () => 'terr' + gfx.q; return m;
}
export function actorMat(src, o = {}) {
  const m = new THREE.MeshStandardMaterial({ map: src.map, roughness: o.rough ?? .62, metalness: o.metal ?? .12, side: THREE.DoubleSide });
  if (src.emissiveMap || (src.emissive && src.emissive.getHex())) { m.emissive = src.emissive.clone(); m.emissiveMap = src.emissiveMap; m.emissiveIntensity = 3; }
  const u = m.userData.u = { uRim: { value: C(o.rim || '#6688aa') }, uRimK: { value: o.rimK ?? .55 }, uTint: { value: C(o.tint || '#fff') }, uFlash: { value: 0 }, uFlashC: { value: C('#fff') }, uDis: { value: 0 }, uDisC: { value: C(o.dis || '#ff7a22') }, uHeat: { value: 0 }, uSat: { value: o.sat ?? 1 } };
  m.onBeforeCompile = s => {
    Object.assign(s.uniforms, u, { uDet: G.det, uT: G.time });
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying vec3 vOP;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvOP=position;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', '#include <common>\nvarying vec3 vOP;uniform sampler2D uDet;uniform vec3 uRim,uTint,uFlashC,uDisC;uniform float uRimK,uFlash,uDis,uHeat,uT,uSat;' + (gfx.q ? BUMP : '')).replace('#include <lights_lambert_pars_fragment>', '#include <lights_lambert_pars_fragment>\n' + BUMP)
      .replace('#include <map_fragment>', `#include <map_fragment>
       vec3 dt=texture2D(uDet,vOP.xy*.42+vOP.z*.3).rgb;diffuseColor.rgb*=uTint*(.95+.3*dt.b);
       diffuseColor.rgb=mix(vec3(dot(diffuseColor.rgb,vec3(.3,.6,.1))),diffuseColor.rgb,uSat);
       float dn=dt.r*.6+dt.b*.4;if(uDis>0.&&dn<uDis*1.15)discard;`)
      .replace('#include <normal_fragment_maps>', '')
      .replace('#include <opaque_fragment>', `
       float fr=pow(1.-saturate(dot(normal,normalize(vViewPosition))),2.6);
       outgoingLight+=uRim*fr*uRimK*(.55+.45*normal.y);
       outgoingLight+=uHeat*vec3(1.,.28,.05)*(pow(1.-dt.g,4.)*3.+fr*.8)*(.8+.2*sin(uT*7.));
       outgoingLight=mix(outgoingLight,uFlashC*2.2,uFlash);
       if(uDis>0.){float ed=smoothstep(uDis*1.15+.09,uDis*1.15,dn);outgoingLight+=uDisC*ed*6.;}
       #include <opaque_fragment>`);
  };
  m.customProgramCacheKey = () => 'actor' + gfx.q; return m;
}
export function ghostMat(src, color = '#7fd8ff', k = 1) {
  return new THREE.ShaderMaterial({
    transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, uniforms: { map: { value: src.map }, c: { value: C(color) }, k: { value: k }, uT: G.time },
    vertexShader: `#include <common>\n#include <skinning_pars_vertex>\nvarying vec3 vN,vV;varying vec2 vU;varying float vY;
     void main(){vU=uv;
     #include <beginnormal_vertex>
     #include <skinbase_vertex>
     #include <skinnormal_vertex>
     #include <begin_vertex>
     #include <skinning_vertex>
     vec4 mv=modelViewMatrix*vec4(transformed,1.);vN=normalize(normalMatrix*objectNormal);vV=normalize(-mv.xyz);vY=(modelMatrix*vec4(transformed,1.)).y;gl_Position=projectionMatrix*mv;}`,
    fragmentShader: `uniform sampler2D map;uniform vec3 c;uniform float k,uT;varying vec3 vN,vV;varying vec2 vU;varying float vY;
     void main(){float f=pow(1.-abs(dot(vN,vV)),1.6);float l=dot(texture2D(map,vU).rgb,vec3(.33));gl_FragColor=vec4(c*(f*1.5+l*.28)*k*(.85+.15*sin(vY*9.-uT*4.)),1.);}`
  });
}

// ---------------------------------------------------------------- gökyüzü
export function makeSky(o) {
  const mat = new THREE.ShaderMaterial({
    side: THREE.BackSide, depthWrite: false, fog: false,
    uniforms: { top: { value: C(o.top) }, mid: { value: C(o.mid) }, hor: { value: C(o.hor) }, moon: { value: new V3(...o.moon).normalize() }, mc: { value: C(o.moonC) }, ms: { value: o.moonS ?? 1 }, star: { value: o.stars ?? 1 }, cl: { value: o.clouds ?? .6 }, cc: { value: C(o.cloudC) }, aur: { value: C(o.aurora || '#000') }, uT: G.time, uDet: G.det },
    vertexShader: 'varying vec3 d;void main(){d=position;vec4 p=projectionMatrix*mat4(mat3(modelViewMatrix))*vec4(position,1.);gl_Position=p.xyww;}',
    fragmentShader: `varying vec3 d;uniform vec3 top,mid,hor,moon,mc,cc,aur;uniform float ms,star,cl,uT;uniform sampler2D uDet;${NOISE}
     void main(){vec3 v=normalize(d);float h=max(v.y,0.);
     vec3 c=mix(hor,mid,smoothstep(0.,.22,h));c=mix(c,top,smoothstep(.15,.75,h));
     vec2 q=v.xz/(v.y+.18);
     vec3 a=abs(v);vec2 sp=(a.x>a.y&&a.x>a.z?v.yz/v.x:a.y>a.z?v.xz/v.y:v.xy/v.z)*70.;vec2 si=floor(sp);float r=h21(si);
     float st=step(.965,r)*smoothstep(.35,.0,length(fract(sp)-.5))*(.5+.5*sin(uT*2.+r*90.));
     float md=dot(v,moon);
     float n=texture2D(uDet,q*.11+uT*.0016).r*.6+texture2D(uDet,q*.27-uT*.0024).r*.4;
     float cloud=smoothstep(.42,.78,n)*smoothstep(.02,.3,h)*cl;
     c+=st*star*(1.-cloud)*smoothstep(.05,.3,h);
     float disc=smoothstep(.9982-.0010*ms,.9986-.0004*ms,md);float cr=.72+.38*texture2D(uDet,(v.xy-moon.xy)*9.).r;
     c+=mc*disc*2.1*cr*(1.-cloud*.8);
     c+=mc*(pow(max(md,0.),220.)*.7+pow(max(md,0.),14.)*.17);
     c=mix(c,cc*(.55+1.1*pow(max(md,0.),6.)+.35*n),cloud*.85);
     float au=pow(max(0.,1.-abs(v.y-.34-.1*sin(v.x*5.+uT*.1)-.06*sin(v.z*9.-uT*.07))*4.5),2.)*texture2D(uDet,vec2(atan(v.x,v.z)*1.2+uT*.006,.3)).r;c+=aur*au*1.6;
     gl_FragColor=vec4(c,1.);}`
  });
  const s = new THREE.Mesh(new THREE.SphereGeometry(10, 32, 20), mat); s.frustumCulled = false; s.renderOrder = -10; return s;
}

// ---------------------------------------------------------------- ateş (tek çizim çağrısı)
export class Fires {
  constructor(list) { // {x,y,z,s,c}
    const g = new THREE.InstancedBufferGeometry(), b = new THREE.PlaneGeometry(1, 1.6); b.translate(0, .62, 0);
    g.index = b.index; g.setAttribute('position', b.attributes.position); g.setAttribute('uv', b.attributes.uv);
    const n = list.length, o = new Float32Array(n * 4), c = new Float32Array(n * 4);
    list.forEach((f, i) => { o.set([f.x, f.y, f.z, f.s], i * 4); const k = C(f.c || '#ff6a1c'); c.set([k.r, k.g, k.b, Math.random() * 50], i * 4) });
    this.o = new THREE.InstancedBufferAttribute(o, 4); g.setAttribute('aO', this.o); this.c = new THREE.InstancedBufferAttribute(c, 4); g.setAttribute('aC', this.c); g.instanceCount = n;
    this.mesh = new THREE.Mesh(g, new THREE.ShaderMaterial({
      transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, uniforms: { uT: G.time },
      vertexShader: `attribute vec4 aO,aC;varying vec2 vU;varying vec4 vC;void main(){vU=uv;vC=aC;vec3 r=normalize(vec3(viewMatrix[0][0],0.,viewMatrix[2][0]));
       vec3 p=aO.xyz+(r*position.x+vec3(0.,1.,0.)*position.y)*aO.w;gl_Position=projectionMatrix*viewMatrix*vec4(p,1.);}`,
      fragmentShader: `uniform float uT;varying vec2 vU;varying vec4 vC;${NOISE}
       void main(){vec2 u=vU;float t=uT*1.7+vC.w;float n=fbm(vec2(u.x*3.4+vC.w,u.y*2.6-t*1.5));float n2=fbm(vec2(u.x*7.,u.y*5.-t*2.4));
       float x=(u.x-.5)*2.+(n-.5)*.9*u.y;float w=mix(.62,.05,pow(u.y,.8));float f=smoothstep(w,w*.15,abs(x))*smoothstep(0.,.1,u.y)*smoothstep(1.,.35,u.y+(n2-.45)*.75);
       vec3 c=mix(vC.rgb*1.2,vec3(1.,.82,.45)*1.6,smoothstep(.25,.95,f)*smoothstep(.75,.1,u.y));gl_FragColor=vec4(c*f*1.7,1.);}`
    })); this.mesh.frustumCulled = false; this.mesh.renderOrder = 5;
  }
  scale(i, s) { this.o.array[i * 4 + 3] = s; this.o.needsUpdate = true }
  color(i, h) { const k = C(h); this.c.array.set([k.r, k.g, k.b], i * 4); this.c.needsUpdate = true }
}

// ---------------------------------------------------------------- parçacıklar
class PS {
  constructor(max, add) {
    this.max = max; this.n = 0; this.d = []; this.add = add;
    const g = this.g = new THREE.BufferGeometry(); const A = (k, s) => { const a = new THREE.BufferAttribute(new Float32Array(max * s), s); a.setUsage(THREE.DynamicDrawUsage); g.setAttribute(k, a); return a.array };
    this.p = A('position', 3); this.c = A('aC', 4); this.s = A('aS', 3);
    this.m = new THREE.Points(g, new THREE.ShaderMaterial({
      transparent: true, depthWrite: false, blending: add ? THREE.AdditiveBlending : THREE.NormalBlending, uniforms: { uDet: G.det, uH: gfx.uH },
      vertexShader: `attribute vec4 aC;attribute vec3 aS;varying vec4 vC;varying vec3 vS;uniform float uH;void main(){vC=aC;vS=aS;vec4 m=modelViewMatrix*vec4(position,1.);gl_Position=projectionMatrix*m;gl_PointSize=min(aS.x*uH*projectionMatrix[1][1]/max(.3,-m.z)*.5,uH*.9);}`,
      fragmentShader: `uniform sampler2D uDet;varying vec4 vC;varying vec3 vS;void main(){vec2 u=gl_PointCoord-.5;float cs=cos(vS.z),sn=sin(vS.z);u=mat2(cs,sn,-sn,cs)*u;float r=length(u)*2.;if(r>1.)discard;float a;
       if(vS.y<.5)a=pow(1.-r,2.2);else if(vS.y<1.5)a=smoothstep(1.,.1,r)*smoothstep(.25,.75,texture2D(uDet,u*.35+vS.z*.1).r+(1.-r)*.35);
       else if(vS.y<2.5)a=smoothstep(.34,.0,abs(u.y)*6.)*smoothstep(1.,.0,r);else a=smoothstep(1.,.8,r)*smoothstep(.55,.85,r);
       gl_FragColor=vec4(vC.rgb,vC.a*a);}`
    })); this.m.frustumCulled = false; this.m.renderOrder = add ? 7 : 6;
  }
  step(dt) {
    const { d, p, c, s } = this; let k = 0;
    for (let i = 0; i < d.length; i++) {
      const q = d[i]; q.t += dt; if (q.t >= q.life) continue; d[k++] = q;
      const dr = Math.exp(-q.drag * dt); q.vx *= dr; q.vy = q.vy * dr - q.g * dt; q.vz *= dr; q.x += q.vx * dt; q.y += q.vy * dt; q.z += q.vz * dt; q.r += q.vr * dt;
      if (q.floor !== undefined && q.y < q.floor) { q.y = q.floor; q.vy *= -.35; q.vx *= .6; q.vz *= .6 }
    }
    d.length = k; const n = Math.min(k, this.max);
    for (let i = 0; i < n; i++) {
      const q = d[i], t = q.t / q.life, f = Math.min(1, q.t / q.fin) * (1 - t * t * t), j = i * 3;
      p[j] = q.x; p[j + 1] = q.y; p[j + 2] = q.z; c[i * 4] = q.c.r + (q.c2.r - q.c.r) * t; c[i * 4 + 1] = q.c.g + (q.c2.g - q.c.g) * t; c[i * 4 + 2] = q.c.b + (q.c2.b - q.c.b) * t; c[i * 4 + 3] = q.a * f;
      s[j] = q.s + (q.s2 - q.s) * t; s[j + 1] = q.sh; s[j + 2] = q.r;
    }
    this.g.setDrawRange(0, n); if (n || this.last) for (const k of ['position', 'aC', 'aS']) { const a = this.g.attributes[k]; a.clearUpdateRanges(); a.addUpdateRange(0, n * a.itemSize); a.needsUpdate = true } this.last = n;
  }
}
const rnd = (a = 1) => (Math.random() * 2 - 1) * a; const _c = {}; const col = h => h.isColor ? h : (_c[h] ||= C(h));
export const fx = {
  emit(o) {
    const P = o.add === false ? gfx.psA : gfx.psB; let n = o.n ?? 10; if (gfx.q === 0) n = Math.ceil(n * .55);
    for (let i = 0; i < n; i++) {
      if (P.d.length >= P.max) { if (o.add === false) return; P.d.splice(0, 20) }
      const pr = o.r ?? .1; let vx = rnd(), vy = rnd(), vz = rnd(); const l = Math.hypot(vx, vy, vz) || 1, sp = (o.sp ?? 2) * (.35 + Math.random() * .65);
      vx = vx / l * sp + (o.v ? o.v.x : 0); vy = vy / l * sp * (o.flat ?? 1) + (o.v ? o.v.y : 0) + (o.up ?? 0) * (.5 + Math.random() * .5); vz = vz / l * sp + (o.v ? o.v.z : 0);
      const lf = (o.life ?? .6) * (.6 + Math.random() * .6), s = (o.s ?? .25) * (.6 + Math.random() * .7), ang = o.ring ? Math.random() * 6.283 : 0;
      P.d.push({ x: o.x + (o.ring ? Math.cos(ang) * o.ring : rnd(pr)), y: o.y + rnd(o.ry ?? pr), z: o.z + (o.ring ? Math.sin(ang) * o.ring : rnd(pr)), vx, vy, vz, t: 0, life: lf, s, s2: s * (o.grow ?? .2), c: col(o.c || '#ff9a3c'), c2: col(o.c2 || o.c || '#ff3a0c'), a: o.a ?? 1, sh: o.sh ?? 0, r: Math.random() * 6.28, vr: rnd(o.vr ?? 1), g: o.g ?? 0, drag: o.drag ?? 1.5, fin: o.fin ?? .03, floor: o.floor });
    }
  },
  sparks(p, c = '#ffb45a', n = 14) { this.emit({ x: p.x, y: p.y, z: p.z, n, c, c2: '#ff4a10', sp: 7, life: .45, s: .22, g: 12, sh: 0, drag: 2 }); this.emit({ x: p.x, y: p.y, z: p.z, n: 2, c, sp: 0, life: .14, s: 2.2, grow: 1.4, a: .8 }) },
  hit(p, c = '#ffe2b0') { this.sparks(p, c, 12); this.emit({ x: p.x, y: p.y, z: p.z, n: 5, c, sp: 5, life: .16, s: 1.7, sh: 2, a: .9, grow: .4 }) },
  bone(p) { this.emit({ x: p.x, y: p.y, z: p.z, n: 7, c: '#d8ccb0', c2: '#8a7d68', sp: 4, up: 2, life: .8, s: .16, g: 14, add: false, floor: p.fy ?? 0, grow: 1, drag: .6 }) },
  smoke(p, c = '#55504c', n = 8, s = 1.6) { this.emit({ x: p.x, y: p.y, z: p.z, n, r: .5, c, c2: c, sp: 1.2, up: .8, life: 1.5, s, grow: 2.2, sh: 1, a: .34, add: false, fin: .2, vr: .5 }) },
  embers(p, n = 20, r = 1, c = '#ff8a2c') { this.emit({ x: p.x, y: p.y, z: p.z, n, r, c, c2: '#ff2a04', sp: 1, up: 2.4, life: 1.6, s: .14, drag: .7, g: -.4 }) },
  soul(p, n = 20, c = '#8fe4ff') { this.emit({ x: p.x, y: p.y, z: p.z, n, r: .5, ry: .9, c, c2: '#2a6cff', sp: .6, up: 1.6, life: 1.8, s: .26, drag: .6, g: -.5 }) },
  burst(p, c = '#ff8a2c', k = 1) { this.emit({ x: p.x, y: p.y, z: p.z, n: 34 * k, c, c2: '#c01a00', sp: 9 * k, flat: .5, up: 2, life: .8, s: .5, drag: 3, sh: 1 }); this.emit({ x: p.x, y: p.y, z: p.z, n: 26 * k, c: '#ffd9a0', c2: c, sp: 12 * k, life: .6, s: .2, g: 9, drag: 1.4 }); this.emit({ x: p.x, y: p.y + .3, z: p.z, n: 1, c, sp: 0, life: .25, s: 8 * k, grow: 1.3, a: .8 }); this.smoke(p, '#3a302c', 10 * k, 2) },
  ring(p, r = 4, c = '#ffa04a', t = .5) { const m = ringPool[ringI++ % ringPool.length]; m.visible = true; m.position.set(p.x, p.y + .1, p.z); m.userData = { t: 0, life: t, r, mode: 0 }; m.material.uniforms.c.value.copy(col(c)); m.material.uniforms.mode.value = 0 },
  warn(p, r, t, c = '#ff2410') { const m = ringPool[ringI++ % ringPool.length]; m.visible = true; m.position.set(p.x, p.y + .12, p.z); m.userData = { t: 0, life: t, r, mode: 1 }; m.material.uniforms.c.value.copy(col(c)); m.material.uniforms.mode.value = 1; return m },
  flash(c = '#fff', a = .5, t = .35) { gfx.flash = { c: col(c), a, t, t0: t } },
  shake(a) { gfx.trauma = Math.min(1, gfx.trauma + a) },
};
const ringPool = []; let ringI = 0;

// ---------------------------------------------------------------- kılıç izi
export class Trail {
  constructor(color = '#ffb060', n = 16) {
    this.n = n; this.pts = []; this.on = false; const g = new THREE.BufferGeometry();
    this.pos = new Float32Array(n * 6); this.al = new Float32Array(n * 2); const uv = new Float32Array(n * 2), ix = [];
    for (let i = 0; i < n; i++) { uv[i * 2] = 0; uv[i * 2 + 1] = 1; if (i < n - 1) ix.push(i * 2, i * 2 + 1, i * 2 + 2, i * 2 + 1, i * 2 + 3, i * 2 + 2) }
    g.setAttribute('position', new THREE.BufferAttribute(this.pos, 3)); g.setAttribute('a', new THREE.BufferAttribute(this.al, 1)); g.setAttribute('v', new THREE.BufferAttribute(uv, 1)); g.setIndex(ix);
    this.mesh = new THREE.Mesh(g, new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending, uniforms: { c: { value: C(color) } }, vertexShader: 'attribute float a,v;varying float A,V;void main(){A=a;V=v;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}', fragmentShader: 'uniform vec3 c;varying float A,V;void main(){float e=pow(V,2.);gl_FragColor=vec4((c*e+vec3(1.)*pow(V,9.)*.8)*A*A*1.15,1.);}' }));
    this.mesh.frustumCulled = false; this.mesh.visible = false; this.mesh.renderOrder = 6;
  }
  push(a, b) { this.pts.unshift({ a: a.clone(), b: b.clone(), t: .16 }); if (this.pts.length > this.n) this.pts.pop() }
  step(dt) {
    for (const p of this.pts) p.t -= dt; while (this.pts.length && this.pts.at(-1).t <= 0) this.pts.pop();
    const k = this.pts.length; this.mesh.visible = k > 1; if (k < 2) return;
    for (let i = 0; i < this.n; i++) { const p = this.pts[Math.min(i, k - 1)]; this.pos.set([p.a.x, p.a.y, p.a.z, p.b.x, p.b.y, p.b.z], i * 6); this.al[i * 2] = this.al[i * 2 + 1] = i < k ? Math.max(0, p.t / .16) * (1 - i / this.n) : 0 }
    this.mesh.geometry.attributes.position.needsUpdate = true; this.mesh.geometry.attributes.a.needsUpdate = true;
  }
}

// ---------------------------------------------------------------- ortam parçacıkları (kar, kül, kor) – tümü GPU
export function ambient(o) {
  const n = Math.round((o.n || 500) * (gfx.q ? 1 : .5)), g = new THREE.BufferGeometry(), a = new Float32Array(n * 3); for (let i = 0; i < n * 3; i++) a[i] = Math.random();
  g.setAttribute('position', new THREE.BufferAttribute(a, 3));
  const m = new THREE.Points(g, new THREE.ShaderMaterial({
    transparent: true, depthWrite: false, blending: o.add ? THREE.AdditiveBlending : THREE.NormalBlending, uniforms: { uT: G.time, cam: gfx.uCam, c: { value: C(o.c) }, v: { value: new V3(...(o.v || [0, -1, 0])) }, s: { value: o.s || .1 }, uH: gfx.uH, al: { value: o.a ?? .8 } },
    vertexShader: `uniform float uT,s,uH;uniform vec3 cam,v;varying float A;void main(){vec3 B=vec3(34.,15.,34.);vec3 r=position;vec3 p=r*B+v*uT*(.6+.8*fract(r.x*17.))+vec3(sin(uT*.9+r.y*40.),sin(uT*.6+r.z*30.)*.4,cos(uT*.7+r.x*50.))*.8;
     vec3 c0=cam-B*vec3(.5,.35,.5);p=mod(p-c0,B)+c0;vec4 m=viewMatrix*vec4(p,1.);gl_Position=projectionMatrix*m;gl_PointSize=s*(.5+fract(r.z*31.))*uH*projectionMatrix[1][1]/max(.5,-m.z)*.5;
     A=smoothstep(.6,2.5,-m.z)*smoothstep(20.,11.,-m.z)*(.6+.4*sin(uT*3.+r.x*99.));}`,
    fragmentShader: 'uniform vec3 c;uniform float al;varying float A;void main(){float r=length(gl_PointCoord-.5)*2.;gl_FragColor=vec4(c,A*al*pow(max(0.,1.-r),1.5));}'
  })); m.frustumCulled = false; m.renderOrder = 4; return m;
}
export function mist(c, list, a = .25) { // yerde sürünen sis tabakaları
  const g = new THREE.InstancedBufferGeometry(), b = new THREE.PlaneGeometry(1, 1); b.rotateX(-Math.PI / 2); g.index = b.index; g.setAttribute('position', b.attributes.position); g.setAttribute('uv', b.attributes.uv);
  const o = new Float32Array(list.length * 4); list.forEach((l, i) => o.set(l, i * 4)); g.setAttribute('aO', new THREE.InstancedBufferAttribute(o, 4)); g.instanceCount = list.length;
  const m = new THREE.Mesh(g, new THREE.ShaderMaterial({
    transparent: true, depthWrite: false, side: THREE.DoubleSide, uniforms: { uT: G.time, c: { value: C(c) }, a: { value: a }, uDet: G.det },
    vertexShader: 'attribute vec4 aO;varying vec2 vU;varying vec3 W;varying float D;void main(){vU=uv;vec3 p=position*aO.w+aO.xyz;W=p;vec4 m=viewMatrix*vec4(p,1.);D=-m.z;gl_Position=projectionMatrix*m;}',
    fragmentShader: 'uniform sampler2D uDet;uniform float uT,a;uniform vec3 c;varying vec2 vU;varying vec3 W;varying float D;void main(){float n=texture2D(uDet,W.xz*.024+uT*vec2(.006,.003)).r*texture2D(uDet,W.xz*.041-uT*vec2(.004,.007)+.3).r;float e=smoothstep(1.,.35,length(vU-.5)*2.);gl_FragColor=vec4(c,smoothstep(.12,.55,n)*e*a*smoothstep(1.,5.,D));}'
  })); m.frustumCulled = false; m.renderOrder = 3; return m;
}
export function pillarLight(c, h = 6, r = .8) {
  const m = new THREE.Mesh(new THREE.CylinderGeometry(r * .8, r, h, 18, 1, true).translate(0, h / 2, 0), new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending, uniforms: { c: { value: C(c) }, k: { value: 1 }, uT: G.time }, vertexShader: 'varying vec2 u;varying vec3 n,v;void main(){u=uv;vec4 m=modelViewMatrix*vec4(position,1.);n=normalize(normalMatrix*normal);v=normalize(-m.xyz);gl_Position=projectionMatrix*m;}', fragmentShader: `uniform vec3 c;uniform float k,uT;varying vec2 u;varying vec3 n,v;${NOISE}void main(){float f=pow(abs(dot(n,v)),1.5);gl_FragColor=vec4(c*k*f*pow(1.-u.y,1.6)*(.5+.9*vn(vec2(u.x*14.,u.y*3.-uT*.8))),1.);}` }));
  m.renderOrder = 5; return m;
}

// ---------------------------------------------------------------- ana işleyici
const FSV = 'varying vec2 u;void main(){u=position.xy*.5+.5;gl_Position=vec4(position.xy,0.,1.);}';
const pass = (f, un) => new THREE.ShaderMaterial({ vertexShader: FSV, fragmentShader: f, uniforms: un, depthTest: false, depthWrite: false });
export const gfx = {
  q: 1, trauma: 0, flash: null, uH: { value: 720 }, uCam: { value: new V3() }, grade: null, dof: 0, focus: 8, dofCur: 0, fade: 0, fadeC: C('#000'), desat: 0, aberr: 0,
  init(canvas, q) {
    this.q = q; const r = this.r = new THREE.WebGLRenderer({ canvas, antialias: false, powerPreference: 'high-performance', stencil: false }); r.toneMapping = THREE.NoToneMapping; r.outputColorSpace = THREE.LinearSRGBColorSpace;
    r.shadowMap.enabled = true; r.shadowMap.type = THREE.PCFShadowMap; r.info.autoReset = false;
    this.scene = new THREE.Scene(); this.cam = new THREE.PerspectiveCamera(48, 16 / 9, .2, 400);
    this.quad = new THREE.Mesh(new THREE.BufferGeometry().setAttribute('position', new THREE.Float32BufferAttribute([-1, -1, 0, 3, -1, 0, -1, 3, 0], 3))); this.quad.frustumCulled = false; this.qs = new THREE.Scene(); this.qs.add(this.quad); this.qc = new THREE.Camera();
    this.mBright = pass(`varying vec2 u;uniform sampler2D t;uniform vec2 px;void main(){vec3 c=vec3(0.);c+=min(texture2D(t,u+px*vec2(-1.,-1.)).rgb,vec3(8.));c+=min(texture2D(t,u+px*vec2(1.,-1.)).rgb,vec3(8.));c+=min(texture2D(t,u+px*vec2(-1.,1.)).rgb,vec3(8.));c+=min(texture2D(t,u+px).rgb,vec3(8.));c*=.25;float l=max(c.r,max(c.g,c.b));gl_FragColor=vec4(c*smoothstep(.72,1.5,l),1.);}`, { t: { value: null }, px: { value: new THREE.Vector2() } });
    this.mCopy = pass('varying vec2 u;uniform sampler2D t;uniform vec2 px;void main(){gl_FragColor=(texture2D(t,u+px)+texture2D(t,u-px)+texture2D(t,u+px*vec2(1.,-1.))+texture2D(t,u+px*vec2(-1.,1.)))*.25;}', { t: { value: null }, px: { value: new THREE.Vector2() } });
    this.mBlur = pass('varying vec2 u;uniform sampler2D t;uniform vec2 d;void main(){vec3 c=texture2D(t,u).rgb*.227;c+=(texture2D(t,u+d*1.385).rgb+texture2D(t,u-d*1.385).rgb)*.316;c+=(texture2D(t,u+d*3.231).rgb+texture2D(t,u-d*3.231).rgb)*.0703;gl_FragColor=vec4(c,1.);}', { t: { value: null }, d: { value: new THREE.Vector2() } });
    this.mRays = pass('varying vec2 u;uniform sampler2D t;uniform vec3 s;void main(){vec2 d=(u-s.xy)*.055;vec2 p=u;vec3 c=vec3(0.);float w=1.;for(int i=0;i<14;i++){p-=d;c+=texture2D(t,p).rgb*w;w*=.9;}gl_FragColor=vec4(c*.11*s.z,1.);}', { t: { value: null }, s: { value: new V3() } });
    this.mOut = pass(`varying vec2 u;uniform sampler2D t,b1,b2,ry,bl,dp;uniform float T,bk,ex,sat,con,vig,dof,foc,near,far,fa,fade,ab,des;uniform vec3 sh,hi,fc,fdc;
     float lin(float d){float z=d*2.-1.;return 2.*near*far/(far+near-z*(far-near));}
     vec3 aces(vec3 x){return clamp((x*(2.51*x+.03))/(x*(2.43*x+.59)+.14),0.,1.);}
     void main(){vec2 c0=u-.5;vec3 c;if(ab>.001){c=vec3(texture2D(t,u+c0*ab*.03).r,texture2D(t,u).g,texture2D(t,u-c0*ab*.03).b);}else c=texture2D(t,u).rgb;
     if(dof>.01){float z=lin(texture2D(dp,u).r);float k=z<foc?smoothstep(foc*.72,foc*.25,z):smoothstep(foc*1.25,foc*3.2,z);c=mix(c,texture2D(bl,u).rgb,k*dof*.92);}
     c+=(texture2D(b1,u).rgb*.55+texture2D(b2,u).rgb*.75)*bk+texture2D(ry,u).rgb;
     c=aces(c*ex);c=pow(c,vec3(1./2.2));float l=dot(c,vec3(.299,.587,.114));
     c*=mix(sh,hi,smoothstep(.05,.75,l));c=mix(vec3(l),c,sat*(1.-des));c=mix(c,c*c*(3.-2.*c),con);
     c*=1.-vig*smoothstep(.28,.85,length(c0*vec2(1.,.82)));c+=(fract(sin(dot(u*917.+T,vec2(12.9898,78.233)))*43758.5453)-.5)*.028;
     c=mix(c,fc,fa);c=mix(c,fdc,fade);gl_FragColor=vec4(c,1.);}`, { t: { value: null }, b1: { value: null }, b2: { value: null }, ry: { value: null }, bl: { value: null }, dp: { value: null }, T: { value: 0 }, bk: { value: 1 }, ex: { value: 1 }, sat: { value: 1 }, con: { value: .2 }, vig: { value: .5 }, dof: { value: 0 }, foc: { value: 8 }, near: { value: .2 }, far: { value: 400 }, fa: { value: 0 }, fade: { value: 0 }, ab: { value: 0 }, des: { value: 0 }, sh: { value: C('#fff') }, hi: { value: C('#fff') }, fc: { value: C('#fff') }, fdc: { value: C('#000') } });
    const rg = new THREE.PlaneGeometry(2, 2); rg.rotateX(-Math.PI / 2);
    for (let i = 0; i < 16; i++) { const m = new THREE.Mesh(rg, new THREE.ShaderMaterial({ transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, uniforms: { c: { value: C('#fff') }, t: { value: 0 }, mode: { value: 0 }, uDet: G.det }, vertexShader: 'varying vec2 u;void main(){u=uv*2.-1.;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}', fragmentShader: `uniform vec3 c;uniform float t,mode;uniform sampler2D uDet;varying vec2 u;void main(){float r=length(u);if(r>1.)discard;float n=texture2D(uDet,u*.5).r;float a;
      if(mode<.5){float e=t;a=smoothstep(e-.3,e,r)*smoothstep(e+.02,e-.02,r)*(1.-t)*2.2*(.5+n);}else{a=smoothstep(.93,.985,r)*1.4+smoothstep(t+.01,t-.03,r)*(.28+.25*n)+.1;a*=smoothstep(0.,.08,t);}gl_FragColor=vec4(c*a,1.);}` })); m.visible = false; m.renderOrder = 4; ringPool.push(m) }
    this.psA = new PS(700, false); this.psB = new PS(1800, true);
    this.resize(); addEventListener('resize', () => this.resize());
  },
  resize() {
    const W = innerWidth, H = innerHeight, Q = QUALITY[this.q]; const pr = Math.min(devicePixelRatio || 1, 2.5) * (this.q === 0 ? .55 : this.q === 1 ? .8 : .9); const k = Math.min(pr, (this.q === 0 ? 620 : this.q === 1 ? 800 : 1080) / H) * (this.rs ?? 1);
    this.r.setPixelRatio(1); const w = Math.max(2, Math.round(W * k)), h = Math.max(2, Math.round(H * k)); this.w = w; this.h = h; this.r.setSize(w, h, false); this.uH.value = h; this.cam.aspect = W / H; this.cam.updateProjectionMatrix();
    for (const k of ['rt', 'a1', 'a2', 'b1', 'b2', 'rr', 'bl', 'bl2']) this[k]?.dispose();
    const mk = (d, o) => new THREE.WebGLRenderTarget(Math.max(1, w / d | 0), Math.max(1, h / d | 0), { type: THREE.HalfFloatType, depthBuffer: false, ...o });
    this.rt = mk(1, { depthBuffer: true, samples: Q.msaa }); this.rt.depthTexture = new THREE.DepthTexture(w, h); this.a1 = mk(4); this.a2 = mk(4); this.b1 = mk(12); this.b2 = mk(12); this.rr = mk(4); this.bl = mk(2.5); this.bl2 = mk(2.5);
  },
  fs(m, t) { this.quad.material = m; this.r.setRenderTarget(t); this.r.render(this.qs, this.qc) },
  attach(scene) { ringPool.forEach(m => { scene.add(m); m.visible = false }); this.psA.d.length = this.psB.d.length = 0; scene.add(this.psA.m, this.psB.m) },
  step(dt) {
    this.psA.step(dt); this.psB.step(dt); this.trauma = Math.max(0, this.trauma - dt * 1.5);
    for (const m of ringPool) if (m.visible) { const d = m.userData; d.t += dt; const t = d.t / d.life; if (t >= 1) { m.visible = false; continue } m.scale.setScalar(d.r); m.material.uniforms.t.value = d.mode ? t : 1 - (1 - t) ** 2 }
  },
  render(dt) {
    const { r, rt, mOut } = this; G.time.value += dt; this.uCam.value.copy(this.cam.position); r.info.reset();
    r.setRenderTarget(rt); r.render(this.scene, this.cam);
    const u = (m, t, x, y) => { m.uniforms.t.value = t; m.uniforms[m.uniforms.px ? 'px' : 'd'].value.set(x, y); return m };
    this.fs(u(this.mBright, rt.texture, 1 / this.w, 1 / this.h), this.a1);
    this.fs(u(this.mBlur, this.a1.texture, 4 / this.w, 0), this.a2); this.fs(u(this.mBlur, this.a2.texture, 0, 4 / this.h), this.a1);
    this.fs(u(this.mCopy, this.a1.texture, 4 / this.w, 4 / this.h), this.b1); this.fs(u(this.mBlur, this.b1.texture, 12 / this.w, 0), this.b2); this.fs(u(this.mBlur, this.b2.texture, 0, 12 / this.h), this.b1);
    const g = this.grade || {}, O = mOut.uniforms; let rs = 0;
    if (g.sun && this.q > 0) { const s = this._s ||= new V3(); s.copy(g.sun).multiplyScalar(200).add(this.cam.position).project(this.cam); if (s.z < 1) { rs = Math.max(0, 1 - Math.hypot(s.x, s.y) * .55) * (g.rays ?? 1); this.mRays.uniforms.s.value.set(s.x * .5 + .5, s.y * .5 + .5, rs); } }
    this.mRays.uniforms.s.value.z = rs; if (rs > 0) { this.mRays.uniforms.t.value = this.a1.texture; this.fs(this.mRays, this.rr) } else if (!this._rc) { this.mRays.uniforms.t.value = this.a1.texture; this.fs(this.mRays, this.rr) } this._rc = rs <= 0;
    this.dofCur += (this.dof - this.dofCur) * Math.min(1, dt * 5); const df = this.q > 0 ? this.dofCur : 0;
    if (df > .01) { this.fs(u(this.mCopy, rt.texture, 1.2 / this.w, 1.2 / this.h), this.bl); this.fs(u(this.mBlur, this.bl.texture, 2.8 / this.w, 0), this.bl2); this.fs(u(this.mBlur, this.bl2.texture, 0, 2.8 / this.h), this.bl) }
    O.t.value = rt.texture; O.b1.value = this.a1.texture; O.b2.value = this.b1.texture; O.ry.value = this.rr.texture; O.bl.value = this.bl.texture; O.dp.value = rt.depthTexture;
    O.T.value = G.time.value % 10; O.dof.value = df; O.foc.value = this.focus; O.near.value = this.cam.near; O.far.value = this.cam.far; O.bk.value = g.bloom ?? 1; O.ex.value = g.ex ?? 1; O.sat.value = g.sat ?? 1; O.con.value = g.con ?? .3; O.vig.value = g.vig ?? .6; if (g.sh) O.sh.value.set(g.sh); if (g.hi) O.hi.value.set(g.hi);
    if (this.flash) { this.flash.t -= dt; if (this.flash.t <= 0) this.flash = null } O.fa.value = this.flash ? this.flash.a * this.flash.t / this.flash.t0 : 0; if (this.flash) O.fc.value.copy(this.flash.c);
    O.fade.value = this.fade; O.fdc.value.copy(this.fadeC); this.aberr = Math.max(0, this.aberr - dt * 2); O.ab.value = this.aberr + this.trauma * .5; O.des.value = this.desat;
    this.fs(mOut, null);
  }
};
