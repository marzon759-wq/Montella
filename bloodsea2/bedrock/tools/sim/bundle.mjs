// src/main.ts
import { world as world11, system as system5 } from "./mc-server.mjs";

// src/util.ts
import { world } from "./mc-server.mjs";

// src/anims.gen.ts
var ANIMS = { "raft": [["idle", 160], ["row", 40]], "elias": [["stand", 120], ["talk", 80], ["lie", 120], ["wake", 320], ["look_around", 160], ["walk", 24], ["stagger", 36], ["kneel_reach", 120], ["pet", 48], ["hold_head", 100], ["look_up", 120], ["recoil", 32], ["sit_row", 120], ["sit", 120], ["sob", 60], ["reach_scream", 40], ["collapse", 48], ["lie_back", 120], ["sit_up_bed", 120], ["bed_talk", 80], ["cradle", 80], ["sit_throne", 120], ["fall", 24], ["jump", 32], ["float", 120]], "rescuer": [["stand", 120], ["talk", 80], ["lie", 120], ["wake", 320], ["look_around", 160], ["walk", 24], ["stagger", 36], ["kneel_reach", 120], ["pet", 48], ["hold_head", 100], ["look_up", 120], ["recoil", 32], ["sit_row", 120], ["sit", 120], ["sob", 60], ["reach_scream", 40], ["collapse", 48], ["lie_back", 120], ["sit_up_bed", 120], ["bed_talk", 80], ["cradle", 80], ["sit_throne", 120], ["fall", 24], ["jump", 32], ["float", 120]], "pip": [["stand", 120], ["walk", 18], ["run", 9], ["sit", 160], ["sleep", 120], ["groom", 80], ["stretch", 60], ["meow", 28], ["rub", 48], ["knead", 24], ["hiss", 32], ["eat", 40], ["carry", 18], ["drop", 32], ["look_up", 100], ["scared", 20], ["petted", 60], ["swipe", 36], ["struggle", 10], ["jump", 20]], "wake": [["swim", 80], ["follow", 40], ["lunge", 44], ["dive", 40]], "gatherer": [["idle", 120], ["walk", 52], ["swipe", 32], ["assemble", 80], ["roar", 48]], "caller": [["idle", 160], ["whisper", 80], ["walk", 64], ["scream", 48], ["lunge", 28], ["sink", 60], ["rise", 60]], "changer": [["disguise", 120], ["peek", 100], ["reveal", 32], ["run", 12], ["bite", 18]], "leviathan": [["idle", 140], ["rise", 100], ["roar", 80], ["bite", 52], ["sink", 100]] };

// src/util.ts
var SEA_Y = 280;
var SURFACE = SEA_Y + 10 / 16;
var TOP = 0.55;
var DRIFT_R = 420;
var EDGE_R = 1900;
var THRONE = { x: 0, z: -1450 };
var MAW = { x: 1450, z: 0 };
var LIGHTHOUSE = { x: -1450, z: 0 };
function overworld() {
  return world.getDimension("overworld");
}
function add(a, b) {
  return { x: a.x + b.x, y: a.y + b.y, z: a.z + b.z };
}
function sub(a, b) {
  return { x: a.x - b.x, y: a.y - b.y, z: a.z - b.z };
}
function len(a) {
  return Math.sqrt(a.x * a.x + a.y * a.y + a.z * a.z);
}
function dist(a, b) {
  return len(sub(a, b));
}
function flatDist(a, b) {
  return Math.hypot(a.x - b.x, a.z - b.z);
}
function lerp(a, b, k) {
  return a + (b - a) * k;
}
function lerpV(a, b, k) {
  return { x: lerp(a.x, b.x, k), y: lerp(a.y, b.y, k), z: lerp(a.z, b.z, k) };
}
function clamp(x, a, b) {
  return x < a ? a : x > b ? b : x;
}
function wrapDeg(a) {
  a = a % 360;
  if (a >= 180) a -= 360;
  if (a < -180) a += 360;
  return a;
}
function rnd(a, b) {
  return a + Math.random() * (b - a);
}
function local(o, yaw, lx, ly, lz) {
  const a = yaw * Math.PI / 180, c = Math.cos(a), s = Math.sin(a);
  return { x: o.x + lx * c - lz * s, y: o.y + ly, z: o.z + lx * s + lz * c };
}
function yawTo(a, b) {
  return Math.atan2(b.z - a.z, b.x - a.x) * 180 / Math.PI - 90;
}
function facing(yaw) {
  const a = yaw * Math.PI / 180;
  return { x: -Math.sin(a), y: 0, z: Math.cos(a) };
}
var clock = 0;
var LATER = [];
function later(ticks2, fn) {
  LATER.push({ at: clock + Math.max(1, ticks2), fn });
}
function tickClock() {
  clock++;
  for (let i = LATER.length - 1; i >= 0; i--) {
    if (LATER[i].at <= clock) {
      const f = LATER[i].fn;
      LATER.splice(i, 1);
      try {
        f();
      } catch (e) {
        console.warn("[bloodsea] later: " + e);
      }
    }
  }
}
var CACHE = /* @__PURE__ */ new Map();
function st(p) {
  let s = CACHE.get(p.id);
  if (!s) {
    const raw = p.getDynamicProperty("bloodsea:st");
    s = typeof raw === "string" ? JSON.parse(raw) : { stage: "", t: 0, x0: 0, z0: 0 };
    CACHE.set(p.id, s);
  }
  return s;
}
function save(p) {
  const s = CACHE.get(p.id);
  if (s) p.setDynamicProperty("bloodsea:st", JSON.stringify(s));
}
function forget(p) {
  CACHE.delete(p.id);
}
function active(p) {
  const s = st(p).stage;
  return s !== "" && s !== "done";
}
function once(p, flag) {
  const s = st(p);
  s.flags = s.flags || {};
  if (s.flags[flag]) return false;
  s.flags[flag] = true;
  save(p);
  return true;
}
function animIndex(kind, anim) {
  const list = ANIMS[kind];
  if (!list) return 0;
  const i = list.findIndex((a) => a[0] === anim);
  return i < 0 ? 0 : i;
}
function animLength(kind, anim) {
  const list = ANIMS[kind];
  const a = list ? list.find((x) => x[0] === anim) : void 0;
  return a ? a[1] : 20;
}
function kindOf(e) {
  return e.typeId.replace("bloodsea:", "");
}
function setAnim(e, anim) {
  if (!e || !e.isValid()) return;
  try {
    e.setProperty("bloodsea:anim", animIndex(kindOf(e), anim));
  } catch {
  }
}
function getAnim(e) {
  try {
    const i = e.getProperty("bloodsea:anim");
    const list = ANIMS[kindOf(e)];
    return list && list[i] ? list[i][0] : "";
  } catch {
    return "";
  }
}
function act(e, action2, back) {
  if (!e || !e.isValid()) return;
  const was = back ?? getAnim(e);
  setAnim(e, action2);
  later(animLength(kindOf(e), action2), () => {
    if (e.isValid() && getAnim(e) === action2) setAnim(e, was);
  });
}
function sfx(dim, sound, at, volume = 1, pitch = 1) {
  try {
    dim.playSound("bloodsea." + sound, at, { volume, pitch });
  } catch {
  }
}
function playTo(p, sound, volume = 1, pitch = 1) {
  try {
    p.playSound("bloodsea." + sound, { volume, pitch });
  } catch {
  }
}
function cmd(target, c) {
  try {
    target.runCommand(c);
    return true;
  } catch {
    return false;
  }
}
function particle(dim, id, at) {
  try {
    dim.spawnParticle(id, at);
  } catch {
  }
}
function isDay() {
  const t = world.getTimeOfDay() % 24e3;
  return t < 12600 || t > 23400;
}

// src/lines.gen.ts
var LINES = { "wake.1": ["elias", 47], "wake.2": ["elias", 57], "wake.3": ["elias", 73], "wake.4": ["elias", 62], "wake.5": ["elias", 77], "wake.6": ["elias", 112], "wake.7": ["elias", 84], "rule.1": ["elias", 54], "rule.2": ["elias", 58], "rule.3": ["elias", 94], "think.hungry": ["elias", 110], "think.crate": ["elias", 91], "think.row": ["elias", 70], "think.pet": ["elias", 58], "think.night": ["elias", 65], "think.north": ["elias", 134], "think.east": ["elias", 89], "think.west": ["elias", 91], "omen.bell": ["elias", 108], "omen.bell2": ["elias", 88], "omen.ghost": ["elias", 103], "omen.ghost2": ["elias", 118], "omen.ghost3": ["elias", 124], "omen.rain": ["elias", 127], "omen.moan": ["elias", 129], "omen.whisper": ["voice", 96], "omen.whisper2": ["elias", 94], "omen.blink": ["elias", 114], "omen.lights": ["elias", 141], "night.dusk": ["elias", 114], "night.start": ["elias", 175], "night.cold": ["elias", 127], "night.wake": ["elias", 162], "night.caller": ["elias", 166], "night.half": ["elias", 118], "night.late": ["elias", 144], "night.died": ["elias", 76], "think.alone": ["elias", 61], "gift.1": ["elias", 45], "gift.2": ["elias", 58], "gift.3": ["elias", 42], "gift.share": ["elias", 70], "gift.keep": ["elias", 76], "moon.1": ["elias", 53], "moon.2": ["elias", 74], "bump.1": ["elias", 77], "bump.look": ["elias", 65], "bump.quiet": ["elias", 99], "bump.shout": ["elias", 62], "dawn.1": ["elias", 74], "mem1.1": ["anna", 110], "mem1.2": ["elias", 84], "mem1.3": ["anna", 123], "mem1.4": ["elias", 59], "mem1.5": ["elias", 81], "eye.1": ["elias", 42], "eye.2": ["elias", 43], "eye.away": ["elias", 61], "eye.stare": ["elias", 71], "bones.1": ["elias", 46], "bones.2": ["elias", 70], "bones.3": ["elias", 66], "bones.after": ["elias", 63], "lev.1": ["elias", 36], "lev.2": ["elias", 64], "lev.look": ["elias", 59], "lev.close": ["elias", 59], "lev.scream": ["elias", 55], "mem2.1": ["man", 66], "mem2.2": ["elias", 38], "mem2.3": ["man", 58], "mem2.4": ["elias", 57], "voice.1": ["voice", 108], "voice.2": ["voice", 150], "voice.3": ["elias", 32], "voice.answer": ["elias", 53], "voice.silent": ["elias", 53], "voice.real": ["elias", 68], "taken.1": ["voice", 131], "taken.2": ["elias", 75], "taken.3": ["elias", 29], "taken.4": ["elias", 50], "taken.5": ["elias", 82], "dest.hope": ["elias", 97], "dest.accept": ["elias", 73], "dest.courage": ["elias", 87], "dest.fury": ["elias", 69], "mirage.1": ["elias", 65], "mirage.2": ["elias", 66], "mirage.3": ["elias", 66], "hosp.1": ["nurse", 59], "hosp.2": ["elias", 47], "hosp.3": ["nurse", 91], "hosp.4": ["elias", 65], "hosp.5": ["nurse", 66], "hosp.6": ["elias", 153], "hosp.7": ["elias", 72], "hosp.8": ["nurse", 40], "stomach.1": ["elias", 60], "throne.1": ["elias", 45], "throne.2": ["elias", 78], "throne.3": ["elias", 75], "throne.4": ["elias", 46], "maw.1": ["elias", 73], "rescue.1": ["rescuer", 54], "rescue.2": ["rescuer", 69], "rescue.3": ["elias", 50], "rescue.4": ["rescuer", 111], "rescue.5": ["elias", 78], "edge.1": ["elias", 53], "edge.2": ["elias", 77], "edge.3": ["elias", 39] };
var CHOICES = { "gift": ["share", "keep"], "bump": ["look", "quiet", "shout"], "eye": ["away", "stare"], "lev": ["look", "close", "scream"], "voice": ["answer", "silent", "real"], "after": ["courage", "accept", "fury", "hope"] };

// src/cutlib.ts
function v(x, y, z) {
  return [x, y, z];
}
var Cut = class {
  constructor(id) {
    this.length = 0;
    this.shots = [];
    this.lines = [];
    this.events = [];
    this.blackFrom = -1;
    this.blackTo = -1;
    this.whiteFrom = -1;
    this.cursor = 0;
    this.id = id;
  }
  shot(dur, p0, l0, p1, l1, _fov0 = 60, _fov1 = 60) {
    this.shots.push({ t0: this.cursor, t1: this.cursor + dur, p0, l0, p1, l1 });
    this.cursor += dur;
    this.length = Math.max(this.length, this.cursor);
    return this;
  }
  hold(dur, p, l) {
    return this.shot(dur, p, l, p, l);
  }
  say(t, key) {
    this.lines.push({ t, key });
    this.length = Math.max(this.length, t + (LINES[key] ? LINES[key][1] : 60));
    return this;
  }
  at(t, run2) {
    this.events.push({ t, run: run2 });
    return this;
  }
  black(from, to) {
    this.blackFrom = from;
    this.blackTo = to;
    return this;
  }
  white(from) {
    this.whiteFrom = from;
    return this;
  }
  ask(c) {
    this.choice = c;
    return this;
  }
  len(l) {
    this.length = Math.max(this.length, l);
    return this;
  }
  shotAt(t) {
    for (const s of this.shots) if (t >= s.t0 && t < s.t1) return s;
    return this.shots.length ? this.shots[this.shots.length - 1] : void 0;
  }
};
var CUTS = /* @__PURE__ */ new Map();
function cut(id) {
  const c = new Cut(id);
  CUTS.set(id, c);
  return c;
}

