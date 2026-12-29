import * as THREE from 'three';
import { P, TILE, GT, noise3 } from './landmarks-kit.js';

// Gerçek uzay araçları (metre ölçeğinde, ön yüz +Z). Ölçüler görev belgelerindeki değerlere göredir.
const PI = Math.PI, H = PI / 2, cs = Math.cos, sn = Math.sin;
const each = (n, f) => { for (let i = 0; i < n; i++) f(i, i / n * PI * 2); };

export const CRAFT = {
  // Apollo 11 iniş kademesi: 4,2 m sekizgen gövde, 9,4 m bacak açıklığı
  eagle(k) {
    const oct = (w, c) => [[-c, w], [c, w], [w, c], [w, -c], [c, -w], [-c, -w], [-w, -c], [-w, c]], y0 = 1.52, y1 = 3.12;
    k.prism(oct(2.02, .92), y0, y1, P.goldDk);
    // Yan paneller: ayrı ayrı gerilmiş folyo; altın, kehribar, siyah ve gümüş
    each(8, (i, a) => { const w = i % 2 ? 1.5 : 1.78, d = i % 2 ? 2.09 : 2.05; k.at(sn(a) * d, 0, cs(a) * d, 0, a, 0, () => {
      const cols = i % 2 ? [P.gold, P.gold] : [P.black, P.blackFoil];
      for (let r = 0; r < 2; r++) for (let c = 0; c < 2; c++) { const m = i % 2 ? cols[(r + c) % 2] : (r ? (i === 2 || i === 6 ? P.silver : P.blackFoil) : (i === 0 ? P.gold : cols[c])), pw = w / 2 - .02, ph = .78; k.sheet(5, 5, (u, v, o) => { const e = Math.min(u, 1 - u, v, 1 - v) * 5, b = Math.min(1, e); o.set((c - .5) * (pw + .02) + (u - .5) * pw, y0 + .01 + r * .8 + v * ph, .015 + b * (.03 + .05 * noise3(u * 4 + i * 7 + c * 3, v * 4 + r * 5, i))); }, m, { layer: 'hard' }); }
      for (const x of [-w / 2, w / 2]) k.box(.035, 1.6, .05, P.aluDk, x, (y0 + y1) / 2, .02);
    }); });
    k.prism(oct(2.08, .95), y1, y1 + .05, P.blackFoil); k.prism(oct(2.06, .94), y0 - .06, y0, P.silver);
    // Üst güverte: kalkış aleviyle kararmış, yırtık örtü ve kesik bağlantılar
    k.cyl(.78, .86, .1, P.burnt, 0, y1 + .09, 0, 0, 0, 0, 24); k.cyl(.6, .7, .03, P.dark, 0, y1 + .15, 0, 0, 0, 0, 24);
    each(4, (i, a) => { const x = sn(a + PI / 4) * 1.55, z = cs(a + PI / 4) * 1.55; k.box(.28, .16, .28, P.aluDk, x, y1 + .12, z, 0, a); k.cyl(.05, .07, .14, P.alu, x, y1 + .26, z); k.strut([x, y1 + .1, z], [x * .52, y1 + .1, z * .52], .025, P.alu); });
    for (let i = 0; i < 16; i++) { const a = k.rand(0, 6.28), d = k.rand(.9, 1.8); k.at(sn(a) * d, y1 + .06, cs(a) * d, k.rand(-.3, .3), a, k.rand(-.4, .4), () => k.sheet(3, 3, (u, v, o) => o.set((u - .5) * .5, .05 + .14 * noise3(u * 3 + i, v * 3, i), (v - .5) * .4), i % 3 ? P.blackFoil : P.gold, { layer: 'hard', rev: false })); }
    // İniş motoru lülesi
    k.lathe([[.24, 1.55], [.3, 1.3], [.5, .95], [.68, .62], [.76, .42]], [0x4a423b, .75, .5, .1], 0, 0, 0, 0, 0, 0, 28); k.lathe([[.74, .42], [.66, .62], [.48, .95], [.28, 1.3]], P.dark, 0, 0, 0, 0, 0, 0, 28); k.tor(.75, .02, P.niob, 0, .42, 0, H);
    // Dört bacak; öndekinde sahanlık ve merdiven
    each(4, (i, a) => k.at(0, 0, 0, 0, a, 0, () => {
      const top = [0, 2.95, 2.72], foot = [0, .2, 4.22], mid = [0, 1.42, 3.55];
      k.strut(top, mid, .085, P.gold, .085, 10); k.strut(mid, foot, .062, P.silver, .062, 10); k.strut([0, 2.2, 3.12], [0, 1.95, 3.25], .1, P.blackFoil, .1, 10);
      for (const s of [-1, 1]) { k.strut([s * .92, 3.02, 2.05], top, .045, P.gold); k.strut([s * .92, 1.62, 2.05], top, .04, P.gold); k.strut([s * 1.02, 1.62, 2.0], [0, 1.7, 3.4], .05, P.gold); k.strut([s * .9, 3.0, 2.05], [s * .92, 1.6, 2.05], .035, P.aluDk); }
      k.lathe([[0, .13], [.1, .13], [.36, .2], [.46, .2], [.47, .17], [.36, .06], [.12, 0], [0, 0]], P.gold, foot[0], 0, foot[2], 0, 0, 0, 22); k.sph(.08, P.silver, foot[0], .2, foot[2], 1, 10);
      if (i) k.strut([0, .06, 4.62], [.35, .02, 5.9], .016, P.alu);
      if (!i) { // merdiven dikmeye paralel
        const A = [2.86, 2.62], B = [.86, 3.72], y = .1; k.box(.86, .05, .74, P.aluDk, 0, 3.0, 2.98); for (const s of [-1, 1]) { k.strut([s * .23, A[0], A[1] + .36], [s * .23, B[0], B[1] + .36 + y], .02, P.alu); k.strut([s * .4, 3.02, 3.3], [s * .4, 3.45, 3.1], .018, P.alu); k.strut([s * .4, 3.45, 3.1], [s * .4, 3.42, 2.5], .018, P.alu); }
        for (let r = 0; r < 9; r++) { const t = r / 8.4; k.strut([-.23, A[0] + (B[0] - A[0]) * t, A[1] + .36 + (B[1] + y - A[1]) * t], [.23, A[0] + (B[0] - A[0]) * t, A[1] + .36 + (B[1] + y - A[1]) * t], .017, P.alu); }
        k.decal(TILE.plaque, .23, .2, 0, 2.05, 3.49, -.5, 0, 0, { m: .6, r: .35 });
      }
    }));
    // MESA: merdivenin solunda açılmış ekipman tablası, üzerinde ısı örtüsü
    k.at(1.62, 1.55, 1.86, 0, PI / 4, 0, () => { k.box(1.1, .1, .75, P.aluDk, 0, -.12, .5, .25); k.box(.9, .14, .5, P.blanket, 0, 0, .5, .25); k.strut([-.5, .9, .05], [-.5, -.1, .85], .012, P.cable); k.strut([.5, .9, .05], [.5, -.1, .85], .012, P.cable); });
    k.decal(TILE.usa, .72, .5, 0, 2.62, 2.17, 0, 0, 0, { crop: [0, .3, 1, .8] }); k.at(0, 0, 0, 0, PI, 0, () => k.decal(TILE.flag, .5, .3, 0, 2.6, 2.17));
    // Yan yana TV kamerası üçayağı ve kablosu
    k.at(5.6, k.ground(5.6, 7), 7, 0, -2.5, 0, () => { each(3, (i, a) => k.strut([0, 1.3, 0], [sn(a) * .45, 0, cs(a) * .45], .014, P.alu)); k.box(.14, .1, .28, P.white, 0, 1.38, 0); k.cyl(.035, .045, .12, P.dark, 0, 1.38, .2, H); });
    // Zemin izleri: motorun süpürdüğü ışınsal toz, adımlar
    k.mark(GT.rays, 0, 0, 15, 15, .4, .3, 0x15130f); k.mark(GT.blob, 0, 0, 7.4, 7.4, 0, .75);
    each(4, (i, a) => k.mark(GT.blob, sn(a) * 4.22, cs(a) * 4.22, 1.7, 1.7, 0, .7));
    const walk = (pts, st = .36) => { let s = 1; for (let i = 0; i < pts.length - 1; i++) { const [ax, az] = pts[i], [bx, bz] = pts[i + 1], L = Math.hypot(bx - ax, bz - az), ya = Math.atan2(bx - ax, bz - az), n = Math.floor(L / st); for (let q = 0; q < n; q++) { const t = q / n; s = -s; k.mark(GT.boot, ax + (bx - ax) * t + cs(ya) * .13 * s + k.rand(-.05, .05), az + (bz - az) * t - sn(ya) * .13 * s, .2, .37, ya + k.rand(-.15, .15) + PI, .85, 0x0a0908, .025); } } };
    walk([[0, 4.7], [.6, 7.5], [3, 9.4], [5.4, 7.6]]); walk([[.4, 5], [-2.6, 7], [-6.2, 8.4]]); walk([[-1.5, 5.6], [-4.8, 4], [-6.6, 1.2], [-5.9, -3]]); walk([[1, 5.2], [3.6, 5.4], [5.6, 3.2]]); for (let i = 0; i < 26; i++) k.mark(GT.boot, k.rand(-1.6, 1.8), k.rand(4.9, 6.6), .2, .37, k.rand(0, 6.3), .75, 0x0a0908, .025);
  },
  flag(k) {
    k.strut([0, -.1, 0], [0, 2.12, 0], .013, P.alu, .013, 8); k.strut([0, 1.2, 0], [0, 1.23, 0], .018, P.alu, .018, 8); k.strut([0, 2.1, 0], [1.24, 2.11, 0], .009, P.alu); k.sph(.018, P.alu, 0, 2.13, 0, 1, 8);
    // Rüzgâr yok: kırışıklar katlanmış kumaşın donmuş izleri
    k.decal(TILE.flag, 1.22, .76, .625, 1.72, 0, 0, 0, 0, { sub: 24, r: .85, m: 0, fn: (u, v) => (sn(u * 19 + v * 2) * .035 + sn(u * 41 + 1) * .012) * (1.15 - v * .85) + .018 * sn(v * 11 + u * 4) });
    k.mark(GT.blob, 0, 0, .5, .5, 0, .6); for (let i = 0; i < 22; i++) { const a = k.rand(0, 6.3), d = k.rand(.35, 1.9); k.mark(GT.boot, sn(a) * d, cs(a) * d, .2, .37, k.rand(0, 6.3), .8, 0x0a0908, .025); }
  },
  lrrr(k) {
    // Lazer yansıtıcı: 46 cm'lik kare dizide 100 kuvars köşe küp
    k.at(0, .16, 0, 0, .3, 0, () => { k.box(.62, .03, .66, P.alu, 0, -.1, 0); each(4, (i) => k.strut([(i & 1 ? 1 : -1) * .27, -.1, (i & 2 ? 1 : -1) * .3], [(i & 1 ? 1 : -1) * .3, -.17, (i & 2 ? 1 : -1) * .34], .02, P.alu)); k.at(0, .1, 0, -.42, 0, 0, () => { k.box(.5, .06, .5, P.alu, 0, 0, 0); k.decal(TILE.cubes, .46, .46, 0, .034, 0, -H, 0, 0, { m: .3, r: .5, tint: 0xb8c0cc }); }); k.strut([-.22, -.08, .2], [-.22, .04, .2], .012, P.alu); k.strut([.22, -.08, -.2], [.22, .28, -.2], .012, P.alu); k.strut([.3, -.06, .28], [.34, .46, .34], .007, P.gold); });
    // Pasif sismometre paketi (yanında)
    k.at(2.4, .12, -.8, 0, .8, 0, () => { k.cyl(.18, .2, .24, P.silver, 0, .06, 0, 0, 0, 0, 20); k.cyl(.36, .36, .02, P.silver, 0, -.06, 0, 0, 0, 0, 24); for (const s of [-1, 1]) { k.at(s * .5, .2, 0, 0, 0, s * .55, () => { k.box(.62, .02, .5, P.alu, 0, 0, 0); k.decal(TILE.solar, .6, .48, 0, .014, 0, -H, 0, 0, { m: .2, r: .2 }); k.decal(TILE.solar, .6, .48, 0, -.014, 0, H, 0, 0, { m: .2, r: .2 }); }); k.strut([s * .2, .12, .1], [s * .5, .18, .1], .012, P.alu); } k.strut([0, .16, 0], [0, .72, 0], .02, P.gold); k.cyl(.03, .03, .16, P.white, 0, .78, 0); });
    k.mark(GT.blob, 0, 0, 1.2, 1.2, 0, .75); k.mark(GT.blob, 2.4, -.8, 1.8, 1.4, 0, .7); for (let i = 0; i < 26; i++) { const a = k.rand(0, 6.3), d = k.rand(.7, 2.6); k.mark(GT.boot, sn(a) * d, cs(a) * d, .2, .37, k.rand(0, 6.3), .8, 0x0a0908, .025); }
  },
  // Ay taşıtı LRV: 3,1 m boy, tel örgü tekerlekler, çim sandalyesi gibi iki koltuk
  lrv(k) {
    const fr = .44; for (const s of [-1, 1]) { k.strut([s * .55, fr, -1.45], [s * .55, fr, 1.45], .035, P.alu); k.strut([s * .92, fr + .04, -.75], [s * .92, fr + .04, .6], .025, P.alu); } for (const z of [-1.45, -.75, 0, .75, 1.45]) k.strut([-.56, fr, z], [.56, fr, z], .03, P.alu);
    k.box(1.85, .025, 1.25, P.aluDk, 0, fr + .04, -.12); for (let i = 0; i < 9; i++) k.box(.012, .012, 1.22, P.alu, -.8 + i * .2, fr + .06, -.12);
    k.box(1.1, .3, .62, P.blanket, 0, fr + .17, 1.12, 0, 0, 0, .05); k.box(.5, .1, .5, P.gold, -.25, fr + .37, 1.15); k.box(.34, .14, .4, P.silver, .36, fr + .39, 1.12); // aküler, iletişim kutusu
    for (const sx of [-1, 1]) for (const sz of [-1, 1]) k.at(sx * .915, .41, sz * 1.145, 0, sz > 0 ? .12 : 0, 0, () => {
      // Tel örgü lastik: iki yönlü çelik şerit ağı + titanyum V-tırnaklar
      const R = .405, w = .115; const ring = (a, x) => { const q = R - .05 * Math.pow(Math.abs(x) / w, 2.4); return [x, sn(a) * q, cs(a) * q]; };
      for (const x of [-w, -w * .5, 0, w * .5, w]) k.tor(R - .05 * Math.pow(Math.abs(x) / w, 2.4), .0065, P.alu, x, 0, 0, 0, H, 0, 4, 32);
      each(28, (i, a) => { for (const s of [-1, 1]) { const A = ring(a, -w * s), M = ring(a + .11, 0), B = ring(a + .22, w * s); k.strut(A, M, .005, P.alu, .005, 3); k.strut(M, B, .005, P.alu, .005, 3); } });
      each(18, (i, a) => { for (const s of [-1, 1]) k.at(s * .045, sn(a) * (R + .004), cs(a) * (R + .004), -a - H + PI, 0, 0, () => k.box(.1, .012, .035, P.ti, 0, 0, 0, 0, s * .5, 0, .003)); });
      k.cyl(.2, .2, .13, P.alu, 0, 0, 0, 0, 0, H, 24); k.cyl(.27, .27, .02, P.alu, 0, 0, 0, 0, 0, H, 24); k.cyl(.08, .1, .1, P.gold, -sx * .1, 0, 0, 0, 0, H, 14); k.cyl(.05, .05, .02, P.dark, sx * .075, 0, 0, 0, 0, H, 12);
      // Turuncu-kahve çamurluk
      k.sheet(14, 3, (u, v, o) => { const a = .1 + u * 2.7, q = .475 + .012 * sn(v * PI); o.set((v - .5) * .34, sn(a) * q, cs(a) * q); }, P.orange, { layer: 'hard' }); k.sheet(14, 3, (u, v, o) => { const a = .1 + u * 2.7, q = .468 + .012 * sn(v * PI); o.set((v - .5) * .34, sn(a) * q, cs(a) * q); }, P.orange, { layer: 'hard', rev: true });
      k.strut([-sx * .12, .06, 0], [-sx * .38, .06, -.12], .025, P.alu); k.strut([-sx * .12, -.05, 0], [-sx * .38, -.02, .12], .025, P.alu); k.strut([-sx * .14, .04, .08], [-sx * .37, .18, .1], .03, P.dark);
    });
    // Koltuklar: boru iskelet + naylon kuşak
    for (const s of [-1, 1]) k.at(s * .44, fr + .06, -.28, 0, 0, 0, () => {
      const w = .24; for (const q of [-1, 1]) { k.tube([[q * w, 0, .3], [q * w, .34, .28], [q * w, .36, -.2], [q * w, .5, -.3], [q * w, .98, -.42]], .014, P.alu, 18, 6); k.strut([q * w, 0, -.2], [q * w, .36, -.2], .012, P.alu); } k.strut([-w, .98, -.42], [w, .98, -.42], .014, P.alu); k.strut([-w, .35, .28], [w, .35, .28], .014, P.alu);
      k.decal(TILE.web, .48, .46, 0, .37, .04, -H, 0, 0, { m: 0, r: .9, sub: 6, fn: (u, v) => -.03 * sn(u * PI) }); k.decal(TILE.web, .48, .46, 0, .75, -.36, -.25, 0, 0, { m: 0, r: .9, sub: 6, fn: (u) => -.03 * sn(u * PI) });
    });
    // Kumanda konsolu ve T kolu
    k.strut([0, fr, .42], [0, fr + .6, .52], .03, P.alu); k.box(.36, .26, .14, P.grey, 0, fr + .72, .55, -.35); k.decal(TILE.names, .32, .22, 0, fr + .745, .475, -.35, PI, 0, { tint: 0xbbbbbb }); k.strut([0, fr + .1, -.12], [0, fr + .42, -.06], .025, P.alu); k.strut([-.07, fr + .44, -.06], [.07, fr + .44, -.06], .02, P.black);
    // Öne açılmış şemsiye anten: ince kaburgalar + altın ağ
    k.strut([.32, fr + .3, 1.3], [.32, 2.15, 1.36], .02, P.alu); k.at(.32, 2.2, 1.36, -.95, .35, 0, () => { const f = (r) => r * r * .42; for (const rv of [false, true]) k.sheet(24, 5, (u, v, o) => { const a = u * PI * 2, r = .06 + v * .46; o.set(cs(a) * r, f(r) + (rv ? -.004 : 0), sn(a) * r); }, [0xc8a45a, .7, .45, .5], { layer: 'hard', wrap: 1, rev: rv }); each(12, (i, a) => k.strut([0, 0, 0], [cs(a) * .52, f(.52) - .01, sn(a) * .52], .005, P.alu, .003, 4)); k.tor(.52, .005, P.alu, 0, f(.52), 0, H, 0, 0, 4, 30); k.cyl(.02, .035, .3, P.white, 0, .16, 0); k.cyl(.07, .05, .12, P.alu, 0, -.05, 0); });
    k.strut([-.42, fr + .3, 1.35], [-.42, fr + .95, 1.35], .016, P.alu); k.box(.18, .15, .34, P.gold, -.42, fr + 1.04, 1.36); k.cyl(.06, .07, .16, P.dark, -.42, fr + 1.04, 1.58, H); k.sph(.045, P.lens, -.42, fr + 1.04, 1.645, .5, 10); // TV kamerası
    k.strut([.8, fr, .55], [.8, fr + .95, .6], .012, P.alu); k.cyl(.04, .04, .26, P.white, .8, fr + 1.05, .6); // düşük kazançlı anten
    // Arka alet paleti
    k.box(1.0, .72, .06, P.alu, 0, fr + .42, -1.32); k.box(.42, .3, .26, P.blanket, -.24, fr + .28, -1.52, 0, 0, 0, .05); k.box(.36, .34, .22, P.white, .28, fr + .3, -1.5, 0, 0, 0, .04); for (let i = 0; i < 4; i++) k.strut([-.36 + i * .22, fr + .3, -1.4], [-.4 + i * .25, fr + 1.05 + (i % 2) * .16, -1.46], .012, i % 2 ? P.alu : P.gold); k.at(-.4, fr + 1.08, -1.46, .2, 0, 0, () => { for (let i = 0; i < 6; i++) k.strut([(i - 2.5) * .035, 0, 0], [(i - 2.5) * .03, .2, .03], .004, P.alu, .004, 4); });
    k.decal(TILE.flag, .2, .12, .78, fr + .3, .84, 0, 0, 0); k.mark(GT.blob, 0, 0, 3, 4.2, 0, .72);
    for (const s of [-1, 1]) for (let i = 0; i < 26; i++) k.mark(GT.track, s * .915 + sn(i * .13) * .6 * (i / 26), -1.4 - i * .62, .27, .64, sn(i * .13) * .1, .5 * (1 - i / 30), 0x0a0908); for (let i = 0; i < 18; i++) k.mark(GT.boot, (i % 2 ? 1 : -1) * k.rand(1.35, 2.2), k.rand(-1.5, 1.5), .2, .37, k.rand(0, 6.3), .8, 0x0a0908, .025);
  },
  // Lunohod 1: küvet biçimli basınçlı gövde, içi güneş hücreli açık kapak, 8 tekerlek
  lunokhod(k) {
    const body = [[0, .5], [.42, .5], [.62, .58], [.78, .78], [.98, 1.14], [1.03, 1.22], [1.03, 1.27], [.9, 1.3], [0, 1.31]];
    k.at(0, 0, 0, 0, 0, 0, () => { k.lathe(body, [0xb9bcc0, .75, .38, .25], 0, 0, 0, 0, 0, 0, 36, {}); k.tor(1.03, .035, P.alu, 0, 1.24, 0, H, 0, 0, 6, 40); k.lathe([[0, 1.318], [.86, 1.312], [.9, 1.3]], P.silver, 0, 0, 0, 0, 0, 0, 36); for (let i = 0; i < 5; i++) k.box(.3, .03, .22, P.aluDk, k.rand(-.5, .5), 1.33, k.rand(-.5, .5)); }, [1, 1, 1.08]);
    // Kapak arkadan menteşeli, geriye açık
    k.at(0, 1.28, -1.1, -1.95, 0, 0, () => { k.at(0, 0, 1.06, 0, 0, 0, () => { k.lathe([[0, .13], [.7, .11], [.98, .04], [1.03, 0], [1.03, -.04], [0, -.04]].reverse(), P.alu, 0, 0, 0, 0, 0, 0, 36); each(3, (i, a) => {}); for (let ix = -4; ix < 4; ix++) for (let iz = -4; iz < 4; iz++) { const x = (ix + .5) * .235, z = (iz + .5) * .235; if (Math.hypot(Math.abs(x) + .1, Math.abs(z) + .1) < 1.02) k.decal(TILE.solar, .222, .222, x, -.05, z, H, 0, 0, { m: .25, r: .16, crop: [(ix + 4) / 8, (iz + 4) / 8, (ix + 5) / 8, (iz + 5) / 8] }); } }); });
    for (const s of [-1, 1]) k.strut([s * .5, 1.2, -1.05], [s * .5, 1.5, -1.2], .025, P.alu);
    // Tekerlekler: 51 cm, üç titanyum jant + ağ + tırnak
    k.box(.9, .1, 1.9, P.aluDk, 0, .47, 0); for (const s of [-1, 1]) { k.box(.1, .1, 2.05, P.alu, s * .5, .43, 0); for (let i = 0; i < 4; i++) k.at(s * .78, .255, -.9 + i * .6, 0, 0, 0, () => { for (const x of [-.09, 0, .09]) k.tor(.245, .009, P.ti, x, 0, 0, 0, H, 0, 5, 28); each(24, (j, a) => k.box(.2, .02, .008, P.ti, 0, sn(a) * .252, cs(a) * .252, -a - H, 0, 0, .001)); each(8, (j, a) => { k.strut([0, 0, 0], [.09, sn(a) * .24, cs(a) * .24], .004, P.alu, .004, 4); k.strut([0, 0, 0], [-.09, sn(a + .4) * .24, cs(a + .4) * .24], .004, P.alu, .004, 4); }); k.sheet(28, 1, (u, v, o) => { const a = u * PI * 2; o.set((v - .5) * .19, sn(a) * .238, cs(a) * .238); }, P.niob, { layer: 'hard', wrap: 1 }); k.sheet(28, 1, (u, v, o) => { const a = u * PI * 2; o.set((v - .5) * .19, sn(a) * .238, cs(a) * .238); }, P.niob, { layer: 'hard', wrap: 1, rev: true }); k.cyl(.07, .08, .16, P.silver, 0, 0, 0, 0, 0, H, 14); k.strut([-s * .06, 0, 0], [-s * .27, .17, 0], .04, P.alu); }); }
    // Gözler: iki TV kamerası ve aralarındaki tozluk
    for (const s of [-1, 1]) { k.cyl(.1, .13, .3, P.silver, s * .26, .98, .98, H + .12, 0, 0, 18); k.cyl(.115, .115, .05, P.alu, s * .26, .96, 1.12, H + .12, 0, 0, 18); k.sph(.085, P.lens, s * .26, .955, 1.135, .6, 14); k.strut([s * .72, 1.0, .75], [s * .9, 1.28, 1.02], .012, P.alu); }
    k.at(0, 1.05, 1.04, .1, 0, 0, () => { k.box(.44, .1, .06, P.gold, 0, .2, 0); k.decal(TILE.cubes, .42, .09, 0, .2, .036, 0, 0, 0, { m: .4, r: .2, crop: [0, 0, 1, .2] }); }); // Fransız yapımı lazer yansıtıcı
    // Sarmal yönlü anten, koni anten, kamçılar
    k.strut([.36, 1.28, .72], [.36, 1.72, .78], .022, P.alu); k.at(.36, 1.8, .8, .75, .2, 0, () => { k.cyl(.12, .12, .02, P.alu, 0, 0, 0, 0, 0, 0, 20); const q = []; for (let i = 0; i <= 60; i++) q.push([cs(i * .72) * .055, .02 + i * .0072, sn(i * .72) * .055]); k.tube(q, .006, P.copper, 130, 4); k.strut([0, 0, 0], [0, .46, 0], .008, P.white); });
    k.strut([-.4, 1.28, .7], [-.4, 1.62, .74], .016, P.alu); k.cyl(.012, .1, .26, P.silver, -.4, 1.74, .74, 0, 0, 0, 14); for (const s of [-1, 1]) for (const q of [0, .16]) k.strut([s * (.7 + q), 1.26, .62 - q], [s * (.95 + q * 1.6), 2.0, .85], .005, P.alu, .003, 4);
    k.strut([0, .5, -1.05], [0, .28, -1.35], .02, P.alu); k.tor(.12, .012, P.ti, 0, .14, -1.4, 0, H, 0, 5, 18); // arkadaki 9. ölçüm tekeri
    k.box(.5, .24, .22, P.dark, 0, .82, -1.12, .2); k.decal(TILE.cccp, .56, .24, 0, .77, .875, -.68, 0, 0, { crop: [0, .28, 1, .72], m: .4 });
    k.mark(GT.blob, 0, 0, 2.7, 3, 0, .75); for (const s of [-1, 1]) for (let i = 0; i < 30; i++) k.mark(GT.track, s * .78 + sn(i * .16) * .8 * i / 30, -1.1 - i * .5, .22, .52, sn(i * .16) * .12, .5 * (1 - i / 34), 0x0a0908);
  },
  curiosity(k) { rover(k, false); }, perseverance(k) { rover(k, true); },
  ingenuity(k) {
    const y = .3, cb = [0x1b1c1f, .1, .45, .1]; k.box(.136, .163, .195, P.silver, 0, y, 0, 0, 0, 0, .018, {}); k.box(.14, .05, .2, P.copper, 0, y - .05, 0); k.box(.17, .012, .2, P.aluDk, 0, y + .085, 0);
    for (const sx of [-1, 1]) for (const sz of [-1, 1]) { k.strut([sx * .05, y + .06, sz * .06], [sx * .25, .02, sz * .25], .0075, cb, .005); k.sph(.016, P.white, sx * .25, .016, sz * .25, .7, 8); }
    k.cyl(.008, .008, .3, P.alu, 0, y + .22, 0); k.cyl(.026, .03, .05, P.alu, 0, y + .15, 0); k.cyl(.026, .03, .05, P.alu, 0, y + .25, 0);
    // Birbirine ters dönen iki rotor (1,21 m); 72. uçuşta uçları kırıldı
    const blade = (yy, a, L, s) => k.at(0, yy, 0, 0, a, 0, () => { for (const rv of [false, true]) k.sheet(10, 4, (u, v, o) => { const r = .04 + u * L, c = .035 + .075 * sn(Math.min(1, u * 1.5 + .12) * H) * (1 - .6 * u * u), tw = .32 * (1 - u) + .06; const z = (v - .42) * c; o.set(r, s * z * tw + (rv ? -.0025 : .0025) * sn(v * PI) + .006 * u, z * s); }, cb, { layer: 'hard', rev: rv !== (s < 0) }); });
    blade(y + .155, .5, .57, 1); blade(y + .155, .5 + PI, .34, 1); blade(y + .255, 1.75, .565, -1); blade(y + .255, 1.75 + PI, .36, -1);
    k.box(.17, .012, .43, P.dark, 0, y + .375, 0); k.decal(TILE.ingen, .165, .425, 0, y + .383, 0, -H, 0, 0, { m: .2, r: .22 }); k.strut([0, y + .38, 0], [0, y + .52, 0], .002, P.alu);
    k.at(1.3, .02, .9, 0, .6, .04, () => k.box(.24, .006, .06, cb, 0, 0, 0)); // kopan kanat parçası
    k.mark(GT.blob, 0, 0, .8, .8, 0, .6);
  },
  // Viking 1: altıgen gövde, iki kapaklı RTG, silindir kameralar, çanak anten, kepçe kolu
  viking(k) {
    const a1 = .545, a2 = .28, hex = []; each(3, (i, a) => { const t = a, R = .74; hex.push([sn(t) * R - cs(t) * a1, cs(t) * R + sn(t) * a1], [sn(t) * R + cs(t) * a1, cs(t) * R - sn(t) * a1]); }); hex.reverse();
    const y0 = .62, y1 = 1.08, W = [0xb6b3a8, .05, .55, .06]; k.prism(hex, y0, y1, W); k.prism(hex.map(([x, z]) => [x * 1.03, z * 1.03]), y1, y1 + .03, P.white); k.prism(hex.map(([x, z]) => [x * 1.02, z * 1.02]), y0 - .02, y0, P.aluDk);
    // Bacaklar (3)
    each(3, (i, a) => k.at(0, 0, 0, 0, a + PI / 3, 0, () => { k.strut([0, 1.0, .7], [0, .16, 1.28], .045, W, .04, 10); for (const s of [-1, 1]) k.strut([s * .32, .66, .62], [0, .42, 1.1], .025, P.alu); k.lathe([[0, .16], [.05, .14], [.14, .06], [.155, 0], [0, 0]].reverse(), W, 0, 0, 1.3, 0, 0, 0, 18); k.mark(GT.blob, sn(a + PI / 3) * 1.3, cs(a + PI / 3) * 1.3, .6, .6, 0, .6); }));
    // Yakıt küreleri, iniş motorları
    for (const s of [-1, 1]) { k.at(0, 0, 0, 0, s * 2.094, 0, () => { k.sph(.28, [0xc9c5b6, .05, .6, .5], 0, .88, .84, 1, 18); k.tor(.285, .012, P.alu, 0, .88, .84, 0, 0, 0, 5, 24); }); } each(3, (i, a) => k.at(sn(a) * .55, .55, cs(a) * .55, 0, 0, 0, () => each(6, (j, b) => k.cyl(.03, .055, .1, P.niob, sn(b) * .1, 0, cs(b) * .1, 0, 0, 0, 8))));
    // RTG rüzgâr örtüleri
    k.box(.62, .34, .44, W, -.3, 1.29, -.42, 0, .5, 0, .09); k.box(.62, .34, .44, W, .45, 1.29, -.25, 0, -1.2, 0, .09); for (const [x, z, a] of [[-.3, -.42, .5], [.45, -.25, -1.2]]) k.at(x, 1.47, z, 0, a, 0, () => { for (let i = 0; i < 5; i++) k.box(.5, .012, .02, P.grey, 0, 0, -.14 + i * .07); });
    // İki faksimile kamera
    for (const s of [-1, 1]) k.at(s * .41, 1.11, .56, 0, 0, 0, () => { k.cyl(.07, .1, .1, P.white, 0, .05, 0, 0, 0, 0, 16); k.cyl(.075, .075, .4, W, 0, .3, 0, 0, 0, 0, 18); k.cyl(.095, .095, .1, P.white, 0, .53, 0, 0, 0, 0, 18); k.box(.03, .17, .02, P.lens, 0, .4, .07, 0, 0, 0, .002); k.cyl(.1, .1, .02, P.dark, 0, .59, 0, 0, 0, 0, 18); });
    // S-bant çanağı
    k.strut([-.05, 1.1, -.05], [-.05, 1.78, -.05], .035, W); k.at(-.05, 1.86, -.02, .85, -.35, 0, () => { k.lathe([[0, .0], [.12, .012], [.25, .052], [.38, .125], [.385, .125], [.25, .04], [.12, 0], [.04, -.03]].reverse(), P.white, 0, 0, 0, 0, 0, 0, 30); each(3, (i, a) => k.strut([cs(a) * .3, .08, sn(a) * .3], [0, .3, 0], .006, P.alu)); k.cyl(.035, .05, .06, P.alu, 0, .3, 0); k.cyl(.06, .06, .12, P.dark, 0, -.08, 0); });
    // Meteoroloji kolu, UHF anteni, toprak kepçesi
    k.tube([[-.7, 1.05, .2], [-1.0, 1.35, .3], [-1.32, 1.5, .34]], .015, P.alu); k.box(.12, .1, .1, P.white, -1.36, 1.52, .34); k.strut([.62, 1.1, -.1], [.66, 1.55, -.14], .012, P.alu); k.cyl(.05, .05, .12, P.white, .66, 1.6, -.14);
    k.box(.2, .16, .3, P.grey, .12, 1.0, .74); k.strut([.12, 1.02, .85], [.16, .5, 2.35], .024, P.alu, .02, 10); k.box(.1, .07, .16, P.aluDk, .165, .42, 2.45, .5); k.box(.12, .02, .14, P.alu, .165, .36, 2.52, .7); for (let i = 0; i < 3; i++) k.mark(GT.blob, .2 + i * .24 - .2, 2.75 + (i % 2) * .16, .16, .5, 0, .8, 0x140603);
    k.decal(TILE.flag, .26, .16, -.18, .93, .75); k.decal(TILE.usa, .3, .2, .3, .82, .748, 0, 0, 0, { crop: [0, .3, 1, .82] }); k.box(.14, .1, .1, P.grey, -.4, 1.14, .2); k.decal(TILE.target, .13, .13, -.1, 1.16, .55, -.5); k.box(.3, .22, .2, P.white, .05, 1.22, .3, 0, .2);
    k.mark(GT.blob, 0, 0, 2.6, 2.6, 0, .7); k.mark(GT.rays, 0, 0, 5.5, 5.5, 1, .22, 0x1a0a04);
  },
  // Opportunity: kanat biçimli güneş panelleri, beyaz kamera direği
  opportunity(k) {
    const Y = .62, dust = .5; const deck = [[-.42, .66], [.42, .66], [.52, .4], [1.12, .3], [1.14, -.18], [.78, -.42], [.5, -.82], [.18, -.62], [-.18, -.62], [-.5, -.82], [-.78, -.42], [-1.14, -.18], [-1.12, .3], [-.52, .4]].reverse();
    k.prism(deck, Y, Y + .02, P.aluDk); k.box(.62, .28, .66, P.gold, 0, Y - .16, .1, 0, 0, 0, .04);
    // Hücreler: güverte sınırı içinde 11 cm'lik kareler
    const inside = (x, z) => { let c = false; for (let i = 0, j = deck.length - 1; i < deck.length; j = i++) { const [a, b] = deck[i], [d, e] = deck[j]; if ((b > z) !== (e > z) && x < (d - a) * (z - b) / (e - b) + a) c = !c; } return c; };
    for (let x = -1.1; x < 1.1; x += .122) for (let z = -.8; z < .66; z += .122) { let ok = true; for (const [a, b] of [[0, 0], [.118, 0], [0, .118], [.118, .118]]) if (!inside(x + a, z + b)) ok = false; if (Math.hypot(x + .06, z - .5) < .16 || Math.hypot(x - .3, z + .28) < .16) ok = false; if (ok) k.decal(TILE.solarT, .114, .114, x + .06, Y + .023, z + .06, -H, 0, 0, { m: .2, r: .3, tint: 0xd8c0a8, crop: [k.rand(0, .5), 0, 1, .5] }); }
    for (const s of [-1, 1]) { k.strut([s * .52, Y + .025, .4], [s * .5, Y + .025, -.8], .008, P.alu); }
    // PMA direği ve beyaz çubuk kafa
    k.cyl(.05, .07, .12, P.white, 0, Y + .08, .5); k.cyl(.035, .042, .62, P.white, 0, Y + .4, .5, 0, 0, 0, 14); k.box(.1, .1, .1, P.white, 0, Y + .74, .5); k.box(.38, .09, .1, P.white, 0, Y + .84, .5); for (const s of [-1, 1]) { k.cyl(.024, .028, .07, P.dark, s * .15, Y + .845, .575, H); k.sph(.022, P.lens, s * .15, Y + .845, .61, .5, 10); k.cyl(.018, .018, .05, P.dark, s * .085, Y + .84, .565, H); }
    k.strut([.3, Y, -.28], [.3, Y + .2, -.28], .022, P.alu); k.cyl(.14, .14, .025, P.white, .3, Y + .26, -.28, .55, .4, 0, 24); k.cyl(.02, .024, .5, P.white, -.34, Y + .27, -.46); k.strut([-.12, Y, -.5], [-.12, Y + .32, -.52], .005, P.alu); k.at(0, Y + .02, -.25, 0, 0, 0, () => { k.box(.11, .015, .11, P.alu); k.decal(TILE.target, .1, .1, 0, .012, 0, -H); k.strut([0, 0, 0], [0, .06, 0], .004, P.dark); });
    for (const s of [-1, 1]) { // sallanan kol-boji
      const wy = .13, wh = (x, z) => k.at(x, wy, z, 0, 0, 0, () => { k.sheet(24, 4, (u, v, o) => { const a = u * PI * 2, q = .125 + .008 * sn(v * PI); o.set((v - .5) * .16, sn(a) * q, cs(a) * q); }, P.aluDk, { layer: 'hard', wrap: 1 }); each(14, (j, a) => k.box(.15, .008, .008, P.dark, 0, sn(a) * .134, cs(a) * .134, -a - H, 0, 0, .001)); k.cyl(.12, .12, .02, P.dark, s * .05, 0, 0, 0, 0, H, 20); each(6, (j, a) => k.strut([s * .062, 0, 0], [s * .062, sn(a) * .115, cs(a) * .115], .009, P.alu, .009, 4)); k.cyl(.035, .035, .1, P.gold, s * .03, 0, 0, 0, 0, H, 12); k.mark(GT.blob, x, z, .34, .4, 0, .6); });
      wh(s * .56, .62); wh(s * .5, 0); wh(s * .53, -.55); k.strut([s * .38, .42, .1], [s * .5, .36, .62], .02, P.alu); k.strut([s * .5, .36, .62], [s * .47, .15, .62], .018, P.alu); k.strut([s * .38, .42, .1], [s * .42, .3, -.3], .02, P.alu); k.strut([s * .42, .3, -.3], [s * .44, .15, 0], .018, P.alu); k.strut([s * .42, .3, -.3], [s * .46, .15, -.55], .018, P.alu);
      for (let i = 0; i < 34; i++) k.mark(GT.track, s * .53 + sn(i * .12) * .5 * i / 34, -.75 - i * .34, .17, .35, sn(i * .12) * .1, .45 * (1 - i / 38), 0x220c05);
    }
    k.strut([.14, .5, .44], [.2, .42, .78], .02, P.alu); k.strut([.2, .42, .78], [-.02, .38, .92], .018, P.alu); k.cyl(.05, .05, .14, P.gold, -.05, .36, .95, 0, 0, .5); k.cyl(.035, .035, .16, P.alu, .03, .33, .99, H); k.decal(TILE.flag, .1, .06, .2, Y + .03, .56, -H);
    k.mark(GT.blob, 0, 0, 2.6, 2, 0, .6); void dust;
  },
  // Venera 13: ezilme halkası, küresel basınç kabı, geniş fren diski, sarmal anten
  venera(k) {
    const t = [0x8f7f6c, .55, .62, .3], tk = [0x6e5846, .45, .75, .45], col = (p, n, c) => { const r = noise3(p.x * 3, p.y * 3, p.z * 3); c.lerp(new THREE.Color(0x6a2f12), Math.max(0, r - .45) * 1.1); c.multiplyScalar(.75 + .4 * noise3(p.x * 9, p.y * 9 + 4, p.z * 9)); return n.y < -.3 ? .05 * r : 0; }, o = { col };
    k.tor(.78, .1, t, 0, .13, 0, H, 0, 0, 10, 48, PI * 2, o); each(30, (i, a) => k.at(sn(a) * .86, .12, cs(a) * .86, 0, a, 0, () => k.box(.035, .16, .13, t, 0, 0, 0, .35, 0, 0, .004, o))); // dişli ezilme halkası
    each(8, (i, a) => { k.strut([sn(a) * .78, .2, cs(a) * .78], [sn(a + .2) * .44, .72, cs(a + .2) * .44], .028, t, .028, 8, o); k.strut([sn(a) * .78, .2, cs(a) * .78], [sn(a - .3) * .5, .95, cs(a - .3) * .5], .014, P.aluDk); });
    k.sph(.52, tk, 0, .98, 0, 1, 34, 0, PI, o); k.tor(.525, .03, t, 0, .98, 0, H, 0, 0, 6, 40, PI * 2, o); each(16, (i, a) => k.cyl(.014, .014, .05, P.aluDk, sn(a) * .54, .98, cs(a) * .54, H, a, 0, 6));
    // Kamera kapıları: kuvars pencereli çıkıntılar
    for (const s of [-1, 1]) k.at(0, .98, 0, 0, s > 0 ? .35 : PI + .35, 0, () => { k.cyl(.1, .13, .22, t, 0, .06, .52, H + .5, 0, 0, 18, false, o); k.cyl(.075, .075, .02, P.lens, 0, 0, .625, H + .5, 0, 0, 16); k.tor(.085, .016, P.alu, 0, 0, .625, .5, 0, 0, 5, 20); });
    k.cyl(.3, .36, .3, tk, 0, 1.52, 0, 0, 0, 0, 24, false, o); each(10, (i, a) => k.strut([sn(a) * .33, 1.42, cs(a) * .33], [sn(a) * .86, 1.76, cs(a) * .86], .014, t));
    k.lathe([[.3, 1.74], [.98, 1.74], [1.05, 1.77], [1.05, 1.8], [.98, 1.79], [.3, 1.79]], t, 0, 0, 0, 0, 0, 0, 48, o); k.tor(1.05, .022, P.aluDk, 0, 1.785, 0, H, 0, 0, 5, 48); each(24, (i, a) => k.box(.012, .02, .68, P.aluDk, sn(a) * .66, 1.798, cs(a) * .66, 0, a)); // fren diski
    k.cyl(.36, .36, .52, t, 0, 2.04, 0, 0, 0, 0, 28, false, o); k.cyl(.3, .36, .08, tk, 0, 2.34, 0, 0, 0, 0, 28, false, o); const q = []; for (let i = 0; i <= 90; i++) q.push([cs(i * .42) * .385, 1.82 + i * .0052, sn(i * .42) * .385]); k.tube(q, .012, P.copper, 160, 4); k.cyl(.05, .09, .22, t, 0, 2.48, 0, 0, 0, 0, 14); k.strut([0, 2.5, 0], [0, 2.75, 0], .012, P.alu);
    // Sondaj kolu, penetrometre, renk ölçeği, fırlatılan yarım mercek kapakları
    k.strut([.55, .75, .5], [.62, .1, .98], .05, t, .035, 10, o); k.cyl(.07, .07, .3, tk, .56, .72, .52, .5, .85, 0); k.strut([-.42, .8, .55], [-.55, .42, .96], .02, P.alu); k.strut([-.55, .42, .96], [-.62, .02, 1.42], .018, P.alu); k.box(.1, .04, .2, t, -.62, .03, 1.46); k.at(.16, .05, 1.32, .12, .2, 0, () => { k.box(.12, .02, .5, P.grey); ['#fff', '#b02020', '#207a30', '#2040a0', '#c8a020', '#111'].forEach((c, i) => k.box(.1, .01, .07, [c, 0, .7, 0], 0, .014, -.2 + i * .08)); });
    k.at(.42, .05, 1.5, .1, 0, 0, () => k.sph(.11, P.aluDk, 0, 0, 0, .5, 16, 0, H, o)); k.at(0, 2.04, 0, 0, .12, 0, () => k.decal(TILE.venera, .46, .34, 0, 0, .364, 0, 0, 0, { m: .4, r: .6, sub: 8, fn: (u) => Math.sqrt(Math.max(0, .37 * .37 - ((u - .5) * .46) ** 2)) - .37 }));
    k.mark(GT.blob, 0, 0, 3, 3, 0, .7);
  },
  // Pioneer Venus Gündüz Sondası: 45° koni ısı kalkanlı küçük küre
  pioneer(k) {
    const sh = [0x4a3526, .15, .85, .6], c = (p, n, q) => { q.multiplyScalar(.55 + .8 * noise3(p.x * 9, p.y * 9, p.z * 9)); }; k.at(0, .3, 0, .42, .4, .1, () => {
      k.lathe([[0, -.28], [.09, -.25], [.38, .02], [.385, .05], [.33, .07], [0, .07]], sh, 0, 0, 0, 0, 0, 0, 36, { col: c }); k.sph(.235, [0x9a8c78, .8, .45, .2], 0, .12, 0, 1, 26, 0, PI, { col: c }); k.tor(.236, .014, P.aluDk, 0, .14, 0, H, 0, 0, 5, 30); k.cyl(.09, .12, .1, P.aluDk, 0, .36, 0, 0, 0, 0, 18); k.cyl(.012, .012, .2, P.alu, 0, .47, 0); each(3, (i, a) => { k.box(.1, .08, .06, P.goldDk, sn(a) * .24, .2, cs(a) * .24, 0, a); k.cyl(.02, .02, .08, P.lens, sn(a + 1) * .24, .24, cs(a + 1) * .24, H, a + 1); }); each(12, (i, a) => k.cyl(.009, .009, .02, P.alu, sn(a) * .355, .07, cs(a) * .355)); });
    for (let i = 0; i < 7; i++) k.rock(k.rand(.04, .13), [0x4b2c18, 0, .9, 1], k.rand(-1, 1), .02, k.rand(-1, 1), { det: 1 }); k.mark(GT.blob, 0, 0, 1.3, 1.3, 0, .75); k.mark(GT.rays, .1, -.2, 2.4, 2.4, 0, .3, 0x1a0c05);
  },
  // Huygens: 1,3 m çaplı disk; önü bombeli, üstünde antenler, kenarında döndürme kanatçıkları
  huygens(k) {
    k.at(0, .2, 0, .1, .3, .05, () => {
      k.lathe([[0, -.2], [.2, -.185], [.42, -.13], [.58, -.03], [.645, .07], [.65, .13], [.63, .15]], [0xb98a44, .55, .5, .8], 0, 0, 0, 0, 0, 0, 44); k.tor(.645, .022, P.goldDk, 0, .12, 0, H, 0, 0, 6, 48); k.lathe([[.64, .14], [.6, .2], [.42, .27], [.3, .29], [0, .295]], [0xc9973f, .85, .38, 1.1], 0, 0, 0, 0, 0, 0, 44);
      each(36, (i, a) => k.at(sn(a) * .665, .1, cs(a) * .665, 0, a, 0, () => k.box(.012, .13, .06, P.aluDk, 0, 0, 0, 0, .45, 0, .002))); each(12, (i, a) => k.box(.05, .02, .2, P.dark, sn(a) * .5, .238, cs(a) * .5, .38, a));
      k.cyl(.14, .16, .12, P.dark, 0, .35, 0, 0, 0, 0, 24); k.cyl(.11, .11, .04, P.silver, 0, .43, 0, 0, 0, 0, 24); for (const s of [-1, 1]) { k.cyl(.03, .045, .24, P.white, s * .3, .38, .12, 0, 0, 0, 14); k.sph(.03, P.white, s * .3, .5, .12, 1, 10); k.box(.13, .1, .1, P.gold, s * .22, .33, -.26, 0, s * .4); } k.box(.2, .1, .14, P.blackFoil, 0, .33, .28); k.cyl(.05, .05, .09, P.dark, .1, .36, .42, 1.2, .2, 0, 14); k.sph(.035, P.lens, .11, .375, .46, .6, 10);
      k.strut([.62, .12, .22], [.92, .16, .34], .01, P.alu); k.strut([-.62, .12, .22], [-.92, .16, .34], .01, P.alu); k.tube([[0, .42, -.05], [.1, .5, -.3], [.3, .3, -.62], [.5, .02, -.95], [.9, -.16, -1.3]], .008, P.cable, 30, 4);
    });
    // Kurumuş nehir yatağındaki yuvarlanmış buz çakılları (3-15 cm)
    for (let i = 0; i < 70; i++) { const a = k.rand(0, 6.3), d = .75 + k.rand(0, 1) ** 1.4 * 4, r = k.rand(.025, .085), x = sn(a) * d, z = cs(a) * d; k.rock(r, [0xb39a78, 0, .55, .5], x, k.ground(x, z) + r * .25, z, { det: 1, cuts: 2, soft: .7, sy: .6, rough: .08 }); if (r > .05) k.mark(GT.blob, x, z, r * 3.6, r * 3.6, 0, .55); }
    k.mark(GT.blob, 0, 0, 2.2, 2.2, 0, .8); k.mark(GT.rays, .3, -.5, 3.2, 3.2, 0, .25, 0x140a04);
  },
  // MESSENGER'ın 2015 çarpma çukuru (≈16 m) ve ezilmiş gövde parçaları
  messenger(k) {
    const R = 8, prof = (q) => q < 1 ? .25 + .95 * Math.pow(q, 5) : 1.2 * Math.exp(-(q - 1) * 4.5);
    const f = (u, v, o) => { const a = u * PI * 2, q = .02 + v * 1.95, w = 1 + .09 * (noise3(cs(a) * 2 + 9, sn(a) * 2 + 9, 3) - .5), x = sn(a) * q * R * w, z = cs(a) * q * R * w, e = Math.min(1, (1.97 - q) * 3); o.set(x, k.ground(x, z) + prof(q) * (.8 + .5 * noise3(cs(a) * 5 + 4, sn(a) * 5, q * 3)) * e + (noise3(x * .9 + 50, z * .9, 1) - .5) * .28 * e - (1 - e) * .5, z); };
    k.sheet(72, 26, f, [0x8d8276, 0, .95, 1], { wrap: 1, rev: false, col: (p, n, c) => { const q = Math.hypot(p.x, p.z) / R; c.multiplyScalar(q < .85 ? .62 + .3 * noise3(p.x, p.z, 2) : 1.12 - .12 * q); } });
    for (let i = 0; i < 46; i++) { const a = k.rand(0, 6.3), d = R * k.rand(.95, 2.1), x = sn(a) * d, z = cs(a) * d, r = k.rand(.08, .42); k.rock(r, [0x8a7f73, 0, .95, 1], x, k.ground(x, z) + r * .2 + (d < R * 1.5 ? .35 : 0), z, { det: r > .3 ? 2 : 1 }); }
    k.mark(GT.rays, 0, 0, 58, 58, .7, .32, 0xd8cfc0, .06); k.mark(GT.blob, 0, 0, 14, 14, 0, .35);
    const sc = (x, z, fn, up = .95) => k.at(x, k.ground(x, z) + up, z, k.rand(-.4, .4), k.rand(0, 6), k.rand(-.5, .5), fn);
    sc(2.6, 7.6, () => { k.sheet(9, 9, (u, v, o) => o.set((u - .5) * 1.9, .5 * noise3(u * 4, v * 4, 3) + .25 * sn(u * 7), (v - .5) * 1.5), P.white, { layer: 'hard' }); k.sheet(9, 9, (u, v, o) => o.set((u - .5) * 1.9, .5 * noise3(u * 4, v * 4, 3) + .25 * sn(u * 7) - .01, (v - .5) * 1.5), P.gold, { layer: 'hard', rev: true }); }); // seramik kumaş güneşlik
    sc(-1.6, 8.3, () => { k.box(1.1, .04, .7, P.alu, 0, .1, 0); k.decal(TILE.solar, 1.02, .64, 0, .125, 0, -H, 0, 0, { m: .4, r: .25 }); k.box(.4, .04, .5, P.alu, .72, .22, .02, 0, .2, .7); }); sc(-4.4, 6.9, () => { k.box(.7, .5, .06, P.blackFoil, 0, .1, 0, .7, 0, .3); k.strut([-.5, 0, 0], [.7, .5, .3], .03, P.alu); k.strut([.2, 0, .3], [-.6, .3, -.5], .02, P.ti); });
    sc(4.6, 6.2, () => { k.sph(.3, P.ti, 0, .05, 0, .7, 16, 0, 2.2); k.tube([[0, .1, 0], [.4, .4, .2], [.8, .1, .5]], .018, P.alu); }); for (let i = 0; i < 22; i++) { const a = k.rand(-1.4, 1.2), d = R * k.rand(1, 1.9); sc(sn(a) * d, cs(a) * d, () => k.box(k.rand(.08, .35), .02, k.rand(.06, .25), [P.gold, P.alu, P.blackFoil, P.white][i % 4], 0, 0, 0, k.rand(-1, 1), 0, k.rand(-1, 1)), d < R * 1.5 ? .5 : .08); }
  },
};

