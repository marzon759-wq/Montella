import * as THREE from 'three';
// Sıvı yüzeyi: oyuncuyu izleyen kutupsal ağ. Derinlik clipmap'ten okunur (kıyı köpüğü, renk, saydamlık).
export function createLiquid(kit, liq) {
  const { det, level, own, group, NOISE, ENV, CLIP, SURF, SHADE, DET, LG, SUNP, SUNV, mat, body } = kit, A = [56, 80, 112][det], RN = [44, 56, 72][det], P = [0, 0, 0], I = [], lava = liq.kind === 'lava';
  for (let j = 1; j <= RN; j++) { const r = 1.2 * (Math.pow(11600 / 1.2 + 1, j / RN) - 1) + j * .4; for (let i = 0; i < A; i++) { const a = (i + (j & 1) * .5) / A * Math.PI * 2; P.push(Math.cos(a) * r, 0, Math.sin(a) * r); } }
  for (let i = 0; i < A; i++) I.push(0, 1 + (i + 1) % A, 1 + i);
  for (let j = 0; j < RN - 1; j++) for (let i = 0; i < A; i++) { const o = 1 + j * A, a = o + i, b = o + (i + 1) % A, c = o + A + i, d = o + A + (i + 1) % A; if (j & 1) I.push(a, b, c, b, d, c); else I.push(a, b, c + 0, b, d, c); }
  const g = own(new THREE.BufferGeometry()); g.setAttribute('position', new THREE.Float32BufferAttribute(P, 3)); g.setIndex(I);
  const c = new THREE.Color(liq.color), hill = { terran: [.075, .085, .05], dunes: [.1, .05, .02], alien: [.09, .055, .075] }[body.surface.biome] || [.05, .04, .04];
  const vs = `${LG}${CLIP}uniform float uTime;uniform vec2 uWind;varying vec3 vW;varying vec2 vP;
    #include <shadowmap_pars_vertex>
    void main(){vec2 w=position.xz+uCtr;float d=length(position.xz),y=LIQY+bend(w);
     #ifdef LIQ_WATER
      vec2 e=normalize(uWind+1e-3);float am=length(uWind)*.016*(1.-smoothstep(60.,320.,d));y+=am*(sin(dot(w,e)*.42+uTime*1.5)+.6*sin(dot(w,vec2(e.x*.7-e.y*.7,e.x*.7+e.y*.7))*.71+uTime*2.)+.4*sin(dot(w,vec2(e.y,-e.x)*.9+e)*1.1-uTime*2.4));
     #endif
     vec3 W=vec3(w.x,y,w.y),WN=vec3(0,1,0);vW=W;vP=w;${SUNV}gl_Position=projectionMatrix*viewMatrix*vec4(W,1.);}`;
  const head = `${LG}${NOISE}${ENV}${CLIP}${SURF}${SHADE}${DET}${SUNP}varying vec3 vW;varying vec2 vP;`;
  const fsW = `${head}uniform vec3 uDeep,uHill,uSkyTop;uniform vec2 uWind;
    vec3 skyC(vec3 r){float n=1.-uNight*.94;vec3 h=uFogColor*n,t=min(uSkyTop,h*1.6+.02)*n;vec3 c=mix(h*1.05,t,pow(clamp(r.y,0.,1.),.42));c+=uSunColor*.05*pow(max(dot(r,uSunDir),0.),24.);return c+uFlash*uFogColor;}
    void main(){vec3 V=cameraPosition-vW;float dist=length(V);V/=max(dist,1e-3);float k;int l=lodAt(vP,k);float dep=LIQY-ground(vP);if(dep<-.6)discard;dep=max(dep,0.);
     vec4 Q=shadAt(vP,l,k);vec3 p=vec3(vP.x,0.,vP.y);float ws=length(uWind);vec2 fl=uWind/(ws+.5);
     #ifdef LIQ_METHANE
      const float K=.022;float t=uTime*.35;
     #else
      float K=.085+.02*ws;float t=uTime;
     #endif
     vec2 g=(dtl(tD0,vP+fl*t*.9,5.3).yz+dtl(tD0,vP*vec2(-1,1)+fl*t*.7+3.,3.1).yz*vec2(-1,1)*.8)*(1.-smoothstep(25.,140.,dist))+(dtl(tD0,vP+fl*t*1.7,23.).yz+dtl(tD0,-vP+fl*t*1.2,31.).yz*-1.)*.8*(1.-smoothstep(150.,900.,dist))+dtl(tD0,vP+fl*t*2.5,170.).yz*.55;
     float sg=smoothstep(.1,1.2,dep);vec3 N=normalize(vec3(-g.x*K*(.4+.6*sg),1.,-g.y*K*(.4+.6*sg)));
     // çok eğik bakışta normal'i ufka doğru yumuşat
     N=normalize(mix(N,vec3(0,1,0),clamp(1.-abs(V.y)*9.,0.,.72)));
     vec3 r=reflect(-V,N);r.y=abs(r.y)+.002;float nv=clamp(dot(N,V),0.,1.),fr=.02+.98*pow(1.-nv,5.);
     vec3 rc=skyC(r);
     #if DET>0
     {vec3 q=vec3(vP.x,LIQY,vP.y),rr=normalize(vec3(r.x,max(r.y,.004),r.z));float s=9.,hit=0.;for(int i=0;i<9;i++){vec3 e=q+rr*s;float kk;int ll=lodAt(e.xz,kk);float h=hTex(ll,ivec2(floor(e.xz/lvS(ll)+.5)))+bend(e.xz);float in_=smoothstep(-.02,.05,(h-e.y)/s);if(in_>hit){vec4 S=surfAt(e.xz,ll,0.);float nl=max(dot(vec3(S.x,.7,S.y),uSunDir),0.);vec3 hc=applyFog(uHill*(uSunColor*nl+uAmbient*1.6),e,cameraPosition);rc=mix(rc,hc,(in_-hit)/(1.-hit+1e-3));hit=in_;if(hit>.98)break;}s*=1.95;}}
     #endif
     float sd=Q.x*casterShadow(vW);if(sd>.01)sd*=sunMap(dist);
     float ro=mix(ROU,ROU*2.4,smoothstep(20.,1500.,dist)),a=ro*ro;vec3 H=normalize(uSunDir+V+1e-4);float nh=max(dot(N,H),0.),D=nh*nh*(a*a-1.)+1.;D=a*a/(3.14159*D*D);float glit=min(D*.25/(max(nv,.06)+.05),260.)*(.02+.98*pow(1.-max(dot(H,V),0.),5.));
     vec3 L=uSunColor*max(uSunDir.y,0.)*sd+uAmbient*1.5;
     float ex=exp(-dep*CLAR);vec3 bodyC=mix(uDeep,uDeep*1.5+SHAL,ex)*L;
     vec3 col=mix(bodyC,rc,fr)+uSunColor*sd*glit;float al=mix(1.-ex*.94,1.,fr);
     #ifdef LIQ_WATER
      float nz=dtl(tD1,vP+fl*t*.12,6.5).a,n2=dtl(tD0,vP-fl*t*.2,2.1).r*3.;float band=sin(dep*7.-uTime*.9+nz*5.)*.5+.5;
      float fo=(1.-smoothstep(.0,.75,dep))*smoothstep(.45,.8,band*.55+n2*.4+(1.-dep*1.4)*.35);
      float wc=smoothstep(6.5,16.,ws)*smoothstep(.62,.74,dtl(tD0,vP+fl*t*1.7,23.).a+.25*nz)*(1.-smoothstep(200.,1200.,dist));
      fo=clamp(fo+wc,0.,1.)*(1.-smoothstep(80.,400.,dist)*.6);col=mix(col,vec3(.75,.8,.82)*L*.75,fo);al=max(al,fo);
     #endif
     al*=smoothstep(0.,.06,dep+dist*.0004);
     gl_FragColor=vec4(applyFog(col,vW,cameraPosition),al);}`;
  const fsL = `${head}uniform sampler2D tC;
    void main(){vec3 V=cameraPosition-vW;float dist=length(V);V/=max(dist,1e-3);float dep=LIQY-ground(vP);if(dep<-.8)discard;vec3 p=vec3(vP.x,0.,vP.y);float t=uTime;
     vec2 w=vP+vec2(dtl(tD0,vP+t*.12,60.).a,dtl(tD0,vP.yx-t*.1,71.).a)*9.;vec2 f=vec2(.32,.18)*t;
     vec4 a=dtl(tC,w+f,17.),b=dtl(tC,w*1.02+f*.8,74.),n=dtl(tD0,w+f*.6,41.),m=dtl(tD0,vP+t*.25,230.),r=dtl(tD0,w+f,3.7);
     float far=smoothstep(120.,900.,dist);
     float ck=1.-smoothstep(.0,.2,a.a),cb=1.-smoothstep(.0,.11,b.a),pool=smoothstep(.5,.72,m.a+.45*(n.a-.42)+.5*exp(-max(dep,0.)*.6)*.45);
     float heat=clamp(max(ck*ck*.8,cb*.95)*(.55+.9*n.a)+pool*(.55+1.2*r.r+.5*n.a),0.,1.25);heat=mix(heat,.3+.55*pool+.35*cb,far*.6);
     vec3 em=vec3(9.5,1.35,.09)*pow(heat,2.6)+vec3(3.5,2.2,.5)*pow(max(heat-.72,0.)*2.,2.)+vec3(.35,.02,.0)*(1.-heat)*.6;
     vec3 N=normalize(vec3(0,1,0)-vec3(a.y,0,a.z)*.6*(1.-heat)-vec3(r.y,0,r.z)*.35-vec3(b.y,0,b.z)*.25);float k;int l=lodAt(vP,k);vec4 Q=shadAt(vP,l,k);
     vec3 col=shade(vec3(.018,.014,.013)*(.6+r.a),N,V,Q.x*casterShadow(vW),1.,.42,.05)*(1.-min(heat,1.))+em*(.85+.15*sin(t*.8+m.a*20.));
     gl_FragColor=vec4(applyFog(col,vW,cameraPosition),1.);}`;
  const D = `#define LIQY ${level.toFixed(2)}\n#define ROU ${liq.kind === 'methane' ? '.13' : '.2'}\n#define CLAR ${liq.kind === 'methane' ? '1.6' : '.42'}\n#define SHAL ${liq.kind === 'methane' ? 'vec3(.01,.005,.0)' : body.surface.biome === 'alien' ? 'vec3(.02,.04,.05)' : 'vec3(.03,.1,.09)'}\n`;
  const m = mat(vs, lava ? fsL : fsW, { defines: D, transparent: !lava, uniforms: { uDeep: { value: c.clone().multiplyScalar(liq.kind === 'methane' ? .5 : .8) }, uHill: { value: new THREE.Color(...hill) }, tC: { value: kit.crack?.() } } });
  const mesh = new THREE.Mesh(g, m); mesh.frustumCulled = false; mesh.receiveShadow = true; mesh.renderOrder = 2; group.add(mesh);
  return { update() {} };
}