// src/cuts.gen.ts
function defineCuts() {
  cut("wake").at(0, (s) => {
    s.actorAt(0.8, 0.02, -0.8, 0);
    s.actor("wake");
    s.pipAt(-6, -20, 0, 0);
    s.time(1e3, 1e3, 1);
  }).shot(90, v(26, 22, 22), v(0, 0.6, 0), v(9, 5, 7), v(0, 0.6, 0), 55, 60).shot(60, v(-0.6, 0.9, 0.9), v(0.8, 0.2, 0.7), v(-0.45, 0.85, 0.8), v(0.8, 0.25, 0.7), 50, 46).shot(80, v(-1.5, 1.9, 1.4), v(0.8, 0.6, -0.2), v(-1.3, 2, 0.9), v(0.8, 0.8, -0.4)).say(100, "wake.1").shot(80, v(-0.1, 1.25, 0.9), v(0.8, 0.85, -0.7), v(0.05, 1.2, 0.8), v(0.8, 0.8, -0.7), 55, 48).say(168, "wake.2").shot(90, v(-0.4, 2.3, -3.2), v(1.5, 1.2, 6), v(0, 2.2, -3), v(2.5, 1.3, 8)).shot(70, v(7, 3, 5), v(0.8, 1.1, -0.6), v(5, 3.4, -6), v(0.8, 1.1, -0.6), 60, 62).at(388, (s) => {
    s.pipAt(-1.4, 0.02, -1.45, 60);
    s.pip("stand");
    s.pipMeow();
  }).at(392, (s) => {
    s.actorAt(0.8, 0.02, -0.8, 90);
    s.actor("look_around");
  }).shot(80, v(0.6, 0.8, 0.2), v(-1.4, 0.3, -1.45), v(0.5, 0.75, 0), v(-1.4, 0.35, -1.45), 50, 44).at(415, (s) => s.actor("kneel_reach")).say(420, "wake.3").at(450, (s) => {
    s.pipWalk(0.1, 0.02, -0.8, 90, 30);
    s.pip("walk");
  }).at(480, (s) => s.pip("rub")).shot(110, v(-1.2, 1, 0.2), v(0.4, 0.5, -0.8), v(-1, 0.95, 0), v(0.4, 0.45, -0.8)).say(485, "wake.4").at(540, (s) => {
    s.actor("pet");
    s.pip("petted");
    s.sound("pip_purr", 1, 1);
  }).say(550, "wake.5").shot(90, v(-1, 1.1, 0.4), v(0.45, 0.5, -0.8), v(-0.9, 1.05, 0.3), v(0.45, 0.5, -0.8), 48, 42).at(620, (s) => {
    s.actorAt(0.2, 0.02, 0.6, 0);
    s.actor("talk");
    s.pip("sit");
  }).shot(90, v(1, 1.9, -0.6), v(0.1, 1.45, 1.6), v(0.8, 1.85, -0.5), v(0.05, 1.4, 1.7)).say(625, "wake.6").shot(90, v(-1.7, 1.9, 4), v(0.2, 1.3, 0.6), v(-1.6, 1.8, 3.6), v(0.2, 1.3, 0.6)).say(735, "wake.7").len(830);
  cut("rule").at(0, (s) => {
    s.actorAt(0, 0.02, -0.9, 0);
    s.actor("stand");
    s.pipAt(-1, 0.02, 0.4, 90);
    s.pip("walk");
    s.pipWalk(-2, 0.02, 0.5, 90, 30);
    s.drop("minecraft:bread", -2.3, 0.1, 0.5);
  }).at(32, (s) => s.pip("swipe")).hold(70, v(0.9, 1, -0.2), v(-2.2, 0.2, 0.5)).say(30, "rule.1").at(40, (s) => {
    s.actor("recoil");
  }).at(70, (s) => {
    s.splash(-3.1, -0.3, 0.5);
    s.puff(-3.1, -0.2, 0.5, 20);
    s.sound("blood_splash", 1.2, 1.3);
  }).at(72, (s) => s.clearItems()).shot(80, v(-1, 2, -1.4), v(-3.2, -0.3, 0.6), v(-1.1, 1.8, -1.2), v(-3.2, -0.3, 0.6), 50, 40).at(90, (s) => {
    s.puff(-3.1, -0.1, 0.5, 30);
    s.pip("hiss");
  }).say(130, "rule.2").at(150, (s) => {
    s.pipWalk(-1.4, 0.02, -1.45, 180, 30);
    s.pip("walk");
  }).shot(110, v(0.6, 1.75, 0.8), v(-0.1, 1.55, -1.4), v(0.4, 1.7, 0.5), v(-0.1, 1.55, -1.4), 50, 44).at(180, (s) => {
    s.actor("talk");
    s.pip("sit");
  }).say(190, "rule.3").len(270);
  cut("gift").at(0, (s) => {
    s.actorAt(0, 0.02, -1, 0);
    s.actor("stand");
    s.pipAt(-2, 0.02, 1, -117);
    s.pip("carry");
    s.pipWalk(0.55, 0.02, -0.15, -150, 70);
  }).shot(80, v(1, 0.5, -0.2), v(-1.6, 0.3, 0.8), v(1.1, 0.55, -0.8), v(0.4, 0.3, -0.1), 55, 50).say(20, "gift.1").at(72, (s) => s.pip("drop")).at(80, (s) => s.actor("kneel_reach")).at(86, (s) => s.drop("minecraft:cod", 0.1, 0.2, -0.45)).shot(90, v(-0.9, 0.95, 0.9), v(0.1, 0.3, -0.4), v(-0.8, 0.9, 0.8), v(0.1, 0.35, -0.4), 46, 40).say(110, "gift.2").at(170, (s) => {
    s.actor("pet");
    s.pip("petted");
    s.sound("pip_purr", 1, 1);
  }).shot(100, v(-1.6, 1.4, 0.6), v(0, 0.6, -0.6), v(-1.4, 1.3, 0.4), v(0, 0.6, -0.6)).say(195, "gift.3").len(280);
  cut("moon").at(0, (s) => {
    s.time(12e3, 14200, 220);
    s.actorAt(0, 0.02, -1, 0);
    s.actor("stand");
    s.pipAt(-1.4, 0.02, -1.45, 0);
    s.pip("sit");
  }).shot(130, v(-18, 3, -14), v(0, 1, 0), v(-12, 2, -16), v(0, 2, 0), 60, 64).at(120, (s) => s.actor("look_up")).shot(110, v(0.6, 0.9, 1.2), v(-0.1, 1.9, -1), v(0.5, 0.8, 1), v(-0.1, 1.95, -1)).say(140, "moon.1").at(200, (s) => {
    s.actor("kneel_reach");
    s.pip("look_up");
  }).shot(90, v(-2.2, 0.9, 0.4), v(-0.8, 0.5, -1.2), v(-2, 0.9, 0.2), v(-0.8, 0.5, -1.2)).say(245, "moon.2").len(330);
  cut("bump").at(0, (s) => {
    s.actorAt(0, 0.02, -1, 0);
    s.actor("sit");
    s.pipAt(-1.4, 0.02, -1.45, 0);
    s.pip("sleep");
  }).hold(40, v(-2.6, 1.5, 2.4), v(0, 0.6, -0.9)).at(25, (s) => {
    s.shake(18);
    s.sound("blood_splash", 2, 0.5);
    s.splash(2.8, -0.3, 0.5);
  }).at(32, (s) => {
    s.pip("hiss");
    s.actor("recoil");
    s.sound("pip_hiss", 1.4, 1);
  }).shot(70, v(-0.5, 0.45, 0.4), v(-1.4, 0.35, -1.45), v(-0.5, 0.45, 0.2), v(-1.4, 0.35, -1.45), 48, 44).say(60, "bump.1").shot(90, v(0.6, 1.3, -1.6), v(3, -0.3, 0.2), v(1, 1.2, -1.9), v(3.4, -0.3, -1.2), 50, 50).at(120, (s) => {
    s.shake(10);
    s.sound("wake_swim", 2, 0.6);
  }).len(200);
  cut("dawn").at(0, (s) => {
    s.time(22600, 24800, 220);
    s.actorAt(0, 0.02, -0.9, 0);
    s.actor("sit");
    s.pipAt(-0.6, 0.02, -0.9, 90);
    s.pip("knead");
  }).shot(140, v(20, 4, 20), v(0, 0.5, 0), v(10, 3, 12), v(0, 0.5, 0), 60, 58).shot(110, v(0.9, 0.9, 0.3), v(-0.3, 0.6, -1.2), v(0.8, 0.85, 0.2), v(-0.3, 0.55, -1.2)).say(160, "dawn.1").len(260);
  cut("mem1").black(0, 300).at(0, (s) => {
    s.actorAt(0, 0.02, -0.9, 0);
    s.actor("sit");
    s.pipAt(-0.6, 0.02, -0.9, 90);
    s.pip("sleep");
    s.time(2e3, 2e3, 1);
  }).hold(300, v(0.8, 0.9, 0.5), v(-0.2, 0.6, -1.2)).say(20, "mem1.1").say(110, "mem1.2").say(185, "mem1.3").shot(150, v(0.9, 0.95, 0.6), v(-0.2, 0.65, -1.2), v(0.7, 0.85, 0.4), v(-0.4, 0.5, -1.2), 50, 42).say(310, "mem1.4").at(360, (s) => s.pip("petted")).say(370, "mem1.5").len(470);
  cut("eye").at(0, (s) => {
    s.actorAt(0, 0.02, -1, 0);
    s.actor("stand");
    s.pipAt(-1.4, 0.02, -1.45, 0);
    s.pip("sit");
  }).shot(90, v(0.8, 1.6, 1.4), v(0, 1.6, -1), v(0.7, 1.5, 1.2), v(0, 1.7, -1)).say(30, "eye.1").at(40, (s) => {
    s.actor("look_up");
    s.pip("look_up");
  }).at(80, (s) => s.eye(900)).shot(120, v(0, 1.6, -0.8), v(0, 60, 2), v(0, 1.6, -0.8), v(0, 60, 1), 70, 56).say(170, "eye.2").shot(90, v(-0.4, 0.4, 0.3), v(-0.2, 2, -1), v(-0.4, 0.35, 0.2), v(-0.2, 2.1, -1), 60, 60).len(300);
  cut("bones").at(0, (s) => {
    s.actorAt(-0.75, 0.02, 1.4, 0);
    s.actor("look_around");
    s.pipAt(-1.4, 0.02, -1.45, 0);
    s.pip("hiss");
  }).shot(110, v(-1.2, 2.5, -0.8), v(-1, 2, 30), v(-1.5, 2.5, -0.4), v(-4, 2, 30)).say(30, "bones.1").shot(80, v(-0.6, 1.75, 3.9), v(-0.75, 1.6, 1.4), v(-0.85, 1.7, 3.5), v(-0.75, 1.6, 1.4)).say(115, "bones.2").at(180, (s) => {
    s.spawn("gatherer", 3, -1, 24, 180);
    s.anim("gatherer", "assemble");
    s.keep("gatherer");
  }).shot(150, v(1.9, 2.2, 2.8), v(3, 3, 24), v(1.7, 2.1, 2.5), v(3, 4.5, 24), 50, 42).at(300, (s) => {
    s.anim("gatherer", "walk");
    s.act("gatherer", "roar");
    s.actor("recoil");
  }).shot(80, v(-3.4, 1.1, -2.2), v(1.5, 3, 20), v(-3.7, 1.3, -2.6), v(1.5, 3, 18)).say(320, "bones.3").len(430);
  cut("lev").at(0, (s) => {
    s.actorAt(-0.75, 0.02, 0.9, 0);
    s.actor("stand");
    s.pipAt(-1.3, 0.02, 0, 0);
    s.pip("scared");
    s.sound("lev_heartbeat", 3, 0.8);
  }).at(10, (s) => {
    s.spawn("leviathan", 0, -0.2, 34, 180);
    s.anim("leviathan", "rise");
    s.sound("lev_rise", 6, 0.8);
    s.shake(80);
  }).shot(130, v(-2.5, 1, -4), v(0, 6, 30), v(-3, 1.4, -5.5), v(0, 9, 30), 60, 70).say(140, "lev.1").at(160, (s) => {
    s.act("leviathan", "roar");
    s.sound("lev_roar", 8, 0.85);
    s.shake(60);
    s.actor("recoil");
  }).shot(100, v(-0.6, 1.75, 3.6), v(-0.75, 1.6, 0.9), v(-0.85, 1.7, 3.2), v(-0.75, 1.6, 0.9), 50, 44).at(260, (s) => {
    s.actorAt(-0.9, 0.02, 0.7, 0);
    s.actor("kneel_reach");
  }).shot(110, v(-1.5, 0.6, -0.9), v(0.5, 8, 30), v(-1.3, 0.55, -1.1), v(0.5, 9, 30), 55, 50).say(270, "lev.2").len(380);
  cut("mem2").black(0, 280).at(0, (s) => {
    s.sound("storm", 2, 1);
    s.actorAt(0, 0.02, -0.9, 0);
    s.actor("hold_head");
  }).hold(280, v(0.8, 1.7, 0.6), v(0, 1.7, -1.2)).say(20, "mem2.1").say(95, "mem2.2").at(110, (s) => s.sound("pip_scream", 1.2, 1)).say(150, "mem2.3").shot(140, v(0.9, 1.8, 0.7), v(0, 1.7, -1.2), v(0.7, 1.75, 0.5), v(0, 1.7, -1.2), 50, 44).say(290, "mem2.4").len(430);
  cut("voice").at(0, (s) => {
    s.actorAt(-0.75, 0.02, 1, 0);
    s.actor("look_around");
    s.pipAt(-1.4, 0.02, -1.45, 0);
    s.pip("look_up");
    s.spawn("caller", -9, -0.2, 30, 180);
    s.anim("caller", "whisper");
  }).shot(120, v(0.1, 1.9, -0.8), v(-9, 4, 30), v(0.1, 1.9, -0.5), v(-9, 5, 30), 60, 48).say(30, "voice.1").shot(110, v(-0.6, 1.75, 3.5), v(-0.75, 1.65, 1), v(-0.85, 1.7, 3.1), v(-0.75, 1.65, 1)).say(125, "voice.2").at(200, (s) => s.actor("stand")).shot(90, v(-2.3, 1.1, -1.4), v(-7, 4, 30), v(-2.2, 1.1, -1), v(-7, 4, 30), 45, 35).say(235, "voice.3").len(320);
  cut("taken").at(0, (s) => {
    s.actorAt(0, 0.02, -0.9, 0);
    s.actor("sit");
    s.pipAt(-1.4, 0.02, -1.45, 0);
    s.pip("sit");
    s.spawn("caller", -3.6, -7.5, 0.4, 90);
    s.anim("caller", "idle");
  }).shot(90, v(-3.5, 2, 3.5), v(-0.6, 0.5, -1.2), v(-3.2, 2.1, 3), v(-0.6, 0.5, -1.2)).say(20, "taken.1").at(80, (s) => {
    s.pip("stand");
  }).at(100, (s) => {
    s.pip("walk");
    s.pipWalk(-2.15, 0.02, 0.4, 60, 70);
  }).shot(90, v(-0.2, 0.45, -0.4), v(-1.5, 0.3, -0.8), v(-0.1, 0.45, -0.2), v(-2.1, 0.3, 0.4), 48, 44).at(150, (s) => {
    s.actor("kneel_reach");
    s.pip("look_up");
  }).say(160, "taken.2").shot(80, v(0.9, 0.7, 0.3), v(-0.3, 0.8, -1.2), v(0.85, 0.7, 0.1), v(-0.3, 0.8, -1.2), 50, 46).at(240, (s) => {
    s.moveThing("caller", -3.4, -1, 0.4, 90, 14);
    s.act("caller", "lunge");
    s.sound("caller_lunge", 3, 0.9);
    s.splash(-3, -0.2, 0.4);
  }).at(252, (s) => {
    s.pip("struggle");
    s.sound("pip_scream", 1.6, 1);
    s.pipWalk(-2.9, 1, 0.4, 90, 8);
  }).at(256, (s) => {
    s.actorWalk(-1.3, 0.02, 0, 70, 12);
    s.actor("reach_scream");
  }).say(258, "taken.3").shot(80, v(1.4, 2.6, -1.6), v(-2.5, 0.5, 0.3), v(1.2, 2.5, -1.2), v(-2.7, 0.3, 0.4), 58, 52).at(276, (s) => {
    s.pipWalk(-3.4, -3, 0.5, 90, 30);
    s.moveThing("caller", -3.6, -8, 0.4, 90, 34);
  }).at(300, (s) => {
    s.splash(-3.2, -0.2, 0.4);
    s.sound("blood_splash", 2, 0.6);
  }).at(318, (s) => {
    s.pipGone();
    s.gone("caller");
  }).shot(70, v(-4.2, 2.6, -1.6), v(-3, -0.3, 0.4), v(-4.3, 2.4, -1.4), v(-3, -0.3, 0.4), 45, 38).at(330, (s) => {
    s.actorAt(-1.3, 0.02, 0, 70);
    s.actor("sob");
  }).shot(130, v(-2.9, 0.9, 0.9), v(-1.3, 0.7, 0), v(-2.8, 0.85, 0.7), v(-1.3, 0.65, 0), 50, 42).say(380, "taken.4").shot(180, v(-0.4, 2.2, -1), v(-1.3, 0.4, 0), v(-0.5, 14, -2.5), v(-1.3, 0.4, 0), 50, 60).say(500, "taken.5").len(660);
  cut("mirage").at(0, (s) => {
    s.actorAt(-0.75, 0.02, 1.4, 0);
    s.actor("stand");
  }).shot(120, v(-1.1, 2, -0.6), v(-1.5, 6, 40), v(-1, 2, 0.2), v(-1.5, 8, 40)).say(30, "mirage.1").at(110, (s) => s.actor("talk")).shot(100, v(-0.6, 1.75, 3.9), v(-0.75, 1.6, 1.4), v(-0.85, 1.7, 3.5), v(-0.75, 1.6, 1.4)).say(120, "mirage.2").at(220, (s) => s.actor("hold_head")).shot(90, v(-0.7, 1.7, 3.2), v(-0.75, 1.65, 1.4), v(-0.75, 1.7, 2.9), v(-0.75, 1.65, 1.4), 50, 40).say(225, "mirage.3").white(250).at(290, (s) => s.actor("collapse")).len(330);
  cut("hospital").black(0, 50).at(0, (s) => {
    s.actorAt(0, 0.62, 0, 180);
    s.actor("lie_back");
    s.spawn("pip", -0.3, 0.62, -1, 0);
    s.anim("pip", "sleep");
  }).at(0, (s) => s.sound("monitor_beep", 0.8, 1)).at(25, (s) => s.sound("monitor_beep", 0.8, 1)).at(50, (s) => s.sound("monitor_beep", 0.8, 1)).at(75, (s) => s.sound("monitor_beep", 0.8, 1)).hold(130, v(0, 1.5, 0.3), v(0, 4, 0.2)).say(40, "hosp.1").at(120, (s) => s.actor("sit_up_bed")).shot(120, v(1.6, 1.7, -1.6), v(0, 1.2, 0.2), v(1.3, 1.6, -1.4), v(0, 1.4, 0.2)).say(200, "hosp.2").say(250, "hosp.3").at(330, (s) => {
    s.anim("pip", "stand");
    s.soundAt("pip_meow", -0.3, 0.8, -1, 1, 1);
  }).shot(120, v(-0.6, 1.1, -2.3), v(-0.3, 0.8, -1), v(-0.4, 1.1, -2.1), v(-0.2, 0.9, -0.6), 50, 46).say(360, "hosp.4").at(400, (s) => {
    s.moveThing("pip", -0.1, 0.65, -0.4, 180, 30);
    s.anim("pip", "walk");
  }).at(430, (s) => {
    s.anim("pip", "petted");
    s.actor("bed_talk");
    s.sound("pip_purr", 1, 1);
  }).shot(140, v(1.4, 1.5, -1.2), v(0, 1.2, 0.1), v(1.2, 1.4, -1), v(0, 1.2, 0.1)).say(440, "hosp.5").shot(180, v(0.6, 1.55, -0.9), v(0, 1.45, 0.25), v(0.45, 1.5, -0.7), v(0, 1.45, 0.25), 46, 38).say(515, "hosp.6").say(690, "hosp.7").shot(120, v(2.4, 2.2, -2.4), v(0, 1, 0), v(2.2, 2.2, -2.2), v(0, 1, 0)).say(770, "hosp.8").len(880);
  cut("stomach").at(0, (s) => {
    s.actorAt(0, 0.02, 0, 180);
    s.actor("cradle");
    s.sound("stomach", 2, 0.8);
    s.sound("lev_heartbeat", 3, 0.7);
  }).at(80, (s) => s.sound("lev_heartbeat", 3, 0.7)).at(160, (s) => s.sound("lev_heartbeat", 3, 0.7)).at(240, (s) => s.sound("lev_heartbeat", 3, 0.7)).at(320, (s) => s.sound("lev_heartbeat", 3, 0.7)).shot(140, v(0.4, 1.3, -0.9), v(0, 1, 0.1), v(0.4, 1.3, -1.2), v(0, 1, 0.1), 40, 46).say(60, "stomach.1").shot(260, v(0.6, 1.6, -1.6), v(0, 0.8, 0), v(1.5, 4.5, -6.5), v(0, 1, 0), 50, 70).len(420);
  cut("throne").at(0, (s) => {
    s.actorAt(-0.75, 0.02, 1.4, 0);
    s.actor("stand");
  }).shot(120, v(-1.1, 2, -0.6), v(-1.5, 8, 60), v(-1, 2.2, 0.2), v(-1.5, 10, 60)).say(30, "throne.1").shot(120, v(-0.6, 1.75, 3.9), v(-0.75, 1.6, 1.4), v(-0.85, 1.7, 3.5), v(-0.75, 1.6, 1.4), 50, 44).say(130, "throne.2").at(250, (s) => {
    s.spawn("gatherer", 6, -0.5, 14, 200);
    s.anim("gatherer", "idle");
    s.act("gatherer", "roar");
  }).shot(130, v(-2.2, 1.4, -1), v(4, 4, 14), v(-2, 1.6, -0.6), v(3, 5, 12)).say(255, "throne.3").at(380, (s) => {
    s.actor("kneel_reach");
    s.moveThing("gatherer", 1.5, -0.5, 4.5, 200, 120);
  }).shot(160, v(1.6, 2, 0.4), v(-0.75, 1.2, 1.4), v(4, 6, -4), v(-0.75, 1.2, 1.4), 50, 62).say(400, "throne.4").len(560);
  cut("maw").at(0, (s) => {
    s.actorAt(-0.75, 0.02, 1.4, 0);
    s.actor("stand");
    s.sound("lev_heartbeat", 4, 0.7);
  }).shot(130, v(-1.1, 2, -0.8), v(-1.5, 4, 60), v(-1, 2, 0.2), v(-1.5, 3, 60)).say(40, "maw.1").at(140, (s) => s.sound("lev_roar", 6, 0.7)).black(170, 260).hold(130, v(-0.7, 1.7, 3.6), v(-0.75, 1.6, 1.4)).len(260);
  cut("rescue").black(0, 40).at(0, (s) => {
    s.actorAt(3, -0.05, 0, 90);
    s.actor("float");
    s.spawn("rescuer", 0.6, 1, 0.2, -90);
    s.anim("rescuer", "kneel_reach");
    s.spawn("pip", -1, 1.06, 1.6, -90);
    s.anim("pip", "sit");
  }).shot(130, v(5.5, 0.4, -2), v(1.5, 1.2, 0.3), v(5, 0.5, -1.5), v(1, 1.4, 0.3), 60, 56).say(30, "rescue.1").at(120, (s) => s.actorWalk(1.6, 0.6, 0.1, 90, 40)).shot(110, v(3.4, 1, 1.4), v(1.6, 1, 0), v(3.2, 1.1, 1.2), v(1.4, 1.2, 0)).say(125, "rescue.2").at(170, (s) => {
    s.actorAt(-0.6, 1.02, 0.4, 90);
    s.actor("sit");
  }).shot(130, v(0.6, 1.9, 2.6), v(-0.6, 1.3, 0.4), v(0.4, 1.8, 2.3), v(-0.6, 1.3, 0.4)).say(250, "rescue.3").say(300, "rescue.4").at(360, (s) => {
    s.anim("pip", "walk");
    s.moveThing("pip", -0.4, 1.06, 0.5, 180, 30);
    s.soundAt("pip_meow", -1, 1.4, 1.6, 1, 1);
  }).at(395, (s) => {
    s.anim("pip", "petted");
    s.actor("cradle");
    s.sound("pip_purr", 1, 1);
  }).shot(160, v(0.5, 1.6, 1.2), v(-0.5, 1.3, 0.4), v(0.4, 1.55, 1), v(-0.5, 1.3, 0.4), 50, 42).say(470, "rescue.5").shot(160, v(1, 2, 1.6), v(-0.4, 1.2, 0.4), v(10, 8, 12), v(-0.4, 1.2, 0.4), 52, 62).len(720);
  cut("edge").at(0, (s) => {
    s.actorAt(-0.75, 0.02, 1.4, 0);
    s.actor("stand");
  }).shot(130, v(-1.1, 2.2, -0.6), v(-1.5, -6, 40), v(-1, 2.4, 0.2), v(-1.5, -10, 40)).say(30, "edge.1").shot(110, v(-0.6, 1.75, 3.9), v(-0.75, 1.6, 1.4), v(-0.85, 1.7, 3.5), v(-0.75, 1.6, 1.4), 50, 44).say(140, "edge.2").at(240, (s) => s.actor("jump")).at(268, (s) => {
    s.actor("fall");
    s.actorWalk(-0.75, -70, 12, 0, 220);
  }).shot(260, v(-1, 2.6, 0), v(-0.75, 0.5, 4), v(-0.5, -60, 9), v(-0.75, -70, 12), 55, 70).say(330, "edge.3").len(500);
}

