import * as THREE from 'three';
import { rng } from '../core/util.js';
import { NOISE } from '../core/glsl.js';
// Asteroit kuşağı (yıldız etrafında döner), iki kuyruklu bir kuyruklu yıldız ve Dünya yörüngesinde istasyon.
const LIT = /* glsl */`varying vec3 vN,vW,vC;varying float vF;`;
export function createObjects(ctx, system) {
  const group = new THREE.Group(), d = ctx.quality.detail, u = { uTime: { value: 0 } }, trash = [];
  const keep = (x) => (trash.push(x), x); const rocks = []; let comet = null, station = null;
  function belt(R, W, H, n, sMin, sMax, tint, seed) {
    const r = rng(seed);
    for (let v = 0; v < 3; v++) {
      const g = keep(new THREE.IcosahedronGeometry(1, v === 0 ? 3 : 1)), p = g.attributes.position, a = new THREE.Vector3(), ph = v * 7.3;
      for (let i = 0; i < p.count; i++) { a.fromBufferAttribute(p, i); const k = 1 + .22 * Math.sin(a.x * 2.7 + ph) * Math.cos(a.y * 3.1 + ph) + .13 * Math.sin(a.z * 5.3 + ph * 2 + a.x * 4) + .05 * Math.sin(a.y * 13 + ph) * Math.sin(a.x * 11); p.setXYZ(i, a.x * k * 1.25, a.y * k * .8, a.z * k); }
      g.computeVertexNormals();
      const m = n / 3 | 0, ig = keep(new THREE.InstancedBufferGeometry()); ig.index = g.index; ig.attributes.position = g.attributes.position; ig.attributes.normal = g.attributes.normal;
      const A = new Float32Array(m * 4), B = new Float32Array(m * 4);
      for (let i = 0; i < m; i++) { const q = r() + r() - 1; A.set([r() * 6.2832, R + q * W, (r() + r() + r() - 1.5) * H * (1 - Math.abs(q) * .5), sMin + (sMax - sMin) * r() ** 7], i * 4); B.set([r() * 2 - 1, r() * 2 - 1, r() * 2 - 1, (r() - .5) * .5], i * 4); }
      ig.setAttribute('aA', new THREE.InstancedBufferAttribute(A, 4)); ig.setAttribute('aB', new THREE.InstancedBufferAttribute(B, 4)); ig.instanceCount = m;
      const mat = keep(new THREE.ShaderMaterial({ uniforms: { ...u, uTint: { value: new THREE.Color(tint) } },
        vertexShader: `${LIT} attribute vec4 aA,aB;uniform float uTime;
          vec3 rot(vec3 p,vec3 k,float a){float c=cos(a),s=sin(a);return p*c+cross(k,p)*s+k*dot(k,p)*(1.-c);}
          void main(){float an=aA.x+uTime*.0006*(1.+aB.w);vec3 c=vec3(cos(an)*aA.y,aA.z,sin(an)*aA.y);vec3 ax=normalize(aB.xyz+vec3(.01,.02,.03));float sp=uTime*aB.w+aA.x*9.;
          vec3 w=c+rot(position*aA.w,ax,sp);vN=rot(normal,ax,sp);vW=w;vC=position+aB.xyz*9.;float dist=length(cameraPosition-c);
          vF=1.-smoothstep(2200.,5200.,dist);gl_Position=vF<=0.?vec4(2.,2.,2.,1.):projectionMatrix*viewMatrix*vec4(w,1.);}`,
        fragmentShader: `${LIT}uniform vec3 uTint;${NOISE}
          void main(){float n=vnoise(vC*3.),m=vnoise(vC*11.);vec3 N=normalize(vN+(vec3(n,m,vnoise(vC*7.+4.))-.5)*.9);vec3 L=normalize(-vW);
          float l=max(dot(N,L),0.);vec3 al=uTint*(.45+.75*n)*(.7+.5*m);gl_FragColor=vec4(al*(l*2.6+.012)*vF,1.);}` }));
      const mesh = new THREE.Mesh(ig, mat); mesh.frustumCulled = false; group.add(mesh); rocks.push({ mesh, R, W });
    }
    // uzaktan görünen ince toz bandı
    const N = [2500, 5000, 9000][d], P = new Float32Array(N * 3); for (let i = 0; i < N; i++) { const a = r() * 6.2832, q = R + (r() + r() - 1) * W * 1.25; P.set([Math.cos(a) * q, (r() + r() + r() - 1.5) * H * 1.3, Math.sin(a) * q], i * 3); }
    const pg = keep(new THREE.BufferGeometry()); pg.setAttribute('position', new THREE.BufferAttribute(P, 3));
    const pts = new THREE.Points(pg, keep(new THREE.ShaderMaterial({ transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, uniforms: { uTint: { value: new THREE.Color(tint) } }, vertexShader: 'varying float a;void main(){vec4 m=modelViewMatrix*vec4(position,1.);float d=-m.z;a=smoothstep(900.,3500.,d)*(1.-smoothstep(15000.,42000.,d)*.7);gl_PointSize=clamp(2600./max(d,1.),1.2,2.2);gl_Position=projectionMatrix*m;}', fragmentShader: 'uniform vec3 uTint;varying float a;void main(){gl_FragColor=vec4(uTint*.42*a,1.);}' })));
    pts.frustumCulled = false; group.add(pts);
  }
  function makeComet() {
    const g = new THREE.Group(), pos = g.position; pos.set(-3600, 900, -4300);
    const nucleus = new THREE.Mesh(keep(new THREE.IcosahedronGeometry(9, 4)), keep(new THREE.ShaderMaterial({ vertexShader: `varying vec3 vP,vW;${NOISE}void main(){vP=position/9.;vec3 p=position*(.75+.5*vnoise(vP*1.6+3.))*vec3(1.5,.85,.9);vW=(modelMatrix*vec4(p,1.)).xyz;gl_Position=projectionMatrix*viewMatrix*vec4(vW,1.);}`,
      fragmentShader: `varying vec3 vP,vW;${NOISE}void main(){vec3 N=normalize(cross(dFdx(vW),dFdy(vW)));N=normalize(N+(vnoise(vP*14.)-.5)*.6);float l=max(dot(N,normalize(-vW)),0.);float n=fbm(vP*4.,4);vec3 c=mix(vec3(.05,.045,.04),vec3(.7,.8,.85),smoothstep(.52,.72,n));gl_FragColor=vec4(c*(l*2.4+.05),1.);}` })));
    const coma = new THREE.Mesh(keep(new THREE.PlaneGeometry(520, 520)), keep(new THREE.ShaderMaterial({ transparent: true, depthWrite: false, blending: THREE.AdditiveBlending, vertexShader: 'varying vec2 v;void main(){v=uv*2.-1.;vec4 m=modelViewMatrix*vec4(0.,0.,0.,1.);m.xy+=position.xy;gl_Position=projectionMatrix*m;}', fragmentShader: 'varying vec2 v;void main(){float r=length(v);float g=pow(max(1.-r,0.),3.);gl_FragColor=vec4(vec3(.45,.85,.75)*g*.7+vec3(1.)*exp(-r*22.)*.8,1.);}' })));
    g.add(nucleus, coma);
    const away = pos.clone().normalize();
    // iyon kuyruğu düz ve mavi, toz kuyruğu kavisli ve sarımsı
    [[9500, 300, 0x5a9cff, 0, .32], [7000, 900, 0xffdca8, .34, .24]].forEach(([L, W, col, bend, k]) => {
      const pg = keep(new THREE.PlaneGeometry(1, 1, 40, 1)), m = new THREE.Mesh(pg, keep(new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, blending: THREE.AdditiveBlending, uniforms: { ...u, uA: { value: away }, uL: { value: L }, uW: { value: W }, uC: { value: new THREE.Color(col) }, uB: { value: bend }, uK: { value: k } },
        vertexShader: 'uniform vec3 uA;uniform float uL,uW,uB;varying vec2 v;void main(){float s=position.x+.5;v=vec2(s,position.y*2.);vec3 side=normalize(cross(uA,vec3(0.,1.,0.)));vec3 c=(modelMatrix*vec4(0.,0.,0.,1.)).xyz+uA*s*uL+side*s*s*uL*uB;vec3 w=normalize(cross(uA+side*uB,cameraPosition-(modelMatrix*vec4(0.,0.,0.,1.)).xyz)+vec3(1e-5));gl_Position=projectionMatrix*viewMatrix*vec4(c+w*position.y*uW*(.25+s*1.9),1.);}',
        fragmentShader: `uniform vec3 uC;uniform float uTime,uK;varying vec2 v;${NOISE}void main(){float e=max(1.-v.y*v.y,0.);float n=fbm(vec2(v.x*7.-uTime*.12,v.y*5.),4);float a=e*e*pow(max(1.-v.x,0.),1.7)*(.35+1.1*n)*smoothstep(0.,.02,v.x);gl_FragColor=vec4(uC*a*uK*2.4,1.);}` })));
      m.frustumCulled = false; g.add(m);
    });
    group.add(g); return { g, away };
  }
  function makeStation() { // Dünya yörüngesinde küçük istasyon
    const g = new THREE.Group(), e = ctx.BODIES.earth, c = new THREE.Vector3(...e.pos);
    const mat = (col, panel) => keep(new THREE.ShaderMaterial({ side: THREE.DoubleSide, uniforms: { c: { value: new THREE.Color(col) }, p: { value: panel ? 1 : 0 } }, vertexShader: 'varying vec3 n,w,q;void main(){n=mat3(modelMatrix)*normal;q=position;w=(modelMatrix*vec4(position,1.)).xyz;gl_Position=projectionMatrix*viewMatrix*vec4(w,1.);}', fragmentShader: 'uniform vec3 c;uniform float p;varying vec3 n,w,q;void main(){vec3 N=normalize(n),V=normalize(cameraPosition-w),L=normalize(-w);if(dot(N,V)<0.)N=-N;vec2 f=abs(fract(q.xy*vec2(3.,3.))-.5);float g=mix(1.,.55+.45*smoothstep(.5,.46,max(f.x,f.y)),p);float s=pow(max(dot(N,normalize(L+V)),0.),60.);gl_FragColor=vec4(c*g*(max(dot(N,L),0.)*1.05+.03)+s*1.5,1.);}' }));
    const w = mat(0xb8bac0), s = mat(0x1c2c6a, 1), add = (geo, m, x, y, z, rx = 0, ry = 0, rz = 0) => { const o = new THREE.Mesh(keep(geo), m); o.position.set(x, y, z); o.rotation.set(rx, ry, rz); g.add(o); };
    add(new THREE.CylinderGeometry(.35, .35, 4.6, 14), w, 0, 0, 0, Math.PI / 2); add(new THREE.CylinderGeometry(.3, .3, 2.6, 14), w, 0, 0, -.6, 0, 0, Math.PI / 2); add(new THREE.BoxGeometry(11, .16, .16), w, 0, .5, 0);
    for (const x of [-5, -3.6, 3.6, 5]) add(new THREE.BoxGeometry(1.1, 5.4, .03), s, x, .5, 0, .5);
    add(new THREE.SphereGeometry(.42, 16, 12), w, 0, 0, 2.4);
    g.scale.setScalar(.5); group.add(g); const dir = c.clone().negate().normalize(); return { g, c, r: e.radius * 1.75, dir };
  }
  if (system.id === 'sol') { belt(13400, 900, 320, [600, 1100, 1900][d], 1.5, 46, 0x8a7e70, 5); comet = makeComet(); station = makeStation(); }
  if (system.id === 'crab') belt(1500, 500, 120, [300, 600, 900][d], 1, 16, 0x707888, 9);
  if (system.id === 'trappist') belt(5600, 500, 160, [500, 900, 1500][d], 1.5, 26, 0x7a5a50, 11);
  return { group, comet, station,
    update(dt, t) { u.uTime.value = t; const c = ctx.camera.position, cr = Math.hypot(c.x, c.z); for (const k of rocks) k.mesh.visible = Math.abs(cr - k.R) < k.W + 5200 && Math.abs(c.y) < 5400; if (station) { const a = Math.atan2(station.dir.z, station.dir.x) + .7 + t * .01; station.g.position.set(station.c.x + Math.cos(a) * station.r, station.c.y + Math.sin(a * 1.3) * 14, station.c.z + Math.sin(a) * station.r); station.g.rotation.y = -a; } },
    dispose() { trash.forEach((x) => x.dispose()); } };
}
