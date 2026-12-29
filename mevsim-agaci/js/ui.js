// Menu, HUD, sheets, tutorial. DOM only; the 3D scene is live behind it.
import { SEASONS, SEASON_H, DUR, ARENA_AT, BOSSES, BOSS_NAMES } from './config.js';
import { UPGRADES, missionById } from './meta.js';
import * as Squirrel from './squirrel.js';

// ---- drawn icons (48x48; outline comes from CSS .ic) ----
const ic = (body, cls = '') => `<svg class="ic ${cls}" viewBox="0 0 48 48" aria-hidden="true">${body}</svg>`;
const LEAF = 'M8 40C4 18 18 6 42 7 43 30 30 44 8 40Z';
const petals = (n, r, w, h, fill) => Array.from({ length: n }, (_, i) => `<ellipse cx="24" cy="${24 - r}" rx="${w}" ry="${h}" fill="${fill}" transform="rotate(${(360 / n) * i} 24 24)"/>`).join('');
const STAR = 'M24 5L30 17.5 43.5 19.3 33.7 28.8 36.2 42.3 24 35.7 11.8 42.3 14.3 28.8 4.5 19.3 18 17.500Z';
const nut = (dy = 0) => `<g transform="translate(0 ${dy})"><path d="M11 21C11 34 19 39 24 44 29 39 37 34 37 21Z" fill="#f2a03d"/><path d="M7 22C6 7 42 7 41 22Q24 28 7 22ZM22 11L24 4 30 5 28 11Z" fill="#8a4f28"/></g>`;
const I = {
  seed: ic('<path d="M11 21C11 34 19 39 24 45 29 39 37 34 37 21Z" fill="#ffd21f"/><path class="hl" d="M17 28Q18 32 20 34"/><path d="M7 22C6 8 42 8 41 22Q24 28 7 22ZM22 11L24 4 30 5 28 11Z" fill="#f08a0c"/>'),
  peak: ic('<path d="M12 44V6" class="ln"/><path d="M12 8C22 3 28 13 41 8L36 18 41 28C28 33 22 23 12 28Z" fill="#ff5a4a"/>'),
  play: ic('<path d="M14 8L40 24 14 40Z" fill="#fff"/>'),
  pause: ic('<rect x="11" y="9" width="10" height="30" rx="3" fill="#fff"/><rect x="27" y="9" width="10" height="30" rx="3" fill="#fff"/>'),
  again: ic('<path class="ln2" d="M37 15A16 16 0 1 0 40 26"/><path d="M41 5V20H26Z" fill="#fff"/>'),
  home: ic('<path d="M10 22V41H38V22" fill="#fff4dc"/><path d="M4 25L24 7 44 25Z" fill="#ff7a4a"/><path d="M19 41V29H29V41" fill="#b9743f"/>'),
  music: ic('<path class="ln" d="M18 36V11L39 7V32"/><path class="ln" d="M18 18L39 14"/><ellipse cx="13" cy="37" rx="7" ry="5.5" fill="#ffc83d"/><ellipse cx="34" cy="33" rx="7" ry="5.5" fill="#ffc83d"/>'),
  sfx: ic('<path d="M6 18H14L26 8V40L14 30H6Z" fill="#7fd44a"/><path class="ln" d="M32 18Q36 24 32 30M38 12Q46 24 38 36"/>'),
  help: ic('<circle cx="24" cy="24" r="19" fill="#6fcdf5"/><path class="ln3" d="M18 19C18 11 31 11 31 19 31 24 24 24 24 29"/><circle cx="24" cy="36" r="1.5" class="dot"/>'),
  close: ic('<path class="ln" d="M13 13L35 35M35 13L13 35"/>'),
  check: ic('<path class="ln" d="M10 25L20 35 38 13"/>'),
  hand: ic('<path d="M19 27V9C19 3 27 3 27 9V21L37 23C42 24 42 28 41 32L38 43H21L11 31C9 27 14 24 19 30" fill="#fff4dc"/>'),
  heart: ic('<path d="M24 43C8 32 3 23 5 15 8 4 20 5 24 14 28 5 40 4 43 15 45 23 40 32 24 43Z" fill="#ff4a5c"/><path class="hl" d="M12 19Q12 13 17 12"/>'),
  flame: ic('<path d="M25 3C27 12 40 17 40 30 40 40 33 45 24 45 15 45 8 40 8 30 8 23 13 20 14 12 19 14 21 17 22 20 25 15 26 9 25 3Z" fill="#ff6a1f"/><path class="no" d="M24 43C17 43 14 38 16 32 18 35 20 35 21 33 21 29 23 26 26 24 27 30 33 32 32 37 31 41 28 43 24 43Z" fill="#ffe14d"/>'),
  gear: ic('<path d="M20 4H28L29.5 10 34 12.5 40 10.5 44 17.5 39.5 22V26L44 30.5 40 37.5 34 35.5 29.5 38 28 44H20L18.5 38 14 35.5 8 37.5 4 30.5 8.5 26V22L4 17.5 8 10.5 14 12.5 18.5 10Z" fill="#b9c6d2"/><circle cx="24" cy="24" r="7" fill="#fff4dc"/>'),
  target: ic('<circle cx="24" cy="24" r="19" fill="#ff5a4a"/><circle class="no" cx="24" cy="24" r="12.5" fill="#fff"/><circle class="no" cx="24" cy="24" r="6.5" fill="#ff5a4a"/><path class="ln" d="M24 24L41 7M36 5V12H43"/>'),
  up: ic('<path d="M24 4L43 23H32V43H16V23H5Z" fill="#7ed23f"/><path class="hl" d="M22 14L16 20"/>'),
  legs: ic('<path d="M15 5H27V24L41 31C45 34 43 42 38 42H13C10 42 10 39 11 36L15 27Z" fill="#ff7a4a"/><path class="hl" d="M20 11V24"/><path class="ln" d="M4 30L8 33M3 40H7M6 21L10 25"/>'),
  swords: ic('<path d="M7 5L15 7 34 28 28 34 8 14Z" fill="#dcebf5"/><path d="M41 5L33 7 14 28 20 34 40 14Z" fill="#fff"/><path class="ln" d="M10 27L21 38M38 27L27 38M15 33L8 41M33 33L40 41"/>'),
  combo: ic('<path d="M27 3L9 27H21L18 45 39 19H26Z" fill="#ffd23f"/>'),
  chev: ic('<path class="ln" d="M18 12L31 24 18 36"/>', 'chev'),
  crown: ic('<path d="M6 38L4 14 15 23 24 8 33 23 44 14 42 38Z" fill="#ffc83d"/><path class="hl" d="M13 32H25"/>'),
  // seasons
  bahar: ic(petals(5, 11, 7.5, 9.5, '#ff8fbd') + '<circle cx="24" cy="24" r="5.5" fill="#ffd23f"/>'),
  yaz: ic('<path class="ln" d="M24 3V8M24 40V45M3 24H8M40 24H45M9 9L12.5 12.500M35.5 35.500L39 39M39 9L35.5 12.500M12.5 35.500L9 39"/><circle cx="24" cy="24" r="11" fill="#ffc21f"/>'),
  sonbahar: ic(`<path d="M24 4L28 13 36 9 35 18 45 20 37 28 39 34 27 33 24 45 21 33 9 34 11 28 3 20 13 18 12 9 20 13Z" fill="#ff7a1f"/><path class="thin" d="M24 33V19M24 27L31 21M24 27L17 21"/>`),
  kis: ic(`<circle cx="24" cy="24" r="20" fill="#4fbdf2"/><path class="snow" d="M24 10V38M12 17L36 31M36 17L12 31M20 12L24 16 28 12M20 36L24 32 28 36"/>`),
  yildiz: ic(`<path d="${STAR}" fill="#ffe14d"/>`),
  // power-ups
  ucus: ic('<path class="ln" d="M24 24L20 45"/><path class="ln" d="M24 22V5M24 22L10 9M24 22L38 9M24 22L5 22M24 22L43 22"/><g fill="#fff"><circle cx="24" cy="6" r="4.5"/><circle cx="10" cy="10" r="4.5"/><circle cx="38" cy="10" r="4.5"/><circle cx="6" cy="23" r="4.5"/><circle cx="42" cy="23" r="4.5"/></g><circle cx="24" cy="23" r="5" fill="#ffd23f"/>'),
  kalkan: ic(nut()),
  miknatis: ic('<path d="M7 7H18V24C18 32 30 32 30 24V7H41V25C41 48 7 48 7 25Z" fill="#ff4f63"/><path d="M7 7H18V16H7ZM30 7H41V16H30Z" fill="#fff"/>'),
  altin: ic('<g transform="translate(6 7) scale(.75)"><path d="M11 21C11 34 19 39 24 45 29 39 37 34 37 21Z" fill="#fff07a"/><path d="M7 22C6 8 42 8 41 22Q24 28 7 22ZM22 11L24 4 30 5 28 11Z" fill="#ffc21f"/></g><path class="ln" d="M24 2V4M5 12L8 14M43 12L40 14M4 30H7M44 30H41"/>'),
  zaman: ic('<path d="M12 7H36C36 19 28 20 28 24 28 28 36 29 36 41H12C12 29 20 28 20 24 20 20 12 19 12 7Z" fill="#c9f0ff"/><path class="no" d="M17 14H31L25 21H23ZM15 39C17 32 24 34 24 30 24 34 31 32 33 39Z" fill="#ffb300"/><path class="ln" d="M9 6H39M9 42H39"/>'),
  sandik: ic('<path d="M5 22H43V41H5Z" fill="#b9743f"/><path d="M5 22C5 5 43 5 43 22Z" fill="#d98a4a"/><path class="thin" d="M13 11V41M35 11V41"/><rect x="19" y="17" width="10" height="12" rx="2" fill="#ffd23f"/><circle cx="24" cy="23" r="1.5" class="dot"/>'),
  // gadgets
  fici: ic('<g transform="rotate(28 24 24)"><path d="M12 6H36C43 16 43 32 36 42H12C5 32 5 16 12 6Z" fill="#c9824a"/><path class="thin" d="M19 7C16 18 16 30 19 41M29 7C32 18 32 30 29 41"/><path d="M8.5 13H39.500M8.5 35H39.5" class="ln"/><ellipse cx="24" cy="6" rx="12" ry="4" fill="#3d2217"/></g>'),
  sarmasik: ic('<path class="ln" d="M24 3C15 12 33 19 24 27 17 34 27 38 24 46"/><path d="M27 13C33 4 41 6 43 9 41 17 34 19 27 13ZM21 22C15 13 7 15 5 18 7 26 14 28 21 22ZM25 35C31 26 39 28 41 31 39 39 32 41 25 35Z" fill="#6fcf3f"/>'),
  ruzgar: ic('<path class="ln wind" d="M12 44C5 34 19 30 12 18M24 46C15 33 32 25 24 8M36 44C29 34 43 30 36 18"/><path class="ln wind" d="M6 23L12 16 18 23M18 14L24 6 30 14M30 23L36 16 42 23"/>'),
  kovuk: ic('<path d="M5 45C9 34 6 20 9 10 18 3 31 3 39 10 42 20 39 34 43 45Z" fill="#a9683a"/><path d="M14 45V27C14 13 34 13 34 27V45Z" fill="#2a160d"/><circle cx="20" cy="29" r="2" fill="#fff" class="no"/><circle cx="28" cy="29" r="2" fill="#fff" class="no"/>'),
  // platforms
  dal: ic('<path d="M3 21H37C45 21 45 33 37 33H3Z" fill="#a9683a"/><ellipse cx="38" cy="27" rx="4" ry="6" fill="#f0c98e"/><path d="M14 21C10 11 17 6 25 7 26 16 21 21 14 21Z" fill="#7ed23f"/>'),
  mantar: ic('<path d="M18 25H30L33 43H15Z" fill="#fff4dc"/><path d="M3 27C3 0 45 0 45 27Q24 33 3 27Z" fill="#ff4f4a"/><g class="spots"><circle cx="16" cy="16" r="3.5"/><circle cx="29" cy="12" r="3"/><circle cx="35" cy="21" r="3"/></g>'),
  yaprak: ic(`<path d="${LEAF}" fill="#ff9a2b"/><path class="thin" d="M8 40L32 17M19 29V20M19 29H28"/>`),
  buz: ic('<path d="M4 14H44L40 28 34 26 31 41 25 28 19 36 15 27 8 30Z" fill="#a8e4ff"/><path class="hl" d="M12 20H27"/>'),
  recine: ic('<path d="M3 12H45V21C45 26 40 25 39 30 38 36 31 36 31 29 30 25 26 26 25 34 24 44 15 43 16 33 16 26 11 25 9 28 5 30 3 26 3 21Z" fill="#ffab1f"/><path class="hl" d="M10 18H24"/>'),
  hareketli: ic('<rect x="9" y="17" width="30" height="13" rx="6" fill="#a9683a"/><path class="ln" d="M12 38H36M8 38L13 34M8 38L13 42M40 38L35 34M40 38L35 42"/>'),
  catlak: ic('<path d="M3 17H39C46 17 46 34 39 34H3Z" fill="#b98a5e"/><ellipse cx="39" cy="25.5" rx="4.5" ry="8" fill="#ecd3a2"/><path class="ln" d="M20 17L15 23 23 27 17 34"/><path class="ln" d="M17 40L15 44M27 40L30 44M22 41V45"/>'),
  yay: ic('<path class="ln" d="M15 45H33L15 38H33L15 31H33L24 26"/><path d="M4 18C6 7 15 12 24 7 33 12 42 7 44 18 37 27 11 27 4 18Z" fill="#ff8fbd"/><ellipse cx="24" cy="17" rx="8" ry="4" fill="#ffd23f"/>'),
  bulut: ic('<path d="M13 38C1 38 1 24 11 23 11 9 30 7 33 19 46 18 47 38 35 38Z" fill="#fff"/><path class="thin" d="M17 27Q19 23 23 24"/>'),
  cark: ic('<circle cx="24" cy="24" r="15" fill="#ffe9b8"/><path class="thin" d="M24 9V39M9 24H39"/><circle cx="24" cy="24" r="4" fill="#ff7a4a"/><g fill="#a9683a"><rect x="17" y="3" width="14" height="8" rx="4"/><rect x="17" y="37" width="14" height="8" rx="4"/><rect x="2" y="20" width="12" height="8" rx="4"/><rect x="34" y="20" width="12" height="8" rx="4"/></g>'),
  // enemies
  ari: ic('<g fill="#e6f7ff"><ellipse cx="19" cy="13" rx="6" ry="9" transform="rotate(-20 19 13)"/><ellipse cx="30" cy="13" rx="6" ry="9" transform="rotate(20 30 13)"/></g><ellipse cx="24" cy="29" rx="18" ry="13" fill="#ffcf2e"/><path class="stripe" d="M27 17V41M35 20V38"/><circle cx="14" cy="27" r="2" class="dot"/>'),
  baykus: ic('<path d="M7 6L17 11H31L41 6V28C41 48 7 48 7 28Z" fill="#a9764f"/><circle cx="16" cy="22" r="8" fill="#fff"/><circle cx="32" cy="22" r="8" fill="#fff"/><circle cx="17" cy="22" r="2.5" class="dot"/><circle cx="31" cy="22" r="2.5" class="dot"/><path d="M20 29H28L24 36Z" fill="#ffb52e"/>'),
  diken: ic('<path class="ln" d="M9 21L6 12M18 17L16 7M28 17L29 7M38 20L42 11"/><g fill="#9bd13b"><circle cx="38" cy="30" r="8"/><circle cx="28" cy="28" r="9"/><circle cx="17" cy="30" r="10"/></g><circle cx="13" cy="29" r="2" class="dot"/><circle cx="21" cy="29" r="2" class="dot"/><path class="thin" d="M13 36Q17 33 21 36"/>'),
  salyangoz: ic('<path d="M4 41C4 34 10 35 11 28V19C11 13 19 13 19 19V31H40C46 35 45 41 41 41Z" fill="#ffe0a0"/><path class="ln" d="M12 17L8 8M18 16L20 7"/><circle cx="31" cy="24" r="13" fill="#ff7a9a"/><path class="thin" d="M31 24C31 21 36 21 36 25 36 31 26 31 25 24 25 17 35 15 39 20"/>'),
  tukuren: ic('<path d="M12 20C6 44 42 44 36 20Z" fill="#7ed23f"/><ellipse cx="24" cy="19" rx="14" ry="6" fill="#c22e6c"/><path d="M12 17C10 4 30 1 37 11 30 9 20 11 12 17Z" fill="#a4e35b"/><circle cx="19" cy="29" r="2" class="dot"/><circle cx="29" cy="29" r="2" class="dot"/><circle cx="42" cy="8" r="4" fill="#d5f56b"/>'),
  orumcek: ic('<path class="thin" d="M24 2V14"/><path class="ln" d="M13 22L4 16M12 28H3M13 34L5 41M35 22L44 16M36 28H45M35 34L43 41"/><circle cx="24" cy="27" r="13" fill="#7a5bb0"/><circle cx="19" cy="26" r="4" fill="#fff"/><circle cx="29" cy="26" r="4" fill="#fff"/><circle cx="19.5" cy="27" r="1.5" class="dot"/><circle cx="28.5" cy="27" r="1.5" class="dot"/><path class="thin" d="M20 34Q24 37 28 34"/>'),
  penguen: ic('<path d="M10 27C10 3 38 3 38 27 38 48 10 48 10 27ZM10 24L3 35 11 36ZM38 24L45 35 37 36Z" fill="#3a5a86"/><path class="no" d="M15 29C14 16 23 17 24 22 25 17 34 16 33 29 33 44 15 44 15 29Z" fill="#fff"/><circle cx="19" cy="22" r="2" class="dot"/><circle cx="29" cy="22" r="2" class="dot"/><path d="M20 26H28L24 31Z" fill="#ffa21f"/>'),
  hayalet: ic('<path d="M8 43V22C8 0 40 0 40 22V43L34 38 29 44 24 38 19 44 14 38Z" fill="#e4fbff"/><ellipse cx="18" cy="21" rx="3" ry="4" class="dot"/><ellipse cx="30" cy="21" rx="3" ry="4" class="dot"/><ellipse cx="24" cy="30" rx="3" ry="3.5" class="dot"/>'),
};