// src/ui.ts
import { system as system3, world as world3 } from "./mc-server.mjs";
import { ActionFormData, FormCancelationReason } from "./mc-server-ui.mjs";

// src/sea.ts
import { world as world2, GameMode, ItemStack } from "./mc-server.mjs";
function hash(x, z, seed) {
  let h = Math.imul(x | 0, 668265261) ^ Math.imul(z | 0, 374761393) ^ Math.imul(seed | 0, 2654435761);
  h ^= h >>> 15;
  h = Math.imul(h, 2246822507);
  h ^= h >>> 13;
  h = Math.imul(h, 3266489909);
  h ^= h >>> 16;
  return h >>> 0;
}
function rand(x, z, seed) {
  return hash(x, z, seed) / 4294967296;
}
function smooth(t) {
  return t * t * (3 - 2 * t);
}
function value(x, z, sc, seed) {
  const fx = x / sc, fz = z / sc, ix = Math.floor(fx), iz = Math.floor(fz), tx = smooth(fx - ix), tz = smooth(fz - iz);
  const a = rand(ix, iz, seed), b = rand(ix + 1, iz, seed), c = rand(ix, iz + 1, seed), d = rand(ix + 1, iz + 1, seed);
  return (a + (b - a) * tx + (c - a) * tz + (a - b - c + d) * tx * tz) * 2 - 1;
}
function fbm(x, z, sc, seed) {
  return value(x, z, sc, seed) * 0.6 + value(x, z, sc / 2.3, seed + 7) * 0.28 + value(x, z, sc / 5.1, seed + 13) * 0.12;
}
function regionAt(x, z) {
  const r = Math.hypot(x, z);
  const wob = value(x, z, 160, 91) * 60;
  if (r < DRIFT_R + wob) return "drift";
  let ang = Math.atan2(x, -z) * 180 / Math.PI + value(x, z, 260, 92) * 12;
  if (ang < 0) ang += 360;
  if (ang >= 315 || ang < 45) return "bones";
  if (ang < 135) return "leviathan";
  if (ang < 225) return "edge";
  return "mirage";
}
var S = 4471;
var DONE = /* @__PURE__ */ new Set();
var QUEUE = [];
function fill(dim, x0, y0, z0, x1, y1, z1, block) {
  cmd(dim, `fill ${x0} ${y0} ${z0} ${x1} ${y1} ${z1} ${block}`);
}
function setB(dim, x, y, z, block) {
  cmd(dim, `setblock ${x} ${y} ${z} ${block}`);
}
function keepSea() {
  const dim = overworld();
  for (const p of world2.getAllPlayers()) {
    if (!active(p)) continue;
    const cx = Math.floor(p.location.x / 16), cz = Math.floor(p.location.z / 16);
    for (let r = 0; r <= 4; r++)
      for (let dx = -r; dx <= r; dx++)
        for (let dz = -r; dz <= r; dz++) {
          if (Math.max(Math.abs(dx), Math.abs(dz)) !== r) continue;
          const k = `${cx + dx},${cz + dz}`;
          if (DONE.has(k)) continue;
          QUEUE.push([cx + dx, cz + dz]);
          DONE.add(k);
        }
  }
  let n = 0;
  while (QUEUE.length && n < 6) {
    const [cx, cz] = QUEUE.shift();
    if (!layChunk(dim, cx, cz)) {
      DONE.delete(`${cx},${cz}`);
    }
    n++;
  }
}
function layChunk(dim, cx, cz) {
  const x0 = cx * 16, z0 = cz * 16;
  let probe;
  try {
    probe = dim.getBlock({ x: x0 + 8, y: SEA_Y, z: z0 + 8 });
  } catch {
    return false;
  }
  if (!probe) return false;
  const fresh = probe.typeId === "minecraft:air";
  const rim = (x, z) => regionAt(x, z) === "edge" && Math.hypot(x, z) > EDGE_R;
  let any = false;
  for (let x = 0; x < 16; x++) {
    let runStart = -1;
    for (let z = 0; z <= 16; z++) {
      const ok = z < 16 && !rim(x0 + x, z0 + z);
      if (ok && runStart < 0) runStart = z;
      if ((!ok || z === 16) && runStart >= 0) {
        fill(dim, x0 + x, SEA_Y, z0 + runStart, x0 + x, SEA_Y, z0 + z - 1, "bloodsea:blood");
        runStart = -1;
        any = true;
      }
    }
  }
  if (!any || !fresh) {
    if (!any) edgeRim(dim, x0, z0);
    return true;
  }
  const reg = regionAt(x0 + 8, z0 + 8);
  try {
    if (reg === "bones") bones(dim, x0, z0);
    if (reg === "leviathan") leviathan(dim, x0, z0);
    if (reg === "mirage") mirage(dim, x0, z0);
    if (reg === "edge") edgeRim(dim, x0, z0);
    if (Math.abs(x0 + 8 - THRONE.x) < 48 && Math.abs(z0 + 8 - THRONE.z) < 48) throne(dim, x0, z0);
    if (Math.abs(x0 + 8 - LIGHTHOUSE.x) < 24 && Math.abs(z0 + 8 - LIGHTHOUSE.z) < 24) lighthouse(dim, x0, z0);
  } catch (e) {
    console.warn("[bloodsea] decor: " + e);
  }
  return true;
}
function layNow(p, radius) {
  const dim = overworld();
  const cx = Math.floor(p.location.x / 16), cz = Math.floor(p.location.z / 16);
  let n = 0;
  for (let dx = -radius; dx <= radius; dx++) for (let dz = -radius; dz <= radius; dz++) {
    const k = `${cx + dx},${cz + dz}`;
    if (DONE.has(k)) {
      n++;
      continue;
    }
    if (layChunk(dim, cx + dx, cz + dz)) {
      DONE.add(k);
      n++;
    }
  }
  return n;
}
var GROUND = ["minecraft:skeleton_skull", "minecraft:bone_block", "minecraft:skeleton_skull", "minecraft:bone_block"];
function bones(dim, x0, z0) {
  for (let x = x0; x < x0 + 16; x++)
    for (let z = z0; z < z0 + 16; z++) {
      const v2 = fbm(x, z, 70, S + 10);
      if (v2 > 0.3) {
        const top = SEA_Y + Math.min(9, Math.floor((v2 - 0.3) * 40));
        fill(dim, x, SEA_Y, z, x, top, z, "bloodsea:bone_mud");
        if (rand(x, z, S + 11) < 0.16) setB(dim, x, top + 1, z, GROUND[Math.floor(rand(x, z, S + 12) * GROUND.length)]);
      } else if (rand(x, z, S + 15) < 0.012) {
        setB(dim, x, SEA_Y + 1, z, "minecraft:skeleton_skull");
      }
    }
  const cell = 56;
  for (let gx = Math.floor(x0 / cell); gx <= Math.floor((x0 + 15) / cell); gx++)
    for (let gz = Math.floor(z0 / cell); gz <= Math.floor((z0 + 15) / cell); gz++) {
      if (rand(gx, gz, S + 20) > 0.42) continue;
      const ox = gx * cell + rand(gx, gz, S + 21) * cell, oz = gz * cell + rand(gx, gz, S + 22) * cell;
      if (Math.floor(ox / 16) !== Math.floor(x0 / 16) || Math.floor(oz / 16) !== Math.floor(z0 / 16)) continue;
      if (regionAt(ox, oz) !== "bones" || Math.hypot(ox - THRONE.x, oz - THRONE.z) < 60) continue;
      if (fbm(ox, oz, 70, S + 10) > 0.22) continue;
      const k = rand(gx, gz, S + 24);
      giant(dim, k < 0.22 ? 0 : k < 0.6 ? 1 : 2, { x: ox, y: k < 0.22 ? SEA_Y + 1 : SEA_Y - 1, z: oz }, rand(gx, gz, S + 23) * 360);
    }
}
function throne(dim, x0, z0) {
  const P = SEA_Y + 17;
  for (let x = x0; x < x0 + 16; x++)
    for (let z = z0; z < z0 + 16; z++) {
      const dt = Math.hypot(x - THRONE.x, z - THRONE.z);
      if (dt >= 40) continue;
      const top = Math.floor(Math.min(P, SEA_Y + 3 + (40 - dt) * 0.42));
      fill(dim, x, SEA_Y, z, x, top, z, "bloodsea:bone_mud");
      if (dt > 5 && rand(x, z, S + 30) < 0.3) setB(dim, x, top + 1, z, rand(x, z, S + 31) < 0.5 ? "minecraft:skeleton_skull" : "minecraft:bone_block");
      const lx = x - THRONE.x, lz = z - THRONE.z;
      if (Math.abs(lx) <= 4 && Math.abs(lz) <= 4) {
        fill(dim, x, SEA_Y, z, x, P, z, "bloodsea:bone_mud");
        if (lz === -2 && Math.abs(lx) <= 2) {
          fill(dim, x, P + 1, z, x, P + (Math.abs(lx) === 2 ? 5 : 4), z, "minecraft:bone_block");
          setB(dim, x, P + 6, z, "minecraft:skeleton_skull");
        }
        if (Math.abs(lx) === 2 && lz >= -1 && lz <= 0) setB(dim, x, P + 1, z, "minecraft:bone_block");
        if (lx === 0 && lz === -1) {
          setB(dim, x, P + 1, z, "minecraft:bone_block");
          setB(dim, x, P + 2, z, "minecraft:redstone_block");
        }
      }
    }
}
function spineZ(x) {
  return 140 * Math.sin(x / 200);
}
var LEV_PARTS;
function leviathanParts() {
  if (LEV_PARTS) return LEV_PARTS;
  const out = [];
  let x = 540, along = 0, next = 0, n = 0;
  while (x < 1300) {
    const z = spineZ(x);
    if (along >= next) {
      const dz2 = 0.7 * Math.cos(x / 200);
      const yaw = -Math.atan2(1, dz2) * 180 / Math.PI;
      out.push({ kind: n === 0 ? 6 : n < 3 ? 5 : 4, at: { x, y: SEA_Y - 4, z }, yaw });
      next += 32;
      n++;
    }
    const nx = x + 0.25;
    along += Math.sqrt(0.0625 + Math.pow(spineZ(nx) - z, 2));
    x = nx;
  }
  const dz = 0.7 * Math.cos(x / 200);
  out.push({ kind: 3, at: { x: x + 10, y: SEA_Y + 5, z: spineZ(x + 10) }, yaw: -Math.atan2(1, dz) * 180 / Math.PI + 180 });
  out.push({ kind: 7, at: { x: MAW.x + 0.5, y: SEA_Y - 3, z: MAW.z + 0.5 }, yaw: 0 });
  LEV_PARTS = out;
  return out;
}
function leviathan(dim, x0, z0) {
  for (const g of leviathanParts())
    if (Math.floor(g.at.x / 16) === Math.floor(x0 / 16) && Math.floor(g.at.z / 16) === Math.floor(z0 / 16)) giant(dim, g.kind, g.at, g.yaw);
  if (Math.abs(x0 + 8 - MAW.x) < 16 && Math.abs(z0 + 8 - MAW.z) < 16) {
    for (let x = x0; x < x0 + 16; x++) for (let z = z0; z < z0 + 16; z++)
      if (Math.hypot(x - MAW.x, z - MAW.z) < 5) setB(dim, x, SEA_Y, z, "minecraft:black_concrete");
  }
}
function giant(dim, kind, at, yaw) {
  try {
    const e = dim.spawnEntity("bloodsea:giant", at);
    e.setProperty("bloodsea:kind", kind);
    e.setRotation({ x: 0, y: yaw });
  } catch (e) {
    console.warn("[bloodsea] giant: " + e);
  }
}
function mirage(dim, x0, z0) {
  const cell = 64;
  for (let cx = Math.floor(x0 / cell) - 1; cx <= Math.floor((x0 + 15) / cell) + 1; cx++)
    for (let cz = Math.floor(z0 / cell) - 1; cz <= Math.floor((z0 + 15) / cell) + 1; cz++) {
      if (rand(cx, cz, S + 50) > 0.55) continue;
      const ox = cx * cell + 12 + rand(cx, cz, S + 51) * (cell - 24), oz = cz * cell + 12 + rand(cx, cz, S + 52) * (cell - 24);
      if (regionAt(ox, oz) !== "mirage") continue;
      const R = 7 + rand(cx, cz, S + 53) * 9;
      for (let x = x0; x < x0 + 16; x++) for (let z = z0; z < z0 + 16; z++) {
        const d = Math.hypot(x - ox, z - oz) + value(x, z, 6, S + 54) * 1.5;
        if (d > R) continue;
        const top = SEA_Y + 1 + Math.floor((R - d) * 0.3);
        fill(dim, x, SEA_Y, z, x, top, z, "minecraft:sand");
        if (R - d > 2.5) setB(dim, x, top, z, "minecraft:grass_block");
        if (Math.hypot(x - ox, z - oz) < 0.75 && R > 9) {
          fill(dim, x, top + 1, z, x, top + 6, z, "minecraft:oak_log");
          fill(dim, x - 2, top + 5, z - 2, x + 2, top + 7, z + 2, "minecraft:oak_leaves keep");
        }
      }
    }
}
function lighthouse(dim, x0, z0) {
  const L = LIGHTHOUSE, base = SEA_Y + 3;
  for (let x = x0; x < x0 + 16; x++) for (let z = z0; z < z0 + 16; z++) {
    const dl = Math.hypot(x - L.x, z - L.z);
    if (dl >= 18) continue;
    const top = SEA_Y + 1 + Math.floor(Math.max(0, (18 - dl) * 0.12));
    fill(dim, x, SEA_Y, z, x, top, z, "minecraft:sand");
    if (dl < 15) setB(dim, x, top, z, "minecraft:grass_block");
    if (dl <= 4.4) fill(dim, x, top, z, x, base - 1, z, "minecraft:stone_bricks");
    if (dl <= 3.4) {
      if (dl >= 2.4) fill(dim, x, base, z, x, base + 30, z, "minecraft:white_concrete");
      setB(dim, x, base + 31, z, "minecraft:white_concrete");
      if (dl >= 1.5) fill(dim, x, base + 32, z, x, base + 33, z, "minecraft:glass");
      else fill(dim, x, base + 32, z, x, base + 33, z, "bloodsea:lighthouse_lamp");
      setB(dim, x, base + 34, z, "minecraft:red_concrete");
    }
  }
}
function edgeRim(dim, x0, z0) {
  for (let x = x0; x < x0 + 16; x++) for (let z = z0; z < z0 + 16; z++) {
    const r = Math.hypot(x, z);
    if (regionAt(x, z) !== "edge" || r < EDGE_R - 1.5 || r > EDGE_R + 0.5) continue;
    setB(dim, x, SEA_Y - 1, z, "bloodsea:edge_stone");
    if (rand(x, z, S + 70) < 0.05) fill(dim, x, SEA_Y + 1, z, x, SEA_Y + 2 + Math.floor(rand(x, z, S + 71) * 6), z, "bloodsea:edge_stone");
  }
}
function raftOf(p) {
  const ride = p.getComponent("minecraft:riding");
  if (ride && ride.entityRidingOn && ride.entityRidingOn.typeId === "bloodsea:raft") return ride.entityRidingOn;
  const id = p.getDynamicProperty("bloodsea:raft");
  if (typeof id === "string") {
    const e = world2.getEntity(id);
    if (e && e.isValid()) return e;
  }
  const near = p.dimension.getEntities({ type: "bloodsea:raft", location: p.location, maxDistance: 64, closest: 1, excludeTags: ["bloodsea_ghost"] });
  if (near.length) {
    p.setDynamicProperty("bloodsea:raft", near[0].id);
    return near[0];
  }
  return void 0;
}
function ensureRaft(p) {
  const r = raftOf(p);
  if (r) return r;
  const s = st(p);
  const at = { x: s.raft_x ?? 0.5, y: SURFACE, z: s.raft_z ?? 0.5 };
  try {
    const e = p.dimension.spawnEntity("bloodsea:raft", at);
    e.setRotation({ x: 0, y: s.raft_yaw ?? 0 });
    p.setDynamicProperty("bloodsea:raft", e.id);
    return e;
  } catch {
    return void 0;
  }
}
function raftLocal(r, lx, ly, lz) {
  return local(r.location, r.getRotation().y, lx, ly, lz);
}
function rememberRaft(p, r) {
  const s = st(p);
  s.raft_x = r.location.x;
  s.raft_z = r.location.z;
  s.raft_yaw = r.getRotation().y;
}
function aboard(p, r) {
  const st0 = raftLocal(r, 0, TOP + 0.05, -1.2);
  try {
    p.teleport(st0, { rotation: { x: 0, y: r.getRotation().y } });
  } catch {
  }
  later(2, () => {
    try {
      r.getComponent("minecraft:rideable")?.addRider(p);
    } catch {
    }
  });
}
function deckSupport(p) {
  if (p.getComponent("minecraft:riding")) return false;
  const r = raftOf(p);
  if (!r) return false;
  const a = r.getRotation().y * Math.PI / 180;
  const dx = p.location.x - r.location.x, dz = p.location.z - r.location.z;
  const lx = dx * Math.cos(a) + dz * Math.sin(a), lz = -dx * Math.sin(a) + dz * Math.cos(a);
  if (Math.abs(lx) > 2.35 || Math.abs(lz) > 2.35) return false;
  const deck = r.location.y + TOP;
  if (p.location.y < deck - 0.02 && p.location.y > deck - 2) {
    try {
      p.teleport({ x: p.location.x, y: deck + 0.01, z: p.location.z }, { keepVelocity: false });
    } catch {
    }
  }
  return p.location.y > deck - 2;
}
var IN_BLOOD = /* @__PURE__ */ new Map();
function bloodTick(p, inCut2) {
  if (inCut2 || !active(p) || deckSupport(p)) {
    IN_BLOOD.delete(p.id);
    return;
  }
  const gm = p.getGameMode();
  if (gm === GameMode.creative || gm === GameMode.spectator) return;
  const riding = !!p.getComponent("minecraft:riding");
  const loc = p.location;
  let touching = false;
  if (!riding) {
    if (loc.y < SEA_Y - 0.5) touching = true;
    else if (loc.y < SEA_Y + 1) {
      try {
        const b = p.dimension.getBlock({ x: Math.floor(loc.x), y: SEA_Y, z: Math.floor(loc.z) });
        touching = !!b && b.typeId === "bloodsea:blood";
      } catch {
      }
    }
  }
  if (!touching) {
    IN_BLOOD.delete(p.id);
    return;
  }
  const n = (IN_BLOOD.get(p.id) ?? 0) + 1;
  IN_BLOOD.set(p.id, n);
  if (n === 1) {
    sfx(p.dimension, "blood_splash", loc, 1.5, 0.8);
    try {
      p.addEffect("nausea", 100, { amplifier: 1, showParticles: false });
      p.addEffect("wither", 40, { amplifier: 3, showParticles: false });
    } catch {
    }
  }
  if (n % 3 === 0) particle(p.dimension, "minecraft:redstone_ore_dust_particle", { x: loc.x, y: loc.y + 0.5, z: loc.z });
  if (n >= 14) {
    IN_BLOOD.delete(p.id);
    try {
      p.kill();
    } catch {
    }
  }
}
function keepCrates(p, want) {
  const dim = p.dimension;
  const near = dim.getEntities({ type: "bloodsea:crate", location: p.location, maxDistance: 90 });
  for (const c of near) if (flatDist(c.location, p.location) > 85) c.remove();
  if (near.length >= want || Math.random() > 0.34) return;
  const r = raftOf(p);
  const yaw = r ? r.getRotation().y : p.getRotation().y;
  const a = yaw * Math.PI / 180;
  const f = { x: -Math.sin(a), z: Math.cos(a) }, side = { x: -f.z, z: f.x };
  const d = rnd(22, 46), sd = rnd(-15, 15);
  const at = { x: p.location.x + f.x * d + side.x * sd, y: SURFACE - 0.1, z: p.location.z + f.z * d + side.z * sd };
  try {
    dim.spawnEntity("bloodsea:crate", at);
  } catch {
  }
}
var LOOT = [
  [["minecraft:bread", 3]],
  [["minecraft:cooked_cod", 2], ["minecraft:bread", 1]],
  [["minecraft:apple", 3]],
  [["minecraft:dried_kelp", 6], ["minecraft:bread", 1]],
  [["minecraft:baked_potato", 3]]
];
function haul(p, crate, onCrate2) {
  if (!crate.isValid()) return;
  const inv = p.getComponent("minecraft:inventory");
  for (const [id, n] of LOOT[Math.floor(Math.random() * LOOT.length)]) {
    const it = new ItemStack(id, n);
    const left = inv?.container?.addItem(it);
    if (left) p.dimension.spawnItem(left, p.location);
  }
  cmd(p.dimension, `playsound block.barrel.open @a ${crate.location.x} ${crate.location.y} ${crate.location.z} 1 0.8`);
  particle(p.dimension, "minecraft:redstone_ore_dust_particle", crate.location);
  crate.remove();
  onCrate2(p);
}
function cratesTouch(p, onCrate2) {
  const r = raftOf(p);
  if (!r) return;
  for (const c of p.dimension.getEntities({ type: "bloodsea:crate", location: r.location, maxDistance: 3.4 })) haul(p, c, onCrate2);
}

