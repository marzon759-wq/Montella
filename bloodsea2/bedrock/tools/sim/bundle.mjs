// src/main.ts
import { world as world5, system as system3 } from "./mc-server.mjs";

// src/util.ts
import { world, system } from "./mc-server.mjs";

// src/anims.gen.ts
var ANIMS = { "raft": [["idle", 160], ["row", 40]], "elias": [["stand", 120], ["talk", 80], ["lie", 120], ["wake", 320], ["look_around", 160], ["walk", 24], ["stagger", 36], ["kneel_reach", 120], ["pet", 48], ["hold_head", 100], ["look_up", 120], ["recoil", 32], ["sit_row", 120], ["sit", 120], ["sob", 60], ["reach_scream", 40], ["collapse", 48], ["lie_back", 120], ["sit_up_bed", 120], ["bed_talk", 80], ["cradle", 80], ["sit_throne", 120], ["fall", 24], ["jump", 32], ["float", 120]], "pip": [["stand", 120], ["walk", 18], ["run", 9], ["sit", 160], ["sleep", 120], ["groom", 80], ["stretch", 60], ["meow", 28], ["rub", 48], ["knead", 24], ["hiss", 32], ["eat", 40], ["carry", 18], ["drop", 32], ["look_up", 100], ["scared", 20], ["petted", 60], ["swipe", 36], ["struggle", 10], ["jump", 20]], "wake": [["swim", 80], ["follow", 40], ["lunge", 44], ["dive", 40]], "gatherer": [["idle", 120], ["walk", 52], ["swipe", 32], ["assemble", 80], ["roar", 48]], "caller": [["idle", 160], ["whisper", 80], ["walk", 64], ["scream", 48], ["lunge", 28], ["sink", 60], ["rise", 60]], "changer": [["disguise", 120], ["peek", 100], ["reveal", 32], ["run", 12], ["bite", 18]], "leviathan": [["idle", 140], ["rise", 100], ["roar", 80], ["bite", 52], ["sink", 100]], "drowned": [["idle", 120], ["watch", 80], ["walk", 32], ["run", 16], ["call", 60], ["turn", 17], ["scream", 24], ["grab", 14], ["sink", 40], ["rise", 40]], "tide_mother": [["idle", 180], ["rise", 50], ["sink", 70], ["reach", 30], ["scream", 40]], "beam": [["sweep", 20], ["hold", 20]] };

// src/places.gen.ts
var SEA_Y = 240;
var PLACES = { "oil": [{ "isle": "wreck", "x": -3, "y": 239, "z": 37 }, { "isle": "wreck", "x": -18, "y": 239, "z": -8 }, { "isle": "wreck", "x": 19, "y": 247, "z": -14 }, { "isle": "bone", "x": -28, "y": 250, "z": -418 }, { "isle": "bone", "x": 30, "y": 250, "z": -436 }, { "isle": "bone", "x": -6, "y": 248, "z": -392 }, { "isle": "reef", "x": 470, "y": 245, "z": 70 }, { "isle": "reef", "x": 448, "y": 245, "z": 196 }, { "isle": "reef", "x": 372, "y": 245, "z": 92 }, { "isle": "eye", "x": -399, "y": 252, "z": 112 }, { "isle": "eye", "x": -432, "y": 259, "z": 108 }, { "isle": "eye", "x": -448, "y": 258, "z": 150 }], "lamps": { "wreck": { "x": 4, "y": 277, "z": -26 }, "bone": { "x": 0, "y": 281, "z": -462 }, "reef": { "x": 430, "y": 278, "z": 120 }, "eye": { "x": -462, "y": 290, "z": 128 } }, "isles": { "wreck": { "x": 0, "z": 0, "r": 46, "g": 251 }, "bone": { "x": 0, "z": -430, "r": 60, "g": 255 }, "reef": { "x": 430, "z": 120, "r": 24, "g": 245 }, "eye": { "x": -430, "z": 120, "r": 58, "g": 258 } }, "radio": { "x": 18, "y": 247, "z": 36 }, "tank": { "x": 18, "y": 246, "z": 38 }, "deep": { "x": 0, "y": 240, "z": 460 }, "landing": { "x": 3005, "y": 174, "z": 2 }, "room": { "x": 3096, "y": 170, "z": -36 }, "heart": { "x": 3139, "y": 166, "z": -4 }, "heartFront": { "x": 3133, "y": 164, "z": 1 }, "pool": { "x": 3128, "y": 165, "z": -3 }, "giants": [{ "v": "giant_skull", "x": -150, "y": 241, "z": -260, "yaw": 120 }, { "v": "giant_ribcage", "x": -70, "y": 238, "z": -420, "yaw": 80 }, { "v": "giant_ribcage", "x": -40, "y": 238, "z": -372, "yaw": 20 }, { "v": "giant_skull", "x": -40, "y": 241, "z": 520, "yaw": 200 }, { "v": "giant_ribcage_broken", "x": 30, "y": 238, "z": -500, "yaw": 170 }, { "v": "giant_skull", "x": 62, "y": 241, "z": -446, "yaw": 250 }, { "v": "giant_ribcage", "x": 60, "y": 238, "z": 400, "yaw": 300 }, { "v": "giant_ribcage_broken", "x": 200, "y": 238, "z": 330, "yaw": 40 }] };
var TILES = [{ "id": "bloodsea2:wreck_0_0", "x": -80, "y": 234, "z": -80, "w": 64, "d": 64, "h": 12 }, { "id": "bloodsea2:wreck_0_1", "x": -80, "y": 234, "z": -16, "w": 64, "d": 64, "h": 20 }, { "id": "bloodsea2:wreck_0_2", "x": -80, "y": 234, "z": 48, "w": 64, "d": 33, "h": 8 }, { "id": "bloodsea2:wreck_1_0", "x": -16, "y": 234, "z": -80, "w": 64, "d": 64, "h": 49 }, { "id": "bloodsea2:wreck_1_1", "x": -16, "y": 234, "z": -16, "w": 64, "d": 64, "h": 25 }, { "id": "bloodsea2:wreck_1_2", "x": -16, "y": 234, "z": 48, "w": 64, "d": 33, "h": 8 }, { "id": "bloodsea2:wreck_2_0", "x": 48, "y": 234, "z": -80, "w": 33, "d": 64, "h": 8 }, { "id": "bloodsea2:wreck_2_1", "x": 48, "y": 234, "z": -16, "w": 33, "d": 64, "h": 8 }, { "id": "bloodsea2:wreck_2_2", "x": 48, "y": 241, "z": 48, "w": 33, "d": 33, "h": 1 }, { "id": "bloodsea2:bone_0_0", "x": -96, "y": 234, "z": -528, "w": 64, "d": 64, "h": 12 }, { "id": "bloodsea2:bone_0_1", "x": -96, "y": 234, "z": -464, "w": 64, "d": 64, "h": 16 }, { "id": "bloodsea2:bone_0_2", "x": -96, "y": 234, "z": -400, "w": 64, "d": 64, "h": 14 }, { "id": "bloodsea2:bone_0_3", "x": -96, "y": 241, "z": -336, "w": 64, "d": 1, "h": 1 }, { "id": "bloodsea2:bone_1_0", "x": -32, "y": 234, "z": -528, "w": 64, "d": 64, "h": 51 }, { "id": "bloodsea2:bone_1_1", "x": -32, "y": 234, "z": -464, "w": 64, "d": 64, "h": 53 }, { "id": "bloodsea2:bone_1_2", "x": -32, "y": 234, "z": -400, "w": 64, "d": 64, "h": 19 }, { "id": "bloodsea2:bone_2_0", "x": 32, "y": 234, "z": -528, "w": 64, "d": 64, "h": 11 }, { "id": "bloodsea2:bone_2_1", "x": 32, "y": 234, "z": -464, "w": 64, "d": 64, "h": 21 }, { "id": "bloodsea2:bone_2_2", "x": 32, "y": 234, "z": -400, "w": 64, "d": 64, "h": 13 }, { "id": "bloodsea2:bone_3_0", "x": 96, "y": 241, "z": -528, "w": 1, "d": 64, "h": 1 }, { "id": "bloodsea2:reef_0_0", "x": 340, "y": 234, "z": 20, "w": 64, "d": 64, "h": 10 }, { "id": "bloodsea2:reef_0_1", "x": 340, "y": 234, "z": 84, "w": 64, "d": 64, "h": 12 }, { "id": "bloodsea2:reef_0_2", "x": 340, "y": 234, "z": 148, "w": 64, "d": 64, "h": 11 }, { "id": "bloodsea2:reef_1_0", "x": 404, "y": 234, "z": 20, "w": 64, "d": 64, "h": 12 }, { "id": "bloodsea2:reef_1_1", "x": 404, "y": 234, "z": 84, "w": 64, "d": 64, "h": 50 }, { "id": "bloodsea2:reef_1_2", "x": 404, "y": 234, "z": 148, "w": 64, "d": 64, "h": 12 }, { "id": "bloodsea2:reef_2_0", "x": 468, "y": 234, "z": 20, "w": 53, "d": 64, "h": 12 }, { "id": "bloodsea2:reef_2_1", "x": 468, "y": 234, "z": 84, "w": 53, "d": 64, "h": 11 }, { "id": "bloodsea2:reef_2_2", "x": 468, "y": 234, "z": 148, "w": 53, "d": 64, "h": 12 }, { "id": "bloodsea2:eye_0_0", "x": -528, "y": 234, "z": 32, "w": 64, "d": 64, "h": 26 }, { "id": "bloodsea2:eye_0_1", "x": -528, "y": 234, "z": 96, "w": 64, "d": 64, "h": 60 }, { "id": "bloodsea2:eye_0_2", "x": -528, "y": 234, "z": 160, "w": 64, "d": 49, "h": 24 }, { "id": "bloodsea2:eye_1_0", "x": -464, "y": 234, "z": 32, "w": 64, "d": 64, "h": 33 }, { "id": "bloodsea2:eye_1_1", "x": -464, "y": 234, "z": 96, "w": 64, "d": 64, "h": 62 }, { "id": "bloodsea2:eye_1_2", "x": -464, "y": 234, "z": 160, "w": 64, "d": 49, "h": 30 }, { "id": "bloodsea2:eye_2_0", "x": -400, "y": 234, "z": 32, "w": 64, "d": 64, "h": 22 }, { "id": "bloodsea2:eye_2_1", "x": -400, "y": 234, "z": 96, "w": 64, "d": 64, "h": 25 }, { "id": "bloodsea2:eye_2_2", "x": -400, "y": 234, "z": 160, "w": 64, "d": 49, "h": 15 }, { "id": "bloodsea2:eye_3_0", "x": -336, "y": 241, "z": 32, "w": 1, "d": 64, "h": 1 }, { "id": "bloodsea2:deep_0_0", "x": -128, "y": 234, "z": 332, "w": 64, "d": 64, "h": 20 }, { "id": "bloodsea2:deep_0_1", "x": -128, "y": 234, "z": 396, "w": 64, "d": 64, "h": 20 }, { "id": "bloodsea2:deep_0_2", "x": -128, "y": 234, "z": 460, "w": 64, "d": 64, "h": 21 }, { "id": "bloodsea2:deep_0_3", "x": -128, "y": 234, "z": 524, "w": 64, "d": 64, "h": 22 }, { "id": "bloodsea2:deep_1_0", "x": -64, "y": 234, "z": 332, "w": 64, "d": 64, "h": 22 }, { "id": "bloodsea2:deep_1_1", "x": -64, "y": 234, "z": 396, "w": 64, "d": 64, "h": 21 }, { "id": "bloodsea2:deep_1_2", "x": -64, "y": 234, "z": 460, "w": 64, "d": 64, "h": 19 }, { "id": "bloodsea2:deep_1_3", "x": -64, "y": 234, "z": 524, "w": 64, "d": 64, "h": 22 }, { "id": "bloodsea2:deep_2_0", "x": 0, "y": 234, "z": 332, "w": 64, "d": 64, "h": 22 }, { "id": "bloodsea2:deep_2_1", "x": 0, "y": 234, "z": 396, "w": 64, "d": 64, "h": 21 }, { "id": "bloodsea2:deep_2_2", "x": 0, "y": 234, "z": 460, "w": 64, "d": 64, "h": 20 }, { "id": "bloodsea2:deep_2_3", "x": 0, "y": 234, "z": 524, "w": 64, "d": 64, "h": 20 }, { "id": "bloodsea2:deep_3_0", "x": 64, "y": 234, "z": 332, "w": 64, "d": 64, "h": 19 }, { "id": "bloodsea2:deep_3_1", "x": 64, "y": 234, "z": 396, "w": 64, "d": 64, "h": 21 }, { "id": "bloodsea2:deep_3_2", "x": 64, "y": 234, "z": 460, "w": 64, "d": 64, "h": 16 }, { "id": "bloodsea2:deep_3_3", "x": 64, "y": 234, "z": 524, "w": 64, "d": 64, "h": 22 }];
var STOMACH_TILES = [{ "id": "bloodsea2:stomach_0_0", "x": 2988, "y": 164, "z": -44, "w": 64, "d": 64, "h": 22 }, { "id": "bloodsea2:stomach_1_0", "x": 3052, "y": 162, "z": -44, "w": 64, "d": 64, "h": 23 }, { "id": "bloodsea2:stomach_1_1", "x": 3052, "y": 171, "z": 20, "w": 64, "d": 9, "h": 3 }, { "id": "bloodsea2:stomach_2_0", "x": 3116, "y": 161, "z": -44, "w": 47, "d": 64, "h": 26 }];

