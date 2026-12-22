// The picture is made of three painted canvases and one shader:
//   A: the dry world as it is, B: the sea as it was, E: things that shine.
// The shader opens the sea inside the lantern's water, lights both worlds and adds glow, shafts, caustics and grain.
const GFX = (() => {
  const A = canvas(2, 2), B = canvas(2, 2), E = canvas(2, 2), a = A.getContext('2d'), b = B.getContext('2d'), e = E.getContext('2d');
  let gl, P = {}, tA, tB, tE, tP, F = {}, out, scale = 1, rw = 0, rh = 0;
  const VS = `#version 300 es
in vec2 p;out vec2 uv;void main(){uv=p*.5+.5;gl_Position=vec4(p,0.,1.);}`;
  const HEAD = `#version 300 es
precision highp float;in vec2 uv;out vec4 o;
float h21(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
float ns(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h21(i),h21(i+vec2(1,0)),f.x),mix(h21(i+vec2(0,1)),h21(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p){return ns(p)*.55+ns(p*2.1+7.)*.3+ns(p*4.3+3.)*.15;}
`;
  const SCENE = HEAD + `
uniform sampler2D A,B,E;uniform vec2 res,cam;uniform float t,wetOn,flood,heat,dry,rays,seaRays;uniform vec3 bub[8];uniform int nb;
uniform vec4 lp[28];uniform vec3 lc[28];uniform int nl;uniform vec3 amb,seaAmb,rim,rayCol;
float sm(float a,float b,float k){float h=clamp(.5+.5*(b-a)/k,0.,1.);return mix(b,a,h)-k*h*(1.-h);}
float field(vec2 p){float d=9999.;for(int i=0;i<nb;i++){vec2 q=p-bub[i].xy;float an=atan(q.y,q.x),r=bub[i].z;
 float w=(sin(an*3.+t*1.7+float(i))*.022+sin(an*5.-t*2.3)*.014+sin(an*9.+t*3.1)*.006)*r;d=sm(d,length(q)-r-w,46.);}
 float y=res.y*(1.-flood*1.15)+sin(p.x*.012+t*1.3)*9.*step(.001,flood)+sin(p.x*.031-t*2.)*4.;if(flood>0.)d=min(d,y-p.y);return d;}
float caus(vec2 p){p*=.011;float c=0.,s=1.;for(int i=0;i<3;i++){p+=vec2(sin(p.y*1.7+t*.55),cos(p.x*1.5-t*.45))*.75;c+=abs(sin(p.x)*cos(p.y))*s;s*=.6;p*=1.35;}return pow(clamp(1.-c*.75,0.,1.),3.);}
void main(){
 vec2 s=vec2(uv.x,1.-uv.y),p=s*res,w=p+cam;
 float d=nb>0||flood>0.?field(p):9999.,wet=wetOn*smoothstep(1.5,-1.5,d);
 vec3 L=vec3(0),G=vec3(0);
 for(int i=0;i<nl;i++){float q=length(p-lp[i].xy)/lp[i].z;if(q<1.){float f=(1.-q*q);f*=f;L+=lc[i]*f*lp[i].w;G+=lc[i]*pow(1.-q,3.)*.10*lp[i].w;}}
 vec2 hz=vec2(sin(p.y*.09+t*3.)+sin(p.y*.21-t*4.1),0.)*heat*smoothstep(.35,.75,s.y)*.0011;
 vec3 a=texture(A,s+hz).rgb;vec3 col=a*(amb+L)+G;
 // dry light through the dust
 float sh=fbm(vec2((p.x+p.y*.55+cam.x*.35)*.0065,t*.05))*fbm(vec2((p.x+p.y*.55+cam.x*.35)*.021+9.,t*.03));
 col+=rayCol*rays*smoothstep(.18,.6,sh)*(1.-s.y*.7)*(.6+.8*ns(w*.01+t*.1));
 if(wet>0.){
  vec2 g=vec2(field(p+vec2(2,0))-d,field(p+vec2(0,2))-d)*.5;float rimw=smoothstep(-46.,0.,d);
  vec2 off=(-g*rimw*rimw*20.+vec2(sin(w.y*.03+t*1.6),cos(w.x*.027+t*1.3))*1.7)/res;
  vec3 b;b.r=texture(B,s+off*1.08).r;b.g=texture(B,s+off).g;b.b=texture(B,s+off*.92).b;
  float lum=dot(b,vec3(.3,.59,.11));
  vec3 lit=b*(seaAmb+L*.18)+G*.15;
  lit+=caus(w+off*res*2.)*vec3(.55,.95,.9)*(.12+lum*.75)*.55;
  float bs=fbm(vec2((p.x+p.y*.35+cam.x*.6)*.008,t*.09))*ns(vec2((p.x+p.y*.35+cam.x*.6)*.03,t*.16));
  lit+=vec3(.35,.85,.85)*smoothstep(.16,.5,bs)*(1.-s.y*.8)*seaRays;
  float rl=smoothstep(-16.,-1.,d)*(.55+.45*max(0.,dot(normalize(g+1e-5),vec2(-.4,-.9))));
  lit+=rim*rl*.75*(1.-step(.9,flood));
  col=mix(col,lit,wet);
 }
 // the wet edge glows a little into the dry air
 if(d<9000.)col+=rim*exp(-max(d,0.)/26.)*.16*(1.-wet)*wetOn;
 col+=texture(E,s).rgb*1.25;
 if(dry>0.){float v=length((s-.5)*vec2(1.25,1.1));vec2 c=w*.018;float cr=1.-smoothstep(.0,.05,abs(fbm(c)-.5));float m=smoothstep(.95-dry*.75,1.15-dry*.5,v+fbm(c*.5)*.25);col=mix(col,vec3(dot(col,vec3(.33)))*vec3(1.1,.82,.55),dry*.7);col=mix(col,vec3(.16,.09,.05)+cr*vec3(.35,.18,.06),m);}
 o=vec4(col,1.);}`;
  const BRIGHT = HEAD + `uniform sampler2D T;void main(){vec3 c=texture(T,uv).rgb;float l=max(c.r,max(c.g,c.b));o=vec4(c*smoothstep(.62,1.25,l),1.);}`;
  const BLUR = HEAD + `uniform sampler2D T;uniform vec2 d;void main(){vec3 c=texture(T,uv).rgb*.227;c+=(texture(T,uv+d*1.385).rgb+texture(T,uv-d*1.385).rgb)*.316;c+=(texture(T,uv+d*3.231).rgb+texture(T,uv-d*3.231).rgb)*.0703;o=vec4(c,1.);}`;
  const FINAL = HEAD + `uniform sampler2D T,B1,B2,PA;uniform vec2 res;uniform float t,bars,fade,flash,sat,grain;uniform vec3 lift,gain,fadeCol;
void main(){vec2 s=uv;vec2 q=(uv-.5);float ab=dot(q,q)*.0045;
 vec3 c=vec3(texture(T,s+q*ab).r,texture(T,s).g,texture(T,s-q*ab).b);
 c+=texture(B1,s).rgb*.55+texture(B2,s).rgb*.75;
 c=c*gain+lift*(1.-c);c=mix(vec3(dot(c,vec3(.3,.59,.11))),c,sat);
 c=c/(1.+max(c-.72,0.)*.75);                              // soft shoulder
 float pa=texture(PA,uv*res/620.).r;c*=mix(1.,.86+pa*.2,.55); // paper
 c*=1.-smoothstep(.32,1.05,length(q*vec2(1.15,1.25)))*.62;
 c+=(h21(uv*res+fract(t)*91.)-.5)*grain;
 c=mix(c,vec3(.93,.98,.97),flash);c=mix(c,fadeCol,fade);
 float b=bars*.115;if(uv.y<b||uv.y>1.-b)c=vec3(0);
 o=vec4(c,1.);}`;
  function prog(fs) {
    const p = gl.createProgram();
    for (const [ty, src] of [[gl.VERTEX_SHADER, VS], [gl.FRAGMENT_SHADER, fs]]) { const s = gl.createShader(ty); gl.shaderSource(s, src); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw Error(gl.getShaderInfoLog(s)); gl.attachShader(p, s); }
    gl.bindAttribLocation(p, 0, 'p'); gl.linkProgram(p); if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw Error(gl.getProgramInfoLog(p));
    const u = {}; for (let i = 0, n = gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS); i < n; i++) { const nm = gl.getActiveUniform(p, i).name; u[nm.replace('[0]', '')] = gl.getUniformLocation(p, nm); }
    return { p, u };
  }
  const tex = (wrap, w, h) => { const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, wrap], [gl.TEXTURE_WRAP_T, wrap]]) gl.texParameteri(gl.TEXTURE_2D, k, v); if (w) gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, w, h, 0, gl.RGBA, gl.UNSIGNED_BYTE, null); return t; };
  const target = (w, h) => { const t = tex(gl.CLAMP_TO_EDGE, w, h), f = gl.createFramebuffer(); gl.bindFramebuffer(gl.FRAMEBUFFER, f); gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t, 0); return { t, f, w, h }; };
  function init(cv) {
    out = cv; gl = cv.getContext('webgl2', { alpha: false, antialias: false, powerPreference: 'high-performance' });
    if (!gl) return false;
    setup(); cv.addEventListener('webglcontextlost', e => e.preventDefault()); cv.addEventListener('webglcontextrestored', () => { setup(); rw = 0; resize(scale); });
    return true;
  }
  function setup() {
    P = { scene: prog(SCENE), bright: prog(BRIGHT), blur: prog(BLUR), final: prog(FINAL) };
    const v = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, v); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
    tA = tex(gl.CLAMP_TO_EDGE); tB = tex(gl.CLAMP_TO_EDGE); tE = tex(gl.CLAMP_TO_EDGE); tP = tex(gl.REPEAT);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, IMG.paper);
  }
  function resize(q) {
    scale = q; VW = Math.round(clamp(innerWidth / innerHeight, 1.2, 2.3) * VH);
    const w = Math.round(VW * q), h = Math.round(VH * q); if (w === rw && h === rh) return;
    rw = w; rh = h; for (const c of [A, B, out]) { c.width = w; c.height = h; } E.width = w >> 1; E.height = h >> 1;
    for (const k in F) { gl.deleteTexture(F[k].t); gl.deleteFramebuffer(F[k].f); }
    F = { s: target(w, h), b1: target(w >> 2, h >> 2), b2: target(w >> 2, h >> 2), c1: target(w >> 4, h >> 4), c2: target(w >> 4, h >> 4) };
  }
  function begin() {
    a.setTransform(scale, 0, 0, scale, 0, 0); b.setTransform(scale, 0, 0, scale, 0, 0); e.setTransform(1, 0, 0, 1, 0, 0); e.clearRect(0, 0, E.width, E.height); e.setTransform(scale / 2, 0, 0, scale / 2, 0, 0); e.globalCompositeOperation = 'lighter';
    for (const g of [a, b]) { g.globalAlpha = 1; g.globalCompositeOperation = 'source-over'; }
  }
  const bind = (n, t) => { gl.activeTexture(gl.TEXTURE0 + n); gl.bindTexture(gl.TEXTURE_2D, t); };
  const pass = (pr, f, w, h) => { gl.useProgram(pr.p); gl.bindFramebuffer(gl.FRAMEBUFFER, f); gl.viewport(0, 0, w, h); };
  const draw = () => gl.drawArrays(gl.TRIANGLES, 0, 3);
  const bubA = new Float32Array(24), lpA = new Float32Array(112), lcA = new Float32Array(84);
  // f: everything the shader needs this frame (see defaults in game.js FX)
  function present(f) {
    gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, true); const up = (t, c, n) => { bind(n, t); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, c); };
    up(tA, A, 0); if (f.wet) up(tB, B, 1); else bind(1, tA); up(tE, E, 2);
    const s = P.scene, u = s.u; pass(s, F.s.f, rw, rh);
    gl.uniform1i(u.A, 0); gl.uniform1i(u.B, 1); gl.uniform1i(u.E, 2); gl.uniform2f(u.res, VW, VH); gl.uniform2f(u.cam, f.cx % 40000, f.cy);
    gl.uniform1f(u.t, f.t % 1000); gl.uniform1f(u.wetOn, f.wet ? 1 : 0); gl.uniform1f(u.flood, f.flood); gl.uniform1f(u.heat, f.heat); gl.uniform1f(u.dry, f.dry); gl.uniform1f(u.rays, f.rays); gl.uniform1f(u.seaRays, f.seaRays);
    const nb = Math.min(8, f.bubbles.length), nl = Math.min(28, f.lights.length);
    for (let i = 0; i < nb; i++) bubA.set(f.bubbles[i], i * 3);
    for (let i = 0; i < nl; i++) { const l = f.lights[i]; lpA.set([l[0], l[1], l[2], l[4] ?? 1], i * 4); lcA.set(l[3], i * 3); }
    gl.uniform3fv(u.bub, bubA); gl.uniform1i(u.nb, nb); gl.uniform4fv(u.lp, lpA); gl.uniform3fv(u.lc, lcA); gl.uniform1i(u.nl, nl);
    gl.uniform3fv(u.amb, f.amb); gl.uniform3fv(u.seaAmb, f.seaAmb); gl.uniform3fv(u.rim, f.rim); gl.uniform3fv(u.rayCol, f.rayCol); draw();
    pass(P.bright, F.b1.f, F.b1.w, F.b1.h); bind(0, F.s.t); gl.uniform1i(P.bright.u.T, 0); draw();
    const bl = (src, dst, x, y) => { pass(P.blur, dst.f, dst.w, dst.h); bind(0, src.t); gl.uniform1i(P.blur.u.T, 0); gl.uniform2f(P.blur.u.d, x / dst.w, y / dst.h); draw(); };
    bl(F.b1, F.b2, 1, 0); bl(F.b2, F.b1, 0, 1); bl(F.b1, F.c1, 1, 0); bl(F.c1, F.c2, 0, 1); bl(F.c2, F.c1, 1.8, 0); bl(F.c1, F.c2, 0, 1.8);
    const z = P.final, v = z.u; pass(z, null, rw, rh); bind(0, F.s.t); bind(1, F.b1.t); bind(2, F.c2.t); bind(3, tP);
    gl.uniform1i(v.T, 0); gl.uniform1i(v.B1, 1); gl.uniform1i(v.B2, 2); gl.uniform1i(v.PA, 3); gl.uniform2f(v.res, VW, VH);
    for (const k of ['bars', 'fade', 'flash', 'sat', 'grain']) gl.uniform1f(v[k], f[k]); gl.uniform1f(v.t, f.t % 1000);
    gl.uniform3fv(v.lift, f.lift); gl.uniform3fv(v.gain, f.gain); gl.uniform3fv(v.fadeCol, f.fadeCol); draw();
  }
  return { init, resize, begin, present, a, b, e, get scale() { return scale; } };
})();
