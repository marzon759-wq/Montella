// Final image. high: HDR target (MSAA) + bloom + vignette + shadows · mid: direct + 1024 shadows · low: direct, no shadows.
// Tone mapping and colour grade are one function used by every tier, so the look stays the same.
import * as THREE from 'three';

export const EXPOSURE = 1.15;
const SAT = 1.14;                       // ACES washes toys out a little; put the colour back
THREE.ShaderChunk.tonemapping_pars_fragment = THREE.ShaderChunk.tonemapping_pars_fragment.replace(
  /vec3 CustomToneMapping\(\s*vec3 color\s*\)\s*\{\s*return color;\s*\}/,
  `vec3 CustomToneMapping( vec3 color ) {
    color = ACESFilmicToneMapping( color );
    return clamp( mix( vec3( dot( color, vec3( 0.2126, 0.7152, 0.0722 ) ) ), color, ${SAT.toFixed(3)} ), 0.0, 1.0 );
  }`);

// Inverse of the above: which scene-linear colour ends up on screen as this hex? (kept <= 1 so it never blooms)
const IN = new THREE.Matrix3().set(0.59719, 0.35458, 0.04823, 0.076, 0.90834, 0.01566, 0.0284, 0.13383, 0.83777).invert();
const OUT = new THREE.Matrix3().set(1.60475, -0.53108, -0.07367, -0.10208, 1.10813, -0.00605, -0.00327, -0.07276, 1.07602).invert();
export function fromDisplay(hex, max = 1) {
  const c = new THREE.Color(hex);
  c.multiplyScalar(Math.min(1, 0.8 / Math.max(c.r, c.g, c.b)));      // scene 1 shows as about 0.8: dim, keep the hue
  const l = 0.2126 * c.r + 0.7152 * c.g + 0.0722 * c.b;
  const v = new THREE.Vector3(c.r, c.g, c.b).addScalar(-l).multiplyScalar(1 / SAT).addScalar(l).applyMatrix3(OUT);
  const un = (y) => { y = Math.min(0.97, Math.max(0, y)); const A = 1 - 0.983729 * y, B = 0.0245786 - 0.432951 * y, C = -0.000090537 - 0.238081 * y; return (-B + Math.sqrt(B * B - 4 * A * C)) / (2 * A); };
  v.set(un(v.x), un(v.y), un(v.z)).applyMatrix3(IN).multiplyScalar(0.6 / EXPOSURE);
  const m = Math.max(v.x, v.y, v.z), k = m > max ? max / m : 1;
  return c.setRGB(Math.max(0, v.x * k), Math.max(0, v.y * k), Math.max(0, v.z * k), THREE.LinearSRGBColorSpace);
}

const VERT = 'varying vec2 vUv; void main(){ vUv = position.xy * 0.5 + 0.5; gl_Position = vec4(position.xy, 0.0, 1.0); }';
const LEVELS = 5;

