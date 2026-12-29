import { clamp, damp } from '../core/util.js';
import { findLandmark, LANDMARKS } from '../surface/landmarks-data.js';
import { createEnding, ENDING } from './ending.js';

// Görev kampanyası, yaşam destek ve kayıt defteri. Bütün ilerleme olay yolundan (bus) okunur.
const KM_UNIT = 20000;       // uzayda 1 birim ≈ 20.000 km (HUD ile aynı ölçek)
const WATCH = 5;             // bir olayın "izlendi" sayılması için saniye
const AUTO = 45;             // doğal olay kendiliğinden gelmezse çağırma süresi
const NIGHT = { mercury: -173, moon: -173, mars: -100, trappist1b: -120 };
// Tehlike türü -> tam şiddette saniyede yitirilen giysi bütünlüğü
export const RATE = { meteor: .05, lava: .1, volcano: .035, lightning: .035, radiation: .02, solarflare: .02, acidrain: .015, acid: .015, duststorm: .008, dust: .008, impact: .06, heat: .014, cold: .008, glass: .02, glassrain: .02, hail: .012, pressure: .022, storm: .014, wind: .008, plume: .02, geyser: .015 };
const RANKS = [[0, 'Öğrenci pilot'], [30, 'Pilot'], [80, 'Yüzey kâşifi'], [150, 'Uzay kaptanı'], [240, 'Derin uzay kâşifi'], [350, 'Yıldız gezgini']];

// Hedef türleri: her biri kalıcı bayraklardan (F) 0..1 ilerleme hesaplar; bu yüzden görevler sırasız da tamamlanır
const landed = (id) => (F) => F.landed[id] ? 1 : 0;
const scanned = (id) => (F) => F.scanned[id] ? 1 : 0;
const watched = (body, ...ev) => (F) => { let m = 0; for (const b of [].concat(body)) for (const e of ev) m = Math.max(m, (F.watch[b + ':' + e] || 0) / WATCH); return clamp(m); };
const stay = (id, sec) => (F) => clamp((F.stay[id] || 0) / sec);

