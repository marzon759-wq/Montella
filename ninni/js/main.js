import { Engine, UI, $, V } from './engine.js';
import { MOODS } from './audio.js';
import * as C from './creatures.js';
import { Koz } from './koz.js';
import { Agir } from './agir.js';
import { Fener } from './fener.js';
import { Uzay, Son, Sonsoz, Galeri } from './gemi.js';

const CH = [['Uyanış', 'Anaç gemisi'], ['Kor', 'Közcülerin gecesi'], ['Med', 'Ağırların ovası'], ['Işıltı', 'Fenerlerin denizi'], ['Tezgâh', 'Eve dönüş']];
const store = { get: () => { try { return +localStorage.getItem('ninni.bolum') || 0; } catch { return 0; } }, set: n => { try { localStorage.setItem('ninni.bolum', n); } catch { } }, clear: () => { try { localStorage.removeItem('ninni.bolum'); } catch { } } };
const G = new Engine($('c')), U = new UI(G); window.NINNI = G;
const show = id => { for (const s of document.querySelectorAll('.screen')) s.classList.toggle('show', s.id === id); document.body.classList.toggle('playing', !id); };
const breathe = () => new Promise(r => setTimeout(r, 60));
async function load(f) { U.clear(); $('load').classList.add('show'); await breathe(); const r = await f(); await breathe(); $('load').classList.remove('show'); return r; }
const NEED = [[], ['koz', 'kid', 'ayaz'], ['agir'], ['fener', 'yutan'], ['insan'], ['kid', 'agir', 'fener']], LV = [Uzay, Koz, Agir, Fener, Son, Sonsoz];
let token = 0, now = 0;
async function play(i) {
  const my = ++token; G.audio.start(); show(null); G.paused = false; G.grade.uniforms.fade.value = 0; G.fadeTo = 0; G.cineOn = true; document.body.classList.add('cine'); wake();
  for (; i < LV.length; i++) {
    now = i; if (i < CH.length) store.set(i);
    const l = await load(async () => { await C.warm(...NEED[i]); return new LV[i](G); }); if (my !== token) return;
    G.setLevel(l); G.cam.free = true; C.warm(...(NEED[i + 1] || [])); await l.run(); if (my !== token) return;
  }
  credits();
}
const home = id => { ++token; G.paused = false; U.clear(); G.cineOn = false; document.body.classList.remove('cine'); $('load').classList.remove('show'); show(id); G.setLevel(new Uzay(G, true)); G.cam.free = true; G.fadeTo = 1; G.fadeRate = 1; G.audio.hush(false); G.audio.setBed(0, 0, .2); };
function credits() { home('end'); G.audio.setMood(MOODS.son); store.clear(); const r = $('roll'); r.style.animation = 'none'; r.offsetHeight; r.style.animation = ''; }
function menu() { home('menu'); G.audio.setMood(MOODS.uzay); const s = store.get(); $('cont').hidden = !s; $('cont').textContent = 'Kaldığın yerden: ' + CH[s][0]; $('chaps').replaceChildren(...CH.map(([a, b], i) => { const x = document.createElement('button'), m = document.createElement('small'); x.textContent = a; m.textContent = b; x.append(m); x.onclick = () => play(i); return x; })); }
// Soy ağacı
const KIN = [['İnsan', 'insan', 1.3, 3, 0, 'Beşikte kalan son yolcu. İğ onu değiştirmeye kıyamadı. Bütün diğer yüzler, bu yüzden geliyor.'], ['Közcü', 'kozcu', 1.15, 4, 0, 'Güneşsiz dünyanın halkı. Kaburgalarının ardında yağı ateşe çeviren bir ocak taşır. Selamlaşırken göğüs göğüse dururlar; ısı paylaşmak, ad söylemekten önce gelir.'], ['Ağır', 'agir', 1.8, 8, 0, 'Kalbi günde bir kez atar. Sırtında toprak, toprağında orman, ormanında bazen bir uygarlık büyür. Öldüklerinde bunu fark etmeleri yüzyıllar alır.'], ['Fener', 'fener', .8, 5, 0, 'Gaz devinin bulutlarında süzülür. Kemiği, sesi ve ağırlığı yoktur. Konuşması renktir; yalan söylediğinde solar.'], ['Ayaz', 'ayaz', 1.7, 6.5, 0, 'Göğsündeki ocağı kaybeden Közcülerden türedi. Yüzünü hatırlar ama ne işe yaradığını unuttu. Sıcağa öldürmek için değil, dönmek için gelir.'], ['Yutan', 'yutan', .3, 13, 0, 'Fırtınada ailesinden kopan tek bir Fener soyunun ulaştığı son. Renkleri ninesinden duyduğu kadar bilir, o da üç taneydi.']];
async function gallery() { ++token; G.audio.start(); const g = await load(async () => { await C.warm('insan', 'koz', 'agir', 'fener', 'ayaz', 'yutan'); return new Galeri(G); }); G.setLevel(g); G.cineOn = false; G.cam.free = false; G.cam.min = -.3; G.fadeTo = 1; show('kin'); const pick = async i => { const [n, f, h, d, y, t] = KIN[i]; $('kn').textContent = n; $('kd').textContent = t; [...$('kl').children].forEach((b, j) => b.classList.toggle('on', i === j)); await breathe(); const b = C[f](); if (n !== 'İnsan') b.shut = false; else b.shut = true; g.show(b, h, d, y); if (f === 'agir') b.townN = 40; }; $('kl').replaceChildren(...KIN.map(([n], i) => { const b = document.createElement('button'); b.textContent = n; b.onclick = () => pick(i); return b; })); await pick(1); }
const pause = on => { if (!document.body.classList.contains('playing') || $('load').classList.contains('show')) return; G.paused = on; G.audio.hush(on); $('pause').classList.toggle('show', on); };
// Düğmeler yalnızca fare ya da parmak kıpırdayınca görünür
let idle; const wake = () => { document.body.classList.add('awake'); clearTimeout(idle); idle = setTimeout(() => document.body.classList.remove('awake'), 2600); };
for (const e of ['pointermove', 'pointerdown', 'keydown']) addEventListener(e, wake);
G.onPause = () => pause(!G.paused); document.addEventListener('visibilitychange', () => { if (document.hidden) pause(true); });
$('start').onclick = () => play(0); $('cont').onclick = () => play(store.get()); $('kinb').onclick = gallery; $('pbtn').onclick = () => pause(true); $('res').onclick = () => pause(false); $('next').onclick = () => { $('pause').classList.remove('show'); G.audio.hush(false); now + 1 < LV.length ? play(now + 1) : credits(); };
for (const b of document.querySelectorAll('.tomenu')) b.onclick = () => { $('pause').classList.remove('show'); menu(); };
$('vol').oninput = e => G.audio.setVol(e.target.value / 100); addEventListener('contextmenu', e => e.preventDefault());
window.play = play; window.credits = credits; menu(); window.ready = true;
