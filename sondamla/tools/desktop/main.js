// Son Damla as a desktop program: the same files as the web version, in a window of its own.
const { app, BrowserWindow, protocol, Menu, shell } = require('electron'), fs = require('fs'), path = require('path');
const ROOT = path.join(__dirname, 'game'), TYPE = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8', '.mp3': 'audio/mpeg', '.woff2': 'font/woff2', '.webp': 'image/webp', '.md': 'text/plain; charset=utf-8' };
protocol.registerSchemesAsPrivileged([{ scheme: 'game', privileges: { standard: true, secure: true, supportFetchAPI: true, stream: true } }]);
app.commandLine.appendSwitch('autoplay-policy', 'no-user-gesture-required');
let win; if (!app.requestSingleInstanceLock()) app.quit(); else {
  app.on('second-instance', () => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } });
  app.whenReady().then(() => {
    protocol.handle('game', async q => { // one folder, read only; ranges so that music can loop and seek
      const f = path.normalize(path.join(ROOT, decodeURIComponent(new URL(q.url).pathname))); if (!f.startsWith(ROOT + path.sep)) return new Response('', { status: 403 });
      let b; try { b = await fs.promises.readFile(f); } catch { return new Response('', { status: 404 }); }
      const h = { 'content-type': TYPE[path.extname(f)] || 'application/octet-stream', 'accept-ranges': 'bytes' }, r = /^bytes=(\d+)-(\d*)$/.exec(q.headers.get('range') || '');
      if (!r) return new Response(b, { headers: { ...h, 'content-length': String(b.length) } }); const s = +r[1], e = Math.min(r[2] ? +r[2] : b.length - 1, b.length - 1); if (s > e) return new Response('', { status: 416 });
      return new Response(b.subarray(s, e + 1), { status: 206, headers: { ...h, 'content-length': String(e - s + 1), 'content-range': `bytes ${s}-${e}/${b.length}` } }); });
    Menu.setApplicationMenu(null);
    win = new BrowserWindow({ width: 1280, height: 720, useContentSize: true, minWidth: 640, minHeight: 360, backgroundColor: '#05141c', title: 'The Last Drop', show: false, webPreferences: { contextIsolation: true, sandbox: true, spellcheck: false, nodeIntegration: false } });
    win.once('ready-to-show', () => { win.maximize(); win.show(); });
    win.webContents.on('before-input-event', (e, k) => { if (k.type === 'keyDown' && k.key === 'F11') { win.setFullScreen(!win.isFullScreen()); e.preventDefault(); } });
    win.webContents.setWindowOpenHandler(({ url }) => { if (/^https:/.test(url)) shell.openExternal(url); return { action: 'deny' }; }); win.webContents.on('will-navigate', e => e.preventDefault());
    win.loadURL('game://the-last-drop/index.html');
  }); app.on('window-all-closed', () => app.quit());
}