export const CAMPAIGN = [
  { id: 'ilk-ucus', title: 'İlk uçuş', desc: 'Dünya’nın çevresinde gemini tanı: İtkiyi aç, yönünü değiştir ve uzayda biraz yol al.', hint: 'Sağdaki kolu yukarı it, solda başparmağınla yön ver.', progress: (F) => clamp(F.flown / 300), reward: 'Gemi artık senin. İnsanların baktığı göğe bundan sonra içeriden bakacaksın.' },
  { id: 'ay-inis', title: 'Küçük bir adım', desc: 'Ay’a git ve yüzeyine in. Oraya bugüne dek yalnızca on iki insan ayak bastı.', hint: 'Ay’a dokunup rotanı çiz; yaklaşınca iniş düğmesi belirir.', body: 'moon', progress: landed('moon'), reward: 'Bastığın toz milyarlarca yıldır burada. Ayak izin de milyonlarca yıl kalabilir.' },
  { id: 'kartal', title: 'Kartal burada', desc: 'Apollo 11’in geride bıraktığı iniş kademesini bul ve tara.', hint: 'İndiğin yerin kuzeyindeki ince ışığa yürü, sonra “Tara”ya bas.', body: 'moon', progress: scanned('moon-eagle'), reward: 'İki insan burada 21 saat 36 dakika kaldı. Üçüncüsü, Collins, yukarıda tek başına bekledi.' },
  { id: 'mars-firtina', title: 'Kızıl toz', desc: 'Mars’a in ve havaya kalkan tozu izle: bir hortum ya da ufku yutan bir fırtına.', hint: 'Mars’ta biraz bekle. Toz ortalığı kaplarsa gemiye yakın dur.', body: 'mars', events: ['dustdevil', 'duststorm'], progress: watched('mars', 'dustdevil', 'duststorm'), reward: 'Mars’ta rüzgâr hızlı ama incedir: Fırtınanın ortasında bile ancak bir esinti hissedersin.' },
  { id: 'mavi-gun-batimi', title: 'Mavi gün batımı', desc: 'Mars’ta Güneş’in batışını seyret. Dünya’dakinin tersine, ufuk maviye boyanır.', hint: 'Yüzünü Güneş’e dön ve bekle.', body: 'mars', events: ['bluesunset'], progress: watched('mars', 'bluesunset'), reward: 'Aynı Güneş, bambaşka bir akşam. İnce toz maviyi Güneş’in çevresinde topluyor.' },
  { id: 'venus', title: 'Cehennemde iki dakika', desc: 'Venüs’e in ve 120 saniye hayatta kal. Orada kurşun erir, hava insanı ezer.', hint: 'Giysin zayıflarsa geminin yanına dön; orada onarılır.', body: 'venus', progress: stay('venus', 120), reward: 'Venera 13 burada 127 dakika dayanmıştı. Ona şimdi biraz daha saygı duyuyorsun.' },
  { id: 'jupiter', title: 'Devin içine', desc: 'Jüpiter’in bulutlarına dal ve dev girdabı içeriden gör.', hint: 'Bulutların arasında uç; çok derine inme, basınç gemini ezer.', body: 'jupiter', events: ['storm'], progress: watched('jupiter', 'storm'), reward: 'Burada ayak basılacak bir yer yok. Yalnızca aşağıya, karanlığa doğru uzanan bir gökyüzü var.' },
  { id: 'super-yildirim', title: 'Süper yıldırım', desc: 'Bir dev gezegenin bulutlarında gece gibi karanlığı yaran süper yıldırımı yakala.', hint: 'Jüpiter, Satürn ya da Neptün’ün bulutlarında bekle.', body: ['jupiter', 'saturn', 'neptune'], events: ['superbolt'], progress: watched(['jupiter', 'saturn', 'neptune', 'hd189733b'], 'superbolt'), reward: 'Voyager 1, 1979’da Jüpiter’in gece yüzünde bu ışıkları gördü. Şimdi sen de gördün.' },
  { id: 'io', title: 'Ateşin uydusu', desc: 'Io’ya in ve bir yanardağ patlamasına tanık ol.', hint: 'Lav bombaları düşerken açıkta durma.', body: 'io', events: ['volcano', 'plume'], progress: watched('io', 'volcano', 'plume'), reward: 'Jüpiter’in çekimi bu küçük dünyayı durmadan yoğuruyor. Sıcaklığı Güneş’ten değil, bu gerilimden geliyor.' },
  { id: 'halkalar', title: 'Halkaların altında', desc: 'Satürn’ün bulutlarına dal ve başını kaldırıp halkalara içeriden bak. 25 saniye boyunca seyret.', hint: 'Bulut tepelerine yakın kal ve yukarı bak.', body: 'saturn', progress: stay('saturn', 25), reward: 'Cassini, 13 yıllık yolculuğunu bu gökyüzünde yanarak bitirdi. Son ana kadar veri gönderdi.' },
  { id: 'enceladus', title: 'Buzdan çeşmeler', desc: 'Enceladus’a in ve uzaya fışkıran gayzerlerin arasında dur.', hint: 'Zıplarken dikkat et: Burada yarım metrelik zıplayış 40 metreyi aşar.', body: 'enceladus', events: ['geyser'], progress: watched('enceladus', 'geyser'), reward: 'Bu su, karanlık bir okyanustan geliyor. İçinde yaşam için gereken pek çok madde bulundu.' },
  { id: 'titan', title: 'Ağır çekim yağmur', desc: 'Titan’a in ve metan yağmurunun altında dur.', hint: 'Damlalar kar taneleri gibi yavaş düşer; yukarı bak.', body: 'titan', events: ['methanerain'], progress: watched('titan', 'methanerain'), reward: 'Nehirler, göller, yağmur... Dünya’ya en çok benzeyen yer, −179 °C’lik bir uydu.' },
  { id: 'elmas', title: 'Elmas yağmuru', desc: 'Uranüs ya da Neptün’ün derinliklerinde elmas yağmuruna yakalan.', hint: 'Bulutların içinde bekle ve ışıltıları izle.', body: ['uranus', 'neptune'], events: ['diamondrain'], progress: watched(['uranus', 'neptune'], 'diamondrain'), reward: 'Buraya bugüne dek yalnızca bir araç uğradı: Voyager 2. O da durmadan geçip gitti.' },
  { id: 'pluton', title: 'Plüton’un kalbi', desc: 'Plüton’a in, kalbini oluşturan azot buzunun hücrelerini bul ve tara.', hint: 'İnce ışıkları izle; “azot hücreleri” yazanı ara.', body: 'pluto', progress: scanned('pluto-heart'), reward: 'Plüton’u 1930’da bulan Clyde Tombaugh’un külleri, New Horizons’la bu kalbin üzerinden geçti.' },
  { id: 'gunes', title: 'Güneş’e dokunmak', desc: 'Güneş’in yüzeyi üzerinde 30 saniye uç.', hint: 'Yüksekten uç; ısı kalkanın alçakta çabuk tükenir.', body: 'sun', progress: stay('sun', 30), reward: 'Yüzünü ısıtan ışık buradan sekiz dakika önce ayrılır. Ama enerjisi çekirdekten çıkmak için on binlerce yıl harcamıştır.' },
  { id: 'trappist', title: 'Başka bir bahçe', desc: 'TRAPPIST-1 sistemine sıçra, 1e gezegenine in ve ışıldayan bitkilerden birini tara.', hint: 'Haritadan yıldız sistemini seçip sıçrama yap.', body: 'trappist1e', progress: (F) => LANDMARKS.trappist1e.some((x) => x.kind === 'yaşam' && F.scanned[x.id]) ? 1 : F.landed.trappist1e ? .5 : 0, reward: 'Bu bitkiler bir hayal. Ama gezegen gerçek ve belki de bir yerlerde, gerçek bir bahçe var.' },
  { id: 'cam-yagmuru', title: 'Yatay yağan cam', desc: 'HD 189733 b’nin mavi bulutlarına gir ve cam yağmurunu gör.', hint: 'Bu gezegen geminin gövdesini aşındırır; uzun kalma.', body: 'hd189733b', events: ['glassrain'], progress: watched('hd189733b', 'glassrain'), reward: 'Uzaktan bir okyanus gibi masmavi. Yakından, ses hızının yaklaşık yedi katıyla savrulan cam.' },
  { id: 'atarca', title: 'Kozmik deniz feneri', desc: 'Yengeç Bulutsusu’na sıçra ve merkezdeki atarcaya yaklaş.', hint: 'Haritadan Yengeç Bulutsusu’nu seç, sonra parlak merkeze uç.', progress: (F) => F.close.crab ? 1 : F.sys.crab ? .5 : 0, reward: 'Çinli gökbilimciler 1054’te bu yıldızın patlayışını gündüz gözüyle gördü. Kalbi hâlâ saniyede 30 kez atıyor.' },
  { id: 'sgra', title: 'Sonsuz ufuk', desc: 'Galaksinin merkezine sıçra ve Sagittarius A*’ya, ışığın geri dönemediği sınıra yaklaş.', hint: 'Haritadan Galaksi Merkezi’ni seç. Yavaş yaklaş ve bak.', progress: (F) => F.close.sgra ? 1 : F.sys.sgra ? .5 : 0, reward: ENDING.reward },
];

