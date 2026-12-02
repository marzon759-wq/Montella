// node shot.mjs out.png '<json params>'
import { createRequire } from 'module';
const { chromium } = createRequire(import.meta.url)('playwright');
import path from 'path';
const [out, params] = process.argv.slice(2);
const b = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist', '--allow-file-access-from-files'] });
const P = JSON.parse(params);
const p = await b.newPage({ viewport: { width: P.w || 900, height: P.h || 600 } });
p.on('console', m => { if (m.type() === 'error') console.log('console:', m.text()); });
p.on('pageerror', e => console.log('pageerror:', e.message));
await p.goto('file://' + path.resolve('view.html') + '#' + encodeURIComponent(params));
await p.waitForFunction(() => document.title === 'done', null, { timeout: 60000 });
await p.screenshot({ path: out });
await b.close();