// ---- boss portraits (64x64) ----
const CROWN = 'M20 15L18 3 26 9 32 1 38 9 46 3 44 15Z';
const bp = (b) => `<svg class="ic boss-ic" viewBox="0 0 64 64" aria-hidden="true">${b}</svg>`;
const eyes = (x1, x2, y) => `<circle cx="${x1}" cy="${y}" r="6" fill="#fff"/><circle cx="${x2}" cy="${y}" r="6" fill="#fff"/><circle cx="${x1 + 1.5}" cy="${y + 1}" r="2.2" class="dot"/><circle cx="${x2 - 1.5}" cy="${y + 1}" r="2.2" class="dot"/><path class="ln" d="M${x1 - 7} ${y - 9}L${x1 + 5} ${y - 4}M${x2 + 7} ${y - 9}L${x2 - 5} ${y - 4}"/>`;
const BOSS = {
  salyangoz: bp(`<circle cx="42" cy="36" r="20" fill="#ff7a9a"/><path class="thin" d="M44 38C44 32 54 33 53 41 51 51 36 48 36 37 37 25 51 21 58 29"/><path d="M8 60C4 40 6 22 22 22 38 22 38 40 36 60Z" fill="#ffd98c"/>${eyes(15, 29, 38)}<path class="ln" d="M16 52Q22 47 28 52"/><path d="${CROWN}" fill="#ffc83d" transform="translate(-10 8)"/>`),
  kralice: bp(`<path d="M14 30C-6 20 4 2 20 18ZM50 30C70 20 60 2 44 18Z" fill="#e6f7ff"/><circle cx="32" cy="39" r="22" fill="#ffcf2e"/><path class="stripe" d="M14 51H50M20 57.500H44"/>${eyes(24, 40, 36)}<path class="ln" d="M27 46Q32 43 37 46"/><path d="${CROWN}" fill="#ff8a2b" transform="translate(0 3)"/>`),
  kont: bp(`<path d="M4 62C4 44 12 40 32 40 52 40 60 44 60 62Z" fill="#9c1f3a"/><path d="M11 14L22 21H42L53 14V38C53 60 11 60 11 38Z" fill="#7a5a86"/>${eyes(22, 42, 36)}<circle cx="42" cy="36" r="9" class="ln" stroke="#ffc83d"/><path d="M28 43H36L32 51Z" fill="#ffb52e"/><path d="M20 18V3H44V18ZM12 18H52" fill="#2c2540"/>`),
  yeti: bp(`<path d="M6 60C2 44 4 30 9 24 6 14 14 8 20 11 26 3 38 3 44 11 50 8 58 14 55 24 60 30 62 44 58 60L50 55 43 62 32 56 21 62 14 55Z" fill="#eaf6ff"/><path d="M14 36C14 20 50 20 50 36 50 52 14 52 14 36Z" fill="#6fb9e6"/>${eyes(24, 40, 33)}<path d="M23 43H41V48H23Z" fill="#fff"/><path class="thin" d="M29 43V48M35 43V48"/>`),
  ejder: bp(`<path d="M14 22L4 4 24 12ZM50 22L60 4 40 12Z" fill="#ffe14d"/><path d="M10 30C10 8 54 8 54 30 54 40 48 44 46 52 44 62 20 62 18 52 16 44 10 40 10 30Z" fill="#23b5b0"/>${eyes(21, 43, 29)}<path class="no" d="M21 46C21 38 43 38 43 46 43 58 21 58 21 46Z" fill="#8ff0dc"/><circle cx="27" cy="45" r="1.8" class="dot"/><circle cx="37" cy="45" r="1.8" class="dot"/><path class="thin" d="M24 52Q32 57 40 52"/><path d="M26 52L28 57 30 53ZM34 53L36 57 38 52Z" fill="#fff" stroke-width="2"/>`),
};
const TIPS = {
  bahar: 'Mantara bas, göğe fırla!',
  yaz: 'Reçine yapışır, arı dolaşır!',
  sonbahar: 'Yapraklar bir kez taşır!',
  kis: 'Buz kayar, erken yön ver!',
  yildiz: 'Yıldızlar yanıp söner!',
};
const TO_SEASON = { bahar: 'İlkbahara', yaz: 'Yaza', sonbahar: 'Sonbahara', kis: 'Kışa', yildiz: 'Yıldızlara' };
// [face, side] per season, for buttons and bars
const ACCENT = { bahar: ['#ff5f9e', '#b92a66'], yaz: ['#ffb300', '#c47400'], sonbahar: ['#ff7a1f', '#b8430f'], kis: ['#2fb4ee', '#16709f'], yildiz: ['#2cc9d4', '#107583'] };
const MISSION_ICON = { seeds: 'seed', height: 'peak', airjumps: 'up', stomps: 'swords', slams: 'combo', bosses: 'crown', chests: 'sandik', barrels: 'fici', combo: 'combo', fevers: 'flame', golds: 'altin', vines: 'sarmasik', tunnels: 'kovuk' };
const UPGRADE_ICON = { can: 'heart', zipla: 'legs', miknatis: 'miknatis', ucus: 'ucus', cilgin: 'flame', kalkan: 'kalkan' };
const QUALITY = [['auto', 'Otomatik'], ['high', 'Yüksek'], ['low', 'Düşük']];

