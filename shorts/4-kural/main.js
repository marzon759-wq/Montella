import * as T from 'three';
import {EffectComposer} from 'three/addons/postprocessing/EffectComposer.js';
import {RenderPass} from 'three/addons/postprocessing/RenderPass.js';
import {UnrealBloomPass} from 'three/addons/postprocessing/UnrealBloomPass.js';
import {ShaderPass} from 'three/addons/postprocessing/ShaderPass.js';
import {makeLobby} from './lobby.js';import {makeHotel} from './hotel.js';
import {clamp,ss,mix,rng,grime} from './kit.js';import {FPS,DUR,CUT as C,VO,RULE} from './timeline.js';
const W=1080,H=1920;
await Promise.all([document.fonts.load('700 80px Oswald','ĞğşıİAçöü'),document.fonts.load('400 80px "Bebas Neue"','A6')]);
const R=new T.WebGLRenderer({antialias:false,preserveDrawingBuffer:true});R.setPixelRatio(1);R.setSize(W,H,false);R.shadowMap.enabled=true;R.shadowMap.type=T.PCFSoftShadowMap;R.toneMapping=T.NoToneMapping;R.outputColorSpace=T.LinearSRGBColorSpace;
const out=document.createElement('canvas');out.width=W;out.height=H;document.body.append(out);const g=out.getContext('2d');
const cam=new T.PerspectiveCamera(50,W/H,.03,300),lob=makeLobby(R),hot=makeHotel();
const rt=new T.WebGLRenderTarget(W,H,{type:T.HalfFloatType,samples:4}),co=new EffectComposer(R,rt);const rp=new RenderPass(lob.S,cam);co.addPass(rp);const bl=new UnrealBloomPass(new T.Vector2(W/2,H/2),.5,.7,.8);co.addPass(bl);
const fin=new ShaderPass({uniforms:{tDiffuse:{value:null},t:{value:0},whip:{value:new T.Vector2()},ca:{value:.0},fade:{value:1},white:{value:0},red:{value:0},glitch:{value:0},ex:{value:1},cold:{value:0}},vertexShader:`varying vec2 v;void main(){v=uv;gl_Position=vec4(position.xy,0.,1.);}`,
fragmentShader:`uniform sampler2D tDiffuse;uniform float t,ca,fade,white,red,glitch,ex,cold;uniform vec2 whip;varying vec2 v;float h(vec2 p){return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453);}
vec3 aces(vec3 x){return clamp((x*(2.51*x+.03))/(x*(2.43*x+.59)+.14),0.,1.);}vec2 mir(vec2 u){return 1.-abs(1.-mod(u,2.));}
vec3 smp(vec2 u){vec2 d=u-.5;float k=ca*(.4+dot(d,d)*2.);return vec3(texture2D(tDiffuse,mir(u+d*k)).r,texture2D(tDiffuse,mir(u)).g,texture2D(tDiffuse,mir(u-d*k)).b);}
void main(){vec2 u=v;float b=floor(v.y*28.),q=floor(t*18.);u.x+=glitch*(h(vec2(b,q))-.5)*.18*step(.62,h(vec2(b+3.,q)));u+=whip*.35;vec3 c=vec3(0.);float L=length(whip);if(L>.004){float j=h(v*911.+t);for(int i=0;i<18;i++)c+=smp(u+whip*((float(i)+j)/18.-.5)*.8);c/=18.;}else c=smp(u);
c*=ex;c=aces(c);float l=dot(c,vec3(.3,.59,.11));c=mix(vec3(l),c,1.08);c=mix(c*vec3(1.03,1.,.96)+vec3(-.004,.004,.012)*(1.-l),c*vec3(.93,1.,1.09),cold);c=mix(c,vec3(l*1.5,l*.12,l*.08),red);
vec2 d=(v-.5)*vec2(.95,1.05);c*=1.-smoothstep(.22,.98,dot(d,d)*2.3)*.85;c=pow(c,vec3(1./2.2));c+=(h(v*vec2(1080.,1920.)+fract(t)*91.)-.5)*.055*(1.-l*.6);c=mix(c,vec3(.88,.94,1.),white)*fade;gl_FragColor=vec4(c,1.);}`});co.addPass(fin);
const fi=fin.uniforms,V=(x,y,z)=>new T.Vector3(x,y,z);
const wp=(o,x,y,z)=>o.localToWorld(V(x,y,z));
function shot(p0,p1,l0,l1,k,f0,f1,t,sh=1){cam.position.copy(p0).lerp(p1,k);const l=l0.clone().lerp(l1,k),a=.006*sh;l.x+=a*(Math.sin(t*1.7)+Math.sin(t*3.1+1));l.y+=a*(Math.sin(t*2.1+2)+Math.sin(t*3.7));cam.up.set(.004*sh*Math.sin(t*1.3),1,0);cam.fov=mix(f0,f1,k);cam.updateProjectionMatrix();cam.lookAt(l)}
const bolt=(t,s)=>{const d=t-s;return d<0||d>.75?0:(d<.07?1:d<.13?.15:d<.2?.9:.7*Math.exp(-(d-.2)*7))};
lob.S.updateMatrixWorld(true);
function scene(t){fi.whip.value.set(0,0);fi.ca.value=.006;fi.fade.value=1;fi.white.value=0;fi.red.value=0;fi.glitch.value=0;fi.ex.value=1.25;fi.cold.value=0;lob.fig.visible=false;bl.strength=.45;
 const wh=(c,dx,dy)=>{const d=t-c;if(d>-.17&&d<.25){const k=d<0?(d+.17)/.17:-(1-d/.25),m=k*Math.abs(k);fi.whip.value.set(dx*m,dy*m)}};
 if(t<C.lobby){rp.scene=hot.S;fi.cold.value=.5;bl.strength=.6;const k=ss(-1.2,C.lobby+.9,t),f=Math.max(bolt(t,.05),bolt(t,2.0));const ne=(t>1.2&&t<1.28)||(t>1.36&&t<1.42)||(t>3.1&&t<3.2)?.12:1;hot.set({t,flash:f,neon:ne});shot(V(-3.4,1.5,24),V(.2,1.6,11.5),V(0,9.4,0),V(0,3.1,0),k,56,46,t,3);fi.white.value=t<.12?.5*(1-t/.12):0;fi.ex.value=1.5}
 else if(t<C.mirror){rp.scene=lob.S;const u=t-C.lobby,k=u/3.6;let pw=1;const off=u>2.62&&u<3.12;if(off)pw=.0;else if(u>2.5&&u<2.56||u>3.12&&u<3.17)pw=.3;lob.fig.visible=off;lob.fig.position.set(-.35,0,-2.6);lob.fig.rotation.y=.05;lob.set({power:pw,floor:1,lamp:off?.05:pw},t);shot(V(-1.35,1.45,4.1),V(-.55,1.55,1.75),V(.25,1.5,-3),V(.1,1.62,-4),ss(-.4,4.2,u),58,52,t);if(off){fi.cold.value=1;fi.ex.value=4.2}}
 else if(t<C.lift){rp.scene=lob.S;const u=t-C.mirror,on=u>2.05;lob.fig.position.set(on&&u>2.75?-1.55:-.75,0,on&&u>2.75?-2.2:-3.0);lob.fig.rotation.y=Math.atan2(-3.4-lob.fig.position.x,-.6-lob.fig.position.z);lob.set({mirFig:on,power:u>1.95&&u<2.07||u>2.68&&u<2.76?.15:.8},t);shot(V(-1.3,1.62,1.25),V(-2.2,1.68,.42),V(-3.44,1.68,-.6),V(-3.44,1.78,-.62),ss(-.3,3.9,u),50,44,t);if(u>2.7&&u<2.95)fi.glitch.value=.6}
 else if(t<C.phone){rp.scene=lob.S;const u=t-C.lift;lob.set({power:.55,lift:1,liftFl:(Math.sin(u*31)+Math.sin(u*47)>1.35)?.25:1,door:ss(.35,1.75,u),floor:1},t);shot(V(.35,.75,.9),V(0,1.25,-2.35),V(0,1.55,-4.5),V(0,1.38,-5.5),ss(-.3,4.2,u),52,56,t);fi.ex.value=1.2}
 else if(t<C.ext2){rp.scene=lob.S;const u=t-C.phone;lob.set({power:.35,lamp:1.1},t);const k=ss(-.4,4.9,u);shot(wp(lob.ph,-.36,.4,.95),wp(lob.ph,.33,.27,.66),wp(lob.ph,.0,.12,0),wp(lob.ph,.3,.2,0),k,42,38,t,.25);fi.ex.value=1.75}
 else if(t<C.ring){rp.scene=hot.S;const u=t-C.ext2;fi.cold.value=.5;bl.strength=.6;const cn=u<.5?0:u<2.0?Math.min(5,1+Math.floor((u-.5)/.28)):5,f=bolt(u,2.35),sx=u>2.42?(u<2.6?.4:1):0;hot.set({t,flash:f,count:cn,six:sx,neon:u>2.35?.1:1});const k=ss(-.2,2.2,u),z=ss(2.45,3.9,u);shot(V(1.6,1.7,19.5),V(1.2,2.2,mix(19.5,16.5,z)),V(0,5.5,0),V(0,mix(11.4,15.6,z),0),Math.max(k,0),mix(62,62,z),mix(60,38,z),t,2);fi.white.value=f*.22;fi.ex.value=1.5;const s=u>2.35?Math.exp(-(u-2.35)*4)*.5:0;cam.position.x+=Math.sin(t*61)*s*.3;cam.rotation.z+=Math.sin(t*47)*s*.03}
 else if(t<C.down){rp.scene=lob.S;const u=t-C.ring;const rg=(u>.3&&u<1.5)||(u>2.1&&u<3.3)?1:0,rd=u<3.9?(rg?.75+.25*Math.sin(t*38):.3):0;lob.set({power:.12,lamp:u<3.9?.45:.25,ring:rg,red:rd},t);const k=ss(0,5.2,u);shot(wp(lob.ph,.1,.32,1.08),wp(lob.ph,.24,.27,.72),wp(lob.ph,.15,.14,0),wp(lob.ph,.235,.2,0),k,44,40,t,.4+rg*.7);if(rg){cam.position.x+=Math.sin(t*170)*.0011;cam.position.y+=Math.sin(t*133)*.0011;fi.ca.value=.018}fi.ex.value=1.6;bl.strength=.55}
 else{const u=t-C.down;rp.scene=lob.S;const fl=u<5.6?6-5*clamp((u-.25)/5.35):1,dr=ss(6.0,7.3,u);let pw=.4,li=dr>0?1:0,lf=(Math.sin(u*31)+Math.sin(u*47)>1.35)?.3:1;
  if(u>7.55)pw=Math.sin(u*70)>0?.35:.03,lf=Math.sin(u*70)>0?1:.05;
  lob.set({power:pw,lift:li,liftFl:lf,floor:fl,door:dr,lamp:.3},t);
  if(u<2.55){const k=ss(-.5,3,u);shot(V(.5,1.55,-2.7),V(.15,2.05,-3.1),V(0,2.72,-4.4),V(0,2.8,-4.4),k,38,34,t,.6);fi.ex.value=1.9}
  else{const k=ss(2.3,8.2,u);shot(V(-.35,1.5,2.4),V(0,1.55,-1.6),V(0,1.55,-4.5),V(0,1.45,-4.9),k,50,48,t,1.3);fi.ex.value=1.5}
  if(t>=C.black&&t<C.flash){fi.fade.value=0}
  if(t>=C.flash&&t<C.title){const q=(t-C.flash)/(C.title-C.flash);lob.fig.visible=true;lob.fig.position.set(0,0,mix(-2.75,-2.2,q));lob.fig.rotation.y=0;lob.fig.userData.head.rotation.z=.16*q;lob.fig.userData.mouth.scale.set(1.25,mix(.5,1.9,q),.5);lob.fig.userData.mouth.position.y=mix(-.08,-.092,q);lob.set({power:.0,lift:.5,door:1,floor:1,lamp:.2,liftFl:.6},t);face.intensity=1.1;shot(V(0,1.85,-1.35),V(0,1.88,-1.5),V(0,2.02,-3),V(0,2.06,-3),q,52,44,t,0);cam.position.x+=Math.sin(t*90)*.012;cam.rotation.z=Math.sin(t*70)*.05;fi.glitch.value=q<.3||q>.75?.5:0;fi.ca.value=.03;fi.ex.value=1.6;fi.cold.value=.3}else face.intensity=0;
  if(t>=C.title)fi.fade.value=0}
 wh(C.lobby,0,.9);wh(C.mirror,-1,0);wh(C.lift,1,0);wh(C.phone,0,-.9);if(Math.abs(t-C.ext2)<.12)fi.glitch.value=1;if(t>=C.ring&&t<C.ring+.12)fi.fade.value=(t-C.ring)/.12;if(t>C.down-.1&&t<C.down+.15)fi.glitch.value=.8;const d2=t-C.down-2.55;if(d2>-.08&&d2<.1)fi.fade.value=Math.abs(d2)/.1;
}
const face=new T.PointLight(0xcfe0ff,0,4,1.6);face.position.set(.3,1.35,-1.75);lob.S.add(face);
// --- altyazi ve kural kartlari
const chunks=[];for(const v of VO){let c=[];v.w.forEach((w,i)=>{c.push({s:w[0],t:v.t+w[1],key:w[2]});const last=i==v.w.length-1;if(c.length==3||last||/,$/.test(w[0])){chunks.push({c,a:c[0].t,b:last?v.t+v.e+.15:v.t+v.w[i+1][1]});c=[]}})}
const scratch=document.createElement('canvas');scratch.width=600;scratch.height=300;{const q=scratch.getContext('2d'),r=rng(8);q.strokeStyle='#000';for(let i=0;i<150;i++){q.lineWidth=.5+r()*3;q.globalAlpha=.2+r()*.6;const x=r()*600,y=r()*300;q.beginPath();q.moveTo(x,y);q.lineTo(x+(r()-.5)*90,y+(r()-.5)*24);q.stroke()}}
const card=document.createElement('canvas');card.width=600;card.height=300;const cg=card.getContext('2d');
const TR=s=>s.toLocaleUpperCase('tr');
function overlay(t){
 const c=chunks.find(c=>t>=c.a-.04&&t<c.b);
 if(c){g.save();let fs=104;g.font=`700 ${fs}px Oswald`;const sp=26;let ws=c.c.map(w=>g.measureText(TR(w.s)).width),tw=ws.reduce((a,b)=>a+b,0)+sp*(ws.length-1);if(tw>940){fs*=940/tw;g.font=`700 ${fs}px Oswald`;ws=c.c.map(w=>g.measureText(TR(w.s)).width);tw=ws.reduce((a,b)=>a+b,0)+sp*(ws.length-1)}let x=W/2-tw/2;const y=1385;g.textBaseline='middle';g.textAlign='center';g.lineJoin='round';
  c.c.forEach((w,i)=>{const d=t-w.t+.04;if(d>=0){const p=clamp(d/.13),s=p<1?mix(.6,1.1,p):mix(1.1,1,clamp((d-.13)/.1)),nx=c.c[i+1],act=!nx||t<nx.t-.04;g.save();g.translate(x+ws[i]/2,y);g.scale(s,s);g.globalAlpha=p;g.shadowColor='rgba(0,0,0,.9)';g.shadowBlur=26;g.shadowOffsetY=6;g.strokeStyle='#070505';g.lineWidth=16;g.strokeText(TR(w.s),0,0);g.shadowBlur=0;g.shadowOffsetY=0;g.fillStyle=w.key?'#ff3324':act?'#ffd676':'#f6efe2';g.fillText(TR(w.s),0,0);g.restore()}x+=ws[i]+sp});g.restore()}
 for(const[a,b,n]of RULE)if(t>=a&&t<b){const d=t-a,s=d<.14?mix(2.4,.94,d/.14):mix(.94,1,clamp((d-.14)/.08)),o=clamp(d/.08)*clamp((b-t)/.12),col=n==4?'#e0261a':'#efe4cc';cg.globalCompositeOperation='source-over';cg.clearRect(0,0,600,300);cg.strokeStyle=cg.fillStyle=col;cg.lineWidth=9;cg.strokeRect(60,40,480,220);cg.lineWidth=3;cg.strokeRect(76,56,448,188);cg.font='400 190px "Bebas Neue"';cg.textAlign='center';cg.textBaseline='middle';cg.fillText(n+'. KURAL',300,163,420);cg.globalCompositeOperation='destination-out';cg.drawImage(scratch,0,0);
  g.save();g.translate(W/2,340);g.rotate(-.045);g.scale(s,s);g.globalAlpha=o;g.shadowColor='rgba(0,0,0,.95)';g.shadowBlur=30;g.drawImage(card,-300,-150);g.shadowBlur=0;g.drawImage(card,-300,-150);g.restore()}
 {const u=t-C.ext2-.5;if(u>=0&&u<1.85){const n=Math.min(5,1+Math.floor(u/.28)),d=u-(n-1)*.28,s=mix(1.5,1,clamp(d/.1));g.save();g.translate(W/2,330);g.scale(s,s);g.font='400 300px "Bebas Neue"';g.textAlign='center';g.textBaseline='middle';g.globalAlpha=clamp((1.85-u)/.12);g.shadowColor='rgba(0,0,0,.9)';g.shadowBlur=40;g.fillStyle='#ffd676';g.fillText(n,0,0);g.restore()}}
 if(t>=C.title){const d=t-C.title,r=rng(Math.floor(t*12)),j=d<.35?(r()-.5)*26:(r()-.5)*2.5;g.save();g.textAlign='center';g.textBaseline='middle';g.globalAlpha=clamp(d/.05);g.font='400 330px "Bebas Neue"';g.shadowColor='#ff1a0c';g.shadowBlur=70;g.fillStyle='#e0261a';g.fillText('4. KURAL',W/2+j,850);g.shadowBlur=0;if(d<.35){g.globalCompositeOperation='lighter';g.fillStyle='rgba(0,90,120,.8)';g.fillText('4. KURAL',W/2-j*1.6,850+j*.4);g.globalCompositeOperation='source-over'}g.globalAlpha=clamp((d-.55)/.25);g.font='700 84px Oswald';g.fillStyle='#f3ead8';g.fillText('SEN AÇAR MIYDIN?',W/2,1090);g.restore()}
}
window.frame=(n,raw)=>{const t=n/FPS;scene(t);fi.t.value=t;if(fi.fade.value>0)co.render();g.fillStyle='#000';g.fillRect(0,0,W,H);if(fi.fade.value>0)g.drawImage(R.domElement,0,0);overlay(t);return out.toDataURL('image/jpeg',.95)};
window.total=Math.round(DUR*FPS);window.ready=true;
// --- kapak gorseli (1080x1920)
window.cover=()=>{const t=24.2;scene(t);for(const k of['ca','glitch','white','red','cold'])fi[k].value=0;fi.whip.value.set(0,0);fi.fade.value=1;fi.ex.value=1.75;bl.strength=.5;rp.scene=lob.S;
 lob.set({power:.12,lift:.22,door:1,floor:6,lamp:.1,ring:0,red:1},t);const F=lob.fig;F.visible=true;F.scale.setScalar(1.42);F.position.set(-.02,-1.23,-2.55);F.rotation.y=0;F.userData.head.rotation.z=.2;F.userData.mouth.scale.set(1.3,1.75,.5);F.userData.mouth.position.y=-.09;
 const G=new T.Group();G.position.set(-.1,1.36,-1.98);lob.S.add(G);const P=lob.ph.clone(true);P.position.set(0,0,0);P.rotation.set(0,.1,0);G.add(P);P.children.forEach(c=>{if(Math.abs(c.position.x+.33)<.01)c.visible=false});
 const desk=new T.Mesh(new T.BoxGeometry(2,.06,.5),new T.MeshStandardMaterial({color:0x2a0f08,roughness:.3}));desk.position.set(0,-.032,.05);G.add(desk);
 const L=(c,i,x,y,z,d=3)=>{const l=new T.PointLight(c,i,d,1.7);l.position.set(x,y,z);lob.S.add(l);return l};const ls=[L(0xff2a12,.22,.42,1.72,-2.0),L(0xd8e4ff,.34,-.4,1.95,-1.75),L(0xbfd4ff,1.1,-.6,2.3,-2.95),L(0xff3a1a,.8,.6,2.2,-2.95),L(0xffb070,.16,-.3,1.6,-1.35)];P.traverse(o=>{if(o.isPointLight)o.intensity=.1});
 cam.up.set(0,1,0);cam.position.set(0,1.78,-1.0);cam.fov=52;cam.updateProjectionMatrix();cam.lookAt(0,1.83,-3);co.render();g.drawImage(R.domElement,0,0);
 let q=g.createLinearGradient(0,0,0,640);q.addColorStop(0,'rgba(0,0,0,.85)');q.addColorStop(1,'rgba(0,0,0,0)');g.fillStyle=q;g.fillRect(0,0,W,640);
 const tx=(s,y,f,fill,sw)=>{g.save();g.translate(W/2,y);g.rotate(-.035);g.font=f;g.textAlign='center';g.textBaseline='middle';g.lineJoin='round';g.shadowColor='rgba(0,0,0,.95)';g.shadowBlur=40;g.strokeStyle='#080303';g.lineWidth=sw;g.strokeText(s,0,0);g.shadowBlur=0;g.fillStyle=fill;g.fillText(s,0,0);g.restore()};
 tx('SAKIN',300,'400 250px "Bebas Neue"','#fff4df',34);tx('AÇMA!',535,'400 330px "Bebas Neue"','#ff2a1a',38);
 return out.toDataURL('image/png')};