// src/ui.ts
var SPEAKER_COLOUR = { elias: "\xA76", anna: "\xA7e", voice: "\xA74", nurse: "\xA7b", rescuer: "\xA77", man: "\xA77" };
var SPEAKER_PITCH = { elias: 1, anna: 1.45, voice: 0.62, nurse: 1.3, rescuer: 0.85, man: 0.85 };
var SPEAKING = /* @__PURE__ */ new Map();
var tick = 0;
function say(p, key) {
  const L = LINES[key];
  const ticks2 = L ? L[1] : 60;
  const speaker = L ? L[0] : "elias";
  SPEAKING.set(p.id, { key, until: tick + ticks2 + 30, next: tick });
  const murmur = Math.min(ticks2, Math.max(20, ticks2 * 0.6));
  for (let i = 0; i < murmur; i += 3) {
    later(i + 1, () => {
      if (!p.isValid()) return;
      playTo(p, "talk_blip", 0.32, (SPEAKER_PITCH[speaker] ?? 1) * (0.94 + Math.random() * 0.12));
    });
  }
}
function speaking(p) {
  const l = SPEAKING.get(p.id);
  return !!l && l.until > tick;
}
function tickUi() {
  tick++;
  for (const p of world3.getAllPlayers()) {
    const l = SPEAKING.get(p.id);
    if (!l) continue;
    if (tick > l.until) {
      SPEAKING.delete(p.id);
      continue;
    }
    if (tick >= l.next) {
      l.next = tick + 20;
      const L = LINES[l.key];
      const speaker = L ? L[0] : "elias";
      try {
        p.onScreenDisplay.setActionBar({ rawtext: [
          { text: SPEAKER_COLOUR[speaker] ?? "\xA76" },
          { translate: `speaker.bloodsea.${speaker}` },
          { text: "\xA7r: \xA7f" },
          { translate: `line.bloodsea.${l.key}` }
        ] });
      } catch {
      }
    }
  }
}
function obj(p, key) {
  st(p).obj = key;
  save(p);
  showObjective(p);
}
function showObjective(p) {
  const key = st(p).obj;
  if (!key) return;
  try {
    p.onScreenDisplay.setTitle(" ", {
      subtitle: { rawtext: [{ text: "\xA7c" }, { translate: "hud.bloodsea.objective" }, { text: ": \xA7f" }, { translate: `obj.bloodsea.${key}` }] },
      fadeInDuration: 10,
      stayDuration: 90,
      fadeOutDuration: 20
    });
  } catch {
  }
}
function hint(p, msg) {
  if (speaking(p)) return;
  try {
    p.onScreenDisplay.setActionBar(msg);
  } catch {
  }
}
function ask(p, id, then) {
  const opts = CHOICES[id] ?? [];
  const f = new ActionFormData().title({ translate: "hud.bloodsea.choose" }).body({ translate: `choiceq.bloodsea.${id}` });
  for (const o of opts) f.button({ translate: `choice.bloodsea.${id}.${o}` });
  const show = (tries) => {
    f.show(p).then((r) => {
      if (r.canceled) {
        if (r.cancelationReason === FormCancelationReason.UserBusy && tries < 40) {
          system3.runTimeout(() => show(tries + 1), 10);
          return;
        }
        then(opts[0]);
        return;
      }
      then(opts[r.selection ?? 0] ?? opts[0]);
    }).catch(() => then(opts[0]));
  };
  show(0);
}
function welcome(p, then) {
  const f = new ActionFormData().title({ translate: "ui.bloodsea.welcome.title" }).body({ translate: "ui.bloodsea.welcome.body" }).button({ translate: "ui.bloodsea.welcome.start" }, "textures/items/bloodsea/sea_map");
  const show = (tries) => {
    f.show(p).then((r) => {
      if (r.canceled && r.cancelationReason === FormCancelationReason.UserBusy && tries < 60) {
        system3.runTimeout(() => show(tries + 1), 10);
        return;
      }
      then();
    }).catch(() => then());
  };
  show(0);
}
var DIRS = ["n", "ne", "e", "se", "s", "sw", "w", "nw"];
function dirKey(dx, dz) {
  const a = (Math.atan2(dx, -dz) * 180 / Math.PI + 360 + 22.5) % 360;
  return `dir.bloodsea.${DIRS[Math.floor(a / 45)]}`;
}
function showMap(p) {
  const x = p.location.x, z = p.location.z;
  const reg = regionAt(x, z);
  const s = st(p);
  let goalKey = "", gx = 0, gz = 0;
  const dest = s.dest;
  if (dest === "hope") {
    goalKey = "region.bloodsea.mirage";
    gx = LIGHTHOUSE.x;
    gz = LIGHTHOUSE.z;
  } else if (dest === "accept") {
    goalKey = "region.bloodsea.bones";
    gx = THRONE.x;
    gz = THRONE.z;
  } else if (dest === "courage") {
    goalKey = "region.bloodsea.leviathan";
    gx = MAW.x;
    gz = MAW.z;
  } else if (dest === "fury") {
    goalKey = "region.bloodsea.edge";
    gx = 0;
    gz = EDGE_R;
  } else if (s.stage.startsWith("north")) {
    goalKey = "region.bloodsea.bones";
    gx = 0;
    gz = -DRIFT_R - 120;
  } else if (s.stage.startsWith("east")) {
    goalKey = "region.bloodsea.leviathan";
    gx = DRIFT_R + 200;
    gz = 0;
  } else if (s.stage === "west" || s.stage === "fog") {
    goalKey = "region.bloodsea.mirage";
    gx = -DRIFT_R - 120;
    gz = 0;
  }
  const line = goalKey ? { rawtext: [{ translate: "ui.bloodsea.map.dir", with: { rawtext: [{ translate: goalKey }, { translate: dirKey(gx - x, gz - z) }, { text: String(Math.round(Math.hypot(gx - x, gz - z))) }] } }] } : { rawtext: [{ text: "" }] };
  const body = { rawtext: [{ translate: "ui.bloodsea.map.where", with: { rawtext: [{ translate: `region.bloodsea.${reg}` }, { text: String(Math.round(Math.hypot(x, z))) }, line] } }] };
  new ActionFormData().title({ translate: "ui.bloodsea.map.title" }).body(body).button({ translate: "ui.bloodsea.map.close" }).show(p).catch(() => {
  });
}
function endingCard(p, id, seen, then) {
  const rows = [{ text: "\xA7c\xA7l" }, { translate: `ending.bloodsea.${id}.title` }, { text: "\xA7r\n\n" }];
  for (let i = 0; i < 4; i++) rows.push({ translate: `ending.bloodsea.${id}.${i}` }, { text: "\n\n" });
  rows.push({ text: "\xA77" }, { translate: "ending.bloodsea.label", with: [String(seen), "4"] });
  rows.push({ text: "\n\n\xA77by Kyvix Photo Editor" });
  const f = new ActionFormData().title({ translate: "hud.bloodsea.ending" }).body({ rawtext: rows }).button({ translate: "ui.bloodsea.ending.close" });
  const show = (tries) => {
    f.show(p).then((r) => {
      if (r.canceled && r.cancelationReason === FormCancelationReason.UserBusy && tries < 60) {
        system3.runTimeout(() => show(tries + 1), 10);
        return;
      }
      then();
    }).catch(() => then());
  };
  show(0);
}

// src/session.ts
import { world as world7, EasingType, ItemStack as ItemStack3 } from "./mc-server.mjs";