// Curiosity / Perseverance: aynı şasi, farklı kol, tekerlek, direk ve ayrıntılar
function rover(k, percy) {
  const Y = .78, W = percy ? [0xe0ddd5, .02, .5, .05] : [0xd2cec4, .02, .55, .05];
  k.box(1.32, .36, 1.62, W, 0, Y + .1, .02, 0, 0, 0, .05); k.box(1.62, .05, 1.92, W, 0, Y + .3, -.02, 0, 0, 0, .015); k.decal(TILE.deck, 1.56, 1.86, 0, Y + .328, -.02, -H, 0, 0, { m: .03, r: .5 }); k.box(1.1, .1, 1.2, P.aluDk, 0, Y - .1, 0);
  // Altı tekerlek (50-53 cm), oluklu yüz, bükülmüş titanyum jant telleri
  const R = percy ? .263 : .25, ww = percy ? .32 : .4, wheel = (x, z, s) => k.at(x, R, z, 0, 0, 0, () => {
    const pf = (v) => R - .02 * Math.pow(Math.abs(v - .5) * 2, 4); for (const rv of [false, true]) k.sheet(36, 4, (u, v, o) => { const a = u * PI * 2, q = pf(v) - (rv ? .012 : 0); o.set((v - .5) * ww, sn(a) * q, cs(a) * q); }, P.alu, { layer: 'hard', wrap: 1, rev: rv });
    each(percy ? 40 : 24, (j, a) => { if (percy) for (let q = 0; q < 2; q++) k.at((q - .5) * ww * .48, sn(a) * (R + .002), cs(a) * (R + .002), -a - H, 0, 0, () => k.box(ww * .5, .012, .008, P.ti, 0, 0, (q - .5) * .01, 0, (q - .5) * .12, 0, .002)); else k.at(0, sn(a) * (R + .003), cs(a) * (R + .003), -a - H, 0, 0, () => { k.box(ww * .4, .017, .009, P.ti, -ww * .29, 0, 0, 0, .18, 0, .002); k.box(ww * .4, .017, .009, P.ti, ww * .29, 0, 0, 0, -.18, 0, .002); k.box(ww * .2, .017, .009, P.ti, 0, 0, .016, 0, 0, 0, .002); }); });
    k.tor(R - .03, .014, P.alu, s * ww * .46, 0, 0, 0, H, 0, 5, 30); each(6, (j, a) => k.tube([[s * .05, sn(a) * .05, cs(a) * .05], [s * .11, sn(a + .35) * .13, cs(a + .35) * .13], [s * .09, sn(a + .12) * (R - .02), cs(a + .12) * (R - .02)]], .011, P.ti, 8, 4)); k.cyl(.06, .075, .2, P.aluDk, s * .02, 0, 0, 0, 0, H, 16); k.cyl(.045, .05, .03, P.gold, s * .13, 0, 0, 0, 0, H, 14);
  });
  for (const s of [-1, 1]) {
    const X = s * 1.13; for (const z of [1.12, 0, -1.12]) { wheel(X, z, s); k.mark(GT.blob, X, z, .75, .8, 0, .65); }
    const t = P.black, tb = (p, r = .036) => k.tube(p, r, [0x55585c, .5, .5, .1], 14, 8);
    k.cyl(.09, .09, .14, P.aluDk, s * .76, Y + .1, .1, 0, 0, H, 16); tb([[s * .84, Y + .1, .1], [s * .93, Y + .08, .55], [s * .93, Y + .02, 1.12]]); k.strut([s * .93, Y + .02, 1.12], [s * .93, .36, 1.12], .045, P.aluDk); k.strut([s * .93, .36, 1.12], [s * 1.0, R, 1.12], .04, P.aluDk); // ön
    tb([[s * .84, Y + .1, .1], [s * .92, Y - .02, -.3], [s * .92, .58, -.56]]); k.cyl(.065, .065, .12, P.aluDk, s * .92, .57, -.56, 0, 0, H, 14); tb([[s * .92, .57, -.56], [s * .92, .5, -.24], [s * .95, R + .02, 0]]); tb([[s * .92, .57, -.56], [s * .92, .6, -.95], [s * .93, .56, -1.12]]); k.strut([s * .93, .6, -1.12], [s * .93, .34, -1.12], .042, P.aluDk); k.strut([s * .93, .34, -1.12], [s * 1.0, R, -1.12], .04, P.aluDk); void t;
    for (let i = 0; i < 26; i++) k.mark(GT.track, X + sn(i * .1) * .9 * i / 26, -1.4 - i * .6, ww * .95, .62, sn(i * .1) * .12, .5 * (1 - i / 30), 0x220c05);
  }
  k.strut([-.8, Y + .33, .0], [.8, Y + .33, .0], .025, P.alu); // diferansiyel çubuğu
  // RTG: arkada eğik, sekiz kanatlı
  k.at(0, Y + .24, -1.24, -.62, 0, 0, () => { const D = [0x3c3e42, .3, .55, .05]; k.cyl(.12, .12, .62, D, 0, 0, 0, H, 0, 0, 16); each(8, (i, a) => k.box(.012, .2, .6, D, sn(a) * .2, cs(a) * .2, 0, 0, 0, -a, .003)); k.cyl(.13, .1, .05, P.white, 0, 0, -.32, H, 0, 0, 16); }); for (const s of [-1, 1]) { k.box(.02, .62, .74, W, s * .44, Y + .2, -1.18, -.35, s * .3, 0, .006); k.decal(TILE.louver, .6, .5, s * .455, Y + .2, -1.18, -.1, s * (H + .3), 0, { tint: 0xe6e3dc }); }
  // Direk + kafa
  const mx = -.56, mz = .72; k.cyl(.09, .11, .1, P.aluDk, mx, Y + .37, mz); k.cyl(.05, .058, .72, W, mx, Y + .72, mz, 0, 0, 0, 16); k.cyl(.07, .07, .1, P.aluDk, mx, Y + 1.1, mz, 0, 0, 0, 16);
  k.at(mx, Y + 1.28, mz, .08, .18, 0, () => {
    k.box(.36, .24, .3, W, 0, .06, 0, 0, 0, 0, .035); k.cyl(percy ? .085 : .075, percy ? .085 : .075, .05, percy ? P.dark : P.white, 0, .08, .165, H, 0, 0, 22); k.cyl(.064, .064, .012, P.lens, 0, .08, .193, H, 0, 0, 20); // ChemCam / SuperCam gözü
    for (const s of [-1, 1]) { k.box(.1, .11, .14, P.dark, s * .13, -.12, .06, 0, 0, 0, .012); k.cyl(.034, .038, .08, P.aluDk, s * .13, -.12, .15, H, 0, 0, 14); k.sph(.03, P.lens, s * .13, -.12, .185, .5, 12); k.box(.05, .06, .06, P.dark, s * .25, -.08, .08); k.cyl(.014, .016, .04, P.lens, s * .25, -.08, .12, H, 0, 0, 10); } k.box(.44, .03, .12, P.aluDk, 0, -.06, .04); });
  if (percy) { k.strut([mx - .06, Y + .8, mz], [mx - .34, Y + .84, mz + .06], .012, P.alu); k.strut([mx + .05, Y + .95, mz + .04], [mx + .24, Y + .98, mz + .2], .012, P.alu); }
  // Antenler
  k.cyl(.09, .1, .22, [0x9c9ea2, .6, .5, .1], .5, Y + .45, -.74, 0, 0, 0, 20); k.at(-.52, Y + .33, -.3, 0, 0, 0, () => { k.cyl(.03, .04, .2, P.aluDk, 0, .1, 0); k.at(0, .27, 0, -.6, .7, 0, () => { k.cyl(.16, .16, .03, P.white, 0, 0, 0, 0, .5, 0, 6); k.cyl(.12, .14, .04, P.aluDk, 0, -.035, 0, 0, .5, 0, 6); }); }); k.cyl(.02, .025, .16, P.white, .66, Y + .4, -.5);
  k.at(.3, Y + .34, -.2, 0, 0, 0, () => { k.cyl(.07, .08, .05, P.aluDk, 0, 0, 0); k.cyl(.05, .05, .05, P.dark, 0, .04, 0); }); k.box(.12, .02, .12, P.gold, -.3, Y + .34, .28); k.decal(TILE.target, .12, .12, .1, Y + .345, .35, -H); k.decal(TILE.names, .3, .3, percy ? .2 : -.1, Y + .16, .837, 0, 0, 0, { crop: [0, .4, 1, 1] }); k.decal(TILE.flag, .2, .12, .35, Y + .34, .72, -H); if (percy) k.decal(TILE.names, .32, .32, -.5, Y + .335, .1, -H, 0, 0, { crop: [0, 0, 1, .55] });
  for (const s of [-1, 1]) for (const q of [-1, 1]) { k.box(.05, .06, .05, P.dark, s * .3 + q * .05, Y - .02, .85); k.cyl(.012, .012, .03, P.lens, s * .3 + q * .05, Y - .02, .885, H, 0, 0, 8); }
  // Robot kol + taret
  const A = [.42, Y + .02, .84], E = percy ? [.62, 1.18, 1.62] : [.72, 1.1, 1.66], C = percy ? [.12, .72, 2.35] : [.02, .82, 2.3], m = percy ? P.white : P.alu; k.cyl(.09, .09, .2, P.aluDk, ...A, 0, 0, 0, 16); k.strut(A, E, .055, m, .05, 12); k.cyl(.085, .085, .2, P.aluDk, ...E, 0, 0, H, 16); k.strut(E, C, .05, m, .045, 12); k.cyl(.08, .08, .18, P.aluDk, ...C, 0, 0, H, 16); k.tube([A, [A[0] + .2, 1.1, 1.2], E, [.4, 1.12, 2.0], C], .012, P.cable, 20, 4);
  k.at(C[0], C[1] - .14, C[2] + .08, .15, .3, 0, () => { k.cyl(.15, .15, .1, P.aluDk, 0, 0, 0, 0, 0, 0, 20);
    if (percy) { k.box(.26, .3, .24, W, .16, -.06, .08); k.cyl(.05, .05, .34, P.alu, .16, -.2, .1); k.cyl(.02, .03, .12, P.ti, .16, -.42, .1); k.box(.2, .24, .22, P.gold, -.18, -.02, .06); k.cyl(.05, .06, .1, P.dark, -.18, -.18, .06); k.box(.16, .14, .18, P.white, 0, -.02, -.2); }
    else { k.cyl(.06, .07, .3, P.alu, .2, -.05, .02); k.cyl(.018, .026, .14, P.ti, .2, -.26, .02); k.cyl(.075, .075, .16, P.gold, -.2, -.02, .02, .3); k.box(.18, .16, .14, P.aluDk, 0, -.04, .2); k.cyl(.05, .05, .1, P.dark, 0, -.05, -.2, H); k.box(.12, .22, .1, P.white, .08, -.1, -.14); } });
  if (percy) for (let i = 0; i < 3; i++) k.at(-1.0 + i * .55, k.ground(-1 + i * .55, 2.5) + .02, 2.5 + (i % 2) * .5, 0, i * 1.7, H, () => { k.cyl(.014, .014, .15, P.ti, 0, 0, 0, 0, 0, 0, 10); k.cyl(.017, .017, .03, P.gold, 0, .08, 0, 0, 0, 0, 10); }); // yere bırakılmış örnek tüpleri
  k.mark(GT.blob, 0, 0, 3.2, 3.6, 0, .6);
}