// --- kapak 2: olmayan 6. kat (karakter yok)
window.cover2=()=>{const t=21.72;scene(t);for(const k of['ca','glitch','white','red'])fi[k].value=0;fi.cold.value=.5;fi.whip.value.set(0,0);fi.fade.value=1;fi.ex.value=1.45;bl.strength=.6;rp.scene=hot.S;
 hot.set({t,flash:.16,count:5,six:1,neon:.22});hot.sil.visible=false;for(const w of hot.wins)w.m.color.setRGB(...(w.f==6?[9,.55,.2]:[.62,.45,.26]));
 for(const x of[-4,0,4]){const l=new T.PointLight(0xff1a08,85,9,1.6);l.position.set(x,hot.top+1.7,1.8);hot.S.add(l)}const hl=new T.PointLight(0xff2a10,60,16,1.5);hl.position.set(0,hot.top+5,-1);hot.S.add(hl);
 cam.up.set(.035,1,0);cam.position.set(1.2,2.0,21);cam.fov=62;cam.updateProjectionMatrix();cam.lookAt(.2,12.9,0);co.render();g.globalAlpha=1;g.drawImage(R.domElement,0,0);
 {const h=g.createRadialGradient(500,640,20,500,640,620);h.addColorStop(0,'rgba(255,40,10,.42)');h.addColorStop(1,'rgba(255,20,0,0)');g.globalCompositeOperation='screen';g.fillStyle=h;g.fillRect(0,0,W,1400);
  const r=rng(31),bolt=(x,y,x1,y1,w,n)=>{const p=[[x,y]];for(let i=1;i<=n;i++){const k=i/n;p.push([mix(x,x1,k)+(i<n?(r()-.5)*85*w/9:0),mix(y,y1,k)+(i<n?(r()-.5)*18:0)])}for(const[lw,c,b]of[[w*2.6,'rgba(110,150,255,.35)',60],[w,'rgba(225,235,255,1)',26]]){g.lineWidth=lw;g.strokeStyle=c;g.shadowColor='#7fa4ff';g.shadowBlur=b;g.lineJoin='round';g.beginPath();p.forEach((q,i)=>i?g.lineTo(...q):g.moveTo(...q));g.stroke()}return p};
  const p=bolt(1040,-10,905,545,9,13);bolt(...p[5],1090,470,4,7);bolt(...p[8],780,430,3.5,6);g.shadowBlur=0;const s2=g.createRadialGradient(905,545,0,905,545,190);s2.addColorStop(0,'rgba(235,240,255,.95)');s2.addColorStop(1,'rgba(120,150,255,0)');g.fillStyle=s2;g.fillRect(600,300,480,460);g.globalCompositeOperation='source-over'}
 const q=g.createLinearGradient(0,0,0,620);q.addColorStop(0,'rgba(0,0,0,.8)');q.addColorStop(1,'rgba(0,0,0,0)');g.fillStyle=q;g.fillRect(0,0,W,620);
 const tx=(s,x,y,fs,fill,sw,rot=0,gl)=>{g.save();g.translate(x,y);g.rotate(rot);g.font=`400 ${fs}px "Bebas Neue"`;g.textAlign='center';g.textBaseline='middle';g.lineJoin='round';g.shadowColor=gl||'rgba(0,0,0,.95)';g.shadowBlur=gl?60:30;g.strokeStyle='#080303';g.lineWidth=sw;g.strokeText(s,0,0);g.shadowBlur=0;g.fillStyle=fill;g.fillText(s,0,0);g.restore()};
 cam.updateMatrixWorld();for(let f=1;f<=6;f++){const v=new T.Vector3(6.1,f==1?1.9:3.7+(f-2)*3.1+1.6,.2).project(cam),x=Math.min(985,(v.x+1)/2*W),y=(1-v.y)/2*H;tx(f==6?'6':String(f),x,y,f==6?230:130,f==6?'#ff2a1a':'#ffd676',f==6?26:18,0,f==6?'#ff2a1a':null)}
 tx('6. KAT',W/2-60,215,300,'#fff4df',36,-.035);tx('YOK!',W/2-60,462,330,'#ff2a1a',38,-.035);return out.toDataURL('image/png')};
