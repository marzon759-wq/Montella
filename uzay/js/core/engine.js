import * as THREE from 'three';
import { NOISE } from './glsl.js';

// Çizici + HDR son işlem: sahne -> yarım-float hedef -> bloom zinciri -> ACES + film etkileri
export const QUALITY = {
  low: { name: 'low', scale: .62, samples: 0, bloom: 5, detail: 0 },
  medium: { name: 'medium', scale: .85, samples: 2, bloom: 6, detail: 1 },
  high: { name: 'high', scale: 1.1, samples: 4, bloom: 7, detail: 2 },
};
const VS = 'varying vec2 vUv;void main(){vUv=uv;gl_Position=vec4(position.xy,0.,1.);}';

export function createEngine(canvas, qualityName = 'medium') {
  const renderer = new THREE.WebGLRenderer({ canvas, antialias: false, powerPreference: 'high-performance', stencil: false });
  renderer.toneMapping = THREE.NoToneMapping;
  renderer.info.autoReset = false;
  renderer.setClearColor(0x000000, 1);
  const quality = { ...QUALITY[qualityName] }; // paylaşılan nesne; alanları yerinde değişir
  const cam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1), scene = new THREE.Scene();
  const quad = new THREE.Mesh(new THREE.PlaneGeometry(2, 2)); quad.frustumCulled = false; scene.add(quad);
  const mat = (fs, uniforms, extra) => new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader: fs, uniforms, depthTest: false, depthWrite: false, ...extra });
  const down = mat(`varying vec2 vUv;uniform sampler2D t;uniform vec2 px;uniform float first;
    vec3 s(vec2 o){vec3 c=min(texture2D(t,vUv+o*px).rgb,vec3(60.));if(first>.5){float l=max(c.r,max(c.g,c.b));c*=smoothstep(.75,1.6,l);c/=1.+l*.04;}return c;}
    void main(){vec3 c=s(vec2(0))*.25+(s(vec2(-1,-1))+s(vec2(1,-1))+s(vec2(-1,1))+s(vec2(1,1)))*.125+(s(vec2(-2,0))+s(vec2(2,0))+s(vec2(0,-2))+s(vec2(0,2)))*.0625;gl_FragColor=vec4(max(c,vec3(0.)),1.);}`,
    { t: { value: null }, px: { value: new THREE.Vector2() }, first: { value: 0 } });
  const up = mat(`varying vec2 vUv;uniform sampler2D t;uniform vec2 px;uniform float k;
    void main(){vec3 c=texture2D(t,vUv).rgb*4.;c+=(texture2D(t,vUv+px*vec2(1,0)).rgb+texture2D(t,vUv-px*vec2(1,0)).rgb+texture2D(t,vUv+px*vec2(0,1)).rgb+texture2D(t,vUv-px*vec2(0,1)).rgb)*2.;
    c+=texture2D(t,vUv+px).rgb+texture2D(t,vUv-px).rgb+texture2D(t,vUv+px*vec2(1,-1)).rgb+texture2D(t,vUv+px*vec2(-1,1)).rgb;gl_FragColor=vec4(c/16.*k,1.);}`,
    { t: { value: null }, px: { value: new THREE.Vector2() }, k: { value: 1 } }, { blending: THREE.AdditiveBlending, transparent: true });
  // Her modül okuyabilir/yazabilir; main her karede yumuşatır
  const fx = { exposure: 1, bloom: .9, warp: 0, heat: 0, flash: 0, fade: 0, danger: 0, tint: new THREE.Color(1, 1, 1), saturation: 1.06, vignette: .38, grain: .035,
    contrast: 1.06, halo: .5, rays: .5, shadow: new THREE.Color(1, 1, 1), high: new THREE.Color(1, 1, 1), sharp: .55 };
  // Güneş: ışık huzmesi ve ufuk parlaması için dünya yönü (main yazar). ao: temas gölgesi açık mı
  const sun = { dir: new THREE.Vector3(0, 1, 0), on: 0, k: 0 }, view = { ao: false };
  // --- derinlikten temas gölgesi (SSAO), yarım çözünürlük
  const DEPTH = `uniform sampler2D dt;uniform vec2 nf;uniform vec2 tanf;float lin(float d){return nf.x*nf.y/(nf.y-d*(nf.y-nf.x));}
    vec3 vp(vec2 uv){float z=lin(texture2D(dt,uv).r);return vec3((uv*2.-1.)*tanf*z,-z);}`;
  const du = { dt: { value: null }, nf: { value: new THREE.Vector2(.1, 1000) }, tanf: { value: new THREE.Vector2(1, 1) } };
  const aoMat = (n) => mat(`varying vec2 vUv;uniform vec2 px;${NOISE}${DEPTH}
    void main(){float d0=texture2D(dt,vUv).r;vec3 p=vp(vUv);if(d0>.99999||-p.z>90.){gl_FragColor=vec4(1.);return;}
      vec3 r=vp(vUv+vec2(px.x,0.))-p,l=p-vp(vUv-vec2(px.x,0.)),u=vp(vUv+vec2(0.,px.y))-p,b=p-vp(vUv-vec2(0.,px.y));
      vec3 dx=abs(r.z)<abs(l.z)?r:l,dy=abs(u.z)<abs(b.z)?u:b,N=normalize(cross(dx,dy)+vec3(0.,0.,1e-7));
      float R=clamp(-p.z*.09,.22,1.5),a=hash12(gl_FragCoord.xy)*6.2832,o=0.;vec2 sc=.5*R/(tanf*-p.z);sc=min(sc,vec2(.12));
      for(int i=0;i<${n};i++){float k=(float(i)+.6)/${n}.;a+=2.39996;vec3 q=vp(vUv+vec2(cos(a),sin(a))*sc*k)-p;float L=length(q)+1e-4;
        o+=max(dot(q/L,N)-.12,0.)*(1.-smoothstep(R*.7,R*1.6,L));}
      float ao=clamp(1.-o*2.3/${n}.,0.,1.);gl_FragColor=vec4(mix(ao,1.,smoothstep(45.,90.,-p.z)),0.,0.,1.);}`, { px: { value: new THREE.Vector2() }, ...du });
  const aoM = [null, aoMat(7), aoMat(12)];
  const aoBlur = mat(`varying vec2 vUv;uniform sampler2D t;uniform vec2 px;${DEPTH}
    void main(){float z=lin(texture2D(dt,vUv).r),s=0.,w=0.;for(int y=0;y<4;y++)for(int x=0;x<4;x++){vec2 u=vUv+(vec2(float(x),float(y))-1.5)*px;float k=max(1.-abs(lin(texture2D(dt,u).r)-z)/(z*.04+.05),.001);s+=texture2D(t,u).r*k;w+=k;}gl_FragColor=vec4(s/w,0.,0.,1.);}`, { t: { value: null }, px: { value: new THREE.Vector2() }, ...du });
  // --- ışık huzmeleri: gökyüzünün parlak yerleri, önündeki siluetlerle kesilip güneşten dışa savrulur
  const rayMask = mat(`varying vec2 vUv;uniform sampler2D t,dt;uniform vec2 sp;uniform float asp;
    void main(){vec3 c=min(texture2D(t,vUv).rgb,vec3(6.));float sky=smoothstep(.9998,.99999,texture2D(dt,vUv).r);vec2 d=(vUv-sp)*vec2(asp,1.);float r=dot(d,d);
      float l=max(c.r,max(c.g,c.b));c*=smoothstep(.7,2.6,l);gl_FragColor=vec4(c*sky*(exp(-r*7.)*.35+exp(-r*70.)),1.);}`, { t: { value: null }, dt: du.dt, sp: { value: new THREE.Vector2() }, asp: { value: 1 } });
  const rayBlur = mat(`varying vec2 vUv;uniform sampler2D t;uniform vec2 sp;uniform float k;
    void main(){vec2 d=(sp-vUv)*k;vec3 c=vec3(0.);float w=1.,s=0.;for(int i=0;i<10;i++){c+=texture2D(t,vUv+d*float(i)*.1).rgb*w;s+=w;w*=.86;}float r=length(vUv-sp);gl_FragColor=vec4(c/s*mix(1.,exp(-r*r*7.)*(1.-smoothstep(.0,.95,r)),step(k,.5)),1.);}`, { t: { value: null }, sp: { value: new THREE.Vector2() }, k: { value: 1 } });
  const white = new THREE.DataTexture(new Uint8Array([255, 255, 255, 255]), 1, 1), black = new THREE.DataTexture(new Uint8Array([0, 0, 0, 255]), 1, 1); white.needsUpdate = black.needsUpdate = true;
  const comp = mat(`varying vec2 vUv;uniform sampler2D t,b,b2,ao,ray;uniform vec2 px;uniform float exposure,bloom,warp,heat,flash,fade,danger,saturation,vignette,grain,time,aspect,contrast,halo,rays,sharp;uniform vec3 tint,shadow,high;
    ${NOISE}
    vec3 aces(vec3 v){v=mat3(.59719,.076,.0284,.35458,.90834,.13383,.04823,.01566,.83777)*v;vec3 a=v*(v+.0245786)-.000090537,q=v*(.983729*v+.432951)+.238081;return clamp(mat3(1.60475,-.10208,-.00327,-.53108,1.10813,-.07276,-.07367,-.00605,1.07602)*(a/q),0.,1.);}
    vec3 tm(vec3 c){return c/(1.+max(c.r,max(c.g,c.b)));}vec3 itm(vec3 c){return c/max(1.-max(c.r,max(c.g,c.b)),.004);}
    void main(){vec2 uv=vUv,c=uv-.5;
      if(heat>.001){float n=vnoise(vec2(uv.x*26.,uv.y*18.-time*2.6))-.5;uv+=vec2(n,n*.6)*.012*heat*smoothstep(.75,.15,uv.y);}
      float r2=dot(c,c);float ca=.0012+warp*.02+danger*.004;vec2 o=c*r2*ca*4.;
      vec3 m=tm(texture2D(t,uv).rgb);
      // kenar korumalı keskinleştirme (düşük çözünürlüğü toparlar)
      vec3 n1=tm(texture2D(t,uv+vec2(0.,px.y)).rgb),n2=tm(texture2D(t,uv-vec2(0.,px.y)).rgb),n3=tm(texture2D(t,uv+vec2(px.x,0.)).rgb),n4=tm(texture2D(t,uv-vec2(px.x,0.)).rgb);
      vec3 mn=min(m,min(min(n1,n2),min(n3,n4))),mx=max(m,max(max(n1,n2),max(n3,n4)));
      vec3 am=sqrt(clamp(min(mn,1.-mx)/max(mx,vec3(1e-3)),0.,1.));float w=-sharp*.19*max(am.g,min(am.r,am.b));
      m=clamp((m+(n1+n2+n3+n4)*w)/(1.+4.*w),mn,mx);
      vec3 col=itm(m);col.r=mix(col.r,texture2D(t,uv+o).r,.6);col.b=mix(col.b,texture2D(t,uv-o).b,.6);
      if(warp>.01){vec3 a=vec3(0.);for(int i=0;i<8;i++)a+=texture2D(t,.5+c*(1.-warp*.035*float(i))).rgb;col=mix(col,a/8.,min(warp,1.)*.8);}
      float occ=texture2D(ao,uv).r;col*=mix(vec3(1.),vec3(occ*.92+.08,occ*.95+.05,occ),1.-smoothstep(1.5,6.,max(col.r,col.g)));
      vec3 bl=texture2D(b,uv).rgb,wide=texture2D(b2,uv).rgb;
      col+=bl*bloom+wide*vec3(1.25,.9,.75)*halo*.16+texture2D(ray,uv).rgb*rays;
      col=col*exposure*tint+flash;
      float l0=dot(col,vec3(.2126,.7152,.0722)),sm=l0/(l0+.22);
      col*=mix(shadow,high,sm);
      col=max(.18*pow(max(col,vec3(1e-5))/.18,vec3(contrast)),0.);
      col=aces(col*1.35);
      float l=dot(col,vec3(.2126,.7152,.0722));col=max(mix(vec3(l),col,saturation),0.);
      float v=dot(c*vec2(min(aspect,1.3),1.),c*vec2(min(aspect,1.3),1.));col*=1.-vignette*smoothstep(.08,.75,v);
      col=mix(col,col*vec3(1.25,.45,.35)+vec3(.12,.0,.0)*smoothstep(.08,.4,r2),danger*smoothstep(.05,.45,r2));
      col=pow(col,vec3(1./2.2));
      float g=(hash12(floor(gl_FragCoord.xy*.75)+fract(time)*311.)-.5);col+=g*grain*(1.-l*.6);
      gl_FragColor=vec4(col*(1.-fade)+(hash12(gl_FragCoord.xy)-.5)/255.,1.);}`,
    { t: { value: null }, b: { value: null }, b2: { value: null }, ao: { value: white }, ray: { value: black }, px: { value: new THREE.Vector2() }, time: { value: 0 }, aspect: { value: 1 }, ...Object.fromEntries(Object.entries(fx).map(([k, v]) => [k, { value: v }])) });

  const dpr = () => Math.min(window.devicePixelRatio || 1, 2);
  let main, aoA = null, aoB = null, rayA, rayB, mips = [], W = 0, H = 0, dyn = 1;
  const rt = (w, h, o) => new THREE.WebGLRenderTarget(Math.max(2, w | 0), Math.max(2, h | 0), { type: THREE.HalfFloatType, depthBuffer: false, ...o });
  function alloc() {
    main?.depthTexture?.dispose(); [main, aoA, aoB, rayA, rayB, ...mips].forEach((m) => m?.dispose());
    const pr = dpr() * quality.scale * dyn;
    const w = Math.max(64, W * pr), h = Math.max(64, H * pr);
    const cs = dpr() * (quality.detail ? 1 : .8); // tuval ekran çözünürlüğünde; sahne daha küçük çizilip keskinleştirilir
    renderer.setPixelRatio(1); renderer.setSize(Math.max(w, W * cs) | 0, Math.max(h, H * cs) | 0, false);
    const dt = new THREE.DepthTexture(w | 0, h | 0, THREE.UnsignedIntType); dt.minFilter = dt.magFilter = THREE.NearestFilter;
    main = rt(w, h, { depthBuffer: true, samples: quality.samples, depthTexture: dt }); renderer.pxSize = { width: main.width, height: main.height };
    aoA = aoB = null; if (quality.detail) { const f = { type: THREE.UnsignedByteType, format: THREE.RedFormat }; aoA = rt(w / 2, h / 2, f); aoB = rt(w / 2, h / 2, f); }
    rayA = rt(w / 4, h / 4); rayB = rt(w / 4, h / 4);
    mips = []; for (let i = 0, x = w / 2, y = h / 2; i < quality.bloom; i++, x /= 2, y /= 2) mips.push(rt(x, y));
    comp.uniforms.aspect.value = W / H;
  }
  function resize() { const w = canvas.clientWidth || innerWidth, h = canvas.clientHeight || innerHeight; if (w === W && h === H) return false; W = w; H = h; alloc(); return true; }
  const v3 = new THREE.Vector3();
  const pass = (m, target, clear = true) => { quad.material = m; renderer.setRenderTarget(target); renderer.autoClear = clear; renderer.render(scene, cam); };
  function render(sc, camera, t) {
    if (camera.isPerspectiveCamera && Math.abs(camera.aspect - W / H) > 1e-4) { camera.aspect = W / H; camera.updateProjectionMatrix(); }
    renderer.info.reset(); renderer.autoClear = true; renderer.setRenderTarget(main); renderer.render(sc, camera);
    let src = main;
    mips.forEach((m, i) => { down.uniforms.t.value = src.texture; down.uniforms.px.value.set(1 / src.width, 1 / src.height); down.uniforms.first.value = i ? 0 : 1; pass(down, m); src = m; });
    for (let i = mips.length - 1; i > 0; i--) { up.uniforms.t.value = mips[i].texture; up.uniforms.px.value.set(1 / mips[i].width, 1 / mips[i].height); up.uniforms.k.value = .85; pass(up, mips[i - 1], false); }
    // güneşin ekrandaki yeri
    du.dt.value = main.depthTexture; du.nf.value.set(camera.near, camera.far); const ty = Math.tan(camera.fov * Math.PI / 360); du.tanf.value.set(ty * W / H, ty);
    v3.copy(sun.dir).transformDirection(camera.matrixWorldInverse); const front = -v3.z, k = sun.on * Math.min(1, Math.max(0, (front - .25) * 2.2)); sun.k = k;
    comp.uniforms.ray.value = black;
    if (k > .01 && fx.rays > .01) {
      const sp = rayMask.uniforms.sp.value.set(v3.x / front / (ty * W / H) * .5 + .5, v3.y / front / ty * .5 + .5); rayMask.uniforms.asp.value = W / H; rayMask.uniforms.t.value = main.texture; pass(rayMask, rayA);
      rayBlur.uniforms.sp.value.copy(sp); rayBlur.uniforms.t.value = rayA.texture; rayBlur.uniforms.k.value = .88; pass(rayBlur, rayB); rayBlur.uniforms.t.value = rayB.texture; rayBlur.uniforms.k.value = .088; pass(rayBlur, rayA); comp.uniforms.ray.value = rayA.texture;
    }
    comp.uniforms.ao.value = white;
    if (view.ao && aoA) { const m = aoM[quality.detail]; m.uniforms.px.value.set(1 / main.width, 1 / main.height); pass(m, aoA); aoBlur.uniforms.t.value = aoA.texture; aoBlur.uniforms.px.value.set(1 / aoA.width, 1 / aoA.height); pass(aoBlur, aoB); comp.uniforms.ao.value = aoB.texture; }
    comp.uniforms.px.value.set(1 / main.width, 1 / main.height); comp.uniforms.b2.value = mips[Math.min(3, mips.length - 1)].texture;
    comp.uniforms.t.value = main.texture; comp.uniforms.b.value = mips[0].texture; comp.uniforms.time.value = t % 100;
    for (const k in fx) comp.uniforms[k].value = k === 'bloom' ? fx.bloom * .32 : k === 'rays' ? fx.rays * sun.k : fx[k];
    pass(comp, null); renderer.autoClear = true;
  }
  // Dinamik çözünürlük: ortalama kare süresine göre
  let acc = 0, n = 0, cool = 0;
  function adapt(dt) {
    if (dt > .3) return; acc += dt; n++; cool -= dt; if (n < 45) return;
    const ms = acc / n * 1000; acc = n = 0; if (cool > 0) return;
    if (ms > 27 && dyn > .55) { dyn = Math.max(.55, dyn * .86); cool = 2; alloc(); }
    else if (ms < 17.5 && dyn < 1) { dyn = Math.min(1, dyn * 1.08); cool = 6; alloc(); }
  }
  function setQuality(q) { Object.assign(quality, QUALITY[q]); dyn = 1; alloc(); }
  resize();
  return { renderer, quality, fx, sun, view, resize, render, adapt, setQuality, get size() { return { w: W, h: H }; } };
}