// ---- costume swatch ----
const css = (c) => (typeof c === 'number' ? '#' + c.toString(16).padStart(6, '0') : typeof c === 'string' ? (/^[0-9a-f]{6}$/i.test(c) ? '#' + c : c.replace(/^0x/, '#')) : null);
function palette(colors) {
  const src = colors && typeof colors === 'object' ? colors : [];
  const list = Object.values(src).map(css).filter(Boolean);
  const pick = (names, i, fallback) => {
    if (!Array.isArray(src)) for (const k of Object.keys(src)) if (names.test(k) && css(src[k])) return css(src[k]);
    return list[i] || fallback;
  };
  return { fur: pick(/fur|body|main|base|kurk|govde/i, 0, '#d9783a'), belly: pick(/belly|light|cream|face|karin/i, 1, '#ffe3bd'), tail: pick(/tail|dark|kuyruk/i, 2, list[0] || '#b85c26'), extra: pick(/accent|scarf|extra|hat|ear/i, 3, list[2] || '#ff5f9e') };
}
function face(colors) {
  const c = palette(colors);
  return `<svg class="ic face" viewBox="0 0 64 60" aria-hidden="true">
    <path d="M41 55C62 57 68 38 57 27 52 21 55 15 60 17 62 5 46 1 40 11 35 20 47 27 45 37Z" fill="${c.tail}"/>
    <path d="M9 23C4 14 6 7 9 2 14 6 20 10 21 17ZM45 23C50 14 48 7 45 2 40 6 34 10 33 17Z" fill="${c.fur}"/>
    <path d="M27 12C41 12 47 21 48 31 53 40 44 54 27 54 10 54 1 40 6 31 7 21 13 12 27 12Z" fill="${c.fur}"/>
    <path class="no" d="M27 35C33 29 45 34 44 42 42 49 35 52 27 52 19 52 12 49 10 42 9 34 21 29 27 35Z" fill="${c.belly}"/>
    <circle cx="16.5" cy="29" r="4" class="dot"/><circle cx="37.5" cy="29" r="4" class="dot"/>
    <circle cx="18" cy="27.5" r="1.5" class="glint"/><circle cx="39" cy="27.5" r="1.5" class="glint"/>
    <path d="M24 43H30V48.500H24Z" fill="#fff" stroke-width="2"/><path class="thin" d="M19 41Q23 45 27 41.5 31 45 35 41"/><path d="M24 35.500H30L27 39Z" class="dot"/></svg>`;
}


// Small hats on the swatches, by skin id
const HATS = {
  kestane: '<path d="M27 13C19 4 27-3 38-1 38 8 34 13 27 13Z" fill="#6fcf3f"/>',
  kar: '<path d="M13 14C14-2 40-2 41 14Z" fill="#ef3e5b"/><path d="M11 13H43" stroke="#fff" stroke-width="6"/><circle cx="27" cy="0" r="4" fill="#fff"/>',
  gece: '<path d="M7 21C18 14 36 14 47 21V25C36 19 18 19 7 25Z" fill="#ff3d5e"/>',
  korsan: '<path d="M7 17C10 5 20 7 27-1 34 7 44 5 47 17Q27 10 7 17Z" fill="#25366e"/><circle cx="27" cy="8" r="3" fill="#fff" stroke-width="2"/>',
  seftali: '<g fill="#fff"><circle cx="15" cy="9" r="4"/><circle cx="22" cy="9" r="4"/><circle cx="15" cy="16" r="4"/><circle cx="22" cy="16" r="4"/></g><circle cx="18.5" cy="12.5" r="3.5" fill="#ffd23f"/>',
  ari: '<path class="thin" d="M22 13Q20 4 15 2M32 13Q34 4 39 2"/><circle cx="14" cy="1" r="3.5" fill="#ffcf1f"/><circle cx="40" cy="1" r="3.5" fill="#ffcf1f"/>',
  yildiz: '<path d="M15 14L13 0 21 6 27-3 33 6 41 0 39 14Z" fill="#ffc83d"/>',
  viking: '<path d="M12 12C4 12 1 4 4-2 8 4 12 4 16 5ZM42 12C50 12 53 4 50-2 46 4 42 4 38 5Z" fill="#fff4dc"/><path d="M10 18C10-2 44-2 44 18Q27 12 10 18Z" fill="#9fb4c2"/>',
  astronot: '<path d="M27 3C46 3 53 17 52 32 51 48 42 56 27 56 12 56 3 48 2 32 1 17 8 3 27 3Z" fill="#bfe8ff55"/><path class="hl" d="M10 16Q14 9 21 8"/>',
};
const swatch = (s) => face(s?.colors).replace('</svg>', `${HATS[s?.id] || ''}</svg>`);

