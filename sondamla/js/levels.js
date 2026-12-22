// The five places. Ground is a list of corners [x, y]; a pit is a corner far below. Everything is in pixels of a 720 high view.
const PIT = 1400;
function groundOf(pts) {
  return x => { if (x <= pts[0][0]) return pts[0][1]; for (let i = 1; i < pts.length; i++) if (x <= pts[i][0]) { const [a, b] = pts[i - 1], [c, d] = pts[i], t = (x - a) / (c - a); return c - a < 20 ? (t < .5 ? b : d) : lerp(b, d, smooth(t)); } return pts[pts.length - 1][1]; };
}
const PEARLS = [ // Turkish, English
  ["Balıkçı Rıza’nın yüzüğü bir sabah denize düştü. Deniz onu yıllarca, bir gün geri vermek için sakladı.", "Rıza the fisherman lost his ring to the sea one morning. The sea kept it for years, meaning to give it back."],
  ["Bir çocuk şişeye mektup koydu: “Cevap yazma, sadece oku.” Deniz okudu.", "A child put a letter in a bottle: “Don't write back, just read.” The sea read it."],
  ["Yosunlar rüzgârı hiç görmedi. Akıntıyı rüzgâr sandılar, yine de dans ettiler.", "The kelp had never seen the wind. It took the current for wind, and danced anyway."],
  ["Bir dalgıç burada bir ahtapotla el sıkıştı. İkisi de kimseye anlatmadı.", "A diver once shook hands with an octopus here. Neither of them ever told anyone."],
  ["Deniz, fırtınada kaybettiği yirmi üç kişinin adını ezbere bilir. Her gece sayar.", "The sea knows by heart the names of the twenty-three it lost in the storm. It counts them every night."],
  ["Balina, nefes alsın diye yavrusunu üç gün sırtında taşıdı.", "The whale carried her calf on her back for three days so that it could breathe."],
  ["Deniz ayı kıskanırdı. Herkes ona bakıyordu.", "The sea was jealous of the moon. Everyone looked at it."],
  ["Annen her sabah kıyıya iner, suya günaydın derdi.", "Every morning your mother came down to the shore and wished the water good morning."],
  ["Dip’te bir çan var. En güzel sesini kimse çalmadığında çıkarır.", "There is a bell in the Deep. It sounds most beautiful when no one is ringing it."],
  ["Baban o gece denize bir ad fısıldadı. Senin adını, senden önce deniz duydu.", "That night your father whispered a name to the sea. It heard your name before you did."],
  ["Bu fıçıda tuz vardı. Deniz onu geri istedi, liman vermedi. Bir hafta küs kaldılar.", "This barrel held salt. The sea asked for it back, the harbour refused. They did not speak for a week."],
  ["Bir denizatı burada bir yosuna âşık oldu. Yosun fark etmedi ama her gün ona doğru eğildi.", "A seahorse fell in love with a strand of kelp here. The kelp never noticed, yet leaned toward it every day."],
  ["Çarşının saati, deniz geldiğinde dördü çeyrek geçiyordu. Balıklar hâlâ o saatte toplanır.", "The market clock read a quarter past four when the sea arrived. The fish still gather at that hour."],
  ["Fırıncının kedisi denize kızgındı. Deniz her sabah kapısına bir balık bıraktı.", "The baker's cat was angry with the sea. Every morning the sea left a fish at its door."],
  ["Annen bu çana ilk kez altı yaşında vurdu. Sonra özür diledi.", "Your mother first rang this bell when she was six. Then she apologised to it."],
];
const NEED = 10;                                 // pearls that open the third ending
const LEVELS = [
  { id: 'kiyi', name: ["Kuru Kıyı", "The Dry Shore"], no: ["Birinci bölüm", "Chapter one"], W: 7000, start: 240, exit: 6760, music: 'kiyi', amb: { ruzgar: .5 }, step: 'kum',
    g: [[0, 560], [700, 560], [1000, 592], [1500, 575], [1900, 590], [2060, 590], [2076, 300], [2500, 288], [2745, 330], [2760, PIT], [3180, PIT], [3192, 400], [3600, 430], [4000, 520], [4500, 540], [5000, 520], [5400, 560], [5414, PIT], [5930, PIT], [5944, 470], [6600, 455], [7000, 520]],
    plat: [[1180, 500, 170, 'tahta'], [5560, 430, 150, 'deniz'], [5750, 350, 130, 'deniz'], [2905, 330, 160, 'deniz'], [3760, 330, 190, 'deniz']],
    props: [['iskele', 560, 10, 1.05], ['ev', 130, 8, 1], ['ev', 880, 14, .86, { flip: 1, seed: 2 }], ['tekne', 1290, 14, 1.1], ['samandira', 1660, 6, 1], ['aglar', 1770, 8, .9], ['kaya', 2210, 20, .55], ['samandira', 2420, 6, .8, { flip: 1 }], ['batik', 4020, 60, 1], ['capa', 3420, 26, 1.1], ['mercan', 3320, 6, .8], ['tekne', 4800, 10, 1.25, { flip: 1, seed: 3 }], ['mercan', 5240, 6, 1], ['kemer', 6380, 40, .8], ['mercan', 6100, 8, .9, { seed: 4 }]],
    lamps: [[2330, 210], [3520, 220], [5160, 220], [6120, 200]], pearls: [[3850, 250, 0], [5690, 215, 1]], drops: [[2960, 240], [5820, 300]], kelp: .5, jelly: [], thirsty: [],
    far: [['fener', 2600, .5], ['ev', 900, .34], ['batik', 1700, .32, 10]], mid: [['batik', 1500, .5, 20], ['kaya', 620, .5, 20], ['ev', 1300, .55]], close: [['tekne', 1100, .8, 20], ['kaya', 700, .6, 40], ['aglar', 1500, .8, 10]] },
  { id: 'yosun', name: ["Yosun Ormanı", "The Kelp Forest"], no: ["İkinci bölüm", "Chapter two"], W: 7300, start: 160, exit: 7060, music: 'yosun', amb: { ruzgar: .3 }, step: 'kum',
    g: [[0, 520], [900, 542], [1300, 520], [1700, 560], [2300, 540], [2316, PIT], [3350, PIT], [3366, 520], [4000, 540], [4500, 560], [4700, 560], [4714, 250], [5200, 240], [5214, -40], [5700, -50], [5900, 0], [5914, PIT], [6370, PIT], [6384, 120], [6800, 170], [7300, 200]],
    plat: [[2480, 470, 120, 'kaya'], [2960, 400, 120, 'deniz'], [4010, 360, 180, 'deniz'], [4300, 250, 150, 'kaya'], [6060, -90, 140, 'deniz']],
    props: [['yosun', 260, 20, 1], ['yosun', 560, 20, .8, { seed: 2, flip: 1 }], ['yosun', 1010, 20, 1.1, { seed: 3 }], ['kaya', 1220, 30, .7], ['yosun', 1400, 20, .9, { seed: 4 }], ['mercan', 1640, 8, 1.2], ['yosun', 1880, 20, 1.1, { seed: 5, flip: 1 }], ['yosun', 2180, 20, .85, { seed: 6 }], ['capa', 3480, 26, 1.2], ['yosun', 3640, 20, 1, { seed: 2 }], ['batik', 4060, 80, .8, { flip: 1 }], ['yosun', 4460, 20, 1.15, { seed: 3, flip: 1 }], ['yosun', 4900, 20, .9, { seed: 4 }], ['mercan', 5090, 8, 1], ['kaya', 5330, 26, .8, { seed: 3 }], ['yosun', 5620, 20, .8, { seed: 5 }], ['yosun', 6560, 20, 1, { seed: 6, flip: 1 }], ['kemer', 6990, 40, .9]],
    lamps: [[2140, 210], [3520, 220], [4600, 230], [5480, 210], [6480, 190]], pearls: [[2700, 180, 2], [4375, 60, 3], [6130, -260, 4]], drops: [[2620, 320], [3180, 300], [4705, 330], [5205, 90]], kelp: 1, jelly: [[2700, 430], [3180, 440], [6240, 40]], thirsty: [1560, 3900, 4330, 5000, 6780],
    far: [['yosun', 170, .55, 10]], mid: [['yosun', 240, .8, 20], ['kaya', 900, .6, 20]], close: [['yosun', 420, 1, 40], ['kaya', 900, .7, 40]] },
  { id: 'balina', gates: [{ id: 't1', x: 5120, kind: 'tuz' }], name: ["Şarkısını Unutan", "The One Who Forgot Its Song"], no: ["Üçüncü bölüm", "Chapter three"], W: 5700, start: 160, exit: 5500, music: 'balina', amb: { ruzgar: .22, derinlik: .3 }, step: 'tas',
    g: [[0, 440], [600, 470], [1100, 560], [2200, 572], [3400, 556], [4600, 560], [4890, 548], [4906, -300], [5700, -330]],
    plat: [[2250, 330, 170, 'kaya'], [2520, 110, 160, 'deniz'], [2720, -110, 520, 'kaya'], [3330, 80, 150, 'deniz'], [3560, 300, 160, 'kaya'], [4130, 235, 330, 'kemik']],
    props: [['kaya', 620, 30, .8], ['mercan', 900, 8, 1], ...[0, 1, 2, 3, 4, 5, 6, 7].map(i => ['kaburga', 1520 + i * 350, 26, 1.02, { flip: 0, seed: i + 1 }]), ['kafatasi', 4300, 34, 1], ['capa', 1250, 26, 1]],
    front: [0, 1, 2].map(i => ['kaburga', 1900 + i * 1050, 120, 1.25, { seed: i + 11 }]),
    lamps: [[1980, 200], [2990, 230, -110], [4300, 210, 235]], pearls: [[2400, 215, 5], [3400, -40, 6], [1180, 330, 7]], drops: [[2590, 10], [3420, 200], [2140, 420]], kelp: .35, jelly: [[2130, 400], [3300, 330], [3900, 330]], thirsty: [2480, 3080, 3800],
    far: [['kaburga', 150, .62, 20], ['kemer', 1100, .5, 20]], mid: [['kaburga', 230, .95, 30], ['kafatasi', 1700, .7, 30]], close: [['kaya', 640, .8, 50]] },
  { id: 'carsi', name: ["Batık Çarşı", "The Drowned Market"], no: ["Dördüncü bölüm", "Chapter four"], W: 8300, start: 160, exit: 8040, music: 'yosun', amb: { ruzgar: .45 }, step: 'tas',
    g: [[0, 520], [700, 530], [716, 400], [1300, 390], [1316, 520], [1900, 540], [1914, PIT], [2500, PIT], [2514, 480], [3200, 480], [3216, 230], [3900, 220], [3916, 480], [4700, 500], [4714, PIT], [5500, PIT], [5514, 460], [6400, 470], [7100, 480], [7116, 340], [8300, 330]],
    plat: [[1950, 430, 120, 'kirik'], [2140, 395, 120, 'kirik'], [2330, 430, 120, 'kirik'], [4860, 420, 130, 'zincir', [80, .9, 0]], [5180, 380, 130, 'zincir', [100, .8, 2]], [3420, 20, 160, 'deniz'], [7620, 190, 150, 'kirik']],
    props: [['konak', 300, 14, 1], ['lamba', 560, 6, 1], ['tezgah', 960, 8, 1], ['konak', 1180, 14, .8, { flip: 1, seed: 2 }], ['lamba', 1520, 6, 1], ['cesme', 1700, 10, 1], ['konak', 2900, 14, 1, { seed: 3 }], ['lamba', 3320, 6, 1], ['kule', 3630, 16, .95], ['tezgah', 4020, 8, 1, { seed: 2, flip: 1 }], ['mercan', 4280, 8, 1], ['konak', 5640, 14, .85, { seed: 4 }], ['konak', 6100, 14, 1.05, { flip: 1, seed: 5 }], ['cesme', 6580, 10, .9], ['kule', 7240, 16, .8], ['lamba', 7560, 6, 1], ['tekne', 7850, 12, .9]],
    lamps: [[1000, 200], [1780, 200], [2640, 200], [4090, 200], [5620, 200], [7300, 200]], pearls: [[2200, 170, 12], [3500, -60, 13], [5180, 170, 14]], drops: [[2230, 330], [5110, 280]], kelp: .5, jelly: [[2430, 420], [4960, 470]], thirsty: [1420, 4230, 4420, 7700],
    boxes: [[2790, 'sandik']], plates: [[3500, 'c1']], wheels: [[4330, 350, 'c2', .5]], chimes: [{ id: 'c3', kind: 'can', order: [0, 2, 1, 3, 2, 4], shells: [[5790, 405], [6010, 405], [6230, 405], [6450, 410], [6670, 412]] }],
    gates: [{ id: 'c1', x: 3780 }, { id: 'c2', x: 4600 }, { id: 'c3', x: 6930 }, { id: 't2', x: 7470, kind: 'tuz' }],
    far: [['konak', 330, .55, 10], ['kule', 900, .6, 10]], mid: [['konak', 420, .85, 20], ['kule', 1400, .75, 20]], close: [['tezgah', 800, .9, 20], ['kemer', 1300, .6, 30]] },
  { id: 'dip', dark: 1, name: ["Dip", "The Deep"], no: ["Beşinci bölüm", "Chapter five"], W: 9100, start: 160, exit: 8800, music: 'derin', amb: { derinlik: .8, dip_ugultu: .25 }, step: 'tas',
    g: [[0, 300], [500, 320], [900, 480], [1500, 620], [2200, 640], [2900, 640], [2914, PIT], [3290, PIT], [3304, 600], [3900, 640], [4300, 560], [4312, 420], [4700, 430], [4714, PIT], [5190, PIT], [5204, 520], [5900, 600], [6300, 640], [6312, 440], [6700, 440], [6714, PIT], [7260, PIT], [7274, 500], [7900, 520], [8300, 480], [9100, 470]],
    plat: [[3560, 500, 170, 'kaya'], [4860, 360, 150, 'deniz'], [5480, 440, 180, 'kaya'], [6900, 380, 160, 'deniz']],
    props: [['kaya', 420, 30, .9], ['kemer', 1000, 50, .9], ['kaya', 1700, 40, 1.1, { seed: 3 }], ['capa', 2050, 26, 1.4], ['batik', 2500, 90, .8], ['kaya', 3420, 30, .7, { seed: 4 }], ['mercan', 4000, 8, 1.2], ['kemer', 4500, 40, .6], ['kaya', 5330, 30, .8, { seed: 5 }], ['kafatasi', 5900, 60, .7], ['kaya', 6500, 30, .6], ['mercan', 7400, 8, 1.2, { seed: 3 }], ['kaya', 7700, 30, .8, { seed: 2 }], ['fener', 8820, 20, 1.05]],
    lamps: [[1350, 200], [2150, 220], [8250, 230]], pearls: [[760, 160, 8], [4930, 210, 9]], drops: [[3080, 440], [4400, 300], [4990, 250], [5570, 350], [6360, 320], [6980, 280], [7150, 330]], kelp: .3, jelly: [[1150, 330], [1800, 420], [600, 130]], thirsty: [1650],
    far: [['kaya', 260, .8, 20]], mid: [['kaya', 360, 1, 30], ['kemer', 1200, .8, 30]], close: [['kaya', 520, 1, 60]] },
  { id: 'fener', name: ["Son Damla", "The Last Drop"], no: ["Son bölüm", "Last chapter"], W: 2300, start: 200, exit: 99999, music: 'isik', amb: { ruzgar: .35 }, step: 'tas',
    g: [[0, 470], [500, 480], [760, 500], [2300, 500]], plat: [], props: [['kaya', 120, 40, .7], ['capa', 420, 26, .9], ['fener', 1080, 16, 1], ['ev', 1700, 10, .9, { flip: 1 }], ['mercan', 640, 8, .8]],
    lamps: [], pearls: [], drops: [], kelp: .4, jelly: [], thirsty: [],
    far: [['kaya', 700, .5, 20], ['batik', 1500, .3, 10]], mid: [['tekne', 700, .6, 10], ['kaya', 900, .5, 20]], close: [['tekne', 1100, .9, 20], ['mercan', 500, .8, 10]] },
];

