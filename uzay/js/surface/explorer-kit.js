import * as THREE from 'three';
import { NOISE, ENV } from '../core/glsl.js';

// Tek ağda toplanan parça yapıcısı: konum, normal, renk, aMat (pürüz, metal, ışıma, doku), isteğe bağlı kemik ağırlığı.
// aMat.z: 0 yok · 1 daima yanan gösterge · 2 fener/far camı.  aMat.w: >0 kumaş kırışığı, <0 panel çizgisi (hücre = −w metre)
const _v = new THREE.Vector3(), _n = new THREE.Vector3(), _a = new THREE.Vector3(), _b = new THREE.Vector3(), _c = new THREE.Color();
export function createKit(skinned = false) {
  const P = [], N = [], C = [], M = [], SI = [], SW = [], I = [];
  const lin = (c) => (Array.isArray(c) ? c : _c.set(c).toArray());
  const vert = (p, n, c, m, w) => { P.push(p.x, p.y, p.z); N.push(n.x, n.y, n.z); C.push(...c); M.push(...m); if (skinned) { const s = typeof w === 'function' ? w(p) : [w ?? 0, 0, 1]; SI.push(s[0], s[1], 0, 0); SW.push(s[2], 1 - s[2], 0, 0); } };
  const kit = {
    get tris() { return I.length / 3; },
    // Hazır geometri ekle
    add(g, { at, rot, scale, c = 0xffffff, m = [.6, 0, 0, 0], w, mat } = {}) {
      const base = P.length / 3, X = mat || new THREE.Matrix4().compose(new THREE.Vector3(...(at || [0, 0, 0])), new THREE.Quaternion().setFromEuler(new THREE.Euler(...(rot || [0, 0, 0]))), new THREE.Vector3(...(scale ? (Array.isArray(scale) ? scale : [scale, scale, scale]) : [1, 1, 1])));
      const nm = new THREE.Matrix3().getNormalMatrix(X), p = g.attributes.position, n = g.attributes.normal, col = lin(c), flip = X.determinant() < 0;
      for (let i = 0; i < p.count; i++) vert(_v.fromBufferAttribute(p, i).applyMatrix4(X), _n.fromBufferAttribute(n, i).applyMatrix3(nm).normalize(), col, m, w);
      const ix = g.index ? g.index.array : [...Array(p.count).keys()];
      for (let i = 0; i < ix.length; i += 3) I.push(base + ix[i], base + ix[i + (flip ? 2 : 1)], base + ix[i + (flip ? 1 : 2)]);
      g.dispose(); return kit;
    },
    // Izgara yüzey: f(u,v,out) -> konum, u,v 0..1; normaller sonlu farkla; ref: dış yönü belirleyen iç nokta
    grid(f, nu, nv, { c = 0xffffff, m = [.6, 0, 0, 0], w, ref = [0, 0, 0] } = {}) {
      const base = P.length / 3, cf = typeof c === 'function' ? c : null, col = cf ? null : lin(c), R = new THREE.Vector3(...ref), e = 1e-3; let sign = 0;
      const nor = (u, v, p, out) => { f(Math.min(1, u + e), v, _a); f(Math.max(0, u - e), v, out); _a.sub(out); f(u, Math.min(1, v + e), _b); f(u, Math.max(0, v - e), out); _b.sub(out); out.crossVectors(_a, _b); if (out.lengthSq() < 1e-16) out.copy(p).sub(R).multiplyScalar(sign || 1); return out.normalize(); };
      f(.47, .53, _v); nor(.47, .53, _v, _n); sign = _n.dot(_v.clone().sub(R)) < 0 ? -1 : 1;
      for (let j = 0; j <= nv; j++) for (let i = 0; i <= nu; i++) { const u = i / nu, v = j / nv; f(u, v, _v); nor(u, v, _v, _n).multiplyScalar(sign); vert(_v, _n, cf ? lin(cf(u, v, _v)) : col, m, w); }
      for (let j = 0; j < nv; j++) for (let i = 0; i < nu; i++) { const a = base + j * (nu + 1) + i, b = a + 1, d = a + nu + 1, q = d + 1; if (sign > 0) I.push(a, b, d, b, q, d); else I.push(a, d, b, b, d, q); }
      return kit;
    },
    // Halkalardan gövde: r = [y, cx, cz, rx, rz, renk?, mat?]; süper elips üssü e. mat: sonradan uygulanan matris
    loft(rings, { seg = 18, e = 2, c = 0xffffff, m = [.8, 0, 0, 1], w, mat, wLocal } = {}) {
      const base = P.length / 3, nr = rings.length, pts = rings.map((r) => { const a = []; for (let j = 0; j <= seg; j++) { const t = j / seg * Math.PI * 2, x = Math.cos(t), z = Math.sin(t), k = Math.pow(Math.pow(Math.abs(x), e) + Math.pow(Math.abs(z), e), -1 / e); a.push(new THREE.Vector3(r[1] + x * k * r[3], r[0], r[2] + z * k * r[4])); } return a; });
      const nm = mat && new THREE.Matrix3().getNormalMatrix(mat), far = (i, d) => { let k = i; while (k + d >= 0 && k + d < nr) { k += d; if (Math.abs(rings[k][0] - rings[i][0]) + Math.abs(rings[k][3] - rings[i][3]) + Math.abs(rings[k][4] - rings[i][4]) > 2e-3) break; } return k; };
      let cc = lin(c), mm = m; const up = Math.sign(rings[nr - 1][0] - rings[0][0]) || 1;
      for (let i = 0; i < nr; i++) {
        const r = rings[i]; if (r[5] != null) cc = lin(r[5]); if (r[6]) mm = r[6]; const lo = far(i, -1), hi = far(i, 1);
        for (let j = 0; j <= seg; j++) {
          const p = pts[i][j]; _a.copy(pts[i][(j + 1) % seg]).sub(pts[i][(j + seg - 1) % seg]); _b.copy(pts[hi][j]).sub(pts[lo][j]).multiplyScalar(up); _n.crossVectors(_b, _a);
          if (_n.lengthSq() < 1e-14) _n.set(0, i < nr / 2 ? -up : up, 0); _n.normalize(); _v.copy(p);
          const ww = wLocal ? wLocal(p) : w; if (mat) { _v.applyMatrix4(mat); _n.applyMatrix3(nm).normalize(); } vert(_v, _n, cc, mm, ww);
        }
      }
      for (let i = 0; i < nr - 1; i++) for (let j = 0; j < seg; j++) { const a = base + i * (seg + 1) + j, b = a + 1, d = a + seg + 1, q = d + 1; if (up > 0) I.push(a, d, b, b, d, q); else I.push(a, b, d, b, q, d); }
      return kit;
    },
    rbox(w, h, d, r, o) { return kit.add(roundBox(w, h, d, r), o); },
    tube(points, r, o = {}) { return kit.add(new THREE.TubeGeometry(new THREE.CatmullRomCurve3(points.map((p) => new THREE.Vector3(...p)), !!o.closed), o.n || 14, r, o.s || 6, !!o.closed), o); },
    // Türk bayrağı yaması (xy düzleminde, +z yönüne bakar; genişlik W)
    flag(W, X, w) {
      const red = [.42, .01, .012], wh = [.62, .62, .62], m = [.75, 0, 0, 0], at = (x, y, z) => X.clone().multiply(new THREE.Matrix4().makeTranslation(x, y, z));
      kit.add(new THREE.PlaneGeometry(W, W * .667), { mat: X, c: red, m, w });
      const s = new THREE.Shape(); s.absarc(0, 0, W * .167, .62, Math.PI * 2 - .62, false); s.absarc(W * .042, 0, W * .133, Math.PI * 2 - .82, .82, true);
      kit.add(new THREE.ShapeGeometry(s, 10), { mat: at(-W * .12, 0, W * .012), c: wh, m, w });
      const t = new THREE.Shape(); for (let i = 0; i < 10; i++) { const a = Math.PI + i * Math.PI / 5, q = W * (i % 2 ? .032 : .083); t[i ? 'lineTo' : 'moveTo'](Math.cos(a) * q, Math.sin(a) * q); }
      return kit.add(new THREE.ShapeGeometry(t), { mat: at(W * .115, 0, W * .012), c: wh, m, w });
    },
    // "UFUK" yazısı, çubuklardan; H harf yüksekliği
    label(H, X, c, w) {
      const s = H * .17, L = H * .62, bars = { U: [[0, H / 2, s, H], [L - s, H / 2, s, H], [(L - s) / 2, s / 2, L, s]], F: [[0, H / 2, s, H], [(L - s) / 2, H - s / 2, L, s], [(L - s) * .42, H * .52, L * .84, s]], K: [[0, H / 2, s, H], [L * .42, H * .73, s, H * .66, -.72], [L * .42, H * .27, s, H * .66, .72]] };
      [...'UFUK'].forEach((ch, i) => bars[ch].forEach((b) => kit.add(new THREE.PlaneGeometry(b[2], b[3]), { mat: X.clone().multiply(new THREE.Matrix4().makeRotationZ(b[4] || 0).setPosition(b[0] + (i - 2) * L * 1.38 + L * .2, b[1] - H / 2, 0)), c, m: [.6, 0, 0, 0], w })));
      return kit;
    },
    build() {
      const g = new THREE.BufferGeometry(), f = (n, a, k) => g.setAttribute(n, new THREE.Float32BufferAttribute(a, k));
      f('position', P, 3); f('normal', N, 3); f('color', C, 3); f('aMat', M, 4);
      if (skinned) { g.setAttribute('skinIndex', new THREE.Uint16BufferAttribute(SI, 4)); f('skinWeight', SW, 4); }
      g.setIndex(I); g.computeBoundingSphere(); return g;
    },
  };
  return kit;
}
export function roundBox(w, h, d, r) {
  if (r <= .0125) return new THREE.BoxGeometry(w, h, d); // küçük parçada pah gerekmez
  const g = new THREE.BoxGeometry(2, 2, 2, 3, 3, 3), p = g.attributes.position, n = g.attributes.normal, H = [w / 2, h / 2, d / 2]; r = Math.min(r, w / 2.01, h / 2.01, d / 2.01);
  for (let i = 0; i < p.count; i++) {
    const v = [p.getX(i), p.getY(i), p.getZ(i)].map((x, k) => (Math.abs(x) > .9 ? Math.sign(x) * H[k] : Math.sign(x) * (H[k] - r))), q = v.map((x, k) => Math.max(-(H[k] - r), Math.min(H[k] - r, x)));
    _v.set(v[0] - q[0], v[1] - q[1], v[2] - q[2]).normalize(); p.setXYZ(i, q[0] + _v.x * r, q[1] + _v.y * r, q[2] + _v.z * r); n.setXYZ(i, _v.x, _v.y, _v.z);
  }
  return g;
}

