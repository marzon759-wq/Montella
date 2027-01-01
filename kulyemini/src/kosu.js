// Sefer akışı: odalar, kapılar, ödüller, diyar sonu hükümdarları, Son Ocak köyü
import { World } from './world.js'; import { gfx, fx } from './gfx.js'; import { audio } from './audio.js'; import { g } from './game.js'; import { ui } from './ui.js';
import { S, save, flag, note, mercy, power, bond, derive, newRun, oc } from './state.js'; import { Actor, setHero } from './actor.js'; import { SINIFLAR } from './sinif.js'; import { LT, pickL } from './lutuf.js'; import { setWho, WHO } from './who.js';
import { DIYAR, oda, koyDef, koyKur } from './oda.js'; import { HIKAYE, RASTGELE, KOY, sonraki, setO, sec, give } from './olay.js'; import { cine, talk, say, choose, fade, soul, at, look, cam, mem } from './dir.js'; import { hukum, final, onsoz } from './son.js';
const R = Math.random, nf = t => new Promise(r => setTimeout(r, t)), pk = a => a[R() * a.length | 0];
export function setWorld(def, build) { const old = g.world; g.reset(); g.P = null; g.lockMus = false; g.more = false; if (gfx.scene) gfx.scene.visible = true; const w = g.world = new World(def); g.breaks = []; build?.(w); w.finish(); old?.dispose(); return w }
export async function warm() { try { gfx.r.compile(gfx.scene, gfx.cam) } catch (e) { } for (let i = 0; i < 2; i++) { gfx.render(.016); await nf(window.__fast ? 0 : 16) } }
export const hero = () => { setHero(S.cls); setWho(SINIFLAR[S.cls]); ui.kusan?.() };
// --- oda türleri
export const TUR = {
  lutuf: ['Lütuf', 'lutuf', '#ffd27a', 'Dövüş · Yeni bir güç'], altin: ['Altın', 'altin', '#ffdf5a', 'Dövüş · Dolu bir kese'], koz: ['Köz', 'koz', '#ff8a3a', 'Dövüş · Kalıcı güç için köz'], can: ['Yürek', 'kan', '#ff5a6a', 'Dövüş · En fazla can +20'], iksir: ['İksir', 'pot', '#ff8a8a', 'Dövüş · İki iksir'],
  elit: ['Seçkin', 'elit', '#ff4a4a', 'Zor dövüş · Nadir lütuf ve köz'], ruh: ['Bağlı Ruh', 'ruh', '#8fe4ff', 'Bir muhafız hâlâ nöbette'], ad: ['Ad Taşı', 'hikaye', '#b0a0ff', 'Unutulmuş bir harf'], olay: ['Bilinmeyen', 'olay', '#c0a0ff', 'Orada ne olduğu belli değil'], hikaye: ['Yazgı', 'hikaye', '#ffb070', 'Yolunu değiştirecek bir an'], dukkan: ['Tüccar', 'altin', '#ffdf8a', 'Altının varsa umut var'], dinlen: ['Ocak Başı', 'alev', '#ffa050', 'Isın, bile, konuş'], boss: ['Diyarın Sahibi', 'elit', '#ff3a2a', 'Dönüş yok'],
};
const HAVUZ = [
  [['minionU', 1], ['minion', 1.5], ['bat', 1], ['archer', 2], ['rogue', 2.6], ['slime', 2]], [['minion', 1.4], ['warrior', 3], ['rogue', 2.4], ['smage', 3], ['bat', 1], ['slime', 2], ['bomber', 2], ['caller', 4.5]],
  [['warrior', 2.6], ['rogue', 2.3], ['archer', 2], ['smage', 2.8], ['ashguard', 3], ['bomber', 2], ['brute', 6]], [['guard', 3], ['knife', 2.6], ['bow', 2.2], ['ashguard', 3], ['brute', 6], ['caller', 4.5]], [['ember', 3.3], ['emberm', 3.2], ['ashguard', 2.8], ['bomber', 1.8], ['brute', 5.5], ['bat', 1]],
];
const SECKIN = [['warrior', 'rogue', 'slime'], ['warrior', 'smage', 'rogue'], ['ashguard', 'brute', 'warrior'], ['guard', 'knife', 'brute'], ['ember', 'brute', 'ember']];
const dalga = (act, B) => { const o = []; let P = HAVUZ[act].filter(q => q[1] <= B); let n = {}; while (B > .9 && o.length < 10) { const C = P.filter(q => q[1] <= B + .4 && (n[q[0]] || 0) < (q[1] > 4 ? 1 : 4)); if (!C.length) break; const q = pk(C); n[q[0]] = (n[q[0]] || 0) + 1; B -= q[1]; o.push(q[0]) } return o };
// sıradaki kapılar
function yollar() {
  const r = S.run, i = r.room + 1, A = HIKAYE[r.act], yeni = A.filter(h => !S.f['h_' + h[0]]); if (i === 6) return [{ t: 'boss' }]; if (i === 5) return [{ t: 'dukkan' }, { t: 'dinlen' }]; if (i === 2 && yeni.length || i === 4 && yeni.length) return [{ t: 'hikaye', id: yeni[0][0] }];
  const P = ['lutuf', 'lutuf', 'lutuf', 'altin', 'koz', 'can', 'iksir'], o = [{ t: 'lutuf' }]; const ozel = []; if (!S.harf.includes(r.act)) ozel.push('ad', 'ad'); if (Object.keys(S.f).filter(k => /^r\d+$/.test(k)).length < 12) ozel.push('ruh', 'ruh'); ozel.push('olay', 'elit'); let q = pk(ozel.filter(x => !r.ev.includes(x + r.act))); if (!q) q = pk(['olay', 'elit']); r.ev.push(q + r.act); o.push({ t: q }); if (R() < .6) { let x; do x = pk(P); while (x === 'lutuf'); o.push({ t: x }) } return o.sort(() => R() - .5);
}
// --- odaya giriş
export async function gir(D) {
  const r = S.run, A = DIYAR[r.act], yeni = r.room === 0; r.cur = D; if (r.grd && g.P && g.P.hp > 0) { r.hp = g.P.hp; r.korv = g.P.kor; r.rage = g.P.rage } if (D.hik) r.cur = D; save.put();
  if (g.world && g.P) await fade(1, .35); ui.clean(); ui.hud(false); gfx.fade = 1; const card = yeni ? ui.card(A.no, A.n, A.s) : null, t0 = performance.now(); if (yeni) { audio.play('bell'); audio.music(A.mus, 2) } await nf(window.__fast ? 0 : 40);
  r.grd = 1; const nx = D.nx ||= D.t === 'boss' ? [] : yollar(); const O = oda(r.act, ['lutuf', 'altin', 'koz', 'can', 'iksir', 'elit'].includes(D.t) ? 'savas' : D.t === 'hikaye' ? 'olay' : D.t, (r.seed + r.act * 977 + r.room * 131) | 0, Math.max(1, nx.length)); setO(O); setWorld(O.def, O.build);
  g.lv = A.lv + r.room * .17; g.battleMus = A.bat; g.O = O; if (r.hp == null) r.hp = derive().hp; g.spawnPlayer(...O.start); if (S.es && !(S.es === 'sera' && S.f.sera)) g.join(S.es, O.start[0] + 1.4, O.start[1]); if (S.f.demir === 'affet' && r.act === 4) g.join('demir', O.start[0] - 1.4, O.start[1]); ui.stats(); ui.yer(r.act, r.room); g.mus = A.mus; await warm(); const gen = g.gen; if (yeni) await nf(Math.max(0, (window.__fast ? 0 : 4200) - (performance.now() - t0))); if (gen !== g.gen) return; card?.off(); audio.music(A.mus, 2); audio.ambience(...A.amb); ui.hud(true); fade(0, .5);
  if (yeni && r.room === 0 && !r.ilk) { r.ilk = 1; for (let i = 0; i < oc('ilk') + (r.sk || 0); i++)await sec(i < oc('ilk') ? 'İlk Kıvılcım' : 'Yolun Hatırası', i < oc('ilk') ? 0 : .15) }
  if (!S.seen.ogr) { S.seen.ogr = 1; ui.ogret() }
  await ICERIK[D.t](O, D, r); if (gen !== g.gen) return; if (D.t === 'boss') return diyarBitti(); await kapilar(O, nx);
}
async function kapilar(O, nx) {
  const gen = g.gen; ui.obj(''); g.mark = null; audio.play('gate'); ui.obj('Yolunu seç'); const r = S.run, P = []; nx.forEach((d, i) => { const [x, z] = O.doors[i], T = TUR[d.t]; g.world.light(x, g.world.height(x, z) + 2, z + .6, T[2], 14, 9); P.push({ x, y: g.world.height(x, z) + 3.4, z, h: `<i style="--c:${T[2]}">${ui.ic(T[1])}</i><b>${T[0]}</b><small>${T[3]}</small>`, c: 'kp' }) }); ui.tag(P);
  const d = await new Promise(res => nx.forEach((d, i) => g.on(...O.doors[i], 'Gir: ' + TUR[d.t][0], () => res(d), { r: 2.9, glow: TUR[d.t][2] }))); if (gen !== g.gen) return; g.lockIn = true; r.room++; gir(d);
}
const kaide = (O, l, c, ic) => new Promise(res => { const [x, z] = O.c; const y = g.world.height(x, z); fx.ring({ x, y, z }, 4, c, .6); fx.embers({ x, y: y + 1, z }, 40, 1.5, c); audio.play('quest'); g.world.light(x, y + 1.4, z, c, 16, 9); ui.tag([{ x, y: y + 2.2, z, h: `<i style="--c:${c}">${ui.ic(ic)}</i>`, c: 'kp od' }]); g.goal('Ödülünü al', x, z); g.on(x, z, l, () => { ui.tag([]); ui.obj(''); g.mark = null; res() }, { r: 2.8, glow: c }) });
async function dovus(O, n = 2, k = 1, elit) {
  const r = S.run, B = (5.2 + r.act * 1.7 + r.room * .55) * k * [.85, 1, 1.15][S.diff]; ui.obj('Hepsini yere ser'); g.more = true; await g.wait(.5);
  for (let i = 0; i < n; i++) { g.more = i < n - 1; const L = dalga(r.act, B * (1 + i * .15)); const E = []; if (elit && i === n - 1) { const e = g.add(pk(SECKIN[r.act]), ...O.spot(6), { el: pk(['ates', 'buz', 'zirh', 'hiz', 'vampir']), awake: true, rise: 1 }); E.push(e); audio.play('bossroar', { vol: .5 }); ui.toast('SEÇKİN DÜŞMAN', e.elN) } E.push(...await g.wave(L.map(t => [t, ...O.spot(5)]), { gap: .16 })); if (i < n - 1) await g.until(() => E.filter(e => !e.dead).length <= 1); else await g.clear() }
  g.more = false; ui.obj(''); await g.wait(.7); const h = g.B('sifa'); if (h) g.heal(derive().hp * .05 * h); audio.play('bell', { vol: .5 });
}
const ODUL = {
  async lutuf(O) { await kaide(O, 'Lütfu Al', '#ffd27a', 'lutuf'); await sec('Bir lütuf seç') }, async altin(O) { await kaide(O, 'Altını Al', '#ffdf5a', 'altin'); const n = Math.round((30 + S.run.act * 12 + R() * 20) * (1 + .3 * g.B('hazine'))); S.run.gold += n; audio.play('coin'); ui.toast('◈ ' + n, 'altın buldun'); ui.stats() },
  async koz(O) { await kaide(O, 'Közü Al', '#ff8a3a', 'koz'); g.koz(10 + S.run.act * 4); audio.play('flame'); ui.toast('KÖZ', 'Ölsen de seninle kalır') }, async can(O) { await kaide(O, 'Yüreği Al', '#ff5a6a', 'kan'); S.run.xhp += 20; g.heal(40); audio.play('heal'); ui.toast('YÜREK', 'En fazla can +20'); ui.stats() },
  async iksir(O) { await kaide(O, 'İksirleri Al', '#ff8a8a', 'pot'); S.run.pot = Math.min(5, S.run.pot + 2); audio.play('potion'); ui.toast('İKSİR', '+2'); ui.stats() },
};
const TAS = [['İ', 'Adımın ilk sesi, annemin kapıdan çağırışıydı.'], ['L', 'İkinci ses, kar yağarken dudaklarımdan çıkan buğuydu.'], ['G', 'Üçüncü ses, gırtlağımda kalan hıçkırıktı. Halkım donuyordu.'], ['A', 'Dördüncü ses, ateşe girerken attığım çığlıktı.'], ['R', 'Son ses... Kimse duymadı. Ateşin uğultusunda kayboldu. Duyan olursa, söylesin.']];
const ICERIK = {
  ...Object.fromEntries(Object.keys(ODUL).map(k => [k, async O => { await dovus(O, 2 + (R() < .35 + S.run.act * .15 ? 1 : 0)); await ODUL[k](O) }])),
  async elit(O) { await dovus(O, 2, .7, true); g.koz(5 + S.run.act * 2); await kaide(O, 'Lütfu Al', '#ff8a5a', 'lutuf'); await sec('Seçkinin Mirası', .5) },
  async ruh(O) { let k = 1; while (k < 12 && S.f['r' + k]) k++; if (S.f['r' + k]) return ICERIK.olay(O); const [x, z] = O.c; g.goal('Soluk bir ışık', x, z); await new Promise(r => soul('r' + k, x, z, { done: () => r() })); await g.until(() => !g.cine && !g.lockIn); g.mark = null; g.koz(6) },
  async ad(O) {
    const a = S.run.act, [x, z] = O.c; if (S.harf.includes(a)) return ICERIK.olay(O); g.world.mesh('gravestone', x, z - 1, { s: 1.9, c: 1 }); g.world.light(x, 1.5, z, '#b0a0ff', 16, 10); g.goal('Nöbetçileri taştan uzaklaştır', x, z); await dovus(O, 1, 1.2); g.goal('Taşı oku', x, z); await new Promise(r => g.on(x, z + .6, 'Ad Taşı', r, { r: 3, glow: '#b0a0ff' }));
    await cine(async () => { at('aras', x, z + 2.4, Math.PI); cam([x - 2.4, 2.2, z + 3.6], [x - 1.4, 2, z + 2.6], [x, 1.5, z - 1], null, 9, { f0: 38 }); audio.play('whisper'); await talk(`n: Taşta tek bir harf var. Parmaklarınla kazır gibi dokunuyorsun. Harf ısınıyor.\ngunluk: "${TAS[a][1]}"`, { cam: 0 }); fx.soul({ x, y: 2, z: z - .6 }, 50, '#b0a0ff'); audio.play('levelup'); await g.wait(1) }); S.harf.push(a); g.mark = null; ui.toast(TAS[a][0], `Ad Taşı · ${S.harf.length} / 5`); note(`Ad Taşı'nda "${TAS[a][0]}" harfini buldun.`); g.koz(12); save.put()
  },
  async olay(O) { const r = S.run; let i, G = 20; do i = R() * RASTGELE.length | 0; while (r.ev.includes('o' + i) && G--); r.ev.push('o' + i); ui.toast(RASTGELE[i][0]); await g.wait(.4); await RASTGELE[i][1](O) },
  async hikaye(O, D) { const h = HIKAYE[S.run.act].find(q => q[0] === D.id) || HIKAYE[S.run.act][0]; if (S.f['h_' + h[0]]) return ICERIK.olay(O); ui.toast(h[1]); await h[2](O); flag('h_' + h[0]); g.goal(null); save.put() },
  async dukkan(O) {
    const [x, z] = O.c, r = S.run, yg = S.f.yigit && S.f.yigit !== 'kov', k = yg ? .7 : 1, pr = n => Math.round(n * (1 + r.act * .12) * k); g.world.mesh('table_medium', x, z - .6, { s: .9, c: 1.1 }); g.world.mesh('box_stacked', x + 2.6, z - 1.4, { s: .8, c: .9 }); g.world.mesh('barrel_large', x - 2.4, z - 1.2, { s: .7, c: .6 }); g.world.light(x, 2.4, z, '#ffd080', 14, 10); g.put('koylu2', x, z - 1.9, { key: 'tuccar', look: 1 }); if (yg) { g.put('yigit', x + 1.5, z - 1.5, { look: 1 }); ui.bark('yigit', 'Sana yarı fiyat demiştim! ...Tamam, üçte iki. Ustam kızıyor.') } else ui.bark('tuccar', 'Ölüler alışveriş etmez. Sen ediyorsan umut var demektir.');
    D0(r, pr); let on = true; g.on(x, z + .6, 'Tezgâha Bak', async function f() { await ui.dukkan(r.mal, k); save.put() }, { r: 3.2, keep: true, glow: '#ffd27a' });
  },
  async dinlen(O) {
    const [x, z] = O.c; g.world.fire(x, .2, z, 1.2); g.world.mesh('bench', x - 2.6, z, { r: 1.57, c: .8 }); g.goal('Ateşin yanına otur', x, z); await new Promise(r => g.on(x, z + 1.2, 'Otur', r, { r: 3, glow: '#ffa050' })); g.mark = null; const es = S.es && !(S.es === 'sera' && S.f.sera) ? S.es : null, B = Object.keys(S.run.b).filter(k => S.run.b[k] < LT[k][2]);
    const c = await choose([['Gözlerini kapat', 'uyu', 'Canının %45\'i dolar'], ['Silahını ateşte döv', 'dov', B.length ? 'Sahip olduğun bir lütuf bir seviye artar' : 'Henüz lütfun yok', B.length ? null : 'Henüz lütfun yok'], es ? [WHO[es].n + ' ile konuş', 'konus', 'Bağ güçlenir · En fazla can +12'] : ['Ateşi dinle', 'dinle', 'Köz · En fazla can +8']], { q: 'Ateş çıtırdıyor. Dışarıda kış.' });
    if (c === 'uyu') { g.P.play('Sit_Floor_Down', { hold: true }); await fade(1, .7); g.heal(derive().hp * .45); audio.play('heal'); await g.wait(.6); g.P.free(); await fade(0, .7) } else if (c === 'dov') { const k = await ui.lutuf('Hangisini döveceksin?', () => B.sort(() => R() - .5).slice(0, 3), true); audio.play('clash1'); fx.sparks({ x, y: 1, z }, '#ffb050', 30); await give(k) } else if (c === 'dinle') { S.run.xhp += 8; g.heal(8); g.koz(8); mem('Ateş bir şey söylüyor. Bu sefer acı değil.') } else { S.run.xhp += 12; g.heal(12); await sohbet(es); bond(es, 1) }
  },
  async boss(O) { await hukum(O); },
};
function D0(r, pr) { if (r.mal) return; const L = pickL(S, .2 + .08 * oc('nadir'), 4); r.mal = [...L.map(k => ({ k, f: [55, 95, 160][LT[k][3]] })), { k: 'pot', f: 25 }, { k: 'can', f: 45 }, { k: 'yurek', f: 80 }].map(q => ({ ...q, f: pr(q.f) })) }
const SOH = { // yol arkadaşlarıyla ocak başı
  sera: [`sera: Küçükken yıldızları sayardık. Ateş söndü, duman dağıldı, ilk kez hepsini gördük.
sera: Bunu kimseye söyleyemedim. Herkes ağlıyordu. Ben gökyüzüne bakıyordum.
aras: Kaç taneydi?
sera: Uyuyakaldım.`, `sera: Korkuyor musun hiç?
aras: Ölmekten mi?
sera: Yok. Dönmekten.
n: Ateşe bakıyorsun. Sera cevabını almış gibi başını sallıyor.`, `sera: Bir gün kar durursa ne yapacaksın?
aras: Bilmem. Ekmek yaparım belki.
sera: Babam gibi yani.
sera: Kötü bir fırıncı olursun. Ama alırım.`, `sera: Sana bir şey itiraf edeceğim. O çorbayı ben yapmıyorum. Nene yapıyor.
aras: Biliyorum. Tuzu az.`],
  boran: [`boran: Karımın adı Gülsüm'dü. Kar yağınca kızardı, "demirini içeri al, hasta olacak" derdi.
boran: Demir hasta olur mu? Alırdım yine de.
boran: On yıldır alıyorum.`, `boran: Bu balta tam dört kişi gömdü. Dördünü de ben tanıyordum.
boran: O yüzden vururken adlarını söylüyorum. Duymuyor musun? Ben bağırıyorum sanıyorsundur.`, `boran: Sana kızgın değilim. Denedim, olmadı.
boran: Gülsüm olsa o da kızmazdı. Battaniye örerdi sana. Çirkin örerdi ha. Korkunç.`, `boran!c: Hadi bir türkü! ...Yok mu? Peki, ben söylerim, sen ağlarsın.`],
};
async function sohbet(id) { const k = 'soh' + id, n = S.talk[k] || 0; S.talk[k] = n + 1; await cine(async () => { look('aras', id); look(id, 'aras'); await talk(SOH[id][n % SOH[id].length]) }) }
// --- diyar sonu
async function diyarBitti() {
  const r = S.run, a = r.act; if (a === 4) return; S.act = Math.max(S.act, a + 1); if (!S.beat.includes(a)) S.beat.push(a); g.koz(20 + a * 10); save.put(); const [x, z] = g.O.c; await g.wait(.6); await ODULB(x, z); g.heal(derive().hp * .4);
  const c = await choose([['Yola devam et', 1, `${DIYAR[a + 1].n} · Lütufların seninle kalır`], ['Son Ocak\'a dön', 0, 'Sefer biter, közlerini harcarsın · Sonra doğrudan bu kapıdan girersin']], { q: 'Ardında bir diyar daha sustu.' }); g.lockIn = true; if (c) { r.act++; r.room = 0; r.mal = null; r.hp = g.P.hp; gir({ t: 'lutuf' }) } else { const o = ozet(); S.run = null; save.put(); await fade(1, .8); await ui.olum(o, true); koy() }
}
const ODULB = async () => { await kaide(g.O, 'Hükümdarın Közü', '#ffb040', 'lutuf'); await sec('Hükümdarın Mirası', .9) };
const ozet = () => { const r = S.run; return { act: DIYAR[r.act].n, room: r.room + 1, k: r.k, kz: r.kz, t: r.t, b: { ...r.b } } };
g.onDeath = async () => { const o = ozet(); S.run = null; S.runs++; save.put(); await nf(window.__fast ? 0 : 900); await fade(1, .8); await ui.olum(o); koy() };
// --- sefere çık / devam
export function sefer(act = 0) { S.runs++; newRun(act); S.run.sk = act * 2; hero(); return gir({ t: 'lutuf' }) }
export function devam() { hero(); if (S.run?.cur) { const D = S.run.cur; return gir(D) } return koy() }
// --- SON OCAK
export async function koy() {
  hero(); ui.clean(); ui.hud(false); gfx.fade = 1; S.run = null; save.put(); await nf(window.__fast ? 0 : 30); const kis = S.power > S.mercy + 3; setWorld(koyDef(S.beat.includes(3) && !kis ? 'safak' : kis ? 'kis' : 'gece'), koyKur); g.lv = 1; g.spawnPlayer(0, 3.6, Math.PI); g.P.hp = derive().hp; g.god = true; ui.yer(null);
  const K = [['sera', -3.4, 1.6, 1.2], ['orhun', 3.6, -5.4, 0], ['nene', -5.6, -3.4, .8], ['boran', 12.4, -1.6, -1]]; if (S.f.yigit && S.f.yigit !== 'kov') K.push(['yigit', 6.6, 3.6, -1]); for (const [id, x, z, yaw] of K) g.put(id, x, z, { yaw, look: 1 }); if (S.f.vesna === 'affet' || S.f.vesna === 'lena') g.put('vesna', -3.2, -7.2, { key: 'vesnak', yaw: Math.PI }); if (S.f.haldun && S.f.haldun !== 'oldur') g.put('haldun', -2.4, -10.4, { key: 'haldunk', yaw: 0 }); if (S.f.kopru === 'tut') { g.put('koylu3', 8, 1.6, { key: 'kd', look: 1 }); g.put('cocuk', 7, 1, { key: 'ck', look: 1 }) }
  g.mus = 'village'; await warm(); const gen = g.gen; audio.music('village', 2); audio.ambience('amb_fire', .3); ui.hud(true); fade(0, 1); const tags = () => ui.tag([...K.filter(k => KOY[k[0]] && sonraki(k[0])).map(([id, x, z]) => ({ x, y: g.world.height(x, z) + 2.6, z, h: '<em>!</em>', c: 'un' })), { x: 0, y: g.world.height(0, 0) + 2.7, z: 0, h: '<b>Son Ocak</b><small>Köz ile güçlen</small>', c: 'kp s' }, { x: 4.6, y: g.world.height(4.6, -7.6) + 2.5, z: -7.6, h: '<b>Yemin Taşı</b><small>Kahraman değiştir</small>', c: 'kp s' }, { x: 0, y: g.world.height(0, -12.5) + 4.2, z: -12.5, h: '<b>Yola Çık</b>', c: 'kp s' }]); tags();
  ui.obj('Hazır olunca kuzeydeki kapıdan yola çık');
  const BOS = { sera: ['Çorba sıcak. Git gel.', 'Dağa bakma öyle. O sana bakmıyor.', 'Bu sefer botlarını bağla.'], boran: ['Ocak hazır!', 'Köz getirdin mi köz?', 'Örs senin kadar inatçı.'], orhun: ['Yemin seni dinliyor.', 'Yazdığım her kelimeyi geri almak isterdim.'], nene: ['Rüzgâr değişti yavrum.', 'Kokun bugün daha hafif.'], yigit: ['Ablam iyileşti! Bugün kar topu yaptı!', 'Kürek hâlâ bende.'] };
  for (const [id, x, z] of K) g.on(x, z, WHO[id].n, async () => {
    const l = KOY[id] && sonraki(id); if (l) { S.talk[id + l[0]] = 1; await cine(async () => { look('aras', id); look(id, 'aras'); await talk(typeof l[2] === 'function' ? l[2]() : l[2]) }); if (id !== 'orhun' && id !== 'nene') bond(id, l[0] === 'yigitO' || l[0] === 'zindanS' ? -1 : 1); save.put(); tags(); return }
    if (id === 'sera' && !S.f.sera || id === 'boran' && S.beat.includes(0)) { const on = S.es === id, c = await choose(on ? [['"Bu sefer burada kal."', 0], ['"Yanımda yürü."', 1]] : [['"Benimle gel."', 1, id === 'sera' ? 'Arbaletiyle uzaktan vurur' : 'Baltasıyla ön safta durur'], ['"Sonra görüşürüz."', 2]], { q: WHO[id].n + (on ? ' yanında yürüyor.' : ' seni bekliyor.') }); if (c === 1) { S.es = id; ui.bark(id, id === 'sera' ? 'Sonunda. Arbaleti dün akşam yağladım, tesadüfen.' : 'Ha şöyle! Dedemin işini bitirelim!'); mem(WHO[id].n + ' sana katıldı') } else if (c === 0) { S.es = null; ui.bark(id, 'Peki. Ama geri dön.') } save.put(); return } ui.bark(id, pk(BOS[id]))
  }, { r: 2.5, keep: true });
  g.on(0, 0, 'Ocağı Harla', () => ui.ocak(() => { const d = derive(); g.P.hp = d.hp; ui.stats(); fx.burst({ x: 0, y: 1.2, z: 0 }, '#ff8a30', .8); fx.embers({ x: 0, y: 1, z: 0 }, 50, 1.5); save.put() }), { r: 3, keep: true }); g.on(4.6, -7.6, 'Yemin Taşı', async () => { await fade(1, .4); const c = await sinifSec(true); if (c) { S.cls = c; save.put() } koy() }, { r: 2.8, keep: true });
  g.on(0, -12.5, 'Yola Çık', async () => { let a = 0; if (S.act > 0) { const n = Math.min(4, S.act), L = []; for (let i = n; i >= 0; i--)L.push([DIYAR[i].n, i, i ? `${i * 2} ek lütufla başlarsın` : 'Baştan, bütün yol']); L.push(['Biraz daha kal', -1]); a = await choose(L, { q: 'Kapının ardında kış bekliyor.' }) } if (a < 0) return; g.god = false; g.lockIn = true; audio.play('gate'); await g.walk(g.P, 0, -16, { sp: 3.4 }); await fade(1, .7); sefer(a) }, { r: 3, keep: true });
  if (S.f.vesna === 'affet' || S.f.vesna === 'lena') g.on(-3.2, -7.2, 'Vesna', () => ui.bark('vesna', pk(['Ona her gün bir şey anlatıyorum. Bugün kardan adamı anlattım.', 'Şarkıyı artık yaşayanlara söylüyorum.'])), { r: 2.2, keep: true }); if (S.f.haldun && S.f.haldun !== 'oldur') g.on(-2.4, -10.4, 'Haldun', () => ui.bark('haldun', pk(['Kapı nöbetini ben alıyorum. Sen git.', 'Üşüyorum. On yıldır ilk kez. Güzel bir şeymiş.'])), { r: 2.2, keep: true });
  if (!S.seen.koy) { S.seen.koy = 1; await g.wait(.8); if (gen === g.gen) await cine(async () => { S.talk.serailk = 1; cam([9, 7, 12], [3, 3.4, 7], [0, 1.4, 0], [-1.5, 1.2, 1], 6, { f0: 44 }); await g.wait(3.2); look('aras', 'sera'); look('sera', 'aras'); await talk(KOY.sera[0][2]); cam([3, 2.4, 4], [2, 2, 3.4], [0, .8, 0], null, 6, { f0: 40 }); await talk('n: Ocağın közleri sana tanıdık geliyor. Topladığın her köz burada güce dönüşür ve ölsen de seninle kalır.', { cam: 0 }); bond('sera', 1); tags() }); save.put() }
}
// --- kahraman seçimi: dönen kaide üstünde altı yeminli
export async function sinifSec(geri) {
  ui.clean(); ui.hud(false); gfx.fade = 1; const W = oda(3, 'bos', 5, 1); W.def = { ...W.def, sun: { c: '#ffe2c0', i: 3.1, d: [-.5, .75, .7] }, grade: { sh: '#e4e8ff', hi: '#fff2e0', sat: 1.05, con: .3, vig: .6, bloom: .8, ex: 1.25 }, hemi: ['#a8b0d0', '#3a3038', 1.7], camD: 15 }; setWorld(W.def, w => { W.build(w); const [x, z] = W.c; w.fire(x - 4.4, .3, z - 3.4, .8, undefined, 9); w.fire(x + 2.6, .3, z - 4, .8, undefined, 9); w.light(x - 1.5, 3, z + 3.5, '#fff0e0', 13, 11); w.light(x + 2.4, 2.4, z - 1.6, '#7ab0ff', 13, 8) }); const [X, Z] = W.c; g.cine = { cam: null, near: 1 }; let A = null, cur = S.cls, spin = .25; const V = (x, y, z) => [X + x, y, Z + z]; const pz = k => { A?.remove(); A = g.npcs.sec = new Actor(k, { l: SINIFLAR[k].l }); A.add(g.world.scene); A.pos.set(X, 0, Z); A.nofloor = 1; A.yaw = spin; A.base('Idle_Combat'); const q = SINIFLAR[k]; A.play(q.combo[0].p ? 'Cheer' : q.combo.at(-1).a, { speed: 1 }); fx.ring({ x: X, y: 0, z: Z }, 3, q.ac, .6); fx.embers({ x: X, y: .8, z: Z }, 26, .8, q.ac); audio.play('equip') }; pz(cur); cam(V(.9, 1.75, 5.4), null, V(.9, 1.12, 0), null, 1, { f0: 36, hand: .012, dof: .5, foc: A }); await warm(); audio.music('hero', 1.5); fade(0, .6);
  const r = await ui.sinif(SINIFLAR, cur, k => { cur = k; pz(k); g.cine.cam.foc = A }, d => { spin += d; A.yaw = spin }, geri); if (r) { const c = SINIFLAR[r].combo.at(-1); A.play(c.p ? 'Cheer' : 'Taunt', { speed: 1 }); audio.play('ult', { vol: .6 }); fx.burst(A.chest(), SINIFLAR[r].ac, 1); await g.wait(.9) } g.skip = false; await fade(1, .6); g.cine = null; return r;
}
export async function yeniOyun() { const c = await sinifSec(); S.cls = c || 'savasci'; S.f = {}; hero(); save.put(); await onsoz(); sefer(0) }