// The puzzle grounds are written on their own (0,0 is the ground where they start) and then opened into a chapter at x.
function widen(id, at, w, B) {
  const D = LEVELS.find(l => l.id === id), y = Math.round(groundOf(D.g)(at)), mv = x => x >= at ? x + w : x, put = a => (B[a] || []).map(([x, v, ...q]) => [x + at, typeof v === 'number' ? v + y : v, ...q]); D.m ||= {}; for (const k in D.m) D.m[k] = mv(D.m[k]); const X = D.X || (x => x); D.X = x => mv(X(x));
  D.g = [...D.g.filter(q => q[0] < at), [at, y], ...B.g.map(([a, b]) => [a + at, b === PIT ? PIT : b + y]), [at + w, y], ...D.g.filter(q => q[0] >= at).map(([a, b]) => [a + w, b])];
  for (const k of ['plat', 'pearls', 'drops', 'jelly', 'wheels']) D[k] = [...(D[k] || []).map(([x, ...q]) => [mv(x), ...q]), ...put(k)];
  for (const k of ['boxes', 'plates']) D[k] = [...(D[k] || []).map(([x, ...q]) => [mv(x), ...q]), ...(B[k] || []).map(([x, ...q]) => [x + at, ...q])];
  D.flows = [...(D.flows || []).map(([x, ...q]) => [mv(x), ...q]), ...(B.flows || []).map(([x, v, ...q]) => [x + at, v + y, ...q])];
  D.lamps = [...D.lamps.map(([x, ...q]) => [mv(x), ...q]), ...(B.lamps || []).map(([x, r, h]) => h === undefined ? [x + at, r] : [x + at, r, h + y])];
  for (const k of ['props', 'front']) D[k] = [...(D[k] || []).map(([n, x, ...q]) => [n, mv(x), ...q]), ...(B[k] || []).map(([n, x, ...q]) => [n, x + at, ...q])];
  D.thirsty = [...D.thirsty.map(mv), ...(B.thirsty || []).map(x => x + at)]; D.gates = [...(D.gates || []).map(o => ({ ...o, x: mv(o.x) })), ...(B.gates || []).map(o => ({ ...o, x: o.x + at }))];
  D.chimes = [...(D.chimes || []), ...(B.chimes || []).map(c => ({ ...c, shells: c.shells.map(([x, h]) => h === undefined ? [x + at] : [x + at, h + y]) }))];
  D.beams = [...(D.beams || []), ...(B.beams || []).map(b => ({ ...b, src: [b.src[0] + at, b.src[1] + y, b.src[2]], mirrors: b.mirrors.map(([a, h, n]) => [a + at, h + y, n]), target: [b.target[0] + at, b.target[1] + y] }))];
  for (const k in B.m || {}) D.m[k] = B.m[k] + at; D.W += w; D.exit = mv(D.exit);
}
// the old harbour: a barrel, a plate, a gate; then a wheel that needs water
widen('kiyi', 3700, 2500, { g: [[560, 0], [576, -128], [1080, -128], [1096, 0]], boxes: [[330, 'fici']], plates: [[850, 'k1']], gates: [{ id: 'k1', x: 1330 }, { id: 'k2', x: 2210 }], wheels: [[1790, -150, 'k2', 4.4]], lamps: [[130, 200], [1510, 200]], pearls: [[850, -400, 10]], m: { fici: 150, cark: 1590 },
  props: [['aglar', 460, 8, .8], ['samandira', 1010, 6, .8], ['capa', 1180, 20, .9], ['tekne', 1990, 12, 1, { seed: 4 }], ['mercan', 2360, 8, .8, { seed: 2 }]] });
