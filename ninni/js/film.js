// Film: derinliğe dayalı sis, ışık huzmesi, köşe gölgesi, odak ve renk
import * as THREE from 'three';
import { Pass, FullScreenQuad } from 'three/addons/postprocessing/Pass.js';
const VS = 'varying vec2 v;void main(){v=uv;gl_Position=vec4(position.xy,0.,1.);}', U = o => Object.fromEntries(Object.entries(o).map(([k, x]) => [k, { value: x }]));
const DEP = 'uniform sampler2D tD;uniform float zn,zf;float lz(vec2 u){float d=texture2D(tD,u).r;return zn*zf/(zf-d*(zf-zn));}';
export class Film extends Pass {
  constructor(low) {
    super(); this.low = low; this.cam = null; const S = (fs, u) => new THREE.ShaderMaterial({ vertexShader: VS, fragmentShader: fs, uniforms: U(u), depthTest: false, depthWrite: false, blending: THREE.NoBlending });
    // Yarım çözünürlük: r=köşe gölgesi, gba=huzme
    this.half = S(`varying vec2 v;uniform sampler2D tC;${DEP}uniform vec2 sun,px;uniform float shaft,asp,fl,t;float h(vec2 p){return fract(52.98*fract(dot(p,vec2(.0671,.00584))));}
      void main(){float z=lz(v),r=h(gl_FragCoord.xy),ao=0.;if(z<120.){float R=clamp(fl*.55/z,px.x*2.,.09);for(int i=0;i<${low ? 6 : 12};i++){float a=(float(i)+r)*2.399,q=sqrt((float(i)+.5)/${low ? 6 : 12}.)*R;vec2 o=vec2(cos(a),sin(a)*asp)*q;float d1=z-lz(v+o),d2=z-lz(v-o),w=q/fl*z;ao+=clamp((d1+d2)/w*1.1-.06,0.,1.)*smoothstep(3.2,1.,max(d1,d2)/(w+.001));}ao/=${low ? 6 : 12}.;}
      vec3 s=vec3(0.);if(shaft>.001){vec2 d=(sun-v)/${low ? 14 : 28}.;vec2 p=v+d*r;float w=1.;for(int i=0;i<${low ? 14 : 28};i++){vec2 q=clamp(p,0.,1.);float k=step(zf*.4,lz(q));vec3 c=min(texture2D(tC,q).rgb,vec3(4.));s+=c*k*w*smoothstep(.9,.0,distance(q,sun));w*=.95;p+=d;}s*=shaft/${low ? 14 : 28}.;}
      gl_FragColor=vec4(ao,s);}`, { tC: null, tD: null, zn: .1, zf: 2000, sun: new THREE.Vector2(), px: new THREE.Vector2(), shaft: 0, asp: 1, fl: 1, t: 0 });
    this.mix = S(`varying vec2 v;uniform sampler2D tC,tH;${DEP}uniform mat4 iv,ip;uniform vec3 cp,hc,sd,sc;uniform vec2 px;uniform float hd,hy,hk,aoS,t,focus,apt;
      float h3(vec3 p){p=fract(p*.1031);p+=dot(p,p.yzx+33.33);return fract((p.x+p.y)*p.z);}float n3(vec3 x){vec3 i=floor(x),f=fract(x);f=f*f*(3.-2.*f);return mix(mix(mix(h3(i),h3(i+vec3(1,0,0)),f.x),mix(h3(i+vec3(0,1,0)),h3(i+vec3(1,1,0)),f.x),f.y),mix(mix(h3(i+vec3(0,0,1)),h3(i+vec3(1,0,1)),f.x),mix(h3(i+vec3(0,1,1)),h3(i+vec3(1,1,1)),f.x),f.y),f.z);}
      void main(){vec3 c=texture2D(tC,v).rgb;float z=lz(v);vec4 H=vec4(0.);float W=0.;for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){vec2 u=v+vec2(i,j)*px*2.2;float w=exp(-abs(lz(u)-z)/(z*.03+.05))+.002;H+=texture2D(tH,u)*w;W+=w;}H/=W;c*=1.-H.r*aoS*smoothstep(140.,40.,z);
      if(hd>0.){vec4 q=ip*vec4(v*2.-1.,1.,1.);vec3 r=mat3(iv)*(q.xyz/q.w);float cz=length(r)/-(q.z/q.w);r=normalize(r);float D=min(z*cz,260.),a=0.;const int N=${low ? 5 : 9};float dt=D/float(N),j=fract(52.98*fract(dot(gl_FragCoord.xy,vec2(.0671,.00584))));for(int i=0;i<N;i++){vec3 p=cp+r*dt*(float(i)+j);float d=exp(-max(0.,p.y-hy)*hk);d*=.35+1.3*n3(p*vec3(.09,.16,.09)+vec3(t*.12,0.,t*.05));a+=d*dt;}a=1.-exp(-a*hd);float s=pow(max(dot(r,sd),0.),5.);c=mix(c,hc+sc*s,a*.94);}
      c+=H.gba;float co=clamp((z-focus)/z*apt,-1.,1.);gl_FragColor=vec4(min(c,vec3(30.)),co*.5+.5);}`, { tC: null, tH: null, tD: null, zn: .1, zf: 2000, iv: new THREE.Matrix4(), ip: new THREE.Matrix4(), cp: new THREE.Vector3(), hc: new THREE.Color(), sd: new THREE.Vector3(0, 1, 0), sc: new THREE.Color(0), px: new THREE.Vector2(), hd: 0, hy: 0, hk: .2, aoS: 1, t: 0, focus: 6, apt: 0 });
    this.dof = S(`varying vec2 v;uniform sampler2D tC;uniform float asp,R;void main(){vec4 c=texture2D(tC,v);float a=abs(c.a*2.-1.);vec3 s=c.rgb;float W=1.,r=fract(52.98*fract(dot(gl_FragCoord.xy,vec2(.0671,.00584))))*.6;for(int i=1;i<${low ? 18 : 40};i++){float f=float(i),q=sqrt(f/${low ? 18 : 40}.),g=f*2.39996+r;vec2 o=vec2(cos(g),sin(g)*asp)*q*R;vec4 e=texture2D(tC,v+o);float b=e.a*2.-1.,k=b<c.a*2.-1.?abs(b):min(abs(b),a);float w=smoothstep(q-.12,q+.05,k);w*=1.+min(3.,dot(e.rgb,vec3(.3)))*.7;s+=e.rgb*w;W+=w;}gl_FragColor=vec4(s/W,1.);}`, { tC: null, asp: 1, R: .014 });
    this.q = new FullScreenQuad(this.half); this.rt = new THREE.WebGLRenderTarget(4, 4, { type: THREE.HalfFloatType }); this.rt2 = new THREE.WebGLRenderTarget(4, 4, { type: THREE.HalfFloatType }); this.o = {}; this.w = new THREE.Vector3(); this.f = 6;
  }
  setSize(w, h) { const k = this.low ? .4 : .5; this.rt.setSize(Math.max(1, w * k | 0), Math.max(1, h * k | 0)); this.rt2.setSize(w, h); this.asp = w / h; }
  draw(r, m, rt) { this.q.material = m; r.setRenderTarget(rt); this.q.render(r); }
  render(r, write, read) {
    const c = this.cam, o = this.o, a = this.half.uniforms, b = this.mix.uniforms, d = read.depthTexture; for (const u of [a, b]) { u.tC.value = read.texture; u.tD.value = d; u.zn.value = c.near; u.zf.value = c.far; u.t.value = this.time; }
    const s = this.w.copy(o.sun || { x: 0, y: 1, z: 0 }).normalize(); b.sd.value.copy(s); c.getWorldDirection(b.cp.value); const f = b.cp.value.dot(s); s.multiplyScalar(500).add(c.position).project(c); a.sun.value.set(s.x * .5 + .5, s.y * .5 + .5); a.shaft.value = (o.shaft || 0) * THREE.MathUtils.smoothstep(f, .15, .6) * THREE.MathUtils.smoothstep(2.2 - Math.hypot(s.x, s.y), 0, 1); a.asp.value = this.asp; a.fl.value = c.projectionMatrix.elements[0] * .5; a.px.value.set(1 / this.rt.width, 1 / this.rt.height); b.px.value.copy(a.px.value);
    c.updateMatrixWorld(); b.iv.value.copy(c.matrixWorld); b.ip.value.copy(c.projectionMatrixInverse); b.cp.value.copy(c.position); b.hd.value = o.hd || 0; b.hy.value = o.hy || 0; b.hk.value = o.hk || .2; if (o.hc != null) b.hc.value.set(o.hc); if (o.sc != null) b.sc.value.set(o.sc); b.aoS.value = o.ao ?? 1.1; b.focus.value = this.f; b.apt.value = this.apt || 0;
    this.draw(r, this.half, this.rt); b.tH.value = this.rt.texture; const on = b.apt.value > .02; this.draw(r, this.mix, on ? this.rt2 : write); if (on) { const e = this.dof.uniforms; e.tC.value = this.rt2.texture; e.asp.value = this.asp; e.R.value = this.low ? .01 : .015; this.draw(r, this.dof, write); }
  }
}
export const Grade = {
  uniforms: { tDiffuse: { value: null }, t: { value: 0 }, tint: { value: new THREE.Color(1, 1, 1) }, shC: { value: new THREE.Color(.5, .5, .5) }, hiC: { value: new THREE.Color(.5, .5, .5) }, con: { value: 1 }, sat: { value: 1 }, cold: { value: 0 }, fade: { value: 1 }, wet: { value: 0 }, cine: { value: 0 } }, vertexShader: VS,
  fragmentShader: `varying vec2 v;uniform sampler2D tDiffuse;uniform float t,cold,fade,wet,con,sat,cine;uniform vec3 tint,shC,hiC;
  float h(vec2 p){return fract(sin(dot(p,vec2(12.98,78.23)))*43758.5);}
  void main(){vec2 c=v-.5;float r=dot(c,c);vec2 u=v+wet*.006*vec2(sin(v.y*30.+t*3.),cos(v.x*26.+t*2.));
  vec2 ab=c*r*(.012+.012*cine);vec3 k=vec3(texture2D(tDiffuse,u+ab).r,texture2D(tDiffuse,u).g,texture2D(tDiffuse,u-ab).b);k*=tint;
  float l=dot(k,vec3(.3,.59,.11));k=mix(vec3(l),k,sat);k+=(shC-.5)*(1.-smoothstep(0.,.55,l))*.22+(hiC-.5)*smoothstep(.35,1.,l)*.3;k=mix(k,k*k*(3.-2.*k),con-1.);k=max(k,0.);k=k*.985+.008;
  k*=1.-smoothstep(.12,.62,r)*(.75+.25*cine);
  float fr=smoothstep(.16,.5,r+.05*sin(atan(c.y,c.x)*17.)*r)*cold;k=mix(k,vec3(.62,.78,.95)*.55,fr*.75);
  k=mix(k,k*vec3(.45,.75,.8),wet);float g=h(floor(v*vec2(1500.,850.))+fract(t)*91.)-.5+h(v*913.+fract(t))-.5;k+=g*.028*(1.1-l);gl_FragColor=vec4(k*fade,1.);}` };
