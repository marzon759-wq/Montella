// Dokular, malzemeler ve ortak 3D parcalar
import * as T from 'three';
export function rng(s){return()=>{s|=0;s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
export const clamp=(x,a=0,b=1)=>Math.min(b,Math.max(a,x));
export const ss=(a,b,x)=>{x=clamp((x-a)/(b-a));return x*x*(3-2*x)};
export const mix=(a,b,k)=>a+(b-a)*k;
export function tex(w,h,draw,o={}){const c=document.createElement('canvas');c.width=w;c.height=h;draw(c.getContext('2d'),w,h);const t=new T.CanvasTexture(c);
 t.wrapS=t.wrapT=T.RepeatWrapping;t.anisotropy=8;if(o.rep)t.repeat.set(...o.rep);if(!o.data)t.colorSpace=T.SRGBColorSpace;return t}
export function grime(g,w,h,seed,n,a,col='0,0,0'){const r=rng(seed);for(let i=0;i<n;i++){const x=r()*w,y=r()*h,R=(.03+r()*.16)*w,q=g.createRadialGradient(x,y,0,x,y,R);q.addColorStop(0,`rgba(${col},${a*r()})`);q.addColorStop(1,`rgba(${col},0)`);g.fillStyle=q;g.fillRect(x-R,y-R,2*R,2*R)}}
export function speck(g,w,h,seed,n,a){const r=rng(seed);for(let i=0;i<n;i++){g.fillStyle=`rgba(${r()<.5?'0,0,0':'255,255,255'},${a*r()})`;g.fillRect(r()*w,r()*h,1+r()*2,1+r()*2)}}
export function wood(base,seed,rep){return tex(512,512,(g,w,h)=>{g.fillStyle=base;g.fillRect(0,0,w,h);const r=rng(seed);
 for(let i=0;i<240;i++){const x=r()*w;g.strokeStyle=`rgba(${r()<.65?'10,3,0':'190,110,60'},${.05+r()*.14})`;g.lineWidth=.5+r()*3;g.beginPath();g.moveTo(x,0);const a=r()*9,f=1+r()*2;for(let y=0;y<=h;y+=16)g.lineTo(x+Math.sin(y/h*Math.PI*2*Math.round(f))*a,y);g.stroke()}
 grime(g,w,h,seed+1,18,.3);speck(g,w,h,seed,1500,.06)},{rep})}
export const paper=(rep)=>{const d=(g,w,h,bg,fg,wear)=>{g.fillStyle=bg;g.fillRect(0,0,w,h);const m=(x,y)=>{g.save();g.translate(x,y);g.fillStyle=fg;g.strokeStyle=fg;g.lineWidth=5;
  for(const s of[-1,1]){g.save();g.scale(s,1);g.beginPath();g.moveTo(0,-104);g.bezierCurveTo(52,-66,20,-34,58,-8);g.bezierCurveTo(74,26,34,54,0,92);g.bezierCurveTo(28,40,34,20,16,2);g.bezierCurveTo(4,-26,24,-54,0,-104);g.fill();g.beginPath();g.arc(66,-46,17,0,5);g.stroke();g.beginPath();g.arc(56,60,13,2,7);g.stroke();g.restore()}
  g.beginPath();g.ellipse(0,0,8,26,0,0,7);g.fill();g.restore()};
  for(const[x,y]of[[128,128],[384,384],[128,640],[384,-128],[384,896]])m(x,((y%512)+512)%512);if(wear){grime(g,w,h,5,22,.42);grime(g,w,h,8,8,.1,'200,170,110');speck(g,w,h,3,2500,.07)}};
 return{map:tex(512,512,(g,w,h)=>d(g,w,h,'#4c1519','#7a3428',1),{rep}),bump:tex(512,512,(g,w,h)=>d(g,w,h,'#666','#aaa',0),{rep,data:1})}};
export const marble=(rep)=>tex(1024,1024,(g,w)=>{const r=rng(9);for(let i=0;i<4;i++)for(let j=0;j<4;j++){const d=(i+j)%2,s=w/4;g.save();g.beginPath();g.rect(i*s,j*s,s,s);g.clip();g.fillStyle=d?'#14110f':'#a89a80';g.fillRect(i*s,j*s,s,s);
 for(let k=0;k<11;k++){g.strokeStyle=d?`rgba(190,170,140,${r()*.22})`:`rgba(60,45,30,${r()*.28})`;g.lineWidth=.5+r()*2.5;let x=(i+r())*s,y=(j+r())*s;g.beginPath();g.moveTo(x,y);for(let q=0;q<9;q++){x+=(r()-.3)*60;y+=(r()-.5)*60;g.lineTo(x,y)}g.stroke()}
 g.strokeStyle='#0a0806';g.lineWidth=4;g.strokeRect(i*s,j*s,s,s);g.restore()}grime(g,w,w,4,26,.35)},{rep});
export const std=(o)=>new T.MeshStandardMaterial(o);
export const brass=()=>std({color:0xb98a3e,metalness:.95,roughness:.32});
export function box(w,h,d,m,x=0,y=0,z=0,p){const b=new T.Mesh(new T.BoxGeometry(w,h,d),m);b.position.set(x,y,z);b.castShadow=b.receiveShadow=true;p&&p.add(b);return b}
export function cyl(a,b,h,m,x=0,y=0,z=0,p,s=32){const c=new T.Mesh(new T.CylinderGeometry(a,b,h,s),m);c.position.set(x,y,z);c.castShadow=c.receiveShadow=true;p&&p.add(c);return c}
export function lathe(pts,m,x,y,z,p){const c=new T.Mesh(new T.LatheGeometry(pts.map(a=>new T.Vector2(...a)),48),m);c.position.set(x,y,z);c.castShadow=c.receiveShadow=true;p&&p.add(c);return c}
export const glow=(()=>{let t;return()=>t||(t=tex(128,128,(g)=>{const q=g.createRadialGradient(64,64,0,64,64,64);q.addColorStop(0,'rgba(255,255,255,1)');q.addColorStop(.25,'rgba(255,255,255,.35)');q.addColorStop(1,'rgba(255,255,255,0)');g.fillStyle=q;g.fillRect(0,0,128,128)}))})();
export function halo(col,s,o,x,y,z,p){const h=new T.Sprite(new T.SpriteMaterial({map:glow(),color:col,opacity:o,transparent:true,blending:T.AdditiveBlending,depthWrite:false}));h.scale.setScalar(s);h.position.set(x,y,z);p&&p.add(h);return h}
// Yuzu olmayan, fazla uzun otel gorevlisi
export function bellhop(){const G=new T.Group(),red=std({color:0x4a0a10,roughness:.85}),blk=std({color:0x0b0909,roughness:.8}),skt=tex(512,512,(g,w,h)=>{g.fillStyle='#8f8576';g.fillRect(0,0,w,h);grime(g,w,h,14,46,.55,'30,18,16');grime(g,w,h,15,20,.3,'90,30,30');speck(g,w,h,5,4000,.16);const r=rng(9);g.strokeStyle='rgba(35,16,20,.35)';for(let i=0;i<60;i++){g.lineWidth=.5+r()*1.6;let x=r()*w,y=r()*h;g.beginPath();g.moveTo(x,y);for(let k=0;k<6;k++){x+=(r()-.5)*40;y+=r()*30;g.lineTo(x,y)}g.stroke()}}),skin=std({map:skt,bumpMap:skt,bumpScale:2.2,roughness:.62}),gold=brass();
 for(const s of[-1,1]){cyl(.075,.06,1.12,blk,s*.1,.56,0,G);const sh=box(.11,.07,.27,blk,s*.1,.035,.05,G);
  const arm=new T.Group();arm.position.set(s*.235,1.79,0);arm.rotation.z=s*.05;G.add(arm);{const q=new T.Mesh(new T.SphereGeometry(.066,20,16),red);q.castShadow=true;arm.add(q)}cyl(.058,.045,.98,red,0,-.46,0,arm);cyl(.05,.05,.04,gold,0,-.93,0,arm);
  const hand=new T.Mesh(new T.SphereGeometry(.05,20,16),skin);hand.scale.set(.75,1.5,.6);hand.position.y=-1.02;arm.add(hand);for(let i=0;i<4;i++){const f=cyl(.009,.005,.2,skin,(i-1.5)*.02,-1.16,.005,arm,8);f.rotation.z=(i-1.5)*.05}}
 lathe(new T.SplineCurve([[.19,0],[.168,.2],[.198,.52],[.222,.68],[.2,.78],[.12,.845],[.05,.87]].map(p=>new T.Vector2(...p))).getPoints(40).map(p=>[p.x,p.y]),red,0,1.06,0,G).scale.z=.68;
 for(let i=0;i<5;i++)for(const s of[-1,1]){const b=new T.Mesh(new T.SphereGeometry(.013,12,8),gold);b.position.set(s*(.05+i*.009),1.25+i*.12,.118+i*.006);G.add(b)}
 cyl(.05,.06,.17,skin,0,1.95,0,G);const hd=new T.Group();hd.position.set(0,2.13,.01);G.add(hd);const h=new T.Mesh(new T.SphereGeometry(.12,40,32),skin);h.scale.set(.83,1.24,.92);h.castShadow=true;hd.add(h);
 for(const s of[-1,1]){const e=new T.Mesh(new T.SphereGeometry(.03,20,16),std({color:0x050303,roughness:1}));e.scale.set(1,1.2,.5);e.position.set(s*.04,.02,.094);hd.add(e);const gl=new T.Mesh(new T.SphereGeometry(.0026,10,8),new T.MeshBasicMaterial({color:0xffe9d0}));gl.position.set(s*.038,.017,.1105);hd.add(gl);}{const n=new T.Mesh(new T.ConeGeometry(.013,.05,14),skin);n.position.set(0,-.018,.108);n.rotation.x=-.12;hd.add(n)}
 const mo=new T.Mesh(new T.SphereGeometry(.03,20,16),std({color:0x080202,roughness:1}));mo.scale.set(1.35,.28,.5);mo.position.set(0,-.078,.087);hd.add(mo);
 cyl(.095,.1,.085,red,0,.145,-.005,hd);cyl(.102,.102,.016,gold,0,.108,-.005,hd);G.userData={head:hd,mouth:mo};return G}
