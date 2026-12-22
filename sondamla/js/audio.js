// Music fades between two players, ambience loops, short sounds are decoded once.
const SND = (() => {
  let ac, master, sfxG, musG, voxG, wetF; const buf = {}, loops = {}; let cur = null, vox = null, duck = 1, vol = 1;
  const loopNames = ['su_dongu', 'kabarcik_dongu', 'ruzgar', 'derinlik', 'dip_ugultu', 'firtina', 'kalp'];
  const names = ['kum0', 'kum1', 'kum2', 'kum3', 'kum4', 'tas0', 'tas1', 'tas2', 'tas3', 'tas4', 'sicra0', 'sicra1', 'sicra2', 'kabarcik0', 'kabarcik1', 'kabarcik2', 'yuzme', 'dalga0', 'dalga1', 'marti0', 'marti1', 'inci', 'lamba', 'fener', 'gong', 'gicirti', 'gemi', 'kukreme', 'homurtu0', 'homurtu1', 'susuz0', 'susuz1', 'susuz2', 'susuz_aci', 'balina0', 'balina1', 'balina2', 'tik', 'kapi', 'kir', 'dusus', 'savrul0', 'savrul1', 'patlama', ...loopNames];
  function init() {
    if (ac) { ac.resume(); return; } const AC = window.AudioContext || window.webkitAudioContext; if (!AC) return;
    ac = new AC(); master = ac.createGain(); master.gain.value = vol; const cp = ac.createDynamicsCompressor(); cp.threshold.value = -14; cp.ratio.value = 4; master.connect(cp).connect(ac.destination);
    wetF = ac.createBiquadFilter(); wetF.type = 'lowpass'; wetF.frequency.value = 20000; wetF.connect(master); sfxG = ac.createGain(); sfxG.connect(wetF); musG = ac.createGain(); musG.connect(wetF); voxG = ac.createGain(); voxG.gain.value = 1.25; voxG.connect(master);
    for (const n of names) fetch(`assets/sfx/${n}.mp3`).then(r => r.arrayBuffer()).then(b => ac.decodeAudioData(b)).then(b => { buf[n] = b; if (loops[n]) startLoop(n); }).catch(() => { });
  }
  function play(n, v = 1, rate = 1, pan = 0) { if (!ac || !buf[n]) return; const s = ac.createBufferSource(), g = ac.createGain(); s.buffer = buf[n]; s.playbackRate.value = rate; g.gain.value = v; let o = s.connect(g); if (pan && ac.createStereoPanner) { const p = ac.createStereoPanner(); p.pan.value = clamp(pan, -1, 1); o = o.connect(p); } o.connect(sfxG); s.start(); }
  const any = (n, k, v = 1, pan = 0) => play(n + (Math.random() * k | 0), v * (.8 + Math.random() * .3), .92 + Math.random() * .16, pan);
  function startLoop(n) { const l = loops[n]; if (l.src || !buf[n]) return; l.g = ac.createGain(); l.g.gain.value = 0; l.src = ac.createBufferSource(); l.src.buffer = buf[n]; l.src.loop = true; l.src.connect(l.g).connect(sfxG); l.src.start(); }
  function loop(n, v) { if (!ac) return; const l = loops[n] ||= { v: 0 }; l.v = v; if (v > 0 && !l.src) startLoop(n); if (l.g) l.g.gain.setTargetAtTime(v, ac.currentTime, .35); }
  const quiet = () => { for (const n in loops) loop(n, 0); };
  function music(n, v = .6, fade = 2.5) {
    if (!ac || (cur && cur.n === n)) { if (cur && n) cur.v = v; return; } if (cur) { cur.dying = fade; cur.g.gain.setTargetAtTime(0, ac.currentTime, fade / 3); const o = cur.el; setTimeout(() => o.pause(), fade * 1400); } cur = null; if (!n) return;
    const el = new Audio(`assets/music/${n}.mp3`), g = ac.createGain(); el.loop = true; g.gain.value = 0; ac.createMediaElementSource(el).connect(g).connect(musG); el.play().catch(() => { }); g.gain.setTargetAtTime(v, ac.currentTime + .1, fade / 3); cur = { n, el, g, v };
  }
  // a voiced line; resolves with its length in seconds
  function say(id) { return new Promise(ok => { hush(); if (!ac) return ok(0); const el = new Audio(`assets/voice/${LG ? 'en/' : ''}${id}.mp3`); vox = el; const src = ac.createMediaElementSource(el); src.connect(voxG); let done = 0; const fin = v => { if (!done) { done = 1; ok(v); } }; el.onloadedmetadata = () => fin(el.duration); el.onerror = () => fin(0); setTimeout(() => fin(0), 2500); el.play().catch(() => fin(0)); }); }
  function hush() { if (vox) { vox.pause(); vox = null; } }
  function tick(wet) { if (!ac) return; const talk = vox && !vox.ended && !vox.paused; musG.gain.setTargetAtTime(talk ? .45 : 1, ac.currentTime, .25); wetF.frequency.setTargetAtTime(wet ? 2600 : 19000, ac.currentTime, .12); }
  function pause(p) { if (!ac) return; if (p) { ac.suspend(); cur && cur.el.pause(); vox && vox.pause(); } else { ac.resume(); cur && cur.el.play().catch(() => { }); vox && !vox.ended && vox.play().catch(() => { }); } }
  return { init, play, any, loop, quiet, music, say, hush, tick, pause, get vol() { return vol; }, set vol(v) { vol = v; if (master) master.gain.value = v; } };
})();