// src/pip.ts
import { world as world4, ItemStack as ItemStack2 } from "./mc-server.mjs";
var CATS = /* @__PURE__ */ new Map();
var BLANKET = { x: -1.4, z: -1.45 };
function cat(e) {
  let c = CATS.get(e.id);
  if (!c) {
    c = {
      state: "idle",
      t: 0,
      lx: BLANKET.x,
      lz: BLANKET.z,
      yaw: 0,
      gx: BLANKET.x,
      gz: BLANKET.z,
      scripted: false,
      nextMeow: 400 + Math.random() * 900,
      nextGift: 1400 + Math.random() * 1200,
      petCool: 0
    };
    CATS.set(e.id, c);
  }
  return c;
}
function getPip(p) {
  if (st(p).pip_gone) return void 0;
  const r = raftOf(p);
  const near = p.dimension.getEntities({ type: "bloodsea:pip", location: r ? r.location : p.location, maxDistance: 48, closest: 1 });
  return near[0];
}
function makePip(p) {
  const have = getPip(p);
  if (have) return have;
  const r = raftOf(p);
  if (!r) return void 0;
  try {
    const e = p.dimension.spawnEntity("bloodsea:pip", raftLocal(r, BLANKET.x, TOP + 0.05, BLANKET.z));
    cat(e);
    return e;
  } catch {
    return void 0;
  }
}
function pipScripted(e, on) {
  const c = cat(e);
  c.scripted = on;
  if (!on) {
    const p = world4.getAllPlayers()[0];
    const r = p ? raftOf(p) : void 0;
    if (r) {
      const a = r.getRotation().y * Math.PI / 180, dx = e.location.x - r.location.x, dz = e.location.z - r.location.z;
      c.lx = clamp(dx * Math.cos(a) + dz * Math.sin(a), -1.9, 1.9);
      c.lz = clamp(-dx * Math.sin(a) + dz * Math.cos(a), -1.9, 1.9);
    }
    go(c, "idle");
  }
}
function pipMeow(e) {
  act(e, "meow");
  sfx(e.dimension, "pip_meow", e.location, 1, rnd(0.95, 1.05));
}
function pipGone(p, e) {
  CATS.delete(e.id);
  e.remove();
  st(p).pip_gone = true;
  save(p);
}
function go(c, s) {
  c.state = s;
  c.t = 0;
}
var LOOP = {
  idle: "sit",
  wander: "walk",
  sleep: "sleep",
  groom: "groom",
  stretch: "stretch",
  rub: "rub",
  petted: "petted",
  eat: "eat",
  gofish: "walk",
  fish: "swipe",
  carry: "carry",
  drop: "drop",
  hiss: "hiss",
  scared: "scared",
  ride: "sit"
};
function onPetted(e, onPet2) {
  const c = cat(e);
  if (c.scripted) return;
  const p = e.dimension.getPlayers({ location: e.location, maxDistance: 8, closest: 1 })[0];
  if (!p) return;
  const inv = p.getComponent("minecraft:inventory");
  const slot = p.selectedSlotIndex ?? p.selectedSlot ?? 0;
  const held = inv?.container?.getItem(slot);
  const food = held && /cod|salmon|fish|bread|apple|potato|kelp|beef|chicken|mutton|porkchop|rabbit|cookie|carrot|berries|melon|pie/.test(held.typeId);
  const s = st(p);
  if (food && c.state !== "eat") {
    if (held.amount > 1) {
      held.amount -= 1;
      inv.container.setItem(slot, held);
    } else inv.container.setItem(slot, void 0);
    s.bond = (s.bond ?? 0) + 2;
    save(p);
    go(c, "eat");
    sfx(e.dimension, "pip_chirp", e.location, 0.8, 1.1);
    return;
  }
  if (c.petCool > 0) return;
  s.bond = (s.bond ?? 0) + 1;
  save(p);
  c.petCool = 60;
  go(c, "petted");
  sfx(e.dimension, "pip_purr", e.location, 0.9, 1);
  onPet2(p);
}
function tickPips() {
  for (const p of world4.getAllPlayers()) {
    const e = getPip(p);
    if (!e) continue;
    const c = cat(e);
    if (c.scripted) continue;
    const r = raftOf(p);
    if (!r) continue;
    brain(p, e, c, r);
    const at = raftLocal(r, c.lx, TOP + 0.05, c.lz);
    try {
      e.teleport(at, { rotation: { x: 0, y: r.getRotation().y + c.yaw } });
    } catch {
    }
    const want = LOOP[c.state];
    if (getAnim(e) !== want && getAnim(e) !== "meow") setAnim(e, want);
  }
}
function walkTo(c, gx, gz, speed) {
  const dx = gx - c.lx, dz = gz - c.lz, d = Math.hypot(dx, dz);
  if (d < 0.05) return true;
  const s = Math.min(speed, d);
  c.lx += dx / d * s;
  c.lz += dz / d * s;
  const want = Math.atan2(dz, dx) * 180 / Math.PI - 90;
  c.yaw += clamp(wrapDeg(want - c.yaw), -12, 12);
  return d < 0.2;
}
function faceTo(c, x, z) {
  const want = Math.atan2(z - c.lz, x - c.lx) * 180 / Math.PI - 90;
  c.yaw += clamp(wrapDeg(want - c.yaw), -10, 10);
}
function brain(p, e, c, r) {
  c.t++;
  if (c.petCool > 0) c.petCool--;
  const s = st(p);
  const a = r.getRotation().y * Math.PI / 180;
  const dx = p.location.x - r.location.x, dz = p.location.z - r.location.z;
  const ox = dx * Math.cos(a) + dz * Math.sin(a), oz = -dx * Math.sin(a) + dz * Math.cos(a);
  const near = e.dimension.getEntities({ families: ["bloodsea"], location: e.location, maxDistance: 28 }).filter((x) => ["bloodsea:wake", "bloodsea:gatherer", "bloodsea:caller", "bloodsea:leviathan", "bloodsea:changer"].includes(x.typeId));
  if (near.length && c.state !== "hiss" && c.state !== "scared") {
    go(c, flatDist(near[0].location, e.location) < 12 ? "scared" : "hiss");
    sfx(e.dimension, "pip_hiss", e.location, 1.2, 1);
  }
  if (c.state === "hiss" || c.state === "scared") {
    if (near.length) {
      const ndx = near[0].location.x - r.location.x, ndz = near[0].location.z - r.location.z;
      faceTo(c, ndx * Math.cos(a) + ndz * Math.sin(a), -ndx * Math.sin(a) + ndz * Math.cos(a));
    }
    if (!near.length && c.t > 60) go(c, "idle");
    if (c.t % 40 === 0 && c.state === "hiss") sfx(e.dimension, "pip_hiss", e.location, 1, 1);
    return;
  }
  if (--c.nextMeow <= 0) {
    c.nextMeow = 400 + Math.random() * 900;
    if (c.state !== "sleep") pipMeow(e);
  }
  const rowing = !!p.getComponent("minecraft:riding");
  switch (c.state) {
    case "idle": {
      if (rowing) {
        walkTo(c, BLANKET.x, BLANKET.z, 0.05);
        if (c.t > 40) go(c, "ride");
        break;
      }
      if (c.t > 60 + Math.random() * 200) choose(p, c, ox, oz, s.bond ?? 0);
      break;
    }
    case "ride":
      if (walkTo(c, BLANKET.x, BLANKET.z, 0.05) && !rowing) go(c, "idle");
      break;
    case "wander":
      if (walkTo(c, c.gx, c.gz, 0.045) || c.t > 140) go(c, "idle");
      break;
    case "sleep":
      if (c.t > 600 && isDay()) go(c, "stretch");
      break;
    case "groom":
      if (c.t > 160) go(c, "idle");
      break;
    case "stretch":
      if (c.t > 60) go(c, "idle");
      break;
    case "rub": {
      walkTo(c, clamp(ox + 0.5, -1.9, 1.9), clamp(oz, -1.9, 1.9), 0.04);
      if (c.t % 30 === 0) sfx(e.dimension, "pip_purr", e.location, 0.6, 1);
      if (c.t > 120) go(c, "idle");
      break;
    }
    case "petted":
      faceTo(c, ox, oz);
      if (c.t > 70) go(c, Math.random() < 0.33 ? "rub" : "idle");
      break;
    case "eat":
      if (c.t > 60) go(c, "idle");
      break;
    case "gofish":
      if (walkTo(c, c.gx, c.gz, 0.05) || c.t > 140) go(c, "fish");
      break;
    case "fish": {
      if (c.t === 26) sfx(e.dimension, "pip_chirp", e.location, 0.6, 1.3);
      if (c.t > 36) {
        go(c, "carry");
        sfx(e.dimension, "blood_splash", e.location, 0.6, 1.4);
      }
      break;
    }
    case "carry":
      if (walkTo(c, clamp(ox, -1.9, 1.9), clamp(oz, -1.9, 1.9), 0.06) || c.t > 200) go(c, "drop");
      break;
    case "drop": {
      faceTo(c, ox, oz);
      if (c.t === 12) {
        try {
          e.dimension.spawnItem(new ItemStack2("minecraft:cod", 1), p.location);
        } catch {
        }
        pipMeow(e);
        if (Math.random() < 0.5) say(p, "think.pet");
      }
      if (c.t > 40) go(c, "idle");
      break;
    }
  }
}
function choose(p, c, ox, oz, bond) {
  const day = isDay();
  if (!day) {
    c.gx = BLANKET.x;
    c.gz = BLANKET.z;
    go(c, "sleep");
    c.lx = BLANKET.x;
    c.lz = BLANKET.z;
    return;
  }
  c.nextGift -= 300;
  if (c.nextGift <= 0) {
    c.nextGift = Math.max(700, 2400 - bond * 80) + Math.random() * 600;
    const side = Math.random() < 0.5 ? -1 : 1;
    c.gx = 2 * side;
    c.gz = rnd(-1.2, 1.2);
    go(c, "gofish");
    return;
  }
  const k = Math.random();
  if (k < 0.25) {
    c.gx = rnd(-1.8, 1.8);
    c.gz = rnd(-1.8, 1.8);
    go(c, "wander");
  } else if (k < 0.4) go(c, "groom");
  else if (k < 0.5) go(c, "stretch");
  else if (k < 0.62 && Math.hypot(ox - c.lx, oz - c.lz) < 4) go(c, "rub");
  else if (k < 0.75) {
    c.lx = BLANKET.x;
    c.lz = BLANKET.z;
    go(c, "sleep");
  } else go(c, "idle");
}
function callPip(p, onPet2) {
  const e = getPip(p);
  if (!e) return;
  const c = cat(e);
  if (c.scripted) return;
  pipMeow(e);
  if (flatDist(e.location, p.location) < 2.5) onPetted(e, onPet2);
  else go(c, "rub");
}

// src/watcher.ts
import { world as world5, MolangVariableMap } from "./mc-server.mjs";
var OPEN = /* @__PURE__ */ new Map();
var tick2 = 0;
function eye(p, ticks2) {
  if (ticks2 <= 0) {
    OPEN.delete(p.id);
    return;
  }
  OPEN.set(p.id, { until: tick2 + ticks2, t: 0 });
  st(p).eye_until = world5.getAbsoluteTime() + ticks2;
  save(p);
}
function eyeOpen(p) {
  return (st(p).eye_until ?? 0) > world5.getAbsoluteTime();
}
function sunDir() {
  const t = world5.getTimeOfDay() % 24e3;
  const a = (t - 6e3) / 24e3 * Math.PI * 2;
  return { x: -Math.sin(a), y: Math.cos(a), z: 0 };
}
var STARE = /* @__PURE__ */ new Map();
function tickWatcher(onAlert) {
  tick2++;
  for (const p of world5.getAllPlayers()) {
    const o = OPEN.get(p.id);
    if (o) {
      o.t++;
      const left = o.until - tick2;
      if (left < -30) {
        OPEN.delete(p.id);
        continue;
      }
      const open = Math.max(0, Math.min(1, Math.min(o.t / 40, left / 30)));
      if (tick2 % 2 === 0 && isDay()) {
        const d2 = sunDir();
        if (d2.y > -0.05) {
          const e = p.getHeadLocation();
          const D = 28;
          const vars = new MolangVariableMap();
          vars.setFloat("variable.open", open);
          vars.setFloat("variable.size", 7.2);
          try {
            p.dimension.spawnParticle("bloodsea:watcher", { x: e.x + d2.x * D, y: e.y + d2.y * D, z: e.z + d2.z * D }, vars);
          } catch {
          }
        }
      }
    }
    if (!isDay() || !eyeOpen(p)) {
      STARE.delete(p.id);
      continue;
    }
    const v2 = p.getViewDirection(), d = sunDir();
    let s = STARE.get(p.id) ?? 0;
    if (v2.x * d.x + v2.y * d.y + v2.z * d.z > 0.985) {
      s++;
      if (s === 1) sfx(p.dimension, "watcher_stare", p.location, 1.2, 1);
      if (s >= 40) {
        onAlert(p);
        try {
          p.addEffect("weakness", 200, { showParticles: false });
        } catch {
        }
        sfx(p.dimension, "heartbeat_near", p.location, 1.5, 1);
        s = -120;
      }
    } else if (s > 0) s = 0;
    else if (s < 0) s++;
    STARE.set(p.id, s);
  }
}

// src/creatures.ts
import { world as world6 } from "./mc-server.mjs";
var BRAINS = /* @__PURE__ */ new Map();
var START = { wake: "follow", gatherer: "assemble", caller: "rise", changer: "disguise", leviathan: "rise" };
var LOOP2 = {
  wake: { follow: "swim", approach: "follow", lunge: "follow", dive: "dive" },
  gatherer: { assemble: "assemble", stalk: "walk", swipe: "walk" },
  caller: { rise: "rise", listen: "idle", stalk: "walk", whisper: "whisper", lunge: "idle", sink: "sink" },
  changer: { disguise: "disguise", peek: "peek", creep: "run", bite: "peek", flee: "run" },
  leviathan: { rise: "rise", loom: "idle", roar: "idle", bite: "idle", sink: "sink" }
};
function brain2(e) {
  let b = BRAINS.get(e.id);
  if (!b) {
    const kind = e.typeId.replace("bloodsea:", "");
    b = { kind, state: START[kind] ?? "idle", t: 0, life: 0, scripted: false, mem: {} };
    BRAINS.set(e.id, b);
  }
  return b;
}
function scriptCreature(e, on) {
  if (START[e.typeId.replace("bloodsea:", "")] !== void 0) brain2(e).scripted = on;
}
function go2(b, s) {
  b.state = s;
  b.t = 0;
}
function nearest(e, r) {
  return e.dimension.getPlayers({ location: e.location, maxDistance: r, closest: 1, excludeGameModes: ["spectator"] })[0];
}
function watchedBy(p, e, cos, h = 1) {
  const eye2 = p.getHeadLocation();
  const to = { x: e.location.x - eye2.x, y: e.location.y + h - eye2.y, z: e.location.z - eye2.z };
  const l = Math.hypot(to.x, to.y, to.z);
  if (l < 1e-3) return true;
  const v2 = p.getViewDirection();
  return (to.x * v2.x + to.y * v2.y + to.z * v2.z) / l > cos;
}
function glide(e, tx, tz, speed, y) {
  const dx = tx - e.location.x, dz = tz - e.location.z, d = Math.hypot(dx, dz);
  const yaw0 = e.getRotation().y;
  let x = e.location.x, z = e.location.z, yaw = yaw0;
  if (d > 1e-3) {
    const s = Math.min(speed, d);
    x += dx / d * s;
    z += dz / d * s;
    yaw = yaw0 + clamp(wrapDeg(Math.atan2(dz, dx) * 180 / Math.PI - 90 - yaw0), -6, 6);
  }
  try {
    e.teleport({ x, y, z }, { rotation: { x: 0, y: yaw } });
  } catch {
  }
  return d;
}
function face(e, at, step) {
  const yaw0 = e.getRotation().y;
  const yaw = yaw0 + clamp(wrapDeg(Math.atan2(at.z - e.location.z, at.x - e.location.x) * 180 / Math.PI - 90 - yaw0), -step, step);
  try {
    e.setRotation({ x: 0, y: yaw });
  } catch {
  }
}
function strike(p, e, dmg, knock = 0.8) {
  try {
    p.applyDamage(dmg, { cause: "entityAttack", damagingEntity: e });
  } catch {
  }
  const dx = p.location.x - e.location.x, dz = p.location.z - e.location.z, d = Math.hypot(dx, dz) || 1;
  try {
    const ride = p.getComponent("minecraft:riding");
    if (ride?.entityRidingOn) ride.entityRidingOn.getComponent("minecraft:rideable")?.ejectRider(p);
    p.applyKnockback(dx / d, dz / d, knock, 0.45);
  } catch {
  }
}
function noise(p) {
  if (p.isSneaking) return 0.1;
  const v2 = p.getVelocity();
  const sp = Math.hypot(v2.x, v2.z);
  const rowing = !!p.getComponent("minecraft:riding");
  return clamp(0.25 + sp * 4 + (rowing ? 0.4 : 0) + (p.isJumping ? 0.4 : 0), 0, 1.2);
}
function speedOf(p) {
  const ride = p.getComponent("minecraft:riding");
  const v2 = (ride?.entityRidingOn ?? p).getVelocity();
  return Math.hypot(v2.x, v2.z);
}
function tickCreatures() {
  const dim = world6.getDimension("overworld");
  for (const e of dim.getEntities({ families: ["bloodsea"] })) {
    const kind = e.typeId.replace("bloodsea:", "");
    if (START[kind] === void 0) continue;
    const b = brain2(e);
    const loop = LOOP2[kind]?.[b.state];
    if (b.scripted) continue;
    b.t++;
    b.life++;
    try {
      think(e, b);
    } catch (err) {
      console.warn(`[bloodsea] ${kind}: ${err}`);
    }
    if (!e.isValid()) {
      BRAINS.delete(e.id);
      continue;
    }
    if (loop && getAnim(e) !== loop && !b.mem.acting) setAnim(e, loop);
    if (b.life % 40 === 0 && !nearest(e, 144)) {
      e.remove();
      BRAINS.delete(e.id);
    }
  }
}
function action(e, b, a, ticks2) {
  b.mem.acting = true;
  act(e, a);
  later(ticks2, () => {
    b.mem.acting = false;
  });
}
function think(e, b) {
  switch (b.kind) {
    case "wake":
      return wake(e, b);
    case "gatherer":
      return gatherer(e, b);
    case "caller":
      return caller(e, b);
    case "changer":
      return changer(e, b);
    case "leviathan":
      return leviathan2(e, b);
  }
}
function wake(e, b) {
  const p = nearest(e, 120);
  const y = SURFACE - 0.6;
  if (!p) return;
  if (isDay() && b.state !== "dive") go2(b, "dive");
  switch (b.state) {
    case "follow": {
      const f = facing(p.getRotation().y);
      const side = Math.sin(b.life / 70) * 5;
      const tx = p.location.x - f.x * 22 - f.z * side, tz = p.location.z - f.z * 22 + f.x * side;
      const d = Math.hypot(tx - e.location.x, tz - e.location.z);
      glide(e, tx, tz, Math.min(0.5, 0.08 + d * 0.025), y);
      b.mem.still = speedOf(p) < 0.04 ? (b.mem.still ?? 0) + 1 : Math.max(0, (b.mem.still ?? 0) - 3);
      if (b.life % 160 === 0) sfx(e.dimension, "wake_swim", e.location, 1.6, rnd(0.7, 0.9));
      if (b.mem.still > 120) {
        go2(b, "approach");
        sfx(e.dimension, "wake_surface", e.location, 2, 0.8);
      }
      break;
    }
    case "approach": {
      const dx = p.location.x - e.location.x, dz = p.location.z - e.location.z, d = Math.hypot(dx, dz) || 1;
      glide(e, p.location.x - dx / d * 7, p.location.z - dz / d * 7, 0.22, y);
      if (speedOf(p) > 0.18 && b.t > 40) {
        b.mem.still = 0;
        go2(b, "follow");
      } else if (d < 10) {
        go2(b, "lunge");
        action(e, b, "lunge", 44);
        sfx(e.dimension, "wake_lunge", e.location, 3, 0.9);
      }
      break;
    }
    case "lunge": {
      face(e, p.location, 8);
      if (b.t === 22) {
        const f = facing(e.getRotation().y);
        const head = { x: e.location.x + f.x * 7.5, y: p.location.y, z: e.location.z + f.z * 7.5 };
        if (flatDist(head, p.location) < 6) strike(p, e, 7, 0.9);
      }
      if (b.t > 44) go2(b, "dive");
      break;
    }
    case "dive":
      if (b.t > 45) e.remove();
      break;
  }
}
function gatherer(e, b) {
  const p = nearest(e, 110);
  if (!p) return;
  const y = e.location.y;
  switch (b.state) {
    case "assemble":
      face(e, p.location, 3);
      if (b.t === 2) sfx(e.dimension, "gatherer_assemble", e.location, 3, 0.9);
      if (b.t === 85) {
        go2(b, "stalk");
        action(e, b, "roar", 48);
        sfx(e.dimension, "gatherer_roar", e.location, 4, 0.8);
      }
      break;
    case "stalk": {
      if (b.mem.acting) break;
      const watched = watchedBy(p, e, 0.55, 2);
      const d = glide(e, p.location.x, p.location.z, watched ? 0.045 : 0.14, y);
      if (b.t % 26 === 0) sfx(e.dimension, "gatherer_step", e.location, 1.6, rnd(0.8, 1));
      if (Math.random() < 1 / 70) sfx(e.dimension, "gatherer_rattle", e.location, 1.4, rnd(0.8, 1.1));
      if (d < 4.4 && b.t > 20) {
        go2(b, "swipe");
        action(e, b, "swipe", 32);
        sfx(e.dimension, "gatherer_swipe", e.location, 2, 0.8);
      }
      break;
    }
    case "swipe":
      face(e, p.location, 10);
      if (b.t === 13 && flatDist(p.location, e.location) < 6) strike(p, e, 9, 1.1);
      if (b.t > 34) go2(b, "stalk");
      break;
  }
}
function caller(e, b) {
  const p = nearest(e, 120);
  if (!p) return;
  const y = e.location.y;
  const d = flatDist(p.location, e.location);
  if (d < 60 * noise(p)) {
    b.mem.heard = { x: p.location.x, z: p.location.z };
    b.mem.lastHeard = b.life;
  }
  const fresh = b.life - (b.mem.lastHeard ?? -999) < 12;
  const heard = b.mem.heard;
  switch (b.state) {
    case "rise":
      face(e, p.location, 2);
      if (b.t === 2) sfx(e.dimension, "caller_wade", e.location, 2, 0.7);
      if (b.t > 60) go2(b, "listen");
      break;
    case "listen":
      if (heard) face(e, { x: heard.x, y: 0, z: heard.z }, 3);
      if (!b.mem.screamed && d < 16 && watchedBy(p, e, 0.93, 2.4)) {
        b.mem.screamed = true;
        action(e, b, "scream", 48);
        sfx(e.dimension, "caller_scream", e.location, 4, 0.9);
        b.mem.heard = { x: p.location.x, z: p.location.z };
        b.mem.lastHeard = b.life;
      } else if (fresh && heard && Math.hypot(heard.x - e.location.x, heard.z - e.location.z) > 2) go2(b, "stalk");
      else if (b.t > (b.mem.nextWhisper ?? 200)) {
        go2(b, "whisper");
        b.mem.nextWhisper = 140 + Math.random() * 160;
      } else if (b.life - (b.mem.lastHeard ?? 0) > 900) go2(b, "sink");
      break;
    case "stalk": {
      if (!heard) {
        go2(b, "listen");
        break;
      }
      const left = glide(e, heard.x, heard.z, b.mem.screamed && b.life - b.mem.lastHeard < 200 ? 0.16 : 0.095, y);
      if (b.t % 22 === 0) sfx(e.dimension, "caller_wade", e.location, 1.2, rnd(0.8, 1));
      if (d < 3.4) go2(b, "lunge");
      else if (left < 1.2 && !fresh) go2(b, "listen");
      break;
    }
    case "whisper":
      face(e, p.location, 4);
      if (b.t === 4) {
        sfx(e.dimension, "caller_whisper", e.location, 2.5, rnd(0.92, 1.04));
        const v2 = p.getViewDirection();
        sfx(e.dimension, "caller_call", { x: p.location.x - v2.x * 2.5, y: p.location.y + 1, z: p.location.z - v2.z * 2.5 }, 0.55, rnd(0.95, 1.05));
      }
      if (fresh && b.t > 20) go2(b, "stalk");
      else if (b.t > 80) go2(b, "listen");
      break;
    case "lunge":
      face(e, p.location, 12);
      if (b.t === 1) {
        action(e, b, "lunge", 28);
        sfx(e.dimension, "caller_lunge", e.location, 3, 0.9);
      }
      if (b.t === 10 && d < 4.8) strike(p, e, 10);
      if (b.t > 30) go2(b, "listen");
      break;
    case "sink":
      if (b.t > 62) e.remove();
      break;
  }
}
function changer(e, b) {
  const p = nearest(e, 48);
  if (!p) return;
  const d = flatDist(p.location, e.location);
  const seen = d < 40 && watchedBy(p, e, 0.8, 0.5);
  b.mem.unseen = seen ? 0 : (b.mem.unseen ?? 0) + 1;
  switch (b.state) {
    case "disguise":
      if (b.mem.unseen > 30) {
        go2(b, "peek");
        sfx(e.dimension, "changer_blink", e.location, 0.6, rnd(0.9, 1.1));
      }
      break;
    case "peek":
      face(e, p.location, 8);
      if (seen) {
        if (b.t > 2 && Math.random() < 0.66 || b.t > 12) go2(b, "disguise");
      } else if (b.t > 40) go2(b, d > 2 ? "creep" : "bite");
      break;
    case "creep":
      if (seen) {
        go2(b, "disguise");
        break;
      }
      glide(e, p.location.x, p.location.z, 0.12, e.location.y);
      if (b.t % 5 === 0) sfx(e.dimension, "changer_scuttle", e.location, 0.8, rnd(0.9, 1.2));
      if (d < 1.9) go2(b, "bite");
      break;
    case "bite":
      face(e, p.location, 12);
      if (b.t === 1) action(e, b, "bite", 18);
      if (b.t === 8) {
        sfx(e.dimension, "changer_bite", e.location, 1.6, 1);
        if (d < 2.8) strike(p, e, 5, 0.4);
      }
      if (b.t > 20) {
        go2(b, "flee");
        action(e, b, "reveal", 32);
      }
      break;
    case "flee": {
      const dx = e.location.x - p.location.x, dz = e.location.z - p.location.z, l = Math.hypot(dx, dz) || 1;
      glide(e, e.location.x + dx / l * 8, e.location.z + dz / l * 8, 0.2, e.location.y);
      if (b.t % 4 === 0) sfx(e.dimension, "changer_scuttle", e.location, 1, 1.3);
      if (b.t > 60) {
        sfx(e.dimension, "changer_squelch", e.location, 1.2, 0.6);
        e.remove();
      }
      break;
    }
  }
}
function leviathan2(e, b) {
  const p = nearest(e, 260);
  if (!p) return;
  const reach = () => {
    const f = facing(e.getRotation().y);
    const dx = p.location.x - e.location.x, dz = p.location.z - e.location.z;
    return [dx * f.x + dz * f.z, Math.abs(-dx * f.z + dz * f.x)];
  };
  switch (b.state) {
    case "rise":
      face(e, p.location, 1.5);
      if (b.t === 2) sfx(e.dimension, "lev_rise", e.location, 8, 0.8);
      if (b.t > 100) go2(b, "loom");
      break;
    case "loom":
      face(e, p.location, 1.2);
      if (b.t > 30) go2(b, "roar");
      break;
    case "roar":
      face(e, p.location, 0.8);
      if (b.t === 1) {
        action(e, b, "roar", 80);
        sfx(e.dimension, "lev_roar", e.location, 10, 0.85);
      }
      if (b.t > 80) {
        const [f, s] = reach();
        go2(b, f > -2 && f < 30 && s < 11 ? "bite" : "sink");
      }
      break;
    case "bite":
      if (b.t === 1) {
        action(e, b, "bite", 52);
        sfx(e.dimension, "lev_bite", e.location, 10, 0.8);
      }
      if (b.t === 24) {
        const [f, s] = reach();
        if (f > -2 && f < 24 && s < 10) strike(p, e, 40, 1.2);
      }
      if (b.t > 54) go2(b, "sink");
      break;
    case "sink":
      if (b.t > 100) e.remove();
      break;
  }
}
function allows(p, kind, inCut2) {
  if (!active(p)) return true;
  if (inCut2) return false;
  const s = st(p).stage;
  switch (kind) {
    case "wake":
      return ["night1", "night1b", "dest", "fog"].includes(s);
    case "changer":
      return !["wake", "oar", "rowing"].includes(s);
    case "caller":
    case "gatherer":
      return s === "dest";
    default:
      return false;
  }
}
function none(p, type, r) {
  return p.dimension.getEntities({ type: `bloodsea:${type}`, location: p.location, maxDistance: r }).length === 0;
}
function spawnCreature(p, kind) {
  const f = facing(p.getRotation().y);
  const dim = p.dimension;
  let at;
  switch (kind) {
    case "wake":
      at = { x: p.location.x - f.x * 34, y: SURFACE - 0.6, z: p.location.z - f.z * 34 };
      break;
    case "gatherer":
      at = { x: p.location.x + f.x * 30 + rnd(-8, 8), y: SURFACE - 0.2, z: p.location.z + f.z * 30 + rnd(-8, 8) };
      break;
    case "caller": {
      const a = Math.random() * Math.PI * 2;
      at = { x: p.location.x + Math.cos(a) * 36, y: SURFACE - 0.3, z: p.location.z + Math.sin(a) * 36 };
      break;
    }
    case "leviathan":
      at = { x: p.location.x + f.x * 28, y: SURFACE - 1, z: p.location.z + f.z * 28 };
      break;
    default: {
      const a = Math.atan2(-f.z, -f.x) + rnd(-1, 1), rr = rnd(1, 2);
      at = { x: p.location.x + Math.cos(a) * rr, y: p.location.y, z: p.location.z + Math.sin(a) * rr };
    }
  }
  try {
    const e = dim.spawnEntity(`bloodsea:${kind}`, at);
    e.setRotation({ x: 0, y: Math.atan2(p.location.z - at.z, p.location.x - at.x) * 180 / Math.PI - 90 });
    brain2(e);
    return e;
  } catch {
    return void 0;
  }
}
function directCreatures(p, inCut2) {
  if (inCut2) return;
  const day = isDay();
  const reg = regionAt(p.location.x, p.location.z);
  const onRaft = !!p.getComponent("minecraft:riding");
  if (active(p)) {
    if (!day && onRaft && allows(p, "wake", inCut2) && none(p, "wake", 110) && Math.random() < 1 / 40) spawnCreature(p, "wake");
    if (allows(p, "changer", inCut2) && !onRaft && none(p, "changer", 40) && Math.random() < (day ? 1 / 240 : 1 / 120)) spawnCreature(p, "changer");
    if (reg === "bones" && allows(p, "gatherer", inCut2) && none(p, "gatherer", 110) && Math.random() < 1 / 60) spawnCreature(p, "gatherer");
    if (reg === "mirage" && allows(p, "caller", inCut2) && none(p, "caller", 120) && Math.random() < 1 / 60) spawnCreature(p, "caller");
    return;
  }
  if (!day && none(p, "wake", 110) && Math.random() < 1 / 25) spawnCreature(p, "wake");
  if (reg === "bones" && none(p, "gatherer", 110) && Math.random() < (day ? 1 / 45 : 1 / 25)) spawnCreature(p, "gatherer");
  if ((reg === "mirage" || !day) && none(p, "caller", 120) && Math.random() < 1 / 30) spawnCreature(p, "caller");
}
function release(p, kind) {
  for (const e of p.dimension.getEntities({ type: `bloodsea:${kind}`, location: p.location, maxDistance: 80 })) {
    const b = brain2(e);
    b.scripted = false;
    go2(b, kind === "gatherer" ? "stalk" : START[kind]);
  }
}
function anyHunting(p) {
  return p.dimension.getEntities({ families: ["bloodsea"], location: p.location, maxDistance: 30 }).some((e) => ["bloodsea:gatherer", "bloodsea:caller", "bloodsea:leviathan"].includes(e.typeId) || e.typeId === "bloodsea:wake" && flatDist(e.location, p.location) < 12);
}
function alertAll(p) {
  for (const e of p.dimension.getEntities({ families: ["bloodsea"], location: p.location, maxDistance: 120 })) {
    const kind = e.typeId.replace("bloodsea:", "");
    if (START[kind] === void 0) continue;
    const b = brain2(e);
    if (b.scripted) continue;
    b.mem.heard = { x: p.location.x, z: p.location.z };
    b.mem.lastHeard = b.life;
    if (kind === "wake" && b.state === "follow") go2(b, "approach");
    if (kind === "changer" && b.state === "disguise") go2(b, "peek");
  }
}

