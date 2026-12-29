// Doğal olayların tek cümlelik bilimi, gerçek yörünge uzaklıkları ve küçük metin yardımcıları.
export const SCIENCE = {
  meteor: 'Havası ince ya da hiç olmayan dünyalarda göktaşları yavaşlamadan, saniyede onlarca kilometre hızla yere çarpar.',
  solarflare: 'Yıldızın manyetik alanı aniden yeniden bağlanır; X ışınları gezegene ışık hızında ulaşır.',
  lightning: 'Yıldırım kanalı havayı yaklaşık 30.000 °C’ye ısıtır; gök gürültüsü bu ani genleşmenin sesidir.',
  acidrain: 'Sülfürik asit damlaları yaklaşık 25 km yükseklikte sıcaktan buharlaşır; yüzeye hiç ulaşmaz.',
  volcano: 'Eriyen kaya çevresinden hafiftir; içindeki gazlar genleşince magmayı yüzeye fırlatır.',
  heathaze: 'Sıcak hava ışığı soğuk havadan daha az kırar; katmanlar titreşince ufuk dalgalanır.',
  rain: 'Yağmur damlaları gözyaşı değil, altı basık küre biçimindedir; saniyede 9 metreye kadar hızla düşer.',
  aurora: 'Yıldızdan gelen yüklü parçacıklar manyetik alanla kutuplara taşınır ve üst atmosferdeki gazı parlatır.',
  moonquake: 'Yakındaki dev kütlelerin çekimi ve soğuyan iç yapı kabuğu gerer; biriken gerilim sarsıntıyla boşalır.',
  eclipse: 'Dünya Güneş’in önüne geçer; atmosferinden süzülen kızıl ışık çevresinde ince bir halka çizer.',
  dustdevil: 'Güneşin ısıttığı zemin havayı döndürerek yükseltir; Mars’ta bu hortumlar 8 km yüksekliğe çıkabilir.',
  duststorm: 'Mars’taki toz fırtınaları bazen bütün gezegeni sarar ve haftalarca sürer.',
  bluesunset: 'Mars’ın ince tozu mavi ışığı ileri doğru saçar; batan Güneş’in çevresi mavi görünür.',
  plume: 'Io’nun kükürtlü püskürmeleri, düşük çekim ve havasızlık yüzünden 300 km’den yükseğe ulaşır.',
  geyser: 'Kabuğun altındaki su çatlaklardan boşluğa fışkırır ve anında buz tanelerine dönüşür.',
  methanerain: 'Titan’da su kaya gibi donmuştur; bulutları, yağmuru ve nehirleri sıvı metan oluşturur.',
  cryovolcano: 'Buz yanardağları lav yerine su, amonyak ve buz karışımı püskürtür. Etkin olanlar hâlâ araştırılıyor.',
  nitrogensnow: 'Plüton Güneş’ten uzaklaştıkça ince havası soğur ve azot, yüzeye kırağı olarak çöker.',
  superbolt: 'Dev gezegenlerdeki en güçlü yıldırımlar, Dünya’daki sıradan yıldırımlardan çok daha fazla enerji taşır.',
  storm: 'Altında onu yavaşlatacak katı yüzey olmadığından dev gezegenlerdeki girdaplar yüzyıllarca yaşayabilir.',
  ammoniahail: 'Jüpiter’de su buzu ile amonyak birleşip yarı erimiş dolu tanelerine dönüşür ve derinlere düşer.',
  diamondrain: 'Yüksek basınç metandaki karbonu ayırıp elmasa sıkıştırabilir; laboratuvar deneyleri bunu destekliyor.',
  supersonic: 'Neptün’de rüzgâr, Dünya’daki ses hızını aşarak saatte 2.000 km’yi geçer.',
  glassrain: 'Atmosferdeki silikat parçacıkları camsı taneler oluşturur; rüzgâr onları yatay savurur.',
  prominence: 'Plazma manyetik alan ilmeklerine tutunur; bu kemerler Dünya’dan kat kat büyüktür.',
  flare: 'Manyetik enerji dakikalar içinde boşalır; gaz on milyonlarca dereceye ısınır.',
  cme: 'Milyarlarca ton plazma saniyede 3.000 kilometreye varan hızla uzaya savrulur.',
};
// Dünyaya özel cümle, genel olandan önce gelir
const LOCAL = {
  'supersonic:hd189733b': 'HD 189733 b’de rüzgâr saatte 8.700 km’ye, ses hızının yaklaşık yedi katına ulaşır.',
  'lightning:venus': 'Venüs’te yıldırım olup olmadığı hâlâ tartışılıyor; sondalar şimşeğe benzer radyo sinyalleri kaydetti.',
  'lightning:titan': 'Titan’ın metan bulutlarında şimşek mümkün görünüyor, ama henüz gözlenmedi. Bu sahne sanatçı yorumudur.',
  'meteor:earth': 'Göktaşları atmosfere saniyede onlarca kilometre hızla girer; çoğu yere ulaşmadan yanıp tükenir.',
  'aurora:trappist1e': 'TRAPPIST-1 etkin bir yıldız; gezegenin manyetik alanı varsa göğü böyle parlayabilir. Sanatçı yorumudur.',
  'rain:trappist1e': 'Atmosferi ve sıvı suyu varsa burada yağmur yağabilir. Sanatçı yorumudur.',
};
export const science = (name, id) => LOCAL[`${name}:${id}`] || SCIENCE[name] || '';
export const STAR_EVENTS = ['prominence', 'flare', 'cme'];
export const eventsOf = (b) => b ? b.surface?.events || b.clouds?.events || (b.kind === 'star' ? STAR_EVENTS : []) : [];

export const ORBIT = {
  mercury: '57,9 milyon km', venus: '108,2 milyon km', earth: '149,6 milyon km', mars: '227,9 milyon km', jupiter: '778 milyon km', saturn: '1,43 milyar km', uranus: '2,87 milyar km', neptune: '4,5 milyar km', pluto: '5,9 milyar km (ort.)',
  moon: '384.400 km (Dünya’dan)', io: '421.700 km (Jüpiter’den)', europa: '671.000 km (Jüpiter’den)', titan: '1,22 milyon km (Satürn’den)', enceladus: '238.000 km (Satürn’den)',
  trappist1b: '1,7 milyon km', trappist1e: '4,4 milyon km', hd189733b: '4,7 milyon km',
};
export const HAZARD = {
  heat: 'Aşırı sıcak', cold: 'Aşırı soğuk', radiation: 'Işınım yükseliyor', acid: 'Asit', lava: 'Lav çok yakın', dust: 'Görüş kapanıyor', pressure: 'Basınç çok yüksek', wind: 'Şiddetli rüzgâr', impact: 'Çarpma tehlikesi', hail: 'Dolu gövdeyi dövüyor', glass: 'Erimiş cam savruluyor', storm: 'Girdaba yaklaşıyorsun', electric: 'Yıldırım tehlikesi', lightning: 'Yıldırım tehlikesi',
};
export const LANDWORD = { surface: 'Yüzeye inilir', clouds: 'Bulutların içinde uçulur', star: 'Işık küresinin üstünde uçulur' };
