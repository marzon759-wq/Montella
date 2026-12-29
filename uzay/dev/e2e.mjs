// Uçtan uca: korumalı iframe içinde dokunmayla başlat, in, yürü, kalk, atla; hata ve bellek denetimi.  node dev/e2e.mjs <görüntü klasörü>
import { createServer } from 'http'; import { readFile } from 'fs/promises'; import { join, dirname, extname } from 'path'; import { fileURLToPath } from 'url'; import { createRequire } from 'module';
const pw = createRequire(import.meta.url)('playwright'), root = join(dirname(fileURLToPath(import.meta.url)), '..'), out = process.argv[2];
const T = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css' };
const srv = createServer(async (q, s) => { const p = q.url.split('?')[0]; s.setHeader('access-control-allow-origin', '*'); if (p === '/frame') { s.setHeader('content-type', 'text/html'); return s.end('<!DOCTYPE html><meta name=viewport content="width=device-width"><body style="margin:0"><iframe sandbox="allow-scripts" allow="fullscreen;autoplay" style="border:0;width:100vw;height:100vh" src="/index.html?q=low&manual=1"></iframe>'); } try { const b = await readFile(join(root, p)); s.writeHead(200, { 'content-type': T[extname(p)] || 'application/octet-stream' }); s.end(b); } catch { s.writeHead(404); s.end(); } }).listen(0); await new Promise((r) => srv.on('listening', r));
const b = await pw.chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const pg = await b.newPage({ viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true }); let errs = 0;
pg.on('console', (m) => { if (m.type() === 'error' && !/favicon/.test(m.location().url)) { errs++; console.log('HATA', m.text().slice(0, 400)); } }); pg.on('pageerror', (e) => { errs++; console.log('HATA', e.message); });
await pg.goto(`http://localhost:${srv.address().port}/frame`); const f = pg.frames()[1]; await f.waitForFunction('window.__ready', null, { timeout: 60000 });
const adv = (n) => f.evaluate((n) => { for (let i = 0; i < n; i++) __game.step(1 / 30); __game.draw(); const s = __game.state, m = __game.ctx.renderer.info.memory; return { mode: s.mode, near: s.near?.id, land: s.canLand, body: s.body?.id, sys: s.systemId, geo: m.geometries, tex: m.textures }; }, n);
const shot = (n) => out && pg.screenshot({ path: join(out, `e_${n}.png`) }), log = async (n, r) => { console.log(n, JSON.stringify(await r)); await shot(n); }, must = (c, m) => { if (!c) { errs++; console.log('BAŞARISIZ', m); } };
const press = async (t) => { await pg.waitForTimeout(900); const q = await f.evaluate((t) => { const e = [...document.querySelectorAll('button')].find((x) => x.textContent.includes(t) && x.offsetWidth), r = e.getBoundingClientRect(), x = r.x + r.width / 2, y = r.y + r.height / 2; return { x, y, top: e.contains(document.elementFromPoint(x, y)), stack: document.elementsFromPoint(x, y).slice(0, 4).map((h) => h.tagName + '.' + h.className).join(' > '), cls: e.className }; }, t); must(q.top, t + ' örtülü ' + JSON.stringify(q)); await pg.touchscreen.tap(q.x, q.y); };
await adv(20); await f.getByText('Yolculuğa başla').tap(); await adv(40); await log('uzay', adv(200));
must((await adv(1)).mode === 'space', 'başlamadı');
await press('İniş yap'); must((await adv(1)).mode === 'entry', 'iniş düğmesi çalışmadı');
await adv(240); await log('yuzey', adv(260)); must((await adv(1)).mode === 'surface', 'inmedi');
const p0 = await f.evaluate(() => __game.surf.explorer.position.toArray());
const c = await pg.context().newCDPSession(pg); await c.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x: 95, y: 700 }] }); await c.send('Input.dispatchTouchEvent', { type: 'touchMove', touchPoints: [{ x: 95, y: 620 }] });
await log('yuruyus', adv(120)); await c.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
const d = await f.evaluate((p) => Math.hypot(__game.surf.explorer.position.x - p[0], __game.surf.explorer.position.z - p[2]), p0); console.log('yürünen m', d.toFixed(1)); must(d > 3, 'yürümedi');
await press('Kalkış');
await log('kalkis', adv(60)); must((await adv(1)).mode === 'space', 'kalkmadı');
await f.evaluate(() => __game.game.warp('sgra')); await adv(60); await shot('atlama'); await log('karadelik', adv(190)); must((await adv(1)).sys === 'sgra', 'atlamadı');
const mem = []; for (let i = 0; i < 2; i++) { await f.evaluate(() => __game.game.warp('sol', 'mars')); await adv(200); await f.evaluate(() => __game.game.land()); await adv(230); const s = await adv(1); must(s.mode === 'surface' && s.body === 'mars', 'mars ' + JSON.stringify(s)); await f.evaluate(() => __game.game.launch()); const r = await adv(60); mem.push([r.geo, r.tex]); }
console.log('bellek (geo,tex)', JSON.stringify(mem)); must(mem[1][0] <= mem[0][0] + 4 && mem[1][1] <= mem[0][1] + 4, 'bellek sızıntısı');
console.log(errs ? `${errs} SORUN` : 'TEMİZ'); await b.close(); srv.close(); process.exit(errs ? 1 : 0);