// src/session.ts
var TYPES = {
  pip: "bloodsea:pip",
  wake: "bloodsea:wake",
  gatherer: "bloodsea:gatherer",
  caller: "bloodsea:caller",
  leviathan: "bloodsea:leviathan",
  rescuer: "bloodsea:rescuer",
  changer: "bloodsea:changer"
};
var SESSIONS = /* @__PURE__ */ new Map();
function inCut(p) {
  return SESSIONS.has(p.id);
}
var Session = class {
  constructor(p, cut2, o, yaw, then, home) {
    this.t = 0;
    this.things = /* @__PURE__ */ new Map();
    this.keepers = /* @__PURE__ */ new Set();
    this.movers = [];
    this.ended = false;
    this.skipHeld = 0;
    this.p = p;
    this.cut = cut2;
    this.o = o;
    this.yaw = yaw;
    this.then = then;
    this.dim = p.dimension;
    this.home = home ?? p.location;
  }
  at(lx, ly, lz) {
    return local(this.o, this.yaw, lx, ly, lz);
  }
  begin() {
    const p = this.p;
    try {
      p.addEffect("invisibility", 20 * 3600, { showParticles: false });
    } catch {
    }
    try {
      p.addEffect("resistance", 20 * 3600, { amplifier: 255, showParticles: false });
    } catch {
    }
    cmd(p, "inputpermission set @s movement disabled");
    for (const el of ["crosshair", "health", "hunger", "armor", "air_bubbles", "horse_health", "status_effects", "item_text", "paperdoll", "progress_bar"])
      cmd(p, `hud @s hide ${el}`);
    this.pipE = getPip(p);
    if (this.pipE) pipScripted(this.pipE, true);
    try {
      p.camera.fade({ fadeTime: { fadeInTime: 0, holdTime: 0.3, fadeOutTime: 1 }, fadeColor: { red: 0, green: 0, blue: 0 } });
    } catch {
    }
    console.warn(`[bloodsea] cut ${this.cut.id} begins`);
  }
  tick() {
    if (this.ended) return;
    const p = this.p;
    if (!p.isValid()) {
      this.end(false);
      return;
    }
    const t = this.t;
    for (const e of this.cut.events) if (e.t === t) {
      try {
        e.run(this);
      } catch (err) {
        console.warn(`[bloodsea] event failed in ${this.cut.id} at ${t}: ${err}`);
      }
    }
    for (const l of this.cut.lines) if (l.t === t) say(p, l.key);
    for (let i = this.movers.length - 1; i >= 0; i--) if (this.step(this.movers[i])) this.movers.splice(i, 1);
    if (this.ramp) {
      const [a, b, t0, d] = this.ramp;
      const k = clamp((t - t0) / d, 0, 1);
      try {
        world7.setTimeOfDay(Math.round(a + (b - a) * k) % 24e3);
      } catch {
      }
    }
    this.camera(t);
    try {
      p.teleport(this.home);
    } catch {
    }
    if (t > 40 && p.isSneaking) {
      if (++this.skipHeld > 24) {
        this.end(true);
        return;
      }
    } else this.skipHeld = 0;
    this.t++;
    if (this.t > this.cut.length + 20) this.end(true);
  }
  camera(t) {
    const s = this.cut.shotAt(t);
    if (!s) return;
    const p = this.p;
    const toW = (v2) => this.at(v2[0], v2[1], v2[2]);
    try {
      if (t === s.t0) {
        p.camera.setCamera("minecraft:free", { location: toW(s.p0), facingLocation: toW(s.l0) });
        if (s.t0 > 0 && !(this.cut.blackFrom >= 0 && t >= this.cut.blackFrom && t < this.cut.blackTo))
          p.camera.fade({ fadeTime: { fadeInTime: 0.05, holdTime: 0.05, fadeOutTime: 0.25 }, fadeColor: { red: 0, green: 0, blue: 0 } });
      } else if (t === s.t0 + 1) {
        const moves = s.p0.some((x, i) => x !== s.p1[i]) || s.l0.some((x, i) => x !== s.l1[i]);
        if (moves) p.camera.setCamera("minecraft:free", {
          location: toW(s.p1),
          facingLocation: toW(s.l1),
          easeOptions: { easeTime: Math.max(0.05, (s.t1 - s.t0 - 1) / 20), easeType: EasingType.InOutSine }
        });
      }
      if (t === this.cut.blackFrom) {
        const hold = Math.max(0, (this.cut.blackTo - this.cut.blackFrom) / 20 - 0.3);
        p.camera.fade({ fadeTime: { fadeInTime: 0.3, holdTime: hold, fadeOutTime: 0.7 }, fadeColor: { red: 0, green: 0, blue: 0 } });
      }
      if (t === this.cut.whiteFrom) {
        const hold = Math.max(0.5, (this.cut.length - this.cut.whiteFrom) / 20 - 2.5);
        p.camera.fade({ fadeTime: { fadeInTime: 2.5, holdTime: hold, fadeOutTime: 0.6 }, fadeColor: { red: 1, green: 1, blue: 0.96 } });
      }
    } catch {
    }
  }
  end(restore) {
    if (this.ended) return;
    this.ended = true;
    SESSIONS.delete(this.p.id);
    this.cleanup(restore);
    console.warn(`[bloodsea] cut ${this.cut.id} ends`);
    try {
      this.then();
    } catch (e) {
      console.warn("[bloodsea] after cut: " + e);
    }
  }
  cleanup(restore) {
    const p = this.p;
    if (this.actorE?.isValid()) this.actorE.remove();
    for (const [k, e] of this.things) if (e.isValid() && !this.keepers.has(k)) e.remove();
    if (this.pipE?.isValid()) pipScripted(this.pipE, false);
    if (!p.isValid()) return;
    try {
      p.camera.clear();
    } catch {
    }
    try {
      p.removeEffect("invisibility");
      p.removeEffect("resistance");
    } catch {
    }
    cmd(p, "inputpermission set @s movement enabled");
    cmd(p, "hud @s reset");
    if (restore) {
      const r = raftOf(p);
      if (r && dist(r.location, p.location) < 64) {
        aboard(p, r);
        later(4, () => {
          try {
            p.camera.setCamera("minecraft:first_person");
          } catch {
          }
        });
      } else try {
        p.teleport(this.home);
      } catch {
      }
    }
  }
  // ------------------------------------------------------------------ what a scene can do (the names Cuts.java uses)
  put(e, lx, ly, lz, lyaw) {
    this.movers = this.movers.filter((m) => m.e !== e);
    try {
      e.teleport(this.at(lx, ly, lz), { rotation: { x: 0, y: this.yaw + lyaw } });
    } catch {
    }
  }
  move(e, lx, ly, lz, lyaw, ticks2) {
    this.movers = this.movers.filter((m) => m.e !== e);
    this.movers.push({ e, a: e.location, b: this.at(lx, ly, lz), ya: e.getRotation().y, yb: this.yaw + lyaw, t0: this.t, dur: Math.max(1, ticks2) });
  }
  /** walking pace: a short ease in and out and an even stride between, facing the way it goes */
  step(m) {
    if (!m.e.isValid()) return true;
    const k = clamp((this.t - m.t0) / m.dur, 0, 1);
    const r = 0.15;
    const s = k < r ? k * k / (2 * r * (1 - r)) : k > 1 - r ? 1 - (1 - k) * (1 - k) / (2 * r * (1 - r)) : (k - r / 2) / (1 - r);
    const v2 = lerpV(m.a, m.b, s);
    const dx = m.b.x - m.a.x, dz = m.b.z - m.a.z;
    let y;
    if (dx * dx + dz * dz > 0.25 && m.b.y - m.a.y > -1.5) {
      const h = Math.atan2(dz, dx) * 180 / Math.PI - 90;
      if (k < 0.15) y = m.ya + wrapDeg(h - m.ya) * (k / 0.15);
      else if (k < 0.8) y = h;
      else y = h + wrapDeg(m.yb - h) * ((k - 0.8) / 0.2);
    } else y = m.ya + wrapDeg(m.yb - m.ya) * s;
    try {
      m.e.teleport(v2, { rotation: { x: 0, y } });
    } catch {
    }
    return k >= 1;
  }
  actor(anim) {
    if (!this.actorE || !this.actorE.isValid()) {
      try {
        this.actorE = this.dim.spawnEntity("bloodsea:elias", this.at(0, 0, 0));
        this.actorE.setRotation({ x: 0, y: this.yaw });
      } catch {
        return void 0;
      }
    }
    if (anim !== void 0) setAnim(this.actorE, anim);
    return this.actorE;
  }
  actorAt(lx, ly, lz, lyaw) {
    const a = this.actor();
    if (a) this.put(a, lx, ly, lz, lyaw);
  }
  actorWalk(lx, ly, lz, lyaw, ticks2) {
    const a = this.actor();
    if (a) this.move(a, lx, ly, lz, lyaw, ticks2);
  }
  pip(anim) {
    if (this.pipE?.isValid()) setAnim(this.pipE, anim);
  }
  pipAt(lx, ly, lz, lyaw) {
    if (this.pipE?.isValid()) this.put(this.pipE, lx, ly, lz, lyaw);
  }
  pipWalk(lx, ly, lz, lyaw, ticks2) {
    if (this.pipE?.isValid()) this.move(this.pipE, lx, ly, lz, lyaw, ticks2);
  }
  pipGone() {
    if (this.pipE?.isValid()) pipGone(this.p, this.pipE);
    this.pipE = void 0;
  }
  pipMeow() {
    if (this.pipE?.isValid()) pipMeow(this.pipE);
  }
  spawn(kind, lx, ly, lz, lyaw) {
    try {
      const e = this.dim.spawnEntity(TYPES[kind] ?? "bloodsea:changer", this.at(lx, ly, lz));
      e.setRotation({ x: 0, y: this.yaw + lyaw });
      if (kind === "pip") pipScripted(e, true);
      else scriptCreature(e, true);
      this.things.set(kind, e);
      return e;
    } catch {
      return void 0;
    }
  }
  keep(kind) {
    this.keepers.add(kind);
  }
  anim(kind, a) {
    setAnim(this.things.get(kind), a);
  }
  act(kind, a) {
    act(this.things.get(kind), a);
  }
  moveThing(kind, lx, ly, lz, lyaw, ticks2) {
    const e = this.things.get(kind);
    if (e?.isValid()) this.move(e, lx, ly, lz, lyaw, ticks2);
  }
  gone(kind) {
    const e = this.things.get(kind);
    this.things.delete(kind);
    if (e?.isValid()) e.remove();
  }
  sound(name, vol, pitch) {
    sfx(this.dim, name, add(this.o, { x: 0, y: 1, z: 0 }), vol, pitch);
  }
  soundAt(name, lx, ly, lz, vol, pitch) {
    sfx(this.dim, name, this.at(lx, ly, lz), vol, pitch);
  }
  time(a, b, ticks2) {
    this.ramp = [a, b, this.t, Math.max(1, ticks2)];
  }
  eye(ticks2) {
    eye(this.p, ticks2);
  }
  shake(ticks2) {
    cmd(this.p, `camerashake add @s 0.35 ${(ticks2 / 20).toFixed(2)} positional`);
  }
  puff(lx, ly, lz, n) {
    for (let i = 0; i < Math.min(8, Math.ceil(n / 4)); i++) particle(this.dim, "minecraft:large_explosion", this.at(lx + (Math.random() - 0.5) * 0.6, ly, lz + (Math.random() - 0.5) * 0.6));
  }
  splash(lx, ly, lz) {
    for (let i = 0; i < 12; i++) particle(this.dim, "minecraft:redstone_ore_dust_particle", this.at(lx + (Math.random() - 0.5), ly + Math.random() * 0.6, lz + (Math.random() - 0.5)));
    this.soundAt("blood_splash", lx, ly, lz, 1.5, 0.9);
  }
  drop(item, lx, ly, lz) {
    try {
      this.dim.spawnItem(new ItemStack3(item, 1), this.at(lx, ly, lz));
    } catch {
    }
  }
  clearItems() {
    for (const e of this.dim.getEntities({ type: "minecraft:item", location: this.o, maxDistance: 12 })) e.remove();
  }
};
function play(p, id, then, raft) {
  const r = raft ?? raftOf(p);
  let o = p.location, yaw = p.getRotation().y;
  if (r) {
    yaw = Math.round(r.getRotation().y / 90) * 90;
    try {
      r.setRotation({ x: 0, y: yaw });
    } catch {
    }
    try {
      r.getComponent("minecraft:rideable")?.ejectRiders();
    } catch {
    }
    o = { x: r.location.x, y: r.location.y + TOP, z: r.location.z };
  }
  const home = r ? local(r.location, yaw, 0, TOP + 0.05, -1.2) : p.location;
  playAt(p, id, o, yaw, then, home);
}
function playAt(p, id, o, yaw, then, home) {
  const c = CUTS.get(id);
  if (!c) {
    then();
    return;
  }
  const old = SESSIONS.get(p.id);
  if (old) old.cleanup(false);
  const s = new Session(p, c, o, yaw, then, home);
  SESSIONS.set(p.id, s);
  s.begin();
}
function skipCut(p) {
  const s = SESSIONS.get(p.id);
  if (s && s.t > 20) s.end(true);
}
function tickSessions() {
  for (const s of [...SESSIONS.values()]) s.tick();
}

