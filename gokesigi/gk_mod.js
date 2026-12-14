// Gökeşiği mod: endless levels, new platform types, new seal puzzles and
// level modifiers, all getting more frequent and harder with every level.
// patch_gokesigi.py inserts this inside the game's closure, so it can use the
// game's own (minified) names:
//   Qs names, ji seal symbols, Wc layouts, Md/ul puzzle types/texts, Sd puzzle
//   qt platforms, ir seals, rr hub, sr gate, si checkpoint, ot platform under
//   the player, ke player position, tn velocity, Ei clock, Dt level, bt puzzle,
//   Ci/ns crystals, qc started, ts air jump ready, Qi coyote time
//   Ht basic material, Ie colour, Dn circle, Qe add mesh, Fn flat ring, ct PI
//   hn tone, zn message, Ld redraw seal row, _l respawn at checkpoint

// level (0-based) at which each new platform type first appears
var GKU = { g: 3, i: 5, k: 7, b: 9, o: 11, p: 13, z: 15 },
  GKT = { g: "ghost", i: "ice", k: "sink", b: "bounce", o: "orbit", p: "pulse", z: "zmove" },
  GKtxt = {
    g: "Hayalet taşlar (beyaz halka) yanıp s\xF6ner: kaybolmadan ge\xE7.",
    i: "Buz taşları (a\xE7ık mavi) kaygandır, durmak zordur.",
    k: "Batan taşlar (turuncu halka) basınca aşağı iner.",
    b: "Sı\xE7rama taşları (pembe) seni kendiliğinden fırlatır.",
    o: "D\xF6nen taşlar (mor halka) daire \xE7izer.",
    p: "Yıldırım taşları kızarınca \xFCst\xFCnde durma!",
    z: "Gidip gelen taşlar (yeşil halka) ileri geri kayar."
  },
  GKcol = {
    ghost: [2.3, 2.4, 2.6], ice: [1.3, 2.2, 2.9], sink: [2.8, 1.1, .2], bounce: [2.7, .45, 2.1],
    orbit: [1.5, .6, 2.9], pulse: [2.9, .3, .2], zmove: [.4, 2.7, .8]
  },
  GKmats = [], GKct = null, GKgt = 0, GKS = {};
var GKel = document.createElement("div");
GKel.style.cssText = "font:600 12px system-ui;letter-spacing:1px;color:#ffb3a1;margin-top:4px";
document.getElementById("gems").after(GKel);

function GKrng(a) { return () => (a = a * 16807 % 2147483647) / 2147483647 }
function GKroman(n) { let r = ""; for (let [a, b] of [[10, "X"], [9, "IX"], [5, "V"], [4, "IV"], [1, "I"]]) for (; n >= a;) r += b, n -= a; return r }
function GKname(i) { return i < 12 ? Qs[i] : Qs[i % 12] + " " + GKroman(Math.floor(i / 12) + 1) }
function GKmd(i) { return i < 12 ? Md[i] : [2, 4, 1, 2, 4, 1, 3][i % 7] }
// checkpoint every k platforms
function GKk(i) { return i < 4 ? 5 : i < 12 ? 6 : Math.min(10, 7 + Math.floor((i - 12) / 6)) }

// everything a level has, fixed per level number
function GKspec(i) {
  if (GKS[i]) return GKS[i];
  let R = GKrng(i * 104729 + 7), d = Math.max(0, i - 12), s = { d: d }, P = {};
  s.types = Object.keys(GKU).filter(c => GKU[c] <= i);
  if (i < 12) P = { 4: { mirror: 1 }, 6: { memory: 4 }, 8: { mirror: 1 }, 9: { timed: 1 }, 10: { memory: 5 }, 11: { timed: 1, mirror: 1 } }[i] || {};
  else if (i === 12) P = { float: 1 };
  else {
    if (R() < .32) P.memory = Math.min(8, 4 + Math.floor(d / 7)); else if (R() < .45) P.mirror = 1;
    if (R() < Math.min(.75, .3 + .02 * d)) P.timed = 1;
    if (R() < Math.min(.65, .2 + .02 * d)) P.float = 1;
  }
  s.P = P;
  if (P.timed) s.T = P.memory ? P.memory * 1.9 + 3 : Math.max(5.5, 11 - .12 * d);
  s.wind = i === 8 || (i > 8 && R() < Math.min(.55, .25 + .01 * d)) ? (1.3 + Math.min(1.4, .035 * d)) * (R() < .5 ? -1 : 1) : 0;
  s.fog = i === 14 || (i > 14 && R() < .3);
  s.lock = i === 17 || (i > 17 && R() < Math.min(.55, .3 + .01 * d)) ? Math.min(1, .5 + .02 * d) : 0;
  s.ct = i === 20 || (i > 20 && R() < Math.min(.6, .3 + .01 * d));
  s.pp = Math.max(1.3, 2 - .02 * d);
  return GKS[i] = s
}

