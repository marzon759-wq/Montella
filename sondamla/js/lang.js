// Turkish and English. LG is 0 or 1; pairs in the data are [Turkish, English].
let LG = 1;
const tx = a => Array.isArray(a) ? a[LG] : a;
const TEXT = {
  load: ['Deniz hatırlanıyor', 'Remembering the sea'], title: ['<img src="assets/logo-tr.webp" alt="">', '<img src="assets/logo-en.webp" alt="">'], name: ['Son Damla', 'The Last Drop'], scene: ['Oyun sahnesi', 'Game scene'],
  lede: ['Deniz, sen doğduğun gece gitti. Bu sabah babanın feneri kapındaydı. Islaktı.', "The sea left the night you were born. This morning your father's lantern was at your door. It was wet."],
  cont: ['Devam et', 'Continue'], fresh: ['Yeni oyun', 'New game'], chaps: ['Bölümler ve inciler', 'Chapters and pearls'], sets: ['Ayarlar', 'Settings'], phones: ['Kulaklıkla daha güzel.', 'Better with headphones.'], seen: ['Görülen son:', 'Endings seen:'],
  chapsT: ['Bölümler', 'Chapters'], pearls: ['Hatıra incileri', 'Memory pearls'], none: ['Henüz bulunmadı', 'Not found yet'], back: ['Geri', 'Back'], paused: ['Durduruldu', 'Paused'],
  vol: ['Ses', 'Sound'], qual: ['Görüntü', 'Graphics'], q0: ['Otomatik', 'Automatic'], q1: ['Yüksek', 'High'], q2: ['Orta', 'Medium'], q3: ['Hafif', 'Light'], lang: ['Dil', 'Language'], full: ['Tam ekran', 'Full screen'], keys: ['Tuşlar', 'Controls'],
  k1: ['A D veya ok tuşları', 'A D or arrow keys'], v1: ['Yürü, yüz', 'Walk, swim'], k2: ['Boşluk veya W', 'Space or W'], v2: ['Zıpla, yukarı yüz', 'Jump, swim up'], k3: ['Shift, J veya sol tık', 'Shift, J or left click'], v3: ['Feneri basılı tut', 'Hold up the lantern'], k4: ['E veya sağ tık', 'E or right click'], v4: ['Kullan, damla bırak, damlayı çağır', 'Use, leave a drop, call it back'], k5: ['X veya L', 'X or L'], v5: ['Suda atıl', 'Leap through water'], v6: ['Durdur', 'Pause'],
  last: ['Son kabuktan başla', 'Back to the last shell'], quit: ['Ana menü', 'Main menu'], skip: ['Sahneyi geç', 'Skip scene'], stop: ['Durdur', 'Pause'],
  ask: ['Denizin nefesi sende. Ne yapacaksın?', 'You carry the breath of the sea. What will you do?'], g1: ['Geri ver', 'Give it back'], g2: ['Deniz dönsün. Sen onunla git.', 'Let the sea return. Go with it.'], s1: ['Kal', 'Stay'], s2: ['Nefes senin. Dünya kuru kalsın.', 'The breath is yours. Let the world stay dry.'], t1: ['Ya ikisi de?', 'What if both?'], t2: ['Git. Sonra geri gel.', 'Go. Then come back.'],
  few: [(a, b) => `Bunu düşünmek için daha çok hatıra gerek (${a} / ${b} inci)`, (a, b) => `You need more memories to think of this (${a} / ${b} pearls)`],
  end: ['Son', 'The end'], endNames: [['Geri Dönen', 'Kalan', 'Gelgit'], ['The One Who Returned', 'The One Who Stayed', 'The Tide']], endsN: [n => n < 3 ? `Üç sondan ${n} tanesini gördün.` : 'Üç sonun üçünü de gördün.', n => n < 3 ? `You have seen ${n} of the three endings.` : 'You have seen all three endings.'],
  c1: ['Hikâye, çizimler, animasyon ve kod', 'Story, art, animation and code'], c2: ['Müzik', 'Music'], c3: ['Dokular ve sesler', 'Textures and sounds'], c4: ['Seslendirme<br><b>Yapay zekâ ile üretildi</b>', 'Voices<br><b>Made with AI</b>'], thanks: ['Oynadığın için teşekkürler.<br>Bir bardak su iç.', 'Thank you for playing.<br>Have a glass of water.'],
  tLamp: ['Fener', 'Lantern'], tJump: ['Zıpla', 'Jump'], tUse: ['Kullan', 'Use'], tDash: ['Atıl', 'Leap'], shells: ['deniz kabuğu', 'shells'], gl: ['Bu oyun WebGL 2 istiyor. Tarayıcını güncelleyip yeniden dener misin?', 'This game needs WebGL 2. Could you update your browser and try again?'],
};
const T = k => TEXT[k][LG];
// hints: [keyboard, touch] in each language
const HINTS = {
  move: [['<b>A D</b> yürü &nbsp; <b>Boşluk</b> zıpla', 'Soldaki çubukla yürü, <b>Zıpla</b> ile atla'], ['<b>A D</b> walk &nbsp; <b>Space</b> jump', 'Walk with the left stick, <b>Jump</b> to leap']],
  lamp: [['<b>Shift</b> tuşunu basılı tut: feneri kaldır', '<b>Fener</b> düğmesini basılı tut'], ['Hold <b>Shift</b> to raise the lantern', 'Hold the <b>Lantern</b> button']],
  swim: [['Fener yanarken yüzebilirsin. <b>Shift + W</b> ile yukarı yüz', 'Fener yanarken yüzebilirsin. <b>Yukarı yüz.</b>'], ['You can swim while the lantern burns. <b>Shift + W</b> to swim up', 'You can swim while the lantern burns. <b>Swim up.</b>']],
  shell: ['Deniz kabukları ışığı saklar. Yanında dinlen, damlan dolsun', 'Sea shells keep the light. Rest beside one to fill your drop'],
  box: ['Fıçıyı <b>it</b>. Fenerin ışığında yüzer. Ağırlığıyla plakayı basılı tutar', '<b>Push</b> the load. It floats in your light. Its weight holds a plate down'],
  wheel: ['Çark suyla döner. Işığı üzerinde tut, sonra <b>kapıya koş</b>', 'The wheel turns in water. Hold the light on it, then <b>run for the gate</b>'],
  heal: ['Işığı üzerinde tut. Sana değmesine izin verme', 'Hold the light on it. Do not let it touch you'],
  drop: [['<b>E</b> ile bir damla bırak. Deniz orada kalır. Yine <b>E</b> ile geri çağır', '<b>Kullan</b> ile bir damla bırak. Yine <b>Kullan</b> ile geri çağır'], ['<b>E</b> leaves a drop, and the sea stays there. <b>E</b> again calls it back', '<b>Use</b> leaves a drop. <b>Use</b> again calls it back']],
  both: ['Kapı hem çarkı hem plakayı bekliyor. Yukarı akan su seni taşır', 'This gate waits for both the wheel and the plate. The rising current will carry you'],
  flow: ['Akıntıyı feneri yakınca görürsün. <b>İçine gir, seni yükseltsin</b>', 'The lantern shows the current. <b>Step in and let it lift you</b>'],
  chime: [['Ezgiyi dinle, sonra kabuklara aynı sırayla <b>E</b> ile dokun', 'Ezgiyi dinle, sonra kabuklara aynı sırayla <b>Kullan</b> ile dokun'], ['Listen to the tune, then touch the shells in the same order with <b>E</b>', 'Listen to the tune, then touch the shells in the same order with <b>Use</b>']],
  bells: [['Çanlar annenin ninnisini biliyor. Dinle, sonra <b>E</b> ile çal', 'Çanlar annenin ninnisini biliyor. Dinle, sonra <b>Kullan</b> ile çal'], ["The bells know your mother's lullaby. Listen, then ring them with <b>E</b>", "The bells know your mother's lullaby. Listen, then ring them with <b>Use</b>"]],
  three: ['Üç deniz kabuğunu yak. Balina şarkısını hatırlasın', 'Light the three sea shells. Help the whale remember its song'],
  dash: [['Suda <b>X</b> ile atıl. Tuz duvarını kırar', 'Suda <b>Atıl</b>. Tuz duvarını kırar'], ['Press <b>X</b> in water to leap. It breaks walls of salt', '<b>Leap</b> in water. It breaks walls of salt']],
  salt: [['Feneri yak ve <b>X</b> ile tuzun içinden atıl', 'Feneri yak ve tuzun içinden <b>Atıl</b>'], ['Raise the lantern and leap through the salt with <b>X</b>', 'Raise the lantern and <b>Leap</b> through the salt']],
  crumble: ['Bu tahtalar uzun dayanmaz. <b>Durma</b>', 'These boards will not hold for long. <b>Keep moving</b>'],
  mirror: [['Aynaya yaklaş, <b>E</b> ile çevir. Işığı çiçeğe ulaştır', 'Aynaya yaklaş, <b>Kullan</b> ile çevir. Işığı çiçeğe ulaştır'], ['Stand by a mirror and turn it with <b>E</b>. Bring the light to the flower', 'Stand by a mirror and turn it with <b>Use</b>. Bring the light to the flower']],
  run: ['<b>Sağa koş!</b> Mavi damlalar feneri doldurur', '<b>Run right!</b> Blue drops refill the lantern'],
};
function setLang(n) {
  LG = n ? 1 : 0; document.documentElement.lang = LG ? 'en' : 'tr'; document.title = T('name'); for (const e of document.querySelectorAll('[data-t]')) e.innerHTML = T(e.dataset.t); for (const e of document.querySelectorAll('[data-l]')) e.setAttribute('aria-label', T(e.dataset.l));
}
