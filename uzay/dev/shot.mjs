// Kullanım: node dev/shot.mjs "auto=surface:mars&only=terrain,sky" /tam/yol/cikti.png [--n 30] [--w 390 --h 844] [--eval "js"] [--after 5]
// Mantığı n adım ilerletir (1/30 sn), eval çalıştırır, 'after' adım daha ilerletir, tek kare çizer. Aynı anda en çok 3 tarayıcı.
import { createServer } from 'http'; import { readFile, } from 'fs/promises'; import { mkdirSync, rmdirSync, statSync } from 'fs'; import { extname, join, dirname, normalize } from 'path'; import { fileURLToPath } from 'url'; import { createRequire } from 'module';
const require = createRequire(import.meta.url); let pw; try { pw = require('playwright'); } catch { const { execSync } = require('child_process'); pw = require(join(execSync('npm root -g').toString().trim(), 'playwright')); }
const root = join(dirname(fileURLToPath(import.meta.url)), '..'), [query, out, ...r] = process.argv.slice(2), opt = (k, d) => { const i = r.indexOf('--' + k); return i < 0 ? d : r[i + 1]; };
let lock; const stale = 180000; for (;;) { for (let i = 0; i < 3 && !lock; i++) { const d = `/tmp/ufuk-gpu-${i}`; try { mkdirSync(d); lock = d; } catch { try { if (Date.now() - statSync(d).mtimeMs > stale) rmdirSync(d); } catch { } } } if (lock) break; await new Promise((s) => setTimeout(s, 700)); }
const free = () => { try { rmdirSync(lock); } catch { } }; process.on('exit', free); for (const s of ['SIGINT', 'SIGTERM']) process.on(s, () => process.exit(1)); setTimeout(() => { console.error('zaman aşımı 170 sn'); process.exit(1); }, 170000).unref();
const T = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css' };
const srv = createServer(async (q, s) => { try { const p = normalize(decodeURIComponent(q.url.split('?')[0])); const b = await readFile(join(root, p === '/' ? 'index.html' : p)); s.writeHead(200, { 'content-type': T[extname(p === '/' ? '.html' : p)] || (p === '/' ? 'text/html' : 'application/octet-stream') }); s.end(b); } catch { s.writeHead(404); s.end(); } }).listen(0); await new Promise((s) => srv.on('listening', s));
const b = await pw.chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const pg = await b.newPage({ viewport: { width: +opt('w', 390), height: +opt('h', 844) }, deviceScaleFactor: 1, hasTouch: true });
pg.on('console', (m) => { if (['error', 'warning'].includes(m.type()) && !/GPU stall|favicon|404/.test(m.text())) console.log(`[${m.type()}]`, m.text().slice(0, 1500)); }); pg.on('pageerror', (e) => console.log('[pageerror]', e.message, e.stack?.slice(0, 400)));
pg.setDefaultTimeout(160000);
await pg.goto(`http://localhost:${srv.address().port}/?manual=1&q=low&${query}`); await pg.waitForFunction('window.__ready');
let t0 = Date.now(); await pg.evaluate((n) => { for (let i = 0; i < n; i++) __game.step(1 / 30); }, +opt('n', 30));
const ev = opt('eval'); if (ev) console.log('eval =>', JSON.stringify(await pg.evaluate(ev))); await pg.evaluate((n) => __game.advance(n), +opt('after', 1));
const info = await pg.evaluate(() => { const g = __game.ctx.renderer.getContext(); g.finish(); g.readPixels(0, 0, 1, 1, g.RGBA, g.UNSIGNED_BYTE, new Uint8Array(4)); const i = __game.ctx.renderer.info; return { mode: __game.state.mode, calls: i.render.calls, tris: i.render.triangles, geo: i.memory.geometries, tex: i.memory.textures }; });
if (out) await pg.screenshot({ path: out }); console.log(JSON.stringify(info), `${Date.now() - t0}ms`); await b.close(); srv.close(); free(); process.exit(0);