const row = (icon, name, text) => `<li>${icon.startsWith('<') ? icon : I[icon]}<div><b>${name}</b><span>${text}</span></div></li>`;
const list = (...rows) => `<ul>${rows.map((x) => row(...x)).join('')}</ul>`;
const badge = (id, label) => `<div class="badge" data-b="${id}" role="img" aria-label="${label}"><svg class="ring" viewBox="0 0 56 56" aria-hidden="true"><circle cx="28" cy="28" r="23"/>${id === 'kalkan' ? '' : '<circle class="left" cx="28" cy="28" r="23" pathLength="100"/>'}</svg>${I[id]}</div>`;
const tile = (act, icon, label, dot = '') => `<button class="tile" data-act="${act}">${icon}<span>${label}</span>${dot ? `<i class="dot-new" data-r="${dot}"></i>` : ''}</button>`;
const toggles = `<button class="tile" data-tog="music">${I.music}<span>Müzik</span></button><button class="tile" data-tog="sfx">${I.sfx}<span>Ses</span></button>`;
const sign = (t, x = '') => `<h2 class="sign" ${x}><span>${t}</span></h2>`;
const closeBtn = `<button class="round x" data-act="close" aria-label="Kapat">${I.close}</button>`;
const purse = `<div class="pill purse">${I.seed}<b data-purse>0</b></div>`;
// Animated thumb for the three moves
const DEMO = { drag: '<path d="M14 26H106M14 26L26 15M14 26L26 37M106 26L94 15M106 26L94 37"/>', tap: '<circle cx="60" cy="26" r="13"/><circle cx="60" cy="26" r="24" opacity=".45"/>', slam: '<path d="M60 2V48M60 50L44 34M60 50L76 34"/>' };
const demo = (k) => `<div class="demo ${k}" aria-hidden="true"><svg viewBox="0 0 120 56">${DEMO[k]}</svg><div class="thumb">${I.hand}</div></div>`;
const mouse = typeof matchMedia === 'function' && matchMedia('(hover: hover) and (pointer: fine)').matches;
const STEPS = [
  ['drag', 'Sürükle', mouse ? 'Basılı tut ve çek ya da ok tuşları' : 'Parmağını sağa sola kaydır'],
  ['tap', 'Havada dokun', mouse ? 'Tıkla ya da Boşluk: bir kez daha zıpla' : 'Bir kez daha zıplarsın'],
  ['slam', 'Aşağı fırlat', mouse ? 'Hızla aşağı çek ya da aşağı ok: çakıl' : 'Hızla aşağı kaydır, yere çakıl'],
];

const TABS = [
  ['hamle', 'Hamle', `<div class="moves">${[
    ['drag', 'Sürükle', 'Fındık kendi zıplar. Sen ağacın çevresinde döndür.'],
    ['tap', 'Dokun', 'Havada bir kez daha zıpla. Sarmaşıktan atla, fıçıyı ateşle.'],
    ['slam', 'Hızla aşağı kaydır', 'Yere çakıl: sandık açar, kütük kırar, her düşmanı ezer.'],
  ].map(([k, n, t]) => `<div class="move">${demo(k)}<div><b>${n}</b><span>${t}</span></div></div>`).join('')}</div>${list(
    ['flame', 'Çılgın Mod', 'Tohum topla, düşman ez, göstergeyi doldur: sınırsız zıpla, hasar alma, iki kat tohum kazan.'],
    ['heart', 'Kalpler', 'Düşmek ya da çarpmak bir kalp götürür.'])}`],
  ['zemin', 'Zemin', list(['dal', 'Dal', 'Sağlamdır, güven.'], ['mantar', 'Mantar', 'Çok yükseğe fırlatır.'], ['yaprak', 'Yaprak', 'Bir kez taşır, sonra kopar.'], ['yay', 'Yaylı çiçek', 'Üstüne çakıl, göğe fırla.'], ['bulut', 'Bulut', 'Önce çöker, sonra fırlatır.'], ['catlak', 'Çatlak kütük', 'Çakılınca kırılır. Altında ödül olabilir.'], ['buz', 'Buz', 'Kaydırır, erken yön ver.'], ['recine', 'Reçine', 'Yapışır, az zıplatır.'], ['yildiz', 'Yıldız', 'Yanıp söner, anını kolla.'], ['hareketli', 'Gezen dal', 'Sağa sola gider.'], ['cark', 'Dönme dolap', 'Koltuklar daire çizer.'])],
  ['esya', 'Eşya', list(['seed', 'Altın tohum', 'Biriktir: kostüm ve güç al.'], ['altin', 'Altın palamut', '10 tohum değerinde, iyi saklanır.'], ['sandik', 'Sandık', 'Yanına çakıl, açılsın.'], ['heart', 'Kalp', 'Bir can geri verir.'], ['ucus', 'Karahindiba', 'Seni bir süre uçurur.'], ['kalkan', 'Kalkan palamutu', 'Bir çarpmadan korur.'], ['miknatis', 'Mıknatıs', 'Tohumları sana çeker.'], ['zaman', 'Kum saati', 'Dünyayı yavaşlatır.'], ['fici', 'Fıçı', 'İçine gir, dokun, fırla.'], ['sarmasik', 'Sarmaşık', 'Tutununca tırmanır, dokununca atlar.'], ['ruzgar', 'Rüzgâr', 'Seni yukarı taşır.'], ['kovuk', 'Kovuk', 'Gövdenin içinden kestirme yol.'])],
  ['dusman', 'Düşman', `<p class="note">Üstüne zıpla. Çakılmak hepsini yener.</p>${list(['ari', 'Arı', 'Yandan çarpar.'], ['baykus', 'Baykuş', 'Süzülür, inip çıkar.'], ['diken', 'Dikenli tırtıl', 'Üstüne zıplama! Yalnız çakıl.'], ['salyangoz', 'Salyangoz', 'İlk zıplayışta kabuğu kayar gider.'], ['tukuren', 'Tüküren çiçek', 'Damla fırlatır, yayını izle.'], ['orumcek', 'Örümcek', 'İpinde iner çıkar.'], ['penguen', 'Penguen', 'Karnının üstünde hızla kayar.'], ['hayalet', 'Hayalet', 'Silikken zararsızdır.'])}`],
  ['boss', 'Boss', `<p class="note">Her mevsimde bir boss bekler. Zayıf anını kolla: üstüne zıplamak 1, çakılmak 2 vurur.</p>${list(...BOSSES.map((id, i) => [BOSS[id] || I.crown, BOSS_NAMES[id], `${SEASONS[i].name} · ${i * SEASON_H + ARENA_AT}. metre`]))}`],
];