// a drop left behind keeps a wheel turning
widen('yosun', 3700, 3000, { g: [[1200, 0], [2000, -8], [2500, 0]], boxes: [[1840, 'sandik']], plates: [[2100, 'y2']], wheels: [[450, -140, 'y1', .5], [1570, -345, 'y2', .5]], gates: [{ id: 'y1', x: 900 }, { id: 'y2', x: 2400 }], flows: [[1500, -640, 140, 640, 0, -1500]], lamps: [[130, 200], [1200, 200], [2570, 200]], pearls: [[1570, -610, 11]], thirsty: [2780], m: { damla: 260, ikili: 1330 },
  props: [['yosun', 260, 20, .9, { seed: 7 }], ['mercan', 640, 8, 1], ['yosun', 1050, 20, 1, { seed: 8, flip: 1 }], ['kaya', 1420, 30, .5], ['yosun', 1960, 20, 1.1, { seed: 9 }], ['yosun', 2690, 20, .9, { seed: 10, flip: 1 }]] });
// a rising current, then four shells that remember a tune
widen('balina', 1150, 2700, { g: [[620, 0], [636, -430], [1250, -436], [1266, 0]], flows: [[430, -580, 150, 590, 0, -1800]], drops: [[505, -120]], chimes: [{ id: 'b1', order: [2, 0, 3, 1], shells: [[1590], [1770], [1950], [2130]] }], gates: [{ id: 'b1', x: 2430 }], lamps: [[150, 200], [1400, 200]], thirsty: [980], m: { akinti: 330, ezgi: 1360 },
  props: [['kaya', 250, 30, .6], ['mercan', 800, 8, 1.1], ['kaburga', 1130, 26, .6, { seed: 9 }], ['capa', 1480, 26, .8], ['mercan', 2280, 8, 1]] });
