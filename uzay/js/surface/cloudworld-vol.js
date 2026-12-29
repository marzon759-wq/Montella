import * as THREE from 'three';
// Hacim çizim hattı: gürültü pişirme -> düşük çözünürlüklü ışın yürütme (renk+geçirgenlik, uzaklık) -> zamansal birikim -> ışık huzmeleri.
// Ana sahnenin çiziminden hemen önce (scene.onBeforeRender) çalışır; böylece son kamera (sarsıntı dahil) kullanılır ve ana hedefin karo belleği bozulmaz.
const VS = 'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,0.,1.);}';

const TILE = /* glsl */`
uvec3 pcg(uvec3 v){v=v*1664525u+1013904223u;v.x+=v.y*v.z;v.y+=v.z*v.x;v.z+=v.x*v.y;v^=v>>16u;v.x+=v.y*v.z;v.y+=v.z*v.x;v.z+=v.x*v.y;return v;}
vec3 h3(ivec3 c,ivec3 P){c=((c%P)+P)%P;return vec3(pcg(uvec3(c)+uvec3(uint(P.y)*7u)))*(1./4294967295.);}
vec3 h3(ivec3 c,int P){return h3(c,ivec3(P));}
float perl(vec3 p,ivec3 P){ivec3 i=ivec3(floor(p));vec3 f=fract(p),u=f*f*f*(f*(f*6.-15.)+10.);float r=0.;
 for(int k=0;k<8;k++){ivec3 o=ivec3(k&1,(k>>1)&1,(k>>2)&1);vec3 g=h3(i+o,P)*2.-1.,fo=vec3(o);vec3 w=mix(1.-u,u,fo);r+=dot(g,f-fo)*w.x*w.y*w.z;}return r;}
float perl(vec3 p,int P){return perl(p,ivec3(P));}
float worl(vec3 p,int P){ivec3 i=ivec3(floor(p));vec3 f=fract(p);float d=9.;
 for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){ivec3 o=ivec3(x,y,z);vec3 q=vec3(o)+h3(i+o,P)-f;d=min(d,dot(q,q));}return 1.-min(sqrt(d),1.);}
float pf(vec3 p,int P,int o){float a=.5,s=0.;for(int i=0;i<7;i++){if(i>=o)break;s+=a*perl(p*float(P),P);P*=2;a*=.5;}return s;}
float wf(vec3 p,int P){return worl(p*float(P),P)*.6+worl(p*float(P*2),P*2)*.27+worl(p*float(P*4),P*4)*.13;}
`;
// R: kabarık (karnabahar) temel, G: ince kabarcık, B: yumuşak fbm, A: tel tel
const BAKE3 = `varying vec2 vUv;uniform float z;${TILE}
void main(){vec3 p=vec3(vUv,z);float w=wf(p,3),n=pf(p,3,4)*1.1+.5;
 float r=clamp(w*.95+n*.42-.32,0.,1.);
 gl_FragColor=vec4(r,clamp(wf(p+.31,5)*1.25-.18,0.,1.),clamp(pf(p+.7,2,5)*1.15+.5,0.,1.),1.-min(abs(pf(p+.13,4,4))*3.6,1.));}`;
// 2B makro alan. R: kule alanı, G: yumuşak, B: renk değişimi (x boyunca uzamış), A: sirrüs telleri
const BAKE2 = `varying vec2 vUv;${TILE}
void main(){vec3 p=vec3(vUv,.0);
 vec3 q=vec3(p.xy+.02*vec2(pf(p+.2,4,4),pf(p+.6,4,4)),.0);
 float w=wf(q+vec3(0,0,.11),5),n=pf(q+vec3(0,0,.5),4,6);
 float r=clamp(w*.85+n*.75-.02,0.,1.2);
 float g=pf(q+vec3(0,0,.9),3,6)*1.2+.5;
 vec3 s=vec3(q.x,q.y,0.);float wob=pf(vec3(s.x,s.y,.3),3,4)*.10;
 float b=0.,a=.5;int P=6;for(int i=0;i<4;i++){b+=a*perl(vec3(s.x*float(P/3),(s.y+wob)*float(P*2),.5+float(i)),ivec3(P/3,P*2,64));P*=2;a*=.5;}
 float c=0.;a=.5;P=8;for(int i=0;i<5;i++){c+=a*(1.-abs(perl(vec3(s.x*float(P/4),(s.y+wob*1.4)*float(P*2),.5+float(i)*3.),ivec3(P/4,P*2,64)))*2.4);P*=2;a*=.55;}
 gl_FragColor=vec4(r,g,b*1.2+.5,clamp(c-.35,0.,1.));}`;

