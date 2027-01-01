// Önsöz, hükümdar sahneleri, ejderha ve beş son
import * as THREE from 'three'; import { gfx, fx, C } from './gfx.js'; import { audio } from './audio.js'; import { g } from './game.js'; import { ui } from './ui.js'; import { S, save, flag, note, mercy, power, bond, derive } from './state.js'; import { Actor, SINIF } from './actor.js'; import { SINIFLAR } from './sinif.js'; import { bosses } from './bosses.js'; import { Dragon } from './dragon.js';
import { cine, talk, say, choose, cam, hold, at, look, fade, mem, endCine, soul } from './dir.js'; import { WHO } from './who.js'; import { oda, koyDef, koyKur } from './oda.js'; import { give, sec } from './olay.js'; import { setWorld, warm } from './kosu.js';
const V = THREE.Vector3, R = Math.random; const D = () => SINIFLAR[S.cls]; const yem = () => Object.keys(SINIF).filter(k => k !== S.cls);
// --- ÖNSÖZ: ateşin söndüğü gece
export async function onsoz() {
  ui.clean(); ui.hud(false); gfx.fade = 1; const O = oda(3, 'boss', 21, 1); let F; setWorld(O.def, w => { const [x, z] = O.c; w.put('rubble_half', x, z - 4.6, { s: .6 }); F = w.fire(x, .4, z - 3, 3.2, undefined, 30); for (const s of [1, -1]) { w.put('banner_red', x + s * 6, 4.7, { y: 1 }); w.fire(x + s * 8, .2, z + 4, .8) } }); const [X, Z] = O.c, q = (x, y, z) => [X + x, y, Z + z]; g.spawnPlayer(X, Z + .6, Math.PI); g.god = true; g.cine = { cam: null, near: 1 }; ui.letter(true); g.P.base('Idle');
  const Y = yem(); Y.forEach((k, i) => { const q = SINIFLAR[k]; WHO['y' + i] = { n: q.n, c: q.ac, ...q.who, pic: k }; const a = [-2.3, -1.55, -.85, .95, 1.6][i]; g.put(k, X + Math.sin(a) * 4.7, Z - 3 + Math.cos(a) * 4.1, { key: 'y' + i, yaw: Math.PI, solid: false }) }); for (let i = 0; i < 5; i++) { const a = g.npcs['y' + i]; a.face(X, Z - 3, 1) } g.put('demir', X, Z + 9, { yaw: Math.PI, solid: false }); await warm(); audio.music('legend', 2); audio.ambience('amb_fire', .5); fade(0, 2.2);
  cam(q(7, 7.5, 9), q(3, 3.6, 4), q(0, 1.4, -3), null, 13, { f0: 46, f1: 38 }); await talk(`n: Diyarın kalbinde bir ateş yanardı. Adına Ebedî dediler. Sönerse kış hiç bitmezdi.
n: Altı yeminli korurdu onu. Yedincisi kapıda beklerdi.`, { cam: 0 });
  cam(q(-4.5, 1.2, 1.5), q(-2, 1.3, 1), q(1, 1.4, -1), null, 9, { f0: 34 }); await talk(`n: O gece biri, ateşi ilk kez gerçekten dinledi.`, { cam: 0 });
  await talk(`aras: Susun. Dinleyin.
y0: Odun çıtırtısı bu.
aras: Odun değil.`); fx.flash('#8fd8ff', .25, .6); audio.play('whisper'); const G = []; for (let i = 0; i < 7; i++) { const a = new Actor('ashguard', { ghost: true, gc: '#7fd8ff', gk: 1.1, r: null, l: null }); a.add(g.world.scene); const w = i / 7 * 6.28; a.pos.set(X + Math.sin(w) * 1.3, .4, Z - 3 + Math.cos(w) * 1.3); a.yaw = w; a.play('Hit_B', { speed: .25, loop: true }); G.push(a); g.ghosts.push(a) }
  cam(q(1.7, 1.2, 3.8), q(1.2, 2.4, 2.4), q(0, 1.6, -3), q(0, 2.8, -3), 6, { f0: 44 }); audio.play('dragonroar', { vol: .35, rate: .6 }); await talk(`n: Alevlerin içinde yüzler vardı. Gömdüklerini sandıkları her muhafız. Yanıyorlardı. Yıllardır.`, { cam: 0 });
  await talk(`y1: Bu... bu Cemal. Cenazesinde ağlamıştım.
aras: Ateş bizi yiyor. Önce ölülerimizi. Yakında dirilerimizi.
y2: Söndürürsek kış gelir.
aras: Söndürmezsek bahar hiç gelmemiş olur. Sadece yakıt oluruz.
n: Altısı birbirine baktı. Kimse hayır demedi.`);
  g.P.play('Spellcast_Raise', { speed: .7, hold: true }); for (let i = 0; i < 5; i++)g.npcs['y' + i].play('Spellcast_Raise', { speed: .65 + R() * .1, hold: true }); audio.play('riser'); cam(q(0, 8, 5), q(0, 5, 3), q(0, .6, -3), null, 5, { f0: 50, f1: 40 }); for (let i = 0; i < 26; i++) { await g.wait(.1); g.world.fm?.scale(F.i, 3.2 * (1 - i / 26)); fx.soul({ x: X + (R() - .5) * 2, y: 1 + R(), z: Z - 3 }, 5) } g.world.setFire(F, false); audio.play('freeze'); audio.play('boomfar'); audio.music(null, .6); gfx.desat = .55; fx.ring({ x: X, y: .1, z: Z - 3 }, 11, '#a0d8ff', 1.2); fx.flash('#c0e8ff', .5, 1); G.forEach(a => a.remove()); g.ghosts = []; await g.wait(1.4);
  ['y0', 'y1', 'y2', 'y3', 'y4'].forEach(k => g.npcs[k].free()); g.P.free(); const d = g.npcs.demir; audio.play('gate'); g.walk(d, X, Z + 2.8, { sp: 3.4 }); cam(q(2.4, 1.5, -1.4), q(2, 1.5, -.8), d, null, 5, { f0: 34 }); await g.wait(2); look('aras', d); audio.music('lament', 2); await talk(`demir: Ne yaptınız?
demir: Şehirde ışıklar söndü. Hepsi. Bir anda. ...Ne yaptınız?
aras: Demir. Sana söyleyecektim.
demir: Söylemedin.
aras: Kapıda duruyordun. Seni bu yükten uzak tutmak istedim.
demir: Annem dışarıda. Kar başladı.
demir: Kardeşim... benim karşımda kılıç bırakmanı istiyorum.
aras: Ateşi yeniden yakarsan hepsi boşuna olur.
demir: Yakmazsam herkes ölür.`);
  cam(q(1.6, 1.2, 4.6), q(1.1, 1.3, 3.9), q(0, 1.5, 1), null, 3, { f0: 32 }); d.play('2H_Melee_Attack_Chop', { speed: .55 }); audio.play('unsheathe'); await g.wait(1); audio.play('sting'); audio.play('heavy1'); fx.shake(.8); fx.flash('#ff2a10', .8, .5); g.P.play('Death_A', { hold: true, speed: .7 }); g.slow = 1; await g.wait(1.5); await talk(`demir: Affet beni. Affet beni. Affet beni.`, { cam: 0 }); await fade(1, 1.4); ui.sub(null); ui.letter(false); g.cine = null; g.skip = false; gfx.desat = 0; audio.music(null, 1);
  // mezardan kalkış
  const M = oda(0, 'bos', 3, 1); setWorld({ ...M.def }, w => { M.build(w); w.put('grave_A_destroyed', 0, -1.4, { s: 1.3 }); w.put('gravestone', 0, -3, { s: 1.5 }); w.put('lantern_standing', 1.8, -2.6, { s: 1 }); w.light(1.8, 1.4, -2.3, '#ffb060', 10, 9, true) }); g.spawnPlayer(0, -.6, 0); g.god = true; g.cine = { cam: null, near: 1 }; ui.letter(true); g.P.base('Lie_Idle', 0); const y = g.world.height(0, -1); await warm(); cam([2.6, 5.4, 3.4], [1.5, 2.4, 2.6], [0, .4, -.8], null, 8, { f0: 42 }); audio.ambience('amb_wind', .5); fade(0, 2.5); audio.music('title', 3); ui.slide('ON YIL SONRA'); await g.wait(3); ui.slide(null); await talk(`n: Yeminin son satırını kimse okumaz. "Ölüm bizi çözmez."
n: Kral yeniden yakmıştı ateşi. Kar yine de durmadı. Ve bir gece, toprağın altında, altı kalpten biri attı.`, { cam: 0 }); g.P.play('Lie_StandUp', { speed: .75 }); fx.smoke(g.P.pos, '#4a423a', 14, 1.6); audio.play('crumble', { vol: .6 }); fx.embers(g.P.chest(), 40, .8); audio.play('flame'); cam([-2.2, .7, 2.4], [-1.6, 1.3, 2], g.P, null, 6, { f0: 36 }); await g.wait(2.4); await talk(`aras: ...Kış. Hâlâ kış.
n: Göğsünde bir köz yanıyordu. Dağın tepesindeki o ateş de bunu hissetti. Ve acıktı.`); await fade(1, 1); endCine(); g.god = false;
}
// --- HÜKÜMDARLAR
const K = [['kemik', 1250, 19], ['vesna', 1150, 19], ['haldun', 1350, 20], ['demir', 1500, 20]];
export async function hukum(O) {
  const a = S.run.act; if (a === 4) return final(O); const [X, Z] = O.c, eski = S.beat.includes(a), [id, hp, dmg] = K[a]; const P = g.P; g.lv = [1, 2.4, 3.8, 5.2][a] * (eski ? 1.12 : 1); const b = bosses.spawn(id, X, Z - 3, { yaw: 0, k: { hp, dmg } }); b.fr = true; await g.wait(.7);
  const yer = () => { at('aras', X, Z + 3.4, Math.PI); g.allies.forEach((q, i) => { q.pos.x = X + 2 + i; q.pos.z = Z + 4.4 }) };
  if (eski) { await cine(async () => { yer(); cam([X - 2.5, 1.2, Z + 1.5], [X - 2, 2.2, Z + 1.8], b, null, 4, { f0: 40 }); b.play('Taunt', { speed: 1 }); await talk({ kemik: 'n: Kemikler yeniden toplanmış. Ateş hiçbir şeyi boşa harcamıyor.', vesna: 'n: Vesna değil bu. Ateşin ondan hatırladığı şey.', haldun: 'n: Öfkesi bedeninden uzun yaşamış. Bir hatıra, kılıcını çekiyor.', demir: 'n: Ateş onun yüzünü giymiş. Yüzü ağlamıyor ama.' }[id], { cam: 0 }) }); b.fr = false; await dovusB(id, b); if (!b.dead) g.kill(b); return }
  await cine(() => SAHNE[id][0](b, X, Z, yer)); b.fr = false; await dovusB(id, b); await g.wait(.8); await cine(() => SAHNE[id][1](b, X, Z, yer)); save.put();
}
const dovusB = async (id, b) => { await bosses[id](b); g.lockMus = false; audio.music(null, 1) };
const yat = b => { b.play('Death_A', { hold: true }); b.keep = false; g.wait(1).then(() => g.kill(b)) }; const git = (b, X, Z) => { b.ai = false; b.free(); g.wait(.2).then(() => g.walk(b, X, Z - 8, { sp: 2.4 }).then(() => { b.remove(); b.gone = true; b.dead = true })) };
const SAHNE = {
  kemik: [async (b, X, Z, yer) => { yer(); cam([X + 3.4, .7, Z + 2], [X + 2.6, 1.4, Z + 2.4], b, null, 6, { f0: 44 }); audio.play('bones1'); await talk(`n: Mezarlığın en eski bekçisi. Boynunda altı mühür asılı. Altı yeminlinin mührü.
kemik: YAT. GERİ.
kemik: SENİ BEN GÖMDÜM. ÇİÇEK GETİRDİLER. YATMADIN.`, { cam: 0 }); b.play('Taunt_Longer', { speed: 1 }); audio.play('bossroar'); fx.shake(.8); cam([X - 1, 1, Z + 5.4], [X - .6, 1.6, Z + 4.4], b, null, 3, { f0: 50 }); await talk(`aras: Uykum kaçtı.`) },
  async (b, X, Z) => { at('aras', X, Z + 1.6, Math.PI); cam([X + 2.4, 1.3, Z + 3.4], [X + 1.4, 1.1, Z + 2.8], [X, .7, Z], null, 8, { f0: 36 }); await talk(`n: Kemikler dağılırken mühürler yere düşüyor. Birinin arkasına tırnakla bir şey kazınmış:
gunluk: "Kalkarlarsa bana haber ver. Özür dileyeceğim. — D."
aras: On yıldır nöbet tutturmuş bana. Kaçmayayım diye değil. Kaçırmasın diye.`, { cam: 0 }); const c = await choose([['Mühürleri topla, yerlerine götür', 'topla', 'Merhamet · Altı kardeşin mezarı tamamlanır'], ['Mühürleri erit, silahına kat', 'erit', 'Güç · Keskin Yemin kazan'], ['Notu al', 'not', 'Demir ile bağ']], { q: 'Avucunda altı soğuk demir.' }); flag('muhur', c); if (c === 'topla') { mercy(1); note('Altı yeminlinin mührünü mezarlarına götürdün.') } else if (c === 'erit') { power(1); await give('keskin'); note('Kardeşlerinin mühürlerini silahına kattın.') } else { bond('demir', 1); note('Demir\'in on yıllık notunu cebine koydun.') } }],
  vesna: [async (b, X, Z, yer) => { yer(); audio.music('lament', 2); cam([X - 3, 1.6, Z + .5], [X - 2.2, 1.6, Z + .2], b, null, 8, { f0: 34 }); b.base('Spellcasting'); await talk(`vesna: Şşş. Uyuyorlar.
vesna: Uyu yavrum, ateş uyanık... Kapımızda altı yemin...
aras: O ninniyi biliyorum.
vesna: Herkes bilir. Altı yeminli bizi korurdu ninnide.
vesna: Sonra bir gece ateşi söndürdüler. Lena yedi yaşındaydı. Elleri buz gibiydi. Nefesimle ısıttım. Nefesim yetmedi.`); look('aras', b); const L = [['"O ateşi ben söndürdüm."', 'itiraf', 'Gerçek'], ['"Ölüler dinlenmeli Vesna. Bırak onları."', 'birak']]; if (S.f.bebek === 'al') L.unshift(['Bez bebeği göster', 'bebek', 'Lena\'nın bebeği']); const c = await choose(L, { q: 'Ağıtçı başını kaldırıyor.' }); flag('vesnaSoz', c); if (c === 'bebek') { await talk(`n: Ağıtçının elleri titriyor. Mahzenin yarısı onunla birlikte titriyor.
vesna!h: Bunu... Düğmesini ben dikmiştim. Kalan gözünü.
vesna: Ver onu. Hayır, yaklaşma! YAKLAŞMA!`); b.hp *= .68 } else if (c === 'itiraf') { await talk(`vesna: ...Sen.
vesna: On yıldır o yüzü arıyorum. Öldürmek için değil. Sormak için.
vesna: Sordum say. Cevabını da duydum say. Şimdi öl.`) } else await talk(`vesna: Dinlenmek mi? O daha yedi yaşında. Yorulacak ne yaptı ki?`); b.play('Taunt', { speed: 1 }); audio.play('darkcast'); fx.soul(b.chest(), 50, '#59ff8a'); await g.wait(.8) },
  async (b, X, Z) => { at('aras', b.pos.x, b.pos.z + 2.4, Math.PI); look('aras', b); b.face(g.P.pos.x, g.P.pos.z, 1); b.play('Sit_Floor_Down', { hold: true }); audio.music('lament', 1.5); await talk(`vesna: Ninninin sonunu unuttum. On yıldır söylüyorum, hep aynı yerde takılıyorum.
vesna: Yap hadi. Ne yapacaksan.`, { as: undefined }); const L = [['Acısına son ver', 'oldur', 'Kadın ölür, ağıt susar · Güç'], ['"Kalk. Köyde bir mezar yeri var. Ona layık bir yer."', 'affet', 'Merhamet · Köye gider']]; if (S.f.bebek === 'al') L.unshift(['Bebeği ver, ninnyi sen bitir'.replace('ninnyi', 'ninniyi'), 'lena', 'Gerçek veda']); const c = await choose(L, { q: 'Vesna diz çökmüş.' }); flag('vesna', c);
    if (c === 'lena') { mercy(2); const x = b.pos.x + 1.4, z = b.pos.z + .6; const l = g.put('cocuk2', x, z, { key: 'lena', ghost: true, gc: '#a0ffd0', gk: 1.2, solid: false }); l.face(b.pos.x, b.pos.z, 1); fx.soul(l.chest(), 50, '#a0ffd0'); audio.play('heal'); await talk(`aras: "Uyu yavrum, kar ağır yağar... Yedincisi kapıda bekler."
lena: "Sabah olur, kar da yorulur. Annem beni öper, gider."
vesna: ...Gider. Evet. Böyleydi. Ben gidiyormuşum sonunda.
lena: Ellerim sıcak anne. Bak.
vesna: Sıcak. Sıcacık.`); for (let i = 0; i < 20; i++) { await g.wait(.06); l.nofloor = true; l.pos.y += .07; fx.soul(l.chest(), 3, '#a0ffd0') } g.gone('lena'); note('Vesna\'ya ninninin sonunu hatırlattın. Lena uyudu.'); mem('Mahzen ilk kez sessiz. Güzel bir sessizlik.'); git(b, X, Z) } else if (c === 'affet') { mercy(1); await talk(`vesna: Beni sen mi affediyorsun? Yoksa ben mi seni?
aras: Bilmiyorum. İkimiz de üşüyoruz ama.`); note('Vesna\'yı bağışladın.'); git(b, X, Z) } else { power(1); audio.play('sting'); g.P.play('1H_Melee_Attack_Stab', { speed: .8 }); await g.wait(.5); yat(b); await talk(`vesna: Lena... Annen geliyor...`, { cam: 0 }); note('Vesna\'yı öldürdün.'); mem('Ağıt sustu. Kimse yerine bir şey söylemedi.') } }],
  haldun: [async (b, X, Z, yer) => { yer(); cam([X + 2.6, 1.2, Z - .4], [X + 1.9, 1.5, Z], b, null, 7, { f0: 34 }); await talk(`haldun: Adımların değişmemiş. Hâlâ sol ayağını sürüyorsun.
aras: Haldun. Sen de mi kalktın?
haldun: Kalkmadım. Hiç yatmadım.
haldun: Ateşi söndürdün, sonra öldün. Ne kolay. Naip yeniden yaktı. On iki gönüllü istedi. On iki kişi verdim ona. Adlarını ben okudum.
haldun: Ben on üçüncüydüm. Ateş beni yarım bıraktı. Tadım kötüymüş.`); const L = [['"Haklısın. Kaçtım. Özür dilerim."', 'ozur', 'Merhamet'], ['"Onları ateşe veren sendin Haldun."', 'suc', 'Öfkesi artar · Güç']]; if (S.freed >= 3) L.unshift(['"Elvan denizi görmek istiyordu. Onu çözdüm."', 'deniz', 'Özgür ruhların tanıklığı']); const c = await choose(L, { q: 'Yanık yüzbaşı kılıcını sürüyor.' }); flag('haldunSoz', c); if (c === 'deniz') { b.hp *= .72; await talk(`haldun!h: Elvan'ın adını nereden...
haldun: ...Çözdün mü gerçekten? Üşümüyor mu artık?
haldun: Kollarım hâlâ sana vurmak istiyor. Kusura bakma. On yıllık alışkanlık.`) } else if (c === 'ozur') { mercy(1); await talk(`haldun: Özür. Koca bir bölük bu kelimeye sığar mı sence?`) } else { power(1); b.k.dmg *= 1.15; await talk(`haldun: BİLİYORUM! Her gece biliyorum!`) } b.play('Taunt', { speed: 1 }); audio.play('flame2'); await g.wait(.7) },
  async (b, X, Z) => { at('aras', b.pos.x, b.pos.z + 2.4, Math.PI); look('aras', b); b.face(g.P.pos.x, g.P.pos.z, 1); audio.music('story', 2); await talk(`haldun: Kolum... kalkmıyor. İyi. İyi.
haldun: Kadere bak. Beni de sen söndürüyorsun.`); const L = [['"Nöbetin bitti asker."', 'oldur', 'Huzur içinde ölür'], ['"Köyün bir kapısı var. Kimse beklemiyor."', 'affet', 'Merhamet · Köyde nöbet tutar'], ['Kalan ateşini söküp al', 'ates', 'Güç · Efsane lütuf ihtimali']]; const c = await choose(L, { q: 'Yüzbaşı Haldun, on iki adamın komutanı.' }); flag('haldun', c === 'affet' ? 'affet' : 'oldur'); if (c === 'affet') { mercy(2); await talk(`haldun: Kapı mı? Kaç metre?
aras: Dar. Bir kişilik.
haldun: Bir kişi yeter. Bir kişi hep yetti zaten.`); note('Haldun\'a yeni bir nöbet verdin.'); git(b, X, Z) } else if (c === 'ates') { power(2); S.burned++; flag('haldunAtes'); fx.burst(b.chest(), '#ff5a20', 1.2); audio.play('flame2'); yat(b); await g.wait(1.2); await sec('Yanık Yüzbaşının Közü', 1); note('Haldun\'un içindeki ateşi söküp aldın.') } else { mercy(1); b.play('Cheer', { speed: .4, hold: true }); await talk(`haldun: Emredersin.
n: Selam duruşunda söndü. Külü bir süre ayakta kaldı.`); yat(b); note('Haldun\'un nöbetini bitirdin.') } }],
  demir: [async (b, X, Z, yer) => { yer(); audio.music('temple', 2); b.yaw = Math.PI; cam([X + 2.6, 1.5, Z + .2], [X + 1.9, 1.7, Z - .6], b, null, 8, { f0: 38 }); await talk(`demir: Çayı iki kişilik koydum. Her akşam koyuyorum.`, { cam: 0 }); b.face(g.P.pos.x, g.P.pos.z, 1); await talk(`demir: Geldin.
aras: Yedinci yemin hep kapıda kalır, değil mi?
demir: Kimse bana içeri gel demedi.`); if (S.f.mezar === 'al') await talk(`n: Gözü göğsündeki güle takılıyor.
demir!h: Onu... onu takmışsın.
aras: Solmuyor.
demir: Her sabah sıcak suyla sulardım. Aptalca biliyorum.`); if (S.f.mektup === 'al') await talk(`aras: "Kardeşim. Bugün mezarına gittim. Yine cevap vermedin."
demir: Dur.
aras: Cevap vermeye geldim.`); else if (S.f.mektup === 'yak') await talk(`demir: Çalışma odamdan duman kokusu geldi. Mektuplar mıydı? ...Önemli değil. Hepsini ezbere biliyorum.`); if (S.f.zindan === 'coz') await talk(`demir: Bu gece üç kişi kaçmış. Ateş aç kaldı. Birazdan seçmem gerekecek. Hep ben seçiyorum.`);
    const c = await choose([['"Annen ne oldu Demir?"', 'anne', 'Bağ'], ['"Ateşe kaç kişi verdin?"', 'kac', 'Hesap'], ['"Bu sefer kapıda ben duracağım. Sen çekil."', 'cekil', 'Güç']], { q: 'Naip kılıcının kabzasını okşuyor.' }); flag('demirSoz', c); if (c === 'anne') { bond('demir', 1); await talk(`demir: O gece dondu. Pencerenin önünde. Beni bekliyordu.
demir: Sana kızamadım. Denedim. Ateşe kızdım, kara kızdım. Sonra ateşi yaktım, çünkü başka annem yoktu ama herkesin annesi vardı.`) } else if (c === 'kac') await talk(`demir: Üç bin altı yüz kırk bir.
demir: Saymasam kolay olurdu. O yüzden sayıyorum.`); else { power(1); await talk(`demir: Çekileyim de ateş sönsün. Sonra yine ölüler, yine kar. Hayır. Bu sefer hayır.`) } await talk(`demir: Seni ikinci kez öldürmeyeceğim diye yemin etmiştim. Görüyor musun? Hiçbir yemini tutamıyorum.`); b.play('Taunt', { speed: .9 }); audio.play('unsheathe'); await g.wait(.8) },
  async (b, X, Z) => { at('aras', b.pos.x, b.pos.z + 2.4, Math.PI); look('aras', b); b.face(g.P.pos.x, g.P.pos.z, 1); audio.music('reveal', 2); await talk(`demir: Yoruldum. Çok yoruldum.
demir: O gece sırtın bana dönüktü. Vurmadan önce bir an durdum. Dönsen vurmazdım. Dönmedin.
aras: Sen olduğunu biliyordum. O yüzden dönmedim.`); const lk = S.bond.demir < 1 ? 'Aranızda yeterince bağ kalmadı' : null, c = await choose([['Elini uzat: "İçeri gel Demir."', 'affet', 'Son savaşta yanında olur', lk], ['"Affet" demesine izin verme. Bitir.', 'oldur', 'Kardeşin ölür · Güç'], ['"Kendi hesabını kendin ver."', 'birak', 'Merhamet · Yazgısını o seçer']], { q: 'Kılıcı yerde. Elleri boş.' }); flag('demir', c);
    if (c === 'affet') { mercy(2); bond('demir', 2); await talk(`n: Uzun bir an. Sonra naip, yıllardır ilk kez, eşikten içeri adım atıyor.
demir: Dağın içindeki şey... adı yok sanıyorduk. Var. Yalnız unutmuş.
demir: Onunla tek başına konuşma. Bu sefer kapıda beklemeyeceğim.`); note('Demir\'i bağışladın. Yedinci yemin içeri girdi.'); git(b, X, Z) } else if (c === 'oldur') { power(2); g.P.play('1H_Melee_Attack_Chop', { speed: .7 }); await g.wait(.6); audio.play('sting'); fx.flash('#ff2a10', .5, .5); yat(b); await talk(`demir: Ödeştik mi...
n: Ödeşmediniz. Böyle şeyler ödenmiyor.`, { cam: 0 }); note('Kardeşin Demir\'i öldürdün.') } else { mercy(1); await talk(`demir: Hesap... Evet.
n: Tacını çıkarıp yere koydu. Zindan anahtarlarını aldı. Kapılar tek tek açılırken sesi uzaklaştı.`); note('Demir\'i kendi vicdanına bıraktın.'); git(b, X, Z) } }],
};
// --- EBEDÎ ATEŞ
export async function final(O) {
  const P = g.P, dr = g.dragon = new Dragon(g.world.scene); dr.hp = dr.max = 4600 * [.8, 1, 1.25][S.diff] * (1 + .25 * S.cycle); dr.dmg = 34 * (1 + .1 * S.act); const gen = g.gen; WHO.sonmez.n = 'Sönmez'; await g.wait(.5);
  await cine(async () => {
    audio.music('final', 2); at('aras', 0, 7, Math.PI); g.allies.forEach((a, i) => { a.pos.x = 2 + i * 1.5; a.pos.z = 8 }); cam([-3, 1, 10.5], [-1.6, 1.4, 9.6], [0, 2.4, -6], null, 5, { f0: 46 }); await talk(`n: Dağın içi boştu. Ateşin olması gereken yerde bir göz açıldı.`, { cam: 0 }); audio.play('dragongrowl'); fx.shake(.8); cam([0, 1.6, 11], [0, 2.4, 9.5], [0, 2, -12], [0, 11, -12], 5, { f0: 56 }); for (let i = 0; i < 50; i++) { dr.rise = Math.min(1, dr.rise + .02); if (i % 8 === 0) { fx.shake(.35); audio.play('crumble', { vol: .5 }) } await g.wait(.05) } dr.rise = 1; dr.look.set(0, 2, 7); dr.T.set(0, 9, -9); dr.jt = 1; audio.play('dragonroar', { vol: 1.2 }); fx.shake(1); fx.flash('#ff8040', .4, .8); cam([5, 2, 6], [6.5, 2.4, 5], [0, 9, -8], null, 5, { f0: 54 }); await g.wait(1.6); dr.jt = .2;
    await talk(`sonmez: BİR YEMİNLİ DAHA. SICAK. TAZE.
aras: Sen bir kraldın.
sonmez: KRAL. KRAL NE. BEN AÇIM.
sonmez: BANA GELDİLER. HEP GELDİLER. ANNELER ÇOCUKLARINI GETİRDİ Kİ ÇOCUKLAR ÜŞÜMESİN.`, { cam: 0 }); if (S.freed >= 3) await talk(`n: Arkanda ayak sesleri. Çözdüğün ruhlar. ${S.freed} tane. Ateşe ilk kez sırtları dönük değil.`, { cam: 0 }); await talk(`aras: Ben yakıt değilim. Ben cevabım.`)
  });
  if (gen !== g.gen) return; if (S.freed >= 3) { P.sh = 99; P.shA = 15 * S.freed; P.rim('#8fe4ff', 1.5); mem('Özgür ruhlar seni kalkan gibi sarıyor') }
  await dr.fight(async ph => {
    await cine(async () => { dr.T.set(0, 10, -11); dr.look.copy(P.pos).setY(2); dr.jt = 1; audio.play('dragonroar'); fx.shake(1); cam([P.pos.x + 2.6, 1.3, P.pos.z + 4.4], [P.pos.x + 2, 1.6, P.pos.z + 4], [0, 8, -10], null, 5, { f0: 54 }); await talk(ph === 2 ? `sonmez: NEDEN SÖNMÜYORSUN?
aras: Yemin ettim.` : S.harf.length === 5 ? `sonmez: BENİ NASIL ÇAĞIRIRLARDI? UNUTTUM. UNUTTUM!
n: Beş harf avucunda yanıyor.` : `sonmez: BENİ NASIL ÇAĞIRIRLARDI? UNUTTUM. UNUTTUM!
n: Cevabı bilmiyorsun. Bazı taşlar okunmadan kaldı.`, { cam: 0 }); dr.jt = 0 });
    if (S.f.sera !== 'kal') { ui.bark('sonmez', 'KALKIN. YANIN.'); g.wave([['ember', -7, 4], ['ember', 7, 4], ['emberm', 0, 8]].slice(0, ph)) } else ui.bark('sera', 'Kapı tutuyor! Arkana bakma!'); if (ph === 3) { dr.heatT = 2.4; g.heal(derive().hp * .25) }
  });
  if (gen !== g.gen) return; for (const e of g.enemies) if (!e.dead) g.kill(e); await g.wait(1); await karar(dr)
}
async function karar(dr) {
  let c; await cine(async () => {
    dr.T.set(0, 2.6, -5); dr.look.set(0, .5, 8); dr.sp = 1.4; dr.jt = .1; dr.heatT = .25; fx.shake(1); audio.play('crumble'); at('aras', 0, 3.4, Math.PI); audio.music('reveal', 2); cam([5, 3.4, 9], [3, 2.2, 7.4], [0, 2.2, -3], null, 9, { f0: 46 }); await g.wait(1.5); await talk(`sonmez: ÜŞÜYORUM.
sonmez: Üşüyorum. Ne garip. O gece de böyle üşümüştüm. Kapılarına çocuklar yığılmıştı. Odun bitmişti.
sonmez: Ben sönersem kar durmaz. Birinin yanması gerek. Hep birinin yanması gerekti.
n: Bütün yol buraya çıkıyordu. Çözdüğün ruhlar, yaktığın közler, tuttuğun köprüler. Şimdi hepsi seninle birlikte karar veriyor.`, { cam: 0 });
    const ad = S.harf.length === 5 && S.freed >= 4, kr = S.f.demir === 'affet', tk = S.power >= 5 || S.burned >= 3; c = await choose([['Yeminini tut. Ateşe gir, onun yerine yan.', 'bedel', 'Diyar yaşar. Sen yaşamazsın.'], ['Ateşi yut. Tahta otur.', 'taht', 'Yeni kral sensin', tk ? null : 'Yeterince güç yakmadın'], ['Ona adını söyle: İLGAR.', 'safak', 'Ateşsiz bir sabah', ad ? null : S.harf.length < 5 ? `${5 - S.harf.length} Ad Taşı eksik` : 'En az 4 ruh özgür olmalı'], ['Demir\'in elini tut. Yükü bölüşün.', 'kardes', 'İki yemin, yarım ateş', kr ? null : 'Demir yanında değil'], ['Arkanı dön. Hiçbiri senin borcun değil.', 'kis', 'Kar yağmaya devam eder']], { q: 'Birinin yanması gerek. Gerçekten mi?' });
    await SON[c](dr)
  }, { skip: true, keep: true });
  await epilog(c);
}
const bosalt = async (c, n = 40) => { for (let i = 0; i < n; i++) { await g.wait(.05); fx.emit({ x: (R() - .5) * 8, y: 1 + R() * 5, z: -6 + R() * 5, n: 3, c, c2: c, sp: 1, up: 2.5, life: 1.4, s: .6 }) } };
const SON = {
  async bedel(dr) { await talk(`aras: Çocuklar üşümesin. Bunu ilk sen söylemiştin.
aras: Bu sefer kimse bilmeden olmayacak. Adımı herkes duyacak. Ve benden sonra kimse girmeyecek.`); cam([2.6, 1.4, 5.6], [1.6, 1.8, 2], g.P, null, 7, { f0: 36 }); await g.walk(g.P, 0, -3, { sp: 1.6 }); fx.flash('#ffd080', .9, 2.5); audio.play('boom'); audio.play('ult'); g.P.each(u => u.uHeat.value = 2); await bosalt('#ffc060'); },
  async taht(dr) { await talk(`aras: Açlığı anlıyorum artık. Her közde biraz daha anladım.
sonmez: Yapma. Ben de böyle başlamıştım.`); g.P.play('Spellcast_Raise', { speed: .6, hold: true }); dr.heatT = 0; cam([0, .8, 7], [0, 1, 6], g.P, null, 7, { f0: 34 }); await bosalt('#ff4a10', 50); g.P.each(u => u.uHeat.value = 2.6); g.P.rim('#ff3a10', 3); audio.play('dragonroar', { rate: 1.3 }); fx.flash('#ff4010', .8, 1.5); await talk(`aras: AÇIM.`, { cam: 0 }) },
  async safak(dr) { await talk(`aras: Senin bir adın vardı. Annen kapıdan çağırırdı.
aras: İlgar.
n: Dağ sustu. Ateş sustu. Kar, havada, sustu.
sonmez: ...İlgar. Yemeğe geç kalma İlgar. Kar yağıyor İlgar, atkını al.
sonmez: Benim adım İlgar. Ben bir insandım.
sonmez: Kar durmaz sanıyordum. Meğer kar da beni bekliyormuş. Ben yandıkça yağıyormuş ki sönebileyim.`, { cam: 0 }); dr.heatT = 0; WHO.sonmez.n = 'İlgar'; fx.flash('#ffffff', .7, 3); audio.play('heal'); await bosalt('#d0f0ff', 50); await talk(`sonmez: Teşekkür ederim çocuğum. Sabah oluyor galiba.`, { cam: 0 }) },
  async kardes(dr) { const d = g.allies.find(a => a.id === 'demir') || g.put('demir', 1.6, 4, { solid: false }); d.pos.set(1.5, g.world.height(1.5, 3.4), 3.4); d.face(0, 3.4, 1); look('aras', d); await talk(`demir: Kapıda beklemem demiştim.
aras: Yarısı senin, yarısı benim. Kimse bitmez.
demir: Yarım ömür, yarım ateş. Bana fazla bile.`); cam([0, 1.6, 7.6], [0, 1.6, 6.4], [.7, 1.4, 3], null, 6, { f0: 34 }); d.play('Spellcast_Raise', { speed: .7, hold: true }); g.P.play('Spellcast_Raise', { speed: .7, hold: true }); await bosalt('#ffb060'); fx.flash('#ffd090', .7, 2); audio.play('bell') },
  async kis(dr) { await talk(`aras: Hayır.
sonmez: Hayır mı?
aras: Kimse yanmayacak. Ne ben, ne sen, ne bir başkası. Üşüyeceğiz. Ama kimseyi yakmadan üşüyeceğiz.`); dr.heatT = 0; cam([0, 2, 9], [0, 3.4, 13], g.P, null, 7, { f0: 40 }); g.walk(g.P, 0, 12, { sp: 1.7 }); gfx.desat = .5; audio.play('freeze'); await bosalt('#8fb8e0', 50) },
};
const AD = { bedel: 'YEMİNİN BEDELİ', taht: 'KÜL TAHTI', safak: 'ATEŞSİZ ŞAFAK', kardes: 'KARDEŞLER', kis: 'SONSUZ KIŞ' };
function satir(c) { // verilen kararların yankısı
  const f = S.f, n = D().n, L = []; L.push({ bedel: `${n} ateşe girdi. Ateş o geceden sonra kimseyi istemedi. Kapısına şöyle yazdılar: "Burada bir isim yanıyor. Okumadan ısınma."`, taht: `${n} dağdan indiğinde kar eriyordu. Herkes sevindi. Gözlerine bakan ilk kişi, sevinmeyi bıraktı.`, safak: `Ertesi sabah güneş, on yıldır ilk kez ateşten değil, doğudan geldi.`, kardes: `İki kardeş ateşi bölüştü. Kış kısaldı, geceler ısındı. İkisi de bir daha koşamadı; zaten koşacak yer kalmamıştı.`, kis: `Kar durmadı. Ama ateş de bir daha kimseyi yemedi. İnsanlar birbirine sokuldu, çünkü başka sıcaklık yoktu.` }[c]);
  L.push(f.yigit === 'kov' ? 'Son Ocak\'ta bir yatak boş kaldı. Ablası her akşam onun yorganını da örttü.' : 'Yiğit büyüdü. Yolun üstünde bir tezgâh açtı. Sana ayırdığı rafta hâlâ kırmızı bir şişe durur, satılık değildir.'); if (f.orhun === 'itiraf') L.push('Orhun yeminin son satırını kendi eliyle sildi. Yerine şunu yazdı: "Üşürsen söyle."'); else if (f.orhun === 'sir') L.push('Orhun sırrıyla öldü. Yıllar sonra bir çocuk defterini buldu. Köy o gün ikinci kez yandı, bu sefer öfkeden.');
  L.push({ lena: 'Vesna köyde ninni söyledi, artık sonuna kadar. Çocuklar hep son mısradan önce uyudu.', affet: 'Vesna, küçük bir mezarın yanına bir kulübe yaptı. Kapısı hep açıktı.', oldur: 'Kör Mahzen\'de ağıt sustu. Kimse oraya inip iki mezarı yan yana getirmedi.' }[f.vesna] || ''); L.push({ tut: 'Geçitte kurtardığın küçük çocuk saymayı hiç bırakmadı. Ölenleri değil. Doğanları.', yik: 'Köprünün bu yakasına her kış iki mum dikildi. Kimin diktiğini sen biliyordun.', git: 'Geçitte bulunan dört atkı, birbirine düğümlenmişti.' }[f.kopru] || '');
  if (f.zindan === 'coz') L.push('Kalenin mutfağındaki kız, babasının kömür taşımadığını ancak o yaşlandığında öğrendi.'); else if (f.zindan) L.push('Zindanda üç boş zincir bulundu. Yanında açılmış bir sandık.'); if (f.haldun === 'affet') L.push('Haldun köyün kapısında nöbet tuttu. Gelen herkese aynı şeyi sordu: "Üşüyor musun?"'); L.push(f.sera === 'kal' ? (c === 'kis' ? 'Sera kapıyı açtığında elleri donmuştu. "Geç kaldın," dedi. Darılmadı.' : c === 'taht' ? 'Sera kapıyı açtığında karşısındakini tanımadı. Arbaletini kaldırdı. İndirmedi.' : 'Sera o kapıyı sabaha kadar tuttu. Açtığında dağın ardında ışık vardı.') : 'Sera hikâyeyi herkese anlattı. Anlatırken seni hep biraz daha uzun yaptı.');
  if (c !== 'kardes') L.push({ affet: 'Demir her akşam çayı iki kişilik koymaya devam etti.', oldur: 'Demir\'i senin eski mezarına gömdüler. Çiçek bırakan olmadı. Sonra bir sabah, bir kış gülü.', birak: 'Demir zindanın kapılarını söktü. Kalan ömrünü üç bin altı yüz kırk bir adı taşa kazıyarak geçirdi.' }[f.demir] || ''); L.push(S.freed >= S.burned ? `${S.freed} ruh huzur buldu. Karlı gecelerde mezarlıktan bazen kahkaha sesi gelir. Köpekler havlamaz.` : `${S.burned} ruhun adını kimse hatırlamadı. Sen bile.`); return L.filter(Boolean);
}
async function epilog(c) {
  await fade(1, 1.6); endCine(); g.dragon = null; save.addEnd(c); note('SON: ' + AD[c]); ui.clean(); ui.hud(false); const m = { bedel: 'gece', taht: 'taht', safak: 'safak', kardes: 'safak', kis: 'kis' }[c]; setWorld(koyDef(m), koyKur); g.spawnPlayer(0, 5, Math.PI); g.god = true; g.cine = { cam: null, near: 1 }; ui.letter(true); if (c === 'bedel') g.P.root.visible = false; if (c === 'taht') { g.P.each(u => u.uHeat.value = 2.4); g.P.rim('#ff3a10', 3) } const I = [['sera', -2.6, 2.4], ['boran', 2.6, 2.2], ['nene', -4, -1.4], ['orhun', 3.8, -1.8]]; if (S.f.yigit !== 'kov') I.push(['yigit', 1.2, 2.9]); if (S.f.vesna !== 'oldur') I.push(['vesna', -4.6, 1]); if (S.f.haldun === 'affet') I.push(['haldun', 1.6, -10.6]); if (S.f.kopru === 'tut') I.push(['cocuk', -1.2, 3]); if (c === 'kardes') I.push(['demir', 1.6, 5]); for (const [k, x, z] of I) { const a = g.put(k, x, z, { solid: false }); a.face(0, c === 'taht' ? 5 : 0, 1) }
  await warm(); audio.music({ bedel: 'lament', taht: 'boss3', safak: 'dawn', kardes: 'ending', kis: 'title' }[c], 2); fade(0, 2.5); const L = satir(c), CM = [[[12, 8, 15], [6, 5, 11], [0, 1, 0]], [[-5, 1.6, 6], [-4, 1.7, 5], [-1, 1.2, 1]], [[4.5, 2.2, 6], [3, 2, 5.4], [0, 1, 1]], [[-8, 3, -4], [-6, 2.4, -3], [0, 1.2, 0]], [[0, 2, 9.6], [0, 1.7, 7.8], [0, 1.3, 2]], [[7, 1.8, 0], [5.4, 1.6, 1], [0, 1.2, 1.5]]];
  for (let i = 0; i < L.length; i++) { const k = CM[i % CM.length]; cam(k[0], k[1], k[2], null, 9, { f0: 42 }); ui.slide(null, L[i]); audio.speak(L[i], WHO.n); ui.tapped = false; const t0 = g.t; await g.until(() => g.skip || ui.tapped || g.t - t0 > 4 + L[i].length * .05 && !audio.ttsBusy || g.t - t0 > 26); ui.tapped = false; audio.hush(); if (g.skip) break }
  ui.slide(AD[c], ''); audio.play('bell'); cam([0, 4, 12], [0, 14, 22], [0, 1, 0], [0, 6, -10], 7, { f0: 42 }); g.skip = false; await g.wait(4.5); await fade(1, 1.6); ui.slide(null); endCine(); save.cycle(); ui.onSon?.(AD[c]);
}
