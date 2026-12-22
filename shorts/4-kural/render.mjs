// node render.mjs <cikti> <bas> <son> [adim]  |  node render.mjs <cikti> at 1.2,3.4
import http from 'http';import fs from 'fs';import path from 'path';import {createRequire} from 'module';
let pw;try{pw=createRequire(import.meta.url)('playwright')}catch{pw=createRequire('/opt/node22/lib/node_modules/')('playwright')}
const root=path.dirname(new URL(import.meta.url).pathname),[,,out,a,b,st]=process.argv;fs.mkdirSync(out,{recursive:true});
const mt={'.js':'text/javascript','.html':'text/html','.css':'text/css','.woff2':'font/woff2'};
const srv=http.createServer((q,r)=>{const f=path.join(root,decodeURIComponent(q.url.split('?')[0]));fs.readFile(f,(e,d)=>{if(e){r.writeHead(404);return r.end()}r.writeHead(200,{'content-type':mt[path.extname(f)]||'application/octet-stream'});r.end(d)})}).listen(0,'127.0.0.1');await new Promise(r=>srv.once('listening',r));
const br=await pw.chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});const p=await br.newPage({viewport:{width:540,height:960}});p.setDefaultTimeout(180000);p.on('console',m=>{if(['error','warning'].includes(m.type())&&!/GPU stall|favicon|404/.test(m.text()))console.log(m.text().slice(0,900))});p.on('pageerror',e=>console.log('ERR',e.stack||e.message));
await p.goto(`http://127.0.0.1:${srv.address().port}/index.html`);await p.waitForFunction('window.ready',null,{timeout:120000});
const fr=a==='at'?b.split(',').map(s=>Math.round(s*24)):[];if(a!=='at')for(let i=+a;i<+b;i+=+(st||1))fr.push(i);const s=Date.now();
for(const n of fr){const f=`${out}/${String(n).padStart(5,'0')}.jpg`;if(a!=='at'&&fs.existsSync(f))continue;const d=await p.evaluate(n=>window.frame(n),n);fs.writeFileSync(f+'.tmp',Buffer.from(d.split(',')[1],'base64'));fs.renameSync(f+'.tmp',f)}
console.log('frames',fr.length,'avg ms',(Date.now()-s)/fr.length|0);await br.close();srv.close();
