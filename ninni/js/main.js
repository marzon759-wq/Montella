import { Engine, UI, $, V } from './engine.js';
import { MOODS } from './audio.js';
import * as C from './creatures.js';
import { Koz } from './koz.js';
import { Agir } from './agir.js';
import { Fener } from './fener.js';
import { Uzay, Son, Sonsoz, Galeri } from './gemi.js';

const CH = [['Uyanış', 'Anaç gemisi'], ['Kor', 'Közcülerin gecesi'], ['Med', 'Ağırların ovası'], ['Işıltı', 'Fenerlerin denizi'], ['Tezgâh', 'Eve dönüş']];
const store = { get: () => { try { return +localStorage.getItem('ninni.bolum') || 0; } catch { return 0; } }, set: n => { try { localStorage.setItem('ninni.bolum', Math.max(n, store.get())); } catch { } } };
const G = new Engine($('c')), U = new UI(G); window.NINNI = G;
U.notes = n => { $('notes').textContent = `Ninni: ${n} / 3 parça`; $('notes').classList.add('show'); };
const show = id => { for (const s of document.querySelectorAll('.screen')) s.classList.toggle('show', s.id === id); document.body.classList.toggle('playing', !id); };
const breathe = () => new Promise(r => setTimeout(r, 60));
async function load(text, f) { U.clear(); $('loadt').textContent = text; $('load').classList.add('show'); await breathe(); const r = await f(); await breathe(); $('load').classList.remove('show'); return r; }
let token = 0;
async function play(i) {
  const my = ++token; G.audio.start(); show(null); G.paused = false; G.grade.uniforms.fade.value = 0; G.fadeTo = 0; G.cam.min = -.35;
  for (; i < 5; i++) {
    store.set(i);
    const l = await load(['Anaç uyanıyor…', 'Kor yakılıyor…', 'Sular çekiliyor…', 'Bulutlar toplanıyor…', 'Tezgâh kuruluyor…'][i], async () => { if (i === 1) for (const k of ['koz', 'kid', 'ayaz']) { C.warm(k); await breathe(); } if (i === 2) C.warm('agir'); if (i === 3) { C.warm('fener'); await breathe(); C.warm('yutan'); } if (i === 4) C.warm('insan'); const L = new [Uzay, Koz, Agir, Fener, Son][i](G); return L; });
    if (my !== token) return; G.setLevel(l); if (i === 4 || i === 0) { G.cam.min = -.6; } if (i === 3) G.cam.min = -1.1;
    const r = await l.run(); if (my !== token) return; U.clear();
    if (i === 4) { await G.fade(0, .8); const e = await load('…', async () => { for (const k of ['kid', 'agir', 'fener']) { C.warm(k); await breathe(); } return new Sonsoz(G, r); }); if (my !== token) return; G.setLevel(e); G.cam.free = true; await e.run(); if (my !== token) return; $('endname').textContent = ['Son: Bağışlanma', 'Son: Ninni', 'Son: Sessizlik'][r]; menu('end'); return; }
  }
}
function menu(id = 'menu') { ++token; G.paused = false; U.clear(); $('load').classList.remove('show'); document.exitPointerLock?.(); show(id); G.setLevel(new Uzay(G, true)); G.cam.free = true; G.fadeTo = 1; G.fadeRate = 1; G.audio.setBed(0, 0, .2); G.audio.setMood(MOODS.uzay); const s = store.get(); $('cont').hidden = !s; $('cont').textContent = 'Devam et: ' + CH[s][0]; $('chaps').replaceChildren(...CH.map(([a, b], i) => { const x = document.createElement('button'), m = document.createElement('small'); x.textContent = a; m.textContent = b; x.append(m); x.onclick = () => play(i); return x; })); }
// Soy ağacı
const KIN = [['İnsan', 'insan', 1.3, 3, 0, 'Beşikte kalan son yolcu. İğ onu değiştirmeye kıyamadı. Bütün diğer yüzler, bu yüzden geliyor.'], ['Közcü', 'kozcu', 1.15, 4, 0, 'Güneşsiz dünyanın halkı. Kaburgalarının ardında yağı ateşe çeviren bir ocak taşır. Selamlaşırken göğüs göğüse dururlar; ısı paylaşmak, ad söylemekten önce gelir.'], ['Ağır', 'agir', 1.8, 8, 0, 'Kalbi günde bir kez atar. Sırtında toprak, toprağında orman, ormanında bazen bir uygarlık büyür. Öldüklerinde bunu fark etmeleri yüzyıllar alır.'], ['Fener', 'fener', .8, 5, 0, 'Gaz devinin bulutlarında süzülür. Kemiği, sesi ve ağırlığı yoktur. Konuşması renktir; yalan söylediğinde solar.'], ['Ayaz', 'ayaz', 1.7, 6.5, 0, 'Göğsündeki ocağı kaybeden Közcülerden türedi. Yüzünü hatırlar ama ne işe yaradığını unuttu. Sıcağa öldürmek için değil, dönmek için gelir.'], ['Yutan', 'yutan', .3, 13, 0, 'Fırtınada ailesinden kopan tek bir Fener soyunun ulaştığı son. Renkleri ninesinden duyduğu kadar bilir, o da üç taneydi.']];
async function gallery() { ++token; G.audio.start(); const g = await load('Soy ağacı açılıyor…', async () => new Galeri(G)); G.setLevel(g); G.cam.min = -.3; G.fadeTo = 1; show('kin'); const pick = async i => { const [n, f, h, d, y, t] = KIN[i]; $('kn').textContent = n; $('kd').textContent = t; [...$('kl').children].forEach((b, j) => b.classList.toggle('on', i === j)); await breathe(); const b = C[f](); if (n !== 'İnsan') b.shut = false; else b.shut = true; g.show(b, h, d, y); if (f === 'agir') b.townN = 40; }; $('kl').replaceChildren(...KIN.map(([n], i) => { const b = document.createElement('button'); b.textContent = n; b.onclick = () => pick(i); return b; })); await pick(1); }
const pause = on => { if (!document.body.classList.contains('playing') || $('load').classList.contains('show')) return; G.paused = on; $('pause').classList.toggle('show', on); if (on) document.exitPointerLock?.(); };
G.onEscape = () => pause(!G.paused); document.addEventListener('pointerlockchange', () => { if (!document.pointerLockElement && !G.cineOn && !G.level?.song && !$('choice').classList.contains('show') && G.level?.play) pause(true); });
$('start').onclick = () => play(0); $('cont').onclick = () => play(store.get()); $('kinb').onclick = gallery; $('pbtn').onclick = () => pause(true); $('res').onclick = () => pause(false); for (const b of document.querySelectorAll('.tomenu')) b.onclick = () => { $('pause').classList.remove('show'); menu(); };
$('vol').oninput = e => G.audio.setVol(e.target.value / 100); document.querySelectorAll('#keys button').forEach((b, i) => b.addEventListener('pointerdown', e => { e.preventDefault(); G.input.hit['n' + i] = true; }));
document.body.classList.toggle('touch', matchMedia('(pointer:coarse)').matches); addEventListener('contextmenu', e => e.preventDefault());
window.play = play; menu(); window.ready = true;
