// Filmi çift tıklayınca açılan tek bir HTML dosyasına toplar.
// node tools/tekdosya.mjs <esbuild ve three kurulu node_modules klasörü/klasörleri, ':' ile> <çıktı.html>
import fs from 'fs'; import path from 'path'; import { createRequire } from 'module';
const [mods, out] = process.argv.slice(2), dirs = mods.split(':').map(d => path.resolve(d)), root = path.resolve(import.meta.dirname, '..');
const es = createRequire(import.meta.url)(dirs.map(d => d + '/esbuild').find(d => fs.existsSync(d)));
const r = await es.build({ entryPoints: [root + '/js/main.js'], bundle: true, minify: true, write: false, format: 'esm', target: 'es2022', charset: 'utf8', legalComments: 'inline', nodePaths: dirs, plugins: [{ name: 'varlik', setup(b) {
  b.onLoad({ filter: /ninni\/js\/.*\.js$/ }, a => ({ loader: 'js', contents: fs.readFileSync(a.path, 'utf8').replaceAll("new URL('../assets/' + f, import.meta.url).href", 'self.VARLIK[f]') })); } }] });
const T = { json: 'application/json', mp3: 'audio/mpeg', wav: 'audio/wav', jpg: 'image/jpeg', png: 'image/png' }, V = {};
for (const f of fs.readdirSync(root + '/assets', { recursive: true })) { const p = `${root}/assets/${f}`, t = T[f.split('.').pop()]; if (t && fs.statSync(p).isFile()) V[f.split(path.sep).join('/')] = `data:${t};base64,` + fs.readFileSync(p).toString('base64'); }
const js = r.outputFiles[0].text; if (js.includes('import.meta')) throw new Error('çevrilmemiş dosya yolu kaldı');
let h = fs.readFileSync(root + '/index.html', 'utf8').replace(/<script type="importmap">.*?<\/script>\s*/s, '');
h = h.replace('<script type="module" src="js/main.js"></script>', () => `<script>self.VARLIK=${JSON.stringify(V)}</script>\n<script type="module">${js.replaceAll('</script', '<\\/script')}</script>`);
fs.writeFileSync(out, h); console.log(Object.keys(V).length, 'varlık', (fs.statSync(out).size / 1e6).toFixed(1), 'MB');
