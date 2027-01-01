// Hikâye olayları, rastgele karşılaşmalar, köy konuşmaları
import { g } from './game.js'; import { S, save, flag, note, mercy, power, bond, derive, b } from './state.js'; import { LT, pickL } from './lutuf.js'; import { fx, C } from './gfx.js'; import { audio } from './audio.js'; import { ui } from './ui.js'; import { cine, talk, say, choose, cam, hold, at, look, near, mem, fade, soul, WHO, A } from './dir.js';
const R = Math.random; let O; const X = (x, z) => [O.c[0] + x, O.c[1] + z]; export const setO = o => O = o; const P3 = (x, y, z) => [O.c[0] + x, y, O.c[1] + z];
export const give = async (k, q) => { S.run.b[k] = (S.run.b[k] || 0) + 1; audio.play('levelup'); const P = g.P, D = derive(); if (k === 'celik') g.heal(18); fx.ring(P.pos, 4, LT[k][5], .6); fx.embers(P.chest(), 40, 1, LT[k][5]); ui.toast(LT[k][0], LT[k][1](S.run.b[k])); ui.stats() };
export const sec = async (q, luck = 0, n = 3) => { const k = await ui.lutuf(q, () => pickL(S, luck + .08 * (S.ocak.nadir || 0), n)); if (k) await give(k) };
const dolgu = async (L, lv) => { const E = await g.wave(L.map(t => [t, ...O.spot(4)]), { lv: lv ?? g.lv }); await g.clear(E) };
const merkez = async (fn, o) => { await cine(async () => { await fn() }, o) };
// --- HİKÂYE OLAYLARI (bir kez yaşanır, izi kalır)
export const HIKAYE = [
  [['yigit', 'Mezarlıktaki Ses', async () => {
    const [x, z] = X(0, -2); g.put('yigit', x, z, { anim: 'Idle' }); g.goal('Ağlayan birini duyuyorsun', x, z); await g.reach(x, z, 4.2); let c; await merkez(async () => {
      at('aras', x + 2.4, z + 2, 0); look('aras', 'yigit'); look('yigit', 'aras'); await talk(`yigit!h: Gelme! Bu kürek var ya bu kürek... Bir de ağırdır ha!
      aras: Mezar mı kazıyorsun sen?
      yigit: Tahtası için. Tabutlar kuru odun. Ablam üşüyor.
      yigit: Burada yatanlar üşümez artık. Değil mi? Üşürler mi?
      n: Toprak kıpırdıyor. Çocuk çok fazla tabut açmış.`); c = await choose([['"Arkama geç. Küreği bırakma."', 'kurtar', 'Dövüş · Çocuk köye sağ döner'], ['"Al şu iksiri, koş. Ardına bakma."', 'iksir', S.run.pot ? 'Bir iksir harcanır' : 'İksirin yok', S.run.pot ? null : 'İksirin yok'], ['"Ölülerin odununa el sürenin yeri ölülerin yanıdır."', 'kov', 'Çocuk karanlıkta yalnız kalır · Güç']], { q: 'Yiğit dokuz yaşında. Ablası altı.' })
    }); flag('yigit', c); if (c === 'kurtar') { mercy(1); ui.obj('Yiğit\'i koru'); await dolgu(['minion', 'minionU', 'minion', 'minionU', 'rogue']); await merkez(async () => { look('yigit', 'aras'); await talk(`yigit!c: Gördün mü? Küreği hiç bırakmadım!
      yigit: Büyüyünce senin yolunda tezgâh açacağım. Sana her şey yarı fiyat. Söz.`) }); note('Yiğit\'i mezarlıktan sağ çıkardın.'); mem('Yiğit bunu unutmayacak. Tezgâhlar artık daha ucuz.') } else if (c === 'iksir') { S.run.pot--; mercy(1); await merkez(() => talk(`yigit: Bu... kırmızı şey ablama iyi gelir mi?
      aras: Gelir. Koş.`)); g.walk(g.npcs.yigit, ...X(0, 9), { sp: 6 }); await g.wait(1.6); note('Son iksirini bir çocuğa verdin.'); mem('Yiğit bunu unutmayacak. Tezgâhlar artık daha ucuz.') } else { power(1); await merkez(() => talk(`yigit: Peki. ...Peki.
      n: Kürek sesi kesiliyor. Sonra ayak sesleri. Sonra hiçbir şey.`)); g.gone('yigit'); note('Yiğit\'i karanlığa yolladın.'); mem('Köyde bir yatak boş kalacak.') }
  }], ['mezar', 'Kendi Mezarın', async () => {
    const [x, z] = X(0, -3); g.world.mesh('gravestone', x, z, { s: 1.5, c: .8 }); g.world.mesh('shrine_candles', x + 2, z + .2, { s: 1 }); g.goal('Tanıdık bir taş', x, z + 1); await g.reach(x, z, 3.4); let c; await merkez(async () => {
      at('aras', x, z + 2, Math.PI); cam([x - 2.6, 1.3, z + 3.6], [x - 1.9, 1.2, z + 3], [x, 1.2, z], null, 6, { f0: 38 }); await talk(`n: Taşta altı isim var. Biri seninki.
      n: Önünde tek bir kış gülü duruyor. Taze. Kar bile üstüne konmaya kıyamamış.
      n: Sapına bir kurdele bağlanmış. Naibin mührüyle.
      aras: Demir. On yıldır buraya geliyorsun.`, { cam: 0 }); c = await choose([['Gülü al, göğsüne tak', 'al', 'Demir onu görecek'], ['Gülü ez', 'ez', 'Güç · Bağ kopar'], ['Gülü olduğu yerde bırak', 'birak', 'Mezar boş kalmasın']], { q: 'Seni öldüren adam, mezarına çiçek bırakıyor.' })
    }); flag('mezar', c); if (c === 'al') { bond('demir', 1); note('Demir\'in bıraktığı gülü göğsüne taktın.'); mem('Gül, kalbinin üstünde solmuyor.') } else if (c === 'ez') { bond('demir', -1); power(1); note('Demir\'in gülünü ezdin.'); mem('Taç yaprakları külden daha sessiz düşüyor.') } else { mercy(1); note('Gülü mezarında bıraktın.') }
  }]],
  [['bebek', 'Lena\'nın Odası', async () => {
    const [x, z] = X(0, -2); g.world.mesh('bed_frame', x - 1.6, z, { s: .8, c: 1 }); g.world.mesh('candle_triple', x + 1.6, z - .4, { s: 1 }); g.goal('Çocuk odası. Burada, mahzende.', x, z + 1); await g.reach(x, z, 3.6); let c; await merkez(async () => {
      at('aras', x + .6, z + 1.8, Math.PI); cam([x + 3, 1.8, z + 3.4], [x + 2.3, 1.5, z + 3], [x - 1, .7, z], null, 7, { f0: 38 }); await talk(`gunluk: "Lena yedi yaşına bastı. Pasta yapacak un yok. Şarkıyı iki kez söyledik."
      gunluk: "Ateş söndü. Kimse nedenini bilmiyor. Lena'nın elleri buz gibi."
      gunluk: "Lena uyanmıyor."
      gunluk: "Lena uyanmıyor."
      gunluk: "Öğrendim. Ölüleri kaldırmanın bir yolu var."
      n: Ateşin söndüğü gece. Senin söndürdüğün ateş.
      n: Yatakta bez bir bebek var. Bir düğme gözü eksik.`, { cam: 0 }); c = await choose([['Bebeği yanına al', 'al', 'Annesine bir şey borçlusun'], ['Bebeği yerinde bırak', 'birak', 'Burası bir mezar. Dokunma.'], ['Büyü kitabının sayfalarını kopar', 'sayfa', 'Güç · Nadir bir lütuf']], { q: 'Bazı kapıları açan el, bir daha eskisi gibi olmaz.' })
    }); flag('bebek', c); if (c === 'al') { mercy(1); note('Lena\'nın bebeğini yanına aldın.'); mem('Bebek avucunda ısınıyor.') } else if (c === 'sayfa') { power(1); note('Vesna\'nın büyüsünü çaldın.'); await sec('Vesna\'nın Sayfaları', .8) } else note('Lena\'nın odasına dokunmadın.')
  }], ['orhun', 'Bilgenin Sırrı', async () => {
    const [x, z] = X(0, -2); g.put('orhun', x, z, { yaw: Math.PI }); g.world.mesh('table_medium', x, z - 1.7, { s: .9, c: 1.2 }); g.goal('Aşağıda ne işi var?', x, z); await g.reach(x, z, 4); let c; await merkez(async () => {
      at('aras', x + 1.6, z + 2.2); look('aras', 'orhun'); await talk(`aras: Orhun. Kimsenin bilmediği bir mahzende, tam da bu masanın başında.
      orhun!h: Ah. ...Ah. Ayakkabılarını sessiz yapıyorlar artık.
      orhun: Otur. Hayır, oturma. Ayakta duyman gereken bir şey bu.
      orhun: Yeminin sözlerini ben yazdım. "Ölüm bizi çözmez." Kulağa ne hoş geliyordu.
      orhun: Ateşin ruh yediğini biliyordum. Kırk yıl boyunca. Kırk yıl sustum, çünkü çocuklar üşümüyordu.`); c = await choose([['"Köye bunu sen anlatacaksın. Kendi ağzınla."', 'itiraf', 'Gerçek ortaya çıkar'], ['"Bu aramızda kalsın. Bana bildiklerini öğret."', 'sir', 'Nadir lütuf · Yalan büyür'], ['"Seni affedecek olan ben değilim."', 'sus', 'Merhamet']], { q: 'Orhun titriyor. Soğuktan değil.' }); await talk({ itiraf: `orhun: Beni taşlayacaklar.
      aras: Belki. Belki de ilk kez uyuyacaksın.`, sir: `orhun: Ben de senin yaşında böyle demiştim. Aynen bu sözlerle.`, sus: `orhun: Biliyorum evladım. Onlar konuşamıyor artık. Mesele de bu ya.` }[c])
    }); flag('orhun', c); g.gone('orhun'); if (c === 'itiraf') { mercy(1); note('Orhun\'a gerçeği köye anlattırdın.') } else if (c === 'sir') { power(1); note('Orhun\'un sırrına ortak oldun.'); await sec('Orhun\'un Bilgisi', .7) } else { mercy(1); note('Orhun\'u vicdanıyla baş başa bıraktın.') }
  }]],
  [['kopru', 'Geçidin Ağzı', async () => {
    const [x, z] = X(0, -2); g.put('koylu3', x - 1.5, z, { key: 'k1' }); g.put('cocuk', x - .4, z - .6, { key: 'k2' }); g.put('koylu2', x + 1.2, z - .8, { key: 'k3' }); g.put('koylu1', x + 2.4, z + .2, { key: 'k4' }); g.goal('Yolda insanlar var', x, z); await g.reach(x, z, 4.6); let c; await merkez(async () => {
      at('aras', x, z + 3, Math.PI); cam([x + 4.5, 2.4, z + 5.5], [x + 3, 2, z + 4.5], [x, 1.2, z], null, 6, { f0: 42 }); await talk(`kadin: Durun! Yaşıyor... Bu yaşıyor! Nefesi buharlanıyor!
      adam: Kuzeyden geliyoruz. Otuz kişiydik.
      cocuk: Ben saydım. Şimdi dördüz.`, { as: undefined, cam: 0 }); audio.play('dragonroar', { vol: .3, rate: .7 }); fx.shake(.4); await talk(`n: Ardlarındaki sırtta gölgeler beliriyor. Onlarca. Koşuyorlar.
      kadin: Köprü dar. Hepimiz geçemeyiz. Yalvarırım.`, { cam: 0 }); c = await choose([['"Geçin! Köprüyü ben tutarım!"', 'tut', 'Zor dövüş · Dördü de yaşar'], ['"Çocuğu al ve koş. Köprüyü yıkıyorum."', 'yik', 'İki kişi yaşar · İki kişi kalır'], ['Dön ve git', 'git', 'Hiçbiri senin derdin değil · Güç']], { q: 'Ölüler sırta ulaştı!', time: 14, def: 2 })
    }); flag('kopru', c); if (c === 'tut') { mercy(2); ['k1', 'k2', 'k3', 'k4'].forEach((k, i) => g.walk(g.npcs[k], ...X(-2 + i * 1.2, 9), { sp: 5 })); ui.obj('Köprüyü tut'); await dolgu(['warrior', 'rogue', 'minion', 'minion', 'archer']); await dolgu(['warrior', 'rogue', 'rogue', 'bomber', 'minion', 'smage']); note('Geçitte dört canı kurtardın.'); mem('Dört kişi, dört hikâye. Hepsi seni anlatacak.') } else if (c === 'yik') { ['k1', 'k2'].forEach(k => g.walk(g.npcs[k], ...X(0, 9), { sp: 5 })); await g.wait(1); audio.play('crumble'); audio.play('boom'); fx.shake(1); fx.smoke(g.npcs.k3.pos, '#8a8a90', 20, 3); g.gone('k3'); g.gone('k4'); await g.wait(1.4); note('Köprüyü yıktın. İkisi yaşadı, ikisi kaldı.'); mem('Kadın ardına baktı. Sen bakmadın.') } else { power(1); await merkez(() => talk(`cocuk: Ama nefesi vardı...`)); ['k1', 'k2', 'k3', 'k4'].forEach(k => g.gone(k)); note('Geçitteki dört kişiyi bıraktın.'); mem('Rüzgâr bir süre isimler taşıyor.') }
  }], ['asker', 'Aç Askerler', async () => {
    const [x, z] = X(0, -2); g.put('guard', x - 1.4, z, { key: 'a1', anim: 'Sit_Floor_Idle' }); g.put('guard', x + 1.4, z, { key: 'a2', anim: 'Sit_Floor_Idle' }); g.world.fire(x, .1, z + .6, .5); g.goal('Naibin muhafızları. Silahları yerde.', x, z); await g.reach(x, z, 4.2); const ok = S.run.gold >= 40; let c; await merkez(async () => {
      at('aras', x, z + 3.2, Math.PI); await talk(`guard: Kalkamıyorum. Kalksam dövüşürdük, kusura bakma.
      guard: Naip kaleye kapandı. Üç haftadır erzak yok. Ateşe odun yerine... başka şeyler taşıttı bize.
      aras: Kimleri taşıdınız?
      guard: Yüzlerine bakmadım. Bakan arkadaş kendini geçitten attı.`, { as: g.npcs.a1 }); c = await choose([['Altınınla erzak al, paylaş', 'besle', '◈ 40 · Kalede kapı açarlar', ok ? null : '40 altın gerek'], ['Zırhlarını al, ateşe bırakma', 'soy', 'Bu sefer hasar azalır · Güç'], ['"Bir daha kimseyi taşımayın."', 'gec', 'Yoluna git']], { q: 'İkisi de yirmisinde yok.' })
    }); flag('asker', c); if (c === 'besle') { S.run.gold -= 40; ui.stats(); mercy(1); note('Naibin aç askerlerini doyurdun.'); mem('Kaledeki nöbetçiler seni bekleyecek.') } else if (c === 'soy') { power(1); await give('zirh'); await give('zirh'); note('Aç askerlerin zırhını aldın.') } else note('Aç askerlerin yanından geçtin.')
  }]],
  [['zindan', 'Ateşin Kileri', async () => {
    const [x, z] = X(0, -2); g.put('koylu3', x - 2, z - 1, { key: 'm1', anim: 'Sit_Floor_Idle' }); g.put('koylu1', x, z - 1.4, { key: 'm2', anim: 'Sit_Floor_Idle' }); g.put('koylu2', x + 2, z - 1, { key: 'm3', anim: 'Sit_Floor_Idle' }); g.world.mesh('chest_gold', x + 5, z, { c: .9, s: .9 }); g.goal('Zincir sesleri', x, z); await g.reach(x, z, 4.2); let c; await merkez(async () => {
      at('aras', x, z + 2.4, Math.PI); await talk(`kadin: Sıra bizde mi?
      aras: Sıra mı?
      kadin: Her gece üç kişi. Çan çalınca. Ateş doyunca sabah oluyor.
      adam: Kızım yukarıda, mutfakta. Ona söyleme ne olursun. "Babam kömür taşıyor" diyor.
      n: Duvarda tek bir anahtar asılı. Hem zincirlere uyuyor, hem köşedeki mühürlü sandığa. Ve kırılgan: yalnız bir kez dönecek.`, { as: undefined }); c = await choose([['Zincirleri aç', 'coz', 'Alarm çalar, dövüş başlar · Üç can'], ['Sandığı aç', 'sandik', 'Efsane ihtimali yüksek lütuf · Güç']], { q: 'Çan birazdan çalacak.' })
    }); flag('zindan', c); if (c === 'coz') { mercy(2); audio.play('bell'); ['m1', 'm2', 'm3'].forEach((k, i) => { const a = g.npcs[k]; a.free(); g.walk(a, ...X(-1 + i, 7.5), { sp: 4.5 }) }); ui.obj('Kaçışlarını koru'); await dolgu(['guard', 'bow', 'guard', 'knife']); if (S.f.asker !== 'besle') await dolgu(['guard', 'guard', 'bow', 'knife']); else ui.bark('guard', 'Bu taraftan! Geçin, biz bir şey görmedik!'); note('Ateşe atılacak üç kişiyi çözdün.'); mem('Mutfaktaki kız bu gece babasını gördü.') } else { power(2); await sec('Mühürlü Sandık', 1); await merkez(() => talk(`n: Çan çalıyor. Arkanda zincirler gerilip gevşiyor.
      kadin: Sorun değil. Sen bilemezdin.
      n: Biliyordun.`)); note('Anahtarı sandık için kullandın.') }
  }], ['mektup', 'Gönderilmemiş Mektuplar', async () => {
    const [x, z] = X(0, -2); g.world.mesh('table_medium', x, z, { s: 1, c: 1.3 }); g.world.mesh('candle_triple', x + .5, z, { y: 1, s: .7 }); g.goal('Naibin çalışma odası', x, z + 1); await g.reach(x, z, 3.4); let c; await merkez(async () => {
      at('aras', x, z + 2, Math.PI); cam([x + 2.4, 2.2, z + 2.6], [x + 1.8, 1.9, z + 2.2], [x, 1.1, z], null, 8, { f0: 36 }); await talk(`gunluk: "Kardeşim. Bugün mezarına gittim. Yine cevap vermedin."
      gunluk: "Ateşi yeniden yaktım. İlk gece on iki kişi istedi. Gönüllü aradım. Haldun öne çıktı, adamlarıyla birlikte."
      gunluk: "Bana nedenini söyleseydin. Bir kez söyleseydin. Kapıyı ben açardım sana."
      gunluk: "Altınız içerideydiniz. Ben kapıda. Yedinci yemin hep kapıda kalır."
      n: Yüzlerce mektup. Hepsi sana. Hiçbiri gönderilmemiş. Nereye gönderilir ki?`, { cam: 0 }); c = await choose([['Bir mektubu yanına al', 'al', 'Ona geri okuyacaksın'], ['Hepsini yak', 'yak', 'Güç · Geçmiş yakıt olsun'], ['Altına tek satır yaz: "Affet."', 'yaz', 'Merhamet']], { q: 'Mürekkep bazı yerlerde dağılmış.' })
    }); flag('mektup', c); if (c === 'yak') { bond('demir', -1); power(1); await give('koz'); note('Demir\'in mektuplarını yaktın.') } else { bond('demir', c === 'al' ? 2 : 1); mercy(1); note(c === 'al' ? 'Demir\'in bir mektubunu aldın.' : 'Mektubun altına "Affet" yazdın.') }
  }]],
  [['ayna', 'Ateşin Aynası', async () => {
    const [x, z] = X(0, -2); g.goal('Alevlerin içinde biri duruyor', x, z); const a = g.put('aras', x, z, { key: 'ben', ghost: true, gc: '#ffb060', gk: 1.3, solid: false }); await g.reach(x, z, 3.8); let c; await merkez(async () => {
      at('aras', x, z + 2.6, Math.PI); look(a, 'aras'); WHO.ruh.n = 'Alevdeki Sen'; const y = [S.f.yigit === 'kov' && 'Bir çocuğu mezarlıkta bıraktın.', S.f.kopru === 'git' && 'Geçitte dört kişi sana el salladı.', S.f.zindan === 'sandik' && 'Çan çaldığında elinde bir sandık anahtarı vardı.', S.burned > 2 && 'Kardeşlerinin son közünü yedin. Tadını hatırlıyor musun?'].filter(Boolean), i = [S.f.yigit === 'kurtar' && 'Bir çocuk küreğini bırakmadı, çünkü sen arkasındaydın.', S.f.kopru === 'tut' && 'Köprüde dört kişi için durdun.', S.f.zindan === 'coz' && 'Bir kız bu gece babasına sarıldı.', S.freed > 2 && 'Kardeşlerin üşümüyor artık.'].filter(Boolean);
      await say('ruh', 'Buraya kadar geldin. Peki kim geldi?', { as: a }); for (const q of [...y.slice(0, 2), ...i.slice(0, 2)]) await say('ruh', q, { as: a }); await say('ruh', 'Söyle. O gece ateşi neden söndürdün?', { as: a }); c = await choose([['"Doğru olduğu için."', 'dogru', 'Merhamet'], ['"Öfkeden."', 'ofke', 'Güç'], ['"Korktum. Sıra bize gelecek diye korktum."', 'korku', 'Gerçek']], { q: 'Alev yalanı da yakar.' }); await say('ruh', { dogru: 'Doğru olan şey yüz kişiyi dondurdu. Yine de doğruydu. İkisi aynı anda taşınır.', ofke: 'Öfke iyi yakıttır. Çabuk biter.', korku: 'İşte. Bunu kimseye söylememiştin. Artık hafifsin.' }[c], { as: a })
    }); flag('ayna', c); g.gone('ben'); if (c === 'ofke') { power(1); await give('keskin') } else if (c === 'korku') { mercy(1); S.run.xhp += 30; g.heal(60); ui.toast('HAFİFLEDİN', 'En fazla can +30') } else { mercy(1); await sec('Alevin Armağanı', .4) } note({ dogru: 'Alevdeki sana "doğru olduğu için" dedin.', ofke: 'Alevdeki sana "öfkeden" dedin.', korku: 'Alevdeki sana korktuğunu itiraf ettin.' }[c])
  }], ['serakapi', 'Son Kapı', async () => {
    const [x, z] = X(0, -2); g.allies.filter(a => a.id === 'sera').forEach(a => a.remove()); g.allies = g.allies.filter(a => a.id !== 'sera'); g.put('sera', x, z); g.goal('Sera önden gelmiş', x, z); await g.reach(x, z, 3.8); let c; await merkez(async () => {
      at('aras', x + .6, z + 2.4, Math.PI); look('sera', 'aras'); await talk(`sera: Kapı içeriden kapanıyor. Sadece içeriden.
      sera: Biri burada kalıp arkanı tutmazsa, kaledeki her ölü seninle birlikte girer o ateşe.
      aras: Sen gözcüsün. Nöbetçi değil.
      sera: Babam da nöbetçi değildi. Fırıncıydı. O gece kapıda durdu, ben kaçabildim.
      sera: Bana izin ver. Ya da verme. Ama çabuk ol.`); c = await choose([['"Kapı senin. Seni geri almaya geleceğim."', 'kal', 'Son savaşta ölüler gelmez · Sera tehlikede'], ['"Hayır. Köye dön. Birinin bunu anlatması lazım."', 'don', 'Sera yaşar · Son savaş zorlaşır']], { q: 'Sera gülümsüyor. Elleri titriyor.' }); await talk({ kal: `sera: Geç kalırsan darılırım.`, don: `sera: ...İyi. Ama hikâyeyi ben anlatırsam, sen daha uzun boylu olursun.` }[c])
    }); flag('sera', c); bond('sera', 1); g.gone('sera'); note(c === 'kal' ? 'Son kapıyı Sera\'ya emanet ettin.' : 'Sera\'yı köye yolladın.')
  }]],
];
// --- RASTGELE KARŞILAŞMALAR
export const RASTGELE = [
  ['Kan Sunağı', async () => { const [x, z] = X(0, -1.5); g.world.mesh('shrine_candles', x, z, { s: 1.5, c: 1 }); g.world.light(x, 1.5, z + .5, '#ff3040', 14, 9); await new Promise(r => g.on(x, z, 'Sunağa Yaklaş', r, { r: 3, glow: '#ff3040' })); const c = await choose([['Kanını sun', 1, 'Canının dörtte biri gider · Nadir lütuf'], ['Uzaklaş', 0]], { q: 'Taş sıcak. Nabız gibi atıyor.' }); if (c) { g.P.hp = Math.max(1, g.P.hp - derive().hp * .25); ui.hurtV(); audio.play('sting'); await sec('Kanla Yazılan', 1) } }],
  ['Zarcı Ölü', async () => { const [x, z] = X(0, -1.5); const a = g.put('rogue', x, z, { key: 'kumar' }); await new Promise(r => g.on(x, z + 1, 'Konuş', r, { r: 3 })); let n = 0; await cine(async () => { look('aras', a); look(a, 'aras'); await talk(`kumar: Hayattayken de borçluydum. Ölünce silinir sandım. Silinmiyormuş.
      kumar: Otuz altın. Kazanırsan iki katı, ya da daha iyisi.`, { as: a }) }); while (n++ < 3) { const c = await choose([['Oyna', 1, '◈ 30', S.run.gold >= 30 ? null : 'Altının yetmiyor'], ['Kalk', 0]], { q: 'Kemik zarlar avucunda şıkırdıyor.' }); if (!c) break; S.run.gold -= 30; audio.play(audio.v('bones', 3)); await g.wait(.9); const q = R(); if (q < .4) { ui.toast('KAYBETTİN', 'Zar güldü'); audio.play('hurt1') } else if (q < .8) { S.run.gold += 75; ui.toast('KAZANDIN', '◈ 75'); audio.play('coin') } else { ui.toast('ALTI ALTI!', 'Bir lütuf kazandın'); await g.wait(.6); await sec('Zarların Armağanı', .3) } ui.stats() } }],
  ['Sıcak Pınar', async () => { const [x, z] = X(0, -1.5); g.world.mesh('floor_tile_big_grate', x, z, { s: .7, y: .05 }); g.world.light(x, 1, z, '#60d0ff', 16, 10); const u = () => { if (R() < .2) fx.soul({ x: x + (R() - .5) * 2, y: .4, z: z + (R() - .5) * 2 }, 1, '#a0e8ff') }; g.world.upd.push(u); await new Promise(r => g.on(x, z, 'Pınara Eğil', r, { r: 3, glow: '#60d0ff' })); const c = await choose([['Kana kana iç', 'ic', 'Canın %50 dolar'], ['Mataranı doldur', 'dol', '+2 iksir'], ['Yüzünü yıka, dinlen', 'can', 'En fazla can +12']], { q: 'Kışın ortasında, buharı tüten su.' }); audio.play('heal'); if (c === 'ic') g.heal(derive().hp * .5); else if (c === 'dol') S.run.pot = Math.min(5, S.run.pot + 2); else { S.run.xhp += 12; g.heal(12) } ui.stats() }],
  ['Lanetli Sandık', async () => { const [x, z] = X(0, -1.5); const m = g.world.mesh('chest_gold', x, z, { c: .9 }); await new Promise(r => g.on(x, z, 'Sandığa Dokun', r, { r: 2.8, glow: '#c080ff' })); const c = await choose([['Aç', 1, 'Tuzak olduğu belli · Ödül büyük'], ['Bırak', 0]], { q: 'Kilit, içeriden zorlanmış.' }); if (!c) return; audio.play('chest'); fx.burst(m.position, '#a050ff', 1); fx.shake(.6); audio.play('bossroar', { vol: .6 }); ui.obj('Pusuya düştün!'); const E = []; const p = O.spot(5); E.push(g.add('warrior', ...p, { el: ['ates', 'buz', 'vampir', 'hiz'][R() * 4 | 0], awake: true, rise: true })); E.push(...await g.wave(['minion', 'minion', 'rogue'].map(t => [t, ...O.spot(4)]))); await g.clear(E); ui.obj(''); S.run.gold += 40 + S.run.act * 15; g.koz(6 + S.run.act * 2); await sec('Lanetin Bedeli', .5) }],
  ['Nöbetini Bırakmayan', async () => { const [x, z] = X(0, -2); const a = g.put('ashguard', x, z, { key: 'dl' }); await new Promise(r => g.on(x, z + 1, 'Selam Ver', r, { r: 3 })); let c; await cine(async () => { look('aras', a); look(a, 'aras'); WHO.ruh.n = 'Kül Muhafızı'; await say('ruh', 'Dur. Parola?', { as: a }); await say('aras', 'Ateş yandıkça uyumam.'); await say('ruh', 'Doğru. Ama yeminli olduğunu kılıcın söylesin. Usulünce.', { as: a }); c = await choose([['Düelloyu kabul et', 1, 'Seçkin düşman · Köz ve lütuf'], ['Selam ver, geç', 0]]) }); if (!c) return; g.gone('dl'); const e = g.add('ashguard', x, z, { el: 'zirh', awake: true }); await g.clear([e]); g.koz(8 + S.run.act * 3); await sec('Muhafızın Selamı', .45) }],
  ['Yazılı Taş', async () => { const [x, z] = X(0, -2); g.world.mesh('gravestone', x, z, { s: 1.6, c: .8 }); await new Promise(r => g.on(x, z + .5, 'Oku', r, { r: 3, glow: '#8fb8ff' })); const L = [['Muhafız Yemini', 'Ben ki etimi kılıca, adımı küle verdim:\nAteş yandıkça uyumam.\nAteş üşürse üşürüm.\nAteş aç kalırsa...\n\n(Son satır kazınmış. Altına yeni bir elle:)\n\n"Çocuklarımıza bunu okutmayın."'], ['Kadir Usta\'nın Sipariş Defteri', 'Naip Hazretleri için 40 zincir. "Ne için?" dedim. "Ateş için" dedi kâtip.\n\n40 zincir daha.\n\n40 zincir daha. Artık sormuyorum.\n\nKızım "ateşe zincir ne yapsın baba" dedi. Cevap veremedim.'], ['Kurucu Kayıt', 'Diyarın ilk kışında Kral, halkı ısınsın diye kendini ateşe verdi.\n\nAma ateş kralı bitirmedi. Ateş kral oldu. Ve kral acıktı.\n\nAdını unutturduk. Çünkü adıyla çağrılırsa hatırlar: bir zamanlar insandı.\n\nAdını beş taşa böldük. Beş diyara gömdük.'], ['Duvara Kazınmış', 'Haldun yüzbaşı dedi ki: Gönüllü on iki kişi.\n\nOn iki kişi öne çıktık. Kimse geri adım atmadı. Çünkü herkes yanındakinin attığını görmesin istedi.\n\nAnne, üşümüyorum.'], ['Ninni', 'Uyu yavrum, ateş uyanık,\nKapımızda altı yemin.\nBiri kılıç, biri rüzgâr,\nBiri senin, biri benim.\n\nUyu yavrum, kar ağır yağar,\nYedincisi kapıda bekler.']].filter(l => !S.lore.some(q => q[0] === l[0])); const l = L[0] || ['Silinmiş Taş', 'Harfler rüzgârda aşınmış. Yalnız bir kelime okunuyor:\n\n"Hatırla."']; if (L[0]) S.lore.push(l); await ui.book(...l); g.koz(4); await sec('Eski Sözler') }],
];
// --- KÖY KONUŞMALARI: koşulu tutan ilk okunmamış satır
const f = k => S.f[k], beat = n => S.beat.includes(n);
export const KOY = {
  sera: [
    ['ilk', () => 1, `sera: Kalktın. Yine kalktın.
aras: Yine mi?
sera: Dağda düştün. Üstüne kar yağdı. Sonra ocağın başında oturuyordun, sanki hiç gitmemişsin gibi.
sera: Yemin seni bırakmıyor. Her düştüğünde buraya, bu ateşe geri getirecek.
sera: Kızmıyorum ha. Sadece... bir dahaki sefere haber ver. Çorbayı ona göre koyarım.`],
    ['yigitK', () => f('yigit') && f('yigit') !== 'kov', `sera: Yiğit döndü. Elinde bir kürek, suratında bir gülüş.
sera: Ablasına senden bahsetti. Boyun iki metreymiş, gözlerinden ateş çıkıyormuş.
aras: Düzeltmedin mi?
sera: Neden düzelteyim? Kız ilk kez gülüyordu.`], ['yigitO', () => f('yigit') === 'kov', `sera: Yiğit'i gördün mü yukarıda? Sarı kafalı, dokuz yaşında.
aras: ...Gördüm.
sera: Ve?
n: Söylemiyorsun. Sera bir süre yüzüne bakıyor. Sonra bakmıyor.`],
    ['kemik', () => beat(0), `sera: Mezar Bekçisi'ni devirmişsin. O şey ben küçükken de oradaydı.
sera: Annem derdi ki: "Yaramazlık yaparsan Kemikkıran gelir." Artık çocukları neyle korkutacağız?
aras: Benimle.
sera: Seninle uyutuyorlar. Haberin yok.`],
    ['vesna', () => beat(1), () => f('vesna') === 'oldur' ? `sera: Vesna'nın sesi kesildi. Geceleri şarkı söylerdi, duyardık.
sera: Korkunç bir şarkıydı. Şimdi sessizlik daha korkunç.` : `sera: Köyün ucunda bir kadın gördüm. Saçında kar. Kimseyle konuşmadı.
sera: Küçük bir mezarın başında oturuyordu. Ona çorba götürdüm. Kâseyi geri getirdi, yıkamış.`],
    ['kopruT', () => f('kopru') === 'tut', `sera: Dört kişi geldi kuzeyden. Küçük olan herkesi sayıyor. Kaç tabak, kaç kaşık, kaç yıldız.
sera: Akşam sofrada bir tabak fazla koydu. "O da gelecek," dedi. Sana.`],
    ['haldun', () => beat(2), `sera: Babam o gece kapıda durdu. Haldun Yüzbaşı'nın yanında. Biliyor muydun?
aras: Hayır.
sera: Ateş söndüğünde koştum. Arkama bakmadım. On yıldır rüyamda arkama bakıyorum.
sera: Seni suçlamadım hiç. Seni suçlayacak kadar cesur olmadım. Bugün söyleyeyim dedim.`],
    ['demir', () => beat(3), `sera: Kaleden duman çıkmıyor. İlk kez.
sera: Geriye o kaldı, değil mi? Dağın içindeki.
sera: Bu sefer dönersen çorba olmayacak. Ziyafet olacak. O yüzden dön.`],
    ['harf', () => S.harf.length >= 3, `sera: Şu taşlardaki harfler... Ninnide bir yer vardır, annem hep mırıldanıp geçerdi. Sözünü unutmuş sanırdım.
sera: Unutmamış. Söylememiş.`],
    ['cok', () => S.runs > 7, `sera: Sayıyorum biliyor musun? Ocağın taşına çizik atıyorum her dönüşünde.
aras: Kaç oldu?
sera: Söylersem bırakırsın diye korkuyorum.`],
  ],
  boran: [
    ['ilk', () => 1, `boran: Demirci Boran derler. Demir yok, körük yok, ama adım duruyor.
boran: Getirdiğin közle ocağı harlarım. Sen güçlenirsin, köy ısınır. Herkes kazanır.
boran: Yalnız şu dağdan eli boş dönme. Ayıp oluyor.`],
    ['kemik', () => beat(0), `boran: Kemikkıran'ın baltasını gördüm. Benim dedem dövmüş onu! Sapında mührü var.
boran: Al beni de yanına bir gün. Dedemin işini yarım bırakmayalım.`],
    ['orhunI', () => f('orhun') === 'itiraf', `boran: Orhun meydana çıktı dün. Her şeyi anlattı. Kırk yılı.
boran: Elimde çekiç vardı. Çok sıkı tuttum. Sonra bıraktım.
boran: Herkes bir şey fırlattı. Ben de bir battaniye fırlattım. Yaşlı adam, üşüyordu.`],
    ['zindanC', () => f('zindan') === 'coz', `boran: Kaleden üç kişi geldi. Biri kardeşimin oğluymuş! On yıldır öldü biliyorduk!
boran!c: İç ulan! İçmiyorsan kokla! Bugün bayram!`], ['zindanS', () => f('zindan') === 'sandik', `boran: Kalenin çanı çalmış dün gece. Üç kere.
boran: Zincirleri ben yaptım o zindanın. Bilmeden. Sen hiç bilmeden bir şey yaptın mı?
n: Cevap vermiyorsun. Boran bunu da duyuyor.`],
    ['haldun', () => beat(2), `boran: Haldun benim komutanımdı. "Demir dövülür, insan sevilir, karıştırma" derdi.
boran: Ben hep karıştırdım.`],
    ['cok', () => S.runs > 5, `boran: Kılıcın her seferinde çentiksiz dönüyor. Ocak onu da yeniliyor seninle.
boran: Ama senin gözlerin yenilenmiyor. Otur azıcık. Sıcak burası.`],
  ],
  orhun: [
    ['ilk', () => 1, `orhun: Ateşin yaktığı her muhafızın ruhu hâlâ yeminine bağlı. Yollarda karşına çıkacaklar.
orhun: Birini çözersen huzur bulur. Közünü yutarsan güçlenirsin. İkisini birden yapamazsın.
orhun: Hesabını tutan biri var evladım. Ben değilim.`],
    ['ad', () => S.harf.length >= 1, `orhun: O taşı nereden buldun? Hayır. Hayır, gösterme bana.
orhun: Beş taş. Beş harf. Dağın içindekinin adı. Kim olduğunu unuttuğu için yakıyor.
orhun: Adıyla çağrılan her şey, bir an için durur. Bir an yeter mi? Bilmiyorum.`],
    ['yakan', () => S.burned >= 2, `orhun: Nefesin duman kokuyor.
orhun: Kral da önce bir kişiyi yedi. Sonra "bir kişi daha" dedi. Kötü biri değildi. Hiçbiri değildi.`], ['cozen', () => S.freed >= 3, `orhun: Dün gece ilk kez fısıltı duymadım. Kırk yıldır duyarım.
orhun: Sağır oldum sandım. Meğer susmuşlar. Uyumuşlar.`],
    ['vesna', () => beat(1), `orhun: Vesna benim öğrencimdi. En iyisi. Ona ölüleri kaldırmayı öğretmedim. Ölülerin neden yattığını öğretmeyi unuttum.`],
    ['altı', () => S.runs > 2, `orhun: Altı yeminliydiniz. Tek söz, altı ağız. Biriniz düşünce ötekiniz kalkabilir.
orhun: Yemin Taşı'na dokun. Hangisi olarak uyanacağını sen seç. Ama unutma: yaptıklarınız ortak.`],
    ['demir', () => beat(3), `orhun: Yedi kişiydiniz aslında. Kimse yedinciyi anlatmaz.
orhun: Kapıda duran hep unutulur. Oysa kapıyı açan da odur, kapatan da.`],
  ],
  nene: [
    ['ilk', () => 1, `nene: Yaklaş. Görmüyorum ama kokunu alıyorum. Toprak, demir, bir de... kış gülü.
nene: Bu maskeyi sorma. Ateşe çok yakından baktım bir kere. O da bana baktı.
nene: Git gel yavrum. Her gidişinde bir şey götürürsün, bir şey getirirsin. Terazi dediğin budur.`],
    ['terazi', () => S.mercy + S.power >= 3, () => S.mercy >= S.power ? `nene: Ellerin hafif. Merhamet adamı böyle yapar, boş bırakır ama yukarı kaldırır.
nene: Sonunda bir kapıya geleceksin. Ateşsiz bir sabahın kapısına. Ellerin boşsa açabilirsin.` : `nene: Ellerin ağır. Güç biriktiriyorsun. Kızmıyorum, kış uzun.
nene: Ama sonunda bir taht göreceksin. Oturması kolay. Kalkması... hiç kalkanı görmedim.`],
    ['gul', () => f('mezar') === 'al', `nene: Gülü takmışsın. Demir küçükken onları benim bahçemden çalardı.
nene: Hep senin yatağının başına bırakırdı. "Büyüyünce onun gibi olacağım" derdi. Oldu da. Kötü yanından.`],
    ['bebek', () => f('bebek') === 'al', `nene: Cebinde bir çocuk var. Bezden. Gözünün teki yok.
nene: Annesi kaybettiği şeyi değil, söyleyemediği şeyi arıyor. Ona kılıç çekmeden önce bebeği göster.`],
    ['haldun', () => beat(2), `nene: Öfke de bir çeşit sadakattir. Haldun on yıl öfkeli kaldı ki sizi unutmasın.`],
    ['cok', () => S.deaths > 5, `nene: Ölmeye alıştın. Kötü bu.
nene: Alışma yavrum. Alışan, yaşamaya da alışır. Sonra ikisini karıştırır.`],
    ['son', () => beat(3), `nene: Dağın içindeki de bir annenin oğluydu. Ninnide adı var.
nene: Söyleyemem. Maskemin altı hâlâ sıcak. Ama sen söyleyebilirsin.`],
  ],
};
export const sonraki = id => KOY[id].find(l => !S.talk[id + l[0]] && l[1]());