// src/util.ts
var NS = "bloodsea2";
var SURFACE = SEA_Y + 10 / 16;
function overworld() {
  return world.getDimension("overworld");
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
var clock = 0;
var LATER = [];
function later(ticks3, fn) {
  LATER.push({ at: clock + Math.max(1, ticks3), fn });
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
        console.warn("[bloodsea2] later: " + e);
      }
    }
  }
}
var WS;
function ws() {
  if (!WS) {
    const raw = world.getDynamicProperty(`${NS}:world`);
    WS = typeof raw === "string" ? JSON.parse(raw) : { stage: "", ox: 0, oz: 0, flags: {}, oil: {}, taken: {}, lit: {}, placed: {}, obj: "", objArg: "", elias: 0 };
  }
  return WS;
}
function saveWs() {
  if (WS) world.setDynamicProperty(`${NS}:world`, JSON.stringify(WS));
}
function running() {
  const s = ws().stage;
  return s !== "" && s !== "done";
}
function once(flag2) {
  const w = ws();
  if (w.flags[flag2]) return false;
  w.flags[flag2] = true;
  saveWs();
  return true;
}
function flag(f) {
  return !!ws().flags[f];
}
function at(p) {
  const w = ws();
  return { x: p.x + w.ox, y: p.y, z: p.z + w.oz };
}
function rel(p) {
  const w = ws();
  return { x: p.x - w.ox, y: p.y, z: p.z - w.oz };
}
var PCACHE = /* @__PURE__ */ new Map();
function ps(p) {
  let s = PCACHE.get(p.id);
  if (!s) {
    const raw = p.getDynamicProperty(`${NS}:p`);
    s = typeof raw === "string" ? JSON.parse(raw) : { blood: 0, cards: {} };
    PCACHE.set(p.id, s);
  }
  return s;
}
function savePs(p) {
  const s = PCACHE.get(p.id);
  if (s) p.setDynamicProperty(`${NS}:p`, JSON.stringify(s));
}
function players() {
  return world.getAllPlayers();
}
function kindOf(e) {
  return e.typeId.replace(`${NS}:`, "");
}
function animIndex(kind, anim) {
  const list = ANIMS[kind];
  if (!list) return 0;
  const i = list.findIndex((a) => a[0] === anim);
  return i < 0 ? 0 : i;
}
function animLength(kind, anim) {
  const a = ANIMS[kind]?.find((x) => x[0] === anim);
  return a ? a[1] : 20;
}
function setAnim(e, anim) {
  if (!e || !e.isValid()) return;
  try {
    e.setProperty(`${NS}:anim`, animIndex(kindOf(e), anim));
  } catch {
  }
}
function getAnim(e) {
  try {
    return ANIMS[kindOf(e)]?.[e.getProperty(`${NS}:anim`)]?.[0] ?? "";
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
function sfx(dim, sound, p, volume = 1, pitch = 1) {
  try {
    dim.playSound(`${NS}.${sound}`, p, { volume, pitch });
  } catch {
  }
}
function playTo(p, sound, volume = 1, pitch = 1) {
  try {
    p.playSound(`${NS}.${sound}`, { volume, pitch });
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
function isDay() {
  const t = world.getTimeOfDay() % 24e3;
  return t < 12600 || t > 23400;
}
function blockAt(p) {
  try {
    return overworld().getBlock({ x: Math.floor(p.x), y: Math.floor(p.y), z: Math.floor(p.z) })?.typeId ?? "";
  } catch {
    return "";
  }
}
function same(a, b) {
  return Math.floor(a.x) === Math.floor(b.x) && Math.floor(a.y) === Math.floor(b.y) && Math.floor(a.z) === Math.floor(b.z);
}

// src/ui.ts
import { system as system2, world as world2 } from "./mc-server.mjs";
import { ActionFormData, FormCancelationReason } from "./mc-server-ui.mjs";

// src/lines.gen.ts
var LINES = { "w.1": ["you", 134], "w.2": ["you", 114], "w.3": ["you", 136], "w.join": ["you", 117], "a.1": ["anna", 127], "a.2": ["anna", 244], "a.3": ["anna", 184], "a.4": ["anna", 282], "a.5": ["anna", 237], "a.6": ["anna", 198], "a.7": ["anna", 198], "t.oil3": ["you", 117], "t.lamp_cold": ["you", 139], "t.marked": ["you", 147], "t.hair": ["you", 120], "t.land": ["you", 116], "t.died": ["you", 130], "r.wake": ["anna", 159], "r.lights0": ["anna", 122], "r.lights1": ["anna", 103], "r.lights2": ["anna", 108], "r.lights3": ["anna", 75], "r.deep": ["anna", 136], "r.static": ["anna", 38], "l.1": ["anna", 128], "l.2": ["anna", 134], "l.3": ["anna", 182], "l.4": ["anna", 162], "l.5": ["anna", 168], "l.lit1": ["anna", 91], "l.lit2": ["anna", 113], "l.lit3": ["anna", 54], "i.bone": ["anna", 196], "i.reef": ["anna", 165], "i.eye": ["anna", 154], "d.1": ["anna", 120], "d.2": ["anna", 151], "d.3": ["anna", 167], "d.elias": ["elias", 80], "d.4": ["anna", 133], "d.5": ["anna", 137], "d.6": ["anna", 116], "s.1": ["you", 111], "s.2": ["you", 77], "m.1": ["you", 120], "m.2": ["you", 119], "m.wave": ["you", 109], "m.white": ["you", 108], "m.heart": ["you", 91], "e.1": ["elias", 75], "e.2": ["elias", 131], "e.3": ["elias", 106], "e.4": ["you", 111], "b.1": ["you", 147], "b.2": ["you", 136], "b.3": ["you", 161], "b.4": ["you", 117], "x.shore0": ["you", 51], "x.white0": ["elias", 108], "x.tide0": ["voice", 43], "x.shore_after": ["anna", 68], "call.friend": ["voice", 89], "call.alone": ["voice", 78], "omen.bell": ["you", 114], "omen.bell2": ["you", 100], "omen.moan": ["you", 128], "omen.whisper": ["you", 92], "omen.whisper2": ["you", 80], "omen.rain": ["you", 85], "omen.blink": ["you", 83], "omen.lights": ["you", 103], "omen.ghost": ["you", 108], "omen.ghost2": ["you", 89], "omen.ghost3": ["you", 80], "omen.watchers": ["you", 145] };

// src/ui.ts
var COLOUR = { you: "\xA7f", anna: "\xA76", elias: "\xA7b", voice: "\xA74" };
var PITCH = { you: 1, anna: 1.4, elias: 0.85, voice: 0.55 };
var SPEAKING = /* @__PURE__ */ new Map();
var tick = 0;
function say(p, key) {
  const L = LINES[key];
  const ticks3 = L ? L[1] : 60;
  const speaker = L ? L[0] : "you";
  SPEAKING.set(p.id, { key, until: tick + ticks3 + 30, next: tick });
  const murmur = Math.min(ticks3, Math.max(20, ticks3 * 0.6));
  for (let i = 0; i < murmur; i += 3)
    later(i + 1, () => {
      if (p.isValid()) playTo(p, "talk_blip", speaker === "anna" ? 0.25 : 0.32, (PITCH[speaker] ?? 1) * (0.94 + Math.random() * 0.12));
    });
}
function sayAll(key) {
  for (const p of players()) say(p, key);
}
function voice(p, who, text, ticks3 = 70) {
  SPEAKING.set(p.id, { key: "", until: tick + ticks3, next: tick, who, text });
}
function tickUi(status2) {
  tick++;
  for (const p of world2.getAllPlayers()) {
    const l = SPEAKING.get(p.id);
    if (l && tick > l.until) SPEAKING.delete(p.id);
    if (l && tick <= l.until) {
      if (tick < l.next) continue;
      l.next = tick + 20;
      try {
        if (l.key) {
          const sp = LINES[l.key]?.[0] ?? "you";
          p.onScreenDisplay.setActionBar({ rawtext: [{ text: COLOUR[sp] ?? "\xA7f" }, { translate: `speaker.bs2.${sp}` }, { text: "\xA7r: \xA7f" }, { translate: `line.bs2.${l.key}` }] });
        } else p.onScreenDisplay.setActionBar({ rawtext: [{ text: "\xA74" + (l.who ?? "???") + "\xA7r: \xA77" }, { text: l.text ?? "" }] });
      } catch {
      }
      continue;
    }
    if (tick % 20 === 0) {
      try {
        const s = status2(p);
        if (s) p.onScreenDisplay.setActionBar(s);
      } catch {
      }
    }
  }
}
function card(p, key) {
  const s = ps(p);
  if (s.cards[key]) return;
  s.cards[key] = true;
  savePs(p);
  const rows = [{ text: "\n\xA7c\xA7l" }, { translate: `card.bs2.${key}.title` }, { text: "\xA7r" }];
  for (let i = 1; i <= 3; i++) rows.push({ text: "\n\xA77\u2022 \xA7f" }, { translate: `card.bs2.${key}.${i}` });
  try {
    p.sendMessage({ rawtext: rows });
  } catch {
  }
  try {
    p.onScreenDisplay.setTitle({ rawtext: [{ text: "\xA7c" }, { translate: `card.bs2.${key}.title` }] }, { fadeInDuration: 5, stayDuration: 50, fadeOutDuration: 15, subtitle: " " });
  } catch {
  }
  playTo(p, "radio_on", 0.4, 1.4);
}
function cardAll(key) {
  for (const p of players()) card(p, key);
}
function title(p, t, sub) {
  try {
    p.onScreenDisplay.setTitle(t, { fadeInDuration: 10, stayDuration: 70, fadeOutDuration: 20, subtitle: sub ?? " " });
  } catch {
  }
}
function showObjective(p) {
  const w = ws();
  if (!w.obj) return;
  try {
    p.onScreenDisplay.setTitle(" ", {
      subtitle: { rawtext: [{ text: "\xA7c" }, { translate: "hud.bs2.objective" }, { text: ": \xA7f" }, objective()] },
      fadeInDuration: 10,
      stayDuration: 100,
      fadeOutDuration: 20
    });
  } catch {
  }
}
function objective() {
  const w = ws();
  return { translate: `obj.bs2.${w.obj}`, with: w.objArg ? w.objArg.split("|").map((a) => a.startsWith("isle.") ? { translate: a } : { text: a }) : [] };
}
function radioForm(p, hint) {
  const rows = [{ text: "\xA7c\xA7l" }, { translate: "hud.bs2.objective" }, { text: "\xA7r\n" }, objective()];
  if (hint) rows.push({ text: "\n\n\xA77" }, { translate: hint });
  new ActionFormData().title({ translate: `ui.${NS}.radio.title` }).body({ rawtext: rows }).button({ translate: `ui.${NS}.radio.close` }).show(p).catch(() => {
  });
}
function welcome(p, then) {
  const s = ps(p);
  if (s.welcomed) {
    then();
    return;
  }
  s.welcomed = true;
  savePs(p);
  const f = new ActionFormData().title({ translate: `ui.${NS}.welcome.title` }).body({ translate: `ui.${NS}.welcome.body` }).button({ translate: `ui.${NS}.welcome.start` }, `textures/items/${NS}/radio`);
  const show = (tries) => {
    f.show(p).then((r) => {
      if (r.canceled && r.cancelationReason === FormCancelationReason.UserBusy && tries < 60) {
        system2.runTimeout(() => show(tries + 1), 10);
        return;
      }
      then();
    }).catch(() => then());
  };
  show(0);
}
function endingCard(p, id, seen, then) {
  const rows = [{ text: "\xA7c\xA7l" }, { translate: `bs2.ending.${id}.title` }, { text: "\xA7r\n\n" }];
  for (let i = 0; i < 4; i++) rows.push({ translate: `bs2.ending.${id}.${i}` }, { text: "\n\n" });
  rows.push({ text: "\xA77" }, { translate: "bs2.ending.label", with: [String(seen), "3"] });
  rows.push({ text: "\n\n\xA77by Kyvix Photo Editor" });
  const f = new ActionFormData().title({ translate: `bs2.ending.${id}.title` }).body({ rawtext: rows }).button({ translate: `ui.${NS}.ending.close` });
  const show = (tries) => {
    f.show(p).then((r) => {
      if (r.canceled && r.cancelationReason === FormCancelationReason.UserBusy && tries < 60) {
        system2.runTimeout(() => show(tries + 1), 10);
        return;
      }
      then();
    }).catch(() => then());
  };
  show(0);
}

// src/sea.ts
var ISLES = ["wreck", "bone", "reef", "eye"];
function regionAt(p) {
  const r = rel(p);
  for (const k of ISLES) {
    const i = PLACES.isles[k];
    const reach = k === "reef" ? 140 : i.r + 70;
    if (Math.hypot(r.x - i.x, r.z - i.z) < reach) return k;
  }
  if (Math.hypot(r.x - PLACES.deep.x, r.z - PLACES.deep.z) < 130) return "deep";
  return "open";
}
function onBlood(p) {
  if (p.getComponent("minecraft:riding")?.entityRidingOn?.typeId === `${NS}:raft`) return true;
  const l = p.location;
  const below = blockAt({ x: l.x, y: l.y - 0.2, z: l.z });
  const inside = blockAt(l);
  return below === `${NS}:blood` || inside === `${NS}:blood`;
}
var DONE = /* @__PURE__ */ new Set();
function keepSea() {
  if (!running()) return;
  const dim = overworld();
  let n = 0;
  for (const p of players()) {
    if (p.dimension.id !== "minecraft:overworld" || p.location.y < SEA_Y - 120) continue;
    const cx = Math.floor(p.location.x / 16), cz = Math.floor(p.location.z / 16);
    for (let r = 0; r <= 5 && n < 8; r++)
      for (let dx = -r; dx <= r && n < 8; dx++)
        for (let dz = -r; dz <= r && n < 8; dz++) {
          if (Math.max(Math.abs(dx), Math.abs(dz)) !== r) continue;
          const k = `${cx + dx},${cz + dz}`;
          if (DONE.has(k)) continue;
          const x0 = (cx + dx) * 16, z0 = (cz + dz) * 16;
          let probe;
          try {
            probe = dim.getBlock({ x: x0 + 8, y: SEA_Y, z: z0 + 8 });
          } catch {
            probe = void 0;
          }
          if (!probe) continue;
          if (cmd(dim, `fill ${x0} ${SEA_Y} ${z0} ${x0 + 15} ${SEA_Y} ${z0 + 15} ${NS}:blood replace air`) || probe.typeId !== "minecraft:air") DONE.add(k);
          n++;
        }
  }
}
var job;
var QUEUE = [];
var queued = false;
function queueIslands() {
  if (queued) return;
  queued = true;
  const w = ws();
  const ps2 = players();
  const near = (t) => {
    let best = 1e9;
    for (const p of ps2) best = Math.min(best, Math.hypot(t.x + w.ox + t.w / 2 - p.location.x, t.z + w.oz + t.d / 2 - p.location.z));
    return best;
  };
  QUEUE.push(...TILES.filter((t) => !w.placed[t.id]).sort((a, b) => near(a) - near(b)));
}
function queueStomach() {
  const w = ws();
  for (const t of STOMACH_TILES) if (!w.placed[t.id]) QUEUE.unshift(t);
}
function stomachReady() {
  const w = ws();
  return STOMACH_TILES.every((t) => w.placed[t.id]);
}
function islandsReady(isle) {
  const w = ws();
  return TILES.filter((t) => t.id.includes(`:${isle}_`)).every((t) => w.placed[t.id]);
}
function tickTiles() {
  const dim = overworld();
  const w = ws();
  if (!job) {
    const t = QUEUE.shift();
    if (!t) return;
    if (w.placed[t.id]) return;
    const x = t.x + w.ox, z = t.z + w.oz;
    job = { id: t.id, x, y: t.y, z, w: t.w, d: t.d, t: 0, key: "bs2tile" };
    cmd(dim, `tickingarea remove ${job.key}`);
    cmd(dim, `tickingarea add ${x} ${t.y} ${z} ${x + t.w - 1} ${t.y} ${z + t.d - 1} ${job.key} true`);
    return;
  }
  job.t++;
  if (job.t < 30 || job.t % 10 !== 0) return;
  let ok = false;
  try {
    ok = !!dim.getBlock({ x: job.x, y: job.y, z: job.z }) && !!dim.getBlock({ x: job.x + job.w - 1, y: job.y, z: job.z + job.d - 1 });
  } catch {
    ok = false;
  }
  if (ok && cmd(dim, `structure load ${job.id} ${job.x} ${job.y} ${job.z}`)) {
    w.placed[job.id] = true;
    saveWs();
    cmd(dim, `tickingarea remove ${job.key}`);
    console.warn(`[bloodsea2] placed ${job.id}`);
    job = void 0;
    return;
  }
  if (job.t > 600) {
    console.warn(`[bloodsea2] could not place ${job.id} yet`);
    QUEUE.push(TILES.find((t) => t.id === job.id) ?? STOMACH_TILES.find((t) => t.id === job.id));
    cmd(dim, `tickingarea remove ${job.key}`);
    job = void 0;
  }
}
function groundNear(p) {
  const dim = overworld();
  for (let y = SEA_Y + 70; y > SEA_Y - 6; y--) {
    try {
      const b = dim.getBlock({ x: Math.floor(p.x), y, z: Math.floor(p.z) });
      if (b && !b.isAir && b.typeId !== `${NS}:hair` && !b.typeId.includes("vines")) return { x: Math.floor(p.x) + 0.5, y: y + 1, z: Math.floor(p.z) + 0.5 };
    } catch {
    }
  }
  return { x: p.x, y: SEA_Y + 1, z: p.z };
}

// src/creatures.ts
import { world as world3, MolangVariableMap } from "./mc-server.mjs";

// src/blood.ts
function stage(v) {
  return v >= 100 ? 4 : v >= 75 ? 3 : v >= 50 ? 2 : v >= 25 ? 1 : 0;
}
function blood(p) {
  return ps(p).blood ?? 0;
}
function setBlood(p, v) {
  ps(p).blood = Math.max(0, Math.min(100, v));
  savePs(p);
}
function addBlood(p, n) {
  if (p.getGameMode() === "creative" || p.getGameMode() === "spectator") return;
  const s = ps(p);
  const before = s.blood ?? 0;
  s.blood = Math.max(0, Math.min(100, before + n));
  savePs(p);
  const s0 = stage(before), s1 = stage(s.blood);
  if (s1 > s0) {
    playTo(p, "heartbeat_near", 1.4, 0.7);
    try {
      p.onScreenDisplay.setTitle({ rawtext: [{ text: "\xA74" }, { translate: "hud.bs2.blood" }, { text: ` ${s1 * 25}` }] }, { fadeInDuration: 5, stayDuration: 40, fadeOutDuration: 15, subtitle: " " });
    } catch {
    }
    later(60, () => say(p, `b.${s1}`));
  }
  if (n > 0 && before === 0) later(40, () => card(p, "blood"));
}
function drink(p) {
  const s = ps(p);
  const t = Date.now();
  if (t - (s.drank ?? 0) < 6e4) {
    try {
      p.onScreenDisplay.setActionBar({ translate: "bs2.bar.tank_wait" });
    } catch {
    }
    return;
  }
  s.drank = t;
  savePs(p);
  addBlood(p, -25);
  playTo(p, "blood_splash", 0.5, 1.6);
  try {
    p.onScreenDisplay.setActionBar({ translate: "bs2.bar.drank", with: [String(Math.round(blood(p)))] });
  } catch {
  }
}
function bloodSecond(p) {
  if (!running() || p.getGameMode() === "creative" || p.getGameMode() === "spectator") return;
  const v = blood(p), st = stage(v);
  if (onBlood(p)) {
    addBlood(p, 1.2);
    if (st < 2) {
      try {
        p.addEffect("poison", 60, { amplifier: 0, showParticles: false });
      } catch {
      }
    }
    if (st >= 3) {
      try {
        p.addEffect("water_breathing", 260, { showParticles: false });
        p.addEffect("night_vision", 260, { showParticles: false });
      } catch {
      }
    }
  }
  if (st >= 3 && isDay()) {
    let sky = true;
    try {
      sky = !overworld().getBlockFromRay(p.getHeadLocation(), { x: 0, y: 1, z: 0 }, { maxDistance: 40 });
    } catch {
    }
    if (sky) {
      try {
        p.addEffect("weakness", 60, { showParticles: false });
        if (st >= 4) p.addEffect("slowness", 60, { showParticles: false });
      } catch {
      }
    }
  }
  if (st >= 1 && Math.random() < 0.08 * st) {
    const k = 40 + st * 25;
    try {
      p.runCommand(`camera @s fade time 0.4 0.2 0.8 color ${k} 0 0`);
    } catch {
    }
  }
  if (st >= 1 && Math.random() < (st >= 3 ? 1 / 40 : 1 / 90)) playTo(p, "whisper", 0.8, 0.8);
  if (st >= 2 && Math.random() < 1 / 60) {
    try {
      p.addEffect("nausea", 100, { showParticles: false });
    } catch {
    }
  }
  if (st >= 4 && !isDay() && Math.random() < 1 / 30) playTo(p, "tide_breath", 0.8, 0.8);
}

// src/creatures.ts
var BRAINS = /* @__PURE__ */ new Map();
var START = { drowned: "rise", gatherer: "assemble", tide_mother: "rise", wake: "follow", leviathan: "rise" };
var LOOP = {
  drowned: { rise: "rise", stand: "idle", call: "call", turn: "turn", chase: "run", grab: "run", watch: "watch", sink: "sink" },
  gatherer: { assemble: "assemble", stalk: "walk", swipe: "walk" },
  tide_mother: { rise: "rise", loom: "idle", reach: "idle", sink: "sink" },
  wake: { follow: "swim", lunge: "follow", dive: "dive" },
  leviathan: { rise: "rise", roar: "idle", bite: "idle" }
};
function brain(e) {
  let b = BRAINS.get(e.id);
  if (!b) {
    const kind = e.typeId.replace(`${NS}:`, "");
    b = { kind, state: START[kind] ?? "idle", t: 0, life: 0, mem: {} };
    BRAINS.set(e.id, b);
  }
  return b;
}
function go(b, s) {
  b.state = s;
  b.t = 0;
}
function nearest(e, r) {
  return e.dimension.getPlayers({ location: e.location, maxDistance: r, closest: 1, excludeGameModes: ["spectator", "creative"] })[0];
}
function watchedBy(p, e, cos, h = 1) {
  const eye = p.getHeadLocation();
  const to = { x: e.location.x - eye.x, y: e.location.y + h - eye.y, z: e.location.z - eye.z };
  const l = Math.hypot(to.x, to.y, to.z);
  if (l < 1e-3) return true;
  const v = p.getViewDirection();
  return (to.x * v.x + to.y * v.y + to.z * v.z) / l > cos;
}
function groundY(x, y, z) {
  const dim = overworld();
  for (let yy = Math.floor(y) + 2; yy > Math.floor(y) - 6; yy--) {
    try {
      const b = dim.getBlock({ x: Math.floor(x), y: yy, z: Math.floor(z) });
      if (b && !b.isAir && !b.typeId.includes("hair") && !b.typeId.includes("vines") && !b.typeId.includes("skull") && !b.typeId.includes("deadbush")) {
        return b.typeId === `${NS}:blood` ? yy + 10 / 16 : yy + 1;
      }
    } catch {
      return y;
    }
  }
  return y;
}
function glide(e, tx, tz, speed, y, turn = 8) {
  const dx = tx - e.location.x, dz = tz - e.location.z, d = Math.hypot(dx, dz);
  const yaw0 = e.getRotation().y;
  let x = e.location.x, z = e.location.z, yaw = yaw0;
  if (d > 1e-3) {
    const s = Math.min(speed, d);
    x += dx / d * s;
    z += dz / d * s;
    yaw = yaw0 + clamp(wrapDeg(Math.atan2(dz, dx) * 180 / Math.PI - 90 - yaw0), -turn, turn);
  }
  const yy = y ?? groundY(x, e.location.y, z);
  try {
    e.teleport({ x, y: yy, z }, { rotation: { x: 0, y: yaw } });
  } catch {
  }
  return d;
}
function face(e, p, step, offset = 0) {
  const yaw0 = e.getRotation().y;
  const yaw = yaw0 + clamp(wrapDeg(Math.atan2(p.z - e.location.z, p.x - e.location.x) * 180 / Math.PI - 90 + offset - yaw0), -step, step);
  try {
    e.setRotation({ x: 0, y: yaw });
  } catch {
  }
}
function strike(p, e, dmg, blood2, pull = false) {
  try {
    p.applyDamage(dmg, { cause: "entityAttack", damagingEntity: e });
  } catch {
  }
  addBlood(p, blood2);
  const dx = p.location.x - e.location.x, dz = p.location.z - e.location.z, d = Math.hypot(dx, dz) || 1;
  try {
    const ride = p.getComponent("minecraft:riding");
    if (ride?.entityRidingOn) ride.entityRidingOn.getComponent("minecraft:rideable")?.ejectRider(p);
    p.applyKnockback(pull ? -dx / d : dx / d, pull ? -dz / d : dz / d, 0.7, pull ? -0.3 : 0.45);
  } catch {
  }
}
function prey(p) {
  return ps(p).blood < 75;
}
var FLARES = /* @__PURE__ */ new Map();
var tick2 = 0;
function lightFlare(p) {
  FLARES.set(p.id, tick2 + 300);
  sfx(p.dimension, "flare", p.location, 1.5, 1);
  for (const e of p.dimension.getEntities({ type: `${NS}:tide_mother`, location: p.location, maxDistance: 30 })) driveOff(e);
  endHunt(p);
}
function flareNear(at2, r) {
  for (const p of players()) {
    if ((FLARES.get(p.id) ?? 0) > tick2 && Math.hypot(p.location.x - at2.x, p.location.z - at2.z) < r) return true;
  }
  return false;
}
function flareLeft(p) {
  return Math.max(0, (FLARES.get(p.id) ?? 0) - tick2);
}
function tickCreatures() {
  tick2++;
  const dim = overworld();
  for (const p of players()) {
    if ((FLARES.get(p.id) ?? 0) > tick2 && tick2 % 2 === 0) {
      const h = p.getHeadLocation(), v = p.getViewDirection();
      try {
        dim.spawnParticle("minecraft:basic_flame_particle", { x: h.x + v.x * 0.6, y: h.y - 0.3, z: h.z + v.z * 0.6 });
      } catch {
      }
      try {
        dim.spawnParticle("minecraft:lava_particle", { x: h.x + v.x * 0.6, y: h.y - 0.2, z: h.z + v.z * 0.6 });
      } catch {
      }
    }
  }
  for (const e of dim.getEntities({ families: [NS] })) {
    const kind = e.typeId.replace(`${NS}:`, "");
    if (START[kind] === void 0 || e.hasTag("scripted")) continue;
    const b = brain(e);
    b.t++;
    b.life++;
    try {
      think(e, b);
    } catch (err) {
      console.warn(`[bloodsea2] ${kind}: ${err}`);
    }
    if (!e.isValid()) {
      BRAINS.delete(e.id);
      continue;
    }
    const loop = LOOP[kind]?.[b.state];
    if (loop && getAnim(e) !== loop && !b.mem.acting) setAnim(e, loop);
    if (b.life % 40 === 0 && !e.hasTag("fixed") && !nearest(e, 144)) {
      e.remove();
      BRAINS.delete(e.id);
    }
  }
}
function action(e, b, a, ticks3) {
  b.mem.acting = true;
  act(e, a);
  later(ticks3, () => {
    b.mem.acting = false;
  });
}
function think(e, b) {
  switch (b.kind) {
    case "drowned":
      return drowned(e, b);
    case "gatherer":
      return gatherer(e, b);
    case "tide_mother":
      return mother(e, b);
    case "wake":
      return wake(e, b);
  }
}
function drowned(e, b) {
  const p = nearest(e, 70);
  if (!p) return;
  const d = Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z);
  const fixed = e.hasTag("fixed");
  if (b.state !== "sink" && flareNear(e.location, 12)) {
    go(b, "sink");
    sfx(e.dimension, "drowned_scream", e.location, 2, 1.3);
    return;
  }
  switch (b.state) {
    case "rise":
      if (b.t > 40) go(b, "stand");
      break;
    case "stand":
      if (!watchedBy(p, e, 0.6)) face(e, p.location, 4, 180);
      if (!fixed && (b.mem.cool = (b.mem.cool ?? 60) - 1) <= 0 && d < 34 && d > 8) {
        go(b, "call");
        b.mem.cool = 200 + Math.random() * 200;
      }
      if (d < (fixed ? 4.5 : 6.5) && prey(p)) go(b, "turn");
      if (!fixed && b.life > 2400 && d > 40) go(b, "sink");
      break;
    case "call":
      if (b.t === 6) {
        sfx(e.dimension, "drowned_call", e.location, 2.2, rnd(0.9, 1.05));
        const others = players().filter((o) => o.id !== p.id);
        const name = others.length ? others[Math.floor(Math.random() * others.length)].name : p.name;
        for (const q of players()) if (Math.hypot(q.location.x - e.location.x, q.location.z - e.location.z) < 40)
          voice(q, name, others.length ? "...Over here! Quick! / Buraya! \xC7abuk!" : "...It's me. Come here. / Benim. Buraya gel.");
      }
      if (d < 6.5 && prey(p)) go(b, "turn");
      else if (b.t > 60) go(b, "stand");
      break;
    case "turn":
      if (b.t === 1) sfx(e.dimension, "drowned_turn", e.location, 2, 1);
      if (b.t === 16) {
        face(e, p.location, 360);
        go(b, "chase");
        action(e, b, "scream", 24);
        sfx(e.dimension, "drowned_scream", e.location, 3, rnd(0.9, 1.05));
        if (d < 7) scare(p);
      }
      break;
    case "chase":
      glide(e, p.location.x, p.location.z, 0.27);
      if (b.t % 9 === 0) sfx(e.dimension, "drowned_step", e.location, 1, rnd(0.8, 1));
      if (d < 1.9) {
        go(b, "grab");
        action(e, b, "grab", 14);
      }
      if (b.t > 320 || d > 40 || !prey(p)) go(b, fixed ? "stand" : "sink");
      break;
    case "grab":
      face(e, p.location, 20);
      if (b.t === 7 && d < 2.8) strike(p, e, 6, 8, true);
      if (b.t > 22) go(b, fixed ? "stand" : Math.random() < 0.33 ? "sink" : "chase");
      break;
    case "watch":
      face(e, p.location, 8);
      if (watchedBy(p, e, 0.97)) b.mem.watched = (b.mem.watched ?? 0) + 1;
      if ((b.mem.watched ?? 0) > 25 || b.t > 700) go(b, "sink");
      break;
    case "sink":
      if (b.t === 1) sfx(e.dimension, "blood_splash", e.location, 1.2, 0.6);
      try {
        e.teleport({ x: e.location.x, y: e.location.y - 0.05, z: e.location.z });
      } catch {
      }
      if (b.t > 40) e.remove();
      break;
  }
}
function alertAll(p) {
  for (const e of p.dimension.getEntities({ families: [NS], location: p.location, maxDistance: 80 })) {
    const b = BRAINS.get(e.id);
    if (!b) continue;
    if (b.kind === "drowned" && ["stand", "call", "watch", "rise"].includes(b.state)) {
      go(b, "chase");
      action(e, b, "scream", 24);
    }
    if (b.kind === "gatherer") {
      b.mem.heard = { x: p.location.x, z: p.location.z };
      b.mem.heardAt = b.life;
    }
  }
}
function scare(p) {
  try {
    p.runCommand("camera @s fade time 0.05 0.25 0.3 color 20 0 0");
  } catch {
  }
}
function gatherer(e, b) {
  const p = nearest(e, 140);
  if (!p) return;
  const isle = ws();
  switch (b.state) {
    case "assemble":
      if (b.t === 2) sfx(e.dimension, "gatherer_assemble", e.location, 3, 0.9);
      if (b.t === 85) {
        go(b, "stalk");
        action(e, b, "roar", 48);
        sfx(e.dimension, "gatherer_roar", e.location, 4, 0.8);
      }
      break;
    case "stalk": {
      const fresh = b.life - (b.mem.heardAt ?? -9999) < 100;
      let goal = fresh ? b.mem.heard : b.mem.roam;
      if (!goal || !fresh && Math.hypot(goal.x - e.location.x, goal.z - e.location.z) < 2) {
        const a = Math.random() * Math.PI * 2, r = Math.random() * 45;
        const c = b.mem.home ?? { x: e.location.x, z: e.location.z };
        b.mem.home = c;
        goal = b.mem.roam = { x: c.x + Math.cos(a) * r, z: c.z + Math.sin(a) * r };
      }
      glide(e, goal.x, goal.z, fresh ? 0.17 : 0.05);
      if (b.t % (fresh ? 14 : 30) === 0) sfx(e.dimension, "gatherer_step", e.location, 1.6, rnd(0.8, 1));
      const pd = Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z);
      const v = p.getVelocity();
      const still = p.isSneaking || Math.hypot(v.x, v.z) < 0.02;
      if (pd < 4.4 && !still && b.t > 10) {
        go(b, "swipe");
        action(e, b, "swipe", 32);
        sfx(e.dimension, "gatherer_swipe", e.location, 2, 0.8);
      }
      break;
    }
    case "swipe":
      face(e, p.location, 10);
      if (b.t === 13 && Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z) < 6) strike(p, e, 9, 8);
      if (b.t > 34) go(b, "stalk");
      break;
  }
}
function noise(p, r) {
  for (const e of p.dimension.getEntities({ type: `${NS}:gatherer`, location: p.location, maxDistance: r })) {
    const b = brain(e);
    b.mem.heard = { x: p.location.x, z: p.location.z };
    b.mem.heardAt = b.life;
  }
}
var HUNTS = /* @__PURE__ */ new Map();
function mother(e, b) {
  const p = b.mem.prey && world3.getEntity(b.mem.prey) || nearest(e, 60);
  try {
    e.teleport({ x: e.location.x, y: SEA_Y + 0.2, z: e.location.z });
  } catch {
  }
  if (!p) {
    if (b.state !== "sink") go(b, "sink");
  }
  if (b.state !== "sink" && flareNear(e.location, 18)) {
    driveOff(e);
    return;
  }
  switch (b.state) {
    case "rise":
      if (p) face(e, p.location, 2);
      if (b.t === 2) sfx(e.dimension, "tide_rise", e.location, 5, 0.85);
      if (b.t > 50) go(b, "loom");
      break;
    case "loom": {
      if (!p) return;
      face(e, p.location, 3);
      if (!onBlood(p)) {
        driveOff(e);
        return;
      }
      const d = Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z);
      if (d > 4) glide(e, p.location.x, p.location.z, 0.09, SEA_Y + 0.2, 3);
      if (b.t === 10) sfx(e.dimension, "tide_breath", e.location, 3, 0.9);
      if (d < 7 && b.t > 20) {
        go(b, "reach");
        action(e, b, "reach", 30);
        sfx(e.dimension, "tide_scream", e.location, 5, 1);
      }
      if (b.t > 260) go(b, "sink");
      break;
    }
    case "reach":
      if (!p) return;
      face(e, p.location, 10);
      if (b.t === 12 && Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z) < 8.5 && onBlood(p)) {
        strike(p, e, 9, 20, true);
        scare(p);
      }
      if (b.t > 30) go(b, "sink");
      break;
    case "sink":
      try {
        e.teleport({ x: e.location.x, y: e.location.y - 0.08, z: e.location.z });
      } catch {
      }
      if (b.t > 70) e.remove();
      break;
  }
}
function driveOff(e) {
  const b = brain(e);
  if (b.state === "sink") return;
  act(e, "scream");
  sfx(e.dimension, "tide_scream", e.location, 5, 0.9);
  go(b, "sink");
}
function endHunt(p, said = false) {
  const h = HUNTS.get(p.id);
  if (!h || h.t === 0 && !h.hair.length) return;
  if (h.mother?.isValid()) driveOff(h.mother);
  if (said && h.t >= 3) say(p, "t.land");
  h.mother = void 0;
  h.t = 0;
  h.cool = 25;
}
function tide(p) {
  const h = HUNTS.get(p.id) ?? { t: 0, cool: 0, hair: [] };
  HUNTS.set(p.id, h);
  const dim = overworld();
  if (h.cool > 0) {
    h.cool--;
    for (let k = 0; k < 24 && h.hair.length; k++) {
      const q = h.hair.pop();
      cmd(dim, `setblock ${q.x} ${q.y} ${q.z} air replace ${NS}:hair_mat`);
    }
    return;
  }
  if (!onBlood(p)) {
    if (h.t > 0) endHunt(p, true);
    return;
  }
  h.t++;
  if (h.t === 3) {
    card(p, "reef");
    say(p, "t.hair");
  }
  const v = p.getViewDirection();
  const bl = Math.hypot(v.x, v.z) || 1;
  const back = { x: -v.x / bl, z: -v.z / bl };
  if (h.t >= 3 && h.t < 11) {
    const reach = 14 - (h.t - 3) * 1.5;
    for (let k = 0; k < 18; k++) {
      const a = Math.atan2(back.z, back.x) + (Math.random() - 0.5) * (1.2 + h.t * 0.25);
      const r = reach + Math.random() * 6;
      const q = { x: Math.floor(p.location.x + Math.cos(a) * r), y: SEA_Y + 1, z: Math.floor(p.location.z + Math.sin(a) * r) };
      if (blockAt({ x: q.x, y: SEA_Y, z: q.z }) === `${NS}:blood` && blockAt(q) === "minecraft:air") {
        cmd(dim, `setblock ${q.x} ${q.y} ${q.z} ${NS}:hair_mat`);
        h.hair.push(q);
      }
    }
    sfx(dim, "hair_spread", { x: p.location.x + back.x * reach, y: SEA_Y + 1, z: p.location.z + back.z * reach }, 1.5, 0.8 + h.t * 0.04);
  }
  if (h.t === 10 && !h.mother?.isValid()) {
    try {
      const m = dim.spawnEntity(`${NS}:tide_mother`, { x: p.location.x + back.x * 9, y: SEA_Y + 0.2, z: p.location.z + back.z * 9 });
      brain(m).mem.prey = p.id;
      h.mother = m;
    } catch {
    }
  }
  if (h.t > 30) endHunt(p);
}
function wake(e, b) {
  const p = nearest(e, 110);
  if (!p) return;
  const v = p.getViewDirection();
  const vl = Math.hypot(v.x, v.z) || 1;
  const behind = { x: p.location.x - v.x / vl * 10, z: p.location.z - v.z / vl * 10 };
  switch (b.state) {
    case "follow": {
      const d = glide(e, behind.x, behind.z, 0.2, SEA_Y - 0.3, 4);
      if (b.t % 30 === 0) sfx(e.dimension, "wake_swim", e.location, 1.2, rnd(0.8, 1));
      if (d < 3 && b.t > 200 && Math.random() < 0.02) {
        go(b, "lunge");
        action(e, b, "lunge", 40);
        sfx(e.dimension, "wake_lunge", e.location, 3, 0.9);
      }
      if (b.t > 1600) go(b, "dive");
      break;
    }
    case "lunge":
      face(e, p.location, 12);
      if (b.t === 16 && Math.hypot(p.location.x - e.location.x, p.location.z - e.location.z) < 7) strike(p, e, 7, 10);
      if (b.t > 40) go(b, "dive");
      break;
    case "dive":
      try {
        e.teleport({ x: e.location.x, y: e.location.y - 0.06, z: e.location.z });
      } catch {
      }
      if (b.t > 50) e.remove();
      break;
  }
}
var eyeT = 0;
var eyeNext = 25;
var eyeOpen = 0;
var eyeAnim = 0;
var MARKED = /* @__PURE__ */ new Map();
function sunDir() {
  const t = world3.getTimeOfDay() % 24e3;
  const a = (t - 6e3) / 24e3 * Math.PI * 2;
  return { x: -Math.sin(a), y: Math.cos(a), z: 0 };
}
function tickEye() {
  if (eyeAnim <= 0 || tick2 % 2) return;
  eyeAnim--;
  const open = clamp(Math.min((240 - eyeAnim * 2) / 40, eyeAnim * 2 / 30), 0, 1);
  for (const p of players()) {
    if (regionAt(p.location) !== "eye") continue;
    const d = sunDir();
    const dir = d.y > -0.05 ? d : { x: -d.x, y: -d.y, z: 0 };
    const e = p.getHeadLocation();
    const vars = new MolangVariableMap();
    vars.setFloat("variable.open", open);
    vars.setFloat("variable.size", 7.2);
    try {
      p.dimension.spawnParticle(`${NS}:watcher`, { x: e.x + dir.x * 28, y: e.y + dir.y * 28, z: e.z + dir.z * 28 }, vars);
    } catch {
    }
  }
}
function watcherSecond() {
  const on = players().filter((p) => regionAt(p.location) === "eye" && p.getGameMode() !== "creative");
  if (!on.length || ws().lit.eye) {
    eyeT = 0;
    if (!ws().lit.eye) eyeNext = 25;
    return;
  }
  const dim = overworld();
  if (eyeOpen > 0) {
    eyeOpen--;
    for (const p of on) {
      if (MARKED.has(p.id)) continue;
      let sky = true;
      try {
        const h = p.getHeadLocation();
        sky = !dim.getBlockFromRay(h, { x: 0, y: 1, z: 0 }, { maxDistance: 40 });
      } catch {
      }
      if (sky) mark(p);
    }
    return;
  }
  if (++eyeT < eyeNext) return;
  eyeT = 0;
  eyeNext = 50 + Math.floor(Math.random() * 40);
  for (const p of on) {
    sfx(dim, "horn", { x: p.location.x, y: p.location.y + 30, z: p.location.z }, 6, 0.6);
    try {
      p.onScreenDisplay.setTitle({ rawtext: [{ text: "\xA74" }, { translate: "hud.bs2.eyewarn" }] }, { fadeInDuration: 2, stayDuration: 70, fadeOutDuration: 10, subtitle: " " });
    } catch {
    }
    card(p, "eye");
  }
  later(80, () => {
    eyeOpen = 12;
    eyeAnim = 120;
    for (const p of players()) if (regionAt(p.location) === "eye") sfx(dim, "watcher_stare", { x: p.location.x, y: p.location.y + 20, z: p.location.z }, 3, 0.7);
  });
}
function mark(p) {
  MARKED.set(p.id, 60);
  try {
    p.addEffect("glowing", 1200, { showParticles: false });
  } catch {
  }
  addBlood(p, 10);
  scare(p);
  later(20, () => say(p, "t.marked"));
  for (let k = 0; k < 3; k++) later(40 + k * 30, () => {
    const d = drownedNear(p, 14, 22);
    if (d) {
      brain(d).state = "chase";
      brain(d).t = 0;
    }
  });
}
function marked(p) {
  return MARKED.has(p.id);
}
function spawnDrowned(x, y, z, yaw, fixed) {
  try {
    const e = overworld().spawnEntity(`${NS}:drowned`, { x, y, z });
    e.setRotation({ x: 0, y: yaw });
    if (fixed) {
      e.addTag("fixed");
      brain(e).state = "stand";
    }
    return e;
  } catch {
    return void 0;
  }
}
function drownedNear(p, rmin, rmax) {
  const v = p.getViewDirection();
  for (let k = 0; k < 16; k++) {
    const a = Math.atan2(-v.z, -v.x) + (Math.random() - 0.5) * 3;
    const r = rmin + Math.random() * (rmax - rmin);
    const x = p.location.x + Math.cos(a) * r, z = p.location.z + Math.sin(a) * r;
    const y = groundY(x, p.location.y + 4, z);
    if (y <= SURFACE + 0.5) continue;
    return spawnDrowned(x, y, z, Math.random() * 360, false);
  }
  return void 0;
}
function watchers(p) {
  const v = p.getViewDirection();
  const n = 3 + Math.floor(Math.random() * 3);
  for (let k = 0; k < n; k++) {
    const a = Math.atan2(v.z, v.x) + (k - n / 2) * 0.12;
    for (let r = 50; r > 24; r -= 3) {
      const x = p.location.x + Math.cos(a) * r, z = p.location.z + Math.sin(a) * r;
      const y = groundY(x, SEA_Y + 20, z);
      if (y <= SURFACE + 0.5) continue;
      const d = spawnDrowned(x, y, z, 0, false);
      if (d) {
        brain(d).state = "watch";
        brain(d).t = 0;
      }
      break;
    }
  }
}
function count(p, type, r) {
  return p.dimension.getEntities({ type: `${NS}:${type}`, location: p.location, maxDistance: r }).length;
}
function direct(p) {
  if (!running() || p.getGameMode() === "creative" || p.getGameMode() === "spectator") return;
  const st = ws().stage;
  if (st === "ending" || st === "rising" || st === "stomach") return;
  const reg = regionAt(p.location);
  const day = isDay();
  const m = MARKED.get(p.id);
  if (m !== void 0) {
    if (m <= 1) MARKED.delete(p.id);
    else {
      MARKED.set(p.id, m - 1);
      if (m % 5 === 0) alertAll(p);
    }
  }
  switch (reg) {
    case "wreck":
      if (!day && count(p, "drowned", 50) < (st === "wake" ? 2 : 3) && Math.random() < 1 / 8) drownedNear(p, 18, 30);
      break;
    case "bone": {
      if (st !== "wake" && count(p, "gatherer", 140) === 0) {
        const v = p.getViewDirection();
        const x = p.location.x + v.x * 34, z = p.location.z + v.z * 34;
        try {
          overworld().spawnEntity(`${NS}:gatherer`, { x, y: groundY(x, SEA_Y + 20, z), z });
        } catch {
        }
      }
      if (!p.isSneaking && !p.getComponent("minecraft:riding")) {
        const v = p.getVelocity();
        if (Math.hypot(v.x, v.z) > 0.04) {
          const under = blockAt({ x: p.location.x, y: p.location.y - 0.5, z: p.location.z });
          if (under === "minecraft:bone_block" || under.includes("skull") || under.includes("ribs")) {
            sfx(p.dimension, "bone_crack", p.location, p.isSprinting ? 1.6 : 1, rnd(0.8, 1.2));
            noise(p, p.isSprinting ? 70 : 45);
            card(p, "bone");
          }
        }
      }
      if (!day && count(p, "drowned", 50) < 1 && Math.random() < 1 / 30) drownedNear(p, 20, 30);
      break;
    }
    case "reef":
      tide(p);
      break;
    case "eye":
      if (!day && count(p, "drowned", 50) < 2 && Math.random() < 1 / 20) drownedNear(p, 18, 30);
      break;
    default:
      if (!day && onBlood(p) && count(p, "wake", 110) === 0 && Math.random() < 1 / 30) {
        const v = p.getViewDirection();
        try {
          overworld().spawnEntity(`${NS}:wake`, { x: p.location.x - v.x * 34, y: SEA_Y - 0.3, z: p.location.z - v.z * 34 });
        } catch {
        }
      }
  }
  if (reg !== "reef") endHunt(p);
}