function GKpick(R, w) { let t = 0; for (let c in w) t += w[c]; let x = R() * t; for (let c in w) if ((x -= w[c]) < 0) return c; return "s" }

// route letters: s step, c crumble, m move, l lift, r rotor, j spring + the new ones in GKU
function GKwc(i) {
  let S = GKspec(i), R = GKrng(i * 7919 + 13), nw = S.types.filter(c => GKU[c] === i);
  if (i < 12) {
    let p = Math.min(.6, .2 + .04 * i);
    let L = Wc[i].map(w => [...w].map(ch => ch === "s" && S.types.length && R() < p ? (nw.length && R() < .6 ? nw[0] : S.types[Math.floor(R() * S.types.length)]) : ch));
    // a level that brings in a new stone shows it at least three times
    for (let n = 0, k = 0; nw.length && L.flat().filter(c => c === nw[0]).length < 3 && n < 40; n++, k += 3) {
      let w = L[k % 2], x = Math.floor(k / 2) % w.length;
      "cmls".includes(w[x]) && (w[x] = nw[0])
    }
    return L.map(w => w.join(""))
  }
  let d = i - 12, len = Math.min(20, 11 + Math.floor(d * .6)),
    w = { s: Math.max(.5, 3.5 - d * .2), c: Math.min(5, 2 + d * .1), m: Math.min(4, 1.5 + d * .06), l: Math.min(4, 1.5 + d * .06), r: Math.min(3.5, 1 + d * .08), j: 1 };
  for (let c of S.types) w[c] = Math.min(4, 1.4 + d * .05) + (GKU[c] === i ? 3 : 0);
  let f = n => { let o = "", p = ""; for (let k = 0; k < n; k++) { let ch = GKpick(R, w); if (ch === p && "rjbp".includes(ch)) ch = "c"; o += ch, p = ch } return o };
  return [f(len), f(len + 1)]
}

function GKmat(c, o) {
  let m = new Ht({ color: new Ie(c[0], c[1], c[2]), transparent: !0, opacity: o, depthWrite: o >= 1 });
  return GKmats.push(m), m
}
function GKdisc(a, c, o) {
  let m = Qe(a.p, new Dn(a.r * .9, 32), GKmat(c, o), 0, .016, 0);
  return m.rotation.x = -ct / 2, m.castShadow = !1, m
}
// marks for the new platform types
function GKdeco(a) {
  let t = a.type, c = GKcol[t];
  if (!c) return;
  a.z0 = a.z, a.ph = a.id * .37;
  a.ring = Fn(a.p, GKmat(c, 1), a.r * .99, .02, .075), a.ring.castShadow = !1;
  if (t === "ice") GKdisc(a, [1.3, 1.9, 2.4], .5);
  if (t === "pulse") a.disc = GKdisc(a, c, 0);
  if (t === "bounce") for (let h = 1; h <= 3; h++) Fn(a.p, a.ring.material, .27 * h, .03, .05).castShadow = !1;
}