// src/music.ts
import { world as world8 } from "./mc-server.mjs";
var playing = "";
var dreadHold = 0;
function dread(ticks2) {
  dreadHold = Math.max(dreadHold, ticks2);
}
function tickMusic() {
  if (dreadHold > 0) dreadHold -= 20;
  const ps = world8.getAllPlayers().filter((p) => active(p));
  let want = "";
  if (ps.length) {
    if (ps.some((p) => eyeOpen(p) || anyHunting(p))) dreadHold = Math.max(dreadHold, 160);
    want = dreadHold > 0 ? "dread" : isDay() ? "drift" : "night";
  }
  if (want === playing) return;
  playing = want;
  try {
    if (want === "") world8.stopMusic();
    else world8.playMusic(`bloodsea.music_${want}`, { fade: 3, loop: true, volume: want === "dread" ? 0.85 : 0.7 });
  } catch (e) {
    console.warn("[bloodsea] music: " + e);
  }
}
function restartMusic() {
  playing = "";
}

// src/omens.ts
import { world as world9 } from "./mc-server.mjs";
var STATES = /* @__PURE__ */ new Map();
var CALM = /* @__PURE__ */ new Set(["rowing", "hungry", "day1", "dusk", "night1", "night1b", "north", "north2", "escape", "east0", "east", "west", "fog"]);
var AFTER_EYE = /* @__PURE__ */ new Set(["north", "north2", "escape", "east0", "east", "west", "fog"]);
function state(p) {
  let s = STATES.get(p.id);
  if (!s) {
    s = { t: 0, next: 60, recent: [], ghostT: 0, lights: [], lightsT: 0, rainT: 0 };
    STATES.set(p.id, s);
  }
  return s;
}
function around(p, d, ang) {
  return { x: p.location.x + Math.cos(ang) * d, y: SURFACE + 0.4, z: p.location.z + Math.sin(ang) * d };
}
function tickOmens(p, inCut2) {
  const s = state(p);
  tickGhost(p, s, inCut2);
  tickLights(p, s, inCut2);
  if (s.rainT > 0) s.rainT -= 20;
  if (inCut2 || !CALM.has(st(p).stage)) return;
  if (++s.t < s.next) return;
  s.t = 0;
  s.next = 70 + Math.floor(Math.random() * 90);
  const day = isDay();
  let pool = ["bell", "moan", "whisper", "rain", "ghost"];
  if (day && AFTER_EYE.has(st(p).stage)) pool.push("blink");
  if (!day) pool.push("lights", "lights");
  pool = pool.filter((o2) => !s.recent.includes(o2) && !(o2 === "ghost" && s.ghost));
  if (!pool.length) return;
  const o = pool[Math.floor(Math.random() * pool.length)];
  s.recent.push(o);
  while (s.recent.length > 3) s.recent.shift();
  run(o, p, s);
}
function forceOmen(p, o) {
  run(o, p, state(p));
}
function run(o, p, s) {
  const ang = Math.random() * Math.PI * 2;
  const dim = p.dimension;
  switch (o) {
    case "bell":
      sfx(dim, "omen_bell", around(p, 60, ang), 7, 0.92 + Math.random() * 0.1);
      later(50, () => say(p, "omen.bell"));
      later(280, () => say(p, "omen.bell2"));
      break;
    case "moan":
      sfx(dim, "omen_moan", { x: p.location.x, y: SURFACE - 8, z: p.location.z }, 5, 0.85 + Math.random() * 0.2);
      cmd(p, "camerashake add @s 0.4 3.5 positional");
      for (let i = 0; i < 8; i++) later(10 + i * 12, () => {
        for (let j = 0; j < 5; j++) {
          const a = Math.random() * Math.PI * 2, r = 3.5 + Math.random() * 5;
          particle(dim, "minecraft:redstone_ore_dust_particle", { x: p.location.x + Math.cos(a) * r, y: SURFACE + 0.4, z: p.location.z + Math.sin(a) * r });
        }
        if (i % 3 === 0) sfx(dim, "blood_splash", p.location, 0.5, 0.5);
      });
      later(110, () => say(p, "omen.moan"));
      dread(400);
      break;
    case "whisper": {
      const v2 = p.getViewDirection();
      sfx(dim, "caller_whisper", { x: p.location.x - v2.x * 2.5, y: p.location.y + 1.5, z: p.location.z - v2.z * 2.5 }, 1.4, 0.8);
      later(10, () => say(p, "omen.whisper"));
      later(110, () => say(p, "omen.whisper2"));
      break;
    }
    case "rain":
      s.rainT = 1100;
      cmd(p, "weather rain 1100");
      later(80, () => say(p, "omen.rain"));
      later(1100, () => cmd(p, "weather clear"));
      break;
    case "blink":
      eye(p, 60);
      later(150, () => say(p, "omen.blink"));
      break;
    case "lights":
      s.lights = [];
      for (let i = 0; i < 6; i++) {
        const a = ang + (i - 2.5) * 0.18 + (Math.random() - 0.5) * 0.1;
        const at = around(p, 55 + Math.random() * 20, a);
        s.lights.push({ x: at.x, y: at.y + 0.6, z: at.z });
      }
      s.lightsT = 70;
      later(40, () => say(p, "omen.lights"));
      break;
    case "ghost": {
      const at = around(p, 22, ang);
      try {
        const g = dim.spawnEntity("bloodsea:raft", { x: at.x, y: SURFACE, z: at.z });
        g.addTag("bloodsea_ghost");
        const face2 = yawTo(at, p.location);
        g.setRotation({ x: 0, y: Math.round(face2 / 90) * 90 });
        const d = dim.spawnEntity("bloodsea:elias", local(g.location, g.getRotation().y, 0, TOP + 0.02, 0.4));
        d.addTag("bloodsea_ghost");
        d.setRotation({ x: 0, y: face2 });
        setAnim(d, "stand");
        s.ghost = g;
        s.double = d;
        s.ghostT = 0;
        later(40, () => say(p, "omen.ghost"));
        later(200, () => {
          if (s.double?.isValid()) say(p, "omen.ghost2");
        });
      } catch {
      }
      break;
    }
  }
}
function tickGhost(p, s, inCut2) {
  if (!s.ghost) return;
  s.ghostT++;
  const gone = !s.ghost.isValid() || !s.double || !s.double.isValid();
  const d = gone ? 0 : flatDist(s.ghost.location, p.location);
  if (!gone) {
    try {
      s.double.setRotation({ x: 0, y: yawTo(s.double.location, p.location) });
    } catch {
    }
  }
  if (gone || d < 10 || s.ghostT > 50 || inCut2) {
    if (!gone) {
      for (let i = 0; i < 8; i++) particle(p.dimension, "minecraft:large_explosion", { x: s.ghost.location.x + (Math.random() - 0.5) * 3, y: s.ghost.location.y + 1, z: s.ghost.location.z + (Math.random() - 0.5) * 3 });
      sfx(p.dimension, "omen_bell", s.ghost.location, 3, 0.6);
      if (d < 10) later(30, () => say(p, "omen.ghost3"));
    }
    if (s.ghost?.isValid()) s.ghost.remove();
    if (s.double?.isValid()) s.double.remove();
    s.ghost = void 0;
    s.double = void 0;
  }
}
function tickLights(p, s, inCut2) {
  if (!s.lights.length) return;
  if (--s.lightsT <= 0 || inCut2) {
    s.lights = [];
    return;
  }
  const eye2 = p.getHeadLocation(), v2 = p.getViewDirection();
  s.lights = s.lights.filter((l) => {
    const dx = l.x - eye2.x, dy = l.y - eye2.y, dz = l.z - eye2.z, n = Math.hypot(dx, dy, dz);
    return (dx * v2.x + dy * v2.y + dz * v2.z) / n < 0.995;
  });
  for (const l of s.lights) for (let k = 0; k < 4; k++) later(k * 5, () => particle(p.dimension, "minecraft:basic_flame_particle", l));
}
function tickRain() {
  for (const p of world9.getAllPlayers()) {
    const s = STATES.get(p.id);
    if (!s || s.rainT <= 0) continue;
    for (let i = 0; i < 6; i++)
      particle(p.dimension, "minecraft:falling_dust_red_sand_particle", { x: p.location.x + (Math.random() - 0.5) * 20, y: p.location.y + 6 + Math.random() * 6, z: p.location.z + (Math.random() - 0.5) * 20 });
  }
}
function sweepGhosts() {
  for (const e of world9.getDimension("overworld").getEntities({ tags: ["bloodsea_ghost"] })) {
    let mine = false;
    for (const s of STATES.values()) if (s.ghost === e || s.double === e) mine = true;
    if (!mine) e.remove();
  }
}

// src/story.ts
import { world as world10, ItemStack as ItemStack4 } from "./mc-server.mjs";

// src/sets.ts
var HOSPITAL = { x: 2e4, y: 200, z: 2e4 };
var STOMACH = { x: 20060, y: 200, z: 2e4 };
var RESCUE = { x: 21e3, y: 200, z: 21e3 };
function box(d, o, x0, y0, z0, x1, y1, z1, b) {
  cmd(d, `fill ${o.x + x0} ${o.y + y0} ${o.z + z0} ${o.x + x1} ${o.y + y1} ${o.z + z1} ${b}`);
}
function set(d, o, x, y, z, b) {
  cmd(d, `setblock ${o.x + x} ${o.y + y} ${o.z + z} ${b}`);
}
function hospital(d) {
  const o = HOSPITAL;
  box(d, o, -6, -2, -6, 6, 6, 6, "stone");
  box(d, o, -5, -1, -5, 5, 5, 5, "white_concrete");
  box(d, o, -4, 0, -4, 4, 4, 4, "air");
  box(d, o, -4, -1, -4, 4, -1, 4, "smooth_stone");
  for (const [x, z] of [[-2, -2], [2, -2], [-2, 2], [2, 2], [0, 0]]) set(d, o, x, 5, z, "sea_lantern");
  for (let z = -1; z <= 1; z++) set(d, o, 0, 0, z, "smooth_quartz_slab");
  set(d, o, 0, 0, 2, "iron_bars");
  set(d, o, 0, 1, 2, "iron_bars");
  set(d, o, 1, 0, 2, "iron_bars");
  set(d, o, 1, 1, 2, "black_concrete");
  set(d, o, -1, 0, 1, "iron_bars");
  set(d, o, -1, 1, 1, "iron_bars");
  set(d, o, -1, 2, 1, "end_rod");
  box(d, o, -2, 1, 5, 2, 3, 5, "white_stained_glass");
  box(d, o, -2, 1, 6, 2, 3, 6, "sea_lantern");
  set(d, o, 3, 0, -5, "dark_oak_door");
  set(d, o, 2, 0, -1, "oak_stairs");
  set(d, o, -3, 0, 3, "oak_slab");
  set(d, o, -3, 1, 3, "flower_pot");
  return { x: o.x + 0.5, y: o.y, z: o.z + 0.5 };
}
function stomach(d) {
  const o = STOMACH;
  box(d, o, -10, -3, -11, 10, 10, 11, "bloodsea:flesh");
  for (let y = 0; y <= 8; y++) {
    const k = 1 - (y - 3) * (y - 3) / 30;
    if (k <= 0) continue;
    const rx = Math.floor(7 * Math.sqrt(k)), rz = Math.floor(8.5 * Math.sqrt(k));
    box(d, o, -rx, y, -rz, rx, y, rz, "air");
  }
  for (const [x, z] of [[-4, 3], [3, -5], [5, 4], [-3, -6], [2, 6], [-5, -1]]) set(d, o, x, 0, z, "bone_block");
  set(d, o, 4, 0, -2, "skeleton_skull");
  set(d, o, -2, 0, 5, "skeleton_skull");
  box(d, o, -6, 7, -2, -6, 7, 2, "shroomlight");
  box(d, o, 6, 6, -3, 6, 6, 3, "nether_wart_block");
  return { x: o.x + 0.5, y: o.y, z: o.z + 0.5 };
}
function rescue(d) {
  const o = RESCUE;
  box(d, o, -22, -5, -22, 22, -5, 22, "barrier");
  box(d, o, -22, -4, -22, 22, -1, 22, "water");
  box(d, o, -22, -4, -22, 22, 1, -22, "barrier");
  box(d, o, -22, -4, 22, 22, 1, 22, "barrier");
  box(d, o, -22, -4, -22, -22, 1, 22, "barrier");
  box(d, o, 22, -4, -22, 22, 1, 22, "barrier");
  box(d, o, -1, -2, -4, 1, 0, 4, "spruce_planks");
  box(d, o, -2, 0, -4, -2, 0, 4, "dark_oak_planks");
  box(d, o, 2, 0, -4, 2, 0, 4, "dark_oak_planks");
  box(d, o, -1, 1, -4, 1, 2, -3, "white_terracotta");
  set(d, o, 0, 2, -3, "glass_pane");
  box(d, o, -1, 3, -4, 1, 3, -3, "spruce_slab");
  set(d, o, -1, 1, 2, "spruce_trapdoor");
  set(d, o, 0, 1, 4, "chain");
  set(d, o, 0, 2, 4, "lantern");
  cmd(d, "weather rain 2000");
  return { x: o.x + 0.5, y: o.y, z: o.z + 0.5 };
}