export function createVolume(ctx, { march, uniforms, sunShafts = true }) {
  const r = ctx.renderer, scene = new THREE.Scene(), cam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1);
  const quad = new THREE.Mesh(new THREE.PlaneGeometry(2, 2)); quad.frustumCulled = false; scene.add(quad);
  const mats = [];
  const mat = (fragmentShader, u, o) => { const m = new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader, uniforms: u, depthTest: false, depthWrite: false, ...o }); mats.push(m); return m; };
  const pass = (m, t, layer) => { quad.material = m; r.setRenderTarget(t, layer); r.render(scene, cam); };

  // --- pişirme (GPU'da, birkaç ms) ---
  const N = 64, n3 = new THREE.WebGL3DRenderTarget(N, N, N, { depthBuffer: false, type: THREE.UnsignedByteType });
  Object.assign(n3.texture, { wrapS: THREE.RepeatWrapping, wrapT: THREE.RepeatWrapping, wrapR: THREE.RepeatWrapping, minFilter: THREE.LinearFilter, magFilter: THREE.LinearFilter });
  const m2 = new THREE.WebGLRenderTarget(512, 512, { depthBuffer: false, type: THREE.HalfFloatType, wrapS: THREE.RepeatWrapping, wrapT: THREE.RepeatWrapping, generateMipmaps: true, minFilter: THREE.LinearMipmapLinearFilter, anisotropy: 4 });
  {
    const prev = r.getRenderTarget(), ac = r.autoClear; r.autoClear = false;
    const b3 = mat(BAKE3, { z: { value: 0 } }), b2 = mat(BAKE2, {});
    for (let i = 0; i < N; i++) { b3.uniforms.z.value = (i + .5) / N; pass(b3, n3, i); }
    pass(b2, m2);
    r.setRenderTarget(prev); r.autoClear = ac;
  }
  const u = {
    uNoise: { value: n3.texture }, uMacro: { value: m2.texture },
    uCamPos: { value: new THREE.Vector3() }, uInvVP: { value: new THREE.Matrix4() }, uSteps: { value: 36 }, uFrame: { value: 0 },
    uVolC: { value: null }, uVolD: { value: null }, uRes: { value: new THREE.Vector2(1, 1) }, uShaft: { value: null },
  };
  const all = { ...uniforms, ...u };
  const marchMat = mat(march, all, { glslVersion: THREE.GLSL3 });
  const taa = mat(`varying vec2 vUv;uniform sampler2D c,d,h;uniform vec2 px;uniform mat4 uInvVP,prevVP;uniform vec3 uCamPos;uniform float keep;
   void main(){vec4 a=texture2D(c,vUv);vec4 p=uInvVP*vec4(vUv*2.-1.,1.,1.);vec3 rd=normalize(p.xyz/p.w-uCamPos);float t=texture2D(d,vUv).r*1000.;
    vec4 q=prevVP*vec4(uCamPos+rd*t,1.);vec2 pv=q.xy/max(q.w,1e-3)*.5+.5;
    vec4 mn=a,mx=a,av=a,s;
    s=texture2D(c,vUv+px*vec2(1,0));mn=min(mn,s);mx=max(mx,s);av+=s;s=texture2D(c,vUv-px*vec2(1,0));mn=min(mn,s);mx=max(mx,s);av+=s;
    s=texture2D(c,vUv+px*vec2(0,1));mn=min(mn,s);mx=max(mx,s);av+=s;s=texture2D(c,vUv-px*vec2(0,1));mn=min(mn,s);mx=max(mx,s);av+=s;
    vec4 e=(mx-mn)*.35;bool ok=q.w>0.&&pv.x>0.&&pv.x<1.&&pv.y>0.&&pv.y<1.;
    vec4 hs=clamp(texture2D(h,pv),mn-e,mx+e);
    gl_FragColor=ok?mix(a,hs,keep):mix(a,av*.2,.6);}`,
  { c: { value: null }, d: { value: null }, h: { value: null }, px: { value: new THREE.Vector2() }, uInvVP: u.uInvVP, prevVP: { value: new THREE.Matrix4() }, uCamPos: u.uCamPos, keep: { value: 0 } });
  // Güneşe doğru radyal birikim: bulut aralarından süzülen huzmeler
  const shaft = mat(`varying vec2 vUv;uniform sampler2D c;uniform vec3 s;uniform float asp,fr;
   void main(){vec2 d=s.xy-vUv;float a=0.,w=1.,W=0.;float j=fract(52.9829189*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715)))+fr*.618);
    vec2 st=d/14.;vec2 p=vUv+st*j;
    for(int i=0;i<13;i++){vec2 q=(p-s.xy)*vec2(asp,1.);float inb=step(0.,p.x)*step(p.x,1.)*step(0.,p.y)*step(p.y,1.);
     a+=texture2D(c,clamp(p,0.,1.)).a*exp(-dot(q,q)*9.)*w*mix(.45,1.,inb);W+=w;p+=st;}
    vec2 q=d*vec2(asp,1.);gl_FragColor=vec4(vec3(a/W*exp(-dot(q,q)*1.6)*s.z),1.);}`,
  { c: { value: null }, s: { value: new THREE.Vector3() }, asp: { value: 1 }, fr: { value: 0 } });

  let tgt = null, A = null, B = null, sh = null, W = 0, H = 0, frame = 0, drawn = false;
  const size = new THREE.Vector2(), vp = new THREE.Matrix4(), v4 = new THREE.Vector4();
  const rt = (w, h, o) => new THREE.WebGLRenderTarget(w, h, { depthBuffer: false, type: THREE.HalfFloatType, ...o });
  function free() { [tgt, A, B, sh].forEach((x) => x?.dispose()); }
  function alloc(w, h) { free(); W = w; H = h; tgt = rt(w, h, { count: 2 }); A = rt(w, h); B = rt(w, h); sh = rt(Math.max(2, w >> 1), Math.max(2, h >> 1)); drawn = false; }
  const sc = ctx.scene, old = sc.onBeforeRender;
  const api = {
    n3, m2, u, all, sunDir: null, shaftAmount: 1, scaleMul: 1,
    dispose() { sc.onBeforeRender = old; free(); n3.dispose(); m2.dispose(); mats.forEach((m) => m.dispose()); quad.geometry.dispose(); },
  };
  sc.onBeforeRender = (_r, _s, camera, target) => {
    const d = ctx.quality.detail;
    if (target) size.set(target.width, target.height); else r.getDrawingBufferSize(size);
    const k = [.42, .4, .46][d] * api.scaleMul, w = Math.max(32, Math.round(size.x * k)), h = Math.max(32, Math.round(size.y * k));
    if (w !== W || h !== H) alloc(w, h);
    u.uRes.value.copy(size); u.uSteps.value = [30, 40, 60][d]; u.uFrame.value = frame++ % 64;
    u.uCamPos.value.setFromMatrixPosition(camera.matrixWorld);
    vp.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse); u.uInvVP.value.copy(vp).invert();
    const ac = r.autoClear; r.autoClear = false;
    // önceki karenin dokusu yazılacak hedefe bağlı kalmasın
    u.uVolC.value = null; u.uVolD.value = null; u.uShaft.value = null;
    pass(marchMat, tgt);
    const t = taa.uniforms; t.c.value = tgt.textures[0]; t.d.value = tgt.textures[1]; t.h.value = B.texture; t.px.value.set(1 / W, 1 / H); t.keep.value = drawn ? .86 : 0;
    pass(taa, A); t.prevVP.value.copy(vp);
    if (sunShafts && api.sunDir) {
      v4.set(api.sunDir.x, api.sunDir.y, api.sunDir.z, 0).applyMatrix4(vp); const s = shaft.uniforms;
      const on = v4.w > .05 ? Math.min(1, (v4.w - .05) * 2.5) * api.shaftAmount : 0;
      s.c.value = A.texture; s.s.value.set(v4.x / Math.max(v4.w, .05) * .5 + .5, v4.y / Math.max(v4.w, .05) * .5 + .5, on); s.asp.value = size.x / size.y; s.fr.value = frame % 64;
      pass(shaft, sh);
    }
    u.uVolC.value = A.texture; u.uVolD.value = tgt.textures[1]; u.uShaft.value = sh.texture; const x = A; A = B; B = x; drawn = true;
    r.setRenderTarget(target); r.autoClear = ac;
  };
  return api;
}
export const RAY = /* glsl */`uniform vec3 uCamPos;uniform mat4 uInvVP;
vec3 viewRay(vec2 uv){vec4 p=uInvVP*vec4(uv*2.-1.,1.,1.);return normalize(p.xyz/p.w-uCamPos);}
float ign(vec2 p,float f){return fract(52.9829189*fract(dot(p+5.588238*f,vec2(.06711056,.00583715))));}
`;
// Tam ekran arka plan ağı
export function screenQuad(fragmentShader, uniforms) {
  const m = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader, uniforms, depthTest: false, depthWrite: false }));
  m.frustumCulled = false; m.renderOrder = -100; return m;
}