// a run through crumbling boards, with a wall of salt to break
widen('dip', 7600, 1800, { g: [[330, 0], [346, -118], [800, -124], [814, PIT], [1300, PIT], [1314, -20]], gates: [{ id: 't3', x: 560, kind: 'tuz' }], plat: [[870, -150, 120, 'kirik'], [1070, -140, 120, 'kirik']], drops: [[430, -220], [1000, -260], [1210, -150]], m: { r4: 70 }, props: [['kaya', 200, 30, .5], ['mercan', 700, 8, 1], ['capa', 1500, 26, 1]] });
// one shaft of light and three mirrors
widen('dip', 1800, 2700, { g: [[1200, 6]], beams: [{ id: 'a1', src: [280, -640, Math.PI / 2], mirrors: [[280, -115, 0], [1000, -115, 4], [1000, -455, 1]], target: [1640, -455] }], gates: [{ id: 'a1', x: 1990 }], lamps: [[110, 200], [2180, 200]], thirsty: [2380], jelly: [[1130, -190]], drops: [[640, -330]], plat: [[770, -375, 205, 'kaya'], [540, -200, 130, 'kaya']], m: { ayna: 150 }, props: [['kemer', 560, 40, .7], ['mercan', 830, 8, 1.1], ['kaya', 1300, 30, .7], ['capa', 1760, 26, 1], ['kaya', 2450, 30, .8, { seed: 6 }]] });
// everything she has learned, on the way up to her father
widen('fener', 560, 3300, { g: [[430, 0], [446, -150], [910, -150], [926, 0]], boxes: [[230, 'fici']], plates: [[720, 'f1']], wheels: [[1050, -170, 'f1', .5]], gates: [{ id: 'f1', x: 1240 }, { id: 'f2', x: 3040 }], lamps: [[70, 190], [1390, 190], [2800, 190]], beams: [{ id: 'f2', src: [1540, -650, Math.PI / 2], mirrors: [[1540, -120, 5], [2040, -120, 2], [2370, -450, 4]], target: [2790, -450] }], thirsty: [1800], drops: [[2230, -330]], plat: [[2400, -370, 170, 'kaya'], [2600, -190, 130, 'kaya']], m: { ayna: 1400 },
  props: [['capa', 350, 26, .8], ['aglar', 800, 8, .7], ['tekne', 1660, 12, .9], ['mercan', 1930, 8, .9], ['kaya', 2550, 30, .6], ['ev', 2900, 10, .7]] });