// src/story.ts
var ASKING = /* @__PURE__ */ new Set();
var MOONRISE = 14200;
var FIRST_LIGHT = 22600;
var NIGHT_STEP = (FIRST_LIGHT - MOONRISE) / (6.5 * 60);
function stage(p, s) {
  const t = st(p);
  t.stage = s;
  t.t = 0;
  t.x0 = p.location.x;
  t.z0 = p.location.z;
  save(p);
  console.warn(`[bloodsea] ${p.name} -> ${s}`);
}
function score(p, k, n) {
  const s = st(p);
  s["s_" + k] = (s["s_" + k] ?? 0) + n;
  save(p);
}
function destination(p) {
  const s = st(p);
  let best = "hope", bv = s.s_hope ?? 0;
  for (const k of ["courage", "accept", "fury"]) if ((s["s_" + k] ?? 0) > bv) {
    bv = s["s_" + k];
    best = k;
  }
  return best;
}
function setTime(t) {
  try {
    world10.setTimeOfDay(Math.round(t) % 24e3);
  } catch {
  }
}
function tod() {
  return world10.getTimeOfDay() % 24e3;
}
function choose2(p, id, then) {
  ASKING.add(p.id);
  ask(p, id, (pick) => {
    ASKING.delete(p.id);
    console.warn(`[bloodsea] choice ${id} -> ${pick}`);
    then(pick);
  });
}
function busy(p) {
  return inCut(p) || ASKING.has(p.id);
}
var CONTROLS = [[0, "bloodsea:ctl_oar"], [1, "bloodsea:sea_map"], [2, "bloodsea:ctl_pip"], [8, "bloodsea:ctl_skip"]];
function giveMap(p) {
  const inv = p.getComponent("minecraft:inventory");
  const c = inv?.container;
  if (!c) return;
  for (const [slot, id] of CONTROLS) {
    let have = false;
    for (let i = 0; i < c.size; i++) if (c.getItem(i)?.typeId === id) {
      have = true;
      break;
    }
    if (have) continue;
    const it = new ItemStack4(id, 1);
    try {
      it.lockMode = "slot";
      it.keepOnDeath = true;
    } catch {
    }
    const old = c.getItem(slot);
    c.setItem(slot, it);
    if (old) c.addItem(old);
  }
}
function giveControls(p) {
  giveMap(p);
}
function onJoin(p) {
  const s = st(p);
  if (active(p)) {
    later(40, () => resume(p));
    return;
  }
  if (s.began || s.stage === "done") return;
  later(30, () => welcome(p, () => start(p)));
}
function start(p) {
  const s = st(p);
  s.began = true;
  save(p);
  for (const c of [
    "gamerule dodaylightcycle false",
    "gamerule doweathercycle false",
    "gamerule keepinventory true",
    "gamerule domobspawning false",
    "gamerule showcoordinates false",
    "weather clear"
  ]) cmd(p.dimension, c);
  setTime(1e3);
  try {
    p.addEffect("slow_falling", 400, { showParticles: false });
    p.addEffect("invisibility", 400, { showParticles: false });
    p.addEffect("resistance", 400, { amplifier: 255, showParticles: false });
  } catch {
  }
  try {
    p.teleport({ x: 0.5, y: SEA_Y + 3, z: -1 });
  } catch {
  }
  try {
    p.camera.fade({ fadeTime: { fadeInTime: 0, holdTime: 3, fadeOutTime: 1 }, fadeColor: { red: 0, green: 0, blue: 0 } });
  } catch {
  }
  const tryLay = (tries) => {
    if (!p.isValid()) return;
    try {
      p.teleport({ x: 0.5, y: SEA_Y + 3, z: -1 });
    } catch {
    }
    if (layNow(p, 2) < 25 && tries < 40) {
      later(10, () => tryLay(tries + 1));
      return;
    }
    const r = ensureRaft(p);
    if (!r) {
      later(10, () => tryLay(tries + 1));
      return;
    }
    later(10, () => {
      makePip(p);
      p.getComponent("minecraft:health");
      try {
        p.getComponent("minecraft:player.hunger")?.setCurrentValue(14);
      } catch {
      }
      stage(p, "wake");
      play(p, "wake", () => {
        giveMap(p);
        obj(p, "oar");
        stage(p, "oar");
        firstPerson(p);
      }, r);
    });
  };
  later(20, () => tryLay(0));
}
function resume(p) {
  if (!p.isValid() || inCut(p)) return;
  const r = ensureRaft(p);
  if (r) aboard(p, r);
  if (!getPip(p) && !st(p).pip_gone) makePip(p);
  firstPerson(p);
  showObjective(p);
  restartMusic();
}
function firstPerson(p) {
  try {
    p.camera.setCamera("minecraft:first_person");
  } catch {
  }
}
function onRespawn(p) {
  const s = st(p);
  if (!active(p) || s.stage === "ending") return;
  later(2, () => {
    const r = ensureRaft(p);
    if (r) aboard(p, r);
    giveMap(p);
    firstPerson(p);
    if (s.stage.startsWith("night")) later(40, () => say(p, "night.died"));
  });
}
function onCrate(p) {
  if (st(p).stage === "hungry") {
    say(p, "think.crate");
    obj(p, "explore");
    stage(p, "day1");
  }
}
function onPet(p) {
  if (Math.random() < 0.25) say(p, "think.pet");
}
function tickStory(p) {
  if (!active(p) || busy(p)) return;
  const s = st(p);
  const t = s.t += 20;
  const r = raftOf(p);
  if (r) rememberRaft(p, r);
  if (t % 200 === 0) save(p);
  const reg = regionAt(p.location.x, p.location.z);
  const moved = Math.hypot(p.location.x - s.x0, p.location.z - s.z0);
  const sg = s.stage;
  if (["rowing", "hungry", "day1"].includes(sg)) {
    const n = tod();
    if (n < 10400) setTime(n + 10);
  } else if (["north", "north2", "escape", "east0", "east"].includes(sg)) {
    const n = tod();
    if (n < 11e3) setTime(n + 4);
  }
  if (t % 600 === 300 && !sg.startsWith("night")) showObjective(p);
  switch (sg) {
    case "oar":
      if (p.getComponent("minecraft:riding")) {
        say(p, "think.row");
        obj(p, "explore");
        stage(p, "rowing");
      }
      break;
    case "rowing":
      if (t > 300 && r) play(p, "rule", () => {
        try {
          p.getComponent("minecraft:player.hunger")?.setCurrentValue(5);
        } catch {
        }
        say(p, "think.hungry");
        obj(p, "food");
        stage(p, "hungry");
      });
      break;
    case "hungry":
      keepCrates(p, 3);
      break;
    case "day1":
      keepCrates(p, 2);
      if (t > 1400 && r) {
        if (tod() < 10500) setTime(10500);
        play(p, "gift", () => choose2(p, "gift", (pick) => {
          if (pick === "share") {
            score(p, "courage", 1);
            s.bond = (s.bond ?? 0) + 3;
          } else score(p, "fury", 1);
          say(p, "gift." + pick);
          later(120, () => {
            say(p, "night.dusk");
            obj(p, "dusk");
          });
          stage(p, "dusk");
        }));
      }
      break;
    case "dusk": {
      keepCrates(p, 2);
      const n = tod();
      if (n < 12e3) setTime(Math.min(12e3, n + 25));
      if (n >= 12e3 && t > 200) play(p, "moon", () => {
        obj(p, "night");
        say(p, "night.start");
        stage(p, "night1");
      });
      break;
    }
    case "night1":
    case "night1b": {
      keepCrates(p, 2);
      let n = tod();
      if (n < 12e3) n += 24e3;
      if (n < FIRST_LIGHT) setTime(Math.min(FIRST_LIGHT, n + Math.round(NIGHT_STEP)));
      const f = Math.max(0, Math.min(1, (n - MOONRISE) / (FIRST_LIGHT - MOONRISE)));
      if (t % 100 === 0) {
        const secs = Math.max(0, Math.round((FIRST_LIGHT - n) / NIGHT_STEP));
        hint(p, { rawtext: [{ text: "\xA76" }, { translate: "hud.bloodsea.dawn", with: [`${Math.floor(secs / 60)}:${String(secs % 60).padStart(2, "0")}`] }] });
      }
      if (f > 0.08 && once(p, "n_cold")) say(p, "night.cold");
      if (sg === "night1") {
        if (f > 0.2) play(p, "bump", () => choose2(p, "bump", (pick) => {
          if (pick === "look") score(p, "courage", 1);
          else if (pick === "quiet") score(p, "hope", 1);
          else {
            score(p, "fury", 1);
            try {
              p.applyDamage(3);
            } catch {
            }
            cmd(p, "camerashake add @s 0.4 1.5 positional");
          }
          say(p, "bump." + pick);
          stage(p, "night1b");
        }));
        break;
      }
      if (f > 0.3 && r && once(p, "n_wake")) {
        spawnCreature(p, "wake");
        later(60, () => say(p, "night.wake"));
        dread(600);
      }
      if (f > 0.5 && once(p, "n_half")) say(p, "night.half");
      if (f > 0.62 && r && once(p, "n_caller")) {
        spawnCreature(p, "caller");
        say(p, "night.caller");
        dread(600);
      }
      if (f > 0.88 && once(p, "n_late")) say(p, "night.late");
      if (f >= 1 && r) {
        for (const e of p.dimension.getEntities({ location: p.location, maxDistance: 120, families: ["bloodsea"] }))
          if (e.typeId === "bloodsea:caller" || e.typeId === "bloodsea:wake") e.remove();
        play(p, "dawn", () => play(p, "mem1", () => {
          say(p, "think.north");
          obj(p, "north");
          stage(p, "north");
        }));
      }
      break;
    }
    case "north":
      keepCrates(p, 2);
      if ((moved > 220 || t > 2600) && r) {
        setTime(6e3);
        play(p, "eye", () => choose2(p, "eye", (pick) => {
          score(p, pick === "stare" ? "courage" : "hope", 1);
          say(p, "eye." + pick);
          eye(p, 0);
          s.eye_free = true;
          save(p);
          stage(p, "north2");
        }));
      }
      break;
    case "north2":
      keepCrates(p, 2);
      if (reg === "bones" && r) play(p, "bones", () => {
        obj(p, "escape");
        release(p, "gatherer");
        stage(p, "escape");
      });
      break;
    case "escape": {
      const g = p.dimension.getEntities({ type: "bloodsea:gatherer", location: p.location, maxDistance: 70 });
      if (!g.length || t > 1400) {
        g.forEach((e) => e.remove());
        say(p, "bones.after");
        obj(p, "east");
        stage(p, "east0");
      }
      break;
    }
    case "east0":
      if (t > 160) {
        say(p, "think.east");
        stage(p, "east");
      }
      break;
    case "east":
      keepCrates(p, 2);
      if (reg === "leviathan" && Math.hypot(p.location.x, p.location.z) > 560 && r) {
        setTime(8e3);
        play(p, "lev", () => choose2(p, "lev", (pick) => {
          score(p, pick === "look" ? "courage" : pick === "close" ? "accept" : "fury", 1);
          say(p, "lev." + pick);
          stage(p, "lev_sink");
        }));
      }
      break;
    case "lev_sink":
      if (t > 120) {
        for (const e of p.dimension.getEntities({ type: "bloodsea:leviathan", location: p.location, maxDistance: 160 })) e.remove();
        play(p, "mem2", () => {
          say(p, "think.west");
          obj(p, "west");
          stage(p, "west");
        });
      }
      break;
    case "west":
      keepCrates(p, 2);
      if ((reg === "mirage" || moved > 380) && r) {
        setTime(15500);
        play(p, "voice", () => choose2(p, "voice", (pick) => {
          score(p, pick === "answer" ? "hope" : pick === "silent" ? "courage" : "accept", pick === "answer" ? 2 : 1);
          say(p, "voice." + pick);
          stage(p, "fog");
        }));
      }
      break;
    case "fog":
      if (t > 400 && r) play(p, "taken", () => {
        s.pip_gone = true;
        save(p);
        const pip = p.dimension.getEntities({ type: "bloodsea:pip", location: p.location, maxDistance: 48 });
        pip.forEach((e) => e.remove());
        choose2(p, "after", (pick) => {
          score(p, pick, 2);
          const dest = destination(p);
          s.dest = dest;
          save(p);
          say(p, "dest." + dest);
          obj(p, "dest_" + dest);
          setTime(4e3);
          stage(p, "dest");
        });
      });
      break;
    case "dest": {
      keepCrates(p, 1);
      if (t % 1200 === 600) say(p, "think.alone");
      const dest = s.dest ?? "hope";
      const goal = dest === "hope" ? { x: LIGHTHOUSE.x + 40, z: LIGHTHOUSE.z } : dest === "accept" ? { x: THRONE.x, z: THRONE.z + 70 } : dest === "courage" ? { x: MAW.x - 80, z: MAW.z } : void 0;
      const there = goal ? Math.hypot(p.location.x - goal.x, p.location.z - goal.z) < 60 : Math.hypot(p.location.x, p.location.z) > EDGE_R - 40 && p.location.z > 0;
      if (there && r) ending(p, dest);
      break;
    }
  }
}
function ending(p, dest) {
  stage(p, "ending");
  const id = dest === "hope" ? "mirage" : dest === "accept" ? "bone" : dest === "courage" ? "leviathan" : "edge";
  const end = () => finish(p, id);
  const atSet = (where, build, cutId, then) => {
    try {
      p.addEffect("invisibility", 900, { showParticles: false });
      p.addEffect("resistance", 900, { amplifier: 255, showParticles: false });
    } catch {
    }
    try {
      p.teleport({ x: where.x + 2.5, y: where.y + 1, z: where.z + 2.5 });
    } catch {
    }
    later(60, () => {
      const o = build();
      later(20, () => playAt(p, cutId, o, 0, then, { x: o.x + 2.5, y: o.y + 1, z: o.z + 2.5 }));
    });
  };
  switch (id) {
    case "mirage":
      play(p, "mirage", () => atSet(HOSPITAL, hospitalB, "hospital", () => atSet(STOMACH, stomachB, "stomach", end)));
      break;
    case "bone":
      play(p, "throne", end);
      break;
    case "leviathan":
      play(p, "maw", () => atSet(RESCUE, rescueB, "rescue", end));
      break;
    default:
      play(p, "edge", end);
  }
}
var hospitalB = () => hospital(world10.getDimension("overworld"));
var stomachB = () => stomach(world10.getDimension("overworld"));
var rescueB = () => rescue(world10.getDimension("overworld"));
function finish(p, id) {
  const s = st(p);
  s.endings = s.endings ?? {};
  s.endings[id] = true;
  stage(p, "done");
  cmd(p.dimension, "weather clear");
  endingCard(p, id, Object.keys(s.endings).length, () => {
    const r = raftOf(p) ?? ensureRaft(p);
    if (r) aboard(p, r);
    try {
      p.camera.clear();
    } catch {
    }
  });
}
function jump(p, s) {
  if (!active(p)) {
    st(p).began = true;
    save(p);
  }
  if (s.startsWith("dest_")) {
    st(p).dest = s.substring(5);
    st(p).pip_gone = true;
    s = "dest";
  }
  stage(p, s);
  st(p).t = 1e5;
  save(p);
}
function resetStory(p) {
  p.setDynamicProperty("bloodsea:st", void 0);
  forget(p);
}

// src/main.ts
defineCuts();
var ticks = 0;
system5.runInterval(() => {
  ticks++;
  tickClock();
  tickUi();
  tickSessions();
  tickPips();
  tickCreatures();
  tickWatcher((p) => alertAll(p));
  tickRain();
  for (const p of world11.getAllPlayers()) bloodTick(p, inCut(p));
  if (ticks % 20 === 0) {
    keepSea();
    tickMusic();
    for (const p of world11.getAllPlayers()) {
      if (!active(p)) continue;
      const cut2 = inCut(p);
      try {
        tickStory(p);
      } catch (e) {
        console.warn("[bloodsea] story: " + e);
      }
      try {
        directCreatures(p, cut2);
      } catch (e) {
        console.warn("[bloodsea] creatures: " + e);
      }
      try {
        tickOmens(p, cut2);
      } catch (e) {
        console.warn("[bloodsea] omens: " + e);
      }
      if (!cut2) cratesTouch(p, onCrate);
      if (!cut2 && st(p).eye_free && Math.random() < 1 / 150) eye(p, 160);
    }
  }
  if (ticks % 200 === 0) sweepGhosts();
  if (ticks % 5 === 0) for (const p of world11.getAllPlayers()) {
    const r = raftOf(p);
    if (!r) continue;
    const v2 = r.getVelocity();
    setAnim(r, Math.hypot(v2.x, v2.z) > 0.02 ? "row" : "idle");
  }
}, 1);
world11.afterEvents.playerSpawn.subscribe((ev) => {
  if (ev.initialSpawn) onJoin(ev.player);
  else onRespawn(ev.player);
});
world11.afterEvents.itemUse.subscribe((ev) => {
  const p = ev.source;
  switch (ev.itemStack.typeId) {
    case "bloodsea:sea_map":
      showMap(p);
      break;
    case "bloodsea:ctl_skip":
      skipCut(p);
      break;
    case "bloodsea:ctl_oar": {
      if (inCut(p)) break;
      const r = raftOf(p);
      if (!r) break;
      const rideable = r.getComponent("minecraft:rideable");
      if (p.getComponent("minecraft:riding")) {
        try {
          rideable?.ejectRider(p);
        } catch {
        }
      } else if (Math.hypot(r.location.x - p.location.x, r.location.z - p.location.z) < 6) {
        try {
          rideable?.addRider(p);
        } catch {
        }
      }
      break;
    }
    case "bloodsea:ctl_pip":
      callPip(p, onPet);
      break;
  }
});
world11.afterEvents.dataDrivenEntityTrigger.subscribe((ev) => {
  const e = ev.entity;
  if (ev.eventId === "bloodsea:petted") onPetted(e, onPet);
  if (ev.eventId === "bloodsea:hauled") {
    const p = e.dimension.getPlayers({ location: e.location, maxDistance: 8, closest: 1 })[0];
    if (p) haul(p, e, onCrate);
  }
});
system5.afterEvents.scriptEventReceive.subscribe((ev) => {
  const p = ev.sourceEntity;
  if (!p || p.typeId !== "minecraft:player") return;
  switch (ev.id) {
    case "bloodsea:start":
      resetStory(p);
      start(p);
      break;
    case "bloodsea:stage":
      jump(p, ev.message.trim());
      break;
    case "bloodsea:omen":
      forceOmen(p, ev.message.trim());
      break;
    case "bloodsea:eye":
      eye(p, Number(ev.message) || 200);
      break;
    case "bloodsea:fp":
      firstPerson(p);
      break;
    case "bloodsea:controls":
      giveControls(p);
      break;
  }
});
