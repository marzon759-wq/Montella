// Screen elements, input and the frame loop.
const $ = id => document.getElementById(id);
const UI = (() => {
  let hintT, toastT, pearlT, titleT; const hideAll = () => ['menu', 'chap', 'pause', 'choice', 'credits'].forEach(k => $(k).hidden = true);
  const touch = matchMedia('(pointer:coarse)').matches;
  const HINT = k => { const h = HINTS[k][LG]; return Array.isArray(h) ? h[touch ? 1 : 0] : h; };
  const flash = (el, html, ms, set) => { if (html) { el.innerHTML = html; el.classList.add('on'); } else el.classList.remove('on'); return html && ms ? setTimeout(() => el.classList.remove('on'), ms) : 0; };
  const U = {
    clear: hideAll,
    load(on) { $('load').hidden = !on; if (on) U.progress(0); }, progress(v) { document.querySelector('.drop b').style.height = v * 100 + '%'; },
    sub(who, text) { const s = $('sub'); if (!text) { s.classList.remove('on'); return; } s.className = who + ' on'; s.textContent = text; },
    hint(k) { clearTimeout(hintT); hintT = flash($('hint'), k && HINT(k), 8500); }, toast(t) { clearTimeout(toastT); toastT = flash($('toast'), t, 3200); },
    pearl(id) { clearTimeout(pearlT); const p = $('pearl'); p.lastElementChild.textContent = tx(PEARLS[id]); p.classList.add('on'); pearlT = setTimeout(() => p.classList.remove('on'), 7800); U.count(); },
    title(a, b) { const c = $('card'); c.children[0].textContent = a; c.children[1].textContent = b; clearTimeout(titleT); setTimeout(() => c.classList.add('on'), 500); titleT = setTimeout(() => c.classList.remove('on'), 4300); },
    hud(on) { $('hud').hidden = $('bPause').hidden = !on; $('touch').hidden = !(on && touch); U.count(); }, count() { $('peC').textContent = `${G.save.pearls.length} / ${PEARLS.length}`; $('tUse').hidden = false; $('tDash').hidden = !G.can.dash; },
    skip(on) { $('skip').hidden = !on; },
    choose(all) { return new Promise(ok => { const c = $('choice'); c.hidden = false; const b = c.querySelector('[data-c=gelgit]'); b.disabled = !all; $('gg').textContent = all ? T('t2') : T('few')(G.save.pearls.length, NEED); c.querySelectorAll('button').forEach(x => x.onclick = () => { c.hidden = true; SND.play('inci', .8); ok(x.dataset.c); }); }); },
    credits(name) { return new Promise(ok => { hideAll(); const c = $('credits'), d = c.firstElementChild; $('crName').textContent = name; $('crHint').textContent = T('endsN')(G.save.ends.length); c.hidden = false; d.style.animation = 'none'; d.offsetWidth; d.style.animation = ''; const end = () => { c.hidden = true; ok(); }; $('crEnd').onclick = end; d.onanimationend = end; }); },
    menu() { hideAll(); U.hud(false); $('card').classList.remove('on'); U.hint(); $('menu').hidden = false; $('bCont').hidden = G.save.at === undefined; $('ends').textContent = G.save.ends.length ? `${T('seen')} ${G.save.ends.length} / 3` : ''; },
    chapters() { hideAll(); $('chap').hidden = false; $('chList').replaceChildren(...LEVELS.map((l, i) => { const li = document.createElement('li'), b = document.createElement('button'); b.textContent = tx(l.name); b.disabled = i > G.save.ch; b.onclick = () => { hideAll(); go(i); }; li.append(b); return li; })); $('peN').textContent = `${G.save.pearls.length} / ${PEARLS.length}`; $('peList').replaceChildren(...PEARLS.map((t, i) => { const li = document.createElement('li'), h = G.save.pearls.includes(i); li.textContent = h ? tx(t) : T('none'); if (!h) li.className = 'no'; return li; })); },
    pause(on, settings) { if (on) { hideAll(); $('pause').hidden = false; $('psT').textContent = settings ? T('sets') : T('paused'); $('bRes').textContent = settings ? T('back') : T('cont'); $('bLast').hidden = $('bQuit').hidden = !!settings; paused = !settings; if (!settings) SND.pause(true); } else { $('pause').hidden = true; if (paused) { paused = false; SND.pause(false); } else U.menu(); } },
  };
  return U;
})();
let paused = false;
const go = (i, o) => { SND.init(); $('menu').hidden = true; STORY.enter(i, o); };
$('bNew').onclick = () => { G.save.pearls = []; G.save.at = 0; saveGame(); go(0, { prologue: true }); };
$('bCont').onclick = () => go(G.save.at || 0); $('bCh').onclick = UI.chapters; $('bSet').onclick = () => UI.pause(true, true);
document.querySelector('#chap .back').onclick = UI.menu; $('bRes').onclick = () => UI.pause(false); $('bPause').onclick = () => UI.pause(true);
$('bLast').onclick = () => { UI.pause(false); if (G.mode === 'play') { G.thirst = 0; die(); } }; $('bQuit').onclick = () => { UI.pause(false); STORY.menu(); };
$('skip').onclick = () => { STORY.fast = true; UI.skip(false); };
$('vol').oninput = e => { SND.vol = +e.target.value; G.save.vol = SND.vol; saveGame(); }; $('bFull').onclick = () => (document.fullscreenElement ? document.exitFullscreen() : document.documentElement.requestFullscreen())?.catch?.(() => { });
let autoQ = 1; $('qual').onchange = e => { G.save.q = +e.target.value; saveGame(); fit(); };
const fit = () => { GFX.resize(G.save.q || autoQ); const k = Math.min(innerWidth / VW, innerHeight / VH), c = $('gl'); c.style.width = VW * k + 'px'; c.style.height = VH * k + 'px'; };
addEventListener('resize', fit);
const lang = n => { setLang(n); G.save.lang = LG; saveGame(); $('lang').value = LG; $('bLang').textContent = LG ? 'Türkçe' : 'English'; UI.count(); if (!$('menu').hidden) UI.menu(); };
$('bLang').onclick = () => lang(1 - LG); $('lang').onchange = e => { lang(+e.target.value); $('psT').textContent = paused ? T('paused') : T('sets'); $('bRes').textContent = paused ? T('cont') : T('back'); };