export function createRender(renderer, scene, camera) {
  renderer.toneMapping = THREE.CustomToneMapping;
  renderer.toneMappingExposure = EXPOSURE;
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.info.autoReset = false;       // several passes per frame: count them together

  // ---- reflections: a tiny studio (sky above, warm floor, two softboxes) blurred once ----
  let env = null;
  try {
    const s = new THREE.Scene(), geo = new THREE.SphereGeometry(10, 24, 16), p = geo.attributes.position, col = [], c = new THREE.Color();
    const top = new THREE.Color('#dfeeff'), mid = new THREE.Color('#fff3e6'), low = new THREE.Color('#8a7a70');
    for (let i = 0; i < p.count; i++) { const y = p.getY(i) / 10; if (y > 0) c.copy(mid).lerp(top, Math.min(1, y * 1.6)); else c.copy(mid).lerp(low, Math.min(1, -y * 2.2)); col.push(c.r, c.g, c.b); }
    geo.setAttribute('color', new THREE.Float32BufferAttribute(col, 3));
    s.add(new THREE.Mesh(geo, new THREE.MeshBasicMaterial({ vertexColors: true, side: THREE.BackSide })));
    const box = (x, y, z, w, h, k) => { const m = new THREE.Mesh(new THREE.PlaneGeometry(w, h), new THREE.MeshBasicMaterial({ color: new THREE.Color(k, k, k * 0.95), side: THREE.DoubleSide })); m.position.set(x, y, z); m.lookAt(0, 0, 0); s.add(m); };
    box(4, 6, 4, 4, 3, 5); box(-5, 5, -3, 3, 4, 3.5); box(-3, 6, 5, 2.5, 2, 4); box(5, 4, -5, 2.5, 3, 3.5);
    const gen = new THREE.PMREMGenerator(renderer);
    env = gen.fromScene(s, 0.03).texture;
    gen.dispose(); s.traverse((o) => { o.geometry?.dispose(); o.material?.dispose(); });
  } catch { env = null; }

  // ---- post chain ----
  const gl = renderer.getContext();
  const hdrOk = (() => {
    try {
      if (!renderer.extensions.has('EXT_color_buffer_float') && !renderer.extensions.has('EXT_color_buffer_half_float')) return false;
      const t = new THREE.WebGLRenderTarget(4, 4, { type: THREE.HalfFloatType, depthBuffer: false });
      renderer.setRenderTarget(t);
      const ok = gl.checkFramebufferStatus(gl.FRAMEBUFFER) === gl.FRAMEBUFFER_COMPLETE;
      renderer.setRenderTarget(null); t.dispose();
      return ok;
    } catch { renderer.setRenderTarget(null); return false; }
  })();
  const samples = (() => { try { const s = gl.getInternalformatParameter(gl.RENDERBUFFER, gl.RGBA16F, gl.SAMPLES); return Math.min(4, s && s.length ? s[0] : 0); } catch { return 0; } })();

  const tri = new THREE.BufferGeometry();
  tri.setAttribute('position', new THREE.Float32BufferAttribute([-1, -1, 0, 3, -1, 0, -1, 3, 0], 3));
  const quad = new THREE.Mesh(tri), stage = new THREE.Scene(), eye = new THREE.Camera();
  quad.frustumCulled = false; stage.add(quad); stage.matrixWorldAutoUpdate = false;
  const pass = (uniforms, fragmentShader, extra) => new THREE.ShaderMaterial({ uniforms, vertexShader: VERT, fragmentShader: 'varying vec2 vUv;\n' + fragmentShader, depthTest: false, depthWrite: false, toneMapped: false, ...extra });
  const tex = () => ({ value: null }), px = () => ({ value: new THREE.Vector2() });
  const bright = pass({ t: tex(), p: px() }, /* glsl */`
    uniform sampler2D t; uniform vec2 p;
    vec3 f(vec2 o){                      // only what is brighter than about 1; weight tames single hot pixels
      vec3 c = min(texture2D(t, vUv + o * p).rgb, vec3(12.0)); float m = max(c.r, max(c.g, c.b));
      return c * smoothstep(1.0, 1.9, m) / (1.0 + m * 0.25);
    }
    void main(){ gl_FragColor = vec4((f(vec2(-1.0, -1.0)) + f(vec2(1.0, -1.0)) + f(vec2(-1.0, 1.0)) + f(vec2(1.0, 1.0))) * 0.25, 1.0); }`);
  const down = pass({ t: tex(), p: px() }, /* glsl */`
    uniform sampler2D t; uniform vec2 p;
    void main(){ gl_FragColor = vec4((texture2D(t, vUv).rgb * 4.0 + texture2D(t, vUv + p).rgb + texture2D(t, vUv - p).rgb + texture2D(t, vUv + vec2(p.x, -p.y)).rgb + texture2D(t, vUv - vec2(p.x, -p.y)).rgb) / 8.0, 1.0); }`);
  const up = pass({ t: tex(), p: px() }, /* glsl */`
    uniform sampler2D t; uniform vec2 p;
    void main(){
      vec2 q = p * 0.5; vec3 c = texture2D(t, vUv + vec2(-p.x, 0.0)).rgb + texture2D(t, vUv + vec2(p.x, 0.0)).rgb + texture2D(t, vUv + vec2(0.0, p.y)).rgb + texture2D(t, vUv + vec2(0.0, -p.y)).rgb;
      c += 2.0 * (texture2D(t, vUv + q).rgb + texture2D(t, vUv - q).rgb + texture2D(t, vUv + vec2(q.x, -q.y)).rgb + texture2D(t, vUv - vec2(q.x, -q.y)).rgb);
      gl_FragColor = vec4(c / 12.0 * 0.9, 1.0);
    }`, { blending: THREE.CustomBlending, blendSrc: THREE.OneFactor, blendDst: THREE.OneFactor, transparent: true });
  const final = pass({ t: tex(), b: tex() }, /* glsl */`
    uniform sampler2D t, b;
    void main(){
      vec3 c = texture2D(t, vUv).rgb + texture2D(b, vUv).rgb * 0.34;
      vec2 q = vUv - 0.5; c *= 1.0 - 0.42 * smoothstep(0.28, 0.85, length(q * vec2(0.85, 1.0)));
      gl_FragColor = vec4(c, 1.0);
      #include <tonemapping_fragment>
      #include <colorspace_fragment>
      gl_FragColor.rgb += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
    }`, { toneMapped: true });

  let hdr = null, mips = [], W = 1, H = 1, tier = 'high', litBy = null;
  const free = () => { hdr?.dispose(); for (const m of mips) m.dispose(); hdr = null; mips = []; };
  function build() {
    free();
    if (tier !== 'high' || !hdrOk) return;
    const o = { type: THREE.HalfFloatType, depthBuffer: false, minFilter: THREE.LinearFilter, magFilter: THREE.LinearFilter };
    hdr = new THREE.WebGLRenderTarget(W, H, { ...o, depthBuffer: true, samples });
    for (let i = 0, w = W, h = H; i < LEVELS; i++) { w = Math.max(2, w >> 1); h = Math.max(2, h >> 1); mips.push(new THREE.WebGLRenderTarget(w, h, o)); }
  }
  function blit(mat, from, to) {
    mat.uniforms.t.value = from.texture;
    if (mat.uniforms.p) mat.uniforms.p.value.set(1 / from.width, 1 / from.height);
    quad.material = mat; renderer.setRenderTarget(to); renderer.render(stage, eye);
  }

  // Shadows and reflections for the tier. The key light arrives later (sky.js), so this also runs from render().
  function applyTier() {
    const key = scene.userData.keyLight || null, on = tier !== 'low';
    scene.userData.tier = tier;
    scene.environment = on ? env : null;
    scene.environmentIntensity = 0.32;
    renderer.shadowMap.enabled = on;
    if (key) {
      key.castShadow = on;
      const w = tier === 'high' ? 1024 : 768, h = tier === 'high' ? 2048 : 1024;
      if (key.shadow.mapSize.x !== w || !on) { key.shadow.mapSize.set(w, h); key.shadow.map?.dispose(); key.shadow.map = null; }
    }
    scene.traverse((o) => { if (Array.isArray(o.material)) o.material.forEach((m) => { m.needsUpdate = true; }); else if (o.material) o.material.needsUpdate = true; });
    litBy = key;
  }

  return {
    get quality() { return tier; },
    render() {
      if (scene.userData.keyLight && scene.userData.keyLight !== litBy) applyTier();
      renderer.info.reset();
      if (!hdr) { renderer.setRenderTarget(null); renderer.render(scene, camera); return; }
      renderer.setRenderTarget(hdr);
      renderer.render(scene, camera);
      const auto = renderer.autoClear, sh = renderer.shadowMap.autoUpdate;
      renderer.autoClear = false; renderer.shadowMap.autoUpdate = false;
      blit(bright, hdr, mips[0]);
      for (let i = 1; i < LEVELS; i++) blit(down, mips[i - 1], mips[i]);
      for (let i = LEVELS - 1; i > 0; i--) blit(up, mips[i], mips[i - 1]);
      final.uniforms.b.value = mips[0].texture;
      blit(final, hdr, null);
      renderer.autoClear = auto; renderer.shadowMap.autoUpdate = sh;
    },
    resize(w, h, ratio) {
      renderer.setPixelRatio(ratio); renderer.setSize(w, h, false);
      const nw = Math.max(2, Math.floor(w * ratio)), nh = Math.max(2, Math.floor(h * ratio));
      if (nw !== W || nh !== H || (tier === 'high' && !hdr)) { W = nw; H = nh; build(); }
    },
    setQuality(q) {
      tier = q === 'low' || q === 'mid' ? q : 'high';
      build(); applyTier();
    },
  };
}