class Seen extends Array { // {id,t,...} kayıtları; Set gibi has/size, metin olarak id
  static get [Symbol.species]() { return Array; }
  has(id) { return this.some((e) => e.id === id); }
  get size() { return this.length; }
  note(e) { const o = this.find((x) => x.id === e.id && (e.body === undefined || x.body === e.body)); if (o) { o.n = (o.n || 1) + 1; return false; } this.push({ t: Date.now(), n: 1, ...e }); return true; }
}
const blank = () => ({ v: 1, last: 'sol', played: false, F: { flown: 0, landed: {}, scanned: {}, watch: {}, stay: {}, close: {}, sys: {} }, done: {}, cur: 0, intro: false, ended: false, stats: { spaceKm: 0, surfaceKm: 0, lightYears: 0, scans: 0, landings: 0, emergencies: 0, seconds: 0 }, codex: { bodies: [], items: [], events: [] } });

export function createMissions(ctx) {
  const { bus, state, store } = ctx, vitals = { suit: 1, oxygen: 1, temp: 21 };
  let S, F, codex, dirty = 0, announced = null, startIn = 2.5, arriveT = 0, triggerWait = AUTO, triggerN = 0, emergency = 0, alarmT = 0, danger = 0, lastX = null, lastZ = 0, lastY = 0, lastWhere = '', rank = '', pendSpace = null, exposure = 0, wrote = 0;
  const warned = {}, active = new Set(), ending = createEnding(ctx);

  function load(raw) {
    const b = blank(), r = raw && raw.v === 1 ? raw : b; S = { ...b, ...r, F: { ...b.F, ...r.F }, stats: { ...b.stats, ...r.stats } }; F = S.F;
    codex = { bodies: Seen.from(r.codex?.bodies || []), items: Seen.from(r.codex?.items || []), events: Seen.from(r.codex?.events || []) }; S.codex = codex; rank = rankOf();
  }
  const save = () => { if (!dirty) dirty = 1.5; };
  const flush = () => { dirty = 0; store.set('missions', S); };
  const points = () => Object.keys(S.done).length * 12 + codex.bodies.length * 5 + S.stats.scans * 2 + codex.events.length * 2;
  const rankOf = () => { const p = points(); let r = RANKS[0][1]; for (const [n, name] of RANKS) if (p >= n) r = name; return r; };
  const toast = (text, kind) => bus.emit('toast', { text, kind });

  const list = CAMPAIGN.map((m) => ({ id: m.id, title: m.title, desc: m.desc, hint: m.hint, reward: m.reward, check: () => m.progress(F) >= 1, get progress() { return S.done[m.id] ? 1 : m.progress(F); }, get done() { return !!S.done[m.id]; } }));
  const currentIndex = () => { for (let i = 0; i < list.length; i++) if (!S.done[list[i].id]) return i; return -1; };
  load(store.get('missions', null));
  let cur = currentIndex();

  // Tamamlanan görevleri işle; sıradan bağımsız
  function evaluate() {
    for (let i = 0; i < list.length; i++) { const m = list[i]; if (S.done[m.id] || !m.check()) continue; S.done[m.id] = Date.now(); bus.emit('mission:done', { mission: m, reward: m.reward }); if (m.id === 'sgra') { S.ended = true; ending.play(); } else toast(m.reward); save(); }
    const n = currentIndex(); if (n !== cur) { cur = n; startIn = 5; triggerWait = AUTO; triggerN = 0; if (n < 0 && !S.allDone) { S.allDone = true; toast('Bütün görevler tamam. Evren hâlâ önünde; dilediğin yere git.', 'good'); } }
    const r = rankOf(); if (r !== rank) { rank = r; toast(`Yeni rütben: ${r}`, 'good'); }
  }

  // ---- olay yolu ----
  const seeBody = (id) => { if (id && ctx.BODIES[id] && codex.bodies.note({ id })) save(); };
  const offs = [
    bus.on('space:enter', (e) => { pendSpace = e; }), // menü sahnesi de bunu yayar; kip bir sonraki güncellemede bellidir
    bus.on('menu', () => { pendSpace = null; flush(); }),
    bus.on('near', (b) => { if (state.mode === 'space' && b?.id && ctx.ship && state.nearDist < b.radius * 4) seeBody(b.id); }),
    bus.on('surface:enter', ({ body }) => { if (!body) return; pendSpace = null; S.played = true; S.last = state.systemId || S.last; F.landed[body.id] = (F.landed[body.id] || 0) + 1; S.stats.landings++; seeBody(body.id); arriveT = 0; triggerWait = AUTO; triggerN = 0; active.clear(); lastX = null; exposure = 0; emergency = 0; save(); }),
    bus.on('launch', () => { active.clear(); lastX = null; save(); }),
    bus.on('warp:start', ({ system }) => { const d = parseFloat(String(system?.distance || '').replace('.', '').replace(',', '.')); if (d > 0) S.stats.lightYears += d; save(); }),
    bus.on('scan', ({ item }) => { if (!item) return; const id = item.id ?? item.name; if (!F.scanned[id]) { F.scanned[id] = 1; S.stats.scans++; } const d = findLandmark(id); codex.items.note({ id, name: item.name || d?.name, info: item.info || d?.info, kind: item.kind || d?.kind, body: state.body?.id || d?.body || null }); save(); }),
    bus.on('collect', ({ item }) => { if (!item) return; const id = item.id ?? item.name; if (id && codex.items.note({ id, name: item.name || id, info: item.info || '', kind: item.kind || 'numune', body: state.body?.id || null })) save(); }),
    bus.on('event:start', (e) => { if (!e?.name || !state.body) return; active.add(e.name); const k = state.body.id + ':' + e.name; F.watch[k] = Math.max(F.watch[k] || 0, .01); codex.events.note({ id: e.name, body: state.body.id }); save(); }),
    bus.on('alarm', (e) => { if (e?.type === 'lava' && !emergency) { vitals.suit = Math.max(0, vitals.suit - .12); exposure = 2.5; } }), // gezgin lava değdi
    bus.on('event:end', (e) => { if (!active.delete(e?.name) || !state.body) return; const k = state.body.id + ':' + e.name; if (F.watch[k]) F.watch[k] = WATCH; }), // kısa olay da görülmüş sayılır
  ];
  if (typeof addEventListener === 'function') { addEventListener('pagehide', flush); }

  // ---- yaşam destek ----
  function warn(key, on, off, val, text, type) { if (val < on && !warned[key]) { warned[key] = true; bus.emit('alarm', { type }); toast(text, 'warn'); } else if (val > off) warned[key] = false; }
  function evacuate(cause) {
    emergency = .01; S.stats.emergencies++; bus.emit('emergency', { cause }); toast(cause === 'oxygen' ? 'Oksijen bitti. Acil tahliye: Gemi seni alıyor.' : state.mode === 'surface' ? 'Giysi dayanmadı. Acil tahliye: Gemi seni alıyor.' : 'Gövde dayanmadı. Acil tahliye başladı.', 'warn'); leave();
  }
  function leave() { if (state.mode === 'space') ctx.game?.warp(state.systemId || 'sol'); else ctx.game?.launch(); }

  function life(dt) {
    const b = state.body, surf = state.surface, mode = state.mode; let goal = 0, sheltered = true, loss = 0, target = 21;
    if (mode === 'surface' && b) {
      const ex = surf?.explorer, p = ex?.position, sp = ex?.shipPosition, sf = b.surface || {};
      sheltered = !!p && Math.hypot(p.x - (sp?.x ?? 0), p.z - (sp?.z ?? 0)) < 15;
      const breathable = b.id === 'earth';
      if (sheltered || breathable) vitals.oxygen = Math.min(1, vitals.oxygen + dt / 10); else vitals.oxygen = Math.max(0, vitals.oxygen - dt / 720);
      const night = surf?.env?.u?.uNight?.value || 0, day = sf.tempC ?? 0; target = sheltered ? 21 : day + ((NIGHT[b.id] ?? day) - day) * night;
      const hz = surf?.events?.hazard; if (hz && hz.level > .02) loss = hz.level * (RATE[hz.type] ?? .016) * (sheltered ? .25 : 1);
    } else if (mode === 'atmo' && b) {
      vitals.oxygen = Math.min(1, vitals.oxygen + dt / 10); target = b.clouds?.tempC ?? 5500; const hz = surf?.cloud?.hazard; if (hz && hz.level > .02) loss = hz.level * (RATE[hz.type] ?? .016) * .6;
    } else {
      vitals.oxygen = Math.min(1, vitals.oxygen + dt / 8);
      const c = state.near, k = c?.def?.kind; if (mode === 'space' && c && !state.warping && (k === 'star' || k === 'blackhole' || k === 'pulsar')) { const q = state.nearDist / c.radius, lim = k === 'pulsar' ? 3 : k === 'blackhole' ? 2.2 : .45; if (q < lim) { loss = .012 * (1 - q / lim); goal = .5 * (1 - q / lim); } }
    }
    vitals.temp = damp(vitals.temp, target, .35, dt);
    if (loss > .0004) { exposure = 2.5; vitals.suit = Math.max(0, vitals.suit - loss * dt); } else { exposure -= dt; if (exposure <= 0) vitals.suit = Math.min(1, vitals.suit + dt * (sheltered ? .06 : .02)); }
    warn('ox1', .3, .4, vitals.oxygen, 'Oksijen azalıyor. Gemiye dön.', 'oxygen'); warn('ox2', .12, .2, vitals.oxygen, 'Oksijen bitmek üzere!', 'oxygen');
    const hull = mode === 'surface' ? 'Giysi' : 'Gövde'; warn('su1', .45, .6, vitals.suit, `${hull} hasar alıyor. ${mode === 'surface' ? 'Sığınacak bir yer bul ya da gemiye dön.' : 'Buradan uzaklaş.'}`, 'suit'); warn('su2', .18, .3, vitals.suit, `${hull} neredeyse tükendi. Hemen uzaklaş!`, 'suit');
    goal = Math.max(goal, clamp(loss * 22) * .55, vitals.suit < .3 ? (.3 - vitals.suit) * 2.4 : 0, vitals.oxygen < .15 ? (.15 - vitals.oxygen) * 4.5 : 0);
    alarmT -= dt; if (alarmT <= 0 && (vitals.suit < .15 || vitals.oxygen < .08)) { alarmT = 3.5; bus.emit('alarm', { type: vitals.suit < .15 ? 'suit' : 'oxygen' }); }
    if (vitals.oxygen <= 0) evacuate('oxygen'); else if (vitals.suit <= 0) evacuate('suit');
    return clamp(goal);
  }

  function travel(dt) { // yol ölçümü
    let p, km; if (state.mode === 'surface') { p = state.surface?.explorer?.position; km = .001; } else if (state.mode === 'atmo') { p = ctx.ship?.position; km = .001; } else if (state.mode === 'space' && !state.warping) { p = ctx.ship?.position; km = KM_UNIT; }
    const w = state.mode + (state.body?.id || state.systemId); if (!p || w !== lastWhere) { lastX = null; lastWhere = w; if (!p) return; }
    if (lastX !== null) { const d = Math.hypot(p.x - lastX, p.y - lastY, p.z - lastZ); if (d > 1e-4 && d < 4000 * Math.max(dt, .016) + 5) { if (km > 1) { F.flown += d; S.stats.spaceKm += d * km; } else S.stats.surfaceKm += d * km; } }
    lastX = p.x; lastY = p.y; lastZ = p.z;
  }

  let evalT = 0;
  function update(dt) {
    if (pendSpace && state.mode === 'space') { const e = pendSpace; pendSpace = null; S.played = true; S.last = e.system?.id || state.systemId || S.last; F.sys[S.last] = 1; if (emergency) { emergency = 0; } vitals.suit = Math.max(vitals.suit, .6); vitals.oxygen = Math.max(vitals.oxygen, .5); active.clear(); lastX = null; save(); }
    else if (pendSpace && state.mode === 'menu') pendSpace = null;
    if (state.mode === 'menu' || !(dt > 0)) { if (state.mode === 'menu') { if (danger) ctx.fx.danger = danger = 0; ending.stop(); } return; }
    ending.update(dt); S.stats.seconds += dt; travel(dt);
    const id = state.body?.id, inWorld = state.mode === 'surface' || state.mode === 'atmo';
    if (inWorld) { arriveT += dt; F.stay[id] = (F.stay[id] || 0) + dt; active.forEach((n) => { F.watch[id + ':' + n] = Math.min(WATCH, (F.watch[id + ':' + n] || 0) + dt); }); }
    else if (state.mode === 'space' && state.near && !state.warping) { const n = state.near, r = (state.nearDist + n.radius) / n.radius; if (r < 3) { if (!F.close[n.id]) save(); F.close[n.id] = 1; } else if (n.id === 'crab' && r < 6) F.close.crab = 1; if (r < 4) seeBody(n.id); }
    // yaşam destek
    let goal = 0; if (emergency) { emergency += dt; vitals.suit = Math.min(1, vitals.suit + dt * .2); vitals.oxygen = Math.min(1, vitals.oxygen + dt * .2); if (emergency > 2.5) { emergency = .01; if (state.mode !== 'space') leave(); else emergency = 0; } } else if (state.mode !== 'entry') goal = life(dt);
    danger = damp(danger, goal, 3, dt); if (danger < .003) danger = 0; { const other = state.mode === 'space' && ctx.fx.danger !== wrote ? ctx.fx.danger : 0; ctx.fx.danger = wrote = Math.max(other, danger); } // uzayda gemi de kendi payını yazar
    if ((evalT -= dt) <= 0) { evalT = .25; evaluate(); }
    // sıradaki görevi duyur; beklenen olayı gerekiyorsa çağır
    const c = CAMPAIGN[cur]; if (c && announced !== c.id && (startIn -= dt) <= 0) { announced = c.id; bus.emit('mission:start', { mission: list[cur] }); }
    if (c?.events && inWorld && [].concat(c.body).includes(id)) { if (c.events.some((e) => active.has(e))) triggerWait = 20; else if (arriveT > 5 && (triggerWait -= dt) <= 0) { triggerWait = 25; ctx.game?.trigger(c.events[triggerN++ % c.events.length]); } } 
    if (dirty && (dirty -= dt) <= 0) flush();
  }

  const stats = { get km() { return S.stats.spaceKm + S.stats.surfaceKm; }, get spaceKm() { return S.stats.spaceKm; }, get surfaceKm() { return S.stats.surfaceKm; }, get lightYears() { return S.stats.lightYears; }, get scans() { return S.stats.scans; }, get landings() { return S.stats.landings; }, get emergencies() { return S.stats.emergencies; }, get seconds() { return S.stats.seconds; }, get missions() { return Object.keys(S.done).length; }, get rank() { return rankOf(); }, get points() { return points(); } };
  return {
    vitals, list, stats, update, ending, ranks: RANKS.map((r) => r[1]),
    get current() { return cur < 0 ? null : list[cur]; }, get codex() { return codex; }, get hasSave() { return S.played; }, get lastSystem() { return S.last; },
    resume() { ctx.game.start(ctx.SYSTEMS[S.last] ? S.last : 'sol'); },
    reset() { load(null); vitals.suit = vitals.oxygen = 1; vitals.temp = 21; cur = 0; announced = null; startIn = 2.5; store.set('scanned', []); flush(); },
    dispose() { offs.forEach((f) => f()); ending.stop(); },
  };
}
