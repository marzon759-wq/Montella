// Tüm sistemler ve gök cisimleri. Uzaklık/yarıçap: oyun birimi (sıkıştırılmış ölçek). facts: gerçek değerler.
// kind: 'star'|'rocky'|'gas'|'blackhole'|'pulsar'.  land: 'surface' (yürünür) | 'clouds' (bulut içinde uçuş) | 'star' (fotosfer üstü uçuş) | null
const P = (angDeg, dist, y = 0) => [Math.cos(angDeg * Math.PI / 180) * dist, y, Math.sin(angDeg * Math.PI / 180) * dist];
const add = (a, b) => a.map((v, i) => v + b[i]);

const pos = {
  mercury: P(20, 3200, 60), venus: P(-60, 5200, -120), earth: P(75, 7600, 0), mars: P(160, 10500, 200),
  jupiter: P(-20, 17000, -300), saturn: P(110, 24000, 700), uranus: P(-120, 31000, -500), neptune: P(40, 37500, 300), pluto: P(-160, 44000, 2600),
};

// surface.*: zemin modüllerinin okuduğu parametreler. Renkler doğrusal değil sRGB hex.
export const BODIES = {
  sun: { name: 'Güneş', kind: 'star', land: 'star', radius: 900, pos: [0, 0, 0], tilt: 7, spin: .004, color: 0xffc070, tempK: 5772,
    facts: { type: 'G2V sarı cüce', diameter: '1.392.700 km', gravity: '274 m/s²', temp: '5.500 °C (yüzey), 15 milyon °C (çekirdek)', day: '25–35 Dünya günü', note: 'Güneş her saniye yaklaşık 4 milyon ton maddeyi enerjiye çevirir.' } },
  mercury: { name: 'Merkür', kind: 'rocky', land: 'surface', radius: 28, pos: pos.mercury, tilt: 0, spin: .002, color: 0x9c9187, atmo: null, gravity: 3.7,
    surface: { biome: 'cratered', palette: [0x4a443f, 0x857b71, 0xb9aea1], relief: 90, craters: 1, roughness: .8, sky: 'vacuum', sunSize: 2.6, sunColor: 0xfff6e8, sunIntensity: 5, fogColor: 0x000000, fogDensity: 0, wind: 0, tempC: 427, pressure: 0, events: ['meteor', 'solarflare'] },
    facts: { type: 'Kayalık gezegen', diameter: '4.879 km', gravity: '3,7 m/s²', temp: '−173 / 427 °C', day: '59 Dünya günü', note: 'Gece ile gündüz arasında 600 °C fark vardır; hiçbir gezegende bu kadar büyük değildir.' } },
  venus: { name: 'Venüs', kind: 'rocky', land: 'surface', radius: 57, pos: pos.venus, tilt: 177, spin: -.001, color: 0xe8c07a, atmo: { color: 0xffd890, density: 1.6, height: .06 }, gravity: 8.87,
    surface: { biome: 'volcanic', palette: [0x2b1a10, 0x6b3e1e, 0xb06a2c], relief: 120, craters: .1, roughness: .7, sky: 'thick', skyTop: 0xc87820, skyHorizon: 0xffb050, sunSize: 0, sunColor: 0xffa850, sunIntensity: 1.6, fogColor: 0xd88a38, fogDensity: .0016, wind: 1, tempC: 464, pressure: 92, events: ['lightning', 'acidrain', 'volcano', 'heathaze'] },
    facts: { type: 'Kayalık gezegen', diameter: '12.104 km', gravity: '8,87 m/s²', temp: '464 °C', day: '243 Dünya günü', note: 'Asit yağmuru yere ulaşamadan buharlaşır. Yüzey basıncı, denizin 900 m altındaki gibidir.' } },
  earth: { name: 'Dünya', kind: 'rocky', land: 'surface', radius: 60, pos: pos.earth, tilt: 23.4, spin: .01, color: 0x4a86d8, atmo: { color: 0x5aa0ff, density: 1, height: .045 }, gravity: 9.81,
    surface: { biome: 'terran', palette: [0x3a5a28, 0x6f6a55, 0xf2f6fa], relief: 260, craters: 0, roughness: .6, liquid: { level: 0, color: 0x0c3a52, kind: 'water' }, sky: 'rayleigh', skyTop: 0x2c6cc8, skyHorizon: 0xb8d8f4, sunSize: 1, sunColor: 0xfff0d8, sunIntensity: 3.4, fogColor: 0xa8c4dc, fogDensity: .00035, wind: 5, tempC: 15, pressure: 1, events: ['rain', 'lightning', 'aurora', 'meteor'] },
    facts: { type: 'Kayalık gezegen', diameter: '12.742 km', gravity: '9,81 m/s²', temp: '15 °C (ort.)', day: '23 sa 56 dk', note: 'Bilinen tek yaşam barındıran dünya.' } },
  moon: { name: 'Ay', kind: 'rocky', land: 'surface', radius: 16, pos: add(pos.earth, P(200, 210, 20)), parent: 'earth', tilt: 1.5, spin: .002, color: 0xb8b4ac, atmo: null, gravity: 1.62,
    surface: { biome: 'cratered', palette: [0x55534f, 0x8f8c86, 0xc4c1ba], relief: 110, craters: 1, roughness: .5, sky: 'vacuum', skyBodies: [{ id: 'earth', size: 2.0 }], sunSize: 1, sunColor: 0xffffff, sunIntensity: 4.2, fogColor: 0x000000, fogDensity: 0, wind: 0, tempC: 127, pressure: 0, events: ['meteor', 'moonquake', 'eclipse'] },
    facts: { type: 'Dünya’nın uydusu', diameter: '3.474 km', gravity: '1,62 m/s²', temp: '−173 / 127 °C', day: '29,5 Dünya günü', note: 'Apollo ayak izleri rüzgâr olmadığı için milyonlarca yıl kalabilir.' } },
  mars: { name: 'Mars', kind: 'rocky', land: 'surface', radius: 40, pos: pos.mars, tilt: 25.2, spin: .01, color: 0xc8603a, atmo: { color: 0xe0a070, density: .35, height: .035 }, gravity: 3.71,
    surface: { biome: 'desert', palette: [0x5a2814, 0xa8522a, 0xd89060], relief: 220, craters: .35, roughness: .55, sky: 'dusty', skyTop: 0x9a7452, skyHorizon: 0xe0b48a, sunSize: .66, sunColor: 0xffe8cc, sunIntensity: 2.6, fogColor: 0xcf9c70, fogDensity: .0006, wind: 9, tempC: -63, pressure: .006, events: ['dustdevil', 'duststorm', 'meteor', 'bluesunset'] },
    facts: { type: 'Kayalık gezegen', diameter: '6.779 km', gravity: '3,71 m/s²', temp: '−63 °C (ort.)', day: '24 sa 37 dk', note: 'Mars’ta gün batımı mavidir; ince toz kırmızı ışığı saçar, maviyi geçirir.' } },
  jupiter: { name: 'Jüpiter', kind: 'gas', land: 'clouds', radius: 330, pos: pos.jupiter, tilt: 3.1, spin: .025, color: 0xd8b48c, atmo: { color: 0xffd8a8, density: .5, height: .02 }, gravity: 24.8,
    clouds: { bands: [0xf3e3c8, 0xc98d5a, 0x8a4a2a, 0xe8c8a0], deep: 0x2a0f08, skyTop: 0x3a5a88, sun: 0xfff0d8, wind: 100, events: ['superbolt', 'storm', 'ammoniahail', 'aurora'], tempC: -145, pressure: 1 },
    facts: { type: 'Gaz devi', diameter: '139.820 km', gravity: '24,8 m/s²', temp: '−145 °C (bulut tepesi)', day: '9 sa 56 dk', note: 'Büyük Kırmızı Leke, Dünya’dan daha geniş ve yüzyıllardır süren bir fırtınadır.' } },
  io: { name: 'Io', kind: 'rocky', land: 'surface', radius: 17, pos: add(pos.jupiter, P(60, 560, 30)), parent: 'jupiter', tilt: 0, spin: .004, color: 0xe8d860, atmo: null, gravity: 1.8,
    surface: { biome: 'sulfur', palette: [0x4a3a14, 0xd8c040, 0xf4eeb0], relief: 200, craters: 0, roughness: .6, liquid: { level: -14, color: 0xff5010, kind: 'lava' }, sky: 'vacuum', skyBodies: [{ id: 'jupiter', size: 20 }], sunSize: .2, sunColor: 0xfff4e0, sunIntensity: 2.4, fogColor: 0x1a1408, fogDensity: .00012, wind: 0, tempC: -130, pressure: 0, events: ['volcano', 'moonquake', 'plume'] },
    facts: { type: 'Jüpiter’in uydusu', diameter: '3.643 km', gravity: '1,8 m/s²', temp: '−130 °C, lavlar 1.600 °C', day: '42,5 saat', note: 'Güneş Sistemi’nin en volkanik cismi; 400’den fazla etkin yanardağı var.' } },
  europa: { name: 'Europa', kind: 'rocky', land: 'surface', radius: 15, pos: add(pos.jupiter, P(170, 760, -40)), parent: 'jupiter', tilt: 0, spin: .003, color: 0xe4dccc, atmo: null, gravity: 1.31,
    surface: { biome: 'ice', palette: [0x7a4a34, 0xb8ccd8, 0xf0f6fa], relief: 60, craters: .05, roughness: .25, sky: 'vacuum', skyBodies: [{ id: 'jupiter', size: 12 }], sunSize: .2, sunColor: 0xffffff, sunIntensity: 2.4, fogColor: 0x05070a, fogDensity: .00005, wind: 0, tempC: -160, pressure: 0, events: ['geyser', 'moonquake', 'meteor'] },
    facts: { type: 'Jüpiter’in uydusu', diameter: '3.122 km', gravity: '1,31 m/s²', temp: '−160 °C', day: '85 saat', note: 'Buz kabuğunun altında Dünya okyanuslarının iki katı kadar su olabilir.' } },
  saturn: { name: 'Satürn', kind: 'gas', land: 'clouds', radius: 280, pos: pos.saturn, tilt: 26.7, spin: .023, color: 0xe8d4a0, atmo: { color: 0xffe8b8, density: .5, height: .02 }, rings: { inner: 1.24, outer: 2.27, color: 0xd8c8a8, opacity: .9 }, gravity: 10.4,
    clouds: { bands: [0xf6e8c0, 0xe0c488, 0xc8a468, 0xf0dcb0], deep: 0x3a2410, skyTop: 0x587090, sun: 0xfff0d0, wind: 140, ringsInSky: true, events: ['superbolt', 'storm', 'diamondrain'], tempC: -178, pressure: 1 },
    facts: { type: 'Gaz devi', diameter: '116.460 km', gravity: '10,4 m/s²', temp: '−178 °C', day: '10 sa 33 dk', note: 'Halkaları 280.000 km genişliğinde ama çoğu yerde yalnızca 10 m kalınlığındadır.' } },
  titan: { name: 'Titan', kind: 'rocky', land: 'surface', radius: 22, pos: add(pos.saturn, P(-40, 900, 60)), parent: 'saturn', tilt: 0, spin: .003, color: 0xd89838, atmo: { color: 0xffa840, density: 1.5, height: .1 }, gravity: 1.35,
    surface: { biome: 'dunes', palette: [0x2e1c0e, 0x7a4e22, 0xb88848], relief: 90, craters: .05, roughness: .5, liquid: { level: -4, color: 0x140c06, kind: 'methane' }, sky: 'thick', skyTop: 0x8a5418, skyHorizon: 0xd89038, sunSize: .1, sunColor: 0xffb860, sunIntensity: 1.2, fogColor: 0xb87828, fogDensity: .0011, wind: 2, tempC: -179, pressure: 1.45, events: ['methanerain', 'lightning', 'cryovolcano'] },
    facts: { type: 'Satürn’ün uydusu', diameter: '5.150 km', gravity: '1,35 m/s²', temp: '−179 °C', day: '16 Dünya günü', note: 'Metan yağmurları saniyede 1,6 m hızla, ağır çekimde gibi düşer.' } },
  enceladus: { name: 'Enceladus', kind: 'rocky', land: 'surface', radius: 11, pos: add(pos.saturn, P(100, 720, -20)), parent: 'saturn', tilt: 0, spin: .004, color: 0xf4faff, atmo: null, gravity: .113,
    surface: { biome: 'ice', palette: [0x6fa8c8, 0xd8ecf6, 0xffffff], relief: 80, craters: .15, roughness: .15, sky: 'vacuum', skyBodies: [{ id: 'saturn', size: 28 }], sunSize: .1, sunColor: 0xffffff, sunIntensity: 2.2, fogColor: 0x060a10, fogDensity: .00008, wind: 0, tempC: -201, pressure: 0, events: ['geyser', 'moonquake'] },
    facts: { type: 'Satürn’ün uydusu', diameter: '504 km', gravity: '0,113 m/s²', temp: '−201 °C', day: '33 saat', note: 'Güney kutbundaki gayzerler uzaya su püskürterek Satürn’ün E halkasını besler.' } },
  uranus: { name: 'Uranüs', kind: 'gas', land: 'clouds', radius: 170, pos: pos.uranus, tilt: 97.8, spin: -.018, color: 0x9ad8e0, atmo: { color: 0xa8f0ff, density: .6, height: .025 }, rings: { inner: 1.6, outer: 2.0, color: 0x506068, opacity: .25 }, gravity: 8.87,
    clouds: { bands: [0xbfeef2, 0x8fd4dc, 0x6fbccc, 0xd8f8fa], deep: 0x0a3040, skyTop: 0x4a90a8, sun: 0xffffff, wind: 60, events: ['diamondrain', 'storm', 'aurora'], tempC: -224, pressure: 1 },
    facts: { type: 'Buz devi', diameter: '50.724 km', gravity: '8,87 m/s²', temp: '−224 °C', day: '17 sa 14 dk', note: 'Yan yatmış döner; kutupları 42 yıl gündüz, 42 yıl gece yaşar.' } },
  neptune: { name: 'Neptün', kind: 'gas', land: 'clouds', radius: 165, pos: pos.neptune, tilt: 28.3, spin: .018, color: 0x3f66d8, atmo: { color: 0x5a90ff, density: .7, height: .025 }, gravity: 11.2,
    clouds: { bands: [0x4a78e0, 0x2a50b8, 0x18308a, 0x98c0ff], deep: 0x040a28, skyTop: 0x1c3c90, sun: 0xeaf2ff, wind: 580, events: ['supersonic', 'diamondrain', 'superbolt', 'storm'], tempC: -214, pressure: 1 },
    facts: { type: 'Buz devi', diameter: '49.244 km', gravity: '11,2 m/s²', temp: '−214 °C', day: '16 sa 6 dk', note: 'Rüzgârları saatte 2.100 km’ye ulaşır; Güneş Sistemi’nin en hızlısı.' } },
  pluto: { name: 'Plüton', kind: 'rocky', land: 'surface', radius: 14, pos: pos.pluto, tilt: 122, spin: -.003, color: 0xd8b898, atmo: { color: 0x80a8ff, density: .12, height: .06 }, gravity: .62,
    surface: { biome: 'ice', palette: [0x5a2e1c, 0xc8a888, 0xf6ece0], relief: 180, craters: .2, roughness: .3, sky: 'thin', skyTop: 0x02040a, skyHorizon: 0x24406a, skyBodies: [{ id: 'charon', size: 3.6, color: 0x8a8480 }], sunSize: .05, sunColor: 0xf0f4ff, sunIntensity: 1.5, fogColor: 0x1a2c48, fogDensity: .00012, wind: 1, tempC: -229, pressure: .00001, events: ['nitrogensnow', 'cryovolcano', 'meteor'] },
    facts: { type: 'Cüce gezegen', diameter: '2.377 km', gravity: '0,62 m/s²', temp: '−229 °C', day: '6,4 Dünya günü', note: 'Kalp biçimli Sputnik Düzlüğü donmuş azottan oluşur ve ağır ağır kaynar.' } },

  trappist1: { name: 'TRAPPIST-1', kind: 'star', land: 'star', radius: 420, pos: [0, 0, 0], tilt: 0, spin: .006, color: 0xff5a28, tempK: 2566,
    facts: { type: 'M8V kırmızı cüce', diameter: '165.800 km', gravity: '≈ 1.780 m/s²', temp: '2.290 °C', day: '3,3 Dünya günü', note: '41 ışık yılı uzakta; Dünya boyutunda yedi gezegeni var.' } },
  trappist1b: { name: 'TRAPPIST-1b', kind: 'rocky', land: 'surface', radius: 62, pos: P(30, 1700, 30), tilt: 0, spin: 0, color: 0x6a2a18, lava: true, atmo: null, gravity: 10.8,
    surface: { biome: 'lava', palette: [0x120a08, 0x2c1a16, 0x5a3830], relief: 170, craters: .1, roughness: .7, liquid: { level: -8, color: 0xff4a08, kind: 'lava' }, sky: 'thin', skyTop: 0x080204, skyHorizon: 0x4a1408, sunSize: 9, sunColor: 0xff7038, sunIntensity: 3, fogColor: 0x3a1208, fogDensity: .0004, wind: 1, tempC: 230, pressure: 0, events: ['volcano', 'solarflare', 'moonquake', 'heathaze'] },
    facts: { type: 'Kayalık ötegezegen', diameter: '≈ 14.200 km', gravity: '≈ 10,8 m/s²', temp: '≈ 230 °C (gündüz)', day: 'Kütleçekim kilidi (1,5 gün)', note: 'JWST gündüz yüzünü ölçtü. Buradaki lav denizi, sanatçı yorumudur.' } },
  trappist1e: { name: 'TRAPPIST-1e', kind: 'rocky', land: 'surface', radius: 55, pos: P(-70, 3600, -40), tilt: 0, spin: 0, color: 0x5a7a80, atmo: { color: 0xff9070, density: .9, height: .05 }, gravity: 8.0,
    surface: { biome: 'alien', palette: [0x2a1830, 0x5a3a4a, 0xc0a8b0], relief: 240, craters: 0, roughness: .5, liquid: { level: 0, color: 0x102838, kind: 'water' }, sky: 'reddwarf', skyTop: 0x3a2850, skyHorizon: 0xff8a60, skyBodies: [{ id: 'trappist1d', size: 1.6, color: 0xa08070 }, { id: 'trappist1f', size: 1.2, color: 0x90a8c0 }], sunSize: 4.2, sunColor: 0xff8a50, sunIntensity: 2.8, fogColor: 0xb86a60, fogDensity: .0004, wind: 6, tempC: -22, pressure: 1, events: ['aurora', 'rain', 'solarflare', 'lightning'] },
    facts: { type: 'Yaşanabilir kuşak gezegeni', diameter: '≈ 11.720 km', gravity: '≈ 8,0 m/s²', temp: '≈ −22 °C (denge)', day: 'Kütleçekim kilidi (6,1 gün)', note: 'Sıvı su barındırma ihtimali en yüksek ötegezegenlerden. Bitkiler ve deniz, sanatçı yorumudur.' } },

  hd189733: { name: 'HD 189733 A', kind: 'star', land: 'star', radius: 700, pos: [0, 0, 0], tilt: 0, spin: .004, color: 0xffa858, tempK: 5050,
    facts: { type: 'K2V turuncu cüce', diameter: '1.120.000 km', gravity: '≈ 350 m/s²', temp: '4.780 °C', day: '12 Dünya günü', note: '64,5 ışık yılı uzakta, Tilkicik takımyıldızında.' } },
  hd189733b: { name: 'HD 189733 b', kind: 'gas', land: 'clouds', radius: 340, pos: P(50, 3000, 0), tilt: 0, spin: 0, color: 0x1f50d0, atmo: { color: 0x4080ff, density: 1.2, height: .05 }, gravity: 21.5,
    clouds: { bands: [0x2a68e0, 0x1038a0, 0x5aa0ff, 0x0a1c60], deep: 0x200808, skyTop: 0x0c2470, sun: 0xffd0a0, wind: 2400, events: ['glassrain', 'supersonic', 'superbolt'], tempC: 930, pressure: 1 },
    facts: { type: 'Sıcak Jüpiter', diameter: '≈ 158.000 km', gravity: '≈ 21,5 m/s²', temp: '≈ 930 °C', day: '2,2 gün (kilitli)', note: 'Rüzgâr saatte 8.700 km; erimiş cam yağmurunu yatay savurur.' } },

  sgra: { name: 'Sagittarius A*', kind: 'blackhole', land: null, radius: 500, pos: [0, 0, 0], tilt: 12, spin: 0, color: 0xffb060,
    facts: { type: 'Süper kütleli kara delik', diameter: '≈ 24 milyon km (olay ufku)', gravity: 'Işık bile kaçamaz', temp: 'Disk: milyonlarca °C', day: '—', note: 'Samanyolu’nun merkezinde, 4,3 milyon Güneş kütlesinde. Olay ufkuna yaklaştıkça zaman yavaşlar.' } },
  crab: { name: 'Yengeç Atarcası', kind: 'pulsar', land: null, radius: 60, pos: [0, 0, 0], tilt: 30, spin: 4, color: 0xa8c8ff,
    facts: { type: 'Nötron yıldızı', diameter: '≈ 20 km', gravity: 'Dünya’nın ≈ 200 milyar katı', temp: '≈ 1,6 milyon °C', day: '0,033 saniye', note: '1054’te patlayan süpernovadan geriye kaldı; saniyede 30 kez döner.' } },
};
for (const id in BODIES) BODIES[id].id = id;