// Işık alan ortak malzeme: MeshStandard + kumaş/panel ayrıntısı, toz, zemin sekmesi, sahte ortam yansıması, ortak sis
export function gearMaterial(env, u, { dust = 1, dustBase = 0 } = {}) {
  const mat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 1, metalness: 1, fog: false });
  const own = { ...u, uDustAmt: { value: dust }, uDustBase: { value: dustBase } };
  mat.userData.u = own;
  mat.onBeforeCompile = (s) => {
    Object.assign(s.uniforms, env.u, own);
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nattribute vec4 aMat;varying vec4 vMat;varying vec3 vObj,vWP;')
      .replace('#include <project_vertex>', `#include <project_vertex>
        vMat=aMat;vObj=position;
        #ifdef USE_INSTANCING
        vWP=(modelMatrix*instanceMatrix*vec4(transformed,1.)).xyz;
        #else
        vWP=(modelMatrix*vec4(transformed,1.)).xyz;
        #endif`);
    s.fragmentShader = s.fragmentShader.replace('#include <common>', `#include <common>
      varying vec4 vMat;varying vec3 vObj,vWP;uniform vec3 uBounce,uDirtCol;uniform float uLampOn,uDirt,uDustAmt,uDustBase;
      ${NOISE}${ENV}
      float gH;
      float line1(float x,float c){return abs(fract(x/c+.5)-.5)*c;}`)
      .replace('#include <color_fragment>', `#include <color_fragment>
        gH=0.;float cav=1.;
        if(vMat.w>0.){
          float n1=vnoise(vObj*vec3(19.,34.,19.)),n2=vnoise(vObj*vec3(47.,70.,47.)+7.);
          float f=1.-abs(n1*2.-1.);gH=(f*f*.0075+n2*.0022)*vMat.w;cav=mix(.86,1.04,smoothstep(.05,.8,f*.75+n2*.3));
          vec2 wv=abs(fract(vObj.xy*210.)-.5);gH+=(wv.x+wv.y)*.00016*smoothstep(.0035,.0008,fwidth(vObj.y));
        }else if(vMat.w<0.){
          float c=-vMat.w;vec3 an=abs(normalize(cross(dFdx(vObj),dFdy(vObj))+vec3(1e-9)));
          float a=line1(vObj.y,c),b=an.x>an.z?line1(vObj.z,c*1.37):line1(vObj.x,c*1.37);if(an.y>.8)a=line1(vObj.z,c);
          float w=max(fwidth(vObj.y)+fwidth(vObj.x)+fwidth(vObj.z),.001),g=min(a,b);
          float ln=1.-smoothstep(.0025,.0035+w,g);cav=1.-ln*.55*min(1.,.012/w);
          float sc=vnoise(vObj*9.)*.6+vnoise(vObj*31.)*.4;cav*=.88+.2*sc;gH=-ln*.0015;
        }
        diffuseColor.rgb*=cav;
        float du=0.;
        if(vMat.z<.5){float dn=vnoise(vObj*13.)*.55+vnoise(vObj*41.)*.45;
          float lo=smoothstep(.95*uDustAmt,.02,vObj.y+(dn-.5)*.5)*(1.-uDustBase)+uDustBase;
          du=clamp(uDirt*lo*(.45+dn*.9),0.,.85)*(vMat.y>.5?.55:1.);diffuseColor.rgb=mix(diffuseColor.rgb,uDirtCol,du);}`)
      .replace('#include <roughnessmap_fragment>', 'float roughnessFactor=mix(vMat.x,.95,du);')
      .replace('#include <metalnessmap_fragment>', 'float metalnessFactor=vMat.y*(1.-du);')
      .replace('#include <normal_fragment_maps>', `#include <normal_fragment_maps>
        {vec3 sx=dFdx(-vViewPosition),sy=dFdy(-vViewPosition);vec3 r1=cross(sy,normal),r2=cross(normal,sx);float det=dot(sx,r1);
        vec3 gr=sign(det)*(dFdx(gH)*r1+dFdy(gH)*r2);vec3 nn=abs(det)*normal-gr*.62;if(dot(nn,nn)>1e-20)normal=normalize(nn);}`)
      .replace('#include <emissivemap_fragment>', `#include <emissivemap_fragment>
        if(vMat.z>1.5)totalEmissiveRadiance+=vColor*(uLampOn*22.);else if(vMat.z>.5)totalEmissiveRadiance+=vColor*(1.6+uNight*2.);`)
      .replace('#include <lights_fragment_end>', `#include <lights_fragment_end>
        {vec3 nW=inverseTransformDirection(normal,viewMatrix),vW=normalize(cameraPosition-vWP),rW=reflect(-vW,nW);
        reflectedLight.indirectDiffuse+=(uBounce*(.55-.45*nW.y)+uAmbient*.3*(.5+.5*nW.y))*diffuseColor.rgb*(1.-metalnessFactor);
        float hz=rW.y+(vnoise(vec2(atan(rW.x,rW.z+1e-4)*7.,1.))-.5)*.12;float so=.015+roughnessFactor*.7;
        vec3 sk=mix(uFogColor*(1.-uNight*.94),uAmbient*1.5,smoothstep(0.,.6,rW.y))+vec3(.004);
        vec3 gd=uBounce*mix(1.5,.7,smoothstep(0.,-.9,rW.y))*(.75+.5*vnoise(rW.xz*(3./max(.15,-rW.y))));
        vec3 rf=mix(gd,sk,smoothstep(-so,so,hz));
        float fr=pow(1.-max(dot(nW,vW),0.),5.);vec3 F0=mix(vec3(.04),diffuseColor.rgb,metalnessFactor);
        reflectedLight.indirectSpecular+=rf*(F0+(1.-F0)*fr*(1.-roughnessFactor))*(1.-roughnessFactor*.6);}`)
      .replace('#include <opaque_fragment>', 'outgoingLight=applyFog(outgoingLight,vWP,cameraPosition);\n#include <opaque_fragment>');
  };
  mat.customProgramCacheKey = () => 'gear1';
  return mat;
}