// puzzles: the game's own (Sd), memory, and mirror / timed wrappers
function GKpuz(i) {
  let S = GKspec(i), P = S.P, b;
  if (P.memory && i) {
    let R = GKrng(i * 31337 + 5), L = P.memory, q = [], p = 0, rv = -1, rt = 0, shown = !1, step = Math.max(.42, .85 - .012 * S.d), tone = [440, 554, 659, 830];
    for (let k = 0; k < L; k++) { let x; do x = Math.floor(R() * 4); while (k && x === q[k - 1]); q.push(x) }
    let m = {
      order: [0, 1, 2, 3], seq: !1,
      hint: () => p >= L ? -1 : q[p],
      restore(l) { Number.isInteger(l) && l >= 0 && l <= L && (p = l) },
      get mask() { return p },
      active: l => rv >= 0 && q[rv] === l,
      done: () => p >= L,
      press(l) { if (p >= L || rv >= 0) return !1; if (l === q[p]) return p++, !0; return p = 0, !1 },
      reveal() { shown = !0, rv = 0, rt = 0, p = 0, hn(tone[q[0]], .4), Ld() },
      tick(dt) {
        if (!shown && ot === rr) m.reveal();
        if (rv >= 0 && (rt += dt) > step) { rt = 0, rv++; rv >= L ? rv = -1 : hn(tone[q[rv]], .4); Ld() }
      },
      row: () => q.map((x, k) => '<span class="' + (k === rv ? "on" : "") + '">' + (rv >= 0 ? (k === rv ? ji[x] : "\xB7") : k < p ? ji[x] : "\xB7") + "</span>").join(""),
      fmsg: () => (Ld(), rv >= 0 ? "\xD6nce sırayı izle" : "Yanlış! Sıra baştan. ? ile tekrar izle"),
      smsg: () => p + " / " + L
    };
    b = m
  } else b = Sd(i);
  if (P.mirror && i && !P.memory) {
    let B = b, M = [1, 0, 3, 2];
    b = {
      order: B.order, seq: B.seq,
      hint: () => { let h = B.hint(); return h < 0 ? h : M[h] },
      restore: l => B.restore(l), get mask() { return B.mask },
      active: l => B.active(l), done: () => B.done(), press: l => B.press(M[l])
    }
  }
  if (P.timed) {
    let B = b, T = S.T, init = B.mask, left = -1;
    b = {
      order: B.order, seq: B.seq, hint: () => B.hint(),
      restore: l => B.restore(l), get mask() { return B.mask },
      active: l => B.active(l), done: () => B.done(),
      press(l) { let r = B.press(l); return r && left < 0 && !B.done() && (left = T), r },
      reveal: B.reveal, row: B.row, fmsg: B.fmsg, smsg: B.smsg,
      tick(dt) {
        B.tick && B.tick(dt);
        if (left >= 0) {
          if (B.done()) left = -1;
          else if ((left -= dt) <= 0) left = -1, B.restore(init), hn(135), zn("S\xFCre doldu! M\xFCh\xFCrler s\xF6nd\xFC.", 2.5), Ld()
        }
      },
      get left() { return left }
    }
  }
  return b
}

function GKul(i) {
  let S = GKspec(i), P = S.P, t;
  if (P.memory && i) t = "Hafıza: m\xFCh\xFCrler sırayla parlar (" + P.memory + " adım). Aynı sırayla bas. ? ile sırayı yeniden izle.";
  else {
    t = i < 12 ? ul[i] : ul[[0, 2, 5, 3, 6][GKmd(i)]];
    if (P.mirror && i) t = "Ayna: her m\xFCh\xFCr karşısındakini değiştirir. " + t
  }
  if (P.timed) t += " İlk m\xFCh\xFCrden sonra " + Math.round(S.T) + " sn i\xE7inde bitir.";
  if (P.float) t += " M\xFCh\xFCr adaları inip \xE7ıkıyor.";
  return t
}

function GKintro(i) {
  let S = GKspec(i), a = [], m = [];
  for (let c in GKU) GKU[c] === i && a.push("YENİ: " + GKtxt[c]);
  i === 4 && a.push("YENİ BULMACA: Ayna");
  i === 6 && a.push("YENİ BULMACA: Hafıza");
  i === 9 && a.push("YENİ BULMACA: Zamanlı m\xFCh\xFCrler");
  i === 12 && a.push("YENİ: Y\xFCzen m\xFCh\xFCrler");
  i === 8 && a.push("YENİ: R\xFCzg\xE2r seni yana iter");
  i === 14 && a.push("YENİ: Sis");
  i === 17 && a.push("YENİ: Kristal kilidi, ge\xE7it i\xE7in kristal topla");
  i === 20 && a.push("YENİ: Kum saati, kayıt noktaları arası s\xFCre sınırlı");
  S.wind && m.push("R\xFCzg\xE2r " + (S.wind > 0 ? "→" : "←"));
  S.fog && m.push("Sis");
  S.lock && m.push("Kristal kilidi");
  S.ct && m.push("Kum saati");
  return a.length ? a.join("  •  ") : m.join("  •  ")
}

