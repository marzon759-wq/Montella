import * as THREE from 'three';
import { NOISE } from './glsl.js';

// Çizici + HDR son işlem: sahne -> yarım-float hedef -> bloom zinciri -> ACES + film etkileri
export const QUALITY = {
  low: { name: 'low', scale: .62, samples: 0, bloom: 4, detail: 0 },
  medium: { name: 'medium', scale: .85, samples: 2, bloom: 5, detail: 1 },
  high: { name: 'high', scale: 1.15, samples: 4, bloom: 6, detail: 2 },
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
  const fx = { exposure: 1, bloom: .9, warp: 0, heat: 0, flash: 0, fade: 0, danger: 0, tint: new THREE.Color(1, 1, 1), saturation: 1.06, vignette: .38, grain: .035 };
  const comp = mat(`varying vec2 vUv;uniform sampler2D t,b;uniform float exposure,bloom,warp,heat,flash,fade,danger,saturation,vignette,grain,time,aspect;uniform vec3 tint;
    ${NOISE}
    vec3 aces(vec3 v){v=mat3(.59719,.076,.0284,.35458,.90834,.13383,.04823,.01566,.83777)*v;vec3 a=v*(v+.0245786)-.000090537,q=v*(.983729*v+.432951)+.238081;return clamp(mat3(1.60475,-.10208,-.00327,-.53108,1.10813,-.07276,-.07367,-.00605,1.07602)*(a/q),0.,1.);}
    void main(){vec2 uv=vUv,c=uv-.5;
      if(heat>.001){float n=vnoise(vec2(uv.x*26.,uv.y*18.-time*2.6))-.5;uv+=vec2(n,n*.6)*.012*heat*smoothstep(.75,.15,uv.y);}
      float r2=dot(c,c);float ca=.0016+warp*.02+danger*.004;vec2 o=c*r2*ca*4.;
      vec3 col=vec3(texture2D(t,uv+o).r,texture2D(t,uv).g,texture2D(t,uv-o).b);
      if(warp>.01){vec3 a=vec3(0.);for(int i=0;i<8;i++)a+=texture2D(t,.5+c*(1.-warp*.035*float(i))).rgb;col=mix(col,a/8.,min(warp,1.)*.8);}
      col+=texture2D(b,uv).rgb*bloom;
      col=col*exposure*tint+flash;
      col=aces(col*1.35);
      float l=dot(col,vec3(.2126,.7152,.0722));col=max(mix(vec3(l),col,saturation),0.);
      float v=dot(c*vec2(min(aspect,1.3),1.),c*vec2(min(aspect,1.3),1.));col*=1.-vignette*smoothstep(.08,.75,v);
      col=mix(col,col*vec3(1.25,.45,.35)+vec3(.12,.0,.0)*smoothstep(.08,.4,r2),danger*smoothstep(.05,.45,r2));
      col=pow(col,vec3(1./2.2));
      col+=(hash12(gl_FragCoord.xy+fract(time)*311.)-.5)*grain*(1.-l*.6);
      gl_FragColor=vec4(col*(1.-fade),1.);}`,
    { t: { value: null }, b: { value: null }, time: { value: 0 }, aspect: { value: 1 }, ...Object.fromEntries(Object.entries(fx).map(([k, v]) => [k, { value: v }])) });

  let main, mips = [], W = 0, H = 0, dyn = 1;
  const rt = (w, h, o) => new THREE.WebGLRenderTarget(Math.max(2, w | 0), Math.max(2, h | 0), { type: THREE.HalfFloatType, depthBuffer: false, ...o });
  function alloc() {
    main?.dispose(); mips.forEach((m) => m.dispose());
    const pr = Math.min(window.devicePixelRatio || 1, 2) * quality.scale * dyn;
    const w = Math.max(64, W * pr), h = Math.max(64, H * pr);
    renderer.setPixelRatio(1); renderer.setSize(w | 0, h | 0, false);
    main = rt(w, h, { depthBuffer: true, samples: quality.samples });
    mips = []; for (let i = 0, x = w / 2, y = h / 2; i < quality.bloom; i++, x /= 2, y /= 2) mips.push(rt(x, y));
    comp.uniforms.aspect.value = W / H;
  }
  function resize() { const w = canvas.clientWidth || innerWidth, h = canvas.clientHeight || innerHeight; if (w === W && h === H) return false; W = w; H = h; alloc(); return true; }
  const pass = (m, target, clear = true) => { quad.material = m; renderer.setRenderTarget(target); renderer.autoClear = clear; renderer.render(scene, cam); };
  function render(sc, camera, t) {
    if (camera.isPerspectiveCamera && Math.abs(camera.aspect - W / H) > 1e-4) { camera.aspect = W / H; camera.updateProjectionMatrix(); }
    renderer.info.reset(); renderer.autoClear = true; renderer.setRenderTarget(main); renderer.render(sc, camera);
    let src = main;
    mips.forEach((m, i) => { down.uniforms.t.value = src.texture; down.uniforms.px.value.set(1 / src.width, 1 / src.height); down.uniforms.first.value = i ? 0 : 1; pass(down, m); src = m; });
    for (let i = mips.length - 1; i > 0; i--) { up.uniforms.t.value = mips[i].texture; up.uniforms.px.value.set(1 / mips[i].width, 1 / mips[i].height); up.uniforms.k.value = .85; pass(up, mips[i - 1], false); }
    comp.uniforms.t.value = main.texture; comp.uniforms.b.value = mips[0].texture; comp.uniforms.time.value = t % 100;
    for (const k in fx) comp.uniforms[k].value = k === 'bloom' ? fx.bloom * .32 : fx[k];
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
  return { renderer, quality, fx, resize, render, adapt, setQuality, get size() { return { w: W, h: H }; } };
}