export const SYSTEMS = {
  sol: { name: 'Güneş Sistemi', distance: 'Buradasın', star: 'sun', bodies: ['sun', 'mercury', 'venus', 'earth', 'moon', 'mars', 'jupiter', 'io', 'europa', 'saturn', 'titan', 'enceladus', 'uranus', 'neptune', 'pluto'], start: { near: 'earth' }, sky: 'milkyway' },
  trappist: { name: 'TRAPPIST-1', distance: '41 ışık yılı', star: 'trappist1', bodies: ['trappist1', 'trappist1b', 'trappist1e'], start: { near: 'trappist1e' }, sky: 'rednebula' },
  hd189733: { name: 'HD 189733', distance: '64,5 ışık yılı', star: 'hd189733', bodies: ['hd189733', 'hd189733b'], start: { near: 'hd189733b' }, sky: 'bluenebula' },
  sgra: { name: 'Galaksi Merkezi', distance: '26.700 ışık yılı', star: 'sgra', bodies: ['sgra'], start: { near: 'sgra' }, sky: 'galcenter' },
  crab: { name: 'Yengeç Bulutsusu', distance: '6.500 ışık yılı', star: 'crab', bodies: ['crab'], start: { near: 'crab' }, sky: 'crab' },
};
for (const id in SYSTEMS) SYSTEMS[id].id = id;

// Doğal olay adları (HUD / kayıt defteri)
export const EVENTS = {
  meteor: 'Göktaşı çarpması', solarflare: 'Güneş patlaması', lightning: 'Yıldırım fırtınası', acidrain: 'Sülfürik asit yağmuru', volcano: 'Yanardağ patlaması',
  heathaze: 'Isı serabı', rain: 'Sağanak', aurora: 'Kutup ışıkları', moonquake: 'Sarsıntı', eclipse: 'Tutulma', dustdevil: 'Toz hortumu', duststorm: 'Toz fırtınası',
  bluesunset: 'Mavi gün batımı', plume: 'Kükürt püskürmesi', geyser: 'Buz gayzeri', methanerain: 'Metan yağmuru', cryovolcano: 'Buz yanardağı', nitrogensnow: 'Azot karı',
  superbolt: 'Süper yıldırım', storm: 'Dev girdap', ammoniahail: 'Amonyak dolusu', diamondrain: 'Elmas yağmuru', supersonic: 'Ses üstü rüzgâr', glassrain: 'Cam yağmuru',
  prominence: 'Güneş fışkırması', flare: 'Dev parlama', cme: 'Taçküre kütle atımı',
};
