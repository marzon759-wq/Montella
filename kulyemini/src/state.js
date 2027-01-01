// Kalıcı ilerleme (S), sefer durumu (S.run), ocak geliştirmeleri, kayıt
import { SINIFLAR } from './sinif.js'; import { LT } from './lutuf.js';
export const OCAK = { // kalıcı geliştirmeler: köz ile alınır
  can: ['Demir Ten', l => `En fazla can +${15 * l}`, 5, 20], guc: ['Keskin Yemin', l => `Tüm hasar +%${6 * l}`, 5, 25], kor: ['Derin Ocak', l => `Kor +${12 * l}, dolum +%${15 * l}`, 3, 25],
  hiz: ['Rüzgâr Ayak', l => `Hareket +%${4 * l}`, 2, 35], iksir: ['Nene\'nin Matarası', l => `Sefere +${l} iksirle çık`, 2, 40], altin: ['Yol Parası', l => `Sefere ${40 * l} altınla çık`, 3, 20],
  ilk: ['İlk Kıvılcım', l => `Sefere ${l} lütufla başla`, 2, 60], zar: ['Kaderin Eli', l => `Her seferde ${l} kez lütufları yenile`, 3, 30], nadir: ['Parlak Talih', l => `Nadir lütuf şansı +%${8 * l}`, 3, 45],
  nefes: ['İkinci Nefes', () => 'Seferde bir kez, ölünce yarı canla kalk', 1, 120], kusur: ['Gölge Sezgisi', l => `Kusursuz kaçış süresi +%${30 * l}`, 2, 50], kilic: ['Kadir Usta\'nın Çeliği', l => `Kritik şansı +%${4 * l}`, 3, 50],
};
const fresh = () => ({ v: 2, cls: 'savasci', koz: 0, ocak: {}, f: {}, log: [], lore: [], harf: [], freed: 0, burned: 0, mercy: 0, power: 0, bond: { sera: 0, boran: 0, demir: 0 }, act: 0, beat: [], runs: 0, deaths: 0, kills: 0, time: 0, diff: 1, cycle: 0, talk: {}, seen: {}, es: null, run: null });
export let S = fresh();
const K = 'kulyemini.kayit2', KO = 'kulyemini.ayar', KE = 'kulyemini.sonlar';
const ls = { g(k) { try { return JSON.parse(localStorage.getItem(k)) } catch (e) { return null } }, s(k, v) { try { localStorage.setItem(k, JSON.stringify(v)) } catch (e) { } } };
export const save = { has: () => !!ls.g(K), info: () => ls.g(K), put() { ls.s(K, S) }, load() { const d = ls.g(K); if (d) S = Object.assign(fresh(), d); return !!d }, fresh(diff = 1) { S = fresh(); S.diff = diff }, ends: () => ls.g(KE) || [], addEnd(e) { const a = ls.g(KE) || []; if (!a.includes(e)) { a.push(e); ls.s(KE, a) } },
  cycle() { const o = S; S = Object.assign(fresh(), { koz: o.koz, ocak: o.ocak, cls: o.cls, diff: o.diff, cycle: o.cycle + 1, deaths: o.deaths, kills: o.kills, time: o.time, runs: o.runs, lore: o.lore, seen: o.seen }); ls.s(K, S) } };
export const opt = Object.assign({ q: -1, music: .7, sfx: .9, voice: true, vib: true, near: 0 }, ls.g(KO)); export const saveOpt = () => ls.s(KO, opt);
export const b = k => S.run?.b[k] || 0; export const oc = k => S.ocak[k] || 0; export const ocCost = k => Math.round(OCAK[k][3] * Math.pow(1.7, oc(k)));
export const newRun = act => S.run = { act, room: 0, b: {}, gold: 40 * oc('altin'), pot: 2 + oc('iksir'), hp: null, xhp: 0, zar: oc('zar'), nefes: oc('nefes'), next: null, seed: Math.random() * 1e9 | 0, t: 0, k: 0, kz: 0, ev: [] };
export const derive = () => {
  const c = SINIFLAR[S.cls], r = S.run; return {
    c, hp: Math.round(c.hp + 15 * oc('can') + 18 * b('celik') + (r?.xhp || 0) + S.freed * 4), kor: 100 + 12 * oc('kor') + 20 * b('ocak'), kr: (3.2 + (c.kr || 0)) * (1 + .15 * oc('kor') + .4 * b('ocak')), dmg: c.dmg * (1 + .06 * oc('guc') + .12 * b('keskin') + S.burned * .03), as: 1 + .1 * b('cevik') + (g0.haste > 0 ? .35 : 0), sp: c.sp * (1 + .04 * oc('hiz') + .07 * b('ruzgar') + (g0.haste > 0 ? .25 : 0)), cr: .06 + (c.cr || 0) + .08 * b('sahin') + .04 * oc('kilic'), cx: 1.9 + .4 * b('cellat'), df: 1 - Math.pow(.92, b('zirh')) * (c.df ? 1 - c.df : 1), cdm: Math.pow(.88, b('derin')), dcd: .62 * Math.pow(.85, b('ruzgar')) };
};
export const g0 = { haste: 0 };
export const flag = (k, v = true) => { S.f[k] = v }; export const note = t => { S.log.push([S.run?.act ?? 9, t]) };
export const mercy = n => { S.mercy += n }; export const power = n => { S.power += n }; export const bond = (k, n) => { S.bond[k] += n };