const PATH = 'M16 60C48 66 56 26 90 32S132 66 162 54 210 14 240 26 280 48 304 22';
const HTML = `
<div class="edge" data-r="edge" aria-hidden="true"></div><div class="flash" data-r="flash" aria-hidden="true"></div>
<section class="screen menu" data-s="menu" aria-label="Ana menü">
  <h1 class="title"><svg class="logo" role="img" aria-label="Mevsim Ağacı"><use href="#logo"/></svg></h1>
  <div class="dock">
    <div class="stats">
      <div class="pill" data-r="bestPill">${I.peak}<span><small>En iyi</small> <b data-r="best">0 m</b></span></div>
      <div class="pill">${I.seed}<span><small>Tohum</small> <b data-r="total">0</b></span></div>
    </div>
    <button class="btn primary huge" data-act="play"><span>OYNA</span></button>
    <button class="quest" data-act="missions"><i class="q-bar" data-r="qBar"></i><i class="q-ic" data-r="qIcon"></i><span class="q-t"><small>Görev</small><b data-r="qText"></b></span><em data-r="qNum"></em>${I.chev}</button>
    <div class="tiles">${tile('shop', I.up, 'Geliştir', 'dotShop')}<button class="tile" data-act="skins"><i data-r="tileFace"></i><span>Kostümler</span><i class="dot-new" data-r="dotSkin"></i></button>${tile('help', I.help, 'Nasıl oynanır?')}${tile('settings', I.gear, 'Ayarlar')}</div>
  </div>
</section>

<section class="screen hud" data-s="hud" aria-label="Oyun göstergeleri">
  <div class="hud-l">
    <div class="hearts" data-r="hearts" role="img"></div>
    <div class="pill seeds" aria-label="Toplanan tohum">${I.seed}<b data-r="seeds">0</b></div>
  </div>
  <div class="hud-c">
    <div class="height"><span data-r="h">0</span><small>m</small></div>
    <div class="fever" data-r="fever" role="img" aria-label="Çılgın Mod göstergesi">
      <svg viewBox="0 0 200 58" aria-hidden="true"><defs><linearGradient id="fg" x1="0" x2="1"><stop offset="0" stop-color="#ffe14d"/><stop offset="1" stop-color="#ff5a1f"/></linearGradient><linearGradient id="fg2" x1="1" x2="0"><stop offset="0" stop-color="#ffe14d"/><stop offset="1" stop-color="#ff5a1f"/></linearGradient></defs>
        <path class="f-out" d="M14 9Q38 38 100 39 162 38 186 9"/><path class="f-in" d="M14 9Q38 38 100 39 162 38 186 9"/>
        <g data-r="fFill" class="f-fill"><path pathLength="100" stroke="url(#fg)" d="M14 9Q38 38 100 39"/><path pathLength="100" stroke="url(#fg2)" d="M186 9Q162 38 100 39"/></g>
        <path class="f-hl" d="M19 9Q42 33 82 35"/></svg>
      <div class="f-badge">${I.flame}<b data-r="fSec"></b></div><span class="f-label">Çılgın Mod!</span>
    </div>
  </div>
  <button class="round" data-act="pause" aria-label="Duraklat">${I.pause}</button>
  <div class="stalk" aria-hidden="true"><i data-r="next"></i><div class="rail"><div class="sap" data-r="fill"></div><u style="bottom:${(ARENA_AT / SEASON_H * 100).toFixed(0)}%"></u></div><i data-r="now"></i></div>
  <div class="badges">${badge('ucus', 'Uçuş açık')}${badge('miknatis', 'Mıknatıs açık')}${badge('zaman', 'Zaman yavaş')}${badge('kalkan', 'Kalkan açık')}</div>
  <div class="combo" data-r="combo" aria-hidden="true"><b data-r="comboN">2</b><span>kombo</span></div>
  <div class="bossbar" data-r="bossBar" role="img"><i data-r="bossIcon"></i><div><b data-r="bossName"></b><div class="pips" data-r="bossPips"></div></div></div>
  <div class="lane"><div class="quest-done" data-r="mCard" role="status"><i data-r="mIcon"></i><div><small>Görev tamam!</small><b data-r="mText"></b></div><em data-r="mPay"></em></div>
    <div class="tut" data-r="tut" role="status"></div></div>
</section>

<div class="banner" data-r="banner" role="status"><i data-r="bIcon"></i><b data-r="bName"></b><span data-r="bTip"></span></div>
<div class="versus" data-r="versus" role="status"><div class="v-band"><i data-r="vIcon"></i><div><small>Boss geliyor</small><b data-r="vName"></b></div></div></div>
<div class="count" data-r="count" aria-hidden="true"></div>

<section class="screen modal" data-s="pause" role="dialog" aria-modal="true" aria-label="Duraklatıldı">
  <div class="sheet">${sign('Mola')}
    <button class="btn primary big" data-act="resume">${I.play}DEVAM</button>
    <div class="pair"><button class="btn" data-act="restart">${I.again}Baştan</button><button class="btn" data-act="home">${I.home}Ana menü</button></div>
    <div class="tiles two">${toggles}</div>
  </div>
</section>

<section class="screen modal" data-s="over" role="dialog" aria-modal="true" aria-label="Oyun bitti">
  <div class="sheet over">${sign('Düştün!', 'data-r="oTitle"')}
    <div class="over-body">
      <div class="score"><b data-r="oH">0</b><span>metre</span><div class="ribbon" data-r="ribbon">Yeni rekor!</div>
        <div class="burst" data-r="burst" aria-hidden="true">${Array.from({ length: 12 }, (_, i) => `<svg viewBox="0 0 48 48" style="--a:${i * 30 + (i % 3) * 7}deg;--d:${110 + (i % 4) * 18}px;color:${ACCENT[SEASONS[i % 5].id][0]}"><path d="${LEAF}" fill="currentColor"/></svg>`).join('')}</div></div>
      <div class="path" aria-hidden="true"><svg viewBox="0 0 320 80"><path class="p-out" d="${PATH}"/><path class="p-in" d="${PATH}"/><path class="p-fill" data-r="pFill" pathLength="100" d="${PATH}"/></svg>
        ${[...SEASONS.map((s) => `<i class="node" data-node>${I[s.id]}</i>`), `<i class="node" data-node>${I.crown}</i>`].join('')}<i class="p-flag" data-r="pFlag">${I.peak}</i><i class="p-me" data-r="pMe"></i></div>
      <p class="near" data-r="near"></p>
      <div class="cells">${[['seed', 'Tohum', 'oSeeds'], ['swords', 'Düşman', 'oStomps'], ['combo', 'Kombo', 'oCombo'], ['sandik', 'Sandık', 'oChests'], ['crown', 'Boss', 'oBosses']].map(([i, n, k]) => `<div>${I[i]}<b data-r="${k}">0</b><small>${n}</small></div>`).join('')}</div>
      <div class="o-missions" data-r="oMissions"></div>
      <div class="goal" data-r="goal"><i data-r="gFace"></i><div><span data-r="gText"></span><div class="track"><div class="fill" data-r="gFill"></div></div></div></div>
    </div>
    <div class="foot-btns"><button class="btn home" data-act="home" aria-label="Ana menü">${I.home}</button><button class="btn primary big" data-act="restart">${I.again}TEKRAR</button></div>
  </div>
</section>

<section class="screen bottom-s" data-s="skins" role="dialog" aria-label="Kostümler"><div class="sheet bottom">${sign('Kostümler')}${purse}${closeBtn}<div class="grid" data-r="grid"></div></div></section>
<section class="screen bottom-s" data-s="shop" role="dialog" aria-label="Geliştir"><div class="sheet bottom tall">${sign('Geliştir')}${purse}${closeBtn}<div class="ups" data-r="ups"></div></div></section>
<section class="screen bottom-s" data-s="missions" role="dialog" aria-label="Görevler"><div class="sheet bottom">${sign('Görevler')}${closeBtn}<div class="m-list"><div data-r="mList"></div><p class="note" data-r="mNote"></p></div></div></section>
<section class="screen bottom-s" data-s="settings" role="dialog" aria-label="Ayarlar"><div class="sheet bottom">${sign('Ayarlar')}${closeBtn}<div class="sets">
  <button class="set" data-tog="music" role="switch">${I.music}<b>Müzik</b><i class="switch"></i></button><button class="set" data-tog="sfx" role="switch">${I.sfx}<b>Ses</b><i class="switch"></i></button>
  <div class="set col"><b id="q-l">Görüntü kalitesi</b><div class="seg" role="radiogroup" aria-labelledby="q-l">${QUALITY.map(([v, n]) => `<button role="radio" data-q="${v}">${n}</button>`).join('')}</div><small>Oyun takılıyorsa Düşük'ü seç.</small></div></div></div></section>

<section class="screen modal" data-s="help" role="dialog" aria-modal="true" aria-label="Nasıl oynanır?">
  <div class="sheet help">${sign('Nasıl oynanır?')}${closeBtn}
    <div class="tabs" role="tablist">${TABS.map(([id, n]) => `<button role="tab" id="t-${id}" data-tab="${id}" aria-controls="p-${id}">${n}</button>`).join('')}</div>
    ${TABS.map(([id, , body]) => `<div class="scroll" role="tabpanel" id="p-${id}" aria-labelledby="t-${id}" tabindex="0">${body}</div>`).join('')}
  </div>
</section>
<div class="toast" data-r="toast" role="status"></div>`;