// src/story.ts
import { world as world4, ItemStack } from "./mc-server.mjs";
function ticks(...keys) {
  let t = 0;
  for (const k of keys) t += (LINES[k]?.[1] ?? 60) + 10;
  return t;
}
function lines(gap, ...keys) {
  let t = 0;
  for (const k of keys) {
    later(t + 1, () => sayAll(k));
    t += (LINES[k]?.[1] ?? 60) + gap;
  }
}
function radio(...keys) {
  for (const p of players()) playTo(p, "radio_on", 0.9, 1);
  later(14, () => lines(10, ...keys));
}
function obj(key, arg = "") {
  const w = ws();
  w.obj = key;
  w.objArg = arg;
  saveWs();
  for (const p of players()) showObjective(p);
}
function stage2(s) {
  ws().stage = s;
  saveWs();
  console.warn(`[bloodsea2] stage -> ${s}`);
}
function start() {
  const w = ws();
  if (w.stage !== "") return;
  const sp = world4.getDefaultSpawnLocation();
  w.ox = Math.floor(sp.x / 16) * 16;
  w.oz = Math.floor(sp.z / 16) * 16 + 2048;
  stage2("wake");
  queueIslands();
  try {
    world4.setTimeOfDay(23200);
  } catch {
  }
  obj("wake");
  for (const p of players()) arrive(p);
}
function arrive(p) {
  welcome(p, () => {
    title(p, { translate: "bs2.wake.title" }, { translate: "bs2.wake.sub" });
    const hold = at({ x: -3.5, y: SEA_Y + 40, z: 26.5 });
    try {
      p.teleport(hold);
    } catch {
    }
    try {
      p.addEffect("slow_falling", 2e5, { showParticles: false });
      p.addEffect("blindness", 2e5, { showParticles: false });
    } catch {
    }
    const wait = (n) => {
      if (!p.isValid()) return;
      if (!islandsReady("wreck") && n < 400) {
        try {
          p.teleport(hold);
        } catch {
        }
        later(20, () => wait(n + 1));
        return;
      }
      land(p);
    };
    wait(0);
  });
}
function land(p) {
  const i = players().indexOf(p);
  const spot = groundNear(at({ x: -3.5 + i % 4 * 2.2, y: SEA_Y + 40, z: 26.5 - Math.floor(i / 4) * 2 }));
  try {
    p.teleport(spot, { rotation: { x: 10, y: 150 } });
  } catch {
  }
  try {
    p.removeEffect("slow_falling");
    p.removeEffect("blindness");
  } catch {
  }
  cmd(p, `spawnpoint @s ${Math.floor(spot.x)} ${Math.floor(spot.y)} ${Math.floor(spot.z)}`);
  cmd(p, "camera @s fade time 0.1 2.5 3 color 0 0 0");
  try {
    p.addEffect("nausea", 120, { showParticles: false });
    p.addEffect("slowness", 140, { amplifier: 2, showParticles: false });
  } catch {
  }
  give(p, `${NS}:radio_item`, 1);
  give(p, "minecraft:bread", 4);
  pip();
  if (ws().stage === "wake" && !flag("woke")) {
    once("woke");
    later(120, () => lines(20, "w.1", "w.2"));
    later(120 + ticks("w.1", "w.2") + 30, () => {
      if (!flag("radio")) {
        sayAll("w.3");
        obj("radio");
      }
    });
  } else later(60, () => {
    say(p, "w.join");
    showObjective(p);
  });
  later(900, () => {
    const s = ps(p);
    if (s.app || !p.isValid()) return;
    s.app = true;
    savePs(p);
    try {
      p.sendMessage({ rawtext: [{ text: "\xA77" }, { translate: "bs2.app.by" }, { text: " \xA7eplay.google.com/store/apps/details?id=com.kyvix.photoeditor" }] });
    } catch {
    }
  });
}
function give(p, item, n) {
  try {
    p.getComponent("minecraft:inventory").container?.addItem(new ItemStack(item, n));
  } catch {
  }
}
function pip() {
  const dim = overworld();
  const found = dim.getEntities({ type: `${NS}:pip` })[0];
  if (found) return found;
  try {
    return dim.spawnEntity(`${NS}:pip`, groundNear(at({ x: -8.5, y: SEA_Y + 20, z: 33.5 })));
  } catch {
    return void 0;
  }
}
function useBlock(p, b) {
  if (!running()) return;
  const t = b.typeId;
  if (t === `${NS}:radio`) return onRadio(p);
  if (t === `${NS}:oil_can`) return onOil(p, b.location);
  if (t === `${NS}:lamp`) return onLamp(p, b.location);
  if (t === `${NS}:water_tank`) return drink(p);
  if (t === `${NS}:heart_flesh` && ws().stage === "stomach") {
    const held = p.getComponent("minecraft:inventory").container?.getItem(p.selectedSlotIndex);
    if (held?.typeId === `${NS}:flame`) ending("shore", p);
    else {
      sfx(p.dimension, "lev_heartbeat", b.location, 3, 1.2);
      try {
        p.onScreenDisplay.setActionBar({ translate: "bs2.bar.heart" });
      } catch {
      }
    }
    return;
  }
  if (ws().stage === "stomach" && same(b.location, at(PLACES.room))) return ending("white", p);
}
function onRadio(p) {
  if (once("radio")) {
    const keys = ["a.1", "a.2", "a.3", "a.4", "a.5", "a.6", "a.7"];
    radio(...keys);
    later(ticks(...keys) + 20, () => {
      if (ws().stage === "wake" && !ws().lit.wreck) obj("oil", `\xA7e${ws().oil.wreck ?? 0}/3`);
      for (const q of players()) {
        give(q, `${NS}:flare`, 3);
        card(q, "lighthouse");
      }
      later(320, () => cardAll("flare"));
    });
    return;
  }
  const w = ws();
  const n = ISLES.filter((i) => w.lit[i]).length;
  const k = w.stage === "wake" ? "r.wake" : w.stage === "lights" ? `r.lights${Math.min(3, n)}` : w.stage === "deep" ? "r.deep" : "r.static";
  if (once("radio_" + Math.floor(Date.now() / 15e3))) radio(k);
}
function onOil(p, pos) {
  const r = rel(pos);
  const o = PLACES.oil.find((c) => c.x === Math.floor(r.x) && c.z === Math.floor(r.z));
  cmd(overworld(), `setblock ${Math.floor(pos.x)} ${Math.floor(pos.y)} ${Math.floor(pos.z)} air`);
  sfx(p.dimension, "blood_splash", pos, 0.8, 1.4);
  if (!o) return;
  const w = ws();
  const key = `${o.x},${o.z}`;
  if (w.taken[key]) return;
  w.taken[key] = true;
  w.oil[o.isle] = (w.oil[o.isle] ?? 0) + 1;
  saveWs();
  const n = w.oil[o.isle];
  for (const q of players()) {
    try {
      q.sendMessage({ translate: `hud.${NS}.oil`, with: [p.name, String(n)] });
    } catch {
    }
  }
  if (n >= 3) {
    sayAll("t.oil3");
    obj("lamp", `isle.${o.isle}`);
  } else refreshObj();
}
function onLamp(p, pos) {
  const r = rel(pos);
  const isle = ISLES.find((i) => Math.abs(PLACES.lamps[i].x - Math.floor(r.x)) <= 1 && Math.abs(PLACES.lamps[i].z - Math.floor(r.z)) <= 1);
  if (!isle || ws().lit[isle]) return;
  if (!flag("radio")) {
    say(p, "t.lamp_cold");
    return;
  }
  if ((ws().oil[isle] ?? 0) < 3) {
    try {
      p.onScreenDisplay.setActionBar({ translate: "bs2.bar.need_oil", with: [String(ws().oil[isle] ?? 0)] });
    } catch {
    }
    return;
  }
  light(isle);
}
function light(isle) {
  const w = ws();
  w.lit[isle] = true;
  saveWs();
  const lp = at(PLACES.lamps[isle]);
  const dim = overworld();
  cmd(dim, `setblock ${lp.x} ${lp.y} ${lp.z} ${NS}:lamp ["${NS}:lit"=true]`);
  sfx(dim, "lamp_light", lp, 3, 1);
  beam(isle);
  const n = ISLES.filter((i) => w.lit[i]).length;
  for (const p of players()) {
    title(p, { translate: "bs2.title.lit", with: [String(n), "4"] }, { translate: `isle.${isle}` });
    addBlood(p, -10);
  }
  if (isle === "wreck" && w.stage === "wake") {
    stage2("lights");
    const keys = ["l.1", "l.2", "l.3", "l.4", "l.5"];
    later(80, () => radio(...keys));
    later(80 + ticks(...keys) + 30, () => {
      refreshObj();
      raftAtWreck();
      cardAll("raft");
    });
    return;
  }
  if (n >= 4) {
    later(100, deep);
    return;
  }
  later(80, () => {
    radio(`l.lit${Math.min(3, n)}`);
    refreshObj();
  });
}
function beam(isle) {
  const dim = overworld();
  const lp = at(PLACES.lamps[isle]);
  for (const e of dim.getEntities({ type: `${NS}:beam`, location: lp, maxDistance: 3 })) return e;
  try {
    const e = dim.spawnEntity(`${NS}:beam`, { x: lp.x + 0.5, y: lp.y + 0.5, z: lp.z + 0.5 });
    e.addTag(isle);
    return e;
  } catch {
    return void 0;
  }
}
function crossBeams() {
  const deepAt = at(PLACES.deep);
  for (const i of ISLES) {
    const e = beam(i);
    if (!e) continue;
    setAnim(e, "hold");
    const dx = deepAt.x - e.location.x, dz = deepAt.z - e.location.z;
    try {
      e.setRotation({ x: 0, y: -Math.atan2(dx, dz) * 180 / Math.PI });
    } catch {
    }
  }
}
function refreshObj() {
  const w = ws();
  if (w.stage === "wake") {
    obj("oil", `\xA7e${w.oil.wreck ?? 0}/3`);
    return;
  }
  if (w.stage !== "lights") return;
  obj("lights", ["bone", "reef", "eye"].map((i) => w.lit[i] ? "\xA7a\u2714" : `\xA7e${w.oil[i] ?? 0}/3`).join("|"));
}
function raftAtWreck() {
  const dim = overworld();
  const p = at({ x: -6.5, y: SEA_Y, z: 52.5 });
  if (dim.getEntities({ type: `${NS}:raft`, location: p, maxDistance: 40 }).length) return;
  try {
    dim.spawnEntity(`${NS}:raft`, { x: p.x, y: SEA_Y + 0.7, z: p.z });
  } catch {
  }
}
function deep() {
  stage2("deep");
  crossBeams();
  queueStomach();
  for (const p of players()) give(p, `${NS}:flame`, 1);
  radio("d.1", "d.2", "d.3");
  const t = ticks("d.1", "d.2", "d.3") + 40;
  later(t, () => {
    for (const p of players()) playTo(p, "radio_on", 1, 0.7);
    later(20, () => sayAll("d.elias"));
  });
  later(t + 150, () => radio("d.4", "d.5", "d.6"));
  later(t + 150 + ticks("d.4", "d.5", "d.6") + 20, () => {
    obj("deep");
    cardAll("flame");
  });
}
function rise() {
  stage2("rising");
  const dim = overworld();
  for (const p of players()) {
    cmd(p, "camera @s shake add 0.6 12 positional");
    try {
      p.addEffect("darkness", 260, { showParticles: false });
    } catch {
    }
    say(p, "s.1");
  }
  later(60, () => {
    const deepAt = at(PLACES.deep);
    const near = players().sort((a, b) => Math.hypot(a.location.x - deepAt.x, a.location.z - deepAt.z) - Math.hypot(b.location.x - deepAt.x, b.location.z - deepAt.z))[0];
    if (!near) return;
    const v = near.getViewDirection();
    const vl = Math.hypot(v.x, v.z) || 1;
    const pos = { x: near.location.x + v.x / vl * 26, y: SEA_Y, z: near.location.z + v.z / vl * 26 };
    let lev;
    try {
      lev = dim.spawnEntity(`${NS}:leviathan`, pos);
      lev.addTag("scripted");
      lev.setRotation({ x: 0, y: Math.atan2(near.location.z - pos.z, near.location.x - pos.x) * 180 / Math.PI - 90 });
    } catch {
    }
    setAnim(lev, "rise");
    sfx(dim, "lev_rise", pos, 10, 0.8);
    later(110, () => {
      setAnim(lev, "roar");
      sfx(dim, "lev_roar", pos, 12, 0.8);
      sayAll("s.2");
    });
    later(200, () => {
      setAnim(lev, "bite");
      sfx(dim, "lev_bite", pos, 12, 0.7);
    });
    later(218, () => {
      for (const p of players()) {
        cmd(p, "camera @s fade time 0.15 10 3 color 0 0 0");
        playTo(p, "swallow", 2, 1);
      }
    });
    later(240, () => {
      try {
        lev?.remove();
      } catch {
      }
    });
    later(260, enterStomach);
  });
}
var stomachT = 0;
function enterStomach() {
  if (!stomachReady()) {
    later(20, enterStomach);
    return;
  }
  stage2("stomach");
  stomachT = 0;
  for (const p of players()) inStomach(p);
  const dim = overworld();
  const room = at(PLACES.room);
  const c = pip();
  if (c) {
    try {
      c.teleport({ x: room.x - 1.5, y: room.y + 0.6, z: room.z - 2.5 });
      setAnim(c, "sleep");
      c.addTag("scripted");
    } catch {
    }
  }
  try {
    const e = dim.spawnEntity(`${NS}:elias`, { x: room.x + 0.5, y: room.y + 0.8, z: room.z - 1.5 });
    e.setRotation({ x: 0, y: 90 });
    setAnim(e, "sit");
  } catch {
  }
  const l = at(PLACES.landing);
  for (let k = 0; k < 3; k++) spawnDrowned(l.x + 52 + k * 4, l.y, l.z + (k - 1) * 5, k * 120, true);
  obj("stomach");
  later(80, () => lines(20, "m.1", "m.2"));
  later(400, () => cardAll("stomach"));
}
function inStomach(p) {
  const l = at(PLACES.landing);
  try {
    p.teleport({ x: l.x + Math.random() * 2, y: l.y + 0.2, z: l.z + 0.5 }, { rotation: { x: 20, y: -90 } });
  } catch {
  }
  cmd(p, `spawnpoint @s ${Math.floor(l.x)} ${Math.floor(l.y)} ${Math.floor(l.z)}`);
  cmd(p, "camera @s fade time 0.1 2 4 color 0 0 0");
  try {
    p.addEffect("nausea", 160, { showParticles: false });
  } catch {
  }
  cmd(p, `fog @s push ${NS}:fog_close ${NS}_stomach`);
}
function stomachSecond() {
  stomachT++;
  const dim = overworld();
  const l = rel(at(PLACES.landing)), room = PLACES.room, heart = PLACES.heart, pool = PLACES.pool;
  const wave = Math.min(room.x - 6 - l.x, (stomachT - 60) * 1);
  if (stomachT % 45 === 0) for (const p of players()) {
    cmd(p, "camera @s shake add 0.4 2 positional");
    playTo(p, "stomach", 2, 0.75);
  }
  if (stomachT % 4 === 0) sfx(dim, "lev_heartbeat", at(heart), 3, 0.9);
  if (stomachT === 60) sayAll("m.wave");
  for (const p of players()) {
    const r = rel(p.location);
    const x = r.x - l.x;
    if (wave > 0 && x < wave) {
      try {
        p.applyDamage(3);
      } catch {
      }
      addBlood(p, 4);
      try {
        p.onScreenDisplay.setActionBar({ translate: "bs2.bar.acid" });
      } catch {
      }
    }
    if (Math.abs(r.x - room.x) < 7 && r.z < room.z + 12 && once("white_room")) {
      sayAll("m.white");
      sfx(dim, "monitor_beep", at(room), 1.5, 1);
    }
    if (r.x > heart.x - 20 && once("heart")) {
      sayAll("m.heart");
      later((LINES["m.heart"]?.[1] ?? 60) + 20, () => cardAll("end"));
    }
    if (Math.abs(r.x - pool.x - 0.5) < 3.2 && Math.abs(r.z - pool.z - 0.5) < 3.2 && r.y < pool.y + 1.2) {
      if (blood(p) >= 100) ending("tide", p);
      else {
        try {
          p.applyDamage(2);
          p.onScreenDisplay.setActionBar({ translate: "bs2.bar.pool", with: [String(Math.round(blood(p)))] });
        } catch {
        }
      }
    }
  }
  if (stomachT % 2 === 0) sfx(dim, "monitor_beep", at(room), 0.7, 1);
}
function talkElias(p) {
  const w = ws();
  const n = w.elias ?? 0;
  w.elias = n + 1;
  saveWs();
  const k = n === 0 ? "e.1" : n === 1 ? "e.2" : n === 2 ? "e.3" : "e.4";
  sayAll(k);
  if (n === 0) later((LINES[k]?.[1] ?? 60) + 30, () => cardAll("elias"));
}
function ending(id, by) {
  if (!once("ended")) return;
  const w = ws();
  w.ending = id;
  stage2("ending");
  console.warn(`[bloodsea2] ending ${id} by ${by.name}`);
  const rgb = id === "tide" ? "90 0 0" : "240 240 235";
  for (const p of players()) {
    if (id === "shore") {
      cmd(p, "camera @s shake add 0.8 6 positional");
      sfx(p.dimension, "lev_roar", p.location, 4, 0.6);
      say(p, "x.shore0");
    } else if (id === "white") say(p, "x.white0");
    else {
      sfx(p.dimension, "tide_rise", p.location, 2, 0.8);
      say(p, "x.tide0");
    }
    cmd(p, `camera @s fade time 5 6 2 color ${rgb}`);
  }
  later(130, () => {
    for (const p of players()) {
      cmd(p, `fog @s remove ${NS}_stomach`);
      const sp = world4.getDefaultSpawnLocation();
      try {
        const y = p.dimension.getTopmostBlock({ x: sp.x, z: sp.z })?.location.y ?? 80;
        p.teleport({ x: sp.x + 0.5, y: y + 1, z: sp.z + 0.5 });
      } catch {
      }
      cmd(p, `spawnpoint @s ${Math.floor(sp.x)} ${Math.floor(sp.y)} ${Math.floor(sp.z)}`);
      if (id === "shore") try {
        world4.setTimeOfDay(23300);
      } catch {
      }
      const s = ps(p);
      s.endings = s.endings ?? {};
      s.endings[id] = true;
      savePs(p);
      later(60, () => endingCard(p, id, Object.keys(s.endings).length, () => {
        if (id === "shore") {
          playTo(p, "radio_on", 1, 1);
          later(30, () => say(p, "x.shore_after"));
        }
      }));
    }
    stage2("done");
  });
}
function storySecond() {
  const w = ws();
  if (!running()) return;
  const dim = overworld();
  if (w.stage === "wake" && !flag("radio") && Math.floor(Date.now() / 1e3) % 12 === 0) sfx(dim, "radio_static", at(PLACES.radio), 2.5, 1);
  if (w.stage === "wake" || w.stage === "lights") for (const o of PLACES.oil) {
    if (w.taken[`${o.x},${o.z}`]) continue;
    const q = at(o);
    if (players().some((p) => Math.hypot(p.location.x - q.x, p.location.z - q.z) < 40) && Math.random() < 0.5)
      try {
        dim.spawnParticle(`${NS}:glint`, { x: q.x + 0.5, y: q.y + 0.9, z: q.z + 0.5 });
      } catch {
      }
  }
  for (const p of players()) {
    if (p.location.y < SEA_Y - 140 && w.stage !== "stomach" && w.stage !== "ending") continue;
    const reg = regionAt(p.location);
    if ((w.stage === "lights" || w.stage === "deep") && reg !== "open" && reg !== "deep" && reg !== "wreck" && once("arrive_" + reg)) {
      radio("i." + reg);
      later(ticks("i." + reg) + 30, () => cardAll(reg));
    }
    if (w.stage === "deep") {
      const d = Math.hypot(p.location.x - at(PLACES.deep).x, p.location.z - at(PLACES.deep).z);
      if (d < 70 && once("rise")) rise();
      else if (d < 160 && Math.random() < 0.33) {
        cmd(p, "camera @s shake add 0.25 1 positional");
        sfx(dim, "lev_heartbeat", { x: p.location.x, y: p.location.y - 10, z: p.location.z }, 2, 0.6);
      }
    }
    if ((w.stage === "lights" || w.stage === "deep") && Math.random() < 1 / 150) {
      const k = Math.floor(Math.random() * 4);
      if (k === 0) {
        sfx(dim, "omen_bell", { x: p.location.x + 60, y: p.location.y, z: p.location.z }, 7, 0.95);
        later(50, () => say(p, "omen.bell"));
      } else if (k === 1) {
        playTo(p, "whisper", 1.2, 0.8);
        later(10, () => say(p, "omen.whisper"));
      } else if (k === 2 && regionAt(p.location) !== "open") {
        watchers(p);
        later(60, () => say(p, "omen.watchers"));
      } else {
        sfx(dim, "omen_moan", { x: p.location.x, y: p.location.y - 10, z: p.location.z }, 5, 0.9);
        cmd(p, "camera @s shake add 0.3 3 positional");
      }
    }
  }
  if (w.stage === "stomach") stomachSecond();
}
function radioItem(p) {
  const reg = regionAt(p.location);
  const hint = (reg === "wreck" || reg === "bone" || reg === "reef" || reg === "eye") && !ws().lit[reg] ? `obj.bs2.hint.${reg}` : void 0;
  radioForm(p, hint);
}
function onJoin(p) {
  const w = ws();
  if (w.stage === "") {
    later(60, start);
    return;
  }
  if (!running()) return;
  if (w.stage === "stomach") later(40, () => inStomach(p));
  else if (p.location.y < SEA_Y - 60) later(40, () => arrive(p));
  else later(40, () => showObjective(p));
  for (const i of ISLES) if (w.lit[i]) beam(i);
}
function onRespawn(p) {
  if (!running()) return;
  later(20, () => {
    if (ws().stage === "stomach") return;
    if (p.location.y < SEA_Y - 60) land(p);
    say(p, "t.died");
  });
}
function jump(p, s) {
  const w = ws();
  if (!running()) start();
  if (s === "lights") {
    w.flags.radio = true;
    w.oil.wreck = 3;
    saveWs();
    light("wreck");
  }
  if (s === "deep") {
    w.flags.radio = true;
    for (const i of ISLES) {
      w.oil[i] = 3;
      if (!w.lit[i]) {
        w.lit[i] = true;
        const lp = at(PLACES.lamps[i]);
        cmd(overworld(), `setblock ${lp.x} ${lp.y} ${lp.z} ${NS}:lamp ["${NS}:lit"=true]`);
        beam(i);
      }
    }
    saveWs();
    stage2("lights");
    deep();
  }
  if (s === "rise" && w.stage === "deep" && once("rise")) rise();
  if (s.startsWith("blood")) setBlood(p, Number(s.slice(5)) || 0);
}