const KEYS = { KeyA: 'l', ArrowLeft: 'l', KeyD: 'r', ArrowRight: 'r', KeyW: 'u', ArrowUp: 'u', Space: 'jump', KeyS: 'd', ArrowDown: 'd', ShiftLeft: 'lamp', ShiftRight: 'lamp', KeyJ: 'lamp', KeyK: 'jump', KeyE: 'use', KeyF: 'use', KeyX: 'dash', KeyL: 'dash' };
const press = (k, v) => { if (v && !IN[k] && (k === 'jump' || k === 'u')) IN.jumpHit = 1; if (v && !IN[k] && (k === 'use' || k === 'dash')) IN[k + 'Hit'] = 1; IN[k] = v ? 1 : 0; };
addEventListener('keydown', e => { if (e.code === 'Escape' && !e.repeat) { if (!$('pause').hidden) UI.pause(false); else if (G.mode === 'play' || G.mode === 'cut' || G.mode === 'tab') UI.pause(true); return; } const k = KEYS[e.code]; if (k && !paused && G.mode !== 'menu') { if (!e.repeat) press(k, 1); if (document.activeElement?.tagName !== 'BUTTON' || G.mode === 'play') e.preventDefault(); } });
addEventListener('keyup', e => { const k = KEYS[e.code]; if (k) press(k, 0); }); addEventListener('blur', () => { for (const k in IN) IN[k] = 0; if (G.mode === 'play' && !paused) UI.pause(true); });
$('gl').addEventListener('pointerdown', e => { if (e.pointerType === 'mouse' && e.button === 0) press('lamp', 1); if (e.pointerType === 'mouse' && e.button === 2) { press('use', 1); press('use', 0); } }); addEventListener('pointerup', e => { if (e.pointerType === 'mouse' && e.button === 0) press('lamp', 0); }); addEventListener('contextmenu', e => e.preventDefault());
{ const st = $('stick'), kn = st.firstElementChild; let id = null; const mv = e => { const b = kn.getBoundingClientRect(), x = clamp((e.clientX - b.x - 59) / 48, -1, 1), y = clamp((e.clientY - b.y - 59) / 48, -1, 1); kn.style.setProperty('--x', 50 + x * 34 + '%'); kn.style.setProperty('--y', 50 + y * 34 + '%'); IN.l = x < -.3 ? 1 : 0; IN.r = x > .3 ? 1 : 0; IN.d = y > .5 ? 1 : 0; IN.u = y < -.5 && G.inci?.wet ? 1 : 0; }; const up = e => { if (e.pointerId !== id) return; id = null; IN.l = IN.r = IN.u = IN.d = 0; kn.style.removeProperty('--x'); kn.style.removeProperty('--y'); }; st.onpointerdown = e => { id = e.pointerId; st.setPointerCapture(id); mv(e); }; st.onpointermove = e => { if (e.pointerId === id) mv(e); }; st.onpointerup = st.onpointercancel = up;
  for (const [el, k] of [['tJump', 'jump'], ['tLamp', 'lamp'], ['tUse', 'use'], ['tDash', 'dash']]) { const b = $(el); b.onpointerdown = e => { b.setPointerCapture(e.pointerId); press(k, 1); b.classList.add('on'); }; b.onpointerup = b.onpointercancel = () => { press(k, 0); b.classList.remove('on'); }; } }
