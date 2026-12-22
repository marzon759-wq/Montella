// Windows version: node tools/make_exe.mjs <electron win32-x64 zip> <work dir with "npm i resedit">
// writes itch/TheLastDrop-Windows.zip (a folder with TheLastDrop.exe). Needs unzip and zip; run make_itch.py first.
import fs from 'fs'; import path from 'path'; import { execFileSync as run } from 'child_process'; import { createRequire } from 'module'; import { fileURLToPath, pathToFileURL } from 'url';
const T = path.dirname(fileURLToPath(import.meta.url)), R = path.join(T, '..'), [zip, W] = process.argv.slice(2).map(p => path.resolve(p));
const { NtExecutable, NtExecutableResource, Data, Resource } = await import(pathToFileURL(createRequire(W + '/').resolve('resedit')));
const D = path.join(W, 'The Last Drop'), OUT = path.join(R, 'itch/TheLastDrop-Windows.zip'); fs.rmSync(D, { recursive: true, force: true }); run('unzip', ['-q', zip, '-d', D]);
for (const f of fs.readdirSync(D + '/locales')) if (!/^(en-US|tr)\.pak$/.test(f)) fs.rmSync(`${D}/locales/${f}`);
fs.rmSync(D + '/resources/default_app.asar', { force: true }); const A = D + '/resources/app'; fs.mkdirSync(A + '/game', { recursive: true }); for (const f of ['main.js', 'package.json']) fs.copyFileSync(`${T}/desktop/${f}`, `${A}/${f}`); run('unzip', ['-q', R + '/itch/the-last-drop-html.zip', '-d', A + '/game']);
fs.renameSync(D + '/LICENSE', D + '/LICENSE.electron.txt');
const exe = NtExecutable.from(fs.readFileSync(D + '/electron.exe'), { ignoreCert: true }), res = NtExecutableResource.from(exe), ico = Data.IconFile.from(fs.readFileSync(T + '/desktop/icon.ico'));
for (const g of Resource.IconGroupEntry.fromEntries(res.entries)) Resource.IconGroupEntry.replaceIconsForResource(res.entries, g.id, g.lang, ico.icons.map(i => i.data));
const v = Resource.VersionInfo.fromEntries(res.entries)[0], [l] = v.getAllLanguagesForStringValues(); v.setFileVersion(2, 0, 0, 0, l.lang); v.setProductVersion(2, 0, 0, 0, l.lang); v.setStringValues(l, { ProductName: 'The Last Drop', FileDescription: 'The Last Drop', InternalName: 'TheLastDrop', OriginalFilename: 'TheLastDrop.exe', CompanyName: 'krolasyon', LegalCopyright: '' }); v.outputToResourceEntries(res.entries);
res.outputResource(exe); fs.writeFileSync(D + '/TheLastDrop.exe', Buffer.from(exe.generate())); fs.rmSync(D + '/electron.exe');
fs.rmSync(OUT, { force: true }); run('zip', ['-qr9', OUT, 'The Last Drop'], { cwd: W }); console.log(OUT, (fs.statSync(OUT).size / 1e6).toFixed(0), 'MB');