// src/main.ts
var ticks2 = 0;
var REGION = /* @__PURE__ */ new Map();
function status(p) {
  if (!running() || p.location.y < 100) return void 0;
  const b = Math.round(blood(p));
  const col = b < 25 ? "\xA77" : b < 50 ? "\xA7c" : b < 75 ? "\xA74" : "\xA74\xA7l";
  const rows = [{ text: `${col}\u2764 ` }, { translate: "hud.bs2.blood" }, { text: ` ${b}\xA7r` }];
  const f = flareLeft(p);
  if (f > 0) rows.push({ text: "   \xA76\u2726 " }, { translate: "hud.bs2.flare" }, { text: ` ${Math.ceil(f / 20)}` });
  if (marked(p)) rows.push({ text: "   \xA74" }, { translate: "hud.bs2.marked" });
  return { rawtext: rows };
}
system3.runInterval(() => {
  ticks2++;
  tickClock();
  tickUi(status);
  tickTiles();
  tickCreatures();
  tickEye();
  if (ticks2 % 20 === 0) {
    keepSea();
    try {
      storySecond();
    } catch (e) {
      console.warn("[bloodsea2] story: " + e);
    }
    try {
      watcherSecond();
    } catch (e) {
      console.warn("[bloodsea2] watcher: " + e);
    }
    for (const p of players()) {
      if (!running()) continue;
      try {
        bloodSecond(p);
      } catch (e) {
        console.warn("[bloodsea2] blood: " + e);
      }
      try {
        direct(p);
      } catch (e) {
        console.warn("[bloodsea2] creatures: " + e);
      }
      const r = regionAt(p.location);
      if (p.location.y > 150 && REGION.get(p.id) !== r) {
        const was = REGION.get(p.id);
        REGION.set(p.id, r);
        if (was !== void 0 && r !== "open") title(p, { rawtext: [{ text: "\xA7c" }, { translate: `bs2.region.${r}` }] }, { translate: `bs2.region.${r}.sub` });
      }
    }
  }
  if (ticks2 % 5 === 0) {
    const dim = world5.getDimension("overworld");
    for (const r of dim.getEntities({ type: `${NS}:raft` })) {
      const v = r.getVelocity();
      setAnim(r, Math.hypot(v.x, v.z) > 0.02 ? "row" : "idle");
    }
    for (const c of dim.getEntities({ type: `${NS}:pip` })) pipTick(c);
  }
}, 1);
function pipTick(c) {
  if (c.hasTag("scripted")) return;
  const p = c.dimension.getPlayers({ location: c.location, closest: 1, maxDistance: 64 })[0];
  if (!p) return;
  const ride = p.getComponent("minecraft:riding")?.entityRidingOn;
  const target = ride ?? p;
  const dx = target.location.x - c.location.x, dz = target.location.z - c.location.z, d = Math.hypot(dx, dz);
  if (d > 40) {
    try {
      c.teleport({ x: p.location.x - 1, y: p.location.y, z: p.location.z - 1 });
    } catch {
    }
    return;
  }
  if (ride && d < 30) {
    try {
      c.teleport({ x: ride.location.x - 1.2, y: ride.location.y + 0.7, z: ride.location.z - 1.2 });
      setAnim(c, "sit");
    } catch {
    }
    return;
  }
  if (d > 3) {
    const s = Math.min(0.55, d - 2.5);
    try {
      c.teleport({ x: c.location.x + dx / d * s, y: target.location.y, z: c.location.z + dz / d * s }, { rotation: { x: 0, y: Math.atan2(dz, dx) * 180 / Math.PI - 90 } });
    } catch {
    }
    setAnim(c, d > 8 ? "run" : "walk");
  } else setAnim(c, isDay() ? "sit" : "sleep");
}
world5.afterEvents.playerSpawn.subscribe((ev) => {
  if (ev.initialSpawn) onJoin(ev.player);
  else onRespawn(ev.player);
});
world5.afterEvents.playerInteractWithBlock.subscribe((ev) => {
  try {
    useBlock(ev.player, ev.block);
  } catch (e) {
    console.warn("[bloodsea2] use: " + e);
  }
});
world5.afterEvents.itemUse.subscribe((ev) => {
  const p = ev.source;
  if (ev.itemStack.typeId === `${NS}:radio_item`) radioItem(p);
  if (ev.itemStack.typeId === `${NS}:flare`) {
    if (flareLeft(p) > 0) return;
    lightFlare(p);
    if (p.getGameMode() !== "creative") system3.run(() => {
      try {
        p.runCommand(`clear @s ${NS}:flare 0 1`);
      } catch {
      }
    });
  }
});
world5.afterEvents.dataDrivenEntityTrigger.subscribe((ev) => {
  const e = ev.entity;
  if (ev.eventId === `${NS}:spoken`) {
    const p = e.dimension.getPlayers({ location: e.location, maxDistance: 8, closest: 1 })[0];
    if (p) talkElias(p);
  }
  if (ev.eventId === `${NS}:petted`) {
    try {
      e.dimension.playSound(`${NS}.pip_purr`, e.location);
    } catch {
    }
  }
});
system3.afterEvents.scriptEventReceive.subscribe((ev) => {
  const p = ev.sourceEntity;
  if (!p || p.typeId !== "minecraft:player") return;
  switch (ev.id) {
    case `${NS}:start`:
      start();
      break;
    case `${NS}:stage`:
      jump(p, ev.message.trim());
      break;
    case `${NS}:blood`:
      setBlood(p, Number(ev.message) || 0);
      break;
    case `${NS}:where`:
      p.sendMessage(`${regionAt(p.location)} stage=${ws().stage} onBlood=${onBlood(p)}`);
      break;
  }
});