let padOn = false; function pad() { const p = navigator.getGamepads?.()[0]; if (!p) return; const b = i => p.buttons[i]?.pressed, x = p.axes[0] || 0, y = p.axes[1] || 0, any = p.buttons.some(q => q.pressed) || Math.abs(x) > .3 || Math.abs(y) > .3; if (!any && !padOn) return; padOn = any; press('l', x < -.3 || b(14)); press('r', x > .3 || b(15)); press('d', y > .5 || b(13)); IN.u = y < -.5 || b(12) ? 1 : 0; press('jump', b(0)); press('lamp', b(7) || b(5) || b(2)); press('use', b(3)); press('dash', b(1)); }
const wake = () => { SND.init(); if (G.mode === 'menu') { SND.music('tema', .6); SND.loop('ruzgar', .35); } }; addEventListener('pointerdown', wake); addEventListener('keydown', wake);
document.addEventListener('visibilitychange', () => { if (document.hidden && G.mode !== 'menu' && !paused && G.mode !== 'load') UI.pause(true); });

let last = 0, slow = 0, frames = 0;
function step(dt) { G.t += dt; pad(); STORY.tick(dt); if (G.mode === 'load') return; if (G.mode === 'tab' && G.tab) { STORY.tabFrame(dt); return; } if (!G.L || G.mode === 'tab') return; stepWorld(dt / 2); stepWorld(dt / 2); drawWorld(dt); $('en').setAttribute('y', 52 - 50 * G.energy); $('hud').classList.toggle('low', G.energy < .25); }
function frame(now) { requestAnimationFrame(frame); const raw = (now - last) / 1000; last = now; if (paused || window.SD_MANUAL) return; if (!G.save.q && G.mode !== 'load' && raw < .5) { frames++; slow = lerp(slow || raw, raw, .04); if (frames > 90 && slow > 1 / 38 && autoQ > .5) { autoQ = Math.max(.5, autoQ - .17); frames = 0; slow = 0; fit(); } } step(Math.min(raw, 1 / 24)); }
(async () => {
  let old = {}; try { old = JSON.parse(localStorage.getItem('sondamla') || '{}'); } catch { }
  if (old.ch !== undefined && !old.v) { old.v = 2; if (old.ch > 2) old.ch++; if (old.at > 2) old.at++; } Object.assign(G.save, old);   // a chapter was added in the middle
  lang(G.save.lang ?? 1);   // English unless the player chose Turkish
  if (G.save.vol !== undefined) { SND.vol = G.save.vol; $('vol').value = G.save.vol; } $('qual').value = G.save.q || 0;
  await loadImages(v => UI.progress(v * .3)); document.fonts?.load('20px Gloock'); 
  if (!GFX.init($('gl'))) { $('load').innerHTML = `<p>${T('gl')}</p>`; return; }
  fit(); requestAnimationFrame(frame); STORY.menu();
})();
