import * as THREE from 'three';
import { NOISE } from '../core/glsl.js';
// Birinci şahıs kokpit: kanopi çerçevesi + gösterge paneli. Göz orijinde, -Z ileri (metre). Derinliği öne sıkıştırılır, yakın düzlem kesmez.
export function createCockpit() {
  const pos = [], nor = [], at = [], a = new THREE.Vector3(), b = new THREE.Vector3(), n = new THREE.Vector3();
  const quad = (A, B, C, D, k = 0) => { a.set(B[0] - A[0], B[1] - A[1], B[2] - A[2]); b.set(D[0] - A[0], D[1] - A[1], D[2] - A[2]); n.crossVectors(a, b).normalize(); const c = [(A[0] + C[0]) / 2, (A[1] + C[1]) / 2, (A[2] + C[2]) / 2]; if (n.x * c[0] + n.y * c[1] + n.z * c[2] > 0) n.negate(); const uv = [[0, 0], [1, 0], [1, 1], [0, 1]], P = [A, B, C, D]; for (const i of [0, 1, 2, 0, 2, 3]) { pos.push(...P[i]); nor.push(n.x, n.y, n.z); at.push(uv[i][0], uv[i][1], k); } };
  // İki nokta arasında pahlı çubuk
  const bar = (p, q, w, d) => { const S = [[-1, 0], [-.6, 1], [.6, 1], [1, 0]]; for (let i = 0; i < 3; i++) { const [s, t] = S[i], [s2, t2] = S[i + 1], vx = Math.abs(q[1] - p[1]) > Math.abs(q[0] - p[0]), f = (P, s, t) => vx ? [P[0] + s * w, P[1], P[2] + t * d] : [P[0], P[1] + s * w, P[2] + t * d]; quad(f(p, s, t), f(p, s2, t2), f(q, s2, t2), f(q, s, t)); } };
  for (const m of [1, -1]) {
    bar([.335 * m, -.5, -1.02], [.235 * m, .62, -.86], .016, .035); bar([.72 * m, -.46, -.62], [.46 * m, .66, -.52], .022, .04);
    bar([0, .545, -.98], [.25 * m, .53, -.92], .022, .04); bar([.25 * m, .53, -.92], [.52 * m, .5, -.56], .02, .04);
  }
  // Panel: siperlik + eğimli yüz (parça parça, yay biçiminde)
  const N = 14, X = (i) => -1 + i / N * 2, prof = (x) => { const c = 1 - x * x; return { z: -.72 - c * .2, y: -.415 + c * .022 - Math.abs(x) * .03 }; };
  for (let i = 0; i < N; i++) { const p = prof(X(i)), q = prof(X(i + 1)), x0 = X(i) * .78, x1 = X(i + 1) * .78;
    quad([x0, p.y - .012, p.z - .1], [x1, q.y - .012, q.z - .1], [x1, q.y, q.z], [x0, p.y, p.z]); quad([x0, p.y, p.z], [x1, q.y, q.z], [x1, q.y - .006, q.z + .002], [x0, p.y - .006, p.z + .002], 4); quad([x0, p.y - .006, p.z + .002], [x1, q.y - .006, q.z + .002], [x1, q.y - .3, q.z + .16], [x0, p.y - .3, p.z + .16]); }
  const scr = (x0, x1, k) => { const f = (x, d) => { const p = prof(x / .78); return [x, p.y - .032 - d * .12, p.z + .012 + d * .062]; }; quad(f(x0, 1), f(x1, 1), f(x1, 0), f(x0, 0), k); };
  scr(-.075, .075, 1); scr(-.215, -.09, 2); scr(.09, .215, 3); scr(-.45, -.24, 2); scr(.24, .45, 3);
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(nor, 3)); g.setAttribute('aU', new THREE.Float32BufferAttribute(at, 3));
  const u = { uRot: { value: new THREE.Matrix3() }, uSun: { value: new THREE.Vector3(0, 1, 0) }, uSunC: { value: new THREE.Color(1, 1, 1) }, uAmb: { value: new THREE.Color(.01, .012, .018) }, uT: { value: 0 }, uAtt: { value: new THREE.Vector2() }, uSpd: { value: 0 }, uX: { value: 1 } };
  const m = new THREE.ShaderMaterial({ uniforms: u, side: THREE.DoubleSide,
    vertexShader: `attribute vec3 aU;uniform mat3 uRot;uniform float uX;varying vec3 vU,vN,vP;void main(){vU=aU;vN=normal;vec3 p=position;p.x*=uX;vP=p;vec4 c=projectionMatrix*vec4(mat3(viewMatrix)*(uRot*p),1.);float d=length(p);c.z=c.w*(-.9995+.012*d);gl_Position=c;}`,
    fragmentShader: `uniform vec3 uSun,uSunC,uAmb;uniform float uT,uSpd;uniform vec2 uAtt;varying vec3 vU,vN,vP;${NOISE}
float ln(float d,float w){return smoothstep(w,w*.35,abs(d));}
void main(){vec3 N=normalize(vN),W=-normalize(vP);float k=floor(vU.z+.5);vec2 q=vU.xy;vec3 alb=vec3(.028,.03,.034)*(.75+.5*vnoise(vP*38.));
 float nl=max(dot(N,uSun),0.);vec3 H=normalize(uSun+W+1e-4);vec3 col=alb*(uSunC*nl*.9+uAmb*2.)+uSunC*pow(max(dot(N,H),0.),38.)*.05*step(.001,nl);
 col+=vec3(.05,.16,.22)*exp(-max(-.42-vP.y,0.)*9.)*exp(-abs(vP.x)*1.6)*.09*step(vP.y,-.3);col+=vec3(.7,.34,.12)*exp(-length(vP-vec3(0.,.62,-.7))*3.4)*.05;
 float fr=pow(1.-abs(dot(N,W)),4.);col+=uAmb*fr*3.;
 if(k==4.)col+=mix(vec3(.12,.6,.8),vec3(1.,.42,.12),smoothstep(.75,1.,uSpd))*(.45+.55*uSpd)*.5;
 if(k>=1.&&k<=3.){vec2 c=q-.5;float ed=smoothstep(0.,.05,min(min(q.x,1.-q.x),min(q.y,1.-q.y)));vec3 s=vec3(.004,.012,.018);
  vec3 cy=vec3(.18,.85,1.),am=vec3(1.,.48,.14);
  if(k==1.){vec2 r=vec2(c.x*1.25,c.y);float cs=cos(uAtt.y),sn=sin(uAtt.y);r=mat2(cs,sn,-sn,cs)*r;float y=r.y+uAtt.x*.4;s+=mix(vec3(.10,.045,.02),vec3(.015,.06,.11),step(0.,y));s+=cy*ln(y,.012)*.9;float l=fract(y*8.)-.5;s+=cy*ln(l,.08)*step(abs(r.x),.12)*.35;s+=am*(ln(c.y,.014)*step(.06,abs(c.x))*step(abs(c.x),.2)+ln(length(c*vec2(1.25,1.)),.02))*1.2;s*=smoothstep(.5,.44,length(c*vec2(1.,1.)));}
  if(k==2.){float b=floor(q.x*9.),h=.18+.7*uSpd*(.6+.4*hash11(b+3.))+.06*sin(uT*3.+b*1.7);s+=mix(cy,am,smoothstep(.55,.9,q.y))*step(q.y,h)*step(.25,fract(q.x*9.))*step(.35,fract(q.y*14.))*.7;s+=cy*ln(q.y-.94,.012)*.5;}
  if(k==3.){float r=length(c*vec2(1.2,1.)),a=atan(c.y,c.x);float sw=fract(a/6.2832-uT*.18);s+=cy*(ln(fract(r*7.)-.5,.07)*.22+pow(sw,9.)*.4)*step(r,.46);vec2 id=floor(q*9.);float h=hash12(id);s+=am*step(.93,h)*exp(-dot(fract(q*9.)-.5,fract(q*9.)-.5)*18.)*(.5+.5*sin(uT*2.+h*40.))*2.;}
  col=s*ed*1.15+col*.12;}
 gl_FragColor=vec4(max(col,vec3(0.)),1.);}` });
  const mesh = new THREE.Mesh(g, m); mesh.frustumCulled = false; mesh.renderOrder = -90; mesh.visible = false; return { mesh, u };
}