export function createUI(bus) {
  const root = document.createElement('div');
  root.id = 'ui';
  root.innerHTML = HTML;
  document.body.appendChild(root);
  document.getElementById('boot')?.classList.add('done');

  const r = {}, screens = {}, badges = {}, handlers = {};
  const all = (q) => [...root.querySelectorAll(q)];
  for (const e of all('[data-r]')) r[e.dataset.r] = e;
  for (const e of all('[data-s]')) { screens[e.dataset.s] = e; e.inert = true; }
  for (const e of all('[data-b]')) badges[e.dataset.b] = { el: e, left: e.querySelector('.left'), on: false, q: -1 };
  const calm = matchMedia('(prefers-reduced-motion: reduce)');
  const skins = Array.isArray(Squirrel.SKINS) ? Squirrel.SKINS : [];
  const fmt = (n) => Math.round(n || 0).toLocaleString('tr-TR');
  const skinNow = () => skins.find((k) => k.id === save.skin) || skins[0];

  let save = { best: 0, seeds: 0, skins: [], skin: '', music: true, sfx: true, played: 0, upgrades: {}, missions: [], doneMissions: [], quality: 'auto' };
  let screen = '', sub = '', season = SEASONS[0], raf = 0, counting = 0, overAt = 0;
  let bannerT = 0, toastT = 0, comboT = 0, versusT = 0, cardT = 0;
  const last = { h: -1, seeds: -1, combo: 0, season: '', hp: -1, maxHp: -1, fever: -1, blaze: false, sec: -1, boss: '', bossHp: -1, bossMax: -1 };
  const known = {};            // mission values before the run, so the bars can grow from there
  const cards = [];            // finished missions waiting to be shown

  const emit = (name, v) => { for (const f of handlers[name] || []) f(v); };
  const click = () => bus.emit('ui', { name: 'click' });
  const pop = (el, frames, ms, easing = 'cubic-bezier(.3,1.5,.5,1)', delay = 0) => { if (!calm.matches && el?.animate) el.animate(frames, { duration: ms, easing, delay, fill: delay ? 'backwards' : 'none' }); };
  const bump = (el, from = 1.35, ms = 200) => pop(el, [{ transform: `scale(${from})` }, { transform: 'scale(1)' }], ms);
  const hide = (el) => el.classList.remove('on');

  function setSeason(s) {
    season = s;
    const c = ACCENT[s.id] || ACCENT.bahar;
    root.style.setProperty('--c', c[0]);
    root.style.setProperty('--cd', c[1]);
    r.now.innerHTML = I[s.id];
    r.next.innerHTML = I[SEASONS[(SEASONS.indexOf(s) + 1) % SEASONS.length].id];
  }
  const vis = (name, on) => { const e = screens[name]; e.classList.toggle('on', on); e.inert = !on; };
  // One main screen (menu/hud/pause/over) plus at most one sheet above the menu.
  function show(name, sheet = '') {
    if (name !== screen) { cancelAnimationFrame(raf); stopCount(); }
    screen = name; sub = sheet;
    for (const k in screens) vis(k, k === name || k === sheet || (k === 'hud' && name === 'pause'));
    if (name === 'pause') screens.hud.inert = true;
    root.dataset.screen = name; root.dataset.sheet = sheet;
    hide(r.toast);
    if (name !== 'hud') { hide(r.banner); hide(r.versus); clearTimeout(comboT); hide(r.combo); r.edge.className = 'edge'; }
    if (sheet) screens.menu.inert = true;
  }
  const focus = (el) => el && el.focus({ preventScroll: true });

  // ---- buttons ----
  function stopCount() { clearTimeout(counting); counting = 0; hide(r.count); }
  function resume() {          // a short 3-2-1 so the thumb is back in place
    show('hud'); screens.hud.inert = true;
    let n = 3;
    const tick = () => {
      if (document.hidden) { stopCount(); api.showPause(); return; }
      if (n === 0) { stopCount(); emit('resume'); return; }
      r.count.textContent = n--; r.count.classList.add('on');
      pop(r.count, [{ transform: 'scale(1.7)', opacity: 0 }, { transform: 'scale(1)', opacity: 1 }], 260);
      counting = setTimeout(tick, 380);
    };
    tick();
  }
  function closeSheet() { const from = sub; show('menu'); focus(screens.menu.querySelector(`[data-act="${from}"]`)); }
  const openSheet = (name, target) => { show('menu', name); focus(target || screens[name].querySelector('.x')); };
  const acts = {
    play: () => emit('play'), pause: () => emit('pause'), resume, restart: () => emit('restart'), home: () => emit('home'), close: closeSheet,
    skins: () => { renderSkins(); const cur = r.grid.querySelector('[aria-pressed="true"]'); openSheet('skins', cur); if (cur) r.grid.scrollTop = Math.max(0, cur.offsetTop - 60); },
    shop: () => { renderShop(); openSheet('shop'); r.ups.scrollTop = 0; },
    missions: () => { renderMissions(); openSheet('missions'); },
    settings: () => openSheet('settings'),
    help: () => { tab('hamle'); openSheet('help'); },
  };
  function tab(id, move) {
    for (const b of all('[data-tab]')) { const on = b.dataset.tab === id; b.setAttribute('aria-selected', on); b.tabIndex = on ? 0 : -1; if (on && move) focus(b); }
    for (const p of all('.help .scroll')) { p.hidden = p.id !== `p-${id}`; if (!p.hidden) p.scrollTop = 0; }
  }
  root.addEventListener('click', (e) => {
    const b = e.target.closest('button');
    if (!b) { if (sub && e.target === screens[sub]) closeSheet(); return; }
    if (screen === 'over' && performance.now() - overAt < 260) return;   // a tap meant for the game
    click();
    const d = b.dataset;
    if (d.act) { if (!screens[d.act]) b.blur(); acts[d.act](); }
    else if (d.tog) { save[d.tog] = !save[d.tog]; syncSettings(); emit(d.tog, save[d.tog]); }
    else if (d.q) { save.quality = d.q; syncSettings(); emit('quality', d.q); }
    else if (d.tab) tab(d.tab);
    else if (d.skin) pickSkin(d.skin, b);
    else if (d.up) pickUpgrade(d.up, b);
  });
  // Registered before main.js adds its own Escape = pause, so a handled key must stop there.
  addEventListener('keydown', (e) => {
    const t = e.target.dataset?.tab;
    if (t && (e.key === 'ArrowRight' || e.key === 'ArrowLeft')) {
      const i = TABS.findIndex((x) => x[0] === t) + (e.key === 'ArrowRight' ? 1 : -1);
      tab(TABS[(i + TABS.length) % TABS.length][0], true); e.preventDefault(); return;
    }
    if (e.key !== 'Escape' && e.key !== 'p') return;
    if (sub && e.key === 'Escape') closeSheet();
    else if (screen === 'pause') { click(); resume(); } else return;
    e.stopImmediatePropagation();
  });
  function syncSettings() {
    for (const b of all('[data-tog]')) {
      const on = !!save[b.dataset.tog], label = b.dataset.tog === 'music' ? 'Müzik' : 'Ses';
      if (b.getAttribute('role') === 'switch') b.setAttribute('aria-checked', on);
      else { b.setAttribute('aria-pressed', on); b.setAttribute('aria-label', `${label} ${on ? 'açık' : 'kapalı'}`); }
    }
    const q = QUALITY.some((x) => x[0] === save.quality) ? save.quality : 'auto';
    for (const b of all('[data-q]')) b.setAttribute('aria-checked', b.dataset.q === q);
  }

  // ---- shop ----
  const owns = (id) => save.skins.includes(id);
  const nudge = (el) => pop(el, [{ transform: 'translateX(-6px)' }, { transform: 'translateX(6px)' }, { transform: 'translateX(-3px)' }, { transform: 'none' }], 240, 'ease');
  const tooDear = (cost, el) => { api.showToast(`${fmt(cost - save.seeds)} tohum daha topla`); nudge(el); };
  function pickSkin(id, el) {
    const s = skins.find((k) => String(k.id) === id);
    if (!s) return;
    if (owns(s.id)) { if (s.id !== save.skin) emit('skin', s.id); }
    else if (save.seeds >= s.cost) { emit('buy', s.id); if (owns(s.id)) api.showToast(`${s.name} artık senin!`); }
    else tooDear(s.cost, el);
  }
  const levelOf = (id) => save.upgrades[id] || 0;
  function pickUpgrade(id, el) {
    const u = UPGRADES.find((k) => k.id === id), lv = levelOf(id);
    if (!u || lv >= u.costs.length) return;
    if (save.seeds < u.costs[lv]) return tooDear(u.costs[lv], el);
    emit('upgrade', id);
    if (levelOf(id) > lv) {
      const li = r.ups.querySelector(`[data-u="${id}"]`);
      bump(li?.querySelector('.ic'), 1.6, 380); bump(li?.querySelectorAll('.lv i')[lv], 2.4, 420);
    }
  }
  const progress = (have, cost) => `<i class="part" style="transform:scaleX(${Math.min(1, have / (cost || 1)).toFixed(3)})"></i>`;
  // Rebuild a list without losing scroll or focus
  function refill(box, html, key) {
    const was = document.activeElement?.dataset?.[key], top = box.scrollTop;
    box.innerHTML = html; box.scrollTop = top;
    if (was) focus([...box.querySelectorAll('button')].find((c) => c.dataset[key] === was));
  }
  function renderSkins() {
    refill(r.grid, skins.map((s) => {
      const have = owns(s.id), sel = have && s.id === save.skin, can = !have && save.seeds >= s.cost;
      const state = sel ? 'sel' : have ? 'own' : can ? 'can' : 'far';
      const foot = sel ? `<em>${I.check}Seçili</em>` : have ? '<em>Giy</em>' : can ? `<em>${I.seed}${fmt(s.cost)}</em>` : `<em>${progress(save.seeds, s.cost)}<span>${I.seed}${fmt(s.cost)}</span></em>`;
      const say = sel ? 'seçili' : have ? 'senin, giymek için dokun' : can ? `${s.cost} tohuma al` : `${s.cost} tohum gerekli, ${save.seeds} tohumun var`;
      return `<button class="card ${state}" data-skin="${s.id}" aria-pressed="${sel}" aria-label="${s.name}: ${say}">${swatch(s)}<b>${s.name}</b>${foot}</button>`;
    }).join(''), 'skin');
  }
  function renderShop() {
    refill(r.ups, UPGRADES.map((u) => {
      const lv = levelOf(u.id), max = lv >= u.costs.length, cost = u.costs[lv], can = !max && save.seeds >= cost;
      const pips = u.costs.map((_, i) => `<i class="${i < lv ? 'full' : ''}"></i>`).join('');
      const btn = max ? `<span class="buy max">${I.check}Tamam</span>` : `<button class="buy ${can ? 'can' : 'far'}" data-up="${u.id}" aria-label="${u.name}, ${lv + 1}. seviye, ${cost} tohum${can ? '' : ', tohum yetmiyor'}">${can ? '' : progress(save.seeds, cost)}<span>${I.seed}${fmt(cost)}</span></button>`;
      return `<div class="up" data-u="${u.id}">${I[UPGRADE_ICON[u.id]] || I.up}<div><b>${u.name}</b><span>${u.text}</span><div class="lv" role="img" aria-label="Seviye ${lv}/${u.costs.length}">${pips}</div></div>${btn}</div>`;
    }).join(''), 'up');
  }

  // ---- missions ----
  const missionList = (src) => (Array.isArray(src) ? src : []).map((a) => ({ m: missionById(a.id), v: a.value || 0 })).filter((x) => x.m);
  const missionRow = ({ m, v }, from = v) => {
    const done = v >= m.goal;
    return `<div class="mission ${done ? 'done' : ''}"><i>${done ? I.check : I[MISSION_ICON[m.stat]] || I.target}</i><div><b>${m.text}</b><div class="track"><div class="fill" data-to="${Math.min(1, v / m.goal).toFixed(3)}" style="transform:scaleX(${Math.min(1, from / m.goal).toFixed(3)})"></div></div></div><em>${done ? 'Tamam' : `${fmt(v)}/${fmt(m.goal)}`}</em><strong>${I.seed}${m.reward}</strong></div>`;
  };
  function renderMissions() {
    const l = missionList(save.missions);
    r.mList.innerHTML = l.map((x) => missionRow(x)).join('');
    r.mNote.textContent = l.length ? 'Biten görevin yerine yenisi gelir.' : 'Bütün görevleri bitirdin. Sırada göğün tepesi var!';
  }
  function renderQuest() {     // the one-line strip in the menu: the mission closest to done
    const l = missionList(save.missions).sort((a, b) => b.v / b.m.goal - a.v / a.m.goal)[0];
    r.qIcon.innerHTML = l ? I[MISSION_ICON[l.m.stat]] || I.target : I.crown;
    r.qText.textContent = l ? l.m.text : 'Hepsi tamam!';
    r.qNum.textContent = l ? `${fmt(l.v)}/${fmt(l.m.goal)}` : '';
    r.qBar.style.transform = `scaleX(${l ? Math.min(1, l.v / l.m.goal).toFixed(3) : 1})`;
  }
  function nextCard() {
    cardT = 0;
    const m = cards.shift();
    if (!m) return;
    r.mIcon.innerHTML = I[MISSION_ICON[m.stat]] || I.target; r.mText.textContent = m.text; r.mPay.innerHTML = `+${m.reward}${I.seed}`;
    r.mCard.classList.add('on');
    pop(r.mCard, [{ transform: 'translateX(-115%) rotate(-5deg)' }, { transform: 'none' }], 420, 'cubic-bezier(.2,1.3,.4,1)');
    bump(r.mPay, 0.2, 700);
    cardT = setTimeout(() => { hide(r.mCard); cardT = setTimeout(nextCard, 220); }, 2300);
  }

  // ---- tutorial: three moves, each one ends when the player has done it ----
  const tut = { on: false, step: 0, did: [false, false, false], from: null, wait: 0 };
  function drawTut() {
    const s = STEPS[tut.step];
    r.tut.innerHTML = `${demo(s[0])}<div><b>${s[1]}</b><span>${s[2]}</span><div class="lv">${STEPS.map((_, i) => `<i class="${i < tut.step ? 'full' : i === tut.step ? 'now' : ''}"></i>`).join('')}</div></div>`;
    r.tut.className = 'tut on'; tut.from = null;
    // Ignored for ten seconds: move on instead of covering the branches
    const shown = tut.step;
    clearTimeout(tut.skip); tut.skip = setTimeout(() => { if (tut.on && tut.step === shown && r.tut.classList.contains('on')) didMove(shown); }, 10000);
    pop(r.tut, [{ transform: 'translateY(30px) scale(.9)', opacity: 0 }, { transform: 'none', opacity: 1 }], 320);
  }
  function didMove(i) {
    if (!tut.on) return;
    tut.did[i] = true;
    if (i !== tut.step || tut.wait) return;
    r.tut.classList.add('ok');
    bump(r.tut, 1.08, 260);
    tut.wait = setTimeout(() => {
      tut.wait = 0;
      while (tut.step < 3 && tut.did[tut.step]) tut.step++;
      if (tut.step < 3) return drawTut();
      tut.on = false;
      r.tut.innerHTML = `${I.peak}<div><b>Hazırsın!</b><span>Şimdi göğe tırman.</span></div>`; r.tut.className = 'tut on end';
      bump(r.tut, 0.7, 300);
      tut.wait = setTimeout(() => { tut.wait = 0; hide(r.tut); }, 1500);
    }, 650);
  }
  bus.on('airjump', () => didMove(1));
  bus.on('slamLand', () => didMove(2));

  bus.on('start', () => {
    Object.assign(last, { h: -1, seeds: -1, combo: 0, season: '', hp: -1, maxHp: -1, fever: -1, blaze: false, sec: -1, boss: '', bossHp: -1, bossMax: -1 });
    for (const k in badges) { badges[k].on = false; badges[k].el.classList.remove('on'); }
    hide(r.toast); hide(r.bossBar); hide(r.versus); hide(r.mCard); hide(r.tut);
    root.classList.remove('fight', 'blazing');
    r.fever.className = 'fever'; r.edge.className = 'edge';
    clearTimeout(cardT); cardT = 0; cards.length = 0; clearTimeout(tut.wait); tut.wait = 0;
    if (tut.on) { while (tut.step < 3 && tut.did[tut.step]) tut.step++; if (tut.step < 3) drawTut(); else tut.on = false; }
  });
  bus.on('death', () => { clearTimeout(tut.wait); tut.wait = 0; hide(r.tut); });
  bus.on('bossDown', (e) => { api.showToast(`${BOSS_NAMES[e.id] || 'Boss'} yenildi!`); });

  // ---- hud parts ----
  function setBadge(b, part) {   // part: 0..1 left
    const on = part > 0;
    if (on !== b.on) { b.on = on; b.el.classList.toggle('on', on); }
    if (!on || !b.left) return;
    const q = Math.min(40, Math.ceil(part * 40));
    if (q !== b.q) { b.q = q; b.left.style.strokeDashoffset = 100 - q * 2.5; b.el.classList.toggle('low', q <= 10); }
  }
  function setHearts(hp, max) {
    hp = Math.max(0, hp);
    if (max !== last.maxHp) { r.hearts.innerHTML = Array.from({ length: max }, () => `<span>${I.heart}</span>`).join(''); r.hearts.dataset.n = max; }
    const fresh = last.hp < 0;
    [...r.hearts.children].forEach((h, i) => {
      h.classList.toggle('empty', i >= hp);
      if (fresh || max !== last.maxHp) return;
      if (i >= hp && i < last.hp) pop(h, [{ transform: 'scale(1.9) rotate(-14deg)', filter: 'brightness(2.5)' }, { transform: 'scale(1.5) rotate(14deg)', offset: 0.35 }, { transform: 'scale(.6)', offset: 0.7 }, { transform: 'scale(1)' }], 620, 'ease-out');
      if (i < hp && i >= last.hp) pop(h, [{ transform: 'scale(0)' }, { transform: 'scale(1.7)', offset: 0.55 }, { transform: 'scale(1)' }], 520, 'ease-out');
    });
    if (!fresh && hp < last.hp) pop(r.flash, [{ opacity: 1 }, { opacity: 0 }], 420, 'ease-out');
    const alone = hp === 1 && max > 1;
    if (alone && !(last.hp === 1) && !r.versus.classList.contains('on')) api.showToast('Son kalp!');
    r.edge.classList.toggle('last', alone); r.hearts.classList.toggle('last', alone);
    r.hearts.setAttribute('aria-label', `${hp}/${max} kalp`);
    last.hp = hp; last.maxHp = max;
  }
  function setFever(p) {
    const blaze = p.feverT > 0, part = blaze ? p.feverT / (p.mods?.feverDur || DUR.cilgin || 7) : p.fever || 0;
    if (blaze !== last.blaze) {
      last.blaze = blaze; r.fever.classList.toggle('blaze', blaze); r.edge.classList.toggle('hot', blaze); root.classList.toggle('blazing', blaze); r.h.parentNode.classList.toggle('hot', blaze);
      if (blaze) pop(r.fever, [{ transform: 'scale(1.45)' }, { transform: 'scale(1)' }], 420);
      last.sec = -1;
    }
    const q = Math.max(0, Math.min(60, Math.round(part * 60)));
    if (q !== last.fever) {
      if (!blaze && q > last.fever && last.fever >= 0) bump(r.fever.querySelector('.f-badge'), 1.3, 220);
      last.fever = q; r.fFill.style.strokeDashoffset = 100 - q / 0.6; r.fFill.style.opacity = q ? 1 : 0;
      r.fever.classList.toggle('near-full', !blaze && q >= 48);
    }
    if (blaze) { const s = Math.ceil(p.feverT); if (s !== last.sec) { last.sec = s; r.fSec.textContent = s; bump(r.fSec, 1.6, 240); } }
  }
  function setBoss(b) {
    const id = b ? b.id : '';
    if (id !== last.boss) {
      last.boss = id; last.bossHp = last.bossMax = -1;
      r.bossBar.classList.toggle('on', !!b); root.classList.toggle('fight', !!b);
      if (b) { r.bossIcon.innerHTML = BOSS[id] || I.crown; r.bossName.textContent = b.name || BOSS_NAMES[id] || 'Boss'; }
    }
    if (!b || (b.hp === last.bossHp && b.maxHp === last.bossMax)) return;
    if (b.maxHp !== last.bossMax) r.bossPips.innerHTML = '<i></i>'.repeat(Math.max(1, b.maxHp | 0));
    [...r.bossPips.children].forEach((e, i) => {
      if (i >= b.hp && !e.classList.contains('gone-hp')) { e.classList.add('gone-hp'); if (last.bossHp >= 0) pop(e, [{ transform: 'scale(1.5,2)', background: '#fff' }, { transform: 'scale(1)' }], 420); } else if (i < b.hp) e.classList.remove('gone-hp');
    });
    if (last.bossHp > b.hp) pop(r.bossIcon, [{ transform: 'translateX(-9px) rotate(-14deg)' }, { transform: 'translateX(9px) rotate(14deg)' }, { transform: 'translateX(-5px)' }, { transform: 'none' }], 340, 'linear');
    r.bossBar.setAttribute('aria-label', `${r.bossName.textContent}: ${b.hp}/${b.maxHp} can`);
    last.bossHp = b.hp; last.bossMax = b.maxHp;
  }

  // ---- height path ----
  const curve = r.pFill, curveLen = curve.getTotalLength();
  const at = (el, f) => { const p = curve.getPointAtLength(Math.min(1, Math.max(0, f)) * curveLen); el.style.left = `${(p.x / 3.2).toFixed(2)}%`; el.style.top = `${(p.y / 0.8).toFixed(2)}%`; };
  const nodes = all('[data-node]');
  nodes.forEach((n, i) => at(n, i / SEASONS.length));

  const api = {
    on(name, fn) { (handlers[name] ||= []).push(fn); },

    showMenu(s) {
      window.__uiReady = true;
      const old = save.seeds;
      save = { ...save, ...s };
      save.skins = [...(save.skins || [])]; save.upgrades = { ...(save.upgrades || {}) }; save.missions ||= []; save.doneMissions ||= [];
      for (const a of save.missions) known[a.id] = a.value || 0;
      if (screen !== 'menu') setSeason(SEASONS[0]);
      r.best.textContent = `${fmt(save.best)} m`;
      r.bestPill.classList.toggle('gone', !save.best);
      r.total.textContent = fmt(save.seeds);
      for (const e of all('[data-purse]')) { e.textContent = fmt(save.seeds); if (screen === 'menu' && old !== save.seeds) bump(e, 1.4, 260); }
      r.tileFace.innerHTML = swatch(skinNow());
      r.dotSkin.classList.toggle('on', skins.some((k) => !owns(k.id) && k.cost <= save.seeds));
      r.dotShop.classList.toggle('on', UPGRADES.some((u) => u.costs[levelOf(u.id)] <= save.seeds));
      syncSettings(); renderQuest();
      if (sub === 'skins') renderSkins();
      if (sub === 'shop') renderShop();
      if (sub === 'missions') renderMissions();
      if (screen !== 'menu') show('menu'); else show('menu', sub);
    },

    showHud(first) {
      if (first === true && !tut.did.some(Boolean)) tut.on = true;
      show('hud');
      if (document.activeElement !== document.body) document.activeElement?.blur?.();
      last.hp = last.hp >= 0 ? last.hp : -1;
      r.edge.classList.toggle('last', last.hp === 1 && last.maxHp > 1); r.edge.classList.toggle('hot', last.blaze);
    },

    update({ height, seeds, combo, player, season: s, boss }) {
      if (s && s.id !== last.season) { last.season = s.id; if (s !== season) setSeason(s); }
      if (height !== last.h) {
        last.h = height; r.h.textContent = height;
        r.fill.style.transform = `scaleY(${(Math.max(0, height % SEASON_H) / SEASON_H).toFixed(3)})`;
      }
      if (seeds !== last.seeds) {
        if (seeds > last.seeds && last.seeds >= 0) bump(r.seeds);
        last.seeds = seeds; r.seeds.textContent = fmt(seeds);
      }
      if (boss !== undefined) setBoss(boss);
      const n = player?.combo ?? combo ?? 0;
      if (n !== last.combo) {
        if (n > last.combo && n >= 3) {
          r.comboN.textContent = `${n}×`; r.combo.classList.add('on'); r.combo.classList.toggle('big', n >= 10);
          pop(r.combo, [{ transform: 'rotate(-7deg) scale(1.5)' }, { transform: 'rotate(-7deg) scale(1)' }], 240);
          clearTimeout(comboT); comboT = setTimeout(() => hide(r.combo), 1300);
        } else if (n < last.combo) hide(r.combo);
        last.combo = n;
      }
      if (!player) return;
      const m = player.mods;
      setBadge(badges.ucus, (player.flyT || 0) / (m?.flyDur || DUR.ucus));
      setBadge(badges.miknatis, (player.magnetT || 0) / (m?.magnetDur || DUR.miknatis));
      setBadge(badges.zaman, (player.slowT || 0) / (DUR.zaman || 6));
      setBadge(badges.kalkan, player.shield ? 1 : 0);
      if (player.hp !== undefined && (player.hp !== last.hp || player.maxHp !== last.maxHp)) setHearts(player.hp, player.maxHp || player.hp);
      if (player.fever !== undefined || player.feverT) setFever(player);
      if (tut.on && !tut.did[0]) { tut.from ??= player.theta; if (Math.abs(player.theta - tut.from) > 0.35) didMove(0); }
    },

    showSeason(s) {
      setSeason(s); last.season = s.id;
      r.bIcon.innerHTML = I[s.id]; r.bName.textContent = s.name; r.bTip.textContent = TIPS[s.id] || '';
      hide(r.toast);
      r.banner.classList.add('on');
      clearTimeout(bannerT); bannerT = setTimeout(() => hide(r.banner), 1700);
    },

    showBoss({ id, name } = {}) {
      id ||= Object.keys(BOSS_NAMES).find((k) => BOSS_NAMES[k] === name);
      hide(r.banner); hide(r.toast);
      r.vIcon.innerHTML = BOSS[id] || I.crown; r.vName.textContent = name || BOSS_NAMES[id] || 'Boss';
      r.versus.classList.add('on');
      clearTimeout(versusT); versusT = setTimeout(() => hide(r.versus), 1600);
    },

    showMission(m) { if (!m) return; cards.push(m); if (!cardT) nextCard(); },

    showPause() { show('pause'); syncSettings(); focus(screens.pause.querySelector('.primary')); },

    showGameOver({ height = 0, best = 0, seeds = 0, isRecord = false, totalSeeds = 0, reason, missions = [], stats = {} } = {}) {
      show('over'); overAt = performance.now();
      clearTimeout(cardT); cardT = 0; cards.length = 0; hide(r.mCard);
      save.best = best; save.seeds = totalSeeds; save.played = (save.played || 0) + 1;
      isRecord = isRecord && height > 0;
      r.oTitle.firstElementChild.textContent = reason === 'enemy' ? 'Çarptın!' : 'Düştün!';
      const cells = { oSeeds: seeds, oStomps: stats.stomps, oCombo: stats.combo, oChests: stats.chests, oBosses: stats.bosses };
      Object.entries(cells).forEach(([k, v], i) => { r[k].textContent = (k === 'oSeeds' ? '+' : '') + fmt(v); r[k].parentNode.classList.toggle('zero', !v); pop(r[k].parentNode, [{ transform: 'scale(.4)', opacity: 0 }, { transform: 'scale(1)', opacity: 1 }], 280, undefined, 260 + i * 70); });
      // The closest thing the player just missed
      const n = Math.floor(height / SEASON_H), into = height % SEASON_H, toNext = SEASON_H - into, toBest = best - height;
      const lines = [[toNext, `${TO_SEASON[SEASONS[(n + 1) % SEASONS.length].id]} ${toNext} m kaldı`]];
      if (into < ARENA_AT) lines.push([ARENA_AT - into, `${BOSS_NAMES[BOSSES[n % BOSSES.length]]} ${ARENA_AT - into} m yukarıda`]);
      if (!isRecord && toBest > 0) lines.push([toBest - 5, `Rekora ${toBest} m kaldı`]);
      r.near.textContent = !isRecord && toBest === 0 && height > 0 ? 'Rekorunla aynı yerdesin!' : lines.sort((a, b) => a[0] - b[0])[0][1];
      // Missions: bars grow from where they were before this climb
      r.oMissions.innerHTML = missionList(missions).map((x) => missionRow(x, x.m.run ? 0 : Math.min(known[x.m.id] || 0, x.v))).join('');
      for (const a of missions) known[a.id] = a.value || 0;
      const grow = () => { for (const f of r.oMissions.querySelectorAll('[data-to]')) f.style.transform = `scaleX(${f.dataset.to})`; };
      const goal = skins.filter((s) => !owns(s.id)).sort((a, b) => a.cost - b.cost).find((s) => s.cost > totalSeeds * 0.7) || skins.find((s) => !owns(s.id));
      r.goal.classList.toggle('gone', !goal);
      if (goal) {
        const p = Math.min(1, totalSeeds / (goal.cost || 1));
        r.gFace.innerHTML = swatch(goal);
        r.gText.textContent = p >= 1 ? `${goal.name} seni bekliyor!` : `${goal.name}: ${fmt(totalSeeds)}/${fmt(goal.cost)} tohum`;
        r.gFill.style.transform = `scaleX(${p.toFixed(3)})`;
      }
      // One year = the whole path; later years start it again
      const year = SEASON_H * SEASONS.length, lap = Math.floor(height / year);
      const flag = best > 0 && Math.floor(best / year) === lap;
      r.pFlag.style.display = flag ? '' : 'none';
      if (flag) at(r.pFlag, (best % year) / year);
      r.pMe.innerHTML = swatch(skinNow());
      r.oH.classList.toggle('long', height > 999);
      screens.over.firstElementChild.classList.toggle('rec', isRecord);
      hide(r.ribbon); hide(r.burst);
      const draw = (k) => {
        const f = ((height % year) / year) * k;
        r.oH.textContent = Math.round(height * k);
        curve.style.strokeDashoffset = 100 - f * 100; curve.style.opacity = f > 0.004 ? 1 : 0;
        at(r.pMe, f);
        nodes.forEach((e, i) => e.classList.toggle('lit', f >= i / SEASONS.length - 0.002));
      };
      const done = () => { draw(1); grow(); if (isRecord) { r.ribbon.classList.add('on'); r.burst.classList.add('on'); } };
      r.oMissions.parentNode.scrollTop = 0;
      if (calm.matches || !height) done();
      else {
        const ms = Math.min(1200, 500 + height * 5); let t0 = 0;
        const tick = (t) => { t0 ||= t; const k = Math.min(1, (t - t0) / ms); if (k >= 1) return done(); draw(1 - (1 - k) ** 3); raf = requestAnimationFrame(tick); };
        draw(0); raf = requestAnimationFrame(tick);
      }
      focus(screens.over.querySelector('.primary'));
    },

    showToast(text) {
      r.toast.textContent = text; r.toast.classList.add('on'); hide(r.banner);
      pop(r.toast, [{ transform: 'translateX(-50%) scale(.7)' }, { transform: 'translateX(-50%) scale(1)' }], 260);
      clearTimeout(toastT); toastT = setTimeout(() => hide(r.toast), 1700);
    },
  };
  setSeason(SEASONS[0]);
  return api;
}
