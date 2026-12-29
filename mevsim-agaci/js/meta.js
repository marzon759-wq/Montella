// Permanent upgrades and missions. Pure data and rules; main.js owns the save.
export const UPGRADES = [
  { id: 'can',      name: 'Fazladan Kalp',   text: 'Tırmanışa bir kalp fazla başla', costs: [200, 700] },
  { id: 'zipla',    name: 'Güçlü Bacaklar',  text: 'Havada zıplama daha yüksek',      costs: [80, 200, 450] },
  { id: 'miknatis', name: 'Güçlü Mıknatıs',  text: 'Mıknatıs daha uzun sürer',        costs: [60, 150, 350] },
  { id: 'ucus',     name: 'Hafif Karahindiba', text: 'Uçuş daha uzun sürer',          costs: [90, 220, 500] },
  { id: 'cilgin',   name: 'Çılgın Kalp',     text: 'Çılgın Mod daha uzun sürer',      costs: [120, 300, 600] },
  { id: 'kalkan',   name: 'Hazır Kalkan',    text: 'Tırmanışa kalkanla başla',        costs: [400] },
];
// stat = the run or lifetime counter that is measured. run:true must happen within one climb.
const M = (id, text, stat, goal, reward, run = false) => ({ id, text, stat, goal, reward, run });
export const MISSIONS = [
  M('t1', 'Tek tırmanışta 40 tohum topla', 'seeds', 40, 30, true), M('y1', '60 metreye ulaş', 'height', 60, 30, true), M('h1', '15 kez havada zıpla', 'airjumps', 15, 25),
  M('d1', '5 düşmanın üstüne zıpla', 'stomps', 5, 30), M('c1', '10 kez yere çakıl', 'slams', 10, 25), M('b1', 'Bir bossu yen', 'bosses', 1, 80),
  M('s1', '3 sandık aç', 'chests', 3, 40), M('f1', '4 kez fıçıdan fırla', 'barrels', 4, 35), M('k1', 'Tek tırmanışta 12 kombo yap', 'combo', 12, 40, true),
  M('g1', 'Çılgın Moda 2 kez gir', 'fevers', 2, 45), M('a1', '3 altın palamut bul', 'golds', 3, 60), M('y2', '150 metreye ulaş', 'height', 150, 70, true),
  M('t2', 'Tek tırmanışta 150 tohum topla', 'seeds', 150, 80, true), M('d2', '25 düşman yen', 'stomps', 25, 80), M('b2', 'Tek tırmanışta 2 boss yen', 'bosses', 2, 150, true),
  M('v1', '6 sarmaşığa tırman', 'vines', 6, 40), M('n1', '3 kovuğa gir', 'tunnels', 3, 45), M('y3', '280 metreye ulaş', 'height', 280, 160, true),
  M('k2', 'Tek tırmanışta 30 kombo yap', 'combo', 30, 120, true), M('b3', 'Toplam 8 boss yen', 'bosses', 8, 250), M('y4', '350 metreye ulaş', 'height', 350, 300, true),
];
export const missionById = (id) => MISSIONS.find((m) => m.id === id);
const MAX_STATS = ['height', 'combo'];
export function fillMissions(save) {
  save.missions = (save.missions || []).filter((m) => missionById(m.id));
  for (const m of MISSIONS) { if (save.missions.length >= 3) break; if (!save.doneMissions.includes(m.id) && !save.missions.some((x) => x.id === m.id)) save.missions.push({ id: m.id, value: 0 }); }
}
// Adds n to a stat (or raises it, for height/combo). Returns missions completed just now.
export function track(save, run, stat, n) {
  const max = MAX_STATS.includes(stat), done = [];
  run[stat] = max ? Math.max(run[stat] || 0, n) : (run[stat] || 0) + n;
  for (const a of save.missions) {
    const m = missionById(a.id);
    if (m.stat !== stat || a.value >= m.goal) continue;
    a.value = Math.min(m.goal, m.run ? run[stat] : max ? Math.max(a.value, n) : a.value + n);
    if (a.value >= m.goal) done.push(m);
  }
  return done;
}
// Between runs: drop finished missions, reset single-climb ones, bring in new ones.
export function rotate(save) {
  for (const a of save.missions) { const m = missionById(a.id); if (a.value >= m.goal) save.doneMissions.push(a.id); else if (m.run) a.value = 0; }
  save.missions = save.missions.filter((a) => !save.doneMissions.includes(a.id));
  fillMissions(save);
}