function GKgate() {
  let S = GKspec(Dt);
  if (!S.lock) return !0;
  let need = Math.ceil(ns * S.lock);
  if (Ci >= need) return !0;
  Ei - GKgt > 2 && (GKgt = Ei, zn("Kristal kilidi: " + Ci + " / " + need + " kristal gerekli", 2.5), hn(135));
  return !1
}

// runs every physics step, before the game's own movement
function GKtick(dt) {
  let S = GKspec(Dt), T = Ei + dt, d = S.d;
  for (let a of qt) {
    let t = a.type;
    if (t === "ghost") {
      let per = Math.max(2.5, 3.6 - .03 * d), on = per * .6, ph = (T + a.ph) % per,
        vis = ph < on && (!a.after || bt.done());
      a.ring.material.opacity = ph > on - .75 && ph < on && Math.sin(T * 30) < 0 ? .15 : 1;
      if (a.p.visible !== vis) { a.p.visible = vis; !vis && ot === a && (ot = null, Qi = 0) }
    } else if (t === "sink") {
      let c = a.y;
      a.previousY = c;
      if (a.gone > 0) { (a.gone -= dt) <= 0 && (a.y = a.base, a.p.visible = !a.after || bt.done()) }
      else {
        a.y = ot === a ? a.y - dt * (.9 + Math.min(1, .03 * d)) : Math.min(a.base, a.y + dt * 1.6);
        if (a.y < a.base - 3.5) a.gone = 2, a.p.visible = !1, ot === a && (ot = null, Qi = 0)
      }
      a.p.position.y = a.y, ot === a && (ke.y += a.y - c)
    } else if (t === "orbit" || t === "zmove") {
      let nx = a.x, nz;
      if (t === "orbit") { let th = T * Math.min(2.4, 1 + .03 * d) + a.id; nx = a.x + 1.1 * Math.cos(th), nz = a.z0 + 1.1 * Math.sin(th) }
      else nz = a.z0 + Math.sin(T * Math.min(2.2, 1 + .025 * d) + a.id) * 1.05;
      ot === a && (ke.x += nx - a.p.position.x, ke.z += nz - a.z);
      a.p.position.x = nx, a.z = a.p.position.z = nz
    } else if (t === "pulse") {
      let per = Math.max(2.3, 3.4 - .03 * d), act = Math.min(1.5, .9 + .02 * d), ph = (T + a.id * .61) % per,
        st = ph < act ? 2 : ph > per - .8 ? 1 : 0, m = a.disc.material;
      m.opacity = st === 2 ? .7 : st === 1 && Math.sin(T * 26) > 0 ? .4 : 0;
      m.color.setRGB(2.9, st === 2 ? .3 : 1.3, .2);
      if (st === 2 && ot === a) { zn("Yıldırım \xE7arptı!", 1.6); _l(!0); return }
    } else if (t === "bounce" && ot === a && tn.y <= 0) {
      tn.y = 11.2, ot = null, ts = !0, hn(620, .2), hn(930, .2, .06)
    }
  }
  if (S.P.float && ir) for (let a of ir) {
    let c = a.y;
    a.previousY = c, a.y = a.p.position.y = a.base + Math.sin(T * 1.3 + a.type * 1.6) * .85, ot === a && (ke.y += a.y - c)
  }
  if (S.wind && qc && !(ot && ["hub", "start", "gate", "camp"].includes(ot.type))) ke.x += S.wind * (.6 + .4 * Math.sin(T * .7)) * dt;
  bt.tick && bt.tick(dt);
  let txt = [];
  if (S.ct) {
    if (ot === si || (si === rr && !bt.done()) || !qc || GKct === null) {
      let j = qt.findIndex((q, k) => k > si.id && ["camp", "hub", "gate"].includes(q.type));
      GKct = ((j < 0 ? qt.length : j) - si.id) * S.pp + 4
    } else if ((GKct -= dt) <= 0) { GKct = null, zn("Kum saati bitti!", 1.8), _l(!0) }
    GKct !== null && txt.push("⏳ " + GKct.toFixed(1))
  }
  bt.left > 0 && txt.push("⌛ m\xFCh\xFCr " + bt.left.toFixed(1));
  S.lock && txt.push("◆ kilit " + Math.ceil(ns * S.lock));
  txt = txt.join("  ");
  GKel.textContent !== txt && (GKel.textContent = txt)
}
